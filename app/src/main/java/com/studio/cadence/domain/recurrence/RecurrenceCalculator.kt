package com.studio.cadence.domain.recurrence

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pure Kotlin RRULE-style recurrence advancer supporting:
 * - FREQ=DAILY;INTERVAL=N
 * - FREQ=WEEKLY;INTERVAL=N;BYDAY=MO,WE,FR
 * - FREQ=MONTHLY;INTERVAL=N
 */
object RecurrenceCalculator {

    private val dayCodeToDayOfWeek = mapOf(
        "MO" to DayOfWeek.MONDAY,
        "TU" to DayOfWeek.TUESDAY,
        "WE" to DayOfWeek.WEDNESDAY,
        "TH" to DayOfWeek.THURSDAY,
        "FR" to DayOfWeek.FRIDAY,
        "SA" to DayOfWeek.SATURDAY,
        "SU" to DayOfWeek.SUNDAY,
    )

    fun dayOfWeekToCode(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "MO"
        DayOfWeek.TUESDAY -> "TU"
        DayOfWeek.WEDNESDAY -> "WE"
        DayOfWeek.THURSDAY -> "TH"
        DayOfWeek.FRIDAY -> "FR"
        DayOfWeek.SATURDAY -> "SA"
        DayOfWeek.SUNDAY -> "SU"
    }

    fun nextDueDateEpochMillis(
        recurrenceRule: String,
        currentDueEpochMillis: Long?,
        completedAtEpochMillis: Long,
        repeatFromCompletion: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        val parts = recurrenceRule
            .uppercase()
            .split(";")
            .mapNotNull { segment ->
                val idx = segment.indexOf('=')
                if (idx <= 0) null else segment.substring(0, idx).trim() to segment.substring(idx + 1).trim()
            }
            .toMap()

        val freq = parts["FREQ"] ?: return null
        val interval = (parts["INTERVAL"]?.toIntOrNull() ?: 1).coerceAtLeast(1)
        val byDays = parts["BYDAY"]
            ?.split(",")
            ?.mapNotNull { dayCodeToDayOfWeek[it.trim()] }
            ?.toSet()
            .orEmpty()

        val anchorMillis = if (repeatFromCompletion || currentDueEpochMillis == null) {
            completedAtEpochMillis
        } else {
            currentDueEpochMillis
        }
        val baseDate = Instant.ofEpochMilli(anchorMillis).atZone(zoneId).toLocalDate()

        val nextDate: LocalDate = when (freq) {
            "DAILY" -> baseDate.plusDays(interval.toLong())
            "MONTHLY" -> baseDate.plusMonths(interval.toLong())
            "WEEKLY" -> computeNextWeeklyDate(baseDate, interval, byDays)
            else -> return null
        }

        return nextDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
    }

    private fun computeNextWeeklyDate(
        baseDate: LocalDate,
        intervalWeeks: Int,
        byDays: Set<DayOfWeek>,
    ): LocalDate {
        if (byDays.isEmpty()) {
            return baseDate.plusWeeks(intervalWeeks.toLong())
        }

        // First look for another matching day later in the same week (Mon..Sun)
        var cursor = baseDate.plusDays(1)
        while (cursor.dayOfWeek != DayOfWeek.MONDAY) {
            if (cursor.dayOfWeek in byDays) {
                return cursor
            }
            cursor = cursor.plusDays(1)
        }

        // Advance to Monday of the next interval week and pick the earliest matching weekday
        val daysSinceMonday = baseDate.dayOfWeek.value - DayOfWeek.MONDAY.value
        val currentWeekMonday = baseDate.minusDays(daysSinceMonday.toLong())
        val targetWeekMonday = currentWeekMonday.plusWeeks(intervalWeeks.toLong())
        for (offset in 0L..6L) {
            val candidate = targetWeekMonday.plusDays(offset)
            if (candidate.dayOfWeek in byDays) {
                return candidate
            }
        }
        return baseDate.plusWeeks(intervalWeeks.toLong())
    }
}
