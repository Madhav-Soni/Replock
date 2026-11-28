package com.replock.app.exercise.squat

data class SquatFeatures(
    val rawKneeAngle: Float,
    val smoothedKneeAngle: Float,
    val rawHipAngle: Float,
    val smoothedHipAngle: Float,
    val areHipsAtOrBelowKnees: Boolean,
    val isFullBodyVisible: Boolean
)
