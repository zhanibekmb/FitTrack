package com.example.fittrack.ui.history

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.fittrack.data.model.WorkoutSession
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CSV_MIME_TYPE = "text/csv"
private const val CSV_FILE_NAME = "fittrack_history.csv"

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    sessions: List<WorkoutSession> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportMessage by viewModel.exportMessage.collectAsState()
    var isPreparingShare by remember { mutableStateOf(false) }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(CSV_MIME_TYPE)
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsv(
                uri = uri,
                sessions = sessions,
                context = context
            )
        }
    }

    LaunchedEffect(exportMessage) {
        exportMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearExportMessage()
        }
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { createCsvLauncher.launch(CSV_FILE_NAME) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Export CSV")
                }

                OutlinedButton(
                    onClick = {
                        isPreparingShare = true
                        scope.launch {
                            try {
                                val uri = withContext(Dispatchers.IO) {
                                    val csvContent = viewModel.buildCsvText(sessions)
                                    createShareableCsv(context, csvContent)
                                }
                                shareCsv(context, uri)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    "Couldn't share the CSV file.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } finally {
                                isPreparingShare = false
                            }
                        }
                    },
                    enabled = !isPreparingShare,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isPreparingShare) "Preparing…" else "Share CSV")
                }
            }
        }
    }
}

private fun createShareableCsv(context: Context, csvContent: String): Uri {
    val exportsDir = File(context.cacheDir, "exports")
    check(exportsDir.isDirectory || exportsDir.mkdirs() || exportsDir.isDirectory) {
        "Couldn't create the CSV export directory."
    }

    val csvFile = File.createTempFile("fittrack_history_", ".csv", exportsDir)
    try {
        csvFile.writeText(csvContent, Charsets.UTF_8)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )
    } catch (e: Exception) {
        csvFile.delete()
        throw e
    }
}

private fun shareCsv(context: Context, uri: Uri) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = CSV_MIME_TYPE
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(CSV_FILE_NAME, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    context.startActivity(Intent.createChooser(shareIntent, "Share workout history"))
}