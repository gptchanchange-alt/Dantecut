package com.example.ui.screens

import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.example.engine.ConcatEngineHelpers
import com.example.engine.TimelineEngine
import com.example.model.ColorGrade
import com.example.model.DanteCatalogs
import com.example.model.DockCategoryId
import com.example.model.DrawingPoint
import com.example.model.ExportUiState
import com.example.model.MediaAsset
import com.example.model.ProjectSummary
import com.example.model.TimelineDocument
import com.example.model.TrackKind
import com.example.model.VoiceoverState
import com.example.ui.theme.ClipAudio
import com.example.ui.theme.ClipOverlay
import com.example.ui.theme.ClipSticker
import com.example.ui.theme.ClipSubtitle
import com.example.ui.theme.ClipText
import com.example.ui.theme.ClipVideo
import com.example.ui.theme.DanteAccent
import com.example.ui.theme.DanteAccentBg
import com.example.ui.theme.DanteAccentText
import com.example.ui.theme.DanteBg
import com.example.ui.theme.DanteLine
import com.example.ui.theme.DanteMuted
import com.example.ui.theme.DanteNavBg
import com.example.ui.theme.DantePanel
import com.example.ui.theme.DantePanelAlt
import com.example.ui.theme.DanteText
import com.example.ui.viewmodel.DanteViewModel
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EditorScreen(
    viewModel: DanteViewModel,
    project: ProjectSummary,
    timeline: TimelineDocument,
    mediaAssets: List<MediaAsset>,
    playing: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    activeDock: DockCategoryId?,
    drawMode: Boolean,
    drawColorHex: Long,
    drawWidthDp: Float,
    exportSheetOpen: Boolean,
    exportState: ExportUiState,
    voiceover: VoiceoverState,
) {
    BackHandler {
        if (exportSheetOpen) {
            viewModel.openExportSheet(false)
        } else if (activeDock != null) {
            viewModel.setActiveDock(null)
        } else {
            viewModel.closeEditor()
        }
    }

    var fullscreen by remember { mutableStateOf(false) }
    var loopEnabled by remember { mutableStateOf(true) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        viewModel.importMediaAndAppend(uris, asOverlay = false)
    }

    // Master timeline playback clock
    LaunchedEffect(playing, timeline.durationMs, loopEnabled) {
        if (!playing) return@LaunchedEffect
        val total = timeline.durationMs.coerceAtLeast(1000L)
        var lastTick = System.currentTimeMillis()
        while (true) {
            delay(33L)
            val now = System.currentTimeMillis()
            val dt = (now - lastTick).coerceIn(16L, 120L)
            lastTick = now
            val nextMs = viewModel.timeline.value.playheadMs + dt
            if (nextMs >= total) {
                if (loopEnabled) {
                    viewModel.seekTo(0L)
                } else {
                    viewModel.seekTo(total)
                    viewModel.setPlaying(false)
                    break
                }
            } else {
                viewModel.seekTo(nextMs)
            }
        }
    }

    val selectedClip = remember(timeline.clips, timeline.selectedClipId) {
        timeline.clips.firstOrNull { it.id == timeline.selectedClipId }
            ?: timeline.clips.firstOrNull { it.kind == TrackKind.VIDEO }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DanteBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Top studio toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(DanteNavBg)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = { viewModel.closeEditor() },
                modifier = Modifier.testTag("editor_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = DanteText)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    project.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${timeline.aspectId} • ${TimelineEngine.formatResolutionBadge(timeline.width, timeline.height, timeline.fps)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DanteAccent,
                )
            }
            IconButton(
                onClick = { viewModel.undo() },
                enabled = canUndo,
                modifier = Modifier.testTag("editor_undo_button"),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo",
                    tint = if (canUndo) DanteText else DanteLine,
                )
            }
            IconButton(
                onClick = { viewModel.redo() },
                enabled = canRedo,
                modifier = Modifier.testTag("editor_redo_button"),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Redo,
                    contentDescription = "Redo",
                    tint = if (canRedo) DanteText else DanteLine,
                )
            }
            Button(
                onClick = { viewModel.openExportSheet(true) },
                colors = ButtonDefaults.buttonColors(containerColor = DanteAccent, contentColor = DanteAccentText),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier.minimumInteractiveComponentSize().height(38.dp).testTag("editor_export_button"),
            ) {
                Text("Ekspor", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
        }

        // Preview Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (fullscreen) 1f else if (activeDock != null) 0.40f else 0.48f)
                .background(Color(0xFF050608))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            PreviewStage(
                timeline = timeline,
                mediaAssets = mediaAssets,
                playing = playing,
                drawMode = drawMode,
                drawColorHex = drawColorHex,
                drawWidthDp = drawWidthDp,
                onSelectClip = { viewModel.selectClip(it) },
                onMoveClip = { id, x, y -> viewModel.moveClipDirect(id, x, y) },
                onAddStroke = { pts -> viewModel.appendDrawingStroke(pts) },
            )
            if (drawMode) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = DanteAccent,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Brush, contentDescription = null, tint = DanteAccentText, modifier = Modifier.size(14.dp))
                        Text("Mode Gambar Aktif", color = DanteAccentText, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Transport bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(DantePanel)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    TimelineEngine.formatTimecode(timeline.playheadMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = DanteAccent,
                    fontSize = 11.sp,
                )
                Text(
                    "/ ${TimelineEngine.formatTimecode(timeline.durationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DanteMuted,
                    fontSize = 11.sp,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.seekTo(timeline.playheadMs - 1000L) }) {
                    Icon(Icons.Outlined.FastRewind, contentDescription = "Mundur 1 detik", tint = DanteText, modifier = Modifier.size(20.dp))
                }
                Surface(
                    onClick = { viewModel.togglePlaying() },
                    shape = CircleShape,
                    color = DanteAccent,
                    modifier = Modifier.size(48.dp).testTag("editor_play_pause_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) "Jeda" else "Putar",
                            tint = DanteAccentText,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                IconButton(onClick = { viewModel.seekTo(timeline.playheadMs + 1000L) }) {
                    Icon(Icons.Outlined.FastForward, contentDescription = "Maju 1 detik", tint = DanteText, modifier = Modifier.size(20.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { loopEnabled = !loopEnabled }) {
                    Icon(
                        Icons.Rounded.Repeat,
                        contentDescription = "Ulangi",
                        tint = if (loopEnabled) DanteAccent else DanteMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = { fullscreen = !fullscreen }) {
                    Icon(
                        if (fullscreen) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                        contentDescription = if (fullscreen) "Keluar layar penuh" else "Layar penuh",
                        tint = DanteText,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        if (!fullscreen) {
            if (activeDock != null) {
                EditorToolPanel(
                    category = activeDock,
                    viewModel = viewModel,
                    timeline = timeline,
                    selectedClip = selectedClip,
                    mediaAssets = mediaAssets,
                    drawMode = drawMode,
                    drawColorHex = drawColorHex,
                    drawWidthDp = drawWidthDp,
                    voiceover = voiceover,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.32f),
                )
            } else {
                TimelineBoard(
                    timeline = timeline,
                    playing = playing,
                    onSeek = { viewModel.seekTo(it) },
                    onSelectClip = { viewModel.selectClip(it) },
                    onZoomChange = { viewModel.setZoom(it) },
                    onToggleTrackMute = { viewModel.toggleTrackMute(it) },
                    onToggleTrackHidden = { viewModel.toggleTrackHidden(it) },
                    onToggleMagnetic = { viewModel.toggleMagneticTimeline() },
                    onToggleRipple = { viewModel.toggleRippleDelete() },
                    onAddMedia = {
                        mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.52f),
                )
            }

            EditorCategoryDock(
                activeDock = activeDock,
                onSelectDock = { viewModel.setActiveDock(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DanteNavBg)
                    .windowInsetsPadding(WindowInsets.navigationBars),
            )
        }
    }

    if (exportSheetOpen) {
        ExportBottomSheet(
            projectName = project.name,
            timeline = timeline,
            exportState = exportState,
            onDismiss = { viewModel.openExportSheet(false) },
            onStartExport = { options -> viewModel.startExportOptions(options) },
            onCancelExport = { viewModel.cancelExport() },
        )
    }
}

@Composable
private fun PreviewStage(
    timeline: TimelineDocument,
    mediaAssets: List<MediaAsset>,
    playing: Boolean,
    drawMode: Boolean,
    drawColorHex: Long,
    drawWidthDp: Float,
    onSelectClip: (String?) -> Unit,
    onMoveClip: (String, Float, Float) -> Unit,
    onAddStroke: (List<DrawingPoint>) -> Unit,
) {
    val context = LocalContext.current
    val aspect = (timeline.width.toFloat() / timeline.height.coerceAtLeast(1).toFloat()).coerceIn(0.45f, 2.4f)
    val playhead = timeline.playheadMs

    val videoTrackHidden = timeline.tracks.firstOrNull { it.kind == TrackKind.VIDEO }?.hidden == true
    val videoTrackMuted = timeline.tracks.firstOrNull { it.kind == TrackKind.VIDEO }?.muted == true
    val audioTrackMuted = timeline.tracks.firstOrNull { it.kind == TrackKind.AUDIO }?.muted == true

    // Half-open [startMs, endMs) boundary matching prevents clip switching lag
    val activeVideo = if (videoTrackHidden) null else timeline.clips
        .filter { it.kind == TrackKind.VIDEO }
        .sortedBy { it.startMs }
        .let { list ->
            list.firstOrNull { playhead >= it.startMs && playhead < it.endMs }
                ?: list.lastOrNull { playhead >= it.endMs }
                ?: list.firstOrNull()
        }

    val activeAudio = if (audioTrackMuted) null else timeline.clips
        .filter { it.kind == TrackKind.AUDIO && !it.muted }
        .sortedBy { it.startMs }
        .firstOrNull { playhead >= it.startMs && playhead < it.endMs }

    val activeOverlays = timeline.clips.filter { it.kind == TrackKind.OVERLAY && !ConcatEngineHelpers.isTrackHidden(timeline, it.trackId) && playhead >= it.startMs && playhead < it.endMs }
    val activeShapes = timeline.clips.filter { it.kind == TrackKind.SHAPE && !ConcatEngineHelpers.isTrackHidden(timeline, it.trackId) && playhead >= it.startMs && playhead < it.endMs }
    val activeTexts = timeline.clips.filter { (it.kind == TrackKind.TEXT || it.kind == TrackKind.SUBTITLE) && !ConcatEngineHelpers.isTrackHidden(timeline, it.trackId) && playhead >= it.startMs && playhead < it.endMs }
    val activeStickers = timeline.clips.filter { it.kind == TrackKind.STICKER && !ConcatEngineHelpers.isTrackHidden(timeline, it.trackId) && playhead >= it.startMs && playhead < it.endMs }

    val isVideoUri = remember(activeVideo?.mediaUri, activeVideo?.mediaId, mediaAssets) {
        TimelineEngine.isVideoUri(activeVideo?.mediaUri, mediaAssets, activeVideo?.mediaId)
    }

    val videoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }
    val audioPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            videoPlayer.release()
            audioPlayer.release()
        }
    }

    LaunchedEffect(activeVideo?.mediaUri, isVideoUri) {
        val uri = activeVideo?.mediaUri
        if (isVideoUri && !uri.isNullOrBlank()) {
            videoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(uri)))
            videoPlayer.prepare()
        } else {
            videoPlayer.stop()
            videoPlayer.clearMediaItems()
        }
    }

    val activeVideoEval = activeVideo?.let { ConcatEngineHelpers.evaluateClipAt(it, playhead) }
    val activeAudioEval = activeAudio?.let { ConcatEngineHelpers.evaluateClipAt(it, playhead) }

    LaunchedEffect(activeVideo?.id, activeVideo?.speed, activeVideoEval?.volume, activeVideo?.muted, videoTrackMuted, playing, activeVideo?.frozen) {
        if (isVideoUri && activeVideo != null) {
            val vol = if (activeVideo.muted || videoTrackMuted) 0f else (activeVideoEval?.volume ?: activeVideo.volume).coerceIn(0f, 1f)
            videoPlayer.volume = vol
            videoPlayer.playbackParameters = PlaybackParameters(activeVideo.speed.coerceIn(0.25f, 4f))
            videoPlayer.playWhenReady = playing && !activeVideo.frozen
        } else {
            videoPlayer.playWhenReady = false
        }
    }

    LaunchedEffect(playhead, activeVideo?.id, playing, isVideoUri) {
        if (isVideoUri && activeVideo != null) {
            val targetPos = ((playhead - activeVideo.startMs) * activeVideo.speed + activeVideo.trimStartMs)
                .toLong().coerceIn(0L, activeVideo.sourceDurationMs.coerceAtLeast(0L))
            if (!playing || abs(videoPlayer.currentPosition - targetPos) > 450L) {
                videoPlayer.seekTo(targetPos)
            }
        }
    }

    LaunchedEffect(activeAudio?.mediaUri) {
        val uri = activeAudio?.mediaUri
        if (!uri.isNullOrBlank()) {
            audioPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(uri)))
            audioPlayer.prepare()
        } else {
            audioPlayer.stop()
            audioPlayer.clearMediaItems()
        }
    }

    LaunchedEffect(activeAudio?.id, activeAudioEval?.volume, activeAudio?.speed, playing) {
        if (activeAudio != null) {
            audioPlayer.volume = (activeAudioEval?.volume ?: activeAudio.volume).coerceIn(0f, 1f)
            audioPlayer.playbackParameters = PlaybackParameters(activeAudio.speed.coerceIn(0.25f, 4f))
            audioPlayer.playWhenReady = playing
        } else {
            audioPlayer.playWhenReady = false
        }
    }

    // Properly sync audio track playhead position during scrubbing & playback
    LaunchedEffect(playhead, activeAudio?.id, playing) {
        if (activeAudio != null) {
            val targetPos = ((playhead - activeAudio.startMs) * activeAudio.speed + activeAudio.trimStartMs)
                .toLong().coerceIn(0L, activeAudio.sourceDurationMs.coerceAtLeast(0L))
            if (!playing || abs(audioPlayer.currentPosition - targetPos) > 450L) {
                audioPlayer.seekTo(targetPos)
            }
        }
    }

    val grade = activeVideo?.colorGrade ?: ColorGrade.Neutral
    val androidMatrix = remember(grade) { TimelineEngine.buildColorMatrix(grade) }
    val composeColorFilter = remember(androidMatrix) {
        ColorMatrix(androidMatrix.array).let { ColorFilter.colorMatrix(it) }
    }

    val transitionProgress = activeVideo?.transitionIn?.let { tr ->
        val elapsed = (playhead - activeVideo.startMs).coerceAtLeast(0L)
        if (tr.durationMs > 0L && elapsed < tr.durationMs) (elapsed.toFloat() / tr.durationMs.toFloat()).coerceIn(0f, 1f)
        else 1f
    } ?: 1f

    val transKind = activeVideo?.transitionIn?.kind ?: "none"
    val transAlpha = when (transKind) {
        "fade", "dissolve", "cross-dissolve", "fade-black" -> transitionProgress
        else -> 1f
    }
    val transScale = when (transKind) {
        "zoom" -> 1.25f - 0.25f * transitionProgress
        "zoom-out" -> 0.8f + 0.2f * transitionProgress
        else -> 1f
    }
    val activeDraftStroke = remember { mutableStateListOf<DrawingPoint>() }

    // Outer BoxWithConstraints guarantees zero horizontal/vertical clipping on ALL 8 aspect ratios
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val fitW = minOf(maxWidth, maxHeight * aspect)
        val fitH = fitW / aspect
        val density = LocalDensity.current
        val stageW = with(density) { fitW.toPx() }.coerceAtLeast(1f)
        val stageH = with(density) { fitH.toPx() }.coerceAtLeast(1f)

        val maskShape = remember(activeVideo?.maskMode) {
            when (activeVideo?.maskMode) {
                "circle" -> CircleShape
                "rounded" -> RoundedCornerShape(36.dp)
                "diamond" -> GenericShape { size, _ ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    moveTo(cx, 0f)
                    lineTo(size.width, cy)
                    lineTo(cx, size.height)
                    lineTo(0f, cy)
                    close()
                }
                "heart" -> GenericShape { size, _ ->
                    val w = size.width
                    val h = size.height
                    moveTo(w * 0.5f, h * 0.92f)
                    cubicTo(w * 0.05f, h * 0.62f, w * 0.02f, h * 0.14f, w * 0.5f, h * 0.34f)
                    cubicTo(w * 0.98f, h * 0.14f, w * 0.95f, h * 0.62f, w * 0.5f, h * 0.92f)
                    close()
                }
                "linear" -> GenericShape { size, _ ->
                    addRect(Rect(0f, 0f, size.width, size.height * 0.55f))
                }
                "mirror" -> GenericShape { size, _ ->
                    addRect(Rect(0f, size.height * 0.2f, size.width, size.height * 0.8f))
                }
                else -> RectangleShape
            }
        }
        val bgModifier = when (timeline.canvasBgMode) {
            "solid" -> Modifier.background(Color(timeline.canvasBgColorHex))
            "gradient" -> Modifier.background(
                Brush.linearGradient(listOf(Color(timeline.canvasBgColorHex), Color(timeline.canvasBgColor2Hex)))
            )
            else -> Modifier.background(Color(0xFF0B0D12))
        }

        Box(
            modifier = Modifier
                .size(width = fitW, height = fitH)
                .clip(RoundedCornerShape(14.dp))
                .then(bgModifier)
                .border(1.dp, DanteLine, RoundedCornerShape(14.dp))
                .clipToBounds(),
        ) {
            // Optional blurred background copy when canvasBgMode == "blur"
            val blurBgUri = activeVideo?.thumbnailUri ?: activeVideo?.mediaUri
            if (timeline.canvasBgMode == "blur" && !blurBgUri.isNullOrBlank()) {
                AsyncImage(
                    model = blurBgUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().blur(24.dp).alpha(0.65f),
                )
            }

            // Video / Image base layer (uses TextureView so hardware ColorMatrixColorFilter works live!)
            val cropPadStart = fitW * (activeVideo?.cropLeft ?: 0f)
            val cropPadEnd = fitW * (activeVideo?.cropRight ?: 0f)
            val cropPadTop = fitH * (activeVideo?.cropTop ?: 0f)
            val cropPadBottom = fitH * (activeVideo?.cropBottom ?: 0f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = cropPadStart, end = cropPadEnd, top = cropPadTop, bottom = cropPadBottom)
                    .clip(maskShape)
                    .graphicsLayer {
                        val ev = activeVideoEval
                        alpha = (ev?.opacity ?: activeVideo?.opacity ?: 1f) * transAlpha
                        scaleX = (ev?.scaleX ?: activeVideo?.scale ?: 1f) * transScale
                        scaleY = (ev?.scaleY ?: activeVideo?.scale ?: 1f) * transScale
                        rotationZ = ev?.rotationDeg ?: activeVideo?.rotationDeg ?: 0f
                        translationX = (ev?.offsetXFraction ?: 0f) * stageW
                        translationY = (ev?.offsetYFraction ?: 0f) * stageH
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (activeVideo != null && isVideoUri && !activeVideo.mediaUri.isNullOrBlank()) {
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                videoPlayer.setVideoTextureView(this)
                            }
                        },
                        update = { tv ->
                            val paint = Paint().apply {
                                colorFilter = ColorMatrixColorFilter(androidMatrix)
                            }
                            tv.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
                            tv.setLayerPaint(paint)
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (activeVideo != null && !activeVideo.mediaUri.isNullOrBlank()) {
                    AsyncImage(
                        model = activeVideo.thumbnailUri ?: activeVideo.mediaUri,
                        contentDescription = activeVideo.label,
                        contentScale = ContentScale.Crop,
                        colorFilter = composeColorFilter,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Kanvas Kosong", style = MaterialTheme.typography.titleMedium, color = DanteMuted)
                        Text("Ketuk + Media di timeline untuk mulai", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Visual LUT / Effects overlay layer
            if (activeVideo != null) {
                val lutDef = DanteCatalogs.BUNDLED_LUTS.firstOrNull { it.id == grade.lutId }
                if (lutDef != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(lutDef.previewColor.copy(alpha = (0.18f * grade.lutIntensity).coerceIn(0f, 0.35f))),
                    )
                }
                val vignetteAmt = grade.vignette.coerceAtLeast(
                    activeVideo.effects.firstOrNull { it.kind == "vignette" && it.enabled }?.intensity ?: 0f
                )
                if (vignetteAmt > 0.04f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = (vignetteAmt * 0.78f).coerceIn(0f, 0.85f)))
                                )
                            ),
                    )
                }
                val leak = activeVideo.effects.firstOrNull { it.kind == "lightLeak" && it.enabled }?.intensity ?: 0f
                if (leak > 0.04f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFFFF8C42).copy(alpha = leak * 0.38f), Color.Transparent)
                                )
                            ),
                    )
                }
                val glow = activeVideo.effects.firstOrNull { it.kind == "glow" && it.enabled }?.intensity ?: 0f
                if (glow > 0.04f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = glow * 0.14f)),
                    )
                }
                if (transKind == "flash" && transitionProgress < 0.85f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = (1f - transitionProgress) * 0.85f)),
                    )
                }
            }

            // Overlay clips (evaluated with keyframes + animations)
            activeOverlays.forEach { ov ->
                key(ov.id) {
                    val currentPosX by rememberUpdatedState(ov.posX)
                    val currentPosY by rememberUpdatedState(ov.posY)
                    val ev = ConcatEngineHelpers.evaluateClipAt(ov, playhead)
                    val ox = (((ev.posX + ev.offsetXFraction) - 0.5f) * stageW).roundToInt()
                    val oy = (((ev.posY + ev.offsetYFraction) - 0.5f) * stageH).roundToInt()
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset { IntOffset(ox, oy) }
                            .graphicsLayer {
                                scaleX = ev.scaleX
                                scaleY = ev.scaleY
                                rotationZ = ev.rotationDeg
                                alpha = ev.opacity
                            }
                            .size(110.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (timeline.selectedClipId == ov.id) 2.dp else 0.dp,
                                color = if (timeline.selectedClipId == ov.id) DanteAccent else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelectClip(ov.id) }
                            .pointerInput(ov.id, stageW, stageH) {
                                var dragPosX = currentPosX
                                var dragPosY = currentPosY
                                detectDragGestures(
                                    onDragStart = {
                                        dragPosX = currentPosX
                                        dragPosY = currentPosY
                                        onSelectClip(ov.id)
                                    },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        dragPosX = (dragPosX + drag.x / stageW).coerceIn(0f, 1f)
                                        dragPosY = (dragPosY + drag.y / stageH).coerceIn(0f, 1f)
                                        onMoveClip(ov.id, dragPosX, dragPosY)
                                    },
                                )
                            },
                    ) {
                        AsyncImage(
                            model = ov.thumbnailUri ?: ov.mediaUri,
                            contentDescription = ov.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // Shape overlays (vector shapes matching MediaExporter geometry + stroke)
            activeShapes.forEach { shp ->
                key(shp.id) {
                    val currentPosX by rememberUpdatedState(shp.posX)
                    val currentPosY by rememberUpdatedState(shp.posY)
                    val ev = ConcatEngineHelpers.evaluateClipAt(shp, playhead)
                    val ox = (((ev.posX + ev.offsetXFraction) - 0.5f) * stageW).roundToInt()
                    val oy = (((ev.posY + ev.offsetYFraction) - 0.5f) * stageH).roundToInt()
                    val isSelected = timeline.selectedClipId == shp.id
                    val baseBoxDp = if (shp.shapeKind == "lower-third") 132.dp to 48.dp else 72.dp to 72.dp
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset { IntOffset(ox, oy) }
                            .graphicsLayer {
                                scaleX = ev.scaleX
                                scaleY = ev.scaleY
                                rotationZ = ev.rotationDeg
                                alpha = ev.opacity
                            }
                            .size(width = baseBoxDp.first, height = baseBoxDp.second)
                            .border(
                                width = if (isSelected) 1.5.dp else 0.dp,
                                color = if (isSelected) DanteAccent else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelectClip(shp.id) }
                            .pointerInput(shp.id, stageW, stageH) {
                                var dragPosX = currentPosX
                                var dragPosY = currentPosY
                                detectDragGestures(
                                    onDragStart = {
                                        dragPosX = currentPosX
                                        dragPosY = currentPosY
                                        onSelectClip(shp.id)
                                    },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        dragPosX = (dragPosX + drag.x / stageW).coerceIn(0f, 1f)
                                        dragPosY = (dragPosY + drag.y / stageH).coerceIn(0f, 1f)
                                        onMoveClip(shp.id, dragPosX, dragPosY)
                                    },
                                )
                            }
                            .padding(6.dp),
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = minOf(size.width, size.height) * 0.44f
                            val path = Path().apply {
                                when (shp.shapeKind) {
                                    "circle" -> addOval(Rect(cx - r, cy - r, cx + r, cy + r))
                                    "pill" -> addRoundRect(
                                        RoundRect(cx - r * 1.15f, cy - r * 0.48f, cx + r * 1.15f, cy + r * 0.48f, CornerRadius(r, r))
                                    )
                                    "lower-third" -> addRoundRect(
                                        RoundRect(0f, cy - r * 0.72f, size.width, cy + r * 0.72f, CornerRadius(10f, 10f))
                                    )
                                    "rounded" -> addRoundRect(
                                        RoundRect(cx - r, cy - r, cx + r, cy + r, CornerRadius(r * 0.35f, r * 0.35f))
                                    )
                                    "triangle" -> {
                                        moveTo(cx, cy - r)
                                        lineTo(cx + r, cy + r * 0.85f)
                                        lineTo(cx - r, cy + r * 0.85f)
                                        close()
                                    }
                                    "diamond" -> {
                                        moveTo(cx, cy - r)
                                        lineTo(cx + r, cy)
                                        lineTo(cx, cy + r)
                                        lineTo(cx - r, cy)
                                        close()
                                    }
                                    "star" -> {
                                        for (i in 0 until 10) {
                                            val rad = Math.toRadians((i * 36.0) - 90.0)
                                            val rr = if (i % 2 == 0) r else r * 0.45f
                                            val px = cx + (kotlin.math.cos(rad) * rr).toFloat()
                                            val py = cy + (kotlin.math.sin(rad) * rr).toFloat()
                                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                                        }
                                        close()
                                    }
                                    "heart" -> {
                                        moveTo(cx, cy + r * 0.85f)
                                        cubicTo(cx - r * 1.35f, cy + r * 0.05f, cx - r * 1.05f, cy - r * 0.95f, cx, cy - r * 0.3f)
                                        cubicTo(cx + r * 1.05f, cy - r * 0.95f, cx + r * 1.35f, cy + r * 0.05f, cx, cy + r * 0.85f)
                                        close()
                                    }
                                    "arrow" -> {
                                        moveTo(cx - r, cy - r * 0.38f)
                                        lineTo(cx + r * 0.1f, cy - r * 0.38f)
                                        lineTo(cx + r * 0.1f, cy - r * 0.82f)
                                        lineTo(cx + r, cy)
                                        lineTo(cx + r * 0.1f, cy + r * 0.82f)
                                        lineTo(cx + r * 0.1f, cy + r * 0.38f)
                                        lineTo(cx - r, cy + r * 0.38f)
                                        close()
                                    }
                                    else -> addRect(Rect(cx - r, cy - r, cx + r, cy + r))
                                }
                            }
                            drawPath(path, color = Color(shp.shapeColorHex))
                            if (shp.shapeStrokeWidth > 0.5f) {
                                drawPath(
                                    path,
                                    color = Color(shp.shapeStrokeHex),
                                    style = Stroke(width = shp.shapeStrokeWidth.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                        }
                    }
                }
            }

            // Text & Subtitle overlays (with keyframes, In/Out/Loop anim, align, shadow, glow, outline)
            activeTexts.forEach { txt ->
                key(txt.id) {
                    val currentPosX by rememberUpdatedState(txt.posX)
                    val currentPosY by rememberUpdatedState(txt.posY)
                    val ev = ConcatEngineHelpers.evaluateClipAt(txt, playhead)
                    val ox = (((ev.posX + ev.offsetXFraction) - 0.5f) * stageW).roundToInt()
                    val oy = (((ev.posY + ev.offsetYFraction) - 0.5f) * stageH).roundToInt()
                    val isSelected = timeline.selectedClipId == txt.id
                    val fontFamily = rememberAssetFont(txt.fontId)
                    val align = when (txt.textAlign) {
                        "left" -> TextAlign.Start
                        "right" -> TextAlign.End
                        else -> TextAlign.Center
                    }
                    val textShadow = when {
                        txt.textGlowEnabled -> Shadow(color = Color(txt.textColorHex), offset = Offset.Zero, blurRadius = 18f)
                        txt.textShadowEnabled -> Shadow(color = Color.Black, offset = Offset(3f, 3f), blurRadius = 6f)
                        else -> null
                    }
                    val labelText = txt.textContent.ifBlank { txt.label }
                    val renderFontSize = (txt.fontSizeSp * 0.72f).sp

                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset { IntOffset(ox, oy) }
                            .graphicsLayer {
                                scaleX = ev.scaleX
                                scaleY = ev.scaleY
                                rotationZ = ev.rotationDeg
                                alpha = ev.opacity
                            }
                            .background(Color(txt.textBgHex), RoundedCornerShape(8.dp))
                            .border(
                                width = if (isSelected) 1.5.dp else 0.dp,
                                color = if (isSelected) DanteAccent else Color.Transparent,
                                shape = RoundedCornerShape(8.dp),
                            )
                            .clickable { onSelectClip(txt.id) }
                            .pointerInput(txt.id, stageW, stageH) {
                                var dragPosX = currentPosX
                                var dragPosY = currentPosY
                                detectDragGestures(
                                    onDragStart = {
                                        dragPosX = currentPosX
                                        dragPosY = currentPosY
                                        onSelectClip(txt.id)
                                    },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        dragPosX = (dragPosX + drag.x / stageW).coerceIn(0f, 1f)
                                        dragPosY = (dragPosY + drag.y / stageH).coerceIn(0f, 1f)
                                        onMoveClip(txt.id, dragPosX, dragPosY)
                                    },
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (txt.textOutlineWidth > 0.3f && txt.textOutlineColorHex != 0L) {
                            Text(
                                text = labelText,
                                color = Color(txt.textOutlineColorHex),
                                fontFamily = fontFamily,
                                fontSize = renderFontSize,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = align,
                                style = TextStyle(
                                    drawStyle = Stroke(
                                        width = (txt.textOutlineWidth * 2f).coerceAtLeast(1f),
                                        join = StrokeJoin.Round,
                                    )
                                ),
                            )
                        }
                        Text(
                            text = labelText,
                            color = Color(txt.textColorHex),
                            fontFamily = fontFamily,
                            fontSize = renderFontSize,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = align,
                            style = TextStyle(shadow = textShadow),
                        )
                    }
                }
            }

            // Sticker overlays (evaluated with keyframes + animations)
            activeStickers.forEach { stk ->
                key(stk.id) {
                    val currentPosX by rememberUpdatedState(stk.posX)
                    val currentPosY by rememberUpdatedState(stk.posY)
                    val ev = ConcatEngineHelpers.evaluateClipAt(stk, playhead)
                    val ox = (((ev.posX + ev.offsetXFraction) - 0.5f) * stageW).roundToInt()
                    val oy = (((ev.posY + ev.offsetYFraction) - 0.5f) * stageH).roundToInt()
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset { IntOffset(ox, oy) }
                            .graphicsLayer {
                                scaleX = ev.scaleX
                                scaleY = ev.scaleY
                                rotationZ = ev.rotationDeg
                                alpha = ev.opacity
                            }
                            .border(
                                width = if (timeline.selectedClipId == stk.id) 1.5.dp else 0.dp,
                                color = if (timeline.selectedClipId == stk.id) DanteAccent else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelectClip(stk.id) }
                            .pointerInput(stk.id, stageW, stageH) {
                                var dragPosX = currentPosX
                                var dragPosY = currentPosY
                                detectDragGestures(
                                    onDragStart = {
                                        dragPosX = currentPosX
                                        dragPosY = currentPosY
                                        onSelectClip(stk.id)
                                    },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        dragPosX = (dragPosX + drag.x / stageW).coerceIn(0f, 1f)
                                        dragPosY = (dragPosY + drag.y / stageH).coerceIn(0f, 1f)
                                        onMoveClip(stk.id, dragPosX, dragPosY)
                                    },
                                )
                            }
                            .padding(6.dp),
                    ) {
                        Text(
                            text = stk.stickerGlyph ?: "★",
                            fontSize = 36.sp,
                            color = DanteAccent,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }

            // Freehand Drawing Layer
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (drawMode) {
                            Modifier.pointerInput(drawColorHex, drawWidthDp) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        activeDraftStroke.clear()
                                        activeDraftStroke.add(DrawingPoint(offset.x / size.width, offset.y / size.height))
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activeDraftStroke.add(
                                            DrawingPoint(
                                                (change.position.x / size.width).coerceIn(0f, 1f),
                                                (change.position.y / size.height).coerceIn(0f, 1f),
                                            )
                                        )
                                    },
                                    onDragEnd = {
                                        onAddStroke(activeDraftStroke.toList())
                                        activeDraftStroke.clear()
                                    },
                                    onDragCancel = {
                                        activeDraftStroke.clear()
                                    },
                                )
                            }
                        } else Modifier
                    ),
            ) {
                fun renderStroke(points: List<DrawingPoint>, color: Color, widthDp: Float) {
                    if (points.size < 2) return
                    val path = Path()
                    points.forEachIndexed { idx, p ->
                        val x = p.x * size.width
                        val y = p.y * size.height
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path,
                        color = color,
                        style = Stroke(width = widthDp.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
                timeline.strokes.forEach { s ->
                    renderStroke(s.points, Color(s.colorHex), s.widthDp)
                }
                if (activeDraftStroke.size >= 2) {
                    renderStroke(activeDraftStroke, Color(drawColorHex), drawWidthDp)
                }
            }
        }
    }
}

