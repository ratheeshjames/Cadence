package com.studio.cadence.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.rounded.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.priorityAccentColor
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.GeofenceTrigger
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.TaskCommentEventType
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.local.entity.TaskPriority
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class DateTarget {
    NONE,
    START,
    DUE,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskDetailSheet(
    state: TaskDetailState,
    onDismiss: () -> Unit,
    onUpdateTask: (TaskEntity) -> Unit,
    onSetTags: (List<String>) -> Unit,
    onAddSubtask: (parentId: String, title: String) -> Unit,
    onToggleTaskComplete: (String) -> Unit,
    onIndentSubtask: (taskId: String, newParentId: String?) -> Unit,
    onAddComment: (String) -> Unit,
    onSavePlace: (name: String, lat: Double, lng: Double, radius: Float) -> Unit,
    onDeleteTask: () -> Unit,
    onLaunchFocus: () -> Unit,
) {
    val task = state.item.task
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    val zoneId = remember { ZoneId.systemDefault() }

    var titleText by remember(task.id, task.title) { mutableStateOf(task.title) }
    var descriptionText by remember(task.id, task.description) { mutableStateOf(task.description) }
    var subtaskDraft by remember(task.id) { mutableStateOf("") }
    var commentDraft by remember(task.id) { mutableStateOf("") }
    var customTagDraft by remember(task.id) { mutableStateOf("") }
    var activeDateTarget by remember { mutableStateOf(DateTarget.NONE) }
    var showAddPlaceDialog by remember { mutableStateOf(false) }

    val emojiPresets = remember { listOf("🎯", "⚡", "📝", "📞", "💻", "📦", "🏃", "🌿") }

    fun commitUpdate(transform: (TaskEntity) -> TaskEntity) {
        onUpdateTask(transform(task.copy(title = titleText.trim().ifEmpty { task.title }, description = descriptionText)))
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (titleText.trim() != task.title || descriptionText != task.description) {
                commitUpdate { it }
            }
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Action Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleTaskComplete(task.id)
                        },
                        modifier = Modifier.testTag("detail_complete_toggle"),
                    ) {
                        Icon(
                            imageVector = if (task.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.Circle,
                            contentDescription = "Toggle completion",
                            tint = priorityAccentColor(task.priority),
                        )
                    }
                    Text(
                        text = if (task.isCompleted) "Completed" else "Task Inspector",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (titleText.trim() != task.title || descriptionText != task.description) {
                                commitUpdate { it }
                            }
                            onLaunchFocus()
                        },
                        modifier = Modifier.testTag("detail_focus_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Focus")
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDeleteTask()
                        },
                        modifier = Modifier.testTag("detail_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete task",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // Emoji Picker Row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(emojiPresets) { emoji ->
                    FilterChip(
                        selected = task.emoji == emoji,
                        onClick = {
                            val next = if (task.emoji == emoji) null else emoji
                            commitUpdate { it.copy(emoji = next) }
                        },
                        label = { Text(emoji) },
                    )
                }
            }

            // Editable Title & Rich Description
            OutlinedTextField(
                value = titleText,
                onValueChange = {
                    titleText = it
                    if (it.isNotBlank()) {
                        onUpdateTask(task.copy(title = it.trim(), description = descriptionText))
                    }
                },
                label = { Text("Title") },
                singleLine = false,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_title_input"),
            )

            OutlinedTextField(
                value = descriptionText,
                onValueChange = {
                    descriptionText = it
                    onUpdateTask(task.copy(title = titleText.trim().ifEmpty { task.title }, description = it))
                },
                label = { Text("Description & Notes") },
                placeholder = { Text("Add context, acceptance criteria, or links...") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detail_description_input"),
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Schedule: Start Date, Due Date, Due Time, Duration, Evergreen Toggle
            SectionHeader("Schedule & Duration")

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AssistChip(
                    onClick = { activeDateTarget = DateTarget.START },
                    leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            text = task.startDateEpochMillis?.let { "Start: ${formatEpochDate(it, zoneId)}" } ?: "Set Start Date",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                        )
                    },
                    modifier = Modifier.testTag("detail_start_date_chip"),
                )
                AssistChip(
                    onClick = { activeDateTarget = DateTarget.DUE },
                    leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            text = task.dueDateEpochMillis?.let { "Due: ${formatEpochDate(it, zoneId)}" } ?: "Set Due Date",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                        )
                    },
                    modifier = Modifier.testTag("detail_due_date_chip"),
                )
                if (task.dueDateEpochMillis != null || task.startDateEpochMillis != null) {
                    TextButton(
                        onClick = {
                            commitUpdate {
                                it.copy(
                                    startDateEpochMillis = null,
                                    dueDateEpochMillis = null,
                                    dueTimeMinutes = null,
                                    isDateIndependent = true,
                                )
                            }
                        },
                    ) {
                        Text("Clear Dates")
                    }
                }
            }

            // Due Time Quick Slots
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(9 * 60 to "09:00", 12 * 60 to "12:00", 15 * 60 to "15:00", 18 * 60 to "18:00").forEach { (mins, label) ->
                    FilterChip(
                        selected = task.dueTimeMinutes == mins,
                        onClick = {
                            val next = if (task.dueTimeMinutes == mins) null else mins
                            commitUpdate { it.copy(dueTimeMinutes = next) }
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium.tabular()) },
                    )
                }
            }

            // Duration Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Duration", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 30, 45, 60, 90).forEach { mins ->
                        FilterChip(
                            selected = task.durationMinutes == mins,
                            onClick = { commitUpdate { it.copy(durationMinutes = mins) } },
                            label = { Text("${mins}m", style = MaterialTheme.typography.labelSmall.tabular()) },
                        )
                    }
                }
            }

            // Custom Recurrence Editor
            SectionHeader("Recurrence")
            val recurrencePresets = listOf(
                null to "None",
                "FREQ=DAILY;INTERVAL=1" to "Daily",
                "FREQ=WEEKLY;INTERVAL=1;BYDAY=MO,TU,WE,TH,FR" to "Weekdays",
                "FREQ=WEEKLY;INTERVAL=1" to "Weekly",
                "FREQ=WEEKLY;INTERVAL=2" to "Every 2 Weeks",
                "FREQ=MONTHLY;INTERVAL=1" to "Monthly",
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                recurrencePresets.forEach { (rule, label) ->
                    FilterChip(
                        selected = task.recurrenceRule == rule,
                        onClick = {
                            commitUpdate {
                                it.copy(
                                    recurrenceRule = rule,
                                    dueDateEpochMillis = it.dueDateEpochMillis
                                        ?: if (rule != null) {
                                            LocalDate.now().atStartOfDay(zoneId).toInstant().toEpochMilli()
                                        } else {
                                            null
                                        },
                                )
                            }
                        },
                        leadingIcon = if (rule != null && task.recurrenceRule == rule) {
                            { Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(15.dp)) }
                        } else {
                            null
                        },
                        label = { Text(label) },
                    )
                }
            }

            if (task.recurrenceRule != null) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !task.repeatFromCompletion,
                        onClick = { commitUpdate { it.copy(repeatFromCompletion = false) } },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("recurrence_from_due_button"),
                    ) {
                        Text("From due date", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = task.repeatFromCompletion,
                        onClick = { commitUpdate { it.copy(repeatFromCompletion = true) } },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("recurrence_from_completion_button"),
                    ) {
                        Text("From completion", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Priority & Eisenhower Quadrant Toggles
            SectionHeader("Priority & Eisenhower Matrix")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TaskPriority.entries.forEach { prio ->
                    val accent = priorityAccentColor(prio)
                    FilterChip(
                        selected = task.priority == prio,
                        onClick = {
                            commitUpdate {
                                it.copy(
                                    priority = prio,
                                    isUrgent = prio.defaultUrgent(),
                                    isImportant = prio.defaultImportant(),
                                )
                            }
                        },
                        label = {
                            Text(
                                text = "${prio.flagCode} ${prio.label}",
                                color = if (task.priority == prio) accent else MaterialTheme.colorScheme.onSurface,
                            )
                        },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Urgent", style = MaterialTheme.typography.labelLarge)
                        Switch(
                            checked = task.isUrgent,
                            onCheckedChange = { urgent -> commitUpdate { it.copy(isUrgent = urgent) } },
                            modifier = Modifier.testTag("detail_urgent_switch"),
                        )
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Important", style = MaterialTheme.typography.labelLarge)
                        Switch(
                            checked = task.isImportant,
                            onCheckedChange = { imp -> commitUpdate { it.copy(isImportant = imp) } },
                            modifier = Modifier.testTag("detail_important_switch"),
                        )
                    }
                }
            }

            // Project & Tags
            SectionHeader("Project & Tags")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.projects.forEach { proj ->
                    val selected = (task.projectId ?: ProjectEntity.INBOX_PROJECT_ID) == proj.id
                    FilterChip(
                        selected = selected,
                        onClick = { commitUpdate { it.copy(projectId = proj.id, sectionId = null) } },
                        label = { Text("${proj.emoji?.let { "$it " } ?: ""}${proj.name}") },
                    )
                }
            }

            val currentTagNames = state.item.tags.map { it.name }.toSet()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.tags.forEach { tag ->
                    val selected = tag.name in currentTagNames
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) currentTagNames - tag.name else currentTagNames + tag.name
                            onSetTags(next.toList())
                        },
                        label = { Text("@${tag.name}") },
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = customTagDraft,
                    onValueChange = { customTagDraft = it },
                    singleLine = true,
                    placeholder = { Text("Add new @tag") },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = {
                        val clean = customTagDraft.trim().removePrefix("@")
                        if (clean.isNotEmpty()) {
                            onSetTags((currentTagNames + clean).toList())
                            customTagDraft = ""
                        }
                    },
                ) {
                    Text("Attach")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Geofence Place Trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionHeader("Geofence Place Trigger")
                TextButton(
                    onClick = { showAddPlaceDialog = true },
                    modifier = Modifier.testTag("detail_add_place_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Place")
                }
            }

            if (state.places.isEmpty()) {
                Text(
                    text = "No saved places yet. Add a place (e.g. Home, Studio, Grocery) to attach Arrive/Depart triggers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.places.forEach { place ->
                        FilterChip(
                            selected = task.geofencePlaceId == place.id,
                            onClick = {
                                if (task.geofencePlaceId == place.id) {
                                    commitUpdate { it.copy(geofencePlaceId = null, geofenceTrigger = GeofenceTrigger.NONE) }
                                } else {
                                    val trigger = if (task.geofenceTrigger == GeofenceTrigger.NONE) GeofenceTrigger.ARRIVE else task.geofenceTrigger
                                    commitUpdate { it.copy(geofencePlaceId = place.id, geofenceTrigger = trigger) }
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.Place, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(place.name) },
                        )
                    }
                }
            }

            if (task.geofencePlaceId != null) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val triggers = listOf(GeofenceTrigger.ARRIVE to "Arrive", GeofenceTrigger.DEPART to "Depart", GeofenceTrigger.NONE to "Off")
                    triggers.forEachIndexed { idx, (trigger, label) ->
                        SegmentedButton(
                            selected = task.geofenceTrigger == trigger,
                            onClick = { commitUpdate { it.copy(geofenceTrigger = trigger) } },
                            shape = SegmentedButtonDefaults.itemShape(idx, triggers.size),
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Pomodoro Target Adjuster
            SectionHeader("Pomodoro Target")
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${task.completedPomodoros} / ${task.estimatedPomodoros} sessions completed",
                            style = MaterialTheme.typography.titleSmall.tabular(),
                        )
                        PomodoroPips(
                            completed = task.completedPomodoros,
                            estimated = task.estimatedPomodoros,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                commitUpdate { it.copy(estimatedPomodoros = (it.estimatedPomodoros - 1).coerceAtLeast(1)) }
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("detail_pomodoro_minus"),
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease Pomodoro target")
                        }
                        Text(
                            text = task.estimatedPomodoros.toString(),
                            style = MaterialTheme.typography.titleMedium.tabular(),
                        )
                        FilledTonalIconButton(
                            onClick = {
                                commitUpdate { it.copy(estimatedPomodoros = (it.estimatedPomodoros + 1).coerceAtMost(24)) }
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("detail_pomodoro_plus"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase Pomodoro target")
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Interactive Subtask Tree
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionHeader("Subtasks")
                if (state.totalSubtasks > 0) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "${state.completedSubtasks}/${state.totalSubtasks} completed",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            state.subtasks.forEach { row ->
                val sub = row.task
                val indentDp = (row.depth.coerceAtMost(5) * 18).dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = indentDp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleTaskComplete(sub.id)
                        },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = if (sub.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.Circle,
                            contentDescription = "Toggle subtask ${sub.title}",
                            tint = if (sub.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Text(
                        text = sub.title,
                        style = MaterialTheme.typography.bodyMedium,
                        textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (sub.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    if (row.depth > 0) {
                        IconButton(
                            onClick = {
                                val grandParentId = state.subtasks
                                    .firstOrNull { it.task.id == sub.parentTaskId }
                                    ?.task
                                    ?.parentTaskId ?: task.id
                                onIndentSubtask(sub.id, grandParentId)
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.FormatIndentDecrease,
                                contentDescription = "Outdent subtask",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    if (row.previousSiblingId != null) {
                        IconButton(
                            onClick = { onIndentSubtask(sub.id, row.previousSiblingId) },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.FormatIndentIncrease,
                                contentDescription = "Indent subtask",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = subtaskDraft,
                    onValueChange = { subtaskDraft = it },
                    singleLine = true,
                    placeholder = { Text("Add subtask...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_add_subtask_input"),
                )
                FilledTonalIconButton(
                    onClick = {
                        if (subtaskDraft.isNotBlank()) {
                            onAddSubtask(task.id, subtaskDraft.trim())
                            subtaskDraft = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("detail_add_subtask_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add subtask")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Chronological Notes & Activity Log
            SectionHeader("Notes & Activity Log")
            if (state.comments.isEmpty()) {
                Text(
                    text = "No notes or activity logged yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.comments.forEach { entry ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = when (entry.eventType) {
                                        TaskCommentEventType.COMMENT -> Icons.Rounded.ChatBubbleOutline
                                        TaskCommentEventType.STATUS_CHANGE -> Icons.Rounded.Update
                                        TaskCommentEventType.RESCHEDULED -> Icons.Rounded.History
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = entry.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = formatTimestamp(entry.createdAt, zoneId),
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.outline,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = { commentDraft = it },
                    singleLine = true,
                    placeholder = { Text("Add activity note...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_add_comment_input"),
                )
                FilledTonalIconButton(
                    onClick = {
                        if (commentDraft.isNotBlank()) {
                            onAddComment(commentDraft.trim())
                            commentDraft = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("detail_add_comment_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Post note")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (activeDateTarget != DateTarget.NONE) {
        val currentMillis = when (activeDateTarget) {
            DateTarget.START -> task.startDateEpochMillis
            DateTarget.DUE -> task.dueDateEpochMillis
            DateTarget.NONE -> null
        } ?: LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val pickerState = rememberDatePickerState(initialSelectedDateMillis = currentMillis)
        DatePickerDialog(
            onDismissRequest = { activeDateTarget = DateTarget.NONE },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            val pickedLocalDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
                            val localStartMillis = pickedLocalDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
                            when (activeDateTarget) {
                                DateTarget.START -> commitUpdate { it.copy(startDateEpochMillis = localStartMillis) }
                                DateTarget.DUE -> commitUpdate {
                                    it.copy(dueDateEpochMillis = localStartMillis, isDateIndependent = false)
                                }
                                DateTarget.NONE -> Unit
                            }
                        }
                        activeDateTarget = DateTarget.NONE
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { activeDateTarget = DateTarget.NONE }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showAddPlaceDialog) {
        AddPlaceDialog(
            onDismiss = { showAddPlaceDialog = false },
            onSave = { name, lat, lng, radius ->
                onSavePlace(name, lat, lng, radius)
                showAddPlaceDialog = false
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun AddPlaceDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, lat: Double, lng: Double, radius: Float) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var radiusText by remember { mutableStateOf("150") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Place") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text("Place name (e.g. Home, Studio, Market)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = radiusText,
                    onValueChange = { radiusText = it.filter { c -> c.isDigit() } },
                    singleLine = true,
                    label = { Text("Geofence radius (meters)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        val radius = radiusText.toFloatOrNull()?.coerceIn(50f, 5000f) ?: 150f
                        onSave(name.trim(), 0.0, 0.0, radius)
                    }
                },
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun formatEpochDate(epochMillis: Long, zoneId: ZoneId): String {
    val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
    return date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
}

private fun formatTimestamp(epochMillis: Long, zoneId: ZoneId): String {
    val dt = Instant.ofEpochMilli(epochMillis).atZone(zoneId)
    return dt.format(DateTimeFormatter.ofPattern("MMM d • HH:mm", Locale.US))
}
