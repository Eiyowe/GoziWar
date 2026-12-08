package com.goziwords.goziwar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ==================== Authentic 16-bit Pixel-Art UI Kit ==================== */

private val PX_OUTLINE = Color(0xFF050712)

@Composable
internal fun PixelText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 13.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    color: Color = LocalGoziWarColors.current.textPrimary,
    mono: Boolean = true,
    shadow: Boolean = true,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text = text,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            fontSize = fontSize,
            fontWeight = fontWeight,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            color = color,
            shadow = if (shadow) Shadow(Color(0xEE000000), Offset(2f, 2f), 0f) else null
        )
    )
}

@Composable
internal fun PixelPanel(
    modifier: Modifier = Modifier,
    fillColor: Color = Color(0xEE0E1428),
    borderColor: Color = Color(0xFF384D80),
    highlightColor: Color = Color(0x44FFFFFF),
    shadowColor: Color = Color(0x88000000),
    rivets: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier, propagateMinConstraints = true) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val p = (2f * density).coerceAtLeast(2f)
            val w = size.width
            val h = size.height
            if (w <= p * 4 || h <= p * 4) return@Canvas

            // Stepped outer dark outline (notched 1-unit corners)
            drawRect(PX_OUTLINE, Offset(p, 0f), Size(w - p * 2f, h))
            drawRect(PX_OUTLINE, Offset(0f, p), Size(w, h - p * 2f))

            // Border frame
            drawRect(borderColor, Offset(p, p), Size(w - p * 2f, h - p * 2f))

            // Main interior fill (opaque dark backing prevents borderColor bleed-through)
            drawRect(Color(0xFF0C1224), Offset(p * 2f, p * 2f), Size(w - p * 4f, h - p * 4f))
            drawRect(fillColor, Offset(p * 2f, p * 2f), Size(w - p * 4f, h - p * 4f))

            // Top & left pixel bevel highlight
            drawRect(highlightColor, Offset(p * 2f, p * 2f), Size(w - p * 4f, p))
            drawRect(highlightColor, Offset(p * 2f, p * 2f), Size(p, h - p * 4f))

            // Bottom & right pixel bevel shadow
            drawRect(shadowColor, Offset(p * 2f, h - p * 3f), Size(w - p * 4f, p))
            drawRect(shadowColor, Offset(w - p * 3f, p * 2f), Size(p, h - p * 4f))

            // Corner pixel rivets
            if (rivets && w > p * 12 && h > p * 12) {
                val rCol = borderColor.copy(alpha = 0.85f)
                drawRect(rCol, Offset(p * 3f, p * 3f), Size(p, p))
                drawRect(rCol, Offset(w - p * 4f, p * 3f), Size(p, p))
                drawRect(rCol, Offset(p * 3f, h - p * 4f), Size(p, p))
                drawRect(rCol, Offset(w - p * 4f, h - p * 4f), Size(p, p))
            }
        }
        Box(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
internal fun PixelButton(
    text: String,
    modifier: Modifier = Modifier,
    bgColor: Color = LocalGoziWarColors.current.signal,
    textColor: Color = LocalGoziWarColors.current.onSignal,
    borderColor: Color = PX_OUTLINE,
    enabled: Boolean = true,
    fontSize: TextUnit = 14.sp,
    verticalPadding: Dp = 11.dp,
    horizontalPadding: Dp = 14.dp,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val fill = if (enabled) bgColor else Color(0xFF252436)
    val fg = if (enabled) textColor else Color(0xFF71708A)

    Box(
        modifier = modifier.clickable(
            enabled = enabled,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val p = (2f * density).coerceAtLeast(2f)
            val w = size.width
            val h = size.height
            if (w <= p * 4 || h <= p * 4) return@Canvas

            // Stepped dark outer outline
            drawRect(borderColor, Offset(p, 0f), Size(w - p * 2f, h))
            drawRect(borderColor, Offset(0f, p), Size(w, h - p * 2f))

            // Main button face
            drawRect(fill, Offset(p, p), Size(w - p * 2f, h - p * 2f))

            // Top bright shine bar (arcade push-button look)
            drawRect(Color.White.copy(alpha = if (enabled) 0.30f else 0.08f), Offset(p * 2f, p), Size(w - p * 4f, p))
            drawRect(Color.White.copy(alpha = if (enabled) 0.14f else 0.04f), Offset(p, p * 2f), Size(p, h - p * 4f))

            // Bottom chunky 3D shadow lip
            drawRect(Color.Black.copy(alpha = 0.38f), Offset(p, h - p * 2.5f), Size(w - p * 2f, p * 1.5f))
        }
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) leadingIcon()
            PixelText(text = text, fontSize = fontSize, color = fg, shadow = enabled)
        }
    }
}

