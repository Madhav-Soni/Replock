package com.replock.app.exercise.squat

import com.replock.app.core.pose.CAMERA_FRAME_ASPECT
import com.replock.app.core.pose.LandmarkPoint
import kotlin.math.sqrt

object UpperBodyExtractor {

    private const val LEFT_SHOULDER = 11
    private const val RIGHT_SHOULDER = 12
    private const val LEFT_HIP = 23
    private const val RIGHT_HIP = 24

    /** Torso shorter than this (in frame heights) is treated as a bad detection. */
    private const val MIN_TORSO_LENGTH = 0.01f

    fun extract(landmarks: List<LandmarkPoint>, visibilityThreshold: Float): UpperBodyFeatures {
        if (landmarks.size <= RIGHT_HIP) return UpperBodyFeatures.NOT_VISIBLE

        val leftShoulder = landmarks[LEFT_SHOULDER]
        val rightShoulder = landmarks[RIGHT_SHOULDER]
        val leftHip = landmarks[LEFT_HIP]
        val rightHip = landmarks[RIGHT_HIP]

        val allVisible = leftShoulder.visibility >= visibilityThreshold &&
            rightShoulder.visibility >= visibilityThreshold &&
            leftHip.visibility >= visibilityThreshold &&
            rightHip.visibility >= visibilityThreshold
        if (!allVisible) return UpperBodyFeatures.NOT_VISIBLE

        val shoulderX = (leftShoulder.x + rightShoulder.x) / 2f
        val shoulderY = (leftShoulder.y + rightShoulder.y) / 2f
        val hipX = (leftHip.x + rightHip.x) / 2f
        val hipY = (leftHip.y + rightHip.y) / 2f

        val dx = (shoulderX - hipX) * CAMERA_FRAME_ASPECT
        val dy = shoulderY - hipY
        val torsoLength = sqrt(dx * dx + dy * dy)
        if (torsoLength < MIN_TORSO_LENGTH) return UpperBodyFeatures.NOT_VISIBLE

        return UpperBodyFeatures(
            hipY = hipY,
            shoulderY = shoulderY,
            torsoLength = torsoLength,
            isVisible = true
        )
    }
}
