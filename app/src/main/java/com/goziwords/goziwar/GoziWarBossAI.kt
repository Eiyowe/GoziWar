package com.goziwords.goziwar

import androidx.compose.ui.graphics.Color
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/* ==================== Endless Boss: 迅猛怪 ==================== */

internal fun GoziWarEngine.spawnXunmengBoss() {
    val d = density
    val bossTier = ((wave / 4).coerceAtLeast(1) + if (wave >= 12) (wave / 12) else 0).coerceAtLeast(1)
    val scaleFactor = bossTier + 0.16f * (bossTier - 1) * (bossTier - 1)
    val hpTotal = (12500f * scaleFactor * difficulty.hpMul).roundToInt().coerceAtLeast(10500)
    bossIdState = null
    bossName = if (bossTier == 1) "迅猛怪" else "迅猛怪 Lv.$bossTier"
    bossMaxHp = hpTotal
    bossHp = hpTotal
    bossEnraged = false
    bossPhase = 1
    bossMaxPhases = 2
    bossPhaseTitle = "点名巡逻"
    bossActive = true
    bossDashCooldown = 0f
    bossLowHpQuoted = false
    bossIdleLineTimer = 6f + Random.nextFloat() * 4f
    warningBanner = "⚠ BOSS 来袭 · $bossName"
    warningTimer = 2.1f
    sayBoss(XUNMENG_ENTER_LINES[Random.nextInt(XUNMENG_ENTER_LINES.size)])
    sayPilot("boss", ignoreCooldown = true)
    enemies.add(
        CombatEnemy(
            id = nextEnemyId++,
            x = width * 0.5f,
            y = -48f * d,
            vx = 0f,
            vy = 105f * d,
            hp = hpTotal,
            maxHp = hpTotal,
            kind = 3,
            bossId = null,
            fireTimer = 1.15f,
            state = -1,
            targetX = width * 0.5f,
            targetY = height * 0.20f
        )
    )
}

internal fun GoziWarEngine.pickXunmengAttack(enraged: Boolean, lastAtk: Int): Int {
    val candidates = if (enraged) {
        listOfNotNull(
            0 to 25,
            1 to 20,
            2 to 15,
            3 to 15,
            4 to 15,
            if (bossDashCooldown <= 0f) 5 to 18 else null
        )
    } else {
        listOf(0 to 40, 1 to 30, 2 to 15, 3 to 15)
    }.filter { it.first != lastAtk }

    val total = candidates.sumOf { it.second }.coerceAtLeast(1)
    var r = Random.nextInt(total)
    for ((atk, w) in candidates) {
        if (r < w) return atk
        r -= w
    }
    return candidates.first().first
}

internal fun GoziWarEngine.executeXunmengAttack(
    e: CombatEnemy,
    atk: Int,
    enragedNow: Boolean,
    d: Float,
    bulletSpeedScale: Float,
    warningColor: Color,
    dangerColor: Color
) {
    val bossTier = (wave / 3).coerceAtLeast(1)
    val orbDmg = ((14 + bossTier * 3) * difficulty.dmgMul).roundToInt()
    val aimAngle = atan2((playerY - e.y).coerceAtLeast(20f * d), playerX - e.x)

    when (atk) {
        0 -> {
            val spd = 215f * d * bulletSpeedScale
            val randOff = (Random.nextFloat() * 2f - 1f) * 0.08f
            val deltas = if (enragedNow) floatArrayOf(-0.48f, -0.24f, 0f, 0.24f, 0.48f)
            else floatArrayOf(-0.24f, 0f, 0.24f)
            for (delta in deltas) {
                val a = aimAngle + delta + randOff
                pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 18f * d, cos(a) * spd, sin(a) * spd, orbDmg, 4.8f * d, dangerColor, BulletStyle.CHALK))
            }
        }
        1 -> {
            val spd = 175f * d * bulletSpeedScale
            val centerAngle = 1.5708f + (aimAngle - 1.5708f) * 0.5f
            for (delta in floatArrayOf(-0.56f, -0.28f, 0f, 0.28f, 0.56f)) {
                val a = centerAngle + delta
                pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 18f * d, cos(a) * spd, sin(a) * spd, (orbDmg - 2).coerceAtLeast(1), 4.6f * d, warningColor, BulletStyle.PETAL))
            }
        }
        2 -> {
            val spd = 110f * d * bulletSpeedScale
            val ringDmg = ((14 + bossTier * 2) * difficulty.dmgMul).roundToInt()
            for (delta in floatArrayOf(-0.3f, 0.3f)) {
                val a = aimAngle + delta
                pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 16f * d, cos(a) * spd, sin(a) * spd, ringDmg, 9f * d, dangerColor, BulletStyle.RING, splitTimer = 1.1f))
            }
        }
        3 -> {
            val spd = 150f * d * bulletSpeedScale
            val starDmg = (orbDmg * 0.55f).roundToInt().coerceAtLeast(1)
            for (delta in floatArrayOf(-0.45f, 0.45f)) {
                val a = aimAngle + delta
                pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 16f * d, cos(a) * spd, sin(a) * spd, starDmg, 5.2f * d, warningColor, BulletStyle.STAR, homingTime = 1.3f, homingTurn = 2.2f))
            }
        }
        4 -> {
            val step = e.patternStep++
            val offset = step * 0.42f
            val spd = 175f * d * bulletSpeedScale
            val cnt = 10 + difficulty.densityAdd
            for (k in 0 until cnt) {
                val ang = offset + k * (6.28318f / cnt)
                pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 12f * d, cos(ang) * spd, sin(ang) * spd, orbDmg, 4.4f * d, dangerColor, BulletStyle.NEEDLE))
            }
            if (enemies.size + pendingEnemies.size < 4) {
                val hpScale = 1f + (wave - 1) * 0.35f
                pendingEnemies.add(createEnemy(0, if (step % 2 == 0) width * 0.22f else width * 0.78f, -20f * d, 0f, 135f * d, hpScale, d))
            }
        }
    }
}

