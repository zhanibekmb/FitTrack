package com.example.fittrack.data.backup

import android.content.ContentResolver
import android.net.Uri
import com.example.fittrack.data.model.Exercise
import com.example.fittrack.data.model.WorkoutPlan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException

class PlanBackupRepository(private val contentResolver: ContentResolver) {
    suspend fun exportPlans(uri: Uri, plans: List<WorkoutPlan>, exercises: List<Exercise>): Int =
        withContext(Dispatchers.IO) {
            val snapshot = PlanBackup.fromSnapshot(plans, exercises)
            val bytes = PlanBackupSerializer.serialize(snapshot).toByteArray(Charsets.UTF_8)
            if (bytes.size > MAX_BACKUP_BYTES) throw PlanBackupFileException(PlanBackupFileIssue.TOO_LARGE)
            ensureActive()
            accessFile(PlanBackupFileIssue.WRITE_FAILED) {
                val stream = contentResolver.openOutputStream(uri, "wt")
                    ?: throw IOException("Could not open backup output stream")
                stream.use { it.write(bytes) }
            }
            snapshot.plans.size
        }

    suspend fun readBackup(uri: Uri): PlanBackup = withContext(Dispatchers.IO) {
        val bytes = accessFile(PlanBackupFileIssue.READ_FAILED) {
            val stream = contentResolver.openInputStream(uri)
                ?: throw IOException("Could not open backup input stream")
            stream.use { input ->
                val result = ByteArrayOutputStream()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (result.size() + count > MAX_BACKUP_BYTES) {
                        throw PlanBackupFileException(PlanBackupFileIssue.TOO_LARGE)
                    }
                    result.write(buffer, 0, count)
                }
                result.toByteArray()
            }
        }
        val text = try {
            Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
        } catch (error: CharacterCodingException) {
            throw PlanBackupFormatException(PlanBackupFormatIssue.INVALID, "Invalid UTF-8", error)
        }
        if (text.isBlank()) throw PlanBackupFileException(PlanBackupFileIssue.EMPTY)
        ensureActive()
        PlanBackupSerializer.deserialize(text)
    }

    private inline fun <T> accessFile(failure: PlanBackupFileIssue, operation: () -> T): T {
        try {
            return operation()
        } catch (error: FileNotFoundException) {
            throw PlanBackupFileException(PlanBackupFileIssue.NOT_FOUND, error)
        } catch (error: SecurityException) {
            throw PlanBackupFileException(PlanBackupFileIssue.PERMISSION, error)
        } catch (error: IOException) {
            throw PlanBackupFileException(failure, error)
        }
    }

    private companion object {
        const val MAX_BACKUP_BYTES = 2 * 1024 * 1024
    }
}

enum class PlanBackupFileIssue { NOT_FOUND, PERMISSION, TOO_LARGE, EMPTY, READ_FAILED, WRITE_FAILED }

class PlanBackupFileException(val issue: PlanBackupFileIssue, cause: Throwable? = null) :
    Exception(issue.name, cause)
