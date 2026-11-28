package com.replock.app.session

enum class SessionPhase {
    IDLE,
    SETUP_CHECK,
    COUNTDOWN,
    ACTIVE,
    PAUSED,
    ENDED;

    val isLive: Boolean get() = this != IDLE && this != ENDED
}
