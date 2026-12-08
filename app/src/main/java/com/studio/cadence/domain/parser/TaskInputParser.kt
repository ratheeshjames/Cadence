package com.studio.cadence.domain.parser

import com.studio.cadence.data.local.entity.TaskPriority
import com.studio.cadence.domain.recurrence.RecurrenceCalculator
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

data class ParsedTaskDraft(
    val title: String,
    val priority: TaskPriority = TaskPriority.NONE,
    val isUrgent: Boolean = priority.defaultUrgent(),
    val isImportant: Boolean = priority.defaultImportant(),
    val dueDate: LocalDate? = null,
    val dueDateEpochMillis: Long? = null,
    val dueTimeMinutes: Int? = null,
    val durationMinutes: Int = 30,
    val isDateIndependent: Boolean = false,
    val recurrenceRule: String? = null,
    val repeatFromCompletion: Boolean = false,
    val projectName: String? = null,
    val tagNames: List<String> = emptyList(),
    val estimatedPomodoros: Int = 1,
)

/**
 * Pure Kotlin deterministic natural-language task parser.
 * Supports multi-sentence splitting and inline extraction of dates, times,
 * durations, recurrence rules, priorities, projects (#), tags (@), and pomodoro estimates.
 */
object TaskInputParser {

    private val sentenceSplitRegex = Regex("""(?<!\d)\.(?=\s|$)|[\r\n;]+""")

    private val priorityPCodeRegex = Regex("""(?i)(?:^|\s)p([1-4])(?=\s|$)""")
    private val priorityBangRegex = Regex("""(?:^|\s)(!{1,3})(?=\s|$)""")

    private val projectRegex = Regex("""(?:^|\s)#([A-Za-z0-9][A-Za-z0-9_-]{0,31})(?=\s|$)""")
    private val tagRegex = Regex("""(?:^|\s)@([A-Za-z0-9][A-Za-z0-9_-]{0,31})(?=\s|$)""")

    private val pomodoroTildeRegex = Regex("""(?i)(?:^|\s)~(\d{1,2})p(?=\s|$)""")
    private val pomodoroWordsRegex = Regex("""(?i)(?:^|\s)(\d{1,2})\s+pomodoros?(?=\s|$)""")

    private val repeatFromCompletionRegex = Regex("""(?i)(?:^|\s)(?:after|from)\s+completion(?=\s|$)""")
    private val everyDayRegex = Regex("""(?i)(?:^|\s)(?:every\s+day|daily)(?=\s|$)""")
    private val everyNDaysRegex = Regex("""(?i)(?:^|\s)every\s+(\d{1,3})\s+days?(?=\s|$)""")
    private val everyWeekdayRegex = Regex("""(?i)(?:^|\s)(?:every\s+weekday|weekdays)(?=\s|$)""")
    private val everyNWeeksRegex = Regex("""(?i)(?:^|\s)every\s+(\d{1,2})\s+weeks?(?=\s|$)""")
    private val everyWeekRegex = Regex("""(?i)(?:^|\s)(?:every\s+week|weekly)(?=\s|$)""")
    private val everyNMonthsRegex = Regex("""(?i)(?:^|\s)every\s+(\d{1,2})\s+months?(?=\s|$)""")
    private val everyMonthRegex = Regex("""(?i)(?:^|\s)(?:every\s+month|monthly)(?=\s|$)""")
    private val everyWeekdayNameRegex = Regex(
        """(?i)(?:^|\s)every\s+((?:mon(?:day)?|tue(?:sday)?|wed(?:nesday)?|thu(?:rsday)?|fri(?:day)?|sat(?:urday)?|sun(?:day)?)(?:\s*(?:,|and)\s*(?:mon(?:day)?|tue(?:sday)?|wed(?:nesday)?|thu(?:rsday)?|fri(?:day)?|sat(?:urday)?|sun(?:day)?))*)(?=\s|$)""",
    )

    private val durationHoursRegex = Regex("""(?i)(?:^|\s)(?:for\s+)?(\d+(?:\.\d+)?)\s*(?:hours?|hrs?|h)(?=\s|$)""")
    private val durationMinsRegex = Regex("""(?i)(?:^|\s)(?:for\s+)?(\d{1,3})\s*(?:minutes?|mins?|m)(?=\s|$)""")

