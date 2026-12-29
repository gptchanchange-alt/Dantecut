package com.example.model

enum class MediaKind(val label: String) {
    VIDEO("Video"),
    IMAGE("Foto"),
    AUDIO("Audio"),
}

enum class TrackKind(val label: String) {
    VIDEO("Video"),
    OVERLAY("Overlay"),
    SHAPE("Bentuk"),
    TEXT("Teks"),
    SUBTITLE("Keterangan"),
    STICKER("Stiker"),
    AUDIO("Audio"),
}

enum class HomeTab(val label: String) {
    EDIT("Edit"),
    TEMPLATE("Template"),
    LIBRARY("Pustaka"),
    SETTINGS("Pengaturan"),
}

enum class DockCategoryId(val label: String) {
    EDIT("Edit"),
    AUDIO("Audio"),
    TEXT("Teks"),
    EFFECTS("Efek"),
    OVERLAY("Overlay"),
    CAPTIONS("Keterangan"),
    FILTER("Filter"),
    ADJUST("Sesuaikan"),
    STICKER("Stiker"),
    BACKGROUND("Latar"),
    KEYFRAME("Keyframe"),
    COVER("Sampul"),
    RATIO("Rasio"),
}

enum class ExportCodec(val label: String, val mimeType: String) {
    H264("H.264", "video/avc"),
    HEVC("HEVC (H.265)", "video/hevc"),
}

enum class ExportQuality(val label: String, val bitrateScale: Float) {
    LOW("Rendah", 0.6f),
    MEDIUM("Sedang", 1.0f),
    HIGH("Tinggi", 1.6f),
}

enum class ProjectSort(val label: String) {
    UPDATED("Terbaru"),
    NAME("Nama"),
    DURATION("Durasi"),
}

data class ExportOptions(
    val width: Int = 1080,
    val height: Int = 1920,
    val fps: Int = 30,
    val codec: ExportCodec = ExportCodec.H264,
    val quality: ExportQuality = ExportQuality.MEDIUM,
    val presetName: String = "TikTok",
) {
    fun effectiveBitrateBps(): Int {
        val pixels = width.toLong() * height.toLong()
        val base = when {
            pixels >= 3840L * 2160L -> 30_000_000
            pixels >= 2560L * 1440L -> 18_000_000
            pixels >= 1920L * 1080L -> 10_000_000
            else -> 5_000_000
        }
        val fpsScale = when {
            fps >= 60 -> 1.45f
            fps <= 24 -> 0.85f
            else -> 1.0f
        }
        val codecScale = if (codec == ExportCodec.HEVC) 0.72f else 1.0f
        return (base * quality.bitrateScale * fpsScale * codecScale).toInt().coerceIn(2_000_000, 60_000_000)
    }

    fun estimateBytes(durationMs: Long): Long {
        val sec = (durationMs.coerceAtLeast(1000L) / 1000.0)
        return ((effectiveBitrateBps() + 128_000.0) / 8.0 * sec).toLong()
    }
}

data class KeyframeSpec(
    val id: String,
    val timeMs: Long, // Relative to clip startMs
    val posX: Float = 0.5f,
    val posY: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val volume: Float = 1f,
)

data class EvaluatedClipState(
    val posX: Float,
    val posY: Float,
    val scaleX: Float,
    val scaleY: Float,
    val rotationDeg: Float,
    val opacity: Float,
    val volume: Float,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
)

