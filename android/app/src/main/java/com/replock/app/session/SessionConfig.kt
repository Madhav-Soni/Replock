package com.replock.app.session

data class SessionConfig(
    val setupHoldMs: Long = 2_000L,
    val countdownMs: Long = 5_000L,
    val countdownProblemGraceMs: Long = 1_000L,
    val pausedTimeoutMs: Long = 30_000L,
    val staleFrameTimeoutMs: Long = 2_000L,
    val frozenFrameCount: Int = 20,
    val frozenLandmarkEpsilon: Float = 1e-6f,
    val tickMs: Long = 250L
)
