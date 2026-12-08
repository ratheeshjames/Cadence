package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.priorityAccentColor
import com.example.ui.components.priorityContainerColor
import com.example.ui.theme.CadenceNumericTextStyles
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.CalendarViewMode
import com.studio.cadence.data.local.entity.TaskEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    tasks: List<TaskEntity>,
    viewMode: CalendarViewMode,
    selectedDate: LocalDate,
    onViewModeChange: (CalendarViewMode) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val zoneId = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now() }
    val tasksByDate = remember(tasks, zoneId) {
        tasks
            .filter { it.dueDateEpochMillis != null && !it.isDateIndependent }
            .groupBy { task ->
                Instant.ofEpochMilli(task.dueDateEpochMillis!!).atZone(zoneId).toLocalDate()
            }
    }

    val periodLabel = remember(selectedDate, viewMode) {
        when (viewMode) {
            CalendarViewMode.DAY -> selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy"))
            CalendarViewMode.MULTI_DAY -> {
                val end = selectedDate.plusDays(2)
                "${selectedDate.format(DateTimeFormatter.ofPattern("MMM d"))} – ${
                    end.format(DateTimeFormatter.ofPattern("MMM d"))
                }"
            }
            CalendarViewMode.MONTH -> selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.nav_calendar),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            actions = {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectDate(today)
                    },
                    modifier = Modifier.testTag("calendar_today_button"),
                ) {
                    Text(stringResource(R.string.calendar_today))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            CalendarViewMode.entries.forEachIndexed { index, mode ->
                val labelRes = when (mode) {
                    CalendarViewMode.DAY -> R.string.calendar_mode_day
                    CalendarViewMode.MULTI_DAY -> R.string.calendar_mode_multiday
                    CalendarViewMode.MONTH -> R.string.calendar_mode_month
                }
                SegmentedButton(
                    selected = viewMode == mode,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onViewModeChange(mode)
                    },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = CalendarViewMode.entries.size,
                    ),
                    modifier = Modifier.testTag("calendar_mode_${mode.name.lowercase()}"),
                ) {
                    Text(text = stringResource(labelRes))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = {
                    onSelectDate(
                        when (viewMode) {
                            CalendarViewMode.DAY -> selectedDate.minusDays(1)
                            CalendarViewMode.MULTI_DAY -> selectedDate.minusDays(3)
                            CalendarViewMode.MONTH -> selectedDate.minusMonths(1)
                        },
                    )
                },
                modifier = Modifier.testTag("calendar_prev_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.calendar_prev_cd),
                )
            }

            Text(
                text = periodLabel,
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurface,
            )

            IconButton(
                onClick = {
                    onSelectDate(
                        when (viewMode) {
                            CalendarViewMode.DAY -> selectedDate.plusDays(1)
                            CalendarViewMode.MULTI_DAY -> selectedDate.plusDays(3)
                            CalendarViewMode.MONTH -> selectedDate.plusMonths(1)
                        },
                    )
                },
                modifier = Modifier.testTag("calendar_next_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.calendar_next_cd),
                )
            }
        }

        when (viewMode) {
            CalendarViewMode.DAY -> DayTimelineView(
                date = selectedDate,
                dayTasks = tasksByDate[selectedDate].orEmpty(),
            )

            CalendarViewMode.MULTI_DAY -> MultiDayBlockView(
                startDate = selectedDate,
                tasksByDate = tasksByDate,
                onSelectDay = onSelectDate,
            )

            CalendarViewMode.MONTH -> MonthGridView(
                selectedDate = selectedDate,
                today = today,
                tasksByDate = tasksByDate,
                onSelectDate = onSelectDate,
            )
        }
    }
}

