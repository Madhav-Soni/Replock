package com.replock.app.exercise.model

enum class ExerciseType(
    val label: String,
    val creditKey: String,
    val isHold: Boolean = false
) {
    SQUATS("Squats", "squats"),
    PUSHUPS("Push-ups", "pushups"),
    PLANK("Plank", "plank", isHold = true),
    WALL_SIT("Wall sit", "wallsit", isHold = true),
    LUNGES("Lunges", "lunges"),
    JUMPING_JACKS("Jumping jacks", "jumpingjacks")
}
