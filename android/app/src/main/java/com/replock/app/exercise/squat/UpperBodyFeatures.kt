package com.replock.app.exercise.squat

data class UpperBodyFeatures(
    val hipY: Float,
    val shoulderY: Float,
    val torsoLength: Float,
    val isVisible: Boolean
) {
    companion object {
        val NOT_VISIBLE = UpperBodyFeatures(
            hipY = 0f,
            shoulderY = 0f,
            torsoLength = 0f,
            isVisible = false
        )
    }
}
