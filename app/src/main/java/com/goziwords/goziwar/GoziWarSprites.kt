package com.goziwords.goziwar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

internal val MONKEY_SPRITE = arrayOf(
    "..FFFFFFF..",
    ".EEFFFFFEE.",
    ".EFSSSSSFE.",
    "..FSYFYFS..",
    "..FSSSSSF..",
    "...FSSSF...",
    ".AAFFFFFAA.",
    "AAAFFAFFAAA",
    ".AAFFFFFAA.",
    "...FF.FF...",
    "..SS...SS.."
)

internal val LAOZHANG_SPRITE = arrayOf(
    "........R........",
    ".......RRR.......",
    ".......RWR.......",
    "......RWTWR......",
    "......WWWWW......",
    ".....GWBBBWG.....",
    ".....RWBCBWR.....",
    "..G..RWBBBWR..G..",
    ".RWG.GWBBBWG.GWR.",
    "RRWWGRWWBWWRGWWRR",
    "RWTWWGWWWWWGWWTWR",
    "RWWBWGWWRWWGWBWWR",
    ".RWBWKWMMMWKWBWR.",
    "...RK.KMKMK.KR...",
    "...KK.KK.KK.KK..."
)

// Endless Boss: 迅猛怪 — Young Chinese female teacher, minimalist pixel portrait, NO glasses
internal val XUNMENG_BOSS_SPRITE = arrayOf(
    "....HHHHHHHH....",
    "...HLLHHHHLLH...",
    "..HHHLLHHLLHHH..",
    "..HHHSSSSSSHHH..",
    "..HHSSSSSSSSHH..",
    "..HHSSESSESSHH..",
    "..HHSBSSSSBSHH..",
    "...HHSSMMSSHH...",
    "...HHHSSSSHHH...",
    "...CCWWWWWWCC.P.",
    "..CCCWWAAWWCC.P.",
    "..CCCWWWWWWCCP..",
    ".CCCCWWWWWWCCPS.",
    ".SSCCDDDDDDCC...",
    "..CCDDDDDDDDCC..",
    "...DDDDDDDDDD...",
    ".....SS..SS.....",
    ".....HH..HH....."
)

internal val BUG_SPRITE = arrayOf(
    ".X.....X.",
    "..X...X..",
    ".XXXXXXX.",
    "XX.XXX.XX",
    "XXXXXXXXX",
    ".X.XXX.X.",
    "X.......X"
)

internal val GHOST_SPRITE = arrayOf(
    "...XXXX...",
    ".XXXXXXXX.",
    "XXXXXXXXXX",
    "XX.XXXX.XX",
    "XX.XXXX.XX",
    "XXXXXXXXXX",
    "XXXXXXXXXX",
    "X.XX..XX.X",
    "X..X..X..X"
)

internal val ELITE_SPRITE = arrayOf(
    "..XX...XX..",
    ".XXXXXXXXX.",
    "XX.XXXXX.XX",
    "XXXXXXXXXXX",
    "X.XXXXXXX.X",
    "..XX.X.XX..",
    ".X.......X.",
    "X.........X"
)

internal val DIVER_SPRITE = arrayOf(
    "....X....",
    "...XXX...",
    "..XXXXX..",
    ".XX.X.XX.",
    "XX..X..XX",
    "....X....",
    "...X.X..."
)

internal val SNIPER_SPRITE = arrayOf(
    "...XXXXX...",
    ".XXXXXXXXX.",
    "XX..XXX..XX",
    "X..X...X..X",
    "X..X.X.X..X",
    "X..X...X..X",
    "XX..XXX..XX",
    ".XXXXXXXXX.",
    "...XXXXX..."
)

internal val FRUIT_SPRITE = arrayOf(
    "...LL..",
    "..LL...",
    ".OOOOO.",
    "OOWOOOO",
    "OOOOOOO",
    "OOOOOOO",
    ".OOOOO."
)

internal val COIN_SPRITE = arrayOf(
    ".GGGG.",
    "GYYYYG",
    "GYWWYG",
    "GYWWYG",
    "GYYYYG",
    ".GGGG."
)

