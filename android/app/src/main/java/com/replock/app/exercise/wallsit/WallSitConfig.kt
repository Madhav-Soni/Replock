package com.replock.app.exercise.wallsit

data class WallSitConfig(
    val unitSeconds: Int = 5,
    val maxHipsAboveKnees: Float = 0.30f,
    val maxHipsBelowKnees: Float = 0.40f,
    val breakGraceMs: Long = 1_500L,
    val smoothingAlpha: Float = 0.35f
)
