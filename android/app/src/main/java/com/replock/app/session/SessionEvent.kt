package com.replock.app.session

sealed interface SessionEvent {
    data class PhaseChanged(
        val from: SessionPhase,
        val to: SessionPhase,
        val atMs: Long
    ) : SessionEvent

    data object SessionActivated : SessionEvent

    data class SessionEnded(
        val reason: SessionEndReason,
        val hadActiveSession: Boolean
    ) : SessionEvent
}
