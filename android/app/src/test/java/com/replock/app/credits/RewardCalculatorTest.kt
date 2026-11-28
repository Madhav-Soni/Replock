package com.replock.app.credits

import com.replock.app.credits.domain.RewardCalculator
import com.replock.app.credits.domain.RewardRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardCalculatorTest {

    @Test
    fun aMaxSetEarnsTheSameForEveryone() {
        // 20 squats at 30 s each, and 40 jumping jacks at 15 s each, are both a full 10 minutes.
        assertEquals(30, RewardCalculator.secondsPerUnit(isHold = false, baselineMax = 20))
        assertEquals(15, RewardCalculator.secondsPerUnit(isHold = false, baselineMax = 40))
        assertEquals(600, 20 * 30)
        assertEquals(600, 40 * 15)
    }

    @Test
    fun aLowerMaxPaysMoreForEachRep() {
        val weak = RewardCalculator.secondsPerUnit(isHold = false, baselineMax = 12)
        val strong = RewardCalculator.secondsPerUnit(isHold = false, baselineMax = 40)

        assertTrue(weak > strong)
    }

    @Test
    fun payPerRepIsCappedSoAClaimedLowMaxCannotCheat() {
        // A claimed max of 3 would be 200 s per rep without the cap.
        assertEquals(60, RewardCalculator.secondsPerUnit(isHold = false, baselineMax = 3))
    }

    @Test
    fun payPerRepHasAFloor() {
        assertEquals(5, RewardCalculator.secondsPerUnit(isHold = false, baselineMax = 500))
    }

    @Test
    fun holdsPayPerFiveSecondUnit() {
        // A 60 s plank is 12 units, so 50 s per unit and 600 s for the full max hold.
        assertEquals(50, RewardCalculator.secondsPerUnit(isHold = true, baselineMax = 60))
        // A 30 s hold would be 100 s per unit, capped at 60.
        assertEquals(60, RewardCalculator.secondsPerUnit(isHold = true, baselineMax = 30))
    }

    @Test
    fun customRulesAreRespected() {
        val rules = RewardRules(maxSetRewardSeconds = 300, minSecondsPerUnit = 2, maxSecondsPerUnit = 100)

        assertEquals(15, RewardCalculator.secondsPerUnit(isHold = false, baselineMax = 20, rules = rules))
    }
}
