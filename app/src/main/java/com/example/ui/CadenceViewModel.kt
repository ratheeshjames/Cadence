package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.cadence.data.local.entity.AmbientSoundscape
import com.studio.cadence.data.local.entity.CalendarViewMode
import com.studio.cadence.data.local.entity.FocusSessionEntity
import com.studio.cadence.data.local.entity.FocusSessionType
import com.studio.cadence.data.local.entity.HabitEntity
import com.studio.cadence.data.local.entity.HabitLogEntity
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.TagEntity
import com.studio.cadence.data.local.entity.TaskBucket
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.local.entity.TaskWithTags
import com.studio.cadence.data.preferences.UserPreferences
import com.studio.cadence.data.preferences.UserPreferencesRepository
import com.studio.cadence.data.repository.FocusRepository
import com.studio.cadence.data.repository.HabitRepository
import com.studio.cadence.data.repository.HabitStreakSummary
import com.studio.cadence.data.repository.ProjectRepository
import com.studio.cadence.data.repository.TaskRepository
import com.studio.cadence.domain.parser.ParsedTaskDraft
import com.studio.cadence.domain.parser.TaskInputParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class FocusTimerUiState(
    val sessionType: FocusSessionType = FocusSessionType.POMODORO,
    val isRunning: Boolean = false,
    val targetSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val sessionStartEpochMillis: Long? = null,
    val activeFocusTaskId: String? = null,
    val activeFocusProjectId: String? = null,
    val activeFocusTaskTitle: String? = null,
)

