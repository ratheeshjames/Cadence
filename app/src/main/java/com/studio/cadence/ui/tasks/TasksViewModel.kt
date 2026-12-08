package com.studio.cadence.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.cadence.data.local.entity.FocusSessionEntity
import com.studio.cadence.data.local.entity.GeofenceTrigger
import com.studio.cadence.data.local.entity.PlaceEntity
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.ProjectSectionEntity
import com.studio.cadence.data.local.entity.ProjectViewMode
import com.studio.cadence.data.local.entity.TagEntity
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.local.entity.TaskGroupOption
import com.studio.cadence.data.local.entity.TaskPriority
import com.studio.cadence.data.local.entity.TaskSmartFilter
import com.studio.cadence.data.local.entity.TaskSortOption
import com.studio.cadence.data.local.entity.TaskWithTags
import com.studio.cadence.data.preferences.UserPreferences
import com.studio.cadence.data.preferences.UserPreferencesRepository
import com.studio.cadence.data.repository.FocusRepository
import com.studio.cadence.data.repository.PlaceRepository
import com.studio.cadence.data.repository.ProjectRepository
import com.studio.cadence.data.repository.TaskRepository
import com.studio.cadence.domain.parser.ParsedTaskDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

private data class TasksFilterControls(
    val smartFilter: TaskSmartFilter = TaskSmartFilter.TODAY,
    val selectedProjectId: String? = null,
    val selectedDayOffset: Int = 0,
    val filterTagId: String? = null,
    val filterPlaceId: String? = null,
    val filterPriority: TaskPriority? = null,
    val expandedTaskIds: Set<String> = emptySet(),
    val isScratchpadExpanded: Boolean = false,
)

