package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ExportedVideoEntity
import com.example.data.local.ProjectEntity
import com.example.data.model.ContentTemplates
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.NeonBadge
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.CyberRose
import com.example.ui.theme.CyberTeal
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateMuted
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectLibraryScreen(
    projects: List<ProjectEntity>,
    exports: List<ExportedVideoEntity>,
    onOpenStoryboard: (Long) -> Unit,
    onOpenVideoEditor: (Long) -> Unit,
    onDuplicateProject: (ProjectEntity) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onDeleteExport: (ExportedVideoEntity) -> Unit,
    onCreateNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    val dateFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("id-ID")) }

    val filteredProjects = remember(projects, searchQuery) {
        if (searchQuery.isBlank()) projects
        else projects.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.prompt.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredExports = remember(exports, searchQuery) {
        if (searchQuery.isBlank()) exports
        else exports.filter { it.title.contains(searchQuery, ignoreCase = true) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("project_library_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            StudioSectionHeader(
                title = "Project Library",
                subtitle = "Semua proyek & hasil render MP4 tersimpan lokal",
            )
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text("Cari judul proyek atau topik...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("library_search_input"),
                shape = RoundedCornerShape(14.dp),
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Proyek (${filteredProjects.size})") },
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Export MP4 (${filteredExports.size})") },
                )
            }
        }

        if (selectedTab == 0) {
            if (filteredProjects.isEmpty()) {
                item {
                    StudioCard {
                        Text("Belum ada proyek tersimpan", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Spacer(Modifier.height(6.dp))
                        Text("Mulai buat video AI otomatis untuk menyimpannya di perangkat.", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                        Spacer(Modifier.height(12.dp))
                        GradientPrimaryButton(
                            text = "Buat Video Baru",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = onCreateNew,
                        )
                    }
                }
            } else {
                items(filteredProjects, key = { it.id }) { proj ->
                    val tpl = ContentTemplates.findById(proj.templateId)
                    StudioCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val coverFile = proj.coverImagePath?.let { File(it) }?.takeIf { it.exists() }
                            AsyncImage(
                                model = coverFile ?: R.drawable.img_empty_studio,
                                contentDescription = proj.title,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                NeonBadge(text = tpl.name, color = ElectricBlue)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = proj.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrispWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${dateFmt.format(Date(proj.updatedAt))} • ${proj.aiEngineUsed}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { onOpenStoryboard(proj.id) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.ViewCarousel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Scene")
                            }
                            OutlinedButton(
                                onClick = { onOpenVideoEditor(proj.id) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Editor")
                            }
                            IconButton(onClick = { onDuplicateProject(proj) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplikasi proyek", tint = SlateMuted)
                            }
                            IconButton(onClick = { onDeleteProject(proj.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus proyek", tint = CyberRose)
                            }
                        }
                    }
                }
            }
        } else {
            if (filteredExports.isEmpty()) {
                item {
                    StudioCard {
                        Text("Belum ada video MP4 diexport", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Spacer(Modifier.height(6.dp))
                        Text("Buka Video Editor lalu tekan Export Video MP4.", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                    }
                }
            } else {
                items(filteredExports, key = { it.id }) { exp ->
                    val file = File(exp.filePath)
                    StudioCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                NeonBadge(text = "${exp.resolution} • ${exp.fps} FPS", color = CyberTeal)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = exp.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrispWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${exp.fileSizeBytes / 1024} KB • ${exp.durationMs / 1000f}s • ${dateFmt.format(Date(exp.createdAt))}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SlateMuted,
                                )
                            }
                            Row {
                                IconButton(
                                    enabled = file.exists(),
                                    onClick = {
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "video/mp4")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    },
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Putar MP4", tint = ElectricBlue)
                                }
                                IconButton(
                                    enabled = file.exists(),
                                    onClick = {
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "video/mp4"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Bagikan MP4"))
                                    },
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Bagikan MP4", tint = CrispWhite)
                                }
                                IconButton(onClick = { onDeleteExport(exp) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus export", tint = CyberRose)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
