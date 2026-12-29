package com.example.ui.screens

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MergeType
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import com.example.engine.TimelineEngine
import com.example.model.ColorGrade
import com.example.model.ConcatCatalogs
import com.example.model.DanteCatalogs
import com.example.model.DockCategoryId
import com.example.model.ExportCodec
import com.example.model.ExportOptions
import com.example.model.ExportQuality
import com.example.model.ExportUiState
import com.example.model.MediaAsset
import com.example.model.MediaKind
import com.example.model.TimelineClip
import com.example.model.TimelineDocument
import com.example.model.TrackKind
import com.example.model.VoiceoverState
import com.example.ui.components.ActionChipTile
import com.example.ui.components.ColorScopeHistogram
import com.example.ui.components.LabeledSlider
import com.example.ui.components.SpeedCurveGraph
import com.example.ui.components.StudioPill
import com.example.ui.theme.DanteAccent
import com.example.ui.theme.DanteAccentSoft
import com.example.ui.theme.DanteAccentText
import com.example.ui.theme.DanteDanger
import com.example.ui.theme.DanteLine
import com.example.ui.theme.DanteMuted
import com.example.ui.theme.DantePanel
import com.example.ui.theme.DantePanelAlt
import com.example.ui.theme.DanteSuccess
import com.example.ui.theme.DanteText
import com.example.ui.viewmodel.DanteViewModel
import java.util.Locale

