package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface StudioRoute {
    @Serializable
    data object Splash : StudioRoute

    @Serializable
    data object Dashboard : StudioRoute

    @Serializable
    data class PromptGenerator(val templateId: String? = null) : StudioRoute

    @Serializable
    data class StoryboardEditor(val projectId: Long? = null) : StudioRoute

    @Serializable
    data class ImageGenerator(val projectId: Long? = null, val sceneId: Long? = null) : StudioRoute

    @Serializable
    data class VideoEditor(val projectId: Long? = null) : StudioRoute

    @Serializable
    data class VoiceGenerator(val projectId: Long? = null, val sceneId: Long? = null) : StudioRoute

    @Serializable
    data object ProjectLibrary : StudioRoute

    @Serializable
    data object AiModels : StudioRoute

    @Serializable
    data object Settings : StudioRoute
}
