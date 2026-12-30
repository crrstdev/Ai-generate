package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ProjectEntity
import com.example.data.local.StudioSettings
import com.example.data.model.ContentTemplate
import com.example.data.model.ContentTemplates
import com.example.system.DeviceMetrics
import com.example.ui.components.NeonBadge
import com.example.ui.components.StudioCard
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
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SlateMuted
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ShowcaseSlide(
    val title: String,
    val description: String,
    val ctaLabel: String,
    val actionType: Int,
)

@Composable
fun DashboardScreen(
    projects: List<ProjectEntity>,
    metrics: DeviceMetrics,
    settings: StudioSettings,
    onCreateFromPrompt: (String?) -> Unit,
    onOpenStoryboard: (Long?) -> Unit,
    onOpenImageGen: () -> Unit,
    onOpenVideoEditor: (Long?) -> Unit,
    onOpenVoiceGen: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeSlide by remember { mutableIntStateOf(0) }
    val slides = remember {
        listOf(
            ShowcaseSlide(
                title = "Generate Videos",
                description = "Tulis satu ide atau topik, biar AI merangkai naskah, visual, TTS & subtitle.",
                ctaLabel = "Try",
                actionType = 0,
            ),
            ShowcaseSlide(
                title = "Image to Video",
                description = "Gabungkan Start & End keyframe atau foto galeri dengan gerakan Ken Burns.",
                ctaLabel = "Buka",
                actionType = 1,
            ),
            ShowcaseSlide(
                title = "Timeline & Render MP4",
                description = "Atur kurva transisi, musik latar, subtitle animasi, dan export 1080p MP4.",
                ctaLabel = "Editor",
                actionType = 2,
            ),
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Reference-inspired Studio Top Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val emblemPreview = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_launcher_emblem)
                    } else null
                    AsyncImage(
                        model = R.drawable.img_launcher_emblem,
                        contentDescription = "Infoku AI Studio",
                        placeholder = emblemPreview,
                        error = emblemPreview,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.dp, NeonPurple, CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Infoku AI",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrispWhite,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(CyberAmber)
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "Gratis",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianBg,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("dashboard_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = "Pengaturan & Hybrid AI",
                            tint = CrispWhite,
                        )
                    }
                }
            }
        }

        // Bold Studio Greeting Headline (matching reference layout)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Mulai dengan Infoku AI",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CrispWhite,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Gunakan studio video otomatis & model lokal gratis.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = SlateMuted,
                )
            }
        }

        // Fanned 3-Card Deck + "Generate Videos" Spotlight Card
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    NeonPurple.copy(alpha = 0.22f),
                                    ElectricBlue.copy(alpha = 0.08f),
                                    Color.Transparent,
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val leftModel = projects.getOrNull(1)?.coverImagePath?.let { File(it) }?.takeIf { it.exists() }
                        ?: R.drawable.img_empty_studio
                    val centerModel = projects.getOrNull(0)?.coverImagePath?.let { File(it) }?.takeIf { it.exists() }
                        ?: R.drawable.img_studio_hero
                    val rightModel = projects.getOrNull(2)?.coverImagePath?.let { File(it) }?.takeIf { it.exists() }
                        ?: R.drawable.img_launcher_emblem

                    // Left Tilted Card
                    Box(
                        modifier = Modifier
                            .offset(x = (-78).dp, y = 10.dp)
                            .size(width = 106.dp, height = 132.dp)
                            .graphicsLayer { rotationZ = -10f }
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.5.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                            .clickable { activeSlide = 1 },
                    ) {
                        AsyncImage(
                            model = leftModel,
                            contentDescription = "Preview kiri",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }

                    // Right Tilted Card
                    Box(
                        modifier = Modifier
                            .offset(x = 78.dp, y = 10.dp)
                            .size(width = 106.dp, height = 132.dp)
                            .graphicsLayer { rotationZ = 10f }
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.5.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                            .clickable { activeSlide = 2 },
                    ) {
                        AsyncImage(
                            model = rightModel,
                            contentDescription = "Preview kanan",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }

                    // Center Featured Card
                    Box(
                        modifier = Modifier
                            .zIndex(2f)
                            .size(width = 122.dp, height = 152.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(2.dp, ElectricBlue.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                            .clickable { onCreateFromPrompt(null) },
                    ) {
                        AsyncImage(
                            model = centerModel,
                            contentDescription = "Studio Showcase",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }

                val slide = slides[activeSlide]
                Spacer(Modifier.height(6.dp))
                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = CrispWhite,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))

                // Spotlight Prompt Callout Card with Crisp White Pill CTA ("Try")
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = slide.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = {
                                when (slide.actionType) {
                                    0 -> onCreateFromPrompt(null)
                                    1 -> onOpenImageGen()
                                    else -> onOpenVideoEditor(projects.firstOrNull()?.id)
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrispWhite,
                                contentColor = ObsidianBg,
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("dashboard_create_video_btn"),
                        ) {
                            Text(
                                text = slide.ctaLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    slides.forEachIndexed { idx, _ ->
                        val active = idx == activeSlide
                        Box(
                            modifier = Modifier
                                .size(width = if (active) 18.dp else 7.dp, height = 7.dp)
                                .clip(CircleShape)
                                .background(if (active) CrispWhite else ObsidianBorder)
                                .clickable { activeSlide = idx },
                        )
                    }
                }
            }
        }

        // Colorful Tabbed "Recent session" Folder Cards (matching reference bottom folders!)
        item {
            StudioSectionHeader(
                title = "Sesi Terbaru",
                subtitle = if (projects.isEmpty()) "Proyek lokal siap dibuat" else "${projects.size} proyek tersimpan di perangkat",
                trailing = {
                    if (projects.isNotEmpty()) {
                        Surface(
                            onClick = onOpenLibrary,
                            shape = CircleShape,
                            color = ObsidianElevated,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Library", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Buka Library",
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                },
            )
            Spacer(Modifier.height(10.dp))

            val folderColors = remember {
                listOf(
                    Color(0xFF3A86FF), // Electric Blue folder
                    Color(0xFFFFB703), // Warm Amber folder
                    Color(0xFFC77DFF), // Neon Purple folder
                    Color(0xFF00F5D4), // Cyber Teal folder
                )
            }
            val dateFmt = remember { SimpleDateFormat("d MMM", Locale.forLanguageTag("id-ID")) }

            if (projects.isEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(ContentTemplates.all.take(3)) { idx, tpl ->
                        StudioFolderCard(
                            folderColor = folderColors[idx % folderColors.size],
                            title = tpl.name,
                            subtitle = "Template Siap Pakai",
                            imageModel = R.drawable.img_empty_studio,
                            onClick = { onCreateFromPrompt(tpl.id) },
                        )
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(projects.take(6), key = { _, p -> p.id }) { idx, proj ->
                        val cover = proj.coverImagePath?.let { File(it) }?.takeIf { it.exists() }
                            ?: R.drawable.img_empty_studio
                        StudioFolderCard(
                            folderColor = folderColors[idx % folderColors.size],
                            title = proj.title,
                            subtitle = "${dateFmt.format(Date(proj.updatedAt))} · ${proj.aspectRatio.take(3)}",
                            imageModel = cover,
                            onClick = { onOpenStoryboard(proj.id) },
                        )
                    }
                }
            }
        }

        // Studio Quick Modules
        item {
            StudioSectionHeader(
                title = "Alat Studio Cepat",
                subtitle = "Akses langsung storyboard, gambar, video & TTS",
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickModuleTile(
                    title = "Storyboard",
                    icon = Icons.Rounded.ViewCarousel,
                    accent = NeonPurple,
                    onClick = { onOpenStoryboard(projects.firstOrNull()?.id) },
                    modifier = Modifier.weight(1f).testTag("quick_storyboard_btn"),
                )
                QuickModuleTile(
                    title = "Image AI",
                    icon = Icons.Rounded.Brush,
                    accent = ElectricBlue,
                    onClick = onOpenImageGen,
                    modifier = Modifier.weight(1f).testTag("quick_image_btn"),
                )
                QuickModuleTile(
                    title = "Editor MP4",
                    icon = Icons.Rounded.MovieCreation,
                    accent = CyberTeal,
                    onClick = { onOpenVideoEditor(projects.firstOrNull()?.id) },
                    modifier = Modifier.weight(1f).testTag("quick_editor_btn"),
                )
                QuickModuleTile(
                    title = "Suara TTS",
                    icon = Icons.Rounded.RecordVoiceOver,
                    accent = CyberAmber,
                    onClick = onOpenVoiceGen,
                    modifier = Modifier.weight(1f).testTag("quick_voice_btn"),
                )
            }
        }

        // 9 Content Templates Carousel
        item {
            StudioSectionHeader(
                title = "9 Template Konten Otomatis",
                subtitle = "Berita, teknologi, edukasi, sejarah, horor & viral",
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ContentTemplates.all, key = { it.id }) { template ->
                    TemplatePillCard(
                        template = template,
                        onClick = { onCreateFromPrompt(template.id) },
                    )
                }
            }
        }

        // Real Device RAM / CPU Telemetry Card
        item {
            StudioCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${metrics.deviceModel} • ${settings.aiProviderMode.label}",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    NeonBadge(text = "${metrics.cpuCores} Core", color = CyberTeal)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TelemetryChip(
                        label = "RAM Bebas",
                        value = "${metrics.availableRamMb}/${metrics.totalRamMb} MB",
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryChip(
                        label = "Storage",
                        value = String.format("%.1f GB", metrics.freeStorageMb / 1024f),
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryChip(
                        label = "Paralel",
                        value = "${settings.maxParallelTasks} Task",
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(metrics.optimizationTier, style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                }
            }
        }
    }
}

@Composable
private fun StudioFolderCard(
    folderColor: Color,
    title: String,
    subtitle: String,
    imageModel: Any,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(154.dp)
            .clickable(onClick = onClick),
    ) {
        // Folder tab notch
        Box(
            modifier = Modifier
                .width(64.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                .background(folderColor),
        )
        // Folder body with tucked thumbnail
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(folderColor, folderColor.copy(alpha = 0.82f))
                    )
                )
                .padding(8.dp),
        ) {
            AsyncImage(
                model = imageModel,
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = ObsidianBg,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ObsidianBg.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TelemetryChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(ObsidianSurface, RoundedCornerShape(12.dp))
            .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = CrispWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickModuleTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(accent.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = CrispWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TemplatePillCard(
    template: ContentTemplate,
    onClick: () -> Unit,
) {
    val accent = Color(template.accentHex)
    Box(
        modifier = Modifier
            .width(176.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianSurface)
            .border(1.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("template_card_${template.id}"),
    ) {
        Column {
            NeonBadge(text = template.defaultBgm.label, color = accent)
            Spacer(Modifier.height(8.dp))
            Text(
                text = template.name,
                style = MaterialTheme.typography.titleMedium,
                color = CrispWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = template.shortDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
