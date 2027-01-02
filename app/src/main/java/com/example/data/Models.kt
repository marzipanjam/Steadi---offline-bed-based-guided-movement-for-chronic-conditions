package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Modality(val label: String, val code: String) {
    YOGA("Yoga", "YOG"),
    PILATES("Pilates", "PIL"),
    MOBILITY("Mobility", "MOB"),
    STRETCH("Stretch", "STR"),
    BREATH("Breath", "BRH")
}

enum class Difficulty(val label: String, val level: Int) {
    FEATHER("Feather", 1),
    GENTLE("Gentle", 2),
    STEADY("Steady", 3)
}

enum class BodyZone(val id: String, val label: String, val shortLabel: String) {
    GENERAL("general", "General Stretch", "ALL"),
    HEAD("head", "Head", "HED"),
    JAW("jaw", "Jaw", "JAW"),
    NECK_SHOULDERS("neck_shoulders", "Neck & Shoulders", "NCK"),
    UPPER_BACK("upper_back", "Upper Back & Chest", "UBK"),
    ARMS_WRISTS("arms_wrists", "Arms & Wrists", "ARM"),
    CORE("core", "Core", "COR"),
    LOWER_BACK("lower_back", "Lower Back", "LBK"),
    HIPS_GLUTES("hips_glutes", "Hips & Glutes", "HIP"),
    LEGS_KNEES("legs_knees", "Legs & Knees", "LEG"),
    ANKLES_FEET("ankles_feet", "Ankles & Feet", "ANK");

    companion object {
        val limbZones: List<BodyZone> = listOf(ARMS_WRISTS, LEGS_KNEES, ANKLES_FEET)
        fun fromId(id: String): BodyZone? = entries.firstOrNull { it.id == id }
    }
}

enum class ZoneSelectionState {
    NEUTRAL,
    FOCUS,
    AVOID
}

enum class SessionStatus(val label: String) {
    COMPLETED("Completed"),
    EMERGENCY_STOPPED("Stopped Early"),
    MICRO_RESET("60s Reset"),
    BREATH_ONLY("Breath Pacer"),
    REST_DAY("Rest Day"),
    EXTERNAL_ACTIVITY("Outside Activity")
}

enum class NoiseMode(val label: String) {
    OFF("Off"),
    BROWN("Brown Noise"),
    PINK("Pink Noise"),
    GREEN("Green Noise")
}

enum class BreathCadence(
    val id: String,
    val label: String,
    val inhaleSec: Int,
    val holdInSec: Int,
    val exhaleSec: Int,
    val holdOutSec: Int,
    val description: String
) {
    GENTLE_4_6("gentle_4_6", "4-6 Gentle", 4, 0, 6, 0, "Longer exhale softens nervous system tension."),
    BOX_4_4("box_4_4", "4-4-4-4 Box", 4, 4, 4, 4, "Steady equal rhythm for grounding."),
    CALM_4_7_8("calm_4_7_8", "4-7-8 Calm", 4, 7, 8, 0, "Deep evening down-regulation."),
    EASY_3_3("easy_3_3", "3-3 Easy", 3, 0, 3, 0, "Low-effort cadence when air feels short.")
}

enum class RoutineOrigin(val label: String) {
    LOCAL("Local"),
    PT_PRESCRIBED("PT Prescribed"),
    COMMUNITY_SHARED("Shared")
}

enum class MovementPosture(
    val id: String,
    val label: String,
    val shortLabel: String,
    val promptAnswer: String,
    val description: String
) {
    BED_SUPINE(
        id = "bed_supine",
        label = "Bed / Supine Only",
        shortLabel = "BED",
        promptAnswer = "Staying in bed",
        description = "Zero transfers or orthostatic strain · Stay horizontal"
    ),
    WHEELCHAIR(
        id = "wheelchair",
        label = "Wheelchair Safe",
        shortLabel = "WHEELCHAIR",
        promptAnswer = "Wheelchair seated",
        description = "Seated with back & arm support · Zero lower-body load"
    ),
    CHAIR_SEATED(
        id = "chair_seated",
        label = "Chair Seated",
        shortLabel = "CHAIR",
        promptAnswer = "Chair seated",
        description = "Upright chair or armchair · Stable seated mobility"
    ),
    FLOOR_MAT(
        id = "floor_mat",
        label = "Floor Mat Accessible",
        shortLabel = "FLOOR MAT",
        promptAnswer = "Can reach floor & rise",
        description = "Able to reach the floor and rise safely · Mat unlocked"
    );

    companion object {
        fun fromId(id: String): MovementPosture? = entries.firstOrNull { it.id == id }
    }
}

data class SafetyFilters(
    val supineOnly: Boolean = false,
    val neckSafe: Boolean = false,
    val wristSafe: Boolean = false,
    val noTwist: Boolean = false,
    val migraineSafe: Boolean = false
) {
    val activeCount: Int
        get() = listOf(supineOnly, neckSafe, wristSafe, noTwist, migraineSafe).count { it }
}

