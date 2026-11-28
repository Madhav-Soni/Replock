package com.replock.app.personalization.domain

data class PendingLower(val newMax: Int, val dueMs: Long)

data class BaselineData(
    val max: Map<String, Int> = emptyMap(),
    val pendingLower: Map<String, PendingLower> = emptyMap(),
    val confirmed: Boolean = false
)
