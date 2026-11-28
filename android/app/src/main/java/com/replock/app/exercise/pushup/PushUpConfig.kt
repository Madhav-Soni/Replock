package com.replock.app.exercise.pushup

data class PushUpConfig(
    val startDropRatio: Float = 0.15f,
    val topDropRatio: Float = 0.08f,
    val bottomDropRatio: Float = 0.40f,
    val ascendHysteresis: Float = 0.08f,
    val halfRepReversal: Float = 0.10f,
    val minShoulderDropFraction: Float = 0.5f,
    val minWidthScale: Float = 0.6f,
    val maxWidthScale: Float = 1.6f,
    val calibrationFrames: Int = 8,
    val baselineAlpha: Float = 0.01f,
    val smoothingAlpha: Float = 0.35f,
    val minRepDurationMs: Long = 1000L,
    val maxRepDurationMs: Long = 8000L
)
