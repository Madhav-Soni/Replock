package com.replock.app.exercise.lunge

import com.replock.app.core.pose.CAMERA_FRAME_ASPECT
import com.replock.app.core.pose.LandmarkPoint
import com.replock.app.exercise.model.ExerciseDetector
import com.replock.app.exercise.model.RejectionReason
import com.replock.app.exercise.model.RepEvent
import com.replock.app.exercise.model.RepPhase
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class LungeDetector(
    val config: LungeConfig = LungeConfig()
) : ExerciseDetector {

    override var currentState: RepPhase = RepPhase.STANDING
        private set

    override var repCount: Int = 0
        private set

    override var lastRejectionReason: RejectionReason = RejectionReason.NONE
        private set

    override var onEventListener: ((RepEvent) -> Unit)? = null

    var isTrackingLost: Boolean = false
        private set

    var isCalibrated: Boolean = false
        private set

    private var dropRatio = 0f
    private var kneeGap = 0f
    private var torsoScale = 1f
    private var peakDropSinceStart = 0f
    private var lastRepPeakDrop = 0f
    private var lastRepKneeGap = 0f

    private var baseHipY = 0f
    private var baseTorso = 1f
    private var calibrationCount = 0
    private var calibrationHipSum = 0f
    private var calibrationTorsoSum = 0f

    private var smoothedHipY = 0f
    private var smoothedTorso = 0f
    private var smoothedKneeGap = 0f
    private var smoothingReady = false

    private var maxDropInRep = 0f
    private var kneeGapAtPeak = 0f
    private var hasReachedBottom = false
    private var minScaleInRep = 1f
    private var maxScaleInRep = 1f
    private var trackingLostDuringRep = false
    private var repStartTimeMs = 0L

    private data class Measure(val hipY: Float, val torso: Float, val kneeGap: Float)

    override fun isBodyVisible(landmarks: List<LandmarkPoint>, visibilityThreshold: Float): Boolean =
        measure(landmarks, visibilityThreshold) != null

    override fun reset() {
        currentState = RepPhase.STANDING
        repCount = 0
        lastRejectionReason = RejectionReason.NONE
        isTrackingLost = false
        isCalibrated = false
        dropRatio = 0f
        kneeGap = 0f
        torsoScale = 1f
        peakDropSinceStart = 0f
        lastRepPeakDrop = 0f
        lastRepKneeGap = 0f
        baseHipY = 0f
        baseTorso = 1f
        calibrationCount = 0
        calibrationHipSum = 0f
        calibrationTorsoSum = 0f
        smoothedHipY = 0f
        smoothedTorso = 0f
        smoothedKneeGap = 0f
        smoothingReady = false
        maxDropInRep = 0f
        kneeGapAtPeak = 0f
        hasReachedBottom = false
        minScaleInRep = 1f
        maxScaleInRep = 1f
        trackingLostDuringRep = false
        repStartTimeMs = 0L
    }

    override fun processFrame(
        landmarks: List<LandmarkPoint>,
        timestampMs: Long,
        visibilityThreshold: Float
    ) {
        val measure = measure(landmarks, visibilityThreshold)

        // 1. Tracking check
        if (measure == null) {
            if (!isTrackingLost) {
                isTrackingLost = true
                emit(RepEvent.TrackingLost)
            }
            if (currentState != RepPhase.STANDING) {
                trackingLostDuringRep = true
            }
            smoothingReady = false
            if (!isCalibrated) {
                calibrationCount = 0
                calibrationHipSum = 0f
                calibrationTorsoSum = 0f
            }
            return
        }

        if (isTrackingLost) {
            isTrackingLost = false
            emit(RepEvent.TrackingRegained)
        }

        smooth(measure)

        // 2. Calibration: measure the standing baseline, no counting yet
        if (!isCalibrated) {
            calibrationHipSum += smoothedHipY
            calibrationTorsoSum += smoothedTorso
            calibrationCount++
            if (calibrationCount >= config.calibrationFrames) {
                baseHipY = calibrationHipSum / calibrationCount
                baseTorso = calibrationTorsoSum / calibrationCount
                isCalibrated = true
            }
            return
        }

        dropRatio = (smoothedHipY - baseHipY) / baseTorso
        kneeGap = smoothedKneeGap / baseTorso
        torsoScale = smoothedTorso / baseTorso
        peakDropSinceStart = max(peakDropSinceStart, dropRatio)

        // 3. State transitions
        when (currentState) {
            RepPhase.STANDING -> {
                if (dropRatio >= config.startDropRatio) {
                    maxDropInRep = dropRatio
                    kneeGapAtPeak = kneeGap
                    hasReachedBottom = false
                    minScaleInRep = torsoScale
                    maxScaleInRep = torsoScale
                    trackingLostDuringRep = false
                    repStartTimeMs = timestampMs
                    transitionTo(RepPhase.DESCENDING)
                } else if (dropRatio < config.standingDropRatio) {
                    // Stable standing: follow slow drift
                    baseHipY += config.baselineAlpha * (smoothedHipY - baseHipY)
                    baseTorso += config.baselineAlpha * (smoothedTorso - baseTorso)
                }
            }

            RepPhase.DESCENDING -> {
                trackRep()
                if (dropRatio >= config.bottomDropRatio) {
                    hasReachedBottom = true
                    transitionTo(RepPhase.BOTTOM)
                } else if (dropRatio <= maxDropInRep - config.halfRepReversal) {
                    transitionTo(RepPhase.ASCENDING)
                }
            }

            RepPhase.BOTTOM -> {
                trackRep()
                if (dropRatio < config.bottomDropRatio - config.ascendHysteresis) {
                    transitionTo(RepPhase.ASCENDING)
                }
            }

            RepPhase.ASCENDING -> {
                trackRep()
                if (dropRatio >= config.bottomDropRatio) {
                    // Went down again (a stutter or bounce): same rep, back at the bottom.
                    hasReachedBottom = true
                    transitionTo(RepPhase.BOTTOM)
                } else if (dropRatio <= config.standingDropRatio) {
                    validateAndFinishRep(timestampMs)
                    transitionTo(RepPhase.STANDING)
                }
            }
        }
    }

    override fun rejectionDetail(): String? = when (lastRejectionReason) {
        RejectionReason.NOT_DEEP_ENOUGH ->
            "hips dropped %.2f, needs %.2f".format(lastRepPeakDrop, config.bottomDropRatio)

        RejectionReason.NOT_A_LUNGE ->
            "knee height gap %.2f, needs %.2f (one knee lower than the other)".format(
                lastRepKneeGap,
                config.minKneeGap
            )

        else -> null
    }

    override fun debugInfo(): String = listOf(
        "Calib   ${if (isCalibrated) "yes" else "no"}",
        "Drop    ${"%.2f".format(dropRatio)}",
        "KneeGap ${"%.2f".format(kneeGap)}",
        "Scale   ${"%.2f".format(torsoScale)}",
        "PeakDrop ${"%.2f".format(peakDropSinceStart)}"
    ).joinToString("\n")

    private fun measure(landmarks: List<LandmarkPoint>, threshold: Float): Measure? {
        if (landmarks.size <= RIGHT_KNEE) return null

        val leftShoulder = landmarks[LEFT_SHOULDER]
        val rightShoulder = landmarks[RIGHT_SHOULDER]
        val leftHip = landmarks[LEFT_HIP]
        val rightHip = landmarks[RIGHT_HIP]
        val leftKnee = landmarks[LEFT_KNEE]
        val rightKnee = landmarks[RIGHT_KNEE]

        val allVisible = leftShoulder.visibility >= threshold &&
            rightShoulder.visibility >= threshold &&
            leftHip.visibility >= threshold &&
            rightHip.visibility >= threshold &&
            leftKnee.visibility >= threshold &&
            rightKnee.visibility >= threshold
        if (!allVisible) return null

        val shoulderMidX = (leftShoulder.x + rightShoulder.x) / 2f
        val shoulderMidY = (leftShoulder.y + rightShoulder.y) / 2f
        val hipMidX = (leftHip.x + rightHip.x) / 2f
        val hipMidY = (leftHip.y + rightHip.y) / 2f

        val torso = hypot((shoulderMidX - hipMidX) * CAMERA_FRAME_ASPECT, shoulderMidY - hipMidY)
        if (torso < MIN_TORSO_LENGTH) return null

        return Measure(
            hipY = hipMidY,
            torso = torso,
            kneeGap = abs(leftKnee.y - rightKnee.y)
        )
    }

    private fun smooth(measure: Measure) {
        if (!smoothingReady) {
            smoothedHipY = measure.hipY
            smoothedTorso = measure.torso
            smoothedKneeGap = measure.kneeGap
            smoothingReady = true
        } else {
            val alpha = config.smoothingAlpha
            smoothedHipY += alpha * (measure.hipY - smoothedHipY)
            smoothedTorso += alpha * (measure.torso - smoothedTorso)
            smoothedKneeGap += alpha * (measure.kneeGap - smoothedKneeGap)
        }
    }

    private fun trackRep() {
        if (dropRatio > maxDropInRep) {
            maxDropInRep = dropRatio
            kneeGapAtPeak = kneeGap
        }
        minScaleInRep = min(minScaleInRep, torsoScale)
        maxScaleInRep = max(maxScaleInRep, torsoScale)
    }

    private fun validateAndFinishRep(timestampMs: Long) {
        lastRepPeakDrop = maxDropInRep
        lastRepKneeGap = kneeGapAtPeak

        if (trackingLostDuringRep) {
            reject(RejectionReason.TRACKING_LOST_DURING_REP)
            return
        }

        val repDurationMs = if (repStartTimeMs > 0L) timestampMs - repStartTimeMs else 0L
        if (repDurationMs < config.minRepDurationMs) {
            reject(RejectionReason.TOO_FAST)
            return
        }
        if (repDurationMs > config.maxRepDurationMs) {
            reject(RejectionReason.TOO_SLOW)
            return
        }

        if (minScaleInRep < config.minTorsoScale || maxScaleInRep > config.maxTorsoScale) {
            reject(RejectionReason.SCALE_CHANGED)
            return
        }

        if (!hasReachedBottom) {
            reject(RejectionReason.NOT_DEEP_ENOUGH)
            return
        }

        // Anti-squat: a lunge has one knee clearly lower than the other.
        if (kneeGapAtPeak < config.minKneeGap) {
            reject(RejectionReason.NOT_A_LUNGE)
            return
        }

        repCount++
        lastRejectionReason = RejectionReason.NONE
        emit(RepEvent.RepValidated(repCount))
    }

    private fun reject(reason: RejectionReason) {
        lastRejectionReason = reason
        emit(RepEvent.RepRejected(reason))
    }

    private fun transitionTo(newState: RepPhase) {
        if (currentState != newState) {
            val old = currentState
            currentState = newState
            emit(RepEvent.StateChanged(old, newState))
        }
    }

    private fun emit(event: RepEvent) {
        onEventListener?.invoke(event)
    }

    private companion object {
        const val LEFT_SHOULDER = 11
        const val RIGHT_SHOULDER = 12
        const val LEFT_HIP = 23
        const val RIGHT_HIP = 24
        const val LEFT_KNEE = 25
        const val RIGHT_KNEE = 26

        /** Torso shorter than this (in frame heights) is treated as a bad detection. */
        const val MIN_TORSO_LENGTH = 0.01f
    }
}
