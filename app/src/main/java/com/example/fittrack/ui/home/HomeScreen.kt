package com.example.fittrack.ui.home

import com.example.fittrack.ui.components.FitTrackButton
import com.example.fittrack.ui.components.FitTrackOutlinedButton

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.fittrack.R
import com.example.fittrack.ui.components.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeScreen(uiState: HomeUiState, onOpenPlans: () -> Unit, onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit, onResumeWorkout: (String) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)) {
        val date = remember(uiState.today) { SimpleDateFormat("EEEE, MMMM d", Locale.ENGLISH).format(Calendar.getInstance().time) }
        ScreenHeading(date, "Your work.", "Your progress.")
        TrainingWeek(uiState.today, uiState.scheduledDays)
        val activeId = uiState.activePlanId
        val todayPlan = uiState.todayPlans.firstOrNull()
        if (todayPlan != null || activeId != null) {
            val planId = activeId ?: todayPlan!!.id
            Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer)) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(if (activeId != null) R.string.active_workout else R.string.today_workout).uppercase(Locale.ENGLISH),
                            style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                        Text("//", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Text((uiState.activePlanName ?: todayPlan?.name ?: stringResource(R.string.workout)).uppercase(Locale.ENGLISH),
                        style = MaterialTheme.typography.displayLarge)
                    if (todayPlan != null && activeId == null) Text(pluralStringResource(
                        R.plurals.plans_exercise_count, todayPlan.exercises.size, todayPlan.exercises.size),
                        style = MaterialTheme.typography.bodyMedium)
                    FitTrackButton(onClick = { onResumeWorkout(planId) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(stringResource(if (activeId != null) R.string.resume_workout else R.string.start_workout), Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, null)
                    }
                }
            }
        } else EmptyState(stringResource(R.string.rest_day), "Recover today. Your next workout is waiting in Plans.",
            Icons.Outlined.SelfImprovement, stringResource(R.string.open_plans), onOpenPlans)
        AnimatedVisibility(visible = uiState.todayPlans.size > 1 && activeId == null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.todayPlans.drop(1).forEach { plan ->
                    FitTrackOutlinedButton(onClick = { onResumeWorkout(plan.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(plan.name)
                    }
                }
            }
        }
        SectionTitle("Your numbers", "All time")
        BoxWithConstraints {
            val compact = maxWidth < 340.dp || LocalDensity.current.fontScale > 1.2f
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(stringResource(R.string.plans_count), uiState.totalPlans.toString(), Modifier.weight(1f), Icons.Outlined.CalendarMonth)
                    StatCard(stringResource(R.string.workouts_count), uiState.completedWorkouts.toString(), Modifier.weight(1f), Icons.Outlined.LocalFireDepartment)
                    if (!compact) StatCard("Volume, kg", compactVolume(uiState.totalVolumeKg), Modifier.weight(1f), Icons.Outlined.FitnessCenter)
                }
                if (compact) StatCard(stringResource(R.string.total_volume),
                    stringResource(R.string.volume_value, String.format(Locale.ENGLISH, "%.1f", uiState.totalVolumeKg)),
                    Modifier.fillMaxWidth(), Icons.Outlined.FitnessCenter)
            }
        }
    }
}

private fun compactVolume(value: Double): String = when {
    value >= 1_000_000 -> String.format(Locale.ENGLISH, "%.1fm", value / 1_000_000)
    value >= 10_000 -> String.format(Locale.ENGLISH, "%.1fk", value / 1_000)
    else -> String.format(Locale.ENGLISH, "%,.0f", value)
}

@Composable
private fun TrainingWeek(today: Int, scheduledDays: Set<Int>) {
    val dates = remember(today) {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, 1 - today)
        (1..7).map { calendar.get(Calendar.DAY_OF_MONTH).also { calendar.add(Calendar.DAY_OF_MONTH, 1) } }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, day ->
            val selected = today == i + 1
            Surface(Modifier.weight(1f), shape = MaterialTheme.shapes.extraLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant) {
                Column(Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(day, style = MaterialTheme.typography.labelSmall)
                    Text(dates[i].toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(if (i + 1 in scheduledDays) "•" else "·", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
