package com.replock.app.blocker

import com.replock.app.blocker.domain.BlocklistData
import com.replock.app.blocker.domain.BlocklistStorage
import com.replock.app.blocker.domain.BlocklistStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlocklistStoreTest {

    private class FakeStorage(var data: BlocklistData = BlocklistData()) : BlocklistStorage {
        override fun load(): BlocklistData = data
        override fun save(data: BlocklistData) {
            this.data = data
        }
    }

    private val neverBlock = setOf("com.android.settings")
    private val app = "com.example.insta"

    private fun store(
        storage: FakeStorage = FakeStorage(),
        coolingOffMs: Long = 0L
    ) = BlocklistStore(storage, neverBlock, coolingOffMs)

    @Test
    fun addingIsInstant() {
        val store = store(coolingOffMs = 1_000L)

        assertTrue(store.add(app))
        assertTrue(app in store.effectiveBlocklist(0L))
    }

    @Test
    fun neverBlockAppsCannotBeAdded() {
        val store = store()

        assertFalse(store.add("com.android.settings"))
        assertTrue(store.effectiveBlocklist(0L).isEmpty())
    }

    @Test
    fun neverBlockAppsAreIgnoredEvenIfStorageIsTamperedWith() {
        val storage = FakeStorage(BlocklistData(blocked = setOf("com.android.settings", app)))
        val store = store(storage)

        assertEquals(setOf(app), store.effectiveBlocklist(0L))
    }

    @Test
    fun removalIsImmediateWhenCoolingOffIsZero() {
        val store = store(coolingOffMs = 0L)
        store.add(app)

        store.requestRemoval(app, nowMs = 0L)

        assertFalse(app in store.effectiveBlocklist(0L))
    }

    @Test
    fun removalWaitsForCoolingOff() {
        val store = store(coolingOffMs = 1_000L)
        store.add(app)

        store.requestRemoval(app, nowMs = 0L)

        assertTrue(app in store.effectiveBlocklist(999L)) // still blocked
        assertFalse(app in store.effectiveBlocklist(1_000L)) // wait is over
    }

    @Test
    fun addingAgainCancelsAPendingRemoval() {
        val store = store(coolingOffMs = 1_000L)
        store.add(app)
        store.requestRemoval(app, nowMs = 0L)

        store.add(app)

        assertTrue(app in store.effectiveBlocklist(5_000L))
        assertTrue(store.snapshot().pendingRemovals.isEmpty())
    }

    @Test
    fun cancelRemovalKeepsTheAppBlocked() {
        val store = store(coolingOffMs = 1_000L)
        store.add(app)
        store.requestRemoval(app, nowMs = 0L)

        store.cancelRemoval(app)

        assertTrue(app in store.effectiveBlocklist(5_000L))
    }

    @Test
    fun removingAnAppThatIsNotBlockedDoesNothing() {
        val store = store(coolingOffMs = 1_000L)

        store.requestRemoval(app, nowMs = 0L)

        assertTrue(store.snapshot().pendingRemovals.isEmpty())
        assertTrue(store.effectiveBlocklist(0L).isEmpty())
    }

    @Test
    fun secondRemovalRequestDoesNotExtendTheWait() {
        val store = store(coolingOffMs = 1_000L)
        store.add(app)
        store.requestRemoval(app, nowMs = 0L)

        store.requestRemoval(app, nowMs = 900L)

        assertFalse(app in store.effectiveBlocklist(1_000L))
    }
}
