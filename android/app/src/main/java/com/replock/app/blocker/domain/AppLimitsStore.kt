package com.replock.app.blocker.domain


class AppLimitsStore(
    private val storage: AppLimitsStorage,
    val defaultLimitSeconds: Int = 1800,
    val minLimitSeconds: Int = 300,
    val maxLimitSeconds: Int = 14_400
) {

    fun limitFor(packageName: String): Int =
        storage.load()[packageName]?.limitSeconds ?: defaultLimitSeconds

    fun setLimit(packageName: String, seconds: Int) {
        val limit = seconds.coerceIn(minLimitSeconds, maxLimitSeconds)
        val data = storage.load()
        val existing = data[packageName]
        storage.save(data + (packageName to (existing?.copy(limitSeconds = limit) ?: AppUsage(limit, 0, 0L))))
    }

    fun usedToday(packageName: String, dayStartMs: Long): Int {
        val entry = storage.load()[packageName] ?: return 0
        return if (entry.dayStartMs == dayStartMs) entry.usedSeconds else 0
    }

    fun freeRemaining(packageName: String, dayStartMs: Long): Int =
        maxOf(0, limitFor(packageName) - usedToday(packageName, dayStartMs))

    /**
     * Uses up to [wantedSeconds] of the app's free time today.
     * @return how many seconds the free allowance covered (0 if it is already used up)
     */
    fun consumeFree(packageName: String, wantedSeconds: Int, dayStartMs: Long): Int {
        if (wantedSeconds <= 0) return 0

        val data = storage.load()
        val entry = data[packageName] ?: AppUsage(defaultLimitSeconds, 0, dayStartMs)
        val usedBefore = if (entry.dayStartMs == dayStartMs) entry.usedSeconds else 0
        val free = maxOf(0, entry.limitSeconds - usedBefore)
        val covered = minOf(wantedSeconds, free)

        storage.save(
            data + (packageName to entry.copy(usedSeconds = usedBefore + covered, dayStartMs = dayStartMs))
        )
        return covered
    }
}
