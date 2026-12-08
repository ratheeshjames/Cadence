package com.studio.cadence.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.priorityAccentColor
import com.example.ui.components.priorityContainerColor
import com.example.ui.theme.CadenceMotion
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.CalendarViewMode
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.TaskEntity
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val HOUR_HEIGHT: Dp = 64.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onOpenQuickCapture: (date: LocalDate, startTimeMinutes: Int?) -> Unit,
    onLaunchFocusForTask: (TaskEntity) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            delay(30_000L)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = state.visibleMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)),
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            actions = {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.jumpToToday()
                    },
                    modifier = Modifier.testTag("calendar_jump_today_button"),
                ) {
                    Icon(Icons.Rounded.Today, contentDescription = "Jump to today")
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("calendar_settings_button"),
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )

        // 3-Mode Switcher: Day Timeline | Multi-Day Grid | Month Overview
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            val modes = listOf(
                CalendarViewMode.DAY to "Day",
                CalendarViewMode.MULTI_DAY to "Multi-Day",
                CalendarViewMode.MONTH to "Month",
            )
            modes.forEachIndexed { index, (mode, label) ->
                SegmentedButton(
                    selected = state.viewMode == mode,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.setViewMode(mode)
                    },
                    shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                    modifier = Modifier.testTag("calendar_mode_${mode.name.lowercase()}"),
                ) {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        when (state.viewMode) {
            CalendarViewMode.DAY -> DayTimelineContent(
                state = state,
                currentTime = currentTime,
                onSelectDate = viewModel::selectDate,
                onToggleAllDay = viewModel::toggleAllDayTray,
                onToggleComplete = viewModel::toggleTaskCompleted,
                onLaunchFocus = onLaunchFocusForTask,
                onSlotTap = onOpenQuickCapture,
            )

            CalendarViewMode.MULTI_DAY -> MultiDayTimeBlockingGrid(
                state = state,
                currentTime = currentTime,
                onSetSpan = viewModel::setMultiDaySpan,
                onShiftDays = viewModel::shiftDays,
                onSelectDate = viewModel::selectDate,
                onLaunchFocus = onLaunchFocusForTask,
                onSlotTap = onOpenQuickCapture,
            )

            CalendarViewMode.MONTH -> MonthOverviewContent(
                state = state,
                onShiftMonth = viewModel::shiftMonth,
                onSelectDate = viewModel::selectDate,
                onToggleComplete = viewModel::toggleTaskCompleted,
                onLaunchFocus = onLaunchFocusForTask,
                onAddForDate = { date -> onOpenQuickCapture(date, null) },
            )
        }
    }
}

