package com.studio.cadence.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.priorityAccentColor
import com.example.ui.components.priorityContainerColor
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.TaskEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    viewModel: InsightsViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    var addQuadrantTarget by remember { mutableStateOf<EisenhowerQuadrant?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = "Insights",
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            actions = {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("insights_settings_button"),
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            val tabs = listOf(
                InsightsTab.ANALYTICS to "Focus Analytics",
                InsightsTab.MATRIX to "Eisenhower Matrix",
            )
            tabs.forEachIndexed { idx, (tab, label) ->
                SegmentedButton(
                    selected = state.activeTab == tab,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.selectTab(tab)
                    },
                    shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                    modifier = Modifier.testTag("insights_tab_${tab.name.lowercase()}"),
                ) {
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        when (state.activeTab) {
            InsightsTab.ANALYTICS -> AnalyticsDashboard(
                state = state,
                onSelectRange = viewModel::selectTrendRange,
            )

            InsightsTab.MATRIX -> EisenhowerMatrixView(
                quadrantTasks = state.quadrantTasks,
                onToggleTask = { id ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.toggleTaskCompleted(id)
                },
                onRequestAddTask = { q -> addQuadrantTarget = q },
            )
        }
    }

    addQuadrantTarget?.let { targetQuadrant ->
        AddQuadrantTaskDialog(
            quadrant = targetQuadrant,
            onDismiss = { addQuadrantTarget = null },
            onConfirm = { title ->
                viewModel.createTaskInQuadrant(targetQuadrant, title)
                addQuadrantTarget = null
            },
        )
    }
}

@Composable
private fun AnalyticsDashboard(
    state: InsightsUiState,
    onSelectRange: (TrendRange) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 4 Summary KPI Cards
        item(key = "kpi_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiCard(
                        title = "Total Focus Hours",
                        value = String.format(Locale.US, "%.1fh", state.totalFocusMinutes / 60f),
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                    )
                    KpiCard(
                        title = "Pomodoros",
                        value = state.completedPomodoros.toString(),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiCard(
                        title = "Tasks Completed",
                        value = state.completedTasksCount.toString(),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                    )
                    KpiCard(
                        title = "Active Streak",
                        value = "${state.activeStreakDays}d",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Project Time Distribution Donut Chart
        item(key = "project_donut_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("Project Time Distribution", style = MaterialTheme.typography.titleMedium)

                    if (state.projectSlices.isEmpty()) {
                        Text(
                            text = "Complete a focus session to see time distribution by project.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val fallbackColors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary,
                            MaterialTheme.colorScheme.secondary,
                            MaterialTheme.colorScheme.error,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(136.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokePx = 18.dp.toPx()
                                    val inset = strokePx / 2f
                                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                    var startAngle = -90f
                                    state.projectSlices.forEachIndexed { idx, slice ->
                                        val sweep = (slice.percentage * 360f).coerceAtLeast(2f)
                                        val color = runCatching { Color(android.graphics.Color.parseColor(slice.colorHex)) }
                                            .getOrElse { fallbackColors[idx % fallbackColors.size] }
                                        drawArc(
                                            color = color,
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSize,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                                        )
                                        startAngle += sweep
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${state.totalFocusMinutes}m",
                                        style = MaterialTheme.typography.titleMedium.tabular(),
                                    )
                                    Text(
                                        text = "Total",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.projectSlices.take(5).forEachIndexed { idx, slice ->
                                    val color = runCatching { Color(android.graphics.Color.parseColor(slice.colorHex)) }
                                        .getOrElse { fallbackColors[idx % fallbackColors.size] }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(color),
                                        )
                                        Text(
                                            text = slice.projectName,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${(slice.percentage * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium.tabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Focus Trend Bar Chart (7D / 30D Toggle)
        item(key = "daily_trend_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Daily Focus Trend", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TrendRange.entries.forEach { range ->
                                FilterChip(
                                    selected = state.trendRange == range,
                                    onClick = { onSelectRange(range) },
                                    label = { Text(range.label, style = MaterialTheme.typography.labelSmall.tabular()) },
                                    modifier = Modifier.testTag("trend_range_${range.label.lowercase()}"),
                                )
                            }
                        }
                    }

                    val maxVal = maxOf(
                        state.dailyFocusGoalMinutes,
                        state.dailyTrend.maxOfOrNull { it.focusMinutes } ?: 0,
                        30,
                    )
                    val barColor = MaterialTheme.colorScheme.primary
                    val goalColor = MaterialTheme.colorScheme.tertiary
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .testTag("daily_trend_chart"),
                    ) {
                        val count = state.dailyTrend.size.coerceAtLeast(1)
                        val gap = if (count > 10) 3.dp.toPx() else 10.dp.toPx()
                        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4.dp.toPx())

                        // Goal reference line
                        val goalY = size.height * (1f - (state.dailyFocusGoalMinutes.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f))
                        drawLine(
                            color = goalColor.copy(alpha = 0.55f),
                            start = Offset(0f, goalY),
                            end = Offset(size.width, goalY),
                            strokeWidth = 1.5.dp.toPx(),
                        )

                        state.dailyTrend.forEachIndexed { idx, pt ->
                            val x = idx * (barWidth + gap)
                            val frac = (pt.focusMinutes.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                            val barH = (size.height * frac).coerceAtLeast(if (pt.focusMinutes > 0) 4.dp.toPx() else 2.dp.toPx())
                            drawRoundRect(
                                color = if (pt.focusMinutes >= state.dailyFocusGoalMinutes) goalColor else if (pt.focusMinutes > 0) barColor else trackColor,
                                topLeft = Offset(x, size.height - barH),
                                size = Size(barWidth, barH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val firstLabel = state.dailyTrend.firstOrNull()?.date
                            ?.format(DateTimeFormatter.ofPattern("MMM d", Locale.US)).orEmpty()
                        val lastLabel = state.dailyTrend.lastOrNull()?.date
                            ?.format(DateTimeFormatter.ofPattern("MMM d", Locale.US)).orEmpty()
                        Text(firstLabel, style = MaterialTheme.typography.labelSmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Goal: ${state.dailyFocusGoalMinutes}m/day",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                        Text(lastLabel, style = MaterialTheme.typography.labelSmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Pomodoro Hourly Heatmap / Gantt Timeline (00:00 - 24:00)
        item(key = "hourly_heatmap_gantt") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Hourly Focus Heatmap & Today Gantt", style = MaterialTheme.typography.titleMedium)

                    val maxHourMins = (state.hourlyFocusMinutes.maxOrNull() ?: 1).coerceAtLeast(1)
                    val heatColor = MaterialTheme.colorScheme.tertiary
                    val emptyHeat = MaterialTheme.colorScheme.surfaceContainerHighest

                    // 24-hour intensity heatmap strip
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp),
                    ) {
                        val gap = 2.dp.toPx()
                        val cellW = (size.width - gap * 23) / 24f
                        state.hourlyFocusMinutes.forEachIndexed { hour, mins ->
                            val alpha = if (mins == 0) 0f else (0.25f + 0.75f * (mins.toFloat() / maxHourMins.toFloat())).coerceIn(0.25f, 1f)
                            drawRoundRect(
                                color = if (mins == 0) emptyHeat else heatColor.copy(alpha = alpha),
                                topLeft = Offset(hour * (cellW + gap), 0f),
                                size = Size(cellW, size.height),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            )
                        }
                    }

                    // Today Gantt horizontal bar across 00:00..24:00
                    Text(
                        text = "Today's Focus Timeline (${state.todayGanttBlocks.size} sessions)",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val ganttTrack = MaterialTheme.colorScheme.surfaceContainerHighest
                    val ganttFallback = MaterialTheme.colorScheme.primary
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                    ) {
                        drawRoundRect(
                            color = ganttTrack,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        )
                        state.todayGanttBlocks.forEach { block ->
                            val startX = block.startFraction.coerceIn(0f, 1f) * size.width
                            val endX = block.endFraction.coerceIn(block.startFraction, 1f) * size.width
                            val width = (endX - startX).coerceAtLeast(5.dp.toPx())
                            val c = runCatching { Color(android.graphics.Color.parseColor(block.colorHex)) }
                                .getOrElse { ganttFallback }
                            drawRoundRect(
                                color = c,
                                topLeft = Offset(startX, 2.dp.toPx()),
                                size = Size(width, size.height - 4.dp.toPx()),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { tick ->
                            Text(tick, style = MaterialTheme.typography.labelSmall.tabular(), color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }

        // Monthly Focus Goal Calendar
        item(key = "monthly_goal_calendar") {
            val month = state.currentMonth
            val firstDay = month.atDay(1)
            val leading = (firstDay.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
            val daysInMonth = month.lengthOfMonth()
            val totalCells = ((leading + daysInMonth + 6) / 7) * 7
            val metCount = state.monthlyFocusMinutesByDay.count { it.value >= state.dailyFocusGoalMinutes }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${month.format(DateTimeFormatter.ofPattern("MMMM", Locale.US))} Goal Calendar",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "$metCount days met",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(totalCells / 7) { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                repeat(7) { col ->
                                    val dayNum = row * 7 + col - leading + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val date = month.atDay(dayNum)
                                        val mins = state.monthlyFocusMinutesByDay[date] ?: 0
                                        val metGoal = mins >= state.dailyFocusGoalMinutes
                                        val hasPartial = mins > 0 && !metGoal
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = when {
                                                metGoal -> MaterialTheme.colorScheme.tertiary
                                                hasPartial -> MaterialTheme.colorScheme.tertiaryContainer
                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1.1f),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = dayNum.toString(),
                                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                                    color = when {
                                                        metGoal -> MaterialTheme.colorScheme.onTertiary
                                                        hasPartial -> MaterialTheme.colorScheme.onTertiaryContainer
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                )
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
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.tabular(),
                color = accent,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EisenhowerMatrixView(
    quadrantTasks: Map<EisenhowerQuadrant, List<TaskEntity>>,
    onToggleTask: (String) -> Unit,
    onRequestAddTask: (EisenhowerQuadrant) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "matrix_row_top") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuadrantCard(
                    quadrant = EisenhowerQuadrant.Q1_DO_FIRST,
                    tasks = quadrantTasks[EisenhowerQuadrant.Q1_DO_FIRST].orEmpty(),
                    onToggleTask = onToggleTask,
                    onAddClick = { onRequestAddTask(EisenhowerQuadrant.Q1_DO_FIRST) },
                    modifier = Modifier.weight(1f),
                )
                QuadrantCard(
                    quadrant = EisenhowerQuadrant.Q2_SCHEDULE,
                    tasks = quadrantTasks[EisenhowerQuadrant.Q2_SCHEDULE].orEmpty(),
                    onToggleTask = onToggleTask,
                    onAddClick = { onRequestAddTask(EisenhowerQuadrant.Q2_SCHEDULE) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item(key = "matrix_row_bottom") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuadrantCard(
                    quadrant = EisenhowerQuadrant.Q3_DELEGATE,
                    tasks = quadrantTasks[EisenhowerQuadrant.Q3_DELEGATE].orEmpty(),
                    onToggleTask = onToggleTask,
                    onAddClick = { onRequestAddTask(EisenhowerQuadrant.Q3_DELEGATE) },
                    modifier = Modifier.weight(1f),
                )
                QuadrantCard(
                    quadrant = EisenhowerQuadrant.Q4_ELIMINATE,
                    tasks = quadrantTasks[EisenhowerQuadrant.Q4_ELIMINATE].orEmpty(),
                    onToggleTask = onToggleTask,
                    onAddClick = { onRequestAddTask(EisenhowerQuadrant.Q4_ELIMINATE) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun QuadrantCard(
    quadrant: EisenhowerQuadrant,
    tasks: List<TaskEntity>,
    onToggleTask: (String) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = priorityAccentColor(quadrant.defaultPriority)
    val badgeBg = priorityContainerColor(quadrant.defaultPriority)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .border(1.dp, accent.copy(alpha = 0.25f), MaterialTheme.shapes.large)
            .testTag("eisenhower_quadrant_${quadrant.code.lowercase()}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = badgeBg,
                    ) {
                        Text(
                            text = quadrant.code,
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Column {
                        Text(
                            text = quadrant.title,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = quadrant.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                IconButton(
                    onClick = onAddClick,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("quadrant_add_${quadrant.code.lowercase()}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add task to ${quadrant.title}",
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (tasks.isEmpty()) {
                Text(
                    text = "No tasks in this quadrant",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    tasks.take(8).forEach { task ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IconButton(
                                onClick = { onToggleTask(task.id) },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = if (task.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.Circle,
                                    contentDescription = "Complete ${task.title}",
                                    tint = accent,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    if (tasks.size > 8) {
                        Text(
                            text = "+${tasks.size - 8} more",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddQuadrantTaskDialog(
    quadrant: EisenhowerQuadrant,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to ${quadrant.code}: ${quadrant.title}") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                placeholder = { Text("Task title...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quadrant_task_title_input"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (title.isNotBlank()) onConfirm(title) },
                modifier = Modifier.testTag("quadrant_task_confirm_button"),
            ) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
