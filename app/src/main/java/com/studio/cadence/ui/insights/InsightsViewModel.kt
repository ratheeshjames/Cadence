package com.studio.cadence.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.cadence.data.local.entity.FocusSessionType
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.local.entity.TaskPriority
import com.studio.cadence.data.preferences.UserPreferencesRepository
import com.studio.cadence.data.repository.FocusRepository
import com.studio.cadence.data.repository.ProjectRepository
import com.studio.cadence.data.repository.TaskRepository
import com.studio.cadence.domain.parser.ParsedTaskDraft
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

enum class InsightsTab {
    ANALYTICS,
    MATRIX,
}

enum class TrendRange(val days: Int, val label: String) {
    WEEK(7, "7D"),
    MONTH(30, "30D"),
}

enum class EisenhowerQuadrant(
    val code: String,
    val title: String,
    val subtitle: String,
    val isUrgent: Boolean,
    val isImportant: Boolean,
    val defaultPriority: TaskPriority,
) {
    Q1_DO_FIRST("I", "Urgent & Important", "Do first", true, true, TaskPriority.HIGH),
    Q2_SCHEDULE("II", "Not Urgent & Important", "Schedule", false, true, TaskPriority.MEDIUM),
    Q3_DELEGATE("III", "Urgent & Unimportant", "Delegate", true, false, TaskPriority.LOW),
    Q4_ELIMINATE("IV", "Not Urgent & Unimportant", "Defer / Drop", false, false, TaskPriority.NONE),
}

data class ProjectTimeSlice(
    val projectId: String,
    val projectName: String,
    val colorHex: String,
    val minutes: Int,
    val percentage: Float,
)

data class DailyTrendPoint(
    val date: LocalDate,
    val focusMinutes: Int,
)

data class HourlyGanttBlock(
    val startFraction: Float, // 0f..1f across 24h
    val endFraction: Float,
    val durationMinutes: Int,
    val colorHex: String,
)

data class InsightsUiState(
    val activeTab: InsightsTab = InsightsTab.ANALYTICS,
    val trendRange: TrendRange = TrendRange.WEEK,
    val dailyFocusGoalMinutes: Int = 120,
    val totalFocusMinutes: Int = 0,
    val completedPomodoros: Int = 0,
    val completedTasksCount: Int = 0,
    val activeStreakDays: Int = 0,
    val projectSlices: List<ProjectTimeSlice> = emptyList(),
    val dailyTrend: List<DailyTrendPoint> = emptyList(),
    val hourlyFocusMinutes: List<Int> = List(24) { 0 },
    val todayGanttBlocks: List<HourlyGanttBlock> = emptyList(),
    val currentMonth: YearMonth = YearMonth.now(),
    val monthlyFocusMinutesByDay: Map<LocalDate, Int> = emptyMap(),
    val quadrantTasks: Map<EisenhowerQuadrant, List<TaskEntity>> = emptyMap(),
)

private data class InsightsControls(
    val activeTab: InsightsTab = InsightsTab.ANALYTICS,
    val trendRange: TrendRange = TrendRange.WEEK,
)