internal fun GoziWarEngine.stepXunmengBoss(
    e: CombatEnemy,
    dt: Float,
    d: Float,
    bulletSpeedScale: Float,
    warningColor: Color,
    dangerColor: Color
) {
    val pad = 42f * d
    val enragedNow = e.hp <= (e.maxHp * 0.50f).roundToInt() + 2
    if (enragedNow && !bossEnraged) {
        bossEnraged = true
        bossPhase = 2
        e.bossPhase = 2
        e.invulnBossTimer = 2.0f
        bossPhaseTitle = "怒火批卷"
        warningBanner = "迅猛怪 锁血转阶段 · 怒火批卷！"
        warningTimer = 2.0f
        triggerShake(7f, 0.35f)
        sfx?.invoke(GwSfx.PHASE)
        enemyBullets.clear()
        pendingEnemyBullets.clear()
        shockwaves.add(ShockwaveRing(e.x, e.y, 12f * d, 110f * d, 0.48f, 0.48f, Color(0xFFF43F5E)))
        shockwaves.add(ShockwaveRing(e.x, e.y, 6f * d, 75f * d, 0.36f, 0.36f, Color(0xFFFACC15)))
        spawnBurst(e.x, e.y, warningColor, 20)
        drops.add(CombatDrop((e.x - 16f * d).coerceIn(24f * d, width - 24f * d), e.y, -20f * d, 95f * d, DropKind.HEAL, 26))
        drops.add(CombatDrop((e.x + 16f * d).coerceIn(24f * d, width - 24f * d), e.y, 20f * d, 95f * d, DropKind.OVERDRIVE, 1))
        sayBoss(XUNMENG_ENRAGE_LINES[Random.nextInt(XUNMENG_ENRAGE_LINES.size)])
        sfx?.invoke(GwSfx.PHASE)
    }
    if (!bossLowHpQuoted && e.hp > 0 && e.hp < e.maxHp * 0.20f) {
        bossLowHpQuoted = true
        sayBoss("这……这不可能！")
    }
    bossHp = e.hp.coerceAtLeast(0)
    bossMaxHp = e.maxHp

    bossIdleLineTimer -= dt
    if (bossIdleLineTimer <= 0f) {
        bossIdleLineTimer = 6f + Random.nextFloat() * 4f
        if (bossLine == null && Random.nextFloat() < 0.35f) {
            sayBoss(XUNMENG_IDLE_LINES[Random.nextInt(XUNMENG_IDLE_LINES.size)])
        }
    }

    when (e.state) {
        -1 -> {
            val entryY = height * 0.20f
            e.y = (e.y + e.vy * dt).coerceAtMost(entryY)
            if (e.y >= entryY) {
                e.state = 0
                e.stateTimer = 0f
            }
        }
        0 -> {
            e.stateTimer -= dt
            if (e.stateTimer <= 0f || hypot(e.targetX - e.x, e.targetY - e.y) < 8f * d) {
                val randX = pad + Random.nextFloat() * (width - pad * 2f).coerceAtLeast(1f)
                e.targetX = (randX * 0.6f + playerX * 0.4f).coerceIn(pad, (width - pad).coerceAtLeast(pad))
                e.targetY = height * (0.14f + Random.nextFloat() * 0.12f)
                e.stateTimer = if (enragedNow) 0.8f + Random.nextFloat() * 0.7f else 1.2f + Random.nextFloat() * 1.2f
            }
            val ease = (2.2f * dt).coerceIn(0f, 1f)
            e.x += (e.targetX - e.x) * ease
            e.y += (e.targetY - e.y) * ease

            e.fireTimer -= dt * difficulty.fireRateMul
            if (e.fireTimer <= 0f) {
                val atk = pickXunmengAttack(enragedNow, e.lastAttack)
                e.pendingAttack = atk
                e.lastAttack = atk
                if (atk == 5) {
                    e.state = 4
                    e.stateTimer = 1.0f
                    e.targetX = playerX.coerceIn(pad, (width - pad).coerceAtLeast(pad))
                    e.targetY = minOf(playerY - 110f * d, height * 0.58f).coerceAtLeast(height * 0.25f)
                    warningBanner = "迅猛怪 蓄力冲刺！"
                    warningTimer = 1.3f
                    sayBoss(XUNMENG_DASH_LINES[Random.nextInt(XUNMENG_DASH_LINES.size)])
                    bossDashCooldown = 6.0f
                } else {
                    e.state = 1
                    e.stateTimer = 0.35f
                }
            }
        }
        1 -> {
            e.stateTimer -= dt
            if (e.stateTimer <= 0f) {
                executeXunmengAttack(e, e.pendingAttack, enragedNow, d, bulletSpeedScale, warningColor, dangerColor)
                e.state = 0
                e.fireTimer = if (enragedNow) 0.85f + Random.nextFloat() * 0.3f else 1.20f + Random.nextFloat() * 0.35f
            }
        }
        4 -> {
            e.stateTimer -= dt
            if (e.stateTimer <= 0f) e.state = 2
        }
        2 -> {
            val dx = e.targetX - e.x
            val dy = e.targetY - e.y
            val dist = hypot(dx, dy)
            val stepDist = 520f * d * dt
            if (dist <= maxOf(12f * d, stepDist)) {
                e.x = e.targetX
                e.y = e.targetY
                e.state = 3
                e.targetX = (e.x * 0.5f + width * 0.25f).coerceIn(pad, (width - pad).coerceAtLeast(pad))
                e.targetY = height * (0.14f + Random.nextFloat() * 0.12f)
            } else {
                e.x += (dx / dist) * stepDist
                e.y += (dy / dist) * stepDist
                if (Random.nextFloat() < 0.65f) spawnBurst(e.x, e.y, dangerColor, 1)
            }
        }
        3 -> {
            val dx = e.targetX - e.x
            val dy = e.targetY - e.y
            val dist = hypot(dx, dy)
            val stepDist = 260f * d * dt
            if (dist <= maxOf(12f * d, stepDist)) {
                e.x = e.targetX
                e.y = e.targetY
                e.state = 0
                e.fireTimer = 0.9f
                e.stateTimer = 0.8f
            } else {
                e.x += (dx / dist) * stepDist
                e.y += (dy / dist) * stepDist
            }
        }
    }
}

/* ==================== 6 Image Bosses (World 1 & World 2) ==================== */

internal fun GoziWarEngine.spawnImageBoss(bossId: String, endlessTier: Int = 1) {
    val def = WAR_BOSSES[bossId] ?: return
    val d = density
    val tierMul = if (mode == GameMode.ENDLESS) {
        val t = (wave / 4).coerceAtLeast(1)
        0.95f + (t - 1) * 0.72f + ((t - 1) * (t - 1)) * 0.18f + (endlessTier - 1) * 0.85f
    } else 1.0f
    val scaledHp = (def.hp * difficulty.hpMul * tierMul).roundToInt().coerceAtLeast(8000)
    bossIdState = bossId
    bossName = def.name
    bossMaxHp = scaledHp
    bossHp = scaledHp
    bossEnraged = false
    bossPhase = 1
    bossMaxPhases = if (def.isFinal) 3 else 2
    bossPhaseTitle = def.phaseNames.firstOrNull() ?: ""
    bossActive = true
    bossLowHpQuoted = false
    crimsonBackdropAlpha = 0f
    warningBanner = "⚠ BOSS 来袭 · ${def.name}"
    warningTimer = 2.3f
    if (def.introLines.isNotEmpty()) {
        sayBoss(def.introLines[Random.nextInt(def.introLines.size)])
    }
    sayPilot("boss", ignoreCooldown = true)
    enemies.add(
        CombatEnemy(
            id = nextEnemyId++,
            x = width * 0.5f,
            y = -68f * d,
            vx = 0f,
            vy = 115f * d,
            hp = scaledHp,
            maxHp = scaledHp,
            kind = 3,
            bossId = bossId,
            bossPhase = 1,
            bossMaxPhases = if (def.isFinal) 3 else 2,
            fireTimer = 1.1f,
            state = -1,
            targetX = width * 0.5f,
            targetY = height * 0.21f
        )
    )
}

