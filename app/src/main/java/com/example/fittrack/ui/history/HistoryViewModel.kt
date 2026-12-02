package com.example.fittrack.ui.history

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittrack.data.export.HistoryCsvExporter
import com.example.fittrack.data.model.CompletedSet
import com.example.fittrack.data.model.WorkoutSession
import com.example.fittrack.data.repository.FitTrackContainer
import com.example.fittrack.data.repository.WorkoutRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ExerciseResult(
    val session: WorkoutSession,
    val sets: List<CompletedSet>,
    val bestWeight: Double
)

class HistoryViewModel(
    repository: WorkoutRepository = FitTrackContainer.repository,
    private val csvExporter: HistoryCsvExporter = HistoryCsvExporter()
) : ViewModel() {

    val data = repository.data

    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    fun bestWeights(sessions: List<WorkoutSession>): Map<String, Double> {
        val weights = mutableMapOf<String, Double>()

        for (session in sessions) {
            for (set in session.completedSets) {
                val best = weights[set.exerciseId]
                if (best == null || set.weightKg > best) {
                    weights[set.exerciseId] = set.weightKg
                }
            }
        }

        return weights
    }

    fun exerciseResults(
        sessions: List<WorkoutSession>,
        exerciseId: String
    ): List<ExerciseResult> {
        val results = mutableListOf<ExerciseResult>()

        for (session in sessions.sortedBy { it.finishedAt }) {
            val sets = session.completedSets.filter { it.exerciseId == exerciseId }

            if (sets.isNotEmpty()) {
                results.add(
                    ExerciseResult(
                        session = session,
                        sets = sets,
                        bestWeight = sets.maxOf { it.weightKg }
                    )
                )
            }
        }

        return results
    }

    fun exportCsv(
        uri: Uri,
        sessions: List<WorkoutSession>,
        context: Context
    ) {
        val resolver = context.contentResolver

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val stream = resolver.openOutputStream(uri, "wt")
                        ?: error("Couldn't open the file for writing.")

                    csvExporter.exportWorkoutSessionsToStream(sessions, stream)
                }
                _exportMessage.value = "Workout history exported."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val detail = e.localizedMessage
                _exportMessage.value = if (detail.isNullOrBlank()) {
                    "Couldn't export workout history."
                } else {
                    "Couldn't export workout history. $detail"
                }
            }
        }
    }

    fun buildCsvText(sessions: List<WorkoutSession>): String =
        csvExporter.buildWorkoutSessionsCsv(sessions)

    fun clearExportMessage() {
        _exportMessage.value = null
    }
}