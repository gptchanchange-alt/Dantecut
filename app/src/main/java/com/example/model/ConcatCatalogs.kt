package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Palette

data class ShapeDef(
    val kind: String,
    val name: String,
    val glyph: String,
)

data class GradientPreset(
    val id: String,
    val name: String,
    val color1: Long,
    val color2: Long,
)

object ConcatCatalogs {
    // 25+ Voice / Audio Effects inspired by Concat
    val VOICE_FX_25 = listOf(
        "normal" to "Normal",
        "jernih" to "Jernih",
        "hangat" to "Hangat",
        "studio" to "Studio",
        "podcast" to "Podcast",
        "radio" to "Radio",
        "telepon" to "Telepon",
        "megafon" to "Megafon",
        "robot" to "Robot",
        "chipmunk" to "Chipmunk",
        "dalam" to "Bass Dalam",
        "monster" to "Monster",
        "alien" to "Alien",
        "bisik" to "Bisik",
        "gema" to "Gema",
        "stadion" to "Stadion",
        "ruang-besar" to "Ruang Besar",
        "hall" to "Hall",
        "konser" to "Konser",
        "lofi" to "Lo-Fi",
        "vinyl" to "Vinyl",
        "tape" to "Pita Retro",
        "chorus" to "Chorus",
        "flanger" to "Flanger",
        "tremolo" to "Tremolo",
    )

    val PHASE_ANIMATIONS = listOf(
        "none" to "Tanpa",
        "pudar-halus" to "Pudar Halus",
        "slide-left" to "Geser Kiri",
        "slide-right" to "Geser Kanan",
        "geser-naik" to "Geser Naik",
        "slide-down" to "Geser Turun",
        "zoom-masuk" to "Zoom Masuk",
        "zoom-out" to "Zoom Keluar",
        "pantul" to "Pantul",
        "drop" to "Jatuh",
        "rise" to "Muncul",
        "spin" to "Putar",
        "flip" to "Balik",
        "swing" to "Ayun",
        "squash" to "Pegas",
    )

    val LOOP_ANIMATIONS = listOf(
        "none" to "Tanpa",
        "pulse" to "Denyut",
        "heartbeat" to "Detak",
        "float" to "Melayang",
        "wiggle" to "Goyang",
        "sway" to "Ayun Halus",
        "jitter" to "Getar",
        "spin" to "Putar Terus",
        "flicker" to "Kedip",
        "breathe" to "Napas",
    )

    val MASK_SHAPES = listOf(
        "none" to "Tanpa",
        "circle" to "Lingkaran",
        "rounded" to "Sudut Bulat",
        "rectangle" to "Kotak",
        "diamond" to "Belah Ketupat",
        "linear" to "Linear",
        "mirror" to "Cermin",
        "heart" to "Hati",
    )

    val BLEND_MODES = listOf(
        "normal" to "Normal",
        "multiply" to "Multiply",
        "screen" to "Screen",
        "overlay" to "Overlay",
        "darken" to "Darken",
        "lighten" to "Lighten",
    )

    val CROP_RATIOS = listOf(
        "free" to "Bebas",
        "16:9" to "16:9",
        "9:16" to "9:16",
        "1:1" to "1:1",
        "4:5" to "4:5",
        "4:3" to "4:3",
        "3:4" to "3:4",
    )

    val SHAPE_DEFS = listOf(
        ShapeDef("circle", "Lingkaran", "●"),
        ShapeDef("rect", "Kotak", "■"),
        ShapeDef("pill", "Kapsul", "▬"),
        ShapeDef("rounded", "Bingkai", "▢"),
        ShapeDef("triangle", "Segitiga", "▲"),
        ShapeDef("diamond", "Ketupat", "◆"),
        ShapeDef("star", "Bintang", "★"),
        ShapeDef("heart", "Hati", "♥"),
        ShapeDef("arrow", "Panah", "➤"),
        ShapeDef("lower-third", "Lower-Third", "▤"),
    )

    val CANVAS_COLORS = listOf(
        0xFF000000L,
        0xFF0B0D12L,
        0xFF1E1E26L,
        0xFFFFFFFFL,
        0xFF06B6D4L,
        0xFF0A84FFL,
        0xFF30D158L,
        0xFFFFD60AL,
        0xFFFF9F0AL,
        0xFFFF375FL,
        0xFFBF5AF2L,
        0xFF64748BL,
    )

    val CANVAS_GRADIENTS = listOf(
        GradientPreset("ocean", "Samudra", 0xFF0B2538L, 0xFF06B6D4L),
        GradientPreset("sunset", "Senja", 0xFF2D1635L, 0xFFFF7A59L),
        GradientPreset("aurora", "Aurora", 0xFF0B2B26L, 0xFF38BDF8L),
        GradientPreset("violet", "Violet", 0xFF1E1B4BL, 0xFFA855F7L),
        GradientPreset("amber", "Emas", 0xFF271807L, 0xFFF59E0BL),
        GradientPreset("rose", "Mawar", 0xFF311022L, 0xFFF43F5EL),
        GradientPreset("slate", "Batu", 0xFF0F172AL, 0xFF334155L),
        GradientPreset("forest", "Hutan", 0xFF052E16L, 0xFF10B981L),
    )

    val EXPORT_RESOLUTIONS = listOf(
        "720p" to 720,
        "1080p" to 1080,
        "2K" to 1440,
        "4K" to 2160,
    )

    val EXPORT_FPS_OPTIONS = listOf(24, 30, 60)

    val EXTRA_DOCK_ITEMS = listOf(
        DockCategoryItem(DockCategoryId.BACKGROUND, "Latar", Icons.Outlined.Palette),
        DockCategoryItem(DockCategoryId.KEYFRAME, "Keyframe", Icons.Outlined.Diamond),
        DockCategoryItem(DockCategoryId.COVER, "Sampul", Icons.Outlined.Image),
        DockCategoryItem(DockCategoryId.EFFECTS, "Efek", Icons.Outlined.AutoAwesome),
    )

    fun resolutionDimsForAspect(shortSide: Int, aspectId: String): Pair<Int, Int> {
        val ratio = when (aspectId) {
            "16:9" -> 16f / 9f
            "1:1" -> 1f
            "4:3" -> 4f / 3f
            "3:4" -> 3f / 4f
            "4:5" -> 4f / 5f
            "21:9" -> 21f / 9f
            else -> 9f / 16f
        }
        return if (ratio >= 1f) {
            val h = (shortSide / 2) * 2
            val w = ((shortSide * ratio).toInt() / 2) * 2
            w to h
        } else {
            val w = (shortSide / 2) * 2
            val h = ((shortSide / ratio).toInt() / 2) * 2
            w to h
        }
    }
}
