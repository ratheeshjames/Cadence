package com.studio.cadence.data.repository

import com.studio.cadence.data.local.dao.HabitDao
import com.studio.cadence.data.local.entity.HabitEntity
import com.studio.cadence.data.local.entity.HabitLogEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class HabitStreakSummary(
    val currentStreak: Int,
    val bestStreak: Int,
)

interface HabitRepository {
    fun observeAllHabits(): Flow<List<HabitEntity>>
    fun observeAllLogs(): Flow<List<HabitLogEntity>>
    fun observeLogsForEpochDay(dateEpochDay: Long): Flow<List<HabitLogEntity>>
    suspend fun createHabit(
        title: String,
        targetValue: Float = 1f,
        unitLabel: String = "",
        emoji: String = "",
        colorHex: String = "#2B3A67",
        category: String = "General",
        frequencyDaysMask: Int = HabitEntity.ALL_DAYS_MASK,
        reminderTimeMinutes: Int? = null,
    ): HabitEntity
    suspend fun upsertHabit(habit: HabitEntity)
    suspend fun incrementHabit(
        habit: HabitEntity,
        delta: Float = 1f,
        dateEpochDay: Long = LocalDate.now().toEpochDay(),
    )
    suspend fun setHabitProgress(
        habit: HabitEntity,
        value: Float,
        dateEpochDay: Long = LocalDate.now().toEpochDay(),
    )
    suspend fun deleteHabit(habitId: String)
    fun computeStreaks(
        habit: HabitEntity,
        logsForHabit: List<HabitLogEntity>,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): HabitStreakSummary
}

@Singleton
class DefaultHabitRepository @Inject constructor(
    private val habitDao: HabitDao,
) : HabitRepository {

    override fun observeAllHabits(): Flow<List<HabitEntity>> = habitDao.observeAllHabits()

    override fun observeAllLogs(): Flow<List<HabitLogEntity>> = habitDao.observeAllLogs()

    override fun observeLogsForEpochDay(dateEpochDay: Long): Flow<List<HabitLogEntity>> =
        habitDao.observeLogsForEpochDay(dateEpochDay)

    override suspend fun createHabit(
        title: String,
        targetValue: Float,
        unitLabel: String,
        emoji: String,
        colorHex: String,
        category: String,
        frequencyDaysMask: Int,
        reminderTimeMinutes: Int?,
    ): HabitEntity {
        val habit = HabitEntity(
            title = title.trim(),
            emoji = emoji,
            colorHex = colorHex,
            category = category.trim().ifEmpty { "General" },
            targetValue = targetValue.coerceAtLeast(1f),
            unitLabel = unitLabel.trim(),
            frequencyDaysMask = if (frequencyDaysMask == 0) HabitEntity.ALL_DAYS_MASK else frequencyDaysMask,
            reminderTimeMinutes = reminderTimeMinutes,
        )
        habitDao.upsertHabit(habit)
        return habit
    }

    override suspend fun upsertHabit(habit: HabitEntity) {
        habitDao.upsertHabit(
            habit.copy(
                title = habit.title.trim(),
                category = habit.category.trim().ifEmpty { "General" },
                targetValue = habit.targetValue.coerceAtLeast(1f),
                unitLabel = habit.unitLabel.trim(),
                frequencyDaysMask = if (habit.frequencyDaysMask == 0) HabitEntity.ALL_DAYS_MASK else habit.frequencyDaysMask,
            ),
        )
    }

    override suspend fun incrementHabit(
        habit: HabitEntity,
        delta: Float,
        dateEpochDay: Long,
    ) {
        val existing = habitDao.getLogForHabitOnDay(habit.id, dateEpochDay)
        val nextValue = ((existing?.recordedValue ?: 0f) + delta).coerceAtLeast(0f)
        setHabitProgress(habit, nextValue, dateEpochDay)
    }

    override suspend fun setHabitProgress(
        habit: HabitEntity,
        value: Float,
        dateEpochDay: Long,
    ) {
        val existing = habitDao.getLogForHabitOnDay(habit.id, dateEpochDay)
        val safeValue = value.coerceAtLeast(0f)
        val completed = safeValue >= habit.targetValue
        habitDao.upsertHabitLog(
            HabitLogEntity(
                id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                habitId = habit.id,
                dateEpochDay = dateEpochDay,
                recordedValue = safeValue,
                isCompleted = completed,
            ),
        )
    }

    override suspend fun deleteHabit(habitId: String) {
        habitDao.deleteHabitById(habitId)
    }

    override fun computeStreaks(
        habit: HabitEntity,
        logsForHabit: List<HabitLogEntity>,
        todayEpochDay: Long,
    ): HabitStreakSummary {
        val completedDays = logsForHabit
            .asSequence()
            .filter { it.isCompleted }
            .map { it.dateEpochDay }
            .toSortedSet()

        if (completedDays.isEmpty()) return HabitStreakSummary(0, 0)

        // Compute best streak across scheduled days
        var best = 0
        var run = 0
        val minDay = completedDays.first()
        val maxDay = maxOf(completedDays.last(), todayEpochDay)

        for (day in minDay..maxDay) {
            if (!isScheduledOnDay(habit.frequencyDaysMask, day)) continue
            if (day in completedDays) {
                run += 1
                if (run > best) best = run
            } else {
                run = 0
            }
        }

        // Compute current active streak ending today (or yesterday if today isn't completed yet)
        var current = 0
        var cursor = todayEpochDay
        if (isScheduledOnDay(habit.frequencyDaysMask, cursor) && cursor !in completedDays) {
            cursor -= 1L
        }
        while (cursor >= minDay) {
            if (!isScheduledOnDay(habit.frequencyDaysMask, cursor)) {
                cursor -= 1L
                continue
            }
            if (cursor in completedDays) {
                current += 1
                cursor -= 1L
            } else {
                break
            }
        }

        return HabitStreakSummary(currentStreak = current, bestStreak = maxOf(best, current))
    }

    private fun isScheduledOnDay(mask: Int, epochDay: Long): Boolean {
        val dayOfWeek = LocalDate.ofEpochDay(epochDay).dayOfWeek
        val bit = 1 shl (dayOfWeek.value - 1) // Monday=1 -> bit 0 .. Sunday=7 -> bit 6
        return (mask and bit) != 0
    }
}