@Composable
internal fun PixelBadge(
    text: String,
    modifier: Modifier = Modifier,
    bgColor: Color = Color(0xEE0E1428),
    borderColor: Color = Color(0xFF384D80),
    textColor: Color = LocalGoziWarColors.current.textPrimary,
    fontSize: TextUnit = 11.sp,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Box(modifier = modifier, propagateMinConstraints = true) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val p = (1.5f * density).coerceAtLeast(1.5f)
            val w = size.width
            val h = size.height
            drawRect(PX_OUTLINE, Offset(p, 0f), Size(w - p * 2f, h))
            drawRect(PX_OUTLINE, Offset(0f, p), Size(w, h - p * 2f))
            drawRect(borderColor, Offset(p, p), Size(w - p * 2f, h - p * 2f))
            drawRect(Color(0xFF0C1224), Offset(p * 2f, p * 2f), Size(w - p * 4f, h - p * 4f))
            drawRect(bgColor, Offset(p * 2f, p * 2f), Size(w - p * 4f, h - p * 4f))
        }
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) leadingIcon()
            PixelText(text = text, fontSize = fontSize, color = textColor)
        }
    }
}

@Composable
internal fun PixelSegmentedBar(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = LocalGoziWarColors.current.signal,
    activeTextColor: Color = LocalGoziWarColors.current.onSignal
) {
    val c = LocalGoziWarColors.current
    Box(modifier = modifier.height(34.dp)) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val p = (2f * density).coerceAtLeast(2f)
            drawRect(PX_OUTLINE, Offset(p, 0f), Size(size.width - p * 2f, size.height))
            drawRect(PX_OUTLINE, Offset(0f, p), Size(size.width, size.height - p * 2f))
            drawRect(Color(0xFF2E406E), Offset(p, p), Size(size.width - p * 2f, size.height - p * 2f))
            drawRect(Color(0xEE0B1022), Offset(p * 2f, p * 2f), Size(size.width - p * 4f, size.height - p * 4f))
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            options.forEach { (key, label) ->
                val on = key == selectedKey
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (on) activeColor else Color.Transparent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(key) },
                    contentAlignment = Alignment.Center
                ) {
                    if (on) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val p = (1.5f * density).coerceAtLeast(1.5f)
                            drawRect(Color.White.copy(alpha = 0.28f), Offset.Zero, Size(size.width, p))
                            drawRect(Color.Black.copy(alpha = 0.35f), Offset(0f, size.height - p), Size(size.width, p))
                        }
                    }
                    PixelText(
                        text = label,
                        fontSize = 11.5.sp,
                        color = if (on) activeTextColor else c.textSecondary,
                        maxLines = 1,
                        shadow = on
                    )
                }
            }
        }
    }
}

@Composable
internal fun PixelProgressBar(
    ratio: Float,
    fillColor: Color,
    modifier: Modifier = Modifier,
    bgColor: Color = Color(0xFF100F1B),
    borderColor: Color = Color(0xFF474569),
    phaseTicks: List<Float> = emptyList()
) {
    val clamped = ratio.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val p = (1.5f * density).coerceAtLeast(1.5f)
        val w = size.width
        val h = size.height
        drawRect(PX_OUTLINE, Offset.Zero, size)
        drawRect(borderColor, Offset(p, p), Size((w - p * 2f).coerceAtLeast(0f), (h - p * 2f).coerceAtLeast(0f)))
        val innerW = (w - p * 4f).coerceAtLeast(0f)
        val innerH = (h - p * 4f).coerceAtLeast(0f)
        drawRect(bgColor, Offset(p * 2f, p * 2f), Size(innerW, innerH))

        val fillW = innerW * clamped
        if (fillW > 0.5f) {
            drawRect(fillColor, Offset(p * 2f, p * 2f), Size(fillW, innerH))
            drawRect(Color.White.copy(alpha = 0.35f), Offset(p * 2f, p * 2f), Size(fillW, (innerH * 0.32f).coerceAtLeast(1f)))
        }
        for (tick in phaseTicks) {
            val tx = p * 2f + innerW * tick.coerceIn(0f, 1f)
            drawRect(PX_OUTLINE, Offset(tx - p * 0.5f, p), Size(p * 1.2f, h - p * 2f))
        }
    }
}

