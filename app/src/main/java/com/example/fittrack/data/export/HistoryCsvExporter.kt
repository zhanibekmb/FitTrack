package com.example.fittrack.data.export

import com.example.fittrack.data.local.SessionWithSets
import com.example.fittrack.data.model.WorkoutSession
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryCsvExporter(
    private val dateFormatter: SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
) {
    fun buildCsv(sessions: List<SessionWithSets>): String =
        buildString { writeStoredSessions(sessions, this) }

    /** Writes UTF-8 CSV and closes [outputStream]. */
    fun exportToStream(
        sessions: List<SessionWithSets>,
        outputStream: OutputStream
    ) {
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writeStoredSessions(sessions, writer)
        }
    }

    fun buildWorkoutSessionsCsv(
        sessions: List<WorkoutSession>,
        exerciseNames: Map<String, String> = emptyMap()
    ): String = buildString { writeWorkoutSessions(sessions, this, exerciseNames) }

    /** Writes UTF-8 CSV and closes [outputStream]. */
    fun exportWorkoutSessionsToStream(
        sessions: List<WorkoutSession>,
        outputStream: OutputStream,
        exerciseNames: Map<String, String> = emptyMap()
    ) {
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writeWorkoutSessions(sessions, writer, exerciseNames)
        }
    }

    private fun writeStoredSessions(
        sessions: List<SessionWithSets>,
        output: Appendable
    ) {
        output.appendLine(HEADER)

        for (item in sessions) {
            val date = formatDate(item.session.finishedAt ?: item.session.startedAt)
            val plan = item.session.planName.orEmpty()
            val sets = item.sets

            if (sets.isEmpty()) {
                output.appendRow(date, plan)
                continue
            }

            for (set in sets.sortedBy { it.setNumber }) {
                output.appendRow(
                    date = date,
                    plan = plan,
                    exercise = set.exerciseName.orEmpty(),
                    setNumber = set.setNumber.toString(),
                    weight = set.weightKg.toString(),
                    reps = set.reps.toString()
                )
            }
        }
    }

    private fun writeWorkoutSessions(
        sessions: List<WorkoutSession>,
        output: Appendable,
        exerciseNames: Map<String, String>
    ) {
        output.appendLine(HEADER)

        for (session in sessions) {
            val date = formatDate(session.finishedAt)
            val plan = session.planName.orEmpty()
            val sets = session.completedSets

            if (sets.isEmpty()) {
                output.appendRow(date, plan)
                continue
            }

            // Keep each exercise's sets together, in the order the exercises were done.
            val exerciseOrder = sets.map { it.exerciseId }.distinct()
            val ordered = sets.sortedWith(compareBy({ exerciseOrder.indexOf(it.exerciseId) }, { it.setNumber }))
            for (set in ordered) {
                output.appendRow(
                    date = date,
                    plan = plan,
                    exercise = exerciseNames[set.exerciseId] ?: set.exerciseId,
                    setNumber = set.setNumber.toString(),
                    weight = set.weightKg.toString(),
                    reps = set.reps.toString()
                )
            }
        }
    }

    private fun formatDate(timestamp: Long?): String {
        if (timestamp == null) return ""

        return synchronized(dateFormatter) {
            dateFormatter.format(Date(timestamp))
        }
    }

    private fun Appendable.appendRow(
        date: String,
        plan: String,
        exercise: String = "",
        setNumber: String = "",
        weight: String = "",
        reps: String = ""
    ) {
        appendCsvField(date)
        append(',')
        appendCsvField(plan)
        append(',')
        appendCsvField(exercise)
        append(',')
        append(setNumber)
        append(',')
        append(weight)
        append(',')
        append(reps)
        appendLine()
    }

    private fun Appendable.appendCsvField(value: String) {
        val needsQuotes = value.any {
            it == ',' || it == '"' || it == '\n' || it == '\r'
        }

        if (!needsQuotes) {
            append(value)
            return
        }

        append('"')
        for (character in value) {
            if (character == '"') append('"')
            append(character)
        }
        append('"')
    }

    private companion object {
        const val HEADER = "date,plan,exercise,set,weight,reps"
    }
}