package com.studio.cadence.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "focus_sessions",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["taskId"]),
        Index(value = ["projectId"]),
        Index(value = ["startEpochMillis"]),
    ],
)
data class FocusSessionEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val taskId: String? = null,
    val projectId: String? = null,
    val startEpochMillis: Long,
    val endEpochMillis: Long,
    val durationSeconds: Int,
    val sessionType: FocusSessionType = FocusSessionType.POMODORO,
    val wasCompleted: Boolean = true,
    val ambientSound: String? = null,
)
