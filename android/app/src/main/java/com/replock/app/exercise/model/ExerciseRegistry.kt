package com.replock.app.exercise.model

import com.replock.app.exercise.pushup.PushUpDetector
import com.replock.app.exercise.plank.PlankDetector
import com.replock.app.exercise.wallsit.WallSitDetector
import com.replock.app.exercise.lunge.LungeDetector
import com.replock.app.exercise.jumpingjack.JumpingJackDetector

object ExerciseRegistry {

    fun create(type: ExerciseType): ExerciseDetector? = when (type) {
        ExerciseType.SQUATS -> null
        ExerciseType.PUSHUPS -> PushUpDetector()
        ExerciseType.PLANK -> PlankDetector()
        ExerciseType.WALL_SIT -> WallSitDetector()
        ExerciseType.LUNGES -> LungeDetector()
        ExerciseType.JUMPING_JACKS -> JumpingJackDetector()
    }
}
