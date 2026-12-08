package com.studio.cadence.ui.habits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.cadence.data.local.entity.HabitEntity
import com.studio.cadence.data.repository.HabitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

data class HabitDayStatus(
    val date: LocalDate,
    val completedCount: Int,
    val scheduledCount: Int,
)

data class HabitCardItem(
    val habit: HabitEntity,
    val recordedValue: Float,
    val isCompletedOnSelectedDate: Boolean,
    val isScheduledOnSelectedDate: Boolean,
    val currentStreak: Int,
    val bestStreak: Int,
    val totalCompletedDays: Int,
)

data class HabitCategoryGroup(
    val category: String,
    val items: List<HabitCardItem>,
)

data class HabitsUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val weekDays: List<HabitDayStatus> = emptyList(),
    val groups: List<HabitCategoryGroup> = emptyList(),
    val totalHabits: Int = 0,
    val completedTodayCount: Int = 0,
)

@HiltViewModel
class HabitsViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<HabitsUiState> = combine(
        habitRepository.observeAllHabits(),
        habitRepository.observeAllLogs(),
        selectedDateFlow,
    ) { habits, allLogs, selectedDate ->
        val today = LocalDate.now()
        val todayEpochDay = today.toEpochDay()
        val selectedEpochDay = selectedDate.toEpochDay()
        val logsByHabit = allLogs.groupBy { it.habitId }
        val logsByDay = allLogs.groupBy { it.dateEpochDay }

        // Build 7-day strip ending today (last 6 days + today) so users can inspect or back-fill any day of the week
        val weekStart = today.minusDays(6)
        val weekStrip = (0..6).map { offset ->
            val day = weekStart.plusDays(offset.toLong())
            val epochDay = day.toEpochDay()
            val dayLogs = logsByDay[epochDay].orEmpty().associateBy { it.habitId }
            val scheduled = habits.filter { isScheduled(it.frequencyDaysMask, day.dayOfWeek) }
            val completed = scheduled.count { dayLogs[it.id]?.isCompleted == true }
            HabitDayStatus(
                date = day,
                completedCount = completed,
                scheduledCount = scheduled.size,
            )
        }

        val cardItems = habits.map { habit ->
            val habitLogs = logsByHabit[habit.id].orEmpty()
            val selectedLog = habitLogs.firstOrNull { it.dateEpochDay == selectedEpochDay }
            val streaks = habitRepository.computeStreaks(
                habit = habit,
                logsForHabit = habitLogs,
                todayEpochDay = todayEpochDay,
            )
            HabitCardItem(
                habit = habit,
                recordedValue = selectedLog?.recordedValue ?: 0f,
                isCompletedOnSelectedDate = selectedLog?.isCompleted == true,
                isScheduledOnSelectedDate = isScheduled(habit.frequencyDaysMask, selectedDate.dayOfWeek),
                currentStreak = streaks.currentStreak,
                bestStreak = streaks.bestStreak,
                totalCompletedDays = habitLogs.count { it.isCompleted },
            )
        }

        val grouped = cardItems
            .groupBy { it.habit.category.ifBlank { "General" } }
            .entries
            .sortedBy { it.key.lowercase() }
            .map { (cat, items) -> HabitCategoryGroup(category = cat, items = items) }

        HabitsUiState(
            selectedDate = selectedDate,
            weekDays = weekStrip,
            groups = grouped,
            totalHabits = habits.size,
            completedTodayCount = cardItems.count { it.isCompletedOnSelectedDate },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HabitsUiState(),
    )

    fun selectDate(date: LocalDate) {
        selectedDateFlow.value = date
    }

    fun toggleSingleHabit(item: HabitCardItem) {
        val nextValue = if (item.isCompletedOnSelectedDate) 0f else item.habit.targetValue
        val epochDay = selectedDateFlow.value.toEpochDay()
        viewModelScope.launch {
            habitRepository.setHabitProgress(item.habit, nextValue, epochDay)
        }
    }

    fun incrementHabit(habit: HabitEntity, delta: Float = 1f) {
        val epochDay = selectedDateFlow.value.toEpochDay()
        viewModelScope.launch {
            habitRepository.incrementHabit(habit, delta, epochDay)
        }
    }

    fun saveHabit(habit: HabitEntity) {
        if (habit.title.isBlank()) return
        viewModelScope.launch {
            habitRepository.upsertHabit(habit)
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            habitRepository.deleteHabit(habitId)
        }
    }

    private fun isScheduled(mask: Int, dayOfWeek: DayOfWeek): Boolean {
        val bit = 1 shl (dayOfWeek.value - 1)
        return (mask and bit) != 0
    }
}
