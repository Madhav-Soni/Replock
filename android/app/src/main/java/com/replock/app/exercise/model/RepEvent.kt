package com.replock.app.exercise.model

sealed interface RepEvent {
    data class RepValidated(val repCount: Int) : RepEvent
    data class RepRejected(val reason: RejectionReason) : RepEvent
    data object TrackingLost : RepEvent
    data object TrackingRegained : RepEvent
    data class StateChanged(val oldState: RepPhase, val newState: RepPhase) : RepEvent
}
