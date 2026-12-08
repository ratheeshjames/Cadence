package com.studio.cadence.data.repository

import com.studio.cadence.data.local.dao.TaskDao
import com.studio.cadence.data.local.entity.TagEntity
import com.studio.cadence.data.local.entity.TaskCommentEntity
import com.studio.cadence.data.local.entity.TaskCommentEventType
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.local.entity.TaskTagCrossRef
import com.studio.cadence.data.local.entity.TaskWithTags
import com.studio.cadence.domain.parser.ParsedTaskDraft
import com.studio.cadence.domain.recurrence.RecurrenceCalculator
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface TaskRepository {
    fun observeAllTasks(): Flow<List<TaskEntity>>
    fun observeAllTasksWithTags(): Flow<List<TaskWithTags>>
    fun observeTasksByProject(projectId: String): Flow<List<TaskWithTags>>
    fun observeSubtasks(parentTaskId: String): Flow<List<TaskEntity>>
    fun observeAllTags(): Flow<List<TagEntity>>
    fun observeCommentsForTask(taskId: String): Flow<List<TaskCommentEntity>>
    suspend fun createTasksFromDrafts(
        drafts: List<ParsedTaskDraft>,
        defaultProjectId: String? = null,
        defaultDueDateEpochMillis: Long? = null,
        defaultSectionId: String? = null,
    ): List<TaskEntity>
    suspend fun upsertTask(task: TaskEntity)
    suspend fun createSubtask(parentTaskId: String, title: String, projectId: String?): TaskEntity
    suspend fun updateParentTask(taskId: String, newParentTaskId: String?)
    suspend fun updateTaskSection(taskId: String, sectionId: String?)
    suspend fun rollOverOverdueToToday(todayStartMillis: Long): Int
    suspend fun toggleTaskCompletion(taskId: String)
    suspend fun reorderTasks(orderedTaskIds: List<String>)
    suspend fun setTagsForTask(taskId: String, tagNames: List<String>)
    suspend fun addComment(taskId: String, body: String)
    suspend fun incrementCompletedPomodoros(taskId: String)
    suspend fun deleteTask(taskId: String)
}

