package com.example.pacing

import com.example.data.ExerciseEntity
import kotlin.math.roundToInt

/**
 * Deterministic 3-gear Energy Scaling Engine (1 = Micro, 3 = Steady, 5 = Full).
 * Runs 100% locally with zero runtime AI or network dependencies.
 */
object EnergyScalingEngine {

    enum class EnergyGear(val level: Int, val label: String, val shortHint: String) {
        MICRO(1, "1 · Micro", "Softened & buffered"),
        STEADY(3, "3 · Steady", "Balanced pace"),
        FULL(5, "5 · Full", "Full duration");

        companion object {
            fun fromBattery(batteryLevel: Int): EnergyGear = when {
                batteryLevel <= 2 -> MICRO
                batteryLevel <= 4 -> STEADY
                else -> FULL
            }
        }
    }

    data class ScaledStep(
        val displayTitle: String,
        val durationSec: Int,
        val bufferRestSec: Int,
        val usedMicroSwap: Boolean
    )

    fun scaleStep(
        exercise: ExerciseEntity,
        baseDurationSec: Int,
        gear: EnergyGear,
        recoveryMultiplier: Float = 1.0f
    ): ScaledStep {
        val rawSec = when (gear) {
            EnergyGear.MICRO -> {
                if (exercise.energy1DurationSec > 0) exercise.energy1DurationSec
                else (baseDurationSec * 0.5f).roundToInt()
            }
            EnergyGear.STEADY -> {
                if (exercise.energy3DurationSec > 0) exercise.energy3DurationSec
                else (baseDurationSec * 0.75f).roundToInt()
            }
            EnergyGear.FULL -> {
                if (exercise.energy5DurationSec > 0) exercise.energy5DurationSec
                else baseDurationSec
            }
        }
        val adjusted = ((rawSec * recoveryMultiplier.coerceIn(0.6f, 1.15f)) / 5f).roundToInt() * 5
        val finalSec = adjusted.coerceIn(20, 240)
        val bufferSec = if (gear == EnergyGear.MICRO) 20 else 0
        val useSwap = gear == EnergyGear.MICRO && exercise.energy1SwapTitle.isNotBlank() &&
            !exercise.energy1SwapTitle.equals(exercise.title, ignoreCase = true)
        return ScaledStep(
            displayTitle = if (useSwap) exercise.energy1SwapTitle else exercise.title,
            durationSec = finalSec,
            bufferRestSec = bufferSec,
            usedMicroSwap = useSwap
        )
    }

    fun cadencePrompt(exercise: ExerciseEntity, gear: EnergyGear): String {
        val inhale = exercise.inhaleCue.ifBlank { "Breathe in gently." }
        val exhale = exercise.exhaleCue.ifBlank { "Exhale slowly and soften your jaw." }
        return if (gear == EnergyGear.MICRO) {
            "$inhale $exhale Rest whenever you wish."
        } else {
            val hold = exercise.holdCue.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
            "$inhale$hold $exhale"
        }
    }
}
