package com.studio.cadence.data.repository

import com.studio.cadence.data.local.dao.FocusDao
import com.studio.cadence.data.local.dao.TaskDao
import com.studio.cadence.data.local.entity.FocusSessionEntity
import com.studio.cadence.data.local.entity.FocusSessionType
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface FocusRepository {
    fun observeAllSessions(): Flow<List<FocusSessionEntity>>
    fun observeSessionsForProject(projectId: String): Flow<List<FocusSessionEntity>>
    suspend fun recordSession(
        taskId: String? = null,
        projectId: String? = null,
        startEpochMillis: Long,
        endEpochMillis: Long,
        durationSeconds: Int,
        sessionType: FocusSessionType,
        wasCompleted: Boolean = true,
        ambientSound: String? = null,
    )
}

@Singleton
class DefaultFocusRepository @Inject constructor(
    private val focusDao: FocusDao,
    private val taskDao: TaskDao,
) : FocusRepository {

    override fun observeAllSessions(): Flow<List<FocusSessionEntity>> = focusDao.observeAllSessions()

    override fun observeSessionsForProject(projectId: String): Flow<List<FocusSessionEntity>> =
        focusDao.observeSessionsForProject(projectId)

    override suspend fun recordSession(
        taskId: String?,
        projectId: String?,
        startEpochMillis: Long,
        endEpochMillis: Long,
        durationSeconds: Int,
        sessionType: FocusSessionType,
        wasCompleted: Boolean,
        ambientSound: String?,
    ) {
        if (durationSeconds <= 0) return
        focusDao.insertSession(
            FocusSessionEntity(
                taskId = taskId,
                projectId = projectId,
                startEpochMillis = startEpochMillis,
                endEpochMillis = endEpochMillis,
                durationSeconds = durationSeconds,
                sessionType = sessionType,
                wasCompleted = wasCompleted,
                ambientSound = ambientSound,
            ),
        )
        if (taskId != null && wasCompleted && sessionType == FocusSessionType.POMODORO) {
            taskDao.incrementCompletedPomodoros(taskId, endEpochMillis)
        }
    }
}
