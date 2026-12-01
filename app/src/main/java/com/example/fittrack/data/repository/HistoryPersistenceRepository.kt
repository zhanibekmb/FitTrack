package com.example.fittrack.data.repository

import com.example.fittrack.data.DemoData
import com.example.fittrack.data.local.HistoryPreferences
import com.example.fittrack.data.local.HistoryPreferencesDataStore
import com.example.fittrack.data.local.HistorySortOrder
import com.example.fittrack.data.local.SessionWithSets
import com.example.fittrack.data.local.WorkoutHistoryDao
import com.example.fittrack.data.local.WorkoutSessionEntity
import com.example.fittrack.data.local.WorkoutSetEntity
import com.example.fittrack.data.remote.RemoteExerciseItem
import com.example.fittrack.data.remote.WgerApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.withContext
import java.util.UUID

class HistoryPersistenceRepository(
    private val dao: WorkoutHistoryDao,
    private val preferencesStore: HistoryPreferencesDataStore,
    private val apiService: WgerApiService
) {
    val preferences: Flow<HistoryPreferences> = preferencesStore.preferences

    // Reads the same Room tables as the workout module, so both screens show one history.
    @OptIn(ExperimentalCoroutinesApi::class)
    val finishedSessions: Flow<List<SessionWithSets>> =
        preferencesStore.preferences.flatMapLatest { prefs ->
            when (prefs.sortOrder) {
                HistorySortOrder.NEWEST_FIRST -> dao.observeSessionsNewestFirst()
                HistorySortOrder.OLDEST_FIRST -> dao.observeSessions()
            }
        }

    fun observeExerciseSets(exerciseId: String): Flow<List<WorkoutSetEntity>> =
        dao.observeSetsForExercise(exerciseId)

    suspend fun addSampleOrCompletedWorkout(
        planName: String,
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        setsCount: Int = 3
    ) = withContext(Dispatchers.IO) {
        require(weightKg.isFinite() && weightKg >= 0 && reps > 0 && setsCount > 0)
        val now = System.currentTimeMillis()
        val sessionId = UUID.randomUUID().toString()
        val exerciseId = exerciseIdFor(exerciseName)

        val session = WorkoutSessionEntity(
            id = sessionId,
            planId = MANUAL_PLAN_ID,
            planName = planName.trim().ifBlank { "Workout" },
            startedAt = now - 30 * 60 * 1000L,
            finishedAt = now
        )
        val sets = (1..setsCount).map { setNum ->
            WorkoutSetEntity(
                sessionId = sessionId,
                exerciseId = exerciseId,
                setNumber = setNum,
                weightKg = weightKg,
                reps = reps,
                position = setNum - 1
            )
        }
        dao.saveSession(session, sets)
    }

    suspend fun renameWorkout(sessionId: String, planName: String) = withContext(Dispatchers.IO) {
        require(planName.isNotBlank())
        dao.updatePlanName(sessionId, planName.trim())
    }

    suspend fun deleteWorkout(sessionId: String) = withContext(Dispatchers.IO) {
        dao.deleteSessionById(sessionId)
    }

    suspend fun updateSortOrder(order: HistorySortOrder) {
        preferencesStore.setSortOrder(order)
    }

    suspend fun updateShowSetDetails(show: Boolean) {
        preferencesStore.setShowSetDetails(show)
    }

    suspend fun fetchRemoteExercises(): Result<List<RemoteExerciseItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val response = apiService.getExercises()
            response.results
                .filter { !it.name.isNullOrBlank() }
                .map { dto ->
                    val cleanText = dto.description
                        ?.replace("<[^>]*>".toRegex(), " ")
                        ?.replace("\\s+".toRegex(), " ")
                        ?.trim()
                        .orEmpty()
                        .ifBlank { "External exercise reference" }

                    RemoteExerciseItem(
                        id = dto.id,
                        name = dto.name!!.trim(),
                        summary = cleanText,
                        imageUrl = null
                    )
                }
        }
    }

    companion object {
        const val MANUAL_PLAN_ID = "manual"

        /** Matches a typed name to a built-in exercise so History can show its name. */
        fun exerciseIdFor(name: String): String {
            val trimmed = name.trim()
            return DemoData.exercises.find { it.name.equals(trimmed, ignoreCase = true) }?.id
                ?: trimmed.lowercase().replace("\\s+".toRegex(), "-").ifBlank { "exercise" }
        }

        fun exerciseName(exerciseId: String): String =
            DemoData.exercises.find { it.id == exerciseId }?.name ?: exerciseId
    }
}
