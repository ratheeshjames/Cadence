package com.studio.cadence.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.ProjectSectionEntity
import com.studio.cadence.data.local.entity.ProjectViewMode
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {

    @Query("SELECT * FROM projects ORDER BY isFavorite DESC, sortOrder ASC, createdAt ASC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    fun observeProjectById(projectId: String): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): ProjectEntity?

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getProjectById(projectId: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("UPDATE projects SET scratchpadNote = :note WHERE id = :projectId")
    suspend fun updateScratchpadNote(projectId: String, note: String)

    @Query("UPDATE projects SET viewMode = :viewMode WHERE id = :projectId")
    suspend fun updateViewMode(projectId: String, viewMode: ProjectViewMode)

    @Query("UPDATE projects SET isFavorite = :isFavorite WHERE id = :projectId")
    suspend fun setFavorite(projectId: String, isFavorite: Boolean)

    @Query("UPDATE projects SET sortOrder = :sortOrder WHERE id = :projectId")
    suspend fun updateProjectSortOrder(projectId: String, sortOrder: Int)

    @Transaction
    suspend fun reorderProjects(orderedProjectIds: List<String>) {
        orderedProjectIds.forEachIndexed { index, id ->
            updateProjectSortOrder(id, index)
        }
    }

    @Query("DELETE FROM projects WHERE id = :projectId AND id != :protectedInboxId")
    suspend fun deleteProjectById(
        projectId: String,
        protectedInboxId: String = ProjectEntity.INBOX_PROJECT_ID,
    )

    // Sections (list groups & Kanban board columns)
    @Query("SELECT * FROM project_sections ORDER BY sortOrder ASC")
    fun observeAllSections(): Flow<List<ProjectSectionEntity>>

    @Query("SELECT * FROM project_sections WHERE projectId = :projectId ORDER BY sortOrder ASC")
    fun observeSectionsForProject(projectId: String): Flow<List<ProjectSectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSection(section: ProjectSectionEntity)

    @Query("UPDATE project_sections SET sortOrder = :sortOrder WHERE id = :sectionId")
    suspend fun updateSectionSortOrder(sectionId: String, sortOrder: Int)

    @Transaction
    suspend fun reorderSections(orderedSectionIds: List<String>) {
        orderedSectionIds.forEachIndexed { index, id ->
            updateSectionSortOrder(id, index)
        }
    }

    @Query("DELETE FROM project_sections WHERE id = :sectionId")
    suspend fun deleteSectionById(sectionId: String)
}
