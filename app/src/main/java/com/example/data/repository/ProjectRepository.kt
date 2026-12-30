package com.example.data.repository

import com.example.data.local.ExportedVideoEntity
import com.example.data.local.ModelAssetEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SceneEntity
import com.example.data.local.StudioDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class ProjectRepository(private val dao: StudioDao) {

    val allProjects: Flow<List<ProjectEntity>> = dao.observeAllProjects()
    val allExports: Flow<List<ExportedVideoEntity>> = dao.observeAllExports()
    val modelAssets: Flow<List<ModelAssetEntity>> = dao.observeModelAssets()

    fun observeProject(projectId: Long): Flow<ProjectEntity?> = dao.observeProject(projectId)

    fun observeScenes(projectId: Long): Flow<List<SceneEntity>> = dao.observeScenesForProject(projectId)

    fun observeExportsForProject(projectId: Long): Flow<List<ExportedVideoEntity>> =
        dao.observeExportsForProject(projectId)

    suspend fun getProject(projectId: Long): ProjectEntity? = dao.getProjectById(projectId)

    suspend fun getScenes(projectId: Long): List<SceneEntity> = dao.getScenesForProject(projectId)

    suspend fun createProjectWithScenes(project: ProjectEntity, scenes: List<SceneEntity>): Long =
        dao.createProjectWithScenes(project, scenes)

    suspend fun updateProject(project: ProjectEntity) {
        dao.updateProject(project.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateScene(scene: SceneEntity) {
        dao.updateScene(scene)
        dao.getProjectById(scene.projectId)?.let { proj ->
            dao.updateProject(proj.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun addScene(projectId: Long, scene: SceneEntity): Long {
        val existing = dao.getScenesForProject(projectId)
        val insertedId = dao.insertScene(scene.copy(projectId = projectId, orderIndex = existing.size))
        dao.getProjectById(projectId)?.let { proj ->
            dao.updateProject(proj.copy(updatedAt = System.currentTimeMillis()))
        }
        return insertedId
    }

    suspend fun duplicateScene(scene: SceneEntity): Long {
        val existing = dao.getScenesForProject(scene.projectId).toMutableList()
        val insertPos = (scene.orderIndex + 1).coerceAtMost(existing.size)
        val copyScene = scene.copy(
            id = 0,
            title = "${scene.title} (Salinan)",
            orderIndex = insertPos,
        )
        val newId = dao.insertScene(copyScene)
        val updated = dao.getScenesForProject(scene.projectId)
            .sortedBy { if (it.id == newId) insertPos else if (it.orderIndex >= insertPos) it.orderIndex + 1 else it.orderIndex }
            .mapIndexed { idx, item -> item.copy(orderIndex = idx) }
        dao.updateScenes(updated)
        return newId
    }

    suspend fun moveScene(projectId: Long, fromIndex: Int, toIndex: Int) {
        val list = dao.getScenesForProject(projectId).toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        val reindexed = list.mapIndexed { index, scene -> scene.copy(orderIndex = index) }
        dao.updateScenes(reindexed)
    }

    suspend fun deleteScene(scene: SceneEntity) {
        dao.deleteSceneById(scene.id)
        val remaining = dao.getScenesForProject(scene.projectId)
            .mapIndexed { index, item -> item.copy(orderIndex = index) }
        dao.updateScenes(remaining)
    }

    suspend fun deleteProject(projectId: Long) = withContext(Dispatchers.IO) {
        val scenes = dao.getScenesForProject(projectId)
        scenes.forEach { scene ->
            scene.imagePath?.let { path -> runCatching { File(path).delete() } }
            scene.audioPath?.let { path -> runCatching { File(path).delete() } }
        }
        dao.deleteProjectById(projectId)
    }

    suspend fun recordExport(export: ExportedVideoEntity): Long = dao.insertExport(export)

    suspend fun deleteExport(export: ExportedVideoEntity) = withContext(Dispatchers.IO) {
        runCatching { File(export.filePath).delete() }
        dao.deleteExportById(export.id)
    }

    suspend fun upsertModelAsset(asset: ModelAssetEntity) = dao.upsertModelAsset(asset)

    suspend fun deleteModelAsset(modelId: String) = dao.deleteModelAsset(modelId)
}
