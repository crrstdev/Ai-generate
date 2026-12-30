package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.data.local.StudioSettings
import com.example.data.model.AspectRatioOption
import com.example.data.model.ContentTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class GeneratedImageResult(
    val filePath: String,
    val sourceLabel: String,
)

class ImageStudioEngine(private val httpClient: OkHttpClient) {

    private val imgClient: OkHttpClient by lazy {
        httpClient.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    suspend fun generateSceneImage(
        prompt: String,
        sceneIndex: Int,
        template: ContentTemplate,
        aspectRatio: AspectRatioOption,
        outputFile: File,
        settings: StudioSettings,
        forceOffline: Boolean = false,
    ): GeneratedImageResult = withContext(Dispatchers.IO) {
        val (w, h) = when (aspectRatio) {
            AspectRatioOption.PORTRAIT_9_16 -> 720 to 1280
            AspectRatioOption.LANDSCAPE_16_9 -> 1280 to 720
            AspectRatioOption.SQUARE_1_1 -> 720 to 720
        }

        if (!forceOffline && settings.useOnlineFreeImageGen) {
            if (settings.huggingFaceToken.isNotBlank()) {
                val hfBitmap = tryHuggingFaceImage(prompt, settings)
                if (hfBitmap != null) {
                    saveScaledBitmap(hfBitmap, w, h, outputFile)
                    hfBitmap.recycle()
                    return@withContext GeneratedImageResult(outputFile.absolutePath, "Hugging Face Open-Source")
                }
            }

            val freeEndpointBitmap = tryPollinationsImage(prompt, w, h, sceneIndex)
            if (freeEndpointBitmap != null) {
                saveScaledBitmap(freeEndpointBitmap, w, h, outputFile)
                freeEndpointBitmap.recycle()
                return@withContext GeneratedImageResult(outputFile.absolutePath, "Open FLUX Free")
            }
        }

        val procedural = renderProceduralStudioArtwork(
            prompt = prompt,
            sceneIndex = sceneIndex,
            template = template,
            width = w,
            height = h,
        )
        saveBitmapPng(procedural, outputFile)
        procedural.recycle()
        GeneratedImageResult(outputFile.absolutePath, "Studio Grafis Lokal (Offline)")
    }

    private fun tryHuggingFaceImage(prompt: String, settings: StudioSettings): Bitmap? {
        return runCatching {
            val model = settings.huggingFaceImageModel.ifBlank { "black-forest-labs/FLUX.1-schnell" }
            val json = JSONObject().put("inputs", prompt).toString()
            val req = Request.Builder()
                .url("https://router.huggingface.co/hf-inference/models/$model")
                .addHeader("Authorization", "Bearer ${settings.huggingFaceToken}")
                .post(json.toRequestBody("application/json".toMediaType()))
                .build()
            imgClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
    }

    private fun tryPollinationsImage(prompt: String, width: Int, height: Int, seedOffset: Int): Bitmap? {
        return runCatching {
            val encoded = URLEncoder.encode(prompt.take(260), "UTF-8")
            val seed = abs(prompt.hashCode()) + seedOffset + 101
            val url = "https://image.pollinations.ai/prompt/$encoded?width=$width&height=$height&seed=$seed&nologo=true"
            val req = Request.Builder().url(url).get().build()
            imgClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                if (bytes.size < 4096) return null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
    }

    /**
     * 100% offline procedural digital illustration generator optimized for 4-8 GB RAM devices.
     * Creates rich layered neon cybernetic / editorial visuals tailored to prompt & template palette.
     */
    fun renderProceduralStudioArtwork(
        prompt: String,
        sceneIndex: Int,
        template: ContentTemplate,
        width: Int,
        height: Int,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rng = Random(prompt.hashCode().toLong() + sceneIndex * 7919L)

        val primaryColor = template.accentHex.toInt()
        val secondaryColor = template.secondaryHex.toInt()
        val deepBg = Color.rgb(7, 7, 15)
        val midBg = Color.rgb(16, 18, 36)

        // 1. Base atmospheric studio gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(deepBg, midBg, Color.rgb(10, 12, 24)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Glowing volumetric aura orbs
        val orbCount = 3
        for (i in 0 until orbCount) {
            val cx = width * (0.2f + rng.nextFloat() * 0.6f)
            val cy = height * (0.18f + rng.nextFloat() * 0.55f)
            val radius = (minOf(width, height) * (0.35f + rng.nextFloat() * 0.35f))
            val orbColor = if (i % 2 == 0) primaryColor else secondaryColor
            val orbAlpha = Color.argb(110, Color.red(orbColor), Color.green(orbColor), Color.blue(orbColor))
            val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(orbAlpha, Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(cx, cy, radius, orbPaint)
        }

        // 3. Futuristic perspective grid lines
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor))
            strokeWidth = 1.6f
            style = Paint.Style.STROKE
        }
        val horizonY = height * 0.62f
        val vanishX = width * (0.35f + (sceneIndex % 3) * 0.15f)
        for (i in -8..8) {
            val bottomX = vanishX + i * (width * 0.18f)
            canvas.drawLine(vanishX, horizonY, bottomX, height.toFloat(), gridPaint)
        }
        for (j in 0..8) {
            val t = (j / 8f)
            val y = horizonY + (height - horizonY) * (t * t)
            canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
        }

        // 4. Neural constellation nodes & connecting vectors
        val points = List(16) {
            Pair(
                width * (0.08f + rng.nextFloat() * 0.84f),
                height * (0.12f + rng.nextFloat() * 0.62f),
            )
        }
        val linkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(75, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor))
            strokeWidth = 2.2f
        }
        for (i in points.indices) {
            val (x1, y1) = points[i]
            val (x2, y2) = points[(i + 1) % points.size]
            canvas.drawLine(x1, y1, x2, y2, linkPaint)
            if (i % 2 == 0) {
                val (x3, y3) = points[(i + 4) % points.size]
                canvas.drawLine(x1, y1, x3, y3, linkPaint)
            }
        }
        val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(210, 245, 248, 255)
        }
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor))
        }
        points.forEachIndexed { idx, (px, py) ->
            val r = 4f + (idx % 4) * 2.5f
            canvas.drawCircle(px, py, r * 2.4f, haloPaint)
            canvas.drawCircle(px, py, r, nodePaint)
        }

        // 5. Geometric focal prism / ring emblem at upper-center
        val focalX = width * 0.5f
        val focalY = height * 0.38f
        val baseRadius = minOf(width, height) * 0.22f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            shader = LinearGradient(
                focalX - baseRadius, focalY - baseRadius,
                focalX + baseRadius, focalY + baseRadius,
                primaryColor, secondaryColor,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(focalX, focalY, baseRadius, ringPaint)
        ringPaint.strokeWidth = 2f
        canvas.drawCircle(focalX, focalY, baseRadius * 1.28f, ringPaint)

        // Polygon inner crystal shape
        val sides = 5 + (sceneIndex % 3)
        val poly = Path()
        for (s in 0 until sides) {
            val angle = Math.toRadians((s * 360.0 / sides) - 90.0 + sceneIndex * 18.0)
            val rx = focalX + (baseRadius * 0.68f * cos(angle)).toFloat()
            val ry = focalY + (baseRadius * 0.68f * sin(angle)).toFloat()
            if (s == 0) poly.moveTo(rx, ry) else poly.lineTo(rx, ry)
        }
        poly.close()
        val polyFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(65, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor))
        }
        canvas.drawPath(poly, polyFill)
        canvas.drawPath(poly, ringPaint)

        // 6. Floating light particles
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        repeat(42) {
            starPaint.alpha = 50 + rng.nextInt(180)
            canvas.drawCircle(
                rng.nextFloat() * width,
                rng.nextFloat() * height,
                1.5f + rng.nextFloat() * 3f,
                starPaint,
            )
        }

        // 7. Subtle vignette for crisp subtitle legibility
        val vignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, height * 0.55f, 0f, height.toFloat(),
                intArrayOf(Color.TRANSPARENT, Color.argb(190, 5, 5, 12)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, height * 0.55f, width.toFloat(), height.toFloat(), vignette)

        return bitmap
    }

    private fun saveScaledBitmap(src: Bitmap, targetW: Int, targetH: Int, outFile: File) {
        val scaled = Bitmap.createScaledBitmap(src, targetW, targetH, true)
        saveBitmapPng(scaled, outFile)
        if (scaled !== src) scaled.recycle()
    }

    private fun saveBitmapPng(bitmap: Bitmap, outFile: File) {
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, fos)
        }
    }
}
