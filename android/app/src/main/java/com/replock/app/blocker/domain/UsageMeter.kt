package com.replock.app.blocker.domain


class UsageMeter(
    private val maxGapMs: Long = 5_000L
) {
    private var lastUpdateMs: Long? = null
    private var pendingMs: Long = 0L

    val pendingSeconds: Int
        get() = (pendingMs / 1000L).toInt()

    /**
     * @param metering true while a blocked app is on screen and the screen is usable.
     * Time since the previous update is charged only if the previous update was metering.
     */
    fun update(nowMs: Long, metering: Boolean) {
        val last = lastUpdateMs
        if (last != null) {
            pendingMs += (nowMs - last).coerceIn(0L, maxGapMs)
        }
        lastUpdateMs = if (metering) nowMs else null
    }

    /** Removes and returns the whole seconds owed. The leftover fraction stays. */
    fun takeWholeSeconds(): Int {
        val seconds = pendingSeconds
        pendingMs -= seconds * 1000L
        return seconds
    }

    fun reset() {
        lastUpdateMs = null
        pendingMs = 0L
    }
}
