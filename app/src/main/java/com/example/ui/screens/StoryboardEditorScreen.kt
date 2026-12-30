package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ProjectEntity
import com.example.data.local.SceneEntity
import com.example.data.model.SceneTransition
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.NeonBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.CyberRose
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SlateMuted
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryboardEditorScreen(
    project: ProjectEntity?,
    scenes: List<SceneEntity>,
    onUpdateScene: (SceneEntity) -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onDuplicateScene: (SceneEntity) -> Unit,
    onDeleteScene: (SceneEntity) -> Unit,
    onAddScene: () -> Unit,
    onRegenerateImage: (SceneEntity) -> Unit,
    onPickImageForScene: (SceneEntity, Uri) -> Unit,
    onOpenVoiceForScene: (SceneEntity) -> Unit,
    onOpenImageGenForScene: (SceneEntity) -> Unit,
    onOpenVideoEditor: () -> Unit,
    onGoCreatePrompt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingScene by remember { mutableStateOf<SceneEntity?>(null) }
    var photoTargetScene by remember { mutableStateOf<SceneEntity?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val target = photoTargetScene
        if (uri != null && target != null) {
            onPickImageForScene(target, uri)
        }
        photoTargetScene = null
    }

    if (project == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            StudioCard {
                Text("Belum Ada Proyek Aktif", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Buat proyek video AI baru dari satu prompt untuk mulai mengedit storyboard.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted,
                )
                Spacer(Modifier.height(16.dp))
                GradientPrimaryButton(
                    text = "Buat Video AI Baru",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = onGoCreatePrompt,
                )
            }
        }
        return
    }

    val totalDurationSec = scenes.sumOf { it.durationMs } / 1000f

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("storyboard_editor_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            StudioSectionHeader(
                title = "Storyboard Scene Editor",
                subtitle = project.title,
                trailing = {
                    NeonBadge(
                        text = "${scenes.size} Scene • ${String.format("%.1f", totalDurationSec)}s",
                        color = ElectricBlue,
                    )
                },
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onAddScene,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("add_scene_btn"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tambah Scene")
                }
                GradientPrimaryButton(
                    text = "Video Editor",
                    icon = Icons.Rounded.MovieCreation,
                    onClick = onOpenVideoEditor,
                    modifier = Modifier.weight(1f).testTag("storyboard_to_editor_btn"),
                )
            }
        }

        if (project.description.isNotBlank() || project.hashtags.isNotBlank()) {
            item {
                val ctx = LocalContext.current
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Deskripsi & Hashtag Otomatis", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        IconButton(
                            onClick = {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val text = "${project.description}\n\n${project.hashtags}".trim()
                                cm.setPrimaryClip(ClipData.newPlainText("Infoku Caption", text))
                                Toast.makeText(ctx, "Caption & hashtag disalin", Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin caption & hashtag", tint = ElectricBlue)
                        }
                    }
                    if (project.description.isNotBlank()) {
                        Text(project.description, style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                        Spacer(Modifier.height(6.dp))
                    }
                    if (project.hashtags.isNotBlank()) {
                        Text(project.hashtags, style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                    }
                }
            }
        }

        itemsIndexed(scenes, key = { _, item -> item.id }) { index, scene ->
            StudioCard(highlighted = index == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val imgFile = scene.imagePath?.let { File(it) }?.takeIf { it.exists() }
                    AsyncImage(
                        model = imgFile ?: R.drawable.img_empty_studio,
                        contentDescription = scene.title,
                        modifier = Modifier
                            .size(width = 86.dp, height = 112.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, NeonPurple.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            NeonBadge(text = "#${index + 1} • ${scene.durationMs / 1000f}s", color = CyberTeal)
                            Text(
                                text = scene.imageSource,
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = scene.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = scene.narrationText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Prompt Visual: ${scene.imagePrompt}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricBlue.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(Modifier.height(10.dp))
                // Action Toolbar (48.dp IconButtons for accessibility)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianElevated, RoundedCornerShape(12.dp)),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { editingScene = scene }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit naskah scene", tint = CrispWhite)
                    }
                    IconButton(onClick = { onRegenerateImage(scene) }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Generate ulang gambar", tint = ElectricBlue)
                    }
                    IconButton(onClick = {
                        photoTargetScene = scene
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Pilih foto galeri", tint = CyberTeal)
                    }
                    IconButton(onClick = { onOpenVoiceForScene(scene) }) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Edit suara TTS", tint = NeonPurple)
                    }
                    IconButton(onClick = { onDuplicateScene(scene) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplikasi scene", tint = SlateMuted)
                    }
                    IconButton(
                        enabled = index > 0,
                        onClick = { onMoveScene(index, index - 1) },
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Geser scene ke atas", tint = CrispWhite)
                    }
                    IconButton(
                        enabled = index < scenes.lastIndex,
                        onClick = { onMoveScene(index, index + 1) },
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Geser scene ke bawah", tint = CrispWhite)
                    }
                    IconButton(onClick = { onDeleteScene(scene) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus scene", tint = CyberRose)
                    }
                }
            }
        }
    }

    editingScene?.let { current ->
        SceneEditDialog(
            scene = current,
            onDismiss = { editingScene = null },
            onOpenImageStudio = {
                editingScene = null
                onOpenImageGenForScene(current)
            },
            onSave = { updated ->
                onUpdateScene(updated)
                editingScene = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SceneEditDialog(
    scene: SceneEntity,
    onDismiss: () -> Unit,
    onOpenImageStudio: () -> Unit,
    onSave: (SceneEntity) -> Unit,
) {
    var title by remember { mutableStateOf(scene.title) }
    var narration by remember { mutableStateOf(scene.narrationText) }
    var subtitle by remember { mutableStateOf(scene.subtitleText) }
    var imagePrompt by remember { mutableStateOf(scene.imagePrompt) }
    var durationMs by remember { mutableStateOf(scene.durationMs) }
    var transition by remember {
        mutableStateOf(
            runCatching { SceneTransition.valueOf(scene.transition) }.getOrDefault(SceneTransition.KEN_BURNS)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Scene #${scene.orderIndex + 1}") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul Scene") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = narration,
                        onValueChange = { narration = it },
                        label = { Text("Narasi Suara (TTS)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text("Teks Subtitle") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    OutlinedTextField(
                        value = imagePrompt,
                        onValueChange = { imagePrompt = it },
                        label = { Text("Prompt Gambar AI") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Durasi: ${durationMs / 1000f} detik")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { durationMs = (durationMs - 500L).coerceAtLeast(2000L) }) {
                                Text("-0.5s")
                            }
                            OutlinedButton(onClick = { durationMs = (durationMs + 500L).coerceAtMost(15000L) }) {
                                Text("+0.5s")
                            }
                        }
                    }
                }
                item {
                    Text("Efek Transisi & Gerak", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SceneTransition.entries.forEach { t ->
                            FilterChip(
                                selected = t == transition,
                                onClick = { transition = t },
                                label = { Text(t.label) },
                            )
                        }
                    }
                }
                item {
                    TextButton(onClick = onOpenImageStudio) {
                        Text("Buka di Image Generator Studio")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    scene.copy(
                        title = title.ifBlank { scene.title },
                        narrationText = narration,
                        subtitleText = subtitle.ifBlank { narration },
                        imagePrompt = imagePrompt,
                        durationMs = durationMs,
                        transition = transition.name,
                    )
                )
            }) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}