private data class TasksDataSnapshot(
    val tasksWithTags: List<TaskWithTags>,
    val projects: List<ProjectEntity>,
    val sections: List<ProjectSectionEntity>,
    val tags: List<TagEntity>,
    val places: List<PlaceEntity>,
    val focusSessions: List<FocusSessionEntity>,
    val preferences: UserPreferences,
)

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val focusRepository: FocusRepository,
    private val placeRepository: PlaceRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val zoneId: ZoneId = ZoneId.systemDefault()
    private val controls = MutableStateFlow(TasksFilterControls())
    private val inspectedTaskId = MutableStateFlow<String?>(null)
    private val retryTrigger = MutableStateFlow(0)

    private val dataSnapshotFlow: Flow<TasksDataSnapshot> = combine(
        taskRepository.observeAllTasksWithTags(),
        projectRepository.observeAllProjects(),
        projectRepository.observeAllSections(),
        taskRepository.observeAllTags(),
        placeRepository.observeAllPlaces(),
    ) { tasks, projects, sections, tags, places ->
        Quintet(tasks, projects, sections, tags, places)
    }.combine(
        combine(
            focusRepository.observeAllSessions(),
            preferencesRepository.preferencesFlow,
        ) { sessions, prefs -> sessions to prefs },
    ) { base, (sessions, prefs) ->
        TasksDataSnapshot(
            tasksWithTags = base.first,
            projects = base.second,
            sections = base.third,
            tags = base.fourth,
            places = base.fifth,
            focusSessions = sessions,
            preferences = prefs,
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<TasksUiState> = retryTrigger
        .flatMapLatest {
            combine(dataSnapshotFlow, controls) { snapshot, ctrl ->
                buildUiState(snapshot, ctrl)
            }.catch { throwable ->
                emit(
                    TasksUiState.Error(
                        header = TasksScreenHeaderState(),
                        message = throwable.localizedMessage ?: "Unable to load local tasks.",
                    ),
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = TasksUiState.Loading(TasksScreenHeaderState()),
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val taskDetailState: StateFlow<TaskDetailState?> = inspectedTaskId
        .flatMapLatest { taskId ->
            if (taskId == null) {
                flowOf(null)
            } else {
                combine(
                    dataSnapshotFlow,
                    taskRepository.observeCommentsForTask(taskId),
                ) { snapshot, comments ->
                    val target = snapshot.tasksWithTags.firstOrNull { it.task.id == taskId }
                        ?: return@combine null
                    val childrenMap = snapshot.tasksWithTags.map { it.task }.groupBy { it.parentTaskId }
                    val flattened = mutableListOf<FlattenedSubtaskRow>()
                    collectFlattenedSubtasks(
                        parentId = taskId,
                        depth = 0,
                        childrenMap = childrenMap,
                        visited = mutableSetOf(taskId),
                        out = flattened,
                    )
                    TaskDetailState(
                        item = target,
                        subtasks = flattened,
                        totalSubtasks = flattened.size,
                        completedSubtasks = flattened.count { it.task.isCompleted },
                        comments = comments,
                        projects = snapshot.projects,
                        tags = snapshot.tags,
                        places = snapshot.places,
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null,
        )

    fun retry() {
        retryTrigger.update { it + 1 }
    }

    fun selectSmartFilter(filter: TaskSmartFilter) {
        controls.update {
            it.copy(
                smartFilter = filter,
                selectedProjectId = if (filter == TaskSmartFilter.PROJECT) it.selectedProjectId else null,
                selectedDayOffset = if (filter == TaskSmartFilter.TODAY) 0 else it.selectedDayOffset,
            )
        }
    }

    fun selectProject(projectId: String) {
        controls.update {
            if (projectId == ProjectEntity.INBOX_PROJECT_ID) {
                it.copy(smartFilter = TaskSmartFilter.INBOX, selectedProjectId = ProjectEntity.INBOX_PROJECT_ID)
            } else {
                it.copy(smartFilter = TaskSmartFilter.PROJECT, selectedProjectId = projectId)
            }
        }
    }

    fun selectDayOffset(offset: Int) {
        controls.update { it.copy(selectedDayOffset = offset.coerceIn(-1, 13)) }
    }

    fun toggleScratchpad() {
        controls.update { it.copy(isScratchpadExpanded = !it.isScratchpadExpanded) }
    }

    fun toggleSubtaskExpansion(taskId: String) {
        controls.update { current ->
            val next = if (taskId in current.expandedTaskIds) {
                current.expandedTaskIds - taskId
            } else {
                current.expandedTaskIds + taskId
            }
            current.copy(expandedTaskIds = next)
        }
    }

    fun updateDisplayConfig(
        layoutMode: ProjectViewMode,
        groupBy: TaskGroupOption,
        sortBy: TaskSortOption,
        showCompleted: Boolean,
        filterTagId: String?,
        filterPlaceId: String?,
        filterPriority: TaskPriority?,
    ) {
        controls.update {
            it.copy(
                filterTagId = filterTagId,
                filterPlaceId = filterPlaceId,
                filterPriority = filterPriority,
            )
        }
        viewModelScope.launch {
            preferencesRepository.setTaskDisplaySettings(
                layoutMode = layoutMode,
                groupOption = groupBy,
                sortOption = sortBy,
                showCompleted = showCompleted,
            )
            controls.value.selectedProjectId?.let { projId ->
                projectRepository.updateViewMode(projId, layoutMode)
            }
        }
    }

    fun clearActiveFilters() {
        controls.update {
            it.copy(
                filterTagId = null,
                filterPlaceId = null,
                filterPriority = null,
            )
        }
    }

    fun toggleDynamicColor() {
        val state = uiState.value
        val current = when (state) {
            is TasksUiState.Loading -> state.header.dynamicColorEnabled
            is TasksUiState.Empty -> state.header.dynamicColorEnabled
            is TasksUiState.Content -> state.header.dynamicColorEnabled
            is TasksUiState.Error -> state.header.dynamicColorEnabled
        }
        viewModelScope.launch {
            preferencesRepository.setDynamicColorEnabled(!current)
        }
    }

    fun rollOverUnfinishedToToday() {
        val todayStart = LocalDate.now().atStartOfDay(zoneId).toInstant().toEpochMilli()
        viewModelScope.launch {
            taskRepository.rollOverOverdueToToday(todayStart)
        }
    }

    fun toggleTaskCompleted(taskId: String) {
        viewModelScope.launch {
            taskRepository.toggleTaskCompletion(taskId)
        }
    }

    fun deleteTask(taskId: String) {
        if (inspectedTaskId.value == taskId) {
            inspectedTaskId.value = null
        }
        viewModelScope.launch {
            taskRepository.deleteTask(taskId)
        }
    }

    fun reorderTasks(orderedTaskIds: List<String>) {
        viewModelScope.launch {
            taskRepository.reorderTasks(orderedTaskIds)
        }
    }

    fun createProject(name: String, emoji: String?) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val created = projectRepository.createProject(
                name = clean,
                emoji = emoji?.trim()?.takeIf { it.isNotEmpty() },
            )
            selectProject(created.id)
        }
    }

    fun updateScratchpadNote(projectId: String, note: String) {
        viewModelScope.launch {
            projectRepository.updateScratchpadNote(projectId, note)
        }
    }

    fun createSection(projectId: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            projectRepository.createSection(projectId = projectId, name = clean)
        }
    }

    fun quickAddInColumn(
        title: String,
        sectionId: String?,
        priorityHint: TaskPriority?,
        dueDateHintMillis: Long?,
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val ctrl = controls.value
        val activeDateMillis = when (ctrl.smartFilter) {
            TaskSmartFilter.TODAY, TaskSmartFilter.UPCOMING ->
                LocalDate.now().plusDays(ctrl.selectedDayOffset.toLong())
                    .atStartOfDay(zoneId).toInstant().toEpochMilli()
            else -> null
        }
        val priority = priorityHint ?: TaskPriority.NONE
        val draft = ParsedTaskDraft(
            title = clean,
            priority = priority,
            isUrgent = priority.defaultUrgent(),
            isImportant = priority.defaultImportant(),
            dueDateEpochMillis = dueDateHintMillis ?: activeDateMillis,
            isDateIndependent = ctrl.smartFilter == TaskSmartFilter.UNDATED,
        )
        viewModelScope.launch {
            taskRepository.createTasksFromDrafts(
                drafts = listOf(draft),
                defaultProjectId = ctrl.selectedProjectId,
                defaultDueDateEpochMillis = dueDateHintMillis ?: activeDateMillis,
                defaultSectionId = sectionId,
            )
        }
    }

    fun submitQuickCaptureDrafts(drafts: List<ParsedTaskDraft>) {
        if (drafts.isEmpty()) return
        val ctrl = controls.value
        val defaultDueMillis = when (ctrl.smartFilter) {
            TaskSmartFilter.TODAY, TaskSmartFilter.UPCOMING ->
                LocalDate.now().plusDays(ctrl.selectedDayOffset.toLong())
                    .atStartOfDay(zoneId).toInstant().toEpochMilli()
            else -> null
        }
        viewModelScope.launch {
            taskRepository.createTasksFromDrafts(
                drafts = drafts,
                defaultProjectId = ctrl.selectedProjectId,
                defaultDueDateEpochMillis = defaultDueMillis,
            )
        }
    }

    // Task Detail Inspector Actions
    fun openTaskDetail(taskId: String) {
        inspectedTaskId.value = taskId
    }

    fun closeTaskDetail() {
        inspectedTaskId.value = null
    }

    fun updateTask(updated: TaskEntity) {
        viewModelScope.launch {
            taskRepository.upsertTask(updated)
        }
    }

    fun setTaskTags(taskId: String, tagNames: List<String>) {
        viewModelScope.launch {
            taskRepository.setTagsForTask(taskId, tagNames)
        }
    }

    fun addSubtask(parentTaskId: String, title: String, projectId: String?) {
        if (title.isBlank()) return
        viewModelScope.launch {
            taskRepository.createSubtask(
                parentTaskId = parentTaskId,
                title = title,
                projectId = projectId,
            )
        }
    }

    fun indentSubtask(taskId: String, newParentTaskId: String?) {
        viewModelScope.launch {
            taskRepository.updateParentTask(taskId, newParentTaskId)
        }
    }

    fun addTaskComment(taskId: String, body: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            taskRepository.addComment(taskId, body)
        }
    }

    fun savePlace(name: String, latitude: Double, longitude: Double, radiusMeters: Float = 150f) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            placeRepository.upsertPlace(
                PlaceEntity(
                    name = clean,
                    latitude = latitude,
                    longitude = longitude,
                    radiusMeters = radiusMeters,
                ),
            )
        }
    }

    private fun buildUiState(
        snapshot: TasksDataSnapshot,
        ctrl: TasksFilterControls,
    ): TasksUiState {
        val today = LocalDate.now()
        val todayStartMillis = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val activeDate = today.plusDays(ctrl.selectedDayOffset.toLong())
        val activeDateStart = activeDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val activeDateEnd = activeDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val projectsById = snapshot.projects.associateBy { it.id }
        val placesById = snapshot.places.associateBy { it.id }

        val activeProject = when (ctrl.smartFilter) {
            TaskSmartFilter.PROJECT -> ctrl.selectedProjectId?.let { projectsById[it] }
            TaskSmartFilter.INBOX -> projectsById[ProjectEntity.INBOX_PROJECT_ID]
            else -> null
        }

        val activeTitle = when (ctrl.smartFilter) {
            TaskSmartFilter.PROJECT -> activeProject?.name ?: "Project"
            else -> ctrl.smartFilter.label
        }

        val displayConfig = TasksDisplayConfig(
            layoutMode = snapshot.preferences.taskLayoutMode,
            groupBy = snapshot.preferences.taskGroupOption,
            sortBy = snapshot.preferences.taskSortOption,
            showCompleted = snapshot.preferences.showCompletedTasks,
            filterTagId = ctrl.filterTagId,
            filterPlaceId = ctrl.filterPlaceId,
            filterPriority = ctrl.filterPriority,
        )

        val allItems = snapshot.tasksWithTags
        val childrenByParent = allItems.groupBy { it.task.parentTaskId }
        val rootItems = allItems.filter { it.task.parentTaskId == null }

        // Count overdue tasks across workspace for Roll Over CTA
        val overdueCount = rootItems.count { item ->
            val t = item.task
            !t.isCompleted && !t.isDateIndependent && t.dueDateEpochMillis != null && t.dueDateEpochMillis < todayStartMillis
        }

        // Filter root tasks by smart view / day pager
        val viewScopedRoots = rootItems.filter { item ->
            val t = item.task
            when (ctrl.smartFilter) {
                TaskSmartFilter.TODAY -> {
                    val due = t.dueDateEpochMillis
                    if (ctrl.selectedDayOffset == 0) {
                        due != null && !t.isDateIndependent && due <= activeDateEnd
                    } else {
                        due != null && !t.isDateIndependent && due in activeDateStart..activeDateEnd
                    }
                }
                TaskSmartFilter.UPCOMING -> {
                    val due = t.dueDateEpochMillis
                    due != null && !t.isDateIndependent && due in activeDateStart..activeDateEnd
                }
                TaskSmartFilter.INBOX -> {
                    (t.projectId == null || t.projectId == ProjectEntity.INBOX_PROJECT_ID) && !t.isDateIndependent
                }
                TaskSmartFilter.UNDATED -> {
                    t.isDateIndependent || t.dueDateEpochMillis == null
                }
                TaskSmartFilter.ALL -> true
                TaskSmartFilter.PROJECT -> t.projectId == ctrl.selectedProjectId
            }
        }

        // Compute 4-metric telemetry strip before hiding completed items
        val remaining = viewScopedRoots.filter { !it.task.isCompleted }
        val completed = viewScopedRoots.filter { it.task.isCompleted }
        val scopedTaskIds = viewScopedRoots.map { it.task.id }.toSet()
        val elapsedFocusSeconds = snapshot.focusSessions
            .filter { session ->
                when {
                    ctrl.smartFilter == TaskSmartFilter.PROJECT && ctrl.selectedProjectId != null ->
                        session.projectId == ctrl.selectedProjectId || session.taskId in scopedTaskIds
                    ctrl.smartFilter == TaskSmartFilter.TODAY || ctrl.smartFilter == TaskSmartFilter.UPCOMING ->
                        session.startEpochMillis in activeDateStart..activeDateEnd
                    else -> true
                }
            }
            .sumOf { it.durationSeconds }

        val telemetry = TasksTelemetry(
            estimatedMinutes = remaining.sumOf { it.task.durationMinutes },
            remainingCount = remaining.size,
            elapsedFocusSeconds = elapsedFocusSeconds,
            completedCount = completed.size,
        )

        // Apply secondary filters (completed visibility, tag, place, priority)
        val filteredRoots = viewScopedRoots.filter { item ->
            val t = item.task
            val matchesCompleted = displayConfig.showCompleted || !t.isCompleted
            val matchesTag = displayConfig.filterTagId == null || item.tags.any { it.id == displayConfig.filterTagId }
            val matchesPlace = displayConfig.filterPlaceId == null || t.geofencePlaceId == displayConfig.filterPlaceId
            val matchesPriority = displayConfig.filterPriority == null || t.priority == displayConfig.filterPriority
            matchesCompleted && matchesTag && matchesPlace && matchesPriority
        }

        val sortedRoots = sortTasks(filteredRoots, displayConfig.sortBy)
        val rootNodes = sortedRoots.map { root ->
            buildTreeNode(root, childrenByParent, mutableSetOf(root.task.id), displayConfig.sortBy)
        }

        val header = TasksScreenHeaderState(
            activeTitle = activeTitle,
            activeEmoji = activeProject?.emoji,
            smartFilter = ctrl.smartFilter,
            activeProject = activeProject,
            projects = snapshot.projects,
            allSections = snapshot.sections,
            allTags = snapshot.tags,
            allPlaces = snapshot.places,
            displayConfig = displayConfig,
            telemetry = telemetry,
            selectedDayOffset = ctrl.selectedDayOffset,
            activeDate = activeDate,
            overdueCount = overdueCount,
            expandedTaskIds = ctrl.expandedTaskIds,
            isScratchpadExpanded = ctrl.isScratchpadExpanded,
            dynamicColorEnabled = snapshot.preferences.dynamicColorEnabled,
        )

        val projectSections = if (activeProject != null) {
            snapshot.sections.filter { it.projectId == activeProject.id }
        } else {
            emptyList()
        }

        if (rootNodes.isEmpty() && projectSections.isEmpty()) {
            return TasksUiState.Empty(header)
        }

        val groups = groupNodes(
            nodes = rootNodes,
            groupBy = displayConfig.groupBy,
            projectSections = projectSections,
            projectsById = projectsById,
            placesById = placesById,
            today = today,
        )

        val boardColumns = buildBoardColumns(
            nodes = rootNodes,
            groupBy = displayConfig.groupBy,
            projectSections = projectSections,
            today = today,
        )

        return TasksUiState.Content(
            header = header,
            groups = groups,
            boardColumns = boardColumns,
            placesById = placesById,
            projectsById = projectsById,
        )
    }

    private fun buildTreeNode(
        current: TaskWithTags,
        childrenByParent: Map<String?, List<TaskWithTags>>,
        visited: MutableSet<String>,
        sortBy: TaskSortOption,
    ): TaskTreeNode {
        val rawChildren = childrenByParent[current.task.id].orEmpty()
            .filter { it.task.id !in visited }
        val sortedChildren = sortTasks(rawChildren, sortBy)
        val childNodes = sortedChildren.map { child ->
            visited.add(child.task.id)
            buildTreeNode(child, childrenByParent, visited, sortBy)
        }
        val directCount = childNodes.size
        val directCompleted = childNodes.count { it.item.task.isCompleted }
        val nestedTotal = childNodes.sumOf { it.totalDescendants }
        val nestedCompleted = childNodes.sumOf { it.completedDescendants }

        return TaskTreeNode(
            item = current,
            children = childNodes,
            totalDescendants = directCount + nestedTotal,
            completedDescendants = directCompleted + nestedCompleted,
        )
    }

    private fun sortTasks(
        items: List<TaskWithTags>,
        sortBy: TaskSortOption,
    ): List<TaskWithTags> = when (sortBy) {
        TaskSortOption.MANUAL -> items.sortedWith(
            compareBy<TaskWithTags> { it.task.isCompleted }
                .thenBy { it.task.sortOrder }
                .thenByDescending { it.task.createdAt },
        )
        TaskSortOption.DUE_DATE -> items.sortedWith(
            compareBy<TaskWithTags> { it.task.isCompleted }
                .thenBy { it.task.dueDateEpochMillis ?: Long.MAX_VALUE }
                .thenBy { it.task.dueTimeMinutes ?: Int.MAX_VALUE },
        )
        TaskSortOption.PRIORITY -> items.sortedWith(
            compareBy<TaskWithTags> { it.task.isCompleted }
                .thenBy { it.task.priority.sortRank }
                .thenBy { it.task.sortOrder },
        )
        TaskSortOption.ESTIMATED_POMODOROS -> items.sortedWith(
            compareBy<TaskWithTags> { it.task.isCompleted }
                .thenByDescending { it.task.estimatedPomodoros }
                .thenBy { it.task.sortOrder },
        )
        TaskSortOption.CREATED_AT -> items.sortedWith(
            compareBy<TaskWithTags> { it.task.isCompleted }
                .thenByDescending { it.task.createdAt },
        )
        TaskSortOption.TITLE -> items.sortedWith(
            compareBy<TaskWithTags> { it.task.isCompleted }
                .thenBy { it.task.title.lowercase() },
        )
    }

    private fun groupNodes(
        nodes: List<TaskTreeNode>,
        groupBy: TaskGroupOption,
        projectSections: List<ProjectSectionEntity>,
        projectsById: Map<String, ProjectEntity>,
        placesById: Map<String, PlaceEntity>,
        today: LocalDate,
    ): List<TaskGroupSection> {
        return when (groupBy) {
            TaskGroupOption.NONE -> listOf(
                TaskGroupSection(id = "all", title = "Tasks", nodes = nodes),
            )
            TaskGroupOption.SECTION -> {
                if (projectSections.isNotEmpty()) {
                    val result = mutableListOf<TaskGroupSection>()
                    val unsectioned = nodes.filter { it.item.task.sectionId == null }
                    if (unsectioned.isNotEmpty()) {
                        result.add(TaskGroupSection(id = "unsectioned", title = "General", nodes = unsectioned))
                    }
                    projectSections.forEach { sec ->
                        result.add(
                            TaskGroupSection(
                                id = sec.id,
                                title = sec.name,
                                sectionId = sec.id,
                                nodes = nodes.filter { it.item.task.sectionId == sec.id },
                            ),
                        )
                    }
                    result
                } else {
                    val active = nodes.filter { !it.item.task.isCompleted }
                    val done = nodes.filter { it.item.task.isCompleted }
                    buildList {
                        if (active.isNotEmpty()) add(TaskGroupSection(id = "active", title = "Active", nodes = active))
                        if (done.isNotEmpty()) add(TaskGroupSection(id = "completed", title = "Completed", nodes = done))
                    }
                }
            }
            TaskGroupOption.PRIORITY -> TaskPriority.entries.mapNotNull { priority ->
                val list = nodes.filter { it.item.task.priority == priority }
                if (list.isEmpty()) null
                else TaskGroupSection(
                    id = "priority_${priority.name}",
                    title = "${priority.flagCode} • ${priority.label}",
                    priorityHint = priority,
                    nodes = list,
                )
            }
            TaskGroupOption.DATE -> {
                val buckets = linkedMapOf<String, MutableList<TaskTreeNode>>()
                nodes.forEach { node ->
                    val label = dateBucketLabel(node.item.task, today)
                    buckets.getOrPut(label) { mutableListOf() }.add(node)
                }
                buckets.entries.map { (label, list) ->
                    TaskGroupSection(id = "date_$label", title = label, nodes = list)
                }
            }
            TaskGroupOption.TAG -> {
                val buckets = linkedMapOf<String, MutableList<TaskTreeNode>>()
                nodes.forEach { node ->
                    val tag = node.item.tags.firstOrNull()?.name ?: "Untagged"
                    buckets.getOrPut(tag) { mutableListOf() }.add(node)
                }
                buckets.entries.map { (label, list) ->
                    TaskGroupSection(
                        id = "tag_$label",
                        title = if (label == "Untagged") label else "@$label",
                        nodes = list,
                    )
                }
            }
            TaskGroupOption.PLACE -> {
                val buckets = linkedMapOf<String, MutableList<TaskTreeNode>>()
                nodes.forEach { node ->
                    val placeName = node.item.task.geofencePlaceId?.let { placesById[it]?.name } ?: "Anywhere"
                    buckets.getOrPut(placeName) { mutableListOf() }.add(node)
                }
                buckets.entries.map { (label, list) ->
                    TaskGroupSection(id = "place_$label", title = label, nodes = list)
                }
            }
            TaskGroupOption.PROJECT -> {
                val buckets = linkedMapOf<String, MutableList<TaskTreeNode>>()
                nodes.forEach { node ->
                    val projName = node.item.task.projectId?.let { projectsById[it]?.name }
                        ?: ProjectEntity.INBOX_PROJECT_NAME
                    buckets.getOrPut(projName) { mutableListOf() }.add(node)
                }
                buckets.entries.map { (label, list) ->
                    TaskGroupSection(id = "proj_$label", title = label, nodes = list)
                }
            }
        }
    }

    private fun buildBoardColumns(
        nodes: List<TaskTreeNode>,
        groupBy: TaskGroupOption,
        projectSections: List<ProjectSectionEntity>,
        today: LocalDate,
    ): List<TaskGroupSection> {
        if (projectSections.isNotEmpty()) {
            val cols = mutableListOf<TaskGroupSection>()
            val unsectioned = nodes.filter { it.item.task.sectionId == null }
            cols.add(TaskGroupSection(id = "col_general", title = "General", sectionId = null, nodes = unsectioned))
            projectSections.forEach { sec ->
                cols.add(
                    TaskGroupSection(
                        id = sec.id,
                        title = sec.name,
                        sectionId = sec.id,
                        nodes = nodes.filter { it.item.task.sectionId == sec.id },
                    ),
                )
            }
            return cols
        }

        if (groupBy == TaskGroupOption.DATE) {
            val todayMillis = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val tomorrowMillis = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            return listOf(
                TaskGroupSection(
                    id = "col_today",
                    title = "Today",
                    dueDateHintMillis = todayMillis,
                    nodes = nodes.filter { dateBucketLabel(it.item.task, today) in setOf("Overdue", "Today") },
                ),
                TaskGroupSection(
                    id = "col_tomorrow",
                    title = "Tomorrow",
                    dueDateHintMillis = tomorrowMillis,
                    nodes = nodes.filter { dateBucketLabel(it.item.task, today) == "Tomorrow" },
                ),
                TaskGroupSection(
                    id = "col_upcoming",
                    title = "Later",
                    nodes = nodes.filter {
                        dateBucketLabel(it.item.task, today) !in setOf("Overdue", "Today", "Tomorrow")
                    },
                ),
            )
        }

        // Default Kanban columns by Priority buckets (P1..P4)
        return TaskPriority.entries.map { priority ->
            TaskGroupSection(
                id = "col_${priority.name}",
                title = "${priority.flagCode} • ${priority.label}",
                priorityHint = priority,
                nodes = nodes.filter { it.item.task.priority == priority },
            )
        }
    }

    private fun dateBucketLabel(task: TaskEntity, today: LocalDate): String {
        val dueMillis = task.dueDateEpochMillis
        if (task.isDateIndependent || dueMillis == null) return "Undated"
        val dueDate = Instant.ofEpochMilli(dueMillis).atZone(zoneId).toLocalDate()
        return when {
            dueDate.isBefore(today) -> "Overdue"
            dueDate == today -> "Today"
            dueDate == today.plusDays(1) -> "Tomorrow"
            else -> dueDate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        }
    }

    private fun collectFlattenedSubtasks(
        parentId: String,
        depth: Int,
        childrenMap: Map<String?, List<TaskEntity>>,
        visited: MutableSet<String>,
        out: MutableList<FlattenedSubtaskRow>,
    ) {
        val direct = childrenMap[parentId].orEmpty()
            .filter { it.id !in visited }
            .sortedWith(compareBy<TaskEntity> { it.isCompleted }.thenBy { it.sortOrder }.thenBy { it.createdAt })

        direct.forEachIndexed { idx, child ->
            visited.add(child.id)
            out.add(
                FlattenedSubtaskRow(
                    task = child,
                    depth = depth,
                    siblingIndex = idx,
                    previousSiblingId = direct.getOrNull(idx - 1)?.id,
                ),
            )
            collectFlattenedSubtasks(child.id, depth + 1, childrenMap, visited, out)
        }
    }
}

private data class Quintet<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
)
