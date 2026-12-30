package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AiProviderMode
import com.example.data.model.AspectRatioOption
import com.example.data.model.BgmPreset
import com.example.data.model.FpsOption
import com.example.data.model.ResolutionOption
import com.example.data.model.SubtitleAnimation
import com.example.data.model.SubtitleStyle

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val prompt: String,
    val templateId: String,
    val fullScript: String,
    val hookLine: String,
    val description: String = "",
    val hashtags: String = "",
    val aiEngineUsed: String = AiProviderMode.LOCAL_ON_DEVICE.label,
    val aspectRatio: String = AspectRatioOption.PORTRAIT_9_16.name,
    val resolution: String = ResolutionOption.HD_720P.name,
    val fps: Int = FpsOption.FPS_30.fps,
    val bgmPreset: String = BgmPreset.CYBER_PULSE.name,
    val customBgmUri: String? = null,
    val narrationVolume: Float = 1.0f,
    val bgmVolume: Float = 0.25f,
    val subtitleStyle: String = SubtitleStyle.NEON_CYBER.name,
    val subtitleAnimation: String = SubtitleAnimation.POP.name,
    val watermarkEnabled: Boolean = true,
    val watermarkText: String = "Infoku AI Studio",
    val coverImagePath: String? = null,
    val lastExportPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
