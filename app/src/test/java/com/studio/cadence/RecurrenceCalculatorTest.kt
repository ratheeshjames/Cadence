package com.studio.cadence

import com.studio.cadence.domain.recurrence.RecurrenceCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecurrenceCalculatorTest {

    private val utc = ZoneId.of("UTC")

    private fun epochOf(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(utc).toInstant().toEpochMilli()

    private fun dateOf(epochMillis: Long?): LocalDate =
        Instant.ofEpochMilli(requireNotNull(epochMillis)).atZone(utc).toLocalDate()

    @Test
    fun dailyRecurrence_advancesByIntervalFromDueDate() {
        val due = epochOf(2026, 5, 10)
        val completed = epochOf(2026, 5, 12)

        val next = RecurrenceCalculator.nextDueDateEpochMillis(
            recurrenceRule = "FREQ=DAILY;INTERVAL=3",
            currentDueEpochMillis = due,
            completedAtEpochMillis = completed,
            repeatFromCompletion = false,
            zoneId = utc,
        )

        assertEquals(LocalDate.of(2026, 5, 13), dateOf(next))
    }

    @Test
    fun dailyRecurrence_repeatFromCompletion_usesCompletionDate() {
        val due = epochOf(2026, 5, 10)
        val completed = epochOf(2026, 5, 12)

        val next = RecurrenceCalculator.nextDueDateEpochMillis(
            recurrenceRule = "FREQ=DAILY;INTERVAL=2",
            currentDueEpochMillis = due,
            completedAtEpochMillis = completed,
            repeatFromCompletion = true,
            zoneId = utc,
        )

        assertEquals(LocalDate.of(2026, 5, 14), dateOf(next))
    }

    @Test
    fun weeklyByDay_picksNextMatchingDayInSameWeek() {
        // 2026-05-11 is a Monday
        val monday = epochOf(2026, 5, 11)

        val next = RecurrenceCalculator.nextDueDateEpochMillis(
            recurrenceRule = "FREQ=WEEKLY;INTERVAL=1;BYDAY=MO,WE,FR",
            currentDueEpochMillis = monday,
            completedAtEpochMillis = monday,
            repeatFromCompletion = false,
            zoneId = utc,
        )

        assertEquals(LocalDate.of(2026, 5, 13), dateOf(next))
    }

    @Test
    fun weeklyByDay_rollsOverToNextIntervalWeek() {
        // 2026-05-15 is a Friday
        val friday = epochOf(2026, 5, 15)

        val next = RecurrenceCalculator.nextDueDateEpochMillis(
            recurrenceRule = "FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,FR",
            currentDueEpochMillis = friday,
            completedAtEpochMillis = friday,
            repeatFromCompletion = false,
            zoneId = utc,
        )

        // Monday of 2 weeks after the week of 2026-05-11 is 2026-05-25
        assertEquals(LocalDate.of(2026, 5, 25), dateOf(next))
    }

    @Test
    fun monthlyRecurrence_advancesByIntervalMonths() {
        val due = epochOf(2026, 1, 31)

        val next = RecurrenceCalculator.nextDueDateEpochMillis(
            recurrenceRule = "FREQ=MONTHLY;INTERVAL=1",
            currentDueEpochMillis = due,
            completedAtEpochMillis = due,
            repeatFromCompletion = false,
            zoneId = utc,
        )

        assertEquals(LocalDate.of(2026, 2, 28), dateOf(next))
    }

    @Test
    fun invalidRule_returnsNull() {
        val now = epochOf(2026, 5, 10)
        val next = RecurrenceCalculator.nextDueDateEpochMillis(
            recurrenceRule = "INVALID_RULE",
            currentDueEpochMillis = now,
            completedAtEpochMillis = now,
            repeatFromCompletion = false,
            zoneId = utc,
        )
        assertNull(next)
    }
}
