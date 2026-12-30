package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.SceneTransition

@Entity(
    tableName = "scenes",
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
data class SceneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val orderIndex: Int,
    val title: String,
    val narrationText: String,
    val subtitleText: String,
    val imagePrompt: String,
    val imagePath: String? = null,
    val imageSource: String = "Lokal Studio",
    val audioPath: String? = null,
    val durationMs: Long = 4500L,
    val transition: String = SceneTransition.KEN_BURNS.name,
    val voicePitch: Float = 1.0f,
    val voiceRate: Float = 1.0f,
)
