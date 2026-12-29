package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val DanteDisplayFont: FontFamily = FontFamily.SansSerif
val DanteBodyFont: FontFamily = FontFamily.SansSerif
val DanteMonoFont: FontFamily = FontFamily.Monospace

val DanteTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = DanteDisplayFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        color = DanteText,
    ),
    headlineMedium = TextStyle(
        fontFamily = DanteDisplayFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = DanteText,
    ),
    titleLarge = TextStyle(
        fontFamily = DanteDisplayFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = DanteText,
    ),
    titleMedium = TextStyle(
        fontFamily = DanteBodyFont,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = DanteText,
    ),
    bodyMedium = TextStyle(
        fontFamily = DanteBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = DanteText,
    ),
    bodySmall = TextStyle(
        fontFamily = DanteBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = DanteMuted,
    ),
    labelLarge = TextStyle(
        fontFamily = DanteBodyFont,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = DanteText,
    ),
    labelMedium = TextStyle(
        fontFamily = DanteBodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = DanteMuted,
    ),
    labelSmall = TextStyle(
        fontFamily = DanteMonoFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        color = DanteMuted,
    ),
)