@Composable
private fun rememberAssetFont(fontId: String): FontFamily {
    val context = LocalContext.current
    return remember(fontId) {
        val def = DanteCatalogs.FONT_CATALOG.firstOrNull { it.id == fontId }
        if (def != null) {
            runCatching {
                val tf = Typeface.createFromAsset(context.assets, "fonts/${def.assetFile}")
                FontFamily(tf)
            }.getOrDefault(FontFamily.SansSerif)
        } else FontFamily.SansSerif
    }
}

@Composable
private fun TimelineBoard(
    timeline: TimelineDocument,
    playing: Boolean,
    onSeek: (Long) -> Unit,
    onSelectClip: (String?) -> Unit,
    onZoomChange: (Float) -> Unit,
    onToggleTrackMute: (String) -> Unit,
    onToggleTrackHidden: (String) -> Unit,
    onToggleMagnetic: () -> Unit,
    onToggleRipple: () -> Unit,
    onAddMedia: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val dpPerSec = timeline.zoomDpPerSec
    val totalSec = ((timeline.durationMs.coerceAtLeast(10_000L)) / 1000f) + 3f
    val boardWidthDp = (totalSec * dpPerSec).dp
    val playheadXDp = ((timeline.playheadMs / 1000f) * dpPerSec).dp

    // Auto-scroll timeline horizontally while playing so playhead stays visible
    LaunchedEffect(timeline.playheadMs, playing, dpPerSec) {
        if (!playing) return@LaunchedEffect
        val targetPx = with(density) { playheadXDp.toPx() }.toInt()
        val viewWidth = scrollState.viewportSize.coerceAtLeast(200)
        if (targetPx > scrollState.value + viewWidth - 80 || targetPx < scrollState.value) {
            scrollState.scrollTo((targetPx - 80).coerceAtLeast(0))
        }
    }

    Column(modifier = modifier.background(DanteBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(DantePanelAlt)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = onAddMedia,
                    shape = RoundedCornerShape(8.dp),
                    color = DanteAccentBg,
                    border = BorderStroke(1.dp, DanteAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("timeline_add_media_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "Tambah Media", tint = DanteAccent, modifier = Modifier.size(15.dp))
                        Text("+ Media", color = DanteAccent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                IconButton(onClick = onToggleMagnetic, modifier = Modifier.testTag("toggle_magnetic_button")) {
                    Icon(
                        if (timeline.magneticTimeline) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                        contentDescription = if (timeline.magneticTimeline) "Timeline Magnetik aktif" else "Timeline Magnetik nonaktif",
                        tint = if (timeline.magneticTimeline) DanteAccent else DanteMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onToggleRipple,
                    shape = RoundedCornerShape(8.dp),
                    color = if (timeline.rippleDelete) DanteAccentBg else Color.Transparent,
                    border = BorderStroke(1.dp, if (timeline.rippleDelete) DanteAccent.copy(alpha = 0.5f) else DanteLine),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_ripple_button"),
                ) {
                    Text(
                        "Ripple",
                        color = if (timeline.rippleDelete) DanteAccent else DanteMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                IconButton(onClick = { onZoomChange(dpPerSec - 18f) }) {
                    Icon(Icons.Outlined.ZoomOut, contentDescription = "Perkecil timeline", tint = DanteMuted, modifier = Modifier.size(18.dp))
                }
                Text("${dpPerSec.toInt()}dp/d", style = MaterialTheme.typography.labelSmall)
                IconButton(onClick = { onZoomChange(dpPerSec + 18f) }) {
                    Icon(Icons.Outlined.ZoomIn, contentDescription = "Perbesar timeline", tint = DanteMuted, modifier = Modifier.size(18.dp))
                }
            }
        }

        val visibleTracks = timeline.tracks.filter { track ->
            track.kind == TrackKind.VIDEO || track.kind == TrackKind.AUDIO ||
                timeline.clips.any { it.trackId == track.id }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 8.dp),
        ) {
            // Fixed left track controls column (Mute / Hide always reachable without scrolling)
            Column(
                modifier = Modifier
                    .width(52.dp)
                    .padding(start = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(26.dp))
                visibleTracks.forEach { track ->
                    val trackHeight = when (track.kind) {
                        TrackKind.VIDEO -> 54.dp
                        TrackKind.AUDIO -> 42.dp
                        else -> 34.dp
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(trackHeight)
                            .background(DantePanelAlt, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (track.kind == TrackKind.AUDIO) {
                            IconButton(
                                onClick = { onToggleTrackMute(track.id) },
                                modifier = Modifier.testTag("track_mute_${track.id}"),
                            ) {
                                Icon(
                                    if (track.muted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = if (track.muted) "Aktifkan suara ${track.name}" else "Bisukan ${track.name}",
                                    tint = if (track.muted) Color(0xFFFF8A80) else DanteMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { onToggleTrackHidden(track.id) },
                                modifier = Modifier.testTag("track_hide_${track.id}"),
                            ) {
                                Icon(
                                    if (track.hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (track.hidden) "Tampilkan ${track.name}" else "Sembunyikan ${track.name}",
                                    tint = if (track.hidden) Color(0xFFFFD180) else DanteMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Horizontally scrollable ruler + tracks + playhead needle
            Box(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState)
                    .padding(horizontal = 8.dp),
            ) {
                Column(
                    modifier = Modifier.width(boardWidthDp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Time ruler supports BOTH tap and drag scrubbing
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .pointerInput(dpPerSec) {
                                detectTapGestures { offset ->
                                    val sec = with(density) { offset.x.toDp().value } / dpPerSec
                                    onSeek((sec * 1000f).toLong())
                                }
                            }
                            .pointerInput(dpPerSec) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val sec = with(density) { offset.x.toDp().value } / dpPerSec
                                        onSeek((sec * 1000f).toLong())
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val sec = with(density) { change.position.x.toDp().value } / dpPerSec
                                        onSeek((sec * 1000f).toLong())
                                    },
                                )
                            },
                    ) {
                        val secCount = totalSec.toInt()
                        for (s in 0..secCount) {
                            val xDp = (s * dpPerSec).dp
                            Text(
                                text = TimelineEngine.formatDuration(s * 1000L),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = DanteMuted,
                                modifier = Modifier.offset(x = xDp),
                            )
                        }
                    }

                    visibleTracks.forEach { track ->
                        val trackClips = timeline.clips.filter { it.trackId == track.id }.sortedBy { it.startMs }
                        val trackHeight = when (track.kind) {
                            TrackKind.VIDEO -> 54.dp
                            TrackKind.AUDIO -> 42.dp
                            else -> 34.dp
                        }
                        val trackColor = when (track.kind) {
                            TrackKind.VIDEO -> ClipVideo
                            TrackKind.OVERLAY -> ClipOverlay
                            TrackKind.SHAPE -> Color(0xFF0EA5E9)
                            TrackKind.TEXT -> ClipText
                            TrackKind.SUBTITLE -> ClipSubtitle
                            TrackKind.STICKER -> ClipSticker
                            TrackKind.AUDIO -> ClipAudio
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(trackHeight)
                                .alpha(if (track.hidden) 0.4f else 1f)
                                .background(DantePanel, RoundedCornerShape(8.dp)),
                        ) {
                            if (trackClips.isEmpty()) {
                                Text(
                                    track.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DanteMuted.copy(alpha = 0.45f),
                                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp),
                                )
                            }
                            trackClips.forEach { clip ->
                                val startDp = ((clip.startMs / 1000f) * dpPerSec).dp
                                val widthDp = ((clip.durationMs / 1000f) * dpPerSec).dp.coerceAtLeast(48.dp)
                                val isSelected = timeline.selectedClipId == clip.id
                                val waveform = remember(clip.id) { TimelineEngine.sampleWaveformBars(clip.id, 30) }

                                Box(
                                    modifier = Modifier
                                        .offset(x = startDp)
                                        .width(widthDp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(trackColor.copy(alpha = if (isSelected) 0.96f else 0.78f))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) DanteAccent else Color.White.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(8.dp),
                                        )
                                        .clickable {
                                            onSelectClip(clip.id)
                                            onSeek(clip.startMs)
                                        },
                                ) {
                                    if (track.kind == TrackKind.VIDEO && !clip.thumbnailUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = clip.thumbnailUri,
                                            contentDescription = clip.label,
                                            contentScale = ContentScale.Crop,
                                            alpha = 0.45f,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    if (track.kind == TrackKind.AUDIO) {
                                        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 6.dp)) {
                                            val step = size.width / waveform.size.coerceAtLeast(1)
                                            waveform.forEachIndexed { i, amp ->
                                                val bh = size.height * amp
                                                drawLine(
                                                    color = Color.White.copy(alpha = 0.52f),
                                                    start = Offset(i * step + step / 2f, (size.height - bh) / 2f),
                                                    end = Offset(i * step + step / 2f, (size.height + bh) / 2f),
                                                    strokeWidth = 2.dp.toPx(),
                                                    cap = StrokeCap.Round,
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        if (clip.muted || track.muted) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeOff, contentDescription = "Bisu", tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                        Text(
                                            text = "${clip.label} • ${TimelineEngine.formatDuration(clip.durationMs)}",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Playhead vertical needle
                Box(
                    modifier = Modifier
                        .offset(x = playheadXDp)
                        .fillMaxHeight()
                        .width(2.dp)
                        .background(DanteAccent),
                )
                Box(
                    modifier = Modifier
                        .offset(x = playheadXDp - 5.dp)
                        .size(12.dp)
                        .background(DanteAccent, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun EditorCategoryDock(
    activeDock: DockCategoryId?,
    onSelectDock: (DockCategoryId) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(DanteCatalogs.MAIN_DOCK, key = { it.id.name }) { item ->
            val selected = activeDock == item.id
            Surface(
                onClick = { onSelectDock(item.id) },
                color = if (selected) DanteAccentBg else Color.Transparent,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(54.dp).testTag("dock_${item.id.name.lowercase()}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        item.icon,
                        contentDescription = item.label,
                        tint = if (selected) DanteAccent else DanteMuted,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        item.label,
                        color = if (selected) DanteAccent else DanteMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
