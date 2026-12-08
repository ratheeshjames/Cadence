package com.studio.cadence.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.cadence.data.local.entity.AppThemeMode
import com.studio.cadence.data.preferences.UserPreferences
import com.studio.cadence.data.preferences.UserPreferencesRepository
import com.studio.cadence.platform.CadenceDataPortabilityManager
import com.studio.cadence.platform.CadenceReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val portabilityManager: CadenceDataPortabilityManager,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UserPreferences(),
        )

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricAppLockEnabled(enabled)
            _statusMessage.value = if (enabled) {
                "Biometric App Lock enabled."
            } else {
                "Biometric App Lock disabled."
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicColorEnabled(enabled) }
    }

    fun updatePomodoroDurations(focusMin: Int, shortMin: Int, longMin: Int) {
        viewModelScope.launch {
            preferencesRepository.setPomodoroDurations(focusMin, shortMin, longMin)
        }
    }

    fun setDailyFocusGoal(minutes: Int) {
        viewModelScope.launch { preferencesRepository.setDailyFocusGoalMinutes(minutes) }
    }

    fun setContinuousMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setContinuousPomodoroMode(enabled) }
    }

    fun setSoundAlertEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setPomodoroSoundAlertEnabled(enabled) }
    }

    fun updateDailyReminder(context: Context, enabled: Boolean, minutesOfDay: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyReminder(enabled, minutesOfDay)
            if (enabled) {
                val scheduled = CadenceReminderScheduler.scheduleDailyReminder(
                    context = context,
                    minutesOfDay = minutesOfDay,
                )
                _statusMessage.value = if (scheduled) {
                    "Daily reminder scheduled."
                } else {
                    "Reminder saved; grant exact alarm permission in system settings if needed."
                }
            } else {
                CadenceReminderScheduler.cancelReminder(context)
                _statusMessage.value = "Daily reminder turned off."
            }
        }
    }

    fun exportJsonBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching { portabilityManager.exportJsonBackup(context, uri) }
                .onSuccess { res ->
                    _statusMessage.value = "Backed up ${res.tasksCount} tasks, ${res.habitsCount} habits, and ${res.focusSessionsCount} sessions."
                }
                .onFailure { err ->
                    _statusMessage.value = "Backup failed: ${err.localizedMessage ?: "Unknown error"}"
                }
            _isBusy.value = false
        }
    }

    fun importJsonBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching { portabilityManager.importJsonBackup(context, uri) }
                .onSuccess { res ->
                    _statusMessage.value = "Restored ${res.tasksCount} tasks, ${res.habitsCount} habits, and ${res.focusSessionsCount} sessions."
                }
                .onFailure { err ->
                    _statusMessage.value = "Restore failed: ${err.localizedMessage ?: "Invalid backup JSON"}"
                }
            _isBusy.value = false
        }
    }

    fun exportCsvTasks(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching { portabilityManager.exportTasksCsv(context, uri) }
                .onSuccess { count ->
                    _statusMessage.value = "Exported $count tasks to CSV."
                }
                .onFailure { err ->
                    _statusMessage.value = "CSV export failed: ${err.localizedMessage ?: "Unknown error"}"
                }
            _isBusy.value = false
        }
    }

    fun printChecklist(context: Context) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching { portabilityManager.printTaskChecklist(context) }
                .onSuccess {
                    _statusMessage.value = "Opened Android Print dialog for monochrome checklist."
                }
                .onFailure { err ->
                    _statusMessage.value = "Unable to start print job: ${err.localizedMessage ?: "Unknown error"}"
                }
            _isBusy.value = false
        }
    }
}
