package com.replock.app.workout.ui

import android.content.Context
import android.os.SystemClock
import androidx.camera.core.ImageProxy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.replock.app.core.audio.RepAudioPlayer
import com.replock.app.core.pose.ExponentialSmoother
import com.replock.app.core.pose.FullBodyPose
import com.replock.app.core.pose.JointAngles
import com.replock.app.core.pose.LandmarkPoint
import com.replock.app.core.pose.PoseLandmarkerHelper
import com.replock.app.core.time.AndroidTimeProvider
import com.replock.app.credits.data.CreditRepository
import com.replock.app.credits.data.local.RepLockDatabase
import com.replock.app.credits.domain.CreditConfig
import com.replock.app.credits.domain.RewardCalculator
import com.replock.app.credits.domain.SessionStatus
import com.replock.app.exercise.model.ExerciseDetector
import com.replock.app.exercise.model.ExerciseRegistry
import com.replock.app.exercise.model.ExerciseType
import com.replock.app.exercise.model.RejectionReason
import com.replock.app.exercise.model.RepEvent
import com.replock.app.exercise.model.RepPhase
import com.replock.app.exercise.squat.CloseUpSquatConfig
import com.replock.app.exercise.squat.CloseUpSquatDetector
import com.replock.app.exercise.squat.FullBodySquatDetector
import com.replock.app.exercise.squat.SquatConfig
import com.replock.app.exercise.squat.SquatFeatures
import com.replock.app.exercise.squat.SquatMode
import com.replock.app.exercise.squat.UpperBodyExtractor
import com.replock.app.exercise.squat.UpperBodyFeatures
import com.replock.app.personalization.data.SharedPrefsBaselineStorage
import com.replock.app.personalization.domain.BaselineConfig
import com.replock.app.personalization.domain.BaselineStore
import com.replock.app.session.FeedMonitor
import com.replock.app.session.SessionConfig
import com.replock.app.session.SessionEndReason
import com.replock.app.session.SessionEvent
import com.replock.app.session.SessionPhase
import com.replock.app.session.SessionSignals
import com.replock.app.session.SessionStateMachine
import com.replock.app.session.SetupProblem
import kotlin.math.ceil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val KEY_FRONT_CAMERA = "front_camera"

