package com.replock.app.blocker.ui


data class BlockerUiState(
    val apps: List<AppEntry> = emptyList(),
    val blocked: Set<String> = emptySet(),
    val pendingRemovals: Map<String, Long> = emptyMap(),
    val trustedNowMs: Long = 0L,
    val loading: Boolean = true,
    val serviceEnabled: Boolean = false,
    val serviceConnected: Boolean = false
)
