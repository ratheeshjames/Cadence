package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.priorityAccentColor
import com.example.ui.components.priorityContainerColor
import com.example.ui.theme.CadenceMotion
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.TaskBucket
import com.studio.cadence.data.local.entity.TaskPriority
import com.studio.cadence.data.local.entity.TaskWithTags
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    tasksWithTags: List<TaskWithTags>,
    projects: List<ProjectEntity>,
    selectedBucket: TaskBucket,
    selectedProjectId: String?,
    dynamicColorEnabled: Boolean,
    onSelectBucket: (TaskBucket) -> Unit,
    onSelectProject: (String?) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onCreateProject: (String) -> Unit,
    onToggleDynamicColor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val zoneId = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now() }
    val todayEndMillis = remember(today, zoneId) {
        today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
    }
    val dateHeader = remember(today) { today.format(DateTimeFormatter.ofPattern("EEE, MMM d")) }

    val projectById = remember(projects) { projects.associateBy { it.id } }
    val customProjects = remember(projects) {
        projects.filter { it.id != ProjectEntity.INBOX_PROJECT_ID }
    }

    var showNewProjectDialog by remember { mutableStateOf(false) }
    var expandedTaskId by remember { mutableStateOf<String?>(null) }

    val filteredTasks by remember(tasksWithTags, selectedBucket, selectedProjectId, todayEndMillis) {
        derivedStateOf {
            tasksWithTags
                .filter { it.task.parentTaskId == null }
                .filter { item ->
                    val task = item.task
                    if (selectedProjectId != null) {
                        task.projectId == selectedProjectId
                    } else {
                        when (selectedBucket) {
                            TaskBucket.TODAY -> {
                                val due = task.dueDateEpochMillis
                                due != null && due <= todayEndMillis && !task.isDateIndependent
                            }
                            TaskBucket.INBOX -> {
                                (task.projectId == null || task.projectId == ProjectEntity.INBOX_PROJECT_ID) &&
                                    task.dueDateEpochMillis == null &&
                                    !task.isDateIndependent
                            }
                            TaskBucket.UPCOMING -> {
                                val due = task.dueDateEpochMillis
                                due != null && due > todayEndMillis && !task.isDateIndependent
                            }
                            TaskBucket.BACKLOG -> task.isDateIndependent
                        }
                    }
                }
        }
    }

    val openCount = remember(filteredTasks) { filteredTasks.count { !it.task.isCompleted } }
    val activeTitle = selectedProjectId?.let { projectById[it]?.name }
        ?: stringResource(R.string.nav_tasks)

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = activeTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$dateHeader  •  $openCount open",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleDynamicColor()
                    },
                    modifier = Modifier.testTag("toggle_dynamic_color_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ColorLens,
                        contentDescription = stringResource(R.string.settings_toggle_theme_cd),
                        tint = if (dynamicColorEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(
                    onClick = { showNewProjectDialog = true },
                    modifier = Modifier.testTag("add_project_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.tasks_add_project),
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(TaskBucket.entries) { bucket ->
                val labelRes = when (bucket) {
                    TaskBucket.TODAY -> R.string.tasks_filter_today
                    TaskBucket.INBOX -> R.string.tasks_filter_inbox
                    TaskBucket.UPCOMING -> R.string.tasks_filter_upcoming
                    TaskBucket.BACKLOG -> R.string.tasks_filter_backlog
                }
                val selected = selectedProjectId == null && selectedBucket == bucket
                FilterChip(
                    selected = selected,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectBucket(bucket)
                    },
                    label = { Text(stringResource(labelRes)) },
                    modifier = Modifier.testTag("tasks_bucket_${bucket.name.lowercase()}"),
                )
            }

            items(customProjects, key = { it.id }) { project ->
                val selected = selectedProjectId == project.id
                FilterChip(
                    selected = selected,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectProject(if (selected) null else project.id)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(project.name) },
                    modifier = Modifier.testTag("project_chip_${project.id}"),
                )
            }
        }

        if (filteredTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 360.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Inbox,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.tasks_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.tasks_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredTasks, key = { it.task.id }) { item ->
                    val projectName = item.task.projectId
                        ?.takeIf { it != ProjectEntity.INBOX_PROJECT_ID }
                        ?.let { projectById[it]?.name }

                    TaskRowCard(
                        item = item,
                        projectName = projectName,
                        zoneId = zoneId,
                        isExpanded = expandedTaskId == item.task.id,
                        onExpandToggle = {
                            expandedTaskId = if (expandedTaskId == item.task.id) null else item.task.id
                        },
                        onToggleComplete = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleTask(item.task.id)
                        },
                        onDelete = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDeleteTask(item.task.id)
                        },
                    )
                }
            }
        }
    }

    if (showNewProjectDialog) {
        var projectName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewProjectDialog = false },
            title = { Text(stringResource(R.string.tasks_add_project)) },
            text = {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.tasks_project_name_hint)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_project_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (projectName.isNotBlank()) {
                            onCreateProject(projectName)
                            showNewProjectDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_project_button"),
                ) {
                    Text(stringResource(R.string.tasks_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewProjectDialog = false }) {
                    Text(stringResource(R.string.tasks_cancel))
                }
            },
        )
    }
}

@Composable
private fun TaskRowCard(
    item: TaskWithTags,
    projectName: String?,
    zoneId: ZoneId,
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit,
) {
    val task = item.task
    val accent = priorityAccentColor(task.priority)
    val badgeBg = priorityContainerColor(task.priority)
    val dueDateLabel = remember(task.dueDateEpochMillis, zoneId) {
        task.dueDateEpochMillis?.let { millis ->
            Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
                .format(DateTimeFormatter.ofPattern("MMM d"))
        }
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (task.isCompleted) {
            MaterialTheme.colorScheme.surfaceContainerLowest
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        tonalElevation = if (task.isCompleted) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(CadenceMotion.SizeSpring)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onExpandToggle)
            .testTag("task_card_${task.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(accent),
                )

                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("task_check_${task.id}"),
                ) {
                    Icon(
                        imageVector = if (task.isCompleted) {
                            Icons.Outlined.CheckCircle
                        } else {
                            Icons.Outlined.Circle
                        },
                        contentDescription = stringResource(R.string.tasks_complete_cd),
                        tint = if (task.isCompleted) MaterialTheme.colorScheme.primary else accent,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (task.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (task.priority != TaskPriority.NONE) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = badgeBg,
                            ) {
                                Text(
                                    text = task.priority.flagCode,
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        dueDateLabel?.let { date ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = date,
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        task.dueTimeMinutes?.let { mins ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = String.format(Locale.US, "%02d:%02d", mins / 60, mins % 60),
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (!task.recurrenceRule.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                        }

                        projectName?.let { proj ->
                            Text(
                                text = "#$proj",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        item.tags.take(2).forEach { tag ->
                            Text(
                                text = "@${tag.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (isExpanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = task.description.ifBlank {
                            "${task.durationMinutes}m  •  ${task.completedPomodoros}/${task.estimatedPomodoros} pomodoros"
                        },
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("task_delete_${task.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.tasks_delete_cd),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}
