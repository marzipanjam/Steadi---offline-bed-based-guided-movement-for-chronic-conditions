package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.SteadiDarkMode
import com.example.ui.theme.SteadiThemeFamily
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.steadiDataStore: DataStore<Preferences> by preferencesDataStore(name = "steadi_prefs")

data class SteadiPreferences(
    val themeFamily: SteadiThemeFamily = SteadiThemeFamily.MONOCHROME,
    val darkMode: SteadiDarkMode = SteadiDarkMode.SYSTEM,
    val ttsEnabled: Boolean = true,
    val piperVoiceId: String = "alba",
    val ttsRate: Float = 0.88f,
    val ttsVolume: Float = 1.0f,
    val chimesEnabled: Boolean = true,
    val noiseMode: NoiseMode = NoiseMode.OFF,
    val noiseVolume: Float = 0.28f,
    val eyesClosedAutoDim: Boolean = false,
    val darkroomRedFilter: Boolean = false,
    val reducedMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val hideStairCounter: Boolean = false,
    val hiddenBodyZones: Set<BodyZone> = emptySet(),
    val pinnedRoutineId: Long = -1L,
    val defaultSupineOnly: Boolean = false,
    val defaultNeckSafe: Boolean = false,
    val defaultWristSafe: Boolean = false,
    val defaultNoTwist: Boolean = false,
    val defaultMigraineSafe: Boolean = false,
    val pinPtRoutinesOnHome: Boolean = false,
    val autoApplyRecoveryStepBack: Boolean = true,
    val somatrixAutoPrompt: Boolean = false,
    val simulatedTierOverride: String? = null,
    val storedLicenseKey: String = "",
    val preferredLocaleTag: String = "en",
    val nudgeEnabled: Boolean = false,
    val nudgeHour: Int = 9,
    val nudgeMinute: Int = 30,
    val movementPosture: MovementPosture = MovementPosture.BED_SUPINE
) {
    val defaultSafetyFilters: SafetyFilters
        get() = SafetyFilters(
            supineOnly = defaultSupineOnly,
            neckSafe = defaultNeckSafe,
            wristSafe = defaultWristSafe,
            noTwist = defaultNoTwist,
            migraineSafe = defaultMigraineSafe
        )
}

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_FAMILY = stringPreferencesKey("theme_family")
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val PIPER_VOICE_ID = stringPreferencesKey("piper_voice_id")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val TTS_VOLUME = floatPreferencesKey("tts_volume")
        val CHIMES_ENABLED = booleanPreferencesKey("chimes_enabled")
        val NOISE_MODE = stringPreferencesKey("noise_mode")
        val NOISE_VOLUME = floatPreferencesKey("noise_volume")
        val EYES_CLOSED_AUTO_DIM = booleanPreferencesKey("eyes_closed_auto_dim")
        val DARKROOM_RED_FILTER = booleanPreferencesKey("darkroom_red_filter")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HIDE_STAIR_COUNTER = booleanPreferencesKey("hide_stair_counter")
        val HIDDEN_BODY_ZONES = stringPreferencesKey("hidden_body_zones")
        val PINNED_ROUTINE_ID = longPreferencesKey("pinned_routine_id")
        val DEFAULT_SUPINE = booleanPreferencesKey("default_supine")
        val DEFAULT_NECK_SAFE = booleanPreferencesKey("default_neck_safe")
        val DEFAULT_WRIST_SAFE = booleanPreferencesKey("default_wrist_safe")
        val DEFAULT_NO_TWIST = booleanPreferencesKey("default_no_twist")
        val DEFAULT_MIGRAINE_SAFE = booleanPreferencesKey("default_migraine_safe")
        val PIN_PT_ROUTINES_HOME = booleanPreferencesKey("pin_pt_routines_home")
        val AUTO_RECOVERY_STEP_BACK = booleanPreferencesKey("auto_recovery_step_back")
        val SOMATRIX_AUTO_PROMPT = booleanPreferencesKey("somatrix_auto_prompt")
        val SIMULATED_TIER_OVERRIDE = stringPreferencesKey("simulated_tier_override")
        val STORED_LICENSE_KEY = stringPreferencesKey("stored_license_key")
        val PREFERRED_LOCALE_TAG = stringPreferencesKey("preferred_locale_tag")
        val NUDGE_ENABLED = booleanPreferencesKey("nudge_enabled")
        val NUDGE_HOUR = intPreferencesKey("nudge_hour")
        val NUDGE_MINUTE = intPreferencesKey("nudge_minute")
        val MOVEMENT_POSTURE = stringPreferencesKey("movement_posture")
    }

    val preferences: Flow<SteadiPreferences> = context.steadiDataStore.data.map { prefs ->
        SteadiPreferences(
            themeFamily = SteadiThemeFamily.entries.firstOrNull {
                it.name == prefs[Keys.THEME_FAMILY]
            } ?: SteadiThemeFamily.MONOCHROME,
            darkMode = SteadiDarkMode.entries.firstOrNull {
                it.name == prefs[Keys.DARK_MODE]
            } ?: SteadiDarkMode.SYSTEM,
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
            piperVoiceId = (prefs[Keys.PIPER_VOICE_ID] ?: "alba").let { if (it.equals("alan", ignoreCase = true)) "eoin" else it },
            ttsRate = prefs[Keys.TTS_RATE] ?: 0.88f,
            ttsVolume = (prefs[Keys.TTS_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            chimesEnabled = prefs[Keys.CHIMES_ENABLED] ?: true,
            noiseMode = NoiseMode.entries.firstOrNull {
                it.name == prefs[Keys.NOISE_MODE]
            } ?: NoiseMode.OFF,
            noiseVolume = prefs[Keys.NOISE_VOLUME] ?: 0.28f,
            eyesClosedAutoDim = prefs[Keys.EYES_CLOSED_AUTO_DIM] ?: false,
            darkroomRedFilter = prefs[Keys.DARKROOM_RED_FILTER] ?: false,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            hideStairCounter = prefs[Keys.HIDE_STAIR_COUNTER] ?: false,
            hiddenBodyZones = (prefs[Keys.HIDDEN_BODY_ZONES] ?: "")
                .split(",")
                .mapNotNull { BodyZone.fromId(it.trim()) }
                .filter { it in BodyZone.limbZones }
                .toSet(),
            pinnedRoutineId = prefs[Keys.PINNED_ROUTINE_ID] ?: -1L,
            defaultSupineOnly = prefs[Keys.DEFAULT_SUPINE] ?: false,
            defaultNeckSafe = prefs[Keys.DEFAULT_NECK_SAFE] ?: false,
            defaultWristSafe = prefs[Keys.DEFAULT_WRIST_SAFE] ?: false,
            defaultNoTwist = prefs[Keys.DEFAULT_NO_TWIST] ?: false,
            defaultMigraineSafe = prefs[Keys.DEFAULT_MIGRAINE_SAFE] ?: false,
            pinPtRoutinesOnHome = prefs[Keys.PIN_PT_ROUTINES_HOME] ?: false,
            autoApplyRecoveryStepBack = prefs[Keys.AUTO_RECOVERY_STEP_BACK] ?: true,
            somatrixAutoPrompt = prefs[Keys.SOMATRIX_AUTO_PROMPT] ?: false,
            simulatedTierOverride = prefs[Keys.SIMULATED_TIER_OVERRIDE]?.takeIf { it.isNotBlank() },
            storedLicenseKey = prefs[Keys.STORED_LICENSE_KEY] ?: "",
            preferredLocaleTag = prefs[Keys.PREFERRED_LOCALE_TAG]?.ifBlank { "en" } ?: "en",
            nudgeEnabled = prefs[Keys.NUDGE_ENABLED] ?: false,
            nudgeHour = prefs[Keys.NUDGE_HOUR] ?: 9,
            nudgeMinute = prefs[Keys.NUDGE_MINUTE] ?: 30,
            movementPosture = MovementPosture.fromId(prefs[Keys.MOVEMENT_POSTURE] ?: "") ?: MovementPosture.BED_SUPINE
        )
    }

    suspend fun setThemeFamily(family: SteadiThemeFamily) =
        context.steadiDataStore.edit { it[Keys.THEME_FAMILY] = family.name }

    suspend fun setDarkMode(mode: SteadiDarkMode) =
        context.steadiDataStore.edit { it[Keys.DARK_MODE] = mode.name }

    suspend fun setTtsEnabled(enabled: Boolean) =
        context.steadiDataStore.edit { it[Keys.TTS_ENABLED] = enabled }

    suspend fun setPiperVoiceId(id: String) =
        context.steadiDataStore.edit { it[Keys.PIPER_VOICE_ID] = id }

    suspend fun setTtsRate(rate: Float) =
        context.steadiDataStore.edit { it[Keys.TTS_RATE] = rate.coerceIn(0.5f, 1.5f) }

    suspend fun setTtsVolume(volume: Float) =
        context.steadiDataStore.edit { it[Keys.TTS_VOLUME] = volume.coerceIn(0f, 1f) }

    suspend fun setChimesEnabled(enabled: Boolean) =
        context.steadiDataStore.edit { it[Keys.CHIMES_ENABLED] = enabled }

    suspend fun setNoiseMode(mode: NoiseMode) =
        context.steadiDataStore.edit { it[Keys.NOISE_MODE] = mode.name }

    suspend fun setNoiseVolume(volume: Float) =
        context.steadiDataStore.edit { it[Keys.NOISE_VOLUME] = volume.coerceIn(0.05f, 0.8f) }

    suspend fun setEyesClosedAutoDim(enabled: Boolean) =
        context.steadiDataStore.edit { it[Keys.EYES_CLOSED_AUTO_DIM] = enabled }

    suspend fun setDarkroomRedFilter(enabled: Boolean) =
        context.steadiDataStore.edit { it[Keys.DARKROOM_RED_FILTER] = enabled }

    suspend fun setReducedMotion(enabled: Boolean) =
        context.steadiDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }

    suspend fun setHapticsEnabled(enabled: Boolean) =
        context.steadiDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }

    suspend fun setHideStairCounter(hidden: Boolean) =
        context.steadiDataStore.edit { it[Keys.HIDE_STAIR_COUNTER] = hidden }

    suspend fun setHiddenBodyZones(zones: Set<BodyZone>) =
        context.steadiDataStore.edit {
            it[Keys.HIDDEN_BODY_ZONES] = zones
                .filter { z -> z in BodyZone.limbZones }
                .joinToString(",") { z -> z.id }
        }

    suspend fun setPinnedRoutineId(id: Long) =
        context.steadiDataStore.edit { it[Keys.PINNED_ROUTINE_ID] = id }

    suspend fun setDefaultSafety(filters: SafetyFilters) =
        context.steadiDataStore.edit {
            it[Keys.DEFAULT_SUPINE] = filters.supineOnly
            it[Keys.DEFAULT_NECK_SAFE] = filters.neckSafe
            it[Keys.DEFAULT_WRIST_SAFE] = filters.wristSafe
            it[Keys.DEFAULT_NO_TWIST] = filters.noTwist
            it[Keys.DEFAULT_MIGRAINE_SAFE] = filters.migraineSafe
        }

    suspend fun setPinPtRoutinesOnHome(pinned: Boolean) =
        context.steadiDataStore.edit { it[Keys.PIN_PT_ROUTINES_HOME] = pinned }

    suspend fun setAutoApplyRecoveryStepBack(enabled: Boolean) =
        context.steadiDataStore.edit { it[Keys.AUTO_RECOVERY_STEP_BACK] = enabled }

    suspend fun setSomatrixAutoPrompt(enabled: Boolean) =
        context.steadiDataStore.edit { it[Keys.SOMATRIX_AUTO_PROMPT] = enabled }

    suspend fun setSimulatedTierOverride(tierName: String?) =
        context.steadiDataStore.edit {
            if (tierName.isNullOrBlank()) it.remove(Keys.SIMULATED_TIER_OVERRIDE)
            else it[Keys.SIMULATED_TIER_OVERRIDE] = tierName
        }

    suspend fun setStoredLicenseKey(key: String) =
        context.steadiDataStore.edit { it[Keys.STORED_LICENSE_KEY] = key.trim().uppercase() }

    suspend fun setPreferredLocaleTag(localeTag: String) =
        context.steadiDataStore.edit { it[Keys.PREFERRED_LOCALE_TAG] = localeTag.ifBlank { "en" } }

    suspend fun setNudgeSchedule(enabled: Boolean, hour: Int, minute: Int) =
        context.steadiDataStore.edit {
            it[Keys.NUDGE_ENABLED] = enabled
            it[Keys.NUDGE_HOUR] = hour.coerceIn(0, 23)
            it[Keys.NUDGE_MINUTE] = minute.coerceIn(0, 59)
        }

    suspend fun setMovementPosture(posture: MovementPosture) =
        context.steadiDataStore.edit {
            it[Keys.MOVEMENT_POSTURE] = posture.id
        }
}
