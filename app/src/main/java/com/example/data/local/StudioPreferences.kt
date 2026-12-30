package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiProviderMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "infoku_settings")

data class StudioSettings(
    val aiProviderMode: AiProviderMode = AiProviderMode.HYBRID_AUTO,
    val ollamaUrl: String = "http://127.0.0.1:11434",
    val ollamaModel: String = "qwen2.5:3b",
    val huggingFaceTextModel: String = "Qwen/Qwen2.5-7B-Instruct",
    val huggingFaceImageModel: String = "black-forest-labs/FLUX.1-schnell",
    val huggingFaceToken: String = "",
    val useOnlineFreeImageGen: Boolean = true,
    val maxParallelTasks: Int = 1,
    val autoCleanCacheAfterExport: Boolean = true,
    val autoSaveToGallery: Boolean = true,
    val defaultWatermarkText: String = "Infoku AI Studio",
    val defaultWatermarkEnabled: Boolean = true,
)

class StudioPreferences(private val context: Context) {

    private object Keys {
        val AI_MODE = stringPreferencesKey("ai_mode")
        val OLLAMA_URL = stringPreferencesKey("ollama_url")
        val OLLAMA_MODEL = stringPreferencesKey("ollama_model")
        val HF_TEXT_MODEL = stringPreferencesKey("hf_text_model")
        val HF_IMAGE_MODEL = stringPreferencesKey("hf_image_model")
        val HF_TOKEN = stringPreferencesKey("hf_token")
        val ONLINE_FREE_IMAGE_GEN = booleanPreferencesKey("online_free_image_gen")
        val MAX_PARALLEL_TASKS = intPreferencesKey("max_parallel_tasks")
        val AUTO_CLEAN_CACHE = booleanPreferencesKey("auto_clean_cache")
        val AUTO_SAVE_GALLERY = booleanPreferencesKey("auto_save_gallery")
        val WATERMARK_TEXT = stringPreferencesKey("watermark_text")
        val WATERMARK_ENABLED = booleanPreferencesKey("watermark_enabled")
    }

    val settingsFlow: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        val modeName = prefs[Keys.AI_MODE] ?: AiProviderMode.HYBRID_AUTO.name
        val mode = runCatching { AiProviderMode.valueOf(modeName) }.getOrDefault(AiProviderMode.HYBRID_AUTO)
        StudioSettings(
            aiProviderMode = mode,
            ollamaUrl = prefs[Keys.OLLAMA_URL] ?: "http://127.0.0.1:11434",
            ollamaModel = prefs[Keys.OLLAMA_MODEL] ?: "qwen2.5:3b",
            huggingFaceTextModel = prefs[Keys.HF_TEXT_MODEL] ?: "Qwen/Qwen2.5-7B-Instruct",
            huggingFaceImageModel = prefs[Keys.HF_IMAGE_MODEL] ?: "black-forest-labs/FLUX.1-schnell",
            huggingFaceToken = prefs[Keys.HF_TOKEN] ?: "",
            useOnlineFreeImageGen = prefs[Keys.ONLINE_FREE_IMAGE_GEN] ?: true,
            maxParallelTasks = (prefs[Keys.MAX_PARALLEL_TASKS] ?: 1).coerceIn(1, 2),
            autoCleanCacheAfterExport = prefs[Keys.AUTO_CLEAN_CACHE] ?: true,
            autoSaveToGallery = prefs[Keys.AUTO_SAVE_GALLERY] ?: true,
            defaultWatermarkText = prefs[Keys.WATERMARK_TEXT] ?: "Infoku AI Studio",
            defaultWatermarkEnabled = prefs[Keys.WATERMARK_ENABLED] ?: true,
        )
    }

    suspend fun updateSettings(transform: (StudioSettings) -> StudioSettings) {
        context.studioDataStore.edit { prefs ->
            val current = StudioSettings(
                aiProviderMode = runCatching {
                    AiProviderMode.valueOf(prefs[Keys.AI_MODE] ?: AiProviderMode.HYBRID_AUTO.name)
                }.getOrDefault(AiProviderMode.HYBRID_AUTO),
                ollamaUrl = prefs[Keys.OLLAMA_URL] ?: "http://127.0.0.1:11434",
                ollamaModel = prefs[Keys.OLLAMA_MODEL] ?: "qwen2.5:3b",
                huggingFaceTextModel = prefs[Keys.HF_TEXT_MODEL] ?: "Qwen/Qwen2.5-7B-Instruct",
                huggingFaceImageModel = prefs[Keys.HF_IMAGE_MODEL] ?: "black-forest-labs/FLUX.1-schnell",
                huggingFaceToken = prefs[Keys.HF_TOKEN] ?: "",
                useOnlineFreeImageGen = prefs[Keys.ONLINE_FREE_IMAGE_GEN] ?: true,
                maxParallelTasks = (prefs[Keys.MAX_PARALLEL_TASKS] ?: 1).coerceIn(1, 2),
                autoCleanCacheAfterExport = prefs[Keys.AUTO_CLEAN_CACHE] ?: true,
                autoSaveToGallery = prefs[Keys.AUTO_SAVE_GALLERY] ?: true,
                defaultWatermarkText = prefs[Keys.WATERMARK_TEXT] ?: "Infoku AI Studio",
                defaultWatermarkEnabled = prefs[Keys.WATERMARK_ENABLED] ?: true,
            )
            val updated = transform(current)
            prefs[Keys.AI_MODE] = updated.aiProviderMode.name
            prefs[Keys.OLLAMA_URL] = updated.ollamaUrl.trim()
            prefs[Keys.OLLAMA_MODEL] = updated.ollamaModel.trim()
            prefs[Keys.HF_TEXT_MODEL] = updated.huggingFaceTextModel.trim()
            prefs[Keys.HF_IMAGE_MODEL] = updated.huggingFaceImageModel.trim()
            prefs[Keys.HF_TOKEN] = updated.huggingFaceToken.trim()
            prefs[Keys.ONLINE_FREE_IMAGE_GEN] = updated.useOnlineFreeImageGen
            prefs[Keys.MAX_PARALLEL_TASKS] = updated.maxParallelTasks.coerceIn(1, 2)
            prefs[Keys.AUTO_CLEAN_CACHE] = updated.autoCleanCacheAfterExport
            prefs[Keys.AUTO_SAVE_GALLERY] = updated.autoSaveToGallery
            prefs[Keys.WATERMARK_TEXT] = updated.defaultWatermarkText
            prefs[Keys.WATERMARK_ENABLED] = updated.defaultWatermarkEnabled
        }
    }
}
