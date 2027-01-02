package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlin.math.abs

class SteadiRepository(
    private val db: SteadiDatabase
) {
    val exercises: Flow<List<ExerciseEntity>> = db.exerciseDao().observeAll()
    val routines: Flow<List<RoutineEntity>> = db.routineDao().observeAll()
    val sessions: Flow<List<WorkoutSessionEntity>> = db.sessionDao().observeAll()
    val tags: Flow<List<CustomTagEntity>> = db.tagDao().observeAll()
    val ptVisits: Flow<List<PtVisitEntity>> = db.ptVisitDao().observeAll()

    suspend fun ensureSeeded() = db.ensureSeeded()

    suspend fun saveExercise(exercise: ExerciseEntity): Long {
        return if (exercise.id == 0L) {
            db.exerciseDao().insert(exercise)
        } else {
            db.exerciseDao().update(exercise)
            exercise.id
        }
    }

    suspend fun deleteExercise(exercise: ExerciseEntity) = db.exerciseDao().delete(exercise)

    suspend fun saveRoutine(routine: RoutineEntity): Long {
        return if (routine.id == 0L) {
            db.routineDao().insert(routine)
        } else {
            db.routineDao().update(routine)
            routine.id
        }
    }

    suspend fun deleteRoutine(routine: RoutineEntity) = db.routineDao().delete(routine)

    suspend fun toggleRoutineFavorite(routine: RoutineEntity) {
        db.routineDao().update(routine.copy(isFavorite = !routine.isFavorite))
    }

    suspend fun saveSession(session: WorkoutSessionEntity): Long {
        val insertedId = db.sessionDao().insert(session)
        session.tags.forEach { tagLabel ->
            val existing = db.tagDao().findByLabel(tagLabel)
            if (existing == null) {
                db.tagDao().insert(CustomTagEntity(label = tagLabel, category = "Custom", isPreset = false, useCount = 1))
            } else {
                db.tagDao().incrementUsage(tagLabel)
            }
        }
        return insertedId
    }

    suspend fun updateSession(session: WorkoutSessionEntity) = db.sessionDao().update(session)

    suspend fun deleteSession(session: WorkoutSessionEntity) = db.sessionDao().delete(session)

    suspend fun restoreSession(session: WorkoutSessionEntity) = db.sessionDao().insert(session.copy(id = 0))

    suspend fun toggleSessionFavorite(session: WorkoutSessionEntity) {
        db.sessionDao().update(session.copy(isFavorite = !session.isFavorite))
    }

    suspend fun addCustomTag(label: String, category: String = "Custom") {
        val cleaned = label.trim()
        if (cleaned.isEmpty()) return
        val existing = db.tagDao().findByLabel(cleaned)
        if (existing == null) {
            db.tagDao().insert(CustomTagEntity(label = cleaned, category = category, isPreset = false, useCount = 0))
        }
    }

    suspend fun deleteTag(tag: CustomTagEntity) = db.tagDao().delete(tag)

    suspend fun savePtVisit(visit: PtVisitEntity): Long = db.ptVisitDao().insert(visit)

    suspend fun deletePtVisit(visit: PtVisitEntity) = db.ptVisitDao().delete(visit)

    suspend fun incrementPtVisitExercises(visitId: Long) = db.ptVisitDao().incrementExercisesAdded(visitId)

    suspend fun getAllSessionsOnce(): List<WorkoutSessionEntity> = db.sessionDao().getAllOnce()
    suspend fun getAllExercisesOnce(): List<ExerciseEntity> = db.exerciseDao().getAllOnce()
    suspend fun getAllRoutinesOnce(): List<RoutineEntity> = db.routineDao().getAllOnce()
    suspend fun getAllTagsOnce(): List<CustomTagEntity> = db.tagDao().getAllOnce()
    suspend fun getAllPtVisitsOnce(): List<PtVisitEntity> = db.ptVisitDao().getAllOnce()
    suspend fun findRoutineByImportId(importId: String): RoutineEntity? =
        db.routineDao().findByExternalImportId(importId)
    suspend fun findExerciseByTitle(title: String): ExerciseEntity? =
        db.exerciseDao().findByTitle(title)
    suspend fun insertTagIgnore(tag: CustomTagEntity) = db.tagDao().insert(tag)

    /**
     * Generates a safe, energy-calibrated bed routine honoring:
     * - 5-point battery energy cap
     * - Focused zones (or General Stretch)
     * - Avoided flare zones
     * - E1 clinical safety filters
     * - Requested duration budget
     */
    /**
     * Generates a safe, energy-calibrated routine honoring:
     * - Movement posture (Bed, Wheelchair, Chair Seated, Floor Mat)
     * - 5-point battery energy cap
     * - Focused zones (or General Stretch)
     * - Avoided flare zones
     * - Clinical safety filters
     * - Requested duration budget
     */
    fun generateTailoredRoutine(
        allExercises: List<ExerciseEntity>,
        batteryLevel: Int,
        zoneStates: Map<BodyZone, ZoneSelectionState>,
        safetyFilters: SafetyFilters,
        targetMinutes: Int,
        movementPosture: MovementPosture = MovementPosture.BED_SUPINE
    ): Pair<RoutineEntity, List<ExerciseEntity>> {
        val focusZones = zoneStates.filterValues { it == ZoneSelectionState.FOCUS }.keys
            .filter { it != BodyZone.GENERAL }
            .toSet()
        val avoidZones = zoneStates.filterValues { it == ZoneSelectionState.AVOID }.keys
            .filter { it != BodyZone.GENERAL }
            .toSet()

        val targetSeconds = targetMinutes.coerceIn(1, 25) * 60

        // Step 1: Hard filter by posture capability, safety toggles and avoid zones
        var pool = allExercises.filter { ex ->
            ex.supportsPosture(movementPosture) &&
                ex.matchesSafety(safetyFilters) &&
                ex.avoidIfZones.none { it in avoidZones }
        }

        // If user filters are super strict, fall back gracefully to posture + safety-only
        if (pool.size < 2) {
            pool = allExercises.filter { it.supportsPosture(movementPosture) && it.matchesSafety(safetyFilters) }
        }
        if (pool.size < 2) {
            pool = allExercises.filter { it.supportsPosture(movementPosture) }
        }
        if (pool.isEmpty()) {
            pool = allExercises.filter { it.minEnergy == 1 }
        }

        // Step 2: Energy-aware pool (allow slightly higher only if needed)
        val energyPool = pool.filter { it.minEnergy <= batteryLevel.coerceIn(1, 5) }
        val activePool = if (energyPool.size >= 3) energyPool else pool

        // Step 3: Score by focus zone match, gentle breathing intro, and energy fit
        val scored = activePool.sortedByDescending { ex ->
            var score = 0
            if (focusZones.isEmpty()) {
                if (BodyZone.GENERAL in ex.targetZones) score += 6
            } else {
                score += ex.targetZones.count { it in focusZones } * 12
            }
            if (ex.modalityEnum == Modality.BREATH && batteryLevel <= 2) score += 5
            score -= abs(ex.minEnergy - batteryLevel.coerceAtMost(ex.minEnergy + 1))
            score
        }

        // Step 4: Select focus-matched moves up to target duration
        val picked = mutableListOf<ExerciseEntity>()
        val introBreath = scored.firstOrNull { it.modalityEnum == Modality.BREATH && it.minEnergy == 1 }
            ?: scored.firstOrNull { it.modalityEnum == Modality.BREATH }
        if (introBreath != null && targetSeconds >= 120) {
            picked.add(introBreath)
        }

        var accumulated = picked.sumOf { it.defaultSeconds }
        for (ex in scored) {
            if (picked.any { it.id == ex.id }) continue
            if (accumulated >= targetSeconds && picked.size >= 2) break
            picked.add(ex)
            accumulated += ex.defaultSeconds
        }

        if (picked.isEmpty() && allExercises.isNotEmpty()) {
            picked.add(allExercises.minByOrNull { it.minEnergy } ?: allExercises.first())
        }

        // Step 5: Graduate effort — ease in (gentlest first), build to peak, then finish with calm cooldown
        fun difficultyRank(ex: ExerciseEntity): Int = when (ex.difficultyEnum) {
            Difficulty.FEATHER -> 0
            Difficulty.GENTLE -> 1
            Difficulty.STEADY -> 2
        }

        fun effortSortKey(ex: ExerciseEntity): List<Int> = listOf(
            ex.minEnergy,
            difficultyRank(ex),
            if (ex.isNoTwist) 0 else 1,
            if (ex.isSupineOnly) 0 else 1,
            if (ex.modalityEnum == Modality.BREATH) 0 else 1
        )

        val effortlessComparator = compareBy<ExerciseEntity>(
            { effortSortKey(it)[0] },
            { effortSortKey(it)[1] },
            { effortSortKey(it)[2] },
            { effortSortKey(it)[3] },
            { effortSortKey(it)[4] }
        )

        val chosen = if (picked.size <= 2) {
            picked.sortedWith(effortlessComparator)
        } else {
            val cooldownTitles = setOf(
                "Progressive Body Melt",
                "Supine Constructive Rest",
                "Wall-Free Legs Up Pillow",
                "Sigh of Relief Breathing",
                "4-6 Extended Exhale",
                "Belly Hand Breathing",
                "Floor Supine 90-90 Rest",
                "Wheelchair Diaphragmatic Breath"
            )
            // Reserve one gentlest restorative move as the calm cooldown at the end
            val sortedAscending = picked.sortedWith(effortlessComparator)
            val cooldown = sortedAscending
                .drop(1) // keep the easiest/gentlest move as the opening ease-in
                .filter { it.minEnergy <= 1 && it.difficultyEnum == Difficulty.FEATHER }
                .firstOrNull { it.title in cooldownTitles }
                ?: sortedAscending
                    .drop(1)
                    .firstOrNull { it.minEnergy <= 1 && it.modalityEnum == Modality.BREATH }
                ?: sortedAscending
                    .drop(1)
                    .firstOrNull { it.minEnergy <= 1 && it.isNoTwist && it.isSupineOnly }

            if (cooldown != null) {
                sortedAscending.filterNot { it.id == cooldown.id } + cooldown
            } else {
                sortedAscending
            }
        }

        // Scale step durations gently to hit close to targetSeconds
        val rawTotal = chosen.sumOf { it.defaultSeconds }.coerceAtLeast(1)
        val ratio = (targetSeconds.toFloat() / rawTotal).coerceIn(0.6f, 1.4f)
        val steps = chosen.map { ex ->
            val scaled = ((ex.defaultSeconds * ratio) / 5f).toInt() * 5
            RoutineStep(ex.id, scaled.coerceIn(30, 120))
        }

        val props = chosen.map { it.propTip }
            .filter { it.isNotBlank() && !it.contains("No props", ignoreCase = true) }
            .distinct()
            .take(2)
            .joinToString(" · ")
            .ifBlank {
                when (movementPosture) {
                    MovementPosture.BED_SUPINE -> "Soft pillow optional · stay in bed"
                    MovementPosture.WHEELCHAIR -> "Wheelchair with armrests · wheel locks engaged"
                    MovementPosture.CHAIR_SEATED -> "Firm sturdy chair with back support"
                    MovementPosture.FLOOR_MAT -> "Yoga mat or soft carpet · bolster/pillows"
                }
            }

        val postureLabel = when (movementPosture) {
            MovementPosture.BED_SUPINE -> "Bed"
            MovementPosture.WHEELCHAIR -> "Wheelchair"
            MovementPosture.CHAIR_SEATED -> "Seated"
            MovementPosture.FLOOR_MAT -> "Floor Mat"
        }

        val title = when {
            focusZones.isEmpty() && batteryLevel <= 2 -> "Gentle $postureLabel Reset ($targetMinutes min)"
            focusZones.isEmpty() -> "$postureLabel Routine ($targetMinutes min)"
            focusZones.size == 1 -> "${focusZones.first().label} $postureLabel Ease"
            else -> "$postureLabel Focused Flow ($targetMinutes min)"
        }

        val routine = RoutineEntity(
            id = 0L,
            name = title,
            description = buildString {
                append("$postureLabel · Energy $batteryLevel/5")
                if (safetyFilters.activeCount > 0) append(" · safety filtered")
                if (avoidZones.isNotEmpty()) append(" · avoiding ${avoidZones.joinToString { it.shortLabel }}")
            },
            targetEnergy = batteryLevel,
            stepsEncoded = RoutineEntity.encodeSteps(steps),
            propSummary = props,
            isCurated = false
        )

        return routine to chosen
    }
}
