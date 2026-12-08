package com.studio.cadence.ui.tasks

import com.studio.cadence.data.local.entity.PlaceEntity
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.ProjectSectionEntity
import com.studio.cadence.data.local.entity.ProjectViewMode
import com.studio.cadence.data.local.entity.TagEntity
import com.studio.cadence.data.local.entity.TaskCommentEntity
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.local.entity.TaskGroupOption
import com.studio.cadence.data.local.entity.TaskPriority
import com.studio.cadence.data.local.entity.TaskSmartFilter
import com.studio.cadence.data.local.entity.TaskSortOption
import com.studio.cadence.data.local.entity.TaskWithTags
import java.time.LocalDate

data class TasksTelemetry(
    val estimatedMinutes: Int = 0,
    val remainingCount: Int = 0,
    val elapsedFocusSeconds: Int = 0,
    val completedCount: Int = 0,
)

data class TasksDisplayConfig(
    val layoutMode: ProjectViewMode = ProjectViewMode.LIST,
    val groupBy: TaskGroupOption = TaskGroupOption.SECTION,
    val sortBy: TaskSortOption = TaskSortOption.MANUAL,
    val showCompleted: Boolean = true,
    val filterTagId: String? = null,
    val filterPlaceId: String? = null,
    val filterPriority: TaskPriority? = null,
) {
    val activeFilterCount: Int
        get() = listOfNotNull(filterTagId, filterPlaceId, filterPriority).size
}

data class TaskTreeNode(
    val item: TaskWithTags,
    val children: List<TaskTreeNode> = emptyList(),
    val totalDescendants: Int = 0,
    val completedDescendants: Int = 0,
)

data class TaskGroupSection(
    val id: String,
    val title: String,
    val sectionId: String? = null,
    val priorityHint: TaskPriority? = null,
    val dueDateHintMillis: Long? = null,
    val nodes: List<TaskTreeNode> = emptyList(),
)

data class FlattenedSubtaskRow(
    val task: TaskEntity,
    val depth: Int,
    val siblingIndex: Int,
    val previousSiblingId: String?,
)

data class TaskDetailState(
    val item: TaskWithTags,
    val subtasks: List<FlattenedSubtaskRow>,
    val totalSubtasks: Int,
    val completedSubtasks: Int,
    val comments: List<TaskCommentEntity>,
    val projects: List<ProjectEntity>,
    val tags: List<TagEntity>,
    val places: List<PlaceEntity>,
)

data class TasksScreenHeaderState(
    val activeTitle: String = "Today",
    val activeEmoji: String? = null,
    val smartFilter: TaskSmartFilter = TaskSmartFilter.TODAY,
    val activeProject: ProjectEntity? = null,
    val projects: List<ProjectEntity> = emptyList(),
    val allSections: List<ProjectSectionEntity> = emptyList(),
    val allTags: List<TagEntity> = emptyList(),
    val allPlaces: List<PlaceEntity> = emptyList(),
    val displayConfig: TasksDisplayConfig = TasksDisplayConfig(),
    val telemetry: TasksTelemetry = TasksTelemetry(),
    val selectedDayOffset: Int = 0, // -1 = Yesterday, 0 = Today, 1 = Tomorrow ...
    val activeDate: LocalDate = LocalDate.now(),
    val overdueCount: Int = 0,
    val expandedTaskIds: Set<String> = emptySet(),
    val isScratchpadExpanded: Boolean = false,
    val dynamicColorEnabled: Boolean = true,
)

sealed interface TasksUiState {
    data class Loading(val header: TasksScreenHeaderState) : TasksUiState
    data class Empty(val header: TasksScreenHeaderState) : TasksUiState
    data class Content(
        val header: TasksScreenHeaderState,
        val groups: List<TaskGroupSection>,
        val boardColumns: List<TaskGroupSection>,
        val placesById: Map<String, PlaceEntity>,
        val projectsById: Map<String, ProjectEntity>,
    ) : TasksUiState

    data class Error(
        val header: TasksScreenHeaderState,
        val message: String,
    ) : TasksUiState
}
