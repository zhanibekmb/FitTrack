package com.example.fittrack.ui.exercises

import com.example.fittrack.ui.components.FitTrackButton
import com.example.fittrack.ui.components.FitTrackTextButton

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.fittrack.R
import com.example.fittrack.data.model.CatalogCredit
import com.example.fittrack.data.model.CatalogExercise

@Composable
internal fun ExerciseCatalogItem(exercise: CatalogExercise, selectionMode: Boolean = true, onSelect: () -> Unit) {
    var showCredits by rememberSaveable { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ExerciseThumbnail(exercise)
            Text(exercise.name, style = MaterialTheme.typography.titleMedium)
            Text(exercise.muscleGroup ?: stringResource(R.string.exercise_catalog_unknown_muscles),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (exercise.equipment.isNotEmpty()) Text(exercise.equipment.joinToString(),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FitTrackButton(onClick = onSelect, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(if (selectionMode) stringResource(R.string.exercise_catalog_select) else "Details")
            }
            FitTrackTextButton(onClick = { showCredits = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.exercise_catalog_credits))
            }
        }
    }
    if (showCredits) {
        AlertDialog(
            onDismissRequest = { showCredits = false },
            title = { Text(stringResource(R.string.exercise_catalog_credits)) },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CreditDetails(exercise.credit, stringResource(R.string.exercise_catalog_wger_source))
                    exercise.image?.let { image ->
                        Text(
                            stringResource(R.string.exercise_catalog_image_credit),
                            style = MaterialTheme.typography.titleMedium
                        )
                        CreditDetails(image.credit, stringResource(R.string.exercise_catalog_original_image))
                    }
                }
            },
            confirmButton = {
                FitTrackTextButton(onClick = { showCredits = false }) {
                    Text(stringResource(R.string.exercise_catalog_close))
                }
            }
        )
    }
}

@Composable
private fun ExerciseThumbnail(exercise: CatalogExercise) {
    val imageUrl = exercise.image?.url
    var loaded by remember(imageUrl) { mutableStateOf(false) }
    val placeholder = painterResource(R.drawable.ic_exercise_image_placeholder)
    AsyncImage(
        model = imageUrl,
        contentDescription = if (loaded) stringResource(R.string.exercise_catalog_image_alt, exercise.name) else null,
        placeholder = placeholder,
        error = placeholder,
        fallback = placeholder,
        onSuccess = { loaded = true },
        onError = { loaded = false },
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxWidth().aspectRatio(1.3f)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

@Composable
private fun CreditDetails(credit: CatalogCredit, sourceLabel: String) {
    val uriHandler = LocalUriHandler.current
    Column {
        Text(credit.title, style = MaterialTheme.typography.titleSmall)
        if (credit.authors.isNotEmpty()) {
            Text(stringResource(R.string.exercise_catalog_credit_by, credit.authors.joinToString()))
        }
        FitTrackTextButton(onClick = { uriHandler.openUri(credit.sourceUrl) }) { Text(sourceLabel) }
        credit.license?.let { license ->
            FitTrackTextButton(onClick = { uriHandler.openUri(license.url) }) { Text(license.name) }
        }
    }
}
