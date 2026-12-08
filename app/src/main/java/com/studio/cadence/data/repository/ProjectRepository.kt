package com.studio.cadence.data.repository

import com.studio.cadence.data.local.dao.ProjectDao
import com.studio.cadence.data.local.entity.ProjectEntity
import com.studio.cadence.data.local.entity.ProjectSectionEntity
import com.studio.cadence.data.local.entity.ProjectViewMode
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface ProjectRepository {
    fun observeAllProjects(): Flow<List<ProjectEntity>>
    fun observeProjectById(projectId: String): Flow<ProjectEntity?>
    fun observeAllSections(): Flow<List<ProjectSectionEntity>>
    fun observeSections(projectId: String): Flow<List<ProjectSectionEntity>>
    suspend fun getOrCreateByName(name: String): ProjectEntity
    suspend fun createProject(
        name: String,
        emoji: String? = null,
        colorHex: String = "#2B3A67",
        folderName: String? = null,
    ): ProjectEntity
    suspend fun updateScratchpadNote(projectId: String, note: String)
    suspend fun updateViewMode(projectId: String, viewMode: ProjectViewMode)
    suspend fun setFavorite(projectId: String, isFavorite: Boolean)
    suspend fun reorderProjects(orderedProjectIds: List<String>)
    suspend fun deleteProject(projectId: String)
    suspend fun createSection(projectId: String, name: String, sortOrder: Int = 0): ProjectSectionEntity
    suspend fun reorderSections(orderedSectionIds: List<String>)
    suspend fun deleteSection(sectionId: String)
}

@Singleton
class DefaultProjectRepository @Inject constructor(
    private val projectDao: ProjectDao,
) : ProjectRepository {

    override fun observeAllProjects(): Flow<List<ProjectEntity>> = projectDao.observeAllProjects()

    override fun observeProjectById(projectId: String): Flow<ProjectEntity?> =
        projectDao.observeProjectById(projectId)

    override fun observeAllSections(): Flow<List<ProjectSectionEntity>> =
        projectDao.observeAllSections()

    override fun observeSections(projectId: String): Flow<List<ProjectSectionEntity>> =
        projectDao.observeSectionsForProject(projectId)

    override suspend fun getOrCreateByName(name: String): ProjectEntity {
        val clean = name.trim()
        val existing = projectDao.findByNameIgnoreCase(clean)
        if (existing != null) return existing

        val created = ProjectEntity(name = clean)
        projectDao.upsertProject(created)
        return created
    }

    override suspend fun createProject(
        name: String,
        emoji: String?,
        colorHex: String,
        folderName: String?,
    ): ProjectEntity {
        val clean = name.trim()
        val existing = projectDao.findByNameIgnoreCase(clean)
        if (existing != null) return existing

        val project = ProjectEntity(
            name = clean,
            emoji = emoji,
            colorHex = colorHex,
            folderName = folderName?.trim()?.takeIf { it.isNotEmpty() },
        )
        projectDao.upsertProject(project)
        return project
    }

    override suspend fun updateScratchpadNote(projectId: String, note: String) {
        projectDao.updateScratchpadNote(projectId, note)
    }

    override suspend fun updateViewMode(projectId: String, viewMode: ProjectViewMode) {
        projectDao.updateViewMode(projectId, viewMode)
    }

    override suspend fun setFavorite(projectId: String, isFavorite: Boolean) {
        projectDao.setFavorite(projectId, isFavorite)
    }

    override suspend fun reorderProjects(orderedProjectIds: List<String>) {
        projectDao.reorderProjects(orderedProjectIds)
    }

    override suspend fun deleteProject(projectId: String) {
        projectDao.deleteProjectById(projectId)
    }

    override suspend fun createSection(
        projectId: String,
        name: String,
        sortOrder: Int,
    ): ProjectSectionEntity {
        val section = ProjectSectionEntity(
            projectId = projectId,
            name = name.trim(),
            sortOrder = sortOrder,
        )
        projectDao.upsertSection(section)
        return section
    }

    override suspend fun reorderSections(orderedSectionIds: List<String>) {
        projectDao.reorderSections(orderedSectionIds)
    }

    override suspend fun deleteSection(sectionId: String) {
        projectDao.deleteSectionById(sectionId)
    }
}
