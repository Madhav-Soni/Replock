package com.replock.app.credits.domain

import kotlin.math.roundToInt

object RewardCalculator {

    /**
     * @param isHold true for holds, where [baselineMax] is in seconds
     * @param baselineMax the user's max: reps, or seconds for a hold
     */
    fun secondsPerUnit(
        isHold: Boolean,
        baselineMax: Int,
        rules: RewardRules = RewardRules()
    ): Int {
        val units = if (isHold) {
            maxOf(1, baselineMax / rules.holdUnitSeconds)
        } else {
            maxOf(1, baselineMax)
        }
        val raw = (rules.maxSetRewardSeconds.toFloat() / units).roundToInt()
        return raw.coerceIn(rules.minSecondsPerUnit, rules.maxSecondsPerUnit)
    }
}
