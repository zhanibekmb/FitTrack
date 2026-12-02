package com.example.fittrack

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.fittrack.data.DemoData
import com.example.fittrack.data.backup.PlanBackup
import com.example.fittrack.data.backup.PlanBackupFileException
import com.example.fittrack.data.backup.PlanBackupFileIssue
import com.example.fittrack.data.backup.PlanBackupFormatException
import com.example.fittrack.data.backup.PlanBackupRepository
import com.example.fittrack.data.backup.PlanBackupSerializer
import com.example.fittrack.data.local.FitTrackDatabase
import com.example.fittrack.data.model.Exercise
import com.example.fittrack.data.model.PlannedExercise
import com.example.fittrack.data.model.WorkoutPlan
import com.example.fittrack.data.repository.ExerciseMetadataConflictException
import com.example.fittrack.data.repository.WorkoutPlanRepository
import com.example.fittrack.data.repository.WorkoutRepository
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.UUID

class PlanBackupPersistenceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val databaseName = "backup-test-${UUID.randomUUID()}.db"
    private val files = mutableListOf<File>()
    private val backupFiles = PlanBackupRepository(context.contentResolver)
    private var database: FitTrackDatabase? = null
    private val bench = Exercise("wger:73", "Bench Press", "Chest", listOf("Barbell", "Bench"))
    private val bodyweight = DemoData.exercises.first()
    private val upper = WorkoutPlan("first", "Épaules", 2, listOf(
        PlannedExercise(bench.id, 2, 8, 35.5),
        PlannedExercise(bodyweight.id, 3, 10, 0.0),
        PlannedExercise(bench.id, 1, 4, 40.0)
    ))
    private val next = WorkoutPlan("second", "Rest day", 7)
    private val backup = PlanBackup(listOf(upper, next), listOf(bench, bodyweight))

    @After fun cleanUp() {
        database?.close()
        context.deleteDatabase(databaseName)
        files.forEach { it.delete() }
    }

    @Test fun backupsUseNewUuidsAndKeepMetadataAvailableAfterRoomReopens() = runBlocking {
        val db = open()
        val store = WorkoutPlanRepository(db)
        val workouts = WorkoutRepository(store)
        val observer = launch { workouts.observeStorage() }
        try {
            waitForStorage(workouts)
            val initial = store.read()
            val file = tempFile()
            val uri = Uri.fromFile(file)
            file.writeText("x".repeat(4_096)) // Export must truncate an existing longer document.
            assertEquals(2, backupFiles.exportPlans(uri, backup.plans, backup.exerciseMetadata))
            assertTrue("Épaules" in file.readText(Charsets.UTF_8))
            val decoded = backupFiles.readBackup(uri)
            assertEquals(backup, decoded)

            assertEquals(2, workouts.importPlans(decoded))
            assertEquals(2, workouts.importPlans(decoded))
            val saved = workouts.data.value
            assertEquals(initial.plans, saved.plans.take(initial.plans.size))
            val copies = saved.plans.drop(initial.plans.size)
            assertEquals(listOf(upper, next, upper, next), copies.zip(listOf(upper, next, upper, next)).map {
                (copy, original) -> copy.copy(id = original.id)
            })
            assertEquals(4, copies.map { it.id }.toSet().size)
            assertTrue(copies.all { it.id == UUID.fromString(it.id).toString() })
            assertEquals(bench, saved.exercises.single { it.id == bench.id })
        } finally {
            observer.cancelAndJoin()
        }

        db.close()
        val reopened = WorkoutRepository(WorkoutPlanRepository(open()))
        val restoredObserver = launch { reopened.observeStorage() }
        try {
            waitForStorage(reopened)
            val restored = reopened.data.value
            assertEquals(bench, restored.exercises.single { it.id == bench.id })
            val copies = restored.plans.filter { it.name == upper.name }
            assertEquals(2, copies.size)
            assertEquals(upper.exercises, copies.first().exercises)
            assertNotNull(reopened.startWorkout(copies.first().id))
        } finally {
            restoredObserver.cancelAndJoin()
        }
    }

    @Test fun invalidFilesAndDatabaseMetadataConflictsLeaveExistingRowsUnchanged() = runBlocking {
        val store = WorkoutPlanRepository(open())
        val workouts = WorkoutRepository(store)
        val observer = launch { workouts.observeStorage() }
        try {
            waitForStorage(workouts)
            val before = store.read()
            val initialState = workouts.data.value
            val json = JSONObject(PlanBackupSerializer.serialize(backup))
            json.getJSONArray("plans").getJSONObject(1).remove("dayOfWeek")
            val file = tempFile().apply { writeText(json.toString()) }
            val error = runCatching {
                workouts.importPlans(backupFiles.readBackup(Uri.fromFile(file)))
            }.exceptionOrNull()
            assertTrue(error is PlanBackupFormatException)
            assertEquals(before, store.read())
            assertEquals(initialState, workouts.data.value)

            val conflicting = backup.copy(exerciseMetadata = listOf(bench, bodyweight.copy(name = "Conflicting")))
            assertTrue(runCatching { workouts.importPlans(conflicting) }
                .exceptionOrNull() is ExerciseMetadataConflictException)
            assertEquals(before, store.read())
            assertEquals(initialState, workouts.data.value)
        } finally {
            observer.cancelAndJoin()
        }
    }

    @Test fun failureOfSecondPlanRollsBackFirstPlanAndNewCatalogRows() = runBlocking {
        val db = open()
        val store = WorkoutPlanRepository(db)
        val workouts = WorkoutRepository(store)
        val observer = launch { workouts.observeStorage() }
        try {
            waitForStorage(workouts)
            val before = store.read()
            val initialState = workouts.data.value
            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER reject_backup_test_plan
                BEFORE INSERT ON workout_plans
                WHEN NEW.name = 'Rest day'
                BEGIN SELECT RAISE(ABORT, 'backup rollback test'); END;
                """.trimIndent()
            )
            val failure = runCatching { workouts.importPlans(backup) }.exceptionOrNull()
            assertNotNull(failure)
            assertTrue(failure!!.message.orEmpty().contains("backup rollback test"))
            assertEquals(before, store.read())
            assertEquals(initialState, workouts.data.value)
            assertFalse(db.planDao().getCatalogExercises().any { it.id == bench.id })

            db.openHelper.writableDatabase.execSQL("DROP TRIGGER reject_backup_test_plan")
            assertEquals(2, workouts.importPlans(backup))
        } finally {
            observer.cancelAndJoin()
        }
    }

    @Test fun rejectsOversizedMissingEmptyAndInvalidUtf8Files() = runBlocking {
        val file = tempFile()
        val uri = Uri.fromFile(file)
        val empty = runCatching { backupFiles.readBackup(uri) }.exceptionOrNull() as PlanBackupFileException
        assertEquals(PlanBackupFileIssue.EMPTY, empty.issue)

        file.writeBytes(byteArrayOf(0xc3.toByte(), 0x28))
        assertTrue(runCatching { backupFiles.readBackup(uri) }.exceptionOrNull() is PlanBackupFormatException)

        file.writeBytes(ByteArray(2 * 1024 * 1024 + 1))
        val tooLarge = runCatching { backupFiles.readBackup(uri) }.exceptionOrNull() as PlanBackupFileException
        assertEquals(PlanBackupFileIssue.TOO_LARGE, tooLarge.issue)

        assertTrue(file.delete())
        val missing = runCatching { backupFiles.readBackup(uri) }.exceptionOrNull() as PlanBackupFileException
        assertEquals(PlanBackupFileIssue.NOT_FOUND, missing.issue)
    }

    private suspend fun waitForStorage(workouts: WorkoutRepository) {
        val loaded = withTimeout(10_000) { workouts.data.first { !it.isLoading } }
        assertFalse(loaded.storageError)
    }

    private fun open(): FitTrackDatabase =
        Room.databaseBuilder(context, FitTrackDatabase::class.java, databaseName).build()
            .also { database = it }

    private fun tempFile(): File = File.createTempFile("fittrack-plan-backup-", ".json", context.cacheDir)
        .also { files += it }
}
