package com.replock.app.blocker

import com.replock.app.blocker.domain.AppLimitsStorage
import com.replock.app.blocker.domain.AppLimitsStore
import com.replock.app.blocker.domain.AppUsage
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLimitsStoreTest {

    private class FakeStorage(var data: Map<String, AppUsage> = emptyMap()) : AppLimitsStorage {
        override fun load(): Map<String, AppUsage> = data
        override fun save(data: Map<String, AppUsage>) {
            this.data = data
        }
    }

    private val day1 = 0L
    private val day2 = 86_400_000L
    private val app = "com.example.insta"

    private fun store() = AppLimitsStore(FakeStorage())

    @Test
    fun anAppWithoutALimitUsesTheDefault() {
        assertEquals(1800, store().limitFor(app))
    }

    @Test
    fun limitIsClampedToTheAllowedRange() {
        val s = store()

        s.setLimit(app, 10)
        assertEquals(300, s.limitFor(app))

        s.setLimit(app, 999_999)
        assertEquals(14_400, s.limitFor(app))
    }

    @Test
    fun freeTimeIsUsedUpThenRunsOut() {
        val s = store()
        s.setLimit(app, 600)

        assertEquals(100, s.consumeFree(app, 100, day1))
        assertEquals(500, s.freeRemaining(app, day1))

        // Only 500 s were left, so only 500 s are covered by the free allowance.
        assertEquals(500, s.consumeFree(app, 700, day1))
        assertEquals(0, s.freeRemaining(app, day1))
        assertEquals(0, s.consumeFree(app, 50, day1))
    }

    @Test
    fun usageResetsOnANewDay() {
        val s = store()
        s.setLimit(app, 600)
        s.consumeFree(app, 600, day1)
        assertEquals(0, s.freeRemaining(app, day1))

        assertEquals(0, s.usedToday(app, day2))
        assertEquals(600, s.freeRemaining(app, day2))
        assertEquals(200, s.consumeFree(app, 200, day2))
    }

    @Test
    fun changingTheLimitKeepsTodaysUsage() {
        val s = store()
        s.setLimit(app, 600)
        s.consumeFree(app, 400, day1)

        s.setLimit(app, 900)

        assertEquals(400, s.usedToday(app, day1))
        assertEquals(500, s.freeRemaining(app, day1))
    }

    @Test
    fun eachAppHasItsOwnAllowance() {
        val s = store()
        s.setLimit("a", 600)
        s.setLimit("b", 900)

        s.consumeFree("a", 600, day1)

        assertEquals(0, s.freeRemaining("a", day1))
        assertEquals(900, s.freeRemaining("b", day1))
    }

    @Test
    fun consumingZeroOrNegativeDoesNothing() {
        val s = store()

        assertEquals(0, s.consumeFree(app, 0, day1))
        assertEquals(0, s.consumeFree(app, -5, day1))
        assertEquals(0, s.usedToday(app, day1))
    }
}
