package com.replock.app.blocker.domain


data class BlocklistData(
    val blocked: Set<String> = emptySet(),
    val pendingRemovals: Map<String, Long> = emptyMap()
)