@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val focusRepository: FocusRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val zoneId: ZoneId = ZoneId.systemDefault()
    private val controls = MutableStateFlow(InsightsControls())

    val uiState: StateFlow<InsightsUiState> = combine(
        taskRepository.observeAllTasks(),
        projectRepository.observeAllProjects(),
        focusRepository.observeAllSessions(),
        preferencesRepository.preferencesFlow,
        controls,
    ) { allTasks, projects, sessions, prefs, ctrl ->
        val today = LocalDate.now(zoneId)
        val projectsById = projects.associateBy { it.id }
        val tasksById = allTasks.associateBy { it.id }

        // Only count real work/stopwatch sessions for focus metrics
        val workSessions = sessions.filter {
            it.sessionType == FocusSessionType.POMODORO || it.sessionType == FocusSessionType.STOPWATCH
        }

        val totalFocusMinutes = workSessions.sumOf { it.durationSeconds } / 60
        val completedPomodoros = sessions.count { it.sessionType == FocusSessionType.POMODORO && it.wasCompleted }
        val completedTasksCount = allTasks.count { it.isCompleted && it.parentTaskId == null }

        // Active focus/completion streak days (real consecutive days with >= 1 focus session or completed task)
        val activeDates = buildSet {
            workSessions.forEach { s ->
                add(Instant.ofEpochMilli(s.startEpochMillis).atZone(zoneId).toLocalDate())
            }
            allTasks.forEach { t ->
                t.completedAt?.let { doneAt ->
                    add(Instant.ofEpochMilli(doneAt).atZone(zoneId).toLocalDate())
                }
            }
        }
        var streak = 0
        var cursor = if (today in activeDates) today else today.minusDays(1)
        while (cursor in activeDates) {
            streak += 1
            cursor = cursor.minusDays(1)
        }

        // Project Time Distribution
        val minutesByProject = mutableMapOf<String, Int>()
        workSessions.forEach { session ->
            val projId = session.projectId
                ?: session.taskId?.let { tasksById[it]?.projectId }
                ?: ProjectEntity.INBOX_PROJECT_ID
            val mins = (session.durationSeconds / 60).coerceAtLeast(1)
            minutesByProject[projId] = (minutesByProject[projId] ?: 0) + mins
        }
        val totalProjMins = minutesByProject.values.sum().coerceAtLeast(1)
        val projectSlices = minutesByProject.entries
            .sortedByDescending { it.value }
            .map { (projId, mins) ->
                val proj = projectsById[projId]
                ProjectTimeSlice(
                    projectId = projId,
                    projectName = proj?.name ?: ProjectEntity.INBOX_PROJECT_NAME,
                    colorHex = proj?.colorHex ?: "#2B3A67",
                    minutes = mins,
                    percentage = mins.toFloat() / totalProjMins.toFloat(),
                )
            }

        // Daily Focus Trend (7D or 30D)
        val minsByDate = mutableMapOf<LocalDate, Int>()
        workSessions.forEach { session ->
            val date = Instant.ofEpochMilli(session.startEpochMillis).atZone(zoneId).toLocalDate()
            minsByDate[date] = (minsByDate[date] ?: 0) + (session.durationSeconds / 60)
        }
        val trendStart = today.minusDays((ctrl.trendRange.days - 1).toLong())
        val dailyTrend = (0 until ctrl.trendRange.days).map { i ->
            val d = trendStart.plusDays(i.toLong())
            DailyTrendPoint(date = d, focusMinutes = minsByDate[d] ?: 0)
        }

        // Hourly Heatmap (00..23 across all logged focus sessions) + Today Gantt blocks
        val hourlyMins = IntArray(24)
        val todayBlocks = mutableListOf<HourlyGanttBlock>()
        workSessions.forEach { session ->
            val zdt = Instant.ofEpochMilli(session.startEpochMillis).atZone(zoneId)
            val hour = zdt.hour.coerceIn(0, 23)
            val durMins = (session.durationSeconds / 60).coerceAtLeast(1)
            hourlyMins[hour] += durMins

            if (zdt.toLocalDate() == today) {
                val startMinute = zdt.hour * 60 + zdt.minute
                val endMinute = (startMinute + durMins).coerceAtMost(24 * 60)
                val projId = session.projectId ?: session.taskId?.let { tasksById[it]?.projectId }
                val colorHex = projId?.let { projectsById[it]?.colorHex } ?: "#C2593B"
                todayBlocks.add(
                    HourlyGanttBlock(
                        startFraction = startMinute / 1440f,
                        endFraction = endMinute / 1440f,
                        durationMinutes = durMins,
                        colorHex = colorHex,
                    ),
                )
            }
        }

        // Monthly Focus Goal Calendar
        val currentMonth = YearMonth.from(today)
        val monthlyFocusMap = minsByDate.filterKeys { YearMonth.from(it) == currentMonth }

        // Eisenhower Priority Matrix (active + recently completed root tasks grouped into 4 quadrants)
        val rootTasks = allTasks.filter { it.parentTaskId == null }
        val quadrantMap = EisenhowerQuadrant.entries.associateWith { q ->
            rootTasks
                .filter { it.isUrgent == q.isUrgent && it.isImportant == q.isImportant }
                .sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenBy { it.sortOrder }.thenByDescending { it.createdAt })
        }

        InsightsUiState(
            activeTab = ctrl.activeTab,
            trendRange = ctrl.trendRange,
            dailyFocusGoalMinutes = prefs.dailyFocusGoalMinutes,
            totalFocusMinutes = totalFocusMinutes,
            completedPomodoros = completedPomodoros,
            completedTasksCount = completedTasksCount,
            activeStreakDays = streak,
            projectSlices = projectSlices,
            dailyTrend = dailyTrend,
            hourlyFocusMinutes = hourlyMins.toList(),
            todayGanttBlocks = todayBlocks,
            currentMonth = currentMonth,
            monthlyFocusMinutesByDay = monthlyFocusMap,
            quadrantTasks = quadrantMap,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = InsightsUiState(),
    )

    fun selectTab(tab: InsightsTab) {
        controls.update { it.copy(activeTab = tab) }
    }

    fun selectTrendRange(range: TrendRange) {
        controls.update { it.copy(trendRange = range) }
    }

    fun toggleTaskCompleted(taskId: String) {
        viewModelScope.launch {
            taskRepository.toggleTaskCompletion(taskId)
        }
    }

    fun createTaskInQuadrant(quadrant: EisenhowerQuadrant, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val draft = ParsedTaskDraft(
            title = clean,
            priority = quadrant.defaultPriority,
            isUrgent = quadrant.isUrgent,
            isImportant = quadrant.isImportant,
        )
        viewModelScope.launch {
            taskRepository.createTasksFromDrafts(drafts = listOf(draft))
        }
    }
}
