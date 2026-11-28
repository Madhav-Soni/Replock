package com.replock.app.blocker.domain


data class AppUsage(
    val limitSeconds: Int,
    val usedSeconds: Int,
    val dayStartMs: Long
)