@Composable
fun EditorToolPanel(
    category: DockCategoryId,
    viewModel: DanteViewModel,
    timeline: TimelineDocument,
    selectedClip: TimelineClip?,
    mediaAssets: List<MediaAsset>,
    drawMode: Boolean,
    drawColorHex: Long,
    drawWidthDp: Float,
    voiceover: VoiceoverState,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = DantePanel,
        border = BorderStroke(1.dp, DanteLine),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(category.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                IconButton(onClick = { viewModel.setActiveDock(null) }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Tutup panel", tint = DanteMuted)
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    when (category) {
                        DockCategoryId.EDIT -> EditToolBody(viewModel, selectedClip)
                        DockCategoryId.AUDIO -> AudioToolBody(viewModel, timeline, selectedClip, mediaAssets, voiceover)
                        DockCategoryId.TEXT -> TextToolBody(viewModel, selectedClip, asSubtitle = false)
                        DockCategoryId.CAPTIONS -> CaptionsToolBody(viewModel, selectedClip)
                        DockCategoryId.EFFECTS -> EffectsToolBody(viewModel, selectedClip)
                        DockCategoryId.OVERLAY -> OverlayToolBody(viewModel, selectedClip, mediaAssets)
                        DockCategoryId.FILTER -> FilterLutToolBody(viewModel, selectedClip)
                        DockCategoryId.ADJUST -> AdjustColorToolBody(viewModel, selectedClip)
                        DockCategoryId.STICKER -> StickerDrawToolBody(viewModel, selectedClip, drawMode, drawColorHex, drawWidthDp, timeline.strokes.size)
                        DockCategoryId.BACKGROUND -> BackgroundToolBody(viewModel, timeline)
                        DockCategoryId.KEYFRAME -> KeyframeToolBody(viewModel, timeline, selectedClip)
                        DockCategoryId.COVER -> CoverToolBody(viewModel, timeline)
                        DockCategoryId.RATIO -> RatioToolBody(viewModel, timeline)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditToolBody(viewModel: DanteViewModel, clip: TimelineClip?) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { ActionChipTile("Bagi", Icons.Outlined.ContentCut, { viewModel.splitSelected() }) }
            item { ActionChipTile("Salin", Icons.Outlined.ContentCopy, { viewModel.copySelectedClip() }) }
            item { ActionChipTile("Tempel", Icons.Outlined.ContentPaste, { viewModel.pasteClipAtPlayhead() }) }
            item { ActionChipTile("Duplikat", Icons.Outlined.ContentCopy, { viewModel.duplicateSelected() }) }
            item { ActionChipTile("Gabung", Icons.AutoMirrored.Outlined.MergeType, { viewModel.mergeAdjacentClips() }) }
            item { ActionChipTile("Hapus", Icons.Outlined.DeleteOutline, { viewModel.deleteSelected() }, tint = DanteDanger) }
            item { ActionChipTile("Kiri", Icons.AutoMirrored.Rounded.ArrowBack, { viewModel.moveSelectedOrder(-1) }) }
            item { ActionChipTile("Kanan", Icons.AutoMirrored.Rounded.ArrowForward, { viewModel.moveSelectedOrder(1) }) }
            item { ActionChipTile("AutoCut", Icons.Outlined.AutoAwesome, { viewModel.autoCut() }) }
            item { ActionChipTile("Bekukan", Icons.Outlined.AcUnit, { viewModel.freezeFrame() }) }
            item { ActionChipTile("Ekstrak", Icons.Outlined.MusicNote, { viewModel.extractAudio() }) }
        }
        if (clip != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StudioPill("Awal -0.5d", false, { viewModel.trimSelected(500L, 0L) }, Modifier.weight(1f))
                StudioPill("Awal +0.5d", false, { viewModel.trimSelected(-500L, 0L) }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StudioPill("Akhir -0.5d", false, { viewModel.trimSelected(0L, -500L) }, Modifier.weight(1f))
                StudioPill("Akhir +0.5d", false, { viewModel.trimSelected(0L, 500L) }, Modifier.weight(1f))
            }
            LabeledSlider(
                label = "Kecepatan",
                value = clip.speed,
                valueRange = 0.25f..4f,
                onValueChange = { s -> viewModel.updateSelectedClip(coalesceKey = "speed") { it.copy(speed = s) } },
                displayText = String.format(Locale.US, "%.2fx", clip.speed),
            )
            Text("Kurva Kecepatan", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
            SpeedCurveGraph(points = clip.speedCurve)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DanteCatalogs.SPEED_CURVE_PRESETS) { preset ->
                    StudioPill(
                        label = preset.name,
                        selected = (clip.speedCurveId ?: "normal") == preset.id,
                        onClick = { viewModel.applySpeedCurve(preset.id) },
                    )
                }
            }
            Text("Transisi Masuk", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DanteCatalogs.TRANSITION_DEFS) { tr ->
                    val activeKind = clip.transitionIn?.kind ?: "none"
                    StudioPill(
                        label = tr.name,
                        selected = activeKind == tr.kind,
                        onClick = { viewModel.applyTransition(tr.kind, clip.transitionIn?.durationMs ?: 450L) },
                    )
                }
            }
            LabeledSlider(
                label = "Opasitas",
                value = clip.opacity,
                valueRange = 0.1f..1f,
                onValueChange = { v -> viewModel.updateSelectedClip(coalesceKey = "opacity") { it.copy(opacity = v) } },
                displayText = "${(clip.opacity * 100).toInt()}%",
            )
            LabeledSlider(
                label = "Skala",
                value = clip.scale,
                valueRange = 0.4f..2.2f,
                onValueChange = { v -> viewModel.updateSelectedClip(coalesceKey = "scale") { it.copy(scale = v) } },
                displayText = String.format(Locale.US, "%.2fx", clip.scale),
            )
            LabeledSlider(
                label = "Rotasi",
                value = clip.rotationDeg,
                valueRange = -180f..180f,
                onValueChange = { v -> viewModel.updateSelectedClip(coalesceKey = "rotation") { it.copy(rotationDeg = v) } },
                displayText = "${clip.rotationDeg.toInt()}°",
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioPill("Stabilkan", clip.stabilized, { viewModel.updateSelectedClip { it.copy(stabilized = !it.stabilized) } })
                StudioPill("Putar Mundur", clip.reversed, { viewModel.updateSelectedClip { it.copy(reversed = !it.reversed) } })
            }
            CropMaskAnimSection(viewModel, clip)
        }
    }
}

