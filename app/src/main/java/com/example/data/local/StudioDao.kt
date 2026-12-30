package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    fun observeProject(projectId: Long): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    suspend fun getProjectById(projectId: Long): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: Long)

    @Query("SELECT * FROM scenes WHERE projectId = :projectId ORDER BY orderIndex ASC")
    fun observeScenesForProject(projectId: Long): Flow<List<SceneEntity>>

    @Query("SELECT * FROM scenes WHERE projectId = :projectId ORDER BY orderIndex ASC")
    suspend fun getScenesForProject(projectId: Long): List<SceneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScene(scene: SceneEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScenes(scenes: List<SceneEntity>)

    @Update
    suspend fun updateScene(scene: SceneEntity)

    @Update
    suspend fun updateScenes(scenes: List<SceneEntity>)

    @Query("DELETE FROM scenes WHERE id = :sceneId")
    suspend fun deleteSceneById(sceneId: Long)

    @Transaction
    suspend fun createProjectWithScenes(project: ProjectEntity, scenes: List<SceneEntity>): Long {
        val projectId = insertProject(project)
        val ordered = scenes.mapIndexed { idx, s -> s.copy(projectId = projectId, orderIndex = idx) }
        insertScenes(ordered)
        return projectId
    }

    @Query("SELECT * FROM exported_videos ORDER BY createdAt DESC")
    fun observeAllExports(): Flow<List<ExportedVideoEntity>>

    @Query("SELECT * FROM exported_videos WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeExportsForProject(projectId: Long): Flow<List<ExportedVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExport(export: ExportedVideoEntity): Long

    @Query("DELETE FROM exported_videos WHERE id = :exportId")
    suspend fun deleteExportById(exportId: Long)

    @Query("SELECT * FROM model_assets")
    fun observeModelAssets(): Flow<List<ModelAssetEntity>>

    @Query("SELECT * FROM model_assets WHERE modelId = :modelId")
    suspend fun getModelAsset(modelId: String): ModelAssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModelAsset(asset: ModelAssetEntity)

    @Query("DELETE FROM model_assets WHERE modelId = :modelId")
    suspend fun deleteModelAsset(modelId: String)
}