@Composable
private fun DayTimelineContent(
    state: CalendarUiState,
    currentTime: LocalTime,
    onSelectDate: (LocalDate) -> Unit,
    onToggleAllDay: () -> Unit,
    onToggleComplete: (String) -> Unit,
    onLaunchFocus: (TaskEntity) -> Unit,
    onSlotTap: (LocalDate, Int?) -> Unit,
) {
    val today = remember { LocalDate.now() }
    val weekStart = remember(state.selectedDate) {
        val diff = state.selectedDate.dayOfWeek.value - DayOfWeek.MONDAY.value
        state.selectedDate.minusDays(diff.toLong())
    }
    val scrollState = rememberScrollState()

    // Scroll near 08:00 on initial composition for immediate usability
    LaunchedEffect(Unit) {
        val targetHour = (currentTime.hour - 1).coerceIn(6, 18)
        scrollState.scrollTo(targetHour * 140)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Interactive Week-Strip Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            (0..6).forEach { offset ->
                val day = weekStart.plusDays(offset.toLong())
                val isSelected = day == state.selectedDate
                val isToday = day == today
                val hasItems = !state.tasksByDate[day].isNullOrEmpty()
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isToday -> MaterialTheme.colorScheme.primaryContainer
                        else -> Color.Transparent
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onSelectDate(day) }
                        .testTag("week_strip_day_${day}"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US).take(3),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Text(
                            text = day.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleSmall.tabular(),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hasItems) {
                                        if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.Transparent
                                    },
                                ),
                        )
                    }
                }
            }
        }

        // Collapsible All-Day & Undated Tray
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .animateContentSize(CadenceMotion.SizeSpring),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onToggleAllDay)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "All-Day & Undated (${state.allDayAndUndatedTasks.size})",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(
                        imageVector = if (state.isAllDayExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Toggle all-day tray",
                    )
                }

                AnimatedVisibility(visible = state.isAllDayExpanded && state.allDayAndUndatedTasks.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.allDayAndUndatedTasks.take(5).forEach { task ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                IconButton(
                                    onClick = { onToggleComplete(task.id) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        imageVector = if (task.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.Circle,
                                        contentDescription = "Complete ${task.title}",
                                        tint = priorityAccentColor(task.priority),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Text(
                                    text = "${task.emoji?.let { "$it " } ?: ""}${task.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onLaunchFocus(task) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Start focus for ${task.title}",
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Column Headers: Scheduled Tasks (Left) vs. Completed Focus Sessions (Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 60.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Scheduled Tasks (${state.scheduledDayTasks.size})",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "Completed Focus (${state.completedFocusBlocks.size})",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f),
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // 24-Hour Scrollable Split Timeline
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
        ) {
            val totalHeight = HOUR_HEIGHT * 24
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeight)
                    .padding(bottom = 88.dp),
            ) {
                // Hour Grid Lines + Tap-to-Add Empty Slots
                Column(modifier = Modifier.fillMaxSize()) {
                    (0..23).forEach { hour ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(HOUR_HEIGHT)
                                .clickable { onSlotTap(state.selectedDate, hour * 60) }
                                .testTag("day_timeline_hour_$hour"),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d:00", hour),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .width(56.dp)
                                    .padding(start = 12.dp, top = 2.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(end = 16.dp),
                            ) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                            }
                        }
                    }
                }

                // Overlay Split Columns: Left = Scheduled Tasks, Right = Completed Focus Sessions
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 60.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Left Column: Scheduled Tasks
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        state.scheduledDayTasks.forEach { task ->
                            val startMins = (task.dueTimeMinutes ?: 0).coerceIn(0, 23 * 60 + 45)
                            val topOffset = HOUR_HEIGHT * (startMins / 60f)
                            val blockHeight = (HOUR_HEIGHT * (task.durationMinutes.coerceAtLeast(25) / 60f)).coerceAtLeast(36.dp)
                            val accent = priorityAccentColor(task.priority)
                            val bg = priorityContainerColor(task.priority)

                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = bg,
                                modifier = Modifier
                                    .offset(y = topOffset)
                                    .fillMaxWidth()
                                    .height(blockHeight)
                                    .border(1.dp, accent.copy(alpha = 0.5f), MaterialTheme.shapes.small)
                                    .testTag("timeline_task_${task.id}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${formatClockMinutes(startMins)} • ${task.durationMinutes}m",
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onLaunchFocus(task) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Focus on ${task.title}",
                                            tint = accent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right Column: Completed Focus Sessions
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        state.completedFocusBlocks.forEach { block ->
                            val topOffset = HOUR_HEIGHT * (block.startMinutes / 60f)
                            val blockHeight = (HOUR_HEIGHT * (block.durationMinutes.coerceAtLeast(20) / 60f)).coerceAtLeast(34.dp)
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier
                                    .offset(y = topOffset)
                                    .fillMaxWidth()
                                    .height(blockHeight)
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f),
                                        MaterialTheme.shapes.small,
                                    ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = block.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${block.durationMinutes}m logged",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Current Time Indicator Line
                if (state.selectedDate == today) {
                    CurrentTimeLine(
                        currentTime = currentTime,
                        startPadding = 56.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun MultiDayTimeBlockingGrid(
    state: CalendarUiState,
    currentTime: LocalTime,
    onSetSpan: (Int) -> Unit,
    onShiftDays: (Long) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onLaunchFocus: (TaskEntity) -> Unit,
    onSlotTap: (LocalDate, Int?) -> Unit,
) {
    val today = remember { LocalDate.now() }
    val days = remember(state.selectedDate, state.multiDaySpan) {
        (0 until state.multiDaySpan).map { state.selectedDate.plusDays(it.toLong()) }
    }
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        scrollState.scrollTo(7 * 140)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Span toggle (3-Day / 5-Day) & Navigation Arrows
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.multiDaySpan == 3,
                    onClick = { onSetSpan(3) },
                    label = { Text("3 Days") },
                    modifier = Modifier.testTag("multiday_3_chip"),
                )
                FilterChip(
                    selected = state.multiDaySpan == 5,
                    onClick = { onSetSpan(5) },
                    label = { Text("5 Days") },
                    modifier = Modifier.testTag("multiday_5_chip"),
                )
            }
            Row {
                IconButton(onClick = { onShiftDays(-state.multiDaySpan.toLong()) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous days")
                }
                IconButton(onClick = { onShiftDays(state.multiDaySpan.toLong()) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next days")
                }
            }
        }

        // Day Column Headers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 52.dp, end = 8.dp, bottom = 6.dp),
        ) {
            days.forEach { day ->
                val isToday = day == today
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onSelectDate(day) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US).take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Scrollable 24-Hour Multi-Day Time-Blocking Grid
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
        ) {
            val totalHeight = HOUR_HEIGHT * 24
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeight),
            ) {
                // Background Grid
                Column(modifier = Modifier.fillMaxSize()) {
                    (0..23).forEach { hour ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(HOUR_HEIGHT),
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d:00", hour),
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .width(52.dp)
                                    .padding(start = 8.dp, top = 2.dp),
                            )
                            days.forEach { day ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .border(
                                            width = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                        )
                                        .clickable { onSlotTap(day, hour * 60) },
                                )
                            }
                        }
                    }
                }

                // Task Blocks Overlay per Day Column
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 52.dp, end = 4.dp),
                ) {
                    days.forEach { day ->
                        val timedTasks = state.tasksByDate[day].orEmpty().filter { it.dueTimeMinutes != null }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 2.dp),
                        ) {
                            timedTasks.forEach { task ->
                                val startMins = (task.dueTimeMinutes ?: 0).coerceIn(0, 23 * 60 + 45)
                                val topOffset = HOUR_HEIGHT * (startMins / 60f)
                                val blockHeight = (HOUR_HEIGHT * (task.durationMinutes.coerceAtLeast(25) / 60f)).coerceAtLeast(28.dp)
                                val projectColor = parseHexColorOrNull(
                                    task.projectId?.let { state.projectsById[it]?.colorHex },
                                ) ?: priorityAccentColor(task.priority)

                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = projectColor.copy(alpha = 0.22f),
                                    modifier = Modifier
                                        .offset(y = topOffset)
                                        .fillMaxWidth()
                                        .height(blockHeight)
                                        .border(1.dp, projectColor.copy(alpha = 0.7f), MaterialTheme.shapes.extraSmall)
                                        .clickable { onLaunchFocus(task) },
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(4.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (today in days) {
                    CurrentTimeLine(
                        currentTime = currentTime,
                        startPadding = 52.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthOverviewContent(
    state: CalendarUiState,
    onShiftMonth: (Long) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onToggleComplete: (String) -> Unit,
    onLaunchFocus: (TaskEntity) -> Unit,
    onAddForDate: (LocalDate) -> Unit,
) {
    val today = remember { LocalDate.now() }
    val month: YearMonth = state.visibleMonth
    val firstDayOfMonth = month.atDay(1)
    val leadingBlanks = (firstDayOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    val totalDays = month.lengthOfMonth()
    val totalCells = ((leadingBlanks + totalDays + 6) / 7) * 7
    val selectedAgenda = state.tasksByDate[state.selectedDate].orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "month_nav") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { onShiftMonth(-1) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                }
                Text(
                    text = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)),
                    style = MaterialTheme.typography.titleMedium,
                )
                IconButton(onClick = { onShiftMonth(1) }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                }
            }
        }

        item(key = "weekday_headers") {
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                }
            }
        }

        item(key = "month_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val rows = totalCells / 7
                repeat(rows) { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        repeat(7) { col ->
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - leadingBlanks + 1
                            if (dayNum in 1..totalDays) {
                                val date = month.atDay(dayNum)
                                val dayTasks = state.tasksByDate[date].orEmpty()
                                val isSelected = date == state.selectedDate
                                val isToday = date == today

                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        isToday -> MaterialTheme.colorScheme.surfaceContainerHighest
                                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(68.dp)
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { onSelectDate(date) }
                                        .testTag("month_cell_$date"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                        dayTasks.take(2).forEach { task ->
                                            val pillColor = priorityAccentColor(task.priority)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(MaterialTheme.shapes.extraSmall)
                                                    .background(pillColor.copy(alpha = 0.2f))
                                                    .padding(horizontal = 3.dp, vertical = 1.dp),
                                            ) {
                                                Text(
                                                    text = task.title,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        if (dayTasks.size > 2) {
                                            Text(
                                                text = "+${dayTasks.size - 2}",
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Selected Date Agenda Below Month Grid
        item(key = "agenda_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)),
                    style = MaterialTheme.typography.titleMedium,
                )
                IconButton(onClick = { onAddForDate(state.selectedDate) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add task on selected date")
                }
            }
        }

        if (selectedAgenda.isEmpty()) {
            item(key = "agenda_empty") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No tasks scheduled for this date. Tap + to schedule one.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(selectedAgenda, key = { it.id }) { task ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = { onToggleComplete(task.id) },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = if (task.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.Circle,
                                contentDescription = "Toggle ${task.title}",
                                tint = priorityAccentColor(task.priority),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = buildList {
                                task.dueTimeMinutes?.let { add(formatClockMinutes(it)) }
                                add("${task.durationMinutes}m")
                                add(task.priority.flagCode)
                            }.joinToString(" • ")
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onLaunchFocus(task) }) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Start focus on ${task.title}",
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentTimeLine(
    currentTime: LocalTime,
    startPadding: Dp,
) {
    val minutesNow = currentTime.hour * 60 + currentTime.minute
    val yOffset = HOUR_HEIGHT * (minutesNow / 60f)
    val lineColor = MaterialTheme.colorScheme.error

    Canvas(
        modifier = Modifier
            .offset(y = yOffset)
            .fillMaxWidth()
            .height(10.dp)
            .padding(start = startPadding, end = 8.dp),
    ) {
        val cy = size.height / 2f
        drawCircle(color = lineColor, radius = 4.dp.toPx(), center = Offset(0f, cy))
        drawLine(
            color = lineColor,
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 1.8.dp.toPx(),
        )
    }
}

private fun formatClockMinutes(minutes: Int): String =
    String.format(Locale.US, "%02d:%02d", (minutes / 60).coerceIn(0, 23), (minutes % 60).coerceIn(0, 59))

private fun parseHexColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
}