@Composable
private fun AudioToolBody(
    viewModel: DanteViewModel,
    timeline: TimelineDocument,
    clip: TimelineClip?,
    mediaAssets: List<MediaAsset>,
    voiceover: VoiceoverState,
) {
    val videoTrack = timeline.tracks.firstOrNull { it.kind == TrackKind.VIDEO }
    val audioTrack = timeline.tracks.firstOrNull { it.kind == TrackKind.AUDIO }
    val context = LocalContext.current
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importMediaAndAppend(listOf(uri), forcedKind = MediaKind.AUDIO)
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.startVoiceoverWithCountIn()
        else viewModel.showToast("Izin mikrofon diperlukan untuk merekam suara")
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { ActionChipTile("Impor Audio", Icons.Outlined.MusicNote, { audioPicker.launch(arrayOf("audio/*")) }) }
            item {
                val active = voiceover.recording || voiceover.countInSeconds > 0
                ActionChipTile(
                    label = if (active) "Berhenti" else "Rekam",
                    icon = if (active) Icons.Outlined.Stop else Icons.Outlined.Mic,
                    selected = active,
                    tint = if (active) DanteDanger else DanteAccent,
                    onClick = {
                        if (active) {
                            viewModel.stopVoiceoverRecording(saveToTimeline = true)
                        } else {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) viewModel.startVoiceoverWithCountIn()
                            else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                )
            }
            item { ActionChipTile("Potong Hening", Icons.Outlined.AutoFixHigh, { viewModel.silenceCut() }) }
            item { ActionChipTile("Ketukan 120", Icons.Outlined.AutoAwesome, { viewModel.addBeatMarkers(120) }) }
            item {
                val sampleBeat = mediaAssets.firstOrNull { it.kind == MediaKind.AUDIO }
                if (sampleBeat != null) {
                    ActionChipTile("Beat Demo", Icons.Outlined.Add, { viewModel.addLibraryAssetToActiveTimeline(sampleBeat) })
                }
            }
        }
        if (videoTrack != null || audioTrack != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (videoTrack != null) {
                    StudioPill(
                        label = if (videoTrack.muted) "Video Bisu" else "Bisukan Video",
                        selected = videoTrack.muted,
                        icon = if (videoTrack.muted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                        onClick = { viewModel.toggleTrackMute(videoTrack.id) },
                        modifier = Modifier.weight(1f).testTag("toggle_video_track_mute"),
                    )
                }
                if (audioTrack != null) {
                    StudioPill(
                        label = if (audioTrack.muted) "Audio Bisu" else "Bisukan Audio",
                        selected = audioTrack.muted,
                        icon = if (audioTrack.muted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                        onClick = { viewModel.toggleTrackMute(audioTrack.id) },
                        modifier = Modifier.weight(1f).testTag("toggle_audio_track_mute"),
                    )
                }
            }
        }
        if (voiceover.countInSeconds > 0) {
            Surface(color = DanteAccent.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Mulai merekam dalam ${voiceover.countInSeconds}...",
                    color = DanteAccent,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        if (voiceover.recording) {
            Surface(color = DanteDanger.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Merekam suara... ${TimelineEngine.formatTimecode(voiceover.elapsedMs)}",
                        color = DanteDanger,
                        fontWeight = FontWeight.Bold,
                    )
                    AudioLevelMeter(level = voiceover.level)
                }
            }
        }
        if (clip != null) {
            LabeledSlider(
                label = "Volume",
                value = clip.volume,
                valueRange = 0f..1.5f,
                onValueChange = { v -> viewModel.updateSelectedClip("vol") { it.copy(volume = v) } },
                displayText = "${(clip.volume * 100).toInt()}%",
            )
            LabeledSlider(
                label = "Fade In Audio",
                value = clip.fadeInMs.toFloat(),
                valueRange = 0f..3000f,
                onValueChange = { v -> viewModel.updateSelectedClip("fin") { it.copy(fadeInMs = v.toLong()) } },
                displayText = String.format(Locale.US, "%.1fd", clip.fadeInMs / 1000f),
            )
            LabeledSlider(
                label = "Fade Out Audio",
                value = clip.fadeOutMs.toFloat(),
                valueRange = 0f..3000f,
                onValueChange = { v -> viewModel.updateSelectedClip("fout") { it.copy(fadeOutMs = v.toLong()) } },
                displayText = String.format(Locale.US, "%.1fd", clip.fadeOutMs / 1000f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioPill(
                    label = if (clip.muted) "Suara Bisu" else "Bisukan",
                    selected = clip.muted,
                    icon = if (clip.muted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                    onClick = { viewModel.updateSelectedClip { it.copy(muted = !it.muted) } },
                    modifier = Modifier.weight(1f),
                )
                StudioPill(
                    label = "Kurangi Noise",
                    selected = clip.noiseReduction,
                    onClick = { viewModel.updateSelectedClip { it.copy(noiseReduction = !it.noiseReduction) } },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioPill(
                    label = "Normalisasi",
                    selected = clip.loudnessNormalized,
                    onClick = { viewModel.updateSelectedClip { it.copy(loudnessNormalized = !it.loudnessNormalized) } },
                    modifier = Modifier.weight(1f),
                )
                StudioPill(
                    label = "Perjelas Suara",
                    selected = clip.voiceEnhance,
                    onClick = { viewModel.updateSelectedClip { it.copy(voiceEnhance = !it.voiceEnhance) } },
                    modifier = Modifier.weight(1f),
                )
            }
            Text("Efek Suara (${ConcatCatalogs.VOICE_FX_25.size})", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ConcatCatalogs.VOICE_FX_25) { (id, label) ->
                    StudioPill(label, selected = clip.voiceFx == id, onClick = { viewModel.updateSelectedClip { it.copy(voiceFx = id) } })
                }
            }
        }
    }
}

@Composable
private fun TextToolBody(viewModel: DanteViewModel, clip: TimelineClip?, asSubtitle: Boolean) {
    var draft by remember(clip?.id) {
        mutableStateOf(if (clip != null && (clip.kind == TrackKind.TEXT || clip.kind == TrackKind.SUBTITLE)) clip.textContent else "")
    }
    val colors = remember {
        listOf(0xFFFFFFFFL, 0xFF06B6D4L, 0xFFFFD180L, 0xFFFF8A80L, 0xFF6EE7B7L, 0xFF0A0A0DL)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = {
                    draft = it
                    if (clip != null && (clip.kind == TrackKind.TEXT || clip.kind == TrackKind.SUBTITLE)) {
                        viewModel.updateSelectedClip { c -> c.copy(textContent = it, label = it.take(20).ifBlank { "Teks" }) }
                    }
                },
                placeholder = { Text(if (asSubtitle) "Tulis keterangan..." else "Tulis teks...") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    viewModel.addText(
                        text = draft.ifBlank { if (asSubtitle) "Keterangan baru" else "Judul Video" },
                        asSubtitle = asSubtitle,
                    )
                    draft = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = DanteAccent, contentColor = DanteAccentText),
                modifier = Modifier.height(52.dp),
            ) {
                Text("Tambah", fontWeight = FontWeight.Bold)
            }
        }
        Text("Template Teks", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DanteCatalogs.TEXT_TEMPLATES) { tpl ->
                Surface(
                    onClick = {
                        viewModel.addText(
                            text = tpl.sample,
                            asSubtitle = asSubtitle,
                            colorHex = tpl.colorHex,
                            bgHex = tpl.bgHex,
                            fontId = tpl.fontId,
                            fontSizeSp = tpl.fontSizeSp,
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (tpl.bgHex != 0L) Color(tpl.bgHex) else DantePanelAlt,
                    border = BorderStroke(1.dp, DanteLine),
                ) {
                    Text(
                        tpl.sample,
                        color = Color(tpl.colorHex),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }
        val isTextSelected = clip != null && (clip.kind == TrackKind.TEXT || clip.kind == TrackKind.SUBTITLE)
        Text("Font Bundled (10)", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DanteCatalogs.FONT_CATALOG) { font ->
                StudioPill(
                    label = font.name,
                    selected = isTextSelected && clip.fontId == font.id,
                    onClick = {
                        if (isTextSelected) viewModel.updateSelectedClip { it.copy(fontId = font.id) }
                        else viewModel.showToast("Pilih atau tambahkan teks terlebih dahulu")
                    },
                )
            }
        }
        Text("Animasi Masuk", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DanteCatalogs.TEXT_ANIMATIONS) { (id, label) ->
                StudioPill(
                    label = label,
                    selected = isTextSelected && clip.textAnimationIn == id,
                    onClick = {
                        if (isTextSelected) viewModel.updateSelectedClip { it.copy(textAnimationIn = id) }
                        else viewModel.showToast("Pilih atau tambahkan teks terlebih dahulu")
                    },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Warna", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
            colors.forEach { hex ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .background(Color(hex), CircleShape)
                        .border(2.dp, if (isTextSelected && clip.textColorHex == hex) DanteAccent else DanteLine, CircleShape)
                        .clickable {
                            if (isTextSelected) viewModel.updateSelectedClip { it.copy(textColorHex = hex) }
                            else viewModel.showToast("Pilih atau tambahkan teks terlebih dahulu")
                        },
                )
            }
        }
        if (isTextSelected) {
            RichTextStyleSection(viewModel, clip)
        }
    }
}

@Composable
private fun CaptionsToolBody(viewModel: DanteViewModel, clip: TimelineClip?) {
    val context = LocalContext.current
    val srtPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importSrtFromUri(uri)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioPill("Template Otomatis", false, { viewModel.addAutoSubtitleStarter() }, Modifier.weight(1f))
            StudioPill("Impor SRT", false, { srtPicker.launch(arrayOf("*/*")) }, Modifier.weight(1f))
        }
        OutlinedButton(
            onClick = {
                val srt = viewModel.exportSrtText()
                if (srt.isBlank()) {
                    viewModel.showToast("Belum ada keterangan untuk diekspor")
                } else {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, srt)
                        putExtra(Intent.EXTRA_SUBJECT, "DanteCut_Subtitles.srt")
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Subtitle .SRT"))
                    }.onFailure {
                        viewModel.showToast("Tidak ada aplikasi untuk membagikan file SRT")
                    }
                }
            },
            border = BorderStroke(1.dp, DanteLine),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(Icons.Outlined.Share, contentDescription = null, tint = DanteAccent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Bagikan / Ekspor .SRT", color = DanteText, fontWeight = FontWeight.Bold)
        }
        TextToolBody(viewModel, clip, asSubtitle = true)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EffectsToolBody(viewModel: DanteViewModel, clip: TimelineClip?) {
    val active = clip?.effects.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Preset Efek", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DanteCatalogs.EFFECT_PRESETS) { preset ->
                StudioPill(preset.name, false, { viewModel.applyEffectPreset(preset.effects) })
            }
        }
        Text("Tumpukan Efek (15)", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DanteCatalogs.EFFECT_DEFS.forEach { def ->
                val enabled = active.any { it.kind == def.kind }
                StudioPill(
                    label = def.name,
                    selected = enabled,
                    onClick = { viewModel.toggleEffectOnSelected(def.kind, def.defaultIntensity) },
                )
            }
        }
        active.forEach { fx ->
            val name = DanteCatalogs.EFFECT_DEFS.firstOrNull { it.kind == fx.kind }?.name ?: fx.kind
            LabeledSlider(
                label = "Intensitas • $name",
                value = fx.intensity,
                valueRange = 0f..1f,
                onValueChange = { viewModel.updateEffectIntensity(fx.kind, it) },
                displayText = "${(fx.intensity * 100).toInt()}%",
            )
        }
    }
}

