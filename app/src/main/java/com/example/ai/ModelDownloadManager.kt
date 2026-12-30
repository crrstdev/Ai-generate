package com.example.ai

import com.example.data.local.ModelAssetEntity
import com.example.data.model.OpenSourceModelCatalogItem
import com.example.data.repository.ProjectRepository
import com.example.system.DeviceTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ModelDownloadProgress(
    val modelId: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val isDownloading: Boolean,
    val error: String? = null,
)

class ModelDownloadManager(
    private val httpClient: OkHttpClient,
    private val repository: ProjectRepository,
    private val telemetry: DeviceTelemetry,
) {
    private val downloadClient = httpClient.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val activeCalls = ConcurrentHashMap<String, Call>()

    private val _progressMap = MutableStateFlow<Map<String, ModelDownloadProgress>>(emptyMap())
    val progressMap: StateFlow<Map<String, ModelDownloadProgress>> = _progressMap.asStateFlow()

    suspend fun downloadModel(item: OpenSourceModelCatalogItem): Result<File> = withContext(Dispatchers.IO) {
        val metrics = telemetry.snapshot()
        val requiredMb = (item.sizeBytes / (1024L * 1024L)) + 150L
        if (metrics.freeStorageMb < requiredMb) {
            val msg = "Penyimpanan tersisa ${metrics.freeStorageMb} MB, butuh minimal $requiredMb MB."
            updateProgress(item.id, 0L, item.sizeBytes, false, msg)
            repository.upsertModelAsset(
                ModelAssetEntity(
                    modelId = item.id,
                    displayName = item.displayName,
                    fileName = item.fileName,
                    localPath = null,
                    totalBytes = item.sizeBytes,
                    downloadedBytes = 0L,
                    status = "ERROR",
                )
            )
            return@withContext Result.failure(IllegalStateException(msg))
        }

        val targetFile = File(telemetry.modelsDir(), item.fileName)
        val partFile = File(telemetry.modelsDir(), "${item.fileName}.part")

        updateProgress(item.id, 0L, item.sizeBytes, true, null)
        repository.upsertModelAsset(
            ModelAssetEntity(
                modelId = item.id,
                displayName = item.displayName,
                fileName = item.fileName,
                localPath = null,
                totalBytes = item.sizeBytes,
                downloadedBytes = 0L,
                status = "DOWNLOADING",
            )
        )

        return@withContext runCatching {
            val request = Request.Builder().url(item.downloadUrl).get().build()
            val call = downloadClient.newCall(request)
            activeCalls[item.id] = call

            call.execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Gagal mengunduh (HTTP ${response.code})")
                }
                val body = response.body ?: throw IllegalStateException("Respons kosong dari Hugging Face")
                val total = body.contentLength().takeIf { it > 0 } ?: item.sizeBytes
                var downloaded = 0L
                val buffer = ByteArray(32 * 1024)
                var lastEmit = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit > 250L) {
                                lastEmit = now
                                updateProgress(item.id, downloaded, total, true, null)
                            }
                        }
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                partFile.renameTo(targetFile)

                updateProgress(item.id, downloaded, total, false, null)
                repository.upsertModelAsset(
                    ModelAssetEntity(
                        modelId = item.id,
                        displayName = item.displayName,
                        fileName = item.fileName,
                        localPath = targetFile.absolutePath,
                        totalBytes = total,
                        downloadedBytes = downloaded,
                        status = "READY",
                    )
                )
                targetFile
            }
        }.onFailure { err ->
            partFile.delete()
            val msg = err.localizedMessage ?: "Unduhan dibatalkan"
            updateProgress(item.id, 0L, item.sizeBytes, false, msg)
            repository.upsertModelAsset(
                ModelAssetEntity(
                    modelId = item.id,
                    displayName = item.displayName,
                    fileName = item.fileName,
                    localPath = null,
                    totalBytes = item.sizeBytes,
                    downloadedBytes = 0L,
                    status = "ERROR",
                )
            )
        }.also {
            activeCalls.remove(item.id)
        }
    }

    fun cancelDownload(modelId: String) {
        activeCalls[modelId]?.cancel()
        activeCalls.remove(modelId)
    }

    suspend fun deleteModel(item: OpenSourceModelCatalogItem) = withContext(Dispatchers.IO) {
        cancelDownload(item.id)
        File(telemetry.modelsDir(), item.fileName).delete()
        File(telemetry.modelsDir(), "${item.fileName}.part").delete()
        repository.deleteModelAsset(item.id)
        _progressMap.value = _progressMap.value - item.id
    }

    private fun updateProgress(
        modelId: String,
        downloaded: Long,
        total: Long,
        downloading: Boolean,
        error: String?,
    ) {
        _progressMap.value = _progressMap.value + (
            modelId to ModelDownloadProgress(modelId, downloaded, total, downloading, error)
        )
    }
}
