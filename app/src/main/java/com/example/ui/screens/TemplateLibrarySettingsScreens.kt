package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.engine.TimelineEngine
import com.example.model.AppSettings
import com.example.model.CustomTemplateSummary
import com.example.model.DanteCatalogs
import com.example.model.MediaAsset
import com.example.model.MediaKind
import com.example.ui.components.StudioPill
import com.example.ui.components.StudioSectionCard
import com.example.ui.theme.ClipAudio
import com.example.ui.theme.ClipImage
import com.example.ui.theme.ClipVideo
import com.example.ui.theme.DanteAccent
import com.example.ui.theme.DanteAccentText
import com.example.ui.theme.DanteDanger
import com.example.ui.theme.DanteLine
import com.example.ui.theme.DanteMuted
import com.example.ui.theme.DantePanel
import com.example.ui.theme.DantePanelAlt
import com.example.ui.theme.DanteText
import com.example.ui.viewmodel.DanteViewModel

@Composable
fun TemplateScreen(
    viewModel: DanteViewModel,
    customTemplates: List<CustomTemplateSummary> = emptyList(),
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf("Semua") }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "Semua") DanteCatalogs.OFFLINE_TEMPLATES
        else DanteCatalogs.OFFLINE_TEMPLATES.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Template Offline", style = MaterialTheme.typography.headlineMedium)
                Text("${filtered.size} template siap pakai tanpa internet atau watermark.", style = MaterialTheme.typography.bodySmall)
                CustomTemplateBadge(count = customTemplates.size)
            }
        }
        if (customTemplates.isNotEmpty()) {
            item {
                Text("Template Saya", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            }
            items(customTemplates, key = { it.id }) { ct ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = DantePanelAlt,
                    border = BorderStroke(1.dp, DanteAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(DantePanel),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!ct.thumbnailUri.isNullOrBlank()) {
                                    AsyncImage(model = ct.thumbnailUri, contentDescription = ct.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Icon(Icons.Outlined.Movie, contentDescription = null, tint = DanteAccent)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ct.name, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${ct.aspectId} • ${ct.clipCount} klip • ${TimelineEngine.formatDuration(ct.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            IconButton(onClick = { viewModel.deleteCustomTemplate(ct.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus template", tint = DanteDanger)
                            }
                        }
                        Button(
                            onClick = { viewModel.useCustomTemplate(ct) },
                            colors = ButtonDefaults.buttonColors(containerColor = DanteAccent, contentColor = DanteAccentText),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("Gunakan Template Saya", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DanteCatalogs.TEMPLATE_CATEGORIES) { cat ->
                    StudioPill(
                        label = cat,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                    )
                }
            }
        }
        items(filtered, key = { it.id }) { tpl ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = DantePanel,
                border = BorderStroke(1.dp, DanteLine),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .background(Color(tpl.accentHex).copy(alpha = 0.22f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.PlayCircle, contentDescription = null, tint = Color(tpl.accentHex), modifier = Modifier.size(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(tpl.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(
                                "${tpl.category} • ${tpl.aspectId} • ${tpl.slots.size} klip • ${TimelineEngine.formatDuration(tpl.totalDurationMs)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .background(DantePanelAlt, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text("Transisi: ${tpl.transitionKind}", style = MaterialTheme.typography.labelSmall)
                        }
                        Box(
                            modifier = Modifier
                                .background(DantePanelAlt, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text("${tpl.texts.size} teks", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Button(
                        onClick = { viewModel.useTemplate(tpl) },
                        colors = ButtonDefaults.buttonColors(containerColor = DanteAccent, contentColor = DanteAccentText),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("use_template_${tpl.id}"),
                    ) {
                        Text("Gunakan Template", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun MediaLibraryScreen(
    viewModel: DanteViewModel,
    mediaAssets: List<MediaAsset>,
    modifier: Modifier = Modifier,
) {
    var filter by remember { mutableStateOf<MediaKind?>(null) }
    val filtered = remember(mediaAssets, filter) {
        if (filter == null) mediaAssets else mediaAssets.filter { it.kind == filter }
    }

    val visualPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(12)
    ) { uris ->
        viewModel.importMediaToLibrary(uris)
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importMediaToLibrary(listOf(uri), forcedKind = MediaKind.AUDIO)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Pustaka Media", style = MaterialTheme.typography.headlineMedium)
                Text("${mediaAssets.size} file tersedia secara lokal di perangkat.", style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        visualPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DanteAccent, contentColor = DanteAccentText),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("import_visual_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Video/Foto", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    border = BorderStroke(1.dp, DanteLine),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("import_audio_button"),
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = DanteAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Audio", color = DanteText, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { StudioPill("Semua", selected = filter == null, onClick = { filter = null }) }
                items(MediaKind.entries) { kind ->
                    StudioPill(kind.label, selected = filter == kind, onClick = { filter = kind })
                }
            }
        }
        items(filtered, key = { it.id }) { asset ->
            val kindColor = when (asset.kind) {
                MediaKind.VIDEO -> ClipVideo
                MediaKind.IMAGE -> ClipImage
                MediaKind.AUDIO -> ClipAudio
            }
            Surface(
                onClick = { viewModel.addLibraryAssetToActiveTimeline(asset) },
                shape = RoundedCornerShape(16.dp),
                color = DantePanel,
                border = BorderStroke(1.dp, DanteLine),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(kindColor.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!asset.thumbnailUri.isNullOrBlank()) {
                            AsyncImage(
                                model = asset.thumbnailUri,
                                contentDescription = asset.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            val icon = when (asset.kind) {
                                MediaKind.VIDEO -> Icons.Outlined.Movie
                                MediaKind.IMAGE -> Icons.Outlined.Image
                                MediaKind.AUDIO -> Icons.Outlined.AudioFile
                            }
                            Icon(icon, contentDescription = null, tint = kindColor, modifier = Modifier.size(28.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(asset.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            buildString {
                                append(asset.kind.label)
                                append(" • ")
                                append(TimelineEngine.formatDuration(asset.durationMs))
                                append(" • ")
                                append(TimelineEngine.formatFileSize(asset.sizeBytes))
                                if (asset.isSample) append(" • Sampel")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                        )
                    }
                    if (!asset.isSample) {
                        IconButton(onClick = { viewModel.deleteMediaAsset(asset.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus media", tint = DanteDanger)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: DanteViewModel,
    settings: AppSettings,
    cacheSizeBytes: Long,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Pengaturan", style = MaterialTheme.typography.headlineMedium)
                Text("Konfigurasi penyimpanan lokal & performa perangkat.", style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            StudioSectionCard(title = "Simpan Otomatis", subtitle = "Jeda penyimpanan otomatis timeline ke SQLite lokal") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5_000L to "5 detik", 15_000L to "15 detik", 30_000L to "30 detik", 60_000L to "1 menit").forEach { (ms, label) ->
                        StudioPill(
                            label = label,
                            selected = settings.autosaveIntervalMs == ms,
                            onClick = { viewModel.updateAutosave(ms) },
                        )
                    }
                }
            }
        }
        item {
            StudioSectionCard(title = "Resolusi Default", subtitle = "Ukuran proyek baru saat dimulai") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("720p", "1080p", "4K").forEach { res ->
                        StudioPill(
                            label = res,
                            selected = settings.defaultResolution == res,
                            onClick = { viewModel.updateDefaultResolution(res) },
                        )
                    }
                }
            }
        }
        item {
            StudioSectionCard(title = "Proxy & Performa", subtitle = "Bantu pratinjau tetap mulus di perangkat menengah") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Proxy Otomatis", style = MaterialTheme.typography.titleMedium)
                        Text("Gunakan resolusi lebih ringan untuk scrubbing cepat", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = settings.autoProxy,
                        onCheckedChange = { viewModel.updateAutoProxy(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = DanteAccentText, checkedTrackColor = DanteAccent),
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(360, 540, 720).forEach { h ->
                        StudioPill(
                            label = "${h}p",
                            selected = settings.proxyHeight == h,
                            onClick = { viewModel.updateProxyHeight(h) },
                        )
                    }
                }
            }
        }
        item {
            StudioSectionCard(
                title = "Batas Cache",
                subtitle = "Digunakan saat ini: ${TimelineEngine.formatFileSize(cacheSizeBytes)}",
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        256L * 1000L * 1000L to "256 MB",
                        512L * 1000L * 1000L to "512 MB",
                        1000L * 1000L * 1000L to "1 GB",
                    ).forEach { (bytes, label) ->
                        StudioPill(
                            label = label,
                            selected = settings.cacheLimitBytes == bytes,
                            onClick = { viewModel.updateCacheLimit(bytes) },
                        )
                    }
                }
                OutlinedButton(
                    onClick = { viewModel.clearCache() },
                    border = BorderStroke(1.dp, DanteLine),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clear_cache_button"),
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = DanteAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Bersihkan Cache", color = DanteText, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            StudioSectionCard(title = "Tentang Dante Cut", subtitle = "v1.6.0 • Native Kotlin & Jetpack Compose") {
                Text(
                    "Seluruh pemrosesan proyek, LUT 3D (.cube), subtitle SRT, audio, dan ekspor MP4 melalui Media3 berjalan sepenuhnya offline tanpa watermark.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
