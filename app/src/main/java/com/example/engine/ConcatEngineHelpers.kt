package com.example.engine

import com.example.model.EvaluatedClipState
import com.example.model.KeyframeSpec
import com.example.model.TimelineClip
import com.example.model.TimelineDocument
import com.example.model.TrackKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

object ConcatEngineHelpers {

    fun addShapeClip(
        doc: TimelineDocument,
        shapeKind: String,
        name: String,
        fillHex: Long = 0xFF06B6D4L,
        strokeHex: Long = 0xFFFFFFFFL,
        strokeWidth: Float = 0f,
    ): TimelineDocument {
        val track = doc.tracks.firstOrNull { it.kind == TrackKind.SHAPE }
            ?: doc.tracks.firstOrNull { it.kind == TrackKind.STICKER }
            ?: return doc
        val clip = TimelineClip(
            id = TimelineEngine.newId("shp"),
            trackId = track.id,
            kind = track.kind,
            label = name,
            startMs = doc.playheadMs.coerceAtLeast(0L),
            durationMs = 3000L,
            posX = 0.5f,
            posY = 0.45f,
            scale = 1f,
            shapeKind = shapeKind,
            shapeColorHex = fillHex,
            shapeStrokeHex = strokeHex,
            shapeStrokeWidth = strokeWidth,
        )
        return doc.copy(clips = doc.clips + clip, selectedClipId = clip.id)
    }

    fun toggleTrackMute(doc: TimelineDocument, trackId: String): TimelineDocument =
        doc.copy(
            tracks = doc.tracks.map { t ->
                if (t.id == trackId) t.copy(muted = !t.muted) else t
            }
        )

    fun toggleTrackHidden(doc: TimelineDocument, trackId: String): TimelineDocument =
        doc.copy(
            tracks = doc.tracks.map { t ->
                if (t.id == trackId) t.copy(hidden = !t.hidden) else t
            }
        )

    fun isTrackMuted(doc: TimelineDocument, trackId: String): Boolean =
        doc.tracks.firstOrNull { it.id == trackId }?.muted == true

    fun isTrackHidden(doc: TimelineDocument, trackId: String): Boolean =
        doc.tracks.firstOrNull { it.id == trackId }?.hidden == true

    fun pasteClipAtPlayhead(doc: TimelineDocument, source: TimelineClip): Pair<TimelineDocument, Boolean> {
        val targetTrack = doc.tracks.firstOrNull { it.id == source.trackId }
            ?: doc.tracks.firstOrNull { it.kind == source.kind }
            ?: return doc to false
        val copy = source.copy(
            id = TimelineEngine.newId("clip"),
            trackId = targetTrack.id,
            startMs = doc.playheadMs.coerceAtLeast(0L),
            label = "${source.label.take(16)} Tempel",
        )
        var updated = doc.clips + copy
        if (copy.kind == TrackKind.VIDEO && doc.magneticTimeline) {
            val sorted = updated.filter { it.trackId == targetTrack.id }.sortedWith(compareBy({ it.startMs }, { if (it.id == copy.id) 0 else 1 }))
            var cursor = 0L
            val reflowed = sorted.map { c ->
                val moved = c.copy(startMs = cursor)
                cursor += moved.durationMs
                moved
            }.associateBy { it.id }
            updated = updated.map { reflowed[it.id] ?: it }
        }
        return doc.copy(clips = updated, selectedClipId = copy.id) to true
    }

    fun mergeAdjacentClips(doc: TimelineDocument): Pair<TimelineDocument, Boolean> {
        val selected = doc.clips.firstOrNull { it.id == doc.selectedClipId } ?: return doc to false
        val sameTrack = doc.clips.filter { it.trackId == selected.trackId }.sortedBy { it.startMs }
        val idx = sameTrack.indexOfFirst { it.id == selected.id }
        if (idx < 0 || idx >= sameTrack.lastIndex) return doc to false
        val next = sameTrack[idx + 1]
        if (selected.mediaUri.isNullOrBlank() || selected.mediaUri != next.mediaUri) return doc to false

        val maxTimelineDur = if (selected.frozen) {
            60_000L
        } else {
            ((selected.sourceDurationMs - selected.trimStartMs).coerceAtLeast(0L) / selected.speed.coerceAtLeast(0.25f))
                .toLong()
                .coerceAtLeast(selected.durationMs)
        }
        val mergedDur = (selected.durationMs + next.durationMs).coerceAtMost(maxTimelineDur)
        val merged = selected.copy(
            durationMs = mergedDur.coerceAtLeast(500L),
            label = selected.label.replace(Regex("\\s*\\(2\\)$"), "").replace(Regex("\\s*#\\d+$"), ""),
        )
        var updated = doc.clips.filterNot { it.id == next.id }.map { if (it.id == selected.id) merged else it }
        if (selected.kind == TrackKind.VIDEO && doc.magneticTimeline) {
            val sorted = updated.filter { it.trackId == selected.trackId }.sortedBy { it.startMs }
            var cursor = 0L
            val reflowed = sorted.map { c ->
                val moved = c.copy(startMs = cursor)
                cursor += moved.durationMs
                moved
            }.associateBy { it.id }
            updated = updated.map { reflowed[it.id] ?: it }
        }
        return doc.copy(clips = updated, selectedClipId = merged.id) to true
    }