@HiltViewModel
class CadenceViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val habitRepository: HabitRepository,
    private val focusRepository: FocusRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val todayEpochDay: Long = LocalDate.now().toEpochDay()

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UserPreferences(),
        )

    val tasksWithTags: StateFlow<List<TaskWithTags>> = taskRepository.observeAllTasksWithTags()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val projects: StateFlow<List<ProjectEntity>> = projectRepository.observeAllProjects()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val tags: StateFlow<List<TagEntity>> = taskRepository.observeAllTags()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val habits: StateFlow<List<HabitEntity>> = habitRepository.observeAllHabits()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val todayHabitLogs: StateFlow<List<HabitLogEntity>> = habitRepository.observeLogsForEpochDay(todayEpochDay)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val habitStreaks: StateFlow<Map<String, HabitStreakSummary>> = combine(
        habitRepository.observeAllHabits(),
        habitRepository.observeAllLogs(),
    ) { allHabits, allLogs ->
        val logsByHabit = allLogs.groupBy { it.habitId }
        allHabits.associate { habit ->
            habit.id to habitRepository.computeStreaks(
                habit = habit,
                logsForHabit = logsByHabit[habit.id].orEmpty(),
                todayEpochDay = todayEpochDay,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyMap(),
    )

    val focusSessions: StateFlow<List<FocusSessionEntity>> = focusRepository.observeAllSessions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    private val _selectedTaskBucket = MutableStateFlow(TaskBucket.TODAY)
    val selectedTaskBucket: StateFlow<TaskBucket> = _selectedTaskBucket.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _calendarViewMode = MutableStateFlow(CalendarViewMode.DAY)
    val calendarViewMode: StateFlow<CalendarViewMode> = _calendarViewMode.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _focusState = MutableStateFlow(FocusTimerUiState())
    val focusState: StateFlow<FocusTimerUiState> = _focusState.asStateFlow()

    private var timerJob: Job? = null

    fun selectTaskBucket(bucket: TaskBucket) {
        _selectedTaskBucket.value = bucket
        _selectedProjectId.value = null
    }

    fun selectProjectFilter(projectId: String?) {
        _selectedProjectId.value = projectId
    }

    fun setCalendarViewMode(mode: CalendarViewMode) {
        _calendarViewMode.value = mode
    }

    fun selectCalendarDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun submitQuickCapture(rawInput: String, defaultDate: LocalDate? = null) {
        val drafts = TaskInputParser.parseAll(rawInput)
        submitQuickCaptureDrafts(drafts, defaultDate)
    }

    fun submitQuickCaptureDrafts(drafts: List<ParsedTaskDraft>, defaultDate: LocalDate? = null) {
        if (drafts.isEmpty()) return

        val defaultDueMillis = defaultDate
            ?.atStartOfDay(ZoneId.systemDefault())
            ?.toInstant()
            ?.toEpochMilli()

        viewModelScope.launch {
            taskRepository.createTasksFromDrafts(
                drafts = drafts,
                defaultProjectId = _selectedProjectId.value,
                defaultDueDateEpochMillis = defaultDueMillis,
            )
        }
    }

    fun startFocusForTask(task: TaskEntity) {
        stopTimerLoop()
        val targetSec = preferences.value.pomodoroFocusMinutes * 60
        _focusState.value = FocusTimerUiState(
            sessionType = FocusSessionType.POMODORO,
            isRunning = true,
            targetSeconds = targetSec,
            remainingSeconds = targetSec,
            elapsedSeconds = 0,
            sessionStartEpochMillis = System.currentTimeMillis(),
            activeFocusTaskId = task.id,
            activeFocusProjectId = task.projectId,
            activeFocusTaskTitle = task.title,
        )
        startTimerLoop()
    }

    fun clearActiveFocusTask() {
        _focusState.update {
            it.copy(
                activeFocusTaskId = null,
                activeFocusProjectId = null,
                activeFocusTaskTitle = null,
            )
        }
    }

    fun toggleTaskCompleted(taskId: String) {
        viewModelScope.launch {
            taskRepository.toggleTaskCompletion(taskId)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            taskRepository.deleteTask(taskId)
        }
    }

    fun createProject(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            projectRepository.createProject(name = name)
        }
    }

    fun createHabit(title: String, targetValue: Float, unitLabel: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            habitRepository.createHabit(
                title = title,
                targetValue = targetValue,
                unitLabel = unitLabel,
            )
        }
    }

    fun incrementHabit(habit: HabitEntity) {
        viewModelScope.launch {
            habitRepository.incrementHabit(habit = habit, delta = 1f, dateEpochDay = todayEpochDay)
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            habitRepository.deleteHabit(habitId)
        }
    }

    fun toggleDynamicColor() {
        val current = preferences.value.dynamicColorEnabled
        viewModelScope.launch {
            preferencesRepository.setDynamicColorEnabled(!current)
        }
    }

    fun setStrictFocusMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setStrictModeEnabled(enabled)
        }
    }

    fun setSoundscape(soundscape: AmbientSoundscape) {
        viewModelScope.launch {
            preferencesRepository.setSelectedSoundscape(soundscape)
        }
    }

    fun setFocusSessionType(type: FocusSessionType) {
        stopTimerLoop()
        val targetSec = when (type) {
            FocusSessionType.POMODORO -> preferences.value.pomodoroFocusMinutes * 60
            FocusSessionType.SHORT_BREAK -> preferences.value.shortBreakMinutes * 60
            FocusSessionType.LONG_BREAK -> preferences.value.longBreakMinutes * 60
            FocusSessionType.STOPWATCH -> 0
        }
        val current = _focusState.value
        _focusState.value = FocusTimerUiState(
            sessionType = type,
            isRunning = false,
            targetSeconds = targetSec,
            remainingSeconds = targetSec,
            elapsedSeconds = 0,
            sessionStartEpochMillis = null,
            activeFocusTaskId = current.activeFocusTaskId,
            activeFocusProjectId = current.activeFocusProjectId,
            activeFocusTaskTitle = current.activeFocusTaskTitle,
        )
    }

    fun selectPomodoroPresetMinutes(minutes: Int) {
        stopTimerLoop()
        val seconds = minutes.coerceIn(5, 120) * 60
        viewModelScope.launch {
            preferencesRepository.setPomodoroFocusMinutes(minutes)
        }
        _focusState.update {
            it.copy(
                sessionType = FocusSessionType.POMODORO,
                isRunning = false,
                targetSeconds = seconds,
                remainingSeconds = seconds,
                elapsedSeconds = 0,
                sessionStartEpochMillis = null,
            )
        }
    }

    fun toggleTimerRunning() {
        val current = _focusState.value
        if (current.isRunning) {
            stopTimerLoop()
            _focusState.update { it.copy(isRunning = false) }
        } else {
            val startTs = current.sessionStartEpochMillis ?: System.currentTimeMillis()
            _focusState.update { it.copy(isRunning = true, sessionStartEpochMillis = startTs) }
            startTimerLoop()
        }
    }

    fun resetTimer() {
        stopTimerLoop()
        val current = _focusState.value
        _focusState.update {
            it.copy(
                isRunning = false,
                remainingSeconds = current.targetSeconds,
                elapsedSeconds = 0,
                sessionStartEpochMillis = null,
            )
        }
    }

    fun logCurrentSessionAndReset() {
        val state = _focusState.value
        val loggedSeconds = state.elapsedSeconds
        val endMillis = System.currentTimeMillis()
        val startMillis = state.sessionStartEpochMillis ?: (endMillis - loggedSeconds * 1_000L)
        stopTimerLoop()
        if (loggedSeconds > 0) {
            viewModelScope.launch {
                focusRepository.recordSession(
                    taskId = state.activeFocusTaskId,
                    projectId = state.activeFocusProjectId ?: _selectedProjectId.value,
                    startEpochMillis = startMillis,
                    endEpochMillis = endMillis,
                    durationSeconds = loggedSeconds,
                    sessionType = state.sessionType,
                    wasCompleted = true,
                    ambientSound = preferences.value.selectedSoundscape.name,
                )
            }
        }
        resetTimer()
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val current = _focusState.value
                if (!current.isRunning) break

                when (current.sessionType) {
                    FocusSessionType.STOPWATCH -> {
                        _focusState.value = current.copy(elapsedSeconds = current.elapsedSeconds + 1)
                    }

                    FocusSessionType.POMODORO,
                    FocusSessionType.SHORT_BREAK,
                    FocusSessionType.LONG_BREAK,
                    -> {
                        val nextRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                        val nextElapsed = current.elapsedSeconds + 1
                        if (nextRemaining == 0) {
                            val endMillis = System.currentTimeMillis()
                            val startMillis = current.sessionStartEpochMillis ?: (endMillis - nextElapsed * 1_000L)
                            focusRepository.recordSession(
                                taskId = current.activeFocusTaskId,
                                projectId = current.activeFocusProjectId ?: _selectedProjectId.value,
                                startEpochMillis = startMillis,
                                endEpochMillis = endMillis,
                                durationSeconds = nextElapsed,
                                sessionType = current.sessionType,
                                wasCompleted = true,
                                ambientSound = preferences.value.selectedSoundscape.name,
                            )
                            val nextType = if (current.sessionType == FocusSessionType.POMODORO) {
                                FocusSessionType.SHORT_BREAK
                            } else {
                                FocusSessionType.POMODORO
                            }
                            val nextTarget = if (nextType == FocusSessionType.POMODORO) {
                                preferences.value.pomodoroFocusMinutes * 60
                            } else {
                                preferences.value.shortBreakMinutes * 60
                            }
                            _focusState.value = FocusTimerUiState(
                                sessionType = nextType,
                                isRunning = false,
                                targetSeconds = nextTarget,
                                remainingSeconds = nextTarget,
                                elapsedSeconds = 0,
                                sessionStartEpochMillis = null,
                                activeFocusTaskId = current.activeFocusTaskId,
                                activeFocusProjectId = current.activeFocusProjectId,
                                activeFocusTaskTitle = current.activeFocusTaskTitle,
                            )
                            break
                        } else {
                            _focusState.value = current.copy(
                                remainingSeconds = nextRemaining,
                                elapsedSeconds = nextElapsed,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun stopTimerLoop() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        stopTimerLoop()
        super.onCleared()
    }
}
