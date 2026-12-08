package com.goziwords.goziwar

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/* ==================== Developer Rainbow Name & Pixel Icons ==================== */

@Composable
internal fun DeveloperRainbowText(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    showBadge: Boolean = true,
    isSuperDev: Boolean = false,
    maxLines: Int = 2
) {
    val transition = rememberInfiniteTransition(label = "dev_rainbow")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 420f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSuperDev) 1150 else 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rainbow_shift"
    )
    val rainbowColors = if (isSuperDev) {
        listOf(
            Color(0xFFFFFFFF),
            Color(0xFFFDE047),
            Color(0xFFE879F9),
            Color(0xFF22D3EE),
            Color(0xFFFDE047),
            Color(0xFFFFFFFF)
        )
    } else {
        listOf(
            Color(0xFFFF5E7E),
            Color(0xFFFFD166),
            Color(0xFF4ADE80),
            Color(0xFF22D3EE),
            Color(0xFFC084FC),
            Color(0xFFFF5E7E)
        )
    }
    val brush = Brush.linearGradient(
        colors = rainbowColors,
        start = Offset(shift - 220f, 0f),
        end = Offset(shift + 220f, 40f)
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = text,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                brush = brush,
                fontSize = fontSize,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                shadow = Shadow(
                    color = Color(0xCC060916),
                    offset = Offset(1.5f, 1.5f),
                    blurRadius = 0f
                )
            ),
            modifier = Modifier.weight(1f, fill = false)
        )
        if (showBadge) {
            PixelBadge(
                text = if (isSuperDev) "SUPER DEV" else "DEV",
                bgColor = if (isSuperDev) Color(0xFF4C1D95) else Color(0xFF2E1065),
                borderColor = if (isSuperDev) Color(0xFFFDE047) else Color(0xFFC084FC),
                textColor = Color(0xFFFDE68A),
                fontSize = 8.5.sp
            )
        }
    }
}

@Composable
internal fun PixelIconDiamond(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFF38BDF8)
) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 8f
        val rim = Color(0xFFE0F2FE)
        val deep = Color(0xFF0284C7)
        // Top crown
        drawRect(rim, Offset(2f * u, 1f * u), Size(4f * u, 1.2f * u))
        drawRect(tint, Offset(1f * u, 2.2f * u), Size(6f * u, 1.8f * u))
        // Facets
        drawRect(rim, Offset(2.6f * u, 2.2f * u), Size(1.6f * u, 1.5f * u))
        drawRect(deep, Offset(1.8f * u, 4f * u), Size(4.4f * u, 1.2f * u))
        drawRect(tint, Offset(2.6f * u, 5.2f * u), Size(2.8f * u, 1.2f * u))
        drawRect(deep, Offset(3.4f * u, 6.4f * u), Size(1.2f * u, 1.0f * u))
    }
}

@Composable
internal fun PixelIconCoin(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFFFACC15)
) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 8f
        val edge = Color(0xFFB45309)
        val shine = Color(0xFFFEF08A)
        drawRect(edge, Offset(1.5f * u, 1f * u), Size(5f * u, 6f * u))
        drawRect(tint, Offset(1f * u, 2f * u), Size(6f * u, 4f * u))
        drawRect(tint, Offset(2f * u, 1.4f * u), Size(4f * u, 5.2f * u))
        drawRect(shine, Offset(3f * u, 2.4f * u), Size(2f * u, 3.2f * u))
    }
}

@Composable
internal fun PixelIconPause(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barW = (w * 0.24f).coerceAtLeast(3f)
        val barH = h * 0.62f
        val top = (h - barH) * 0.5f
        val gap = w * 0.18f
        val leftX = (w - (barW * 2f + gap)) * 0.5f
        val rightX = leftX + barW + gap
        drawRect(Color(0xFF070B19), Offset(leftX + 1.5f, top + 1.5f), Size(barW, barH))
        drawRect(Color(0xFF070B19), Offset(rightX + 1.5f, top + 1.5f), Size(barW, barH))
        drawRect(tint, Offset(leftX, top), Size(barW, barH))
        drawRect(tint, Offset(rightX, top), Size(barW, barH))
    }
}

