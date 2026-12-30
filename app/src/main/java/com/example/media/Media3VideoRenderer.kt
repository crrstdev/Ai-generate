package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.ai.ImageStudioEngine
import com.example.data.local.ProjectEntity
import com.example.data.local.SceneEntity
import com.example.data.model.AspectRatioOption
import com.example.data.model.BgmPreset
import com.example.data.model.ContentTemplates
import com.example.data.model.ResolutionOption
import com.example.data.model.SceneTransition
import com.example.data.model.SubtitleStyle
import com.example.system.DeviceTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import kotlin.coroutines.resume
import kotlin.math.sin

data class VideoExportProgress(
    val isExporting: Boolean = false,
    val progress: Float = 0f,
    val stageLabel: String = "",
    val outputFilePath: String? = null,
    val mediaStoreUri: String? = null,
    val error: String? = null,
)

class Media3VideoRenderer(
    private val context: Context,
    private val telemetry: DeviceTelemetry,
    private val imageEngine: ImageStudioEngine,
) {
    private var activeTransformer: Transformer? = null

    @OptIn(UnstableApi::class)
    suspend fun exportProjectToMp4(
        project: ProjectEntity,
        scenes: List<SceneEntity>,
        autoSaveToGallery: Boolean,
        autoCleanCache: Boolean,
        onProgress: (Float, String) -> Unit,
    ): Result<Pair<File, String?>> {
        if (scenes.isEmpty()) {
            return Result.failure(IllegalStateException("Storyboard kosong. Tambahkan minimal 1 scene."))
        }

        val aspect = runCatching { AspectRatioOption.valueOf(project.aspectRatio) }
            .getOrDefault(AspectRatioOption.PORTRAIT_9_16)
        val resolution = runCatching { ResolutionOption.valueOf(project.resolution) }
            .getOrDefault(ResolutionOption.HD_720P)
        val fps = project.fps.coerceIn(24, 30)
        val subtitleStyle = runCatching { SubtitleStyle.valueOf(project.subtitleStyle) }
            .getOrDefault(SubtitleStyle.NEON_CYBER)
        val bgmPreset = runCatching { BgmPreset.valueOf(project.bgmPreset) }
            .getOrDefault(BgmPreset.CYBER_PULSE)

        val (outWidth, outHeight) = when (resolution) {
            ResolutionOption.HD_720P -> aspect.width720 to aspect.height720
            ResolutionOption.FHD_1080P -> aspect.width1080 to aspect.height1080
        }

        val template = ContentTemplates.findById(project.templateId)
        val renderTempDir = File(telemetry.tempRenderDir(), "job_${project.id}_${System.currentTimeMillis()}")
        renderTempDir.mkdirs()

        return try {
            onProgress(0.08f, "Menyiapkan aset visual tiap scene...")
            val preparedScenes = withContext(Dispatchers.IO) {
                scenes.mapIndexed { idx, scene ->
                    val existingFile = scene.imagePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0 }
                    val sourceFile = if (existingFile != null) {
                        existingFile
                    } else {
                        val fallbackFile = File(renderTempDir, "fallback_${idx}.png")
                        val bmp = imageEngine.renderProceduralStudioArtwork(
                            prompt = scene.imagePrompt,
                            sceneIndex = idx,
                            template = template,
                            width = outWidth,
                            height = outHeight,
                        )
                        fallbackFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
                        bmp.recycle()
                        fallbackFile
                    }
                    // Pre-bake styled image matching target aspect ratio so memory stays tight on 4-8GB RAM
                    val bakedFrame = File(renderTempDir, "scene_frame_${idx}.png")
                    bakeSceneFrame(
                        srcFile = sourceFile,
                        outFile = bakedFrame,
                        targetW = outWidth,
                        targetH = outHeight,
                    )
                    scene to bakedFrame
                }
            }

            onProgress(0.22f, "Mencampur narasi suara & musik latar...")
            val mixedWav = File(renderTempDir, "mixed_audio.wav")
            ProceduralBgmGenerator.mixTimelineAudio(
                context = context,
                scenes = scenes,
                bgmPreset = bgmPreset,
                customBgmUri = project.customBgmUri,
                narrationVolume = project.narrationVolume,
                bgmVolume = project.bgmVolume,
                outputWav = mixedWav,
            )

            onProgress(0.35f, "Merangkai komposisi Media3 Transformer ($outWidth×$outHeight @ ${fps}FPS)...")
            val videoItems = preparedScenes.map { (scene, frameFile) ->
                val transition = runCatching { SceneTransition.valueOf(scene.transition) }
                    .getOrDefault(SceneTransition.KEN_BURNS)
                val durationUs = (scene.durationMs.coerceIn(2000L, 20000L)) * 1000L

                val motionEffect = buildMotionTransformation(transition, durationUs)
                val overlayBmp = renderOverlayBitmap(
                    width = outWidth,
                    height = outHeight,
                    subtitle = scene.subtitleText.ifBlank { scene.narrationText },
                    style = subtitleStyle,
                    watermarkText = if (project.watermarkEnabled) project.watermarkText else null,
                )
                val overlayEffect = OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(overlayBmp)))
                val presentation = Presentation.createForWidthAndHeight(
                    outWidth,
                    outHeight,
                    Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP,
                )

                val mediaItem = MediaItem.Builder()
                    .setUri(Uri.fromFile(frameFile))
                    .setImageDurationMs(scene.durationMs.coerceIn(2000L, 20000L))
                    .build()

                EditedMediaItem.Builder(mediaItem)
                    .setFrameRate(fps)
                    .setEffects(Effects(emptyList(), listOf(presentation, motionEffect, overlayEffect)))
                    .build()
            }

            val videoSequence = EditedMediaItemSequence.withVideoFrom(videoItems)
            val audioMediaItem = MediaItem.fromUri(Uri.fromFile(mixedWav))
            val audioEdited = EditedMediaItem.Builder(audioMediaItem).build()
            val audioSequence = EditedMediaItemSequence.withAudioFrom(listOf(audioEdited))

            val composition = Composition.Builder(videoSequence, audioSequence).build()

            val safeTitle = project.title.lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .take(28)
                .ifBlank { "infoku_video" }
            val outputFile = File(telemetry.exportsDir(), "${safeTitle}_${System.currentTimeMillis()}.mp4")
            if (outputFile.exists()) outputFile.delete()

            val transformResult = runMedia3Transformer(
                composition = composition,
                outputPath = outputFile.absolutePath,
                onProgress = { pct ->
                    val scaled = 0.38f + (pct * 0.56f)
                    onProgress(scaled.coerceIn(0.38f, 0.95f), "Rendering MP4 (${(pct * 100).toInt()}%)...")
                },
            )

            if (transformResult.isFailure) {
                return Result.failure(transformResult.exceptionOrNull() ?: IllegalStateException("Gagal render MP4"))
            }

            var galleryUri: String? = null
            if (autoSaveToGallery && outputFile.exists()) {
                onProgress(0.97f, "Menyimpan ke Galeri Movies/InfokuAI...")
                galleryUri = withContext(Dispatchers.IO) {
                    saveMp4ToMediaStore(outputFile, "${safeTitle}.mp4")
                }
            }

            onProgress(1.0f, "Export MP4 selesai!")
            Result.success(outputFile to galleryUri)
        } finally {
            withContext(Dispatchers.IO) {
                renderTempDir.deleteRecursively()
                if (autoCleanCache) {
                    telemetry.clearTemporaryCache()
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun runMedia3Transformer(
        composition: Composition,
        outputPath: String,
        onProgress: (Float) -> Unit,
    ): Result<Unit> = withContext(Dispatchers.Main) {
        val mainHandler = Handler(Looper.getMainLooper())
        val progressHolder = ProgressHolder()
        var pollRunnable: Runnable? = null

        suspendCancellableCoroutine { cont ->
            val listener = object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    pollRunnable?.let { mainHandler.removeCallbacks(it) }
                    activeTransformer = null
                    if (cont.isActive) cont.resume(Result.success(Unit))
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException,
                ) {
                    pollRunnable?.let { mainHandler.removeCallbacks(it) }
                    activeTransformer = null
                    if (cont.isActive) cont.resume(Result.failure(exportException))
                }
            }

            val transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(listener)
                .build()

            activeTransformer = transformer
            transformer.start(composition, outputPath)

            val runnable = object : Runnable {
                override fun run() {
                    val state = transformer.getProgress(progressHolder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress((progressHolder.progress / 100f).coerceIn(0f, 1f))
                    }
                    if (cont.isActive && state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                        mainHandler.postDelayed(this, 250L)
                    }
                }
            }
            pollRunnable = runnable
            mainHandler.postDelayed(runnable, 250L)

            cont.invokeOnCancellation {
                pollRunnable?.let { mainHandler.removeCallbacks(it) }
                runCatching { transformer.cancel() }
                activeTransformer = null
            }
        }
    }

    fun cancelExport() {
        Handler(Looper.getMainLooper()).post {
            runCatching { activeTransformer?.cancel() }
            activeTransformer = null
        }
    }

    @OptIn(UnstableApi::class)
    private fun buildMotionTransformation(
        transition: SceneTransition,
        durationUs: Long,
    ): MatrixTransformation {
        val safeDur = durationUs.coerceAtLeast(1_000_000L).toFloat()
        return MatrixTransformation { presentationTimeUs ->
            val p = (presentationTimeUs.toFloat() / safeDur).coerceIn(0f, 1f)
            val matrix = Matrix()
            when (transition) {
                SceneTransition.ZOOM_IN -> {
                    val s = 1.0f + 0.14f * p
                    matrix.postScale(s, s)
                }
                SceneTransition.ZOOM_OUT -> {
                    val s = 1.15f - 0.15f * p
                    matrix.postScale(s, s)
                }
                SceneTransition.PAN_LEFT -> {
                    matrix.postScale(1.14f, 1.14f)
                    matrix.postTranslate(0.06f - 0.12f * p, 0f)
                }
                SceneTransition.PAN_RIGHT -> {
                    matrix.postScale(1.14f, 1.14f)
                    matrix.postTranslate(-0.06f + 0.12f * p, 0f)
                }
                SceneTransition.KEN_BURNS -> {
                    val s = 1.04f + 0.12f * p
                    matrix.postScale(s, s)
                    matrix.postTranslate(-0.03f + 0.06f * p, 0.02f - 0.04f * p)
                }
                SceneTransition.FADE_IN -> {
                    val s = 1.08f - 0.08f * p
                    matrix.postScale(s, s)
                }
                SceneTransition.PULSE -> {
                    val s = 1.04f + 0.05f * sin(p * Math.PI * 2.0).toFloat()
                    matrix.postScale(s, s)
                }
            }
            matrix
        }
    }

    private fun bakeSceneFrame(
        srcFile: File,
        outFile: File,
        targetW: Int,
        targetH: Int,
    ) {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(srcFile.absolutePath, opts)
        val inSample = calculateInSampleSize(opts.outWidth, opts.outHeight, targetW, targetH)
        val decoded = BitmapFactory.decodeFile(
            srcFile.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = inSample },
        ) ?: return

        val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.rgb(7, 7, 13))

        val scale = maxOf(
            targetW.toFloat() / decoded.width.toFloat(),
            targetH.toFloat() / decoded.height.toFloat(),
        )
        val drawW = decoded.width * scale
        val drawH = decoded.height * scale
        val left = (targetW - drawW) / 2f
        val top = (targetH - drawH) / 2f
        val dst = RectF(left, top, left + drawW, top + drawH)
        canvas.drawBitmap(decoded, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))

        decoded.recycle()
        outFile.outputStream().use { output.compress(Bitmap.CompressFormat.PNG, 92, it) }
        output.recycle()
    }

    private fun renderOverlayBitmap(
        width: Int,
        height: Int,
        subtitle: String,
        style: SubtitleStyle,
        watermarkText: String?,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Optional watermark top-right
        if (!watermarkText.isNullOrBlank()) {
            val wmSize = (width * 0.028f).coerceIn(18f, 34f)
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(185, 248, 249, 255)
                textSize = wmSize
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setShadowLayer(4f, 0f, 2f, Color.argb(180, 0, 0, 0))
            }
            val bounds = Rect()
            wmPaint.getTextBounds(watermarkText, 0, watermarkText.length, bounds)
            val padX = width * 0.045f
            val padY = height * 0.045f
            val pillRect = RectF(
                width - bounds.width() - padX - 24f,
                padY,
                width - padX + 12f,
                padY + bounds.height() + 22f,
            )
            val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(120, 12, 12, 24)
            }
            canvas.drawRoundRect(pillRect, 14f, 14f, pillBg)
            canvas.drawText(
                watermarkText,
                pillRect.left + 16f,
                pillRect.bottom - 10f,
                wmPaint,
            )
        }

        // Subtitle lower-third card
        val cleanSub = subtitle.trim().take(160)
        if (cleanSub.isNotEmpty()) {
            val fontSize = (width * 0.044f).coerceIn(24f, 52f)
            val textColor = when (style) {
                SubtitleStyle.VIRAL_YELLOW -> Color.rgb(255, 224, 51)
                SubtitleStyle.NEON_CYBER -> Color.rgb(0, 210, 255)
                SubtitleStyle.MINIMAL_WHITE -> Color.WHITE
                SubtitleStyle.NEWS_TICKER -> Color.WHITE
            }
            val bgColor = when (style) {
                SubtitleStyle.NEWS_TICKER -> Color.argb(225, 110, 24, 185)
                SubtitleStyle.NEON_CYBER -> Color.argb(200, 10, 12, 26)
                else -> Color.argb(185, 8, 8, 16)
            }

            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = fontSize
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setShadowLayer(6f, 0f, 3f, Color.BLACK)
            }
            val maxTextW = (width * 0.84f).toInt()
            val layout = StaticLayout.Builder.obtain(cleanSub, 0, cleanSub.length, tp, maxTextW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(6f, 1.0f)
                .build()

            val boxW = maxTextW + 44f
            val boxH = layout.height + 34f
            val boxLeft = (width - boxW) / 2f
            val boxTop = height * 0.82f - boxH / 2f
            val boxRect = RectF(boxLeft, boxTop, boxLeft + boxW, boxTop + boxH)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
            canvas.drawRoundRect(boxRect, 20f, 20f, bgPaint)

            if (style == SubtitleStyle.NEON_CYBER) {
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 3f
                    shader = LinearGradient(
                        boxRect.left, boxRect.top, boxRect.right, boxRect.bottom,
                        Color.rgb(157, 78, 221), Color.rgb(0, 210, 255),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRoundRect(boxRect, 20f, 20f, borderPaint)
            }

            canvas.save()
            canvas.translate((width - maxTextW) / 2f, boxTop + 17f)
            layout.draw(canvas)
            canvas.restore()
        }

        return bmp
    }

    private fun saveMp4ToMediaStore(sourceFile: File, displayName: String): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/InfokuAI")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri.toString()
        }.getOrNull()
    }

    private fun calculateInSampleSize(rawW: Int, rawH: Int, reqW: Int, reqH: Int): Int {
        var inSample = 1
        if (rawH > reqH || rawW > reqW) {
            val halfH = rawH / 2
            val halfW = rawW / 2
            while (halfH / inSample >= reqH && halfW / inSample >= reqW) {
                inSample *= 2
            }
        }
        return inSample
    }
}
