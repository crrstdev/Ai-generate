package com.example

import com.example.ai.CompatibilityLevel
import com.example.ai.HybridAiEngine
import com.example.ai.ModelCompatibilityChecker
import com.example.data.model.BgmPreset
import com.example.data.model.ContentTemplates
import com.example.data.model.OpenSourceModelCatalog
import com.example.media.ProceduralBgmGenerator
import com.example.system.DeviceMetrics
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridAiAndAudioUnitTest {

    @Test
    fun onDevicePlanGeneratesRequestedSceneCountDescriptionHashtagsAndCopy() {
        val engine = HybridAiEngine(OkHttpClient())
        val template = ContentTemplates.findById("berita_teknologi")
        val plan = engine.generateOnDevicePlan(
            prompt = "Berita teknologi terbaru tentang serangan ransomware",
            template = template,
            sceneCount = 7,
            languageCode = "id",
        )

        assertEquals(7, plan.scenes.size)
        assertTrue(plan.title.isNotBlank())
        assertTrue(plan.fullScript.isNotBlank())
        assertTrue(plan.description.isNotBlank())
        assertTrue(plan.hashtags.contains("#"))
        plan.scenes.forEach { scene ->
            assertTrue(scene.narration.isNotBlank())
            assertTrue(scene.subtitle.isNotBlank())
            assertTrue(scene.imagePrompt.isNotBlank())
            assertTrue(scene.durationMs >= 2500L)
        }
    }

    @Test
    fun proceduralBgmSynthesizesNonSilentWaveform() {
        val samples = ProceduralBgmGenerator.synthesizePresetLoop(BgmPreset.CYBER_PULSE, 44100)
        assertEquals(44100 * 8, samples.size)
        val hasEnergy = samples.any { kotlin.math.abs(it) > 0.05f }
        assertTrue(hasEnergy)
    }

    @Test
    fun modelCompatibilityCheckerFlagsLowRamAndLowStorageAccurately() {
        val checker = ModelCompatibilityChecker()
        val llama1B = OpenSourceModelCatalog.models.first { it.id == "llama32_1b_q4" }

        val lowRamMetrics = DeviceMetrics(
            deviceModel = "Budget 3GB",
            totalRamMb = 3072L,
            availableRamMb = 1200L,
            cpuCores = 4,
            freeStorageMb = 8000L,
            cacheSizeMb = 0f,
            optimizationTier = "Ringan",
            recommendedMaxParallel = 1,
        )
        val ramReport = checker.evaluate(llama1B, lowRamMetrics, null)
        assertEquals(CompatibilityLevel.INCOMPATIBLE_RAM, ramReport.level)
        assertFalse(ramReport.weightsDownloaded)

        val lowStorageMetrics = lowRamMetrics.copy(
            deviceModel = "Galaxy S24 FE",
            totalRamMb = 8192L,
            freeStorageMb = 250L,
        )
        val storageReport = checker.evaluate(llama1B, lowStorageMetrics, null)
        assertEquals(CompatibilityLevel.LOW_STORAGE, storageReport.level)
    }
}
