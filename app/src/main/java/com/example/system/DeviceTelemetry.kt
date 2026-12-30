package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.io.File

data class DeviceMetrics(
    val deviceModel: String,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val cpuCores: Int,
    val freeStorageMb: Long,
    val cacheSizeMb: Float,
    val optimizationTier: String,
    val recommendedMaxParallel: Int,
)

class DeviceTelemetry(private val context: Context) {

    fun snapshot(): DeviceMetrics {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availableRamMb = memInfo.availMem / (1024L * 1024L)
        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)

        val stat = StatFs(context.filesDir.absolutePath)
        val freeStorageMb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)

        val cacheBytes = dirSize(context.cacheDir) + dirSize(tempRenderDir())
        val cacheSizeMb = cacheBytes / (1024f * 1024f)

        val (tier, parallel) = when {
            totalRamMb >= 7000 -> "Performa Optimal (6–8+ GB RAM)" to 2
            totalRamMb >= 3800 -> "Mode Hemat RAM (4–6 GB RAM)" to 1
            else -> "Mode Ultra Ringan (< 4 GB RAM)" to 1
        }

        val modelLabel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"

        return DeviceMetrics(
            deviceModel = modelLabel,
            totalRamMb = totalRamMb,
            availableRamMb = availableRamMb,
            cpuCores = cpuCores,
            freeStorageMb = freeStorageMb,
            cacheSizeMb = cacheSizeMb,
            optimizationTier = tier,
            recommendedMaxParallel = parallel,
        )
    }

    fun tempRenderDir(): File {
        val dir = File(context.cacheDir, "render_tmp")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun projectsImagesDir(): File {
        val dir = File(context.filesDir, "images")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun projectsAudioDir(): File {
        val dir = File(context.filesDir, "audio")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportsDir(): File {
        val extMovies = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        val base = extMovies ?: File(context.filesDir, "exports")
        val dir = File(base, "InfokuAI")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun modelsDir(): File {
        val dir = File(context.filesDir, "models")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun clearTemporaryCache(): Long {
        val before = dirSize(context.cacheDir)
        deleteChildren(tempRenderDir())
        context.cacheDir.listFiles()?.forEach { child ->
            if (child.name.startsWith("tmp_") || child.name == "render_tmp" || child.name == "image_cache") {
                child.deleteRecursively()
            }
        }
        val after = dirSize(context.cacheDir)
        return (before - after).coerceAtLeast(0L)
    }

    private fun deleteChildren(dir: File) {
        if (!dir.exists()) return
        dir.listFiles()?.forEach { it.deleteRecursively() }
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { dirSize(it) } ?: 0L
    }
}
