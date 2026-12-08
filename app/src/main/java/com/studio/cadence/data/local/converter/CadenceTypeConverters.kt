package com.studio.cadence.data.local.converter

import androidx.room.TypeConverter
import com.studio.cadence.data.local.entity.FocusSessionType
import com.studio.cadence.data.local.entity.GeofenceTrigger
import com.studio.cadence.data.local.entity.ProjectViewMode
import com.studio.cadence.data.local.entity.TaskCommentEventType
import com.studio.cadence.data.local.entity.TaskPriority

class CadenceTypeConverters {

    @TypeConverter
    fun fromProjectViewMode(value: ProjectViewMode): String = value.name

    @TypeConverter
    fun toProjectViewMode(value: String): ProjectViewMode =
        ProjectViewMode.entries.firstOrNull { it.name == value } ?: ProjectViewMode.LIST

    @TypeConverter
    fun fromTaskPriority(value: TaskPriority): String = value.name

    @TypeConverter
    fun toTaskPriority(value: String): TaskPriority =
        TaskPriority.entries.firstOrNull { it.name == value } ?: TaskPriority.NONE

    @TypeConverter
    fun fromGeofenceTrigger(value: GeofenceTrigger): String = value.name

    @TypeConverter
    fun toGeofenceTrigger(value: String): GeofenceTrigger =
        GeofenceTrigger.entries.firstOrNull { it.name == value } ?: GeofenceTrigger.NONE

    @TypeConverter
    fun fromTaskCommentEventType(value: TaskCommentEventType): String = value.name

    @TypeConverter
    fun toTaskCommentEventType(value: String): TaskCommentEventType =
        TaskCommentEventType.entries.firstOrNull { it.name == value } ?: TaskCommentEventType.COMMENT

    @TypeConverter
    fun fromFocusSessionType(value: FocusSessionType): String = value.name

    @TypeConverter
    fun toFocusSessionType(value: String): FocusSessionType =
        FocusSessionType.entries.firstOrNull { it.name == value } ?: FocusSessionType.POMODORO
}
