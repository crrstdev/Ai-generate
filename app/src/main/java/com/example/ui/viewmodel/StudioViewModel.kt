package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.ai.ModelDownloadProgress
import com.example.ai.OllamaProbeResult
import com.example.data.local.ExportedVideoEntity
import com.example.data.local.ModelAssetEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SceneEntity
import com.example.data.local.StudioSettings
import com.example.data.model.AiPipelineStage
import com.example.data.model.AspectRatioOption
import com.example.data.model.BgmPreset
import com.example.data.model.ContentTemplates
import com.example.data.model.FpsOption
import com.example.data.model.OpenSourceModelCatalogItem
import com.example.data.model.ResolutionOption
import com.example.data.model.SceneTransition
import com.example.data.model.SubtitleAnimation
import com.example.data.model.SubtitleStyle
import com.example.media.TtsVoiceOption
import com.example.media.VideoExportProgress
import com.example.system.DeviceMetrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class GenerationState(
    val isRunning: Boolean = false,
    val stage: AiPipelineStage = AiPipelineStage.IDLE,
    val detailMessage: String = "",
    val createdProjectId: Long? = null,
    val error: String? = null,
)

data class ImageGenUiState(
    val isGenerating: Boolean = false,
    val lastGeneratedPath: String? = null,
    val lastSourceLabel: String = "",
    val error: String? = null,
)