data class ColorGrade(
    val brightness: Float = 0f,     // -1f..1f
    val contrast: Float = 0f,       // -1f..1f
    val saturation: Float = 0f,     // -1f..1f
    val temperature: Float = 0f,    // -1f..1f
    val tint: Float = 0f,           // -1f..1f
    val highlights: Float = 0f,     // -1f..1f
    val shadows: Float = 0f,        // -1f..1f
    val whites: Float = 0f,         // -1f..1f
    val blacks: Float = 0f,         // -1f..1f
    val sharpen: Float = 0f,        // 0f..1f
    val vignette: Float = 0f,       // 0f..1f
    val lutId: String? = null,
    val lutIntensity: Float = 0.85f,
) {
    fun clamped(): ColorGrade = copy(
        brightness = brightness.coerceIn(-1f, 1f),
        contrast = contrast.coerceIn(-1f, 1f),
        saturation = saturation.coerceIn(-1f, 1f),
        temperature = temperature.coerceIn(-1f, 1f),
        tint = tint.coerceIn(-1f, 1f),
        highlights = highlights.coerceIn(-1f, 1f),
        shadows = shadows.coerceIn(-1f, 1f),
        whites = whites.coerceIn(-1f, 1f),
        blacks = blacks.coerceIn(-1f, 1f),
        sharpen = sharpen.coerceIn(0f, 1f),
        vignette = vignette.coerceIn(0f, 1f),
        lutIntensity = lutIntensity.coerceIn(0f, 1f),
    )

    companion object {
        val Neutral = ColorGrade()
    }
}

data class StackedEffect(
    val id: String,
    val kind: String,
    val enabled: Boolean = true,
    val intensity: Float = 0.5f,
)

data class SpeedCurvePoint(
    val t: Float,     // 0f..1f
    val speed: Float, // 0.25f..4f
)

data class DrawingPoint(val x: Float, val y: Float)

data class DrawingStroke(
    val id: String,
    val colorHex: Long = 0xFFFFFFFF,
    val widthDp: Float = 5f,
    val points: List<DrawingPoint> = emptyList(),
)

data class TransitionSpec(
    val kind: String = "fade",
    val durationMs: Long = 450L,
)

data class TimelineClip(
    val id: String,
    val trackId: String,
    val kind: TrackKind,
    val label: String,
    val mediaId: String? = null,
    val mediaUri: String? = null,
    val thumbnailUri: String? = null,
    val startMs: Long,
    val durationMs: Long,
    val trimStartMs: Long = 0L,
    val sourceDurationMs: Long = durationMs,
    val speed: Float = 1f,
    val speedCurveId: String? = null,
    val speedCurve: List<SpeedCurvePoint> = emptyList(),
    val volume: Float = 1f,
    val muted: Boolean = false,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val voiceFx: String = "normal",
    val noiseReduction: Boolean = false,
    val loudnessNormalized: Boolean = false,
    val voiceEnhance: Boolean = false,
    val reversed: Boolean = false,
    val frozen: Boolean = false,
    val stabilized: Boolean = false,
    val opacity: Float = 1f,
    val posX: Float = 0.5f,      // 0..1 normalized
    val posY: Float = 0.5f,      // 0..1 normalized
    val scale: Float = 1f,       // 0.25..3f
    val rotationDeg: Float = 0f, // -180..180
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val cropMode: String = "free",
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 0f,
    val cropBottom: Float = 0f,
    val blendMode: String = "normal",
    val maskMode: String = "none",
    val maskSoftness: Float = 0f,
    val maskInvert: Boolean = false,
    // Clip & Overlay Animations (In / Out / Loop)
    val animationOut: String = "none",
    val animationLoop: String = "none",
    val animationDurationMs: Long = 450L,
    // Keyframes
    val keyframes: List<KeyframeSpec> = emptyList(),
    // Text & Subtitle
    val textContent: String = "",
    val textColorHex: Long = 0xFFFFFFFF,
    val textBgHex: Long = 0x00000000,
    val textOutlineColorHex: Long = 0x00000000,
    val textOutlineWidth: Float = 0f,
    val textShadowEnabled: Boolean = false,
    val textGlowEnabled: Boolean = false,
    val textAlign: String = "center", // left, center, right
    val fontId: String = "plus-jakarta-sans",
    val fontSizeSp: Float = 26f,
    val textAnimationIn: String = "pudar-halus",
    // Sticker
    val stickerId: String? = null,
    val stickerGlyph: String? = null,
    // Shape overlay
    val shapeKind: String? = null,
    val shapeColorHex: Long = 0xFF06B6D4,
    val shapeStrokeHex: Long = 0xFFFFFFFF,
    val shapeStrokeWidth: Float = 0f,
    // Look & FX
    val colorGrade: ColorGrade = ColorGrade.Neutral,
    val effects: List<StackedEffect> = emptyList(),
    val transitionIn: TransitionSpec? = null,
    val beatMarkersMs: List<Long> = emptyList(),
) {
    val endMs: Long get() = startMs + durationMs.coerceAtLeast(250L)
}

