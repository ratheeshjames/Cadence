package com.studio.cadence.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.cadence.data.local.entity.CalendarViewMode
import com.studio.cadence.data.local.entity.FocusSessionEntity
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.repository.FocusRepository
import com.studio.cadence.data.repository.ProjectRepository
import com.studio.cadence.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

data class TimelineFocusBlock(
    val session: FocusSessionEntity,
    val startMinutes: Int,
    val durationMinutes: Int,
    val label: String,
    val projectColorHex: String?,
)

data class CalendarUiState(
    val viewMode: CalendarViewMode = CalendarViewMode.DAY,
    val selectedDate: LocalDate = LocalDate.now(),
    val visibleMonth: YearMonth = YearMonth.now(),
    val multiDaySpan: Int = 3, // 3 or 5 days
    val isAllDayExpanded: Boolean = true,
    val allDayAndUndatedTasks: List<TaskEntity> = emptyList(),
    val scheduledDayTasks: List<TaskEntity> = emptyList(),
    val completedFocusBlocks: List<TimelineFocusBlock> = emptyList(),
    val tasksByDate: Map<LocalDate, List<TaskEntity>> = emptyMap(),
    val projectsById: Map<String, ProjectEntity> = emptyMap(),
)

private data class CalendarControls(
    val viewMode: CalendarViewMode = CalendarViewMode.DAY,
    val selectedDate: LocalDate = LocalDate.now(),
    val visibleMonth: YearMonth = YearMonth.now(),
    val multiDaySpan: Int = 3,
    val isAllDayExpanded: Boolean = true,
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val focusRepository: FocusRepository,
) : ViewModel() {

    private val zoneId: ZoneId = ZoneId.systemDefault()
    private val controls = MutableStateFlow(CalendarControls())

    val uiState: StateFlow<CalendarUiState> = combine(
        taskRepository.observeAllTasks(),
        projectRepository.observeAllProjects(),
        focusRepository.observeAllSessions(),
        controls,
    ) { allTasks, projects, sessions, ctrl ->
        val projectsById = projects.associateBy { it.id }
        val tasksById = allTasks.associateBy { it.id }
        val rootTasks = allTasks.filter { it.parentTaskId == null }

        val tasksByDate = mutableMapOf<LocalDate, MutableList<TaskEntity>>()
        val undated = mutableListOf<TaskEntity>()

        rootTasks.forEach { task ->
            val dueMillis = task.dueDateEpochMillis
            if (task.isDateIndependent || dueMillis == null) {
                if (!task.isCompleted) {
                    undated.add(task)
                }
            } else {
                val date = Instant.ofEpochMilli(dueMillis).atZone(zoneId).toLocalDate()
                tasksByDate.getOrPut(date) { mutableListOf() }.add(task)
            }
        }

        val dayTasks = tasksByDate[ctrl.selectedDate].orEmpty()
        val timedDayTasks = dayTasks
            .filter { it.dueTimeMinutes != null }
            .sortedBy { it.dueTimeMinutes }
        val untimedDayTasks = dayTasks
            .filter { it.dueTimeMinutes == null }
            .sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenBy { it.priority.sortRank })

        val dayStart = ctrl.selectedDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val dayEnd = ctrl.selectedDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val dayFocusBlocks = sessions
            .filter { it.startEpochMillis in dayStart..dayEnd && it.durationSeconds >= 30 }
            .map { session ->
                val startZdt = Instant.ofEpochMilli(session.startEpochMillis).atZone(zoneId)
                val startMins = startZdt.hour * 60 + startZdt.minute
                val durMins = (session.durationSeconds / 60).coerceAtLeast(15)
                val linkedTask = session.taskId?.let { tasksById[it] }
                val linkedProject = (session.projectId ?: linkedTask?.projectId)?.let { projectsById[it] }
                TimelineFocusBlock(
                    session = session,
                    startMinutes = startMins,
                    durationMinutes = durMins,
                    label = linkedTask?.title ?: linkedProject?.name ?: session.sessionType.name.lowercase()
                        .replace('_', ' ')
                        .replaceFirstChar { it.uppercase() },
                    projectColorHex = linkedProject?.colorHex,
                )
            }
            .sortedBy { it.startMinutes }

        CalendarUiState(
            viewMode = ctrl.viewMode,
            selectedDate = ctrl.selectedDate,
            visibleMonth = ctrl.visibleMonth,
            multiDaySpan = ctrl.multiDaySpan,
            isAllDayExpanded = ctrl.isAllDayExpanded,
            allDayAndUndatedTasks = untimedDayTasks + undated,
            scheduledDayTasks = timedDayTasks,
            completedFocusBlocks = dayFocusBlocks,
            tasksByDate = tasksByDate,
            projectsById = projectsById,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CalendarUiState(),
    )

    fun setViewMode(mode: CalendarViewMode) {
        controls.update { it.copy(viewMode = mode) }
    }

    fun selectDate(date: LocalDate) {
        controls.update {
            it.copy(
                selectedDate = date,
                visibleMonth = YearMonth.from(date),
            )
        }
    }

    fun setMultiDaySpan(span: Int) {
        controls.update { it.copy(multiDaySpan = if (span == 5) 5 else 3) }
    }

    fun shiftMonth(deltaMonths: Long) {
        controls.update {
            val nextMonth = it.visibleMonth.plusMonths(deltaMonths)
            it.copy(
                visibleMonth = nextMonth,
                selectedDate = nextMonth.atDay(it.selectedDate.dayOfMonth.coerceAtMost(nextMonth.lengthOfMonth())),
            )
        }
    }

    fun shiftDays(deltaDays: Long) {
        controls.update {
            val next = it.selectedDate.plusDays(deltaDays)
            it.copy(selectedDate = next, visibleMonth = YearMonth.from(next))
        }
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        controls.update { it.copy(selectedDate = today, visibleMonth = YearMonth.from(today)) }
    }

    fun toggleAllDayTray() {
        controls.update { it.copy(isAllDayExpanded = !it.isAllDayExpanded) }
    }

    fun toggleTaskCompleted(taskId: String) {
        viewModelScope.launch {
            taskRepository.toggleTaskCompletion(taskId)
        }
    }
}