private fun pickWeightedNoRepeat(candidates: List<Pair<Int, Int>>, lastAtk: Int): Int {
    val filtered = candidates.filter { it.first != lastAtk }.ifEmpty { candidates }
    val total = filtered.sumOf { it.second }.coerceAtLeast(1)
    var r = Random.nextInt(total)
    for ((atk, w) in filtered) {
        if (r < w) return atk
        r -= w
    }
    return filtered.first().first
}

internal fun GoziWarEngine.stepImageBoss(
    e: CombatEnemy,
    dt: Float,
    d: Float,
    bulletSpeedScale: Float,
    worldDmgMul: Float,
    warningColor: Color,
    dangerColor: Color
) {
    val bId = e.bossId ?: return
    if (bId == "dreadnought") {
        stepDreadnoughtBoss(e, dt, d, bulletSpeedScale, worldDmgMul, warningColor, dangerColor)
        return
    }
    val def = WAR_BOSSES[bId] ?: return
    val pad = (def.drawWidthDp * 0.42f) * d
    val baseDmg = (14 * worldDmgMul).roundToInt().coerceAtLeast(1)

    // Phase transitions
    val hpRatio = e.hp.toFloat() / e.maxHp.coerceAtLeast(1).toFloat()
    val targetPhase = if (def.isFinal) {
        when {
            hpRatio <= 0.34f -> 3
            hpRatio <= 0.67f -> 2
            else -> 1
        }
    } else {
        if (hpRatio <= 0.51f) 2 else 1
    }

    if (targetPhase > e.bossPhase) {
        e.bossPhase = targetPhase
        bossPhase = targetPhase
        bossPhaseTitle = def.phaseNames.getOrElse(targetPhase - 1) { "" }
        bossEnraged = targetPhase >= e.bossMaxPhases
        e.invulnBossTimer = 2.0f
        triggerShake(8.0f, 0.42f)
        sfx?.invoke(GwSfx.PHASE)
        for (eb in enemyBullets) spawnBurst(eb.x, eb.y, warningColor, 2)
        enemyBullets.clear()
        pendingEnemyBullets.clear()
        shockwaves.add(ShockwaveRing(e.x, e.y, 16f * d, 130f * d, 0.55f, 0.55f, Color(0xFFF43F5E)))
        shockwaves.add(ShockwaveRing(e.x, e.y, 8f * d, 90f * d, 0.40f, 0.40f, Color(0xFF22D3EE)))
        spawnBurst(e.x, e.y, warningColor, 24)
        val lineIdx = (targetPhase - 2).coerceIn(0, (def.phaseLines.size - 1).coerceAtLeast(0))
        val phaseLine = def.phaseLines.getOrNull(lineIdx) ?: "${def.name} 进入第 $targetPhase 阶段！"
        warningBanner = if (bossPhaseTitle.isNotEmpty()) "阶段$targetPhase · $bossPhaseTitle" else phaseLine
        warningTimer = 2.2f
        sayBoss(phaseLine)
        if (bId == "crimson_witch" && targetPhase == 3) {
            crimsonBackdropAlpha = 0.15f
        }
        drops.add(CombatDrop((e.x - 16f * d).coerceIn(24f * d, width - 24f * d), e.y, -24f * d, 95f * d, DropKind.HEAL, 28))
        drops.add(CombatDrop((e.x + 16f * d).coerceIn(24f * d, width - 24f * d), e.y, 24f * d, 95f * d, DropKind.OVERDRIVE, 1))
    }

    bossHp = e.hp.coerceAtLeast(0)
    bossMaxHp = e.maxHp

    // Continuous active streams
    if (e.streamTimer > 0f) {
        e.streamTimer = (e.streamTimer - dt).coerceAtLeast(0f)
        e.streamTick -= dt
        if (e.streamTick <= 0f) {
            when (bId) {
                "eye_flower" -> {
                    e.streamTick = if (difficulty == GameDifficulty.HELL) 0.09f else 0.12f
                    e.streamAngle += 0.36f
                    val spd = 175f * d * bulletSpeedScale
                    val cMagenta = Color(0xFFE879F9)
                    pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(e.streamAngle) * spd, sin(e.streamAngle) * spd, baseDmg, 4.8f * d, cMagenta, BulletStyle.PETAL))
                    if (e.bossPhase >= 2) {
                        val revAng = -e.streamAngle + 3.14159f
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(revAng) * spd, sin(revAng) * spd, baseDmg, 4.8f * d, Color(0xFFF43F5E), BulletStyle.PETAL))
                    }
                }
                "crimson_witch" -> { // 终焉之月: 6 rotating radial crescent streams
                    e.streamTick = if (difficulty == GameDifficulty.HELL) 0.11f else 0.14f
                    e.streamAngle += 0.18f
                    val spd = 205f * d * bulletSpeedScale
                    val cPink = Color(0xFFFB7185)
                    for (k in 0 until 6) {
                        val a = e.streamAngle + k * (6.28318f / 6f)
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd, sin(a) * spd, baseDmg + 1, 5.4f * d, cPink, BulletStyle.MOON))
                    }
                }
                "moyin" -> {
                    e.streamTick = if (difficulty == GameDifficulty.HELL) 0.09f else 0.11f
                    e.streamAngle += 0.24f
                    val spd = 230f * d * bulletSpeedScale
                    val cPurple = Color(0xFFA855F7)
                    val arms = if (e.bossPhase >= 3) 4 else 2
                    for (arm in 0 until arms) {
                        val a = e.streamAngle + arm * (6.28318f / arms)
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd, sin(a) * spd, baseDmg + 2, 5.0f * d, cPurple, BulletStyle.NEEDLE))
                    }
                }
            }
        }
    }

    // Movement & Attack State Machine
    when (e.state) {
        -1 -> {
            val entryY = height * 0.20f
            e.y = (e.y + e.vy * dt).coerceAtMost(entryY)
            if (e.y >= entryY) {
                e.state = 0
                e.stateTimer = 0f
                e.targetX = width * 0.5f
                e.targetY = entryY
            }
        }
        0 -> {
            when (bId) {
                "slime_king" -> {
                    e.stateTimer -= dt
                    if (e.stateTimer <= 0f || hypot(e.targetX - e.x, e.targetY - e.y) < 10f * d) {
                        e.targetX = pad + Random.nextFloat() * (width - pad * 2f).coerceAtLeast(1f)
                        e.targetY = height * (0.15f + Random.nextFloat() * 0.11f)
                        e.stateTimer = 1.6f
                    }
                    val ease = (2.0f * dt).coerceIn(0f, 1f)
                    e.x += (e.targetX - e.x) * ease
                    val baseTargetY = e.targetY + sin(elapsed * 5.2f) * 10f * d
                    e.y += (baseTargetY - e.y) * (3.5f * dt).coerceIn(0f, 1f)
                }
                "eye_flower" -> {
                    e.x = width * 0.5f + sin(elapsed * 0.9f) * (width * 0.14f)
                    e.y = height * 0.20f + sin(elapsed * 1.4f) * 8f * d
                }
                "clock_reaper" -> {
                    e.y = height * 0.20f + sin(elapsed * 2.1f) * 7f * d
                }
                "holy_angel" -> {
                    e.stateTimer -= dt
                    if (e.stateTimer <= 0f) {
                        e.targetX = pad + Random.nextFloat() * (width - pad * 2f).coerceAtLeast(1f)
                        e.targetY = height * (0.16f + Random.nextFloat() * 0.08f)
                        e.stateTimer = 2.4f
                    }
                    val ease = (1.3f * dt).coerceIn(0f, 1f)
                    e.x += (e.targetX - e.x) * ease
                    e.y += (e.targetY - e.y) * ease
                }
                else -> {
                    e.stateTimer -= dt
                    if (e.stateTimer <= 0f || hypot(e.targetX - e.x, e.targetY - e.y) < 10f * d) {
                        val randX = pad + Random.nextFloat() * (width - pad * 2f).coerceAtLeast(1f)
                        e.targetX = (randX * 0.65f + playerX * 0.35f).coerceIn(pad, (width - pad).coerceAtLeast(pad))
                        e.targetY = height * (0.15f + Random.nextFloat() * 0.10f)
                        e.stateTimer = if (e.bossPhase >= 3) 1.0f else 1.6f
                    }
                    val ease = (2.0f * dt).coerceIn(0f, 1f)
                    e.x += (e.targetX - e.x) * ease
                    e.y += (e.targetY - e.y) * ease
                }
            }

            e.fireTimer -= dt * difficulty.fireRateMul
            if (e.fireTimer <= 0f) {
                val atk = pickImageBossAttack(bId, e.bossPhase, e.lastAttack)
                e.pendingAttack = atk
                e.lastAttack = atk
                when {
                    bId == "slime_king" && atk == 4 -> { // Slam Jump telegraph 0.75s
                        e.state = 9
                        e.stateTimer = 0.75f
                        e.targetX = playerX.coerceIn(pad, (width - pad).coerceAtLeast(pad))
                        e.targetY = minOf(playerY - 40f * d, height * 0.64f).coerceAtLeast(height * 0.32f)
                        sayBoss("看我泰山压顶！")
                    }
                    bId == "clock_reaper" && atk == 3 -> { // Teleport fade out 0.3s leaving delayed clock bombs
                        e.state = 6
                        e.stateTimer = 0.30f
                        val cClock = Color(0xFFC084FC)
                        val spd = 165f * d * bulletSpeedScale
                        for (k in 0 until 6) {
                            val a = k * (6.28318f / 6f)
                            pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd, sin(a) * spd, baseDmg, 6.2f * d, cClock, BulletStyle.CLOCK, delay = 0.55f))
                        }
                    }
                    bId == "holy_angel" && atk == 0 -> { // Cross light pillars (vertical + horizontal)
                        e.state = 8
                        e.stateTimer = 0.80f
                        val usableW = (width - 60f * d).coerceAtLeast(1f)
                        e.laneXs = floatArrayOf(
                            (playerX + (Random.nextFloat() * 32f - 16f) * d).coerceIn(30f * d, width - 30f * d),
                            30f * d + Random.nextFloat() * usableW,
                            30f * d + Random.nextFloat() * usableW
                        )
                        e.laneYs = if (e.bossPhase >= 2) {
                            floatArrayOf((playerY + (Random.nextFloat() * 40f - 20f) * d).coerceIn(height * 0.35f, height - 40f * d))
                        } else null
                    }
                    else -> {
                        e.state = 1
                        e.stateTimer = 0.35f
                    }
                }
            }
        }
        1 -> {
            e.stateTimer -= dt
            if (e.stateTimer <= 0f) {
                executeImageBossAttack(bId, e, e.pendingAttack, d, bulletSpeedScale, baseDmg, warningColor, dangerColor)
                e.state = 0
                e.fireTimer = when {
                    e.bossPhase >= 3 -> 0.85f + Random.nextFloat() * 0.25f
                    e.bossPhase == 2 -> 1.00f + Random.nextFloat() * 0.30f
                    else -> 1.20f + Random.nextFloat() * 0.35f
                }
            }
        }
        6 -> { // 时钟死神 fade out
            e.stateTimer -= dt
            e.alpha = (e.stateTimer / 0.30f).coerceIn(0f, 1f)
            if (e.stateTimer <= 0f) {
                e.x = pad + Random.nextFloat() * (width - pad * 2f).coerceAtLeast(1f)
                e.y = height * (0.14f + Random.nextFloat() * 0.12f)
                e.state = 7
                e.stateTimer = 0.30f
                spawnBurst(e.x, e.y, Color(0xFFC084FC), 10)
            }
        }
        7 -> { // 时钟死神 fade in
            e.stateTimer -= dt
            e.alpha = (1f - e.stateTimer / 0.30f).coerceIn(0f, 1f)
            if (e.stateTimer <= 0f) {
                e.alpha = 1f
                e.state = 0
                e.fireTimer = 0.55f
            }
        }
        8 -> { // 圣光天使 Cross Light Pillars
            e.stateTimer -= dt
            if (e.stateTimer <= 0f) {
                val spd = 395f * d * bulletSpeedScale
                val cGold = Color(0xFFFDE047)
                e.laneXs?.forEach { lx ->
                    for (row in 0 until 6) {
                        pendingEnemyBullets.add(EnemyBullet(lx, -20f * d - row * 28f * d, 0f, spd, baseDmg + 2, 6.2f * d, cGold, BulletStyle.SHARD))
                    }
                }
                e.laneYs?.forEach { ly ->
                    val fromLeft = Random.nextBoolean()
                    val sx = if (fromLeft) -20f * d else width + 20f * d
                    val vx = if (fromLeft) spd * 0.88f else -spd * 0.88f
                    for (col in 0 until 5) {
                        pendingEnemyBullets.add(EnemyBullet(sx - (if (fromLeft) 1 else -1) * col * 30f * d, ly, vx, 0f, baseDmg + 2, 6.2f * d, cGold, BulletStyle.SHARD))
                    }
                }
                triggerShake(4.5f, 0.22f)
                e.laneXs = null
                e.laneYs = null
                e.state = 0
                e.fireTimer = 1.25f
            }
        }
        9 -> { // 史莱姆王 Slam telegraph -> leap
            e.stateTimer -= dt
            if (e.stateTimer <= 0f) e.state = 10
        }
        10 -> { // 史莱姆王 leaping down at 560dp/s
            val dx = e.targetX - e.x
            val dy = e.targetY - e.y
            val dist = hypot(dx, dy)
            val stepDist = 560f * d * dt
            if (dist <= maxOf(12f * d, stepDist)) {
                e.x = e.targetX
                e.y = e.targetY
                triggerShake(8f, 0.3f)
                val cnt = 10 + difficulty.densityAdd
                val spd = 185f * d * bulletSpeedScale
                val cSlime = Color(0xFFA855F7)
                for (k in 0 until cnt) {
                    val a = k * (6.28318f / cnt)
                    pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd, sin(a) * spd, baseDmg, 6.2f * d, cSlime, BulletStyle.SLIME_SPLAT))
                }
                spawnBurst(e.x, e.y, cSlime, 16)
                e.state = 11
                e.targetX = width * 0.5f + (Random.nextFloat() - 0.5f) * width * 0.3f
                e.targetY = height * 0.20f
            } else {
                e.x += (dx / dist) * stepDist
                e.y += (dy / dist) * stepDist
            }
        }
        11 -> { // 史莱姆王 hopping back up
            val dx = e.targetX - e.x
            val dy = e.targetY - e.y
            val dist = hypot(dx, dy)
            val stepDist = 280f * d * dt
            if (dist <= maxOf(12f * d, stepDist)) {
                e.x = e.targetX
                e.y = e.targetY
                e.state = 0
                e.fireTimer = 0.95f
            } else {
                e.x += (dx / dist) * stepDist
                e.y += (dy / dist) * stepDist
            }
        }
    }
}

