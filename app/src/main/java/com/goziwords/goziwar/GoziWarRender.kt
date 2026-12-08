package com.goziwords.goziwar

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun DrawScope.drawSpeechBubble(
    text: String,
    centerX: Float,
    centerY: Float,
    timeLeft: Float,
    screenW: Float,
    d: Float,
    paint: Paint,
    surfaceColor: Color,
    borderColor: Color,
    textColor: Color
) {
    val alpha = (timeLeft / 0.3f).coerceIn(0f, 1f)
    if (alpha <= 0.01f) return
    paint.textSize = 11f * d
    val textW = paint.measureText(text)
    val boxW = textW + 18f * d
    val boxH = 22f * d
    val minCx = 8f * d + boxW * 0.5f
    val maxCx = (screenW - 8f * d - boxW * 0.5f).coerceAtLeast(minCx)
    val cx = centerX.coerceIn(minCx, maxCx)
    val left = cx - boxW * 0.5f
    val top = centerY - boxH * 0.5f
    val px = (2f * d).roundToInt().toFloat().coerceAtLeast(2f)

    drawRect(Color(0xFF050712).copy(alpha = 0.94f * alpha), Offset(left + px, top + px), Size(boxW, boxH))
    drawRect(surfaceColor.copy(alpha = 0.96f * alpha), Offset(left, top), Size(boxW, boxH))
    drawRect(borderColor.copy(alpha = alpha), Offset(left, top), Size(boxW, px))
    drawRect(borderColor.copy(alpha = alpha), Offset(left, top + boxH - px), Size(boxW, px))
    drawRect(borderColor.copy(alpha = alpha), Offset(left, top), Size(px, boxH))
    drawRect(borderColor.copy(alpha = alpha), Offset(left + boxW - px, top), Size(px, boxH))
    paint.color = textColor.copy(alpha = alpha).toArgb()
    drawContext.canvas.nativeCanvas.drawText(text, cx, centerY + paint.textSize * 0.36f, paint)
}

private fun DrawScope.drawBossMagicCircle(
    cx: Float,
    cy: Float,
    radius: Float,
    angleDeg: Float,
    primary: Color,
    secondary: Color,
    d: Float
) {
    val center = Offset(cx, cy)
    rotate(angleDeg, center) {
        drawCircle(color = primary.copy(alpha = 0.28f), radius = radius, center = center, style = Stroke(2.2f * d))
        drawCircle(color = secondary.copy(alpha = 0.34f), radius = radius * 0.72f, center = center, style = Stroke(1.4f * d))
        val innerR = radius * 0.68f
        drawRect(
            color = primary.copy(alpha = 0.28f),
            topLeft = Offset(cx - innerR, cy - innerR),
            size = Size(innerR * 2f, innerR * 2f),
            style = Stroke(1.6f * d)
        )
        rotate(45f, center) {
            drawRect(
                color = secondary.copy(alpha = 0.28f),
                topLeft = Offset(cx - innerR, cy - innerR),
                size = Size(innerR * 2f, innerR * 2f),
                style = Stroke(1.4f * d)
            )
        }
        val dotSize = 5f * d
        for (k in 0 until 8) {
            val rad = k * (Math.PI / 4.0)
            val rx = cx + (cos(rad) * radius).toFloat()
            val ry = cy + (sin(rad) * radius).toFloat()
            drawRect(
                color = secondary.copy(alpha = 0.65f),
                topLeft = Offset(rx - dotSize * 0.5f, ry - dotSize * 0.5f),
                size = Size(dotSize, dotSize)
            )
        }
    }
}