/* ==================== Interactive Currency & Shop Pill ==================== */

@Composable
internal fun CurrencyShopPill(
    coins: Int,
    diamonds: Int,
    modifier: Modifier = Modifier,
    showShopTag: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    val pulseInf = rememberInfiniteTransition(label = "shop_pill_pulse")
    val borderAlpha by pulseInf.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shop_border"
    )

    Row(
        modifier = modifier
            .background(c.surfaceElevated)
            .border(
                width = 1.5.dp,
                color = if (onClick != null) c.warning.copy(alpha = borderAlpha) else c.borderStrong,
                shape = RectangleShape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        haptics?.tap()
                        audio?.play(GwSfx.UI_CLICK)
                        onClick()
                    }
                } else Modifier
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            PixelIconCoin(Modifier.size(12.dp))
            PixelText(
                text = "$coins",
                fontSize = 11.5.sp,
                color = c.warning,
                mono = true,
                shadow = false
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(12.dp)
                .background(c.borderSubtle)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            PixelIconDiamond(Modifier.size(12.dp))
            PixelText(
                text = "$diamonds",
                fontSize = 11.5.sp,
                color = Color(0xFF38BDF8),
                mono = true,
                shadow = false
            )
        }
        if (showShopTag && onClick != null) {
            Box(
                modifier = Modifier
                    .background(Color(0xFF422006))
                    .border(1.dp, c.warning, RectangleShape)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                PixelText(
                    text = "商店",
                    fontSize = 9.sp,
                    color = c.warning,
                    shadow = false
                )
            }
        }
    }
}

/* ==================== Fused Dual-Layer HP + Shield Bar ==================== */

@Composable
internal fun PixelDualHpShieldBar(
    hp: Float,
    maxHp: Float,
    shield: Float,
    maxShield: Float,
    modifier: Modifier = Modifier
) {
    val c = LocalGoziWarColors.current
    val hpFrac = if (maxHp > 0f) (hp / maxHp).coerceIn(0f, 1f) else 0f
    val shFrac = if (maxShield > 0f) (shield / maxShield).coerceIn(0f, 1f) else 0f
    val animHp by animateFloatAsState(
        targetValue = hpFrac,
        animationSpec = tween(durationMillis = 120),
        label = "hud_hp_anim"
    )
    val animSh by animateFloatAsState(
        targetValue = shFrac,
        animationSpec = tween(durationMillis = 120),
        label = "hud_sh_anim"
    )
    val hpColor = when {
        hpFrac > 0.55f -> c.mint
        hpFrac > 0.28f -> c.warning
        else -> c.danger
    }
    val hpBg = Color(0xFF0E162B)
    val shColor = Color(0xFF38BDF8)

    Column(
        modifier = modifier
            .background(Color(0xFF070C18))
            .border(1.5.dp, c.borderStrong, RectangleShape)
            .padding(2.dp)
    ) {
        // Upper HP Layer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .background(hpBg),
            contentAlignment = Alignment.CenterStart
        ) {
            if (animHp > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animHp)
                        .height(14.dp)
                        .background(hpColor)
                )
                // Pixel top sheen strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animHp)
                        .height(3.dp)
                        .align(Alignment.TopStart)
                        .background(Color.White.copy(alpha = 0.25f))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PixelText(
                    text = "HP ${hp.roundToInt()}/${maxHp.roundToInt()}",
                    fontSize = 9.5.sp,
                    color = Color.White,
                    mono = true
                )
                PixelText(
                    text = "${(hpFrac * 100f).roundToInt()}%",
                    fontSize = 8.5.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    mono = true
                )
            }
        }

        // 1px dark seam fusing HP and Shield inside the same frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(Color(0xFF050814))
        )

        // Lower Integrated Shield Layer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(Color(0xFF081426)),
            contentAlignment = Alignment.CenterStart
        ) {
            if (animSh > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animSh)
                        .height(8.dp)
                        .background(shColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animSh)
                        .height(2.dp)
                        .align(Alignment.TopStart)
                        .background(Color(0xFFE0F2FE).copy(alpha = 0.55f))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PixelText(
                    text = if (maxShield > 0f) "SH ${shield.roundToInt()}/${maxShield.roundToInt()}" else "SH 0",
                    fontSize = 7.sp,
                    color = Color(0xFFE0F2FE),
                    mono = true,
                    shadow = false
                )
            }
        }
    }
}

