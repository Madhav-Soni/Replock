package com.replock.app.session

import com.replock.app.core.pose.LandmarkPoint
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedMonitorTest {

    private fun pose(x: Float = 0.5f): List<LandmarkPoint> =
        List(33) { LandmarkPoint(x = x, y = 0.5f) }

    @Test
    fun healthyRightAfterReset() {
        val monitor = FeedMonitor(SessionConfig())
        monitor.reset(1000L)
        assertTrue(monitor.isHealthy(1000L))
    }

    @Test
    fun staleAfterTimeout() {
        val monitor = FeedMonitor(SessionConfig()) // 2000 ms stale timeout
        monitor.reset(0L)
        monitor.onFrame(100L, pose())

        assertTrue(monitor.isHealthy(2100L))
        assertFalse(monitor.isHealthy(2101L))
    }

    @Test
    fun frozenAfterIdenticalFrames() {
        val monitor = FeedMonitor(SessionConfig(frozenFrameCount = 5))
        monitor.reset(0L)

        for (i in 1..5) monitor.onFrame(i * 100L, pose())
        assertTrue(monitor.isHealthy(500L)) // 4 identical repeats so far

        monitor.onFrame(600L, pose())
        assertFalse(monitor.isHealthy(600L)) // 5 identical repeats
    }

    @Test
    fun movingLandmarksAreNeverFrozen() {
        val monitor = FeedMonitor(SessionConfig(frozenFrameCount = 5))
        monitor.reset(0L)

        for (i in 1..50) {
            monitor.onFrame(i * 100L, pose(if (i % 2 == 0) 0.5f else 0.51f))
        }
        assertTrue(monitor.isHealthy(5000L))
    }

    @Test
    fun emptyResultClearsFrozenCounter() {
        val monitor = FeedMonitor(SessionConfig(frozenFrameCount = 5))
        monitor.reset(0L)

        for (i in 1..5) monitor.onFrame(i * 100L, pose())
        monitor.onFrame(600L, emptyList()) // person left, feed still alive
        monitor.onFrame(700L, pose())
        monitor.onFrame(800L, pose())

        assertTrue(monitor.isHealthy(800L))
    }
}
