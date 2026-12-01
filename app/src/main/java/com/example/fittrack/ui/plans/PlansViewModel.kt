package com.example.fittrack.ui.plans

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittrack.R
import com.example.fittrack.data.backup.PlanBackupFileException
import com.example.fittrack.data.backup.PlanBackupFileIssue
import com.example.fittrack.data.backup.PlanBackupFormatException
import com.example.fittrack.data.backup.PlanBackupFormatIssue
import com.example.fittrack.data.model.PlannedExercise
import com.example.fittrack.data.model.CatalogExercise
import com.example.fittrack.data.repository.ExerciseMetadataConflictException
import com.example.fittrack.data.repository.FitTrackContainer
import com.example.fittrack.data.repository.WorkoutRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlanActionState(val saving: Boolean = false, val failed: Boolean = false)

sealed interface PlanBackupState {
    data object Idle : PlanBackupState
    data object Loading : PlanBackupState
    data class ExportSuccess(val count: Int) : PlanBackupState
    data class ImportSuccess(val count: Int) : PlanBackupState
    data class Error(@get:StringRes val message: Int) : PlanBackupState
}

class PlansViewModel(private val repository: WorkoutRepository = FitTrackContainer.repository) : ViewModel() {
    val data = repository.data
    private val _action = MutableStateFlow(PlanActionState())
    val action = _action.asStateFlow()

    private val _backupState = MutableStateFlow<PlanBackupState>(PlanBackupState.Idle)
    val backupState = _backupState.asStateFlow()

    fun exportPlans(uri: Uri) = runBackup(
        invalidFormat = R.string.plan_backup_export_invalid,
        failure = R.string.plan_backup_write_failed
    ) {
        val snapshot = data.value
        check(!snapshot.isLoading && !snapshot.storageError)
        val count = FitTrackContainer.planBackupRepository.exportPlans(
            uri, snapshot.plans, snapshot.exercises
        )
        PlanBackupState.ExportSuccess(count)
    }

    fun importPlans(uri: Uri) = runBackup(
        invalidFormat = R.string.plan_backup_invalid_json,
        failure = R.string.plan_backup_database_failed
    ) {
        val backup = FitTrackContainer.planBackupRepository.readBackup(uri)
        PlanBackupState.ImportSuccess(repository.importPlans(backup))
    }

    fun dismissBackupFeedback() {
        if (_backupState.value != PlanBackupState.Loading) _backupState.value = PlanBackupState.Idle
    }

    private fun runBackup(
        @StringRes invalidFormat: Int,
        @StringRes failure: Int,
        operation: suspend () -> PlanBackupState
    ) {
        if (_backupState.value == PlanBackupState.Loading || _action.value.saving) return
        _backupState.value = PlanBackupState.Loading
        viewModelScope.launch {
            try {
                _backupState.value = operation()
            } catch (cancelled: CancellationException) {
                _backupState.value = PlanBackupState.Idle
                throw cancelled
            } catch (error: PlanBackupFileException) {
                _backupState.value = PlanBackupState.Error(fileErrorMessage(error.issue))
            } catch (error: PlanBackupFormatException) {
                val message = if (error.issue == PlanBackupFormatIssue.UNSUPPORTED_VERSION) {
                    R.string.plan_backup_unsupported_version
                } else invalidFormat
                _backupState.value = PlanBackupState.Error(message)
            } catch (_: ExerciseMetadataConflictException) {
                _backupState.value = PlanBackupState.Error(R.string.plan_backup_metadata_conflict)
            } catch (_: Exception) {
                _backupState.value = PlanBackupState.Error(failure)
            }
        }
    }

    @StringRes
    private fun fileErrorMessage(issue: PlanBackupFileIssue): Int = when (issue) {
        PlanBackupFileIssue.NOT_FOUND -> R.string.plan_backup_not_found
        PlanBackupFileIssue.PERMISSION -> R.string.plan_backup_permission_denied
        PlanBackupFileIssue.TOO_LARGE -> R.string.plan_backup_too_large
        PlanBackupFileIssue.EMPTY -> R.string.plan_backup_empty_file
        PlanBackupFileIssue.READ_FAILED -> R.string.plan_backup_read_failed
        PlanBackupFileIssue.WRITE_FAILED -> R.string.plan_backup_write_failed
    }

    fun createPlan(name: String, dayOfWeek: Int, onSaved: (String) -> Unit) = save {
        onSaved(repository.createPlan(name, dayOfWeek).id)
        true
    }

    fun editPlan(planId: String, name: String, dayOfWeek: Int, onSaved: () -> Unit) = save {
        repository.editPlan(planId, name, dayOfWeek).also { if (it) onSaved() }
    }

    fun deletePlan(planId: String, onDeleted: () -> Unit) = save {
        repository.deletePlan(planId).also { if (it) onDeleted() }
    }

    fun addExercise(planId: String, exerciseId: String, sets: Int, reps: Int, weightKg: Double,
                    onSaved: () -> Unit) = save {
        repository.addExerciseToPlan(planId, exerciseId, sets, reps, weightKg).also { if (it) onSaved() }
    }

    fun editExercise(planId: String, index: Int, exercise: PlannedExercise, onSaved: () -> Unit) = save {
        repository.editPlannedExercise(planId, index, exercise).also { if (it) onSaved() }
    }

    fun addCatalogExercise(planId: String, exercise: CatalogExercise, sets: Int, reps: Int,
                           weightKg: Double, onSaved: () -> Unit) = save {
        repository.addCatalogExerciseToPlan(planId, exercise, sets, reps, weightKg).also { if (it) onSaved() }
    }

    fun removeExercise(planId: String, index: Int) = save { repository.removePlannedExercise(planId, index) }

    private fun save(action: suspend () -> Boolean) {
        if (_action.value.saving || _backupState.value == PlanBackupState.Loading) return
        _action.value = PlanActionState(saving = true)
        viewModelScope.launch {
            try {
                _action.value = PlanActionState(failed = !action())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _action.value = PlanActionState(failed = true)
            } finally {
                _action.value = _action.value.copy(saving = false)
            }
        }
    }
}
