package com.example.fittrack.data.backup

import com.example.fittrack.data.model.Exercise
import com.example.fittrack.data.model.PlannedExercise
import com.example.fittrack.data.model.WorkoutPlan
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PlanBackupSerializerTest {
    private val bench = Exercise("wger:73", "Bench Press", "Chest", listOf("Barbell", "Bench"))
    private val squat = Exercise("squat", "Squat", "Legs")
    private val first = WorkoutPlan("original-a", "Upper", 2, listOf(
        PlannedExercise(bench.id, 2, 8, 35.5),
        PlannedExercise(squat.id, 3, 10, 0.0),
        PlannedExercise(bench.id, 1, 4, 40.0)
    ))
    private val second = WorkoutPlan("original-b", "Épaules", 7)
    private val backup = PlanBackup(listOf(first, second), listOf(bench, squat))

    @Test fun roundTripPreservesOrderedPlansTargetsAndWgerMetadata() {
        val json = PlanBackupSerializer.serialize(backup)
        val document = JSONObject(json)
        assertEquals(1, document.getInt("schemaVersion"))
        assertEquals(2, document.getJSONArray("plans").length())
        assertEquals(backup, PlanBackupSerializer.deserialize(json))
    }

    @Test fun emptyPlanListRoundTrips() {
        val empty = PlanBackup(emptyList(), emptyList())
        val json = PlanBackupSerializer.serialize(empty)
        assertEquals(empty, PlanBackupSerializer.deserialize(json))
    }

    @Test fun exportOnlyIncludesMetadataReferencedBySnapshot() {
        val unrelated = Exercise("unused", "Unused exercise", "")
        val snapshot = PlanBackup.fromSnapshot(listOf(first), listOf(bench, unrelated, squat))
        val json = PlanBackupSerializer.serialize(snapshot)
        val document = JSONObject(json)
        assertEquals(setOf("schemaVersion", "plans", "exerciseMetadata"), document.keys().asSequence().toSet())
        assertEquals(listOf(bench, squat), PlanBackupSerializer.deserialize(json).exerciseMetadata)
    }

    @Test fun malformedAndLenientJsonSyntaxIsRejected() {
        val valid = PlanBackupSerializer.serialize(backup)
        for (text in listOf(
            "{", "[]", valid + "{}", "// comment\n" + valid,
            valid.replace("\"schemaVersion\"", "schemaVersion"),
            valid.replace("\"schemaVersion\"", "'schemaVersion'"),
            "{\"schemaVersion\":1,\"schemaVersion\":1,\"plans\":[],\"exerciseMetadata\":[]}"
        )) {
            invalid(text)
        }
    }

    @Test fun missingRequiredFieldsAreRejected() {
        invalid(modify { it.remove("schemaVersion") })
        invalid(modify { it.remove("plans") })
        invalid(modify { it.remove("exerciseMetadata") })
        invalid(modify { plan(it).remove("name") })
        invalid(modify { plannedExercise(it).remove("targetWeightKg") })
        invalid(modify { metadata(it).remove("equipment") })
    }

    @Test fun fieldTypesAreNotCoerced() {
        invalid(modify { it.put("schemaVersion", "1") })
        invalid(modify { it.put("plans", JSONObject.NULL) })
        invalid(modify { plan(it).put("dayOfWeek", "2") })
        invalid(modify { plan(it).put("name", false) })
        invalid(modify { plannedExercise(it).put("targetWeightKg", "35.5") })
        invalid(modify { metadata(it).put("equipment", org.json.JSONArray().put(35)) })
        val fractionalSets = PlanBackupSerializer.serialize(backup)
            .replace("\"targetSets\": 2", "\"targetSets\": 2.0")
        invalid(fractionalSets)
    }

    @Test fun unsupportedSchemaVersionHasItsOwnError() {
        val error = assertThrows(PlanBackupFormatException::class.java) {
            PlanBackupSerializer.deserialize(modify { it.put("schemaVersion", 2) })
        }
        assertEquals(PlanBackupFormatIssue.UNSUPPORTED_VERSION, error.issue)
    }

    @Test fun invalidNamesDaysAndTargetsAreRejected() {
        invalid(modify { plan(it).put("name", "  ") })
        invalid(modify { plan(it).put("dayOfWeek", 8) })
        invalid(modify { plannedExercise(it).put("targetSets", 0) })
        invalid(modify { plannedExercise(it).put("targetReps", -1) })
        invalid(modify { plannedExercise(it).put("targetSets", Long.MAX_VALUE) })
        invalid(modify { plannedExercise(it).put("targetWeightKg", -2.0) })
        val json = PlanBackupSerializer.serialize(backup)
        for (number in listOf("NaN", "1e309", "-1e-10000")) {
            invalid(json.replace("35.5", number))
        }
        val nonFinite = first.copy(exercises = listOf(first.exercises[0].copy(targetWeightKg = Double.NaN)))
        assertThrows(PlanBackupFormatException::class.java) {
            PlanBackupSerializer.serialize(PlanBackup(listOf(nonFinite), listOf(bench)))
        }
    }

    @Test fun missingConflictingAndUnreferencedMetadataAreRejected() {
        invalid(modify { it.getJSONArray("exerciseMetadata").remove(0) })
        invalid(modify { plannedExercise(it).put("exerciseId", "wger:999") })
        invalid(modify { metadata(it).put("name", "") })
        invalid(modify {
            val exercises = it.getJSONArray("exerciseMetadata")
            exercises.put(JSONObject(metadata(it).toString()).put("name", "Conflicting name"))
        })
        invalid(modify {
            val exercises = it.getJSONArray("exerciseMetadata")
            exercises.put(JSONObject(metadata(it).toString()).put("id", "unreferenced"))
        })
    }

    private fun modify(update: (JSONObject) -> Unit): String =
        JSONObject(PlanBackupSerializer.serialize(backup)).also(update).toString()

    private fun plan(root: JSONObject) = root.getJSONArray("plans").getJSONObject(0)

    private fun plannedExercise(root: JSONObject) = plan(root).getJSONArray("exercises").getJSONObject(0)

    private fun metadata(root: JSONObject) = root.getJSONArray("exerciseMetadata").getJSONObject(0)

    private fun invalid(json: String) {
        val error = assertThrows(PlanBackupFormatException::class.java) {
            PlanBackupSerializer.deserialize(json)
        }
        assertEquals(PlanBackupFormatIssue.INVALID, error.issue)
    }
}
