package com.example.fittrack.data.export

import com.example.fittrack.data.model.CompletedSet
import com.example.fittrack.data.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class HistoryCsvExporterTest {

    private val utcFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private val exporter = HistoryCsvExporter(dateFormatter = utcFormatter)

    @Test
    fun buildWorkoutSessionsCsv_writesHeaderSortedSetsAndEscapesSpecialChars() {
        val timestamp = 1_700_000_000_000L
        val session = WorkoutSession(
            id = "session-1",
            planId = "plan-1",
            planName = "Upper, Body \"A\"",
            startedAt = timestamp,
            finishedAt = timestamp,
            completedSets = listOf(
                CompletedSet(
                    exerciseId = "bench-press",
                    setNumber = 2,
                    weightKg = 80.0,
                    reps = 6
                ),
                CompletedSet(
                    exerciseId = "bench-press",
                    setNumber = 1,
                    weightKg = 60.0,
                    reps = 10
                )
            )
        )

        val csv = exporter.buildWorkoutSessionsCsv(listOf(session))
        val lines = csv.lines().filter { it.isNotEmpty() }

        assertEquals("date,plan,exercise,set,weight,reps", lines[0])
        assertEquals(3, lines.size)
        assertTrue(lines[1].endsWith(",\"Upper, Body \"\"A\"\"\",bench-press,1,60.0,10"))
        assertTrue(lines[2].endsWith(",\"Upper, Body \"\"A\"\"\",bench-press,2,80.0,6"))
    }

    @Test
    fun exportWorkoutSessionsToStream_writesUtf8CsvToOutputStream() {
        val output = ByteArrayOutputStream()

        exporter.exportWorkoutSessionsToStream(emptyList(), output)

        assertEquals(
            "date,plan,exercise,set,weight,reps\n",
            output.toString(Charsets.UTF_8.name())
        )
    }

    @Test
    fun buildWorkoutSessionsCsv_usesExerciseNamesAndKeepsExerciseSetsTogether() {
        val session = WorkoutSession(
            id = "s1",
            planId = "push-day",
            startedAt = 0L,
            finishedAt = 60_000L,
            completedSets = listOf(
                CompletedSet("db-bench", 1, 15.0, 12),
                CompletedSet("triceps", 1, 10.0, 12),
                CompletedSet("db-bench", 2, 15.0, 10)
            ),
            planName = "Push Day"
        )
        val names = mapOf("db-bench" to "Dumbbell Bench Press")

        val lines = exporter.buildWorkoutSessionsCsv(listOf(session), names).trim().lines()

        assertEquals(
            listOf(
                "1970-01-01 00:01,Push Day,Dumbbell Bench Press,1,15.0,12",
                "1970-01-01 00:01,Push Day,Dumbbell Bench Press,2,15.0,10",
                "1970-01-01 00:01,Push Day,triceps,1,10.0,12" // Unknown id is kept as a fallback.
            ),
            lines.drop(1)
        )
    }
}
