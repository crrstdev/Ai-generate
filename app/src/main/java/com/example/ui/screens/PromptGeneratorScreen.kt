package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.StudioSettings
import com.example.data.model.AiProviderMode
import com.example.data.model.AspectRatioOption
import com.example.data.model.ContentTemplates
import com.example.media.TtsVoiceOption
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioProgressBar
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.CyberRose
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateMuted
import com.example.ui.viewmodel.GenerationState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PromptGeneratorScreen(
    initialTemplateId: String?,
    settings: StudioSettings,
    ttsVoices: List<TtsVoiceOption>,
    generationState: GenerationState,
    onSelectAiMode: (AiProviderMode) -> Unit,
    onGenerate: (
        prompt: String,
        templateId: String,
        aspectRatio: AspectRatioOption,
        sceneCount: Int,
        languageCode: String,
        voiceName: String?,
        forceOfflineImages: Boolean,
        startFrameUri: Uri?,
        endFrameUri: Uri?,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedModeTab by remember { mutableIntStateOf(1) } // 0: Text to video, 1: Image to video, 2: Multi-Scene
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0: Frame, 1: Elements/Template
    var selectedTemplateId by remember { mutableStateOf(initialTemplateId ?: "berita_teknologi") }
    val selectedTemplate = ContentTemplates.findById(selectedTemplateId)
    var promptText by remember { mutableStateOf(if (initialTemplateId != null) selectedTemplate.samplePrompt else "") }
    var aspectRatio by remember { mutableStateOf(AspectRatioOption.PORTRAIT_9_16) }
    var sceneCount by remember { mutableIntStateOf(6) }
    var languageCode by remember { mutableStateOf("id") }
    var selectedVoiceName by remember { mutableStateOf<String?>(ttsVoices.firstOrNull()?.name) }
    var forceOfflineImages by remember { mutableStateOf(false) }

    var startFrameUri by remember { mutableStateOf<Uri?>(null) }
    var endFrameUri by remember { mutableStateOf<Uri?>(null) }
    var pickingStart by remember { mutableStateOf(true) }

    var showModelMenu by remember { mutableStateOf(false) }
    var showAspectMenu by remember { mutableStateOf(false) }
    var showSceneCountMenu by remember { mutableStateOf(false) }

    val framePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            if (pickingStart) startFrameUri = uri else endFrameUri = uri
        }
    }

    LaunchedEffect(initialTemplateId) {
        if (initialTemplateId != null) {
            selectedTemplateId = initialTemplateId
            promptText = ContentTemplates.findById(initialTemplateId).samplePrompt
            selectedSubTab = 1
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("prompt_generator_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top Header with Model Selector Pill (matching reference top-right pill)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "AI Generator",
                    style = MaterialTheme.typography.titleLarge,
                    color = CrispWhite,
                    fontWeight = FontWeight.Bold,
                )

                Box {
                    Surface(
                        onClick = { showModelMenu = true },
                        shape = CircleShape,
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = settings.aiProviderMode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = CrispWhite,
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Pilih Model AI",
                                tint = CrispWhite,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showModelMenu,
                        onDismissRequest = { showModelMenu = false },
                    ) {
                        AiProviderMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text("${mode.label} · ${mode.subtitle}") },
                                onClick = {
                                    onSelectAiMode(mode)
                                    showModelMenu = false
                                },
                            )
                        }
                    }
                }
            }
        }

        // Top Mode Tabs (Text to video | Image to video | Multi-Scene)
        item {
            val modeTabs = listOf("Text to video", "Image to video", "Multi-Scene")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                modeTabs.forEachIndexed { idx, label ->
                    val active = idx == selectedModeTab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedModeTab = idx }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) CrispWhite else SlateMuted,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(2.5.dp)
                                .background(if (active) CrispWhite else Color.Transparent, CircleShape),
                        )
                    }
                }
            }
        }

        // Sub-tabs: Frame | Elements (Template & Voice)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Frame", "Template & Suara").forEachIndexed { idx, label ->
                    val active = selectedSubTab == idx
                    Surface(
                        onClick = { selectedSubTab = idx },
                        shape = CircleShape,
                        color = if (active) Color(0xFF423824) else ObsidianSurface,
                        border = BorderStroke(1.dp, if (active) Color(0xFFD6A84E) else ObsidianBorder),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color(0xFFFFD166) else SlateMuted,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }

        // Dual Start / End Frame Cards + [Start] <-> [End] bar (matching reference right screen!)
        if (selectedSubTab == 0 && selectedModeTab != 0) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KeyframeCard(
                            label = "Start Frame",
                            uri = startFrameUri,
                            fallbackDrawable = R.drawable.img_studio_hero,
                            onPick = {
                                pickingStart = true
                                framePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onClear = { startFrameUri = null },
                            modifier = Modifier.weight(1f),
                        )
                        KeyframeCard(
                            label = "End Frame",
                            uri = endFrameUri,
                            fallbackDrawable = R.drawable.img_empty_studio,
                            onPick = {
                                pickingStart = false
                                framePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onClear = { endFrameUri = null },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // [Start] <-> [End] swap bar
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextButton(
                                onClick = {
                                    pickingStart = true
                                    framePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            ) {
                                Text("Start", color = CrispWhite)
                            }
                            IconButton(
                                onClick = {
                                    val tmp = startFrameUri
                                    startFrameUri = endFrameUri
                                    endFrameUri = tmp
                                },
                            ) {
                                Icon(
                                    Icons.Rounded.SwapHoriz,
                                    contentDescription = "Tukar Start dan End Frame",
                                    tint = ElectricBlue,
                                )
                            }
                            TextButton(
                                onClick = {
                                    pickingStart = false
                                    framePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            ) {
                                Text("End", color = CrispWhite)
                            }
                        }
                    }
                }
            }
        }

        // Template & Voice Panel
        if (selectedSubTab == 1 || selectedModeTab == 0) {
            item {
                StudioCard {
                    Text(
                        text = "Template Kategori Konten (9 Gaya)",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite,
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ContentTemplates.all.forEach { tpl ->
                            val selected = tpl.id == selectedTemplateId
                            FilterChip(
                                selected = selected,
                                onClick = { selectedTemplateId = tpl.id },
                                label = { Text(tpl.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonPurple.copy(alpha = 0.28f),
                                    selectedLabelColor = CrispWhite,
                                    containerColor = ObsidianElevated,
                                    labelColor = SlateMuted,
                                ),
                            )
                        }
                    }

                    if (ttsVoices.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Suara TTS Perangkat", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ttsVoices.take(4).forEach { voice ->
                                FilterChip(
                                    selected = selectedVoiceName == voice.name,
                                    onClick = { selectedVoiceName = voice.name },
                                    label = { Text(voice.label, maxLines = 1) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact Parameter Pills Row (matching "1280x720 v" & "10s v" pills in reference)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    Surface(
                        onClick = { showAspectMenu = true },
                        shape = CircleShape,
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${aspectRatio.width720}×${aspectRatio.height720} (${aspectRatio.label})",
                                style = MaterialTheme.typography.labelMedium,
                                color = CrispWhite,
                            )
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                    DropdownMenu(expanded = showAspectMenu, onDismissRequest = { showAspectMenu = false }) {
                        AspectRatioOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text("${opt.label} · ${opt.platformHint}") },
                                onClick = {
                                    aspectRatio = opt
                                    showAspectMenu = false
                                },
                            )
                        }
                    }
                }

                Box {
                    Surface(
                        onClick = { showSceneCountMenu = true },
                        shape = CircleShape,
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("$sceneCount Scene", style = MaterialTheme.typography.labelMedium, color = CrispWhite)
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                    DropdownMenu(expanded = showSceneCountMenu, onDismissRequest = { showSceneCountMenu = false }) {
                        (5..10).forEach { count ->
                            DropdownMenuItem(
                                text = { Text("$count Scene Otomatis") },
                                onClick = {
                                    sceneCount = count
                                    showSceneCountMenu = false
                                },
                            )
                        }
                    }
                }

                Surface(
                    onClick = { languageCode = if (languageCode == "id") "en" else "id" },
                    shape = CircleShape,
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Text(
                        text = if (languageCode == "id") "ID" else "EN",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricBlue,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // Prompt Input Card
        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Prompt (topik video)", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                    TextButton(
                        onClick = { promptText = selectedTemplate.samplePrompt },
                        modifier = Modifier.testTag("fill_sample_prompt_btn"),
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Isi Contoh")
                    }
                }

                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = {
                        Text(
                            "Contoh: Berita teknologi terbaru tentang serangan ransomware.",
                            color = SlateMuted,
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prompt_input_field"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianBg,
                        unfocusedContainerColor = ObsidianBg,
                        focusedTextColor = CrispWhite,
                        unfocusedTextColor = CrispWhite,
                    ),
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Jumlah Scene: $sceneCount", style = MaterialTheme.typography.labelLarge, color = SlateMuted)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Grafis Offline", style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                        Spacer(Modifier.width(6.dp))
                        Switch(
                            checked = forceOfflineImages,
                            onCheckedChange = { forceOfflineImages = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = NeonPurple),
                        )
                    }
                }
                Slider(
                    value = sceneCount.toFloat(),
                    onValueChange = { sceneCount = it.toInt().coerceIn(5, 10) },
                    valueRange = 5f..10f,
                    steps = 4,
                    colors = SliderDefaults.colors(thumbColor = CrispWhite, activeTrackColor = ElectricBlue),
                )
            }
        }

        // Live 7-stage Progress
        item {
            AnimatedVisibility(visible = generationState.isRunning || generationState.error != null) {
                StudioCard(highlighted = true) {
                    if (generationState.error != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CyberRose)
                            Spacer(Modifier.width(8.dp))
                            Text(generationState.error, style = MaterialTheme.typography.bodyMedium, color = CyberRose)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(generationState.stage.label, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Text("${(generationState.stage.progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                        }
                        Spacer(Modifier.height(8.dp))
                        StudioProgressBar(progress = generationState.stage.progress)
                        Spacer(Modifier.height(6.dp))
                        Text(generationState.detailMessage, style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                    }
                }
            }
        }

        // Crisp Full-Width White "Generate" Pill Button (matching reference bottom CTA!)
        item {
            Button(
                onClick = {
                    onGenerate(
                        promptText,
                        selectedTemplateId,
                        aspectRatio,
                        sceneCount,
                        languageCode,
                        selectedVoiceName,
                        forceOfflineImages,
                        startFrameUri,
                        endFrameUri,
                    )
                },
                enabled = !generationState.isRunning,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrispWhite,
                    contentColor = ObsidianBg,
                    disabledContainerColor = ObsidianElevated,
                    disabledContentColor = SlateMuted,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("generate_video_ai_btn"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (generationState.isRunning) "Sedang Memproduksi..." else "Generate",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun KeyframeCard(
    label: String,
    uri: Uri?,
    fallbackDrawable: Int,
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianSurface)
            .border(1.dp, if (uri != null) ElectricBlue else ObsidianBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onPick),
    ) {
        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            IconButton(
                onClick = onClear,
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Hapus $label", tint = CrispWhite)
            }
        } else {
            AsyncImage(
                model = fallbackDrawable,
                contentDescription = label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
            )
            Column(
                modifier = Modifier.align(Alignment.Center).padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = CrispWhite, modifier = Modifier.size(28.dp))
                Spacer(Modifier.height(6.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = CrispWhite)
                Text("Ketuk pilih foto", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            }
        }
    }
}
