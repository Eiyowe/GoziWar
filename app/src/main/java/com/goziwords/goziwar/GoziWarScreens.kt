package com.goziwords.goziwar

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlin.math.sin

/* ==================== 1. Home Lobby ==================== */

@Composable
internal fun HomeLobbyScreen(
    save: GoziWarSave,
    currentStats: WarPlayerStats,
    artCache: BattleArtCache,
    onUpdateSave: (GoziWarSave) -> Unit,
    onAdventure: () -> Unit,
    onEndless: () -> Unit,
    onOpenCoop: () -> Unit,
    onOpenHangar: () -> Unit,
    onOpenGear: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenSettings: () -> Unit,
    onExitApp: () -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    val endlessUnlocked = isEndlessUnlocked(save)

    val inf = rememberInfiniteTransition(label = "homeAnim")
    val driftPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "homeDrift"
    )
    val hoverOffset by inf.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shipHover"
    )
    val starTick by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
        label = "starTick"
    )
    val homeStars = remember {
        List(26) { idx ->
            Triple((idx * 37 % 100) / 100f, (idx * 61 % 100) / 100f, 0.25f + (idx % 4) * 0.15f)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            bitmap = artCache.bgHome,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.None,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.15f
                    scaleY = 1.15f
                    translationY = sin(driftPhase) * 24f
                }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            c.bgBase.copy(alpha = 0.25f),
                            c.bgBase.copy(alpha = 0.42f),
                            c.bgBase.copy(alpha = 0.80f)
                        )
                    )
                )
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            for ((sx, sy, a) in homeStars) {
                val py = ((sy + starTick) % 1f) * size.height
                val px = sx * size.width
                drawRect(c.textTertiary.copy(alpha = a), Offset(px, py), Size(2.4f * density, 2.4f * density))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar & Pixel Title Logo
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PixelBadge(
                            text = "最高 ${save.highScore}",
                            bgColor = c.surface,
                            borderColor = c.borderSubtle,
                            textColor = c.textSecondary,
                            fontSize = 11.sp
                        )
                        PixelBadge(
                            text = "首领 ${save.bossKills}",
                            bgColor = c.surface,
                            borderColor = c.signal.copy(alpha = 0.6f),
                            textColor = c.signal,
                            fontSize = 11.sp
                        )
                    }
                    CurrencyShopPill(
                        coins = save.coins,
                        diamonds = save.diamonds,
                        onClick = onOpenShop
                    )
                }

                Image(
                    bitmap = artCache.titleLogo,
                    contentDescription = "Goziwar",
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.None,
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .heightIn(max = 86.dp)
                        .graphicsLayer { translationY = hoverOffset * 0.45f }
                )
            }

            // Centerpiece: Hovering Ship + Pixel Flames + Equipped Weapon Badge (transparent behind ship)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.graphicsLayer { translationY = hoverOffset }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(132.dp)) {
                        val fakeTick = (starTick * 30f).toLong()
                        drawShipPixelFlames(
                            shipId = currentStats.shipId,
                            centerX = size.width * 0.5f,
                            bottomY = size.height * 0.72f,
                            d = density,
                            frameTick = fakeTick,
                            boosted = false,
                            scale = 1.35f
                        )
                    }
                    ShipAvatarView(
                        shipId = currentStats.shipId,
                        artCache = artCache,
                        modifier = Modifier.size(94.dp)
                    )
                }

                PixelPanel(
                    fillColor = c.surfaceElevated.copy(alpha = 0.94f),
                    borderColor = c.borderStrong,
                    rivets = false,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentStats.isDeveloperShip) {
                                DeveloperRainbowText(
                                    text = currentStats.shipShortName,
                                    fontSize = 12.5.sp,
                                    isSuperDev = currentStats.isSuperDeveloperShip,
                                    maxLines = 1
                                )
                            } else {
                                PixelText(currentStats.shipName, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
                            }
                            PixelText("Lv.${currentStats.shipLevel}", fontSize = 11.sp, color = c.signal, mono = true)
                            PixelText("攻${currentStats.damage}", fontSize = 11.sp, color = c.warning, mono = true)
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PixelIconSword(Modifier.size(12.dp), tint = c.mint)
                            PixelText(
                                text = "${currentStats.weaponName} Lv.${currentStats.weaponLevel}",
                                fontSize = 10.5.sp,
                                color = c.mint,
                                mono = true,
                                shadow = false
                            )
                        }
                    }
                }
            }

            // Bottom Chunky Pixel Action Buttons
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                PixelButton(
                    text = "开始冒险",
                    modifier = Modifier.fillMaxWidth(),
                    bgColor = c.signal,
                    textColor = c.onSignal,
                    borderColor = c.borderStrong,
                    fontSize = 15.5.sp,
                    verticalPadding = 12.dp,
                    leadingIcon = { PixelIconBolt(Modifier.size(15.dp), c.onSignal) },
                    onClick = {
                        haptics?.success()
                        audio?.play(GwSfx.UI_CLICK)
                        onAdventure()
                    }
                )

                PixelButton(
                    text = if (endlessUnlocked) "无尽挑战" else "无尽挑战 (通关 1-5 解锁)",
                    modifier = Modifier.fillMaxWidth(),
                    bgColor = if (endlessUnlocked) c.surfaceElevated else c.surface,
                    textColor = if (endlessUnlocked) c.textPrimary else c.textTertiary,
                    borderColor = if (endlessUnlocked) c.borderStrong else c.borderSubtle,
                    enabled = endlessUnlocked,
                    fontSize = 13.5.sp,
                    verticalPadding = 10.dp,
                    leadingIcon = if (!endlessUnlocked) {
                        { PixelIconLock(Modifier.size(13.dp), c.textTertiary) }
                    } else null,
                    onClick = {
                        haptics?.tap()
                        audio?.play(GwSfx.UI_CLICK)
                        onEndless()
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PixelButton(
                        text = "机库",
                        modifier = Modifier.weight(1f),
                        bgColor = c.surfaceElevated,
                        textColor = c.textPrimary,
                        fontSize = 13.sp,
                        verticalPadding = 10.dp,
                        onClick = {
                            haptics?.tap()
                            audio?.play(GwSfx.UI_CLICK)
                            onOpenHangar()
                        }
                    )
                    PixelButton(
                        text = "装备",
                        modifier = Modifier.weight(1f),
                        bgColor = c.surfaceElevated,
                        textColor = c.textPrimary,
                        fontSize = 13.sp,
                        verticalPadding = 10.dp,
                        onClick = {
                            haptics?.tap()
                            audio?.play(GwSfx.UI_CLICK)
                            onOpenGear()
                        }
                    )
                    PixelButton(
                        text = "设置",
                        modifier = Modifier.weight(1f),
                        bgColor = c.surfaceElevated,
                        textColor = c.textPrimary,
                        fontSize = 13.sp,
                        verticalPadding = 10.dp,
                        onClick = {
                            haptics?.tap()
                            audio?.play(GwSfx.UI_CLICK)
                            onOpenSettings()
                        }
                    )
                }

                PixelText(
                    text = "退出",
                    fontSize = 12.sp,
                    color = c.textTertiary,
                    shadow = false,
                    modifier = Modifier
                        .clickable {
                            haptics?.tap()
                            onExitApp()
                        }
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/* ==================== 2. World Map ==================== */

@Composable
internal fun WorldMapScreen(
    save: GoziWarSave,
    selectedWorld: Int,
    onSelectWorld: (Int) -> Unit,
    onUpdateSave: (GoziWarSave) -> Unit,
    artCache: BattleArtCache,
    onBack: () -> Unit,
    onOpenShop: () -> Unit,
    onLaunchStage: (StageDef) -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    val w2Unlocked = isWorld2Unlocked(save)
    val worldStages = remember(selectedWorld) { WAR_STAGES.filter { it.world == selectedWorld } }
    var previewStage by remember(selectedWorld) {
        mutableStateOf(
            worldStages.lastOrNull { isStageUnlocked(save, it.id) } ?: worldStages.first()
        )
    }
    var lockHint by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            bitmap = if (selectedWorld == 2) artCache.bgWorld2 else artCache.bgWorld1,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.None,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.bgBase.copy(alpha = 0.68f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScreenHeaderBar(
                title = "星域航线",
                coins = save.coins,
                diamonds = save.diamonds,
                onShopClick = onOpenShop,
                onBack = onBack
            )

            PixelSegmentedBar(
                options = listOf(
                    "1" to "世界1 绯月游乐园",
                    "2" to if (w2Unlocked) "世界2 天穹遗迹" else "世界2 [锁定]"
                ),
                selectedKey = selectedWorld.toString(),
                onSelect = { key ->
                    val targetW = key.toIntOrNull() ?: 1
                    if (targetW == 2 && !w2Unlocked) {
                        haptics?.softWarn()
                        lockHint = "通关 1-5 绯月城堡后解锁世界2"
                    } else {
                        lockHint = null
                        onSelectWorld(targetW)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (lockHint != null) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PixelBadge(
                        text = lockHint!!,
                        bgColor = c.warningSoft,
                        borderColor = c.warning,
                        textColor = c.warning,
                        fontSize = 11.sp
                    )
                }
            }

            // Zig-zag pixel node path
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                val cleared = safeClearedStages(save)
                val starsMap = safeStageStars(save)
                val fractions = listOf(0.20f, 0.74f, 0.22f, 0.74f, 0.48f)

                Box(modifier = Modifier.fillMaxWidth().height(400.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val rowH = size.height / 5f
                        for (i in 0 until worldStages.size - 1) {
                            val x1 = size.width * fractions[i]
                            val y1 = rowH * (i + 0.5f)
                            val x2 = size.width * fractions[i + 1]
                            val y2 = rowH * (i + 1.5f)
                            drawLine(
                                color = c.borderStrong,
                                start = Offset(x1, y1),
                                end = Offset(x2, y2),
                                strokeWidth = 3f * density,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * density, 6f * density), 0f)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        worldStages.forEachIndexed { idx, st ->
                            val unlocked = isStageUnlocked(save, st.id)
                            val isCleared = cleared.contains(st.id)
                            val stStars = starsMap[st.id] ?: 0
                            val isSel = previewStage.id == st.id
                            val bias = fractions[idx]

                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp)
                            ) {
                                val cardW = 172.dp
                                val offsetX = ((maxWidth - cardW) * bias).coerceAtLeast(0.dp)
                                PixelPanel(
                                    modifier = Modifier
                                        .offset(x = offsetX)
                                        .width(cardW)
                                        .clickable {
                                            if (unlocked) {
                                                haptics?.tick()
                                                audio?.play(GwSfx.UI_CLICK)
                                                previewStage = st
                                            } else {
                                                haptics?.softWarn()
                                                lockHint = "请先通关前置关卡"
                                            }
                                        },
                                    fillColor = when {
                                        isSel -> c.surfaceElevated
                                        unlocked -> c.surface.copy(alpha = 0.94f)
                                        else -> c.bgRaised.copy(alpha = 0.75f)
                                    },
                                    borderColor = when {
                                        isSel -> c.signal
                                        isCleared -> c.mint
                                        else -> c.borderSubtle
                                    },
                                    rivets = false,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (st.bossId != null) {
                                            BossAvatarView(st.bossId, artCache, Modifier.size(32.dp))
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .background(if (unlocked) c.signal.copy(alpha = 0.16f) else c.bgRaised)
                                                    .border(1.5.dp, if (unlocked) c.signal else c.borderSubtle, RectangleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (unlocked) {
                                                    PixelText(
                                                        text = st.id,
                                                        fontSize = 10.5.sp,
                                                        color = c.signal,
                                                        mono = true,
                                                        shadow = false
                                                    )
                                                } else {
                                                    PixelIconLock(Modifier.size(14.dp), tint = c.textTertiary)
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            PixelText(
                                                text = "${st.id} ${st.name}",
                                                fontSize = 11.5.sp,
                                                color = if (unlocked) c.textPrimary else c.textTertiary
                                            )
                                            if (!unlocked) {
                                                PixelText("未解锁", fontSize = 10.sp, color = c.textTertiary, shadow = false)
                                            } else {
                                                PixelStarRow(stars = stStars, maxStars = 3, starSize = 11.dp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Stage Detail Pixel Panel
            val st = previewStage
            val stUnlocked = isStageUnlocked(save, st.id)
            val firstClear = !safeClearedStages(save).contains(st.id)
            val stStars = safeStageStars(save)[st.id] ?: 0
            val bossDef = st.bossId?.let { WAR_BOSSES[it] }

            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                fillColor = c.surfaceElevated,
                borderColor = c.borderStrong,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (bossDef != null) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .background(c.bgRaised)
                                .border(2.dp, c.danger, RectangleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            BossAvatarView(bossDef.id, artCache, Modifier.size(44.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        PixelText(
                            text = "${st.id} ${st.name}" + (if (bossDef != null) " · ${bossDef.name}" else ""),
                            fontSize = 13.5.sp,
                            color = c.textPrimary
                        )
                        PixelText(st.desc, fontSize = 11.sp, color = c.textSecondary, shadow = false)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            PixelText(
                                text = "${st.waves}波 · 基础${st.rewardCoins}币" + (if (firstClear) "(首通×2)" else ""),
                                fontSize = 10.5.sp,
                                color = c.warning,
                                mono = true,
                                shadow = false
                            )
                            PixelText(
                                text = "最佳 $stStars/3星",
                                fontSize = 10.5.sp,
                                color = c.textTertiary,
                                mono = true,
                                shadow = false
                            )
                        }
                    }
                    PixelButton(
                        text = if (stUnlocked) "出击" else "锁定",
                        bgColor = if (stUnlocked) c.signal else c.surface,
                        textColor = if (stUnlocked) c.onSignal else c.textTertiary,
                        enabled = stUnlocked,
                        fontSize = 13.sp,
                        verticalPadding = 10.dp,
                        horizontalPadding = 16.dp,
                        onClick = {
                            haptics?.success()
                            audio?.play(GwSfx.UI_CLICK)
                            onLaunchStage(st)
                        }
                    )
                }
            }
        }
    }
}

/* ==================== 3. Hangar (14 Ships + 42 Exclusive Weapons) ==================== */

@Composable
internal fun HangarScreen(
    save: GoziWarSave,
    artCache: BattleArtCache,
    onUpdateSave: (GoziWarSave) -> Unit,
    onOpenShop: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    var inspectedId by remember { mutableStateOf(save.selectedShip) }
    var subTab by remember { mutableStateOf("weapon") }
    val levelsMap = safeShipLevels(save)
    val unlockedList = safeUnlockedShips(save)
    val visibleShips = remember(unlockedList) {
        WAR_SHIPS.filter { !it.hiddenUntilUnlocked || unlockedList.contains(it.id) }
    }
    val inspected = visibleShips.firstOrNull { it.id == inspectedId } ?: visibleShips.first()
    val flameInf = rememberInfiniteTransition(label = "hangar_flame")
    val flamePhase by flameInf.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "hangar_flame_phase"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        GoziWarBackdropLayer(modifier = Modifier.fillMaxSize())
        Box(modifier = Modifier.fillMaxSize().background(c.bgBase.copy(alpha = 0.82f)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScreenHeaderBar(
                title = "战机机库",
                coins = save.coins,
                diamonds = save.diamonds,
                onShopClick = onOpenShop,
                onBack = onBack
            )

            // 2-column pixel grid of visible ships
            Column(
                modifier = Modifier
                    .weight(0.45f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visibleShips.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { ship ->
                            val unlocked = unlockedList.contains(ship.id)
                            val equipped = save.selectedShip == ship.id
                            val selected = inspected.id == ship.id
                            val lv = (levelsMap[ship.id] ?: 1).coerceIn(1, 5)
                            PixelPanel(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        haptics?.tick()
                                        audio?.play(GwSfx.UI_CLICK)
                                        inspectedId = ship.id
                                    },
                                fillColor = if (selected) c.surfaceElevated else c.surface,
                                borderColor = when {
                                    selected -> c.signal
                                    equipped -> c.mint
                                    ship.isSuperDeveloperShip -> Color(0xFFFDE047)
                                    ship.isDeveloperShip -> Color(0xFFC084FC)
                                    else -> c.borderSubtle
                                },
                                rivets = false,
                                contentPadding = PaddingValues(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ShipAvatarView(ship.id, artCache, Modifier.size(44.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        if (ship.isDeveloperShip) {
                                            DeveloperRainbowText(
                                                text = ship.shortName,
                                                fontSize = 11.5.sp,
                                                showBadge = false,
                                                isSuperDev = ship.isSuperDeveloperShip,
                                                maxLines = 1
                                            )
                                        } else {
                                            PixelText(
                                                text = ship.name,
                                                fontSize = 12.sp,
                                                color = c.textPrimary
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (!unlocked) {
                                                PixelIconLock(Modifier.size(11.dp), c.textTertiary)
                                            }
                                            PixelText(
                                                text = when {
                                                    equipped -> "出战 Lv.$lv"
                                                    unlocked -> "已解锁 Lv.$lv"
                                                    ship.requiresRedeemCode -> "兑换码"
                                                    ship.shopExclusive -> if (ship.diamondCost > 0) "${ship.diamondCost}钻" else "${ship.unlockCost}币"
                                                    ship.unlockBossId != null -> "首领解锁"
                                                    else -> "${ship.unlockCost}币"
                                                },
                                                fontSize = 10.sp,
                                                color = when {
                                                    equipped -> c.mint
                                                    unlocked -> c.signal
                                                    ship.requiresRedeemCode -> Color(0xFFC084FC)
                                                    ship.shopExclusive -> if (ship.diamondCost > 0) Color(0xFF38BDF8) else c.warning
                                                    else -> c.textTertiary
                                                },
                                                mono = true,
                                                shadow = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Bottom Detail & Weapon Arsenal Panel
            val unlocked = unlockedList.contains(inspected.id)
            val equipped = save.selectedShip == inspected.id
            val lv = (levelsMap[inspected.id] ?: 1).coerceIn(1, 5)
            val curDmg = (inspected.baseDmg * (1f + 0.18f * (lv - 1))).roundToInt()
            val upCost = 60 * lv
            val bossReqName = inspected.unlockBossId?.let { WAR_BOSSES[it]?.name ?: it }
            val shipWeapons = remember(inspected.id) { weaponsForShip(inspected.id) }
            val equippedWeapon = getEquippedShipWeapon(save, inspected.id)

            PixelPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.55f),
                fillColor = c.surfaceElevated,
                borderColor = c.borderStrong,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(56.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val fakeTick = (flamePhase * 12f).toLong()
                                drawShipPixelFlames(
                                    shipId = inspected.id,
                                    centerX = size.width * 0.5f,
                                    bottomY = size.height * 0.72f,
                                    d = density,
                                    frameTick = fakeTick,
                                    boosted = false,
                                    scale = 0.75f
                                )
                            }
                            ShipAvatarView(inspected.id, artCache, Modifier.size(44.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            if (inspected.isDeveloperShip) {
                                DeveloperRainbowText(
                                    text = inspected.name,
                                    fontSize = 12.5.sp,
                                    isSuperDev = inspected.isSuperDeveloperShip,
                                    maxLines = 2
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PixelText(inspected.name, fontSize = 14.5.sp, color = c.textPrimary)
                                    PixelBadge(
                                        text = inspected.title,
                                        bgColor = c.signal.copy(alpha = 0.18f),
                                        borderColor = c.signal,
                                        textColor = c.signal,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            PixelText(inspected.desc, fontSize = 10.5.sp, color = c.textSecondary, shadow = false)
                        }
                    }

                    PixelSegmentedBar(
                        options = listOf(
                            "weapon" to "专属武器 (3)",
                            "stats" to "战机属性"
                        ),
                        selectedKey = subTab,
                        onSelect = { subTab = it },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (subTab == "stats") {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PixelPanel(
                                fillColor = c.bgRaised,
                                borderColor = c.borderSubtle,
                                rivets = false,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    WarStatPill("攻击", "$curDmg", c.signal)
                                    WarStatPill("生命", "${if (inspected.hpBonus >= 0) "+" else ""}${inspected.hpBonus}", c.mint)
                                    WarStatPill("射速", "${inspected.baseInterval}s", c.warning)
                                    WarStatPill("判定", "${(inspected.hitboxScale * 100).roundToInt()}%", c.textPrimary)
                                }
                            }
                            PixelText(
                                text = "普攻：${inspected.normalName} · 特技：${inspected.specialName} · 必杀：${inspected.ultName}",
                                fontSize = 11.sp,
                                color = c.textTertiary,
                                maxLines = 2,
                                shadow = false
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val unlockedWeapons = safeUnlockedShipWeapons(save)
                            val weaponLevels = safeShipWeaponLevels(save)
                            val equippedMap = safeEquippedShipWeapons(save)

                            shipWeapons.forEach { w ->
                                val wUnlocked = isShipWeaponUnlocked(save, w)
                                val wEquipped = equippedWeapon.id == w.id
                                val wLv = getShipWeaponLevel(save, w.id)
                                val wUpCost = 55 * wLv
                                val bulletBmp = artCache.sprites.playerBullets[w.previewShot]

                                PixelPanel(
                                    modifier = Modifier.fillMaxWidth(),
                                    fillColor = c.bgRaised,
                                    borderColor = when {
                                        wEquipped -> c.signal
                                        wUnlocked -> c.borderStrong
                                        else -> c.borderSubtle
                                    },
                                    rivets = false,
                                    contentPadding = PaddingValues(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .background(c.bgBase)
                                                .border(1.5.dp, if (wEquipped) c.signal else c.borderStrong, RectangleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (bulletBmp != null) {
                                                Image(
                                                    bitmap = bulletBmp,
                                                    contentDescription = w.name,
                                                    contentScale = ContentScale.Fit,
                                                    filterQuality = FilterQuality.None,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                PixelText(w.name, fontSize = 12.sp, color = c.textPrimary)
                                                if (wUnlocked) {
                                                    PixelText("Lv.$wLv", fontSize = 10.sp, color = c.warning, mono = true, shadow = false)
                                                }
                                                if (wEquipped) {
                                                    PixelBadge(
                                                        text = "装备中",
                                                        bgColor = c.mint.copy(alpha = 0.2f),
                                                        borderColor = c.mint,
                                                        textColor = c.mint,
                                                        fontSize = 9.sp
                                                    )
                                                }
                                                PixelBadge(
                                                    text = w.trait,
                                                    bgColor = c.surface,
                                                    borderColor = c.signal.copy(alpha = 0.7f),
                                                    textColor = c.signal,
                                                    fontSize = 8.5.sp
                                                )
                                            }
                                            PixelText(w.desc, fontSize = 10.sp, color = c.textSecondary, maxLines = 2, shadow = false)
                                        }

                                        if (!unlocked) {
                                            PixelBadge(
                                                text = "需战机",
                                                bgColor = c.surface,
                                                borderColor = c.borderSubtle,
                                                textColor = c.textTertiary,
                                                fontSize = 9.5.sp
                                            )
                                        } else if (!wUnlocked) {
                                            val canBuyW = save.coins >= w.unlockCost
                                            PixelButton(
                                                text = "买 ${w.unlockCost}",
                                                bgColor = if (canBuyW) c.signal else c.surface,
                                                textColor = if (canBuyW) c.onSignal else c.textTertiary,
                                                enabled = canBuyW,
                                                fontSize = 10.5.sp,
                                                verticalPadding = 6.dp,
                                                horizontalPadding = 8.dp,
                                                onClick = {
                                                    haptics?.success()
                                                    audio?.play(GwSfx.POWERUP)
                                                    onUpdateSave(
                                                        save.copy(
                                                            coins = save.coins - w.unlockCost,
                                                            unlockedShipWeapons = (unlockedWeapons + w.id).distinct(),
                                                            shipWeaponLevels = weaponLevels + (w.id to 1),
                                                            equippedShipWeapons = equippedMap + (inspected.id to w.id)
                                                        )
                                                    )
                                                }
                                            )
                                        } else {
                                            Column(
                                                horizontalAlignment = Alignment.End,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (!wEquipped) {
                                                    PixelButton(
                                                        text = "装备",
                                                        bgColor = c.signal,
                                                        textColor = c.onSignal,
                                                        fontSize = 10.sp,
                                                        verticalPadding = 5.dp,
                                                        horizontalPadding = 9.dp,
                                                        onClick = {
                                                            haptics?.tick()
                                                            audio?.play(GwSfx.UI_CLICK)
                                                            onUpdateSave(
                                                                save.copy(equippedShipWeapons = equippedMap + (inspected.id to w.id))
                                                            )
                                                        }
                                                    )
                                                }
                                                if (wLv < 5) {
                                                    val canUpW = save.coins >= wUpCost
                                                    PixelButton(
                                                        text = "升 ${wUpCost}",
                                                        bgColor = if (canUpW) c.warningSoft else c.surface,
                                                        textColor = if (canUpW) c.warning else c.textTertiary,
                                                        borderColor = if (canUpW) c.warning else c.borderSubtle,
                                                        enabled = canUpW,
                                                        fontSize = 10.sp,
                                                        verticalPadding = 5.dp,
                                                        horizontalPadding = 8.dp,
                                                        onClick = {
                                                            haptics?.success()
                                                            audio?.play(GwSfx.POWERUP)
                                                            onUpdateSave(
                                                                save.copy(
                                                                    coins = save.coins - wUpCost,
                                                                    shipWeaponLevels = weaponLevels + (w.id to (wLv + 1))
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
                        }
                    }

                    // Bottom ship-level upgrade / equip / unlock actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (unlocked) {
                            if (lv < 5) {
                                val canUp = save.coins >= upCost
                                PixelButton(
                                    text = "强化Lv.${lv + 1} (${upCost})",
                                    modifier = Modifier.weight(1f),
                                    bgColor = if (canUp) c.warningSoft else c.surface,
                                    textColor = if (canUp) c.warning else c.textTertiary,
                                    borderColor = if (canUp) c.warning else c.borderSubtle,
                                    enabled = canUp,
                                    fontSize = 12.sp,
                                    verticalPadding = 9.dp,
                                    onClick = {
                                        haptics?.success()
                                        audio?.play(GwSfx.POWERUP)
                                        onUpdateSave(
                                            save.copy(
                                                coins = save.coins - upCost,
                                                shipLevels = levelsMap + (inspected.id to (lv + 1))
                                            )
                                        )
                                    }
                                )
                            }
                            PixelButton(
                                text = if (equipped) "当前出战中" else "设为主战机",
                                modifier = Modifier.weight(1f),
                                bgColor = if (equipped) c.surface else c.signal,
                                textColor = if (equipped) c.mint else c.onSignal,
                                borderColor = if (equipped) c.mint else c.borderStrong,
                                enabled = !equipped,
                                fontSize = 12.5.sp,
                                verticalPadding = 9.dp,
                                onClick = {
                                    haptics?.tick()
                                    audio?.play(GwSfx.UI_CLICK)
                                    onUpdateSave(save.copy(selectedShip = inspected.id))
                                }
                            )
                        } else if (inspected.requiresRedeemCode) {
                            PixelButton(
                                text = "兑换码解锁 · 去设置",
                                modifier = Modifier.fillMaxWidth(),
                                bgColor = Color(0xFF2E1065),
                                textColor = Color(0xFFFDE68A),
                                borderColor = Color(0xFFC084FC),
                                fontSize = 12.5.sp,
                                verticalPadding = 10.dp,
                                onClick = {
                                    haptics?.tap()
                                    audio?.play(GwSfx.UI_CLICK)
                                    onOpenSettings()
                                }
                            )
                        } else if (inspected.shopExclusive) {
                            val priceLabel = if (inspected.diamondCost > 0) "${inspected.diamondCost}钻" else "${inspected.unlockCost}币"
                            PixelButton(
                                text = "前往商店解锁 ($priceLabel)",
                                modifier = Modifier.fillMaxWidth(),
                                bgColor = if (inspected.diamondCost > 0) Color(0xFF0284C7) else c.warning,
                                textColor = if (inspected.diamondCost > 0) Color.White else c.bgBase,
                                borderColor = if (inspected.diamondCost > 0) Color(0xFF7DD3FC) else Color(0xFFFEF08A),
                                fontSize = 12.5.sp,
                                verticalPadding = 10.dp,
                                onClick = {
                                    haptics?.tap()
                                    audio?.play(GwSfx.UI_CLICK)
                                    onOpenShop()
                                }
                            )
                        } else if (bossReqName != null) {
                            PixelBadge(
                                text = "击败「$bossReqName」解锁战机",
                                modifier = Modifier.fillMaxWidth(),
                                bgColor = c.surface,
                                borderColor = c.borderSubtle,
                                textColor = c.textTertiary,
                                fontSize = 12.sp,
                                leadingIcon = { PixelIconLock(Modifier.size(13.dp), c.textTertiary) }
                            )
                        } else {
                            val canBuy = inspected.unlockCost > 0 && save.coins >= inspected.unlockCost
                            PixelButton(
                                text = "解锁战机 · ${inspected.unlockCost} 币",
                                modifier = Modifier.fillMaxWidth(),
                                bgColor = if (canBuy) c.signal else c.surface,
                                textColor = if (canBuy) c.onSignal else c.textTertiary,
                                enabled = canBuy,
                                fontSize = 13.sp,
                                verticalPadding = 10.dp,
                                onClick = {
                                    haptics?.success()
                                    audio?.play(GwSfx.POWERUP)
                                    onUpdateSave(
                                        save.copy(
                                            coins = save.coins - inspected.unlockCost,
                                            unlockedShips = (unlockedList + inspected.id).distinct(),
                                            shipLevels = levelsMap + (inspected.id to 1),
                                            selectedShip = inspected.id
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
}

/* ==================== 4. Gear & Settings ==================== */

@Composable
internal fun GearScreen(
    save: GoziWarSave,
    onUpdateSave: (GoziWarSave) -> Unit,
    onOpenShop: () -> Unit = {},
    onBack: () -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    val stats = remember(save) { computeWarStats(save) }

    Box(modifier = Modifier.fillMaxSize()) {
        GoziWarBackdropLayer(modifier = Modifier.fillMaxSize())
        Box(modifier = Modifier.fillMaxSize().background(c.bgBase.copy(alpha = 0.82f)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScreenHeaderBar(
                title = "护甲与饰品",
                coins = save.coins,
                diamonds = save.diamonds,
                onShopClick = onOpenShop,
                onBack = onBack
            )

            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                fillColor = c.surfaceElevated,
                borderColor = c.signal,
                rivets = false,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PixelText("当前出战总战力配置", fontSize = 11.5.sp, color = c.signal)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WarStatPill("生命", "${stats.maxHp}", c.mint)
                        WarStatPill("护盾", "${stats.maxShield}", Color(0xFF38BDF8))
                        WarStatPill("防御", "${stats.defense}", c.textPrimary)
                        WarStatPill("攻击", "${stats.damage}", c.warning)
                        WarStatPill("暴击", "${(stats.critChance * 100f).roundToInt()}%", c.danger)
                    }
                }
            }

            PixelPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                fillColor = c.surfaceElevated,
                borderColor = c.borderStrong,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PixelText("战甲防具", fontSize = 12.sp, color = c.signal)
                    WAR_ARMORS.forEach { a ->
                        val unlocked = save.unlockedArmors.contains(a.id)
                        val equipped = save.equippedArmor == a.id
                        val canBuy = save.coins >= a.unlockCost
                        WarGearRow(a.name, a.desc, unlocked, equipped, a.unlockCost, canBuy) {
                            if (unlocked) {
                                haptics?.tick()
                                audio?.play(GwSfx.UI_CLICK)
                                onUpdateSave(save.copy(equippedArmor = a.id))
                            } else if (canBuy) {
                                haptics?.success()
                                audio?.play(GwSfx.POWERUP)
                                onUpdateSave(
                                    save.copy(
                                        coins = save.coins - a.unlockCost,
                                        unlockedArmors = save.unlockedArmors + a.id,
                                        equippedArmor = a.id
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .height(2.dp)
                            .background(c.borderSubtle)
                    )

                    PixelText("战术饰品", fontSize = 12.sp, color = c.warning)
                    WAR_CHARMS.forEach { ch ->
                        val unlocked = save.unlockedCharms.contains(ch.id)
                        val equipped = save.equippedCharm == ch.id
                        val canBuy = save.coins >= ch.unlockCost
                        WarGearRow(ch.name, ch.desc, unlocked, equipped, ch.unlockCost, canBuy) {
                            if (unlocked) {
                                haptics?.tick()
                                audio?.play(GwSfx.UI_CLICK)
                                onUpdateSave(save.copy(equippedCharm = ch.id))
                            } else if (canBuy) {
                                haptics?.success()
                                audio?.play(GwSfx.POWERUP)
                                onUpdateSave(
                                    save.copy(
                                        coins = save.coins - ch.unlockCost,
                                        unlockedCharms = save.unlockedCharms + ch.id,
                                        equippedCharm = ch.id
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsScreen(
    save: GoziWarSave,
    artCache: BattleArtCache,
    onUpdateSave: (GoziWarSave) -> Unit,
    onOpenShop: () -> Unit = {},
    onBack: () -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    var codeInput by remember { mutableStateOf("") }
    var codeStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var logoTapCount by remember { mutableIntStateOf(0) }
    var devCodesRevealed by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        GoziWarBackdropLayer(modifier = Modifier.fillMaxSize())
        Box(modifier = Modifier.fillMaxSize().background(c.bgBase.copy(alpha = 0.82f)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScreenHeaderBar(
                title = "设置",
                coins = save.coins,
                diamonds = save.diamonds,
                onShopClick = onOpenShop,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = c.surfaceElevated,
                    borderColor = c.borderStrong,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingToggleRow("音乐", save.musicEnabled) {
                            onUpdateSave(save.copy(musicEnabled = it))
                            audio?.setMusicEnabled(it)
                        }
                        SettingToggleRow("音效", save.soundEnabled) {
                            onUpdateSave(save.copy(soundEnabled = it))
                            audio?.setSfxEnabled(it)
                        }
                        SettingToggleRow("震动", save.hapticEnabled) {
                            onUpdateSave(save.copy(hapticEnabled = it))
                            if (it) haptics?.accent()
                        }
                    }
                }

                // Local Developer Redeem Code Section
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = c.surfaceElevated,
                    borderColor = Color(0xFFC084FC),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PixelText("战机兑换码", fontSize = 13.sp, color = Color(0xFFFDE68A))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .background(c.bgRaised)
                                    .border(1.5.dp, c.borderStrong, RectangleShape)
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (codeInput.isEmpty()) {
                                    PixelText(
                                        text = "输入兑换码",
                                        fontSize = 12.sp,
                                        color = c.textTertiary,
                                        shadow = false
                                    )
                                }
                                BasicTextField(
                                    value = codeInput,
                                    onValueChange = { codeInput = it.uppercase().take(20) },
                                    singleLine = true,
                                    cursorBrush = SolidColor(c.signal),
                                    textStyle = TextStyle(
                                        color = c.textPrimary,
                                        fontSize = 13.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            PixelButton(
                                text = "兑换",
                                bgColor = Color(0xFF581C87),
                                textColor = Color(0xFFFDE68A),
                                borderColor = Color(0xFFC084FC),
                                fontSize = 12.5.sp,
                                verticalPadding = 9.dp,
                                horizontalPadding = 14.dp,
                                onClick = {
                                    val (updated, msg) = tryRedeemCode(save, codeInput)
                                    if (updated != null) {
                                        haptics?.success()
                                        audio?.play(GwSfx.POWERUP)
                                        onUpdateSave(updated)
                                        codeInput = ""
                                        codeStatus = true to msg
                                    } else {
                                        haptics?.softWarn()
                                        audio?.play(GwSfx.UI_CLICK)
                                        codeStatus = false to msg
                                    }
                                }
                            )
                        }
                        val status = codeStatus
                        if (status != null) {
                            PixelText(
                                text = status.second,
                                fontSize = 11.sp,
                                color = if (status.first) c.mint else c.danger,
                                shadow = false
                            )
                        }
                    }
                }

                if (devCodesRevealed) {
                    PixelPanel(
                        modifier = Modifier.fillMaxWidth(),
                        fillColor = Color(0xFF140A29),
                        borderColor = Color(0xFFFDE047),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PixelText("开发者机库密钥", fontSize = 13.sp, color = Color(0xFFFDE047))
                            DEVELOPER_REDEEM_CODES.filter { !it.isSuper }.forEach { def ->
                                val already = safeUnlockedShips(save).contains(def.shipId)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(c.bgRaised)
                                        .border(
                                            1.dp,
                                            if (def.isSuper) Color(0xFFFDE047) else c.borderSubtle,
                                            RectangleShape
                                        )
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        PixelText(
                                            text = def.title,
                                            fontSize = 11.sp,
                                            color = if (def.isSuper) Color(0xFFFDE047) else c.textPrimary,
                                            shadow = false
                                        )
                                        PixelText(
                                            text = def.code,
                                            fontSize = 11.5.sp,
                                            color = c.signal,
                                            mono = true,
                                            shadow = false
                                        )
                                    }
                                    PixelButton(
                                        text = if (already) "已兑换" else "填入",
                                        bgColor = if (already) c.surface else c.signal,
                                        textColor = if (already) c.mint else c.onSignal,
                                        enabled = !already,
                                        fontSize = 10.5.sp,
                                        verticalPadding = 5.dp,
                                        horizontalPadding = 10.dp,
                                        onClick = {
                                            haptics?.tick()
                                            audio?.play(GwSfx.UI_CLICK)
                                            codeInput = def.code
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Home Logo (tap repeatedly 7x to reveal developer redeem codes)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = artCache.titleLogo,
                    contentDescription = "Goziwar",
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.None,
                    modifier = Modifier
                        .fillMaxWidth(0.56f)
                        .heightIn(max = 58.dp)
                        .clickable {
                            logoTapCount++
                            if (logoTapCount >= 7) {
                                if (!devCodesRevealed) {
                                    haptics?.success()
                                    audio?.play(GwSfx.POWERUP)
                                } else {
                                    haptics?.tick()
                                    audio?.play(GwSfx.UI_CLICK)
                                }
                                devCodesRevealed = true
                            } else {
                                haptics?.tap()
                            }
                        }
                )
            }
        }
    }
}

/* ==================== 5. Pause & Result Overlays ==================== */

@Composable
internal fun PauseOverlay(
    stageTitle: String,
    score: Int,
    save: GoziWarSave,
    onUpdateSave: (GoziWarSave) -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onReturnHome: () -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    val diff = GameDifficulty.fromId(save.selectedDifficulty)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        PixelPanel(
            modifier = Modifier.fillMaxWidth(0.86f),
            fillColor = c.surfaceElevated,
            borderColor = c.borderStrong,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                PixelText("游戏暂停", fontSize = 18.sp, color = c.textPrimary)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PixelText(stageTitle, fontSize = 12.sp, color = c.textSecondary, shadow = false)
                    PixelBadge(
                        text = diff.label,
                        bgColor = if (diff == GameDifficulty.HELL) c.danger.copy(alpha = 0.2f) else c.surface,
                        borderColor = if (diff == GameDifficulty.HELL) c.danger else c.borderSubtle,
                        textColor = if (diff == GameDifficulty.HELL) c.danger else c.signal,
                        fontSize = 10.sp
                    )
                }
                PixelText("当前得分 $score", fontSize = 13.sp, color = c.warning, mono = true)

                Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(c.borderSubtle))

                SettingToggleRow("背景音乐", save.musicEnabled) {
                    onUpdateSave(save.copy(musicEnabled = it))
                    audio?.setMusicEnabled(it)
                }
                SettingToggleRow("战斗音效", save.soundEnabled) {
                    onUpdateSave(save.copy(soundEnabled = it))
                    audio?.setSfxEnabled(it)
                }
                SettingToggleRow("触控反馈", save.hapticEnabled) {
                    onUpdateSave(save.copy(hapticEnabled = it))
                    if (it) haptics?.accent()
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PixelButton(
                        text = "继续战斗",
                        modifier = Modifier.fillMaxWidth(),
                        bgColor = c.signal,
                        textColor = c.onSignal,
                        fontSize = 14.5.sp,
                        verticalPadding = 11.dp,
                        onClick = {
                            haptics?.tap()
                            audio?.play(GwSfx.UI_CLICK)
                            onResume()
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PixelButton(
                            text = "重新开始",
                            modifier = Modifier.weight(1f),
                            bgColor = c.bgRaised,
                            textColor = c.textPrimary,
                            fontSize = 13.sp,
                            verticalPadding = 10.dp,
                            onClick = {
                                haptics?.tap()
                                audio?.play(GwSfx.UI_CLICK)
                                onRestart()
                            }
                        )
                        PixelButton(
                            text = "返回大厅",
                            modifier = Modifier.weight(1f),
                            bgColor = c.bgRaised,
                            textColor = c.textSecondary,
                            fontSize = 13.sp,
                            verticalPadding = 10.dp,
                            onClick = {
                                haptics?.tap()
                                audio?.play(GwSfx.UI_CLICK)
                                onReturnHome()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ResultOverlay(
    cleared: Boolean,
    mode: GameMode,
    stage: StageDef?,
    stars: Int,
    score: Int,
    coinsGained: Int,
    diamondsGained: Int = 0,
    firstClearBonus: Boolean,
    waveReached: Int,
    bestCombo: Int,
    newRecord: Boolean,
    unlockedShipId: String?,
    hasNextStage: Boolean,
    artCache: BattleArtCache,
    onNextStage: () -> Unit,
    onReplay: () -> Unit,
    onBackToMapOrHome: () -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    val unlockedShip = unlockedShipId?.let { id -> WAR_SHIPS.firstOrNull { it.id == id } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.74f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        PixelPanel(
            modifier = Modifier.fillMaxWidth(0.88f),
            fillColor = c.surfaceElevated,
            borderColor = if (cleared) c.mint else c.danger,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                PixelText(
                    text = when {
                        cleared -> "关卡通关"
                        mode == GameMode.ENDLESS -> "无尽战报"
                        else -> "作战失败"
                    },
                    fontSize = 19.sp,
                    color = if (cleared) c.mint else c.danger
                )

                if (stage != null && mode == GameMode.STAGE) {
                    PixelText("${stage.id} ${stage.name}", fontSize = 12.5.sp, color = c.textSecondary, shadow = false)
                }

                if (cleared) {
                    PixelStarRow(stars = stars, maxStars = 3, starSize = 26.dp)
                }

                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    fillColor = c.bgRaised,
                    borderColor = c.borderSubtle,
                    rivets = false,
                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        WarStatPill("得分", "$score", c.textPrimary)
                        WarStatPill("获得金币", "+$coinsGained", c.warning)
                        WarStatPill("最高连击", "$bestCombo", c.signal)
                        if (!cleared) WarStatPill("波次", "第${waveReached}波", c.textSecondary)
                    }
                }

                if (diamondsGained > 0) {
                    PixelBadge(
                        text = "首次首领/波次成就奖励 +$diamondsGained 钻石",
                        bgColor = Color(0xFF0C2D48),
                        borderColor = Color(0xFF38BDF8),
                        textColor = Color(0xFF7DD3FC),
                        fontSize = 11.sp
                    )
                }
                if (firstClearBonus) {
                    PixelBadge(
                        text = "首次通关奖励 ×2 已发放",
                        bgColor = c.warningSoft,
                        borderColor = c.warning,
                        textColor = c.warning,
                        fontSize = 11.sp
                    )
                }
                if (newRecord) {
                    PixelBadge(
                        text = "新最高分纪录",
                        bgColor = c.mint.copy(alpha = 0.2f),
                        borderColor = c.mint,
                        textColor = c.mint,
                        fontSize = 11.sp
                    )
                }

                if (unlockedShip != null) {
                    PixelPanel(
                        modifier = Modifier.fillMaxWidth(),
                        fillColor = c.signal.copy(alpha = 0.14f),
                        borderColor = c.signal,
                        rivets = false,
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ShipAvatarView(unlockedShip.id, artCache, Modifier.size(44.dp))
                            Column {
                                PixelText("新战机解锁：${unlockedShip.name}", fontSize = 13.sp, color = c.signal)
                                PixelText(unlockedShip.desc, fontSize = 10.5.sp, color = c.textSecondary, shadow = false)
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (cleared && hasNextStage) {
                        PixelButton(
                            text = "下一关",
                            modifier = Modifier.fillMaxWidth(),
                            bgColor = c.signal,
                            textColor = c.onSignal,
                            fontSize = 14.5.sp,
                            verticalPadding = 11.dp,
                            onClick = {
                                haptics?.success()
                                audio?.play(GwSfx.UI_CLICK)
                                onNextStage()
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PixelButton(
                            text = if (cleared) "重玩" else "重试",
                            modifier = Modifier.weight(1f),
                            bgColor = if (cleared && hasNextStage) c.bgRaised else c.signal,
                            textColor = if (cleared && hasNextStage) c.textPrimary else c.onSignal,
                            fontSize = 13.sp,
                            verticalPadding = 10.dp,
                            onClick = {
                                haptics?.success()
                                audio?.play(GwSfx.UI_CLICK)
                                onReplay()
                            }
                        )
                        PixelButton(
                            text = if (mode == GameMode.STAGE) "地图" else "大厅",
                            modifier = Modifier.weight(1f),
                            bgColor = c.bgRaised,
                            textColor = c.textSecondary,
                            fontSize = 13.sp,
                            verticalPadding = 10.dp,
                            onClick = {
                                haptics?.tap()
                                audio?.play(GwSfx.UI_CLICK)
                                onBackToMapOrHome()
                            }
                        )
                    }
                }
            }
        }
    }
}

/* ==================== Shared Screen Pieces ==================== */

@Composable
private fun ScreenHeaderBar(
    title: String,
    coins: Int,
    diamonds: Int = 0,
    onShopClick: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PixelButton(
            text = "返回",
            bgColor = c.surface.copy(alpha = 0.94f),
            textColor = c.textPrimary,
            fontSize = 12.5.sp,
            verticalPadding = 6.dp,
            horizontalPadding = 10.dp,
            leadingIcon = { GoziWarIconChevronLeft(Modifier.size(14.dp), c.textPrimary) },
            onClick = {
                haptics?.tap()
                audio?.play(GwSfx.UI_CLICK)
                onBack()
            }
        )
        PixelText(title, fontSize = 16.5.sp, color = c.textPrimary)
        CurrencyShopPill(
            coins = coins,
            diamonds = diamonds,
            showShopTag = onShopClick != null,
            onClick = onShopClick
        )
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalGoziWarColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PixelText(label, fontSize = 13.sp, color = c.textPrimary, shadow = false)
        PixelToggle(checked = checked, onChange = onChange)
    }
}

@Composable
internal fun WarStatPill(label: String, value: String, tint: Color) {
    val c = LocalGoziWarColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        PixelText(value, fontSize = 13.5.sp, color = tint, mono = true)
        PixelText(label, fontSize = 10.sp, color = c.textTertiary, shadow = false)
    }
}

@Composable
internal fun WarGearRow(
    name: String,
    desc: String,
    unlocked: Boolean,
    equipped: Boolean,
    cost: Int,
    canBuy: Boolean,
    onAction: () -> Unit
) {
    val c = LocalGoziWarColors.current
    PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        fillColor = c.bgRaised,
        borderColor = if (equipped) c.signal else c.borderSubtle,
        rivets = false,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PixelText(name, fontSize = 12.5.sp, color = c.textPrimary)
                PixelText(desc, fontSize = 10.5.sp, color = c.textTertiary, shadow = false)
            }
            PixelButton(
                text = when {
                    equipped -> "已装备"
                    unlocked -> "装备"
                    else -> "解锁 $cost"
                },
                bgColor = if (equipped || (!unlocked && canBuy)) c.signal else c.surface,
                textColor = when {
                    equipped -> c.onSignal
                    unlocked -> c.textPrimary
                    canBuy -> c.onSignal
                    else -> c.textTertiary
                },
                borderColor = if (equipped || (!unlocked && canBuy)) c.borderStrong else c.borderSubtle,
                enabled = !equipped && (unlocked || canBuy),
                fontSize = 11.sp,
                verticalPadding = 6.dp,
                horizontalPadding = 10.dp,
                onClick = onAction
            )
        }
    }
}
