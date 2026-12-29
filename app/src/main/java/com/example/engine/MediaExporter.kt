package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.model.DanteCatalogs
import com.example.model.ExportCodec
import com.example.model.ExportOptions
import com.example.model.ExportUiState
import com.example.model.MediaAsset
import com.example.model.SocialExportPreset
import com.example.model.TimelineClip
import com.example.model.TimelineDocument
import com.example.model.TrackKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class MediaExporter(private val context: Context) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val state: StateFlow<ExportUiState> = _state.asStateFlow()

    @Volatile
    private var activeTransformer: Transformer? = null
    @Volatile
    private var activeOutFile: File? = null

    fun reset() {
        _state.value = ExportUiState.Idle
    }

    @OptIn(UnstableApi::class)
    fun cancel() {
        activeTransformer?.cancel()
        activeTransformer = null
        activeOutFile?.delete()
        activeOutFile = null
        _state.value = ExportUiState.Idle
    }

    @OptIn(UnstableApi::class)
    suspend fun exportMp4(
        projectName: String,
        timeline: TimelineDocument,
        mediaAssets: List<MediaAsset>,
        preset: SocialExportPreset,
    ) {
        exportMp4(
            projectName = projectName,
            timeline = timeline,
            mediaAssets = mediaAssets,
            options = ExportOptions(
                width = preset.width,
                height = preset.height,
                fps = preset.fps,
                presetName = preset.name,
            ),
        )
    }

    @OptIn(UnstableApi::class)
    suspend fun exportMp4(
        projectName: String,
        timeline: TimelineDocument,
        mediaAssets: List<MediaAsset>,
        options: ExportOptions,
        fallbackToH264: Boolean = false,
    ) {
        if (activeTransformer != null && !fallbackToH264) {
            return
        }
        val videoTrackHidden = timeline.tracks.firstOrNull { it.kind == TrackKind.VIDEO }?.hidden == true
        val videoTrackMuted = timeline.tracks.firstOrNull { it.kind == TrackKind.VIDEO }?.muted == true
        val visualClips = timeline.clips
            .filter { it.kind == TrackKind.VIDEO && !it.mediaUri.isNullOrBlank() }
            .sortedBy { it.startMs }

        if (visualClips.isEmpty() || videoTrackHidden) {
            _state.value = ExportUiState.Error(
                if (videoTrackHidden) "Track Video sedang disembunyikan. Tampilkan kembali sebelum mengekspor."
                else "Tambahkan minimal 1 klip video atau foto ke track Video untuk mengekspor MP4."
            )
            return
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeName = projectName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "dante" }
        val fileName = "DanteCut_${safeName}_$timestamp.mp4"
        val outDir = File(context.cacheDir, "dante_exports").apply { mkdirs() }
        val outFile = File(outDir, fileName)
        activeOutFile = outFile

        // Match target resolution aligned to multiples of 2 for encoder safety
        val targetW = ((options.width / 2) * 2).coerceAtLeast(16)
        val targetH = ((options.height / 2) * 2).coerceAtLeast(16)
        val activeMime = if (!fallbackToH264 && options.codec == ExportCodec.HEVC) MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264
        val codecLabel = if (activeMime == MimeTypes.VIDEO_H265) "HEVC" else "H.264"

        withContext(Dispatchers.Main) {
            try {
                val hasMixedImageAndVideo = visualClips.any { TimelineEngine.isImageUri(it.mediaUri, mediaAssets, it.mediaId) } &&
                    visualClips.any { TimelineEngine.isVideoUri(it.mediaUri, mediaAssets, it.mediaId) }

                val editedItems = visualClips.map { clip ->
                    val isImg = TimelineEngine.isImageUri(clip.mediaUri, mediaAssets, clip.mediaId)
                    val uri = Uri.parse(clip.mediaUri)
                    val safeSourceDur = clip.sourceDurationMs.coerceAtLeast(1000L)
                    val safeTrimStart = if (isImg) 0L else clip.trimStartMs.coerceIn(0L, (safeSourceDur - 500L).coerceAtLeast(0L))
                    val safeClipEnd = if (isImg) {
                        clip.durationMs.coerceAtLeast(500L)
                    } else {
                        (safeTrimStart + (clip.durationMs * clip.speed).toLong()).coerceIn(safeTrimStart + 500L, safeSourceDur)
                    }

                    val mediaItem = if (isImg) {
                        MediaItem.Builder()
                            .setUri(uri)
                            .setImageDurationMs(clip.durationMs.coerceAtLeast(800L))
                            .build()
                    } else {
                        MediaItem.Builder()
                            .setUri(uri)
                            .setClippingConfiguration(
                                MediaItem.ClippingConfiguration.Builder()
                                    .setStartPositionMs(safeTrimStart)
                                    .setEndPositionMs(safeClipEnd)
                                    .build()
                            )
                            .build()
                    }

                    val fxList = mutableListOf<Effect>()
                    fxList.add(Presentation.createForWidthAndHeight(targetW, targetH, Presentation.LAYOUT_SCALE_TO_FIT))

                    val flipScaleX = (if (clip.flipH) -1f else 1f) * clip.scale.coerceIn(0.4f, 2.5f)
                    val flipScaleY = (if (clip.flipV) -1f else 1f) * clip.scale.coerceIn(0.4f, 2.5f)
                    if (abs(clip.rotationDeg) > 0.5f || abs(clip.scale - 1f) > 0.02f || clip.flipH || clip.flipV) {
                        fxList.add(
                            ScaleAndRotateTransformation.Builder()
                                .setRotationDegrees(-clip.rotationDeg)
                                .setScale(flipScaleX, flipScaleY)
                                .build()
                        )
                    }
                    if (abs(clip.colorGrade.brightness) > 0.02f) {
                        fxList.add(Brightness(clip.colorGrade.brightness.coerceIn(-0.85f, 0.85f)))
                    }
                    if (abs(clip.colorGrade.contrast) > 0.02f) {
                        fxList.add(Contrast(clip.colorGrade.contrast.coerceIn(-0.85f, 0.85f)))
                    }
                    if (abs(clip.colorGrade.saturation) > 0.02f) {
                        fxList.add(
                            HslAdjustment.Builder()
                                .adjustSaturation((clip.colorGrade.saturation * 100f).coerceIn(-100f, 100f))
                                .build()
                        )
                    }
                    val lutTint = DanteCatalogs.BUNDLED_LUTS.firstOrNull { it.id == clip.colorGrade.lutId }
                    if (abs(clip.colorGrade.temperature) > 0.02f || abs(clip.colorGrade.tint) > 0.02f || lutTint != null) {
                        val t = clip.colorGrade.temperature
                        val tn = clip.colorGrade.tint
                        val lutMix = if (lutTint != null) (clip.colorGrade.lutIntensity * 0.14f) else 0f
                        val rScale = (1f + t * 0.22f + tn * 0.06f + (if (lutTint != null) (Color.red(lutTint.previewColor.toArgbInt()) / 255f - 0.5f) * lutMix else 0f)).coerceIn(0.5f, 1.5f)
                        val gScale = (1f - tn * 0.16f + (if (lutTint != null) (Color.green(lutTint.previewColor.toArgbInt()) / 255f - 0.5f) * lutMix else 0f)).coerceIn(0.5f, 1.5f)
                        val bScale = (1f - t * 0.22f + tn * 0.06f + (if (lutTint != null) (Color.blue(lutTint.previewColor.toArgbInt()) / 255f - 0.5f) * lutMix else 0f)).coerceIn(0.5f, 1.5f)
                        fxList.add(
                            RgbAdjustment.Builder()
                                .setRedScale(rScale)
                                .setGreenScale(gScale)
                                .setBlueScale(bScale)
                                .build()
                        )
                    }

                    val builder = EditedMediaItem.Builder(mediaItem)
                        .setRemoveAudio(clip.muted || videoTrackMuted || isImg || clip.frozen)
                        .setEffects(Effects(emptyList(), fxList))
                    if (isImg) {
                        builder.setDurationUs(clip.durationMs.coerceAtLeast(800L) * 1000L)
                        builder.setFrameRate(options.fps.coerceIn(24, 60))
                    }
                    builder.build()
                }

                // Burn-in Text, Subtitle, Sticker, Shape, and Freehand Drawing overlays (respecting hidden tracks)
                val visibleTracks = timeline.tracks.filterNot { it.hidden }.map { it.id }.toSet()
                val hasOverlays = timeline.clips.any {
                    it.trackId in visibleTracks && (
                        it.kind == TrackKind.TEXT || it.kind == TrackKind.SUBTITLE ||
                            it.kind == TrackKind.STICKER || it.kind == TrackKind.SHAPE
                        )
                } || timeline.strokes.isNotEmpty()

                val compEffects = if (hasOverlays) {
                    val overlay = createTimelineBitmapOverlay(context, timeline, visibleTracks, targetW, targetH)
                    Effects(emptyList(), listOf(OverlayEffect(listOf(overlay))))
                } else {
                    Effects.EMPTY
                }

                val sequences = mutableListOf<EditedMediaItemSequence>()
                sequences.add(EditedMediaItemSequence.Builder(editedItems).build())

                // Optional separate audio track clips clamped to visual duration and respecting track mute
                val totalVisualMs = visualClips.sumOf { it.durationMs.coerceAtLeast(500L) }
                val audioTrackMuted = timeline.tracks.firstOrNull { it.kind == TrackKind.AUDIO }?.muted == true
                val audioClips = if (audioTrackMuted) emptyList() else timeline.clips.filter {
                    it.kind == TrackKind.AUDIO && !it.muted && !it.mediaUri.isNullOrBlank() && it.startMs < totalVisualMs
                }.sortedBy { it.startMs }
                if (audioClips.isNotEmpty()) {
                    var audioBudget = totalVisualMs
                    val audioItems = audioClips.mapNotNull { a ->
                        if (audioBudget <= 300L) return@mapNotNull null
                        val maxDur = a.sourceDurationMs.coerceAtLeast(1000L)
                        val startPos = a.trimStartMs.coerceIn(0L, (maxDur - 500L).coerceAtLeast(0L))
                        val desiredTimelineDur = a.durationMs.coerceAtMost(audioBudget)
                        val desiredSourceDur = (desiredTimelineDur * a.speed.coerceAtLeast(0.25f)).toLong().coerceAtLeast(300L)
                        val endPos = (startPos + desiredSourceDur).coerceIn(startPos + 300L, maxDur)
                        audioBudget -= desiredTimelineDur.coerceAtMost(endPos - startPos)
                        EditedMediaItem.Builder(
                            MediaItem.Builder()
                                .setUri(Uri.parse(a.mediaUri))
                                .setClippingConfiguration(
                                    MediaItem.ClippingConfiguration.Builder()
                                        .setStartPositionMs(startPos)
                                        .setEndPositionMs(endPos)
                                        .build()
                                )
                                .build()
                        ).setRemoveVideo(true).build()
                    }
                    if (audioItems.isNotEmpty()) {
                        sequences.add(EditedMediaItemSequence.Builder(audioItems).build())
                    }
                }

                val composition = Composition.Builder(sequences)
                    .setEffects(compEffects)
                    .experimentalSetForceAudioTrack(hasMixedImageAndVideo || audioClips.isNotEmpty())
                    .build()

                val listener = object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        activeTransformer = null
                        val produced = outFile
                        val sizeBytes = produced.length()
                        ioScope.launch {
                            val finalUri = publishToGallery(produced, fileName) ?: Uri.fromFile(produced).toString()
                            if (finalUri.startsWith("content://")) {
                                produced.delete()
                            }
                            activeOutFile = null
                            _state.value = ExportUiState.Success(
                                outputName = fileName,
                                outputUri = finalUri,
                                sizeBytes = sizeBytes,
                                summary = "${targetW}×${targetH} • ${options.fps}fps • $codecLabel • ${visualClips.size} klip • Tanpa Watermark",
                            )
                        }
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        activeTransformer = null
                        outFile.delete()
                        activeOutFile = null
                        if (!fallbackToH264 && options.codec == ExportCodec.HEVC) {
                            ioScope.launch {
                                exportMp4(projectName, timeline, mediaAssets, options.copy(codec = ExportCodec.H264), fallbackToH264 = true)
                            }
                            return
                        }
                        _state.value = ExportUiState.Error(
                            exportException.localizedMessage ?: "Ekspor gagal. Periksa format klip media."
                        )
                    }
                }

                val encoderFactory = DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder()
                            .setBitrate(options.effectiveBitrateBps())
                            .build()
                    )
                    .setEnableFallback(true)
                    .build()

                val transformer = Transformer.Builder(context)
                    .setEncoderFactory(encoderFactory)
                    .setVideoMimeType(activeMime)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(listener)
                    .build()

                activeTransformer = transformer
                _state.value = ExportUiState.Running(0.05f, "Merender ${targetW}×${targetH} $codecLabel...")
                transformer.start(composition, outFile.absolutePath)

                val holder = ProgressHolder()
                while (activeTransformer != null) {
                    val status = transformer.getProgress(holder)
                    if (status == Transformer.PROGRESS_STATE_AVAILABLE) {
                        _state.value = ExportUiState.Running(
                            progress = (holder.progress / 100f).coerceIn(0.05f, 0.99f),
                            status = "Merender ${holder.progress}% • ${options.presetName} ($codecLabel)",
                        )
                    }
                    delay(200L)
                }
            } catch (e: Exception) {
                activeTransformer = null
                outFile.delete()
                activeOutFile = null
                _state.value = ExportUiState.Error(e.localizedMessage ?: "Gagal memulai Media3 Transformer.")
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun createTimelineBitmapOverlay(
        context: Context,
        timeline: TimelineDocument,
        visibleTracks: Set<String>,
        targetW: Int,
        targetH: Int,
    ): TextureOverlay {
        val overlayW = targetW.coerceAtMost(1080)
        val overlayH = (overlayW.toFloat() * targetH / targetW.coerceAtLeast(1)).toInt().coerceAtLeast(1)
        val textClips = timeline.clips.filter { it.trackId in visibleTracks && (it.kind == TrackKind.TEXT || it.kind == TrackKind.SUBTITLE) }
        val stickerClips = timeline.clips.filter { it.trackId in visibleTracks && it.kind == TrackKind.STICKER }
        val shapeClips = timeline.clips.filter { it.trackId in visibleTracks && it.kind == TrackKind.SHAPE }
        val strokes = timeline.strokes

        val fontCache = mutableMapOf<String, Typeface>()
        fun getTypeface(fontId: String): Typeface = fontCache.getOrPut(fontId) {
            val file = DanteCatalogs.FONT_CATALOG.firstOrNull { it.id == fontId }?.assetFile
            if (file != null) {
                runCatching { Typeface.createFromAsset(context.assets, "fonts/$file") }
                    .getOrDefault(Typeface.DEFAULT_BOLD)
            } else Typeface.DEFAULT_BOLD
        }

        val bitmap = Bitmap.createBitmap(overlayW, overlayH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        var lastDrawnBucket = Long.MIN_VALUE

        return object : BitmapOverlay() {
            override fun getBitmap(presentationTimeUs: Long): Bitmap {
                val ms = presentationTimeUs / 1000L
                val bucket = ms / 33L
                if (bucket == lastDrawnBucket) return bitmap
                lastDrawnBucket = bucket

                canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                val scaleFactor = overlayW / 360f

                // Draw shape overlays with matching vector paths and strokes
                shapeClips.forEach { shp ->
                    if (ms >= shp.startMs && ms < shp.endMs) {
                        val ev = ConcatEngineHelpers.evaluateClipAt(shp, ms)
                        val cx = (ev.posX + ev.offsetXFraction) * overlayW
                        val cy = (ev.posY + ev.offsetYFraction) * overlayH
                        val r = 42f * scaleFactor * abs(ev.scaleX).coerceAtLeast(0.1f)
                        val alphaInt = (ev.opacity * 255).toInt().coerceIn(0, 255)
                        val shapePath = buildShapePath(shp.shapeKind ?: "circle", cx, cy, r)
                        canvas.save()
                        canvas.rotate(ev.rotationDeg, cx, cy)
                        paint.style = Paint.Style.FILL
                        paint.color = shp.shapeColorHex.toInt()
                        paint.alpha = alphaInt
                        canvas.drawPath(shapePath, paint)
                        if (shp.shapeStrokeWidth > 0.5f) {
                            paint.style = Paint.Style.STROKE
                            paint.color = shp.shapeStrokeHex.toInt()
                            paint.alpha = alphaInt
                            paint.strokeWidth = shp.shapeStrokeWidth * scaleFactor
                            paint.strokeJoin = Paint.Join.ROUND
                            paint.strokeCap = Paint.Cap.ROUND
                            canvas.drawPath(shapePath, paint)
                        }
                        paint.clearShadowLayer()
                        canvas.restore()
                    }
                }

                // Draw freehand strokes
                strokes.forEach { stroke ->
                    if (stroke.points.size >= 2) {
                        paint.style = Paint.Style.STROKE
                        paint.color = stroke.colorHex.toInt()
                        paint.strokeWidth = stroke.widthDp * scaleFactor
                        paint.strokeCap = Paint.Cap.ROUND
                        paint.strokeJoin = Paint.Join.ROUND
                        val path = Path()
                        stroke.points.forEachIndexed { idx, p ->
                            val x = p.x * overlayW
                            val y = p.y * overlayH
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        canvas.drawPath(path, paint)
                    }
                }

                // Draw active texts & subtitles with rich styling (outline, shadow, alignment, animation)
                textClips.forEach { clip: TimelineClip ->
                    if (ms >= clip.startMs && ms < clip.endMs) {
                        val ev = ConcatEngineHelpers.evaluateClipAt(clip, ms)
                        val content = clip.textContent.ifBlank { clip.label }
                        paint.typeface = getTypeface(clip.fontId)
                        paint.textSize = (clip.fontSizeSp * scaleFactor * abs(ev.scaleX)).coerceIn(18f, 160f)
                        paint.textAlign = when (clip.textAlign) {
                            "left" -> Paint.Align.LEFT
                            "right" -> Paint.Align.RIGHT
                            else -> Paint.Align.CENTER
                        }
                        val x = (ev.posX + ev.offsetXFraction) * overlayW
                        val y = (ev.posY + ev.offsetYFraction) * overlayH
                        val textW = paint.measureText(content)
                        val fm = paint.fontMetrics
                        val padH = 16f * scaleFactor
                        val padV = 8f * scaleFactor
                        val left = when (paint.textAlign) {
                            Paint.Align.LEFT -> x - padH
                            Paint.Align.RIGHT -> x - textW - padH
                            else -> x - textW / 2f - padH
                        }
                        canvas.save()
                        canvas.rotate(ev.rotationDeg, x, y)
                        if (clip.textBgHex != 0L) {
                            paint.style = Paint.Style.FILL
                            paint.color = clip.textBgHex.toInt()
                            paint.alpha = ((Color.alpha(clip.textBgHex.toInt()) / 255f) * ev.opacity * 255f).toInt().coerceIn(0, 255)
                            canvas.drawRoundRect(
                                RectF(left, y + fm.ascent - padV, left + textW + padH * 2f, y + fm.descent + padV),
                                12f,
                                12f,
                                paint,
                            )
                        }
                        if (clip.textOutlineWidth > 0.3f && clip.textOutlineColorHex != 0L) {
                            paint.style = Paint.Style.STROKE
                            paint.strokeWidth = clip.textOutlineWidth * scaleFactor
                            paint.strokeJoin = Paint.Join.ROUND
                            paint.color = clip.textOutlineColorHex.toInt()
                            paint.alpha = (ev.opacity * 255).toInt().coerceIn(0, 255)
                            canvas.drawText(content, x, y, paint)
                        }
                        paint.style = Paint.Style.FILL
                        if (clip.textShadowEnabled || clip.textGlowEnabled) {
                            val shadowColor = if (clip.textGlowEnabled) clip.textColorHex.toInt() else Color.BLACK
                            paint.setShadowLayer(if (clip.textGlowEnabled) 18f else 8f, 0f, if (clip.textGlowEnabled) 0f else 4f, shadowColor)
                        } else {
                            paint.clearShadowLayer()
                        }
                        paint.color = clip.textColorHex.toInt()
                        paint.alpha = (ev.opacity * 255).toInt().coerceIn(0, 255)
                        canvas.drawText(content, x, y, paint)
                        paint.clearShadowLayer()
                        canvas.restore()
                    }
                }

                // Draw active stickers
                stickerClips.forEach { stk: TimelineClip ->
                    if (ms >= stk.startMs && ms < stk.endMs) {
                        val ev = ConcatEngineHelpers.evaluateClipAt(stk, ms)
                        val sx = (ev.posX + ev.offsetXFraction) * overlayW
                        val sy = (ev.posY + ev.offsetYFraction) * overlayH
                        canvas.save()
                        canvas.rotate(ev.rotationDeg, sx, sy)
                        paint.style = Paint.Style.FILL
                        paint.typeface = Typeface.DEFAULT_BOLD
                        paint.textSize = (42f * scaleFactor * abs(ev.scaleX)).coerceAtLeast(12f)
                        paint.textAlign = Paint.Align.CENTER
                        paint.color = Color.parseColor("#06B6D4")
                        paint.alpha = (ev.opacity * 255).toInt().coerceIn(0, 255)
                        canvas.drawText(stk.stickerGlyph ?: "★", sx, sy, paint)
                        canvas.restore()
                    }
                }
                return bitmap
            }

            override fun release() {
                super.release()
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    private fun buildShapePath(kind: String, cx: Float, cy: Float, r: Float): Path {
        val path = Path()
        when (kind) {
            "circle" -> path.addCircle(cx, cy, r, Path.Direction.CW)
            "pill" -> path.addRoundRect(RectF(cx - r * 1.4f, cy - r * 0.48f, cx + r * 1.4f, cy + r * 0.48f), r, r, Path.Direction.CW)
            "lower-third" -> path.addRoundRect(RectF(cx - r * 2.2f, cy - r * 0.42f, cx + r * 2.2f, cy + r * 0.42f), 12f, 12f, Path.Direction.CW)
            "rounded" -> path.addRoundRect(RectF(cx - r, cy - r, cx + r, cy + r), r * 0.35f, r * 0.35f, Path.Direction.CW)
            "triangle" -> {
                path.moveTo(cx, cy - r)
                path.lineTo(cx + r, cy + r * 0.85f)
                path.lineTo(cx - r, cy + r * 0.85f)
                path.close()
            }
            "diamond" -> {
                path.moveTo(cx, cy - r)
                path.lineTo(cx + r, cy)
                path.lineTo(cx, cy + r)
                path.lineTo(cx - r, cy)
                path.close()
            }
            "star" -> {
                val spikes = 5
                val outerR = r
                val innerR = r * 0.45f
                for (i in 0 until spikes * 2) {
                    val rad = Math.toRadians((i * 36.0) - 90.0)
                    val rr = if (i % 2 == 0) outerR else innerR
                    val px = cx + (kotlin.math.cos(rad) * rr).toFloat()
                    val py = cy + (kotlin.math.sin(rad) * rr).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            "heart" -> {
                path.moveTo(cx, cy + r * 0.85f)
                path.cubicTo(cx - r * 1.35f, cy + r * 0.05f, cx - r * 1.05f, cy - r * 0.95f, cx, cy - r * 0.3f)
                path.cubicTo(cx + r * 1.05f, cy - r * 0.95f, cx + r * 1.35f, cy + r * 0.05f, cx, cy + r * 0.85f)
                path.close()
            }
            "arrow" -> {
                path.moveTo(cx - r, cy - r * 0.38f)
                path.lineTo(cx + r * 0.1f, cy - r * 0.38f)
                path.lineTo(cx + r * 0.1f, cy - r * 0.82f)
                path.lineTo(cx + r, cy)
                path.lineTo(cx + r * 0.1f, cy + r * 0.82f)
                path.lineTo(cx + r * 0.1f, cy + r * 0.38f)
                path.lineTo(cx - r, cy + r * 0.38f)
                path.close()
            }
            else -> path.addRect(RectF(cx - r, cy - r, cx + r, cy + r), Path.Direction.CW)
        }
        return path
    }

    private fun androidx.compose.ui.graphics.Color.toArgbInt(): Int =
        Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

    private fun publishToGallery(source: File, displayName: String): String? {
        val resolver = context.contentResolver
        var insertedUri: Uri? = null
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/DanteCut")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            insertedUri = itemUri
            val out = resolver.openOutputStream(itemUri) ?: throw IllegalStateException("Cannot open gallery stream")
            out.use { stream ->
                FileInputStream(source).use { inp -> inp.copyTo(stream) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
            }
            itemUri.toString()
        } catch (_: Exception) {
            insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
            null
        }
    }
}
