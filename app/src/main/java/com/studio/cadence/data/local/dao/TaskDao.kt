package com.studio.cadence.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.studio.cadence.data.local.entity.TagEntity
import com.studio.cadence.data.local.entity.TaskCommentEntity
import com.studio.cadence.data.local.entity.TaskCommentEventType
import com.studio.cadence.data.local.entity.TaskEntity
import com.studio.cadence.data.local.entity.TaskTagCrossRef
import com.studio.cadence.data.local.entity.TaskWithTags
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, sortOrder ASC, createdAt DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, sortOrder ASC, createdAt DESC")
    fun observeAllTasksWithTags(): Flow<List<TaskWithTags>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE projectId = :projectId ORDER BY isCompleted ASC, sortOrder ASC, createdAt DESC")
    fun observeTasksByProject(projectId: String): Flow<List<TaskWithTags>>

    @Query("SELECT * FROM tasks WHERE parentTaskId = :parentTaskId ORDER BY isCompleted ASC, sortOrder ASC, createdAt ASC")
    fun observeSubtasks(parentTaskId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: String): TaskEntity?

    @Query("SELECT id FROM tasks WHERE parentTaskId = :parentTaskId")
    suspend fun getDirectChildIds(parentTaskId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query(
        """
        UPDATE tasks
        SET isCompleted = :isCompleted,
            completedAt = :completedAt,
            updatedAt = :updatedAt
        WHERE id = :taskId
        """,
    )
    suspend fun setCompletionState(
        taskId: String,
        isCompleted: Boolean,
        completedAt: Long?,
        updatedAt: Long,
    )

    @Query(
        """
        UPDATE tasks
        SET dueDateEpochMillis = :nextDueDateEpochMillis,
            isCompleted = 0,
            completedAt = NULL,
            updatedAt = :updatedAt
        WHERE id = :taskId
        """,
    )
    suspend fun advanceRecurringDueDate(
        taskId: String,
        nextDueDateEpochMillis: Long,
        updatedAt: Long,
    )

    @Query("UPDATE tasks SET sortOrder = :sortOrder, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun updateSortOrder(taskId: String, sortOrder: Int, updatedAt: Long)

    @Query("UPDATE tasks SET completedPomodoros = completedPomodoros + 1, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun incrementCompletedPomodoros(taskId: String, updatedAt: Long)

    @Query("UPDATE tasks SET parentTaskId = :parentTaskId, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun updateParentTask(taskId: String, parentTaskId: String?, updatedAt: Long)

    @Query("UPDATE tasks SET sectionId = :sectionId, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun updateTaskSection(taskId: String, sectionId: String?, updatedAt: Long)

    @Query(
        """
        SELECT id FROM tasks
        WHERE isCompleted = 0
          AND isDateIndependent = 0
          AND dueDateEpochMillis IS NOT NULL
          AND dueDateEpochMillis < :todayStartMillis
        """,
    )
    suspend fun getOverdueIncompleteTaskIds(todayStartMillis: Long): List<String>

    @Query(
        """
        UPDATE tasks
        SET dueDateEpochMillis = :targetDateMillis, updatedAt = :updatedAt
        WHERE id = :taskId
        """,
    )
    suspend fun updateDueDate(taskId: String, targetDateMillis: Long, updatedAt: Long)

    @Transaction
    suspend fun rollOverOverdueToToday(
        todayStartMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int {
        val overdueIds = getOverdueIncompleteTaskIds(todayStartMillis)
        overdueIds.forEach { id ->
            updateDueDate(id, todayStartMillis, nowMillis)
            insertComment(
                TaskCommentEntity(
                    taskId = id,
                    body = "Rolled over overdue task to Today",
                    eventType = TaskCommentEventType.RESCHEDULED,
                    createdAt = nowMillis,
                ),
            )
        }
        return overdueIds.size
    }

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: String)

    // Tags & Many-to-Many CrossRefs
    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE ASC")
    fun observeAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findTagByNameIgnoreCase(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTaskTagCrossRef(crossRef: TaskTagCrossRef)

    @Query("SELECT * FROM task_tag_cross_ref")
    suspend fun getAllTaskTagCrossRefs(): List<TaskTagCrossRef>

    @Query("DELETE FROM task_tag_cross_ref WHERE taskId = :taskId")
    suspend fun clearTagsForTask(taskId: String)

    // Chronological Task Comments & Activity Log
    @Query("SELECT * FROM task_comments ORDER BY createdAt ASC")
    suspend fun getAllComments(): List<TaskCommentEntity>

    @Query("SELECT * FROM task_comments WHERE taskId = :taskId ORDER BY createdAt ASC")
    fun observeCommentsForTask(taskId: String): Flow<List<TaskCommentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: TaskCommentEntity)

    // Transactional operations
    @Transaction
    suspend fun updateTaskSortOrders(orderedTaskIds: List<String>, updatedAt: Long = System.currentTimeMillis()) {
        orderedTaskIds.forEachIndexed { index, id ->
            updateSortOrder(taskId = id, sortOrder = index, updatedAt = updatedAt)
        }
    }

    @Transaction
    suspend fun replaceTagsForTask(taskId: String, tagIds: List<String>) {
        clearTagsForTask(taskId)
        tagIds.distinct().forEach { tagId ->
            insertTaskTagCrossRef(TaskTagCrossRef(taskId = taskId, tagId = tagId))
        }
    }

    /**
     * Atomically updates a task's completion status and cascades to all descendant subtasks
     * of unlimited depth, recording an activity log entry.
     */
    @Transaction
    suspend fun setTaskCompletedRecursively(
        taskId: String,
        completed: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val completedAt = if (completed) nowMillis else null
        val queue = ArrayDeque<String>()
        queue.add(taskId)

        while (queue.isNotEmpty()) {
            val currentId = queue.removeFirst()
            setCompletionState(
                taskId = currentId,
                isCompleted = completed,
                completedAt = completedAt,
                updatedAt = nowMillis,
            )
            val children = getDirectChildIds(currentId)
            children.forEach { queue.addLast(it) }
        }

        insertComment(
            TaskCommentEntity(
                taskId = taskId,
                body = if (completed) "Marked completed" else "Marked incomplete",
                eventType = TaskCommentEventType.STATUS_CHANGE,
                createdAt = nowMillis,
            ),
        )
    }

    /**
     * Atomically archives a completed occurrence of a recurring task for analytics history,
     * advances the active recurring task to [nextDueDateEpochMillis], resets any subtasks for
     * the new cycle, and records a RESCHEDULED activity entry.
     */
    @Transaction
    suspend fun completeRecurringTaskAndAdvance(
        taskId: String,
        nextDueDateEpochMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val existing = getTaskById(taskId) ?: return

        // Preserve completed occurrence snapshot for Insights without recurrence rule
        val archivedOccurrence = existing.copy(
            id = UUID.randomUUID().toString(),
            recurrenceRule = null,
            isCompleted = true,
            completedAt = nowMillis,
            updatedAt = nowMillis,
        )
        upsertTask(archivedOccurrence)

        // Advance active recurring task to the next scheduled due date
        advanceRecurringDueDate(
            taskId = taskId,
            nextDueDateEpochMillis = nextDueDateEpochMillis,
            updatedAt = nowMillis,
        )

        // Reset descendant subtasks for the upcoming occurrence
        val queue = ArrayDeque<String>()
        getDirectChildIds(taskId).forEach { queue.addLast(it) }
        while (queue.isNotEmpty()) {
            val childId = queue.removeFirst()
            setCompletionState(
                taskId = childId,
                isCompleted = false,
                completedAt = null,
                updatedAt = nowMillis,
            )
            getDirectChildIds(childId).forEach { queue.addLast(it) }
        }

        insertComment(
            TaskCommentEntity(
                taskId = taskId,
                body = "Completed occurrence and advanced to next recurrence",
                eventType = TaskCommentEventType.RESCHEDULED,
                createdAt = nowMillis,
            ),
        )
    }
}
