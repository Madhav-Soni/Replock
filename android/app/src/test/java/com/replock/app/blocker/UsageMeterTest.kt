package com.replock.app.blocker

import com.replock.app.blocker.domain.UsageMeter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageMeterTest {

    @Test
    fun accruesWhileMetering() {
        val meter = UsageMeter(maxGapMs = 5_000L)
        meter.update(0L, true)
        meter.update(1_000L, true)
        meter.update(2_000L, true)

        assertEquals(2, meter.pendingSeconds)
    }

    @Test
    fun nothingAccruesBeforeMeteringStarts() {
        val meter = UsageMeter()
        meter.update(0L, false)
        meter.update(10_000L, false)

        assertEquals(0, meter.pendingSeconds)
    }

    @Test
    fun finalSliceIsChargedThenAccrualStops() {
        val meter = UsageMeter()
        meter.update(0L, true)
        meter.update(1_500L, false) // left the app: the last 1.5 s still counts

        assertEquals(1, meter.pendingSeconds)

        meter.update(4_000L, false) // not metering: nothing more is charged
        assertEquals(1, meter.pendingSeconds)
    }

    @Test
    fun takeKeepsTheFractionalRemainder() {
        val meter = UsageMeter()
        meter.update(0L, true)
        meter.update(1_500L, false)

        assertEquals(1, meter.takeWholeSeconds())
        assertEquals(0, meter.pendingSeconds)

        // The leftover 500 ms carries into the next stretch of use
        meter.update(10_000L, true)
        meter.update(10_500L, true)
        assertEquals(1, meter.pendingSeconds)
    }

    @Test
    fun longGapIsCapped() {
        val meter = UsageMeter(maxGapMs = 5_000L)
        meter.update(0L, true)
        meter.update(60_000L, true) // e.g. the service was frozen for a minute

        assertEquals(5, meter.pendingSeconds)
    }

    @Test
    fun backwardsTimeNeverChargesNegative() {
        val meter = UsageMeter()
        meter.update(5_000L, true)
        meter.update(1_000L, true)

        assertEquals(0, meter.pendingSeconds)
    }
}