private fun pickImageBossAttack(bossId: String, phase: Int, lastAtk: Int): Int {
    val pool = when (bossId) {
        "slime_king" -> listOf(0 to 24, 1 to 24, 2 to 16, 3 to 18, 4 to 18)
        "eye_flower" -> listOf(0 to 32, 1 to 26, 2 to 22, 3 to 20)
        "crimson_witch" -> when (phase) {
            1 -> listOf(0 to 55, 1 to 45)
            2 -> listOf(0 to 20, 1 to 20, 2 to 20, 3 to 20, 6 to 20)
            else -> listOf(0 to 14, 2 to 18, 3 to 18, 4 to 22, 5 to 14, 7 to 14)
        }
        "clock_reaper" -> listOf(0 to 32, 1 to 28, 2 to 20, 3 to 20)
        "holy_angel" -> listOf(0 to 30, 1 to 24, 2 to 24, 3 to 22)
        "moyin" -> when (phase) {
            1 -> listOf(0 to 40, 1 to 35, 6 to 25)
            2 -> listOf(0 to 18, 1 to 18, 2 to 28, 3 to 26, 6 to 10)
            else -> listOf(2 to 18, 3 to 18, 4 to 34, 5 to 30)
        }
        else -> listOf(0 to 100)
    }
    return pickWeightedNoRepeat(pool, lastAtk)
}

