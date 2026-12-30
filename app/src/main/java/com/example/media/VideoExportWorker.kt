package com.example.media

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.InfokuApplication
import kotlinx.coroutines.flow.Flow

class VideoExportWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val projectId = inputData.getLong(KEY_PROJECT_ID, -1L)
        if (projectId <= 0L) return Result.failure()

        val app = applicationContext as? InfokuApplication ?: return Result.failure()
        val container = app.container
        val project = container.repository.getProject(projectId) ?: return Result.failure()
        val scenes = container.repository.getScenes(projectId)
        if (scenes.isEmpty()) return Result.failure()

        val exportRes = container.videoRenderer.exportProjectToMp4(
            project = project,
            scenes = scenes,
            autoSaveToGallery = true,
            autoCleanCache = true,
            onProgress = { pct, label ->
                setProgressAsync(
                    workDataOf(
                        KEY_PROGRESS to pct,
                        KEY_STAGE to label,
                    )
                )
            },
        )

        return exportRes.fold(
            onSuccess = { (file, galleryUri) ->
                Result.success(
                    workDataOf(
                        KEY_OUTPUT_PATH to file.absolutePath,
                        KEY_GALLERY_URI to (galleryUri ?: ""),
                    )
                )
            },
            onFailure = { err ->
                Result.failure(
                    Data.Builder()
                        .putString(KEY_ERROR, err.localizedMessage ?: "Gagal render")
                        .build()
                )
            },
        )
    }

    companion object {
        const val KEY_PROJECT_ID = "project_id"
        const val KEY_PROGRESS = "progress"
        const val KEY_STAGE = "stage"
        const val KEY_OUTPUT_PATH = "output_path"
        const val KEY_GALLERY_URI = "gallery_uri"
        const val KEY_ERROR = "error"

        fun enqueue(context: Context, projectId: Long): Flow<androidx.work.WorkInfo?> {
            val req = OneTimeWorkRequestBuilder<VideoExportWorker>()
                .setInputData(workDataOf(KEY_PROJECT_ID to projectId))
                .addTag("export_proj_$projectId")
                .build()
            val wm = WorkManager.getInstance(context)
            wm.enqueue(req)
            return wm.getWorkInfoByIdFlow(req.id)
        }
    }
}
