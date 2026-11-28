package com.replock.app.personalization.domain

import com.replock.app.credits.domain.CreditConfig

class BaselineStore(
    private val storage: BaselineStorage,
    private val rules: Map<String, BaselineRule> = BaselineDefaults.rules,
    private val lowerCoolingOffMs: Long
) {

    fun maxFor(key: String, nowMs: Long): Int =
        loadCurrent(nowMs).max[key] ?: rule(key).default

    /** True if this exercise's max was set by the user (not just the default). */
    fun isSet(key: String, nowMs: Long): Boolean = key in loadCurrent(nowMs).max

    fun pendingLowerFor(key: String, nowMs: Long): PendingLower? =
        loadCurrent(nowMs).pendingLower[key]

    /** The user types in or adjusts a max. Clamped to the allowed range. */
    fun setMax(key: String, requested: Int, nowMs: Long) {
        val rule = rule(key)
        val value = requested.coerceIn(rule.min, rule.max)
        val data = loadCurrent(nowMs)
        val firstTime = key !in data.max
        val current = data.max[key] ?: rule.default

        if (value >= current || firstTime || lowerCoolingOffMs <= 0L) {
            storage.save(
                data.copy(
                    max = data.max + (key to value),
                    pendingLower = data.pendingLower - key
                )
            )
        } else {
            val due = data.pendingLower[key]?.dueMs ?: (nowMs + lowerCoolingOffMs)
            storage.save(
                data.copy(pendingLower = data.pendingLower + (key to PendingLower(value, due)))
            )
        }
    }

    /**
     * A verified count from a real session. If it beats the stored max, the max goes up.
     * Never lowers anything. Returns true if the max was raised.
     */
    fun raiseFromPerformance(key: String, achieved: Int, nowMs: Long): Boolean {
        val rule = rule(key)
        val value = achieved.coerceAtMost(rule.max)
        val data = loadCurrent(nowMs)
        val current = data.max[key] ?: rule.default
        if (value <= current) return false

        storage.save(
            data.copy(
                max = data.max + (key to value),
                pendingLower = data.pendingLower - key
            )
        )
        return true
    }

    fun isConfirmed(): Boolean = storage.load().confirmed

    fun confirm() {
        storage.save(storage.load().copy(confirmed = true))
    }

    private fun rule(key: String): BaselineRule = rules[key] ?: BaselineRule(10, 1, 500)

    /** Loads the data and applies any lowering whose wait is over. */
    private fun loadCurrent(nowMs: Long): BaselineData {
        val raw = storage.load()
        val due = raw.pendingLower.filterValues { it.dueMs <= nowMs }
        if (due.isEmpty()) return raw

        val applied = raw.copy(
            max = raw.max + due.mapValues { it.value.newMax },
            pendingLower = raw.pendingLower - due.keys
        )
        storage.save(applied)
        return applied
    }
}
