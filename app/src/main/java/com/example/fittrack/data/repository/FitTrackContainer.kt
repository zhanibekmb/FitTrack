package com.example.fittrack.data.repository

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.example.fittrack.data.backup.PlanBackupRepository
import com.example.fittrack.data.local.FitTrackDatabase
import com.example.fittrack.data.remote.RetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object FitTrackContainer {
    val exerciseRepository by lazy { ExerciseRepository(RetrofitClient.createExerciseApi()) }
    private var workouts: WorkoutRepository? = null
    val repository: WorkoutRepository get() = checkNotNull(workouts) { "Initialize FitTrackContainer first" }
    private var planBackups: PlanBackupRepository? = null
    val planBackupRepository: PlanBackupRepository
        get() = checkNotNull(planBackups) { "Initialize FitTrackContainer first" }
    private var databaseInstance: FitTrackDatabase? = null
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observation: Job? = null
    private var settings: SettingsRepository? = null

    @Synchronized
    fun database(context: Context): FitTrackDatabase {
        return databaseInstance ?: Room.databaseBuilder(context.applicationContext,
            FitTrackDatabase::class.java, "fittrack.db")
            .addMigrations(FitTrackDatabase.MIGRATION_1_2, FitTrackDatabase.MIGRATION_2_3)
            .build().also { databaseInstance = it }
    }

    @Synchronized
    fun initialize(context: Context) {
        if (workouts == null) workouts = WorkoutRepository(WorkoutPlanRepository(database(context)))
        if (planBackups == null) planBackups = PlanBackupRepository(context.applicationContext.contentResolver)
        retryStorage()
    }

    fun retryStorage() {
        if (observation?.isActive == true) return
        observation = applicationScope.launch {
            repository.observeStorage { error ->
                Log.e("FitTrackStorage", "Could not load saved workouts", error)
            }
        }
    }

    @Synchronized
    fun settingsRepository(context: Context): SettingsRepository {
        val existing = settings
        if (existing != null) return existing

        val repository = SettingsRepository(context.applicationContext)
        settings = repository
        return repository
    }
}
