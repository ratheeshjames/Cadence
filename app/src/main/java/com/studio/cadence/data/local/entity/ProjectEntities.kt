package com.studio.cadence.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val emoji: String? = null,
    val iconName: String = "folder",
    val colorHex: String = "#2B3A67",
    val folderName: String? = null,
    val scratchpadNote: String = "",
    val viewMode: ProjectViewMode = ProjectViewMode.LIST,
    val sortOrder: Int = 0,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val INBOX_PROJECT_ID = "00000000-0000-0000-0000-000000000001"
        const val INBOX_PROJECT_NAME = "Inbox"
    }
}

@Entity(
    tableName = "project_sections",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["projectId"])],
)
data class ProjectSectionEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val name: String,
    val sortOrder: Int = 0,
)