data class RoutineStep(
    val exerciseId: Long,
    val durationSec: Int
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val modality: String,
    val difficulty: String,
    val minEnergy: Int,
    val targetZonesCsv: String,
    val avoidIfZonesCsv: String,
    val isSupineOnly: Boolean,
    val isNeckSafe: Boolean,
    val isWristSafe: Boolean,
    val isNoTwist: Boolean,
    val isBilateral: Boolean,
    val defaultSeconds: Int,
    val propTip: String,
    val flareMod: String,
    val prepCue: String,
    val coachingCue: String,
    val breathCue: String,
    val midCue: String,
    val exitCue: String,
    val isUserCreated: Boolean = false,
    val isMigraineSafe: Boolean = true,
    val energy1SwapTitle: String = "",
    val energy1DurationSec: Int = 0,
    val energy3DurationSec: Int = 0,
    val energy5DurationSec: Int = 0,
    val inhaleCue: String = "",
    val holdCue: String = "",
    val exhaleCue: String = "",
    val posturesCsv: String = "bed_supine"
) {
    val modalityEnum: Modality
        get() = Modality.entries.firstOrNull { it.name == modality } ?: Modality.STRETCH

    val difficultyEnum: Difficulty
        get() = Difficulty.entries.firstOrNull { it.name == difficulty } ?: Difficulty.GENTLE

    val targetZones: List<BodyZone>
        get() = targetZonesCsv.split(",").mapNotNull { BodyZone.fromId(it.trim()) }

    val avoidIfZones: List<BodyZone>
        get() = avoidIfZonesCsv.split(",").mapNotNull { BodyZone.fromId(it.trim()) }

    val supportedPostures: Set<MovementPosture>
        get() {
            val parsed = posturesCsv.split(",").mapNotNull { MovementPosture.fromId(it.trim()) }.toSet()
            if (parsed.isNotEmpty()) return parsed
            return if (isSupineOnly) {
                setOf(MovementPosture.BED_SUPINE)
            } else {
                setOf(MovementPosture.BED_SUPINE, MovementPosture.CHAIR_SEATED, MovementPosture.FLOOR_MAT)
            }
        }

    fun supportsPosture(posture: MovementPosture): Boolean = posture in supportedPostures

    fun matchesSafety(filters: SafetyFilters): Boolean {
        if (filters.supineOnly && !isSupineOnly) return false
        if (filters.neckSafe && !isNeckSafe) return false
        if (filters.wristSafe && !isWristSafe) return false
        if (filters.noTwist && !isNoTwist) return false
        if (filters.migraineSafe && !isMigraineSafe) return false
        return true
    }
}

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val targetEnergy: Int,
    val stepsEncoded: String, // "exerciseId:seconds|exerciseId:seconds"
    val propSummary: String,
    val isCurated: Boolean = false,
    val isFavorite: Boolean = false,
    val isMicroReset: Boolean = false,
    val originSource: String = RoutineOrigin.LOCAL.name,
    val prescriberHeader: String = "",
    val prescriberFooter: String = "",
    val flareGuidanceNote: String = "",
    val externalImportId: String = ""
) {
    val originEnum: RoutineOrigin
        get() = RoutineOrigin.entries.firstOrNull { it.name == originSource } ?: RoutineOrigin.LOCAL

    fun decodeSteps(): List<RoutineStep> {
        if (stepsEncoded.isBlank()) return emptyList()
        return stepsEncoded.split("|").mapNotNull { token ->
            val parts = token.split(":")
            if (parts.size == 2) {
                val exId = parts[0].toLongOrNull()
                val sec = parts[1].toIntOrNull()
                if (exId != null && sec != null && sec > 0) RoutineStep(exId, sec) else null
            } else null
        }
    }

    val totalSeconds: Int
        get() = decodeSteps().sumOf { it.durationSec }

    companion object {
        fun encodeSteps(steps: List<RoutineStep>): String =
            steps.joinToString("|") { "${it.exerciseId}:${it.durationSec}" }
    }
}

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val routineName: String,
    val routineId: Long? = null,
    val status: String,
    val batteryBefore: Int,
    val batteryAfter: Int? = null,
    val focusedZonesCsv: String = "",
    val completedSteps: Int = 0,
    val totalSteps: Int = 0,
    val durationSec: Int = 0,
    val stoppedExerciseId: Long? = null,
    val stoppedExerciseTitle: String? = null,
    val externalCategory: String? = null,
    val stairFlights: Int? = null,
    val tagsCsv: String = "",
    val note: String = "",
    val isFavorite: Boolean = false,
    val sessionUuid: String = java.util.UUID.randomUUID().toString()
) {
    val statusEnum: SessionStatus
        get() = SessionStatus.entries.firstOrNull { it.name == status } ?: SessionStatus.COMPLETED

    val tags: List<String>
        get() = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    val batteryDelta: Int?
        get() = batteryAfter?.let { it - batteryBefore }
}

@Entity(tableName = "custom_tags")
data class CustomTagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val category: String = "Symptom",
    val isPreset: Boolean = false,
    val useCount: Int = 0
)

@Entity(tableName = "pt_visits")
data class PtVisitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val providerName: String = "",
    val workedOnSummary: String = "",
    val workedOnZonesCsv: String = "",
    val notes: String = "",
    val batteryBefore: Int = 3,
    val batteryAfter: Int? = null,
    val exercisesAddedCount: Int = 0
) {
    val workedOnZones: List<BodyZone>
        get() = workedOnZonesCsv.split(",").mapNotNull { BodyZone.fromId(it.trim()) }
}
