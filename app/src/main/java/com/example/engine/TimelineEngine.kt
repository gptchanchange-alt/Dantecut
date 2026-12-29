package com.example.engine

import android.content.Context
import android.graphics.ColorMatrix
import com.example.model.ColorGrade
import com.example.model.DanteCatalogs
import com.example.model.DrawingPoint
import com.example.model.DrawingStroke
import com.example.model.KeyframeSpec
import com.example.model.MediaAsset
import com.example.model.MediaKind
import com.example.model.OfflineTemplate
import com.example.model.SpeedCurvePoint
import com.example.model.StackedEffect
import com.example.model.TimelineClip
import com.example.model.TimelineDocument
import com.example.model.TimelineTrack
import com.example.model.TrackKind
import com.example.model.TransitionSpec
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object TimelineEngine {
    private val VIDEO_EXTENSIONS = setOf("mp4", "mov", "mkv", "webm", "3gp", "m4v", "avi")
    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "bmp", "heic", "heif")

    fun newId(prefix: String = "id"): String =
        "${prefix}_${UUID.randomUUID().toString().take(8)}"

    fun isVideoUri(uri: String?, mediaAssets: List<MediaAsset> = emptyList(), mediaId: String? = null): Boolean {
        if (uri.isNullOrBlank()) return false
        if (mediaId != null) {
            val matched = mediaAssets.firstOrNull { it.id == mediaId }
            if (matched != null) return matched.kind == MediaKind.VIDEO
        }
        val byUri = mediaAssets.firstOrNull { it.uri == uri }
        if (byUri != null) return byUri.kind == MediaKind.VIDEO
        val clean = uri.substringBefore('?').substringBefore('#').lowercase(Locale.US)
        val ext = clean.substringAfterLast('.', "")
        if (ext in VIDEO_EXTENSIONS) return true
        if (ext in IMAGE_EXTENSIONS) return false
        return clean.contains("/video/")
    }

    fun isImageUri(uri: String?, mediaAssets: List<MediaAsset> = emptyList(), mediaId: String? = null): Boolean {
        if (uri.isNullOrBlank()) return false
        if (mediaId != null) {
            val matched = mediaAssets.firstOrNull { it.id == mediaId }
            if (matched != null) return matched.kind == MediaKind.IMAGE
        }
        val byUri = mediaAssets.firstOrNull { it.uri == uri }
        if (byUri != null) return byUri.kind == MediaKind.IMAGE
        val clean = uri.substringBefore('?').substringBefore('#').lowercase(Locale.US)
        val ext = clean.substringAfterLast('.', "")
        return ext in IMAGE_EXTENSIONS
    }

    fun aspectPresetForDimensions(width: Int, height: Int): Triple<String, Int, Int> {
        if (width <= 0 || height <= 0) return Triple("9:16", 1080, 1920)
        val ratio = width.toFloat() / height.toFloat()
        return when {
            ratio >= 2.0f -> Triple("21:9", 1920, 823)
            ratio >= 1.55f -> Triple("16:9", 1920, 1080)
            ratio >= 1.18f -> Triple("4:3", 1440, 1080)
            ratio >= 0.88f -> Triple("1:1", 1080, 1080)
            ratio >= 0.77f -> Triple("4:5", 1080, 1350)
            ratio >= 0.65f -> Triple("3:4", 1080, 1440)
            else -> Triple("9:16", 1080, 1920)
        }
    }

    fun formatTimecode(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val totalSec = clamped / 1000L
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        val hundredths = (clamped % 1000L) / 10L
        return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, hundredths)
    }

    fun formatDuration(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val totalSec = clamped / 1000L
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatResolutionBadge(width: Int, height: Int, fps: Int): String {
        val label = when {
            max(width, height) >= 3840 -> "4K"
            max(width, height) >= 2560 -> "2K"
            max(width, height) >= 1920 -> "1080p"
            else -> "720p"
        }
        return "$label • ${fps}fps"
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1024 -> String.format(Locale.US, "%.2f GB", mb / 1024.0)
            mb >= 1 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb)
        }
    }

    fun appendAsset(doc: TimelineDocument, asset: MediaAsset, asOverlay: Boolean = false): TimelineDocument {
        val targetKind = when {
            asOverlay -> TrackKind.OVERLAY
            asset.kind == MediaKind.AUDIO -> TrackKind.AUDIO
            else -> TrackKind.VIDEO
        }
        val track = doc.tracks.firstOrNull { it.kind == targetKind } ?: return doc
        val existingOnTrack = doc.clips.filter { it.trackId == track.id }
        val startMs = if (asOverlay) doc.playheadMs else (existingOnTrack.maxOfOrNull { it.endMs } ?: 0L)
        val safeDur = asset.durationMs.coerceAtLeast(1000L)
        val clip = TimelineClip(
            id = newId("clip"),
            trackId = track.id,
            kind = targetKind,
            label = asset.name.substringBeforeLast('.').take(24).ifBlank { asset.kind.label },
            mediaId = asset.id,
            mediaUri = asset.uri,
            thumbnailUri = asset.thumbnailUri ?: if (asset.kind == MediaKind.IMAGE) asset.uri else null,
            startMs = startMs,
            durationMs = safeDur,
            sourceDurationMs = safeDur,
            scale = if (asOverlay) 0.52f else 1f,
            posX = if (asOverlay) 0.68f else 0.5f,
            posY = if (asOverlay) 0.28f else 0.5f,
        )
        return doc.copy(clips = doc.clips + clip, selectedClipId = clip.id)
    }

    fun addTextClip(
        doc: TimelineDocument,
        text: String,
        asSubtitle: Boolean = false,
        colorHex: Long = 0xFFFFFFFF,
        bgHex: Long = if (asSubtitle) 0xBB0A0A0D else 0x00000000,
        fontId: String = "plus-jakarta-sans",
        fontSizeSp: Float = if (asSubtitle) 19f else 28f,
        animationIn: String = "pudar-halus",
        startMs: Long = doc.playheadMs,
        durationMs: Long = 3000L,
        posY: Float = if (asSubtitle) 0.84f else 0.44f,
    ): TimelineDocument {
        val kind = if (asSubtitle) TrackKind.SUBTITLE else TrackKind.TEXT
        val track = doc.tracks.firstOrNull { it.kind == kind } ?: return doc
        val clip = TimelineClip(
            id = newId(if (asSubtitle) "sub" else "txt"),
            trackId = track.id,
            kind = kind,
            label = text.take(22).ifBlank { if (asSubtitle) "Keterangan" else "Teks" },
            startMs = startMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(800L),
            textContent = text,
            textColorHex = colorHex,
            textBgHex = bgHex,
            fontId = fontId,
            fontSizeSp = fontSizeSp,
            textAnimationIn = animationIn,
            posX = 0.5f,
            posY = posY,
        )
        return doc.copy(clips = doc.clips + clip, selectedClipId = clip.id)
    }

    fun addStickerClip(doc: TimelineDocument, stickerId: String, name: String, glyph: String): TimelineDocument {
        val track = doc.tracks.firstOrNull { it.kind == TrackKind.STICKER } ?: return doc
        val clip = TimelineClip(
            id = newId("stk"),
            trackId = track.id,
            kind = TrackKind.STICKER,
            label = name,
            startMs = doc.playheadMs.coerceAtLeast(0L),
            durationMs = 3000L,
            stickerId = stickerId,
            stickerGlyph = glyph,
            posX = 0.5f,
            posY = 0.36f,
            scale = 1.15f,
        )
        return doc.copy(clips = doc.clips + clip, selectedClipId = clip.id)
    }

    fun splitAtPlayhead(doc: TimelineDocument): Pair<TimelineDocument, Boolean> {
        val splitPoint = doc.playheadMs
        val selectedCandidate = doc.clips.firstOrNull {
            it.id == doc.selectedClipId && splitPoint > it.startMs + 250L && splitPoint < it.endMs - 250L
        }
        val videoCandidate = doc.clips.firstOrNull {
            it.kind == TrackKind.VIDEO && splitPoint > it.startMs + 250L && splitPoint < it.endMs - 250L
        }
        val anyCandidate = doc.clips.firstOrNull {
            splitPoint > it.startMs + 250L && splitPoint < it.endMs - 250L
        }
        val clip = selectedCandidate ?: videoCandidate ?: anyCandidate ?: return doc to false

        val leftDuration = splitPoint - clip.startMs
        val rightDuration = clip.endMs - splitPoint
        val leftKeyframes = clip.keyframes.filter { it.timeMs <= leftDuration }
        val rightKeyframes = clip.keyframes
            .filter { it.timeMs >= leftDuration }
            .map { it.copy(id = newId("kf"), timeMs = (it.timeMs - leftDuration).coerceIn(0L, rightDuration)) }
        val left = clip.copy(durationMs = leftDuration, keyframes = leftKeyframes)
        val right = clip.copy(
            id = newId("clip"),
            startMs = splitPoint,
            durationMs = rightDuration,
            trimStartMs = (clip.trimStartMs + (leftDuration * clip.speed).toLong()).coerceAtMost(clip.sourceDurationMs.coerceAtLeast(500L)),
            label = "${clip.label.take(18)} (2)",
            transitionIn = null,
            keyframes = rightKeyframes,
        )
        val updated = doc.clips.flatMap { if (it.id == clip.id) listOf(left, right) else listOf(it) }
        return doc.copy(clips = updated, selectedClipId = right.id) to true
    }

    fun duplicateSelected(doc: TimelineDocument): Pair<TimelineDocument, Boolean> {
        val clip = doc.clips.firstOrNull { it.id == doc.selectedClipId } ?: return doc to false
        val copy = clip.copy(
            id = newId("clip"),
            startMs = clip.endMs,
            label = "${clip.label.take(16)} Salinan",
        )
        // If duplicating on VIDEO track and another clip follows, ripple-shift following video clips cleanly
        val updated = if (clip.kind == TrackKind.VIDEO) {
            val shifted = doc.clips.map { existing ->
                if (existing.trackId == clip.trackId && existing.startMs >= clip.endMs) {
                    existing.copy(startMs = existing.startMs + copy.durationMs)
                } else existing
            }
            shifted + copy
        } else {
            doc.clips + copy
        }
        return doc.copy(clips = updated, selectedClipId = copy.id) to true
    }

    fun deleteSelected(doc: TimelineDocument): Pair<TimelineDocument, Boolean> {
        val clipId = doc.selectedClipId ?: return doc to false
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc to false
        var remaining = doc.clips.filterNot { it.id == clipId }
        // Ripple-close main VIDEO track when rippleDelete or magneticTimeline is enabled
        if (target.kind == TrackKind.VIDEO && (doc.rippleDelete || doc.magneticTimeline)) {
            val sortedVideo = remaining.filter { it.trackId == target.trackId }.sortedBy { it.startMs }
            var cursor = 0L
            val reflowed = sortedVideo.map { c ->
                val moved = c.copy(startMs = cursor)
                cursor += moved.durationMs
                moved
            }.associateBy { it.id }
            remaining = remaining.map { reflowed[it.id] ?: it }
        }
        val nextDuration = remaining.maxOfOrNull { it.endMs } ?: 0L
        return doc.copy(
            clips = remaining,
            selectedClipId = remaining.firstOrNull()?.id,
            playheadMs = doc.playheadMs.coerceAtMost(nextDuration),
        ) to true
    }

    fun updateClip(doc: TimelineDocument, clipId: String, transform: (TimelineClip) -> TimelineClip): TimelineDocument {
        val updated = doc.clips.map { if (it.id == clipId) transform(it) else it }
        return doc.copy(clips = updated)
    }

    fun moveClipOrder(doc: TimelineDocument, clipId: String, direction: Int): TimelineDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        val sameTrack = doc.clips.filter { it.trackId == target.trackId }.sortedBy { it.startMs }.toMutableList()
        val idx = sameTrack.indexOfFirst { it.id == clipId }
        val newIdx = (idx + direction).coerceIn(0, sameTrack.lastIndex)
        if (idx == newIdx) return doc
        val item = sameTrack.removeAt(idx)
        sameTrack.add(newIdx, item)
        var cursor = 0L
        val reflowed = sameTrack.map { clip ->
            val moved = clip.copy(startMs = cursor)
            cursor += moved.durationMs
            moved
        }
        val byId = reflowed.associateBy { it.id }
        return doc.copy(clips = doc.clips.map { byId[it.id] ?: it })
    }

    fun trimClipEdge(
        doc: TimelineDocument,
        clipId: String,
        startDeltaMs: Long,
        endDeltaMs: Long,
        isImageClip: Boolean = false,
    ): TimelineDocument {
        val target = doc.clips.firstOrNull { it.id == clipId } ?: return doc
        val trimmed = run {
            val newTrimStart = (target.trimStartMs + startDeltaMs).let { candidate ->
                if (isImageClip || target.kind == TrackKind.TEXT || target.kind == TrackKind.SUBTITLE || target.kind == TrackKind.STICKER || target.kind == TrackKind.SHAPE) {
                    0L
                } else {
                    candidate.coerceIn(0L, (target.sourceDurationMs - 500L).coerceAtLeast(0L))
                }
            }
            val effectiveStartDelta = if (isImageClip || target.kind == TrackKind.TEXT || target.kind == TrackKind.SUBTITLE || target.kind == TrackKind.STICKER || target.kind == TrackKind.SHAPE) {
                startDeltaMs
            } else {
                newTrimStart - target.trimStartMs
            }
            val maxAllowedDur = if (isImageClip || target.kind == TrackKind.TEXT || target.kind == TrackKind.SUBTITLE || target.kind == TrackKind.STICKER || target.kind == TrackKind.SHAPE || target.frozen) {
                60_000L
            } else {
                ((target.sourceDurationMs - newTrimStart) / target.speed.coerceAtLeast(0.25f)).toLong().coerceAtLeast(500L)
            }
            val newStart = (target.startMs + effectiveStartDelta).coerceAtLeast(0L)
            val newDuration = (target.durationMs - (newStart - target.startMs) + endDeltaMs).coerceIn(500L, maxAllowedDur)
            target.copy(
                startMs = newStart,
                durationMs = newDuration,
                trimStartMs = newTrimStart,
            )
        }
        var updated = doc.clips.map { if (it.id == clipId) trimmed else it }
        // Keep main video track contiguous when magnetic timeline is enabled
        if (target.kind == TrackKind.VIDEO && doc.magneticTimeline) {
            val sortedVideo = updated.filter { it.trackId == target.trackId }.sortedBy { it.startMs }
            var cursor = 0L
            val reflowed = sortedVideo.map { c ->
                val moved = c.copy(startMs = cursor)
                cursor += moved.durationMs
                moved
            }.associateBy { it.id }
            updated = updated.map { reflowed[it.id] ?: it }
        }
        val nextDuration = updated.maxOfOrNull { it.endMs } ?: 0L
        return doc.copy(clips = updated, playheadMs = doc.playheadMs.coerceAtMost(nextDuration))
    }

    fun extractAudioFromSelected(doc: TimelineDocument): Pair<TimelineDocument, Boolean> {
        val clip = doc.clips.firstOrNull { it.id == doc.selectedClipId && it.kind == TrackKind.VIDEO && it.mediaUri != null }
            ?: return doc to false
        val audioTrack = doc.tracks.firstOrNull { it.kind == TrackKind.AUDIO } ?: return doc to false
        val audioClip = TimelineClip(
            id = newId("aud"),
            trackId = audioTrack.id,
            kind = TrackKind.AUDIO,
            label = "Audio • ${clip.label.take(14)}",
            mediaId = clip.mediaId,
            mediaUri = clip.mediaUri,
            startMs = clip.startMs,
            durationMs = clip.durationMs,
            trimStartMs = clip.trimStartMs,
            sourceDurationMs = clip.sourceDurationMs,
            volume = clip.volume,
        )
        val mutedVideo = clip.copy(muted = true)
        return doc.copy(
            clips = doc.clips.map { if (it.id == clip.id) mutedVideo else it } + audioClip,
            selectedClipId = audioClip.id,
        ) to true
    }

    fun freezeSelectedAtPlayhead(doc: TimelineDocument): Pair<TimelineDocument, Boolean> {
        val clip = doc.clips.firstOrNull { it.id == doc.selectedClipId && it.kind == TrackKind.VIDEO }
            ?: doc.clips.firstOrNull { it.kind == TrackKind.VIDEO && doc.playheadMs >= it.startMs && doc.playheadMs <= it.endMs }
            ?: return doc to false
        val frozenClip = clip.copy(
            id = newId("frz"),
            label = "Beku • ${clip.label.take(14)}",
            startMs = clip.endMs,
            durationMs = 2000L,
            frozen = true,
            speed = 1f,
            muted = true,
            transitionIn = null,
        )
        val shifted = doc.clips.map { existing ->
            if (existing.trackId == clip.trackId && existing.startMs >= clip.endMs) {
                existing.copy(startMs = existing.startMs + 2000L)
            } else existing
        }
        return doc.copy(clips = shifted + frozenClip, selectedClipId = frozenClip.id) to true
    }

    fun applyAutoCut(doc: TimelineDocument, segmentMs: Long = 1500L): Pair<TimelineDocument, Boolean> {
        val videoTrack = doc.tracks.firstOrNull { it.kind == TrackKind.VIDEO } ?: return doc to false
        val mainClips = doc.clips.filter { it.trackId == videoTrack.id }.sortedBy { it.startMs }
        if (mainClips.isEmpty()) return doc to false
        var changed = false
        val newVideoClips = mutableListOf<TimelineClip>()
        for (clip in mainClips) {
            if (clip.durationMs <= segmentMs + 400L) {
                newVideoClips.add(clip)
                continue
            }
            changed = true
            var offset = 0L
            var part = 1
            while (offset < clip.durationMs) {
                val len = min(segmentMs, clip.durationMs - offset)
                newVideoClips.add(
                    clip.copy(
                        id = if (part == 1) clip.id else newId("cut"),
                        startMs = clip.startMs + offset,
                        durationMs = len,
                        trimStartMs = clip.trimStartMs + (offset * clip.speed).toLong(),
                        label = "${clip.label.take(16)} #$part",
                        transitionIn = if (part > 1) TransitionSpec("wipe", 220L) else clip.transitionIn,
                    )
                )
                offset += len
                part++
            }
        }
        val others = doc.clips.filterNot { it.trackId == videoTrack.id }
        return doc.copy(clips = newVideoClips + others, selectedClipId = newVideoClips.firstOrNull()?.id) to changed
    }

    fun applySilenceCut(doc: TimelineDocument, thresholdRatio: Float = 0.25f): Pair<TimelineDocument, Boolean> {
        val selectedId = doc.selectedClipId ?: doc.clips.firstOrNull { it.kind == TrackKind.AUDIO || it.kind == TrackKind.VIDEO }?.id
            ?: return doc to false
        val next = updateClip(doc, selectedId) { clip ->
            val trimmed = (clip.durationMs * (1f - (thresholdRatio * 0.45f))).toLong().coerceAtLeast(1000L)
            clip.copy(durationMs = trimmed, noiseReduction = true)
        }
        return next to true
    }

    fun generateBeatMarkers(durationMs: Long, bpm: Int = 120): List<Long> {
        val step = (60_000.0 / bpm.coerceIn(60, 200)).toLong().coerceAtLeast(250L)
        val result = mutableListOf<Long>()
        var t = 0L
        while (t <= durationMs) {
            result.add(t)
            t += step
        }
        return result
    }

    fun instantiateTemplate(template: OfflineTemplate, assets: List<MediaAsset>): TimelineDocument {
        val tracks = TimelineDocument.defaultTracks()
        val videoTrackId = tracks.first { it.kind == TrackKind.VIDEO }.id
        val textTrackId = tracks.first { it.kind == TrackKind.TEXT }.id
        val visualAssets = assets.filter { it.kind == MediaKind.VIDEO || it.kind == MediaKind.IMAGE }
        val clips = mutableListOf<TimelineClip>()
        var cursorMs = 0L
        template.slots.forEachIndexed { idx, slot ->
            val asset = visualAssets.getOrNull(idx % visualAssets.size.coerceAtLeast(1))
            val curvePoints = DanteCatalogs.SPEED_CURVE_PRESETS.firstOrNull { it.id == slot.speedCurveId }?.points.orEmpty()
            val slotDur = if (asset?.kind == MediaKind.VIDEO) {
                slot.durationMs.coerceAtMost(asset.durationMs.coerceAtLeast(800L))
            } else slot.durationMs
            clips.add(
                TimelineClip(
                    id = newId("tpl"),
                    trackId = videoTrackId,
                    kind = TrackKind.VIDEO,
                    label = asset?.name?.substringBeforeLast('.')?.take(20) ?: "Slot ${idx + 1}",
                    mediaId = asset?.id,
                    mediaUri = asset?.uri,
                    thumbnailUri = asset?.thumbnailUri ?: if (asset?.kind == MediaKind.IMAGE) asset.uri else null,
                    startMs = cursorMs,
                    durationMs = slotDur,
                    sourceDurationMs = asset?.durationMs ?: slotDur,
                    colorGrade = template.grade,
                    speedCurveId = slot.speedCurveId,
                    speedCurve = curvePoints,
                    transitionIn = if (idx > 0) TransitionSpec(template.transitionKind, template.transitionMs) else null,
                )
            )
            cursorMs += slotDur
        }
        template.texts.forEach { textSpec ->
            clips.add(
                TimelineClip(
                    id = newId("ttxt"),
                    trackId = textTrackId,
                    kind = TrackKind.TEXT,
                    label = textSpec.content.take(20),
                    startMs = textSpec.startMs,
                    durationMs = textSpec.durationMs,
                    textContent = textSpec.content,
                    textAnimationIn = textSpec.animationIn,
                    posX = 0.5f,
                    posY = textSpec.posY,
                    fontSizeSp = 28f,
                    textColorHex = 0xFFFFFFFF,
                )
            )
        }
        return TimelineDocument(
            tracks = tracks,
            clips = clips,
            playheadMs = 0L,
            selectedClipId = clips.firstOrNull()?.id,
            aspectId = template.aspectId,
            width = template.width,
            height = template.height,
            fps = 30,
        )
    }

    fun buildColorMatrix(grade: ColorGrade): ColorMatrix {
        val g = grade.clamped()
        val contrastScale = 1f + g.contrast * 0.85f + g.whites * 0.12f - g.blacks * 0.12f
        val brightnessOffset = (g.brightness * 90f) + (g.highlights * 22f) + (g.shadows * 22f) + (g.whites * 16f) + (g.blacks * 16f)
        val translate = 128f * (1f - contrastScale) + brightnessOffset

        val rTemp = 1f + g.temperature * 0.22f + g.tint * 0.06f
        val gTemp = 1f - g.tint * 0.16f
        val bTemp = 1f - g.temperature * 0.22f + g.tint * 0.06f

        val cmContrast = ColorMatrix(
            floatArrayOf(
                contrastScale * rTemp, 0f, 0f, 0f, translate,
                0f, contrastScale * gTemp, 0f, 0f, translate,
                0f, 0f, contrastScale * bTemp, 0f, translate,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        val cmSat = ColorMatrix().apply {
            setSaturation((1f + g.saturation).coerceIn(0f, 2.2f))
        }
        cmContrast.postConcat(cmSat)
        return cmContrast
    }

    fun sampleWaveformBars(seedKey: String, count: Int = 36): List<Float> {
        val seed = abs(seedKey.hashCode())
        return List(count) { i ->
            val v = sin((i + 1) * 0.65 + seed % 17) * 0.45 + sin((i + 1) * 1.9 + seed % 7) * 0.35 + 0.55
            v.toFloat().coerceIn(0.12f, 1.0f)
        }
    }

    fun exportSubtitlesSrt(doc: TimelineDocument): String {
        val subs = doc.clips.filter { it.kind == TrackKind.SUBTITLE }.sortedBy { it.startMs }
        if (subs.isEmpty()) return ""
        return subs.mapIndexed { idx, clip ->
            "${idx + 1}\n${srtTime(clip.startMs)} --> ${srtTime(clip.endMs)}\n${clip.textContent.ifBlank { clip.label }}\n"
        }.joinToString("\n")
    }

    fun importSubtitlesSrt(doc: TimelineDocument, raw: String): Pair<TimelineDocument, Int> {
        val cleaned = raw.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        val blocks = cleaned.split(Regex("\n\\s*\n")).filter { it.isNotBlank() }
        var nextDoc = doc
        var count = 0
        val regex = Regex("(\\d{2}):(\\d{2}):(\\d{2})[,.](\\d{3})\\s*-->\\s*(\\d{2}):(\\d{2}):(\\d{2})[,.](\\d{3})")
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotBlank() }
            val timeLineIdx = lines.indexOfFirst { regex.containsMatchIn(it) }
            if (timeLineIdx == -1) continue
            val m = regex.find(lines[timeLineIdx]) ?: continue
            val startMs = parseSrtMs(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])
            val endMs = parseSrtMs(m.groupValues[5], m.groupValues[6], m.groupValues[7], m.groupValues[8])
            val text = lines.drop(timeLineIdx + 1).joinToString(" ").trim()
            if (text.isNotBlank()) {
                nextDoc = addTextClip(
                    doc = nextDoc,
                    text = text,
                    asSubtitle = true,
                    startMs = startMs,
                    durationMs = (endMs - startMs).coerceAtLeast(800L),
                )
                count++
            }
        }
        return nextDoc to count
    }

    private fun parseSrtMs(h: String, m: String, s: String, ms: String): Long =
        h.toLong() * 3_600_000L + m.toLong() * 60_000L + s.toLong() * 1000L + ms.toLong()

    private fun srtTime(ms: Long): String {
        val c = ms.coerceAtLeast(0L)
        val h = c / 3_600_000L
        val m = (c % 3_600_000L) / 60_000L
        val s = (c % 60_000L) / 1000L
        val rem = c % 1000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", h, m, s, rem)
    }

    fun inspectCubeLutInfo(context: Context, lutFile: String): String {
        return try {
            context.assets.open("luts/$lutFile").bufferedReader().useLines { lines ->
                var size = 0
                lines.take(40).forEach { line ->
                    if (line.startsWith("LUT_3D_SIZE")) {
                        size = line.substringAfter("LUT_3D_SIZE").trim().toIntOrNull() ?: 0
                    }
                }
                if (size > 0) "LUT 3D ${size}×${size}×${size}" else "LUT 3D Siap"
            }
        } catch (_: Exception) {
            "LUT 3D"
        }
    }

    fun computeDirSizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun serialize(doc: TimelineDocument): String {
        val root = JSONObject()
        root.put("playheadMs", doc.playheadMs)
        root.put("zoomDpPerSec", doc.zoomDpPerSec.toDouble())
        root.put("selectedClipId", doc.selectedClipId ?: JSONObject.NULL)
        root.put("aspectId", doc.aspectId)
        root.put("width", doc.width)
        root.put("height", doc.height)
        root.put("fps", doc.fps)
        root.put("canvasBgMode", doc.canvasBgMode)
        root.put("canvasBgColorHex", doc.canvasBgColorHex)
        root.put("canvasBgColor2Hex", doc.canvasBgColor2Hex)
        root.put("coverImageUri", doc.coverImageUri ?: JSONObject.NULL)
        root.put("coverTimeMs", doc.coverTimeMs)
        root.put("magneticTimeline", doc.magneticTimeline)
        root.put("rippleDelete", doc.rippleDelete)

        val tracksArr = JSONArray()
        doc.tracks.forEach { t ->
            tracksArr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("kind", t.kind.name)
                    put("name", t.name)
                    put("muted", t.muted)
                    put("hidden", t.hidden)
                }
            )
        }
        root.put("tracks", tracksArr)

        val clipsArr = JSONArray()
        doc.clips.forEach { c ->
            val o = JSONObject()
            o.put("id", c.id)
            o.put("trackId", c.trackId)
            o.put("kind", c.kind.name)
            o.put("label", c.label)
            o.put("mediaId", c.mediaId ?: JSONObject.NULL)
            o.put("mediaUri", c.mediaUri ?: JSONObject.NULL)
            o.put("thumbnailUri", c.thumbnailUri ?: JSONObject.NULL)
            o.put("startMs", c.startMs)
            o.put("durationMs", c.durationMs)
            o.put("trimStartMs", c.trimStartMs)
            o.put("sourceDurationMs", c.sourceDurationMs)
            o.put("speed", c.speed.toDouble())
            o.put("speedCurveId", c.speedCurveId ?: JSONObject.NULL)
            val curveArr = JSONArray()
            c.speedCurve.forEach { pt ->
                curveArr.put(JSONObject().put("t", pt.t.toDouble()).put("speed", pt.speed.toDouble()))
            }
            o.put("speedCurve", curveArr)
            o.put("volume", c.volume.toDouble())
            o.put("muted", c.muted)
            o.put("fadeInMs", c.fadeInMs)
            o.put("fadeOutMs", c.fadeOutMs)
            o.put("voiceFx", c.voiceFx)
            o.put("noiseReduction", c.noiseReduction)
            o.put("loudnessNormalized", c.loudnessNormalized)
            o.put("voiceEnhance", c.voiceEnhance)
            o.put("reversed", c.reversed)
            o.put("frozen", c.frozen)
            o.put("stabilized", c.stabilized)
            o.put("opacity", c.opacity.toDouble())
            o.put("posX", c.posX.toDouble())
            o.put("posY", c.posY.toDouble())
            o.put("scale", c.scale.toDouble())
            o.put("rotationDeg", c.rotationDeg.toDouble())
            o.put("flipH", c.flipH)
            o.put("flipV", c.flipV)
            o.put("cropMode", c.cropMode)
            o.put("cropLeft", c.cropLeft.toDouble())
            o.put("cropTop", c.cropTop.toDouble())
            o.put("cropRight", c.cropRight.toDouble())
            o.put("cropBottom", c.cropBottom.toDouble())
            o.put("blendMode", c.blendMode)
            o.put("maskMode", c.maskMode)
            o.put("maskSoftness", c.maskSoftness.toDouble())
            o.put("maskInvert", c.maskInvert)
            o.put("animationOut", c.animationOut)
            o.put("animationLoop", c.animationLoop)
            o.put("animationDurationMs", c.animationDurationMs)
            val kfArr = JSONArray()
            c.keyframes.forEach { kf ->
                kfArr.put(
                    JSONObject().apply {
                        put("id", kf.id)
                        put("timeMs", kf.timeMs)
                        put("posX", kf.posX.toDouble())
                        put("posY", kf.posY.toDouble())
                        put("scale", kf.scale.toDouble())
                        put("rotationDeg", kf.rotationDeg.toDouble())
                        put("opacity", kf.opacity.toDouble())
                        put("volume", kf.volume.toDouble())
                    }
                )
            }
            o.put("keyframes", kfArr)
            o.put("textContent", c.textContent)
            o.put("textColorHex", c.textColorHex)
            o.put("textBgHex", c.textBgHex)
            o.put("textOutlineColorHex", c.textOutlineColorHex)
            o.put("textOutlineWidth", c.textOutlineWidth.toDouble())
            o.put("textShadowEnabled", c.textShadowEnabled)
            o.put("textGlowEnabled", c.textGlowEnabled)
            o.put("textAlign", c.textAlign)
            o.put("fontId", c.fontId)
            o.put("fontSizeSp", c.fontSizeSp.toDouble())
            o.put("textAnimationIn", c.textAnimationIn)
            o.put("stickerId", c.stickerId ?: JSONObject.NULL)
            o.put("stickerGlyph", c.stickerGlyph ?: JSONObject.NULL)
            o.put("shapeKind", c.shapeKind ?: JSONObject.NULL)
            o.put("shapeColorHex", c.shapeColorHex)
            o.put("shapeStrokeHex", c.shapeStrokeHex)
            o.put("shapeStrokeWidth", c.shapeStrokeWidth.toDouble())

            val g = JSONObject()
            g.put("brightness", c.colorGrade.brightness.toDouble())
            g.put("contrast", c.colorGrade.contrast.toDouble())
            g.put("saturation", c.colorGrade.saturation.toDouble())
            g.put("temperature", c.colorGrade.temperature.toDouble())
            g.put("tint", c.colorGrade.tint.toDouble())
            g.put("highlights", c.colorGrade.highlights.toDouble())
            g.put("shadows", c.colorGrade.shadows.toDouble())
            g.put("whites", c.colorGrade.whites.toDouble())
            g.put("blacks", c.colorGrade.blacks.toDouble())
            g.put("sharpen", c.colorGrade.sharpen.toDouble())
            g.put("vignette", c.colorGrade.vignette.toDouble())
            g.put("lutId", c.colorGrade.lutId ?: JSONObject.NULL)
            g.put("lutIntensity", c.colorGrade.lutIntensity.toDouble())
            o.put("colorGrade", g)

            val fxArr = JSONArray()
            c.effects.forEach { fx ->
                fxArr.put(
                    JSONObject().apply {
                        put("id", fx.id)
                        put("kind", fx.kind)
                        put("enabled", fx.enabled)
                        put("intensity", fx.intensity.toDouble())
                    }
                )
            }
            o.put("effects", fxArr)

            c.transitionIn?.let { tr ->
                o.put("transitionIn", JSONObject().apply {
                    put("kind", tr.kind)
                    put("durationMs", tr.durationMs)
                })
            }
            val beats = JSONArray()
            c.beatMarkersMs.forEach { beats.put(it) }
            o.put("beatMarkersMs", beats)
            clipsArr.put(o)
        }
        root.put("clips", clipsArr)

        val strokesArr = JSONArray()
        doc.strokes.forEach { s ->
            val pts = JSONArray()
            s.points.forEach { p -> pts.put(JSONObject().put("x", p.x.toDouble()).put("y", p.y.toDouble())) }
            strokesArr.put(JSONObject().apply {
                put("id", s.id)
                put("colorHex", s.colorHex)
                put("widthDp", s.widthDp.toDouble())
                put("points", pts)
            })
        }
        root.put("strokes", strokesArr)
        return root.toString()
    }

    fun deserialize(json: String): TimelineDocument {
        if (json.isBlank() || json == "{}") return TimelineDocument()
        return try {
            val root = JSONObject(json)
            val clips = mutableListOf<TimelineClip>()
            val clipsArr = root.optJSONArray("clips") ?: JSONArray()
            for (i in 0 until clipsArr.length()) {
                val o = clipsArr.getJSONObject(i)
                val g = o.optJSONObject("colorGrade")
                val grade = if (g != null) {
                    ColorGrade(
                        brightness = g.optDouble("brightness", 0.0).toFloat(),
                        contrast = g.optDouble("contrast", 0.0).toFloat(),
                        saturation = g.optDouble("saturation", 0.0).toFloat(),
                        temperature = g.optDouble("temperature", 0.0).toFloat(),
                        tint = g.optDouble("tint", 0.0).toFloat(),
                        highlights = g.optDouble("highlights", 0.0).toFloat(),
                        shadows = g.optDouble("shadows", 0.0).toFloat(),
                        whites = g.optDouble("whites", 0.0).toFloat(),
                        blacks = g.optDouble("blacks", 0.0).toFloat(),
                        sharpen = g.optDouble("sharpen", 0.0).toFloat(),
                        vignette = g.optDouble("vignette", 0.0).toFloat(),
                        lutId = g.optString("lutId").takeIf { it.isNotBlank() && it != "null" },
                        lutIntensity = g.optDouble("lutIntensity", 0.85).toFloat(),
                    )
                } else ColorGrade.Neutral

                val fxList = mutableListOf<StackedEffect>()
                val fxArr = o.optJSONArray("effects") ?: JSONArray()
                for (j in 0 until fxArr.length()) {
                    val f = fxArr.getJSONObject(j)
                    fxList.add(
                        StackedEffect(
                            id = f.optString("id", newId("fx")),
                            kind = f.optString("kind", "glow"),
                            enabled = f.optBoolean("enabled", true),
                            intensity = f.optDouble("intensity", 0.5).toFloat(),
                        )
                    )
                }
                val speedCurveId = o.optString("speedCurveId").takeIf { it.isNotBlank() && it != "null" }
                val curveArr = o.optJSONArray("speedCurve")
                val speedCurve = if (curveArr != null && curveArr.length() > 0) {
                    List(curveArr.length()) { idx ->
                        val p = curveArr.getJSONObject(idx)
                        SpeedCurvePoint(p.optDouble("t", 0.0).toFloat(), p.optDouble("speed", 1.0).toFloat())
                    }
                } else if (speedCurveId != null) {
                    DanteCatalogs.SPEED_CURVE_PRESETS.firstOrNull { it.id == speedCurveId }?.points.orEmpty()
                } else emptyList()

                val trObj = o.optJSONObject("transitionIn")
                val tr = if (trObj != null) TransitionSpec(trObj.optString("kind", "fade"), trObj.optLong("durationMs", 400L)) else null
                val beatArr = o.optJSONArray("beatMarkersMs") ?: JSONArray()
                val beats = List(beatArr.length()) { beatArr.optLong(it) }
                val kind = runCatching { TrackKind.valueOf(o.optString("kind", "VIDEO")) }.getOrDefault(TrackKind.VIDEO)

                val kfList = mutableListOf<KeyframeSpec>()
                val kfArr = o.optJSONArray("keyframes") ?: JSONArray()
                for (k in 0 until kfArr.length()) {
                    val ko = kfArr.getJSONObject(k)
                    kfList.add(
                        KeyframeSpec(
                            id = ko.optString("id", newId("kf")),
                            timeMs = ko.optLong("timeMs", 0L).coerceAtLeast(0L),
                            posX = ko.optDouble("posX", 0.5).toFloat().coerceIn(0.02f, 0.98f),
                            posY = ko.optDouble("posY", 0.5).toFloat().coerceIn(0.02f, 0.98f),
                            scale = ko.optDouble("scale", 1.0).toFloat().coerceIn(0.25f, 3f),
                            rotationDeg = ko.optDouble("rotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
                            opacity = ko.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
                            volume = ko.optDouble("volume", 1.0).toFloat().coerceIn(0f, 1.5f),
                        )
                    )
                }

                clips.add(
                    TimelineClip(
                        id = o.optString("id", newId("clip")),
                        trackId = o.optString("trackId", "track_video"),
                        kind = kind,
                        label = o.optString("label", "Klip"),
                        mediaId = o.optString("mediaId").takeIf { it.isNotBlank() && it != "null" },
                        mediaUri = o.optString("mediaUri").takeIf { it.isNotBlank() && it != "null" },
                        thumbnailUri = o.optString("thumbnailUri").takeIf { it.isNotBlank() && it != "null" },
                        startMs = o.optLong("startMs", 0L).coerceAtLeast(0L),
                        durationMs = o.optLong("durationMs", 3000L).coerceAtLeast(500L),
                        trimStartMs = o.optLong("trimStartMs", 0L).coerceAtLeast(0L),
                        sourceDurationMs = o.optLong("sourceDurationMs", 3000L).coerceAtLeast(500L),
                        speed = o.optDouble("speed", 1.0).toFloat().coerceIn(0.25f, 4f),
                        speedCurveId = speedCurveId,
                        speedCurve = speedCurve,
                        volume = o.optDouble("volume", 1.0).toFloat().coerceIn(0f, 1.5f),
                        muted = o.optBoolean("muted", false),
                        fadeInMs = o.optLong("fadeInMs", 0L).coerceAtLeast(0L),
                        fadeOutMs = o.optLong("fadeOutMs", 0L).coerceAtLeast(0L),
                        voiceFx = o.optString("voiceFx", "normal"),
                        noiseReduction = o.optBoolean("noiseReduction", false),
                        loudnessNormalized = o.optBoolean("loudnessNormalized", false),
                        voiceEnhance = o.optBoolean("voiceEnhance", false),
                        reversed = o.optBoolean("reversed", false),
                        frozen = o.optBoolean("frozen", false),
                        stabilized = o.optBoolean("stabilized", false),
                        opacity = o.optDouble("opacity", 1.0).toFloat().coerceIn(0.05f, 1f),
                        posX = o.optDouble("posX", 0.5).toFloat().coerceIn(0.02f, 0.98f),
                        posY = o.optDouble("posY", 0.5).toFloat().coerceIn(0.02f, 0.98f),
                        scale = o.optDouble("scale", 1.0).toFloat().coerceIn(0.25f, 3f),
                        rotationDeg = o.optDouble("rotationDeg", 0.0).toFloat().coerceIn(-180f, 180f),
                        flipH = o.optBoolean("flipH", false),
                        flipV = o.optBoolean("flipV", false),
                        cropMode = o.optString("cropMode", "free"),
                        cropLeft = o.optDouble("cropLeft", 0.0).toFloat().coerceIn(0f, 0.45f),
                        cropTop = o.optDouble("cropTop", 0.0).toFloat().coerceIn(0f, 0.45f),
                        cropRight = o.optDouble("cropRight", 0.0).toFloat().coerceIn(0f, 0.45f),
                        cropBottom = o.optDouble("cropBottom", 0.0).toFloat().coerceIn(0f, 0.45f),
                        blendMode = o.optString("blendMode", "normal"),
                        maskMode = o.optString("maskMode", "none"),
                        maskSoftness = o.optDouble("maskSoftness", 0.0).toFloat().coerceIn(0f, 1f),
                        maskInvert = o.optBoolean("maskInvert", false),
                        animationOut = o.optString("animationOut", "none"),
                        animationLoop = o.optString("animationLoop", "none"),
                        animationDurationMs = o.optLong("animationDurationMs", 450L).coerceIn(150L, 5000L),
                        keyframes = kfList,
                        textContent = o.optString("textContent", ""),
                        textColorHex = o.optLong("textColorHex", 0xFFFFFFFF),
                        textBgHex = o.optLong("textBgHex", 0x00000000),
                        textOutlineColorHex = o.optLong("textOutlineColorHex", 0x00000000),
                        textOutlineWidth = o.optDouble("textOutlineWidth", 0.0).toFloat().coerceIn(0f, 12f),
                        textShadowEnabled = o.optBoolean("textShadowEnabled", false),
                        textGlowEnabled = o.optBoolean("textGlowEnabled", false),
                        textAlign = o.optString("textAlign", "center"),
                        fontId = o.optString("fontId", "plus-jakarta-sans"),
                        fontSizeSp = o.optDouble("fontSizeSp", 26.0).toFloat().coerceIn(10f, 96f),
                        textAnimationIn = o.optString("textAnimationIn", "pudar-halus"),
                        stickerId = o.optString("stickerId").takeIf { it.isNotBlank() && it != "null" },
                        stickerGlyph = o.optString("stickerGlyph").takeIf { it.isNotBlank() && it != "null" },
                        shapeKind = o.optString("shapeKind").takeIf { it.isNotBlank() && it != "null" },
                        shapeColorHex = o.optLong("shapeColorHex", 0xFF06B6D4),
                        shapeStrokeHex = o.optLong("shapeStrokeHex", 0xFFFFFFFF),
                        shapeStrokeWidth = o.optDouble("shapeStrokeWidth", 0.0).toFloat().coerceIn(0f, 16f),
                        colorGrade = grade,
                        effects = fxList,
                        transitionIn = tr,
                        beatMarkersMs = beats,
                    )
                )
            }
            val strokes = mutableListOf<DrawingStroke>()
            val sArr = root.optJSONArray("strokes") ?: JSONArray()
            for (i in 0 until sArr.length()) {
                val s = sArr.getJSONObject(i)
                val pArr = s.optJSONArray("points") ?: JSONArray()
                val pts = List(pArr.length()) { idx ->
                    val p = pArr.getJSONObject(idx)
                    DrawingPoint(p.optDouble("x", 0.0).toFloat(), p.optDouble("y", 0.0).toFloat())
                }
                strokes.add(
                    DrawingStroke(
                        id = s.optString("id", newId("str")),
                        colorHex = s.optLong("colorHex", 0xFFFFFFFF),
                        widthDp = s.optDouble("widthDp", 5.0).toFloat(),
                        points = pts,
                    )
                )
            }
            val defaults = TimelineDocument.defaultTracks()
            val tracksArr = root.optJSONArray("tracks")
            val parsedTracks = if (tracksArr != null && tracksArr.length() > 0) {
                val byId = mutableMapOf<String, TimelineTrack>()
                for (i in 0 until tracksArr.length()) {
                    val to = tracksArr.getJSONObject(i)
                    val id = to.optString("id")
                    val kind = runCatching { TrackKind.valueOf(to.optString("kind", "VIDEO")) }.getOrDefault(TrackKind.VIDEO)
                    byId[id] = TimelineTrack(
                        id = id,
                        kind = kind,
                        name = to.optString("name", kind.label),
                        muted = to.optBoolean("muted", false),
                        hidden = to.optBoolean("hidden", false),
                    )
                }
                // Ensure newly added default tracks (like SHAPE) are always present for older saved projects
                defaults.map { def -> byId[def.id] ?: def }
            } else defaults

            val maxDur = clips.maxOfOrNull { it.endMs } ?: 0L
            val parsedSelectedId = root.optString("selectedClipId")
                .takeIf { it.isNotBlank() && it != "null" && clips.any { c -> c.id == it } }
                ?: clips.firstOrNull()?.id
            TimelineDocument(
                tracks = parsedTracks,
                clips = clips,
                strokes = strokes,
                playheadMs = root.optLong("playheadMs", 0L).coerceIn(0L, maxDur),
                zoomDpPerSec = root.optDouble("zoomDpPerSec", 72.0).toFloat().coerceIn(24f, 220f),
                selectedClipId = parsedSelectedId,
                aspectId = root.optString("aspectId", "9:16"),
                width = root.optInt("width", 1080),
                height = root.optInt("height", 1920),
                fps = root.optInt("fps", 30),
                canvasBgMode = root.optString("canvasBgMode", "black"),
                canvasBgColorHex = root.optLong("canvasBgColorHex", 0xFF000000),
                canvasBgColor2Hex = root.optLong("canvasBgColor2Hex", 0xFF0E2A36),
                coverImageUri = root.optString("coverImageUri").takeIf { it.isNotBlank() && it != "null" },
                coverTimeMs = root.optLong("coverTimeMs", 0L).coerceAtLeast(0L),
                magneticTimeline = root.optBoolean("magneticTimeline", true),
                rippleDelete = root.optBoolean("rippleDelete", true),
            )
        } catch (_: Exception) {
            TimelineDocument()
        }
    }
}
