package com.example.fittrack.data.backup

import com.example.fittrack.data.model.Exercise
import com.example.fittrack.data.model.WorkoutPlan

internal const val PLAN_BACKUP_SCHEMA_VERSION = 1

data class PlanBackup(val plans: List<WorkoutPlan>, val exerciseMetadata: List<Exercise>) {
    internal fun validate() {
        val planIds = mutableSetOf<String>()
        val referencedIds = mutableSetOf<String>()
        for (plan in plans) {
            if (plan.id.isBlank() || !planIds.add(plan.id)) invalidBackup("Invalid or duplicate plan ID")
            if (plan.name.isBlank() || plan.dayOfWeek !in 1..7) invalidBackup("Invalid name or training day")
            for (exercise in plan.exercises) {
                if (exercise.exerciseId.isBlank() || exercise.targetSets <= 0 || exercise.targetReps <= 0 ||
                    !exercise.targetWeightKg.isFinite() || exercise.targetWeightKg < 0
                ) {
                    invalidBackup("Invalid exercise ID or targets")
                }
                referencedIds += exercise.exerciseId
            }
        }

        val metadataIds = mutableSetOf<String>()
        for (exercise in exerciseMetadata) {
            if (exercise.id.isBlank() || exercise.name.isBlank() || !metadataIds.add(exercise.id)) {
                invalidBackup("Invalid or duplicate exercise metadata")
            }
        }
        if (metadataIds != referencedIds) invalidBackup("Exercise references and metadata do not match")
    }

    companion object {
        fun fromSnapshot(plans: List<WorkoutPlan>, exercises: List<Exercise>): PlanBackup {
            val referencedIds = plans.flatMap { plan -> plan.exercises.map { it.exerciseId } }.toSet()
            return PlanBackup(plans, exercises.filter { it.id in referencedIds })
        }
    }
}

enum class PlanBackupFormatIssue { INVALID, UNSUPPORTED_VERSION }

class PlanBackupFormatException(
    val issue: PlanBackupFormatIssue,
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

internal fun invalidBackup(message: String): Nothing =
    throw PlanBackupFormatException(PlanBackupFormatIssue.INVALID, message)