@Composable
private fun OverlayToolBody(viewModel: DanteViewModel, clip: TimelineClip?, mediaAssets: List<MediaAsset>) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(4)) { uris ->
        viewModel.importMediaAndAppend(uris, asOverlay = true)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
            colors = ButtonDefaults.buttonColors(containerColor = DanteAccent, contentColor = DanteAccentText),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Tambah Overlay dari Galeri", fontWeight = FontWeight.Bold)
        }
        val visuals = mediaAssets.filter { it.kind != MediaKind.AUDIO }.take(5)
        if (visuals.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visuals) { asset ->
                    StudioPill(
                        label = asset.name.take(16),
                        selected = false,
                        onClick = { viewModel.addLibraryAssetToActiveTimeline(asset, asOverlay = true) },
                    )
                }
            }
        }
        if (clip != null) {
            LabeledSlider(
                label = "Opasitas Overlay",
                value = clip.opacity,
                valueRange = 0.1f..1f,
                onValueChange = { v -> viewModel.updateSelectedClip { it.copy(opacity = v) } },
                displayText = "${(clip.opacity * 100).toInt()}%",
            )
            LabeledSlider(
                label = "Skala Overlay",
                value = clip.scale,
                valueRange = 0.25f..2.2f,
                onValueChange = { v -> viewModel.updateSelectedClip { it.copy(scale = v) } },
                displayText = String.format(Locale.US, "%.2fx", clip.scale),
            )
        }
    }
}

