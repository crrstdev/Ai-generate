package com.example.ui.screens

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ProjectEntity
import com.example.data.local.SceneEntity
import com.example.data.model.AspectRatioOption
import com.example.data.model.BgmPreset
import com.example.data.model.FpsOption
import com.example.data.model.ResolutionOption
import com.example.data.model.SceneTransition
import com.example.data.model.SubtitleAnimation
import com.example.data.model.SubtitleStyle
import com.example.media.VideoExportProgress
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioProgressBar
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberRose
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateMuted
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.sin

private enum class EditorDockTool(val label: String, val icon: ImageVector) {
    AUDIO("Audio", Icons.Rounded.MusicNote),
    TEXT("Teks", Icons.Rounded.TextFields),
    EFFECTS("Efek", Icons.Rounded.AutoFixHigh),
    ANIMATE("Animasi", Icons.Rounded.Animation),
    FORMAT("Format", Icons.Rounded.AspectRatio),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoEditorScreen(
    project: ProjectEntity?,
    scenes: List<SceneEntity>,
    exportProgress: VideoExportProgress,
    onUpdateProject: ((ProjectEntity) -> ProjectEntity) -> Unit,
    onUpdateScene: (SceneEntity) -> Unit,
    onExportMp4: () -> Unit,
    onCancelExport: () -> Unit,
    onGoCreatePrompt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    if (project == null || scenes.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            StudioCard {
                Text("Belum Ada Timeline Video", style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Buat proyek AI terlebih dahulu untuk mengedit rasio, transisi, audio, subtitle, dan export MP4.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted,
                )
                Spacer(Modifier.height(16.dp))
                GradientPrimaryButton(
                    text = "Buat Video AI",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = onGoCreatePrompt,
                )
            }
        }
        return
    }

    var selectedSceneIndex by remember { mutableIntStateOf(0) }
    val safeIndex = selectedSceneIndex.coerceIn(0, scenes.lastIndex)
    val currentScene = scenes[safeIndex]

