package com.studio.cadence.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewKanban
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.ui.components.priorityAccentColor
import com.studio.cadence.data.local.entity.PlaceEntity
import com.studio.cadence.data.local.entity.ProjectViewMode
import com.studio.cadence.data.local.entity.TagEntity
import com.studio.cadence.data.local.entity.TaskGroupOption
import com.studio.cadence.data.local.entity.TaskPriority
import com.studio.cadence.data.local.entity.TaskSortOption

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DisplayFilterSheet(
    config: TasksDisplayConfig,
    allTags: List<TagEntity>,
    allPlaces: List<PlaceEntity>,
    onDismiss: () -> Unit,
    onApply: (
        layout: ProjectViewMode,
        group: TaskGroupOption,
        sort: TaskSortOption,
        showDone: Boolean,
        tagId: String?,
        placeId: String?,
        priority: TaskPriority?,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current

    var layoutMode by remember(config) { mutableStateOf(config.layoutMode) }
    var groupBy by remember(config) { mutableStateOf(config.groupBy) }
    var sortBy by remember(config) { mutableStateOf(config.sortBy) }
    var showCompleted by remember(config) { mutableStateOf(config.showCompleted) }
    var filterTagId by remember(config) { mutableStateOf(config.filterTagId) }
    var filterPlaceId by remember(config) { mutableStateOf(config.filterPlaceId) }
    var filterPriority by remember(config) { mutableStateOf(config.filterPriority) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Display & Filters",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Layout Switcher: List vs Board
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Layout",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val layoutOptions = listOf(
                    ProjectViewMode.LIST to ("List" to Icons.Rounded.ViewAgenda),
                    ProjectViewMode.BOARD to ("Board" to Icons.Rounded.ViewKanban),
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    layoutOptions.forEachIndexed { index, (mode, labelAndIcon) ->
                        SegmentedButton(
                            selected = layoutMode == mode,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                layoutMode = mode
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, layoutOptions.size),
                            icon = {
                                Icon(
                                    imageVector = labelAndIcon.second,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            modifier = Modifier.testTag("display_layout_${mode.name.lowercase()}"),
                        ) {
                            Text(labelAndIcon.first)
                        }
                    }
                }
            }

            // Group By
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Group by",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        TaskGroupOption.SECTION,
                        TaskGroupOption.PRIORITY,
                        TaskGroupOption.DATE,
                        TaskGroupOption.TAG,
                        TaskGroupOption.PLACE,
                        TaskGroupOption.NONE,
                    ).forEach { option ->
                        FilterChip(
                            selected = groupBy == option,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                groupBy = option
                            },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("group_by_${option.name.lowercase()}"),
                        )
                    }
                }
            }

            // Sort By
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Sort by",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        TaskSortOption.MANUAL,
                        TaskSortOption.DUE_DATE,
                        TaskSortOption.PRIORITY,
                        TaskSortOption.ESTIMATED_POMODOROS,
                    ).forEach { option ->
                        FilterChip(
                            selected = sortBy == option,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                sortBy = option
                            },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("sort_by_${option.name.lowercase()}"),
                        )
                    }
                }
            }

            // Completed visibility
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Show completed tasks",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Keep finished items visible in this view",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = showCompleted,
                    onCheckedChange = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showCompleted = it
                    },
                    modifier = Modifier.testTag("display_show_completed_switch"),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Filter by Priority
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Filter by priority",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TaskPriority.entries.forEach { priority ->
                        val accent = priorityAccentColor(priority)
                        FilterChip(
                            selected = filterPriority == priority,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                filterPriority = if (filterPriority == priority) null else priority
                            },
                            label = {
                                Text(
                                    text = "${priority.flagCode} ${priority.label}",
                                    color = if (filterPriority == priority) accent else MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            modifier = Modifier.testTag("filter_priority_${priority.flagCode.lowercase()}"),
                        )
                    }
                }
            }

            // Filter by Tag
            if (allTags.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Filter by tag",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        allTags.forEach { tag ->
                            FilterChip(
                                selected = filterTagId == tag.id,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    filterTagId = if (filterTagId == tag.id) null else tag.id
                                },
                                label = { Text("@${tag.name}") },
                                modifier = Modifier.testTag("filter_tag_${tag.name}"),
                            )
                        }
                    }
                }
            }

            // Filter by Place
            if (allPlaces.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Filter by place",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        allPlaces.forEach { place ->
                            FilterChip(
                                selected = filterPlaceId == place.id,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    filterPlaceId = if (filterPlaceId == place.id) null else place.id
                                },
                                label = { Text(place.name) },
                                modifier = Modifier.testTag("filter_place_${place.id}"),
                            )
                        }
                    }
                }
            }

            // Actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        layoutMode = ProjectViewMode.LIST
                        groupBy = TaskGroupOption.SECTION
                        sortBy = TaskSortOption.MANUAL
                        showCompleted = true
                        filterTagId = null
                        filterPlaceId = null
                        filterPriority = null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("display_reset_button"),
                ) {
                    Text("Reset")
                }

                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onApply(
                            layoutMode,
                            groupBy,
                            sortBy,
                            showCompleted,
                            filterTagId,
                            filterPlaceId,
                            filterPriority,
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("display_apply_button"),
                ) {
                    Text("Apply")
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
