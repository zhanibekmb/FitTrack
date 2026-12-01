package com.example.fittrack.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittrack.data.model.ReminderSettings
import com.example.fittrack.data.model.ThemeMode
import com.example.fittrack.data.repository.FitTrackContainer
import com.example.fittrack.reminder.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FitTrackContainer.settingsRepository(application)
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.themeMode.collect { mode ->
                _uiState.update { it.copy(themeMode = mode, isLoading = false) }
            }
        }
        viewModelScope.launch {
            repository.reminderSettings.collect { reminder ->
                _uiState.update { it.copy(reminder = reminder) }
            }
        }
    }

    fun selectTheme(mode: ThemeMode) {
        viewModelScope.launch {
            _uiState.update { it.copy(saveFailed = false) }
            try {
                repository.saveTheme(mode)
            } catch (_: IOException) {
                _uiState.update { it.copy(saveFailed = true) }
            }
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        saveReminder(_uiState.value.reminder.copy(enabled = enabled))
    }

    fun setReminderTime(hour: Int, minute: Int) {
        if (hour !in 0..23 || minute !in 0..59) return
        saveReminder(_uiState.value.reminder.copy(hour = hour, minute = minute))
    }

    /** Runs the reminder worker once now, so notifications can be checked without waiting a day. */
    fun sendTestReminder() {
        ReminderScheduler.sendTest(getApplication())
    }

    // Save first, then schedule: WorkManager always follows what is stored in DataStore.
    private fun saveReminder(reminder: ReminderSettings) {
        viewModelScope.launch {
            _uiState.update { it.copy(reminderSaveFailed = false) }
            try {
                repository.saveReminder(reminder)
                ReminderScheduler.apply(getApplication(), reminder)
            } catch (_: IOException) {
                _uiState.update { it.copy(reminderSaveFailed = true) }
            }
        }
    }
}