    var isPreviewPlaying by remember { mutableStateOf(false) }
    var previewStepProgress by remember { mutableFloatStateOf(0f) }
    var showExportedPlayer by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf(EditorDockTool.AUDIO) }
    var showResMenu by remember { mutableStateOf(false) }

    val exportedFile = (exportProgress.outputFilePath ?: project.lastExportPath)
        ?.let { File(it) }
        ?.takeIf { it.exists() && it.length() > 0 }

    val aspectOption = runCatching { AspectRatioOption.valueOf(project.aspectRatio) }
        .getOrDefault(AspectRatioOption.PORTRAIT_9_16)
    val resOption = runCatching { ResolutionOption.valueOf(project.resolution) }
        .getOrDefault(ResolutionOption.HD_720P)
    val subStyle = runCatching { SubtitleStyle.valueOf(project.subtitleStyle) }
        .getOrDefault(SubtitleStyle.NEON_CYBER)
    val subAnim = runCatching { SubtitleAnimation.valueOf(project.subtitleAnimation) }
        .getOrDefault(SubtitleAnimation.POP)
    val bgmPreset = runCatching { BgmPreset.valueOf(project.bgmPreset) }
        .getOrDefault(BgmPreset.CYBER_PULSE)

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            onUpdateProject {
                it.copy(bgmPreset = BgmPreset.CUSTOM_FILE.name, customBgmUri = uri.toString())
            }
        }
    }

    val previewMediaPlayer = remember { MediaPlayer() }
    DisposableEffect(Unit) {
        onDispose { runCatching { previewMediaPlayer.release() } }
    }

    LaunchedEffect(isPreviewPlaying, safeIndex, currentScene.id) {
        if (!isPreviewPlaying) {
            runCatching { if (previewMediaPlayer.isPlaying) previewMediaPlayer.stop() }
            previewStepProgress = 0f
            return@LaunchedEffect
        }
        val wavFile = currentScene.audioPath?.let { File(it) }?.takeIf { it.exists() }
        if (wavFile != null && project.narrationVolume > 0.05f) {
            runCatching {
                previewMediaPlayer.reset()
                previewMediaPlayer.setDataSource(wavFile.absolutePath)
                previewMediaPlayer.setVolume(project.narrationVolume, project.narrationVolume)
                previewMediaPlayer.prepare()
                previewMediaPlayer.start()
            }
        }
        val stepMs = 50L
        val total = currentScene.durationMs.coerceAtLeast(2000L)
        var elapsed = 0L
        while (isPreviewPlaying && elapsed < total) {
            previewStepProgress = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            delay(stepMs)
            elapsed += stepMs
        }
        if (isPreviewPlaying) {
            if (safeIndex < scenes.lastIndex) {
                selectedSceneIndex = safeIndex + 1
            } else {
                selectedSceneIndex = 0
                isPreviewPlaying = false
            }
        }
    }

    val exoPlayer = remember(exportedFile?.absolutePath, showExportedPlayer) {
        if (showExportedPlayer && exportedFile != null) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.fromFile(exportedFile)))
                prepare()
                playWhenReady = true
            }
        } else null
    }
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer?.release() }
    }

    val motionTransition = runCatching { SceneTransition.valueOf(currentScene.transition) }
        .getOrDefault(SceneTransition.KEN_BURNS)
    val animProgress by animateFloatAsState(
        targetValue = if (isPreviewPlaying) previewStepProgress else 0.15f,
        animationSpec = tween(durationMillis = 80, easing = LinearEasing),
        label = "motion_preview",
    )

    val totalDurationMs = scenes.sumOf { it.durationMs }.coerceAtLeast(1000L)
    val priorMs = scenes.take(safeIndex).sumOf { it.durationMs }
    val currentTimeMs = priorMs + (currentScene.durationMs * animProgress).toLong()
    val overallPlayheadFraction = (currentTimeMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("video_editor_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top Editor Bar: Title + Resolution Pill ("720p v") + Crisp White "Render" Pill (matching reference left screen!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${aspectOption.label} • ${project.fps} FPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                    )
                }

                Spacer(Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box {
                        Surface(
                            onClick = { showResMenu = true },
                            shape = CircleShape,
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, ObsidianBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(resOption.label, style = MaterialTheme.typography.labelMedium, color = CrispWhite)
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                        DropdownMenu(expanded = showResMenu, onDismissRequest = { showResMenu = false }) {
                            ResolutionOption.entries.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text("${r.label} · ${r.badge}") },
                                    onClick = {
                                        onUpdateProject { it.copy(resolution = r.name) }
                                        showResMenu = false
                                    },
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onExportMp4,
                        enabled = !exportProgress.isExporting,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrispWhite,
                            contentColor = ObsidianBg,
                            disabledContainerColor = ObsidianElevated,
                            disabledContentColor = SlateMuted,
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("export_mp4_btn"),
                    ) {
                        Text(
                            text = if (exportProgress.isExporting) "Rendering" else "Render",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Video Preview Monitor
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(
                        when (aspectOption) {
                            AspectRatioOption.PORTRAIT_9_16 -> 9f / 12.5f
                            AspectRatioOption.LANDSCAPE_16_9 -> 16f / 9.5f
                            AspectRatioOption.SQUARE_1_1 -> 1.12f
                        }
                    )
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (showExportedPlayer && exoPlayer != null) {
                    AndroidView(
                        factory = { ctx -> PlayerView(ctx).apply { player = exoPlayer } },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val imgFile = currentScene.imagePath?.let { File(it) }?.takeIf { it.exists() }
                    AsyncImage(
                        model = imgFile ?: R.drawable.img_studio_hero,
                        contentDescription = currentScene.title,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                when (motionTransition) {
                                    SceneTransition.ZOOM_IN -> {
                                        val s = 1f + 0.14f * animProgress
                                        scaleX = s; scaleY = s
                                    }
                                    SceneTransition.ZOOM_OUT -> {
                                        val s = 1.15f - 0.15f * animProgress
                                        scaleX = s; scaleY = s
                                    }
                                    SceneTransition.PAN_LEFT -> {
                                        scaleX = 1.14f; scaleY = 1.14f
                                        translationX = (0.5f - animProgress) * 48f
                                    }
                                    SceneTransition.PAN_RIGHT -> {
                                        scaleX = 1.14f; scaleY = 1.14f
                                        translationX = (animProgress - 0.5f) * 48f
                                    }
                                    SceneTransition.KEN_BURNS -> {
                                        val s = 1.04f + 0.12f * animProgress
                                        scaleX = s; scaleY = s
                                        translationX = (animProgress - 0.5f) * 26f
                                    }
                                    SceneTransition.FADE_IN -> {
                                        val s = 1.08f - 0.08f * animProgress
                                        scaleX = s; scaleY = s
                                        alpha = if (isPreviewPlaying) (animProgress * 3.5f).coerceIn(0.15f, 1f) else 1f
                                    }
                                    SceneTransition.PULSE -> {
                                        val s = 1.04f + 0.05f * sin(animProgress * Math.PI * 2.0).toFloat()
                                        scaleX = s; scaleY = s
                                    }
                                }
                            },
                        contentScale = ContentScale.Crop,
                    )

                    if (project.watermarkEnabled && project.watermarkText.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .background(Color(0x990A0A14), RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = project.watermarkText,
                                style = MaterialTheme.typography.labelSmall,
                                color = CrispWhite,
                            )
                        }
                    }

                    val subText = currentScene.subtitleText.ifBlank { currentScene.narrationText }
                    val shownSub = if (subAnim == SubtitleAnimation.TYPEWRITER && isPreviewPlaying) {
                        val chars = (subText.length * (animProgress * 1.4f).coerceIn(0.1f, 1f)).toInt()
                        subText.take(chars)
                    } else subText

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                            .background(
                                color = when (subStyle) {
                                    SubtitleStyle.NEWS_TICKER -> NeonPurple.copy(alpha = 0.88f)
                                    else -> Color(0xCC07070D)
                                },
                                shape = RoundedCornerShape(10.dp),
                            )
                            .border(
                                width = if (subStyle == SubtitleStyle.NEON_CYBER) 1.dp else 0.dp,
                                color = ElectricBlue,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = shownSub,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = when (subStyle) {
                                SubtitleStyle.VIRAL_YELLOW -> Color(0xFFFFE033)
                                SubtitleStyle.NEON_CYBER -> ElectricBlue
                                else -> CrispWhite
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Transport Controls: [▶] 00:03 / 00:27  [Fullscreen/MP4]
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            showExportedPlayer = false
                            isPreviewPlaying = !isPreviewPlaying
                        },
                        modifier = Modifier.testTag("editor_play_preview_btn"),
                    ) {
                        Icon(
                            imageVector = if (isPreviewPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPreviewPlaying) "Jeda" else "Putar",
                            tint = CrispWhite,
                        )
                    }
                    Text(
                        text = "${formatTimecode(currentTimeMs)} / ${formatTimecode(totalDurationMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted,
                    )
                }

                if (exportedFile != null) {
                    IconButton(
                        onClick = {
                            isPreviewPlaying = false
                            showExportedPlayer = !showExportedPlayer
                        },
                    ) {
                        Icon(
                            imageVector = if (showExportedPlayer) Icons.Rounded.Fullscreen else Icons.Rounded.VideoFile,
                            contentDescription = "Beralih Putar MP4",
                            tint = if (showExportedPlayer) CyberTeal else CrispWhite,
                        )
                    }
                }
            }
        }

        // Filmstrip Multi-Scene Timeline with Active Golden/Neon Bracket & Second Ticks
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    .padding(10.dp),
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(scenes, key = { _, s -> s.id }) { idx, sc ->
                        val active = idx == safeIndex
                        val thumb = sc.imagePath?.let { File(it) }?.takeIf { it.exists() }
                        Box(
                            modifier = Modifier
                                .size(width = 76.dp, height = 52.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) CyberAmber else ObsidianBorder,
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .clickable {
                                    showExportedPlayer = false
                                    selectedSceneIndex = idx
                                },
                        ) {
                            AsyncImage(
                                model = thumb ?: R.drawable.img_studio_hero,
                                contentDescription = sc.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .background(Color(0xAA07070D))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = "${idx + 1} · ${sc.durationMs / 1000f}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) CyberAmber else CrispWhite,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                // Time tick labels matching reference 0:00  0:02  0:04 ...
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val steps = 5
                    for (i in 0..steps) {
                        val ms = (totalDurationMs * i) / steps
                        Text(
                            text = formatTimecode(ms),
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                        )
                    }
                }
            }
        }

        // Interactive Motion & Volume Keyframe Curve Canvas (matching reference Bézier graph!)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Horizontal subtle grid lines
                    for (row in 1..3) {
                        val gy = (h * row) / 4f
                        drawLine(
                            color = ObsidianBorder.copy(alpha = 0.65f),
                            start = Offset(0f, gy),
                            end = Offset(w, gy),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    // Compute keyframe points per scene based on transition dynamics
                    val pts = scenes.mapIndexed { idx, sc ->
                        val x = if (scenes.size <= 1) w / 2f else (idx.toFloat() / (scenes.size - 1)) * w
                        val t = runCatching { SceneTransition.valueOf(sc.transition) }.getOrDefault(SceneTransition.KEN_BURNS)
                        val normY = when (t) {
                            SceneTransition.ZOOM_IN -> 0.25f
                            SceneTransition.ZOOM_OUT -> 0.68f
                            SceneTransition.PAN_LEFT -> 0.42f
                            SceneTransition.PAN_RIGHT -> 0.56f
                            SceneTransition.KEN_BURNS -> 0.34f
                            SceneTransition.FADE_IN -> 0.48f
                            SceneTransition.PULSE -> 0.18f
                        }
                        Offset(x, h * normY)
                    }

                    if (pts.size >= 2) {
                        val curvePath = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 0 until pts.lastIndex) {
                                val p0 = pts[i]
                                val p1 = pts[i + 1]
                                val cx = (p0.x + p1.x) / 2f
                                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                            }
                        }
                        drawPath(
                            path = curvePath,
                            brush = Brush.horizontalGradient(listOf(NeonPurple, ElectricBlue, CyberTeal)),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    // Playhead vertical needle
                    val headX = w * overallPlayheadFraction
                    drawLine(
                        color = CyberAmber,
                        start = Offset(headX, 0f),
                        end = Offset(headX, h),
                        strokeWidth = 1.8.dp.toPx(),
                    )

                    // Keyframe nodes
                    pts.forEachIndexed { idx, pt ->
                        val isSelected = idx == safeIndex
                        drawCircle(
                            color = if (isSelected) CyberAmber else CrispWhite,
                            radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
                            center = pt,
                        )
                        drawCircle(
                            color = ObsidianBg,
                            radius = if (isSelected) 2.5.dp.toPx() else 1.5.dp.toPx(),
                            center = pt,
                        )
                    }
                }
            }
        }

        // 5-Tool Studio Dock (Audio | Teks | Efek | Animasi | Format)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                EditorDockTool.entries.forEach { tool ->
                    val active = activeTool == tool
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) ObsidianElevated else Color.Transparent)
                            .clickable { activeTool = tool }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = tool.icon,
                            contentDescription = tool.label,
                            tint = if (active) ElectricBlue else SlateMuted,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tool.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) CrispWhite else SlateMuted,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
        }

        // Active Tool Inspector Panel
        item {
            StudioCard {
                when (activeTool) {
                    EditorDockTool.AUDIO -> {
                        Text("Mixer Narasi & Musik Latar", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Spacer(Modifier.height(8.dp))
                        Text("Volume Narasi: ${(project.narrationVolume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                        Slider(
                            value = project.narrationVolume,
                            onValueChange = { v -> onUpdateProject { it.copy(narrationVolume = v) } },
                        )
                        Text("Volume Musik Latar: ${(project.bgmVolume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                        Slider(
                            value = project.bgmVolume,
                            onValueChange = { v -> onUpdateProject { it.copy(bgmVolume = v) } },
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            BgmPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = bgmPreset == preset,
                                    onClick = {
                                        if (preset == BgmPreset.CUSTOM_FILE) {
                                            audioPicker.launch(arrayOf("audio/*"))
                                        } else {
                                            onUpdateProject { it.copy(bgmPreset = preset.name) }
                                        }
                                    },
                                    label = { Text(preset.label) },
                                )
                            }
                        }
                    }

                    EditorDockTool.TEXT -> {
                        Text("Subtitle & Watermark", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SubtitleStyle.entries.forEach { st ->
                                FilterChip(
                                    selected = subStyle == st,
                                    onClick = { onUpdateProject { it.copy(subtitleStyle = st.name) } },
                                    label = { Text(st.label) },
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SubtitleAnimation.entries.forEach { an ->
                                FilterChip(
                                    selected = subAnim == an,
                                    onClick = { onUpdateProject { it.copy(subtitleAnimation = an.name) } },
                                    label = { Text(an.label) },
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Watermark Opsional", style = MaterialTheme.typography.bodyLarge, color = CrispWhite)
                            Switch(
                                checked = project.watermarkEnabled,
                                onCheckedChange = { enabled -> onUpdateProject { it.copy(watermarkEnabled = enabled) } },
                            )
                        }
                        if (project.watermarkEnabled) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = project.watermarkText,
                                onValueChange = { txt -> onUpdateProject { it.copy(watermarkText = txt) } },
                                label = { Text("Teks Watermark") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    EditorDockTool.EFFECTS -> {
                        Text("Efek Transisi Scene #${safeIndex + 1}", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SceneTransition.entries.forEach { t ->
                                FilterChip(
                                    selected = currentScene.transition == t.name,
                                    onClick = { onUpdateScene(currentScene.copy(transition = t.name)) },
                                    label = { Text(t.label) },
                                )
                            }
                        }
                    }

                    EditorDockTool.ANIMATE -> {
                        Text("Durasi & Frame Rate", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Scene #${safeIndex + 1}: ${currentScene.durationMs / 1000f} dtk", color = CrispWhite)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    onUpdateScene(currentScene.copy(durationMs = (currentScene.durationMs - 500L).coerceAtLeast(2000L)))
                                }) { Text("-0.5s") }
                                OutlinedButton(onClick = {
                                    onUpdateScene(currentScene.copy(durationMs = (currentScene.durationMs + 500L).coerceAtMost(15000L)))
                                }) { Text("+0.5s") }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FpsOption.entries.forEach { f ->
                                FilterChip(
                                    selected = project.fps == f.fps,
                                    onClick = { onUpdateProject { it.copy(fps = f.fps) } },
                                    label = { Text(f.label) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    EditorDockTool.FORMAT -> {
                        Text("Rasio & Resolusi Output", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AspectRatioOption.entries.forEach { opt ->
                                FilterChip(
                                    selected = opt == aspectOption,
                                    onClick = { onUpdateProject { it.copy(aspectRatio = opt.name) } },
                                    label = { Text(opt.label) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ResolutionOption.entries.forEach { r ->
                                FilterChip(
                                    selected = r == resOption,
                                    onClick = { onUpdateProject { it.copy(resolution = r.name) } },
                                    label = { Text("${r.label} (${r.badge})") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Export MP4 Progress & Share Banner
        item {
            AnimatedVisibility(visible = exportProgress.isExporting || exportProgress.error != null || exportProgress.outputFilePath != null) {
                StudioCard(highlighted = true) {
                    if (exportProgress.error != null) {
                        Text("Gagal Render: ${exportProgress.error}", color = CyberRose)
                    } else if (exportProgress.isExporting) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(exportProgress.stageLabel, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Text("${(exportProgress.progress * 100).toInt()}%", color = ElectricBlue)
                        }
                        Spacer(Modifier.height(8.dp))
                        StudioProgressBar(progress = exportProgress.progress)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = onCancelExport) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Batalkan Export")
                        }
                    } else if (exportedFile != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = CyberTeal)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("MP4 Siap Dipublikasikan!", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                                Text(
                                    text = "${exportedFile.name} (${exportedFile.length() / 1024} KB)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SlateMuted,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    isPreviewPlaying = false
                                    showExportedPlayer = true
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.VideoFile, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Putar MP4")
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareUri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        exportedFile,
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, shareUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Bagikan Video MP4"))
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Bagikan")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun formatTimecode(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format("%02d:%02d", mins, secs)
}