data class TimelineTrack(
    val id: String,
    val kind: TrackKind,
    val name: String,
    val muted: Boolean = false,
    val hidden: Boolean = false,
)

data class TimelineDocument(
    val tracks: List<TimelineTrack> = defaultTracks(),
    val clips: List<TimelineClip> = emptyList(),
    val strokes: List<DrawingStroke> = emptyList(),
    val playheadMs: Long = 0L,
    val zoomDpPerSec: Float = 72f,
    val selectedClipId: String? = null,
    val aspectId: String = "9:16",
    val width: Int = 1080,
    val height: Int = 1920,
    val fps: Int = 30,
    val canvasBgMode: String = "black", // black, solid, gradient, blur
    val canvasBgColorHex: Long = 0xFF000000,
    val canvasBgColor2Hex: Long = 0xFF0E2A36,
    val coverImageUri: String? = null,
    val coverTimeMs: Long = 0L,
    val magneticTimeline: Boolean = true,
    val rippleDelete: Boolean = true,
) {
    val durationMs: Long
        get() = clips.maxOfOrNull { it.endMs } ?: 0L

    companion object {
        fun defaultTracks(): List<TimelineTrack> = listOf(
            TimelineTrack("track_video", TrackKind.VIDEO, "Video"),
            TimelineTrack("track_overlay", TrackKind.OVERLAY, "Overlay"),
            TimelineTrack("track_shape", TrackKind.SHAPE, "Bentuk"),
            TimelineTrack("track_text", TrackKind.TEXT, "Teks"),
            TimelineTrack("track_subtitle", TrackKind.SUBTITLE, "Keterangan"),
            TimelineTrack("track_sticker", TrackKind.STICKER, "Stiker"),
            TimelineTrack("track_audio", TrackKind.AUDIO, "Audio"),
        )
    }
}

data class MediaAsset(
    val id: String,
    val name: String,
    val kind: MediaKind,
    val uri: String,
    val thumbnailUri: String? = null,
    val durationMs: Long = 4000L,
    val width: Int = 0,
    val height: Int = 0,
    val sizeBytes: Long = 0L,
    val isSample: Boolean = false,
    val addedAtMs: Long = System.currentTimeMillis(),
)

data class ProjectSummary(
    val id: String,
    val name: String,
    val width: Int = 1080,
    val height: Int = 1920,
    val fps: Int = 30,
    val durationMs: Long = 0L,
    val aspectId: String = "9:16",
    val thumbnailUri: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val timelineJson: String = "{}",
)

data class CustomTemplateSummary(
    val id: String,
    val name: String,
    val aspectId: String,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val clipCount: Int,
    val thumbnailUri: String?,
    val timelineJson: String,
    val createdAtMs: Long,
)

data class AppSettings(
    val autosaveIntervalMs: Long = 15_000L,
    val cacheLimitBytes: Long = 256L * 1000L * 1000L,
    val defaultResolution: String = "1080p",
    val autoProxy: Boolean = true,
    val proxyHeight: Int = 540,
)

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Running(val progress: Float, val status: String) : ExportUiState
    data class Success(val outputName: String, val outputUri: String, val sizeBytes: Long, val summary: String) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

data class VoiceoverState(
    val recording: Boolean = false,
    val countInSeconds: Int = 0,
    val elapsedMs: Long = 0L,
    val level: Float = 0f,
    val lastError: String? = null,
)
