package com.replock.app.core.time

interface TimeProvider {
    fun currentTimeMillis(): Long
    fun elapsedRealtime(): Long
    fun bootCount(): Int
}
