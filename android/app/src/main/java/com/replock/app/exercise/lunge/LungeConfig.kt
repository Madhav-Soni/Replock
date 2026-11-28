package com.replock.app.exercise.lunge

data class LungeConfig(
    val startDropRatio: Float = 0.15f,
    val standingDropRatio: Float = 0.08f,
    val bottomDropRatio: Float = 0.35f,
    val ascendHysteresis: Float = 0.08f,
    val halfRepReversal: Float = 0.10f,
    val minKneeGap: Float = 0.20f,
    val minTorsoScale: Float = 0.55f,
    val maxTorsoScale: Float = 1.45f,
    val calibrationFrames: Int = 5,
    val baselineAlpha: Float = 0.01f,
    val smoothingAlpha: Float = 0.35f,
    val minRepDurationMs: Long = 800L,
    val maxRepDurationMs: Long = 8000L
)