internal fun DrawScope.drawBattle(
    engine: GoziWarEngine,
    artCache: BattleArtCache,
    c: GoziWarColors,
    frameTick: Long,
    reusablePath: Path,
    dmgTextPaint: Paint,
    bubbleTextPaint: Paint
) {
    val d = density
    val starColor = c.textTertiary

    val shakeX: Float
    val shakeY: Float
    if (engine.shakeTimer > 0f && engine.shakeIntensity > 0f) {
        val mag = engine.shakeIntensity * (engine.shakeTimer / 0.30f).coerceIn(0f, 1.3f)
        shakeX = sin(engine.elapsed * 95f) * mag
        shakeY = cos(engine.elapsed * 118f) * mag
    } else {
        shakeX = 0f
        shakeY = 0f
    }

    withTransform({
        if (shakeX != 0f || shakeY != 0f) {
            translate(shakeX, shakeY)
        }
    }) {
        // Time-distortion overlays
        if (engine.timeSlowTimer > 0f) {
            drawRect(Color(0xFF4C1D95).copy(alpha = 0.16f), Offset.Zero, size)
        } else if (engine.timeFastTimer > 0f) {
            drawRect(Color(0xFF9D174D).copy(alpha = 0.12f), Offset.Zero, size)
        }
        if (engine.timeReverseFlashTimer > 0f) {
            val a = (engine.timeReverseFlashTimer / 0.35f).coerceIn(0f, 1f) * 0.30f
            drawRect(Color(0xFFA855F7).copy(alpha = a), Offset.Zero, size)
        }

        // Pixel starfield
        for (i in engine.stars.indices) {
            val s = engine.stars[i]
            drawRect(starColor.copy(alpha = s.alpha), Offset(s.x, s.y), Size(s.sizePx, s.sizePx))
        }

        // Ult Area Effects
        for (i in engine.ultEffects.indices) {
            val u = engine.ultEffects[i]
            val prog = (u.life / u.maxLife).coerceIn(0f, 1f)
            when (u.kind) {
                UltEffectKind.VORTEX -> {
                    val vr = 125f * d
                    drawCircle(Color(0xFF0EA5E9).copy(alpha = 0.18f * prog), vr, Offset(u.x, u.y))
                    drawCircle(Color(0xFF38BDF8).copy(alpha = 0.72f), vr, Offset(u.x, u.y), style = Stroke(3f * d))
                    drawCircle(Color(0xFFBAE6FD).copy(alpha = 0.55f), vr * 0.65f, Offset(u.x, u.y), style = Stroke(2f * d))
                }
                UltEffectKind.BLACK_HOLE -> {
                    val vr = 145f * d
                    drawCircle(Color(0xFF1E0A38).copy(alpha = 0.78f * prog), vr * 0.42f, Offset(u.x, u.y))
                    drawCircle(Color(0xFF7E22CE).copy(alpha = 0.25f * prog), vr, Offset(u.x, u.y))
                    drawBossMagicCircle(u.x, u.y, vr * 0.85f, engine.elapsed * 160f, Color(0xFFA855F7), Color(0xFFE879F9), d)
                }
                UltEffectKind.BEAM -> {
                    val bw = 68f * d * (0.7f + 0.3f * prog)
                    drawRect(Color(0xFF9333EA).copy(alpha = 0.38f), Offset(u.x - bw * 0.5f, 0f), Size(bw, u.y))
                    drawRect(Color(0xFFE879F9).copy(alpha = 0.72f), Offset(u.x - bw * 0.25f, 0f), Size(bw * 0.5f, u.y))
                    drawRect(Color.White.copy(alpha = 0.90f), Offset(u.x - bw * 0.1f, 0f), Size(bw * 0.2f, u.y))
                }
                UltEffectKind.SERAPH_WINGS -> {
                    val bw = 150f * d * (0.75f + 0.25f * prog)
                    drawRect(Color(0xFFFACC15).copy(alpha = 0.24f * prog), Offset(u.x - bw * 0.5f, 0f), Size(bw, u.y))
                    drawRect(Color(0xFF22D3EE).copy(alpha = 0.55f * prog), Offset(u.x - bw * 0.22f, 0f), Size(bw * 0.44f, u.y))
                    drawRect(Color.White.copy(alpha = 0.85f * prog), Offset(u.x - 10f * d, 0f), Size(20f * d, u.y))
                }
                UltEffectKind.X_SLASH -> {
                    val len = size.width * 0.55f
                    val sw = 12f * d * prog
                    drawLine(Color(0xFF4ADE80).copy(alpha = prog), Offset(u.x - len, u.y - len), Offset(u.x + len, u.y + len), strokeWidth = sw)
                    drawLine(Color(0xFF4ADE80).copy(alpha = prog), Offset(u.x + len, u.y - len), Offset(u.x - len, u.y + len), strokeWidth = sw)
                    drawLine(Color.White.copy(alpha = prog), Offset(u.x - len, u.y - len), Offset(u.x + len, u.y + len), strokeWidth = sw * 0.4f)
                    drawLine(Color.White.copy(alpha = prog), Offset(u.x + len, u.y - len), Offset(u.x - len, u.y + len), strokeWidth = sw * 0.4f)
                }
                UltEffectKind.PAW_FLASH, UltEffectKind.PAW_DOMAIN -> {
                    val r = (if (u.kind == UltEffectKind.PAW_DOMAIN) 120f else 46f) * d * (1.2f - prog * 0.2f)
                    drawCircle(Color(0xFFF472B6).copy(alpha = 0.22f * prog), r, Offset(u.x, u.y))
                    drawCircle(Color(0xFF22D3EE).copy(alpha = 0.55f * prog), r, Offset(u.x, u.y), style = Stroke(2.4f * d))
                }
                UltEffectKind.EMP_STORM -> {
                    drawBossMagicCircle(u.x, u.y, 118f * d, -engine.elapsed * 180f, Color(0xFFF472B6), Color(0xFFFDE047), d)
                    drawBossMagicCircle(u.x, u.y, 76f * d, engine.elapsed * 220f, Color(0xFF22D3EE), Color.White, d)
                }
                UltEffectKind.PRISM_MATRIX -> {
                    for (k in -2..2) {
                        val lx = u.x + k * 56f * d
                        drawLine(Color(0xFF22D3EE).copy(alpha = 0.42f * prog), Offset(lx, 0f), Offset(lx, size.height), strokeWidth = 3f * d)
                    }
                }
                UltEffectKind.CROWN_FLASH -> {
                    val r = 56f * d * (1.3f - prog * 0.3f)
                    drawCircle(Color(0xFFFACC15).copy(alpha = 0.46f * prog), r, Offset(u.x, u.y), style = Stroke(3f * d))
                }
                UltEffectKind.ZHENG_ORBITAL_STRIKE -> {
                    for (i in 0 until 5) {
                        val bx = (36f * d) + ((size.width - 72f * d).coerceAtLeast(1f) * (i / 4f))
                        val bw = 18f * d * (0.5f + 0.5f * prog)
                        drawRect(Color(0xFF06B6D4).copy(alpha = 0.34f * prog), Offset(bx - bw, 0f), Size(bw * 2f, size.height))
                        drawRect(Color(0xFFFACC15).copy(alpha = 0.60f * prog), Offset(bx - bw * 0.4f, 0f), Size(bw * 0.8f, size.height))
                        drawRect(Color.White.copy(alpha = 0.88f * prog), Offset(bx - 2f * d, 0f), Size(4f * d, size.height))
                    }
                }
                UltEffectKind.RAT_HYPER_NOVA -> {
                    val vr = 175f * d * (0.85f + 0.25f * sin(engine.elapsed * 9f))
                    drawCircle(Color(0xFFC026D3).copy(alpha = 0.22f * prog), vr, Offset(u.x, u.y))
                    drawCircle(Color(0xFFFACC15).copy(alpha = 0.55f * prog), vr * 0.72f, Offset(u.x, u.y), style = Stroke(3.2f * d))
                    drawBossMagicCircle(u.x, u.y, vr, engine.elapsed * 220f, Color(0xFFE879F9), Color(0xFF22D3EE), d)
                    drawBossMagicCircle(u.x, u.y, vr * 0.62f, -engine.elapsed * 260f, Color(0xFFFACC15), Color.White, d)
                    for (k in -3..3) {
                        val gx = (size.width * 0.5f) + k * 48f * d
                        drawLine(Color(0xFFE879F9).copy(alpha = 0.35f * prog), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 2.4f * d)
                    }
                }
                UltEffectKind.KAGERO_MIRAGE -> {
                    val vr = 96f * d * (0.9f + 0.15f * sin(engine.elapsed * 12f))
                    drawCircle(Color(0xFFEA580C).copy(alpha = 0.24f * prog), vr, Offset(u.x, u.y))
                    drawBossMagicCircle(u.x, u.y, vr, engine.elapsed * 260f, Color(0xFFF97316), Color(0xFFEF4444), d)
                    drawBossMagicCircle(u.x, u.y, vr * 0.58f, -engine.elapsed * 320f, Color(0xFFFACC15), Color.White, d)
                }
                UltEffectKind.FULL_BARRAGE -> {
                    val bw = 190f * d * (0.8f + 0.2f * prog)
                    drawRect(Color(0xFF059669).copy(alpha = 0.24f * prog), Offset(u.x - bw * 0.5f, 0f), Size(bw, u.y))
                    for (side in floatArrayOf(-46f, 0f, 46f)) {
                        val cx = u.x + side * d
                        val beamW = if (side == 0f) 28f * d else 16f * d
                        drawRect(Color(0xFF34D399).copy(alpha = 0.62f * prog), Offset(cx - beamW * 0.5f, 0f), Size(beamW, u.y))
                        drawRect(Color.White.copy(alpha = 0.88f * prog), Offset(cx - beamW * 0.18f, 0f), Size(beamW * 0.36f, u.y))
                    }
                }
            }
        }

        // Shockwave rings
        for (i in engine.shockwaves.indices) {
            val sw = engine.shockwaves[i]
            val a = (sw.life / sw.maxLife).coerceIn(0f, 1f)
            drawCircle(sw.color.copy(alpha = a * 0.72f), sw.radius, Offset(sw.x, sw.y), style = Stroke((2.6f * a + 0.8f) * d))
        }

        // Bullet trails
        for (i in engine.bulletTrails.indices) {
            val bt = engine.bulletTrails[i]
            val a = (bt.life / bt.maxLife).coerceIn(0f, 1f) * 0.58f
            val s = bt.sizePx * (0.5f + 0.5f * a)
            drawRect(bt.color.copy(alpha = a), Offset(bt.x - s * 0.5f, bt.y - s * 0.5f), Size(s, s))
        }

        // Drops
        for (i in engine.drops.indices) {
            val dr = engine.drops[i]
            val bobY = sin(engine.elapsed * 7f + i) * 2.5f * d
            when (dr.kind) {
                DropKind.COIN -> drawPixelGrid(COIN_SPRITE, dr.x, dr.y + bobY, 2.7f * d) { ch ->
                    when (ch) {
                        'G' -> c.warning
                        'Y' -> Color(0xFFFDE047)
                        'W' -> Color.White
                        else -> null
                    }
                }
                DropKind.HEAL -> drawPixelGrid(HEAL_HEART_SPRITE, dr.x, dr.y + bobY, 2.5f * d) { ch ->
                    if (ch == 'H') c.mint else null
                }
                DropKind.OVERDRIVE -> drawPixelGrid(FRUIT_SPRITE, dr.x, dr.y + bobY, 3.0f * d) { ch ->
                    when (ch) {
                        'L' -> c.mint
                        'O' -> c.signal
                        'W' -> Color.White
                        else -> null
                    }
                }
            }
        }

        // Player Bullets (zero translucent crit box; clean crisp pixels + small spark on crits)
        for (i in engine.bullets.indices) {
            val b = engine.bullets[i]
            val center = Offset(b.x, b.y)
            val spd = hypot(b.vx, b.vy).coerceAtLeast(1f)
            val nx = b.vx / spd
            val ny = b.vy / spd
            val deg = Math.toDegrees(atan2(b.vy.toDouble(), b.vx.toDouble())).toFloat()

            if (b.kind == PlayerShot.PAW_HOMING || b.kind == PlayerShot.LZ_MISSILE) {
                val trailColor = if (b.kind == PlayerShot.PAW_HOMING) Color(0xFFF472B6) else Color(0xFFFB923C)
                for (t in 1..2) {
                    val ts = (3.0f - t * 0.6f) * d
                    drawRect(
                        color = trailColor.copy(alpha = 0.65f - t * 0.18f),
                        topLeft = Offset(b.x - nx * t * 5f * d - ts * 0.5f, b.y - ny * t * 5f * d - ts * 0.5f),
                        size = Size(ts, ts)
                    )
                }
            }

            if (b.isCrit && b.kind != PlayerShot.DUCK_GIANT) {
                val sp = 2.5f * d
                drawRect(Color(0xFFFACC15), Offset(b.x - sp * 2.5f, b.y - sp * 0.5f), Size(sp, sp))
                drawRect(Color(0xFFFACC15), Offset(b.x + sp * 1.5f, b.y - sp * 0.5f), Size(sp, sp))
            }

            val bmp = artCache.sprites.playerBullets[b.kind]
            if (bmp != null) {
                val baseSizeDp = when (b.kind) {
                    PlayerShot.DUCK_GIANT -> 92f
                    PlayerShot.GOLD_LANCE, PlayerShot.PRISM_BEAM, PlayerShot.ZHENG_RAIL, PlayerShot.RAT_HYPER_RAIL, PlayerShot.FULL_BEAM -> 24f
                    PlayerShot.MANTIS_SCYTHE -> 26f
                    PlayerShot.TOMBSTONE -> 21f
                    PlayerShot.TORPEDO_BUBBLE, PlayerShot.DUCK_BIG, PlayerShot.VOID_ORB, PlayerShot.RAT_PLASMA_ORB, PlayerShot.FULL_CANNON -> 19f
                    PlayerShot.CROSS, PlayerShot.SERAPH_FEATHER -> 18f
                    PlayerShot.EMP_RAIL_BANANA, PlayerShot.ZHENG_BLADE, PlayerShot.KAGERO_KUNAI -> 19f
                    PlayerShot.GHOST_FLAME, PlayerShot.LZ_MISSILE, PlayerShot.KAGERO_FLAME -> 17f
                    else -> 14f
                }
                val aspect = bmp.height.toFloat() / bmp.width.toFloat().coerceAtLeast(1f)
                val dstW = (baseSizeDp * b.radiusScale * d).roundToInt().coerceAtLeast(2)
                val dstH = (dstW * aspect).roundToInt().coerceAtLeast(2)
                val rotDeg = when (b.kind) {
                    PlayerShot.BANANA_CRESCENT, PlayerShot.EMP_RAIL_BANANA -> deg + 90f + b.age * 460f
                    PlayerShot.PAW_BOOMERANG, PlayerShot.ZHENG_BLADE -> deg + 90f + b.age * 520f
                    PlayerShot.FLAME_DART,
                    PlayerShot.PAW_BLUE,
                    PlayerShot.PAW_HOMING,
                    PlayerShot.GOLD_NEEDLE,
                    PlayerShot.GOLD_LANCE,
                    PlayerShot.MANTIS_BLADE,
                    PlayerShot.MANTIS_SCYTHE,
                    PlayerShot.PRISM_BEAM,
                    PlayerShot.SERAPH_FEATHER,
                    PlayerShot.LZ_VULCAN,
                    PlayerShot.LZ_MISSILE,
                    PlayerShot.ZHENG_RAIL,
                    PlayerShot.KAGERO_KUNAI,
                    PlayerShot.KAGERO_FLAME,
                    PlayerShot.FULL_CANNON,
                    PlayerShot.FULL_BEAM,
                    PlayerShot.RAT_HYPER_RAIL -> deg + 90f
                    else -> 0f
                }
                val tl = IntOffset((b.x - dstW * 0.5f).roundToInt(), (b.y - dstH * 0.5f).roundToInt())
                val sz = IntSize(dstW, dstH)
                if (rotDeg != 0f) {
                    rotate(rotDeg, center) {
                        drawImage(bmp, dstOffset = tl, dstSize = sz, filterQuality = FilterQuality.None)
                    }
                } else {
                    drawImage(bmp, dstOffset = tl, dstSize = sz, filterQuality = FilterQuality.None)
                }
            }
        }

        // Enemy Bullets (large ornate boss danmaku with crisp pixels & glow)
        for (i in engine.enemyBullets.indices) {
            val eb = engine.enemyBullets[i]
            val pulse = if (eb.delay > 0f) 0.78f + 0.30f * sin(engine.elapsed * 22f) else 1f
            val r = eb.radiusPx * pulse
            val center = Offset(eb.x, eb.y)
            val angleDeg = Math.toDegrees(atan2(eb.vy.toDouble(), eb.vx.toDouble())).toFloat()

            val bmp = artCache.sprites.enemyBullets[eb.style]
            if (bmp != null) {
                val scaleMul = when (eb.style) {
                    BulletStyle.BLOOD_MOON -> 3.6f
                    BulletStyle.MOYIN_SCYTHE -> 3.9f
                    BulletStyle.CLOCK, BulletStyle.HOURGLASS, BulletStyle.EYE -> 3.6f
                    BulletStyle.STAR, BulletStyle.MOON, BulletStyle.SHARD, BulletStyle.PETAL, BulletStyle.SLIME_SPLAT -> 3.5f
                    else -> 3.2f
                }
                val aspect = bmp.height.toFloat() / bmp.width.toFloat().coerceAtLeast(1f)
                val dstW = (r * scaleMul).roundToInt().coerceAtLeast(6)
                val dstH = (dstW * aspect).roundToInt().coerceAtLeast(6)
                if (eb.style in setOf(
                        BulletStyle.BLOOD_MOON, BulletStyle.CLOCK, BulletStyle.HOURGLASS,
                        BulletStyle.EYE, BulletStyle.MOYIN_SCYTHE, BulletStyle.STAR, BulletStyle.MOON, BulletStyle.SHARD
                    )
                ) {
                    drawCircle(eb.color.copy(alpha = if (eb.delay > 0f) 0.14f else 0.24f), dstW * 0.62f, center)
                }
                val rotDeg = when (eb.style) {
                    BulletStyle.STAR -> (eb.age * 300f)
                    BulletStyle.MOYIN_SCYTHE -> (eb.age * 420f)
                    BulletStyle.SLIME_SPLAT -> (eb.age * 160f)
                    BulletStyle.NEEDLE, BulletStyle.CHALK, BulletStyle.PETAL,
                    BulletStyle.MOON, BulletStyle.SHARD, BulletStyle.THORN -> angleDeg + 90f
                    else -> 0f
                }
                val alpha = if (eb.delay > 0f) 0.65f else 1f
                val tl = IntOffset((eb.x - dstW * 0.5f).roundToInt(), (eb.y - dstH * 0.5f).roundToInt())
                val sz = IntSize(dstW, dstH)
                if (rotDeg != 0f) {
                    rotate(rotDeg, center) {
                        drawImage(bmp, dstOffset = tl, dstSize = sz, alpha = alpha, filterQuality = FilterQuality.None)
                    }
                } else {
                    drawImage(bmp, dstOffset = tl, dstSize = sz, alpha = alpha, filterQuality = FilterQuality.None)
                }
            }
        }

        // Enemies & Bosses (with living bobbing, banking tilt, hit recoil & phase-lock shield)
        var bossEntity: CombatEnemy? = null
        for (i in engine.enemies.indices) {
            val e = engine.enemies[i]
            val bobY = if (e.kind == 3) sin(engine.elapsed * 2.8f + e.phaseSeed) * 4.5f * d else sin(engine.elapsed * 5.2f + e.phaseSeed) * 2.5f * d
            val recoilY = if (e.hitFlash > 0f) -2.8f * d else 0f
            val drawY = e.y + bobY + recoilY
            val tiltDeg = (e.vx / (140f * d)).coerceIn(-1f, 1f) * 11f

            if (e.kind == 3) {
                bossEntity = e
                val bId = e.bossId

                // Orbiting energy wisps around all Bosses
                for (wIdx in 0 until 4) {
                    val wa = engine.elapsed * 2.2f + wIdx * 1.5708f
                    val wr = (if (bId != null) 66f else 48f) * d
                    val wx = e.x + cos(wa) * wr
                    val wy = drawY + sin(wa) * wr * 0.45f
                    val ws = 4.5f * d
                    val wCol = if (e.bossPhase >= 2) c.danger else c.signal
                    drawRect(wCol.copy(alpha = 0.72f), Offset(wx - ws * 0.5f, wy - ws * 0.5f), Size(ws, ws))
                }

                // Boss magic circles
                if (bId == "crimson_witch" && e.bossPhase >= 2) {
                    drawBossMagicCircle(e.x, drawY, (if (e.bossPhase >= 3) 88f else 70f) * d, engine.bossMagicCircleAngle, Color(0xFFF43F5E), Color(0xFFFDE047), d)
                } else if (bId == "moyin" || bId == "clock_reaper") {
                    drawBossMagicCircle(e.x, drawY, (if (bId == "moyin") 90f else 72f) * d, engine.bossMagicCircleAngle, Color(0xFFC084FC), Color(0xFFE879F9), d)
                }

                // Phase-lock shimmering barrier when invulnBossTimer > 0
                if (e.invulnBossTimer > 0f) {
                    val lockR = (if (bId != null) 74f else 50f) * d
                    drawCircle(Color(0xFF22D3EE).copy(alpha = 0.25f + 0.2f * sin(engine.elapsed * 24f)), lockR, Offset(e.x, drawY))
                    drawCircle(Color(0xFFFACC15), lockR, Offset(e.x, drawY), style = Stroke(2.5f * d))
                }

                if (e.state == 1) {
                    val prog = (e.stateTimer / 0.35f).coerceIn(0f, 1f)
                    drawCircle(c.danger.copy(alpha = 0.72f), (30f + prog * 16f) * d, Offset(e.x, drawY), style = Stroke(2.4f * d))
                }
                if (e.state == 4) {
                    drawLine(c.danger.copy(alpha = 0.65f), Offset(e.x, drawY), Offset(e.targetX, e.targetY), strokeWidth = 2.4f * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * d, 6f * d), 0f))
                }
                if (e.state == 9) {
                    val pr = (34f + 8f * sin(engine.elapsed * 18f)) * d
                    val tgt = Offset(e.targetX, e.targetY)
                    drawCircle(Color(0xFFEF4444).copy(alpha = 0.25f), pr, tgt)
                    drawCircle(Color(0xFFEF4444), pr, tgt, style = Stroke(2.4f * d))
                    drawLine(Color(0xFFFCA5A5), Offset(tgt.x - pr, tgt.y), Offset(tgt.x + pr, tgt.y), strokeWidth = 1.6f * d)
                    drawLine(Color(0xFFFCA5A5), Offset(tgt.x, tgt.y - pr), Offset(tgt.x, tgt.y + pr), strokeWidth = 1.6f * d)
                }
                if (e.state == 8) {
                    e.laneXs?.forEach { lx ->
                        drawLine(Color(0xFFFACC15).copy(alpha = 0.80f), Offset(lx, 0f), Offset(lx, size.height), strokeWidth = 2.6f * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * d, 6f * d), 0f))
                    }
                    e.laneYs?.forEach { ly ->
                        drawLine(Color(0xFFFEF08A).copy(alpha = 0.80f), Offset(0f, ly), Offset(size.width, ly), strokeWidth = 2.6f * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * d, 6f * d), 0f))
                    }
                }

                val bmp = if (bId != null) artCache.bosses[bId] else null
                val bDef = if (bId != null) WAR_BOSSES[bId] else null
                if (bId == "dreadnought") {
                    if (bmp != null) {
                        val dstW = size.width.roundToInt().coerceAtLeast(1)
                        val dstH = (dstW * (bmp.height.toFloat() / bmp.width.toFloat())).roundToInt().coerceAtLeast(1)
                        val tl = IntOffset(0, (drawY - dstH * 0.45f).roundToInt())
                        val sz = IntSize(dstW, dstH)
                        drawImage(bmp, dstOffset = tl, dstSize = sz, alpha = e.alpha.coerceIn(0f, 1f), filterQuality = FilterQuality.None)
                        if (e.hitFlash > 0f) {
                            drawImage(bmp, dstOffset = tl, dstSize = sz, alpha = e.alpha.coerceIn(0f, 1f), colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.65f), BlendMode.SrcAtop), filterQuality = FilterQuality.None)
                        }
                    } else {
                        drawDreadnoughtCarrier(size.width, drawY, d, e.bossPhase, e.hitFlash, engine.elapsed)
                    }
                } else if (bmp != null && bDef != null) {
                    val dstW = (bDef.drawWidthDp * d).roundToInt().coerceAtLeast(1)
                    val dstH = (dstW * (bmp.height.toFloat() / bmp.width.toFloat())).roundToInt().coerceAtLeast(1)
                    val tl = IntOffset((e.x - dstW * 0.5f).roundToInt(), (drawY - dstH * 0.5f).roundToInt())
                    val sz = IntSize(dstW, dstH)
                    drawImage(bmp, dstOffset = tl, dstSize = sz, alpha = e.alpha.coerceIn(0f, 1f), filterQuality = FilterQuality.None)
                    if (e.hitFlash > 0f) {
                        drawImage(bmp, dstOffset = tl, dstSize = sz, alpha = e.alpha.coerceIn(0f, 1f), colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.65f), BlendMode.SrcAtop), filterQuality = FilterQuality.None)
                    }
                } else {
                    if (engine.bossEnraged) {
                        drawCircle(c.danger.copy(alpha = 0.16f + 0.08f * sin(engine.elapsed * 8f)), 42f * d, Offset(e.x, drawY))
                    }
                    drawXunmengBoss(e.x, drawY, 3.8f * d, c.signal, e.hitFlash, engine.bossEnraged)
                }
            } else {
                if ((e.kind == 5 || e.kind == 9) && e.state == 2) {
                    drawLine(
                        color = (if (e.kind == 9) Color(0xFFEF4444) else c.danger).copy(alpha = 0.52f),
                        start = Offset(e.x, drawY),
                        end = Offset(e.targetX, e.targetY),
                        strokeWidth = (if (e.kind == 9) 2.4f else 1.8f) * d,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f * d, 5f * d), 0f)
                    )
                }

                if (e.kind == 7 && engine.initializedPos) {
                    val dist = hypot(engine.playerX - e.x, engine.playerY - e.y)
                    if (dist < 115f * d) {
                        val pulseSz = 30f * d
                        drawRect(Color(0xFFEF4444).copy(alpha = 0.45f + 0.35f * sin(engine.elapsed * 26f)), Offset(e.x - pulseSz * 0.5f, drawY - pulseSz * 0.5f), Size(pulseSz, pulseSz), style = Stroke(2f * d))
                    }
                }

                val eBmp = artCache.sprites.enemies[e.kind] ?: artCache.sprites.enemies[0]
                if (eBmp != null) {
                    val pulseScale = if (e.kind == 8) 1f + 0.08f * sin(engine.elapsed * 7f + e.phaseSeed) else 1f
                    val wDp = when (e.kind) {
                        2 -> 38f
                        5, 6, 9 -> 36f
                        10 -> 32f
                        8 -> 30f
                        4, 1 -> 28f
                        7 -> 26f
                        else -> 28f
                    } * pulseScale
                    val dstW = (wDp * d).roundToInt().coerceAtLeast(2)
                    val dstH = (dstW * (eBmp.height.toFloat() / eBmp.width.toFloat())).roundToInt().coerceAtLeast(2)
                    val tl = IntOffset((e.x - dstW * 0.5f).roundToInt(), (drawY - dstH * 0.5f).roundToInt())
                    val sz = IntSize(dstW, dstH)
                    rotate(tiltDeg, Offset(e.x, drawY)) {
                        drawImage(eBmp, dstOffset = tl, dstSize = sz, filterQuality = FilterQuality.None)
                        if (e.hitFlash > 0f) {
                            drawImage(eBmp, dstOffset = tl, dstSize = sz, colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.72f), BlendMode.SrcAtop), filterQuality = FilterQuality.None)
                        }
                    }
                }

                if (e.kind == 6 && e.frontShieldHp > 0) {
                    val sw = 36f * d
                    val sh = 4f * d
                    val sy = drawY + 18f * d
                    drawRect(Color(0xFF0E7490), Offset(e.x - sw * 0.5f - 1.5f * d, sy - 1f * d), Size(sw + 3f * d, sh + 2f * d))
                    drawRect(Color(0xFF38BDF8), Offset(e.x - sw * 0.5f, sy), Size(sw, sh))
                    drawRect(Color(0xFFE0F2FE), Offset(e.x - sw * 0.35f, sy + 0.5f * d), Size(sw * 0.7f, sh * 0.35f))
                }

                if (e.hp < e.maxHp) {
                    val barW = when (e.kind) {
                        5, 6, 9, 2 -> 34f * d
                        else -> 24f * d
                    }
                    val barH = 3.5f * d
                    val ratio = (e.hp.toFloat() / e.maxHp.toFloat()).coerceIn(0f, 1f)
                    val topY = drawY - (if (e.kind == 2 || e.kind == 5 || e.kind == 6 || e.kind == 9) 22f else 17f) * d
                    val px = 1.5f * d
                    drawRect(Color(0xFF050712), Offset(e.x - barW * 0.5f - px, topY - px), Size(barW + px * 2f, barH + px * 2f))
                    drawRect(c.borderStrong, Offset(e.x - barW * 0.5f, topY), Size(barW, barH))
                    val barColor = if (e.kind == 6 && e.frontShieldHp > 0) Color(0xFF38BDF8) else c.danger
                    drawRect(barColor, Offset(e.x - barW * 0.5f, topY), Size(barW * ratio, barH))
                }
            }
        }

        // Jagged pixel lightning arcs
        for (i in engine.lightningArcs.indices) {
            val la = engine.lightningArcs[i]
            val a = (la.life / la.maxLife).coerceIn(0f, 1f)
            for (pIdx in 0 until la.points.size - 1) {
                val (x1, y1) = la.points[pIdx]
                val (x2, y2) = la.points[pIdx + 1]
                drawLine(la.color.copy(alpha = a), Offset(x1, y1), Offset(x2, y2), strokeWidth = 3.2f * d)
                drawLine(Color.White.copy(alpha = a * 0.9f), Offset(x1, y1), Offset(x2, y2), strokeWidth = 1.4f * d)
            }
        }

        // Pixel sparks
        for (i in engine.sparks.indices) {
            val sp = engine.sparks[i]
            val a = (sp.life / sp.maxLife).coerceIn(0f, 1f)
            drawRect(sp.color.copy(alpha = a), Offset(sp.x - sp.sizePx * 0.5f, sp.y - sp.sizePx * 0.5f), Size(sp.sizePx, sp.sizePx))
        }

        // Summoned Wingmen (老张一号 10s allies)
        for (i in engine.wingmen.indices) {
            val w = engine.wingmen[i]
            val wx = engine.playerX + w.sideOffsetDp * d
            val wy = engine.playerY + w.yOffsetDp * d
            val wBmp = artCache.ships[w.shipId]
            val fade = minOf(1f, w.life * 2f) * minOf(1f, (w.maxLife - w.life) * 4f + 0.3f)
            if (w.maxLife - w.life < 0.25f) {
                drawLine(Color(0xFF22D3EE).copy(alpha = fade * 0.7f), Offset(wx, 0f), Offset(wx, wy), strokeWidth = 2.5f * d)
            }
            if (wBmp != null) {
                val dw = (32f * d).roundToInt()
                val dh = (dw * (wBmp.height.toFloat() / wBmp.width.toFloat())).roundToInt()
                drawShipPixelFlames(w.shipId, wx, wy + dh * 0.44f, d, frameTick, boosted = true, scale = 0.62f)
                drawImage(wBmp, dstOffset = IntOffset((wx - dw * 0.5f).roundToInt(), (wy - dh * 0.5f).roundToInt()), dstSize = IntSize(dw, dh), alpha = fade, filterQuality = FilterQuality.None)
            }
        }

        // Orbiting companion drones / satellites for developer & elite ships
        if (engine.initializedPos && engine.hp > 0 && engine.stats.shipId in setOf("goziwar", "neko", "kingair", "ufo", "seraph", "zheng", "kagero", "full", "zhizixing")) {
            val droneCount = when (engine.stats.shipId) {
                "zhizixing" -> 4
                "kingair", "ufo", "full" -> 3
                else -> 2
            }
            val droneCol = when (engine.stats.shipId) {
                "zhizixing" -> Color(0xFFE879F9)
                "goziwar", "neko" -> Color(0xFFF472B6)
                "kagero" -> Color(0xFFF97316)
                "full" -> Color(0xFF10B981)
                "zheng" -> Color(0xFF22D3EE)
                "kingair", "seraph" -> Color(0xFFFACC15)
                else -> Color(0xFFC084FC)
            }
            for (k in 0 until droneCount) {
                val ang = engine.elapsed * (if (engine.stats.shipId == "zhizixing") 3.4f else 2.6f) + k * (6.28318f / droneCount)
                val rx = if (engine.stats.shipId == "zhizixing") 42f else 34f
                val ry = if (engine.stats.shipId == "zhizixing") 22f else 18f
                val dx = engine.playerX + cos(ang) * rx * d
                val dy = engine.playerY + sin(ang) * ry * d
                val ds = if (engine.stats.shipId == "zhizixing") 7.5f * d else 6f * d
                if (engine.stats.shipId == "zhizixing") {
                    drawLine(Color(0xFFFACC15).copy(alpha = 0.42f), Offset(engine.playerX, engine.playerY), Offset(dx, dy), strokeWidth = 1.6f * d)
                }
                drawRect(Color(0xFF050712), Offset(dx - ds * 0.65f, dy - ds * 0.65f), Size(ds * 1.3f, ds * 1.3f))
                drawRect(droneCol, Offset(dx - ds * 0.5f, dy - ds * 0.5f), Size(ds, ds))
                drawRect(Color.White, Offset(dx - ds * 0.2f, dy - ds * 0.2f), Size(ds * 0.4f, ds * 0.4f))
            }
        }

        // Co-op P2 Teammate Ship (LAN Duo Mode)
        if (engine.coopActive && engine.p2Active && engine.p2Hp > 0) {
            val p2Bmp = artCache.ships[engine.p2ShipId]
            val p2x = engine.p2X
            val p2y = engine.p2Y
            drawCircle(Color(0xFF34D399).copy(alpha = 0.30f), 26f * d, Offset(p2x, p2y), style = Stroke(1.8f * d))
            if (p2Bmp != null) {
                val dw = (48f * d).roundToInt().coerceAtLeast(1)
                val dh = (dw * (p2Bmp.height.toFloat() / p2Bmp.width.toFloat())).roundToInt().coerceAtLeast(1)
                drawShipPixelFlames(engine.p2ShipId, p2x, p2y + dh * 0.44f, d, frameTick, boosted = false, scale = 0.92f)
                drawImage(
                    image = p2Bmp,
                    dstOffset = IntOffset((p2x - dw * 0.5f).roundToInt(), (p2y - dh * 0.5f).roundToInt()),
                    dstSize = IntSize(dw, dh),
                    alpha = 0.92f,
                    filterQuality = FilterQuality.None
                )
            }
            // Teammate mini HP bar
            val bw = 34f * d
            val bh = 3.5f * d
            val ratio = (engine.p2Hp.toFloat() / engine.p2MaxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val by = p2y - 31f * d
            drawRect(Color(0xFF050712), Offset(p2x - bw * 0.5f - d, by - d), Size(bw + 2f * d, bh + 2f * d))
            drawRect(Color(0xFF34D399), Offset(p2x - bw * 0.5f, by), Size(bw * ratio, bh))
            dmgTextPaint.isAntiAlias = false
            dmgTextPaint.textSize = 9.5f * d
            dmgTextPaint.style = Paint.Style.FILL
            dmgTextPaint.color = Color(0xFF6EE7B7).toArgb()
            drawContext.canvas.nativeCanvas.drawText("队友", p2x, by - 4f * d, dmgTextPaint)
        }

        // Muzzle flashes
        for (i in engine.muzzleFlashes.indices) {
            val mf = engine.muzzleFlashes[i]
            val a = (mf.life / mf.maxLife).coerceIn(0f, 1f)
            val s = mf.radius * a * 1.4f
            drawRect(mf.color.copy(alpha = a * 0.75f), Offset(mf.x - s * 0.5f, mf.y - s * 0.25f), Size(s, s * 0.5f))
            drawRect(Color.White.copy(alpha = a * 0.85f), Offset(mf.x - s * 0.2f, mf.y - s * 0.2f), Size(s * 0.4f, s * 0.4f))
        }

        // Player Ship
        val blinkHide = engine.invulnTimer > 0f && ((engine.invulnTimer * 16f).toInt() % 2 == 0)
        if (!blinkHide && engine.initializedPos && engine.hp > 0) {
            if (engine.shield > 0f || engine.burstTimer > 0f) {
                val ringColor = (if (engine.burstTimer > 0f) c.warning else Color(0xFF22D3EE)).copy(alpha = 0.68f)
                val hr = 28f * d
                val bl = 9f * d
                val t = 2.2f * d
                val l = engine.playerX - hr
                val r = engine.playerX + hr
                val top = engine.playerY - hr
                val bot = engine.playerY + hr
                drawRect(ringColor, Offset(l, top), Size(bl, t))
                drawRect(ringColor, Offset(l, top), Size(t, bl))
                drawRect(ringColor, Offset(r - bl, top), Size(bl, t))
                drawRect(ringColor, Offset(r - t, top), Size(t, bl))
                drawRect(ringColor, Offset(l, bot - t), Size(bl, t))
                drawRect(ringColor, Offset(l, bot - bl), Size(t, bl))
                drawRect(ringColor, Offset(r - bl, bot - t), Size(bl, t))
                drawRect(ringColor, Offset(r - t, bot - bl), Size(t, bl))
            }
            val shipBmp = artCache.ships[engine.stats.shipId]
            val boosted = engine.burstTimer > 0f || engine.overdriveTimer > 0f
            if (shipBmp != null) {
                val dstW = (52f * d).roundToInt().coerceAtLeast(1)
                val dstH = (dstW * (shipBmp.height.toFloat() / shipBmp.width.toFloat())).roundToInt().coerceAtLeast(1)
                drawShipPixelFlames(
                    shipId = engine.stats.shipId,
                    centerX = engine.playerX,
                    bottomY = engine.playerY + dstH * 0.44f,
                    d = d,
                    frameTick = frameTick,
                    boosted = boosted
                )
                drawImage(
                    image = shipBmp,
                    dstOffset = IntOffset((engine.playerX - dstW * 0.5f).roundToInt(), (engine.playerY - dstH * 0.5f).roundToInt()),
                    dstSize = IntSize(dstW, dstH),
                    filterQuality = FilterQuality.None
                )
            } else {
                val px = 2.6f * d
                drawShipPixelFlames(
                    shipId = "laozhang",
                    centerX = engine.playerX,
                    bottomY = engine.playerY + 7.2f * px,
                    d = d,
                    frameTick = frameTick,
                    boosted = boosted
                )
                drawLaozhangShip(engine.playerX, engine.playerY, px)
            }
        }

        // Speech bubbles
        if (bossEntity != null && engine.bossLine != null && engine.bossLineTimer > 0f) {
            drawSpeechBubble(
                text = engine.bossLine!!,
                centerX = bossEntity.x,
                centerY = bossEntity.y + (if (bossEntity.bossId != null) 64f else 44f) * d,
                timeLeft = engine.bossLineTimer,
                screenW = size.width,
                d = d,
                paint = bubbleTextPaint,
                surfaceColor = c.surfaceElevated,
                borderColor = c.borderStrong,
                textColor = c.textPrimary
            )
        }
        if (engine.initializedPos && engine.pilotLine != null && engine.pilotLineTimer > 0f) {
            drawSpeechBubble(
                text = engine.pilotLine!!,
                centerX = engine.playerX,
                centerY = engine.playerY - 46f * d,
                timeLeft = engine.pilotLineTimer,
                screenW = size.width,
                d = d,
                paint = bubbleTextPaint,
                surfaceColor = c.surfaceElevated,
                borderColor = c.borderStrong,
                textColor = c.textPrimary
            )
        }

        // Crisp 16-bit Pixel Floating Text (hard non-AA outline pass + fill pass)
        dmgTextPaint.isAntiAlias = false
        for (i in engine.damageFloats.indices) {
            val df = engine.damageFloats[i]
            val a = (df.life / df.maxLife).coerceIn(0f, 1f)
            dmgTextPaint.textSize = (if (df.isLarge) 12.5f else 10.5f) * d
            dmgTextPaint.style = Paint.Style.STROKE
            dmgTextPaint.strokeWidth = 3f * d
            dmgTextPaint.color = Color(0xFF050712).copy(alpha = a).toArgb()
            drawContext.canvas.nativeCanvas.drawText(df.text, df.x, df.y, dmgTextPaint)
            dmgTextPaint.style = Paint.Style.FILL
            dmgTextPaint.color = df.color.copy(alpha = a).toArgb()
            drawContext.canvas.nativeCanvas.drawText(df.text, df.x, df.y, dmgTextPaint)
        }
    }
}