internal val HEAL_HEART_SPRITE = arrayOf(
    ".HH.HH.",
    "HHHHHHH",
    "HHHHHHH",
    ".HHHHH.",
    "..HHH..",
    "...H..."
)

internal val PIXEL_FLAME_0 = arrayOf(
    ".OMO.",
    "OMCMO",
    "OMCMO",
    ".OMO.",
    ".OMO.",
    "..O..",
    "....."
)

internal val PIXEL_FLAME_1 = arrayOf(
    "OMCMO",
    "OMCMO",
    ".OMO.",
    ".OMO.",
    "..O..",
    "..O..",
    "..O.."
)

internal val PIXEL_FLAME_2 = arrayOf(
    ".OMO.",
    "OMCMO",
    ".OMO.",
    "..O..",
    "..O..",
    ".....",
    "....."
)

internal val PIXEL_FLAME_3 = arrayOf(
    "OMCMO",
    ".OMO.",
    ".OMO.",
    "..M..",
    "..O..",
    ".....",
    "....."
)

internal fun DrawScope.drawShipPixelFlames(
    shipId: String,
    centerX: Float,
    bottomY: Float,
    d: Float,
    frameTick: Long,
    boosted: Boolean = false,
    scale: Float = 1f
) {
    val (outer, mid, core) = when {
        boosted -> Triple(Color(0xFF10B981), Color(0xFF6EE7B7), Color.White)
        shipId == "zhizixing" ->
            Triple(Color(0xFFC026D3), Color(0xFFFACC15), Color.White)
        shipId == "zheng" ->
            Triple(Color(0xFF06B6D4), Color(0xFFFACC15), Color.White)
        shipId == "kagero" ->
            Triple(Color(0xFFDC2626), Color(0xFFFB923C), Color(0xFFFEF08A))
        shipId == "full" ->
            Triple(Color(0xFF10B981), Color(0xFF22D3EE), Color.White)
        shipId == "goziwar" ->
            Triple(Color(0xFFF472B6), Color(0xFFFBCFE8), Color.White)
        shipId == "neko" ->
            Triple(Color(0xFFEC4899), Color(0xFF38BDF8), Color.White)
        shipId == "laozhang" ->
            Triple(Color(0xFFEF4444), Color(0xFF38BDF8), Color.White)
        shipId == "prism" || shipId == "fishjet" || shipId == "ufo" ->
            Triple(Color(0xFF2563EB), Color(0xFF38BDF8), Color.White)
        shipId == "seraph" ->
            Triple(Color(0xFFF59E0B), Color(0xFF38BDF8), Color.White)
        shipId == "leviathan" || shipId == "coffin" ->
            Triple(Color(0xFF9333EA), Color(0xFFF472B6), Color.White)
        shipId == "mantis" ->
            Triple(Color(0xFF16A34A), Color(0xFF4ADE80), Color.White)
        else ->
            Triple(Color(0xFFEF4444), Color(0xFFFACC15), Color.White)
    }
    val fIdx = ((frameTick / 3L) % 4L).toInt()
    val grids = arrayOf(PIXEL_FLAME_0, PIXEL_FLAME_1, PIXEL_FLAME_2, PIXEL_FLAME_3)
    val mainGrid = grids[fIdx]
    val altGrid = grids[(fIdx + 2) % 4]
    val px = 1.95f * d * scale
    val flameCy = bottomY + 2.6f * px

    val palette: (Char) -> Color? = { ch ->
        when (ch) {
            'O' -> outer
            'M' -> mid
            'C' -> core
            else -> null
        }
    }

    when (shipId) {
        "ufo" -> {
            drawPixelGrid(mainGrid, centerX, flameCy, px * 1.08f, palette)
            drawPixelGrid(altGrid, centerX - 11f * d * scale, flameCy - 3f * d * scale, px * 0.72f, palette)
            drawPixelGrid(altGrid, centerX + 11f * d * scale, flameCy - 3f * d * scale, px * 0.72f, palette)
        }
        "goziwar" -> {
            drawPixelGrid(mainGrid, centerX, flameCy, px * 1.1f, palette)
            drawPixelGrid(altGrid, centerX - 8.5f * d * scale, flameCy - 0.5f * d * scale, px * 0.86f, palette)
            drawPixelGrid(altGrid, centerX + 8.5f * d * scale, flameCy - 0.5f * d * scale, px * 0.86f, palette)
        }
        "zhizixing" -> {
            drawPixelGrid(mainGrid, centerX, flameCy + 1f * d * scale, px * 1.18f, palette)
            drawPixelGrid(altGrid, centerX - 8.5f * d * scale, flameCy - 1.5f * d * scale, px * 0.92f, palette)
            drawPixelGrid(altGrid, centerX + 8.5f * d * scale, flameCy - 1.5f * d * scale, px * 0.92f, palette)
        }
        "kagero" -> {
            drawPixelGrid(mainGrid, centerX - 6.0f * d * scale, flameCy - 1f * d * scale, px * 0.98f, palette)
            drawPixelGrid(altGrid, centerX + 6.0f * d * scale, flameCy - 1f * d * scale, px * 0.98f, palette)
        }
        "full" -> {
            drawPixelGrid(mainGrid, centerX - 4.8f * d * scale, flameCy - 1f * d * scale, px * 0.98f, palette)
            drawPixelGrid(mainGrid, centerX + 4.8f * d * scale, flameCy - 1f * d * scale, px * 0.98f, palette)
            drawPixelGrid(altGrid, centerX - 11.5f * d * scale, flameCy - 2f * d * scale, px * 0.72f, palette)
            drawPixelGrid(altGrid, centerX + 11.5f * d * scale, flameCy - 2f * d * scale, px * 0.72f, palette)
        }
        "zheng" -> {
            drawPixelGrid(mainGrid, centerX - 6.0f * d * scale, flameCy - 1f * d * scale, px * 0.98f, palette)
            drawPixelGrid(altGrid, centerX + 6.0f * d * scale, flameCy - 1f * d * scale, px * 0.98f, palette)
        }
        "laozhang" -> {
            drawPixelGrid(mainGrid, centerX - 6.5f * d * scale, flameCy - 1f * d * scale, px * 1.0f, palette)
            drawPixelGrid(altGrid, centerX + 6.5f * d * scale, flameCy - 1f * d * scale, px * 1.0f, palette)
        }
        "leviathan" -> {
            drawPixelGrid(mainGrid, centerX - 6.8f * d * scale, flameCy, px * 0.96f, palette)
            drawPixelGrid(altGrid, centerX + 6.8f * d * scale, flameCy, px * 0.96f, palette)
        }
        "seraph" -> {
            drawPixelGrid(mainGrid, centerX - 4.8f * d * scale, flameCy, px * 1.02f, palette)
            drawPixelGrid(altGrid, centerX + 4.8f * d * scale, flameCy, px * 1.02f, palette)
        }
        "coffin" -> {
            drawPixelGrid(mainGrid, centerX - 10.5f * d * scale, flameCy - 1f * d * scale, px * 0.88f, palette)
            drawPixelGrid(mainGrid, centerX + 10.5f * d * scale, flameCy - 1f * d * scale, px * 0.88f, palette)
            drawPixelGrid(altGrid, centerX - 5f * d * scale, flameCy, px * 0.75f, palette)
            drawPixelGrid(altGrid, centerX + 5f * d * scale, flameCy, px * 0.75f, palette)
        }
        "fishjet" -> {
            drawPixelGrid(mainGrid, centerX - 6.5f * d * scale, flameCy - 4f * d * scale, px * 0.84f, palette)
            drawPixelGrid(altGrid, centerX + 6.5f * d * scale, flameCy - 4f * d * scale, px * 0.84f, palette)
        }
        else -> {
            drawPixelGrid(mainGrid, centerX - 7.5f * d * scale, flameCy, px, palette)
            drawPixelGrid(altGrid, centerX + 7.5f * d * scale, flameCy, px, palette)
        }
    }
}

