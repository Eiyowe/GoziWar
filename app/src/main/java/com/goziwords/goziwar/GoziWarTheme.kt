package com.goziwords.goziwar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Immutable
data class GoziWarColors(
    val bgBase: Color,
    val bgRaised: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val signal: Color,
    val signalSoft: Color,
    val onSignal: Color,
    val mint: Color,
    val mintSoft: Color,
    val onMint: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val onDanger: Color
)

fun buildGoziWarColors(): GoziWarColors = GoziWarColors(
    bgBase = Color(0xFF070B18),
    bgRaised = Color(0xFF121A33),
    surface = Color(0xEE0E1428),
    surfaceElevated = Color(0xF5151E3B),
    textPrimary = Color(0xFFF0F9FF),
    textSecondary = Color(0xFF94A3C8),
    textTertiary = Color(0xFF607099),
    borderSubtle = Color(0xFF2B3A66),
    borderStrong = Color(0xFF47649E),
    signal = Color(0xFF22D3EE),
    signalSoft = Color(0x2A22D3EE),
    onSignal = Color(0xFF04141F),
    mint = Color(0xFF34D399),
    mintSoft = Color(0x2634D399),
    onMint = Color(0xFF041C13),
    warning = Color(0xFFFACC15),
    warningSoft = Color(0x28FACC15),
    danger = Color(0xFFF43F5E),
    onDanger = Color.White
)

val LocalGoziWarColors = compositionLocalOf { buildGoziWarColors() }

@Composable
fun GoziWarBackdropLayer(modifier: Modifier = Modifier) {
    val c = LocalGoziWarColors.current
    Box(modifier = modifier.background(c.bgBase)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width.coerceAtLeast(1f)
            val h = size.height.coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF22D3EE).copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.82f, h * 0.16f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.82f, h * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF6366F1).copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.16f, h * 0.52f),
                    radius = w * 0.88f
                ),
                radius = w * 0.88f,
                center = Offset(w * 0.16f, h * 0.52f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFA855F7).copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.76f, h * 0.86f),
                    radius = w * 0.86f
                ),
                radius = w * 0.86f,
                center = Offset(w * 0.76f, h * 0.86f)
            )
        }
    }
}

@Composable
fun GoziWarIconChevronLeft(modifier: Modifier = Modifier.size(16.dp), tint: Color) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.64f, h * 0.22f)
            lineTo(w * 0.34f, h * 0.50f)
            lineTo(w * 0.64f, h * 0.78f)
        }
        drawPath(path, color = tint, style = Stroke(width = w * 0.125f, cap = StrokeCap.Square, join = StrokeJoin.Miter))
    }
}
