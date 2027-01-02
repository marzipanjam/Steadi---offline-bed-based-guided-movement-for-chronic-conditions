package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Database(
    entities = [
        ExerciseEntity::class,
        RoutineEntity::class,
        WorkoutSessionEntity::class,
        CustomTagEntity::class,
        PtVisitEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SteadiDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun sessionDao(): SessionDao
    abstract fun tagDao(): TagDao
    abstract fun ptVisitDao(): PtVisitDao

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val canonicalExercises = SeedExercises.allExercises()
        if (exerciseDao().count() == 0) {
            exerciseDao().insertAll(canonicalExercises)
        } else {
            val existing = exerciseDao().getAllOnce()
            val existingTitles = existing.map { it.title }.toSet()
            val missing = canonicalExercises.filter { it.title !in existingTitles }
            if (missing.isNotEmpty()) {
                exerciseDao().insertAll(missing)
            }
            // Sync posture definitions for canonical exercises
            canonicalExercises.forEach { seed ->
                val match = existing.firstOrNull { it.title == seed.title && !it.isUserCreated }
                if (match != null && match.posturesCsv != seed.posturesCsv) {
                    exerciseDao().update(match.copy(posturesCsv = seed.posturesCsv))
                }
            }
        }
        val exercises = exerciseDao().getAllOnce()
        val canonicalCurated = SeedTemplatesAndTags.defaultRoutines(exercises)
        if (routineDao().count() == 0) {
            routineDao().insertAll(canonicalCurated)
        } else {
            // Auto-update curated routines to the graduated order while preserving custom routines & favorites
            val existing = routineDao().getAllOnce()
            val existingNames = existing.map { it.name }.toSet()
            val missingRoutines = canonicalCurated.filter { it.name !in existingNames }
            if (missingRoutines.isNotEmpty()) {
                routineDao().insertAll(missingRoutines)
            }
            canonicalCurated.forEach { target ->
                val match = existing.firstOrNull { it.isCurated && it.name == target.name }
                if (match != null && match.stepsEncoded != target.stepsEncoded) {
                    routineDao().update(
                        match.copy(
                            stepsEncoded = target.stepsEncoded,
                            description = target.description,
                            targetEnergy = target.targetEnergy,
                            propSummary = target.propSummary
                        )
                    )
                }
            }
        }
        if (tagDao().count() == 0) {
            tagDao().insertAll(SeedTemplatesAndTags.defaultTags())
        } else if (tagDao().findByLabel("Swimming") == null) {
            tagDao().insert(CustomTagEntity(label = "Swimming", category = "Sport", isPreset = true))
        }
        // Populate realistic migraine-safe and cadence defaults for existing rows migrated from v2
        exercises.forEach { ex ->
            val looksLikeInversion = ex.title.contains("Legs Up", ignoreCase = true) ||
                ex.title.contains("Bridge", ignoreCase = true) ||
                ex.title.contains("Downward", ignoreCase = true) ||
                ex.title.contains("Roll", ignoreCase = true)
            val shouldFlagUnsafe = !ex.isUserCreated && looksLikeInversion && ex.isMigraineSafe
            val needsEnergyDefaults = ex.energy1DurationSec == 0 && ex.energy3DurationSec == 0 && ex.energy5DurationSec == 0
            if (shouldFlagUnsafe || needsEnergyDefaults) {
                val e1 = ((ex.defaultSeconds * 0.5f).toInt() + 10).coerceIn(20, 90)
                val e3 = (ex.defaultSeconds * 0.75f).toInt().coerceIn(25, 120)
                val e5 = ex.defaultSeconds.coerceIn(30, 180)
                exerciseDao().update(
                    ex.copy(
                        isMigraineSafe = if (shouldFlagUnsafe) false else ex.isMigraineSafe,
                        energy1SwapTitle = ex.energy1SwapTitle.ifBlank {
                            if (ex.modalityEnum == Modality.BREATH) ex.title else "Gentle Breath Pause"
                        },
                        energy1DurationSec = if (ex.energy1DurationSec > 0) ex.energy1DurationSec else e1,
                        energy3DurationSec = if (ex.energy3DurationSec > 0) ex.energy3DurationSec else e3,
                        energy5DurationSec = if (ex.energy5DurationSec > 0) ex.energy5DurationSec else e5,
                        inhaleCue = ex.inhaleCue.ifBlank { "Breathe in gently through the nose." },
                        holdCue = ex.holdCue.ifBlank { "Pause softly without straining." },
                        exhaleCue = ex.exhaleCue.ifBlank { "Exhale slowly and let the shoulders melt." }
                    )
                )
            }
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: SteadiDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pt_visits` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `providerName` TEXT NOT NULL,
                        `workedOnSummary` TEXT NOT NULL,
                        `workedOnZonesCsv` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `batteryBefore` INTEGER NOT NULL,
                        `batteryAfter` INTEGER,
                        `exercisesAddedCount` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Exercises: 5th sensitivity guard + deterministic 3-gear energy scaling + cadence cues
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `isMigraineSafe` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `energy1SwapTitle` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `energy1DurationSec` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `energy3DurationSec` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `energy5DurationSec` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `inhaleCue` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `holdCue` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `exhaleCue` TEXT NOT NULL DEFAULT ''")

                // Routines: PT origin, prescriber branding, flare guidance, dedup import ID
                db.execSQL("ALTER TABLE `routines` ADD COLUMN `originSource` TEXT NOT NULL DEFAULT 'LOCAL'")
                db.execSQL("ALTER TABLE `routines` ADD COLUMN `prescriberHeader` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `routines` ADD COLUMN `prescriberFooter` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `routines` ADD COLUMN `flareGuidanceNote` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `routines` ADD COLUMN `externalImportId` TEXT NOT NULL DEFAULT ''")

                // Sessions: deterministic UUID for Somatrix bridge deduplication
                db.execSQL("ALTER TABLE `workout_sessions` ADD COLUMN `sessionUuid` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Postures: Support bed_supine, wheelchair, chair_seated, floor_mat
                db.execSQL("ALTER TABLE `exercises` ADD COLUMN `posturesCsv` TEXT NOT NULL DEFAULT 'bed_supine'")
            }
        }

        fun getInstance(context: Context): SteadiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SteadiDatabase::class.java,
                    "steadi_offline.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
