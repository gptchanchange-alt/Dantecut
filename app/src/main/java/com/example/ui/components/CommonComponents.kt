package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ColorGrade
import com.example.model.SpeedCurvePoint
import com.example.ui.theme.DanteAccent
import com.example.ui.theme.DanteAccentText
import com.example.ui.theme.DanteLine
import com.example.ui.theme.DanteMuted
import com.example.ui.theme.DantePanel
import com.example.ui.theme.DantePanelAlt
import com.example.ui.theme.DanteText
import kotlin.math.exp

@Composable
fun StudioPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) DanteAccent else DantePanelAlt,
        border = BorderStroke(1.dp, if (selected) DanteAccent else DanteLine),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) DanteAccentText else DanteText,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                color = if (selected) DanteAccentText else DanteText,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun StudioSectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DantePanel,
        border = BorderStroke(1.dp, DanteLine),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall)
                }
            }
            content()
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    displayText: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = DanteText, fontWeight = FontWeight.SemiBold)
            Text(displayText, style = MaterialTheme.typography.labelSmall, color = DanteAccent)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = DanteAccent,
                activeTrackColor = DanteAccent,
                inactiveTrackColor = DanteLine,
            ),
            modifier = Modifier.height(36.dp),
        )
    }
}

@Composable
fun ActionChipTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    tint: Color = DanteAccent,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) DanteAccent.copy(alpha = 0.22f) else DantePanelAlt,
        border = BorderStroke(1.dp, if (selected) DanteAccent else DanteLine),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 56.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) DanteAccent else tint,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) DanteAccent else DanteText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ColorScopeHistogram(
    grade: ColorGrade,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .background(Color(0xFF07080B), RoundedCornerShape(14.dp))
            .padding(10.dp),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            // Grid lines
            for (i in 1..3) {
                val x = w * (i / 4f)
                drawLine(Color(0xFF1F242D), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            }
            for (i in 1..2) {
                val y = h * (i / 3f)
                drawLine(Color(0xFF1F242D), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }

            fun drawCurve(color: Color, centerShift: Float, spread: Float) {
                val path = Path()
                val steps = 36
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val dist = t - (0.5f + centerShift).coerceIn(0.15f, 0.85f)
                    val bell = exp(-(dist * dist) / (2f * spread * spread)).toFloat()
                    val x = w * t
                    val y = h - (h * 0.82f * bell).coerceIn(4f, h - 4f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = color.copy(alpha = 0.85f), style = Stroke(width = 2.5f))
            }

            val spread = (0.28f - grade.contrast * 0.10f).coerceIn(0.12f, 0.42f)
            val lumaShift = grade.brightness * 0.25f + (grade.highlights - grade.shadows) * 0.08f
            drawCurve(Color(0xFFFF6B6B), lumaShift + grade.temperature * 0.18f, spread)
            drawCurve(Color(0xFF4ADE80), lumaShift - grade.tint * 0.12f, spread * 1.04f)
            drawCurve(Color(0xFF38BDF8), lumaShift - grade.temperature * 0.18f, spread * 0.96f)
        }
        Text(
            text = "Scope RGB",
            style = MaterialTheme.typography.labelSmall,
            color = DanteMuted,
            modifier = Modifier.align(Alignment.TopStart),
        )
    }
}

@Composable
fun SpeedCurveGraph(
    points: List<SpeedCurvePoint>,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .background(Color(0xFF07080B), RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val baseY = h * (1f - (1f - 0.25f) / 3.75f)
            drawLine(DanteLine, Offset(0f, baseY), Offset(w, baseY), strokeWidth = 1.5f)
            val pts = points.ifEmpty { listOf(SpeedCurvePoint(0f, 1f), SpeedCurvePoint(1f, 1f)) }
            val path = Path()
            val fillPath = Path()
            pts.forEachIndexed { idx, p ->
                val x = p.t.coerceIn(0f, 1f) * w
                val y = h * (1f - ((p.speed.coerceIn(0.25f, 4f) - 0.25f) / 3.75f))
                if (idx == 0) {
                    path.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    path.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h)
            fillPath.close()
            drawPath(
                fillPath,
                brush = Brush.verticalGradient(listOf(DanteAccent.copy(alpha = 0.28f), Color.Transparent)),
            )
            drawPath(path, color = DanteAccent, style = Stroke(width = 3f))
            pts.forEach { p ->
                val x = p.t.coerceIn(0f, 1f) * w
                val y = h * (1f - ((p.speed.coerceIn(0.25f, 4f) - 0.25f) / 3.75f))
                drawCircle(DanteAccent, radius = 5.dp.toPx(), center = Offset(x, y))
                drawCircle(DantePanel, radius = 2.5.dp.toPx(), center = Offset(x, y))
            }
        }
        Spacer(Modifier)
    }
}
