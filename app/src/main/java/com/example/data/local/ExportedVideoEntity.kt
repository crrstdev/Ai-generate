package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "exported_videos",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("projectId")],
)
data class ExportedVideoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val title: String,
    val filePath: String,
    val mediaStoreUri: String? = null,
    val aspectRatio: String,
    val resolution: String,
    val fps: Int,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "model_assets")
data class ModelAssetEntity(
    @PrimaryKey val modelId: String,
    val displayName: String,
    val fileName: String,
    val localPath: String?,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val status: String, // NOT_DOWNLOADED, DOWNLOADING, READY, ERROR
    val updatedAt: Long = System.currentTimeMillis(),
)