internal fun GoziWarEngine.executeImageBossAttack(
    bossId: String,
    e: CombatEnemy,
    atk: Int,
    d: Float,
    bulletSpeedScale: Float,
    baseDmg: Int,
    warningColor: Color,
    dangerColor: Color
) {
    val aimAngle = atan2((playerY - e.y).coerceAtLeast(20f * d), playerX - e.x)
    val dens = difficulty.densityAdd

    when (bossId) {
        "slime_king" -> {
            val cSlime = Color(0xFFA855F7)
            when (atk) {
                0 -> { // Ring of 14+dens BUBBLE
                    val cnt = 14 + dens
                    val spd = 155f * d * bulletSpeedScale
                    for (k in 0 until cnt) {
                        val a = k * (6.28318f / cnt) + e.patternStep * 0.2f
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd, sin(a) * spd, baseDmg, 5.6f * d, cSlime, BulletStyle.BUBBLE))
                    }
                    e.patternStep++
                }
                1 -> { // 3 big BUBBLEs splitting into 5 BUBBLEs
                    val spd = 115f * d * bulletSpeedScale
                    for (delta in floatArrayOf(-0.38f, 0f, 0.38f)) {
                        val a = aimAngle + delta
                        pendingEnemyBullets.add(
                            EnemyBullet(
                                e.x, e.y + 18f * d, cos(a) * spd, sin(a) * spd,
                                baseDmg + 2, 9.5f * d, cSlime, BulletStyle.BUBBLE,
                                splitTimer = 1.0f, splitCount = 5, splitStyle = BulletStyle.BUBBLE, splitSpeedDp = 145f
                            )
                        )
                    }
                }
                2 -> { // Summon Split Slime (kind 8)
                    for (side in floatArrayOf(-40f, 40f)) {
                        if (enemies.size + pendingEnemies.size < 4) {
                            pendingEnemies.add(
                                createEnemy(8, (e.x + side * d).coerceIn(28f * d, width - 28f * d), e.y + 16f * d, 0f, 110f * d, 1.0f, d, tintOverride = cSlime)
                            )
                        }
                    }
                }
                else -> { // Aimed triple SLIME_SPLAT
                    val spd = 205f * d * bulletSpeedScale
                    for (delta in floatArrayOf(-0.24f, 0f, 0.24f)) {
                        val a = aimAngle + delta
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 16f * d, cos(a) * spd, sin(a) * spd, baseDmg, 6.2f * d, cSlime, BulletStyle.SLIME_SPLAT))
                    }
                }
            }
        }
        "eye_flower" -> {
            when (atk) {
                0 -> {
                    e.streamTimer = 1.5f
                    e.streamTick = 0.02f
                    e.streamAngle = aimAngle
                }
                1 -> {
                    val spd = 210f * d * bulletSpeedScale
                    val cEye = Color(0xFFF43F5E)
                    for (delta in floatArrayOf(-0.24f, 0f, 0.24f)) {
                        val a = aimAngle + delta
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd, sin(a) * spd, baseDmg, 6.2f * d, cEye, BulletStyle.EYE))
                    }
                }
                2 -> {
                    val cThorn = Color(0xFFDB2777)
                    val spd = 240f * d * bulletSpeedScale
                    val cnt = 8 + dens
                    for (k in 0 until cnt) {
                        val rx = 24f * d + Random.nextFloat() * (width - 48f * d).coerceAtLeast(1f)
                        val ry = -16f * d - k * 14f * d
                        pendingEnemyBullets.add(EnemyBullet(rx, ry, 0f, spd, baseDmg, 4.6f * d, cThorn, BulletStyle.THORN))
                    }
                }
                else -> { // Thorn Cage: left & right inward THORN volleys
                    val cThorn = Color(0xFFDB2777)
                    val spd = 195f * d * bulletSpeedScale
                    val rows = 4 + dens / 2
                    for (k in 0 until rows) {
                        val py = height * (0.25f + k * 0.14f)
                        pendingEnemyBullets.add(EnemyBullet(-12f * d, py, spd, 22f * d, baseDmg, 4.6f * d, cThorn, BulletStyle.THORN))
                        pendingEnemyBullets.add(EnemyBullet(width + 12f * d, py, -spd, 22f * d, baseDmg, 4.6f * d, cThorn, BulletStyle.THORN))
                    }
                }
            }
        }
        "crimson_witch" -> {
            val cPink = Color(0xFFFB7185)
            val cCrimson = Color(0xFFEF4444)
            when (atk) {
                0 -> { // MOON fans (7+dens)
                    val spd = 195f * d * bulletSpeedScale
                    val half = 3 + dens / 2
                    for (k in -half..half) {
                        val a = aimAngle + k * 0.16f
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 18f * d, cos(a) * spd, sin(a) * spd, baseDmg, 5.8f * d, cPink, BulletStyle.MOON))
                    }
                }
                1 -> { // Double-layer MOON ring
                    val spd = 165f * d * bulletSpeedScale
                    val cnt = 14 + dens
                    val off = e.patternStep++ * 0.2f
                    for (k in 0 until cnt) {
                        val a = off + k * (6.28318f / cnt)
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd, sin(a) * spd, baseDmg, 5.6f * d, cPink, BulletStyle.MOON))
                    }
                }
                2 -> { // 月光追踪 (low damage x0.55)
                    val spd = 155f * d * bulletSpeedScale
                    val lowDmg = (baseDmg * 0.55f).roundToInt().coerceAtLeast(1)
                    for (delta in floatArrayOf(-0.55f, 0f, 0.55f)) {
                        val a = aimAngle + delta
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 12f * d, cos(a) * spd, sin(a) * spd, lowDmg, 5.8f * d, cPink, BulletStyle.MOON, homingTime = 1.2f, homingTurn = 2.1f))
                    }
                }
                3 -> { // 血月领域: 2 concentric ORB rings rotating opposite
                    val spd1 = 135f * d * bulletSpeedScale
                    val spd2 = 175f * d * bulletSpeedScale
                    val cnt = 12 + dens
                    for (k in 0 until cnt) {
                        val a1 = k * (6.28318f / cnt) + 0.15f
                        val a2 = k * (6.28318f / cnt) - 0.15f
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a1) * spd1, sin(a1) * spd1, baseDmg, 4.8f * d, cCrimson, BulletStyle.ORB))
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a2) * spd2, sin(a2) * spd2, baseDmg, 4.4f * d, cPink, BulletStyle.ORB))
                    }
                }
                4 -> { // 终焉之月 6 rotating streams
                    e.streamTimer = 2.0f
                    e.streamTick = 0.02f
                    e.streamAngle = 0f
                }
                5 -> { // Moon rain
                    val spd = 225f * d * bulletSpeedScale
                    for (k in 0 until (10 + dens)) {
                        val rx = 20f * d + Random.nextFloat() * (width - 40f * d).coerceAtLeast(1f)
                        pendingEnemyBullets.add(EnemyBullet(rx, -18f * d - k * 16f * d, 0f, spd, baseDmg, 5.6f * d, cPink, BulletStyle.MOON))
                    }
                }
                6 -> { // 血月之瞳 ambush ring (P2+)
                    val spd = 185f * d * bulletSpeedScale
                    val rad = 75f * d
                    for (k in 0 until 8) {
                        val a = k * (6.28318f / 8f)
                        val bx = (playerX + cos(a) * rad).coerceIn(20f * d, width - 20f * d)
                        val by = (playerY + sin(a) * rad).coerceIn(height * 0.25f, height - 20f * d)
                        val fireA = atan2(playerY - by, playerX - bx)
                        pendingEnemyBullets.add(EnemyBullet(bx, by, cos(fireA) * spd, sin(fireA) * spd, baseDmg, 6.2f * d, cCrimson, BulletStyle.EYE, delay = 0.85f))
                    }
                }
                else -> { // Giant splitting BLOOD_MOON orbs (P3)
                    val spd = 125f * d * bulletSpeedScale
                    for (delta in floatArrayOf(-0.35f, 0.35f)) {
                        val a = aimAngle + delta
                        pendingEnemyBullets.add(
                            EnemyBullet(
                                e.x, e.y + 18f * d, cos(a) * spd, sin(a) * spd,
                                baseDmg + 3, 10.5f * d, cCrimson, BulletStyle.BLOOD_MOON,
                                splitTimer = 1.05f, splitCount = 6, splitStyle = BulletStyle.MOON, splitSpeedDp = 165f
                            )
                        )
                    }
                }
            }
        }
        "clock_reaper" -> {
            val cClock = Color(0xFFC084FC)
            val cPinkShard = Color(0xFFF472B6)
            when (atk) {
                0 -> {
                    val cnt = 12 + dens
                    val spd = 195f * d * bulletSpeedScale
                    val rad = 46f * d
                    for (k in 0 until cnt) {
                        val a = k * (6.28318f / cnt)
                        pendingEnemyBullets.add(EnemyBullet(e.x + cos(a) * rad, e.y + sin(a) * rad, cos(a) * spd, sin(a) * spd, baseDmg, 6.4f * d, cClock, BulletStyle.CLOCK, delay = 0.6f))
                    }
                }
                1 -> {
                    val spd = 215f * d * bulletSpeedScale
                    val half = 3 + dens / 2
                    for (k in -half..half) {
                        val a = aimAngle + k * 0.16f + (Random.nextFloat() - 0.5f) * 0.06f
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 14f * d, cos(a) * spd, sin(a) * spd, baseDmg, 5.4f * d, cPinkShard, BulletStyle.STAR))
                    }
                }
                else -> {
                    timeSlowTimer = 1.0f
                    timeFastTimer = 0f
                    warningBanner = "时钟死神：时间停滞！"
                    warningTimer = 1.6f
                    sayBoss("时间停滞！")
                    val spd = 180f * d * bulletSpeedScale
                    for (k in 0 until (8 + dens)) {
                        val a = k * (6.28318f / (8 + dens))
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd, sin(a) * spd, baseDmg, 5.8f * d, cClock, BulletStyle.CLOCK))
                    }
                }
            }
        }
        "holy_angel" -> {
            val cGold = Color(0xFFFDE047)
            when (atk) {
                1 -> {
                    val cnt = 16 + dens
                    val spd = 185f * d * bulletSpeedScale
                    val off = e.patternStep++ * 0.22f
                    for (k in 0 until cnt) {
                        val a = off + k * (6.28318f / cnt)
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd, sin(a) * spd, baseDmg, 5.2f * d, cGold, BulletStyle.SHARD))
                    }
                }
                2 -> {
                    val spd = 285f * d * bulletSpeedScale
                    for (delta in floatArrayOf(-0.20f, 0f, 0.20f)) {
                        val a = aimAngle + delta
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 18f * d, cos(a) * spd, sin(a) * spd, baseDmg + 2, 6.2f * d, cGold, BulletStyle.SHARD))
                    }
                }
                else -> { // 6 hovering delayed SHARD swords around her launching at player
                    val spd = 260f * d * bulletSpeedScale
                    val rad = 54f * d
                    for (k in 0 until 6) {
                        val ang = k * (6.28318f / 6f)
                        val bx = e.x + cos(ang) * rad
                        val by = e.y + sin(ang) * rad
                        val fireA = atan2(playerY - by, playerX - bx)
                        pendingEnemyBullets.add(EnemyBullet(bx, by, cos(fireA) * spd, sin(fireA) * spd, baseDmg + 1, 6.0f * d, cGold, BulletStyle.SHARD, delay = 0.65f))
                    }
                }
            }
        }
        "moyin" -> {
            val cPurple = Color(0xFFA855F7)
            val cViolet = Color(0xFFC084FC)
            when (atk) {
                0 -> {
                    val cnt = 10 + dens
                    val spd = 185f * d * bulletSpeedScale
                    val rad = 52f * d
                    for (k in 0 until cnt) {
                        val a = k * (6.28318f / cnt) + e.patternStep * 0.2f
                        pendingEnemyBullets.add(EnemyBullet(e.x + cos(a) * rad, e.y + sin(a) * rad, cos(a) * spd, sin(a) * spd, baseDmg, 6.2f * d, cPurple, BulletStyle.HOURGLASS, delay = 0.5f))
                    }
                    e.patternStep++
                }
                1 -> {
                    val spd = 215f * d * bulletSpeedScale
                    for (delta in floatArrayOf(-0.18f, 0.18f)) {
                        val a = aimAngle + delta
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 16f * d, cos(a) * spd, sin(a) * spd, baseDmg, 6.2f * d, cPurple, BulletStyle.HOURGLASS))
                    }
                }
                2 -> {
                    val spd = 220f * d * bulletSpeedScale
                    for (k in 0 until (8 + dens / 2)) {
                        val rx = 32f * d + Random.nextFloat() * (width - 64f * d).coerceAtLeast(1f)
                        val ry = height * (0.10f + Random.nextFloat() * 0.45f)
                        val a = atan2(playerY - ry, playerX - rx)
                        pendingEnemyBullets.add(EnemyBullet(rx, ry, cos(a) * spd, sin(a) * spd, baseDmg, 6.4f * d, cViolet, BulletStyle.EYE, delay = 0.9f))
                    }
                }
                3 -> {
                    e.streamTimer = 2.0f
                    e.streamTick = 0.02f
                    e.streamAngle = 0f
                }
                4 -> { // Crescent vortex: MOYIN_SCYTHE 2-arm spiral + EYE shots
                    val spd = 180f * d * bulletSpeedScale
                    val off = e.patternStep++ * 0.45f
                    val cnt = 12 + dens
                    for (k in 0 until cnt) {
                        val a = off + k * (6.28318f / cnt)
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd, sin(a) * spd, baseDmg, 6.0f * d, cViolet, BulletStyle.MOYIN_SCYTHE))
                    }
                    for (delta in floatArrayOf(-0.22f, 0.22f)) {
                        val a = aimAngle + delta
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd * 1.2f, sin(a) * spd * 1.2f, baseDmg, 6.4f * d, dangerColor, BulletStyle.EYE))
                    }
                }
                5 -> { // 时间回溯: bullets reverse velocity + purple shockwave
                    timeReverseFlashTimer = 0.6f
                    triggerShake(5.5f, 0.28f)
                    warningBanner = "末阴从前：时间回溯！"
                    warningTimer = 1.8f
                    sayBoss("时间回溯——一切重演！")
                    val spd = 165f * d * bulletSpeedScale
                    val cnt = 10 + dens
                    for (k in 0 until cnt) {
                        val a = k * (6.28318f / cnt)
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd, sin(a) * spd, baseDmg, 5.8f * d, cPurple, BulletStyle.HOURGLASS, reverseAtAge = 1.0f))
                    }
                }
                else -> { // STAR spread burst
                    val spd = 205f * d * bulletSpeedScale
                    for (k in -2..2) {
                        val a = aimAngle + k * 0.20f
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 14f * d, cos(a) * spd, sin(a) * spd, baseDmg, 5.4f * d, cViolet, BulletStyle.STAR))
                    }
                }
            }
        }
    }
}

