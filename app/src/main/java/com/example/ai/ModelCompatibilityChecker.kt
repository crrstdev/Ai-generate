package com.example.ai

import android.os.Build
import com.example.data.local.ModelAssetEntity
import com.example.data.model.ModelRuntimeType
import com.example.data.model.OpenSourceModelCatalogItem
import com.example.system.DeviceMetrics
import java.io.File

enum class CompatibilityLevel(val label: String) {
    OPTIMAL("Kompatibel Optimal"),
    LIMITED("Kompatibel (Mode Hemat RAM)"),
    LOW_STORAGE("Penyimpanan Tidak Cukup"),
    INCOMPATIBLE_RAM("RAM Perangkat Kurang"),
}

data class ModelCompatibilityReport(
    val modelId: String,
    val level: CompatibilityLevel,
    val summary: String,
    val is64BitSupported: Boolean,
    val runtimeEngineAvailable: Boolean,
    val weightsDownloaded: Boolean,
)

class ModelCompatibilityChecker {

    fun isArm64Device(): Boolean {
        return Build.SUPPORTED_ABIS?.any { it.contains("64") } == true
    }

    fun isOnnxRuntimeModulePresent(): Boolean {
        return runCatching {
            Class.forName("ai.onnxruntime.OrtEnvironment")
            true
        }.getOrDefault(false)
    }

    fun isLlamaCppNativePresent(): Boolean {
        return runCatching {
            System.loadLibrary("llama")
            true
        }.getOrDefault(false)
    }

    fun evaluate(
        item: OpenSourceModelCatalogItem,
        metrics: DeviceMetrics,
        asset: ModelAssetEntity?,
    ): ModelCompatibilityReport {
        val totalRamGb = metrics.totalRamMb / 1024.0
        val requiredStorageMb = (item.sizeBytes / (1024L * 1024L)) + 150L
        val weightsReady = asset?.status == "READY" &&
            !asset.localPath.isNullOrBlank() &&
            File(asset.localPath).exists()

        val runtimeReady = when (item.runtimeType) {
            ModelRuntimeType.ONNX_RUNTIME -> isOnnxRuntimeModulePresent()
            ModelRuntimeType.LLAMA_CPP_GGUF -> isLlamaCppNativePresent()
        }

        val level = when {
            totalRamGb < (item.minRamGb - 0.5) -> CompatibilityLevel.INCOMPATIBLE_RAM
            !weightsReady && metrics.freeStorageMb < requiredStorageMb -> CompatibilityLevel.LOW_STORAGE
            totalRamGb >= (item.minRamGb + 1.5) && isArm64Device() -> CompatibilityLevel.OPTIMAL
            else -> CompatibilityLevel.LIMITED
        }

        val summary = when (level) {
            CompatibilityLevel.OPTIMAL -> if (runtimeReady) {
                "Siap dijalankan secara lokal (${metrics.totalRamMb} MB RAM, 64-bit)."
            } else {
                "Perangkat memenuhi syarat (${metrics.totalRamMb} MB RAM). Gunakan Ollama/HF atau modul opsional untuk inferensi bobot penuh."
            }
            CompatibilityLevel.LIMITED -> "Dapat berjalan berurutan (1 task paralel) agar RAM ${metrics.totalRamMb} MB tetap stabil."
            CompatibilityLevel.LOW_STORAGE -> "Butuh $requiredStorageMb MB ruang kosong (tersisa ${metrics.freeStorageMb} MB)."
            CompatibilityLevel.INCOMPATIBLE_RAM -> "Membutuhkan minimal ${item.minRamGb} GB RAM (perangkat: ${String.format("%.1f", totalRamGb)} GB)."
        }

        return ModelCompatibilityReport(
            modelId = item.id,
            level = level,
            summary = summary,
            is64BitSupported = isArm64Device(),
            runtimeEngineAvailable = runtimeReady,
            weightsDownloaded = weightsReady,
        )
    }
}
