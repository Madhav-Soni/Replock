package com.replock.app.exercise.jumpingjack

data class JumpingJackConfig(
    val openLegSpread: Float = 1.3f,
    val closedLegSpread: Float = 0.9f,
    val armsUpMargin: Float = 0.0f,
    val armsDownMargin: Float = 0.3f,
    val smoothingAlpha: Float = 0.5f,
    val minRepDurationMs: Long = 400L,
    val maxRepDurationMs: Long = 4000L
)