@Composable
internal fun PixelToggle(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalGoziWarColors.current
    PixelButton(
        text = if (checked) "ON" else "OFF",
        bgColor = if (checked) c.mint else Color(0xFF28273B),
        textColor = if (checked) Color(0xFF051B11) else Color(0xFF8C8AA8),
        fontSize = 11.5.sp,
        verticalPadding = 5.dp,
        horizontalPadding = 12.dp,
        modifier = modifier.width(56.dp),
        onClick = { onChange(!checked) }
    )
}

/* ==================== Crisp Pixel Icons (Zero Emojis) ==================== */

private val ICON_LOCK_GRID = arrayOf(
    "..YYYY..",
    ".Y....Y.",
    ".Y....Y.",
    "YYYYYYYY",
    "YYDKKDYY",
    "YYDKKDYY",
    "YYYYYYYY"
)

private val ICON_STAR_GRID = arrayOf(
    "...Y...",
    "...Y...",
    "YYYYYYY",
    ".YYYYY.",
    "..YYY..",
    ".YY.YY.",
    "Y.....Y"
)

private val ICON_SKULL_GRID = arrayOf(
    ".WWWWW.",
    "WWWWWWW",
    "WKKWKKW",
    "WWWWWWW",
    ".WWKWW.",
    "..W.W.."
)

private val ICON_BOLT_GRID = arrayOf(
    "...YY..",
    "..YY...",
    ".YYYYY.",
    "...YY..",
    "..YY...",
    ".Y....."
)

private val ICON_SWORD_GRID = arrayOf(
    ".....CC",
    "....CC.",
    "...CC..",
    ".YCC...",
    "..Y....",
    ".K.Y..."
)

@Composable
internal fun PixelIconLock(modifier: Modifier = Modifier.size(14.dp), tint: Color = Color(0xFFFACC15)) {
    Canvas(modifier = modifier) {
        val px = (minOf(size.width, size.height) / 8f).coerceAtLeast(1f)
        drawPixelGrid(ICON_LOCK_GRID, size.width * 0.5f, size.height * 0.5f, px) { ch ->
            when (ch) {
                'Y' -> tint
                'D' -> tint.copy(alpha = 0.65f)
                'K' -> Color(0xFF0A0914)
                else -> null
            }
        }
    }
}

@Composable
internal fun PixelIconStar(filled: Boolean, modifier: Modifier = Modifier.size(13.dp), tint: Color = Color(0xFFFACC15)) {
    Canvas(modifier = modifier) {
        val px = (minOf(size.width, size.height) / 7f).coerceAtLeast(1f)
        drawPixelGrid(ICON_STAR_GRID, size.width * 0.5f, size.height * 0.5f, px) { ch ->
            if (ch == 'Y') if (filled) tint else Color(0xFF3E3D59) else null
        }
    }
}

@Composable
internal fun PixelIconSkull(modifier: Modifier = Modifier.size(14.dp), tint: Color = Color(0xFFEF4444)) {
    Canvas(modifier = modifier) {
        val px = (minOf(size.width, size.height) / 7f).coerceAtLeast(1f)
        drawPixelGrid(ICON_SKULL_GRID, size.width * 0.5f, size.height * 0.5f, px) { ch ->
            when (ch) {
                'W' -> tint
                'K' -> Color(0xFF090810)
                else -> null
            }
        }
    }
}

@Composable
internal fun PixelIconBolt(modifier: Modifier = Modifier.size(14.dp), tint: Color = Color(0xFFFACC15)) {
    Canvas(modifier = modifier) {
        val px = (minOf(size.width, size.height) / 7f).coerceAtLeast(1f)
        drawPixelGrid(ICON_BOLT_GRID, size.width * 0.5f, size.height * 0.5f, px) { ch ->
            if (ch == 'Y') tint else null
        }
    }
}

@Composable
internal fun PixelIconSword(modifier: Modifier = Modifier.size(14.dp), tint: Color = Color(0xFF38BDF8)) {
    Canvas(modifier = modifier) {
        val px = (minOf(size.width, size.height) / 7f).coerceAtLeast(1f)
        drawPixelGrid(ICON_SWORD_GRID, size.width * 0.5f, size.height * 0.5f, px) { ch ->
            when (ch) {
                'C' -> tint
                'Y' -> Color(0xFFFACC15)
                'K' -> Color(0xFF94A3B8)
                else -> null
            }
        }
    }
}

@Composable
internal fun PixelStarRow(stars: Int, maxStars: Int = 3, starSize: Dp = 12.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..maxStars) {
            PixelIconStar(filled = i <= stars, modifier = Modifier.size(starSize))
        }
    }
}
