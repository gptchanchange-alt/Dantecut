package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhotoSizeSelectActual
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class QuickToolDef(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

data class BundledLut(
    val id: String,
    val name: String,
    val file: String,
    val previewColor: Color,
    val grade: ColorGrade,
)

data class ColorPreset(
    val id: String,
    val name: String,
    val grade: ColorGrade,
)

data class EffectDef(
    val kind: String,
    val name: String,
    val defaultIntensity: Float,
)

data class EffectPresetDef(
    val id: String,
    val name: String,
    val effects: List<StackedEffect>,
)

data class TransitionDef(
    val kind: String,
    val name: String,
)

data class SpeedCurvePreset(
    val id: String,
    val name: String,
    val points: List<SpeedCurvePoint>,
)

data class StickerDef(
    val id: String,
    val name: String,
    val glyph: String,
)

data class FontDef(
    val id: String,
    val name: String,
    val assetFile: String,
)

data class TextTemplateDef(
    val id: String,
    val name: String,
    val sample: String,
    val colorHex: Long,
    val bgHex: Long,
    val fontSizeSp: Float,
    val fontId: String,
)

data class RatioPreset(
    val id: String,
    val label: String,
    val width: Int,
    val height: Int,
)

data class SocialExportPreset(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val fps: Int,
    val videoBitrateBps: Int,
    val aspectId: String,
)

data class TemplateSlot(
    val durationMs: Long,
    val speedCurveId: String? = null,
)

data class TemplateText(
    val content: String,
    val startMs: Long,
    val durationMs: Long,
    val animationIn: String,
    val posY: Float,
)

data class OfflineTemplate(
    val id: String,
    val name: String,
    val category: String,
    val aspectId: String,
    val width: Int,
    val height: Int,
    val slots: List<TemplateSlot>,
    val transitionKind: String,
    val transitionMs: Long,
    val grade: ColorGrade,
    val texts: List<TemplateText>,
    val accentHex: Long,
) {
    val totalDurationMs: Long get() = slots.sumOf { it.durationMs }
}

data class DockCategoryItem(
    val id: DockCategoryId,
    val label: String,
    val icon: ImageVector,
)

object DanteCatalogs {
    val QUICK_TOOLS = listOf(
        QuickToolDef("autocut", "AutoCut", Icons.Outlined.ContentCut),
        QuickToolDef("cutout", "Hapus Latar", Icons.Rounded.CenterFocusStrong),
        QuickToolDef("subtitle", "Subtitle", Icons.Outlined.Subtitles),
        QuickToolDef("lut", "Filter & LUT", Icons.Outlined.ColorLens),
        QuickToolDef("stabilize", "Stabilkan", Icons.Rounded.AutoFixHigh),
        QuickToolDef("silence", "Potong Hening", Icons.Outlined.VolumeOff),
        QuickToolDef("cover", "Sampul", Icons.Outlined.Image),
        QuickToolDef("splitAudio", "Pisah Audio", Icons.Outlined.MusicNote),
        QuickToolDef("proxy", "Proxy", Icons.Outlined.Speed),
    )

    val MAIN_DOCK = listOf(
        DockCategoryItem(DockCategoryId.EDIT, "Edit", Icons.Outlined.ContentCut),
        DockCategoryItem(DockCategoryId.AUDIO, "Audio", Icons.Outlined.GraphicEq),
        DockCategoryItem(DockCategoryId.TEXT, "Teks", Icons.Outlined.TextFields),
        DockCategoryItem(DockCategoryId.EFFECTS, "Efek", Icons.Outlined.AutoAwesome),
        DockCategoryItem(DockCategoryId.OVERLAY, "Overlay", Icons.Outlined.Layers),
        DockCategoryItem(DockCategoryId.CAPTIONS, "Keterangan", Icons.Outlined.ChatBubbleOutline),
        DockCategoryItem(DockCategoryId.FILTER, "Filter", Icons.Outlined.ColorLens),
        DockCategoryItem(DockCategoryId.ADJUST, "Sesuaikan", Icons.Outlined.Tune),
        DockCategoryItem(DockCategoryId.STICKER, "Stiker", Icons.Outlined.StarOutline),
        DockCategoryItem(DockCategoryId.BACKGROUND, "Latar", Icons.Outlined.Palette),
        DockCategoryItem(DockCategoryId.KEYFRAME, "Keyframe", Icons.Outlined.Diamond),
        DockCategoryItem(DockCategoryId.COVER, "Sampul", Icons.Outlined.PhotoSizeSelectActual),
        DockCategoryItem(DockCategoryId.RATIO, "Rasio", Icons.Outlined.PhoneAndroid),
    )

    val BUNDLED_LUTS = listOf(
        BundledLut("teal-orange", "Teal & Orange", "teal-orange.cube", Color(0xFF2E8B92), ColorGrade(temperature = 0.14f, tint = -0.10f, contrast = 0.16f, shadows = -0.06f, highlights = 0.05f, lutId = "teal-orange")),
        BundledLut("kodak-hangat", "Kodak Hangat", "kodak-hangat.cube", Color(0xFFE5A158), ColorGrade(temperature = 0.30f, saturation = 0.10f, contrast = 0.08f, lutId = "kodak-hangat")),
        BundledLut("fuji-cerah", "Fuji Cerah", "fuji-cerah.cube", Color(0xFF7BC8B0), ColorGrade(saturation = 0.16f, brightness = 0.06f, contrast = 0.05f, lutId = "fuji-cerah")),
        BundledLut("noir-kontras", "Noir Kontras", "noir-kontras.cube", Color(0xFF6B7280), ColorGrade(saturation = -1.0f, contrast = 0.30f, blacks = -0.08f, whites = 0.08f, lutId = "noir-kontras")),
        BundledLut("moody-gelap", "Moody Gelap", "moody-gelap.cube", Color(0xFF334155), ColorGrade(brightness = -0.14f, contrast = 0.20f, saturation = -0.10f, lutId = "moody-gelap")),
        BundledLut("golden-hour", "Golden Hour", "golden-hour.cube", Color(0xFFF59E0B), ColorGrade(temperature = 0.36f, highlights = 0.10f, saturation = 0.12f, lutId = "golden-hour")),
        BundledLut("pastel-vlog", "Pastel Vlog", "pastel-vlog.cube", Color(0xFFF3C6D3), ColorGrade(saturation = -0.10f, contrast = -0.08f, brightness = 0.08f, temperature = 0.06f, lutId = "pastel-vlog")),
        BundledLut("cyber-neon", "Cyber Neon", "cyber-neon.cube", Color(0xFF06B6D4), ColorGrade(temperature = -0.22f, tint = 0.18f, saturation = 0.28f, contrast = 0.18f, lutId = "cyber-neon")),
        BundledLut("dokumenter-natural", "Dokumenter Natural", "dokumenter-natural.cube", Color(0xFF94A3B8), ColorGrade(saturation = -0.04f, contrast = 0.05f, lutId = "dokumenter-natural")),
        BundledLut("vintage-90an", "Vintage 90an", "vintage-90an.cube", Color(0xFFD97757), ColorGrade(temperature = 0.20f, saturation = 0.06f, contrast = -0.04f, shadows = 0.08f, lutId = "vintage-90an")),
        BundledLut("komersial-bersih", "Komersial Bersih", "komersial-bersih.cube", Color(0xFFBAE6FD), ColorGrade(contrast = 0.10f, saturation = 0.04f, brightness = 0.05f, lutId = "komersial-bersih")),
        BundledLut("bleach-bypass", "Bleach Bypass", "bleach-bypass.cube", Color(0xFF64748B), ColorGrade(saturation = -0.45f, contrast = 0.26f, highlights = 0.06f, lutId = "bleach-bypass")),
    )

    val COLOR_PRESETS = listOf(
        ColorPreset("neutral", "Netral", ColorGrade.Neutral),
        ColorPreset("film-hangat", "Film Hangat", ColorGrade(temperature = 0.28f, saturation = 0.08f, contrast = 0.06f, highlights = -0.04f)),
        ColorPreset("neon-malam", "Neon Malam", ColorGrade(temperature = -0.18f, tint = 0.12f, saturation = 0.22f, contrast = 0.16f)),
        ColorPreset("hitam-putih", "Hitam Putih Kontras", ColorGrade(saturation = -1f, contrast = 0.28f, blacks = -0.08f, whites = 0.08f)),
        ColorPreset("pastel", "Pastel Lembut", ColorGrade(saturation = -0.12f, contrast = -0.08f, brightness = 0.08f, temperature = 0.06f)),
        ColorPreset("retro-vhs", "Retro VHS", ColorGrade(saturation = 0.16f, contrast = 0.1f, temperature = 0.1f, tint = -0.08f, shadows = 0.06f)),
        ColorPreset("teal-orange", "Sinematik Teal-Orange", ColorGrade(temperature = 0.12f, tint = -0.1f, contrast = 0.14f, shadows = -0.06f, highlights = 0.04f)),
        ColorPreset("kodak-hangat", "Kodak Hangat", ColorGrade(temperature = 0.32f, saturation = 0.1f, contrast = 0.08f)),
        ColorPreset("fuji-cerah", "Fuji Cerah", ColorGrade(saturation = 0.14f, brightness = 0.06f, contrast = 0.04f)),
        ColorPreset("moody-gelap", "Moody Gelap", ColorGrade(brightness = -0.12f, contrast = 0.18f, saturation = -0.08f)),
        ColorPreset("golden-hour", "Golden Hour", ColorGrade(temperature = 0.36f, highlights = 0.08f, saturation = 0.1f)),
        ColorPreset("cyber-neon", "Cyber Neon", ColorGrade(temperature = -0.22f, tint = 0.16f, saturation = 0.28f, contrast = 0.18f)),
        ColorPreset("dokumenter", "Dokumenter Natural", ColorGrade(saturation = -0.04f, contrast = 0.04f)),
        ColorPreset("vintage-90", "Vintage 90an", ColorGrade(temperature = 0.18f, saturation = 0.06f, contrast = -0.04f, shadows = 0.08f)),
        ColorPreset("komersial", "Komersial Bersih", ColorGrade(contrast = 0.1f, saturation = 0.04f, brightness = 0.04f)),
        ColorPreset("bleach", "Bleach Bypass", ColorGrade(saturation = -0.42f, contrast = 0.26f, highlights = 0.06f)),
    )

    val EFFECT_DEFS = listOf(
        EffectDef("blur", "Blur", 0.45f),
        EffectDef("sharpen", "Tajam", 0.55f),
        EffectDef("glow", "Kilau", 0.60f),
        EffectDef("vignette", "Vignette", 0.50f),
        EffectDef("grain", "Butiran Film", 0.40f),
        EffectDef("noise", "Noise", 0.30f),
        EffectDef("glitch", "Glitch", 0.35f),
        EffectDef("chromatic", "Aberasi RGB", 0.40f),
        EffectDef("pixelate", "Pikselasi", 0.35f),
        EffectDef("distort", "Distorsi", 0.30f),
        EffectDef("lightLeak", "Bocoran Cahaya", 0.45f),
        EffectDef("dropShadow", "Bayangan", 0.55f),
        EffectDef("color", "Peningkatan Warna", 0.40f),
        EffectDef("beauty", "Halus Kulit", 0.35f),
        EffectDef("motionBlur", "Gerakan Samar", 0.45f),
    )

    val EFFECT_PRESETS = listOf(
        EffectPresetDef("clean-sharpen", "Tajam Bersih", listOf(StackedEffect("fx_1", "sharpen", true, 0.55f))),
        EffectPresetDef("film", "Film + Vignette", listOf(StackedEffect("fx_2", "grain", true, 0.40f), StackedEffect("fx_3", "vignette", true, 0.50f))),
        EffectPresetDef("dream-glow", "Kilau Mimpi", listOf(StackedEffect("fx_4", "glow", true, 0.62f), StackedEffect("fx_5", "lightLeak", true, 0.32f))),
    )

    val TRANSITION_DEFS = listOf(
        TransitionDef("none", "Tanpa"),
        TransitionDef("fade", "Pudar"),
        TransitionDef("dissolve", "Dissolve"),
        TransitionDef("cross-dissolve", "Cross Dissolve"),
        TransitionDef("wipe", "Wipe"),
        TransitionDef("slide", "Geser Kiri"),
        TransitionDef("slide-right", "Geser Kanan"),
        TransitionDef("slide-up", "Geser Atas"),
        TransitionDef("slide-down", "Geser Bawah"),
        TransitionDef("zoom", "Zoom Masuk"),
        TransitionDef("zoom-out", "Zoom Keluar"),
        TransitionDef("blur", "Blur"),
        TransitionDef("spin", "Putar"),
        TransitionDef("flash", "Kilat"),
        TransitionDef("blur-slide", "Geser Blur"),
        TransitionDef("glitch", "Glitch"),
        TransitionDef("push", "Dorong"),
        TransitionDef("curtain", "Tirai"),
        TransitionDef("circle", "Lingkaran"),
        TransitionDef("diagonal", "Diagonal"),
        TransitionDef("film-burn", "Film Burn"),
        TransitionDef("fade-black", "Pudar Hitam"),
    )

    val SPEED_CURVE_PRESETS = listOf(
        SpeedCurvePreset("normal", "Normal", listOf(SpeedCurvePoint(0f, 1f), SpeedCurvePoint(1f, 1f))),
        SpeedCurvePreset("montase", "Montase", listOf(SpeedCurvePoint(0f, 1f), SpeedCurvePoint(0.25f, 2.4f), SpeedCurvePoint(0.5f, 0.7f), SpeedCurvePoint(0.75f, 2.2f), SpeedCurvePoint(1f, 1f))),
        SpeedCurvePreset("hero", "Hero", listOf(SpeedCurvePoint(0f, 1.6f), SpeedCurvePoint(0.35f, 0.45f), SpeedCurvePoint(0.7f, 0.55f), SpeedCurvePoint(1f, 1.2f))),
        SpeedCurvePreset("bullet", "Bullet", listOf(SpeedCurvePoint(0f, 2.8f), SpeedCurvePoint(0.4f, 0.3f), SpeedCurvePoint(0.62f, 0.28f), SpeedCurvePoint(1f, 2.4f))),
        SpeedCurvePreset("jump-cut", "Jump Cut", listOf(SpeedCurvePoint(0f, 1f), SpeedCurvePoint(0.2f, 3.2f), SpeedCurvePoint(0.28f, 1f), SpeedCurvePoint(0.55f, 3.4f), SpeedCurvePoint(0.64f, 1f), SpeedCurvePoint(1f, 1.2f))),
        SpeedCurvePreset("flash-in", "Flash In", listOf(SpeedCurvePoint(0f, 3.6f), SpeedCurvePoint(0.18f, 1.4f), SpeedCurvePoint(1f, 1f))),
        SpeedCurvePreset("flash-out", "Flash Out", listOf(SpeedCurvePoint(0f, 1f), SpeedCurvePoint(0.78f, 1.3f), SpeedCurvePoint(1f, 3.8f))),
    )

    val STICKERS = listOf(
        StickerDef("panah", "Panah", "➤"),
        StickerDef("lencana", "Lencana", "●"),
        StickerDef("lower-third", "Judul Bawah", "▬"),
        StickerDef("bingkai-rec", "Bingkai REC", "▣"),
        StickerDef("lingkaran", "Lingkaran", "○"),
        StickerDef("kotak", "Kotak", "□"),
        StickerDef("gelembung", "Gelembung", "◌"),
        StickerDef("bintang", "Bintang", "★"),
        StickerDef("kilau", "Kilau", "✦"),
        StickerDef("panah-kiri", "Panah Kiri", "⬅"),
        StickerDef("centang", "Centang", "✓"),
        StickerDef("hati", "Hati", "♥"),
        StickerDef("lokasi", "Lokasi", "⌖"),
        StickerDef("jam", "Jam", "◷"),
        StickerDef("subscribe", "Subscribe", "▶"),
        StickerDef("follow", "Follow", "+"),
        StickerDef("like", "Suka", "👍"),
        StickerDef("share", "Bagikan", "↗"),
        StickerDef("callout", "Kotak Info", "!"),
        StickerDef("pita", "Pita", "▬"),
        StickerDef("label-harga", "Label Harga", "Rp"),
        StickerDef("nomor", "Nomor", "1"),
        StickerDef("garis-bawah", "Garis Bawah", "_"),
        StickerDef("watermark-off", "Tanpa Watermark", "○"),
    )

    val FONT_CATALOG = listOf(
        FontDef("plus-jakarta-sans", "Plus Jakarta", "PlusJakartaSans.ttf"),
        FontDef("inter", "Inter", "Inter.ttf"),
        FontDef("montserrat", "Montserrat", "Montserrat.ttf"),
        FontDef("poppins", "Poppins", "Poppins-Regular.ttf"),
        FontDef("oswald", "Oswald", "Oswald.ttf"),
        FontDef("bebas-neue", "Bebas Neue", "BebasNeue-Regular.ttf"),
        FontDef("bangers", "Bangers", "Bangers-Regular.ttf"),
        FontDef("pacifico", "Pacifico", "Pacifico-Regular.ttf"),
        FontDef("playfair", "Playfair", "PlayfairDisplay.ttf"),
        FontDef("roboto-mono", "Roboto Mono", "RobotoMono.ttf"),
    )

    val TEXT_TEMPLATES = listOf(
        TextTemplateDef("judul-tebal", "Judul Tebal", "JUDUL UTAMA", 0xFFFFFFFF, 0xCC0A0A0D, 30f, "bebas-neue"),
        TextTemplateDef("sorotan-cyan", "Sorotan Cyan", "HIGHLIGHT", 0xFF041016, 0xFF06B6D4, 24f, "montserrat"),
        TextTemplateDef("sinematik", "Sinematik", "Sebuah Cerita", 0xFFF4F7FB, 0x00000000, 26f, "playfair"),
        TextTemplateDef("promo-kuning", "Promo Kuning", "DISKON 50%", 0xFF0A0A0D, 0xFFFFD180, 28f, "bangers"),
        TextTemplateDef("minimal", "Minimal", "Catatan harian", 0xFFF4F7FB, 0x88121218, 20f, "plus-jakarta-sans"),
        TextTemplateDef("kode", "Monospace", "REC • 00:00", 0xFF67E8F9, 0xAA0A0A0D, 18f, "roboto-mono"),
    )

    val TEXT_ANIMATIONS = listOf(
        "pudar-halus" to "Pudar Halus",
        "zoom-masuk" to "Zoom Masuk",
        "geser-naik" to "Geser Naik",
        "pantul" to "Pantul",
        "ketik" to "Ketik",
        "kilau" to "Kilau",
        "gelombang" to "Gelombang",
    )

    val VOICE_FX = listOf(
        "normal" to "Normal",
        "jernih" to "Jernih",
        "hangat" to "Hangat",
        "radio" to "Radio",
        "studio" to "Studio",
        "dalam" to "Bass Dalam",
    )

    val RATIO_PRESETS = listOf(
        RatioPreset("source", "Asli", 1080, 1920),
        RatioPreset("9:16", "9:16", 1080, 1920),
        RatioPreset("16:9", "16:9", 1920, 1080),
        RatioPreset("1:1", "1:1", 1080, 1080),
        RatioPreset("4:3", "4:3", 1440, 1080),
        RatioPreset("3:4", "3:4", 1080, 1440),
        RatioPreset("4:5", "4:5", 1080, 1350),
        RatioPreset("21:9", "21:9", 1920, 823),
    )

    val SOCIAL_PRESETS = listOf(
        SocialExportPreset("youtube", "YouTube", 1920, 1080, 30, 12_000_000, "16:9"),
        SocialExportPreset("youtube-shorts", "YouTube Shorts", 1080, 1920, 30, 10_000_000, "9:16"),
        SocialExportPreset("tiktok", "TikTok", 1080, 1920, 30, 8_000_000, "9:16"),
        SocialExportPreset("instagram-reels", "Instagram Reels", 1080, 1920, 30, 8_000_000, "9:16"),
        SocialExportPreset("instagram-feed", "Instagram Feed", 1080, 1350, 30, 8_000_000, "4:5"),
    )

    val TEMPLATE_CATEGORIES = listOf(
        "Semua",
        "Reels / TikTok",
        "Vlog",
        "Sinematik",
        "Intro / Outro",
        "Slide Foto",
        "Promosi",
        "Beat-Sync Musik",
        "Edukasi / Tutorial",
    )

    private fun presetGrade(id: String): ColorGrade =
        COLOR_PRESETS.firstOrNull { it.id == id }?.grade ?: ColorGrade.Neutral

    val OFFLINE_TEMPLATES = listOf(
        OfflineTemplate("reels-cepat", "Reels Cepat", "Reels / TikTok", "9:16", 1080, 1920, listOf(TemplateSlot(2000, "montase"), TemplateSlot(2000, "montase"), TemplateSlot(2000, "montase"), TemplateSlot(2000, "montase")), "wipe", 350, presetGrade("film-hangat"), listOf(TemplateText("Hari ini", 0, 2000, "zoom-masuk", 0.18f), TemplateText("Ikuti ceritanya", 6000, 2000, "geser-naik", 0.78f)), 0xFFF4C27A),
        OfflineTemplate("tiktok-beat", "Ketukan Vertikal", "Reels / TikTok", "9:16", 1080, 1920, listOf(TemplateSlot(1500, "jump-cut"), TemplateSlot(1500, "jump-cut"), TemplateSlot(1500, "jump-cut"), TemplateSlot(1500, "jump-cut"), TemplateSlot(1500, "jump-cut")), "slide", 300, presetGrade("neon-malam"), listOf(TemplateText("GAS", 0, 1500, "pantul", 0.42f)), 0xFF7CDBD5),
        OfflineTemplate("reels-cerita", "Cerita 15 Detik", "Reels / TikTok", "9:16", 1080, 1920, listOf(TemplateSlot(3000), TemplateSlot(3000), TemplateSlot(3000), TemplateSlot(3000), TemplateSlot(3000)), "wipe", 400, presetGrade("pastel"), listOf(TemplateText("Cerita singkat", 0, 2400, "ketik", 0.16f), TemplateText("Tonton sampai habis", 12000, 2400, "pudar-halus", 0.80f)), 0xFFF7D6C4),
        OfflineTemplate("vlog-pagi", "Vlog Pagi", "Vlog", "16:9", 1920, 1080, listOf(TemplateSlot(4000), TemplateSlot(4000), TemplateSlot(4000)), "dissolve", 500, presetGrade("pastel"), listOf(TemplateText("Catatan pagi", 400, 3000, "pudar-halus", 0.16f), TemplateText("Pelan saja", 8000, 3000, "ketik", 0.80f)), 0xFFF7D6C4),
        OfflineTemplate("vlog-jalan", "Jalan Santai", "Vlog", "16:9", 1920, 1080, listOf(TemplateSlot(3500), TemplateSlot(3500), TemplateSlot(3500), TemplateSlot(3500)), "fade", 450, presetGrade("film-hangat"), listOf(TemplateText("Di perjalanan", 0, 3000, "geser-naik", 0.20f)), 0xFFE8B86D),
        OfflineTemplate("vlog-harian", "Sehari Penuh", "Vlog", "16:9", 1920, 1080, listOf(TemplateSlot(3000), TemplateSlot(3000), TemplateSlot(3000), TemplateSlot(3000), TemplateSlot(3000)), "dissolve", 450, presetGrade("film-hangat"), listOf(TemplateText("Satu hari", 200, 2600, "pudar-halus", 0.18f)), 0xFFE8B86D),
        OfflineTemplate("sine-malam", "Malam Sinematik", "Sinematik", "16:9", 1920, 1080, listOf(TemplateSlot(5000, "hero"), TemplateSlot(5000, "hero"), TemplateSlot(5000, "hero")), "fade", 700, presetGrade("teal-orange"), listOf(TemplateText("Sebuah malam", 800, 3500, "pudar-halus", 0.72f)), 0xFF3E7C78),
        OfflineTemplate("sine-lebar", "Bingkai Lebar", "Sinematik", "16:9", 1920, 1080, listOf(TemplateSlot(6000), TemplateSlot(6000)), "dissolve", 800, presetGrade("hitam-putih"), listOf(TemplateText("Diam sejenak", 1000, 4000, "kilau", 0.50f)), 0xFFD9D9D9),
        OfflineTemplate("sine-hujan", "Hujan Kota", "Sinematik", "16:9", 1920, 1080, listOf(TemplateSlot(4500, "hero"), TemplateSlot(4500, "hero"), TemplateSlot(4500, "hero")), "fade", 650, presetGrade("teal-orange"), listOf(TemplateText("Setelah hujan", 600, 3200, "gelombang", 0.70f)), 0xFF3E7C78),
        OfflineTemplate("intro-logo", "Intro Singkat", "Intro / Outro", "16:9", 1920, 1080, listOf(TemplateSlot(2500, "flash-in"), TemplateSlot(2500, "flash-in")), "zoom", 350, presetGrade("neon-malam"), listOf(TemplateText("DANTE CUT", 0, 2200, "zoom-masuk", 0.42f)), 0xFF7CDBD5),
        OfflineTemplate("outro-terima", "Outro Terima Kasih", "Intro / Outro", "1:1", 1080, 1080, listOf(TemplateSlot(3000, "flash-out"), TemplateSlot(3000, "flash-out")), "fade", 500, presetGrade("pastel"), listOf(TemplateText("Terima kasih", 400, 2400, "gelombang", 0.46f), TemplateText("Sampai jumpa", 3200, 2400, "pudar-halus", 0.62f)), 0xFFF3C6D3),
        OfflineTemplate("intro-channel", "Pembuka Kanal", "Intro / Outro", "16:9", 1920, 1080, listOf(TemplateSlot(2000, "flash-in"), TemplateSlot(2000), TemplateSlot(2000)), "zoom", 350, presetGrade("neon-malam"), listOf(TemplateText("Selamat datang", 0, 1800, "zoom-masuk", 0.40f)), 0xFF7CDBD5),
        OfflineTemplate("slide-kenangan", "Slide Kenangan", "Slide Foto", "1:1", 1080, 1080, listOf(TemplateSlot(2500), TemplateSlot(2500), TemplateSlot(2500), TemplateSlot(2500)), "dissolve", 500, presetGrade("film-hangat"), listOf(TemplateText("Kenangan kita", 0, 2200, "pudar-halus", 0.82f)), 0xFFE7C59A),
        OfflineTemplate("slide-produk", "Slide Produk", "Slide Foto", "9:16", 1080, 1920, listOf(TemplateSlot(2000), TemplateSlot(2000), TemplateSlot(2000)), "push", 400, presetGrade("pastel"), listOf(TemplateText("Lihat detailnya", 200, 1800, "geser-naik", 0.14f)), 0xFFC9E4DE),
        OfflineTemplate("slide-acara", "Slide Acara", "Slide Foto", "16:9", 1920, 1080, listOf(TemplateSlot(2200), TemplateSlot(2200), TemplateSlot(2200), TemplateSlot(2200)), "dissolve", 450, presetGrade("pastel"), listOf(TemplateText("Momen acara", 0, 2000, "pudar-halus", 0.80f)), 0xFFF3C6D3),
        OfflineTemplate("promo-kilat", "Promo Kilat", "Promosi", "9:16", 1080, 1920, listOf(TemplateSlot(1800, "bullet"), TemplateSlot(1800, "bullet"), TemplateSlot(1800, "bullet"), TemplateSlot(1800, "bullet")), "wipe", 300, presetGrade("retro-vhs"), listOf(TemplateText("PROMO HARI INI", 0, 1600, "pantul", 0.20f), TemplateText("Pesan sekarang", 5400, 1600, "zoom-masuk", 0.76f)), 0xFFF0A36B),
        OfflineTemplate("promo-toko", "Promo Toko", "Promosi", "16:9", 1920, 1080, listOf(TemplateSlot(3000), TemplateSlot(3000), TemplateSlot(3000)), "slide", 400, presetGrade("teal-orange"), listOf(TemplateText("Baru datang", 300, 2400, "ketik", 0.18f)), 0xFFD9844A),
        OfflineTemplate("promo-menu", "Menu Spesial", "Promosi", "1:1", 1080, 1080, listOf(TemplateSlot(2400), TemplateSlot(2400), TemplateSlot(2400)), "wipe", 350, presetGrade("film-hangat"), listOf(TemplateText("Coba hari ini", 200, 2000, "pantul", 0.22f)), 0xFFF0A36B),
        OfflineTemplate("beat-drop", "Drop Ketukan", "Beat-Sync Musik", "9:16", 1080, 1920, listOf(TemplateSlot(1000, "jump-cut"), TemplateSlot(1000, "jump-cut"), TemplateSlot(1000, "jump-cut"), TemplateSlot(1000, "jump-cut"), TemplateSlot(1000, "jump-cut"), TemplateSlot(1000, "jump-cut")), "wipe", 220, presetGrade("neon-malam"), listOf(TemplateText("DROP", 2000, 1000, "pantul", 0.42f)), 0xFF7CDBD5),
        OfflineTemplate("beat-jalan", "Langkah Musik", "Beat-Sync Musik", "16:9", 1920, 1080, listOf(TemplateSlot(1250, "montase"), TemplateSlot(1250, "montase"), TemplateSlot(1250, "montase"), TemplateSlot(1250, "montase"), TemplateSlot(1250, "montase"), TemplateSlot(1250, "montase")), "slide", 260, presetGrade("retro-vhs"), listOf(TemplateText("Ikuti irama", 0, 1200, "zoom-masuk", 0.20f)), 0xFFF0A36B),
        OfflineTemplate("beat-malam", "Malam Berirama", "Beat-Sync Musik", "9:16", 1080, 1920, listOf(TemplateSlot(1500, "montase"), TemplateSlot(1500, "montase"), TemplateSlot(1500, "montase"), TemplateSlot(1500, "montase")), "push", 300, presetGrade("neon-malam"), listOf(TemplateText("Malam ini", 0, 1400, "kilau", 0.18f)), 0xFF7CDBD5),
        OfflineTemplate("edu-langkah", "3 Langkah Cepat", "Edukasi / Tutorial", "9:16", 1080, 1920, listOf(TemplateSlot(3000), TemplateSlot(3000), TemplateSlot(3000)), "slide", 380, presetGrade("komersial"), listOf(TemplateText("Langkah 1", 200, 2600, "geser-naik", 0.16f), TemplateText("Langkah 2", 3200, 2600, "geser-naik", 0.16f), TemplateText("Langkah 3", 6200, 2600, "geser-naik", 0.16f)), 0xFF06B6D4),
        OfflineTemplate("edu-tips", "Tips Harian", "Edukasi / Tutorial", "1:1", 1080, 1080, listOf(TemplateSlot(3500), TemplateSlot(3500)), "fade", 400, presetGrade("dokumenter"), listOf(TemplateText("Tips Singkat", 200, 3000, "pudar-halus", 0.18f)), 0xFF67E8F9),
        OfflineTemplate("edu-ringkas", "Ringkasan Materi", "Edukasi / Tutorial", "16:9", 1920, 1080, listOf(TemplateSlot(4000), TemplateSlot(4000), TemplateSlot(4000)), "dissolve", 450, presetGrade("komersial"), listOf(TemplateText("Ringkasan", 300, 3200, "ketik", 0.16f)), 0xFF06B6D4),
    )
}