@Composable
private fun FilterLutToolBody(viewModel: DanteViewModel, clip: TimelineClip?) {
    val context = LocalContext.current
    val grade = clip?.colorGrade ?: ColorGrade.Neutral
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("LUT 3D (.cube) Bundled", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                StudioPill(
                    label = "Tanpa LUT",
                    selected = grade.lutId == null,
                    onClick = { viewModel.applyColorGradeToSelected(grade.copy(lutId = null)) },
                )
            }
            items(DanteCatalogs.BUNDLED_LUTS) { lut ->
                val selected = grade.lutId == lut.id
                Surface(
                    onClick = {
                        viewModel.applyColorGradeToSelected(lut.grade.copy(lutIntensity = grade.lutIntensity))
                        val info = TimelineEngine.inspectCubeLutInfo(context, lut.file)
                        viewModel.showToast("${lut.name} • $info")
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) DanteAccent else DantePanelAlt,
                    border = BorderStroke(1.dp, if (selected) DanteAccent else DanteLine),
                    modifier = Modifier.height(54.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(modifier = Modifier.size(20.dp).background(lut.previewColor, CircleShape))
                        Text(
                            lut.name,
                            color = if (selected) DanteAccentText else DanteText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
        if (grade.lutId != null) {
            LabeledSlider(
                label = "Intensitas LUT",
                value = grade.lutIntensity,
                valueRange = 0f..1f,
                onValueChange = { v -> viewModel.applyColorGradeToSelected(grade.copy(lutIntensity = v)) },
                displayText = "${(grade.lutIntensity * 100).toInt()}%",
            )
        }
        Text("Preset Warna (16)", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DanteCatalogs.COLOR_PRESETS) { preset ->
                StudioPill(
                    label = preset.name,
                    selected = false,
                    onClick = { viewModel.applyColorGradeToSelected(preset.grade) },
                )
            }
        }
    }
}

@Composable
private fun AdjustColorToolBody(viewModel: DanteViewModel, clip: TimelineClip?) {
    val grade = clip?.colorGrade ?: ColorGrade.Neutral
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ColorScopeHistogram(grade = grade)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            StudioPill(
                label = "Reset Warna",
                selected = false,
                icon = Icons.Rounded.Refresh,
                onClick = { viewModel.applyColorGradeToSelected(ColorGrade.Neutral) },
            )
        }
        LabeledSlider("Kecerahan", grade.brightness, -1f..1f, { viewModel.applyColorGradeToSelected(grade.copy(brightness = it), "grade_b") }, pct(grade.brightness))
        LabeledSlider("Kontras", grade.contrast, -1f..1f, { viewModel.applyColorGradeToSelected(grade.copy(contrast = it), "grade_c") }, pct(grade.contrast))
        LabeledSlider("Saturasi", grade.saturation, -1f..1f, { viewModel.applyColorGradeToSelected(grade.copy(saturation = it), "grade_s") }, pct(grade.saturation))
        LabeledSlider("Temperatur", grade.temperature, -1f..1f, { viewModel.applyColorGradeToSelected(grade.copy(temperature = it), "grade_t") }, pct(grade.temperature))
        LabeledSlider("Tint", grade.tint, -1f..1f, { viewModel.applyColorGradeToSelected(grade.copy(tint = it), "grade_tn") }, pct(grade.tint))
        LabeledSlider("Highlight", grade.highlights, -1f..1f, { viewModel.applyColorGradeToSelected(grade.copy(highlights = it), "grade_h") }, pct(grade.highlights))
        LabeledSlider("Bayangan", grade.shadows, -1f..1f, { viewModel.applyColorGradeToSelected(grade.copy(shadows = it), "grade_sh") }, pct(grade.shadows))
        LabeledSlider("Vignette", grade.vignette, 0f..1f, { viewModel.applyColorGradeToSelected(grade.copy(vignette = it), "grade_v") }, "${(grade.vignette * 100).toInt()}%")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StickerDrawToolBody(
    viewModel: DanteViewModel,
    selectedClip: TimelineClip?,
    drawMode: Boolean,
    drawColorHex: Long,
    drawWidthDp: Float,
    strokeCount: Int,
) {
    val brushColors = remember { listOf(0xFFFFFFFFL, 0xFF06B6D4L, 0xFFFFD180L, 0xFFFF8A80L, 0xFF6EE7B7L, 0xFFA78BFAL) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Brush, contentDescription = null, tint = DanteAccent)
                Text("Mode Menggambar ($strokeCount goresan)", style = MaterialTheme.typography.titleMedium)
            }
            Switch(
                checked = drawMode,
                onCheckedChange = { viewModel.setDrawMode(it) },
                colors = SwitchDefaults.colors(checkedThumbColor = DanteAccentText, checkedTrackColor = DanteAccent),
            )
        }
        if (drawMode) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                brushColors.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .background(Color(hex), CircleShape)
                            .border(2.dp, if (drawColorHex == hex) DanteAccent else DanteLine, CircleShape)
                            .clickable { viewModel.setDrawColor(hex) },
                    )
                }
            }
            LabeledSlider("Ketebalan Kuas", drawWidthDp, 2f..18f, { viewModel.setDrawWidth(it) }, "${drawWidthDp.toInt()} dp")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioPill("Urungkan", false, { viewModel.undoDrawingStroke() }, Modifier.weight(1f), Icons.AutoMirrored.Rounded.Undo)
                StudioPill("Bersihkan", false, { viewModel.clearDrawingStrokes() }, Modifier.weight(1f), Icons.Outlined.DeleteOutline)
            }
        }
        Text("Stiker Dante Cut (24)", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DanteCatalogs.STICKERS.forEach { stk ->
                Surface(
                    onClick = { viewModel.addSticker(stk.id, stk.name, stk.glyph) },
                    shape = RoundedCornerShape(12.dp),
                    color = DantePanelAlt,
                    border = BorderStroke(1.dp, DanteLine),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(stk.glyph, color = DanteAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(stk.name, color = DanteText, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        ShapePickerSection(viewModel)
        if (selectedClip?.kind == TrackKind.SHAPE) {
            Text("Gaya Bentuk Terpilih", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
            LabeledSlider(
                label = "Tebal Garis Tepi",
                value = selectedClip.shapeStrokeWidth,
                valueRange = 0f..12f,
                onValueChange = { w -> viewModel.updateSelectedClip("shp_sw") { it.copy(shapeStrokeWidth = w) } },
                displayText = "${selectedClip.shapeStrokeWidth.toInt()} px",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Warna Tepi", style = MaterialTheme.typography.labelSmall, color = DanteMuted)
                brushColors.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(28.dp)
                            .background(Color(hex), CircleShape)
                            .border(2.dp, if (selectedClip.shapeStrokeHex == hex) DanteAccent else DanteLine, CircleShape)
                            .clickable { viewModel.updateSelectedClip { it.copy(shapeStrokeHex = hex) } },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RatioToolBody(viewModel: DanteViewModel, timeline: TimelineDocument) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DanteCatalogs.RATIO_PRESETS.forEach { ratio ->
            StudioPill(
                label = "${ratio.label} (${ratio.width}×${ratio.height})",
                selected = timeline.aspectId == ratio.id,
                onClick = { viewModel.setAspectRatio(ratio.id, ratio.width, ratio.height) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportBottomSheet(
    projectName: String,
    timeline: TimelineDocument,
    exportState: ExportUiState,
    onDismiss: () -> Unit,
    onStartExport: (ExportOptions) -> Unit,
    onCancelExport: () -> Unit,
) {
    var selectedPreset by remember(timeline.aspectId) {
        mutableStateOf(
            DanteCatalogs.SOCIAL_PRESETS.firstOrNull { it.aspectId == timeline.aspectId }
                ?: DanteCatalogs.SOCIAL_PRESETS.first { it.id == "tiktok" }
        )
    }
    var selectedShortSide by remember { mutableIntStateOf(1080) }
    var selectedFps by remember { mutableIntStateOf(30) }
    var selectedCodec by remember { mutableStateOf(ExportCodec.H264) }
    var selectedQuality by remember { mutableStateOf(ExportQuality.MEDIUM) }

    val (outW, outH) = remember(selectedShortSide, selectedPreset.aspectId) {
        ConcatCatalogs.resolutionDimsForAspect(selectedShortSide, selectedPreset.aspectId)
    }
    val currentOptions = remember(outW, outH, selectedFps, selectedCodec, selectedQuality, selectedPreset.name) {
        ExportOptions(
            width = outW,
            height = outH,
            fps = selectedFps,
            codec = selectedCodec,
            quality = selectedQuality,
            presetName = selectedPreset.name,
        )
    }
    val estBytes = remember(currentOptions, timeline.durationMs) {
        currentOptions.estimateBytes(timeline.durationMs)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = DantePanel,
        contentColor = DanteText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Ekspor MP4 • $projectName", style = MaterialTheme.typography.titleLarge)
            Text("Tanpa Watermark • Media3 Transformer Native", style = MaterialTheme.typography.bodySmall, color = DanteAccentSoft)

            when (exportState) {
                is ExportUiState.Running -> {
                    Text(exportState.status, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(
                        progress = { exportState.progress },
                        color = DanteAccent,
                        trackColor = DanteLine,
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                    )
                    OutlinedButton(
                        onClick = onCancelExport,
                        border = BorderStroke(1.dp, DanteDanger),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text("Batalkan Ekspor", color = DanteDanger, fontWeight = FontWeight.Bold)
                    }
                }
                is ExportUiState.Success -> {
                    val context = LocalContext.current
                    Surface(color = DanteSuccess.copy(alpha = 0.14f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DanteSuccess)
                                Text("Ekspor Berhasil!", color = DanteSuccess, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(exportState.outputName, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${exportState.summary} • ${TimelineEngine.formatFileSize(exportState.sizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text("Disimpan ke Galeri (Movies/DanteCut)", style = MaterialTheme.typography.labelSmall, color = DanteAccentSoft)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (exportState.outputUri.startsWith("content://")) {
                            OutlinedButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "video/mp4"
                                        putExtra(Intent.EXTRA_STREAM, android.net.Uri.parse(exportState.outputUri))
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(share, "Bagikan Video"))
                                    }
                                },
                                border = BorderStroke(1.dp, DanteAccent),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null, tint = DanteAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Bagikan", color = DanteAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = DanteAccent, contentColor = DanteAccentText),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text("Selesai", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                is ExportUiState.Error -> {
                    Surface(color = DanteDanger.copy(alpha = 0.15f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(exportState.message, color = DanteDanger, modifier = Modifier.padding(14.dp))
                    }
                    Button(
                        onClick = { onStartExport(currentOptions) },
                        colors = ButtonDefaults.buttonColors(containerColor = DanteAccent, contentColor = DanteAccentText),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text("Coba Lagi", fontWeight = FontWeight.Bold)
                    }
                }
                ExportUiState.Idle -> {
                    Text("Preset Platform", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DanteCatalogs.SOCIAL_PRESETS) { preset ->
                            StudioPill(
                                label = preset.name,
                                selected = selectedPreset.id == preset.id,
                                onClick = { selectedPreset = preset },
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ConcatCatalogs.EXPORT_RESOLUTIONS) { (label, side) ->
                            StudioPill(label, selected = selectedShortSide == side, onClick = { selectedShortSide = side })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ConcatCatalogs.EXPORT_FPS_OPTIONS) { fps ->
                            StudioPill("$fps fps", selected = selectedFps == fps, onClick = { selectedFps = fps })
                        }
                        items(ExportCodec.entries) { codec ->
                            StudioPill(codec.label, selected = selectedCodec == codec, onClick = { selectedCodec = codec })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ExportQuality.entries) { q ->
                            StudioPill("Kualitas ${q.label}", selected = selectedQuality == q, onClick = { selectedQuality = q })
                        }
                    }
                    Surface(color = DantePanelAlt, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${outW}×${outH} • $selectedFps fps • ${selectedCodec.label}/AAC", fontWeight = FontWeight.Bold)
                            Text(
                                "Durasi ${TimelineEngine.formatDuration(timeline.durationMs)} • Estimasi ${TimelineEngine.formatFileSize(estBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    Button(
                        onClick = { onStartExport(currentOptions) },
                        colors = ButtonDefaults.buttonColors(containerColor = DanteAccent, contentColor = DanteAccentText),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("start_export_button"),
                    ) {
                        Text("Mulai Ekspor MP4", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

private fun pct(value: Float): String {
    val p = (value * 100).toInt()
    return if (p > 0) "+$p%" else "$p%"
}
