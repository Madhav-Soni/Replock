package com.replock.app.blocker.domain


data class BlockerConfig(
    /** How often the service re-checks while a blocked app is in front. */
    val tickMs: Long = 1_000L,

    /** Spend credits in batches of this many seconds, not on every tick. */
    val flushSeconds: Int = 10,

    /** Show a warning when this many seconds are left. */
    val warnSecondsLeft: Int = 30,

    /** A single time step is never charged for more than this (guards against long gaps). */
    val maxGapMs: Long = 5_000L,

    /**
     * How long removing an app from the blocklist takes to take effect.
     * 0 = immediate (testing only). RAISE THIS (e.g. 24 hours) before real use,
     * otherwise you can un-block an app the moment you run out of credits.
     */
    val removalCoolingOffMs: Long = 0L
)

/**
 * Counts how long a blocked app has been in use. Pure Kotlin, time is passed in.
 *
 * Call update(now, metering) on every check. Whole seconds owed are read with
 * pendingSeconds and removed with takeWholeSeconds(); the leftover fraction carries over.
 */
