package com.example.ui.screens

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.engine.TimelineEngine
import com.example.model.ConcatCatalogs
import com.example.model.TimelineClip
import com.example.model.TimelineDocument
import com.example.ui.components.ActionChipTile
import com.example.ui.components.LabeledSlider
import com.example.ui.components.StudioPill
import com.example.ui.theme.DanteAccent
import com.example.ui.theme.DanteAccentBg
import com.example.ui.theme.DanteAccentText
import com.example.ui.theme.DanteDanger
import com.example.ui.theme.DanteLine
import com.example.ui.theme.DanteMuted
import com.example.ui.theme.DantePanelAlt
import com.example.ui.theme.DanteText
import com.example.ui.viewmodel.DanteViewModel
import java.util.Locale

@Composable
fun BackgroundToolBody(viewModel: DanteViewModel, timeline: TimelineDocument) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Mode Latar Kanvas", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                StudioPill(
                    label = "Hitam",
                    selected = timeline.canvasBgMode == "black",
                    onClick = { viewModel.setCanvasBackground("black", 0xFF000000L) },
                )
            }
            item {
                StudioPill(
                    label = "Blur Video",
                    selected = timeline.canvasBgMode == "blur",
                    icon = Icons.Outlined.BlurOn,
                    onClick = { viewModel.setCanvasBackground("blur") },
                )
            }
        }
        Text("Warna Solid (12)", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(ConcatCatalogs.CANVAS_COLORS) { hex ->
                val selected = timeline.canvasBgMode == "solid" && timeline.canvasBgColorHex == hex
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(hex))
                        .border(if (selected) 2.5.dp else 1.dp, if (selected) DanteAccent else DanteLine, RoundedCornerShape(12.dp))
                        .clickable { viewModel.setCanvasBackground("solid", hex) },
                )
            }
        }
        Text("Gradien Studio (8)", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(ConcatCatalogs.CANVAS_GRADIENTS) { grad ->
                val selected = timeline.canvasBgMode == "gradient" &&
                    timeline.canvasBgColorHex == grad.color1 &&
                    timeline.canvasBgColor2Hex == grad.color2
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .width(88.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(grad.color1), Color(grad.color2))))
                        .border(if (selected) 2.5.dp else 1.dp, if (selected) DanteAccent else DanteLine, RoundedCornerShape(12.dp))
                        .clickable { viewModel.setCanvasBackground("gradient", grad.color1, grad.color2) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(grad.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun KeyframeToolBody(viewModel: DanteViewModel, timeline: TimelineDocument, clip: TimelineClip?) {
    if (clip == null) {
        Text("Pilih klip terlebih dahulu untuk menambah keyframe.", style = MaterialTheme.typography.bodySmall, color = DanteMuted)
        return
    }
    val kfs = clip.keyframes.sortedBy { it.timeMs }
    val relNow = (timeline.playheadMs - clip.startMs).coerceIn(0L, clip.durationMs)
    val prevKf = kfs.lastOrNull { it.timeMs < relNow - 60L }
    val nextKf = kfs.firstOrNull { it.timeMs > relNow + 60L }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Anima posisi, skala, rotasi, opasitas & volume klip secara mulus antar keyframe.",
            style = MaterialTheme.typography.bodySmall,
            color = DanteMuted,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { prevKf?.let { viewModel.seekTo(clip.startMs + it.timeMs) } },
                enabled = prevKf != null,
                border = BorderStroke(1.dp, DanteLine),
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Keyframe sebelumnya", tint = if (prevKf != null) DanteText else DanteMuted)
            }
            Button(
                onClick = { viewModel.addOrUpdateKeyframeAtPlayhead() },
                colors = ButtonDefaults.buttonColors(containerColor = DanteAccent, contentColor = DanteAccentText),
                modifier = Modifier.weight(1f).height(48.dp).testTag("add_keyframe_button"),
            ) {
                Icon(Icons.Rounded.Diamond, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Simpan Keyframe", fontWeight = FontWeight.ExtraBold)
            }
            OutlinedButton(
                onClick = { nextKf?.let { viewModel.seekTo(clip.startMs + it.timeMs) } },
                enabled = nextKf != null,
                border = BorderStroke(1.dp, DanteLine),
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Keyframe berikutnya", tint = if (nextKf != null) DanteText else DanteMuted)
            }
        }
        if (kfs.isEmpty()) {
            Surface(color = DantePanelAlt, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Belum ada keyframe. Ubah skala/posisi lalu ketuk Simpan Keyframe di waktu berbeda.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        } else {
            Text("Daftar Keyframe (${kfs.size})", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
            kfs.forEach { kf ->
                Surface(
                    onClick = { viewModel.seekTo(clip.startMs + kf.timeMs) },
                    shape = RoundedCornerShape(12.dp),
                    color = DantePanelAlt,
                    border = BorderStroke(1.dp, DanteLine),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Diamond, contentDescription = null, tint = DanteAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(TimelineEngine.formatTimecode(kf.timeMs), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                "Skala ${String.format(Locale.US, "%.2fx", kf.scale)} • Rot ${kf.rotationDeg.toInt()}° • Op ${(kf.opacity * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = DanteMuted,
                            )
                        }
                        IconButton(onClick = { viewModel.removeKeyframe(clip.id, kf.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus keyframe", tint = DanteDanger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CoverToolBody(viewModel: DanteViewModel, timeline: TimelineDocument) {
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setCoverFromGallery(uri)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(DantePanelAlt)
                    .border(1.dp, DanteLine, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (!timeline.coverImageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = timeline.coverImageUri,
                        contentDescription = "Sampul video",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                } else {
                    Icon(Icons.Outlined.Image, contentDescription = null, tint = DanteMuted, modifier = Modifier.size(28.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Sampul / Thumbnail", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (timeline.coverImageUri != null) "Sampul khusus aktif • dapat diekspor sebagai JPEG"
                    else "Ambil frame di playhead (${TimelineEngine.formatTimecode(timeline.playheadMs)}) atau pilih foto dari galeri.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DanteMuted,
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                ActionChipTile(
                    label = "Frame Ini",
                    icon = Icons.Outlined.CameraAlt,
                    onClick = { viewModel.captureCoverFromPlayhead() },
                )
            }
            item {
                ActionChipTile(
                    label = "Galeri",
                    icon = Icons.Outlined.Image,
                    onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                )
            }
            item {
                ActionChipTile(
                    label = "Simpan JPG",
                    icon = Icons.Outlined.Download,
                    onClick = { viewModel.exportCoverToGallery() },
                )
            }
            item {
                ActionChipTile(
                    label = "Reset",
                    icon = Icons.Outlined.Refresh,
                    onClick = { viewModel.resetCover() },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CropMaskAnimSection(viewModel: DanteViewModel, clip: TimelineClip) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Balik & Potong (Crop)", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioPill(
                label = "Balik Horizontal",
                selected = clip.flipH,
                icon = Icons.Outlined.Flip,
                onClick = { viewModel.updateSelectedClip { it.copy(flipH = !it.flipH) } },
                modifier = Modifier.weight(1f),
            )
            StudioPill(
                label = "Balik Vertikal",
                selected = clip.flipV,
                onClick = { viewModel.updateSelectedClip { it.copy(flipV = !it.flipV) } },
                modifier = Modifier.weight(1f),
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ConcatCatalogs.CROP_RATIOS) { (id, label) ->
                StudioPill(
                    label = label,
                    selected = clip.cropMode == id,
                    onClick = { viewModel.applyCropPreset(id) },
                )
            }
        }
        if (clip.cropMode != "free" || clip.cropLeft > 0f || clip.cropTop > 0f || clip.cropRight > 0f || clip.cropBottom > 0f) {
            LabeledSlider("Potong Kiri", clip.cropLeft, 0f..0.4f, { v -> viewModel.updateSelectedClip("crop_l") { it.copy(cropLeft = v) } }, "${(clip.cropLeft * 100).toInt()}%")
            LabeledSlider("Potong Kanan", clip.cropRight, 0f..0.4f, { v -> viewModel.updateSelectedClip("crop_r") { it.copy(cropRight = v) } }, "${(clip.cropRight * 100).toInt()}%")
            LabeledSlider("Potong Atas", clip.cropTop, 0f..0.4f, { v -> viewModel.updateSelectedClip("crop_t") { it.copy(cropTop = v) } }, "${(clip.cropTop * 100).toInt()}%")
            LabeledSlider("Potong Bawah", clip.cropBottom, 0f..0.4f, { v -> viewModel.updateSelectedClip("crop_b") { it.copy(cropBottom = v) } }, "${(clip.cropBottom * 100).toInt()}%")
        }

        Text("Masking & Blend Mode", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ConcatCatalogs.MASK_SHAPES) { (id, label) ->
                StudioPill(
                    label = label,
                    selected = clip.maskMode == id,
                    onClick = { viewModel.updateSelectedClip { it.copy(maskMode = id) } },
                )
            }
        }
        if (clip.maskMode != "none") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StudioPill(
                    label = "Balik Mask",
                    selected = clip.maskInvert,
                    onClick = { viewModel.updateSelectedClip { it.copy(maskInvert = !it.maskInvert) } },
                )
            }
            LabeledSlider("Kehalusan Tepi", clip.maskSoftness, 0f..1f, { v -> viewModel.updateSelectedClip("mask_s") { it.copy(maskSoftness = v) } }, "${(clip.maskSoftness * 100).toInt()}%")
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ConcatCatalogs.BLEND_MODES.forEach { (id, label) ->
                StudioPill(
                    label = label,
                    selected = clip.blendMode == id,
                    onClick = { viewModel.updateSelectedClip { it.copy(blendMode = id) } },
                )
            }
        }

        Text("Animasi Masuk / Keluar / Loop", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        Text("Masuk", style = MaterialTheme.typography.labelSmall, color = DanteMuted)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ConcatCatalogs.PHASE_ANIMATIONS) { (id, label) ->
                StudioPill(
                    label = label,
                    selected = clip.textAnimationIn == id,
                    onClick = { viewModel.updateSelectedClip { it.copy(textAnimationIn = id) } },
                )
            }
        }
        Text("Keluar", style = MaterialTheme.typography.labelSmall, color = DanteMuted)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ConcatCatalogs.PHASE_ANIMATIONS) { (id, label) ->
                StudioPill(
                    label = label,
                    selected = clip.animationOut == id,
                    onClick = { viewModel.updateSelectedClip { it.copy(animationOut = id) } },
                )
            }
        }
        Text("Loop", style = MaterialTheme.typography.labelSmall, color = DanteMuted)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ConcatCatalogs.LOOP_ANIMATIONS) { (id, label) ->
                StudioPill(
                    label = label,
                    selected = clip.animationLoop == id,
                    onClick = { viewModel.updateSelectedClip { it.copy(animationLoop = id) } },
                )
            }
        }
        LabeledSlider(
            label = "Durasi Animasi",
            value = clip.animationDurationMs.toFloat(),
            valueRange = 150f..2000f,
            onValueChange = { v -> viewModel.updateSelectedClip("anim_dur") { it.copy(animationDurationMs = v.toLong()) } },
            displayText = "${clip.animationDurationMs} ms",
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShapePickerSection(viewModel: DanteViewModel) {
    var selectedColor by remember { mutableLongStateOf(0xFF06B6D4L) }
    val palette = remember { listOf(0xFF06B6D4L, 0xFFFFFFFFL, 0xFFFFD180L, 0xFFFF5A5FL, 0xFF34D399L, 0xFFA78BFAL, 0xFF0A0A0DL) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Bentuk Overlay (10)", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Warna", style = MaterialTheme.typography.labelSmall, color = DanteMuted)
            palette.forEach { hex ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .background(Color(hex), CircleShape)
                        .border(2.dp, if (selectedColor == hex) DanteAccent else DanteLine, CircleShape)
                        .clickable { selectedColor = hex },
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ConcatCatalogs.SHAPE_DEFS.forEach { shp ->
                Surface(
                    onClick = { viewModel.addShape(shp.kind, shp.name, selectedColor) },
                    shape = RoundedCornerShape(12.dp),
                    color = DantePanelAlt,
                    border = BorderStroke(1.dp, DanteLine),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(shp.glyph, color = Color(selectedColor), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(shp.name, color = DanteText, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun RichTextStyleSection(viewModel: DanteViewModel, clip: TimelineClip) {
    val outlineColors = remember { listOf(0x00000000L, 0xFF000000L, 0xFFFFFFFFL, 0xFF06B6D4L, 0xFFFFD180L, 0xFFFF375FL) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Gaya Teks Lanjutan", style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            StudioPill(
                label = "Kiri",
                selected = clip.textAlign == "left",
                icon = Icons.AutoMirrored.Rounded.FormatAlignLeft,
                onClick = { viewModel.updateSelectedClip { it.copy(textAlign = "left") } },
                modifier = Modifier.weight(1f),
            )
            StudioPill(
                label = "Tengah",
                selected = clip.textAlign == "center",
                icon = Icons.Outlined.FormatAlignCenter,
                onClick = { viewModel.updateSelectedClip { it.copy(textAlign = "center") } },
                modifier = Modifier.weight(1f),
            )
            StudioPill(
                label = "Kanan",
                selected = clip.textAlign == "right",
                icon = Icons.AutoMirrored.Rounded.FormatAlignRight,
                onClick = { viewModel.updateSelectedClip { it.copy(textAlign = "right") } },
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioPill(
                label = "Bayangan",
                selected = clip.textShadowEnabled,
                onClick = { viewModel.updateSelectedClip { it.copy(textShadowEnabled = !it.textShadowEnabled) } },
                modifier = Modifier.weight(1f),
            )
            StudioPill(
                label = "Kilau (Glow)",
                selected = clip.textGlowEnabled,
                onClick = { viewModel.updateSelectedClip { it.copy(textGlowEnabled = !it.textGlowEnabled) } },
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Outline", style = MaterialTheme.typography.labelSmall, color = DanteMuted)
            outlineColors.forEach { hex ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .background(if (hex == 0L) DantePanelAlt else Color(hex), CircleShape)
                        .border(2.dp, if (clip.textOutlineColorHex == hex) DanteAccent else DanteLine, CircleShape)
                        .clickable {
                            viewModel.updateSelectedClip {
                                it.copy(
                                    textOutlineColorHex = hex,
                                    textOutlineWidth = if (hex == 0L) 0f else it.textOutlineWidth.coerceAtLeast(3f),
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (hex == 0L) Text("×", color = DanteMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (clip.textOutlineColorHex != 0L) {
            LabeledSlider(
                label = "Tebal Outline",
                value = clip.textOutlineWidth,
                valueRange = 1f..10f,
                onValueChange = { v -> viewModel.updateSelectedClip("txt_ow") { it.copy(textOutlineWidth = v) } },
                displayText = "${clip.textOutlineWidth.toInt()} px",
            )
        }
    }
}

@Composable
fun AudioLevelMeter(level: Float, modifier: Modifier = Modifier) {
    val bars = 18
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(DantePanelAlt, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until bars) {
            val threshold = (i + 1).toFloat() / bars.toFloat()
            val lit = level >= threshold * 0.85f
            val barColor = when {
                !lit -> DanteLine.copy(alpha = 0.5f)
                i >= 14 -> DanteDanger
                i >= 10 -> Color(0xFFFFD180)
                else -> DanteAccent
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(if (lit) 16.dp else 8.dp)
                    .background(barColor, RoundedCornerShape(3.dp)),
            )
        }
    }
}

@Composable
fun CustomTemplateBadge(count: Int) {
    if (count <= 0) return
    Box(
        modifier = Modifier
            .background(DanteAccentBg, RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = DanteAccent, modifier = Modifier.size(12.dp))
            Text("$count Template Saya", color = DanteAccent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
