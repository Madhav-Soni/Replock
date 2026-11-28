package com.replock.app.exercise.model

import com.replock.app.core.pose.LandmarkPoint

interface ExerciseDetector {
    val repCount: Int
    val currentState: RepPhase
    val lastRejectionReason: RejectionReason

    var onEventListener: ((RepEvent) -> Unit)?

    val countLabel: String
        get() = "REPS"

    val displayCount: Int
        get() = repCount

    fun spokenNumber(unitCount: Int): Int = unitCount

    fun isBodyVisible(landmarks: List<LandmarkPoint>, visibilityThreshold: Float): Boolean

    fun processFrame(landmarks: List<LandmarkPoint>, timestampMs: Long, visibilityThreshold: Float)

    fun reset()

    fun rejectionDetail(): String?

    fun debugInfo(): String
}