class WorkoutViewModel(
    context: Context,
    val config: SquatConfig = SquatConfig(),
    private val sessionConfig: SessionConfig = SessionConfig(),
    private val closeUpConfig: CloseUpSquatConfig = CloseUpSquatConfig()
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    private val kneeSmoother = ExponentialSmoother(config.smoothingAlpha)
    private val hipSmoother = ExponentialSmoother(config.smoothingAlpha)
    val stateMachine = FullBodySquatDetector(config)
    private val closeUpMachine = CloseUpSquatDetector(closeUpConfig)
    private val audioManager = RepAudioPlayer(context)
    private val prefs = context.applicationContext
        .getSharedPreferences("replock_prefs", Context.MODE_PRIVATE)

    // Session lifecycle
    private val session = SessionStateMachine(sessionConfig)
    private val feedMonitor = FeedMonitor(sessionConfig)
    private var activeSessionId: String? = null
    private var sessionEarnedSeconds = 0
    private var lastBodyVisible = false
    private var lastSpokenCountdown = -1
    private var activeMode = SquatMode.FULL_BODY
    private var fullBodySinceMs: Long? = null
    private var lastFrameMs = 0L
    private var trackingLostCount = 0
    private var selectedExercise = ExerciseType.SQUATS
    private var detector: ExerciseDetector? = null

    // Read on the camera thread, written on the main thread.
    @Volatile
    private var analysisEnabled = false

    // Room local ledger repository
    private val creditRepository = CreditRepository(
        database = RepLockDatabase.getInstance(context),
        timeProvider = AndroidTimeProvider(context)
    )

    // Self-reported max per exercise. Decides how many seconds each verified rep pays.
    private val baselineStore = BaselineStore(
        storage = SharedPrefsBaselineStorage(context),
        lowerCoolingOffMs = BaselineConfig.LOWER_COOLING_OFF_MS
    )

    // Pay per rep/unit for the running session. Set from the ledger queue, before any rep is written.
    private var sessionSecondsPerUnit: Int? = null

    // Highest rep (or hold unit) count credited during ACTIVE in this session.
    private var sessionVerifiedUnits = 0

    // All ledger writes go through one queue, so order is guaranteed:
    // start session -> reps -> end session. A rep can never be written after its session ends.
    private val ledgerWrites = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    // Not cancelled in onCleared: viewModelScope is already cancelled by then.
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // FPS calculation tracking
    private var frameCount = 0
    private var fpsStartTime = System.currentTimeMillis()
    private var currentFps = 0

    private val poseLandmarkerHelper = PoseLandmarkerHelper(
        context = context,
        targetFps = 14,
        minConfidence = config.visibilityConfidenceThreshold,
        onPoseDetected = { fullBodyPose, allLandmarks, timestampMs ->
            onPoseResults(fullBodyPose, allLandmarks, timestampMs)
        },
        onError = { error ->
            _uiState.update { it.copy(errorMessage = error) }
        }
    )

    init {
        _uiState.update { it.copy(useFrontCamera = prefs.getBoolean(KEY_FRONT_CAMERA, true)) }

        // Synchronous listeners: the session phase at the moment of the event is exact.
        stateMachine.onEventListener = { event -> handleRepEvent(event) }
        closeUpMachine.onEventListener = { event -> handleRepEvent(event) }
        session.onEventListener = { event -> handleSessionEvent(event) }

        // Single consumer for ledger writes.
        viewModelScope.launch {
            for (write in ledgerWrites) {
                try {
                    write()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // A failed write must not kill the queue.
                }
            }
        }

        // Close sessions left open by a previous run (crash, kill, swipe-away).
        enqueueLedgerWrite { creditRepository.closeStaleOpenSessions() }

        // Collect derived credit balance
        viewModelScope.launch {
            creditRepository.balanceFlow.collect { balance ->
                _uiState.update { it.copy(creditBalanceSeconds = balance) }
            }
        }

        // Watchdog: notices a dead camera even when no frames arrive.
        viewModelScope.launch {
            while (true) {
                delay(sessionConfig.tickMs)
                onTick()
            }
        }
    }

    // ---- Controls (call from the main thread) ----

    /** Switch between front and back camera. Not allowed while a session is live. */
    fun toggleCamera() {
        if (session.phase.isLive) return
        val useFront = !_uiState.value.useFrontCamera
        prefs.edit().putBoolean(KEY_FRONT_CAMERA, useFront).apply()
        _uiState.update { it.copy(useFrontCamera = useFront) }
    }

    /** Choose which exercise to do. Not allowed while a session is live. */
    fun selectExercise(type: ExerciseType) {
        if (session.phase.isLive || type == selectedExercise) return
        selectedExercise = type
        detector = ExerciseRegistry.create(type)?.also {
            it.onEventListener = { event -> handleRepEvent(event) }
        }
        _uiState.update {
            it.copy(
                selectedExercise = type,
                repCount = 0,
                currentState = RepPhase.STANDING,
                lastRejectionReason = RejectionReason.NONE,
                rejectionDetail = null,
                exerciseDebug = "",
                countLabel = detector?.countLabel ?: "REPS"
            )
        }
    }

    fun startSession() {
        val now = SystemClock.uptimeMillis()
        lastBodyVisible = false
        session.start(now)
        publishSessionUi(now)
    }

    fun stopSession() {
        val now = SystemClock.uptimeMillis()
        session.stop(now)
        publishSessionUi(now)
    }

    /** App paused, screen off, etc. Ends a live session as INTERRUPTED. */
    fun onAppInterrupted() {
        val now = SystemClock.uptimeMillis()
        session.interrupt(now)
        publishSessionUi(now)
    }

    fun resetCounter() {
        val now = SystemClock.uptimeMillis()
        session.reset(now)
        kneeSmoother.reset()
        hipSmoother.reset()
        stateMachine.reset()
        closeUpMachine.reset()
        detector?.reset()
        sessionEarnedSeconds = 0
        _uiState.update {
            it.copy(
                repCount = 0,
                currentState = RepPhase.STANDING,
                lastRejectionReason = RejectionReason.NONE,
                sessionEarnedSeconds = 0,
                landmarks = emptyList(),
                isFullBodyVisible = false,
                dropRatio = 0f,
                torsoScale = 1f,
                rejectionDetail = null
            )
        }
        publishSessionUi(now)
    }

    // ---- Camera / pose ----

    fun onCameraFrame(imageProxy: ImageProxy, isFrontCamera: Boolean) {
        if (!analysisEnabled) {
            // No session running: skip inference to save battery and heat.
            imageProxy.close()
            return
        }
        poseLandmarkerHelper.analyzeFrame(imageProxy, isFrontCamera)
    }

    /** Called on MediaPipe's thread. Hop to the main thread so all state is single-threaded. */
    private fun onPoseResults(
        pose: FullBodyPose?,
        allLandmarks: List<LandmarkPoint>,
        timestampMs: Long
    ) {
        viewModelScope.launch {
            handlePose(pose, allLandmarks, timestampMs)
        }
    }

    /**
     * @param timestampMs monotonic time (SystemClock.uptimeMillis) from the pose helper.
     */
    private fun handlePose(
        pose: FullBodyPose?,
        allLandmarks: List<LandmarkPoint>,
        timestampMs: Long
    ) {
        if (!analysisEnabled) return
        updateFps()
        lastFrameMs = timestampMs

        feedMonitor.onFrame(timestampMs, allLandmarks)

        val threshold = config.visibilityConfidenceThreshold
        val exerciseDetector = detector
        val fullBodyVisible = pose != null && pose.isFullBodyVisible(threshold)
        val upperBody = UpperBodyExtractor.extract(allLandmarks, threshold)

        // How long shoulders, hips, knees AND ankles have been continuously visible.
        // Used to pick the squat detection mode when the session starts.
        fullBodySinceMs = if (fullBodyVisible) (fullBodySinceMs ?: timestampMs) else null

        // What must be visible depends on the exercise. For squats, setup and countdown only
        // need shoulders + hips; once running, the locked squat mode decides.
        val phaseBefore = session.phase
        lastBodyVisible = when {
            exerciseDetector != null ->
                exerciseDetector.isBodyVisible(allLandmarks, threshold)
            phaseBefore == SessionPhase.ACTIVE || phaseBefore == SessionPhase.PAUSED ->
                if (activeMode == SquatMode.FULL_BODY) fullBodyVisible else upperBody.isVisible
            else -> upperBody.isVisible
        }

        session.update(timestampMs, currentSignals(timestampMs))
        publishSessionUi(timestampMs)

        // Knee and hip angles: used by full-body squats and shown in the debug panel.
        val fullFeatures = if (pose != null) {
            val (rawKnee, rawHip) = JointAngles.extractAngles(pose, use3D = false)
            SquatFeatures(
                rawKneeAngle = rawKnee,
                smoothedKneeAngle = kneeSmoother.filter(rawKnee),
                rawHipAngle = rawHip,
                smoothedHipAngle = hipSmoother.filter(rawHip),
                areHipsAtOrBelowKnees = pose.areHipsAtOrBelowKnees(),
                isFullBodyVisible = fullBodyVisible
            )
        } else {
            kneeSmoother.reset()
            hipSmoother.reset()
            SquatFeatures(0f, 0f, 0f, 0f, false, false)
        }

        val phase = session.phase
        val counting = phase == SessionPhase.ACTIVE || phase == SessionPhase.PAUSED
        if (counting) {
            if (exerciseDetector != null) {
                exerciseDetector.processFrame(allLandmarks, timestampMs, threshold)
            } else {
                when (activeMode) {
                    SquatMode.FULL_BODY ->
                        stateMachine.processFrame(fullFeatures, timestampMs = timestampMs)
                    SquatMode.CLOSE_UP ->
                        closeUpMachine.processFrame(upperBody, timestampMs)
                }
            }
        }

        _uiState.update {
            val updated = it.copy(
                kneeAngle = fullFeatures.smoothedKneeAngle,
                hipAngle = fullFeatures.smoothedHipAngle,
                fps = currentFps,
                isFullBodyVisible = lastBodyVisible,
                landmarks = allLandmarks
            )
            if (counting) {
                updated.copy(
                    repCount = activeRepCount(),
                    currentState = activeState(),
                    lastRejectionReason = activeRejection(),
                    dropRatio = closeUpMachine.dropRatio,
                    torsoScale = closeUpMachine.torsoScale,
                    rejectionDetail = rejectionDetail(),
                    peakDrop = closeUpMachine.peakDropSinceStart,
                    lowestKnee = stateMachine.lowestKneeAngleSinceStart,
                    trackingLostCount = trackingLostCount,
                    exerciseDebug = exerciseDetector?.debugInfo() ?: "",
                    countLabel = exerciseDetector?.countLabel ?: "REPS"
                )
            } else {
                updated
            }
        }
    }

    private fun activeRepCount(): Int {
        val d = detector
        if (d != null) return d.displayCount
        return if (activeMode == SquatMode.FULL_BODY) stateMachine.repCount else closeUpMachine.repCount
    }

    private fun activeState(): RepPhase {
        val d = detector
        if (d != null) return d.currentState
        return if (activeMode == SquatMode.FULL_BODY) stateMachine.currentState else closeUpMachine.currentState
    }

    private fun activeRejection(): RejectionReason {
        val d = detector
        if (d != null) return d.lastRejectionReason
        return if (activeMode == SquatMode.FULL_BODY) {
            stateMachine.lastRejectionReason
        } else {
            closeUpMachine.lastRejectionReason
        }
    }

    /** For a rejected rep: how far it got versus what is needed. */
    private fun rejectionDetail(): String? {
        val d = detector
        if (d != null) return d.rejectionDetail()

        if (activeRejection() != RejectionReason.NOT_DEEP_ENOUGH) return null
        return if (activeMode == SquatMode.CLOSE_UP) {
            "hips dropped %.2f, needs %.2f".format(
                closeUpMachine.lastRepPeakDrop,
                closeUpConfig.bottomDropRatio
            )
        } else {
            "knee reached %.0f deg (needs %.0f or less), hips %s knee level".format(
                stateMachine.lastRepMinKneeAngle,
                config.bottomKneeAngle,
                if (stateMachine.lastRepHipsReachedKneeLevel) "reached" else "stayed above"
            )
        }
    }

    // ---- Session plumbing ----

    private fun onTick() {
        if (!session.phase.isLive) return
        val now = SystemClock.uptimeMillis()
        session.update(now, currentSignals(now))
        publishSessionUi(now)
    }

    private fun currentSignals(nowMs: Long) = SessionSignals(
        bodyVisible = lastBodyVisible,
        feedHealthy = feedMonitor.isHealthy(nowMs),
        phoneStill = true // Step B2 replaces this with the accelerometer/gyro check
    )

    private fun handleSessionEvent(event: SessionEvent) {
        when (event) {
            is SessionEvent.PhaseChanged -> {
                analysisEnabled = event.to.isLive
                if (event.to == SessionPhase.SETUP_CHECK) {
                    feedMonitor.reset(event.atMs)
                }
                if (event.to == SessionPhase.COUNTDOWN) {
                    lastSpokenCountdown = -1
                }
                // Body loss already beeps via TrackingLost. Beep for other pause causes
                // (dead or frozen feed) so the user still hears it.
                if (event.from == SessionPhase.ACTIVE &&
                    event.to == SessionPhase.PAUSED &&
                    session.problem != SetupProblem.BODY_NOT_VISIBLE
                ) {
                    audioManager.playTrackingLostBeep()
                }
            }

            is SessionEvent.SessionActivated -> {
                val id = java.util.UUID.randomUUID().toString()
                activeSessionId = id
                sessionEarnedSeconds = 0
                // Pick the detection mode for the whole session: full-body (knee angle) only if
                // the ankles stayed visible for the full setup hold, otherwise close-up (hip drop).
                val fullBodySince = fullBodySinceMs
                activeMode = if (fullBodySince != null &&
                    lastFrameMs - fullBodySince >= sessionConfig.setupHoldMs
                ) {
                    SquatMode.FULL_BODY
                } else {
                    SquatMode.CLOSE_UP
                }
                // Fresh counters: rep numbers start at 1 for every session.
                kneeSmoother.reset()
                hipSmoother.reset()
                stateMachine.reset()
                closeUpMachine.reset()
                detector?.reset()
                trackingLostCount = 0
                _uiState.update {
                    it.copy(
                        squatMode = activeMode,
                        repCount = 0,
                        currentState = RepPhase.STANDING,
                        lastRejectionReason = RejectionReason.NONE,
                        dropRatio = 0f,
                        torsoScale = 1f,
                        rejectionDetail = null,
                        peakDrop = 0f,
                        lowestKnee = 180f,
                        trackingLostCount = 0
                    )
                }
                val exerciseKey = selectedExercise.creditKey
                val isHold = selectedExercise.isHold
                sessionVerifiedUnits = 0
                sessionSecondsPerUnit = null
                enqueueLedgerWrite {
                    creditRepository.startSession(id, exerciseKey)
                    // Personal rate from the user's own max, using trusted time.
                    val nowMs = creditRepository.getEffectiveTimeSnapshot().wallClockTimeMs
                    sessionSecondsPerUnit = RewardCalculator.secondsPerUnit(
                        isHold = isHold,
                        baselineMax = baselineStore.maxFor(exerciseKey, nowMs)
                    )
                }
            }

            is SessionEvent.SessionEnded -> {
                val id = activeSessionId
                if (event.hadActiveSession && id != null) {
                    val status = if (event.reason == SessionEndReason.USER_STOP) {
                        SessionStatus.COMPLETED
                    } else {
                        SessionStatus.INTERRUPTED
                    }
                    // Verified work from this session, in reps (or seconds for a hold).
                    val exerciseKey = selectedExercise.creditKey
                    val units = sessionVerifiedUnits
                    val achieved = if (selectedExercise.isHold) {
                        detector?.spokenNumber(units) ?: units
                    } else {
                        units
                    }
                    enqueueLedgerWrite {
                        creditRepository.endSession(id, status)
                        if (achieved > 0) {
                            val nowMs = creditRepository.getEffectiveTimeSnapshot().wallClockTimeMs
                            baselineStore.raiseFromPerformance(exerciseKey, achieved, nowMs)
                        }
                    }
                }
                activeSessionId = null
            }
        }
    }

    private fun handleRepEvent(event: RepEvent) {
        val phase = session.phase
        when (event) {
            is RepEvent.RepValidated -> {
                val sessionId = activeSessionId ?: return
                // Reps only count while ACTIVE. Never during setup, countdown or pause.
                if (phase != SessionPhase.ACTIVE) return
                audioManager.speakRep(detector?.spokenNumber(event.repCount) ?: event.repCount)
                val repIndex = event.repCount
                val exerciseKey = selectedExercise.creditKey
                sessionVerifiedUnits = repIndex
                enqueueLedgerWrite {
                    val earned = creditRepository.recordValidatedRep(
                        sessionId,
                        repIndex,
                        exerciseKey,
                        sessionSecondsPerUnit
                    )
                    sessionEarnedSeconds += earned
                    _uiState.update { it.copy(sessionEarnedSeconds = sessionEarnedSeconds) }
                }
            }

            is RepEvent.RepRejected -> {
                val sessionId = activeSessionId ?: return
                if (phase != SessionPhase.ACTIVE) return
                enqueueLedgerWrite { creditRepository.recordRejectedRep(sessionId) }
            }

            is RepEvent.TrackingLost -> {
                if (phase == SessionPhase.ACTIVE || phase == SessionPhase.PAUSED) {
                    audioManager.playTrackingLostBeep()
                    trackingLostCount++
                }
            }

            else -> Unit
        }
    }

    private fun enqueueLedgerWrite(block: suspend () -> Unit) {
        ledgerWrites.trySend(block)
    }

    private fun publishSessionUi(nowMs: Long) {
        val phase = session.phase

        val countdownLeft = if (phase == SessionPhase.COUNTDOWN) {
            ceil((sessionConfig.countdownMs - (nowMs - session.phaseStartedAtMs)) / 1000.0)
                .toInt()
                .coerceAtLeast(0)
        } else {
            0
        }

        // Speak each countdown digit once. Reuses the rep-number voice.
        if (phase == SessionPhase.COUNTDOWN && countdownLeft > 0 && countdownLeft != lastSpokenCountdown) {
            lastSpokenCountdown = countdownLeft
            audioManager.speakRep(countdownLeft)
        }

        _uiState.update {
            it.copy(
                sessionPhase = phase,
                setupProblem = session.problem,
                countdownSecondsLeft = countdownLeft,
                sessionEarnedSeconds = sessionEarnedSeconds,
                sessionEndReason = session.endReason,
                feedHealthy = feedMonitor.isHealthy(nowMs)
            )
        }
    }

    private fun updateFps() {
        frameCount++
        val now = System.currentTimeMillis()
        val elapsed = now - fpsStartTime
        if (elapsed >= 1000L) {
            currentFps = (frameCount * 1000L / elapsed).toInt()
            frameCount = 0
            fpsStartTime = now
        }
    }

    override fun onCleared() {
        super.onCleared()
        // If a session is still open, close it as INTERRUPTED. Uses ioScope because
        // viewModelScope is already cancelled and would silently drop this.
        val id = activeSessionId
        if (id != null) {
            ioScope.launch { creditRepository.endSession(id, SessionStatus.INTERRUPTED) }
        }
        ledgerWrites.close()
        poseLandmarkerHelper.clear()
        audioManager.release()
    }
}
