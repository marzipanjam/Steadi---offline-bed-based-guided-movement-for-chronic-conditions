package com.example.pacing

import com.example.data.SessionStatus
import com.example.data.WorkoutSessionEntity
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Deterministic 48-hour post-Emergency-Stop step-back guard and gentle micro-cycle taper helper.
 * Honoring an early stop never breaks streaks or penalizes the user.
 */
data class RecoveryGuardState(
    val isActive: Boolean = false,
    val hoursRemaining: Int = 0,
    val lastStoppedTitle: String? = null,
    val recommendedMultiplier: Float = 1.0f,
    val stepBackAppliedMessage: String = ""
)

object RecoveryGuardEngine {
    const val WINDOW_MS: Long = 48L * 60L * 60L * 1000L
    const val STEP_BACK_MULTIPLIER: Float = 0.80f

    fun evaluate(
        sessions: List<WorkoutSessionEntity>,
        nowMs: Long = System.currentTimeMillis()
    ): RecoveryGuardState {
        val recentStop = sessions
            .filter { it.statusEnum == SessionStatus.EMERGENCY_STOPPED && it.timestampMs <= nowMs }
            .maxByOrNull { it.timestampMs }
            ?: return RecoveryGuardState()

        val elapsedMs = nowMs - recentStop.timestampMs
        if (elapsedMs >= WINDOW_MS) return RecoveryGuardState()

        val remainingHours = ceil((WINDOW_MS - elapsedMs) / (60.0 * 60.0 * 1000.0)).toInt().coerceIn(1, 48)
        return RecoveryGuardState(
            isActive = true,
            hoursRemaining = remainingHours,
            lastStoppedTitle = recentStop.stoppedExerciseTitle ?: recentStop.routineName,
            recommendedMultiplier = STEP_BACK_MULTIPLIER,
            stepBackAppliedMessage = "48h Recovery Step-Back active (−20% pacing for the next ${remainingHours}h · zero streak penalty)."
        )
    }

    /**
     * Deterministic micro-cycle taper suggestion (+5% gentle step-up only after clean steady sessions,
     * capped to keep pacing safe).
     */
    fun nextTaperMultiplier(recentCompletedCount: Int, isRecoveryActive: Boolean): Float {
        if (isRecoveryActive) return STEP_BACK_MULTIPLIER
        return when {
            recentCompletedCount >= 6 -> 1.10f
            recentCompletedCount >= 3 -> 1.05f
            else -> 1.00f
        }
    }

    fun applyStepBack(seconds: Int, multiplier: Float): Int =
        (((seconds * multiplier.coerceIn(0.6f, 1.15f)) / 5f).roundToInt() * 5).coerceIn(20, 240)
}
