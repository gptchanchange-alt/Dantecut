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
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.model.DanteCatalogs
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
        val visualClips = timeline.clips
            .filter { it.kind == TrackKind.VIDEO && !it.mediaUri.isNullOrBlank() }
            .sortedBy { it.startMs }

        if (visualClips.isEmpty()) {
            _state.value = ExportUiState.Error("Tambahkan minimal 1 klip video atau foto ke track Video untuk mengekspor MP4.")
            return
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeName = projectName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "dante" }
        val fileName = "DanteCut_${safeName}_$timestamp.mp4"
        val outDir = File(context.cacheDir, "dante_exports").apply { mkdirs() }
        val outFile = File(outDir, fileName)
        activeOutFile = outFile

        // Match preset target resolution aligned to multiples of 2 for H.264 encoder safety
        val targetW = (preset.width / 2) * 2
        val targetH = (preset.height / 2) * 2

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

                    if (abs(clip.rotationDeg) > 0.5f || abs(clip.scale - 1f) > 0.02f) {
                        fxList.add(
                            ScaleAndRotateTransformation.Builder()
                                .setRotationDegrees(-clip.rotationDeg)
                                .setScale(clip.scale.coerceIn(0.4f, 2.5f), clip.scale.coerceIn(0.4f, 2.5f))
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
                        .setRemoveAudio(clip.muted || isImg || clip.frozen)
                        .setEffects(Effects(emptyList(), fxList))
                    if (isImg) {
                        builder.setDurationUs(clip.durationMs.coerceAtLeast(800L) * 1000L)
                        builder.setFrameRate(preset.fps.coerceIn(24, 60))
                    }
                    builder.build()
                }

                // Burn-in Text, Subtitle, Sticker, and Freehand Drawing overlays cleanly via OverlayEffect
                val hasOverlays = timeline.clips.any {
                    it.kind == TrackKind.TEXT || it.kind == TrackKind.SUBTITLE || it.kind == TrackKind.STICKER
                } || timeline.strokes.isNotEmpty()

                val compEffects = if (hasOverlays) {
                    val overlay = createTimelineBitmapOverlay(context, timeline, targetW, targetH)
                    Effects(emptyList(), listOf(OverlayEffect(listOf(overlay))))
                } else {
                    Effects.EMPTY
                }

                val sequences = mutableListOf<EditedMediaItemSequence>()
                sequences.add(EditedMediaItemSequence.Builder(editedItems).build())

                // Optional separate audio track clips clamped to visual duration so audio never overflows video
                val totalVisualMs = visualClips.sumOf { it.durationMs.coerceAtLeast(500L) }
                val audioClips = timeline.clips.filter { it.kind == TrackKind.AUDIO && !it.muted && !it.mediaUri.isNullOrBlank() && it.startMs < totalVisualMs }.sortedBy { it.startMs }
                if (audioClips.isNotEmpty()) {
                    var audioBudget = totalVisualMs
                    val audioItems = audioClips.mapNotNull { a ->
                        if (audioBudget <= 300L) return@mapNotNull null
                        val maxDur = a.sourceDurationMs.coerceAtLeast(1000L)
                        val startPos = a.trimStartMs.coerceIn(0L, (maxDur - 500L).coerceAtLeast(0L))
                        val desiredDur = a.durationMs.coerceAtMost(audioBudget)
                        val endPos = (startPos + desiredDur).coerceIn(startPos + 300L, maxDur)
                        audioBudget -= (endPos - startPos)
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
                                summary = "${targetW}×${targetH} • ${preset.fps}fps • ${visualClips.size} klip • Tanpa Watermark",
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
                        _state.value = ExportUiState.Error(
                            exportException.localizedMessage ?: "Ekspor gagal. Periksa format klip media."
                        )
                    }
                }

                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(listener)
                    .build()

                activeTransformer = transformer
                _state.value = ExportUiState.Running(0.05f, "Merender ${targetW}×${targetH} MP4...")
                transformer.start(composition, outFile.absolutePath)

                val holder = ProgressHolder()
                while (activeTransformer != null) {
                    val status = transformer.getProgress(holder)
                    if (status == Transformer.PROGRESS_STATE_AVAILABLE) {
                        _state.value = ExportUiState.Running(
                            progress = (holder.progress / 100f).coerceIn(0.05f, 0.99f),
                            status = "Merender ${holder.progress}% • ${preset.name}",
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
        targetW: Int,
        targetH: Int,
    ): TextureOverlay {
        // Render crisp overlay bitmap downscaled slightly if 4K for low RAM usage
        val overlayW = targetW.coerceAtMost(1080)
        val overlayH = (overlayW.toFloat() * targetH / targetW.coerceAtLeast(1)).toInt().coerceAtLeast(1)
        val textClips = timeline.clips.filter { it.kind == TrackKind.TEXT || it.kind == TrackKind.SUBTITLE }
        val stickerClips = timeline.clips.filter { it.kind == TrackKind.STICKER }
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
                val bucket = ms / 80L // Refresh ~12.5fps for text/sticker visibility transitions
                if (bucket == lastDrawnBucket) return bitmap
                lastDrawnBucket = bucket

                canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)

                // Draw freehand strokes
                strokes.forEach { stroke ->
                    if (stroke.points.size >= 2) {
                        paint.style = Paint.Style.STROKE
                        paint.color = stroke.colorHex.toInt()
                        paint.strokeWidth = stroke.widthDp * (overlayW / 360f)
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

                // Draw active texts & subtitles
                textClips.forEach { clip: TimelineClip ->
                    if (ms >= clip.startMs && ms < clip.endMs) {
                        val content = clip.textContent.ifBlank { clip.label }
                        paint.style = Paint.Style.FILL
                        paint.typeface = getTypeface(clip.fontId)
                        paint.textSize = (clip.fontSizeSp * (overlayW / 360f) * clip.scale).coerceIn(18f, 160f)
                        paint.textAlign = Paint.Align.CENTER
                        val x = clip.posX * overlayW
                        val y = clip.posY * overlayH
                        val textW = paint.measureText(content)
                        val fm = paint.fontMetrics
                        val padH = 16f * (overlayW / 360f)
                        val padV = 8f * (overlayW / 360f)
                        if (clip.textBgHex != 0L) {
                            paint.color = clip.textBgHex.toInt()
                            canvas.drawRoundRect(
                                RectF(x - textW / 2f - padH, y + fm.ascent - padV, x + textW / 2f + padH, y + fm.descent + padV),
                                12f,
                                12f,
                                paint,
                            )
                        }
                        paint.color = clip.textColorHex.toInt()
                        canvas.drawText(content, x, y, paint)
                    }
                }

                // Draw active stickers
                stickerClips.forEach { stk: TimelineClip ->
                    if (ms >= stk.startMs && ms < stk.endMs) {
                        paint.style = Paint.Style.FILL
                        paint.typeface = Typeface.DEFAULT_BOLD
                        paint.textSize = 42f * (overlayW / 360f) * stk.scale
                        paint.textAlign = Paint.Align.CENTER
                        paint.color = Color.parseColor("#06B6D4")
                        canvas.drawText(stk.stickerGlyph ?: "★", stk.posX * overlayW, stk.posY * overlayH, paint)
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

    private fun androidx.compose.ui.graphics.Color.toArgbInt(): Int =
        Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

    private fun publishToGallery(source: File, displayName: String): String? {
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/DanteCut")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(itemUri)?.use { out ->
                FileInputStream(source).use { inp -> inp.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
            }
            itemUri.toString()
        } catch (_: Exception) {
            null
        }
    }
}
