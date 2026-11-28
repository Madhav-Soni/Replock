package com.replock.app.personalization

import com.replock.app.credits.domain.CreditConfig
import com.replock.app.personalization.domain.BaselineData
import com.replock.app.personalization.domain.BaselineDefaults
import com.replock.app.personalization.domain.BaselineStorage
import com.replock.app.personalization.domain.BaselineStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BaselineStoreTest {

    private class FakeStorage(var data: BaselineData = BaselineData()) : BaselineStorage {
        override fun load(): BaselineData = data
        override fun save(data: BaselineData) {
            this.data = data
        }
    }

    private val pushups = CreditConfig.EXERCISE_PUSHUPS

    private fun store(coolingOffMs: Long = 1_000L) =
        BaselineStore(FakeStorage(), BaselineDefaults.rules, coolingOffMs)

    @Test
    fun unsetExerciseUsesTheDefault() {
        val s = store()

        assertEquals(10, s.maxFor(pushups, 0L))
        assertFalse(s.isSet(pushups, 0L))
    }

    @Test
    fun firstTimeValueAppliesImmediatelyEvenIfLowerThanDefault() {
        val s = store()

        s.setMax(pushups, 6, 0L)

        assertEquals(6, s.maxFor(pushups, 0L))
        assertTrue(s.isSet(pushups, 0L))
    }

    @Test
    fun valueBelowTheFloorIsRaisedToTheFloor() {
        val s = store()

        s.setMax(pushups, 1, 0L) // floor for push-ups is 3

        assertEquals(3, s.maxFor(pushups, 0L))
    }

    @Test
    fun valueAboveTheCeilingIsLowered() {
        val s = store()

        s.setMax(pushups, 9999, 0L) // ceiling is 300

        assertEquals(300, s.maxFor(pushups, 0L))
    }

    @Test
    fun raisingAppliesImmediately() {
        val s = store()
        s.setMax(pushups, 12, 0L)

        s.setMax(pushups, 20, 10L)

        assertEquals(20, s.maxFor(pushups, 10L))
    }

    @Test
    fun loweringWaitsForTheCoolingOff() {
        val s = store(coolingOffMs = 1_000L)
        s.setMax(pushups, 20, 0L)

        s.setMax(pushups, 8, 100L) // asked at t=100, due at t=1100

        assertEquals(20, s.maxFor(pushups, 100L))
        assertEquals(20, s.maxFor(pushups, 1_099L))
        assertEquals(8, s.maxFor(pushups, 1_100L))
    }

    @Test
    fun loweringIsImmediateWhenTheCoolingOffIsZero() {
        val s = store(coolingOffMs = 0L)
        s.setMax(pushups, 20, 0L)

        s.setMax(pushups, 8, 100L)

        assertEquals(8, s.maxFor(pushups, 100L))
    }

    @Test
    fun aVerifiedCountAboveTheMaxRaisesIt() {
        val s = store()
        s.setMax(pushups, 10, 0L)

        val raised = s.raiseFromPerformance(pushups, 15, 5L)

        assertTrue(raised)
        assertEquals(15, s.maxFor(pushups, 5L))
    }

    @Test
    fun aVerifiedCountBelowTheMaxChangesNothing() {
        val s = store()
        s.setMax(pushups, 10, 0L)

        val raised = s.raiseFromPerformance(pushups, 7, 5L)

        assertFalse(raised)
        assertEquals(10, s.maxFor(pushups, 5L))
    }

    @Test
    fun aVerifiedCountCancelsAPendingLowering() {
        val s = store(coolingOffMs = 1_000L)
        s.setMax(pushups, 20, 0L)
        s.setMax(pushups, 8, 10L)
        assertNotNull(s.pendingLowerFor(pushups, 10L))

        s.raiseFromPerformance(pushups, 25, 20L)

        assertNull(s.pendingLowerFor(pushups, 20L))
        assertEquals(25, s.maxFor(pushups, 5_000L))
    }

    @Test
    fun confirmedFlagIsRemembered() {
        val s = store()
        assertFalse(s.isConfirmed())

        s.confirm()

        assertTrue(s.isConfirmed())
    }
}