    fun addOrUpdateKeyframe(doc: TimelineDocument, clipId: String, playheadMs: Long): Pair<TimelineDocument, Boolean> {
        val clip = doc.clips.firstOrNull { it.id == clipId } ?: return doc to false
        val relTime = (playheadMs - clip.startMs).coerceIn(0L, clip.durationMs.coerceAtLeast(250L))
        val existingIdx = clip.keyframes.indexOfFirst { abs(it.timeMs - relTime) < 60L }
        val kf = KeyframeSpec(
            id = if (existingIdx >= 0) clip.keyframes[existingIdx].id else TimelineEngine.newId("kf"),
            timeMs = relTime,
            posX = clip.posX,
            posY = clip.posY,
            scale = clip.scale,
            rotationDeg = clip.rotationDeg,
            opacity = clip.opacity,
            volume = clip.volume,
        )
        val nextList = clip.keyframes.toMutableList().apply {
            if (existingIdx >= 0) set(existingIdx, kf) else add(kf)
            sortBy { it.timeMs }
        }
        return TimelineEngine.updateClip(doc, clipId) { it.copy(keyframes = nextList) } to true
    }

    fun removeKeyframe(doc: TimelineDocument, clipId: String, keyframeId: String): TimelineDocument =
        TimelineEngine.updateClip(doc, clipId) { clip ->
            clip.copy(keyframes = clip.keyframes.filterNot { it.id == keyframeId })
        }

    fun applyCropRatioPreset(clip: TimelineClip, cropMode: String): TimelineClip {
        return when (cropMode) {
            "1:1" -> clip.copy(cropMode = cropMode, cropLeft = 0.08f, cropRight = 0.08f, cropTop = 0.08f, cropBottom = 0.08f)
            "16:9" -> clip.copy(cropMode = cropMode, cropLeft = 0f, cropRight = 0f, cropTop = 0.16f, cropBottom = 0.16f)
            "9:16" -> clip.copy(cropMode = cropMode, cropLeft = 0.18f, cropRight = 0.18f, cropTop = 0f, cropBottom = 0f)
            "4:5" -> clip.copy(cropMode = cropMode, cropLeft = 0.08f, cropRight = 0.08f, cropTop = 0.03f, cropBottom = 0.03f)
            "4:3" -> clip.copy(cropMode = cropMode, cropLeft = 0f, cropRight = 0f, cropTop = 0.10f, cropBottom = 0.10f)
            "3:4" -> clip.copy(cropMode = cropMode, cropLeft = 0.10f, cropRight = 0.10f, cropTop = 0f, cropBottom = 0f)
            else -> clip.copy(cropMode = "free", cropLeft = 0f, cropRight = 0f, cropTop = 0f, cropBottom = 0f)
        }
    }

