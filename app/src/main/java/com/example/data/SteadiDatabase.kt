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
    version = 2,
    exportSchema = false
)
abstract class SteadiDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun sessionDao(): SessionDao
    abstract fun tagDao(): TagDao
    abstract fun ptVisitDao(): PtVisitDao

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (exerciseDao().count() == 0) {
            exerciseDao().insertAll(SeedExercises.allExercises())
        }
        val exercises = exerciseDao().getAllOnce()
        val canonicalCurated = SeedTemplatesAndTags.defaultRoutines(exercises)
        if (routineDao().count() == 0) {
            routineDao().insertAll(canonicalCurated)
        } else {
            // Auto-update curated routines to the graduated order while preserving custom routines & favorites
            val existing = routineDao().getAllOnce()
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

        fun getInstance(context: Context): SteadiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SteadiDatabase::class.java,
                    "steadi_offline.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
