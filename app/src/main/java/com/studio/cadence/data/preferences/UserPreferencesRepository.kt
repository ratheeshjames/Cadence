package com.studio.cadence.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.studio.cadence.data.local.entity.AmbientSoundscape
import com.studio.cadence.data.local.entity.AppThemeMode
import com.studio.cadence.data.local.entity.TaskGroupOption
import com.studio.cadence.data.local.entity.TaskSortOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class UserPreferences(
    // Pomodoro Settings
    val pomodoroFocusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val dailyFocusGoalMinutes: Int = 120,
    val continuousPomodoroMode: Boolean = false,
    val pomodoroSoundAlertEnabled: Boolean = true,
    val selectedSoundscape: AmbientSoundscape = AmbientSoundscape.NONE,
    // Strict Mode Toggles
    val strictModeEnabled: Boolean = false,
    val keepScreenAwake: Boolean = true,
    val flipToFocusEnabled: Boolean = false,
    val strictExitWarningEnabled: Boolean = true,
    // Reminders & Security
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderMinutes: Int = 9 * 60,
    val biometricAppLockEnabled: Boolean = false,
    // Appearance
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = true,
    // Active View Display Settings
    val taskLayoutMode: com.studio.cadence.data.local.entity.ProjectViewMode =
        com.studio.cadence.data.local.entity.ProjectViewMode.LIST,
    val taskGroupOption: TaskGroupOption = TaskGroupOption.SECTION,
    val taskSortOption: TaskSortOption = TaskSortOption.MANUAL,
    val showCompletedTasks: Boolean = true,
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val POMODORO_FOCUS_MINUTES = intPreferencesKey("pomodoro_focus_minutes")
        val SHORT_BREAK_MINUTES = intPreferencesKey("short_break_minutes")
        val LONG_BREAK_MINUTES = intPreferencesKey("long_break_minutes")
        val DAILY_FOCUS_GOAL_MINUTES = intPreferencesKey("daily_focus_goal_minutes")
        val CONTINUOUS_POMODORO = booleanPreferencesKey("continuous_pomodoro_mode")
        val POMODORO_SOUND_ALERT = booleanPreferencesKey("pomodoro_sound_alert_enabled")
        val SOUNDSCAPE = stringPreferencesKey("selected_soundscape")

        val STRICT_MODE_ENABLED = booleanPreferencesKey("strict_mode_enabled")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val FLIP_TO_FOCUS = booleanPreferencesKey("flip_to_focus_enabled")
        val STRICT_EXIT_WARNING = booleanPreferencesKey("strict_exit_warning_enabled")

        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_MINUTES = intPreferencesKey("daily_reminder_minutes")
        val BIOMETRIC_APP_LOCK = booleanPreferencesKey("biometric_app_lock_enabled")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")

        val TASK_LAYOUT_MODE = stringPreferencesKey("task_layout_mode")
        val TASK_GROUP_OPTION = stringPreferencesKey("task_group_option")
        val TASK_SORT_OPTION = stringPreferencesKey("task_sort_option")
        val SHOW_COMPLETED_TASKS = booleanPreferencesKey("show_completed_tasks")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            pomodoroFocusMinutes = prefs[Keys.POMODORO_FOCUS_MINUTES] ?: 25,
            shortBreakMinutes = prefs[Keys.SHORT_BREAK_MINUTES] ?: 5,
            longBreakMinutes = prefs[Keys.LONG_BREAK_MINUTES] ?: 15,
            dailyFocusGoalMinutes = prefs[Keys.DAILY_FOCUS_GOAL_MINUTES] ?: 120,
            continuousPomodoroMode = prefs[Keys.CONTINUOUS_POMODORO] ?: false,
            pomodoroSoundAlertEnabled = prefs[Keys.POMODORO_SOUND_ALERT] ?: true,
            selectedSoundscape = prefs[Keys.SOUNDSCAPE]
                ?.let { name -> AmbientSoundscape.entries.firstOrNull { it.name == name } }
                ?: AmbientSoundscape.NONE,
            strictModeEnabled = prefs[Keys.STRICT_MODE_ENABLED] ?: false,
            keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: true,
            flipToFocusEnabled = prefs[Keys.FLIP_TO_FOCUS] ?: false,
            strictExitWarningEnabled = prefs[Keys.STRICT_EXIT_WARNING] ?: true,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: false,
            dailyReminderMinutes = prefs[Keys.DAILY_REMINDER_MINUTES] ?: (9 * 60),
            biometricAppLockEnabled = prefs[Keys.BIOMETRIC_APP_LOCK] ?: false,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { name -> AppThemeMode.entries.firstOrNull { it.name == name } }
                ?: AppThemeMode.SYSTEM,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: true,
            taskLayoutMode = prefs[Keys.TASK_LAYOUT_MODE]
                ?.let { name -> com.studio.cadence.data.local.entity.ProjectViewMode.entries.firstOrNull { it.name == name } }
                ?: com.studio.cadence.data.local.entity.ProjectViewMode.LIST,
            taskGroupOption = prefs[Keys.TASK_GROUP_OPTION]
                ?.let { name -> TaskGroupOption.entries.firstOrNull { it.name == name } }
                ?: TaskGroupOption.SECTION,
            taskSortOption = prefs[Keys.TASK_SORT_OPTION]
                ?.let { name -> TaskSortOption.entries.firstOrNull { it.name == name } }
                ?: TaskSortOption.MANUAL,
            showCompletedTasks = prefs[Keys.SHOW_COMPLETED_TASKS] ?: true,
        )
    }

    suspend fun setPomodoroDurations(
        focusMinutes: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int,
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.POMODORO_FOCUS_MINUTES] = focusMinutes.coerceIn(5, 120)
            prefs[Keys.SHORT_BREAK_MINUTES] = shortBreakMinutes.coerceIn(1, 30)
            prefs[Keys.LONG_BREAK_MINUTES] = longBreakMinutes.coerceIn(5, 60)
        }
    }

    suspend fun setPomodoroFocusMinutes(minutes: Int) {
        dataStore.edit { it[Keys.POMODORO_FOCUS_MINUTES] = minutes.coerceIn(5, 120) }
    }

    suspend fun setContinuousPomodoroMode(enabled: Boolean) {
        dataStore.edit { it[Keys.CONTINUOUS_POMODORO] = enabled }
    }

    suspend fun setSelectedSoundscape(soundscape: AmbientSoundscape) {
        dataStore.edit { it[Keys.SOUNDSCAPE] = soundscape.name }
    }

    suspend fun setStrictModeEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.STRICT_MODE_ENABLED] = enabled }
    }

    suspend fun setKeepScreenAwake(enabled: Boolean) {
        dataStore.edit { it[Keys.KEEP_SCREEN_AWAKE] = enabled }
    }

    suspend fun setFlipToFocusEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.FLIP_TO_FOCUS] = enabled }
    }

    suspend fun setStrictExitWarningEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.STRICT_EXIT_WARNING] = enabled }
    }

    suspend fun setDailyFocusGoalMinutes(minutes: Int) {
        dataStore.edit { it[Keys.DAILY_FOCUS_GOAL_MINUTES] = minutes.coerceIn(15, 720) }
    }

    suspend fun setPomodoroSoundAlertEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.POMODORO_SOUND_ALERT] = enabled }
    }

    suspend fun setDailyReminder(enabled: Boolean, minutesOfDay: Int) {
        dataStore.edit {
            it[Keys.DAILY_REMINDER_ENABLED] = enabled
            it[Keys.DAILY_REMINDER_MINUTES] = minutesOfDay.coerceIn(0, 23 * 60 + 59)
        }
    }

    suspend fun setBiometricAppLockEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.BIOMETRIC_APP_LOCK] = enabled }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR_ENABLED] = enabled }
    }

    suspend fun setTaskDisplaySettings(
        layoutMode: com.studio.cadence.data.local.entity.ProjectViewMode,
        groupOption: TaskGroupOption,
        sortOption: TaskSortOption,
        showCompleted: Boolean,
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.TASK_LAYOUT_MODE] = layoutMode.name
            prefs[Keys.TASK_GROUP_OPTION] = groupOption.name
            prefs[Keys.TASK_SORT_OPTION] = sortOption.name
            prefs[Keys.SHOW_COMPLETED_TASKS] = showCompleted
        }
    }
}
