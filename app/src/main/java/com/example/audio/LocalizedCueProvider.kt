package com.example.audio

import com.example.data.BodyZone
import com.example.data.ExerciseEntity

/**
 * Pre-fork localization seam allowing regional / non-English forks to swap
 * UI safety labels, flare tags, and offline Piper TTS voices without altering
 * core pacing, Room schemas, or adding extra Gradle product flavors.
 */
interface LocalizedCueProvider {
    val localeTag: String

    fun safetyLabel(key: String): String

    fun zoneLabel(zone: BodyZone): String

    fun startCue(exercise: ExerciseEntity): String

    fun breathCadenceCue(exercise: ExerciseEntity, phase: String): String

    fun speak(text: String, flush: Boolean = true, ignoreTtsDisabled: Boolean = false)
}

/**
 * Default English (upstream) cue catalog — zero extra APK assets.
 */
object EnglishCueCatalog {
    fun safetyLabel(key: String): String = when (key) {
        "supine" -> "Supine Only"
        "neck" -> "Neck Safe"
        "wrist" -> "Wrist Safe"
        "no_twist" -> "No Twist"
        "migraine" -> "Migraine / Visual"
        else -> key
    }

    fun startCue(exercise: ExerciseEntity): String =
        "Starting ${exercise.title}. ${exercise.prepCue}"

    fun breathCadenceCue(exercise: ExerciseEntity, phase: String): String = when (phase) {
        "inhale" -> exercise.inhaleCue.ifBlank { "Breathe in gently through the nose." }
        "hold" -> exercise.holdCue.ifBlank { "Pause softly without straining." }
        "exhale" -> exercise.exhaleCue.ifBlank { "Exhale slowly and let tension soften." }
        else -> exercise.breathCue.ifBlank { "Keep your breath soft and steady." }
    }
}