/* ==================== Stage Difficulty Modal Dialog ==================== */

@Composable
internal fun StageDifficultyDialog(
    title: String,
    subtitle: String,
    bossId: String?,
    baseCoins: Int,
    isEndless: Boolean,
    initialDifficulty: GameDifficulty,
    artCache: BattleArtCache,
    onConfirm: (GameDifficulty) -> Unit,
    onDismiss: () -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    var chosen by remember(initialDifficulty) { mutableStateOf(initialDifficulty) }
    val bossDef = bossId?.let { WAR_BOSSES[it] }
    val grantDiamondHint = isEndless || bossId == "crimson_witch" || bossId == "moyin"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC040610))
            .clickable(onClick = {})
            .padding(horizontal = 18.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        PixelPanel(
            modifier = Modifier.fillMaxWidth(),
            fillColor = c.surfaceElevated,
            borderColor = if (chosen == GameDifficulty.HELL) c.danger else c.signal,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (bossDef != null) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .background(c.bgRaised)
                                .border(2.dp, c.danger, RectangleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            BossAvatarView(bossDef.id, artCache, Modifier.size(42.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        PixelText(
                            text = title,
                            fontSize = 15.sp,
                            color = c.textPrimary
                        )
                        PixelText(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = c.textSecondary,
                            shadow = false
                        )
                        if (grantDiamondHint) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                PixelIconDiamond(Modifier.size(11.dp))
                                PixelText(
                                    text = if (isEndless) {
                                        "首达 20/50/100... 波各奖励 1 钻石"
                                    } else {
                                        "首次击败该终极 Boss 奖励 1 钻石"
                                    },
                                    fontSize = 10.sp,
                                    color = Color(0xFF38BDF8),
                                    shadow = false
                                )
                            }
                        }
                    }
                }

                PixelText(
                    text = "选择本局战斗难度",
                    fontSize = 11.5.sp,
                    color = c.signal,
                    shadow = false
                )

                GameDifficulty.entries.forEach { diff ->
                    val selected = diff == chosen
                    val accent = when (diff) {
                        GameDifficulty.NORMAL -> c.mint
                        GameDifficulty.HARD -> c.warning
                        GameDifficulty.HELL -> c.danger
                    }
                    val estCoins = (baseCoins * diff.coinMul).roundToInt()
                    PixelPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics?.tick()
                                audio?.play(GwSfx.UI_CLICK)
                                chosen = diff
                            },
                        fillColor = if (selected) accent.copy(alpha = 0.14f) else c.bgRaised,
                        borderColor = if (selected) accent else c.borderSubtle,
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (diff == GameDifficulty.HELL) {
                                PixelIconSkull(Modifier.size(15.dp), tint = accent)
                            } else {
                                PixelIconBolt(Modifier.size(14.dp), tint = accent)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PixelText(
                                        text = diff.label,
                                        fontSize = 13.5.sp,
                                        color = if (selected) accent else c.textPrimary
                                    )
                                    PixelBadge(
                                        text = "奖 ×${diff.coinMul}",
                                        bgColor = c.surface,
                                        borderColor = accent.copy(alpha = 0.7f),
                                        textColor = accent,
                                        fontSize = 9.5.sp
                                    )
                                }
                                PixelText(
                                    text = "${diff.desc} · 预计金币 +$estCoins",
                                    fontSize = 10.sp,
                                    color = c.textSecondary,
                                    shadow = false
                                )
                            }
                            if (selected) {
                                PixelBadge(
                                    text = "已选",
                                    bgColor = accent,
                                    borderColor = accent,
                                    textColor = if (diff == GameDifficulty.HELL) c.onDanger else c.bgBase,
                                    fontSize = 9.5.sp
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PixelButton(
                        text = "取消",
                        modifier = Modifier.weight(1f),
                        bgColor = c.surface,
                        textColor = c.textSecondary,
                        fontSize = 13.sp,
                        verticalPadding = 10.dp,
                        onClick = {
                            haptics?.tap()
                            audio?.play(GwSfx.UI_CLICK)
                            onDismiss()
                        }
                    )
                    val goColor = if (chosen == GameDifficulty.HELL) c.danger else c.signal
                    val goText = if (chosen == GameDifficulty.HELL) c.onDanger else c.onSignal
                    PixelButton(
                        text = "确认出击 (${chosen.label})",
                        modifier = Modifier.weight(1.7f),
                        bgColor = goColor,
                        textColor = goText,
                        borderColor = if (chosen == GameDifficulty.HELL) Color(0xFFFCA5A5) else c.borderStrong,
                        fontSize = 13.5.sp,
                        verticalPadding = 10.dp,
                        onClick = {
                            haptics?.success()
                            audio?.play(GwSfx.UI_CLICK)
                            onConfirm(chosen)
                        }
                    )
                }
            }
        }
    }
}

