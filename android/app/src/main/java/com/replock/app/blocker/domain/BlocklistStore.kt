package com.replock.app.blocker.domain


class BlocklistStore(
    private val storage: BlocklistStorage,
    private val neverBlock: Set<String>,
    private val coolingOffMs: Long
) {
    fun add(packageName: String): Boolean {
        if (packageName in neverBlock) return false
        val data = storage.load()
        storage.save(data.copy(blocked = data.blocked + packageName, pendingRemovals = data.pendingRemovals - packageName))
        return true
    }
    fun requestRemoval(packageName: String, nowMs: Long) {
        val data = storage.load()
        if (packageName !in data.blocked) return
        if (coolingOffMs <= 0L) {
            storage.save(data.copy(blocked = data.blocked - packageName, pendingRemovals = data.pendingRemovals - packageName))
        } else if (packageName !in data.pendingRemovals) {
            storage.save(data.copy(pendingRemovals = data.pendingRemovals + (packageName to nowMs + coolingOffMs)))
        }
    }
    fun cancelRemoval(packageName: String) {
        val data = storage.load()
        if (packageName in data.pendingRemovals) {
            storage.save(data.copy(pendingRemovals = data.pendingRemovals - packageName))
        }
    }
    fun effectiveBlocklist(nowMs: Long): Set<String> {
        val data = storage.load()
        val due = data.pendingRemovals.filterValues { it <= nowMs }.keys
        val current = if (due.isEmpty()) data else data.copy(blocked = data.blocked - due, pendingRemovals = data.pendingRemovals - due).also { storage.save(it) }
        return current.blocked - neverBlock
    }
    fun snapshot(): BlocklistData = storage.load()
}