@Composable
private fun DayTimelineView(
    date: LocalDate,
    dayTasks: List<TaskEntity>,
) {
    val unscheduled = remember(dayTasks) { dayTasks.filter { it.dueTimeMinutes == null } }
    val byHour = remember(dayTasks) {
        dayTasks.filter { it.dueTimeMinutes != null }.groupBy { it.dueTimeMinutes!! / 60 }
    }
    val hours = remember { (6..22).toList() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (unscheduled.isNotEmpty()) {
            item(key = "all_day_header") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "All-day • ${date.format(DateTimeFormatter.ofPattern("MMM d"))}",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        unscheduled.forEach { task ->
                            CalendarTaskPill(task = task)
                        }
                    }
                }
            }
        }

        items(hours, key = { it }) { hour ->
            val hourTasks = byHour[hour].orEmpty()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = String.format(Locale.US, "%02d:00", hour),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(52.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (hourTasks.isEmpty()) {
                        Spacer(modifier = Modifier.height(28.dp))
                    } else {
                        hourTasks.forEach { task ->
                            CalendarTaskPill(task = task)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiDayBlockView(
    startDate: LocalDate,
    tasksByDate: Map<LocalDate, List<TaskEntity>>,
    onSelectDay: (LocalDate) -> Unit,
) {
    val days = remember(startDate) { listOf(startDate, startDate.plusDays(1), startDate.plusDays(2)) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        days.forEach { day ->
            val dayTasks = tasksByDate[day].orEmpty()
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onSelectDay(day) },
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column {
                        Text(
                            text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = day.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleLarge.tabular(),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (dayTasks.isEmpty()) {
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        dayTasks.forEach { task ->
                            CalendarTaskPill(task = task)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthGridView(
    selectedDate: LocalDate,
    today: LocalDate,
    tasksByDate: Map<LocalDate, List<TaskEntity>>,
    onSelectDate: (LocalDate) -> Unit,
) {
    val yearMonth = remember(selectedDate) { YearMonth.from(selectedDate) }
    val firstDayOfMonth = remember(yearMonth) { yearMonth.atDay(1) }
    val startOffset = remember(firstDayOfMonth) { firstDayOfMonth.dayOfWeek.value % 7 }
    val daysInMonth = remember(yearMonth) { yearMonth.lengthOfMonth() }
    val cells = remember(yearMonth) {
        val list = mutableListOf<LocalDate?>()
        repeat(startOffset) { list.add(null) }
        for (day in 1..daysInMonth) {
            list.add(yearMonth.atDay(day))
        }
        while (list.size % 7 != 0) list.add(null)
        list
    }
    val selectedDayTasks = tasksByDate[selectedDate].orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "weekday_headers") {
            val weekdayLabels = listOf(
                DayOfWeek.SUNDAY,
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY,
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayLabels.forEach { dayOfWeek ->
                    Text(
                        text = dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item(key = "month_cells") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        week.forEach { date ->
                            if (date == null) {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val isSelected = date == selectedDate
                                val isToday = date == today
                                val hasTasks = !tasksByDate[date].isNullOrEmpty()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(MaterialTheme.shapes.small)
                                        .background(
                                            when {
                                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                else -> MaterialTheme.colorScheme.surfaceContainerLowest
                                            },
                                        )
                                        .then(
                                            if (isToday && !isSelected) {
                                                Modifier.border(
                                                    width = 1.5.dp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    shape = MaterialTheme.shapes.small,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { onSelectDate(date) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = date.dayOfMonth.toString(),
                                            style = CadenceNumericTextStyles.CalendarDayNumber,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                        if (hasTasks) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.tertiary),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "selected_day_label") {
            Text(
                text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (selectedDayTasks.isEmpty()) {
            item(key = "empty_day") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.calendar_empty_day),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(selectedDayTasks, key = { it.id }) { task ->
                CalendarTaskPill(task = task)
            }
        }
    }
}

@Composable
private fun CalendarTaskPill(task: TaskEntity) {
    val accent = priorityAccentColor(task.priority)
    val container = priorityContainerColor(task.priority)
    Surface(
        shape = MaterialTheme.shapes.small,
        color = container,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = task.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${task.durationMinutes}m",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = accent,
            )
        }
    }
}
