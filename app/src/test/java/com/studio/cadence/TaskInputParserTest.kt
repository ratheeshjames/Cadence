package com.studio.cadence

import com.studio.cadence.data.local.entity.TaskPriority
import com.studio.cadence.domain.parser.TaskInputParser
import com.studio.cadence.domain.recurrence.RecurrenceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class TaskInputParserTest {

    private val anchorDate = LocalDate.of(2026, 12, 7) // Monday
    private val utc = ZoneOffset.UTC

    @Test
    fun parsesMultiSentenceDictatedParagraph() {
        val drafts = TaskInputParser.parseAll(
            rawInput = "Team sync at 10am #Work. Buy groceries tomorrow 5pm !!",
            today = anchorDate,
            zoneId = utc,
        )

        assertEquals(2, drafts.size)

        val first = drafts[0]
        assertEquals("Team sync", first.title)
        assertEquals(10 * 60, first.dueTimeMinutes)
        assertEquals(anchorDate, first.dueDate)
        assertEquals("Work", first.projectName)
        assertEquals(TaskPriority.NONE, first.priority)

        val second = drafts[1]
        assertEquals("Buy groceries", second.title)
        assertEquals(anchorDate.plusDays(1), second.dueDate)
        assertEquals(17 * 60, second.dueTimeMinutes)
        assertEquals(TaskPriority.MEDIUM, second.priority)
        assertTrue(second.isImportant)
        assertFalse(second.isUrgent)
    }

    @Test
    fun parsesRecurrenceTagsDurationAndPomodoros() {
        val draft = TaskInputParser.parseSingle(
            rawClause = "Write architecture doc next monday 14:30 for 1 hour every 2 weeks p1 #Studio @deep @writing ~3p",
            today = anchorDate,
            zoneId = utc,
        )

        assertEquals("Write architecture doc", draft.title)
        assertEquals(LocalDate.of(2026, 12, 14), draft.dueDate)
        assertEquals(14 * 60 + 30, draft.dueTimeMinutes)
        assertEquals(60, draft.durationMinutes)
        assertEquals("FREQ=WEEKLY;INTERVAL=2", draft.recurrenceRule)
        assertEquals(TaskPriority.HIGH, draft.priority)
        assertTrue(draft.isUrgent && draft.isImportant)
        assertEquals("Studio", draft.projectName)
        assertEquals(listOf("deep", "writing"), draft.tagNames)
        assertEquals(3, draft.estimatedPomodoros)
    }

    @Test
    fun parsesRelativeDaysAndRecurrenceWeekday() {
        val draft = TaskInputParser.parseSingle(
            rawClause = "Water plants in 3 days every Monday 3 pomodoros !",
            today = anchorDate,
            zoneId = utc,
        )

        assertEquals("Water plants", draft.title)
        assertEquals(anchorDate.plusDays(3), draft.dueDate)
        assertEquals("FREQ=WEEKLY;INTERVAL=1;BYDAY=MO", draft.recurrenceRule)
        assertEquals(3, draft.estimatedPomodoros)
        assertEquals(TaskPriority.LOW, draft.priority)
    }

    @Test
    fun parsesDateIndependentBacklog() {
        val draft = TaskInputParser.parseSingle(
            rawClause = "Organize photo archive someday #Personal",
            today = anchorDate,
            zoneId = utc,
        )

        assertEquals("Organize photo archive", draft.title)
        assertTrue(draft.isDateIndependent)
        assertNull(draft.dueDate)
        assertEquals("Personal", draft.projectName)
    }

    @Test
    fun recurrenceCalculatorAdvancesWeeklyByDayAndRepeatFromCompletion() {
        val mondayMillis = LocalDate.of(2026, 12, 7).atStartOfDay(utc).toInstant().toEpochMilli()
        val thursdayCompletion = LocalDate.of(2026, 12, 10).atStartOfDay(utc).toInstant().toEpochMilli()

        val nextWed = RecurrenceCalculator.nextDueDateEpochMillis(
            recurrenceRule = "FREQ=WEEKLY;INTERVAL=1;BYDAY=MO,WE,FR",
            currentDueEpochMillis = mondayMillis,
            completedAtEpochMillis = mondayMillis,
            repeatFromCompletion = false,
            zoneId = utc,
        )
        assertEquals(
            LocalDate.of(2026, 12, 9),
            Instant.ofEpochMilli(nextWed!!).atZone(utc).toLocalDate(),
        )

        val nextFromCompletion = RecurrenceCalculator.nextDueDateEpochMillis(
            recurrenceRule = "FREQ=DAILY;INTERVAL=3",
            currentDueEpochMillis = mondayMillis,
            completedAtEpochMillis = thursdayCompletion,
            repeatFromCompletion = true,
            zoneId = utc,
        )
        assertEquals(
            LocalDate.of(2026, 12, 13),
            Instant.ofEpochMilli(nextFromCompletion!!).atZone(utc).toLocalDate(),
        )
    }
}
