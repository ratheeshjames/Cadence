package com.studio.cadence.ui.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.CadenceMotion
import com.example.ui.theme.tabular
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.ProjectViewMode
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.local.entity.TaskSmartFilter
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
    onOpenQuickCapture: () -> Unit,
    onLaunchFocusForTask: (TaskEntity) -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val detailState by viewModel.taskDetailState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var showViewSwitcher by remember { mutableStateOf(false) }
    var showDisplaySheet by remember { mutableStateOf(false) }
    var showNewTabDialog by remember { mutableStateOf(false) }

    val header = when (val s = uiState) {
        is TasksUiState.Loading -> s.header
        is TasksUiState.Empty -> s.header
        is TasksUiState.Content -> s.header
        is TasksUiState.Error -> s.header
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        // Collapsing LargeTopAppBar with View Switcher
        LargeTopAppBar(
            title = {
                Box {
                    Row(
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable { showViewSwitcher = true }
                            .padding(end = 6.dp)
                            .testTag("tasks_view_switcher"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        header.activeEmoji?.let { emoji ->
                            Text(text = "$emoji ", style = MaterialTheme.typography.headlineMedium)
                        }
                        Text(
                            text = header.activeTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = "Switch task view",
                        )
                    }

                    DropdownMenu(
                        expanded = showViewSwitcher,
                        onDismissRequest = { showViewSwitcher = false },
                    ) {
                        listOf(
                            TaskSmartFilter.TODAY,
                            TaskSmartFilter.UPCOMING,
                            TaskSmartFilter.INBOX,
                            TaskSmartFilter.UNDATED,
                            TaskSmartFilter.ALL,
                        ).forEach { filter ->
                            DropdownMenuItem(
                                text = { Text(filter.label) },
                                onClick = {
                                    showViewSwitcher = false
                                    viewModel.selectSmartFilter(filter)
                                },
                            )
                        }
                        val customProjects = header.projects.filter { it.id != ProjectEntity.INBOX_PROJECT_ID }
                        if (customProjects.isNotEmpty()) {
                            HorizontalDivider()
                            customProjects.forEach { proj ->
                                DropdownMenuItem(
                                    text = { Text("${proj.emoji?.let { "$it " } ?: ""}${proj.name}") },
                                    onClick = {
                                        showViewSwitcher = false
                                        viewModel.selectProject(proj.id)
                                    },
                                )
                            }
                        }
                    }
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.toggleDynamicColor()
                    },
                    modifier = Modifier.testTag("toggle_dynamic_color_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ColorLens,
                        contentDescription = "Toggle dynamic color",
                        tint = if (header.dynamicColorEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                IconButton(
                    onClick = { showDisplaySheet = true },
                    modifier = Modifier.testTag("tasks_display_options_button"),
                ) {
                    BadgedBox(
                        badge = {
                            if (header.displayConfig.activeFilterCount > 0) {
                                Badge {
                                    Text(header.displayConfig.activeFilterCount.toString())
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Display and filter options",
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("tasks_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                    )
                }
            },
            scrollBehavior = scrollBehavior,
            colors = TopAppBarDefaults.largeTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        )

        // Compact 4-Metric Tabular Telemetry Strip
        TelemetryStrip(
            telemetry = header.telemetry,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        // Horizontal Scrollable Category Tab Row (emoji-tagged Projects/Tabs + '+')
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item(key = "tab_today") {
                FilterChip(
                    selected = header.smartFilter == TaskSmartFilter.TODAY,
                    onClick = { viewModel.selectSmartFilter(TaskSmartFilter.TODAY) },
                    label = { Text("Today") },
                    modifier = Modifier.testTag("tab_today"),
                )
            }
            item(key = "tab_upcoming") {
                FilterChip(
                    selected = header.smartFilter == TaskSmartFilter.UPCOMING,
                    onClick = { viewModel.selectSmartFilter(TaskSmartFilter.UPCOMING) },
                    label = { Text("Upcoming") },
                    modifier = Modifier.testTag("tab_upcoming"),
                )
            }
            item(key = "tab_undated") {
                FilterChip(
                    selected = header.smartFilter == TaskSmartFilter.UNDATED,
                    onClick = { viewModel.selectSmartFilter(TaskSmartFilter.UNDATED) },
                    label = { Text("Undated") },
                    modifier = Modifier.testTag("tab_undated"),
                )
            }
            items(header.projects, key = { it.id }) { project ->
                val selected = (header.smartFilter == TaskSmartFilter.PROJECT && header.activeProject?.id == project.id) ||
                    (header.smartFilter == TaskSmartFilter.INBOX && project.id == ProjectEntity.INBOX_PROJECT_ID)
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.selectProject(project.id) },
                    label = {
                        Text(
                            text = "${project.emoji?.let { "$it " } ?: ""}${project.name}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.testTag("tab_project_${project.id}"),
                )
            }
            item(key = "tab_add_project") {
                FilterChip(
                    selected = false,
                    onClick = { showNewTabDialog = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Create new tab",
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("Tab") },
                    modifier = Modifier.testTag("tab_create_project_button"),
                )
            }
        }

        // Expandable Tab Scratchpad Card (when viewing a Project/Inbox tab)
        header.activeProject?.let { activeProj ->
            ProjectScratchpadCard(
                project = activeProj,
                isExpanded = header.isScratchpadExpanded,
                onToggleExpand = viewModel::toggleScratchpad,
                onNoteChanged = { note -> viewModel.updateScratchpadNote(activeProj.id, note) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        // Swipeable Day-Pager & Overdue Rollover CTA in Today / Upcoming mode
        val showDayPager = header.smartFilter == TaskSmartFilter.TODAY ||
            header.smartFilter == TaskSmartFilter.UPCOMING

        if (showDayPager) {
            DayPagerHeader(
                selectedDayOffset = header.selectedDayOffset,
                overdueCount = header.overdueCount,
                onSelectDayOffset = viewModel::selectDayOffset,
                onRollOverToday = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.rollOverUnfinishedToToday()
                },
            )
        }

        // Main Body: All 4 UI States (Loading, Empty, Content, Error)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when (val state = uiState) {
                is TasksUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                is TasksUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            FilledTonalButton(onClick = viewModel::retry) {
                                Text("Retry")
                            }
                        }
                    }
                }

                is TasksUiState.Empty -> {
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
                                text = if (header.displayConfig.activeFilterCount > 0) {
                                    "No matching tasks"
                                } else {
                                    "Clear runway for ${header.activeTitle}"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Capture a task with natural dates, #projects, @tags, or voice dictation.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (header.displayConfig.activeFilterCount > 0) {
                                    OutlinedButton(onClick = viewModel::clearActiveFilters) {
                                        Text("Clear Filters")
                                    }
                                }
                                Button(
                                    onClick = onOpenQuickCapture,
                                    modifier = Modifier.testTag("tasks_empty_quick_add_cta"),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Quick Add Task")
                                }
                            }
                        }
                    }
                }

                is TasksUiState.Content -> {
                    if (header.displayConfig.layoutMode == ProjectViewMode.BOARD) {
                        TaskBoardView(
                            columns = state.boardColumns,
                            canAddSection = header.activeProject != null,
                            onAddSection = { name ->
                                header.activeProject?.let { viewModel.createSection(it.id, name) }
                            },
                            onQuickAddInColumn = viewModel::quickAddInColumn,
                            onToggleComplete = viewModel::toggleTaskCompleted,
                            onOpenDetail = viewModel::openTaskDetail,
                            onLaunchFocus = onLaunchFocusForTask,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                                .align(Alignment.TopCenter),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.groups.forEach { group ->
                                item(key = "header_${group.id}") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp, bottom = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = group.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = group.nodes.size.toString(),
                                            style = MaterialTheme.typography.labelMedium.tabular(),
                                            color = MaterialTheme.colorScheme.outline,
                                        )
                                    }
                                }

                                itemsIndexed(
                                    items = group.nodes,
                                    key = { _, n -> n.item.task.id },
                                ) { index, node ->
                                    TaskTreeCard(
                                        node = node,
                                        depth = 0,
                                        expandedTaskIds = header.expandedTaskIds,
                                        placesById = state.placesById,
                                        projectsById = state.projectsById,
                                        canMoveUp = index > 0,
                                        canMoveDown = index < group.nodes.lastIndex,
                                        onMoveUp = {
                                            if (index > 0) {
                                                val ids = group.nodes.map { it.item.task.id }.toMutableList()
                                                val moved = ids.removeAt(index)
                                                ids.add(index - 1, moved)
                                                viewModel.reorderTasks(ids)
                                            }
                                        },
                                        onMoveDown = {
                                            if (index < group.nodes.lastIndex) {
                                                val ids = group.nodes.map { it.item.task.id }.toMutableList()
                                                val moved = ids.removeAt(index)
                                                ids.add(index + 1, moved)
                                                viewModel.reorderTasks(ids)
                                            }
                                        },
                                        onToggleComplete = viewModel::toggleTaskCompleted,
                                        onToggleExpand = viewModel::toggleSubtaskExpansion,
                                        onOpenDetail = viewModel::openTaskDetail,
                                        onLaunchFocus = onLaunchFocusForTask,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDisplaySheet) {
        DisplayFilterSheet(
            config = header.displayConfig,
            allTags = header.allTags,
            allPlaces = header.allPlaces,
            onDismiss = { showDisplaySheet = false },
            onApply = { layout, group, sort, showDone, tagId, placeId, priority ->
                viewModel.updateDisplayConfig(
                    layoutMode = layout,
                    groupBy = group,
                    sortBy = sort,
                    showCompleted = showDone,
                    filterTagId = tagId,
                    filterPlaceId = placeId,
                    filterPriority = priority,
                )
            },
        )
    }

    detailState?.let { detail ->
        TaskDetailSheet(
            state = detail,
            onDismiss = viewModel::closeTaskDetail,
            onUpdateTask = viewModel::updateTask,
            onSetTags = { tags -> viewModel.setTaskTags(detail.item.task.id, tags) },
            onAddSubtask = { parentId, title ->
                viewModel.addSubtask(parentId, title, detail.item.task.projectId)
            },
            onToggleTaskComplete = viewModel::toggleTaskCompleted,
            onIndentSubtask = viewModel::indentSubtask,
            onAddComment = { body -> viewModel.addTaskComment(detail.item.task.id, body) },
            onSavePlace = viewModel::savePlace,
            onDeleteTask = {
                viewModel.deleteTask(detail.item.task.id)
            },
            onLaunchFocus = {
                viewModel.closeTaskDetail()
                onLaunchFocusForTask(detail.item.task)
            },
        )
    }

    if (showNewTabDialog) {
        CreateProjectTabDialog(
            onDismiss = { showNewTabDialog = false },
            onCreate = { name, emoji ->
                viewModel.createProject(name, emoji)
                showNewTabDialog = false
            },
        )
    }
}

@Composable
private fun TelemetryStrip(
    telemetry: TasksTelemetry,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TelemetryCell(
                value = formatHoursMinutes(telemetry.estimatedMinutes),
                label = "Estimated",
                modifier = Modifier.weight(1f),
            )
            TelemetryCell(
                value = telemetry.remainingCount.toString(),
                label = "Remaining",
                modifier = Modifier.weight(1f),
            )
            TelemetryCell(
                value = formatHoursMinutes(telemetry.elapsedFocusSeconds / 60),
                label = "Focused",
                modifier = Modifier.weight(1f),
            )
            TelemetryCell(
                value = telemetry.completedCount.toString(),
                label = "Done",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TelemetryCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ProjectScratchpadCard(
    project: ProjectEntity,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onNoteChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draftNote by remember(project.id, project.scratchpadNote) {
        mutableStateOf(project.scratchpadNote)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(CadenceMotion.SizeSpring),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${project.name} Scratchpad",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle scratchpad",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                OutlinedTextField(
                    value = draftNote,
                    onValueChange = {
                        draftNote = it
                        onNoteChanged(it)
                    },
                    placeholder = { Text("Persistent notes for ${project.name}...") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                        .testTag("project_scratchpad_input"),
                )
            }
        }
    }
}

@Composable
private fun DayPagerHeader(
    selectedDayOffset: Int,
    overdueCount: Int,
    onSelectDayOffset: (Int) -> Unit,
    onRollOverToday: () -> Unit,
) {
    val offsets = remember { (-1..13).toList() }
    val today = remember { LocalDate.now() }
    val targetPage = (selectedDayOffset + 1).coerceIn(0, offsets.lastIndex)
    val pagerState = rememberPagerState(initialPage = targetPage, pageCount = { offsets.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(targetPage) {
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val offset = offsets[pagerState.currentPage]
        if (offset != selectedDayOffset) {
            onSelectDayOffset(offset)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val offset = offsets[page]
            val date = today.plusDays(offset.toLong())
            val relative = when (offset) {
                -1 -> "Yesterday"
                0 -> "Today"
                1 -> "Tomorrow"
                else -> date.format(DateTimeFormatter.ofPattern("EEEE"))
            }
            val formatted = date.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (offset == 0) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = relative,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (offset == 0) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Text(
                            text = formatted,
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = if (offset == 0) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(-1 to "Yest", 0 to "Today", 1 to "Tmr").forEach { (jumpOffset, label) ->
                            TextButton(
                                onClick = {
                                    scope.launch { pagerState.animateScrollToPage(jumpOffset + 1) }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = overdueCount > 0) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "$overdueCount unfinished overdue",
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                    TextButton(
                        onClick = onRollOverToday,
                        modifier = Modifier.testTag("rollover_unfinished_button"),
                    ) {
                        Text(
                            text = "Roll Over to Today",
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateProjectTabDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, emoji: String?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf<String?>("📁") }
    val presets = listOf("📁", "⚡", "🎯", "🧠", "🌿", "🏠", "📚", "🎨")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Project Tab") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { emoji ->
                        FilterChip(
                            selected = selectedEmoji == emoji,
                            onClick = { selectedEmoji = if (selectedEmoji == emoji) null else emoji },
                            label = { Text(emoji) },
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text("Tab name (e.g. Q4 Launch)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_project_input"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onCreate(name, selectedEmoji) },
                modifier = Modifier.testTag("confirm_project_button"),
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun formatHoursMinutes(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}
