package com.example

import android.app.Application
import com.example.ai.HybridAiEngine
import com.example.ai.ImageStudioEngine
import com.example.ai.ModelDownloadManager
import com.example.data.local.InfokuDatabase
import com.example.data.local.StudioPreferences
import com.example.data.repository.ProjectRepository
import com.example.media.Media3VideoRenderer
import com.example.media.TtsVoiceEngine
import com.example.system.DeviceTelemetry
import okhttp3.OkHttpClient

class AppContainer(application: Application) {
    val httpClient: OkHttpClient by lazy { OkHttpClient.Builder().build() }
    val database: InfokuDatabase by lazy { InfokuDatabase.build(application) }
    val repository: ProjectRepository by lazy { ProjectRepository(database.studioDao()) }
    val preferences: StudioPreferences by lazy { StudioPreferences(application) }
    val telemetry: DeviceTelemetry by lazy { DeviceTelemetry(application) }
    val hybridAiEngine: HybridAiEngine by lazy { HybridAiEngine(httpClient) }
    val imageStudioEngine: ImageStudioEngine by lazy { ImageStudioEngine(httpClient) }
    val ttsEngine: TtsVoiceEngine by lazy { TtsVoiceEngine(application) }
    val videoRenderer: Media3VideoRenderer by lazy {
        Media3VideoRenderer(application, telemetry, imageStudioEngine)
    }
    val modelDownloadManager: ModelDownloadManager by lazy {
        ModelDownloadManager(httpClient, repository, telemetry)
    }
}

class InfokuApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTerminate() {
        super.onTerminate()
        container.ttsEngine.shutdown()
    }
}