    private val isoDateRegex = Regex("""(?:^|\s)(\d{4}-\d{2}-\d{2})(?=\s|$)""")
    private val inNDaysRegex = Regex("""(?i)(?:^|\s)in\s+(\d{1,3})\s+days?(?=\s|$)""")
    private val inNWeeksRegex = Regex("""(?i)(?:^|\s)in\s+(\d{1,2})\s+weeks?(?=\s|$)""")
    private val nextWeekdayRegex = Regex(
        """(?i)(?:^|\s)next\s+(mon(?:day)?|tue(?:sday)?|wed(?:nesday)?|thu(?:rsday)?|fri(?:day)?|sat(?:urday)?|sun(?:day)?)(?=\s|$)""",
    )
    private val todayRegex = Regex("""(?i)(?:^|\s)today(?=\s|$)""")
    private val tomorrowRegex = Regex("""(?i)(?:^|\s)(?:tomorrow|tmr)(?=\s|$)""")
    private val nextWeekRegex = Regex("""(?i)(?:^|\s)next\s+week(?=\s|$)""")
    private val backlogRegex = Regex("""(?i)(?:^|\s)(?:backlog|someday|undated)(?=\s|$)""")

    private val timeAmPmRegex = Regex("""(?i)(?:^|\s)(?:at\s+)?(1[0-2]|[1-9])(?::([0-5]\d))?\s*(am|pm)(?=\s|$)""")
    private val time24Regex = Regex("""(?i)(?:^|\s)(?:at\s+)?([01]?\d|2[0-3]):([0-5]\d)(?=\s|$)""")

    fun parseAll(
        rawInput: String,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<ParsedTaskDraft> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return emptyList()

        return sentenceSplitRegex
            .split(trimmed)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { clause ->
                val draft = parseSingle(clause, today = today, zoneId = zoneId)
                draft.takeIf { it.title.isNotBlank() }
            }
    }

