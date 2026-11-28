package com.replock.app.exercise.squat

import com.replock.app.exercise.model.RejectionReason
import com.replock.app.exercise.model.RepEvent
import com.replock.app.exercise.model.RepPhase
import kotlin.math.max
import kotlin.math.min

class CloseUpSquatDetector(
    val config: CloseUpSquatConfig = CloseUpSquatConfig()
) {
    var currentState: RepPhase = RepPhase.STANDING
        private set

    var repCount: Int = 0
        private set

    var isTrackingLost: Boolean = false
        private set

    var lastRejectionReason: RejectionReason = RejectionReason.NONE
        private set

    var isCalibrated: Boolean = false
        private set

    /** Current hip drop from standing, in torso lengths. For the Debug panel. */
    var dropRatio: Float = 0f
        private set

    /** Current torso size relative to standing (1.0 = same). For the Debug panel. */
    var torsoScale: Float = 1f
        private set

    /** Largest hip drop since the session started (torso lengths). For the Debug panel. */
    var peakDropSinceStart: Float = 0f
        private set

    /** Deepest hip drop reached in the most recent finished rep (torso lengths). */
    var lastRepPeakDrop: Float = 0f
        private set

    var onEventListener: ((RepEvent) -> Unit)? = null

    private var baselineHipY = 0f
    private var baselineTorso = 1f
    private var calibrationCount = 0
    private var calibrationHipSum = 0f
    private var calibrationTorsoSum = 0f

    private var smoothedHipY = 0f
    private var smoothedTorso = 0f
    private var smoothingReady = false

    private var maxDropInRep = 0f
    private var hasReachedBottom = false
    private var minScaleInRep = 1f
    private var maxScaleInRep = 1f
    private var trackingLostDuringRep = false
    private var repStartTimeMs = 0L

    /** Back to the start of a session: counters cleared and the baseline measured again. */
    fun reset() {
        currentState = RepPhase.STANDING
        repCount = 0
        isTrackingLost = false
        lastRejectionReason = RejectionReason.NONE
        isCalibrated = false
        dropRatio = 0f
        torsoScale = 1f
        lastRepPeakDrop = 0f
        peakDropSinceStart = 0f
        baselineHipY = 0f
        baselineTorso = 1f
        calibrationCount = 0
        calibrationHipSum = 0f
        calibrationTorsoSum = 0f
        smoothedHipY = 0f
        smoothedTorso = 0f
        smoothingReady = false
        maxDropInRep = 0f
        hasReachedBottom = false
        minScaleInRep = 1f
        maxScaleInRep = 1f
        trackingLostDuringRep = false
        repStartTimeMs = 0L
    }

    fun processFrame(features: UpperBodyFeatures, timestampMs: Long) {
        // 1. Tracking check
        if (!features.isVisible) {
            if (!isTrackingLost) {
                isTrackingLost = true
                emit(RepEvent.TrackingLost)
            }
            if (currentState != RepPhase.STANDING) {
                trackingLostDuringRep = true
            }
            // Old values must not leak into the frames after the gap.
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

        smooth(features)

        // 2. Calibration: measure the standing baseline, no counting yet
        if (!isCalibrated) {
            calibrationHipSum += smoothedHipY
            calibrationTorsoSum += smoothedTorso
            calibrationCount++
            if (calibrationCount >= config.calibrationFrames) {
                baselineHipY = calibrationHipSum / calibrationCount
                baselineTorso = calibrationTorsoSum / calibrationCount
                isCalibrated = true
            }
            return
        }

        dropRatio = (smoothedHipY - baselineHipY) / baselineTorso
        torsoScale = smoothedTorso / baselineTorso
        peakDropSinceStart = max(peakDropSinceStart, dropRatio)

        // 3. State transitions
        when (currentState) {
            RepPhase.STANDING -> {
                if (dropRatio >= config.startDropRatio) {
                    maxDropInRep = dropRatio
                    hasReachedBottom = false
                    minScaleInRep = torsoScale
                    maxScaleInRep = torsoScale
                    trackingLostDuringRep = false
                    repStartTimeMs = timestampMs
                    transitionTo(RepPhase.DESCENDING)
                } else if (dropRatio < config.standingDropRatio) {
                    // Stable standing: follow slow drift (user shifts, phone settles)
                    baselineHipY += config.baselineAlpha * (smoothedHipY - baselineHipY)
                    baselineTorso += config.baselineAlpha * (smoothedTorso - baselineTorso)
                }
            }

            RepPhase.DESCENDING -> {
                trackRep()
                if (dropRatio >= config.bottomDropRatio) {
                    hasReachedBottom = true
                    transitionTo(RepPhase.BOTTOM)
                } else if (dropRatio <= maxDropInRep - config.halfRepReversal) {
                    // Turned back up before reaching the bottom: half rep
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
                    // Went down again (a stutter or bounce): still the same rep, back at the bottom.
                    hasReachedBottom = true
                    transitionTo(RepPhase.BOTTOM)
                } else if (dropRatio <= config.standingDropRatio) {
                    validateAndFinishRep(timestampMs)
                    transitionTo(RepPhase.STANDING)
                }
            }
        }
    }

    private fun smooth(features: UpperBodyFeatures) {
        if (!smoothingReady) {
            smoothedHipY = features.hipY
            smoothedTorso = features.torsoLength
            smoothingReady = true
        } else {
            val alpha = config.smoothingAlpha
            smoothedHipY += alpha * (features.hipY - smoothedHipY)
            smoothedTorso += alpha * (features.torsoLength - smoothedTorso)
        }
    }

    private fun trackRep() {
        maxDropInRep = max(maxDropInRep, dropRatio)
        minScaleInRep = min(minScaleInRep, torsoScale)
        maxScaleInRep = max(maxScaleInRep, torsoScale)
    }

    private fun validateAndFinishRep(timestampMs: Long) {
        lastRepPeakDrop = maxDropInRep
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

        // Walking toward or away from the camera changes torso size a lot.
        if (minScaleInRep < config.minTorsoScale || maxScaleInRep > config.maxTorsoScale) {
            reject(RejectionReason.SCALE_CHANGED)
            return
        }

        if (hasReachedBottom) {
            repCount++
            lastRejectionReason = RejectionReason.NONE
            emit(RepEvent.RepValidated(repCount))
        } else {
            reject(RejectionReason.NOT_DEEP_ENOUGH)
        }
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
}
