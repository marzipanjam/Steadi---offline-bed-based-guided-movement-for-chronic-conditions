package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY isUserCreated DESC, modality ASC, minEnergy ASC, title ASC")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises")
    suspend fun getAllOnce(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE LOWER(title) = LOWER(:title) LIMIT 1")
    suspend fun findByTitle(title: String): ExerciseEntity?

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ExerciseEntity): Long

    @Update
    suspend fun update(item: ExerciseEntity)

    @Delete
    suspend fun delete(item: ExerciseEntity)
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines ORDER BY isFavorite DESC, isCurated DESC, name ASC")
    fun observeAll(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines ORDER BY isFavorite DESC, isCurated DESC, name ASC")
    suspend fun getAllOnce(): List<RoutineEntity>

    @Query("SELECT COUNT(*) FROM routines")
    suspend fun count(): Int

    @Query("SELECT * FROM routines WHERE externalImportId = :importId AND externalImportId != '' LIMIT 1")
    suspend fun findByExternalImportId(importId: String): RoutineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RoutineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RoutineEntity): Long

    @Update
    suspend fun update(item: RoutineEntity)

    @Delete
    suspend fun delete(item: RoutineEntity)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM workout_sessions ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions ORDER BY timestampMs DESC")
    suspend fun getAllOnce(): List<WorkoutSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WorkoutSessionEntity): Long

    @Update
    suspend fun update(item: WorkoutSessionEntity)

    @Delete
    suspend fun delete(item: WorkoutSessionEntity)

    @Query("DELETE FROM workout_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TagDao {
    @Query("SELECT * FROM custom_tags ORDER BY useCount DESC, isPreset DESC, label ASC")
    fun observeAll(): Flow<List<CustomTagEntity>>

    @Query("SELECT COUNT(*) FROM custom_tags")
    suspend fun count(): Int

    @Query("SELECT * FROM custom_tags")
    suspend fun getAllOnce(): List<CustomTagEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<CustomTagEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: CustomTagEntity): Long

    @Query("UPDATE custom_tags SET useCount = useCount + 1 WHERE LOWER(label) = LOWER(:label)")
    suspend fun incrementUsage(label: String)

    @Query("SELECT * FROM custom_tags WHERE LOWER(label) = LOWER(:label) LIMIT 1")
    suspend fun findByLabel(label: String): CustomTagEntity?

    @Delete
    suspend fun delete(item: CustomTagEntity)
}

@Dao
interface PtVisitDao {
    @Query("SELECT * FROM pt_visits ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<PtVisitEntity>>

    @Query("SELECT * FROM pt_visits ORDER BY timestampMs DESC")
    suspend fun getAllOnce(): List<PtVisitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PtVisitEntity): Long

    @Query("UPDATE pt_visits SET exercisesAddedCount = exercisesAddedCount + 1 WHERE id = :visitId")
    suspend fun incrementExercisesAdded(visitId: Long)

    @Delete
    suspend fun delete(item: PtVisitEntity)
}