data class VoiceGenUiState(
    val isSynthesizing: Boolean = false,
    val lastWavPath: String? = null,
    val waveformBars: List<Float> = List(40) { 0.14f },
    val durationMs: Long = 0L,
    val statusMessage: String = "",
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(
    application: Application,
    private val container: AppContainer,
) : AndroidViewModel(application) {

    private val repository = container.repository
    private val preferences = container.preferences
    private val telemetry = container.telemetry
    private val aiEngine = container.hybridAiEngine
    private val imageEngine = container.imageStudioEngine
    private val ttsEngine = container.ttsEngine
    private val videoRenderer = container.videoRenderer
    private val modelDownloader = container.modelDownloadManager

    val settings: StateFlow<StudioSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    val allProjects: StateFlow<List<ProjectEntity>> = repository.allProjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allExports: StateFlow<List<ExportedVideoEntity>> = repository.allExports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val modelAssets: StateFlow<List<ModelAssetEntity>> = repository.modelAssets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val modelDownloadProgress: StateFlow<Map<String, ModelDownloadProgress>> = modelDownloader.progressMap

    val ttsReady: StateFlow<Boolean> = ttsEngine.isReady
    val ttsVoices: StateFlow<List<TtsVoiceOption>> = ttsEngine.voices
    val isSpeaking: StateFlow<Boolean> = ttsEngine.isSpeaking

    private val _activeProjectId = MutableStateFlow<Long?>(null)
    val activeProjectId: StateFlow<Long?> = _activeProjectId.asStateFlow()

    val activeProject: StateFlow<ProjectEntity?> = combine(_activeProjectId, allProjects) { id, list ->
        if (id != null) list.firstOrNull { it.id == id } ?: list.firstOrNull() else list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeScenes: StateFlow<List<SceneEntity>> = activeProject
        .flatMapLatest { proj ->
            if (proj == null) flowOf(emptyList()) else repository.observeScenes(proj.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _deviceMetrics = MutableStateFlow(telemetry.snapshot())
    val deviceMetrics: StateFlow<DeviceMetrics> = _deviceMetrics.asStateFlow()

    private val _generationState = MutableStateFlow(GenerationState())
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    private val _imageGenState = MutableStateFlow(ImageGenUiState())
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    private val _voiceGenState = MutableStateFlow(VoiceGenUiState())
    val voiceGenState: StateFlow<VoiceGenUiState> = _voiceGenState.asStateFlow()

    private val _exportProgress = MutableStateFlow(VideoExportProgress())
    val exportProgress: StateFlow<VideoExportProgress> = _exportProgress.asStateFlow()

    private val _ollamaProbe = MutableStateFlow<OllamaProbeResult?>(null)
    val ollamaProbe: StateFlow<OllamaProbeResult?> = _ollamaProbe.asStateFlow()

    private val _isProbingOllama = MutableStateFlow(false)
    val isProbingOllama: StateFlow<Boolean> = _isProbingOllama.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun refreshTelemetry() {
        _deviceMetrics.value = telemetry.snapshot()
    }

    fun selectProject(projectId: Long) {
        _activeProjectId.value = projectId
    }

    fun resetGenerationState() {
        _generationState.value = GenerationState()
    }

    fun generateFullVideoProject(
        prompt: String,
        templateId: String,
        aspectRatio: AspectRatioOption,
        sceneCount: Int,
        languageCode: String,
        voiceName: String?,
        forceOfflineImages: Boolean,
        startFrameUri: Uri? = null,
        endFrameUri: Uri? = null,
        onCompleted: (Long) -> Unit,
    ) {
        if (_generationState.value.isRunning) return
        viewModelScope.launch {
            val currentSettings = settings.value
            val template = ContentTemplates.findById(templateId)

            try {
                _generationState.value = GenerationState(
                    isRunning = true,
                    stage = AiPipelineStage.GENERATING_TITLE,
                    detailMessage = "Menganalisis topik & memilih hook...",
                )

                val plan = aiEngine.generateVideoPlan(
                    prompt = prompt,
                    template = template,
                    sceneCount = sceneCount,
                    settings = currentSettings,
                    languageCode = languageCode,
                )

                _generationState.value = GenerationState(
                    isRunning = true,
                    stage = AiPipelineStage.SPLITTING_SCENES,
                    detailMessage = "Menyusun ${plan.scenes.size} scene (${plan.engineUsed})",
                )

                val project = ProjectEntity(
                    title = plan.title,
                    prompt = prompt.trim().ifBlank { template.samplePrompt },
                    templateId = template.id,
                    fullScript = plan.fullScript,
                    hookLine = plan.hookLine,
                    description = plan.description,
                    hashtags = plan.hashtags,
                    aiEngineUsed = plan.engineUsed,
                    aspectRatio = aspectRatio.name,
                    resolution = ResolutionOption.HD_720P.name,
                    fps = FpsOption.FPS_30.fps,
                    bgmPreset = template.defaultBgm.name,
                    subtitleStyle = template.defaultSubtitleStyle.name,
                    watermarkEnabled = currentSettings.defaultWatermarkEnabled,
                    watermarkText = currentSettings.defaultWatermarkText,
                )

                val initialScenes = plan.scenes.mapIndexed { index, draft ->
                    SceneEntity(
                        projectId = 0L,
                        orderIndex = index,
                        title = draft.title,
                        narrationText = draft.narration,
                        subtitleText = draft.subtitle,
                        imagePrompt = draft.imagePrompt,
                        durationMs = draft.durationMs,
                        transition = draft.transition,
                    )
                }

                val projectId = repository.createProjectWithScenes(project, initialScenes)
                _activeProjectId.value = projectId
                var savedScenes = repository.getScenes(projectId)

                // Stage 5: Generate Images sequentially or bounded by maxParallelTasks (4-8GB RAM optimization)
                _generationState.value = GenerationState(
                    isRunning = true,
                    stage = AiPipelineStage.GENERATING_IMAGES,
                    detailMessage = "Membuat ilustrasi visual (0/${savedScenes.size})...",
                )
                val semaphore = Semaphore(currentSettings.maxParallelTasks.coerceIn(1, 2))
                var completedImages = 0
                val lastIdx = savedScenes.lastIndex
                val updatedWithImages = savedScenes.mapIndexed { idx, scene ->
                    async {
                        semaphore.withPermit {
                            val imgFile = File(telemetry.projectsImagesDir(), "proj_${projectId}_scene_${scene.id}_${System.currentTimeMillis()}.png")
                            val customUri = when {
                                idx == 0 && startFrameUri != null -> startFrameUri
                                idx == lastIdx && endFrameUri != null -> endFrameUri
                                else -> null
                            }
                            if (customUri != null) {
                                val copied = copyUriToPng(customUri, imgFile)
                                if (copied) {
                                    completedImages++
                                    _generationState.value = _generationState.value.copy(
                                        detailMessage = "Keyframe kustom scene $completedImages/${savedScenes.size}",
                                    )
                                    return@withPermit scene.copy(imagePath = imgFile.absolutePath, imageSource = "Keyframe Pilihan")
                                }
                            }
                            val res = imageEngine.generateSceneImage(
                                prompt = scene.imagePrompt,
                                sceneIndex = idx,
                                template = template,
                                aspectRatio = aspectRatio,
                                outputFile = imgFile,
                                settings = currentSettings,
                                forceOffline = forceOfflineImages,
                            )
                            completedImages++
                            _generationState.value = _generationState.value.copy(
                                detailMessage = "Ilustrasi scene $completedImages/${savedScenes.size} (${res.sourceLabel})",
                            )
                            scene.copy(imagePath = res.filePath, imageSource = res.sourceLabel)
                        }
                    }
                }.awaitAll()

                updatedWithImages.forEach { repository.updateScene(it) }
                val coverPath = updatedWithImages.firstOrNull()?.imagePath
                repository.getProject(projectId)?.let {
                    repository.updateProject(it.copy(coverImagePath = coverPath))
                }

                // Stage 6: Synthesize TTS Voice Narration sequentially
                _generationState.value = GenerationState(
                    isRunning = true,
                    stage = AiPipelineStage.GENERATING_VOICE,
                    detailMessage = "Mensintesis suara narasi TTS...",
                )
                savedScenes = repository.getScenes(projectId)
                savedScenes.forEachIndexed { idx, scene ->
                    _generationState.value = _generationState.value.copy(
                        detailMessage = "Suara TTS scene ${idx + 1}/${savedScenes.size}...",
                    )
                    val audioFile = File(telemetry.projectsAudioDir(), "proj_${projectId}_scene_${scene.id}.wav")
                    val ok = ttsEngine.synthesizeToWav(
                        text = scene.narrationText,
                        outputFile = audioFile,
                        voiceName = voiceName,
                        pitch = scene.voicePitch,
                        rate = scene.voiceRate,
                    )
                    if (ok) {
                        val wavMs = ttsEngine.readWavDurationMs(audioFile)
                        val adjustedDuration = maxOf(scene.durationMs, wavMs + 450L).coerceIn(2500L, 18000L)
                        repository.updateScene(
                            scene.copy(audioPath = audioFile.absolutePath, durationMs = adjustedDuration)
                        )
                    }
                }

                // Stage 7: Subtitles & timeline ready
                _generationState.value = GenerationState(
                    isRunning = true,
                    stage = AiPipelineStage.GENERATING_SUBTITLES,
                    detailMessage = "Sinkronisasi subtitle & timeline multi-scene...",
                )

                _generationState.value = GenerationState(
                    isRunning = false,
                    stage = AiPipelineStage.COMPLETED,
                    detailMessage = "Video siap diedit & diexport!",
                    createdProjectId = projectId,
                )
                refreshTelemetry()
                onCompleted(projectId)
            } catch (e: Exception) {
                _generationState.value = GenerationState(
                    isRunning = false,
                    stage = AiPipelineStage.IDLE,
                    error = e.localizedMessage ?: "Gagal memproduksi proyek AI.",
                )
            }
        }
    }

    fun updateScene(scene: SceneEntity) {
        viewModelScope.launch { repository.updateScene(scene) }
    }

    fun moveScene(fromIndex: Int, toIndex: Int) {
        val proj = activeProject.value ?: return
        viewModelScope.launch { repository.moveScene(proj.id, fromIndex, toIndex) }
    }

    fun duplicateScene(scene: SceneEntity) {
        viewModelScope.launch {
            repository.duplicateScene(scene)
            showToast("Scene berhasil diduplikasi")
        }
    }

    fun deleteScene(scene: SceneEntity) {
        viewModelScope.launch {
            if (activeScenes.value.size <= 1) {
                showToast("Minimal harus ada 1 scene dalam proyek")
                return@launch
            }
            repository.deleteScene(scene)
            showToast("Scene dihapus")
        }
    }

    fun addNewScene() {
        val proj = activeProject.value ?: return
        val template = ContentTemplates.findById(proj.templateId)
        val aspect = runCatching { AspectRatioOption.valueOf(proj.aspectRatio) }
            .getOrDefault(AspectRatioOption.PORTRAIT_9_16)
        viewModelScope.launch {
            val nextIdx = activeScenes.value.size + 1
            val prompt = "Cinematic neon visual scene $nextIdx for ${proj.title}, ${template.visualTag}"
            val newId = repository.addScene(
                proj.id,
                SceneEntity(
                    projectId = proj.id,
                    orderIndex = nextIdx - 1,
                    title = "Scene $nextIdx",
                    narrationText = "Poin tambahan yang memperkuat narasi utama video ini.",
                    subtitleText = "Poin tambahan yang memperkuat narasi utama video ini.",
                    imagePrompt = prompt,
                    durationMs = 4500L,
                    transition = SceneTransition.KEN_BURNS.name,
                ),
            )
            val created = repository.getScenes(proj.id).firstOrNull { it.id == newId }
            if (created != null) {
                val imgFile = File(telemetry.projectsImagesDir(), "proj_${proj.id}_scene_${newId}_${System.currentTimeMillis()}.png")
                val imgRes = imageEngine.generateSceneImage(
                    prompt = created.imagePrompt,
                    sceneIndex = nextIdx,
                    template = template,
                    aspectRatio = aspect,
                    outputFile = imgFile,
                    settings = settings.value,
                    forceOffline = true,
                )
                repository.updateScene(created.copy(imagePath = imgRes.filePath, imageSource = imgRes.sourceLabel))
            }
            showToast("Scene baru ditambahkan")
        }
    }

    fun regenerateSceneImage(scene: SceneEntity, forceOffline: Boolean = false) {
        val proj = activeProject.value ?: return
        val template = ContentTemplates.findById(proj.templateId)
        val aspect = runCatching { AspectRatioOption.valueOf(proj.aspectRatio) }
            .getOrDefault(AspectRatioOption.PORTRAIT_9_16)
        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState(isGenerating = true)
            val imgFile = File(telemetry.projectsImagesDir(), "proj_${proj.id}_scene_${scene.id}_${System.currentTimeMillis()}.png")
            val res = imageEngine.generateSceneImage(
                prompt = scene.imagePrompt,
                sceneIndex = scene.orderIndex,
                template = template,
                aspectRatio = aspect,
                outputFile = imgFile,
                settings = settings.value,
                forceOffline = forceOffline,
            )
            repository.updateScene(scene.copy(imagePath = res.filePath, imageSource = res.sourceLabel))
            if (scene.orderIndex == 0) {
                repository.updateProject(proj.copy(coverImagePath = res.filePath))
            }
            _imageGenState.value = ImageGenUiState(
                isGenerating = false,
                lastGeneratedPath = res.filePath,
                lastSourceLabel = res.sourceLabel,
            )
            showToast("Gambar diperbarui (${res.sourceLabel})")
        }
    }

    private suspend fun copyUriToPng(uri: Uri, dest: File): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            dest.parentFile?.mkdirs()
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                val bmp = BitmapFactory.decodeStream(input) ?: return@runCatching false
                FileOutputStream(dest).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
                }
                bmp.recycle()
                true
            } ?: false
        }.getOrDefault(false)
    }

    fun assignPhotoPickerImageToScene(scene: SceneEntity, uri: Uri) {
        viewModelScope.launch {
            val dest = File(telemetry.projectsImagesDir(), "picked_${scene.projectId}_${scene.id}_${System.currentTimeMillis()}.png")
            val ok = copyUriToPng(uri, dest)
            val savedFile = if (ok) dest else null
            if (savedFile != null) {
                repository.updateScene(scene.copy(imagePath = savedFile.absolutePath, imageSource = "Galeri Pengguna"))
                if (scene.orderIndex == 0) {
                    activeProject.value?.let { repository.updateProject(it.copy(coverImagePath = savedFile.absolutePath)) }
                }
                _imageGenState.value = _imageGenState.value.copy(
                    lastGeneratedPath = savedFile.absolutePath,
                    lastSourceLabel = "Galeri Pengguna",
                )
                showToast("Gambar galeri diterapkan ke ${scene.title}")
            } else {
                showToast("Gagal membaca gambar dari galeri")
            }
        }
    }

    fun generateStandaloneImage(
        prompt: String,
        templateId: String,
        aspectRatio: AspectRatioOption,
        forceOffline: Boolean,
        targetSceneId: Long? = null,
    ) {
        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState(isGenerating = true)
            val template = ContentTemplates.findById(templateId)
            val outFile = File(telemetry.projectsImagesDir(), "gen_${System.currentTimeMillis()}.png")
            val res = imageEngine.generateSceneImage(
                prompt = prompt.ifBlank { template.visualTag },
                sceneIndex = (System.currentTimeMillis() % 10).toInt(),
                template = template,
                aspectRatio = aspectRatio,
                outputFile = outFile,
                settings = settings.value,
                forceOffline = forceOffline,
            )
            if (targetSceneId != null) {
                val match = activeScenes.value.firstOrNull { it.id == targetSceneId }
                if (match != null) {
                    repository.updateScene(
                        match.copy(
                            imagePrompt = prompt.ifBlank { match.imagePrompt },
                            imagePath = res.filePath,
                            imageSource = res.sourceLabel,
                        )
                    )
                }
            }
            _imageGenState.value = ImageGenUiState(
                isGenerating = false,
                lastGeneratedPath = res.filePath,
                lastSourceLabel = res.sourceLabel,
            )
        }
    }

    fun speakPreview(text: String, voiceName: String?, pitch: Float, rate: Float) {
        ttsEngine.speakPreview(text, voiceName, pitch, rate)
    }

    fun stopSpeaking() {
        ttsEngine.stopSpeaking()
    }

    fun synthesizeVoiceForText(
        text: String,
        voiceName: String?,
        pitch: Float,
        rate: Float,
        targetScene: SceneEntity? = null,
    ) {
        if (text.isBlank()) {
            showToast("Teks narasi tidak boleh kosong")
            return
        }
        viewModelScope.launch {
            _voiceGenState.value = _voiceGenState.value.copy(isSynthesizing = true, statusMessage = "Mensintesis audio WAV...")
            val targetFile = if (targetScene != null) {
                File(telemetry.projectsAudioDir(), "proj_${targetScene.projectId}_scene_${targetScene.id}_${System.currentTimeMillis()}.wav")
            } else {
                File(telemetry.projectsAudioDir(), "voice_preview_${System.currentTimeMillis()}.wav")
            }
            val ok = ttsEngine.synthesizeToWav(text, targetFile, voiceName, pitch, rate)
            if (ok) {
                val bars = withContext(Dispatchers.IO) { ttsEngine.extractWaveformBars(targetFile, 40) }
                val dur = ttsEngine.readWavDurationMs(targetFile)
                if (targetScene != null) {
                    val newDur = maxOf(targetScene.durationMs, dur + 450L).coerceIn(2500L, 18000L)
                    repository.updateScene(
                        targetScene.copy(
                            narrationText = text,
                            audioPath = targetFile.absolutePath,
                            durationMs = newDur,
                            voicePitch = pitch,
                            voiceRate = rate,
                        )
                    )
                }
                _voiceGenState.value = VoiceGenUiState(
                    isSynthesizing = false,
                    lastWavPath = targetFile.absolutePath,
                    waveformBars = bars,
                    durationMs = dur,
                    statusMessage = "Audio siap (${String.format("%.1f", dur / 1000f)} dtk)",
                )
            } else {
                _voiceGenState.value = _voiceGenState.value.copy(
                    isSynthesizing = false,
                    statusMessage = "TTS belum siap atau bahasa belum terpasang di perangkat.",
                )
            }
        }
    }

    fun updateProjectSettings(transform: (ProjectEntity) -> ProjectEntity) {
        val current = activeProject.value ?: return
        viewModelScope.launch {
            repository.updateProject(transform(current))
        }
    }

    fun exportActiveProjectToMp4() {
        val project = activeProject.value ?: run {
            showToast("Pilih atau buat proyek terlebih dahulu")
            return
        }
        val scenes = activeScenes.value
        if (scenes.isEmpty()) {
            showToast("Storyboard kosong")
            return
        }
        if (_exportProgress.value.isExporting) return

        viewModelScope.launch {
            val prefs = settings.value
            _exportProgress.value = VideoExportProgress(
                isExporting = true,
                progress = 0.04f,
                stageLabel = "Memulai pipeline Media3...",
            )

            val res = videoRenderer.exportProjectToMp4(
                project = project,
                scenes = scenes,
                autoSaveToGallery = prefs.autoSaveToGallery,
                autoCleanCache = prefs.autoCleanCacheAfterExport,
                onProgress = { pct, label ->
                    _exportProgress.value = VideoExportProgress(
                        isExporting = true,
                        progress = pct,
                        stageLabel = label,
                    )
                },
            )

            res.onSuccess { (file, galleryUri) ->
                val totalDur = scenes.sumOf { it.durationMs }
                repository.recordExport(
                    ExportedVideoEntity(
                        projectId = project.id,
                        title = project.title,
                        filePath = file.absolutePath,
                        mediaStoreUri = galleryUri,
                        aspectRatio = project.aspectRatio,
                        resolution = project.resolution,
                        fps = project.fps,
                        durationMs = totalDur,
                        fileSizeBytes = file.length(),
                    )
                )
                repository.updateProject(project.copy(lastExportPath = file.absolutePath))
                refreshTelemetry()
                _exportProgress.value = VideoExportProgress(
                    isExporting = false,
                    progress = 1f,
                    stageLabel = "Export MP4 berhasil!",
                    outputFilePath = file.absolutePath,
                    mediaStoreUri = galleryUri,
                )
            }.onFailure { err ->
                _exportProgress.value = VideoExportProgress(
                    isExporting = false,
                    progress = 0f,
                    stageLabel = "",
                    error = err.localizedMessage ?: "Gagal merender video MP4",
                )
            }
        }
    }

    fun cancelExport() {
        videoRenderer.cancelExport()
        _exportProgress.value = VideoExportProgress()
    }

    fun clearExportBanner() {
        _exportProgress.value = VideoExportProgress()
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            if (_activeProjectId.value == projectId) {
                _activeProjectId.value = null
            }
            refreshTelemetry()
            showToast("Proyek dihapus")
        }
    }

    fun duplicateProject(project: ProjectEntity) {
        viewModelScope.launch {
            val scenes = repository.getScenes(project.id)
            val newProj = project.copy(
                id = 0,
                title = "${project.title} (Salinan)",
                lastExportPath = null,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
            )
            val newScenes = scenes.map { it.copy(id = 0, projectId = 0) }
            val newId = repository.createProjectWithScenes(newProj, newScenes)
            _activeProjectId.value = newId
            showToast("Proyek diduplikasi")
        }
    }

    fun deleteExport(export: ExportedVideoEntity) {
        viewModelScope.launch {
            repository.deleteExport(export)
            refreshTelemetry()
            showToast("Video export dihapus")
        }
    }

    fun probeOllama(url: String) {
        viewModelScope.launch {
            _isProbingOllama.value = true
            val result = aiEngine.probeOllama(url)
            _ollamaProbe.value = result
            if (result.reachable && result.models.isNotEmpty()) {
                preferences.updateSettings {
                    it.copy(ollamaUrl = url.trim(), ollamaModel = result.models.first())
                }
            }
            _isProbingOllama.value = false
        }
    }

    fun updateAppSettings(transform: (StudioSettings) -> StudioSettings) {
        viewModelScope.launch {
            preferences.updateSettings(transform)
        }
    }

    fun downloadModel(item: OpenSourceModelCatalogItem) {
        viewModelScope.launch {
            val res = modelDownloader.downloadModel(item)
            res.onSuccess {
                refreshTelemetry()
                showToast("${item.displayName} siap digunakan")
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "Unduhan gagal")
            }
        }
    }

    fun cancelModelDownload(modelId: String) {
        modelDownloader.cancelDownload(modelId)
    }

    fun deleteModel(item: OpenSourceModelCatalogItem) {
        viewModelScope.launch {
            modelDownloader.deleteModel(item)
            refreshTelemetry()
            showToast("Model lokal dihapus")
        }
    }

    fun clearCacheNow() {
        viewModelScope.launch(Dispatchers.IO) {
            val freed = telemetry.clearTemporaryCache()
            refreshTelemetry()
            val mb = freed / (1024f * 1024f)
            showToast("Cache dibersihkan (${String.format("%.1f", mb)} MB)")
        }
    }

    class Factory(
        private val application: Application,
        private val container: AppContainer,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudioViewModel(application, container) as T
        }
    }
}