    fun parseSingle(
        rawClause: String,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ParsedTaskDraft {
        var working = rawClause.trim()
        if (working.isEmpty()) {
            return ParsedTaskDraft(title = "")
        }

        // 1. Priority (p1-p4 or !!! / !! / !)
        var priority = TaskPriority.NONE
        priorityPCodeRegex.find(working)?.let { match ->
            priority = when (match.groupValues[1]) {
                "1" -> TaskPriority.HIGH
                "2" -> TaskPriority.MEDIUM
                "3" -> TaskPriority.LOW
                else -> TaskPriority.NONE
            }
            working = working.removeRange(match.range)
        } ?: priorityBangRegex.find(working)?.let { match ->
            priority = when (match.groupValues[1].length) {
                3 -> TaskPriority.HIGH
                2 -> TaskPriority.MEDIUM
                1 -> TaskPriority.LOW
                else -> TaskPriority.NONE
            }
            working = working.removeRange(match.range)
        }

        // 2. Project (#ProjectName)
        var projectName: String? = null
        projectRegex.find(working)?.let { match ->
            projectName = match.groupValues[1]
            working = working.removeRange(match.range)
        }

        // 3. Tags (@TagName) — supports multiple tags
        val tags = mutableListOf<String>()
        while (true) {
            val match = tagRegex.find(working) ?: break
            tags.add(match.groupValues[1])
            working = working.removeRange(match.range)
        }

        // 4. Pomodoro estimate (~3p or 3 pomodoros)
        var estimatedPomodoros = 1
        pomodoroTildeRegex.find(working)?.let { match ->
            estimatedPomodoros = (match.groupValues[1].toIntOrNull() ?: 1).coerceIn(1, 24)
            working = working.removeRange(match.range)
        } ?: pomodoroWordsRegex.find(working)?.let { match ->
            estimatedPomodoros = (match.groupValues[1].toIntOrNull() ?: 1).coerceIn(1, 24)
            working = working.removeRange(match.range)
        }

        // 5. Recurrence rules
        var recurrenceRule: String? = null
        var repeatFromCompletion = false
        repeatFromCompletionRegex.find(working)?.let { match ->
            repeatFromCompletion = true
            working = working.removeRange(match.range)
        }

        when {
            everyWeekdayNameRegex.containsMatchIn(working) -> {
                val match = everyWeekdayNameRegex.find(working)!!
                val dayTokens = match.groupValues[1]
                    .split(Regex("""\s*(?:,|and)\s*""", RegexOption.IGNORE_CASE))
                    .mapNotNull { parseDayOfWeek(it.trim()) }
                    .distinct()
                if (dayTokens.isNotEmpty()) {
                    val byDay = dayTokens.joinToString(",") { RecurrenceCalculator.dayOfWeekToCode(it) }
                    recurrenceRule = "FREQ=WEEKLY;INTERVAL=1;BYDAY=$byDay"
                }
                working = working.removeRange(match.range)
            }
            everyNDaysRegex.containsMatchIn(working) -> {
                val match = everyNDaysRegex.find(working)!!
                val interval = (match.groupValues[1].toIntOrNull() ?: 1).coerceAtLeast(1)
                recurrenceRule = "FREQ=DAILY;INTERVAL=$interval"
                working = working.removeRange(match.range)
            }
            everyDayRegex.containsMatchIn(working) -> {
                val match = everyDayRegex.find(working)!!
                recurrenceRule = "FREQ=DAILY;INTERVAL=1"
                working = working.removeRange(match.range)
            }
            everyWeekdayRegex.containsMatchIn(working) -> {
                val match = everyWeekdayRegex.find(working)!!
                recurrenceRule = "FREQ=WEEKLY;INTERVAL=1;BYDAY=MO,TU,WE,TH,FR"
                working = working.removeRange(match.range)
            }
            everyNWeeksRegex.containsMatchIn(working) -> {
                val match = everyNWeeksRegex.find(working)!!
                val interval = (match.groupValues[1].toIntOrNull() ?: 1).coerceAtLeast(1)
                recurrenceRule = "FREQ=WEEKLY;INTERVAL=$interval"
                working = working.removeRange(match.range)
            }
            everyWeekRegex.containsMatchIn(working) -> {
                val match = everyWeekRegex.find(working)!!
                recurrenceRule = "FREQ=WEEKLY;INTERVAL=1"
                working = working.removeRange(match.range)
            }
            everyNMonthsRegex.containsMatchIn(working) -> {
                val match = everyNMonthsRegex.find(working)!!
                val interval = (match.groupValues[1].toIntOrNull() ?: 1).coerceAtLeast(1)
                recurrenceRule = "FREQ=MONTHLY;INTERVAL=$interval"
                working = working.removeRange(match.range)
            }
            everyMonthRegex.containsMatchIn(working) -> {
                val match = everyMonthRegex.find(working)!!
                recurrenceRule = "FREQ=MONTHLY;INTERVAL=1"
                working = working.removeRange(match.range)
            }
        }

        // 6. Duration ("for 1 hour", "for 45 minutes", "1.5h", "30m")
        var durationMinutes = 30
        var durationParsed = false
        durationHoursRegex.find(working)?.let { match ->
            val hours = match.groupValues[1].toDoubleOrNull()
            if (hours != null && hours > 0.0) {
                durationMinutes = (hours * 60.0).roundToInt().coerceIn(5, 480)
                durationParsed = true
                working = working.removeRange(match.range)
            }
        }
        if (!durationParsed) {
            durationMinsRegex.find(working)?.let { match ->
                val mins = match.groupValues[1].toIntOrNull()
                if (mins != null && mins > 0) {
                    durationMinutes = mins.coerceIn(5, 480)
                    working = working.removeRange(match.range)
                }
            }
        }

        // 7. Time ("at 4pm", "at 4:30pm", "14:30", "5pm")
        var dueTimeMinutes: Int? = null
        timeAmPmRegex.find(working)?.let { match ->
            val rawHour = match.groupValues[1].toIntOrNull()
            val minute = match.groupValues[2].toIntOrNull() ?: 0
            val meridiem = match.groupValues[3].lowercase()
            if (rawHour != null) {
                val hour24 = when {
                    meridiem == "am" && rawHour == 12 -> 0
                    meridiem == "pm" && rawHour < 12 -> rawHour + 12
                    else -> rawHour
                }
                dueTimeMinutes = hour24 * 60 + minute
                working = working.removeRange(match.range)
            }
        } ?: time24Regex.find(working)?.let { match ->
            val hour24 = match.groupValues[1].toIntOrNull()
            val minute = match.groupValues[2].toIntOrNull()
            if (hour24 != null && minute != null) {
                dueTimeMinutes = hour24 * 60 + minute
                working = working.removeRange(match.range)
            }
        }

        // 8. Date ("today", "tomorrow", "next monday", "in 3 days", "in 2 weeks", "YYYY-MM-DD", "backlog")
        var dueDate: LocalDate? = null
        var isDateIndependent = false

        when {
            isoDateRegex.containsMatchIn(working) -> {
                val match = isoDateRegex.find(working)!!
                runCatching { LocalDate.parse(match.groupValues[1]) }.onSuccess { parsed ->
                    dueDate = parsed
                    working = working.removeRange(match.range)
                }
            }
            inNDaysRegex.containsMatchIn(working) -> {
                val match = inNDaysRegex.find(working)!!
                val days = match.groupValues[1].toLongOrNull() ?: 1L
                dueDate = today.plusDays(days)
                working = working.removeRange(match.range)
            }
            inNWeeksRegex.containsMatchIn(working) -> {
                val match = inNWeeksRegex.find(working)!!
                val weeks = match.groupValues[1].toLongOrNull() ?: 1L
                dueDate = today.plusWeeks(weeks)
                working = working.removeRange(match.range)
            }
            nextWeekdayRegex.containsMatchIn(working) -> {
                val match = nextWeekdayRegex.find(working)!!
                val targetDay = parseDayOfWeek(match.groupValues[1])
                if (targetDay != null) {
                    dueDate = today.with(TemporalAdjusters.next(targetDay))
                    working = working.removeRange(match.range)
                }
            }
            todayRegex.containsMatchIn(working) -> {
                val match = todayRegex.find(working)!!
                dueDate = today
                working = working.removeRange(match.range)
            }
            tomorrowRegex.containsMatchIn(working) -> {
                val match = tomorrowRegex.find(working)!!
                dueDate = today.plusDays(1)
                working = working.removeRange(match.range)
            }
            nextWeekRegex.containsMatchIn(working) -> {
                val match = nextWeekRegex.find(working)!!
                dueDate = today.plusWeeks(1)
                working = working.removeRange(match.range)
            }
            backlogRegex.containsMatchIn(working) -> {
                val match = backlogRegex.find(working)!!
                isDateIndependent = true
                working = working.removeRange(match.range)
            }
        }

        // If a clock time or recurrence rule was parsed without an explicit date, anchor to today
        if (dueDate == null && !isDateIndependent && (dueTimeMinutes != null || recurrenceRule != null)) {
            dueDate = today
        }

        val dueDateEpochMillis = dueDate
            ?.atStartOfDay(zoneId)
            ?.toInstant()
            ?.toEpochMilli()

        val cleanTitle = working
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trimEnd(',', '-', ':')
            .trim()

        return ParsedTaskDraft(
            title = cleanTitle.ifEmpty { rawClause.trim() },
            priority = priority,
            isUrgent = priority.defaultUrgent(),
            isImportant = priority.defaultImportant(),
            dueDate = dueDate,
            dueDateEpochMillis = dueDateEpochMillis,
            dueTimeMinutes = dueTimeMinutes,
            durationMinutes = durationMinutes,
            isDateIndependent = isDateIndependent,
            recurrenceRule = recurrenceRule,
            repeatFromCompletion = repeatFromCompletion,
            projectName = projectName,
            tagNames = tags.distinct(),
            estimatedPomodoros = estimatedPomodoros,
        )
    }

    private fun parseDayOfWeek(token: String): DayOfWeek? = when (token.lowercase()) {
        "mon", "monday" -> DayOfWeek.MONDAY
        "tue", "tuesday" -> DayOfWeek.TUESDAY
        "wed", "wednesday" -> DayOfWeek.WEDNESDAY
        "thu", "thursday" -> DayOfWeek.THURSDAY
        "fri", "friday" -> DayOfWeek.FRIDAY
        "sat", "saturday" -> DayOfWeek.SATURDAY
        "sun", "sunday" -> DayOfWeek.SUNDAY
        else -> null
    }
}
