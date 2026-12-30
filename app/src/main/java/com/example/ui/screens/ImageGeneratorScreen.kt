package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SceneEntity
import com.example.data.model.AspectRatioOption
import com.example.data.model.ContentTemplates
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.NeonBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.viewmodel.ImageGenUiState
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImageGeneratorScreen(
    scenes: List<SceneEntity>,
    initialSceneId: Long?,
    uiState: ImageGenUiState,
    onGenerateImage: (
        prompt: String,
        templateId: String,
        aspectRatio: AspectRatioOption,
        forceOffline: Boolean,
        targetSceneId: Long?,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val initialScene = scenes.firstOrNull { it.id == initialSceneId } ?: scenes.firstOrNull()
    var prompt by remember {
        mutableStateOf(
            initialScene?.imagePrompt
                ?: "Cybersecurity command center glowing neon purple and electric blue, ultra detailed"
        )
    }
    var selectedTemplateId by remember { mutableStateOf("berita_teknologi") }
    var aspectRatio by remember { mutableStateOf(AspectRatioOption.PORTRAIT_9_16) }
    var forceOffline by remember { mutableStateOf(false) }
    var selectedTargetSceneId by remember { mutableStateOf(initialScene?.id) }

    LaunchedEffect(initialSceneId) {
        val match = scenes.firstOrNull { it.id == initialSceneId }
        if (match != null) {
            prompt = match.imagePrompt
            selectedTargetSceneId = match.id
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("image_generator_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            StudioSectionHeader(
                title = "Image Generator Studio",
                subtitle = "Buat ilustrasi open-source gratis atau grafis studio offline",
                trailing = {
                    if (uiState.lastSourceLabel.isNotBlank()) {
                        NeonBadge(text = uiState.lastSourceLabel, color = CyberTeal)
                    }
                },
            )
        }

        // Preview Artwork
        item {
            StudioCard(highlighted = true) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(
                            when (aspectRatio) {
                                AspectRatioOption.PORTRAIT_9_16 -> 3f / 4f
                                AspectRatioOption.LANDSCAPE_16_9 -> 16f / 9f
                                AspectRatioOption.SQUARE_1_1 -> 1f
                            }
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    val previewFile = uiState.lastGeneratedPath?.let { File(it) }?.takeIf { it.exists() }
                        ?: initialScene?.imagePath?.let { File(it) }?.takeIf { it.exists() }

                    AsyncImage(
                        model = previewFile ?: R.drawable.img_studio_hero,
                        contentDescription = "Hasil gambar AI",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )

                    if (uiState.isGenerating) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ObsidianBg.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = ElectricBlue)
                        }
                    }
                }
            }
        }

        // Prompt & Controls
        item {
            StudioCard {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Prompt Ilustrasi Visual") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_prompt_input"),
                )

                Spacer(Modifier.height(12.dp))
                Text("Gaya Palet Template", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ContentTemplates.all.take(6).forEach { tpl ->
                        FilterChip(
                            selected = tpl.id == selectedTemplateId,
                            onClick = { selectedTemplateId = tpl.id },
                            label = { Text(tpl.name) },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Rasio Gambar", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AspectRatioOption.entries.forEach { opt ->
                        FilterChip(
                            selected = opt == aspectRatio,
                            onClick = { aspectRatio = opt },
                            label = { Text(opt.label) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Mode Grafis Studio Lokal (Offline)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = forceOffline, onCheckedChange = { forceOffline = it })
                }

                if (scenes.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Terapkan Langsung ke Scene:", style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = selectedTargetSceneId == null,
                            onClick = { selectedTargetSceneId = null },
                            label = { Text("Preview Saja") },
                        )
                        scenes.forEachIndexed { idx, sc ->
                            val selected = selectedTargetSceneId == sc.id
                            FilterChip(
                                selected = selected,
                                onClick = { selectedTargetSceneId = sc.id },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null) }
                                } else null,
                                label = { Text("Scene ${idx + 1}") },
                            )
                        }
                    }
                }
            }
        }

        item {
            GradientPrimaryButton(
                text = if (uiState.isGenerating) "Menghasilkan Ilustrasi..." else "Generate Ilustrasi",
                icon = Icons.Rounded.Brush,
                enabled = !uiState.isGenerating,
                onClick = {
                    onGenerateImage(
                        prompt,
                        selectedTemplateId,
                        aspectRatio,
                        forceOffline,
                        selectedTargetSceneId,
                    )
                },
                modifier = Modifier.testTag("generate_image_btn"),
            )
        }
    }
}
