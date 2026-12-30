package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.OllamaProbeResult
import com.example.data.local.StudioSettings
import com.example.data.model.AiProviderMode
import com.example.system.DeviceMetrics
import com.example.ui.components.NeonBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateMuted

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: StudioSettings,
    metrics: DeviceMetrics,
    ollamaProbe: OllamaProbeResult?,
    isProbingOllama: Boolean,
    downloadedModelsCount: Int,
    onUpdateSettings: ((StudioSettings) -> StudioSettings) -> Unit,
    onProbeOllama: (String) -> Unit,
    onOpenAiModels: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var ollamaUrlInput by remember(settings.ollamaUrl) { mutableStateOf(settings.ollamaUrl) }
    var hfTextModelInput by remember(settings.huggingFaceTextModel) { mutableStateOf(settings.huggingFaceTextModel) }
    var hfImageModelInput by remember(settings.huggingFaceImageModel) { mutableStateOf(settings.huggingFaceImageModel) }
    var hfTokenInput by remember(settings.huggingFaceToken) { mutableStateOf(settings.huggingFaceToken) }
    var watermarkInput by remember(settings.defaultWatermarkText) { mutableStateOf(settings.defaultWatermarkText) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            StudioSectionHeader(
                title = "Pengaturan Hybrid AI & Perangkat",
                subtitle = "Gratis tanpa langganan • Optimasi RAM 4–8 GB",
            )
        }

        // Hybrid AI Provider Mode
        item {
            StudioCard(highlighted = true) {
                Text("Mode Sistem AI", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AiProviderMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.aiProviderMode == mode,
                            onClick = { onUpdateSettings { it.copy(aiProviderMode = mode) } },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = settings.aiProviderMode.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted,
                )
            }
        }

        // Ollama Server Config
        item {
            StudioCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Hub, contentDescription = null, tint = ElectricBlue)
                    Spacer(Modifier.width(8.dp))
                    Text("Ollama Lokal / LAN Server (Gratis)", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = ollamaUrlInput,
                    onValueChange = { ollamaUrlInput = it },
                    label = { Text("URL Ollama (mis. http://127.0.0.1:11434 atau IP PC LAN)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ollama_url_input"),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            onUpdateSettings { it.copy(ollamaUrl = ollamaUrlInput) }
                            onProbeOllama(ollamaUrlInput)
                        },
                        enabled = !isProbingOllama,
                        modifier = Modifier.testTag("probe_ollama_btn"),
                    ) {
                        if (isProbingOllama) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("Uji Koneksi & Muat Model")
                    }
                    Text(
                        text = "Aktif: ${settings.ollamaModel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberTeal,
                    )
                }
                if (ollamaProbe != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = ollamaProbe.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (ollamaProbe.reachable) CyberTeal else SlateMuted,
                    )
                    if (ollamaProbe.models.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ollamaProbe.models.forEach { m ->
                                FilterChip(
                                    selected = settings.ollamaModel == m,
                                    onClick = { onUpdateSettings { it.copy(ollamaModel = m) } },
                                    label = { Text(m) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hugging Face Open-Source Config
        item {
            StudioCard {
                Text("Hugging Face Open-Source", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = hfTextModelInput,
                    onValueChange = { hfTextModelInput = it },
                    label = { Text("Model Teks Open-Source") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = hfImageModelInput,
                    onValueChange = { hfImageModelInput = it },
                    label = { Text("Model Gambar Open-Source") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = hfTokenInput,
                    onValueChange = { hfTokenInput = it },
                    label = { Text("Token Gratis HF (Opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Gunakan Generator Gambar Open FLUX Gratis",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispWhite,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = settings.useOnlineFreeImageGen,
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(useOnlineFreeImageGen = enabled) } },
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        onUpdateSettings {
                            it.copy(
                                huggingFaceTextModel = hfTextModelInput,
                                huggingFaceImageModel = hfImageModelInput,
                                huggingFaceToken = hfTokenInput,
                            )
                        }
                    },
                ) {
                    Text("Simpan Konfigurasi HF")
                }
            }
        }

        // Quick link to dedicated AI Models & Compatibility screen
        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = NeonPurple)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Katalog Model Lokal & Runtime", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Text(
                                "ONNX Runtime, llama.cpp (GGUF), & Pemeriksa RAM",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateMuted,
                            )
                        }
                    }
                    NeonBadge(text = "$downloadedModelsCount Aktif", color = CyberTeal)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenAiModels,
                    modifier = Modifier.fillMaxWidth().testTag("open_ai_models_btn"),
                ) {
                    Text("Buka Pengelola AI Models")
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Hardware & RAM Optimization (Galaxy S24 FE / 4-8GB RAM)
        item {
            StudioCard {
                Text("Optimasi RAM 4–8 GB & Penyimpanan", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                Spacer(Modifier.height(8.dp))
                Text("Batas Proses AI Paralel:", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.maxParallelTasks == 1,
                        onClick = { onUpdateSettings { it.copy(maxParallelTasks = 1) } },
                        label = { Text("1 Berurutan (Hemat RAM)") },
                    )
                    FilterChip(
                        selected = settings.maxParallelTasks == 2,
                        onClick = { onUpdateSettings { it.copy(maxParallelTasks = 2) } },
                        label = { Text("2 Paralel (8 GB RAM)") },
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Hapus Cache Sementara Setelah Export", style = MaterialTheme.typography.bodyMedium, color = CrispWhite, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.autoCleanCacheAfterExport,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoCleanCacheAfterExport = v) } },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Simpan Otomatis ke Galeri Movies/InfokuAI", style = MaterialTheme.typography.bodyMedium, color = CrispWhite, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.autoSaveToGallery,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoSaveToGallery = v) } },
                    )
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = watermarkInput,
                    onValueChange = {
                        watermarkInput = it
                        onUpdateSettings { s -> s.copy(defaultWatermarkText = it) }
                    },
                    label = { Text("Watermark Default") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier.fillMaxWidth().testTag("clear_cache_btn"),
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Bersihkan Cache Render (${String.format("%.1f", metrics.cacheSizeMb)} MB)")
                }
            }
        }

        // Installation & Architecture Guide
        item {
            StudioCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = NeonPurple)
                    Spacer(Modifier.width(8.dp))
                    Text("Info Aplikasi & Mode Offline", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "• 100% Gratis tanpa API berbayar, tanpa sistem kredit, tanpa langganan.\n" +
                        "• Generator naskah lokal, grafis studio offline, Android TTS, musik BGM sintesis, dan render MP4 Media3 berjalan sepenuhnya di perangkat tanpa VPS atau Docker.\n" +
                        "• Jika memiliki server Ollama lokal/LAN, masukkan URL di atas dan tekan Uji Koneksi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
