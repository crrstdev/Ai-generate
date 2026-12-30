package com.example.ui.screens

import android.media.MediaPlayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.SceneEntity
import com.example.media.TtsVoiceOption
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.NeonBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SlateMuted
import com.example.ui.viewmodel.VoiceGenUiState
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceGeneratorScreen(
    scenes: List<SceneEntity>,
    initialSceneId: Long?,
    ttsReady: Boolean,
    voices: List<TtsVoiceOption>,
    isSpeaking: Boolean,
    uiState: VoiceGenUiState,
    onSpeakPreview: (String, String?, Float, Float) -> Unit,
    onStopSpeaking: () -> Unit,
    onSynthesize: (String, String?, Float, Float, SceneEntity?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val initialScene = scenes.firstOrNull { it.id == initialSceneId } ?: scenes.firstOrNull()
    var targetScene by remember { mutableStateOf(initialScene) }
    var narrationText by remember {
        mutableStateOf(
            initialScene?.narrationText
                ?: "Selamat datang di Infoku AI Studio. Ubah satu ide menjadi video profesional secara gratis langsung dari Android."
        )
    }
    var selectedVoiceName by remember { mutableStateOf(voices.firstOrNull()?.name) }
    var pitch by remember { mutableFloatStateOf(initialScene?.voicePitch ?: 1.0f) }
    var rate by remember { mutableFloatStateOf(initialScene?.voiceRate ?: 1.0f) }

    LaunchedEffect(initialSceneId) {
        val match = scenes.firstOrNull { it.id == initialSceneId }
        if (match != null) {
            targetScene = match
            narrationText = match.narrationText
            pitch = match.voicePitch
            rate = match.voiceRate
        }
    }

    val wavPlayer = remember { MediaPlayer() }
    DisposableEffect(Unit) {
        onDispose { runCatching { wavPlayer.release() } }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("voice_generator_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            StudioSectionHeader(
                title = "Voice Generator (TTS Android)",
                subtitle = "Narasi suara offline & sintesis file WAV untuk video",
                trailing = {
                    NeonBadge(
                        text = if (ttsReady) "TTS Siap" else "Menyiapkan...",
                        color = if (ttsReady) CyberTeal else ElectricBlue,
                    )
                },
            )
        }

        // Waveform Visualizer Card
        item {
            StudioCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ElectricBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("Waveform Audio", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                    }
                    if (uiState.statusMessage.isNotBlank()) {
                        Text(uiState.statusMessage, style = MaterialTheme.typography.labelMedium, color = CyberTeal)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(76.dp)
                        .background(ObsidianElevated, RoundedCornerShape(12.dp))
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    val bars = uiState.waveformBars
                    if (bars.isNotEmpty()) {
                        val slotW = size.width / bars.size
                        val barW = (slotW * 0.62f).coerceAtLeast(3f)
                        bars.forEachIndexed { idx, amp ->
                            val barH = (size.height * amp).coerceAtLeast(6f)
                            val x = idx * slotW + (slotW - barW) / 2f
                            val y = (size.height - barH) / 2f
                            drawRoundRect(
                                color = if (idx % 2 == 0) NeonPurple else ElectricBlue,
                                topLeft = Offset(x, y),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(4f, 4f),
                            )
                        }
                    }
                }

                val wavFile = uiState.lastWavPath?.let { File(it) }?.takeIf { it.exists() }
                if (wavFile != null) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                wavPlayer.reset()
                                wavPlayer.setDataSource(wavFile.absolutePath)
                                wavPlayer.prepare()
                                wavPlayer.start()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Putar File WAV Hasil Sintesis")
                    }
                }
            }
        }

        // Narration & Scene Link
        item {
            StudioCard {
                if (scenes.isNotEmpty()) {
                    Text("Target Scene Proyek", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = targetScene == null,
                            onClick = { targetScene = null },
                            label = { Text("Teks Bebas") },
                        )
                        scenes.forEachIndexed { idx, sc ->
                            FilterChip(
                                selected = targetScene?.id == sc.id,
                                onClick = {
                                    targetScene = sc
                                    narrationText = sc.narrationText
                                    pitch = sc.voicePitch
                                    rate = sc.voiceRate
                                },
                                label = { Text("Scene ${idx + 1}") },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                OutlinedTextField(
                    value = narrationText,
                    onValueChange = { narrationText = it },
                    label = { Text("Naskah Narasi Suara") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("voice_text_input"),
                )

                Spacer(Modifier.height(12.dp))
                Text("Nada Suara (Pitch): ${String.format("%.2f", pitch)}x", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                Slider(value = pitch, onValueChange = { pitch = it }, valueRange = 0.6f..1.6f)

                Text("Kecepatan Bicara (Rate): ${String.format("%.2f", rate)}x", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                Slider(value = rate, onValueChange = { rate = it }, valueRange = 0.6f..1.6f)
            }
        }

        // Device TTS Voices
        if (voices.isNotEmpty()) {
            item {
                StudioCard {
                    Text("Suara Tersedia di Perangkat (${voices.size})", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        voices.take(10).forEach { v ->
                            FilterChip(
                                selected = selectedVoiceName == v.name,
                                onClick = { selectedVoiceName = v.name },
                                label = { Text(v.label, maxLines = 1) },
                            )
                        }
                    }
                }
            }
        }

        // Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        if (isSpeaking) onStopSpeaking()
                        else onSpeakPreview(narrationText, selectedVoiceName, pitch, rate)
                    },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("voice_preview_btn"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(
                        if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSpeaking) "Stop" else "Dengar Live")
                }
            }
            Spacer(Modifier.height(10.dp))
            GradientPrimaryButton(
                text = if (uiState.isSynthesizing) "Menyimpan WAV..." else "Sintesis & Simpan ke WAV",
                icon = Icons.Rounded.Save,
                enabled = !uiState.isSynthesizing,
                onClick = {
                    onSynthesize(narrationText, selectedVoiceName, pitch, rate, targetScene)
                },
                modifier = Modifier.testTag("voice_synthesize_btn"),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
