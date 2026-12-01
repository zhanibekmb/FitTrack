package com.example.fittrack.data.backup

import com.google.gson.Strictness
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.example.fittrack.data.model.Exercise
import com.example.fittrack.data.model.PlannedExercise
import com.example.fittrack.data.model.WorkoutPlan
import org.json.JSONException
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.StringReader
import java.math.BigDecimal

object PlanBackupSerializer {
    fun serialize(backup: PlanBackup): String {
        backup.validate()
        return JSONObject()
            .put("schemaVersion", PLAN_BACKUP_SCHEMA_VERSION)
            .put("plans", JSONArray(backup.plans.map { it.toJson() }))
            .put("exerciseMetadata", JSONArray(backup.exerciseMetadata.map { it.toJson() }))
            .toString(2)
    }

    fun deserialize(text: String): PlanBackup {
        val root = parseJson(text)
        if (root.int("schemaVersion") != PLAN_BACKUP_SCHEMA_VERSION) {
            throw PlanBackupFormatException(
                PlanBackupFormatIssue.UNSUPPORTED_VERSION,
                "Unsupported plan backup version"
            )
        }
        val plans = root.array("plans").objects { plan ->
            WorkoutPlan(
                id = plan.string("id"),
                name = plan.string("name"),
                dayOfWeek = plan.int("dayOfWeek"),
                exercises = plan.array("exercises").objects { exercise ->
                    PlannedExercise(
                        exerciseId = exercise.string("exerciseId"),
                        targetSets = exercise.int("targetSets"),
                        targetReps = exercise.int("targetReps"),
                        targetWeightKg = exercise.weight()
                    )
                }
            )
        }
        val metadata = root.array("exerciseMetadata").objects { exercise ->
            val equipment = exercise.array("equipment")
            Exercise(
                id = exercise.string("id"),
                name = exercise.string("name"),
                muscleGroup = exercise.string("muscleGroup"),
                equipment = List(equipment.length()) { index ->
                    equipment.opt(index) as? String ?: invalidBackup("Equipment must be a string")
                }
            )
        }
        return PlanBackup(plans, metadata).also { it.validate() }
    }

    private fun parseJson(text: String): JSONObject {
        // Android's built-in JSON parser accepts some non-JSON syntax. Use the app's
        // existing strict tokenizer to populate org.json objects without type coercion.
        try {
            JsonReader(StringReader(text)).use { reader ->
                reader.strictness = Strictness.STRICT
                val root = readValue(reader, depth = 0) as? JSONObject
                    ?: invalidBackup("The backup must be a JSON object")
                if (reader.peek() != JsonToken.END_DOCUMENT) invalidBackup("Unexpected trailing data")
                return root
            }
        } catch (error: IOException) {
            throw PlanBackupFormatException(PlanBackupFormatIssue.INVALID, "Malformed JSON", error)
        } catch (error: JSONException) {
            throw PlanBackupFormatException(PlanBackupFormatIssue.INVALID, "Invalid JSON value", error)
        } catch (error: NumberFormatException) {
            throw PlanBackupFormatException(PlanBackupFormatIssue.INVALID, "Invalid JSON number", error)
        }
    }

    private fun readValue(reader: JsonReader, depth: Int): Any {
        if (depth > 32) invalidBackup("The backup is nested too deeply")
        return when (reader.peek()) {
            JsonToken.BEGIN_OBJECT -> {
                val objectValue = JSONObject()
                reader.beginObject()
                while (reader.hasNext()) {
                    val key = reader.nextName()
                    if (objectValue.has(key)) invalidBackup("Duplicate JSON field")
                    objectValue.put(key, readValue(reader, depth + 1))
                }
                reader.endObject()
                objectValue
            }
            JsonToken.BEGIN_ARRAY -> {
                val arrayValue = JSONArray()
                reader.beginArray()
                while (reader.hasNext()) arrayValue.put(readValue(reader, depth + 1))
                reader.endArray()
                arrayValue
            }
            JsonToken.STRING -> reader.nextString()
            JsonToken.NUMBER -> {
                val number = reader.nextString()
                number.toLongOrNull() ?: number.toBigDecimal()
            }
            JsonToken.BOOLEAN -> reader.nextBoolean()
            JsonToken.NULL -> {
                reader.nextNull()
                JSONObject.NULL
            }
            else -> invalidBackup("Expected a JSON value")
        }
    }

    private fun JSONObject.string(key: String) =
        opt(key) as? String ?: invalidBackup("Expected a string for $key")

    private fun JSONObject.int(key: String) =
        (opt(key) as? Long)?.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt()
            ?: invalidBackup("Expected an integer for $key")

    private fun JSONObject.array(key: String) =
        optJSONArray(key) ?: invalidBackup("Expected an array for $key")

    private fun JSONObject.weight(): Double {
        val number = opt("targetWeightKg") as? Number ?: invalidBackup("Expected a numeric weight")
        // Retain the sign even if a tiny negative decimal becomes -0.0 as a Double.
        if (number is BigDecimal && number.signum() < 0) invalidBackup("Weight must be non-negative")
        return number.toDouble()
    }

    private fun <T> JSONArray.objects(transform: (JSONObject) -> T): List<T> =
        List(length()) { index ->
            transform(optJSONObject(index) ?: invalidBackup("Expected an object in the array"))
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