internal fun DrawScope.drawPixelGrid(
    grid: Array<String>,
    centerX: Float,
    centerY: Float,
    pixelSize: Float,
    palette: (Char) -> Color?
) {
    val rows = grid.size
    val cols = grid.firstOrNull()?.length ?: 0
    val left = centerX - (cols * pixelSize) * 0.5f
    val top = centerY - (rows * pixelSize) * 0.5f
    for (r in 0 until rows) {
        val row = grid[r]
        for (c in 0 until cols) {
            val color = palette(row[c]) ?: continue
            drawRect(
                color = color,
                topLeft = Offset(left + c * pixelSize, top + r * pixelSize),
                size = Size(pixelSize + 0.5f, pixelSize + 0.5f)
            )
        }
    }
}

internal fun DrawScope.drawLaozhangShip(
    centerX: Float,
    centerY: Float,
    pixelSize: Float
) {
    drawPixelGrid(LAOZHANG_SPRITE, centerX, centerY, pixelSize) { ch ->
        when (ch) {
            'R' -> Color(0xFFE53935)
            'W' -> Color(0xFFF5F5F7)
            'T' -> Color(0xFF9B1C1C)
            'G' -> Color(0xFFB8BCC8)
            'B' -> Color(0xFF2563EB)
            'C' -> Color(0xFF93C5FD)
            'K' -> Color(0xFF3A3F4B)
            'M' -> Color(0xFF5B6170)
            else -> null
        }
    }
}

