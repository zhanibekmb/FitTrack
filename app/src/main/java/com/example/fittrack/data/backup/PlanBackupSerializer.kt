package com.example.fittrack.data.backup

import com.example.fittrack.data.model.Exercise
import com.example.fittrack.data.model.PlannedExercise
import com.example.fittrack.data.model.WorkoutPlan
import org.json.JSONArray
import org.json.JSONObject

object PlanBackupSerializer {
    fun serialize(backup: PlanBackup): String {
        backup.validate()
        return JSONObject()
            .put("schemaVersion", PLAN_BACKUP_SCHEMA_VERSION)
            .put("plans", JSONArray(backup.plans.map { it.toJson() }))
            .put("exerciseMetadata", JSONArray(backup.exerciseMetadata.map { it.toJson() }))
            .toString(2)
    }

    private fun WorkoutPlan.toJson() = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("dayOfWeek", dayOfWeek)
        .put("exercises", JSONArray(exercises.map { it.toJson() }))

    private fun PlannedExercise.toJson() = JSONObject()
        .put("exerciseId", exerciseId)
        .put("targetSets", targetSets)
        .put("targetReps", targetReps)
        .put("targetWeightKg", targetWeightKg)

    private fun Exercise.toJson() = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("muscleGroup", muscleGroup)
        .put("equipment", JSONArray(equipment))
}