@Singleton
class DefaultTaskRepository @Inject constructor(
    private val taskDao: TaskDao,
    private val projectRepository: ProjectRepository,
) : TaskRepository {

    override fun observeAllTasks(): Flow<List<TaskEntity>> = taskDao.observeAllTasks()

    override fun observeAllTasksWithTags(): Flow<List<TaskWithTags>> = taskDao.observeAllTasksWithTags()

    override fun observeTasksByProject(projectId: String): Flow<List<TaskWithTags>> =
        taskDao.observeTasksByProject(projectId)

    override fun observeSubtasks(parentTaskId: String): Flow<List<TaskEntity>> =
        taskDao.observeSubtasks(parentTaskId)

    override fun observeAllTags(): Flow<List<TagEntity>> = taskDao.observeAllTags()

    override fun observeCommentsForTask(taskId: String): Flow<List<TaskCommentEntity>> =
        taskDao.observeCommentsForTask(taskId)

    override suspend fun createTasksFromDrafts(
        drafts: List<ParsedTaskDraft>,
        defaultProjectId: String?,
        defaultDueDateEpochMillis: Long?,
        defaultSectionId: String?,
    ): List<TaskEntity> {
        val now = System.currentTimeMillis()
        val createdTasks = mutableListOf<TaskEntity>()

        for (draft in drafts) {
            val cleanTitle = draft.title.trim()
            if (cleanTitle.isEmpty()) continue

            val resolvedProjectId = when {
                !draft.projectName.isNullOrBlank() -> projectRepository.getOrCreateByName(draft.projectName).id
                else -> defaultProjectId
            }

            val resolvedDueDate = draft.dueDateEpochMillis
                ?: if (draft.isDateIndependent) null else defaultDueDateEpochMillis

            val task = TaskEntity(
                projectId = resolvedProjectId,
                sectionId = if (draft.projectName.isNullOrBlank()) defaultSectionId else null,
                title = cleanTitle,
                priority = draft.priority,
                isUrgent = draft.isUrgent,
                isImportant = draft.isImportant,
                dueDateEpochMillis = resolvedDueDate,
                dueTimeMinutes = draft.dueTimeMinutes,
                durationMinutes = draft.durationMinutes,
                isDateIndependent = draft.isDateIndependent,
                recurrenceRule = draft.recurrenceRule,
                repeatFromCompletion = draft.repeatFromCompletion,
                estimatedPomodoros = draft.estimatedPomodoros,
                createdAt = now,
                updatedAt = now,
            )

            taskDao.upsertTask(task)

            if (draft.tagNames.isNotEmpty()) {
                val tagIds = draft.tagNames.map { rawTag -> getOrCreateTag(rawTag).id }
                tagIds.forEach { tagId ->
                    taskDao.insertTaskTagCrossRef(TaskTagCrossRef(taskId = task.id, tagId = tagId))
                }
            }

            createdTasks.add(task)
        }

        return createdTasks
    }

    override suspend fun upsertTask(task: TaskEntity) {
        taskDao.upsertTask(task.copy(updatedAt = System.currentTimeMillis()))
    }

    override suspend fun createSubtask(
        parentTaskId: String,
        title: String,
        projectId: String?,
    ): TaskEntity {
        val now = System.currentTimeMillis()
        val subtask = TaskEntity(
            projectId = projectId,
            parentTaskId = parentTaskId,
            title = title.trim(),
            createdAt = now,
            updatedAt = now,
        )
        taskDao.upsertTask(subtask)
        return subtask
    }

    override suspend fun updateParentTask(taskId: String, newParentTaskId: String?) {
        if (taskId == newParentTaskId) return
        taskDao.updateParentTask(taskId, newParentTaskId, System.currentTimeMillis())
    }

    override suspend fun updateTaskSection(taskId: String, sectionId: String?) {
        taskDao.updateTaskSection(taskId, sectionId, System.currentTimeMillis())
    }

    override suspend fun rollOverOverdueToToday(todayStartMillis: Long): Int =
        taskDao.rollOverOverdueToToday(todayStartMillis)

    override suspend fun toggleTaskCompletion(taskId: String) {
        val task = taskDao.getTaskById(taskId) ?: return
        val now = System.currentTimeMillis()

        if (!task.isCompleted && !task.recurrenceRule.isNullOrBlank()) {
            val nextDue = RecurrenceCalculator.nextDueDateEpochMillis(
                recurrenceRule = task.recurrenceRule,
                currentDueEpochMillis = task.dueDateEpochMillis,
                completedAtEpochMillis = now,
                repeatFromCompletion = task.repeatFromCompletion,
            )
            if (nextDue != null) {
                taskDao.completeRecurringTaskAndAdvance(
                    taskId = task.id,
                    nextDueDateEpochMillis = nextDue,
                    nowMillis = now,
                )
                return
            }
        }

        taskDao.setTaskCompletedRecursively(
            taskId = task.id,
            completed = !task.isCompleted,
            nowMillis = now,
        )
    }

    override suspend fun reorderTasks(orderedTaskIds: List<String>) {
        taskDao.updateTaskSortOrders(orderedTaskIds)
    }

    override suspend fun setTagsForTask(taskId: String, tagNames: List<String>) {
        val tagIds = tagNames
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .map { getOrCreateTag(it).id }
        taskDao.replaceTagsForTask(taskId, tagIds)
    }

    override suspend fun addComment(taskId: String, body: String) {
        val clean = body.trim()
        if (clean.isEmpty()) return
        taskDao.insertComment(
            TaskCommentEntity(
                taskId = taskId,
                body = clean,
                eventType = TaskCommentEventType.COMMENT,
            ),
        )
    }

    override suspend fun incrementCompletedPomodoros(taskId: String) {
        taskDao.incrementCompletedPomodoros(taskId, System.currentTimeMillis())
    }

    override suspend fun deleteTask(taskId: String) {
        taskDao.deleteTaskById(taskId)
    }

    private suspend fun getOrCreateTag(name: String): TagEntity {
        val clean = name.trim()
        val existing = taskDao.findTagByNameIgnoreCase(clean)
        if (existing != null) return existing
        val created = TagEntity(name = clean)
        taskDao.insertTag(created)
        return taskDao.findTagByNameIgnoreCase(clean) ?: created
    }
}
