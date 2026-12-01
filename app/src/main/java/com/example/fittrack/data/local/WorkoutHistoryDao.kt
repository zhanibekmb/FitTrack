package com.example.fittrack.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class SessionWithSets(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val sets: List<WorkoutSetEntity>
)

@Dao
abstract class WorkoutHistoryDao {
    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY finishedAt, startedAt, id")
    abstract fun observeSessions(): Flow<List<SessionWithSets>>

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY finishedAt DESC, startedAt DESC, id")
    abstract fun observeSessionsNewestFirst(): Flow<List<SessionWithSets>>

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY finishedAt, startedAt, id")
    abstract suspend fun getSessions(): List<SessionWithSets>

    @Query("SELECT * FROM workout_sets WHERE exerciseId = :exerciseId ORDER BY sessionId, setNumber")
    abstract fun observeSetsForExercise(exerciseId: String): Flow<List<WorkoutSetEntity>>

    @Insert
    abstract suspend fun insertSession(session: WorkoutSessionEntity)

    @Insert
    abstract suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Transaction
    open suspend fun saveSession(session: WorkoutSessionEntity, sets: List<WorkoutSetEntity>) {
        insertSession(session)
        insertSets(sets)
    }

    @Query("UPDATE workout_sessions SET planName = :planName WHERE id = :sessionId")
    abstract suspend fun updatePlanName(sessionId: String, planName: String)

    // Sets are removed by the ON DELETE CASCADE foreign key.
    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    abstract suspend fun deleteSessionById(sessionId: String)
}
