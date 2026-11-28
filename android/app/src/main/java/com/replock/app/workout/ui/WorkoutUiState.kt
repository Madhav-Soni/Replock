package com.replock.app.workout.ui

import com.replock.app.core.pose.LandmarkPoint
import com.replock.app.exercise.model.ExerciseType
import com.replock.app.exercise.model.RejectionReason
import com.replock.app.exercise.model.RepPhase
import com.replock.app.exercise.squat.SquatMode
import com.replock.app.session.SessionEndReason
import com.replock.app.session.SessionPhase
import com.replock.app.session.SetupProblem

data class WorkoutUiState(
    val repCount: Int = 0,
    val currentState: RepPhase = RepPhase.STANDING,
    val lastRejectionReason: RejectionReason = RejectionReason.NONE,
    val kneeAngle: Float = 0f,
    val hipAngle: Float = 0f,
    val fps: Int = 0,
    val isFullBodyVisible: Boolean = false,
    val landmarks: List<LandmarkPoint> = emptyList(),
    val errorMessage: String? = null,
    val creditBalanceSeconds: Int = 0,
    // Session lifecycle
    val sessionPhase: SessionPhase = SessionPhase.IDLE,
    val setupProblem: SetupProblem = SetupProblem.NONE,
    val countdownSecondsLeft: Int = 0,
    val sessionEarnedSeconds: Int = 0,
    val sessionEndReason: SessionEndReason? = null,
    val feedHealthy: Boolean = true,
    // Camera choice (remembered between launches)
    val useFrontCamera: Boolean = true,
    // Detection mode chosen for the running session, plus close-up debug values
    val squatMode: SquatMode = SquatMode.FULL_BODY,
    val dropRatio: Float = 0f,
    val torsoScale: Float = 1f,
    // Why the last rep was rejected, with the real numbers (null if not applicable)
    val rejectionDetail: String? = null,
    // Debug: best values reached since the session started
    val peakDrop: Float = 0f,
    val lowestKnee: Float = 180f,
    val trackingLostCount: Int = 0,
    // Which exercise is selected, and extra debug lines from its detector
    val selectedExercise: ExerciseType = ExerciseType.SQUATS,
    val exerciseDebug: String = "",
    // Label under the big number: "REPS", or "SECONDS" for a hold
    val countLabel: String = "REPS"
) {
    /** Screen stays on only while a session is live. */
    val keepScreenOn: Boolean get() = sessionPhase.isLive
}
