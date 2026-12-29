package com.example

import com.example.engine.ConcatEngineHelpers
import com.example.engine.TimelineEngine
import com.example.model.ConcatCatalogs
import com.example.model.ExportCodec
import com.example.model.ExportOptions
import com.example.model.ExportQuality
import com.example.model.MediaAsset
import com.example.model.MediaKind
import com.example.model.TimelineClip
import com.example.model.TimelineDocument
import com.example.model.TrackKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineEngineTest {

    private fun sampleVideo(id: String = "v1", dur: Long = 6000L, uri: String = "file:///tmp/$id.mp4") = MediaAsset(
        id = id,
        name = "$id.mp4",
        kind = MediaKind.VIDEO,
        uri = uri,
        thumbnailUri = null,
        durationMs = dur,
        width = 1080,
        height = 1920,
        sizeBytes = 1024L,
    )

    private fun docWithTwoVideos(): TimelineDocument {
        var doc = TimelineDocument()
        doc = TimelineEngine.appendAsset(doc, sampleVideo("a", 5000L))
        doc = TimelineEngine.appendAsset(doc, sampleVideo("b", 4000L))
        return doc
    }

    @Test
    fun splitAndDuplicateVideo_keepsContiguousOrder() {
        val initial = docWithTwoVideos()
        val first = initial.clips.first()
        val (splitDoc, splitOk) = TimelineEngine.splitAtPlayhead(initial.copy(playheadMs = 2000L, selectedClipId = first.id))
        assertTrue(splitOk)
        assertEquals(3, splitDoc.clips.size)
        val sorted = splitDoc.clips.sortedBy { it.startMs }
        assertEquals(0L, sorted[0].startMs)
        assertEquals(2000L, sorted[0].durationMs)
        assertEquals(2000L, sorted[1].startMs)
        assertEquals(3000L, sorted[1].durationMs)
        assertEquals(5000L, sorted[2].startMs)

        val (dupDoc, dupOk) = TimelineEngine.duplicateSelected(splitDoc.copy(selectedClipId = sorted[0].id))
        assertTrue(dupOk)
        assertEquals(4, dupDoc.clips.size)
        assertEquals(11_000L, dupDoc.durationMs)
    }

    @Test
    fun deleteSelected_respectsRippleAndMagneticFlags() {
        val base = docWithTwoVideos()
        val firstId = base.clips.minBy { it.startMs }.id

        // With ripple ON -> second clip shifts to 0ms
        val (rippled, ok1) = TimelineEngine.deleteSelected(base.copy(selectedClipId = firstId, rippleDelete = true, magneticTimeline = true))
        assertTrue(ok1)
        assertEquals(1, rippled.clips.size)
        assertEquals(0L, rippled.clips.first().startMs)

        // With ripple & magnetic OFF -> gap remains
        val (gapped, ok2) = TimelineEngine.deleteSelected(base.copy(selectedClipId = firstId, rippleDelete = false, magneticTimeline = false))
        assertTrue(ok2)
        assertEquals(1, gapped.clips.size)
        assertEquals(5000L, gapped.clips.first().startMs)
    }

    @Test
    fun trimClipEdge_clampsAndReflowsMagnetic_andAllowsLongShapeClips() {
        val base = docWithTwoVideos()
        val first = base.clips.minBy { it.startMs }
        val trimmed = TimelineEngine.trimClipEdge(base.copy(magneticTimeline = true), first.id, startDeltaMs = 1000L, endDeltaMs = -500L)
        val updatedFirst = trimmed.clips.first { it.id == first.id }
        val updatedSecond = trimmed.clips.first { it.id != first.id }
        assertEquals(0L, updatedFirst.startMs)
        assertEquals(3500L, updatedFirst.durationMs)
        assertEquals(3500L, updatedSecond.startMs)

        // Shape clips can be trimmed beyond default 3000ms sourceDurationMs
        val withShape = ConcatEngineHelpers.addShapeClip(TimelineDocument(), "star", "Bintang")
        val shapeId = withShape.selectedClipId!!
        val longerShape = TimelineEngine.trimClipEdge(withShape, shapeId, startDeltaMs = 0L, endDeltaMs = 5000L)
        assertEquals(8000L, longerShape.clips.first { it.id == shapeId }.durationMs)
    }

    @Test
    fun mergeAdjacentClips_respectsClipSpeed() {
        val asset = sampleVideo("m", 10_000L, "file:///tmp/m.mp4")
        var doc = TimelineEngine.appendAsset(TimelineDocument(), asset)
        val origId = doc.clips.first().id
        doc = TimelineEngine.updateClip(doc, origId) { it.copy(speed = 2f, durationMs = 5000L) }
        val (splitDoc, splitOk) = TimelineEngine.splitAtPlayhead(doc.copy(playheadMs = 2000L, selectedClipId = origId))
        assertTrue(splitOk)
        val left = splitDoc.clips.minBy { it.startMs }
        val (mergedDoc, mergeOk) = ConcatEngineHelpers.mergeAdjacentClips(splitDoc.copy(selectedClipId = left.id))
        assertTrue(mergeOk)
        assertEquals(1, mergedDoc.clips.size)
        // With speed 2x on 10s source, max timeline duration is 5000ms
        assertEquals(5000L, mergedDoc.clips.first().durationMs)
    }

    @Test
    fun extractFreezeAutoCutSilenceAndBeats_workCorrectly() {
        val base = TimelineEngine.appendAsset(TimelineDocument(), sampleVideo("x", 6000L))
        val vidId = base.clips.first().id

        val (extDoc, extOk) = TimelineEngine.extractAudioFromSelected(base.copy(selectedClipId = vidId))
        assertTrue(extOk)
        assertTrue(extDoc.clips.first { it.id == vidId }.muted)
        assertTrue(extDoc.clips.any { it.kind == TrackKind.AUDIO })

        val (frzDoc, frzOk) = TimelineEngine.freezeSelectedAtPlayhead(base.copy(selectedClipId = vidId))
        assertTrue(frzOk)
        assertTrue(frzDoc.clips.any { it.frozen })

        val (cutDoc, cutOk) = TimelineEngine.applyAutoCut(base, segmentMs = 1500L)
        assertTrue(cutOk)
        assertEquals(4, cutDoc.clips.size)

        val (silDoc, silOk) = TimelineEngine.applySilenceCut(base.copy(selectedClipId = vidId))
        assertTrue(silOk)
        assertTrue(silDoc.clips.first().durationMs < 6000L)
        assertTrue(silDoc.clips.first().noiseReduction)

        val beats = TimelineEngine.generateBeatMarkers(2000L, bpm = 120)
        assertEquals(listOf(0L, 500L, 1000L, 1500L, 2000L), beats)
    }

    @Test
    fun subtitleSrtRoundTrip_preservesEntries() {
        var doc = TimelineDocument()
        doc = TimelineEngine.addTextClip(doc, "Halo Dunia", asSubtitle = true, startMs = 0L, durationMs = 2000L)
        doc = TimelineEngine.addTextClip(doc, "Dante Cut Offline", asSubtitle = true, startMs = 2500L, durationMs = 1500L)
        val srt = TimelineEngine.exportSubtitlesSrt(doc)
        assertTrue(srt.contains("00:00:00,000 --> 00:00:02,000"))
        assertTrue(srt.contains("Dante Cut Offline"))

        val (imported, count) = TimelineEngine.importSubtitlesSrt(TimelineDocument(), srt)
        assertEquals(2, count)
        assertEquals(2, imported.clips.size)
        assertEquals("Halo Dunia", imported.clips[0].textContent)
    }

    @Test
    fun keyframeInterpolationAndPhaseAnimationsAndAudioEnvelope() {
        var doc = TimelineDocument()
        doc = TimelineEngine.addTextClip(doc, "Animasi", asSubtitle = false, startMs = 0L, durationMs = 4000L, animationIn = "none")
        val clipId = doc.selectedClipId!!
        doc = TimelineEngine.updateClip(doc, clipId) {
            it.copy(
                posX = 0.2f,
                scale = 1.0f,
                opacity = 1.0f,
                flipH = true,
                fadeInMs = 1000L,
                fadeOutMs = 1000L,
                loudnessNormalized = true,
                voiceEnhance = true,
            )
        }
        doc = ConcatEngineHelpers.addOrUpdateKeyframe(doc, clipId, 0L).first
        doc = TimelineEngine.updateClip(doc, clipId) { it.copy(posX = 0.8f, scale = 2.0f, opacity = 0.5f) }
        doc = ConcatEngineHelpers.addOrUpdateKeyframe(doc, clipId, 4000L).first

        val clip = doc.clips.first()
        assertEquals(2, clip.keyframes.size)

        val mid = ConcatEngineHelpers.evaluateClipAt(clip, 2000L)
        assertEquals(0.5f, mid.posX, 0.01f)
        assertEquals(-1.5f, mid.scaleX, 0.01f) // flipH negates scaleX
        assertEquals(1.5f, mid.scaleY, 0.01f)
        assertEquals(0.75f, mid.opacity, 0.01f)

        val start = ConcatEngineHelpers.evaluateClipAt(clip, 0L)
        assertEquals(0f, start.volume, 0.01f) // fade-in at 0ms

        val endFade = ConcatEngineHelpers.evaluateClipAt(clip, 3500L)
        assertTrue(endFade.volume < mid.volume)

        // Removing keyframe
        val kfId = clip.keyframes.first().id
        val removed = ConcatEngineHelpers.removeKeyframe(doc, clipId, kfId)
        assertEquals(1, removed.clips.first().keyframes.size)
    }

    @Test
    fun concatHelpers_trackMuteHidePasteAndCropPresets() {
        var doc = TimelineDocument()
        doc = ConcatEngineHelpers.toggleTrackMute(doc, "track_audio")
        doc = ConcatEngineHelpers.toggleTrackHidden(doc, "track_video")
        assertTrue(ConcatEngineHelpers.isTrackMuted(doc, "track_audio"))
        assertTrue(ConcatEngineHelpers.isTrackHidden(doc, "track_video"))
        assertFalse(ConcatEngineHelpers.isTrackHidden(doc, "track_audio"))

        val vidDoc = docWithTwoVideos()
        val first = vidDoc.clips.first()
        val (pasted, ok) = ConcatEngineHelpers.pasteClipAtPlayhead(vidDoc.copy(playheadMs = 0L), first)
        assertTrue(ok)
        assertEquals(3, pasted.clips.size)

        val cropped = ConcatEngineHelpers.applyCropRatioPreset(first, "16:9")
        assertEquals("16:9", cropped.cropMode)
        assertTrue(cropped.cropTop > 0f)
        val reset = ConcatEngineHelpers.applyCropRatioPreset(cropped, "free")
        assertEquals(0f, reset.cropTop, 0.001f)
    }

    @Test
    fun concatCatalogs_andExportOptionsCalculations() {
        assertEquals(25, ConcatCatalogs.VOICE_FX_25.size)
        assertEquals(10, ConcatCatalogs.SHAPE_DEFS.size)
        assertEquals(12, ConcatCatalogs.CANVAS_COLORS.size)
        assertEquals(8, ConcatCatalogs.CANVAS_GRADIENTS.size)

        val dimsPortrait = ConcatCatalogs.resolutionDimsForAspect(1080, "9:16")
        assertEquals(1080, dimsPortrait.first)
        assertEquals(1920, dimsPortrait.second)
        val dimsLandscape = ConcatCatalogs.resolutionDimsForAspect(1080, "16:9")
        assertEquals(1920, dimsLandscape.first)
        assertEquals(1080, dimsLandscape.second)

        val h264 = ExportOptions(width = 1080, height = 1920, fps = 30, codec = ExportCodec.H264, quality = ExportQuality.MEDIUM)
        val hevc = h264.copy(codec = ExportCodec.HEVC)
        val high60 = h264.copy(fps = 60, quality = ExportQuality.HIGH)
        assertTrue(hevc.estimateBytes(10_000L) < h264.estimateBytes(10_000L))
        assertTrue(high60.estimateBytes(10_000L) > h264.estimateBytes(10_000L))
    }

    @Test
    fun uriAndAspectHelpers_detectMediaKindsCorrectly() {
        assertTrue(TimelineEngine.isVideoUri("file:///storage/clip.mp4"))
        assertTrue(TimelineEngine.isImageUri("file:///storage/photo.webp"))
        assertFalse(TimelineEngine.isVideoUri("file:///storage/photo.jpg"))
        assertEquals("16:9", TimelineEngine.aspectPresetForDimensions(1920, 1080).first)
        assertEquals("9:16", TimelineEngine.aspectPresetForDimensions(1080, 1920).first)
        assertEquals("1:1", TimelineEngine.aspectPresetForDimensions(1080, 1080).first)
    }

    @Test
    fun mergeAdjacentClips_rejectsNonMediaClipsWithoutUri() {
        var doc = TimelineDocument()
        doc = TimelineEngine.addTextClip(doc, "Judul 1", asSubtitle = false, startMs = 0L, durationMs = 2000L)
        doc = TimelineEngine.addTextClip(doc, "Judul 2", asSubtitle = false, startMs = 2000L, durationMs = 2000L)
        val firstId = doc.clips.minBy { it.startMs }.id
        val (result, merged) = ConcatEngineHelpers.mergeAdjacentClips(doc.copy(selectedClipId = firstId))
        assertFalse(merged)
        assertEquals(2, result.clips.size)
    }

    @Test
    fun splitAtPlayhead_partitionsAndShiftsKeyframesCorrectly() {
        var doc = TimelineEngine.appendAsset(TimelineDocument(), sampleVideo("kf", 6000L))
        val clipId = doc.clips.first().id
        doc = ConcatEngineHelpers.addOrUpdateKeyframe(doc, clipId, 500L).first
        doc = TimelineEngine.updateClip(doc, clipId) { it.copy(posX = 0.7f) }
        doc = ConcatEngineHelpers.addOrUpdateKeyframe(doc, clipId, 2000L).first // right on split boundary
        doc = TimelineEngine.updateClip(doc, clipId) { it.copy(posX = 0.9f) }
        doc = ConcatEngineHelpers.addOrUpdateKeyframe(doc, clipId, 4500L).first

        val (splitDoc, ok) = TimelineEngine.splitAtPlayhead(doc.copy(playheadMs = 2000L, selectedClipId = clipId))
        assertTrue(ok)
        val sorted = splitDoc.clips.sortedBy { it.startMs }
        val left = sorted[0]
        val right = sorted[1]
        assertEquals(listOf(500L, 2000L), left.keyframes.map { it.timeMs }.sorted())
        assertEquals(listOf(0L, 2500L), right.keyframes.map { it.timeMs }.sorted())
    }

    @Test
    fun importSubtitlesSrt_stripsUtf8BomAndHandlesCrlf() {
        val bomSrt = "\uFEFF1\r\n00:00:00,000 --> 00:00:02,000\r\nBaris Pertama\r\n\r\n2\r\n00:00:02,500 --> 00:00:04,000\r\nBaris Kedua\r\n"
        val (imported, count) = TimelineEngine.importSubtitlesSrt(TimelineDocument(), bomSrt)
        assertEquals(2, count)
        assertEquals("Baris Pertama", imported.clips[0].textContent)
        assertEquals("Baris Kedua", imported.clips[1].textContent)
    }
}
