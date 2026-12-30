package com.example.feature.models

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.CompatibilityLevel
import com.example.ai.ModelCompatibilityChecker
import com.example.ai.ModelDownloadProgress
import com.example.ai.OllamaProbeResult
import com.example.data.local.ModelAssetEntity
import com.example.data.local.StudioSettings
import com.example.data.model.OpenSourceModelCatalog
import com.example.data.model.OpenSourceModelCatalogItem
import com.example.system.DeviceMetrics
import com.example.ui.components.NeonBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioProgressBar
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberRose
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SlateMuted

@Composable
fun AiModelsScreen(
    settings: StudioSettings,
    metrics: DeviceMetrics,
    modelAssets: List<ModelAssetEntity>,
    downloadProgress: Map<String, ModelDownloadProgress>,
    ollamaProbe: OllamaProbeResult?,
    isProbingOllama: Boolean,
    onProbeOllama: (String) -> Unit,
    onDownloadModel: (OpenSourceModelCatalogItem) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteModel: (OpenSourceModelCatalogItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val checker = remember { ModelCompatibilityChecker() }
    val onnxPresent = remember { checker.isOnnxRuntimeModulePresent() }
    val llamaPresent = remember { checker.isLlamaCppNativePresent() }
    val is64Bit = remember { checker.isArm64Device() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("ai_models_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            StudioSectionHeader(
                title = "AI Models & Runtime Lokal",
                subtitle = "Model open-source gratis, pemeriksa kompatibilitas & pengelola unduhan",
            )
        }

        // Honest Runtime Capability & Compatibility Checker Card
        item {
            StudioCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = CyberTeal)
                        Spacer(Modifier.width(8.dp))
                        Text("Status Ekosistem AI Gratis", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                    }
                    NeonBadge(
                        text = if (is64Bit) "ARM64 Siap" else "32-bit",
                        color = if (is64Bit) CyberTeal else CyberAmber,
                    )
                }
                Spacer(Modifier.height(10.dp))
                RuntimeStatusRow(
                    title = "Engine Naskah & Grafis Lokal (Offline)",
                    status = "Aktif Siap Pakai",
                    active = true,
                )
                RuntimeStatusRow(
                    title = "Android Text-to-Speech (ID / EN)",
                    status = "Aktif Siap Pakai",
                    active = true,
                )
                RuntimeStatusRow(
                    title = "Jembatan Ollama (Lokal / LAN)",
                    status = if (ollamaProbe?.reachable == true) "Terhubung (${ollamaProbe.models.size} model)" else "Siap Uji (${settings.ollamaUrl})",
                    active = ollamaProbe?.reachable == true,
                )
                RuntimeStatusRow(
                    title = "Modul Native ONNX Runtime",
                    status = if (onnxPresent) "Terpasang" else "Opsional (Fallback Motion/Lokal Aktif)",
                    active = onnxPresent,
                )
                RuntimeStatusRow(
                    title = "Modul Native llama.cpp (JNI)",
                    status = if (llamaPresent) "Terpasang" else "Opsional (Gunakan Ollama / Lokal)",
                    active = llamaPresent,
                )

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onProbeOllama(settings.ollamaUrl) },
                    enabled = !isProbingOllama,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (isProbingOllama) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Rounded.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Periksa Server Ollama Sekarang")
                }
            }
        }

        // Device Hardware Summary
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianElevated, RoundedCornerShape(14.dp))
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${metrics.deviceModel} · ${metrics.totalRamMb} MB RAM",
                        style = MaterialTheme.typography.labelLarge,
                        color = CrispWhite,
                    )
                }
                Text(
                    "Bebas: ${metrics.freeStorageMb} MB",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyberTeal,
                )
            }
        }

        // Open-Source Model Catalog (llama.cpp GGUF & ONNX Runtime)
        items(OpenSourceModelCatalog.models, key = { it.id }) { item ->
            val asset = modelAssets.firstOrNull { it.modelId == item.id }
            val prog = downloadProgress[item.id]
            val report = remember(item.id, metrics.freeStorageMb, asset?.status) {
                checker.evaluate(item, metrics, asset)
            }
            val isDownloading = prog?.isDownloading == true || asset?.status == "DOWNLOADING"
            val isReady = report.weightsDownloaded
            val sizeMb = item.sizeBytes / (1024L * 1024L)

            val compatColor = when (report.level) {
                CompatibilityLevel.OPTIMAL -> CyberTeal
                CompatibilityLevel.LIMITED -> CyberAmber
                CompatibilityLevel.LOW_STORAGE, CompatibilityLevel.INCOMPATIBLE_RAM -> CyberRose
            }

            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NeonBadge(text = item.runtimeType.label, color = NeonPurple)
                    NeonBadge(text = report.level.label, color = compatColor)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispWhite,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${item.category} • $sizeMb MB • Min RAM ${item.minRamGb} GB • ${item.license}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricBlue,
                )
                Spacer(Modifier.height(4.dp))
                Text(item.description, style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = report.summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = compatColor,
                )

                if (isDownloading && prog != null) {
                    val pct = if (prog.totalBytes > 0) (prog.downloadedBytes.toFloat() / prog.totalBytes.toFloat()) else 0f
                    Spacer(Modifier.height(8.dp))
                    StudioProgressBar(progress = pct)
                    Text(
                        "${prog.downloadedBytes / (1024 * 1024)} / ${prog.totalBytes / (1024 * 1024)} MB (${(pct * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue,
                    )
                }
                if (prog?.error != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(prog.error, style = MaterialTheme.typography.labelSmall, color = CyberRose)
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when {
                        isDownloading -> {
                            OutlinedButton(onClick = { onCancelDownload(item.id) }) {
                                Text("Batalkan Unduhan")
                            }
                        }
                        isReady -> {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CyberTeal, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tersimpan di Perangkat", style = MaterialTheme.typography.labelLarge, color = CyberTeal)
                            }
                            IconButton(onClick = { onDeleteModel(item) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus model", tint = CyberRose)
                            }
                        }
                        else -> {
                            OutlinedButton(
                                onClick = { onDownloadModel(item) },
                                enabled = report.level != CompatibilityLevel.INCOMPATIBLE_RAM &&
                                    report.level != CompatibilityLevel.LOW_STORAGE,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Unduh Bobot Open-Source ($sizeMb MB)")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuntimeStatusRow(
    title: String,
    status: String,
    active: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = CrispWhite,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = status,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) CyberTeal else SlateMuted,
        )
    }
}