@Composable
internal fun ShipAvatarView(shipId: String, artCache: BattleArtCache?, modifier: Modifier = Modifier) {
    val bmp = artCache?.ships?.get(shipId)
    val ship = WAR_SHIPS.firstOrNull { it.id == shipId }
    when {
        bmp != null -> Image(
            bitmap = bmp,
            contentDescription = ship?.name ?: shipId,
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None,
            modifier = modifier
        )
        ship?.artRes != null -> Image(
            painter = painterResource(ship.artRes),
            contentDescription = ship.name,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
        else -> Canvas(modifier = modifier) {
            val px = (minOf(size.width, size.height) / 17f).coerceAtLeast(1f)
            drawLaozhangShip(size.width * 0.5f, size.height * 0.5f, px)
        }
    }
}

internal fun DrawScope.drawXunmengBoss(
    centerX: Float,
    centerY: Float,
    pixelSize: Float,
    accentColor: Color,
    hitFlash: Float,
    enraged: Boolean
) {
    val flash = hitFlash > 0f
    drawPixelGrid(XUNMENG_BOSS_SPRITE, centerX, centerY, pixelSize) { ch ->
        if (ch == '.') return@drawPixelGrid null
        if (flash) return@drawPixelGrid Color.White
        when (ch) {
            'H' -> Color(0xFF251E2C)
            'L' -> Color(0xFF473A57)
            'S' -> Color(0xFFFFE1C8)
            'E' -> Color(0xFF17141C)
            'B' -> Color(0xFFF79DAD)
            'M' -> if (enraged) Color(0xFFEF4444) else Color(0xFFD86A7D)
            'W' -> Color(0xFFF8FAFC)
            'C' -> if (enraged) Color(0xFF7F1D1D) else Color(0xFF3D5A80)
            'D' -> if (enraged) Color(0xFF450A0A) else Color(0xFF293D59)
            'A' -> accentColor
            'P' -> Color(0xFFE6C28B)
            else -> null
        }
    }
}

@Composable
internal fun XunmengAvatarCanvas(modifier: Modifier = Modifier) {
    val c = LocalGoziWarColors.current
    Canvas(modifier = modifier) {
        val px = (minOf(size.width, size.height) / 18f).coerceAtLeast(1f)
        drawXunmengBoss(
            centerX = size.width * 0.5f,
            centerY = size.height * 0.5f,
            pixelSize = px,
            accentColor = c.signal,
            hitFlash = 0f,
            enraged = false
        )
    }
}

internal fun DrawScope.drawDreadnoughtCarrier(
    width: Float,
    centerY: Float,
    d: Float,
    phase: Int,
    hitFlash: Float,
    elapsed: Float
) {
    val flash = hitFlash > 0f
    val hullDark = if (flash) Color.White else Color(0xFF0F172A)
    val hullMid = if (flash) Color.White else Color(0xFF1E293B)
    val hullArmor = if (flash) Color(0xFFFEF08A) else Color(0xFF334155)
    val neonTrim = when {
        flash -> Color.White
        phase >= 3 -> Color(0xFFF43F5E)
        phase == 2 -> Color(0xFFFACC15)
        else -> Color(0xFFA855F7)
    }
    val bayGlow = if (flash) Color.White else Color(0xFF22D3EE)
    val hullH = 66f * d
    val topY = centerY - hullH * 0.5f

    // Main screen-spanning warship superstructure
    drawRect(Color(0xFF050712), Offset(0f, topY - 4f * d), Size(width, hullH + 8f * d))
    drawRect(hullDark, Offset(0f, topY), Size(width, hullH))
    drawRect(hullMid, Offset(4f * d, topY + 6f * d), Size(width - 8f * d, hullH - 14f * d))
    drawRect(hullArmor, Offset(0f, topY + 14f * d), Size(width, 14f * d))
    // Forward prow belt across entire width
    drawRect(neonTrim, Offset(0f, topY + hullH - 4f * d), Size(width, 3.5f * d))
    drawRect(neonTrim.copy(alpha = 0.75f), Offset(0f, topY + 2f * d), Size(width, 2.5f * d))

    // Left / Center / Right Hangar Bays (where enemy squads launch)
    val bayW = 34f * d
    val bayH = 22f * d
    val bayY = topY + hullH - bayH - 6f * d
    for (frac in floatArrayOf(0.18f, 0.50f, 0.82f)) {
        val bx = width * frac - bayW * 0.5f
        drawRect(Color(0xFF030712), Offset(bx - 2f * d, bayY - 2f * d), Size(bayW + 4f * d, bayH + 4f * d))
        drawRect(bayGlow.copy(alpha = 0.25f + 0.20f * kotlin.math.sin(elapsed * 8f)), Offset(bx, bayY), Size(bayW, bayH))
        drawRect(bayGlow, Offset(bx, bayY), Size(bayW, 3f * d))
    }

    // Central Dreadnought Reactor Core
    val cx = width * 0.5f
    val coreR = (15f + 2f * kotlin.math.sin(elapsed * 10f)) * d
    drawRect(Color(0xFF050712), Offset(cx - coreR - 3f * d, centerY - coreR - 3f * d), Size((coreR + 3f * d) * 2f, (coreR + 3f * d) * 2f))
    drawRect(neonTrim, Offset(cx - coreR, centerY - coreR), Size(coreR * 2f, coreR * 2f))
    drawRect(Color.White, Offset(cx - coreR * 0.45f, centerY - coreR * 0.45f), Size(coreR * 0.9f, coreR * 0.9f))

    // 4 Heavy Deck Turret Mounts
    for (frac in floatArrayOf(0.10f, 0.34f, 0.66f, 0.90f)) {
        val tx = width * frac
        val tw = 16f * d
        drawRect(Color(0xFF050712), Offset(tx - tw * 0.6f, topY + 32f * d), Size(tw * 1.2f, 16f * d))
        drawRect(hullArmor, Offset(tx - tw * 0.5f, topY + 34f * d), Size(tw, 12f * d))
        drawRect(neonTrim, Offset(tx - 3f * d, topY + 42f * d), Size(6f * d, 10f * d))
    }
}

@Composable
internal fun BossAvatarView(bossId: String, artCache: BattleArtCache?, modifier: Modifier = Modifier) {
    val bmp = artCache?.bosses?.get(bossId)
    val boss = WAR_BOSSES[bossId]
    when {
        bmp != null -> Image(
            bitmap = bmp,
            contentDescription = boss?.name ?: bossId,
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None,
            modifier = modifier
        )
        boss?.artRes != null -> Image(
            painter = painterResource(boss.artRes),
            contentDescription = boss.name,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
        bossId == "dreadnought" -> Canvas(modifier = modifier) {
            drawDreadnoughtCarrier(size.width, size.height * 0.5f, (size.width / 120f).coerceAtLeast(0.4f), 2, 0f, 1f)
        }
        else -> XunmengAvatarCanvas(modifier = modifier)
    }
}
