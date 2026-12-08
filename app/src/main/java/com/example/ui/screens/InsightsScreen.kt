package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.priorityAccentColor
import com.example.ui.components.priorityContainerColor
import com.example.ui.theme.CadenceNumericTextStyles
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.FocusSessionEntity
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.local.entity.TaskPriority
import com.studio.cadence.data.repository.HabitStreakSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    tasks: List<TaskEntity>,
    projects: List<ProjectEntity>,
    habitStreaks: Map<String, HabitStreakSummary>,
    focusSessions: List<FocusSessionEntity>,
    modifier: Modifier = Modifier,
) {
    val projectNamesById = remember(projects) { projects.associate { it.id to it.name } }
    val totalFocusMinutes = remember(focusSessions) {
        focusSessions.sumOf { it.durationSeconds } / 60
    }
    val completedTasksCount = remember(tasks) { tasks.count { it.isCompleted } }
    val topStreak = remember(habitStreaks) {
        habitStreaks.values.maxOfOrNull { it.bestStreak } ?: 0
    }

    val projectMinutes = remember(focusSessions, tasks, projectNamesById) {
        val map = linkedMapOf<String, Int>()
        focusSessions.forEach { session ->
            val key = session.projectId?.let { projectNamesById[it] } ?: ProjectEntity.INBOX_PROJECT_NAME
            map[key] = (map[key] ?: 0) + (session.durationSeconds / 60).coerceAtLeast(1)
        }
        if (map.isEmpty()) {
            tasks.filter { it.isCompleted }.forEach { task ->
                val key = task.projectId?.let { projectNamesById[it] } ?: ProjectEntity.INBOX_PROJECT_NAME
                map[key] = (map[key] ?: 0) + task.durationMinutes
            }
        }
        map.entries.sortedByDescending { it.value }
    }
    val totalDistributionMinutes = remember(projectMinutes) {
        projectMinutes.sumOf { it.value }.coerceAtLeast(1)
    }

    // Eisenhower Priority Matrix driven directly by isUrgent & isImportant booleans
    val openTasks = remember(tasks) { tasks.filter { !it.isCompleted && it.parentTaskId == null } }
    val q1Tasks = remember(openTasks) { openTasks.filter { it.isUrgent && it.isImportant } }
    val q2Tasks = remember(openTasks) { openTasks.filter { !it.isUrgent && it.isImportant } }
    val q3Tasks = remember(openTasks) { openTasks.filter { it.isUrgent && !it.isImportant } }
    val q4Tasks = remember(openTasks) { openTasks.filter { !it.isUrgent && !it.isImportant } }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.nav_insights),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "kpi_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricSummaryCard(
                        label = stringResource(R.string.insights_focus_minutes),
                        value = "${totalFocusMinutes}m",
                        modifier = Modifier.weight(1f),
                    )
                    MetricSummaryCard(
                        label = stringResource(R.string.insights_tasks_completed),
                        value = completedTasksCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    MetricSummaryCard(
                        label = stringResource(R.string.insights_active_streaks),
                        value = "${topStreak}d",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item(key = "project_distribution") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.insights_project_distribution),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (projectMinutes.isEmpty()) {
                            Text(
                                text = stringResource(R.string.insights_project_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            projectMinutes.forEach { (project, mins) ->
                                val ratio = mins.toFloat() / totalDistributionMinutes.toFloat()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = project,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${mins}m",
                                            style = MaterialTheme.typography.labelLarge.tabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "eisenhower_matrix") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 24.dp),
                ) {
                    Text(
                        text = stringResource(R.string.insights_matrix_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        EisenhowerQuadrantCard(
                            title = stringResource(R.string.insights_q1),
                            subtitle = stringResource(R.string.insights_q1_sub),
                            priority = TaskPriority.HIGH,
                            tasks = q1Tasks,
                            modifier = Modifier.weight(1f),
                        )
                        EisenhowerQuadrantCard(
                            title = stringResource(R.string.insights_q2),
                            subtitle = stringResource(R.string.insights_q2_sub),
                            priority = TaskPriority.MEDIUM,
                            tasks = q2Tasks,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        EisenhowerQuadrantCard(
                            title = stringResource(R.string.insights_q3),
                            subtitle = stringResource(R.string.insights_q3_sub),
                            priority = TaskPriority.LOW,
                            tasks = q3Tasks,
                            modifier = Modifier.weight(1f),
                        )
                        EisenhowerQuadrantCard(
                            title = stringResource(R.string.insights_q4),
                            subtitle = stringResource(R.string.insights_q4_sub),
                            priority = TaskPriority.NONE,
                            tasks = q4Tasks,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricSummaryCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = CadenceNumericTextStyles.MetricValue,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EisenhowerQuadrantCard(
    title: String,
    subtitle: String,
    priority: TaskPriority,
    tasks: List<TaskEntity>,
    modifier: Modifier = Modifier,
) {
    val accent = priorityAccentColor(priority)
    val badgeContainer = priorityContainerColor(priority)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = badgeContainer,
                ) {
                    Text(
                        text = tasks.size.toString(),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (tasks.isEmpty()) {
                Text(
                    text = "—",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            } else {
                tasks.take(3).forEach { task ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .widthIn(min = 6.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
