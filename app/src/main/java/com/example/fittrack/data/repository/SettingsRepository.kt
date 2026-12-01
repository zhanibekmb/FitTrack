package com.example.fittrack.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.fittrack.data.model.ReminderSettings
import com.example.fittrack.data.model.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import java.io.IOException

private val Context.settingsDataStore by preferencesDataStore(name = "fittrack_settings")
private val themeKey = stringPreferencesKey("theme_mode")
private val reminderEnabledKey = booleanPreferencesKey("reminder_enabled")
private val reminderHourKey = intPreferencesKey("reminder_hour")
private val reminderMinuteKey = intPreferencesKey("reminder_minute")

class SettingsRepository(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    val themeMode: Flow<ThemeMode> = dataStore.data
        .map { preferences ->
            val savedTheme = preferences[themeKey]
            ThemeMode.entries.find { it.name == savedTheme } ?: ThemeMode.SYSTEM
        }
        .retryWhen { error, _ ->
            if (error !is IOException) return@retryWhen false
            // Let the app open with the system theme while a read is retried.
            emit(ThemeMode.SYSTEM)
            delay(1_000)
            true
        }

    val reminderSettings: Flow<ReminderSettings> = dataStore.data
        .map { preferences ->
            // Out-of-range values fall back to the default time instead of crashing.
            ReminderSettings(
                enabled = preferences[reminderEnabledKey] ?: false,
                hour = preferences[reminderHourKey]?.takeIf { it in 0..23 }
                    ?: ReminderSettings.DEFAULT_HOUR,
                minute = preferences[reminderMinuteKey]?.takeIf { it in 0..59 }
                    ?: ReminderSettings.DEFAULT_MINUTE
            )
        }
        .distinctUntilChanged()
        .retryWhen { error, _ ->
            if (error !is IOException) return@retryWhen false
            emit(ReminderSettings())
            delay(1_000)
            true
        }

    suspend fun saveTheme(mode: ThemeMode) {
        dataStore.edit { preferences ->
            preferences[themeKey] = mode.name
        }
    }

    suspend fun saveReminder(settings: ReminderSettings) {
        dataStore.edit { preferences ->
            preferences[reminderEnabledKey] = settings.enabled
            preferences[reminderHourKey] = settings.hour
            preferences[reminderMinuteKey] = settings.minute
        }
    }
}
