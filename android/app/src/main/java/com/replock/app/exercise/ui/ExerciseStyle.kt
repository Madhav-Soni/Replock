package com.replock.app.exercise.ui

import androidx.compose.ui.graphics.Color
import com.replock.app.core.designsystem.Rl
import com.replock.app.exercise.model.ExerciseType

fun ExerciseType.accent(): Color = Rl.AccentText

fun ExerciseType.emoji(): String = when (this) {
    ExerciseType.SQUATS -> "\uD83E\uDDB5"
    ExerciseType.PUSHUPS -> "\uD83D\uDCAA"
    ExerciseType.PLANK -> "\uD83E\uDDD8"
    ExerciseType.WALL_SIT -> "\uD83E\uDE91"
    ExerciseType.LUNGES -> "\uD83C\uDFC3"
    ExerciseType.JUMPING_JACKS -> "\uD83E\uDD38"
}
