package com.goziwords.goziwar

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GoziWarScreen(
    save: GoziWarSave,
    onUpdateSave: (GoziWarSave) -> Unit,
    onExitApp: () -> Unit
) {
    val c = LocalGoziWarColors.current
    val haptics = LocalGoziWarHaptics.current
    val audio = LocalGoziWarAudio.current

    val artCache = rememberBattleArtCache()
    val engine = remember { GoziWarEngine() }
    var screen by remember { mutableStateOf(WarScreen.HOME) }
    var selectedWorld by remember { mutableIntStateOf(1) }
    var activeMode by remember { mutableStateOf(GameMode.STAGE) }
    var activeStage by remember { mutableStateOf<StageDef?>(WAR_STAGES.first()) }

    var frameTick by remember { mutableLongStateOf(0L) }
    var resultCleared by remember { mutableStateOf(false) }
    var resultStars by remember { mutableIntStateOf(0) }
    var resultFirstClear by remember { mutableStateOf(false) }
    var resultUnlockedShip by remember { mutableStateOf<String?>(null) }
    var resultDiamonds by remember { mutableIntStateOf(0) }
    var lastRunScore by remember { mutableIntStateOf(0) }
    var lastRunCoins by remember { mutableIntStateOf(0) }
    var lastRunWave by remember { mutableIntStateOf(1) }
    var lastRunBestCombo by remember { mutableIntStateOf(0) }
    var lastRunNewRecord by remember { mutableStateOf(false) }
    var pendingStageLaunch by remember { mutableStateOf<StageDef?>(null) }
    var pendingEndlessLaunch by remember { mutableStateOf(false) }
    var pendingEndlessBuffs by remember { mutableStateOf<List<EndlessBuffDef>?>(null) }
    var coopWaitingPeerBuff by remember { mutableStateOf(false) }
    var coopLocalPickedTitle by remember { mutableStateOf<String?>(null) }
    var coopBuffWave by remember { mutableIntStateOf(1) }
    val clientDisplayBuffs = remember { EndlessRunBuffs() }
    var activeLanSession by remember { mutableStateOf<LanCoopSession?>(null) }
    var coopClientBurstTrigger by remember { mutableIntStateOf(0) }

    val latestSave by rememberUpdatedState(save)
    val latestOnUpdateSave by rememberUpdatedState(onUpdateSave)
    val currentStats = remember(save) { computeWarStats(save) }
    val coopScope = rememberCoroutineScope()

    val dmgTextPaint = remember {
        Paint().apply {
            isAntiAlias = false
            isFilterBitmap = false
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }
    val bubbleTextPaint = remember {
        Paint().apply {
            isAntiAlias = false
            isFilterBitmap = false
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }
    val reusablePath = remember { Path() }

    DisposableEffect(audio) {
        engine.sfx = { s -> audio?.play(s) }
        onDispose {
            engine.sfx = null
            activeLanSession?.close()
        }
    }

    fun closeLanIfAny() {
        activeLanSession?.close()
        activeLanSession = null
    }

    fun startRun(
        mode: GameMode,
        stage: StageDef?,
        chosenDifficulty: GameDifficulty? = null,
        lanSession: LanCoopSession? = null,
        peerStats: WarPlayerStats? = null,
        isCoopClient: Boolean = false
    ) {
        if (lanSession == null) {
            closeLanIfAny()
        } else {
            activeLanSession = lanSession
        }
        activeMode = mode
        activeStage = stage
        lastRunCoins = 0
        lastRunScore = 0
        lastRunBestCombo = 0
        lastRunNewRecord = false
        resultCleared = false
        resultStars = 0
        resultFirstClear = false
        resultUnlockedShip = null
        resultDiamonds = 0
        pendingEndlessBuffs = null
        coopWaitingPeerBuff = false
        coopLocalPickedTitle = null
        clientDisplayBuffs.dmgMul = 1f
        clientDisplayBuffs.flatDmgAdd = 0
        clientDisplayBuffs.bossDmgMul = 1f
        clientDisplayBuffs.fireRateMul = 1f
        clientDisplayBuffs.pickedIds.clear()
        val diff = chosenDifficulty ?: GameDifficulty.fromId(latestSave.selectedDifficulty)
        engine.reset(
            w = engine.width,
            h = engine.height,
            nextStats = computeWarStats(latestSave),
            gameMode = mode,
            stage = stage,
            gameDifficulty = diff,
            peerStats = peerStats,
            isCoopClient = isCoopClient
        )
        screen = WarScreen.PLAYING
    }

    // Lifecycle ON_PAUSE auto-pause
    @Suppress("DEPRECATION")
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE && screen == WarScreen.PLAYING) {
                screen = WarScreen.PAUSED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back handling per screen
    BackHandler(enabled = screen != WarScreen.HOME) {
        when (screen) {
            WarScreen.PLAYING -> {
                audio?.play(GwSfx.PAUSE)
                screen = WarScreen.PAUSED
            }
            WarScreen.PAUSED -> {
                audio?.play(GwSfx.UI_CLICK)
                screen = WarScreen.PLAYING
            }
            WarScreen.RESULT -> {
                screen = if (activeMode == GameMode.STAGE) WarScreen.WORLD_MAP else WarScreen.HOME
            }
            else -> screen = WarScreen.HOME
        }
    }

    // Music track routing & pause/resume
    LaunchedEffect(screen, engine.bossActive, activeMode, activeStage) {
        if (screen == WarScreen.PAUSED) {
            audio?.pause()
        } else {
            audio?.resume()
            val track = when (screen) {
                WarScreen.PLAYING -> when {
                    engine.bossActive -> GwTrack.BOSS
                    activeMode == GameMode.STAGE && (activeStage?.world == 2) -> GwTrack.WORLD2
                    else -> GwTrack.WORLD1
                }
                else -> GwTrack.HOME
            }
            audio?.playTrack(track)
        }
    }

    // 120Hz Battle Loop (freezes cleanly on PAUSED or Endless buff pick; resets lastNs on resume)
    LaunchedEffect(screen, pendingEndlessBuffs, coopWaitingPeerBuff) {
        val pausedForBuff = pendingEndlessBuffs != null || coopWaitingPeerBuff
        if (screen == WarScreen.PLAYING && !pausedForBuff) {
            var lastNs = 0L
            var lastSnapNs = 0L
            while (screen == WarScreen.PLAYING && pendingEndlessBuffs == null && !coopWaitingPeerBuff) {
                withFrameNanos { ns ->
                    if (lastNs != 0L) {
                        val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                        engine.step(
                            dt = dt,
                            accentColor = c.signal,
                            mintColor = c.mint,
                            warningColor = c.warning,
                            dangerColor = c.danger,
                            onEnemyDestroyed = { haptics?.tick(withSound = false) },
                            onBossDefeated = { bossId, rewardCoins ->
                                haptics?.success(withSound = false)
                                val cur = latestSave
                                val curBosses = safeDefeatedBosses(cur)
                                val newBosses = if (bossId != null) (curBosses + bossId).distinct() else curBosses
                                val curMilestones = safeClaimedDiamondMilestones(cur)
                                val isFinalBoss = bossId == "crimson_witch" || bossId == "moyin"
                                val bossMilestoneKey = if (isFinalBoss && bossId != null) "boss_$bossId" else null
                                val grantDiamond = if (bossMilestoneKey != null && !curMilestones.contains(bossMilestoneKey)) 1 else 0
                                val newMilestones = if (grantDiamond > 0 && bossMilestoneKey != null) {
                                    (curMilestones + bossMilestoneKey).distinct()
                                } else curMilestones
                                if (grantDiamond > 0) {
                                    resultDiamonds += grantDiamond
                                }
                                if (activeMode == GameMode.ENDLESS) {
                                    latestOnUpdateSave(
                                        cur.copy(
                                            coins = cur.coins + rewardCoins,
                                            diamonds = cur.diamonds + grantDiamond,
                                            claimedDiamondMilestones = newMilestones,
                                            bossKills = cur.bossKills + 1,
                                            highScore = maxOf(cur.highScore, engine.score),
                                            defeatedBosses = newBosses
                                        )
                                    )
                                    engine.runCoins = (engine.runCoins - rewardCoins).coerceAtLeast(0)
                                    lastRunCoins += rewardCoins
                                } else {
                                    latestOnUpdateSave(
                                        cur.copy(
                                            diamonds = cur.diamonds + grantDiamond,
                                            claimedDiamondMilestones = newMilestones,
                                            bossKills = cur.bossKills + 1,
                                            highScore = maxOf(cur.highScore, engine.score),
                                            defeatedBosses = newBosses
                                        )
                                    )
                                }
                            },
                            onStageCleared = { starsEarned, baseReward ->
                                haptics?.success(withSound = false)
                                val cur = latestSave
                                val st = activeStage
                                val clearedList = safeClearedStages(cur)
                                val starsMap = safeStageStars(cur)
                                val isFirst = st != null && !clearedList.contains(st.id)
                                val stageCoins = if (isFirst) baseReward * 2 else baseReward
                                val totalGain = stageCoins + engine.runCoins
                                val newCleared = if (st != null) (clearedList + st.id).distinct() else clearedList
                                val newStars = if (st != null) {
                                    starsMap + (st.id to maxOf(starsMap[st.id] ?: 0, starsEarned))
                                } else starsMap

                                val curShips = safeUnlockedShips(cur)
                                val curLevels = safeShipLevels(cur)
                                val bossId = st?.bossId
                                val unlockShip = if (bossId != null) WAR_SHIPS.firstOrNull { it.unlockBossId == bossId } else null
                                val newlyUnlockedId = if (unlockShip != null && !curShips.contains(unlockShip.id)) unlockShip.id else null
                                val newShips = if (newlyUnlockedId != null) (curShips + newlyUnlockedId).distinct() else curShips
                                val newLevels = if (newlyUnlockedId != null) curLevels + (newlyUnlockedId to 1) else curLevels

                                val isNewRec = engine.score > cur.highScore
                                lastRunScore = engine.score
                                lastRunCoins = totalGain
                                lastRunWave = engine.wave
                                lastRunBestCombo = engine.bestCombo
                                lastRunNewRecord = isNewRec
                                resultCleared = true
                                resultStars = starsEarned
                                resultFirstClear = isFirst
                                resultUnlockedShip = newlyUnlockedId

                                latestOnUpdateSave(
                                    cur.copy(
                                        highScore = maxOf(cur.highScore, engine.score),
                                        coins = cur.coins + totalGain,
                                        clearedStages = newCleared,
                                        stageStars = newStars,
                                        unlockedShips = newShips,
                                        shipLevels = newLevels
                                    )
                                )
                                activeLanSession?.let { s ->
                                    val msg = "END|1|$starsEarned|$totalGain|${engine.score}|${engine.wave}|${engine.bestCombo}"
                                    coopScope.launch(Dispatchers.IO) {
                                        s.sendLine(msg)
                                        s.close()
                                    }
                                    activeLanSession = null
                                }
                                screen = WarScreen.RESULT
                            },
                            onDropCaught = { haptics?.tick(withSound = false) },
                            onBossWarning = { haptics?.softWarn(withSound = false) },
                            onPlayerHit = { haptics?.softWarn(withSound = false) },
                            onRequestEndlessBuff = { choices ->
                                coopBuffWave = engine.wave
                                pendingEndlessBuffs = choices
                                coopLocalPickedTitle = null
                                if (engine.coopActive && !engine.coopIsClient) {
                                    coopWaitingPeerBuff = true
                                    val p2Choices = ENDLESS_BUFF_POOL.shuffled().take(3)
                                    val offerMsg = "BUFF_OFFER|${engine.wave}|${p2Choices.joinToString(",") { it.id }}"
                                    activeLanSession?.sendPriority(offerMsg)
                                }
                            },
                            onEndlessWaveMilestone = { waveNum ->
                                val isMilestone = waveNum == 20 || waveNum == 50 || (waveNum >= 100 && waveNum % 50 == 0)
                                if (isMilestone) {
                                    val cur = latestSave
                                    val curMilestones = safeClaimedDiamondMilestones(cur)
                                    val key = "endless_w$waveNum"
                                    if (!curMilestones.contains(key)) {
                                        resultDiamonds += 1
                                        latestOnUpdateSave(
                                            cur.copy(
                                                diamonds = cur.diamonds + 1,
                                                claimedDiamondMilestones = (curMilestones + key).distinct()
                                            )
                                        )
                                    }
                                }
                            },
                            onGameOver = {
                                haptics?.softWarn(withSound = false)
                                val cur = latestSave
                                val isNew = engine.score > cur.highScore
                                lastRunScore = engine.score
                                lastRunCoins += engine.runCoins
                                lastRunWave = engine.wave
                                lastRunBestCombo = engine.bestCombo
                                lastRunNewRecord = isNew
                                resultCleared = false
                                resultStars = 0
                                resultFirstClear = false
                                resultUnlockedShip = null
                                latestOnUpdateSave(
                                    cur.copy(
                                        highScore = maxOf(cur.highScore, engine.score),
                                        coins = cur.coins + engine.runCoins
                                    )
                                )
                                activeLanSession?.let { s ->
                                    val msg = "END|0|0|${engine.runCoins}|${engine.score}|${engine.wave}|${engine.bestCombo}"
                                    coopScope.launch(Dispatchers.IO) {
                                        s.sendLine(msg)
                                        s.close()
                                    }
                                    activeLanSession = null
                                }
                                screen = WarScreen.RESULT
                            }
                        )
                        if (engine.coopActive && !engine.coopIsClient) {
                            while (true) {
                                val warn = engine.pendingHostWarnings.poll() ?: break
                                activeLanSession?.sendPriority("WARN|${warn.replace('|', ' ')}")
                            }
                            if (lastSnapNs == 0L || ns - lastSnapNs >= 33_000_000L) {
                                lastSnapNs = ns
                                activeLanSession?.offerLatestUdpBinary(engine.encodeLanBinarySnapshot())
                            }
                        }
                    }
                    lastNs = ns
                    frameTick++
                }
            }
        }
    }

    // LAN Co-op Lock-Free Dual-Channel Sync Loop (UDP binary snapshots/inputs + TCP reliable hit/buff/end control)
    LaunchedEffect(screen, activeLanSession, engine.coopIsClient) {
        val sess = activeLanSession ?: return@LaunchedEffect
        if (screen != WarScreen.PLAYING) return@LaunchedEffect

        val readerJob = launch(Dispatchers.IO) {
            while (isActive && sess.connected) {
                val line = sess.readLineBlocking() ?: break
                if (line.startsWith("UDP_PORT|")) {
                    val p = line.substringAfter("UDP_PORT|").trim().toIntOrNull()
                    if (p != null) sess.setPeerUdpPort(p)
                } else if (!engine.coopIsClient) {
                    if (line.startsWith("HIT|")) {
                        val dmg = line.substringAfter("HIT|").trim().toIntOrNull() ?: 0
                        if (dmg > 0) engine.pendingRemoteP2Hits.offer(dmg)
                    } else if (line == "ULT") {
                        engine.p2UltRequested = true
                    } else if (line.startsWith("INPUT|")) {
                        val p = line.split('|')
                        if (p.size >= 4) {
                            val nx = (p[1].toFloatOrNull() ?: 0.5f).coerceIn(0f, 1f)
                            val ny = (p[2].toFloatOrNull() ?: 0.74f).coerceIn(0f, 1f)
                            engine.p2TargetNormX = nx
                            engine.p2TargetNormY = ny
                            engine.p2HasNetworkTarget = true
                            if (p[3] == "1") engine.p2UltRequested = true
                        }
                    } else if (line.startsWith("BUFF_PICK|")) {
                        val bid = line.substringAfter("BUFF_PICK|").trim()
                        val buff = ENDLESS_BUFF_POOL.firstOrNull { it.id == bid }
                        withContext(Dispatchers.Main) {
                            if (buff != null) engine.applyP2EndlessBuff(buff)
                            coopWaitingPeerBuff = false
                            if (pendingEndlessBuffs == null) {
                                coopLocalPickedTitle = null
                                sess.sendPriority("BUFF_DONE")
                            }
                        }
                    }
                } else {
                    if (line.startsWith("WARN|")) {
                        val wText = line.substringAfter("WARN|").ifEmpty { null }
                        if (wText != null) {
                            withContext(Dispatchers.Main) {
                                engine.warningBanner = wText
                                engine.warningTimer = 1.6f
                            }
                        }
                    } else if (line.startsWith("BUFF_OFFER|")) {
                        val p = line.split('|')
                        val wv = p.getOrNull(1)?.toIntOrNull() ?: engine.wave
                        val ids = p.getOrNull(2)?.split(',') ?: emptyList()
                        val choices = ids.mapNotNull { id -> ENDLESS_BUFF_POOL.firstOrNull { it.id == id } }
                            .ifEmpty { ENDLESS_BUFF_POOL.take(3) }
                        withContext(Dispatchers.Main) {
                            coopBuffWave = wv
                            pendingEndlessBuffs = choices
                            coopWaitingPeerBuff = true
                            coopLocalPickedTitle = null
                        }
                    } else if (line == "BUFF_DONE") {
                        withContext(Dispatchers.Main) {
                            pendingEndlessBuffs = null
                            coopWaitingPeerBuff = false
                            coopLocalPickedTitle = null
                        }
                    } else if (line.startsWith("END|")) {
                        val p = line.split('|')
                        val clr = (p.getOrNull(1)?.toIntOrNull() ?: 0) == 1
                        val st = p.getOrNull(2)?.toIntOrNull() ?: 0
                        val cg = p.getOrNull(3)?.toIntOrNull() ?: 0
                        val sc = p.getOrNull(4)?.toIntOrNull() ?: 0
                        val wv = p.getOrNull(5)?.toIntOrNull() ?: 1
                        val bc = p.getOrNull(6)?.toIntOrNull() ?: 0
                        withContext(Dispatchers.Main) {
                            val cur = latestSave
                            lastRunScore = sc
                            lastRunCoins = cg
                            lastRunWave = wv
                            lastRunBestCombo = bc
                            lastRunNewRecord = sc > cur.highScore
                            resultCleared = clr
                            resultStars = st
                            resultFirstClear = false
                            resultUnlockedShip = null
                            coopWaitingPeerBuff = false
                            pendingEndlessBuffs = null
                            latestOnUpdateSave(
                                cur.copy(
                                    highScore = maxOf(cur.highScore, sc),
                                    coins = cur.coins + cg
                                )
                            )
                            closeLanIfAny()
                            screen = WarScreen.RESULT
                        }
                        break
                    }
                }
            }
            if (!sess.connected) {
                withContext(Dispatchers.Main) {
                    coopWaitingPeerBuff = false
                    pendingEndlessBuffs = null
                }
            }
        }

        val udpReaderJob = launch(Dispatchers.IO) {
            val buf = ByteArray(4096)
            while (isActive && sess.connected) {
                val len = sess.receiveUdpPacket(buf)
                if (len < 0) break
                if (len == 0) continue
                if (!engine.coopIsClient) {
                    engine.handleHostUdpPacket(buf, len)
                } else if (buf[0].toInt() == 1) {
                    engine.pendingBinarySnap.set(buf.copyOf(len))
                }
            }
        }

        try {
            if (!engine.coopIsClient) {
                withContext(Dispatchers.IO) {
                    while (isActive && screen == WarScreen.PLAYING && sess.connected) {
                        sess.flushOutgoingUdp()
                        sess.flushOutgoingTick()
                        delay(8L)
                    }
                }
            } else {
                var lastBurst = coopClientBurstTrigger
                withContext(Dispatchers.IO) {
                    while (isActive && screen == WarScreen.PLAYING && sess.connected) {
                        while (true) {
                            val hDmg = engine.pendingClientOutgoingHits.poll() ?: break
                            sess.sendPriority("HIT|$hDmg")
                        }
                        val ultNow = coopClientBurstTrigger != lastBurst
                        if (ultNow) {
                            lastBurst = coopClientBurstTrigger
                            sess.sendPriority("ULT")
                        }
                        val w = engine.width.coerceAtLeast(1f)
                        val h = engine.height.coerceAtLeast(1f)
                        val nx = (engine.playerX / w).coerceIn(0f, 1f)
                        val ny = (engine.playerY / h).coerceIn(0f, 1f)
                        sess.sendUdpBinary(engine.encodeClientInputBinary(nx, ny, ultNow))
                        sess.flushOutgoingTick()
                        delay(18L)
                    }
                }
            }
        } finally {
            readerJob.cancel()
            udpReaderJob.cancel()
        }
    }

    when (screen) {
        WarScreen.HOME -> {
            Box(modifier = Modifier.fillMaxSize()) {
                HomeLobbyScreen(
                    save = save,
                    currentStats = currentStats,
                    artCache = artCache,
                    onUpdateSave = onUpdateSave,
                    onAdventure = { screen = WarScreen.WORLD_MAP },
                    onEndless = { pendingEndlessLaunch = true },
                    onOpenCoop = { screen = WarScreen.LAN_COOP },
                    onOpenHangar = { screen = WarScreen.HANGAR },
                    onOpenGear = { screen = WarScreen.GEAR },
                    onOpenShop = { screen = WarScreen.SHOP },
                    onOpenSettings = { screen = WarScreen.SETTINGS },
                    onExitApp = onExitApp
                )
                if (pendingEndlessLaunch) {
                    StageDifficultyDialog(
                        title = "无尽轮回挑战",
                        subtitle = "全7大首领轮替登场 · 每3波抽取强化卡",
                        bossId = "xunmeng",
                        baseCoins = 320,
                        isEndless = true,
                        initialDifficulty = GameDifficulty.fromId(save.selectedDifficulty),
                        artCache = artCache,
                        onConfirm = { chosen ->
                            onUpdateSave(save.copy(selectedDifficulty = chosen.id))
                            pendingEndlessLaunch = false
                            startRun(GameMode.ENDLESS, null, chosen)
                        },
                        onDismiss = { pendingEndlessLaunch = false }
                    )
                }
            }
        }
        WarScreen.WORLD_MAP -> {
            Box(modifier = Modifier.fillMaxSize()) {
                WorldMapScreen(
                    save = save,
                    selectedWorld = selectedWorld,
                    onSelectWorld = { selectedWorld = it },
                    onUpdateSave = onUpdateSave,
                    artCache = artCache,
                    onBack = { screen = WarScreen.HOME },
                    onOpenShop = { screen = WarScreen.SHOP },
                    onLaunchStage = { st -> pendingStageLaunch = st }
                )
                val targetStage = pendingStageLaunch
                if (targetStage != null) {
                    StageDifficultyDialog(
                        title = "${targetStage.id} ${targetStage.name}",
                        subtitle = targetStage.desc,
                        bossId = targetStage.bossId,
                        baseCoins = targetStage.rewardCoins,
                        isEndless = false,
                        initialDifficulty = GameDifficulty.fromId(save.selectedDifficulty),
                        artCache = artCache,
                        onConfirm = { chosen ->
                            onUpdateSave(save.copy(selectedDifficulty = chosen.id))
                            pendingStageLaunch = null
                            startRun(GameMode.STAGE, targetStage, chosen)
                        },
                        onDismiss = { pendingStageLaunch = null }
                    )
                }
            }
        }
        WarScreen.HANGAR -> HangarScreen(
            save = save,
            artCache = artCache,
            onUpdateSave = onUpdateSave,
            onOpenShop = { screen = WarScreen.SHOP },
            onOpenSettings = { screen = WarScreen.SETTINGS },
            onBack = { screen = WarScreen.HOME }
        )
        WarScreen.GEAR -> GearScreen(
            save = save,
            onUpdateSave = onUpdateSave,
            onOpenShop = { screen = WarScreen.SHOP },
            onBack = { screen = WarScreen.HOME }
        )
        WarScreen.SHOP -> ShopScreen(
            save = save,
            artCache = artCache,
            onUpdateSave = onUpdateSave,
            onBack = { screen = WarScreen.HOME }
        )
        WarScreen.LAN_COOP -> LanCoopScreen(
            save = save,
            localStats = currentStats,
            artCache = artCache,
            onBack = {
                closeLanIfAny()
                screen = WarScreen.HOME
            },
            onStartCoopSession = { session, gMode, gStage, gDiff, peerStats ->
                startRun(
                    mode = gMode,
                    stage = gStage,
                    chosenDifficulty = gDiff,
                    lanSession = session,
                    peerStats = peerStats,
                    isCoopClient = !session.isHost
                )
            }
        )
        WarScreen.SETTINGS -> SettingsScreen(
            save = save,
            artCache = artCache,
            onUpdateSave = onUpdateSave,
            onOpenShop = { screen = WarScreen.SHOP },
            onBack = { screen = WarScreen.HOME }
        )
        WarScreen.PLAYING, WarScreen.PAUSED, WarScreen.RESULT -> {
            Box(modifier = Modifier.fillMaxSize()) {
                if (activeMode == GameMode.STAGE) {
                    val bgBmp = if (activeStage?.world == 2) artCache.bgWorld2 else artCache.bgWorld1
                    Image(
                        bitmap = bgBmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.15f
                                scaleY = 1.15f
                                translationY = sin(engine.elapsed * 0.05f) * 28f
                            }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(c.bgBase.copy(alpha = 0.45f))
                    )
                    if (engine.crimsonBackdropAlpha > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF991B1B).copy(alpha = engine.crimsonBackdropAlpha))
                        )
                    }
                } else {
                    GoziWarBackdropLayer(modifier = Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(c.bgBase.copy(alpha = 0.72f))
                    )
                }

                val densityPx = LocalDensity.current.density
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { sz ->
                            engine.onBoundsChanged(sz.width.toFloat(), sz.height.toFloat(), densityPx)
                        }
                        .pointerInput(screen, pendingEndlessBuffs, coopWaitingPeerBuff) {
                            if (screen == WarScreen.PLAYING && pendingEndlessBuffs == null && !coopWaitingPeerBuff) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    engine.moveBy(dragAmount.x, dragAmount.y)
                                }
                            }
                        }
                ) {
                    @Suppress("UNUSED_EXPRESSION")
                    frameTick
                    drawBattle(engine, artCache, c, frameTick, reusablePath, dmgTextPaint, bubbleTextPaint)
                }

                if (screen == WarScreen.PLAYING || screen == WarScreen.PAUSED) {
                    BattleHudOverlay(
                        engine = engine,
                        artCache = artCache,
                        ultName = currentStats.ultName,
                        onPause = {
                            if (screen == WarScreen.PLAYING) {
                                haptics?.tap()
                                audio?.play(GwSfx.PAUSE)
                                screen = WarScreen.PAUSED
                            }
                        },
                        onBurst = {
                            if (screen == WarScreen.PLAYING) {
                                if (engine.coopIsClient) {
                                    if (engine.skillCharge >= 100f) {
                                        coopClientBurstTrigger++
                                        haptics?.success()
                                        audio?.play(GwSfx.ULT)
                                    }
                                } else {
                                    engine.triggerBurst(c.signal, c.warning) { haptics?.success(withSound = false) }
                                }
                            }
                        }
                    )
                }

                if (screen == WarScreen.PAUSED) {
                    val stageTitle = if (activeMode == GameMode.STAGE && activeStage != null) {
                        "${activeStage!!.id} ${activeStage!!.name}"
                    } else {
                        "无尽挑战"
                    }
                    PauseOverlay(
                        stageTitle = stageTitle,
                        score = engine.score,
                        save = save,
                        onUpdateSave = onUpdateSave,
                        onResume = { screen = WarScreen.PLAYING },
                        onRestart = { startRun(activeMode, activeStage) },
                        onReturnHome = {
                            closeLanIfAny()
                            val cur = latestSave
                            latestOnUpdateSave(
                                cur.copy(
                                    highScore = maxOf(cur.highScore, engine.score),
                                    coins = cur.coins + engine.runCoins
                                )
                            )
                            screen = WarScreen.HOME
                        }
                    )
                }

                val curBuffs = pendingEndlessBuffs
                if (screen == WarScreen.PLAYING && curBuffs != null) {
                    EndlessBuffOverlay(
                        wave = coopBuffWave,
                        choices = curBuffs,
                        buffs = if (engine.coopIsClient) clientDisplayBuffs else engine.endlessBuffs,
                        onSelect = { buff ->
                            if (engine.coopIsClient) {
                                when (buff.id) {
                                    "atk_up" -> { clientDisplayBuffs.dmgMul *= 1.26f; clientDisplayBuffs.flatDmgAdd += 3 }
                                    "flat_dmg" -> { clientDisplayBuffs.flatDmgAdd += 8; clientDisplayBuffs.dmgMul *= 1.14f }
                                    "boss_slay" -> clientDisplayBuffs.bossDmgMul *= 1.30f
                                    "spd_up" -> clientDisplayBuffs.fireRateMul *= 1.20f
                                    "hyper_evo" -> { clientDisplayBuffs.dmgMul *= 1.18f; clientDisplayBuffs.fireRateMul *= 1.12f }
                                    "chain_arc" -> clientDisplayBuffs.dmgMul *= 1.12f
                                    "hp_up" -> clientDisplayBuffs.dmgMul *= 1.10f
                                }
                                pendingEndlessBuffs = null
                                coopLocalPickedTitle = buff.title
                                activeLanSession?.sendPriority("BUFF_PICK|${buff.id}")
                            } else {
                                engine.applyEndlessBuff(buff)
                                pendingEndlessBuffs = null
                                if (engine.coopActive) {
                                    if (coopWaitingPeerBuff) {
                                        coopLocalPickedTitle = buff.title
                                    } else {
                                        coopLocalPickedTitle = null
                                        activeLanSession?.sendPriority("BUFF_DONE")
                                    }
                                }
                            }
                        }
                    )
                } else if (screen == WarScreen.PLAYING && coopWaitingPeerBuff) {
                    CoopWaitingBuffOverlay(
                        pickedTitle = coopLocalPickedTitle,
                        waitingLabel = if (engine.coopIsClient) "等待房主选择并同步…" else "等待队友选择强化卡…"
                    )
                }

                if (screen == WarScreen.RESULT) {
                    val curIdx = activeStage?.let { st -> WAR_STAGES.indexOfFirst { it.id == st.id } } ?: -1
                    val nextSt = if (curIdx >= 0 && curIdx + 1 < WAR_STAGES.size) WAR_STAGES[curIdx + 1] else null
                    ResultOverlay(
                        cleared = resultCleared,
                        mode = activeMode,
                        stage = activeStage,
                        stars = resultStars,
                        score = lastRunScore,
                        coinsGained = lastRunCoins,
                        diamondsGained = resultDiamonds,
                        firstClearBonus = resultFirstClear,
                        waveReached = lastRunWave,
                        bestCombo = lastRunBestCombo,
                        newRecord = lastRunNewRecord,
                        unlockedShipId = resultUnlockedShip,
                        hasNextStage = nextSt != null,
                        artCache = artCache,
                        onNextStage = {
                            if (nextSt != null) {
                                selectedWorld = nextSt.world
                                startRun(GameMode.STAGE, nextSt)
                            }
                        },
                        onReplay = { startRun(activeMode, activeStage) },
                        onBackToMapOrHome = {
                            screen = if (activeMode == GameMode.STAGE) WarScreen.WORLD_MAP else WarScreen.HOME
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.BattleHudOverlay(
    engine: GoziWarEngine,
    artCache: BattleArtCache,
    ultName: String,
    onPause: () -> Unit,
    onBurst: () -> Unit
) {
    val c = LocalGoziWarColors.current

    // Top zone: Only Boss HP Bar and Warning Banner (clear sky during waves)
    Column(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.statusBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (engine.bossActive) {
            PixelPanel(
                modifier = Modifier.fillMaxWidth(),
                fillColor = c.surface,
                borderColor = c.danger,
                rivets = false,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BossAvatarView(engine.bossIdState ?: "xunmeng", artCache, Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                PixelText(
                                    text = "首领 · ${engine.bossName}",
                                    fontSize = 11.5.sp,
                                    color = c.textPrimary
                                )
                                if (engine.bossMaxPhases > 1) {
                                    val phaseLabel = if (engine.bossPhaseTitle.isNotEmpty()) {
                                        engine.bossPhaseTitle
                                    } else {
                                        "阶段${engine.bossPhase}/${engine.bossMaxPhases}"
                                    }
                                    PixelBadge(
                                        text = phaseLabel,
                                        bgColor = c.danger,
                                        borderColor = Color(0xFFFCA5A5),
                                        textColor = c.onDanger,
                                        fontSize = 9.sp
                                    )
                                }
                                if (engine.bossDamageReductionPct >= 15) {
                                    PixelBadge(
                                        text = "减伤${engine.bossDamageReductionPct}%",
                                        bgColor = Color(0xFF1E3A8A),
                                        borderColor = Color(0xFF60A5FA),
                                        textColor = Color(0xFFE0F2FE),
                                        fontSize = 9.sp
                                    )
                                }
                            }
                            PixelText(
                                text = "${engine.bossHp}/${engine.bossMaxHp}",
                                fontSize = 10.sp,
                                color = c.danger,
                                mono = true,
                                shadow = false
                            )
                        }
                        val br = (engine.bossHp.toFloat() / engine.bossMaxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        val phaseMarkers = when (engine.bossMaxPhases) {
                            3 -> listOf(0.33f, 0.66f)
                            2 -> listOf(0.50f)
                            else -> emptyList()
                        }
                        PixelProgressBar(
                            ratio = br,
                            fillColor = c.danger,
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            phaseTicks = phaseMarkers
                        )
                    }
                }
            }
        }

        val banner = engine.warningBanner
        if (banner != null) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PixelBadge(
                    text = banner,
                    bgColor = c.surfaceElevated,
                    borderColor = c.warning,
                    textColor = c.textPrimary,
                    fontSize = 11.5.sp
                )
            }
        }
        if (engine.coopActive) {
            val ping = engine.lanPingMs
            val (pBg, pBorder, pTxt) = when {
                ping < 40 -> Triple(Color(0xFF064E3B), Color(0xFF34D399), Color(0xFFA7F3D0))
                ping < 100 -> Triple(Color(0xFF713F12), Color(0xFFFACC15), Color(0xFFFEF08A))
                else -> Triple(Color(0xFF7F1D1D), Color(0xFFF87171), Color(0xFFFECACA))
            }
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                PixelBadge(
                    text = "联机 ${ping}ms",
                    bgColor = pBg,
                    borderColor = pBorder,
                    textColor = pTxt,
                    fontSize = 9.sp
                )
            }
        }
    }

    // Bottom zone: Combo badge + single-row pixel console bar [II] [HP/SH] [Wave/Score] [Ult]
    val ready = engine.skillCharge >= 100f
    val pct = engine.skillCharge.roundToInt().coerceIn(0, 100)
    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.navigationBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (engine.combo >= 3) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                PixelBadge(
                    text = "连击 ×${engine.combo}",
                    bgColor = c.surface,
                    borderColor = c.warning,
                    textColor = c.warning,
                    fontSize = 10.5.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(c.surface)
                    .border(1.5.dp, c.borderStrong, RectangleShape)
                    .clickable(onClick = onPause),
                contentAlignment = Alignment.Center
            ) {
                PixelIconPause(
                    modifier = Modifier.size(18.dp),
                    tint = c.textPrimary
                )
            }

            PixelDualHpShieldBar(
                hp = engine.hp.toFloat(),
                maxHp = engine.maxHp.toFloat(),
                shield = engine.shield,
                maxShield = engine.maxShield.toFloat(),
                modifier = Modifier.weight(1f)
            )

            PixelPanel(
                fillColor = c.surface,
                borderColor = if (engine.difficulty == GameDifficulty.HELL) c.danger else c.borderStrong,
                rivets = false,
                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (engine.difficulty == GameDifficulty.HELL) {
                            PixelIconSkull(Modifier.size(10.dp), c.danger)
                        } else if (engine.difficulty == GameDifficulty.HARD) {
                            PixelText("困难", fontSize = 8.5.sp, color = c.warning, shadow = false)
                        }
                        PixelText(
                            text = if (engine.mode == GameMode.STAGE && engine.currentStage != null) {
                                "${engine.currentStage!!.id}·W${engine.wave}/${engine.currentStage!!.waves}"
                            } else {
                                "W${engine.wave}"
                            },
                            fontSize = 9.5.sp,
                            color = c.signal,
                            mono = true,
                            shadow = false
                        )
                    }
                    PixelText(
                        text = "${engine.score}",
                        fontSize = 10.5.sp,
                        color = c.textPrimary,
                        mono = true,
                        shadow = false
                    )
                }
            }

            PixelButton(
                text = if (ready) ultName else "$pct%",
                bgColor = if (ready) c.signal else c.surfaceElevated,
                textColor = if (ready) c.onSignal else c.textSecondary,
                borderColor = if (ready) Color.White else c.borderStrong,
                enabled = ready,
                fontSize = 11.5.sp,
                verticalPadding = 9.dp,
                horizontalPadding = 10.dp,
                leadingIcon = {
                    PixelIconBolt(Modifier.size(13.dp), tint = if (ready) c.onSignal else c.warning)
                },
                onClick = onBurst
            )
        }
    }
}
