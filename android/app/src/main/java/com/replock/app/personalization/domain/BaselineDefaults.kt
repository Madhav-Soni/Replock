package com.replock.app.personalization.domain

import com.replock.app.credits.domain.CreditConfig

object BaselineConfig {
    const val LOWER_COOLING_OFF_MS = 0L
}

object BaselineDefaults {
    val rules: Map<String, BaselineRule> = mapOf(
        CreditConfig.EXERCISE_SQUATS to BaselineRule(default = 20, min = 5, max = 300),
        CreditConfig.EXERCISE_PUSHUPS to BaselineRule(default = 10, min = 3, max = 300),
        CreditConfig.EXERCISE_PLANK to BaselineRule(default = 30, min = 10, max = 1800),
        CreditConfig.EXERCISE_WALL_SIT to BaselineRule(default = 30, min = 10, max = 1800),
        CreditConfig.EXERCISE_LUNGES to BaselineRule(default = 16, min = 4, max = 300),
        CreditConfig.EXERCISE_JUMPING_JACKS to BaselineRule(default = 40, min = 10, max = 500)
    )
}
