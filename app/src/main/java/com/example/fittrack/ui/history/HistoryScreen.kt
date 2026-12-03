package com.example.fittrack.ui.history

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.fittrack.R
import com.example.fittrack.ui.components.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val CSV_MIME_TYPE = "text/csv"
private const val CSV_FILE_NAME = "fittrack_history.csv"

internal fun formatWorkoutDate(timestamp: Long): String =
    SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.ENGLISH).format(Date(timestamp))

@Composable
fun HistoryScreen(viewModel: HistoryViewModel, openExercise: (String) -> Unit, onOpenCatalog: () -> Unit = {}) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    val sessions = data.sessions.filter { it.isFinished }.sortedByDescending { it.finishedAt }
    val bestWeights = viewModel.bestWeights(sessions)
    val exerciseIds = bestWeights.keys.toList()
    val chartExercise = exerciseIds.firstOrNull()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { ScreenHeading("Every rep counts", "Your", "history.") }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(stringResource(R.string.workouts_count), sessions.size.toString(), Modifier.weight(1f), Icons.Outlined.LocalFireDepartment)
            StatCard("Volume, kg", String.format(Locale.ENGLISH, "%,.0f", sessions.sumOf { it.totalVolumeKg() }),
                Modifier.weight(1f), Icons.Outlined.FitnessCenter)
        } }
        if (sessions.isEmpty()) item { EmptyState(stringResource(R.string.no_history), stringResource(R.string.no_history_hint)) }
        if (sessions.isNotEmpty()) item { HistoryExportCard(viewModel) }
        if (chartExercise != null) item {
            FitTrackCard(Modifier.fillMaxWidth()) {
                Text(data.exercises.find { it.id == chartExercise }?.name ?: stringResource(R.string.exercise_unavailable),
                    style = MaterialTheme.typography.titleMedium)
                ProgressChart(viewModel.exerciseResults(sessions, chartExercise).map { it.bestWeight })
            }
        }
        if (exerciseIds.isNotEmpty()) item { SectionTitle(stringResource(R.string.exercise_progress)) }
        items(exerciseIds, key = { "progress_$it" }) { id ->
            Card(onClick = { openExercise(id) }, modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(data.exercises.find { it.id == id }?.name ?: stringResource(R.string.exercise_unavailable),
                        style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.best_weight, bestWeights.getValue(id)), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.view_progress), color = MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        if (sessions.isNotEmpty()) item { SectionTitle(stringResource(R.string.recent_workouts)) }
        items(sessions, key = { it.id }) { session ->
            var expanded by rememberSaveable(session.id) { mutableStateOf(false) }
            Card(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth().animateItem(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.tertiary)
                        Column(Modifier.weight(1f)) {
                            Text(session.planName ?: data.plans.find { it.id == session.planId }?.name ?: stringResource(R.string.workout),
                                style = MaterialTheme.typography.titleMedium)
                            Text(formatWorkoutDate(session.finishedAt ?: session.startedAt),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            if (expanded) "Hide set details" else "Show set details")
                    }
                    Text(stringResource(R.string.session_volume, session.totalVolumeKg()), style = MaterialTheme.typography.bodySmall)
                    AnimatedVisibility(visible = expanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            session.completedSets.groupBy { it.exerciseId }.forEach { (id, sets) ->
                                Text(data.exercises.find { it.id == id }?.name ?: stringResource(R.string.exercise_unavailable),
                                    style = MaterialTheme.typography.labelLarge)
                                sets.forEach { set -> Text(stringResource(R.string.completed_set, set.setNumber, set.weightKg, set.reps),
                                    style = MaterialTheme.typography.bodyMedium) }
                            }
                        }
                    }
                }
            }
        }
        item { FitTrackOutlinedButton(onClick = onOpenCatalog, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Icon(Icons.Outlined.GridView, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.exercise_catalog_title))
        } }
    }
}

/** Saves finished workouts as a CSV file chosen by the user, or shares a CSV copy with another app. */
@Composable
private fun HistoryExportCard(viewModel: HistoryViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportMessage by viewModel.exportMessage.collectAsStateWithLifecycle()
    var isPreparingShare by remember { mutableStateOf(false) }
    val shareFailed = stringResource(R.string.history_share_failed)
    val shareTitle = stringResource(R.string.history_share_title)

    val createCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(CSV_MIME_TYPE)
    ) { uri -> if (uri != null) viewModel.exportCsv(uri, context) }

    LaunchedEffect(exportMessage) {
        exportMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearExportMessage()
        }
    }

    FitTrackCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.history_export_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.history_export_hint), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FitTrackButton(onClick = { createCsvLauncher.launch(CSV_FILE_NAME) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.FileDownload, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.history_export_csv))
            }
            FitTrackOutlinedButton(
                onClick = {
                    isPreparingShare = true
                    scope.launch {
                        try {
                            val uri = withContext(Dispatchers.IO) {
                                createShareableCsv(context, viewModel.buildCsvText())
                            }
                            shareCsv(context, uri, shareTitle)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            Toast.makeText(context, shareFailed, Toast.LENGTH_SHORT).show()
                        } finally {
                            isPreparingShare = false
                        }
                    }
                },
                enabled = !isPreparingShare,
                modifier = Modifier.weight(1f).heightIn(min = 52.dp)
            ) {
                Icon(Icons.Outlined.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                Text(stringResource(if (isPreparingShare) R.string.history_share_preparing else R.string.history_share_csv))
            }
        }
    }
}

private fun createShareableCsv(context: Context, csvContent: String): Uri {
    val exportsDir = File(context.cacheDir, "exports")
    check(exportsDir.isDirectory || exportsDir.mkdirs()) { "Couldn't create the CSV export directory." }
    // One file name is reused, so old exports do not pile up in the cache.
    val csvFile = File(exportsDir, CSV_FILE_NAME)
    csvFile.writeText(csvContent, Charsets.UTF_8)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", csvFile)
}

private fun shareCsv(context: Context, uri: Uri, title: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = CSV_MIME_TYPE
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(CSV_FILE_NAME, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, title))
}