/* ==================== Endless Roguelike Buff Card Overlay ==================== */

@Composable
internal fun EndlessBuffOverlay(
    wave: Int,
    choices: List<EndlessBuffDef>,
    buffs: EndlessRunBuffs? = null,
    onSelect: (EndlessBuffDef) -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    val pulseInf = rememberInfiniteTransition(label = "buff_pulse")
    val pulseOffset by pulseInf.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "buff_float"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8040610))
            .clickable(onClick = {})
            .padding(horizontal = 16.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        PixelPanel(
            modifier = Modifier.fillMaxWidth(),
            fillColor = c.surfaceElevated,
            borderColor = c.signal,
            contentPadding = PaddingValues(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.offset(y = pulseOffset.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PixelIconBolt(Modifier.size(16.dp), tint = c.warning)
                    PixelText(
                        text = "第 $wave 波 · 战术强化",
                        fontSize = 16.sp,
                        color = c.warning
                    )
                    PixelIconBolt(Modifier.size(16.dp), tint = c.warning)
                }
                if (buffs != null) {
                    val atkPct = ((buffs.dmgMul - 1f) * 100f).roundToInt()
                    val spdPct = ((buffs.fireRateMul - 1f) * 100f).roundToInt()
                    PixelText(
                        text = "累计：攻+$atkPct% (+${buffs.flatDmgAdd}) · 射速+$spdPct% · 破舰+${((buffs.bossDmgMul - 1f) * 100f).roundToInt()}%",
                        fontSize = 10.sp,
                        color = c.mint,
                        mono = true,
                        shadow = false
                    )
                }

                choices.forEachIndexed { idx, buff ->
                    val cardAccent = when (idx) {
                        0 -> c.signal
                        1 -> c.mint
                        else -> c.warning
                    }
                    PixelPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics?.success()
                                audio?.play(GwSfx.POWERUP)
                                onSelect(buff)
                            },
                        fillColor = cardAccent.copy(alpha = 0.11f),
                        borderColor = cardAccent,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(cardAccent.copy(alpha = 0.22f))
                                    .border(1.5.dp, cardAccent, RectangleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                PixelText(
                                    text = "${idx + 1}",
                                    fontSize = 14.sp,
                                    color = cardAccent,
                                    mono = true
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PixelText(
                                        text = buff.title,
                                        fontSize = 13.5.sp,
                                        color = c.textPrimary
                                    )
                                    PixelBadge(
                                        text = buff.badge,
                                        bgColor = c.surface,
                                        borderColor = cardAccent,
                                        textColor = cardAccent,
                                        fontSize = 9.5.sp
                                    )
                                }
                                PixelText(
                                    text = buff.desc,
                                    fontSize = 11.sp,
                                    color = c.textSecondary,
                                    shadow = false
                                )
                            }
                            PixelBadge(
                                text = "选用",
                                bgColor = cardAccent,
                                borderColor = cardAccent,
                                textColor = c.bgBase,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/* ==================== Star Armory Shop Screen ==================== */

@Composable
internal fun ShopScreen(
    save: GoziWarSave,
    artCache: BattleArtCache,
    onUpdateSave: (GoziWarSave) -> Unit,
    onBack: () -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    val unlockedShips = remember(save.unlockedShips) {
        save.unlockedShips.ifEmpty { listOf("goziwar") }
    }
    val shopShips = remember { WAR_SHIPS.filter { it.shopExclusive } }
    val pulseInf = rememberInfiniteTransition(label = "shop_ship_flame")
    val flamePhase by pulseInf.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shop_flame_phase"
    )
    val bobOffset by pulseInf.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shop_bob"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        GoziWarBackdropLayer(modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.bgBase.copy(alpha = 0.80f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PixelButton(
                    text = "返回",
                    bgColor = c.surfaceElevated,
                    textColor = c.textPrimary,
                    fontSize = 12.sp,
                    verticalPadding = 7.dp,
                    horizontalPadding = 10.dp,
                    leadingIcon = {
                        GoziWarIconChevronLeft(Modifier.size(14.dp), tint = c.textPrimary)
                    },
                    onClick = {
                        haptics?.tap()
                        audio?.play(GwSfx.UI_CLICK)
                        onBack()
                    }
                )
                PixelText(
                    text = "星际军火商店",
                    fontSize = 16.sp,
                    color = c.warning,
                    modifier = Modifier.weight(1f)
                )
                CurrencyShopPill(
                    coins = save.coins,
                    diamonds = save.diamonds,
                    showShopTag = false
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Diamond source hint banner
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = Color(0xFF0B1C34),
                    borderColor = Color(0xFF38BDF8),
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PixelIconDiamond(Modifier.size(20.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            PixelText(
                                text = "钻石与限定战机获取途径",
                                fontSize = 12.sp,
                                color = Color(0xFF7DD3FC)
                            )
                            PixelText(
                                text = "首次击败「绯月魔女」/「末阴从前」，以及无尽模式首达 20 / 50 / 100 / 150... 波各奖励 1 颗钻石！",
                                fontSize = 10.sp,
                                color = c.textSecondary,
                                shadow = false
                            )
                        }
                    }
                }

                PixelText("限定战机", fontSize = 12.sp, color = c.signal)

                shopShips.forEach { ship ->
                    val owned = unlockedShips.contains(ship.id)
                    val equipped = save.selectedShip == ship.id
                    val weapons = weaponsForShip(ship.id)
                    val hasCoinPrice = ship.unlockCost > 0
                    val canBuyCoins = hasCoinPrice && save.coins >= ship.unlockCost
                    val canBuyDiamond = ship.diamondCost > 0 && save.diamonds >= ship.diamondCost

                    PixelPanel(
                        modifier = Modifier.fillMaxWidth(),
                        fillColor = c.surfaceElevated,
                        borderColor = when {
                            equipped -> c.mint
                            owned -> c.signal
                            else -> c.warning
                        },
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .background(c.bgRaised)
                                        .border(
                                            1.5.dp,
                                            if (owned) c.signal else c.warning,
                                            RectangleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val fakeTick = (flamePhase * 12f).toLong()
                                        drawShipPixelFlames(
                                            shipId = ship.id,
                                            centerX = size.width * 0.5f,
                                            bottomY = size.height * 0.72f + bobOffset * 1.2f,
                                            d = density,
                                            frameTick = fakeTick,
                                            boosted = false,
                                            scale = 0.85f
                                        )
                                    }
                                    ShipAvatarView(
                                        ship.id,
                                        artCache,
                                        Modifier
                                            .size(46.dp)
                                            .offset(y = (bobOffset * 0.8f - 2f).dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        PixelText(ship.name, fontSize = 14.sp, color = c.textPrimary)
                                        if (equipped) {
                                            PixelBadge(
                                                text = "已出战",
                                                bgColor = c.mint.copy(alpha = 0.2f),
                                                borderColor = c.mint,
                                                textColor = c.mint,
                                                fontSize = 9.sp
                                            )
                                        } else if (owned) {
                                            PixelBadge(
                                                text = "已拥有",
                                                bgColor = c.signal.copy(alpha = 0.2f),
                                                borderColor = c.signal,
                                                textColor = c.signal,
                                                fontSize = 9.sp
                                            )
                                        } else {
                                            PixelBadge(
                                                text = "新品",
                                                bgColor = Color(0xFF422006),
                                                borderColor = c.warning,
                                                textColor = c.warning,
                                                fontSize = 9.sp
                                            )
                                        }
                                    }
                                    PixelText(ship.title, fontSize = 11.sp, color = c.signal, shadow = false)
                                    PixelText(ship.desc, fontSize = 10.sp, color = c.textSecondary, shadow = false)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PixelBadge(
                                    text = "特技: ${ship.specialName}",
                                    bgColor = c.bgRaised,
                                    borderColor = c.borderSubtle,
                                    textColor = c.textPrimary,
                                    fontSize = 9.5.sp
                                )
                                PixelBadge(
                                    text = "必杀: ${ship.ultName}",
                                    bgColor = c.bgRaised,
                                    borderColor = c.borderSubtle,
                                    textColor = c.warning,
                                    fontSize = 9.5.sp
                                )
                            }
                            if (weapons.isNotEmpty()) {
                                PixelText(
                                    text = "专属武器库：${weapons.joinToString(" / ") { "${it.name}(${it.trait})" }}",
                                    fontSize = 10.sp,
                                    color = c.mint,
                                    shadow = false
                                )
                            }

                            if (owned) {
                                PixelButton(
                                    text = if (equipped) "当前出战中" else "立即出战",
                                    modifier = Modifier.fillMaxWidth(),
                                    bgColor = if (equipped) c.surface else c.signal,
                                    textColor = if (equipped) c.mint else c.onSignal,
                                    borderColor = if (equipped) c.mint else c.borderStrong,
                                    enabled = !equipped,
                                    fontSize = 12.5.sp,
                                    verticalPadding = 9.dp,
                                    onClick = {
                                        haptics?.success()
                                        audio?.play(GwSfx.UI_CLICK)
                                        onUpdateSave(save.copy(selectedShip = ship.id))
                                    }
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (hasCoinPrice) {
                                        PixelButton(
                                            text = "金币购买 · ${ship.unlockCost}",
                                            modifier = Modifier.weight(1.3f),
                                            bgColor = if (canBuyCoins) c.warning else c.surface,
                                            textColor = if (canBuyCoins) c.bgBase else c.textTertiary,
                                            borderColor = if (canBuyCoins) Color(0xFFFEF08A) else c.borderSubtle,
                                            enabled = canBuyCoins,
                                            fontSize = 12.sp,
                                            verticalPadding = 9.dp,
                                            leadingIcon = { PixelIconCoin(Modifier.size(12.dp)) },
                                            onClick = {
                                                haptics?.success()
                                                audio?.play(GwSfx.POWERUP)
                                                onUpdateSave(
                                                    save.copy(
                                                        coins = save.coins - ship.unlockCost,
                                                        unlockedShips = (unlockedShips + ship.id).distinct(),
                                                        shipLevels = save.shipLevels + (ship.id to 1),
                                                        selectedShip = ship.id
                                                    )
                                                )
                                            }
                                        )
                                    }
                                    if (ship.diamondCost > 0) {
                                        PixelButton(
                                            text = "钻石解锁 · ${ship.diamondCost}",
                                            modifier = Modifier.weight(1f),
                                            bgColor = if (canBuyDiamond) Color(0xFF0284C7) else c.surface,
                                            textColor = if (canBuyDiamond) Color.White else c.textTertiary,
                                            borderColor = if (canBuyDiamond) Color(0xFF7DD3FC) else c.borderSubtle,
                                            enabled = canBuyDiamond,
                                            fontSize = 12.sp,
                                            verticalPadding = 9.dp,
                                            leadingIcon = { PixelIconDiamond(Modifier.size(12.dp)) },
                                            onClick = {
                                                haptics?.success()
                                                audio?.play(GwSfx.POWERUP)
                                                onUpdateSave(
                                                    save.copy(
                                                        diamonds = (save.diamonds - ship.diamondCost).coerceAtLeast(0),
                                                        unlockedShips = (unlockedShips + ship.id).distinct(),
                                                        shipLevels = save.shipLevels + (ship.id to 1),
                                                        selectedShip = ship.id
                                                    )
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Diamond -> Coin exchange section
                PixelText("钻石军需兑换", fontSize = 12.sp, color = Color(0xFF38BDF8))
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = c.surfaceElevated,
                    borderColor = c.borderStrong,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val can1 = save.diamonds >= 1
                        val can2 = save.diamonds >= 2
                        PixelButton(
                            text = "1 钻 -> 2000 币",
                            modifier = Modifier.weight(1f),
                            bgColor = if (can1) Color(0xFF0369A1) else c.surface,
                            textColor = if (can1) Color.White else c.textTertiary,
                            enabled = can1,
                            fontSize = 11.5.sp,
                            verticalPadding = 9.dp,
                            leadingIcon = { PixelIconDiamond(Modifier.size(11.dp)) },
                            onClick = {
                                haptics?.success()
                                audio?.play(GwSfx.POWERUP)
                                onUpdateSave(
                                    save.copy(
                                        diamonds = save.diamonds - 1,
                                        coins = save.coins + 2000
                                    )
                                )
                            }
                        )
                        PixelButton(
                            text = "2 钻 -> 4500 币",
                            modifier = Modifier.weight(1f),
                            bgColor = if (can2) Color(0xFF0369A1) else c.surface,
                            textColor = if (can2) Color.White else c.textTertiary,
                            enabled = can2,
                            fontSize = 11.5.sp,
                            verticalPadding = 9.dp,
                            leadingIcon = { PixelIconDiamond(Modifier.size(11.dp)) },
                            onClick = {
                                haptics?.success()
                                audio?.play(GwSfx.POWERUP)
                                onUpdateSave(
                                    save.copy(
                                        diamonds = save.diamonds - 2,
                                        coins = save.coins + 4500
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CoopWaitingBuffOverlay(
    pickedTitle: String?,
    waitingLabel: String = "等待队友选择强化卡…"
) {
    val c = LocalGoziWarColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8040610))
            .clickable(onClick = {})
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        PixelPanel(
            modifier = Modifier.fillMaxWidth(0.86f),
            fillColor = c.surfaceElevated,
            borderColor = c.mint,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (pickedTitle != null) {
                    PixelBadge(
                        text = "已选：$pickedTitle",
                        bgColor = c.mint.copy(alpha = 0.2f),
                        borderColor = c.mint,
                        textColor = c.mint,
                        fontSize = 11.5.sp
                    )
                }
                PixelText(waitingLabel, fontSize = 14.sp, color = c.textPrimary)
            }
        }
    }
}