    /**
     * Evaluates clip transform, opacity, and audio fade/volume at an absolute timeline playhead time.
     * Combines keyframe linear interpolation + In/Out/Loop phase animations + Flip H/V + Fade envelope.
     */
    fun evaluateClipAt(clip: TimelineClip, playheadMs: Long): EvaluatedClipState {
        val dur = clip.durationMs.coerceAtLeast(250L)
        val relMs = (playheadMs - clip.startMs).coerceIn(0L, dur)

        // 1. Base transform interpolated from keyframes if present
        var posX = clip.posX
        var posY = clip.posY
        var scale = clip.scale
        var rot = clip.rotationDeg
        var opacity = clip.opacity
        var volume = clip.volume

        val kfs = clip.keyframes.sortedBy { it.timeMs }
        if (kfs.size == 1) {
            val k = kfs.first()
            posX = k.posX; posY = k.posY; scale = k.scale; rot = k.rotationDeg; opacity = k.opacity; volume = k.volume
        } else if (kfs.size >= 2) {
            val before = kfs.lastOrNull { it.timeMs <= relMs }
            val after = kfs.firstOrNull { it.timeMs >= relMs }
            when {
                before == null && after != null -> {
                    posX = after.posX; posY = after.posY; scale = after.scale; rot = after.rotationDeg; opacity = after.opacity; volume = after.volume
                }
                before != null && after == null -> {
                    posX = before.posX; posY = before.posY; scale = before.scale; rot = before.rotationDeg; opacity = before.opacity; volume = before.volume
                }
                before != null && after != null -> {
                    val span = (after.timeMs - before.timeMs).coerceAtLeast(1L)
                    val t = if (before.id == after.id) 0f else ((relMs - before.timeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                    posX = lerp(before.posX, after.posX, t)
                    posY = lerp(before.posY, after.posY, t)
                    scale = lerp(before.scale, after.scale, t)
                    rot = lerp(before.rotationDeg, after.rotationDeg, t)
                    opacity = lerp(before.opacity, after.opacity, t)
                    volume = lerp(before.volume, after.volume, t)
                }
            }
        }

        // 2. Audio fade-in / fade-out envelope + loudness normalize / voice enhance boost
        var fadeGain = 1f
        if (clip.fadeInMs > 0L && relMs < clip.fadeInMs) {
            fadeGain *= (relMs.toFloat() / clip.fadeInMs.toFloat()).coerceIn(0f, 1f)
        }
        val remainingMs = dur - relMs
        if (clip.fadeOutMs > 0L && remainingMs < clip.fadeOutMs) {
            fadeGain *= (remainingMs.toFloat() / clip.fadeOutMs.toFloat()).coerceIn(0f, 1f)
        }
        val normBoost = if (clip.loudnessNormalized) 1.15f else 1f
        val enhanceBoost = if (clip.voiceEnhance) 1.08f else 1f
        val finalVolume = (volume * fadeGain * normBoost * enhanceBoost).coerceIn(0f, 1.5f)

        // 3. In / Out / Loop phase animation modifiers
        val animDur = clip.animationDurationMs.coerceIn(150L, dur)
        var animScale = 1f
        var animRot = 0f
        var animAlpha = 1f
        var offX = 0f
        var offY = 0f

        if (clip.textAnimationIn != "none" && relMs < animDur && (clip.kind == TrackKind.TEXT || clip.kind == TrackKind.SUBTITLE || clip.kind == TrackKind.SHAPE || clip.kind == TrackKind.STICKER || clip.kind == TrackKind.OVERLAY || clip.textAnimationIn != "pudar-halus")) {
            val p = (relMs.toFloat() / animDur.toFloat()).coerceIn(0f, 1f)
            val m = evalPhase(clip.textAnimationIn, p)
            animScale *= m.scale; animRot += m.rot; animAlpha *= m.alpha; offX += m.ox; offY += m.oy
        }
        if (clip.animationOut != "none" && remainingMs < animDur) {
            val p = (remainingMs.toFloat() / animDur.toFloat()).coerceIn(0f, 1f)
            val m = evalPhase(clip.animationOut, p)
            animScale *= m.scale; animRot += m.rot; animAlpha *= m.alpha; offX += m.ox; offY += m.oy
        }
        if (clip.animationLoop != "none") {
            val phase = ((relMs % 1600L) / 1600.0) * 2.0 * PI
            val wave = sin(phase).toFloat()
            when (clip.animationLoop) {
                "pulse" -> animScale *= 1f + wave * 0.08f
                "heartbeat" -> animScale *= 1f + (sin(phase * 2.0).toFloat().coerceAtLeast(0f)) * 0.12f
                "float" -> offY += wave * 0.03f
                "wiggle" -> animRot += wave * 5f
                "sway" -> offX += wave * 0.035f
                "jitter" -> { offX += wave * 0.01f; offY += sin(phase * 3.0).toFloat() * 0.01f }
                "spin" -> animRot += ((relMs % 2400L) / 2400f) * 360f
                "flicker" -> animAlpha *= if (wave > -0.6f) 1f else 0.45f
                "breathe" -> animScale *= 1f + wave * 0.045f
            }
        }

        val sx = (scale * animScale) * if (clip.flipH) -1f else 1f
        val sy = (scale * animScale) * if (clip.flipV) -1f else 1f

        return EvaluatedClipState(
            posX = posX.coerceIn(0.02f, 0.98f),
            posY = posY.coerceIn(0.02f, 0.98f),
            scaleX = sx,
            scaleY = sy,
            rotationDeg = rot + animRot,
            opacity = (opacity * animAlpha).coerceIn(0f, 1f),
            volume = finalVolume,
            offsetXFraction = offX,
            offsetYFraction = offY,
        )
    }

    private data class PhaseMod(val scale: Float = 1f, val rot: Float = 0f, val alpha: Float = 1f, val ox: Float = 0f, val oy: Float = 0f)

    private fun evalPhase(kind: String, p: Float): PhaseMod {
        val inv = 1f - p
        return when (kind) {
            "pudar-halus", "fade" -> PhaseMod(alpha = p)
            "slide-left" -> PhaseMod(ox = -0.35f * inv, alpha = p)
            "slide-right" -> PhaseMod(ox = 0.35f * inv, alpha = p)
            "geser-naik", "slide-up", "rise" -> PhaseMod(oy = 0.25f * inv, alpha = p)
            "slide-down", "drop" -> PhaseMod(oy = -0.25f * inv, alpha = p)
            "zoom-masuk", "zoom-in" -> PhaseMod(scale = 0.55f + 0.45f * p, alpha = p)
            "zoom-out" -> PhaseMod(scale = 1.45f - 0.45f * p, alpha = p)
            "pantul", "pop" -> PhaseMod(scale = 0.6f + 0.4f * p + sin(p * PI).toFloat() * 0.12f)
            "spin" -> PhaseMod(rot = -90f * inv, scale = 0.5f + 0.5f * p, alpha = p)
            "flip" -> PhaseMod(rot = 180f * inv, alpha = p)
            "swing" -> PhaseMod(rot = sin(inv * PI * 2.0).toFloat() * 14f * inv)
            "squash" -> PhaseMod(scale = 0.7f + 0.3f * p)
            else -> PhaseMod()
        }
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
