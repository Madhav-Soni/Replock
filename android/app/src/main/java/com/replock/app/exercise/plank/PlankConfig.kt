package com.replock.app.exercise.plank

data class PlankConfig(
    val unitSeconds: Int = 5,
    val maxShoulderDeviation: Float = 0.30f,
    val maxNoseDeviation: Float = 0.40f,
    val minWidthScale: Float = 0.75f,
    val maxWidthScale: Float = 1.35f,
    val breakGraceMs: Long = 1_500L,
    val recalibrateAfterMs: Long = 3_000L,
    val calibrationFrames: Int = 8,
    val smoothingAlpha: Float = 0.35f
)
