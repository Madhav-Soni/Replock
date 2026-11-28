package com.replock.app.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SessionStateMachineTest {

    private lateinit var sm: SessionStateMachine
    private val events = mutableListOf<SessionEvent>()

    private val ok = SessionSignals(bodyVisible = true, feedHealthy = true, phoneStill = true)
    private val noBody = ok.copy(bodyVisible = false)

    @Before
    fun setUp() {
        sm = SessionStateMachine(SessionConfig()) // 2 s hold, 5 s countdown, 1 s grace, 30 s pause timeout
        events.clear()
        sm.onEventListener = { events.add(it) }
    }

    /** Start at t=0, setup passes at t=2000, countdown finishes at t=7000. */
    private fun reachActive(): Long {
        sm.start(0L)
        sm.update(0L, ok)
        sm.update(2000L, ok)
        sm.update(7000L, ok)
        return 7000L
    }

    @Test
    fun startMovesToSetupCheck() {
        sm.start(0L)
        assertEquals(SessionPhase.SETUP_CHECK, sm.phase)
    }

    @Test
    fun setupNeedsContinuousHold() {
        sm.start(0L)
        sm.update(0L, ok)
        sm.update(1000L, ok)
        assertEquals(SessionPhase.SETUP_CHECK, sm.phase)

        // Losing the body resets the hold timer
        sm.update(1500L, noBody)
        sm.update(1600L, ok)
        sm.update(3500L, ok) // only 1900 ms since 1600
        assertEquals(SessionPhase.SETUP_CHECK, sm.phase)

        sm.update(3600L, ok) // 2000 ms
        assertEquals(SessionPhase.COUNTDOWN, sm.phase)
    }

    @Test
    fun countdownThenActiveFiresActivationOnce() {
        sm.start(0L)
        sm.update(0L, ok)
        sm.update(2000L, ok)
        assertEquals(SessionPhase.COUNTDOWN, sm.phase)

        sm.update(6999L, ok)
        assertEquals(SessionPhase.COUNTDOWN, sm.phase)

        sm.update(7000L, ok)
        assertEquals(SessionPhase.ACTIVE, sm.phase)
        assertEquals(1, events.count { it is SessionEvent.SessionActivated })
    }

    @Test
    fun problemDuringCountdownBeyondGraceReturnsToSetup() {
        sm.start(0L)
        sm.update(0L, ok)
        sm.update(2000L, ok)
        assertEquals(SessionPhase.COUNTDOWN, sm.phase)

        sm.update(2500L, noBody)
        sm.update(3400L, noBody) // 900 ms: still inside grace
        assertEquals(SessionPhase.COUNTDOWN, sm.phase)

        sm.update(3500L, noBody) // 1000 ms: grace over
        assertEquals(SessionPhase.SETUP_CHECK, sm.phase)
    }

    @Test
    fun briefFlickerDuringCountdownIsForgiven() {
        sm.start(0L)
        sm.update(0L, ok)
        sm.update(2000L, ok)

        sm.update(2500L, noBody)
        sm.update(2600L, ok) // recovered, grace timer cleared
        sm.update(7000L, ok)
        assertEquals(SessionPhase.ACTIVE, sm.phase)
    }

    @Test
    fun activePausesOnProblemAndResumes() {
        reachActive()

        sm.update(7100L, noBody)
        assertEquals(SessionPhase.PAUSED, sm.phase)
        assertEquals(SetupProblem.BODY_NOT_VISIBLE, sm.problem)

        sm.update(7200L, ok)
        assertEquals(SessionPhase.ACTIVE, sm.phase)
        // Resuming must not start a second session
        assertEquals(1, events.count { it is SessionEvent.SessionActivated })
    }

    @Test
    fun pauseTimeoutEndsSessionAsInterrupted() {
        reachActive()
        sm.update(7100L, noBody)

        sm.update(37099L, noBody) // 29999 ms paused
        assertEquals(SessionPhase.PAUSED, sm.phase)

        sm.update(37100L, noBody) // 30000 ms
        assertEquals(SessionPhase.ENDED, sm.phase)
        assertEquals(SessionEndReason.PAUSE_TIMEOUT, sm.endReason)

        val ended = events.filterIsInstance<SessionEvent.SessionEnded>().single()
        assertEquals(SessionEndReason.PAUSE_TIMEOUT, ended.reason)
        assertTrue(ended.hadActiveSession)
    }

    @Test
    fun userStopAfterActiveIsUserStopWithSession() {
        reachActive()
        sm.stop(8000L)

        assertEquals(SessionPhase.ENDED, sm.phase)
        val ended = events.filterIsInstance<SessionEvent.SessionEnded>().single()
        assertEquals(SessionEndReason.USER_STOP, ended.reason)
        assertTrue(ended.hadActiveSession)
    }

    @Test
    fun stopDuringSetupHasNoActiveSession() {
        sm.start(0L)
        sm.update(0L, ok)
        sm.stop(500L)

        assertEquals(SessionPhase.ENDED, sm.phase)
        val ended = events.filterIsInstance<SessionEvent.SessionEnded>().single()
        assertFalse(ended.hadActiveSession)
    }

    @Test
    fun interruptEndsALiveSessionAsInterrupted() {
        reachActive()
        sm.interrupt(8000L)

        assertEquals(SessionPhase.ENDED, sm.phase)
        assertEquals(SessionEndReason.INTERRUPTED, sm.endReason)
    }

    @Test
    fun interruptWhenIdleDoesNothing() {
        sm.interrupt(1000L)

        assertEquals(SessionPhase.IDLE, sm.phase)
        assertTrue(events.isEmpty())
    }

    @Test
    fun feedLostHasPriorityOverBodyNotVisible() {
        sm.start(0L)
        sm.update(0L, SessionSignals(bodyVisible = false, feedHealthy = false, phoneStill = true))
        assertEquals(SetupProblem.FEED_LOST, sm.problem)
    }

    @Test
    fun movingPhoneBlocksSetup() {
        sm.start(0L)
        val moving = SessionSignals(bodyVisible = true, feedHealthy = true, phoneStill = false)

        sm.update(0L, moving)
        sm.update(5000L, moving)

        assertEquals(SessionPhase.SETUP_CHECK, sm.phase)
        assertEquals(SetupProblem.PHONE_MOVING, sm.problem)
    }

    @Test
    fun canStartAgainAfterEndAndActivateAgain() {
        reachActive()
        sm.stop(8000L)
        assertEquals(SessionPhase.ENDED, sm.phase)

        sm.start(10_000L)
        assertEquals(SessionPhase.SETUP_CHECK, sm.phase)
        assertNull(sm.endReason)

        sm.update(10_000L, ok)
        sm.update(12_000L, ok)
        sm.update(17_000L, ok)
        assertEquals(SessionPhase.ACTIVE, sm.phase)
        assertEquals(2, events.count { it is SessionEvent.SessionActivated })
    }

    @Test
    fun resetReturnsToIdle() {
        reachActive()
        sm.reset(9000L)

        assertEquals(SessionPhase.IDLE, sm.phase)
        assertNull(sm.endReason)
    }

    @Test
    fun updateIsIgnoredWhenNotLive() {
        sm.update(0L, noBody)

        assertEquals(SessionPhase.IDLE, sm.phase)
        assertEquals(SetupProblem.NONE, sm.problem)
    }
}
