package com.studio.cadence.ui.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.priorityAccentColor
import com.example.ui.components.priorityContainerColor
import com.example.ui.theme.CadenceMotion
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.GeofenceTrigger
import com.studio.cadence.data.local.entity.PlaceEntity
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.local.entity.TaskPriority
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskTreeCard(
    node: TaskTreeNode,
    depth: Int,
    expandedTaskIds: Set<String>,
    placesById: Map<String, PlaceEntity>,
    projectsById: Map<String, ProjectEntity>,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleComplete: (String) -> Unit,
    onToggleExpand: (String) -> Unit,
    onOpenDetail: (String) -> Unit,
    onLaunchFocus: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val task = node.item.task
    val accent = priorityAccentColor(task.priority)
    val badgeContainer = priorityContainerColor(task.priority)
    val isExpanded = task.id in expandedTaskIds
    val zoneId = remember { ZoneId.systemDefault() }

    val urgencyMarker = when (task.priority) {
        TaskPriority.HIGH -> "!!!"
        TaskPriority.MEDIUM -> "!!"
        TaskPriority.LOW -> "!"
        TaskPriority.NONE -> null
    }

    val dueDateLabel = remember(task.dueDateEpochMillis, zoneId) {
        task.dueDateEpochMillis?.let { millis ->
            Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
                .format(DateTimeFormatter.ofPattern("MMM d"))
        }
    }

    val place = task.geofencePlaceId?.let { placesById[it] }
    val project = task.projectId?.takeIf { it != ProjectEntity.INBOX_PROJECT_ID }?.let { projectsById[it] }

    var dragAccumulator by remember(task.id) { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = (depth.coerceAtMost(4) * 16).dp)
            .animateContentSize(CadenceMotion.SizeSpring),
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (task.isCompleted) {
                MaterialTheme.colorScheme.surfaceContainerLowest
            } else if (depth == 0) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            tonalElevation = if (task.isCompleted || depth > 0) 0.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable { onOpenDetail(task.id) }
                .testTag("task_card_${task.id}"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Drag-and-drop reorder handle (root tasks)
                if (depth == 0) {
                    Box(
                        modifier = Modifier
                            .size(width = 28.dp, height = 48.dp)
                            .pointerInput(task.id, canMoveUp, canMoveDown) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        dragAccumulator = 0f
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragAccumulator += dragAmount.y
                                        val thresholdPx = 56f
                                        if (dragAccumulator <= -thresholdPx && canMoveUp) {
                                            dragAccumulator = 0f
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onMoveUp()
                                        } else if (dragAccumulator >= thresholdPx && canMoveDown) {
                                            dragAccumulator = 0f
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onMoveDown()
                                        }
                                    },
                                    onDragEnd = { dragAccumulator = 0f },
                                    onDragCancel = { dragAccumulator = 0f },
                                )
                            }
                            .testTag("task_drag_handle_${task.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = "Reorder task",
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .padding(start = 6.dp, end = 4.dp)
                            .width(2.dp)
                            .height(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                }

                // Priority-tinted checkbox
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleComplete(task.id)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("task_checkbox_${task.id}"),
                ) {
                    Icon(
                        imageVector = if (task.isCompleted) {
                            Icons.Outlined.CheckCircle
                        } else {
                            Icons.Outlined.Circle
                        },
                        contentDescription = "Toggle completion",
                        tint = if (task.isCompleted) MaterialTheme.colorScheme.primary else accent,
                    )
                }

                // Center task content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        task.emoji?.takeIf { it.isNotBlank() }?.let { emoji ->
                            Text(
                                text = emoji,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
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
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (urgencyMarker != null) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = badgeContainer,
                            ) {
                                Text(
                                    text = urgencyMarker,
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }

                    // Metadata, chips, Pomodoro pips, and subtask pill
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        dueDateLabel?.let { label ->
                            MetaTextChip(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarToday,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                text = label,
                            )
                        }

                        task.dueTimeMinutes?.let { mins ->
                            MetaTextChip(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                text = String.format(Locale.US, "%02d:%02d", mins / 60, mins % 60),
                            )
                        }

                        if (!task.recurrenceRule.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = "Recurring task",
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                        }

                        project?.let { proj ->
                            Text(
                                text = "${proj.emoji?.let { "$it " } ?: ""}#${proj.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        node.item.tags.take(3).forEach { tag ->
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = "@${tag.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        place?.let { loc ->
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Place,
                                        contentDescription = null,
                                        modifier = Modifier.size(11.dp),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    val triggerText = when (task.geofenceTrigger) {
                                        GeofenceTrigger.ARRIVE -> "Arrive"
                                        GeofenceTrigger.DEPART -> "Depart"
                                        GeofenceTrigger.NONE -> ""
                                    }
                                    Text(
                                        text = if (triggerText.isNotEmpty()) "${loc.name} · $triggerText" else loc.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }

                        if (task.estimatedPomodoros > 0) {
                            PomodoroPips(
                                completed = task.completedPomodoros,
                                estimated = task.estimatedPomodoros,
                            )
                        }

                        if (node.totalDescendants > 0) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleExpand(task.id)
                                    }
                                    .testTag("subtask_pill_${task.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isExpanded) {
                                            Icons.Rounded.ExpandLess
                                        } else {
                                            Icons.Rounded.ExpandMore
                                        },
                                        contentDescription = "Toggle subtasks",
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "${node.completedDescendants}/${node.totalDescendants} subtasks",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Trailing Play button launching Focus timer directly for this task
                if (!task.isCompleted) {
                    FilledTonalIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLaunchFocus(task)
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        ),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("task_focus_play_${task.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Start Focus session for ${task.title}",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Recursive nested subtasks tree
        AnimatedVisibility(visible = isExpanded && node.children.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                node.children.forEach { childNode ->
                    TaskTreeCard(
                        node = childNode,
                        depth = depth + 1,
                        expandedTaskIds = expandedTaskIds,
                        placesById = placesById,
                        projectsById = projectsById,
                        canMoveUp = false,
                        canMoveDown = false,
                        onMoveUp = {},
                        onMoveDown = {},
                        onToggleComplete = onToggleComplete,
                        onToggleExpand = onToggleExpand,
                        onOpenDetail = onOpenDetail,
                        onLaunchFocus = onLaunchFocus,
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaTextChip(
    icon: @Composable () -> Unit,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        icon()
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun PomodoroPips(
    completed: Int,
    estimated: Int,
    modifier: Modifier = Modifier,
) {
    val totalToDraw = maxOf(completed, estimated).coerceIn(1, 8)
    val filledColor = MaterialTheme.colorScheme.tertiary
    val outlineColor = MaterialTheme.colorScheme.outline

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        for (i in 0 until totalToDraw) {
            val isFilled = i < completed
            Canvas(modifier = Modifier.size(7.dp)) {
                val radius = size.minDimension / 2f
                if (isFilled) {
                    drawCircle(color = filledColor, radius = radius)
                } else {
                    drawCircle(
                        color = outlineColor,
                        radius = radius - 0.75.dp.toPx(),
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                }
            }
        }
        if (estimated > 8) {
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = "$completed/$estimated",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
