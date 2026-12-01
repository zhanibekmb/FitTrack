package com.example.fittrack.data.repository

import androidx.room.withTransaction
import com.example.fittrack.data.local.*
import com.example.fittrack.data.model.*
import kotlinx.coroutines.flow.combine
import com.example.fittrack.data.DemoData
import org.json.JSONArray

class WorkoutPlanRepository(private val database: FitTrackDatabase) : WorkoutStorage {
    private val plans = database.planDao()
    private val history = database.historyDao()

    override val changes = combine(plans.observePlans(), history.observeSessions(),
        plans.observeCatalogExercises()) { _, _, _ -> Unit }

    override suspend fun initialize(plans: List<WorkoutPlan>) {
        database.withTransaction {
            if (this@WorkoutPlanRepository.plans.isSeeded() == 0) {
                plans.forEach { plan -> savePlan(plan) }
                this@WorkoutPlanRepository.plans.markSeeded(LocalMetadataEntity("plans_seeded"))
            }
        }
    }

    override suspend fun read(): StoredWorkouts = database.withTransaction {
        StoredWorkouts(
            plans.getPlans().map { row ->
                WorkoutPlan(row.plan.id, row.plan.name, row.plan.dayOfWeek,
                    row.exercises.sortedBy { it.position }.map {
                        PlannedExercise(it.exerciseId, it.targetSets, it.targetReps, it.targetWeightKg)
                    })
            },
            history.getSessions().map { row ->
                WorkoutSession(row.session.id, row.session.planId, row.session.startedAt,
                    row.session.finishedAt,
                    row.sets.sortedBy { it.position }.map {
                        CompletedSet(it.exerciseId, it.setNumber, it.weightKg, it.reps)
                    }, row.session.planName)
            },
            DemoData.exercises + plans.getCatalogExercises().map { it.toExercise() }
                .filterNot { cached -> DemoData.exercises.any { it.id == cached.id } }
        )
    }

    override suspend fun savePlan(plan: WorkoutPlan, importedExercise: Exercise?) {
        require(plan.name.isNotBlank() && plan.dayOfWeek in 1..7)
        require(plan.exercises.all {
            it.targetSets > 0 && it.targetReps > 0 &&
                it.targetWeightKg.isFinite() && it.targetWeightKg >= 0
        })
        database.withTransaction {
            importedExercise?.let { plans.cacheExercise(it.toCatalogEntity()) }
            val position = plans.getPosition(plan.id) ?: plans.nextPosition()
            plans.savePlan(plan.toPlanEntity(position), plan.toPlannedEntities())
        }
    }

    override suspend fun importPlans(
        plans: List<WorkoutPlan>,
        exerciseMetadata: List<Exercise>
    ): StoredWorkouts = database.withTransaction {
        val dao = this@WorkoutPlanRepository.plans
        val known = dao.getCatalogExercises().associate { it.id to it.toExercise() } +
            DemoData.exercises.associateBy { it.id }
        if (exerciseMetadata.any { exercise ->
                known[exercise.id]?.let { it != exercise } == true
            }
        ) {
            throw ExerciseMetadataConflictException()
        }
        for (exercise in exerciseMetadata) {
            if (exercise.id !in known) dao.cacheExercise(exercise.toCatalogEntity())
        }

        val firstPosition = dao.nextPosition()
        plans.forEachIndexed { index, plan ->
            dao.insertPlan(plan.toPlanEntity(firstPosition + index))
            dao.insertExercises(plan.toPlannedEntities())
        }
        // Return the snapshot from the same transaction so a failed read also rolls back the import.
        read()
    }

    private fun WorkoutPlan.toPlanEntity(position: Int) =
        WorkoutPlanEntity(id, name, dayOfWeek, position)

    private fun WorkoutPlan.toPlannedEntities() = exercises.mapIndexed { index, exercise ->
        PlannedExerciseEntity(id, index, exercise.exerciseId,
            exercise.targetSets, exercise.targetReps, exercise.targetWeightKg)
    }

    private fun Exercise.toCatalogEntity() =
        CatalogExerciseEntity(id, name, muscleGroup, JSONArray(equipment).toString())

    private fun CatalogExerciseEntity.toExercise(): Exercise {
        val equipment = JSONArray(equipmentJson)
        return Exercise(id, name, muscleGroup, List(equipment.length()) { equipment.getString(it) })
    }

    override suspend fun deletePlan(planId: String) { plans.deletePlan(planId) }

    override suspend fun saveSession(session: WorkoutSession) {
        require(session.isFinished && session.completedSets.isNotEmpty())
        require(session.completedSets.all {
            it.setNumber > 0 && it.reps > 0 && it.weightKg.isFinite() && it.weightKg >= 0
        })
        history.saveSession(
            WorkoutSessionEntity(session.id, session.planId, session.planName,
                session.startedAt, requireNotNull(session.finishedAt)),
            session.completedSets.mapIndexed { index, set ->
                WorkoutSetEntity(session.id, set.exerciseId, set.setNumber, set.weightKg, set.reps, index)
            })
    }
}
