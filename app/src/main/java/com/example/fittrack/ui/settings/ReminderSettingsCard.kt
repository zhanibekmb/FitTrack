package com.example.fittrack.ui.settings

import com.example.fittrack.ui.components.FitTrackTextButton

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.fittrack.R
import com.example.fittrack.data.model.ReminderSettings
import com.example.fittrack.reminder.ReminderNotifier
import java.util.Calendar

/** What to do after the user answers the notification permission dialog. */
private enum class PendingAction { ENABLE, TEST }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSettingsCard(
    reminder: ReminderSettings,
    saveFailed: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    onSendTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var canNotify by remember { mutableStateOf(ReminderNotifier.canNotify(context)) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var pendingAction by rememberSaveable { mutableStateOf<PendingAction?>(null) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var testSent by rememberSaveable { mutableStateOf(false) }

    // The user may change notification access in system settings and come back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { canNotify = ReminderNotifier.canNotify(context) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        canNotify = ReminderNotifier.canNotify(context)
        permissionDenied = !granted
        if (granted) {
            when (pendingAction) {
                PendingAction.ENABLE -> onEnabledChange(true)
                PendingAction.TEST -> {
                    onSendTest()
                    testSent = true
                }
                null -> Unit
            }
        }
        pendingAction = null
    }

    fun runWithPermission(action: PendingAction, block: () -> Unit) {
        if (needsNotificationPermission(context)) {
            pendingAction = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            block()
        }
    }

    val timeText = remember(reminder.hour, reminder.minute) {
        val time = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, reminder.hour)
            set(Calendar.MINUTE, reminder.minute)
        }
        DateFormat.getTimeFormat(context).format(time.time)
    }

    Column(modifier) {
        Text(stringResource(R.string.reminder_section), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Row(
                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 56.dp)
                    .toggleable(
                        value = reminder.enabled,
                        role = Role.Switch,
                        onValueChange = { enable ->
                            if (enable) {
                                runWithPermission(PendingAction.ENABLE) { onEnabledChange(true) }
                            } else {
                                onEnabledChange(false)
                            }
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(stringResource(R.string.reminder_switch))
                    Text(
                        stringResource(R.string.reminder_switch_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = reminder.enabled, onCheckedChange = null)
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp)
                    .clickable(role = Role.Button) { showTimePicker = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.reminder_time), modifier = Modifier.weight(1f))
                Text(
                    timeText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            HorizontalDivider()
            FitTrackTextButton(
                onClick = {
                    runWithPermission(PendingAction.TEST) {
                        onSendTest()
                        testSent = true
                    }
                },
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Text(stringResource(R.string.reminder_test))
            }
        }

        if (testSent && canNotify) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.reminder_test_sent), style = MaterialTheme.typography.bodySmall)
        }
        if (!canNotify && (reminder.enabled || permissionDenied)) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.reminder_notifications_blocked),
                color = MaterialTheme.colorScheme.error
            )
            FitTrackTextButton(onClick = { openNotificationSettings(context) }) {
                Text(stringResource(R.string.reminder_open_settings))
            }
        }
        if (saveFailed) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.reminder_save_failed), color = MaterialTheme.colorScheme.error)
        }
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = reminder.hour,
            initialMinute = reminder.minute,
            is24Hour = DateFormat.is24HourFormat(context)
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.reminder_pick_time)) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                FitTrackTextButton(onClick = {
                    onTimeChange(pickerState.hour, pickerState.minute)
                    showTimePicker = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                FitTrackTextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

private fun needsNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

private fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    }
    context.startActivity(intent)
}