/* ==================== Endless Wave 20 Full-Width Dreadnought Carrier ==================== */

internal fun GoziWarEngine.stepDreadnoughtBoss(
    e: CombatEnemy,
    dt: Float,
    d: Float,
    bulletSpeedScale: Float,
    worldDmgMul: Float,
    warningColor: Color,
    dangerColor: Color
) {
    val def = WAR_BOSSES["dreadnought"] ?: return
    val baseDmg = (15 * worldDmgMul).roundToInt().coerceAtLeast(1)

    // 3-Phase transition lock
    val hpRatio = e.hp.toFloat() / e.maxHp.coerceAtLeast(1).toFloat()
    val targetPhase = when {
        hpRatio <= 0.34f -> 3
        hpRatio <= 0.67f -> 2
        else -> 1
    }
    if (targetPhase > e.bossPhase) {
        e.bossPhase = targetPhase
        bossPhase = targetPhase
        bossPhaseTitle = def.phaseNames.getOrElse(targetPhase - 1) { "" }
        bossEnraged = targetPhase >= 3
        e.invulnBossTimer = 2.0f
        triggerShake(9.5f, 0.45f)
        sfx?.invoke(GwSfx.PHASE)
        for (eb in enemyBullets) spawnBurst(eb.x, eb.y, warningColor, 2)
        enemyBullets.clear()
        pendingEnemyBullets.clear()
        shockwaves.add(ShockwaveRing(width * 0.5f, e.y, 18f * d, width * 0.45f, 0.60f, 0.60f, dangerColor))
        spawnBurst(width * 0.5f, e.y, warningColor, 26)
        val lineIdx = (targetPhase - 2).coerceIn(0, (def.phaseLines.size - 1).coerceAtLeast(0))
        val phaseLine = def.phaseLines.getOrNull(lineIdx) ?: "${def.name} 进入第 $targetPhase 阶段！"
        warningBanner = if (bossPhaseTitle.isNotEmpty()) "阶段$targetPhase · $bossPhaseTitle" else phaseLine
        warningTimer = 2.4f
        sayBoss(phaseLine)
        drops.add(CombatDrop(width * 0.35f, e.y + 32f * d, 0f, 95f * d, DropKind.HEAL, 35))
        drops.add(CombatDrop(width * 0.65f, e.y + 32f * d, 0f, 95f * d, DropKind.OVERDRIVE, 1))
    }

    bossHp = e.hp.coerceAtLeast(0)
    bossMaxHp = e.maxHp
    e.x = width * 0.5f

    if (e.state == -1) {
        val entryY = height * 0.145f
        e.y = (e.y + e.vy * dt).coerceAtMost(entryY)
        if (e.y >= entryY) {
            e.state = 0
            e.stateTimer = 0.8f
            e.fireTimer = 1.0f
        }
        return
    }

    // Subtle full-width battleship heave
    val anchorY = height * 0.145f + sin(elapsed * 1.4f) * 3.5f * d
    e.y += (anchorY - e.y) * (3f * dt).coerceIn(0f, 1f)

    // Hangar Deployment: periodically launch squads from the 3 hangar bays
    e.stateTimer -= dt * (if (e.bossPhase >= 2) 1.25f else 1.0f)
    if (e.stateTimer <= 0f) {
        e.stateTimer = when {
            e.bossPhase >= 3 -> 2.8f
            e.bossPhase == 2 -> 3.4f
            else -> 4.0f
        }
        if (enemies.size < 13) {
            val hpScale = (1f + (wave - 1) * 0.42f + (wave * wave) * 0.025f) * 0.65f
            val bayXs = floatArrayOf(width * 0.18f, width * 0.50f, width * 0.82f)
            val kindsPool = if (e.bossPhase >= 2) intArrayOf(1, 2, 4, 6, 7, 5) else intArrayOf(0, 1, 4, 8, 7)
            val spawnCount = if (e.bossPhase >= 3) 3 else 2
            val bayOrder = bayXs.indices.shuffled().take(spawnCount)
            for (idx in bayOrder) {
                val bx = bayXs[idx]
                val by = e.y + 28f * d
                val k = kindsPool[Random.nextInt(kindsPool.size)]
                val vx = (bx - width * 0.5f) * 0.18f
                val vy = (115f + Random.nextFloat() * 45f) * d
                pendingEnemies.add(createEnemy(k, bx, by, vx, vy, hpScale, d))
                spawnBurst(bx, by, Color(0xFF22D3EE), 6)
            }
            shockwaves.add(ShockwaveRing(bayXs[1], e.y + 24f * d, 4f * d, 32f * d, 0.35f, 0.35f, Color(0xFF22D3EE)))
        }
    }

    // Main Deck Broadsides from the 4 heavy turrets & central core
    e.fireTimer -= dt * difficulty.fireRateMul
    if (e.fireTimer <= 0f) {
        e.fireTimer = when {
            e.bossPhase >= 3 -> 0.95f
            e.bossPhase == 2 -> 1.15f
            else -> 1.40f
        }
        val atk = (e.lastAttack + 1) % 4
        e.lastAttack = atk
        val dens = difficulty.densityAdd
        val cCyan = Color(0xFF22D3EE)
        val cPurple = Color(0xFFA855F7)
        val cGold = Color(0xFFFACC15)

        when (atk) {
            0 -> { // 4 Turret aimed dual salvos
                val spd = 225f * d * bulletSpeedScale
                for (frac in floatArrayOf(0.10f, 0.34f, 0.66f, 0.90f)) {
                    val tx = width * frac
                    val ty = e.y + 20f * d
                    val a = atan2((playerY - ty).coerceAtLeast(25f * d), playerX - tx)
                    for (delta in floatArrayOf(-0.10f, 0.10f)) {
                        pendingEnemyBullets.add(EnemyBullet(tx, ty, cos(a + delta) * spd, sin(a + delta) * spd, baseDmg, 5.2f * d, cCyan, BulletStyle.NEEDLE))
                    }
                }
            }
            1 -> { // Full-width curtain rain across entire screen
                val cols = 9 + dens
                val spd = 195f * d * bulletSpeedScale
                val stepW = width / cols.toFloat()
                val shift = (e.patternStep++ % 2) * stepW * 0.5f
                for (col in 0 until cols) {
                    val bx = (stepW * (col + 0.5f) + shift).coerceIn(14f * d, width - 14f * d)
                    pendingEnemyBullets.add(EnemyBullet(bx, e.y + 28f * d, 0f, spd, baseDmg, 5.4f * d, dangerColor, BulletStyle.SHARD))
                }
            }
            2 -> { // Central reactor star & orbital rings
                val spd = 180f * d * bulletSpeedScale
                val cnt = 14 + dens
                val off = e.patternStep++ * 0.25f
                for (k in 0 until cnt) {
                    val a = off + k * (6.28318f / cnt)
                    pendingEnemyBullets.add(EnemyBullet(width * 0.5f, e.y + 12f * d, cos(a) * spd, sin(a) * spd, baseDmg + 1, 5.8f * d, cPurple, BulletStyle.STAR))
                }
            }
            else -> { // Crisscrossing golden lance fans from outer decks
                val spd = 210f * d * bulletSpeedScale
                for (tx in floatArrayOf(width * 0.14f, width * 0.86f)) {
                    val ty = e.y + 22f * d
                    val baseA = atan2(playerY - ty, playerX - tx)
                    for (delta in floatArrayOf(-0.28f, 0f, 0.28f)) {
                        val a = baseA + delta
                        pendingEnemyBullets.add(EnemyBullet(tx, ty, cos(a) * spd, sin(a) * spd, baseDmg, 5.5f * d, cGold, BulletStyle.RING))
                    }
                }
            }
        }
    }
}
