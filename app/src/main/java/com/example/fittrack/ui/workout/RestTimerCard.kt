package com.example.fittrack.ui.workout

import com.example.fittrack.ui.components.FitTrackButton
import com.example.fittrack.ui.components.FitTrackTextButton
import com.example.fittrack.ui.components.FitTrackOutlinedButton

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.fittrack.R
import com.example.fittrack.ui.components.FitTrackCard
import com.example.fittrack.ui.components.SectionTitle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RestTimerCard(state: RestTimerState, onDuration: (Int) -> Boolean, onStart: () -> Unit,
    onPause: () -> Unit, onReset: () -> Unit, onSkip: () -> Unit) {
    var customSeconds by rememberSaveable { mutableStateOf("") }
    var invalid by rememberSaveable { mutableStateOf(false) }
    var customExpanded by rememberSaveable { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = (state.remainingSeconds.toFloat() / state.durationSeconds.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(250), label = "rest progress")
    FitTrackCard(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.rest_timer), stringResource(R.string.rest_seconds, state.durationSeconds))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(156.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxSize(),
                    strokeWidth = 7.dp, trackColor = MaterialTheme.colorScheme.outlineVariant,
                    color = MaterialTheme.colorScheme.tertiary)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(String.format(Locale.ENGLISH, "%02d:%02d", state.remainingSeconds / 60, state.remainingSeconds % 60),
                        style = MaterialTheme.typography.displayMedium)
                    Text("REST & RESET", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        AnimatedVisibility(visible = state.finished) {
            Text(stringResource(R.string.rest_complete), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.tertiary)
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(60, 90, 120).forEach { seconds ->
                FilterChip(selected = state.durationSeconds == seconds, onClick = { onDuration(seconds) },
                    label = { Text(stringResource(R.string.rest_seconds, seconds)) }, modifier = Modifier.heightIn(min = 48.dp))
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FitTrackButton(onClick = if (state.running) onPause else onStart, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(if (state.running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(if (state.running) R.string.rest_pause else R.string.rest_start))
            }
            FitTrackOutlinedButton(onClick = onReset, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.rest_reset)) }
            FitTrackTextButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.rest_skip)) }
        }
        FitTrackTextButton(onClick = { customExpanded = !customExpanded }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.rest_custom))
        }
        AnimatedVisibility(visible = customExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = customSeconds, onValueChange = { customSeconds = it; invalid = false },
                    label = { Text(stringResource(R.string.rest_custom)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                    isError = invalid, supportingText = if (invalid) {{ Text(stringResource(R.string.rest_custom_error)) }} else null,
                    modifier = Modifier.fillMaxWidth())
                FitTrackTextButton(onClick = {
                    val seconds = customSeconds.trim().toIntOrNull()
                    invalid = seconds == null || !onDuration(seconds)
                    if (!invalid) customExpanded = false
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.rest_apply)) }
            }
        }
    }
}
