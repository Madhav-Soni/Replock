package com.replock.app.credits.data

data class TimeSnapshot(
    val wallClockTimeMs: Long,
    val elapsedRealtimeMs: Long,
    val bootCount: Int
)
