package com.goziwords.goziwar

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal enum class BulletStyle {
    ORB,
    NEEDLE,
    CHALK,
    PETAL,
    RING,
    STAR,
    MOON,
    CLOCK,
    HOURGLASS,
    EYE,
    BUBBLE,
    SLIME_SPLAT,
    SHARD,
    THORN,
    BLOOD_MOON,
    MOYIN_SCYTHE
}

internal data class PlayerBullet(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val dmg: Int,
    val isCrit: Boolean,
    var pierceLeft: Int,
    val homing: Boolean,
    val kind: PlayerShot,
    val radiusScale: Float = 1f,
    val splashRadiusDp: Float = 0f,
    val hitWidthDp: Float = 0f,
    var age: Float = 0f,
    var bounceLeft: Int = 0,
    var waveAmp: Float = 0f,
    var wavePhase: Float = 0f,
    var chainLightning: Int = 0,
    var refractOnHit: Boolean = false,
    var splitIntoMini: Boolean = false,
    var gravityPull: Boolean = false,
    val hitIds: HashSet<Int> = HashSet(4)
)

internal data class EnemyBullet(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val dmg: Int,
    val radiusPx: Float,
    val color: Color,
    val style: BulletStyle = BulletStyle.ORB,
    var ax: Float = 0f,
    var ay: Float = 0f,
    var homingTime: Float = 0f,
    var homingTurn: Float = 0f,
    var splitTimer: Float = -1f,
    var splitCount: Int = 6,
    var splitStyle: BulletStyle = BulletStyle.ORB,
    var splitSpeedDp: Float = 150f,
    var delay: Float = 0f,
    var speedMul: Float = 1f,
    var reverseAtAge: Float = -1f,
    var age: Float = 0f
)

internal data class CombatEnemy(
    val id: Int,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var hp: Int,
    val maxHp: Int,
    val kind: Int, // 0=bug,1=ghost,2=elite,3=boss,4=diver,5=sniper,6=shield,7=kamikaze,8=slime,9=turret,10=minelayer
    val bossId: String? = null,
    var bossPhase: Int = 1,
    var bossMaxPhases: Int = 1,
    var frontShieldHp: Int = 0,
    var tintOverride: Color? = null,
    var alpha: Float = 1f,
    var hitFlash: Float = 0f,
    var invulnBossTimer: Float = 0f,
    var phaseSeed: Float = 0f,
    var fireTimer: Float = 1.2f,
    var patternStep: Int = 0,
    var ampl: Float = 0f,
    var freq: Float = 0f,
    var state: Int = 0,
    var stateTimer: Float = 0f,
    var targetX: Float = 0f,
    var targetY: Float = 0f,
    var pendingAttack: Int = -1,
    var lastAttack: Int = -1,
    var exitFree: Boolean = false,
    var streamTimer: Float = 0f,
    var streamTick: Float = 0f,
    var streamAngle: Float = 0f,
    var laneXs: FloatArray? = null,
    var laneYs: FloatArray? = null,
    var recentDmgTaken: Float = 0f,
    var dynamicArmorRatio: Float = 0f,
    var targetSnapX: Float = x,
    var targetSnapY: Float = y
)

private val LAN_BOSS_IDS = listOf(
    "xunmeng",
    "boss_time",
    "boss_slime",
    "boss_angel",
    "boss_flower",
    "boss_witch",
    "boss_moyin",
    "dreadnought"
)

private fun colorToRgb565(c: Color): Short {
    val r = (c.red * 31f).roundToInt().coerceIn(0, 31)
    val g = (c.green * 63f).roundToInt().coerceIn(0, 63)
    val b = (c.blue * 31f).roundToInt().coerceIn(0, 31)
    return ((r shl 11) or (g shl 5) or b).toShort()
}

private fun rgb565ToColor(v: Short): Color {
    val u = v.toInt() and 0xFFFF
    val r = ((u ushr 11) and 0x1F) / 31f
    val g = ((u ushr 5) and 0x3F) / 63f
    val b = (u and 0x1F) / 31f
    return Color(r, g, b, 1f)
}

internal data class UltEffect(
    val kind: UltEffectKind,
    var life: Float,
    val maxLife: Float,
    var x: Float = 0f,
    var y: Float = 0f,
    var tickTimer: Float = 0f,
    val dmg: Int = 0
)

internal data class CombatDrop(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val kind: DropKind,
    val value: Int
)

internal data class GameSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val sizePx: Float
)

internal data class DamageFloat(
    var x: Float,
    var y: Float,
    var vy: Float,
    val text: String,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val isLarge: Boolean = false
)

internal data class StarDot(
    var x: Float,
    var y: Float,
    val speed: Float,
    val sizePx: Float,
    val alpha: Float
)

internal data class ShockwaveRing(
    var x: Float,
    var y: Float,
    var radius: Float,
    val maxRadius: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color
)

internal data class LightningArc(
    val points: List<Pair<Float, Float>>,
    var life: Float,
    val maxLife: Float,
    val color: Color
)

internal data class MuzzleFlash(
    var x: Float,
    var y: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val radius: Float
)

internal data class SummonedWingman(
    val shipId: String,
    val shot: PlayerShot,
    val sideOffsetDp: Float,
    val yOffsetDp: Float,
    var life: Float,
    val maxLife: Float,
    var fireCooldown: Float
)

internal data class BulletTrail(
    var x: Float,
    var y: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val sizePx: Float
)

internal data class EndlessRunBuffs(
    var dmgMul: Float = 1f,
    var flatDmgAdd: Int = 0,
    var bossDmgMul: Float = 1f,
    var fireRateMul: Float = 1f,
    var critAdd: Float = 0f,
    var critDmgMul: Float = 1.75f,
    var ultChargeMul: Float = 1f,
    var ultDmgMul: Float = 1f,
    var extraPierce: Int = 0,
    var extraChainJumps: Int = 0,
    var lifestealAdd: Int = 0,
    var waveHealAdd: Int = 0,
    var bulletSlowMul: Float = 1f,
    var extraHomingShot: Int = 0,
    var shieldRegenBonus: Float = 0f,
    val pickedIds: MutableList<String> = ArrayList()
)

internal class GoziWarEngine {
    var width = 0f
    var height = 0f
    var density = 3f
    var stats = computeWarStats(GoziWarSave())
    var mode = GameMode.STAGE
    var difficulty = GameDifficulty.NORMAL
    var currentStage: StageDef? = null
    var currentWorld = 1

    var playerX = 0f
    var playerY = 0f
    var initializedPos = false

    // LAN Co-op state
    var coopActive by mutableStateOf(false)
    var coopIsClient by mutableStateOf(false)
    var p2Active by mutableStateOf(false)
    var p2X by mutableFloatStateOf(0f)
    var p2Y by mutableFloatStateOf(0f)
    var p2Hp by mutableIntStateOf(0)
    var p2MaxHp by mutableIntStateOf(120)
    var p2Shield by mutableFloatStateOf(0f)
    var p2MaxShield by mutableIntStateOf(0)
    var p2ShipId by mutableStateOf("fishjet")
    var p2SkillCharge by mutableFloatStateOf(35f)
    var p2Stats: WarPlayerStats? = null
    var p2InvulnTimer = 0f
    var p2ShieldDelayTimer = 0f
    var p2FireCooldown = 0f
    var p2DroneTimer = 0f
    var p2BurstTimer = 0f
    var p2UltRequested = false

    var lanPingMs by mutableIntStateOf(0)
    val pendingBinarySnap = AtomicReference<ByteArray?>(null)
    val pendingRemoteP2Hits = ConcurrentLinkedQueue<Int>()
    val pendingClientOutgoingHits = ConcurrentLinkedQueue<Int>()
    val pendingHostWarnings = ConcurrentLinkedQueue<String>()
    @Volatile var p2TargetNormX = 0.65f
    @Volatile var p2TargetNormY = 0.74f
    @Volatile var p2HasNetworkTarget = false
    @Volatile var lanLastClientPingEcho = 0
    @Volatile var lanLastHostPingEcho = 0
    private var lanOutSnapSeq = 0
    private var lanLastInSnapSeq = -1
    private var lanOutInputSeq = 0
    private var lanLastInInputSeq = -1
    private var lanClientSnapAge = 0f
    private var lanClientSnapInterval = 0.036f
    private var p2PrevClientX = 0f
    private var p2PrevClientY = 0f
    private var p2TargetClientX = 0f
    private var p2TargetClientY = 0f
    private var p2InterpTimer = 0f
    private var hasP2ClientTarget = false
    private var lastSentWarningBanner: String? = null
    private val clientEnemyPosCache = HashMap<Int, Pair<Float, Float>>(64)

    var hp by mutableIntStateOf(120)
    var maxHp by mutableIntStateOf(120)
    var shield by mutableFloatStateOf(0f)
    var maxShield by mutableIntStateOf(0)
    var score by mutableIntStateOf(0)
    var runCoins by mutableIntStateOf(0)
    var wave by mutableIntStateOf(1)
    var skillCharge by mutableFloatStateOf(35f)
    var burstTimer by mutableFloatStateOf(0f)
    var overdriveTimer by mutableFloatStateOf(0f)
    var combo by mutableIntStateOf(0)

    var bossActive by mutableStateOf(false)
    var bossIdState by mutableStateOf<String?>(null)
    var bossName by mutableStateOf("迅猛怪")
    var bossHp by mutableIntStateOf(0)
    var bossMaxHp by mutableIntStateOf(1)
    var bossEnraged by mutableStateOf(false)
    var bossPhase by mutableIntStateOf(1)
    var bossMaxPhases by mutableIntStateOf(1)
    var bossPhaseTitle by mutableStateOf("")
    var bossDamageReductionPct by mutableIntStateOf(0)
    var warningBanner by mutableStateOf<String?>(null)
    var crimsonBackdropAlpha by mutableFloatStateOf(0f)
    var timeReverseFlashTimer by mutableFloatStateOf(0f)

    var shakeTimer = 0f
    var shakeIntensity = 0f
    var bossMagicCircleAngle = 0f

    var shieldDelayTimer = 0f
    var invulnTimer = 0f
    var fireCooldown = 0f
    var specialCooldown = 0f
    var spawnCooldown = 0.55f
    var pushTimer = 6f
    var lullTimer = 0f
    var elapsed = 0f
    var warningTimer = 0f
    var waveKills = 0
    var waveGoal = 12
    var nextEnemyId = 1
    var comboTimer = 0f
    var bestCombo = 0
    var bossDashCooldown = 0f
    var bossSupplyTimer = 28f
    var bossHitCounter = 0
    var allySummonTimer = 2.0f
    var droneTimer = 0f
    var seraphHitCounter = 0
    var nextEndlessBuffWave = 3
    var stageWavesDone = false
    var stageBossSpawned = false
    var stageClearTriggered = false

    var timeSlowTimer = 0f
    var timeFastTimer = 0f

    var bossLine: String? = null
    var bossLineTimer = 0f
    var bossIdleLineTimer = 6f
    var bossLowHpQuoted = false

    var pilotLine: String? = null
    var pilotLineTimer = 0f
    var pilotLineCooldown = 0f
    var pilotLowHpQuoted = false

    var sfx: ((GwSfx) -> Unit)? = null

    val bullets = ArrayList<PlayerBullet>(96)
    val enemyBullets = ArrayList<EnemyBullet>(160)
    val enemies = ArrayList<CombatEnemy>(32)
    val drops = ArrayList<CombatDrop>(20)
    val sparks = ArrayList<GameSpark>(110)
    val damageFloats = ArrayList<DamageFloat>(32)
    val stars = ArrayList<StarDot>(32)
    val ultEffects = ArrayList<UltEffect>(4)
    val shockwaves = ArrayList<ShockwaveRing>(24)
    val lightningArcs = ArrayList<LightningArc>(16)
    val muzzleFlashes = ArrayList<MuzzleFlash>(16)
    val wingmen = ArrayList<SummonedWingman>(6)
    val bulletTrails = ArrayList<BulletTrail>(120)
    val endlessBuffs = EndlessRunBuffs()
    val p2EndlessBuffs = EndlessRunBuffs()
    internal val pendingEnemies = ArrayList<CombatEnemy>(16)
    internal val pendingEnemyBullets = ArrayList<EnemyBullet>(48)

    fun triggerShake(intensityDp: Float, duration: Float) {
        if (intensityDp >= shakeIntensity || shakeTimer <= 0f) {
            shakeIntensity = intensityDp
            shakeTimer = maxOf(shakeTimer, duration)
        }
    }

    fun applyEndlessBuff(buff: EndlessBuffDef) {
        val d = density
        endlessBuffs.pickedIds.add(buff.id)
        when (buff.id) {
            "atk_up" -> {
                endlessBuffs.dmgMul *= 1.26f
                endlessBuffs.flatDmgAdd += 3
            }
            "flat_dmg" -> {
                endlessBuffs.flatDmgAdd += 8
                endlessBuffs.dmgMul *= 1.14f
            }
            "boss_slay" -> {
                endlessBuffs.bossDmgMul *= 1.30f
                endlessBuffs.extraPierce += 1
            }
            "spd_up" -> {
                endlessBuffs.fireRateMul *= 1.20f
                endlessBuffs.critAdd = (endlessBuffs.critAdd + 0.06f).coerceAtMost(0.75f)
            }
            "crit_up" -> {
                endlessBuffs.critAdd = (endlessBuffs.critAdd + 0.14f).coerceAtMost(0.75f)
                endlessBuffs.critDmgMul += 0.30f
            }
            "hyper_evo" -> {
                endlessBuffs.dmgMul *= 1.18f
                endlessBuffs.fireRateMul *= 1.12f
                maxHp += 35
                hp = (hp + 45).coerceAtMost(maxHp)
            }
            "chain_arc" -> {
                endlessBuffs.extraChainJumps = (endlessBuffs.extraChainJumps + 2).coerceAtMost(6)
                endlessBuffs.dmgMul *= 1.12f
            }
            "hp_up" -> {
                maxHp += 65
                hp = (hp + 80).coerceAtMost(maxHp)
                endlessBuffs.dmgMul *= 1.10f
            }
            "shield_up" -> {
                maxShield += 50
                shield = maxShield.toFloat()
                endlessBuffs.shieldRegenBonus += 6.0f
            }
            "ult_up" -> {
                endlessBuffs.ultChargeMul *= 1.30f
                endlessBuffs.ultDmgMul *= 1.45f
                skillCharge = (skillCharge + 40f).coerceAtMost(100f)
            }
            "pierce_up" -> endlessBuffs.extraPierce += 1
            "vamp_up" -> {
                endlessBuffs.lifestealAdd += 5
                endlessBuffs.waveHealAdd += 25
            }
            "slow_up" -> endlessBuffs.bulletSlowMul = (endlessBuffs.bulletSlowMul * 0.88f).coerceAtLeast(0.50f)
            "wing_up" -> {
                endlessBuffs.extraHomingShot = (endlessBuffs.extraHomingShot + 1).coerceAtMost(3)
                endlessBuffs.bulletSlowMul = (endlessBuffs.bulletSlowMul * 0.90f).coerceAtLeast(0.50f)
            }
        }
        shockwaves.add(ShockwaveRing(playerX, playerY, 8f * d, 75f * d, 0.42f, 0.42f, Color(0xFF22D3EE)))
        addFloat(playerX, playerY - 28f * d, buff.title, Color(0xFF22D3EE), isLarge = true)
    }

    fun applyP2EndlessBuff(buff: EndlessBuffDef) {
        val d = density
        p2EndlessBuffs.pickedIds.add(buff.id)
        when (buff.id) {
            "atk_up" -> {
                p2EndlessBuffs.dmgMul *= 1.26f
                p2EndlessBuffs.flatDmgAdd += 3
            }
            "flat_dmg" -> {
                p2EndlessBuffs.flatDmgAdd += 8
                p2EndlessBuffs.dmgMul *= 1.14f
            }
            "boss_slay" -> {
                p2EndlessBuffs.bossDmgMul *= 1.30f
                p2EndlessBuffs.extraPierce += 1
            }
            "spd_up" -> {
                p2EndlessBuffs.fireRateMul *= 1.20f
                p2EndlessBuffs.critAdd = (p2EndlessBuffs.critAdd + 0.06f).coerceAtMost(0.75f)
            }
            "crit_up" -> {
                p2EndlessBuffs.critAdd = (p2EndlessBuffs.critAdd + 0.14f).coerceAtMost(0.75f)
                p2EndlessBuffs.critDmgMul += 0.30f
            }
            "hyper_evo" -> {
                p2EndlessBuffs.dmgMul *= 1.18f
                p2EndlessBuffs.fireRateMul *= 1.12f
                p2MaxHp += 35
                p2Hp = (p2Hp + 45).coerceAtMost(p2MaxHp)
            }
            "chain_arc" -> {
                p2EndlessBuffs.extraChainJumps = (p2EndlessBuffs.extraChainJumps + 2).coerceAtMost(6)
                p2EndlessBuffs.dmgMul *= 1.12f
            }
            "hp_up" -> {
                p2MaxHp += 65
                p2Hp = (p2Hp + 80).coerceAtMost(p2MaxHp)
                p2EndlessBuffs.dmgMul *= 1.10f
            }
            "shield_up" -> {
                p2MaxShield += 50
                p2Shield = p2MaxShield.toFloat()
                p2EndlessBuffs.shieldRegenBonus += 6.0f
            }
            "ult_up" -> {
                p2EndlessBuffs.ultChargeMul *= 1.30f
                p2EndlessBuffs.ultDmgMul *= 1.45f
                p2SkillCharge = (p2SkillCharge + 40f).coerceAtMost(100f)
            }
            "pierce_up" -> p2EndlessBuffs.extraPierce += 1
            "vamp_up" -> {
                p2EndlessBuffs.lifestealAdd += 5
                p2EndlessBuffs.waveHealAdd += 25
            }
            "slow_up" -> {}
            "wing_up" -> {
                p2EndlessBuffs.extraHomingShot = (p2EndlessBuffs.extraHomingShot + 1).coerceAtMost(3)
            }
        }
        shockwaves.add(ShockwaveRing(p2X, p2Y, 8f * d, 75f * d, 0.42f, 0.42f, Color(0xFF34D399)))
        addFloat(p2X, p2Y - 28f * d, "队友·${buff.title}", Color(0xFF34D399), isLarge = true)
    }

    fun reset(
        w: Float,
        h: Float,
        nextStats: WarPlayerStats,
        gameMode: GameMode = GameMode.STAGE,
        stage: StageDef? = null,
        gameDifficulty: GameDifficulty = GameDifficulty.NORMAL,
        peerStats: WarPlayerStats? = null,
        isCoopClient: Boolean = false
    ) {
        stats = nextStats
        mode = gameMode
        difficulty = gameDifficulty
        currentStage = stage
        currentWorld = if (gameMode == GameMode.STAGE) (stage?.world ?: 1) else 1
        width = w
        height = h
        coopActive = peerStats != null
        coopIsClient = isCoopClient && peerStats != null
        p2Stats = peerStats
        if (peerStats != null) {
            p2Active = true
            p2ShipId = peerStats.shipId
            p2MaxHp = peerStats.maxHp
            p2Hp = peerStats.maxHp
            p2MaxShield = peerStats.maxShield
            p2Shield = peerStats.maxShield.toFloat()
            p2SkillCharge = 35f
            p2InvulnTimer = 0f
            p2ShieldDelayTimer = 0f
            p2FireCooldown = 0.08f
            p2DroneTimer = 0f
            p2BurstTimer = 0f
            p2UltRequested = false
        } else {
            p2Active = false
        }
        if (w > 0f && h > 0f) {
            playerX = if (peerStats != null) w * (if (isCoopClient) 0.65f else 0.35f) else w * 0.5f
            playerY = h * 0.74f
            p2X = w * (if (isCoopClient) 0.35f else 0.65f)
            p2Y = h * 0.74f
            initializedPos = true
        } else {
            initializedPos = false
        }
        maxHp = stats.maxHp
        hp = stats.maxHp
        maxShield = stats.maxShield
        shield = stats.maxShield.toFloat()
        score = 0
        runCoins = 0
        wave = 1
        waveKills = 0
        waveGoal = 12
        skillCharge = 35f
        burstTimer = 0f
        overdriveTimer = 0f
        combo = 0
        comboTimer = 0f
        bestCombo = 0
        shieldDelayTimer = 0f
        invulnTimer = 0f
        fireCooldown = 0.08f
        specialCooldown = stats.specialCooldown * 0.6f
        spawnCooldown = 0.45f
        pushTimer = 5.5f + Random.nextFloat() * 4f
        lullTimer = 0f
        bossDashCooldown = 0f
        bossSupplyTimer = 28f
        bossHitCounter = 0
        allySummonTimer = 2.0f
        droneTimer = 0f
        seraphHitCounter = 0
        nextEndlessBuffWave = 3
        endlessBuffs.dmgMul = 1f
        endlessBuffs.flatDmgAdd = 0
        endlessBuffs.bossDmgMul = 1f
        endlessBuffs.fireRateMul = 1f
        endlessBuffs.critAdd = 0f
        endlessBuffs.critDmgMul = 1.75f
        endlessBuffs.ultChargeMul = 1f
        endlessBuffs.ultDmgMul = 1f
        endlessBuffs.extraPierce = 0
        endlessBuffs.extraChainJumps = 0
        endlessBuffs.lifestealAdd = 0
        endlessBuffs.waveHealAdd = 0
        endlessBuffs.bulletSlowMul = 1f
        endlessBuffs.extraHomingShot = 0
        endlessBuffs.shieldRegenBonus = 0f
        endlessBuffs.pickedIds.clear()

        p2EndlessBuffs.dmgMul = 1f
        p2EndlessBuffs.flatDmgAdd = 0
        p2EndlessBuffs.bossDmgMul = 1f
        p2EndlessBuffs.fireRateMul = 1f
        p2EndlessBuffs.critAdd = 0f
        p2EndlessBuffs.critDmgMul = 1.75f
        p2EndlessBuffs.ultChargeMul = 1f
        p2EndlessBuffs.ultDmgMul = 1f
        p2EndlessBuffs.extraPierce = 0
        p2EndlessBuffs.extraChainJumps = 0
        p2EndlessBuffs.lifestealAdd = 0
        p2EndlessBuffs.waveHealAdd = 0
        p2EndlessBuffs.bulletSlowMul = 1f
        p2EndlessBuffs.extraHomingShot = 0
        p2EndlessBuffs.shieldRegenBonus = 0f
        p2EndlessBuffs.pickedIds.clear()

        pendingBinarySnap.set(null)
        pendingRemoteP2Hits.clear()
        pendingClientOutgoingHits.clear()
        pendingHostWarnings.clear()
        lanPingMs = 0
        lanLastClientPingEcho = 0
        lanLastHostPingEcho = 0
        lanOutSnapSeq = 0
        lanLastInSnapSeq = -1
        lanOutInputSeq = 0
        lanLastInInputSeq = -1
        lanClientSnapAge = 0f
        lanClientSnapInterval = 0.036f
        p2PrevClientX = 0f
        p2PrevClientY = 0f
        p2InterpTimer = 0f
        p2HasNetworkTarget = false
        hasP2ClientTarget = false
        lastSentWarningBanner = null
        clientEnemyPosCache.clear()
        p2TargetNormX = if (isCoopClient) 0.35f else 0.65f
        p2TargetNormY = 0.74f
        elapsed = 0f
        nextEnemyId = 1
        stageWavesDone = (gameMode == GameMode.STAGE && (stage?.waves ?: 1) <= 0)
        stageBossSpawned = false
        stageClearTriggered = false
        timeSlowTimer = 0f
        timeFastTimer = 0f
        shakeTimer = 0f
        shakeIntensity = 0f
        bossMagicCircleAngle = 0f
        timeReverseFlashTimer = 0f
        bossActive = false
        bossIdState = null
        bossName = "迅猛怪"
        bossHp = 0
        bossMaxHp = 1
        bossEnraged = false
        bossPhase = 1
        bossMaxPhases = 1
        bossPhaseTitle = ""
        bossDamageReductionPct = 0
        crimsonBackdropAlpha = 0f
        bossLine = null
        bossLineTimer = 0f
        bossIdleLineTimer = 6f + Random.nextFloat() * 4f
        bossLowHpQuoted = false
        pilotLine = null
        pilotLineTimer = 0f
        pilotLineCooldown = 0f
        pilotLowHpQuoted = false
        warningBanner = if (gameMode == GameMode.STAGE && stage != null) {
            "${stage.id} ${stage.name} · ${difficulty.label}"
        } else {
            "第 1 波 · 无尽挑战 (${difficulty.label})"
        }
        warningTimer = 1.8f
        bullets.clear()
        enemyBullets.clear()
        enemies.clear()
        drops.clear()
        sparks.clear()
        damageFloats.clear()
        ultEffects.clear()
        shockwaves.clear()
        lightningArcs.clear()
        muzzleFlashes.clear()
        wingmen.clear()
        bulletTrails.clear()
        pendingEnemies.clear()
        pendingEnemyBullets.clear()
        initStarsIfNeeded()
        sayPilot("start", ignoreCooldown = true)
    }

    fun onBoundsChanged(w: Float, h: Float, d: Float) {
        width = w
        height = h
        density = d.coerceAtLeast(1f)
        if (!initializedPos && w > 0f && h > 0f) {
            playerX = w * 0.5f
            playerY = h * 0.74f
            initializedPos = true
        }
        if (w > 0f && h > 0f) {
            val margin = 20f * density
            val bottomLimit = (h - 96f * density).coerceAtLeast(margin * 2.5f)
            playerX = playerX.coerceIn(margin, (w - margin).coerceAtLeast(margin))
            playerY = playerY.coerceIn(margin * 2.5f, bottomLimit)
            if (p2X <= 0f || p2Y <= 0f) {
                p2X = w * 0.65f
                p2Y = h * 0.74f
            }
        }
        initStarsIfNeeded()
    }

    private fun initStarsIfNeeded() {
        if (width <= 0f || height <= 0f || stars.isNotEmpty()) return
        repeat(30) {
            stars.add(
                StarDot(
                    x = Random.nextFloat() * width,
                    y = Random.nextFloat() * height,
                    speed = (45f + Random.nextFloat() * 110f) * density,
                    sizePx = (1.5f + Random.nextFloat() * 2f) * density,
                    alpha = 0.14f + Random.nextFloat() * 0.28f
                )
            )
        }
    }

    fun moveBy(dx: Float, dy: Float) {
        if (width <= 0f || height <= 0f) return
        val margin = 20f * density
        val bottomLimit = (height - 96f * density).coerceAtLeast(margin * 2.8f)
        playerX = (playerX + dx).coerceIn(margin, (width - margin).coerceAtLeast(margin))
        playerY = (playerY + dy).coerceIn(margin * 2.8f, bottomLimit)
    }

    internal fun sayPilot(event: String, ignoreCooldown: Boolean = false) {
        if (!ignoreCooldown && pilotLineCooldown > 0f) return
        val text = shipQuote(stats.shipId, event) ?: return
        pilotLine = text
        pilotLineTimer = 1.8f
        if (!ignoreCooldown) pilotLineCooldown = 4.0f
    }

    internal fun sayBoss(text: String) {
        bossLine = text
        bossLineTimer = 2.2f
    }

    internal fun applyBossPhaseClamp(e: CombatEnemy) {
        if (e.kind == 3 && e.bossPhase < e.bossMaxPhases) {
            val floorRatio = when {
                e.bossMaxPhases == 3 && e.bossPhase == 1 -> 0.66f
                e.bossMaxPhases == 3 && e.bossPhase == 2 -> 0.33f
                else -> 0.50f
            }
            val floorHp = (e.maxHp * floorRatio).roundToInt().coerceAtLeast(1)
            if (e.hp < floorHp) e.hp = floorHp
        }
    }

    internal fun applyDamageToBoss(e: CombatEnemy, rawDmg: Int): Int {
        if (e.kind != 3) {
            e.hp -= rawDmg
            return rawDmg
        }
        val maxHpF = e.maxHp.coerceAtLeast(1).toFloat()
        val threshold = maxHpF * 0.042f
        val excess = (e.recentDmgTaken - threshold).coerceAtLeast(0f)
        val dr = (excess / (excess + maxHpF * 0.065f)).coerceIn(0f, 0.85f)
        e.dynamicArmorRatio = dr
        bossDamageReductionPct = (dr * 100f).roundToInt()
        val maxSingleHit = (maxHpF * 0.032f).roundToInt().coerceAtLeast(4)
        val actual = (rawDmg * (1f - dr)).roundToInt().coerceIn(1, maxSingleHit)
        e.recentDmgTaken += rawDmg.toFloat() * 0.65f + actual * 0.35f
        e.hp -= actual
        applyBossPhaseClamp(e)
        return actual
    }

    internal fun summonLaozhangAllies(count: Int, duration: Float) {
        val d = density
        val pool = WAR_SHIPS.filter { it.id != "laozhang" }
        val chosen = pool.shuffled().take(count)
        val offsets = when (count) {
            4 -> floatArrayOf(-76f, -40f, 40f, 76f)
            else -> floatArrayOf(-52f, 52f)
        }
        chosen.forEachIndexed { idx, ship ->
            val shot = weaponsForShip(ship.id).firstOrNull()?.previewShot ?: PlayerShot.LZ_VULCAN
            val ox = offsets.getOrElse(idx) { 52f }
            val oy = if (idx == 0 || idx == chosen.lastIndex) 12f else -6f
            wingmen.add(SummonedWingman(ship.id, shot, ox, oy, duration, duration, 0.12f * idx))
            shockwaves.add(ShockwaveRing(playerX + ox * d, playerY + oy * d, 4f * d, 32f * d, 0.35f, 0.35f, Color(0xFF22D3EE)))
        }
        addFloat(playerX, playerY - 34f * d, "友军支援!", Color(0xFF22D3EE), isLarge = true)
    }

    private fun triggerChainLightning(sourceEnemy: CombatEnemy, baseDmg: Int, jumps: Int, d: Float) {
        if (jumps <= 0 || enemies.size <= 1) return
        val hitSet = HashSet<Int>(jumps + 1)
        hitSet.add(sourceEnemy.id)
        var curX = sourceEnemy.x
        var curY = sourceEnemy.y
        val jumpDmg = (baseDmg * 0.45f).roundToInt().coerceAtLeast(1)
        val maxRange = 140f * d
        repeat(jumps) {
            var best: CombatEnemy? = null
            var bestDist = maxRange
            for (cand in enemies) {
                if (cand.id in hitSet || cand.invulnBossTimer > 0f || cand.hp <= 0) continue
                val dist = hypot(cand.x - curX, cand.y - curY)
                if (dist < bestDist) {
                    bestDist = dist
                    best = cand
                }
            }
            if (best != null) {
                hitSet.add(best.id)
                if (best.kind == 3) applyDamageToBoss(best, jumpDmg) else best.hp -= jumpDmg
                best.hitFlash = 0.08f
                val midX = (curX + best.x) * 0.5f + (Random.nextFloat() - 0.5f) * 24f * d
                val midY = (curY + best.y) * 0.5f + (Random.nextFloat() - 0.5f) * 24f * d
                lightningArcs.add(
                    LightningArc(
                        points = listOf(curX to curY, midX to midY, best.x to best.y),
                        life = 0.18f,
                        maxLife = 0.18f,
                        color = Color(0xFF22D3EE)
                    )
                )
                spawnBurst(best.x, best.y, Color(0xFFFACC15), 3)
                curX = best.x
                curY = best.y
            }
        }
    }

    fun triggerBurst(accentColor: Color, warningColor: Color, onTriggered: () -> Unit) {
        if (skillCharge < 100f || width <= 0f) return
        skillCharge = 0f
        burstTimer = 4.4f
        invulnTimer = maxOf(invulnTimer, 1.6f)
        triggerShake(6.5f, 0.34f)
        sfx?.invoke(GwSfx.ULT)

        for (i in enemyBullets.indices) {
            val eb = enemyBullets[i]
            spawnBurst(eb.x, eb.y, warningColor, 2)
        }
        enemyBullets.clear()
        val d = density
        shockwaves.add(ShockwaveRing(playerX, playerY, 10f * d, 130f * d, 0.50f, 0.50f, accentColor))
        spawnBurst(playerX, playerY, accentColor, 18)

        val aoeDmg = (55 + (stats.damage + endlessBuffs.flatDmgAdd) * 2.2f) * endlessBuffs.dmgMul * endlessBuffs.ultDmgMul
        val aoeInt = aoeDmg.roundToInt()
        for (ei in enemies.indices.reversed()) {
            val e = enemies[ei]
            if (e.invulnBossTimer > 0f) continue
            if (e.kind == 3) applyDamageToBoss(e, aoeInt) else e.hp -= aoeInt
            e.hitFlash = 0.14f
        }

        when (stats.shipId) {
            "goziwar" -> {
                ultEffects.add(UltEffect(UltEffectKind.EMP_STORM, 4.0f, 4.0f, width * 0.5f, height * 0.45f, 0.08f, (stats.damage * 1.1f).roundToInt()))
                val uDmg = (stats.damage * 1.35f * endlessBuffs.dmgMul).roundToInt().coerceAtLeast(1)
                for (i in 0 until 20) {
                    val x = (20f * d) + ((width - 40f * d).coerceAtLeast(1f) * (i / 19f))
                    val y = -20f * d - (i % 4) * 52f * d - Random.nextFloat() * 35f * d
                    val vx = (Random.nextFloat() * 64f - 32f) * d
                    bullets.add(
                        PlayerBullet(x, y, vx, 440f * d, uDmg, true, 2, false, PlayerShot.EMP_RAIL_BANANA, chainLightning = 2)
                    )
                }
            }
            "neko" -> {
                timeSlowTimer = maxOf(timeSlowTimer, 4.2f)
                ultEffects.add(UltEffect(UltEffectKind.PAW_DOMAIN, 4.2f, 4.2f, width * 0.5f, height * 0.50f, 0.25f, (stats.damage * 0.7f).roundToInt()))
                val uDmg = (stats.damage * 0.65f * endlessBuffs.dmgMul).roundToInt().coerceAtLeast(1)
                val spd = 430f * d
                for (i in 0 until 18) {
                    val ang = i * (6.28318f / 18f)
                    bullets.add(
                        PlayerBullet(playerX, playerY, cos(ang) * spd, sin(ang) * spd, uDmg, false, 1, true, PlayerShot.PAW_BOOMERANG, bounceLeft = 2)
                    )
                }
                ultEffects.add(UltEffect(UltEffectKind.PAW_FLASH, 0.75f, 0.75f, playerX, playerY))
            }
            "laozhang" -> {
                wingmen.clear()
                summonLaozhangAllies(4, 5.5f)
                val spd = 430f * d
                val mDmg = (stats.damage * 0.65f * endlessBuffs.dmgMul).roundToInt().coerceAtLeast(1)
                for (i in 0 until 12) {
                    val deg = -155.0 + i * (130.0 / 11.0)
                    val rad = Math.toRadians(deg).toFloat()
                    bullets.add(
                        PlayerBullet(playerX, playerY - 12f * d, cos(rad) * spd, sin(rad) * spd, mDmg, false, 1, true, PlayerShot.LZ_MISSILE)
                    )
                }
            }
            "fishjet" -> {
                val tickDmg = (stats.damage * 0.6f * endlessBuffs.dmgMul).roundToInt().coerceAtLeast(1)
                ultEffects.add(UltEffect(UltEffectKind.VORTEX, 4.2f, 4.2f, playerX, playerY, 0.05f, tickDmg))
            }
            "kingair" -> {
                ultEffects.add(UltEffect(UltEffectKind.CROWN_FLASH, 0.85f, 0.85f, playerX, playerY - 30f * d))
                val uDmg = (stats.damage * 1.65f * endlessBuffs.dmgMul).roundToInt().coerceAtLeast(1)
                for (i in 0 until 11) {
                    val x = (22f * d) + ((width - 44f * d).coerceAtLeast(1f) * (i / 10f))
                    val y = -28f * d - (i % 3) * 38f * d
                    bullets.add(
                        PlayerBullet(x, y, 0f, 690f * d, uDmg, true, 999, false, PlayerShot.GOLD_LANCE)
                    )
                }
            }
            "mantis" -> {
                ultEffects.add(UltEffect(UltEffectKind.X_SLASH, 0.60f, 0.60f, width * 0.5f, height * 0.45f))
                val slashDmg = (stats.damage * 4.5f * endlessBuffs.dmgMul).roundToInt().coerceAtLeast(1)
                for (ei in enemies.indices.reversed()) {
                    val e = enemies[ei]
                    if (e.invulnBossTimer > 0f) continue
                    if (e.kind == 3) applyDamageToBoss(e, slashDmg) else e.hp -= slashDmg
                    e.hitFlash = 0.16f
                    shockwaves.add(ShockwaveRing(e.x, e.y, 4f * d, 42f * d, 0.35f, 0.35f, Color(0xFF4ADE80)))
                }
            }
            "duck" -> {
                val uDmg = (stats.damage * 3.4f * endlessBuffs.dmgMul).roundToInt().coerceAtLeast(1)
                bullets.add(
                    PlayerBullet(playerX, playerY - 24f * d, 0f, -490f * d, uDmg, true, 999, false, PlayerShot.DUCK_GIANT, hitWidthDp = 45f, splitIntoMini = true)
                )
            }
            "ufo" -> {
                val tickDmg = (stats.damage * 0.7f * endlessBuffs.dmgMul).roundToInt().coerceAtLeast(1)
                ultEffects.add(UltEffect(UltEffectKind.BEAM, 3.2f, 3.2f, playerX, playerY, 0.05f, tickDmg))
            }
            "coffin" -> {
                val fDmg = (stats.damage * 0.7f * endlessBuffs.dmgMul).roundToInt().coerceAtLeast(1)
                val spd = 410f * d
                for (i in 0 until 10) {
                    val ang = i * (6.28318f / 10f)
                    bullets.add(
                        PlayerBullet(playerX, playerY, cos(ang) * spd, sin(ang) * spd, fDmg, false, 1, true, PlayerShot.GHOST_FLAME)
                    )
                }
                val tDmg = (stats.damage * 1.4f * endlessBuffs.dmgMul).roundToInt().coerceAtLeast(1)
                for (i in 0 until 5) {
                    val x = (30f * d) + ((width - 60f * d).coerceAtLeast(1f) * (i / 4f))
                    bullets.add(
                        PlayerBullet(x, height + 20f * d, 0f, -430f * d, tDmg, false, 3, false, PlayerShot.TOMBSTONE, splitIntoMini = true)
                    )
                }
            }
            "prism" -> {
                ultEffects.add(UltEffect(UltEffectKind.PRISM_MATRIX, 3.5f, 3.5f, width * 0.5f, height * 0.45f, 0.16f, (stats.damage * 1.0f * endlessBuffs.dmgMul).roundToInt()))
                val pDmg = (stats.damage * 1.15f * endlessBuffs.dmgMul).roundToInt().coerceAtLeast(1)
                val spd = 560f * d
                for (i in 0 until 9) {
                    val ang = -1.5708f + (i - 4) * 0.22f
                    bullets.add(PlayerBullet(playerX, playerY - 18f * d, cos(ang) * spd, sin(ang) * spd, pDmg, true, 3, false, PlayerShot.PRISM_BEAM, refractOnHit = true))
                }
            }
            "leviathan" -> {
                val tickDmg = (stats.damage * 0.85f * endlessBuffs.dmgMul).roundToInt().coerceAtLeast(1)
                ultEffects.add(UltEffect(UltEffectKind.BLACK_HOLE, 4.0f, 4.0f, width * 0.5f, height * 0.36f, 0.08f, tickDmg))
            }
            "seraph" -> {
                val tickDmg = (stats.damage * 0.9f * endlessBuffs.dmgMul * endlessBuffs.ultDmgMul).roundToInt().coerceAtLeast(1)
                ultEffects.add(UltEffect(UltEffectKind.SERAPH_WINGS, 3.4f, 3.4f, playerX, playerY, 0.08f, tickDmg))
                hp = (hp + 25).coerceAtMost(maxHp)
                addFloat(playerX, playerY - 26f * d, "+25 圣愈", Color(0xFF34D399), isLarge = true)
            }
            "zheng" -> {
                val uDmg = ((stats.damage + endlessBuffs.flatDmgAdd) * 1.45f * endlessBuffs.dmgMul * endlessBuffs.ultDmgMul).roundToInt().coerceAtLeast(1)
                ultEffects.add(UltEffect(UltEffectKind.ZHENG_ORBITAL_STRIKE, 2.8f, 2.8f, playerX, height * 0.5f, 0.12f, uDmg))
                for (i in 0 until 5) {
                    val bx = (36f * d) + ((width - 72f * d).coerceAtLeast(1f) * (i / 4f))
                    shockwaves.add(ShockwaveRing(bx, height * 0.35f, 8f * d, 72f * d, 0.45f, 0.45f, Color(0xFF22D3EE)))
                    for (r in 0 until 3) {
                        bullets.add(
                            PlayerBullet(
                                bx, height - 40f * d + r * 28f * d, 0f, -760f * d,
                                uDmg, true, 4, false, PlayerShot.ZHENG_RAIL, chainLightning = 2 + endlessBuffs.extraChainJumps
                            )
                        )
                    }
                }
            }
            "zhizixing" -> {
                val uDmg = ((stats.damage + endlessBuffs.flatDmgAdd) * 2.2f * endlessBuffs.dmgMul * endlessBuffs.ultDmgMul).roundToInt().coerceAtLeast(1)
                ultEffects.add(UltEffect(UltEffectKind.RAT_HYPER_NOVA, 4.4f, 4.4f, width * 0.5f, height * 0.42f, 0.08f, uDmg))
                shield = maxShield.toFloat()
                hp = (hp + 35).coerceAtMost(maxHp)
                addFloat(playerX, playerY - 30f * d, "鼠皇超新星!", Color(0xFFFACC15), isLarge = true)
                val spd = 560f * d
                for (i in 0 until 24) {
                    val ang = i * (6.28318f / 24f)
                    bullets.add(
                        PlayerBullet(
                            playerX, playerY, cos(ang) * spd, sin(ang) * spd,
                            uDmg, true, 4, true,
                            if (i % 2 == 0) PlayerShot.RAT_HYPER_RAIL else PlayerShot.RAT_PLASMA_ORB,
                            chainLightning = 3 + endlessBuffs.extraChainJumps,
                            gravityPull = (i % 2 == 1)
                        )
                    )
                }
                for (lane in 0 until 7) {
                    val lx = (24f * d) + ((width - 48f * d).coerceAtLeast(1f) * (lane / 6f))
                    bullets.add(
                        PlayerBullet(
                            lx, height - 10f * d, 0f, -820f * d,
                            (uDmg * 1.3f).roundToInt(), true, 99, false, PlayerShot.RAT_HYPER_RAIL,
                            chainLightning = 3 + endlessBuffs.extraChainJumps
                        )
                    )
                }
            }
            "kagero" -> {
                val uDmg = ((stats.damage + endlessBuffs.flatDmgAdd) * 1.15f * endlessBuffs.dmgMul * endlessBuffs.ultDmgMul).roundToInt().coerceAtLeast(1)
                ultEffects.add(UltEffect(UltEffectKind.KAGERO_MIRAGE, 4.0f, 4.0f, playerX, playerY, 0.08f, uDmg))
                val spd = 560f * d
                for (i in 0 until 16) {
                    val ang = i * (6.28318f / 16f)
                    bullets.add(PlayerBullet(playerX, playerY, cos(ang) * spd, sin(ang) * spd, uDmg, i % 2 == 0, 2, false, PlayerShot.KAGERO_KUNAI, bounceLeft = 2))
                }
            }
            "full" -> {
                val uDmg = ((stats.damage + endlessBuffs.flatDmgAdd) * 1.45f * endlessBuffs.dmgMul * endlessBuffs.ultDmgMul).roundToInt().coerceAtLeast(1)
                ultEffects.add(UltEffect(UltEffectKind.FULL_BARRAGE, 3.4f, 3.4f, playerX, playerY, 0.08f, uDmg))
                for (i in 0 until 8) {
                    val ox = (i - 3.5f) * 26f * d
                    bullets.add(PlayerBullet(playerX + ox, playerY - 18f * d, ox * 0.45f, -720f * d, uDmg, i % 2 == 0, 3, false, PlayerShot.FULL_CANNON, splashRadiusDp = 26f))
                }
            }
        }

        sayPilot("burst", ignoreCooldown = true)
        onTriggered()
    }

    internal fun addFloat(x: Float, y: Float, text: String, color: Color, isLarge: Boolean = false) {
        if (damageFloats.size > 28) damageFloats.removeAt(0)
        damageFloats.add(
            DamageFloat(
                x = x + (Random.nextFloat() - 0.5f) * 14f * density,
                y = y,
                vy = -48f * density,
                text = text,
                color = color,
                life = 0.62f,
                maxLife = 0.62f,
                isLarge = isLarge
            )
        )
    }

    internal fun spawnBurst(x: Float, y: Float, color: Color, count: Int) {
        repeat(count) {
            val speed = (60f + Random.nextFloat() * 190f) * density
            val vx = (Random.nextFloat() - 0.5f) * 2f * speed
            val vy = (Random.nextFloat() - 0.5f) * 2f * speed
            val maxLife = 0.20f + Random.nextFloat() * 0.25f
            sparks.add(
                GameSpark(
                    x = x,
                    y = y,
                    vx = vx,
                    vy = vy,
                    life = maxLife,
                    maxLife = maxLife,
                    color = color,
                    sizePx = (2.4f + Random.nextFloat() * 2.4f) * density
                )
            )
        }
    }

    private fun rollPlayerDmg(mult: Float = 1f): Pair<Int, Boolean> {
        val powered = burstTimer > 0f || overdriveTimer > 0f
        val critRate = (stats.critChance + endlessBuffs.critAdd).coerceIn(0f, 0.85f)
        val isCrit = Random.nextFloat() < critRate
        val waveScale = if (mode == GameMode.ENDLESS) 1f + (wave - 1) * 0.045f else 1f
        val base = (stats.damage + endlessBuffs.flatDmgAdd) * mult * endlessBuffs.dmgMul * waveScale * (if (powered) 1.24f else 1f)
        val total = (if (isCrit) base * endlessBuffs.critDmgMul else base).roundToInt().coerceAtLeast(1)
        return total to isCrit
    }

    private fun fireShipNormal(d: Float) {
        val lv3Plus = stats.shipLevel >= 3 || stats.weaponLevel >= 3
        val powered = burstTimer > 0f || overdriveTimer > 0f
        val extraStream = lv3Plus || powered
        val modeTag = stats.weaponModeTag
        val pierceAdd = endlessBuffs.extraPierce
        val chainAdd = endlessBuffs.extraChainJumps

        val flashColor = when (stats.shipId) {
            "goziwar", "neko" -> Color(0xFFF472B6)
            "prism", "zheng" -> Color(0xFF22D3EE)
            "kagero" -> Color(0xFFF97316)
            "full" -> Color(0xFF10B981)
            "zhizixing" -> Color(0xFFE879F9)
            "laozhang" -> Color(0xFFFACC15)
            "leviathan", "coffin", "ufo" -> Color(0xFFC084FC)
            "mantis" -> Color(0xFF4ADE80)
            else -> Color(0xFFFACC15)
        }
        if (muzzleFlashes.size < 14) {
            muzzleFlashes.add(MuzzleFlash(playerX, playerY - 22f * d, 0.08f, 0.08f, flashColor, 10f * d))
        }

        fun addPairedStreams(
            shot: PlayerShot, vy: Float, xOffDp: Float, pierce: Int = 1, mult: Float = 1f,
            bounce: Int = 0, waveAmp: Float = 0f, chain: Int = 0, refract: Boolean = false,
            split: Boolean = false, gravity: Boolean = false
        ) {
            val offsets = if (extraStream) floatArrayOf(-xOffDp, 0f, xOffDp) else floatArrayOf(-xOffDp * 0.7f, xOffDp * 0.7f)
            val m = if (extraStream) mult * 0.86f else mult
            for ((idx, ox) in offsets.withIndex()) {
                val (dmg, crit) = rollPlayerDmg(m)
                bullets.add(
                    PlayerBullet(
                        playerX + ox * d, playerY - 20f * d, 0f, vy, dmg, crit, pierce + pierceAdd, false, shot,
                        bounceLeft = bounce, waveAmp = waveAmp, wavePhase = idx * 2.1f, chainLightning = chain + chainAdd,
                        refractOnHit = refract, splitIntoMini = split, gravityPull = gravity
                    )
                )
            }
        }

        fun addFanStreams(
            shot: PlayerShot, vy: Float, vxs3: FloatArray, vxs4: FloatArray, mult: Float = 1f,
            homing: Boolean = false, radiusScale: Float = 1f, pierce: Int = 1,
            bounce: Int = 0, chain: Int = 0, refract: Boolean = false, split: Boolean = false, gravity: Boolean = false
        ) {
            val arr = if (extraStream) vxs4 else vxs3
            val m = if (extraStream) mult * 0.88f else mult
            for (vx in arr) {
                val (dmg, crit) = rollPlayerDmg(m)
                bullets.add(
                    PlayerBullet(
                        playerX, playerY - 18f * d, vx * d, vy, dmg, crit, pierce + pierceAdd, homing, shot,
                        radiusScale = radiusScale, bounceLeft = bounce, chainLightning = chain + chainAdd,
                        refractOnHit = refract, splitIntoMini = split, gravityPull = gravity
                    )
                )
            }
        }

        when (stats.shipId) {
            "goziwar" -> when (modeTag) {
                "sig" -> addFanStreams(PlayerShot.FLAME_DART, -610f * d, floatArrayOf(-155f, -52f, 52f, 155f), floatArrayOf(-195f, -95f, 0f, 95f, 195f), 0.80f, chain = 2)
                "ovr" -> {
                    val (dc, cc) = rollPlayerDmg(0.95f)
                    bullets.add(PlayerBullet(playerX, playerY - 22f * d, 0f, -680f * d, dc, cc, 2 + pierceAdd, false, PlayerShot.EMP_RAIL_BANANA, chainLightning = 2))
                    for (side in floatArrayOf(-1f, 1f)) {
                        val (db, cb) = rollPlayerDmg(0.80f)
                        bullets.add(PlayerBullet(playerX + side * 12f * d, playerY - 16f * d, side * 52f * d, -560f * d, db, cb, 2 + pierceAdd, false, PlayerShot.EMP_RAIL_BANANA, chainLightning = 1))
                    }
                }
                else -> addPairedStreams(PlayerShot.FLAME_DART, -640f * d, 10f, chain = 2)
            }
            "neko" -> when (modeTag) {
                "sig" -> {
                    val count = if (extraStream) 3 else 2
                    for (i in 0 until count) {
                        val vx = if (count == 2) (if (i == 0) -75f else 75f) else (i - 1) * 90f
                        val (dmg, crit) = rollPlayerDmg(0.38f)
                        bullets.add(PlayerBullet(playerX + (vx * 0.12f) * d, playerY - 16f * d, vx * d, -500f * d, dmg, crit, 1 + pierceAdd, true, PlayerShot.PAW_HOMING))
                    }
                }
                "ovr" -> addFanStreams(PlayerShot.PAW_BOOMERANG, -580f * d, floatArrayOf(-95f, 0f, 95f), floatArrayOf(-120f, -45f, 45f, 120f), 0.82f, bounce = 2)
                else -> addFanStreams(PlayerShot.PAW_BLUE, -580f * d, floatArrayOf(-80f, 0f, 80f), floatArrayOf(-115f, -38f, 38f, 115f))
            }
            "fishjet" -> when (modeTag) {
                "sig" -> {
                    val (dmg, crit) = rollPlayerDmg(1.05f)
                    bullets.add(PlayerBullet(playerX, playerY - 22f * d, 0f, -480f * d, dmg, crit, 1 + pierceAdd, false, PlayerShot.TORPEDO_BUBBLE, radiusScale = 1.45f, splashRadiusDp = 42f))
                    if (extraStream) {
                        for (ox in floatArrayOf(-14f, 14f)) {
                            val (db, cb) = rollPlayerDmg(0.48f)
                            bullets.add(PlayerBullet(playerX + ox * d, playerY - 16f * d, ox * 2.5f * d, -540f * d, db, cb, 1 + pierceAdd, false, PlayerShot.BUBBLE, waveAmp = 35f * d))
                        }
                    }
                }
                "ovr" -> {
                    addPairedStreams(PlayerShot.BUBBLE, -600f * d, 13f, mult = 0.74f, waveAmp = 45f * d)
                    val (dt, ct) = rollPlayerDmg(0.98f)
                    bullets.add(PlayerBullet(playerX, playerY - 22f * d, 0f, -500f * d, dt, ct, 1 + pierceAdd, false, PlayerShot.TORPEDO_BUBBLE, radiusScale = 1.35f, splashRadiusDp = 38f))
                }
                else -> addPairedStreams(PlayerShot.BUBBLE, -550f * d, 10f, waveAmp = 42f * d)
            }
            "kingair" -> when (modeTag) {
                "sig" -> addPairedStreams(PlayerShot.GOLD_LANCE, -740f * d, 12f, pierce = 3, mult = 0.90f)
                "ovr" -> {
                    val offsets = if (extraStream) floatArrayOf(-16f, -6f, 6f, 16f) else floatArrayOf(-13f, 0f, 13f)
                    for (ox in offsets) {
                        val (dmg, crit) = rollPlayerDmg(0.88f)
                        bullets.add(PlayerBullet(playerX + ox * d, playerY - 22f * d, 0f, -770f * d, dmg, crit, 5 + pierceAdd, false, PlayerShot.GOLD_LANCE))
                    }
                }
                else -> addPairedStreams(PlayerShot.GOLD_NEEDLE, -720f * d, 9f, pierce = 1)
            }
            "mantis" -> when (modeTag) {
                "sig" -> {
                    val vxs = if (extraStream) floatArrayOf(-70f, 0f, 70f) else floatArrayOf(-50f, 50f)
                    for (vx in vxs) {
                        val (dmg, crit) = rollPlayerDmg(0.88f)
                        bullets.add(PlayerBullet(playerX, playerY - 20f * d, vx * d, -540f * d, dmg, crit, 3 + pierceAdd, false, PlayerShot.MANTIS_SCYTHE, radiusScale = 1.85f))
                    }
                }
                "ovr" -> {
                    for (side in floatArrayOf(-1f, 1f)) {
                        val (dmg, crit) = rollPlayerDmg(0.94f)
                        bullets.add(PlayerBullet(playerX + side * 12f * d, playerY - 18f * d, side * 75f * d, -580f * d, dmg, crit, 3 + pierceAdd, false, PlayerShot.MANTIS_SCYTHE, radiusScale = 1.9f, waveAmp = -side * 65f * d))
                    }
                }
                else -> {
                    val offsets = if (extraStream) floatArrayOf(-12f, 0f, 12f) else floatArrayOf(-9f, 9f)
                    val vxs = if (extraStream) floatArrayOf(-35f, 0f, 35f) else floatArrayOf(-24f, 24f)
                    for (idx in offsets.indices) {
                        val (dmg, crit) = rollPlayerDmg(if (extraStream) 0.86f else 1f)
                        bullets.add(PlayerBullet(playerX + offsets[idx] * d, playerY - 18f * d, vxs[idx] * d, -600f * d, dmg, crit, 1 + pierceAdd, false, PlayerShot.MANTIS_BLADE))
                    }
                }
            }
            "duck" -> when (modeTag) {
                "sig" -> addFanStreams(PlayerShot.DUCK_BIG, -510f * d, floatArrayOf(-110f, 0f, 110f), floatArrayOf(-140f, -48f, 48f, 140f), 0.92f, radiusScale = 1.35f, bounce = 2)
                "ovr" -> {
                    for (vx in floatArrayOf(-80f, 0f, 80f)) {
                        val (dmg, crit) = rollPlayerDmg(0.92f)
                        bullets.add(PlayerBullet(playerX, playerY - 18f * d, vx * d, -520f * d, dmg, crit, 1 + pierceAdd, false, PlayerShot.DUCK_BIG, radiusScale = 1.4f, splashRadiusDp = 28f, splitIntoMini = true))
                    }
                }
                else -> addFanStreams(PlayerShot.DUCK_PELLET, -540f * d, floatArrayOf(-75f, 0f, 75f), floatArrayOf(-105f, -35f, 35f, 105f), bounce = 2)
            }
            "ufo" -> when (modeTag) {
                "sig" -> {
                    val spd = 430f * d
                    val cnt = if (extraStream) 8 else 6
                    for (k in 0 until cnt) {
                        val ang = -1.5708f + (k - (cnt - 1) * 0.5f) * 0.46f
                        val (dmg, crit) = rollPlayerDmg(0.72f)
                        bullets.add(PlayerBullet(playerX, playerY - 12f * d, cos(ang) * spd, sin(ang) * spd, dmg, crit, 1 + pierceAdd, false, PlayerShot.UFO_ORB))
                    }
                }
                "ovr" -> {
                    addFanStreams(PlayerShot.UFO_ORB, -620f * d, floatArrayOf(-90f, 0f, 90f), floatArrayOf(-120f, -40f, 40f, 120f), 0.86f)
                    val (dh, ch) = rollPlayerDmg(0.38f)
                    bullets.add(PlayerBullet(playerX, playerY - 18f * d, 0f, -460f * d, dh, ch, 1 + pierceAdd, true, PlayerShot.UFO_ORB))
                }
                else -> addFanStreams(PlayerShot.UFO_ORB, -560f * d, floatArrayOf(-70f, 0f, 70f), floatArrayOf(-100f, -34f, 34f, 100f))
            }
            "coffin" -> when (modeTag) {
                "sig" -> addPairedStreams(PlayerShot.TOMBSTONE, -390f * d, 16f, pierce = 2, mult = 0.96f, split = true)
                "ovr" -> {
                    addPairedStreams(PlayerShot.CROSS, -560f * d, 11f, mult = 0.74f)
                    val (dg, cg) = rollPlayerDmg(0.42f)
                    bullets.add(PlayerBullet(playerX, playerY - 22f * d, 0f, -440f * d, dg, cg, 1 + pierceAdd, true, PlayerShot.GHOST_FLAME))
                }
                else -> addPairedStreams(PlayerShot.CROSS, -540f * d, 11f)
            }
            "prism" -> when (modeTag) {
                "sig" -> addFanStreams(PlayerShot.PRISM_BEAM, -640f * d, floatArrayOf(-110f, -36f, 36f, 110f), floatArrayOf(-145f, -72f, 0f, 72f, 145f), 0.80f, pierce = 1, refract = true)
                "ovr" -> addPairedStreams(PlayerShot.PRISM_BEAM, -700f * d, 11f, pierce = 2, mult = 0.95f, refract = true)
                else -> addPairedStreams(PlayerShot.PRISM_BEAM, -660f * d, 10f, pierce = 1, refract = true)
            }
            "leviathan" -> when (modeTag) {
                "sig" -> addPairedStreams(PlayerShot.VOID_ORB, -480f * d, 14f, pierce = 1, mult = 0.62f, gravity = true)
                "ovr" -> {
                    addFanStreams(PlayerShot.VOID_ORB, -520f * d, floatArrayOf(-75f, 0f, 75f), floatArrayOf(-95f, 0f, 95f), 0.68f, gravity = true)
                    val (dv, cv) = rollPlayerDmg(0.42f)
                    bullets.add(PlayerBullet(playerX, playerY - 20f * d, 0f, -450f * d, dv, cv, 1 + pierceAdd, true, PlayerShot.VOID_ORB, gravityPull = true))
                }
                else -> addPairedStreams(PlayerShot.VOID_ORB, -500f * d, 12f, gravity = true)
            }
            "seraph" -> when (modeTag) {
                "sig" -> addFanStreams(PlayerShot.SERAPH_FEATHER, -650f * d, floatArrayOf(-120f, -40f, 40f, 120f), floatArrayOf(-150f, -75f, 0f, 75f, 150f), 0.60f, pierce = 1)
                "ovr" -> addPairedStreams(PlayerShot.SERAPH_FEATHER, -720f * d, 12f, pierce = 2, mult = 0.76f)
                else -> addFanStreams(PlayerShot.SERAPH_FEATHER, -640f * d, floatArrayOf(-68f, 0f, 68f), floatArrayOf(-95f, -32f, 32f, 95f), 0.66f, pierce = 1)
            }
            "kagero" -> when (modeTag) {
                "sig" -> addFanStreams(PlayerShot.KAGERO_KUNAI, -710f * d, floatArrayOf(-150f, -50f, 50f, 150f), floatArrayOf(-185f, -90f, 0f, 90f, 185f), 0.90f, pierce = 2, bounce = 1)
                "ovr" -> addPairedStreams(PlayerShot.KAGERO_FLAME, -740f * d, 12f, pierce = 3, mult = 1.02f, chain = 1)
                else -> addPairedStreams(PlayerShot.KAGERO_KUNAI, -700f * d, 11f, pierce = 1)
            }
            "full" -> when (modeTag) {
                "sig" -> {
                    addPairedStreams(PlayerShot.FULL_CANNON, -650f * d, 16f, pierce = 2, mult = 0.98f)
                    val (db, cb) = rollPlayerDmg(1.12f)
                    bullets.add(PlayerBullet(playerX, playerY - 24f * d, 0f, -790f * d, db, cb, 4 + pierceAdd, false, PlayerShot.FULL_BEAM, chainLightning = 1 + chainAdd))
                }
                "ovr" -> {
                    addPairedStreams(PlayerShot.FULL_BEAM, -800f * d, 14f, pierce = 4, mult = 1.06f, chain = 1)
                    for (side in floatArrayOf(-1f, 1f)) {
                        val (dc, cc) = rollPlayerDmg(0.86f)
                        bullets.add(PlayerBullet(playerX + side * 18f * d, playerY - 16f * d, side * 65f * d, -600f * d, dc, cc, 2 + pierceAdd, false, PlayerShot.FULL_CANNON))
                    }
                }
                else -> addPairedStreams(PlayerShot.FULL_CANNON, -660f * d, 13f, pierce = 2)
            }
            "zheng" -> when (modeTag) {
                "sig" -> addFanStreams(PlayerShot.ZHENG_BLADE, -620f * d, floatArrayOf(-115f, -38f, 38f, 115f), floatArrayOf(-145f, -55f, 55f, 145f), 0.92f, pierce = 2, bounce = 2, chain = 1)
                "ovr" -> {
                    addPairedStreams(PlayerShot.ZHENG_RAIL, -760f * d, 13f, pierce = 3, mult = 1.04f, chain = 1)
                    for (side in floatArrayOf(-1f, 1f)) {
                        val (db, cb) = rollPlayerDmg(0.74f)
                        bullets.add(PlayerBullet(playerX + side * 14f * d, playerY - 16f * d, side * 95f * d, -580f * d, db, cb, 1 + pierceAdd, true, PlayerShot.ZHENG_BLADE, chainLightning = 1 + chainAdd))
                    }
                }
                else -> addPairedStreams(PlayerShot.ZHENG_RAIL, -730f * d, 11f, pierce = 2, chain = 1)
            }
            "zhizixing" -> when (modeTag) {
                "sig" -> {
                    addFanStreams(PlayerShot.RAT_PLASMA_ORB, -560f * d, floatArrayOf(-105f, 0f, 105f), floatArrayOf(-135f, -45f, 45f, 135f), 1.05f, homing = true, pierce = 2, chain = 2, gravity = true)
                }
                "ovr" -> {
                    addFanStreams(PlayerShot.RAT_HYPER_RAIL, -780f * d, floatArrayOf(-130f, -45f, 45f, 130f), floatArrayOf(-155f, -75f, 0f, 75f, 155f), 0.96f, pierce = 3, chain = 3)
                    for (side in floatArrayOf(-18f, 18f)) {
                        val (dp, cp) = rollPlayerDmg(0.88f)
                        bullets.add(PlayerBullet(playerX + side * d, playerY - 18f * d, side * 3f * d, -560f * d, dp, cp, 2 + pierceAdd, true, PlayerShot.RAT_PLASMA_ORB, chainLightning = 2 + chainAdd, gravityPull = true))
                    }
                }
                else -> {
                    addFanStreams(PlayerShot.RAT_HYPER_RAIL, -740f * d, floatArrayOf(-110f, -36f, 36f, 110f), floatArrayOf(-140f, -70f, 0f, 70f, 140f), 0.92f, pierce = 3, chain = 3)
                }
            }
            else -> when (modeTag) {
                "sig" -> {
                    addPairedStreams(PlayerShot.LZ_VULCAN, -650f * d, 8f, mult = 0.80f)
                    val (dm, cm) = rollPlayerDmg(0.38f)
                    bullets.add(PlayerBullet(playerX, playerY - 20f * d, 0f, -470f * d, dm, cm, 1 + pierceAdd, true, PlayerShot.LZ_MISSILE))
                }
                "ovr" -> addPairedStreams(PlayerShot.LZ_VULCAN, -730f * d, 11f, pierce = 2, mult = 0.98f)
                else -> addPairedStreams(PlayerShot.LZ_VULCAN, -650f * d, 9f)
            }
        }

        if (endlessBuffs.extraHomingShot > 0) {
            val hShot = when (stats.shipId) {
                "neko" -> PlayerShot.PAW_HOMING
                "laozhang" -> PlayerShot.LZ_MISSILE
                "leviathan" -> PlayerShot.VOID_ORB
                "seraph" -> PlayerShot.SERAPH_FEATHER
                "kagero" -> PlayerShot.KAGERO_KUNAI
                "full" -> PlayerShot.FULL_CANNON
                else -> PlayerShot.UFO_ORB
            }
            repeat(endlessBuffs.extraHomingShot) { idx ->
                val (dh, ch) = rollPlayerDmg(0.26f)
                val sx = (idx - (endlessBuffs.extraHomingShot - 1) * 0.5f) * 22f * d
                bullets.add(PlayerBullet(playerX + sx, playerY - 18f * d, sx * 2f, -470f * d, dh, ch, 1, true, hShot))
            }
        }
    }

    private fun fireShipSpecial(d: Float) {
        when (stats.shipId) {
            "goziwar" -> {
                val (dr, cr) = rollPlayerDmg(1.5f)
                bullets.add(PlayerBullet(playerX, playerY - 24f * d, 0f, -720f * d, dr, cr, 4, false, PlayerShot.EMP_RAIL_BANANA, chainLightning = 3))
                for (vx in floatArrayOf(-170f, -70f, 70f, 170f)) {
                    val (dmg, crit) = rollPlayerDmg(0.65f)
                    bullets.add(PlayerBullet(playerX, playerY - 18f * d, vx * d, -580f * d, dmg, crit, 1, false, PlayerShot.BANANA_CRESCENT, chainLightning = 1))
                }
            }
            "neko" -> {
                for (side in floatArrayOf(-18f, 18f)) {
                    val (dmg, crit) = rollPlayerDmg(0.75f)
                    bullets.add(PlayerBullet(playerX + side * d, playerY - 16f * d, side * 4f * d, -500f * d, dmg, crit, 1, false, PlayerShot.PAW_BOOMERANG, bounceLeft = 2))
                }
            }
            "laozhang" -> {
                for (side in floatArrayOf(-16f, 16f)) {
                    val (dm, cm) = rollPlayerDmg(0.60f)
                    bullets.add(PlayerBullet(playerX + side * d, playerY + 2f * d, side * 3f * d, -480f * d, dm, cm, 1, true, PlayerShot.LZ_MISSILE))
                }
            }
            "fishjet" -> {
                val (dmg, crit) = rollPlayerDmg(2.2f)
                bullets.add(PlayerBullet(playerX, playerY - 22f * d, 0f, -440f * d, dmg, crit, 1, false, PlayerShot.TORPEDO_BUBBLE, radiusScale = 1.6f, splashRadiusDp = 44f))
            }
            "kingair" -> {
                for (ox in floatArrayOf(-14f, 0f, 14f)) {
                    val (dmg, crit) = rollPlayerDmg(1.45f)
                    bullets.add(PlayerBullet(playerX + ox * d, playerY - 24f * d, 0f, -740f * d, dmg, crit, 4, false, PlayerShot.GOLD_LANCE))
                }
            }
            "mantis" -> {
                for (vx in floatArrayOf(-55f, 55f)) {
                    val (dmg, crit) = rollPlayerDmg(1.35f)
                    bullets.add(PlayerBullet(playerX, playerY - 20f * d, vx * d, -520f * d, dmg, crit, 3, false, PlayerShot.MANTIS_SCYTHE, radiusScale = 2.0f))
                }
            }
            "duck" -> {
                for (vx in floatArrayOf(-135f, -45f, 45f, 135f)) {
                    val (dmg, crit) = rollPlayerDmg(1.1f)
                    bullets.add(PlayerBullet(playerX, playerY - 18f * d, vx * d, -500f * d, dmg, crit, 1, false, PlayerShot.DUCK_BIG, radiusScale = 1.4f, bounceLeft = 2))
                }
            }
            "ufo" -> {
                val spd = 410f * d
                for (k in 0 until 8) {
                    val ang = k * (6.28318f / 8f)
                    val (dmg, crit) = rollPlayerDmg(0.75f)
                    bullets.add(PlayerBullet(playerX, playerY, cos(ang) * spd, sin(ang) * spd, dmg, crit, 1, false, PlayerShot.UFO_ORB))
                }
            }
            "coffin" -> {
                for (ox in floatArrayOf(-18f, 0f, 18f)) {
                    val (dmg, crit) = rollPlayerDmg(2.0f)
                    bullets.add(PlayerBullet(playerX + ox * d, playerY - 18f * d, 0f, -320f * d, dmg, crit, 2, false, PlayerShot.TOMBSTONE, radiusScale = 1.4f, splitIntoMini = true))
                }
            }
            "prism" -> {
                for (vx in floatArrayOf(-130f, -45f, 45f, 130f)) {
                    val (dmg, crit) = rollPlayerDmg(0.95f)
                    bullets.add(PlayerBullet(playerX, playerY - 18f * d, vx * d, -640f * d, dmg, crit, 2, false, PlayerShot.PRISM_BEAM, refractOnHit = true))
                }
            }
            "leviathan" -> {
                for (vx in floatArrayOf(-60f, 60f)) {
                    val (dmg, crit) = rollPlayerDmg(1.35f)
                    bullets.add(PlayerBullet(playerX, playerY - 18f * d, vx * d, -480f * d, dmg, crit, 2, false, PlayerShot.VOID_ORB, gravityPull = true, splashRadiusDp = 32f))
                }
            }
            "seraph" -> {
                for (vx in floatArrayOf(-95f, 0f, 95f)) {
                    val (dmg, crit) = rollPlayerDmg(0.95f)
                    bullets.add(PlayerBullet(playerX, playerY - 20f * d, vx * d, -660f * d, dmg, crit, 2, false, PlayerShot.SERAPH_FEATHER))
                }
            }
            "kagero" -> {
                for (vx in floatArrayOf(-120f, 0f, 120f)) {
                    val (dmg, crit) = rollPlayerDmg(1.30f)
                    bullets.add(PlayerBullet(playerX, playerY - 20f * d, vx * d, -680f * d, dmg, crit, 3, false, PlayerShot.KAGERO_KUNAI, bounceLeft = 2))
                }
            }
            "full" -> {
                val (db, cb) = rollPlayerDmg(1.60f)
                bullets.add(PlayerBullet(playerX, playerY - 24f * d, 0f, -780f * d, db, cb, 5, false, PlayerShot.FULL_BEAM, chainLightning = 1))
                for (vx in floatArrayOf(-95f, 95f)) {
                    val (dc, cc) = rollPlayerDmg(1.35f)
                    bullets.add(PlayerBullet(playerX, playerY - 18f * d, vx * d, -620f * d, dc, cc, 3, false, PlayerShot.FULL_CANNON, splashRadiusDp = 34f))
                }
            }
            "zheng" -> {
                val (dr, cr) = rollPlayerDmg(1.75f)
                bullets.add(PlayerBullet(playerX, playerY - 24f * d, 0f, -780f * d, dr, cr, 5, false, PlayerShot.ZHENG_RAIL, chainLightning = 2))
                for (vx in floatArrayOf(-130f, 130f)) {
                    val (db, cb) = rollPlayerDmg(1.05f)
                    bullets.add(PlayerBullet(playerX, playerY - 18f * d, vx * d, -620f * d, db, cb, 2, false, PlayerShot.ZHENG_BLADE, bounceLeft = 2, chainLightning = 1))
                }
            }
            "zhizixing" -> {
                val spd = 560f * d
                for (k in -2..2) {
                    val ang = -1.5708f + k * 0.20f
                    val (dmg, crit) = rollPlayerDmg(1.35f)
                    bullets.add(PlayerBullet(playerX, playerY - 20f * d, cos(ang) * spd, sin(ang) * spd, dmg, crit, 3, k % 2 != 0, if (k % 2 == 0) PlayerShot.RAT_HYPER_RAIL else PlayerShot.RAT_PLASMA_ORB, chainLightning = 3, gravityPull = true, splashRadiusDp = 34f))
                }
            }
        }
    }

    internal fun createEnemy(
        kind: Int,
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        hpScale: Float,
        d: Float,
        exitFree: Boolean = false,
        tintOverride: Color? = null
    ): CombatEnemy {
        val worldHpMul = when {
            mode == GameMode.STAGE && currentWorld == 2 -> 1.85f
            mode == GameMode.STAGE -> 1.0f
            else -> 1.0f
        } * difficulty.hpMul
        val baseHp = when (kind) {
            10 -> 78f // 布雷机
            9 -> 95f  // 激光炮台
            8 -> 58f  // 分裂史莱姆
            7 -> 36f  // 自爆蝠
            6 -> 125f // 护盾龟
            5 -> 120f // 狙击眼
            4 -> 40f  // 俯冲蜂
            2 -> 105f // 重装精英
            1 -> 50f  // 幽灵
            else -> 32f
        }
        val hpVal = (baseHp * hpScale * worldHpMul).roundToInt().coerceAtLeast(1)
        val shieldVal = if (kind == 6) (hpVal * 0.55f).roundToInt().coerceAtLeast(10) else 0
        val targetY = when (kind) {
            9 -> height * (0.15f + Random.nextFloat() * 0.13f)
            6 -> height * (0.16f + Random.nextFloat() * 0.14f)
            5 -> height * (0.12f + Random.nextFloat() * 0.18f)
            4 -> height * (0.20f + Random.nextFloat() * 0.12f)
            2 -> height * (0.22f + Random.nextFloat() * 0.18f)
            else -> 0f
        }
        return CombatEnemy(
            id = nextEnemyId++,
            x = x,
            y = y,
            vx = vx,
            vy = vy,
            hp = hpVal,
            maxHp = hpVal,
            kind = kind,
            frontShieldHp = shieldVal,
            tintOverride = tintOverride,
            phaseSeed = Random.nextFloat() * 6.28f,
            fireTimer = when (kind) {
                10 -> 1.0f + Random.nextFloat() * 0.5f
                9 -> 1.5f + Random.nextFloat() * 0.5f
                6 -> 1.6f + Random.nextFloat() * 0.6f
                5 -> 1.3f + Random.nextFloat() * 0.6f
                2 -> 1.2f + Random.nextFloat() * 0.6f
                else -> 1.1f + Random.nextFloat() * 0.8f
            },
            ampl = when (kind) {
                8 -> (36f + Random.nextFloat() * 24f) * d
                1 -> (40f + Random.nextFloat() * 40f) * d
                else -> 0f
            },
            freq = when (kind) {
                8 -> 3.0f + Random.nextFloat() * 1.2f
                1 -> 2.4f + Random.nextFloat() * 1.6f
                else -> 0f
            },
            stateTimer = if (kind == 0) 0.6f + Random.nextFloat() * 0.6f else 0f,
            targetY = targetY,
            exitFree = exitFree
        )
    }

    private fun pickAllowedKind(allowed: List<Int>): Int {
        if (allowed.isEmpty()) return 0
        val weighted = allowed.map { k ->
            val w = when (k) {
                0 -> 36
                1 -> 26
                8 -> 20
                7 -> 18
                2 -> 14
                4 -> 14
                6 -> 12
                9 -> 10
                10 -> 10
                5 -> 9
                else -> 15
            }
            k to w
        }
        val total = weighted.sumOf { it.second }.coerceAtLeast(1)
        var r = Random.nextInt(total)
        for ((k, w) in weighted) {
            if (r < w) return k
            r -= w
        }
        return allowed.first()
    }

    private fun spawnNonBossWave(d: Float) {
        val diff = if (mode == GameMode.STAGE) {
            ((currentWorld - 1) * 0.7f + wave * 0.26f).coerceIn(0f, 2.2f)
        } else {
            (wave * 0.30f).coerceIn(0f, 4.2f)
        }
        val waveRateScale = if (mode == GameMode.ENDLESS) (1f + (wave - 1) * 0.03f).coerceAtMost(1.8f) else 1f
        val baseCooldown = ((0.64f - minOf(diff, 2.5f) * 0.14f) / (difficulty.fireRateMul * waveRateScale).coerceAtMost(1.85f)).coerceAtLeast(0.18f)
        val hpScale = if (mode == GameMode.STAGE) 1f + (wave - 1) * 0.28f else 1f + (wave - 1) * 0.48f + (wave * wave) * 0.034f
        val pad = 28f * d
        val allowed = if (mode == GameMode.STAGE) (currentStage?.allowedKinds ?: listOf(0, 1)) else listOf(0, 1, 2, 4, 5, 6, 7, 8, 9, 10)

        val wSingle = 42
        val wVSquad = if (allowed.contains(0) && (mode == GameMode.STAGE || wave >= 2)) 18 else 0
        val wSideSweep = if (allowed.contains(1) || allowed.contains(10)) 16 else 0
        val wDiverPair = if (allowed.contains(4) && (mode == GameMode.STAGE || wave >= 2)) 12 else 0
        val wBatRush = if (allowed.contains(7)) 12 else 0
        val wHeavy = if (allowed.contains(5) || allowed.contains(6) || allowed.contains(9)) 12 else 0
        val totalW = wSingle + wVSquad + wSideSweep + wDiverPair + wBatRush + wHeavy
        val r = Random.nextInt(totalW)

        val pattern = when {
            r < wSingle -> 0
            r < wSingle + wVSquad -> 1
            r < wSingle + wVSquad + wSideSweep -> 2
            r < wSingle + wVSquad + wSideSweep + wDiverPair -> 3
            r < wSingle + wVSquad + wSideSweep + wDiverPair + wBatRush -> 4
            else -> 5
        }

        var groupSize = 1
        when (pattern) {
            1 -> {
                groupSize = 5
                val leaderX = (pad * 2.2f) + Random.nextFloat() * (width - pad * 4.4f).coerceAtLeast(1f)
                val sharedVx = (Random.nextFloat() * 40f - 20f) * d
                val vy = (130f + diff * 30f) * d * (0.9f + Random.nextFloat() * 0.2f)
                val offsets = arrayOf(0 to 0, -1 to 1, 1 to 1, -2 to 2, 2 to 2)
                for ((ox, oy) in offsets) {
                    val ex = (leaderX + ox * 22f * d).coerceIn(pad, width - pad)
                    val ey = -24f * d - oy * 18f * d
                    enemies.add(createEnemy(0, ex, ey, sharedVx, vy, hpScale, d))
                }
            }
            2 -> {
                if (allowed.contains(10) && (!allowed.contains(1) || Random.nextFloat() < 0.35f)) {
                    groupSize = 1
                    val fromLeft = Random.nextBoolean()
                    val startX = if (fromLeft) -24f * d else width + 24f * d
                    val dir = if (fromLeft) 1f else -1f
                    val baseY = height * (0.14f + Random.nextFloat() * 0.14f)
                    enemies.add(createEnemy(10, startX, baseY, dir * 105f * d, 0f, hpScale, d, exitFree = true))
                } else {
                    groupSize = 4
                    val fromLeft = Random.nextBoolean()
                    val startX = if (fromLeft) -22f * d else width + 22f * d
                    val dir = if (fromLeft) 1f else -1f
                    val baseY = height * (0.05f + Random.nextFloat() * 0.20f)
                    val vx = dir * 95f * d * (0.88f + Random.nextFloat() * 0.24f)
                    val vy = 25f * d
                    for (k in 0 until 4) {
                        val ex = startX - dir * k * 30f * d
                        val ey = baseY + k * 10f * d
                        enemies.add(createEnemy(1, ex, ey, vx, vy, hpScale, d, exitFree = true))
                    }
                }
            }
            3 -> {
                groupSize = 2
                val baseX = (pad * 2f) + Random.nextFloat() * (width - pad * 4f).coerceAtLeast(1f)
                for (side in floatArrayOf(-26f, 26f)) {
                    val ex = (baseX + side * d).coerceIn(pad, width - pad)
                    val vy = 125f * d * (0.85f + Random.nextFloat() * 0.30f)
                    enemies.add(createEnemy(4, ex, -24f * d, 0f, vy, hpScale, d))
                }
            }
            4 -> {
                groupSize = 3
                val baseX = (pad * 2f) + Random.nextFloat() * (width - pad * 4f).coerceAtLeast(1f)
                for (k in -1..1) {
                    val ex = (baseX + k * 34f * d).coerceIn(pad, width - pad)
                    enemies.add(createEnemy(7, ex, -24f * d - abs(k) * 16f * d, 0f, 150f * d, hpScale, d))
                }
            }
            5 -> {
                groupSize = 1
                val heavies = listOf(5, 6, 9).filter { allowed.contains(it) }
                val k = heavies[Random.nextInt(heavies.size)]
                val ex = pad + Random.nextFloat() * (width - pad * 2f).coerceAtLeast(1f)
                val vy = when (k) {
                    6 -> 68f * d
                    9 -> 82f * d
                    else -> 90f * d
                }
                enemies.add(createEnemy(k, ex, -28f * d, 0f, vy, hpScale, d))
            }
            else -> {
                groupSize = 1
                val kind = if (mode == GameMode.STAGE) {
                    pickAllowedKind(allowed)
                } else {
                    val heavyBoost = if (wave >= 8) 0.06f else 0f
                    val kindRoll = Random.nextFloat()
                    when {
                        wave >= 4 && kindRoll < 0.09f + heavyBoost -> 5
                        wave >= 3 && kindRoll < 0.18f + heavyBoost * 1.5f -> 9
                        wave >= 3 && kindRoll < 0.27f + heavyBoost * 2.0f -> 10
                        wave >= 2 && kindRoll < 0.37f + heavyBoost * 2.2f -> 6
                        wave >= 2 && kindRoll < 0.48f + heavyBoost * 2.2f -> 7
                        wave >= 2 && kindRoll < 0.58f -> 4
                        kindRoll < 0.68f -> 8
                        kindRoll < 0.80f -> 2
                        kindRoll < 0.90f -> 1
                        else -> 0
                    }
                }
                val ex = pad + Random.nextFloat() * (width - pad * 2f).coerceAtLeast(1f)
                val jitter = 0.85f + Random.nextFloat() * 0.30f
                val baseVy = when (kind) {
                    10 -> 0f
                    9 -> 82f + diff * 12f
                    8 -> 105f + diff * 18f
                    7 -> 150f + diff * 25f
                    6 -> 68f + diff * 12f
                    5 -> 88f + diff * 14f
                    4 -> 125f + diff * 22f
                    2 -> 76f + diff * 16f
                    1 -> 108f + diff * 26f
                    else -> 135f + diff * 34f
                }
                if (kind == 10) {
                    val fromLeft = Random.nextBoolean()
                    val sx = if (fromLeft) -24f * d else width + 24f * d
                    val dir = if (fromLeft) 1f else -1f
                    enemies.add(createEnemy(10, sx, height * (0.14f + Random.nextFloat() * 0.14f), dir * 105f * d, 0f, hpScale, d, exitFree = true))
                } else {
                    val initVx = if (kind == 0) (Random.nextFloat() * 80f - 40f) * d else 0f
                    enemies.add(createEnemy(kind, ex, -24f * d, initVx, baseVy * d * jitter, hpScale, d))
                }
            }
        }
        spawnCooldown = baseCooldown + if (groupSize > 1) 0.22f * groupSize else 0f
    }

    private fun registerKillCombo(x: Float, y: Float, basePts: Int, warningColor: Color) {
        combo++
        comboTimer = 2.4f
        if (combo > bestCombo) bestCombo = combo
        val mult = (1f + minOf(combo, 40) * 0.025f) * difficulty.scoreMul
        score += (basePts * mult).roundToInt()
        if (combo == 10 || combo == 25 || combo == 50) {
            addFloat(x, y - 28f * density, "连击 $combo!", warningColor, isLarge = true)
            skillCharge = (skillCharge + 8f * stats.ultChargeMul).coerceAtMost(100f)
            if (combo == 25) sayPilot("combo25")
        }
    }

    private fun applyDamageToPlayer(rawDamage: Int, dangerColor: Color, onHit: () -> Unit, onGameOver: () -> Unit) {
        if (invulnTimer > 0f) return
        val mitigated = (rawDamage - stats.defense).coerceAtLeast(5)
        shieldDelayTimer = if (stats.shieldRegenRate >= 10f) 2.0f else 3.2f
        invulnTimer = 0.75f
        combo = 0
        comboTimer = 0f
        triggerShake(7.5f, 0.25f)

        var rem = mitigated
        if (shield > 0f) {
            val absorbed = minOf(shield, rem.toFloat())
            shield -= absorbed
            rem = (rem - absorbed).roundToInt().coerceAtLeast(0)
        }
        if (rem > 0) {
            hp = (hp - rem).coerceAtLeast(0)
            addFloat(playerX, playerY - 24f * density, "-$rem", dangerColor, isLarge = true)
        } else {
            addFloat(playerX, playerY - 24f * density, "护盾抵挡", Color(0xFF38BDF8))
        }
        spawnBurst(playerX, playerY, dangerColor, 10)
        if (hp > 0 && hp < maxHp * 0.3f && !pilotLowHpQuoted) {
            pilotLowHpQuoted = true
            sayPilot("lowhp")
        }
        if (hp <= 0) {
            sfx?.invoke(GwSfx.GAME_OVER)
            onGameOver()
        } else {
            sfx?.invoke(GwSfx.PLAYER_HURT)
            onHit()
        }
    }

    fun step(
        dt: Float,
        accentColor: Color,
        mintColor: Color,
        warningColor: Color,
        dangerColor: Color,
        onEnemyDestroyed: () -> Unit,
        onBossDefeated: (bossId: String?, rewardCoins: Int) -> Unit,
        onStageCleared: (stars: Int, rewardCoins: Int) -> Unit,
        onDropCaught: () -> Unit,
        onBossWarning: () -> Unit,
        onPlayerHit: () -> Unit,
        onRequestEndlessBuff: (List<EndlessBuffDef>) -> Unit,
        onEndlessWaveMilestone: (Int) -> Unit,
        onGameOver: () -> Unit
    ) {
        if (width <= 0f || height <= 0f) return
        val d = density
        elapsed += dt

        if (coopIsClient) {
            val latestBin = pendingBinarySnap.getAndSet(null)
            if (latestBin != null) {
                applyLanBinarySnapshot(latestBin)
            }
            lanClientSnapAge += dt
            if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)

            for (i in stars.indices) {
                val s = stars[i]
                s.y += s.speed * dt
                if (s.y > height) {
                    s.y = -s.sizePx
                    s.x = Random.nextFloat() * width
                }
            }
            if (p2Active && hasP2ClientTarget) {
                p2InterpTimer += dt
                val frac = (p2InterpTimer / lanClientSnapInterval.coerceAtLeast(0.016f)).coerceIn(0f, 1f)
                p2X = p2PrevClientX + (p2TargetClientX - p2PrevClientX) * frac
                p2Y = p2PrevClientY + (p2TargetClientY - p2PrevClientY) * frac
            }
            if (lanClientSnapAge <= 0.14f) {
                for (i in enemies.indices) {
                    val e = enemies[i]
                    e.x += e.vx * dt + (e.targetSnapX - e.x) * (16f * dt).coerceIn(0f, 1f)
                    e.y += e.vy * dt + (e.targetSnapY - e.y) * (16f * dt).coerceIn(0f, 1f)
                    e.targetSnapX += e.vx * dt
                    e.targetSnapY += e.vy * dt
                    if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - dt).coerceAtLeast(0f)
                }
                for (i in bullets.indices) {
                    val b = bullets[i]
                    b.age += dt
                    b.x += b.vx * dt
                    b.y += b.vy * dt
                }
                for (i in enemyBullets.indices) {
                    val eb = enemyBullets[i]
                    eb.age += dt
                    if (eb.delay <= 0f) {
                        eb.x += eb.vx * dt
                        eb.y += eb.vy * dt
                    }
                }
                for (i in drops.indices) {
                    drops[i].y += drops[i].vy * dt
                }
            }

            // Client-authoritative local hit check against visible enemy bullets (zero phantom deaths)
            if (hp > 0 && invulnTimer <= 0f) {
                val clientHitR = 10f * d * stats.hitboxScale
                var ebi = enemyBullets.size - 1
                while (ebi >= 0) {
                    val eb = enemyBullets[ebi]
                    if (eb.delay <= 0f && hypot(eb.x - playerX, eb.y - playerY) < (clientHitR + eb.radiusPx)) {
                        val dmg = eb.dmg
                        enemyBullets.removeAt(ebi)
                        invulnTimer = 0.85f
                        triggerShake(6.5f, 0.22f)
                        spawnBurst(playerX, playerY, dangerColor, 8)
                        addFloat(playerX, playerY - 24f * d, "-$dmg", dangerColor, isLarge = true)
                        sfx?.invoke(GwSfx.PLAYER_HURT)
                        pendingClientOutgoingHits.offer(dmg)
                        onPlayerHit()
                        break
                    }
                    ebi--
                }
            }

            if (warningTimer > 0f) {
                warningTimer = (warningTimer - dt).coerceAtLeast(0f)
                if (warningTimer <= 0f) warningBanner = null
            }
            if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
            stepVisualParticles(dt)
            return
        }

        if (coopActive && warningBanner != lastSentWarningBanner) {
            lastSentWarningBanner = warningBanner
            val wb = warningBanner
            if (wb != null) pendingHostWarnings.offer(wb)
        }

        val endlessDmgScale = if (mode == GameMode.ENDLESS) (1f + (wave - 1) * 0.09f) else 1f
        val worldDmgMul = (if (mode == GameMode.STAGE && currentWorld == 2) 1.35f else 1.0f) * difficulty.dmgMul * endlessDmgScale
        val worldBulletSpdMul = (if (mode == GameMode.STAGE && currentWorld == 2) 1.15f else 1.0f) * difficulty.spdMul
        val waveSpdBonus = if (mode == GameMode.ENDLESS) ((wave - 1) * 0.032f).coerceAtMost(0.85f) else minOf(wave, 10) * 0.025f
        val bulletSpeedScale = (1f + waveSpdBonus) * worldBulletSpdMul * stats.bulletSlowMul * endlessBuffs.bulletSlowMul
        val endlessFireRateMul = if (mode == GameMode.ENDLESS) (1f + (wave - 1) * 0.045f).coerceAtMost(2.5f) else 1f

        if (bossActive) {
            bossSupplyTimer -= dt
            if (bossSupplyTimer <= 0f) {
                bossSupplyTimer = 28f
                val boss = enemies.firstOrNull { it.kind == 3 }
                if (boss != null) {
                    val dropKind = if (hp < maxHp * 0.78f) DropKind.HEAL else DropKind.OVERDRIVE
                    val dropVal = if (dropKind == DropKind.HEAL) 28 else 1
                    drops.add(CombatDrop(boss.x, boss.y + 18f * d, (Random.nextFloat() - 0.5f) * 32f * d, 92f * d, dropKind, dropVal))
                }
            }
        }
        bossMagicCircleAngle += dt * 0.85f
        if (shakeTimer > 0f) shakeTimer = (shakeTimer - dt).coerceAtLeast(0f)
        if (timeReverseFlashTimer > 0f) timeReverseFlashTimer = (timeReverseFlashTimer - dt).coerceAtLeast(0f)
        if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        if (burstTimer > 0f) burstTimer = (burstTimer - dt).coerceAtLeast(0f)
        if (overdriveTimer > 0f) overdriveTimer = (overdriveTimer - dt).coerceAtLeast(0f)
        if (bossDashCooldown > 0f) bossDashCooldown = (bossDashCooldown - dt).coerceAtLeast(0f)
        if (pilotLineCooldown > 0f) pilotLineCooldown = (pilotLineCooldown - dt).coerceAtLeast(0f)
        if (pilotLineTimer > 0f) {
            pilotLineTimer = (pilotLineTimer - dt).coerceAtLeast(0f)
            if (pilotLineTimer <= 0f) pilotLine = null
        }
        if (bossLineTimer > 0f) {
            bossLineTimer = (bossLineTimer - dt).coerceAtLeast(0f)
            if (bossLineTimer <= 0f) bossLine = null
        }
        if (combo > 0) {
            comboTimer -= dt
            if (comboTimer <= 0f) {
                combo = 0
                comboTimer = 0f
            }
        }
        if (warningTimer > 0f) {
            warningTimer = (warningTimer - dt).coerceAtLeast(0f)
            if (warningTimer <= 0f) warningBanner = null
        }

        val globalBulletMul = when {
            timeSlowTimer > 0f -> {
                timeSlowTimer = (timeSlowTimer - dt).coerceAtLeast(0f)
                if (timeSlowTimer <= 0f) timeFastTimer = 1.0f
                0.3f
            }
            timeFastTimer > 0f -> {
                timeFastTimer = (timeFastTimer - dt).coerceAtLeast(0f)
                1.4f
            }
            else -> 1f
        }

        if (maxShield > 0 && shield < maxShield) {
            if (shieldDelayTimer > 0f) {
                shieldDelayTimer = (shieldDelayTimer - dt).coerceAtLeast(0f)
            } else {
                val regen = stats.shieldRegenRate + endlessBuffs.shieldRegenBonus
                shield = (shield + regen * dt).coerceAtMost(maxShield.toFloat())
            }
        }

        for (i in stars.indices) {
            val s = stars[i]
            s.y += s.speed * dt
            if (s.y > height) {
                s.y = -s.sizePx
                s.x = Random.nextFloat() * width
            }
        }

        if (hp > 0) {
            val effectiveInterval = ((if (burstTimer > 0f) stats.fireInterval * 0.62f else stats.fireInterval) / endlessBuffs.fireRateMul).coerceAtLeast(0.06f)
            fireCooldown -= dt
            if (fireCooldown <= 0f) {
                fireCooldown = effectiveInterval
                fireShipNormal(d)
                sfx?.invoke(GwSfx.SHOOT)
            }
            specialCooldown -= dt
            if (specialCooldown <= 0f) {
                specialCooldown = stats.specialCooldown
                fireShipSpecial(d)
            }
        }

        if (coopActive && p2Active) {
            if (!coopIsClient && p2HasNetworkTarget) {
                val hf = (55f * dt).coerceIn(0f, 1f)
                val tx = (p2TargetNormX * width).coerceIn(20f * d, (width - 20f * d).coerceAtLeast(20f * d))
                val ty = (p2TargetNormY * height).coerceIn(50f * d, (height - 96f * d).coerceAtLeast(50f * d))
                p2X += (tx - p2X) * hf
                p2Y += (ty - p2Y) * hf
            }
            while (true) {
                val remoteDmg = pendingRemoteP2Hits.poll() ?: break
                applyDamageToP2(remoteDmg, dangerColor, onPlayerHit, onGameOver)
                if (hp <= 0 && p2Hp <= 0) return
            }
            if (p2Hp > 0) {
                stepP2Companion(dt, d, accentColor, warningColor)
            }
        }

        // Orbiting drones & companion skills
        droneTimer += dt
        if (stats.shipId in setOf("goziwar", "neko", "kingair", "ufo", "seraph", "zheng", "kagero", "full", "zhizixing")) {
            val droneTimerMax = if (stats.shipId == "zhizixing") 0.36f else 0.65f
            if (droneTimer >= droneTimerMax) {
                droneTimer = 0f
                val dmgScale = when (stats.shipId) {
                    "zhizixing" -> 0.72f
                    "seraph" -> 0.38f
                    else -> 0.55f
                }
                val (dDmg, dCrit) = rollPlayerDmg(dmgScale)
                val sideCount = when (stats.shipId) {
                    "zhizixing" -> 4
                    "kingair", "ufo", "full" -> 3
                    else -> 2
                }
                for (k in 0 until sideCount) {
                    val ang = elapsed * (if (stats.shipId == "zhizixing") 3.4f else 2.6f) + k * (6.28318f / sideCount)
                    val rx = if (stats.shipId == "zhizixing") 42f else 34f
                    val ry = if (stats.shipId == "zhizixing") 22f else 18f
                    val ox = cos(ang) * rx * d
                    val oy = sin(ang) * ry * d
                    val dShot = when (stats.shipId) {
                        "goziwar" -> PlayerShot.FLAME_DART
                        "neko" -> PlayerShot.PAW_BLUE
                        "kingair" -> PlayerShot.GOLD_NEEDLE
                        "seraph" -> PlayerShot.SERAPH_FEATHER
                        "zheng" -> PlayerShot.ZHENG_RAIL
                        "kagero" -> PlayerShot.KAGERO_KUNAI
                        "full" -> PlayerShot.FULL_CANNON
                        "zhizixing" -> PlayerShot.RAT_HYPER_RAIL
                        else -> PlayerShot.UFO_ORB
                    }
                    bullets.add(
                        PlayerBullet(
                            playerX + ox, playerY + oy, 0f, -660f * d, dDmg, dCrit,
                            if (stats.shipId == "zhizixing") 3 else 1,
                            stats.shipId == "zhizixing",
                            dShot,
                            radiusScale = if (stats.shipId == "zhizixing") 1.0f else 0.85f,
                            chainLightning = when (stats.shipId) {
                                "zhizixing" -> 2 + endlessBuffs.extraChainJumps
                                "goziwar", "zheng" -> 1 + endlessBuffs.extraChainJumps
                                else -> endlessBuffs.extraChainJumps
                            }
                        )
                    )
                }
            }
        }

        // 老张一号: summon 2 companion ships every 10s
        if (stats.shipId == "laozhang") {
            allySummonTimer -= dt
            if (allySummonTimer <= 0f) {
                allySummonTimer = 10.0f
                summonLaozhangAllies(2, 5.5f)
            }
        }
        var wi = wingmen.size - 1
        while (wi >= 0) {
            val w = wingmen[wi]
            w.life -= dt
            w.fireCooldown -= dt
            if (w.fireCooldown <= 0f) {
                w.fireCooldown = 0.24f
                val wx = playerX + w.sideOffsetDp * d
                val wy = playerY + w.yOffsetDp * d
                val (wd, wc) = rollPlayerDmg(0.70f)
                bullets.add(PlayerBullet(wx, wy - 16f * d, 0f, -620f * d, wd, wc, 1, false, w.shot, radiusScale = 0.90f))
            }
            if (w.life <= 0f) wingmen.removeAt(wi)
            wi--
        }

        // Spawning & Stage Progression
        if (mode == GameMode.ENDLESS) {
            val isBossWave = (wave % 4 == 0)
            if (!isBossWave) {
                if (lullTimer > 0f) {
                    lullTimer = (lullTimer - dt).coerceAtLeast(0f)
                } else {
                    pushTimer -= dt
                    if (pushTimer <= 0f) {
                        lullTimer = 0.85f + Random.nextFloat() * 0.85f
                        pushTimer = 5.5f + Random.nextFloat() * 4f
                    }
                }
                if (lullTimer <= 0f) {
                    spawnCooldown -= dt
                    if (spawnCooldown <= 0f) spawnNonBossWave(d)
                }
            } else if (!bossActive && enemies.none { it.kind == 3 }) {
                val bossIdx = ((wave / 4 - 1).coerceAtLeast(0)) % ENDLESS_BOSS_ORDER.size
                val endlessBossId = if (wave % 20 == 0) "dreadnought" else ENDLESS_BOSS_ORDER[bossIdx]
                val endlessTier = ((wave / (4 * ENDLESS_BOSS_ORDER.size)) + 1).coerceAtLeast(1)
                if (endlessBossId == "xunmeng") {
                    spawnXunmengBoss()
                } else {
                    spawnImageBoss(endlessBossId, endlessTier)
                }
                triggerShake(5.0f, 0.38f)
                sfx?.invoke(GwSfx.BOSS_WARN)
                onBossWarning()
            }
        } else {
            val st = currentStage
            if (!stageWavesDone) {
                if (lullTimer > 0f) {
                    lullTimer = (lullTimer - dt).coerceAtLeast(0f)
                } else {
                    pushTimer -= dt
                    if (pushTimer <= 0f) {
                        lullTimer = 0.85f + Random.nextFloat() * 0.85f
                        pushTimer = 5.5f + Random.nextFloat() * 4f
                    }
                }
                if (lullTimer <= 0f) {
                    spawnCooldown -= dt
                    if (spawnCooldown <= 0f) spawnNonBossWave(d)
                }
            } else if (st?.bossId != null && !stageBossSpawned && !bossActive && enemies.none { it.kind == 3 }) {
                stageBossSpawned = true
                spawnImageBoss(st.bossId)
                triggerShake(5.0f, 0.40f)
                sfx?.invoke(GwSfx.BOSS_WARN)
                onBossWarning()
            } else if (st?.bossId == null && !stageClearTriggered && enemies.isEmpty()) {
                stageClearTriggered = true
                val ratio = hp.toFloat() / maxHp.coerceAtLeast(1).toFloat()
                val starsEarned = when {
                    ratio >= 0.70f -> 3
                    ratio >= 0.35f -> 2
                    else -> 1
                }
                val reward = ((st?.rewardCoins ?: 40) * difficulty.coinMul).roundToInt()
                sfx?.invoke(GwSfx.STAGE_CLEAR)
                onStageCleared(starsEarned, reward)
                return
            }
        }

        // Update UltEffects
        var ui = ultEffects.size - 1
        while (ui >= 0) {
            val u = ultEffects[ui]
            u.life -= dt
            when (u.kind) {
                UltEffectKind.VORTEX, UltEffectKind.BLACK_HOLE -> {
                    if (u.kind == UltEffectKind.VORTEX) {
                        u.x = playerX
                        u.y = playerY
                    }
                    val vr = if (u.kind == UltEffectKind.BLACK_HOLE) 145f * d else 125f * d
                    var ebIdx = enemyBullets.size - 1
                    while (ebIdx >= 0) {
                        val eb = enemyBullets[ebIdx]
                        if (hypot(eb.x - u.x, eb.y - u.y) <= vr) {
                            spawnBurst(eb.x, eb.y, if (u.kind == UltEffectKind.BLACK_HOLE) Color(0xFFC084FC) else Color(0xFF38BDF8), 2)
                            enemyBullets.removeAt(ebIdx)
                        }
                        ebIdx--
                    }
                    for (e in enemies) {
                        if (e.kind != 3) {
                            val dx = u.x - e.x
                            val dy = u.y - e.y
                            val dist = hypot(dx, dy).coerceAtLeast(1f)
                            if (dist < vr * 1.4f) {
                                val pull = (if (u.kind == UltEffectKind.BLACK_HOLE) 115f else 65f) * d * dt
                                e.x += (dx / dist) * pull
                                e.y += (dy / dist) * pull
                            }
                        }
                    }
                    u.tickTimer -= dt
                    if (u.tickTimer <= 0f) {
                        u.tickTimer = 0.22f
                        for (e in enemies) {
                            if (e.invulnBossTimer > 0f) continue
                            if (hypot(e.x - u.x, e.y - u.y) <= vr + 24f * d) {
                                if (e.kind == 3) applyDamageToBoss(e, u.dmg) else e.hp -= u.dmg
                                e.hitFlash = 0.06f
                            }
                        }
                    }
                }
                UltEffectKind.BEAM, UltEffectKind.SERAPH_WINGS, UltEffectKind.FULL_BARRAGE -> {
                    u.x = playerX
                    u.y = playerY
                    u.tickTimer -= dt
                    if (u.tickTimer <= 0f) {
                        u.tickTimer = if (u.kind == UltEffectKind.FULL_BARRAGE) 0.16f else 0.18f
                        val halfW = when (u.kind) {
                            UltEffectKind.FULL_BARRAGE -> 105f * d
                            UltEffectKind.SERAPH_WINGS -> 86f * d
                            else -> 42f * d
                        }
                        for (e in enemies) {
                            if (e.invulnBossTimer > 0f) continue
                            if (abs(e.x - u.x) < halfW && e.y < u.y) {
                                if (e.kind == 3) applyDamageToBoss(e, u.dmg) else e.hp -= u.dmg
                                e.hitFlash = 0.06f
                            }
                        }
                    }
                }
                UltEffectKind.EMP_STORM -> {
                    u.tickTimer -= dt
                    if (u.tickTimer <= 0f) {
                        u.tickTimer = 0.24f
                        val active = enemies.filter { it.invulnBossTimer <= 0f }
                        if (active.isNotEmpty()) {
                            val tgt = active[Random.nextInt(active.size)]
                            if (tgt.kind == 3) applyDamageToBoss(tgt, u.dmg) else tgt.hp -= u.dmg
                            tgt.hitFlash = 0.10f
                            lightningArcs.add(
                                LightningArc(
                                    points = listOf(playerX to playerY - 20f * d, ((playerX + tgt.x) * 0.5f + (Random.nextFloat() - 0.5f) * 38f * d) to ((playerY + tgt.y) * 0.5f), tgt.x to tgt.y),
                                    life = 0.18f, maxLife = 0.18f, color = Color(0xFFF472B6)
                                )
                            )
                            shockwaves.add(ShockwaveRing(tgt.x, tgt.y, 4f * d, 32f * d, 0.25f, 0.25f, Color(0xFF22D3EE)))
                        }
                    }
                }
                UltEffectKind.PAW_DOMAIN, UltEffectKind.PRISM_MATRIX, UltEffectKind.ZHENG_ORBITAL_STRIKE -> {
                    u.tickTimer -= dt
                    if (u.tickTimer <= 0f) {
                        u.tickTimer = if (u.kind == UltEffectKind.ZHENG_ORBITAL_STRIKE) 0.16f else 0.32f
                        for (e in enemies) {
                            if (e.invulnBossTimer > 0f) continue
                            if (e.kind == 3) applyDamageToBoss(e, u.dmg) else e.hp -= u.dmg
                            e.hitFlash = 0.08f
                        }
                    }
                }
                UltEffectKind.KAGERO_MIRAGE -> {
                    u.x = playerX
                    u.y = playerY
                    u.tickTimer -= dt
                    if (u.tickTimer <= 0f) {
                        u.tickTimer = 0.20f
                        for (e in enemies) {
                            if (e.invulnBossTimer > 0f) continue
                            if (e.kind == 3) applyDamageToBoss(e, (u.dmg * 0.85f).roundToInt().coerceAtLeast(1)) else e.hp -= u.dmg
                            e.hitFlash = 0.08f
                        }
                        val angBase = elapsed * 5f
                        for (s in 0 until 4) {
                            val ang = angBase + s * 1.5708f
                            bullets.add(PlayerBullet(playerX, playerY, cos(ang) * 520f * d, sin(ang) * 520f * d, (u.dmg * 0.65f).roundToInt().coerceAtLeast(1), false, 2, false, PlayerShot.KAGERO_FLAME))
                        }
                        shockwaves.add(ShockwaveRing(playerX, playerY, 8f * d, 86f * d, 0.30f, 0.30f, Color(0xFFF97316)))
                    }
                }
                UltEffectKind.RAT_HYPER_NOVA -> {
                    var ebIdx = enemyBullets.size - 1
                    while (ebIdx >= 0) {
                        val eb = enemyBullets[ebIdx]
                        spawnBurst(eb.x, eb.y, Color(0xFFFACC15), 1)
                        enemyBullets.removeAt(ebIdx)
                        ebIdx--
                    }
                    u.tickTimer -= dt
                    if (u.tickTimer <= 0f) {
                        u.tickTimer = 0.14f
                        for (e in enemies) {
                            if (e.invulnBossTimer > 0f) continue
                            val nDmg = (u.dmg * 0.45f).roundToInt().coerceAtLeast(1)
                            if (e.kind == 3) applyDamageToBoss(e, nDmg) else e.hp -= nDmg
                            e.hitFlash = 0.09f
                        }
                        val active = enemies.filter { it.invulnBossTimer <= 0f }
                        if (active.isNotEmpty()) {
                            val tgt = active[Random.nextInt(active.size)]
                            lightningArcs.add(
                                LightningArc(
                                    points = listOf(playerX to playerY - 18f * d, ((playerX + tgt.x) * 0.5f + (Random.nextFloat() - 0.5f) * 44f * d) to ((playerY + tgt.y) * 0.5f), tgt.x to tgt.y),
                                    life = 0.18f, maxLife = 0.18f, color = Color(0xFFE879F9)
                                )
                            )
                        }
                    }
                }
                else -> {}
            }
            if (u.life <= 0f) ultEffects.removeAt(ui)
            ui--
        }

        // Player Bullets
        var bi = bullets.size - 1
        while (bi >= 0) {
            val b = bullets[bi]
            b.age += dt
            if (b.homing && enemies.isNotEmpty()) {
                var bestEnemy: CombatEnemy? = null
                var bestDist = Float.MAX_VALUE
                for (ei in enemies.indices) {
                    val cand = enemies[ei]
                    if (b.hitIds.contains(cand.id)) continue
                    val dist = hypot(cand.x - b.x, cand.y - b.y)
                    if (dist < bestDist) {
                        bestDist = dist
                        bestEnemy = cand
                    }
                }
                if (bestEnemy != null && bestDist > 1f) {
                    val speed = hypot(b.vx, b.vy).coerceAtLeast(440f * d)
                    val tx = (bestEnemy.x - b.x) / bestDist * speed
                    val ty = (bestEnemy.y - b.y) / bestDist * speed
                    val turn = (6.0f * dt).coerceIn(0f, 1f)
                    b.vx += (tx - b.vx) * turn
                    b.vy += (ty - b.vy) * turn
                }
            }
            val waveDx = if (b.waveAmp != 0f) cos(b.age * 11f + b.wavePhase) * b.waveAmp * 2.8f else 0f
            b.x += (b.vx + waveDx) * dt
            b.y += b.vy * dt

            if (b.bounceLeft > 0) {
                if (b.x < 12f * d && b.vx < 0f) {
                    b.x = 12f * d
                    b.vx = -b.vx
                    b.bounceLeft--
                } else if (b.x > width - 12f * d && b.vx > 0f) {
                    b.x = width - 12f * d
                    b.vx = -b.vx
                    b.bounceLeft--
                }
                if (b.y < 16f * d && b.vy < 0f) {
                    b.y = 16f * d
                    b.vy = -b.vy
                    b.bounceLeft--
                }
            }

            if (bulletTrails.size < 110 && (b.isCrit || b.homing || b.kind == PlayerShot.EMP_RAIL_BANANA || b.kind == PlayerShot.PRISM_BEAM || b.kind == PlayerShot.VOID_ORB || b.kind == PlayerShot.SERAPH_FEATHER || b.kind == PlayerShot.ZHENG_RAIL || b.kind == PlayerShot.RAT_HYPER_RAIL || b.kind == PlayerShot.RAT_PLASMA_ORB || b.kind == PlayerShot.KAGERO_FLAME || b.kind == PlayerShot.FULL_BEAM)) {
                val tc = when (b.kind) {
                    PlayerShot.EMP_RAIL_BANANA, PlayerShot.PAW_HOMING, PlayerShot.PAW_BOOMERANG -> Color(0xFFF472B6)
                    PlayerShot.PRISM_BEAM, PlayerShot.ZHENG_RAIL, PlayerShot.ZHENG_BLADE -> Color(0xFF22D3EE)
                    PlayerShot.KAGERO_KUNAI, PlayerShot.KAGERO_FLAME -> Color(0xFFF97316)
                    PlayerShot.FULL_CANNON, PlayerShot.FULL_BEAM -> Color(0xFF10B981)
                    PlayerShot.VOID_ORB, PlayerShot.GHOST_FLAME, PlayerShot.UFO_ORB, PlayerShot.RAT_PLASMA_ORB -> Color(0xFFC084FC)
                    PlayerShot.RAT_HYPER_RAIL -> Color(0xFFE879F9)
                    PlayerShot.SERAPH_FEATHER, PlayerShot.GOLD_LANCE -> Color(0xFFFACC15)
                    else -> Color(0xFFFDE047)
                }
                bulletTrails.add(BulletTrail(b.x, b.y, 0.14f, 0.14f, tc, (if (b.isCrit) 3.4f else 2.5f) * d))
            }

            if (b.y < -280f * d || b.y > height + 60f * d || b.x < -60f * d || b.x > width + 60f * d) {
                bullets.removeAt(bi)
            }
            bi--
        }

        // Enemy Bullets
        val playerHitR = 11f * d * stats.hitboxScale
        var ebi = enemyBullets.size - 1
        while (ebi >= 0) {
            val eb = enemyBullets[ebi]
            if (eb.delay > 0f) {
                eb.delay = (eb.delay - dt).coerceAtLeast(0f)
                ebi--
                continue
            }
            val bMul = eb.speedMul * globalBulletMul
            eb.age += dt * bMul
            eb.vx += eb.ax * dt * bMul
            eb.vy += eb.ay * dt * bMul
            if (eb.reverseAtAge > 0f && eb.age >= eb.reverseAtAge) {
                eb.vx = -eb.vx * 1.15f
                eb.vy = -eb.vy * 1.15f
                eb.reverseAtAge = -1f
            }
            if (eb.homingTime > 0f) {
                val spd = hypot(eb.vx, eb.vy).coerceAtLeast(1f)
                val dx = playerX - eb.x
                val dy = playerY - eb.y
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                val desVx = dx / dist * spd
                val desVy = dy / dist * spd
                val turn = (eb.homingTurn * dt * bMul).coerceIn(0f, 1f)
                val nvx = eb.vx + (desVx - eb.vx) * turn
                val nvy = eb.vy + (desVy - eb.vy) * turn
                val nSpd = hypot(nvx, nvy).coerceAtLeast(1f)
                eb.vx = nvx / nSpd * spd
                eb.vy = nvy / nSpd * spd
                eb.homingTime = (eb.homingTime - dt * bMul).coerceAtLeast(0f)
            }
            eb.x += eb.vx * dt * bMul
            eb.y += eb.vy * dt * bMul

            if (eb.splitTimer >= 0f) {
                eb.splitTimer -= dt * bMul
                if (eb.splitTimer <= 0f) {
                    val shardSpd = eb.splitSpeedDp * d * bulletSpeedScale
                    val shardDmg = (eb.dmg * 0.55f).roundToInt().coerceAtLeast(1)
                    val cnt = eb.splitCount.coerceAtLeast(3)
                    for (k in 0 until cnt) {
                        val ang = k * (6.28318f / cnt) + 0.25f
                        pendingEnemyBullets.add(
                            EnemyBullet(eb.x, eb.y, cos(ang) * shardSpd, sin(ang) * shardSpd, shardDmg, 4.0f * d, eb.color, eb.splitStyle)
                        )
                    }
                    spawnBurst(eb.x, eb.y, eb.color, 5)
                    enemyBullets.removeAt(ebi)
                    ebi--
                    continue
                }
            }

            if (eb.y < -60f * d || eb.y > height + 60f * d || eb.x < -60f * d || eb.x > width + 60f * d) {
                enemyBullets.removeAt(ebi)
            } else if (hp > 0 && invulnTimer <= 0f && hypot(eb.x - playerX, eb.y - playerY) < (playerHitR + eb.radiusPx)) {
                val dmg = eb.dmg
                enemyBullets.removeAt(ebi)
                applyDamageToPlayer(dmg, dangerColor, onPlayerHit, onGameOver)
                if (hp <= 0 && (!coopActive || !p2Active || p2Hp <= 0)) return
            }
            ebi--
        }
        if (pendingEnemyBullets.isNotEmpty()) {
            enemyBullets.addAll(pendingEnemyBullets)
            pendingEnemyBullets.clear()
        }

        // Enemies & Bosses
        var bossPresentInList = false
        var ei = enemies.size - 1
        while (ei >= 0) {
            val e = enemies[ei]
            if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - dt).coerceAtLeast(0f)
            if (e.invulnBossTimer > 0f) e.invulnBossTimer = (e.invulnBossTimer - dt).coerceAtLeast(0f)

            var leftScreenUpward = false
            var kamikazeDetonated = false

            if (e.kind == 3) {
                bossPresentInList = true
                e.recentDmgTaken = (e.recentDmgTaken * (1f - 1.45f * dt).coerceAtLeast(0f)).coerceAtLeast(0f)
                val maxHpF = e.maxHp.coerceAtLeast(1).toFloat()
                val ex = (e.recentDmgTaken - maxHpF * 0.042f).coerceAtLeast(0f)
                val curDr = (ex / (ex + maxHpF * 0.065f)).coerceIn(0f, 0.85f)
                e.dynamicArmorRatio = curDr
                bossDamageReductionPct = (curDr * 100f).roundToInt()
                if (e.bossId == null) {
                    stepXunmengBoss(e, dt, d, bulletSpeedScale, warningColor, dangerColor)
                } else {
                    stepImageBoss(e, dt, d, bulletSpeedScale, worldDmgMul, warningColor, dangerColor)
                }
            } else {
                when (e.kind) {
                    0 -> {
                        e.y += e.vy * dt
                        e.x += e.vx * dt
                        e.stateTimer -= dt
                        if (e.stateTimer <= 0f) {
                            e.stateTimer = 0.6f + Random.nextFloat() * 0.6f
                            e.vx = (Random.nextFloat() * 80f - 40f) * d
                        }
                    }
                    1 -> {
                        e.y += e.vy * dt
                        e.x += e.vx * dt + sin(elapsed * e.freq + e.phaseSeed) * e.ampl * dt
                        if ((wave >= 2 || currentWorld >= 2 || difficulty != GameDifficulty.NORMAL) && e.y in (height * 0.10f)..(height * 0.55f)) {
                            e.fireTimer -= dt * difficulty.fireRateMul * endlessFireRateMul
                            if (e.fireTimer <= 0f) {
                                e.fireTimer = 2.3f + Random.nextFloat() * 0.8f
                                val ang = atan2((playerY - e.y).coerceAtLeast(15f * d), playerX - e.x)
                                val spd = 175f * d * bulletSpeedScale
                                val dmg = ((9 + wave) * worldDmgMul).roundToInt()
                                pendingEnemyBullets.add(
                                    EnemyBullet(e.x, e.y + 10f * d, cos(ang) * spd, sin(ang) * spd, dmg, 4.0f * d, warningColor, BulletStyle.ORB)
                                )
                            }
                        }
                    }
                    2 -> {
                        when (e.state) {
                            0 -> {
                                e.y += e.vy * dt
                                if (e.y >= e.targetY) {
                                    e.state = 1
                                    e.stateTimer = 2.0f + Random.nextFloat() * 1.0f
                                }
                            }
                            1 -> {
                                e.y += 18f * d * dt
                                e.stateTimer -= dt
                                if (e.stateTimer <= 0f) e.state = 2
                            }
                            else -> e.y += e.vy * dt
                        }
                        if (e.y in (height * 0.08f)..(height * 0.62f)) {
                            e.fireTimer -= dt * difficulty.fireRateMul * endlessFireRateMul
                            if (e.fireTimer <= 0f) {
                                e.fireTimer = 1.2f + Random.nextFloat() * 0.6f
                                val baseAng = atan2((playerY - e.y).coerceAtLeast(10f * d), playerX - e.x)
                                val spread = (Random.nextFloat() * 2f - 1f) * 0.12f
                                val spd = 205f * d * bulletSpeedScale
                                val dmg = ((12 + wave) * worldDmgMul).roundToInt()
                                val ang1 = baseAng + spread
                                pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 14f * d, cos(ang1) * spd, sin(ang1) * spd, dmg, 4.4f * d, warningColor, BulletStyle.PETAL))
                                if (Random.nextFloat() < 0.55f || difficulty != GameDifficulty.NORMAL) {
                                    for (delta in floatArrayOf(-0.15f, 0.15f)) {
                                        val ang2 = ang1 + delta
                                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 14f * d, cos(ang2) * spd, sin(ang2) * spd, dmg, 4.4f * d, warningColor, BulletStyle.PETAL))
                                    }
                                }
                            }
                        }
                    }
                    4 -> {
                        when (e.state) {
                            0 -> {
                                e.y += e.vy * dt
                                if (e.y >= e.targetY) {
                                    e.state = 1
                                    e.stateTimer = 0.35f
                                    e.targetX = e.x
                                }
                            }
                            1 -> {
                                e.stateTimer -= dt
                                e.x = e.targetX + sin(elapsed * 45f) * 3.5f * d
                                if (e.stateTimer <= 0f) {
                                    val lockX = playerX + (Random.nextFloat() * 60f - 30f) * d
                                    val dx = lockX - e.x
                                    val dy = (playerY - e.y).coerceAtLeast(30f * d)
                                    val dist = hypot(dx, dy).coerceAtLeast(1f)
                                    val spd = 330f * d
                                    e.vx = dx / dist * spd
                                    e.vy = dy / dist * spd
                                    e.state = 2
                                    e.stateTimer = 0.9f
                                }
                            }
                            2 -> {
                                e.x += e.vx * dt
                                e.y += e.vy * dt
                                e.stateTimer -= dt
                                if (e.stateTimer <= 0f) {
                                    e.state = 3
                                    e.exitFree = true
                                    e.vx = (if (e.x < playerX) -160f else 160f) * d
                                    e.vy = 190f * d
                                }
                            }
                            else -> {
                                e.x += e.vx * dt
                                e.y += e.vy * dt
                            }
                        }
                    }
                    5 -> {
                        when (e.state) {
                            0 -> {
                                e.y += e.vy * dt
                                if (e.y >= e.targetY) {
                                    e.state = 1
                                    e.patternStep = 0
                                }
                            }
                            1 -> {
                                val dx = playerX - e.x
                                e.x += dx.coerceIn(-60f * d, 60f * d) * 0.65f * dt
                                e.fireTimer -= dt * difficulty.fireRateMul * endlessFireRateMul
                                if (e.fireTimer <= 0f) {
                                    e.state = 2
                                    e.stateTimer = 0.38f
                                    e.targetX = playerX
                                    e.targetY = playerY
                                }
                            }
                            2 -> {
                                e.stateTimer -= dt
                                if (e.stateTimer <= 0f) {
                                    val dx = e.targetX - e.x
                                    val dy = e.targetY - e.y
                                    val dist = hypot(dx, dy).coerceAtLeast(1f)
                                    val nx = dx / dist
                                    val ny = dy / dist
                                    val spd = 315f * d * bulletSpeedScale
                                    val dmg = ((13 + wave) * worldDmgMul).roundToInt()
                                    for (s in 0 until 4) {
                                        val off = s * 14f * d
                                        pendingEnemyBullets.add(EnemyBullet(e.x + nx * off, e.y + ny * off, nx * spd, ny * spd, dmg, 4.4f * d, dangerColor, BulletStyle.NEEDLE))
                                    }
                                    e.patternStep++
                                    if (e.patternStep >= 3) {
                                        e.state = 3
                                        e.vy = -120f * d
                                        e.exitFree = true
                                    } else {
                                        e.state = 1
                                        e.fireTimer = 2.0f
                                    }
                                }
                            }
                            else -> {
                                e.y += e.vy * dt
                                if (e.y < -60f * d) leftScreenUpward = true
                            }
                        }
                    }
                    6 -> { // 护盾龟 Shield Carrier
                        when (e.state) {
                            0 -> {
                                e.y += e.vy * dt
                                if (e.y >= e.targetY) e.state = 1
                            }
                            else -> {
                                e.y += 22f * d * dt
                                e.fireTimer -= dt * difficulty.fireRateMul * endlessFireRateMul
                                if (e.fireTimer <= 0f) {
                                    e.fireTimer = 1.9f
                                    val baseAng = atan2((playerY - e.y).coerceAtLeast(20f * d), playerX - e.x)
                                    val spd = 165f * d * bulletSpeedScale
                                    val dmg = ((12 + wave) * worldDmgMul).roundToInt()
                                    for (delta in floatArrayOf(-0.22f, 0.22f)) {
                                        val a = baseAng + delta
                                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y + 14f * d, cos(a) * spd, sin(a) * spd, dmg, 5.4f * d, Color(0xFF38BDF8), BulletStyle.RING))
                                    }
                                }
                            }
                        }
                    }
                    7 -> { // 自爆蝠 Kamikaze Bat
                        val dx = playerX - e.x
                        val dy = playerY - e.y
                        val dist = hypot(dx, dy).coerceAtLeast(1f)
                        val spd = 215f * d
                        e.vx += ((dx / dist * spd) - e.vx) * (3.2f * dt).coerceIn(0f, 1f)
                        e.vy += ((dy / dist * spd) - e.vy) * (3.2f * dt).coerceIn(0f, 1f)
                        e.x += e.vx * dt
                        e.y += e.vy * dt
                        if (dist < 48f * d && e.y > height * 0.15f) {
                            kamikazeDetonated = true
                        }
                    }
                    8 -> { // 分裂史莱姆 Split Slime
                        e.y += e.vy * dt
                        e.x += sin(elapsed * e.freq + e.phaseSeed) * e.ampl * dt
                    }
                    9 -> { // 激光炮台 Beam Turret
                        when (e.state) {
                            0 -> {
                                e.y += e.vy * dt
                                if (e.y >= e.targetY) {
                                    e.state = 1
                                    e.patternStep = 0
                                }
                            }
                            1 -> {
                                e.fireTimer -= dt * difficulty.fireRateMul * endlessFireRateMul
                                if (e.fireTimer <= 0f) {
                                    e.state = 2
                                    e.stateTimer = 0.75f
                                    e.targetX = playerX
                                    e.targetY = playerY
                                }
                            }
                            2 -> {
                                e.stateTimer -= dt
                                if (e.stateTimer <= 0f) {
                                    val dx = e.targetX - e.x
                                    val dy = (e.targetY - e.y).coerceAtLeast(25f * d)
                                    val dist = hypot(dx, dy).coerceAtLeast(1f)
                                    val nx = dx / dist
                                    val ny = dy / dist
                                    val spd = 335f * d * bulletSpeedScale
                                    val dmg = ((13 + wave) * worldDmgMul).roundToInt()
                                    for (s in 0 until 5) {
                                        val off = s * 13f * d
                                        pendingEnemyBullets.add(EnemyBullet(e.x + nx * off, e.y + ny * off, nx * spd, ny * spd, dmg, 4.6f * d, Color(0xFFFACC15), BulletStyle.NEEDLE))
                                    }
                                    e.patternStep++
                                    if (e.patternStep >= 3) {
                                        e.state = 3
                                        e.vy = -110f * d
                                        e.exitFree = true
                                    } else {
                                        e.state = 1
                                        e.fireTimer = 1.85f
                                    }
                                }
                            }
                            else -> {
                                e.y += e.vy * dt
                                if (e.y < -60f * d) leftScreenUpward = true
                            }
                        }
                    }
                    10 -> { // 布雷机 Mine Layer
                        e.x += e.vx * dt
                        e.y += sin(elapsed * 2.4f + e.phaseSeed) * 20f * d * dt
                        e.fireTimer -= dt * difficulty.fireRateMul * endlessFireRateMul
                        if (e.fireTimer <= 0f && e.x in (24f * d)..(width - 24f * d)) {
                            e.fireTimer = 1.05f
                            val dmg = ((13 + wave) * worldDmgMul).roundToInt()
                            pendingEnemyBullets.add(
                                EnemyBullet(
                                    x = e.x, y = e.y + 10f * d,
                                    vx = 0f, vy = 32f * d,
                                    dmg = dmg, radiusPx = 7.5f * d, color = dangerColor,
                                    style = BulletStyle.RING, splitTimer = 1.6f, splitCount = 8,
                                    splitStyle = BulletStyle.ORB, splitSpeedDp = 155f
                                )
                            )
                        }
                    }
                }
                if (!e.exitFree) {
                    val boundPad = 20f * d
                    if (e.x < boundPad) e.x = boundPad
                    if (e.x > width - boundPad) e.x = width - boundPad
                }
            }

            val enemyR = when (e.kind) {
                10, 9 -> 19f * d
                8 -> 17f * d
                7 -> 15f * d
                6 -> 21f * d
                5 -> 19f * d
                4 -> 15f * d
                3 -> {
                    val bDef = if (e.bossId != null) WAR_BOSSES[e.bossId] else null
                    if (e.bossId == "dreadnought") 40f * d
                    else if (bDef != null) bDef.drawWidthDp * 0.32f * d
                    else 30f * d
                }
                2 -> 21f * d
                1 -> 17f * d
                else -> 14f * d
            }
            val enemyHalfW = if (e.kind == 3 && e.bossId == "dreadnought") width * 0.49f else enemyR
            val enemyHalfH = if (e.kind == 3 && e.bossId == "dreadnought") 36f * d else enemyR

            var dead = kamikazeDetonated
            if (!dead && e.invulnBossTimer <= 0f) {
                var bj = bullets.size - 1
                while (bj >= 0) {
                    val b = bullets[bj]
                    val bHalfW = if (b.hitWidthDp > 0f) b.hitWidthDp * d else 7f * d * b.radiusScale
                    val bHalfH = 9f * d * b.radiusScale
                    if (!b.hitIds.contains(e.id) &&
                        abs(b.x - e.x) < enemyHalfW + bHalfW &&
                        abs(b.y - e.y) < enemyHalfH + bHalfH
                    ) {
                        b.hitIds.add(e.id)
                        val effDmg = if (e.kind == 3) (b.dmg * endlessBuffs.bossDmgMul).roundToInt().coerceAtLeast(1) else b.dmg
                        // Shield Carrier frontal shield absorption
                        val hitFrontShield = e.kind == 6 && e.frontShieldHp > 0 && b.y > e.y - 6f * d
                        if (hitFrontShield && b.pierceLeft <= 1) {
                            e.frontShieldHp = (e.frontShieldHp - effDmg).coerceAtLeast(0)
                            e.hitFlash = 0.06f
                            sfx?.invoke(GwSfx.ENEMY_HIT)
                            addFloat(b.x, e.y - enemyHalfH * 0.55f, "盾-${effDmg}", Color(0xFF38BDF8))
                        } else {
                            if (hitFrontShield) {
                                e.frontShieldHp = (e.frontShieldHp - effDmg * 2).coerceAtLeast(0)
                            }
                            val dealtDmg = if (e.kind == 3) applyDamageToBoss(e, effDmg) else {
                                e.hp -= effDmg
                                effDmg
                            }
                            e.hitFlash = 0.08f
                            sfx?.invoke(GwSfx.ENEMY_HIT)
                            if (e.kind == 3) {
                                skillCharge = (skillCharge + 0.20f * stats.ultChargeMul * endlessBuffs.ultChargeMul).coerceAtMost(100f)
                                if (coopActive && p2Active) {
                                    p2SkillCharge = (p2SkillCharge + 0.20f * (p2Stats?.ultChargeMul ?: 1f)).coerceAtMost(100f)
                                }
                                if (stats.lifestealOnKill + endlessBuffs.lifestealAdd > 0) {
                                    bossHitCounter++
                                    if (bossHitCounter >= 28) {
                                        bossHitCounter = 0
                                        if (hp > 0 && hp < maxHp) {
                                            hp = (hp + 2).coerceAtMost(maxHp)
                                            spawnBurst(playerX, playerY, mintColor, 3)
                                        }
                                    }
                                }
                            }
                            if (stats.shipId == "seraph") {
                                seraphHitCounter++
                                if (seraphHitCounter >= 40) {
                                    seraphHitCounter = 0
                                    if (hp > 0 && hp < maxHp) hp = (hp + 1).coerceAtMost(maxHp)
                                }
                            }
                            if (b.isCrit) {
                                addFloat(b.x, e.y - enemyHalfH * 0.55f, "暴击-${dealtDmg}", warningColor, isLarge = true)
                            }
                            if (b.chainLightning > 0) {
                                triggerChainLightning(e, b.dmg, b.chainLightning, d)
                            }
                            if (b.refractOnHit) {
                                val rDmg = (b.dmg * 0.65f).roundToInt().coerceAtLeast(1)
                                for (ang in floatArrayOf(-2.05f, -1.09f)) {
                                    bullets.add(PlayerBullet(b.x, b.y, cos(ang) * 520f * d, sin(ang) * 520f * d, rDmg, b.isCrit, 1, false, PlayerShot.PRISM_BEAM, radiusScale = 0.85f).apply { hitIds.add(e.id) })
                                }
                                shockwaves.add(ShockwaveRing(b.x, b.y, 4f * d, 24f * d, 0.22f, 0.22f, Color(0xFF22D3EE)))
                            }
                            if (b.splitIntoMini) {
                                val mDmg = (b.dmg * 0.52f).roundToInt().coerceAtLeast(1)
                                val mShot = if (stats.shipId == "coffin") PlayerShot.CROSS else PlayerShot.DUCK_PELLET
                                val angs = if (stats.shipId == "coffin") floatArrayOf(-2.4f, -1.8f, -1.3f, -0.7f) else floatArrayOf(-2.1f, -1.04f)
                                for (ang in angs) {
                                    bullets.add(PlayerBullet(b.x, b.y, cos(ang) * 420f * d, sin(ang) * 420f * d, mDmg, false, 1, false, mShot, radiusScale = 0.82f).apply { hitIds.add(e.id) })
                                }
                            }
                            if (b.gravityPull) {
                                shockwaves.add(ShockwaveRing(b.x, b.y, 4f * d, 30f * d, 0.28f, 0.28f, Color(0xFFC084FC)))
                                for (other in enemies) {
                                    if (other.kind != 3 && other.id != e.id) {
                                        val dx = b.x - other.x
                                        val dy = b.y - other.y
                                        val dist = hypot(dx, dy).coerceAtLeast(1f)
                                        if (dist < 110f * d) {
                                            other.x += (dx / dist) * 14f * d
                                            other.y += (dy / dist) * 14f * d
                                        }
                                    }
                                }
                            }
                            if (b.kind == PlayerShot.PAW_HOMING) {
                                shockwaves.add(ShockwaveRing(b.x, b.y, 3f * d, 22f * d, 0.24f, 0.24f, Color(0xFFF472B6)))
                            }
                        }
                        if (b.splashRadiusDp > 0f) {
                            val sr = b.splashRadiusDp * d
                            val splashDmg = (b.dmg * 0.6f).roundToInt().coerceAtLeast(1)
                            shockwaves.add(ShockwaveRing(b.x, b.y, 6f * d, sr, 0.28f, 0.28f, Color(0xFF38BDF8)))
                            spawnBurst(b.x, b.y, Color(0xFF38BDF8), 8)
                            for (other in enemies) {
                                if (other.id != e.id && other.invulnBossTimer <= 0f && hypot(other.x - b.x, other.y - b.y) <= sr) {
                                    if (other.kind == 3) applyDamageToBoss(other, splashDmg) else other.hp -= splashDmg
                                    other.hitFlash = 0.06f
                                }
                            }
                        }
                        b.pierceLeft--
                        if (b.pierceLeft <= 0) bullets.removeAt(bj)
                        if (e.hp <= 0) {
                            dead = true
                            break
                        }
                    }
                    bj--
                }
            }

            if (!dead && e.hp <= 0) dead = true

            if (dead) {
                val pts = when (e.kind) {
                    10, 9 -> 50
                    8 -> 32
                    7 -> 28
                    6 -> 60
                    5 -> 55
                    4 -> 30
                    3 -> if (e.bossId != null) 800 * currentWorld else 500 * (wave / 3).coerceAtLeast(1)
                    2 -> 40
                    1 -> 22
                    else -> 12
                }
                registerKillCombo(e.x, e.y, pts, warningColor)
                val baseCharge = when (e.kind) {
                    10, 9, 6 -> 13f
                    8, 7, 4 -> 9f
                    5 -> 14f
                    3 -> 35f
                    2 -> 12f
                    1 -> 8f
                    else -> 6f
                }
                skillCharge = (skillCharge + baseCharge * stats.ultChargeMul * endlessBuffs.ultChargeMul).coerceAtMost(100f)
                val totalVamp = stats.lifestealOnKill + endlessBuffs.lifestealAdd
                if (totalVamp > 0 && hp < maxHp) {
                    hp = (hp + totalVamp).coerceAtMost(maxHp)
                }

                val popColor = e.tintOverride ?: when (e.kind) {
                    10, 9 -> warningColor
                    8 -> Color(0xFFA855F7)
                    7 -> dangerColor
                    6 -> Color(0xFF38BDF8)
                    5 -> dangerColor
                    4 -> Color(0xFFF472B6)
                    3 -> dangerColor
                    2 -> accentColor
                    1 -> warningColor
                    else -> mintColor
                }
                spawnBurst(e.x, e.y, popColor, if (e.kind == 3) 34 else 9)
                enemies.removeAt(ei)

                // Death triggers for special enemies & Hell difficulty revenge bullets
                if (e.kind == 7) { // 自爆蝠 6-way orb burst on death/detonation
                    val spd = 175f * d * bulletSpeedScale
                    val bDmg = ((12 + wave) * worldDmgMul).roundToInt()
                    for (k in 0 until 6) {
                        val a = k * (6.28318f / 6f)
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * spd, sin(a) * spd, bDmg, 4.4f * d, dangerColor, BulletStyle.ORB))
                    }
                } else if (e.kind == 8) { // 分裂史莱姆 spawns 2 purple mini-slimes
                    val hpScale = if (mode == GameMode.STAGE) 1f + (wave - 1) * 0.25f else 1f + (wave - 1) * 0.35f
                    for (side in floatArrayOf(-1f, 1f)) {
                        pendingEnemies.add(
                            createEnemy(0, (e.x + side * 14f * d).coerceIn(20f * d, width - 20f * d), e.y, side * 75f * d, 165f * d, hpScale * 0.7f, d, tintOverride = Color(0xFFA855F7))
                        )
                    }
                }
                if (difficulty.revengeBullets && e.kind in listOf(2, 5, 6, 7, 9, 10)) {
                    val baseAng = atan2(playerY - e.y, playerX - e.x)
                    val rSpd = 225f * d * bulletSpeedScale
                    val rDmg = ((10 + wave) * worldDmgMul).roundToInt()
                    for (delta in floatArrayOf(-0.14f, 0.14f)) {
                        val a = baseAng + delta
                        pendingEnemyBullets.add(EnemyBullet(e.x, e.y, cos(a) * rSpd, sin(a) * rSpd, rDmg, 4.0f * d, dangerColor, BulletStyle.ORB))
                    }
                }

                if (e.kind == 3) {
                    sfx?.invoke(GwSfx.EXPLODE_L)
                    triggerShake(9f, 0.45f)
                    if (hp > maxHp * 0.5f) pilotLowHpQuoted = false
                    bossActive = false
                    bossHp = 0
                    bossDamageReductionPct = 0
                    bossLine = null
                    bossLineTimer = 0f
                    bossPhaseTitle = ""
                    crimsonBackdropAlpha = 0f
                    timeSlowTimer = 0f
                    timeFastTimer = 0f
                    enemyBullets.clear()
                    pendingEnemyBullets.clear()
                    pendingEnemies.clear()
                    sayPilot("bossdown", ignoreCooldown = true)

                    if (mode == GameMode.ENDLESS) {
                        val tier = (wave / 4).coerceAtLeast(1)
                        val rewardCoins = (140 * tier * difficulty.coinMul).roundToInt()
                        val killedBossId = e.bossId
                        val killedBossName = WAR_BOSSES[killedBossId]?.name ?: "迅猛怪"
                        runCoins += rewardCoins
                        val healAmt = 40 + endlessBuffs.waveHealAdd
                        if (hp <= 0) hp = (maxHp * 0.45f).roundToInt().coerceAtLeast(1)
                        else hp = (hp + healAmt).coerceAtMost(maxHp)
                        if (coopActive && p2Active) {
                            p2Hp = if (p2Hp <= 0) (p2MaxHp * 0.45f).roundToInt().coerceAtLeast(1) else (p2Hp + healAmt).coerceAtMost(p2MaxHp)
                        }
                        addFloat(e.x, e.y, "+$rewardCoins 币", warningColor, isLarge = true)
                        warningBanner = "$killedBossName 已击破！ +$rewardCoins 币"
                        warningTimer = 2.4f
                        wave++
                        waveKills = 0
                        waveGoal = 10 + wave * 2
                        onEndlessWaveMilestone(wave)
                        onBossDefeated(killedBossId, rewardCoins)
                        if (wave >= nextEndlessBuffWave) {
                            nextEndlessBuffWave = wave + 3
                            onRequestEndlessBuff(ENDLESS_BUFF_POOL.shuffled().take(3))
                        }
                    } else {
                        val st = currentStage
                        val bDef = if (e.bossId != null) WAR_BOSSES[e.bossId] else null
                        val rewardCoins = ((st?.rewardCoins ?: 80) * difficulty.coinMul).roundToInt()
                        warningBanner = bDef?.defeatLine ?: "目标击破！"
                        warningTimer = 2.4f
                        onBossDefeated(e.bossId, rewardCoins)
                        if (!stageClearTriggered) {
                            stageClearTriggered = true
                            val ratio = hp.toFloat() / maxHp.coerceAtLeast(1).toFloat()
                            val starsEarned = when {
                                ratio >= 0.70f -> 3
                                ratio >= 0.35f -> 2
                                else -> 1
                            }
                            sfx?.invoke(GwSfx.STAGE_CLEAR)
                            onStageCleared(starsEarned, rewardCoins)
                            return
                        }
                    }
                } else {
                    sfx?.invoke(GwSfx.EXPLODE_S)
                    onEnemyDestroyed()
                    waveKills++
                    if (mode == GameMode.ENDLESS) {
                        val isBossWave = (wave % 4 == 0)
                        if (!isBossWave && waveKills >= waveGoal) {
                            wave++
                            waveKills = 0
                            waveGoal = 10 + wave * 2
                            if (endlessBuffs.waveHealAdd > 0 && hp > 0) {
                                hp = (hp + endlessBuffs.waveHealAdd).coerceAtMost(maxHp)
                            }
                            if (coopActive && p2Active) {
                                if (p2Hp <= 0) p2Hp = (p2MaxHp * 0.45f).roundToInt().coerceAtLeast(1)
                                else if (endlessBuffs.waveHealAdd > 0) p2Hp = (p2Hp + endlessBuffs.waveHealAdd).coerceAtMost(p2MaxHp)
                                if (hp <= 0) hp = (maxHp * 0.45f).roundToInt().coerceAtLeast(1)
                            }
                            onEndlessWaveMilestone(wave)
                            if (wave % 4 != 0) {
                                warningBanner = "第 $wave 波"
                                warningTimer = 1.4f
                            }
                            if (wave >= nextEndlessBuffWave) {
                                nextEndlessBuffWave = wave + 3
                                onRequestEndlessBuff(ENDLESS_BUFF_POOL.shuffled().take(3))
                            }
                        }
                    } else if (!stageWavesDone) {
                        val totalW = currentStage?.waves ?: 1
                        if (waveKills >= waveGoal) {
                            if (wave < totalW) {
                                wave++
                                waveKills = 0
                                waveGoal = 12 + 3 * (wave - 1)
                                warningBanner = "第 $wave / $totalW 波"
                                warningTimer = 1.4f
                            } else {
                                stageWavesDone = true
                            }
                        }
                    }
                    val r = Random.nextFloat()
                    when {
                        r < 0.08f -> drops.add(CombatDrop(e.x, e.y, 0f, 105f * d, DropKind.HEAL, 24))
                        r < 0.14f -> drops.add(CombatDrop(e.x, e.y, 0f, 110f * d, DropKind.OVERDRIVE, 1))
                        r < 0.56f -> {
                            val coinAmt = when (e.kind) {
                                10, 9, 6 -> 14
                                5 -> 15
                                8, 7, 4 -> 8
                                2 -> 12
                                1 -> 7
                                else -> 4
                            }
                            drops.add(CombatDrop(e.x, e.y, 0f, 115f * d, DropKind.COIN, coinAmt))
                        }
                    }
                }
            } else {
                val outOfBounds = e.kind != 3 && (
                    e.y > height + 36f * d ||
                        e.x < -50f * d ||
                        e.x > width + 50f * d ||
                        leftScreenUpward
                    )
                if (outOfBounds) {
                    enemies.removeAt(ei)
                } else if (hp > 0 && invulnTimer <= 0f &&
                    abs(e.x - playerX) < enemyHalfW + playerHitR &&
                    abs(e.y - playerY) < enemyHalfH + playerHitR
                ) {
                    if (e.kind != 3) enemies.removeAt(ei)
                    val contactDmg = ((if (e.kind == 3) 26 else 18) * worldDmgMul).roundToInt()
                    applyDamageToPlayer(contactDmg, dangerColor, onPlayerHit, onGameOver)
                    if (hp <= 0 && (!coopActive || !p2Active || p2Hp <= 0)) return
                }
            }
            ei--
        }

        if (pendingEnemies.isNotEmpty()) {
            enemies.addAll(pendingEnemies)
            pendingEnemies.clear()
        }
        if (pendingEnemyBullets.isNotEmpty()) {
            enemyBullets.addAll(pendingEnemyBullets)
            pendingEnemyBullets.clear()
        }

        if ((mode == GameMode.ENDLESS && wave % 4 == 0) && !bossPresentInList && bossActive) bossActive = false

        val magnetRange = if (stats.hasMagnet) 185f * d else 62f * d
        var di = drops.size - 1
        while (di >= 0) {
            val dr = drops[di]
            val dx = playerX - dr.x
            val dy = playerY - dr.y
            val dist = hypot(dx, dy)
            if (dist < magnetRange && dist > 1f) {
                val pullSpeed = if (stats.hasMagnet) 380f * d else 210f * d
                dr.x += (dx / dist) * pullSpeed * dt
                dr.y += (dy / dist) * pullSpeed * dt
            } else {
                dr.y += dr.vy * dt
            }
            if (dist < 26f * d) {
                drops.removeAt(di)
                when (dr.kind) {
                    DropKind.COIN -> {
                        val gained = (dr.value * difficulty.coinMul * stats.coinBonusMul).roundToInt().coerceAtLeast(1)
                        runCoins += gained
                        score += (gained * 2 * difficulty.scoreMul).roundToInt()
                        sfx?.invoke(GwSfx.COIN)
                        addFloat(playerX, playerY - 22f * d, "+$gained 币", warningColor)
                    }
                    DropKind.HEAL -> {
                        val before = hp
                        hp = (hp + dr.value).coerceAtMost(maxHp)
                        if (hp > maxHp * 0.5f) pilotLowHpQuoted = false
                        val gained = hp - before
                        sfx?.invoke(GwSfx.HEAL)
                        addFloat(playerX, playerY - 22f * d, if (gained > 0) "+$gained 生命" else "满血", mintColor)
                        spawnBurst(playerX, playerY, mintColor, 8)
                    }
                    DropKind.OVERDRIVE -> {
                        overdriveTimer = 4.5f
                        skillCharge = (skillCharge + 35f * stats.ultChargeMul).coerceAtMost(100f)
                        sfx?.invoke(GwSfx.POWERUP)
                        addFloat(playerX, playerY - 24f * d, "火力强化!", accentColor, isLarge = true)
                        spawnBurst(playerX, playerY, accentColor, 10)
                    }
                }
                onDropCaught()
            } else if (dr.y > height + 34f * d) {
                drops.removeAt(di)
            }
            di--
        }

        stepVisualParticles(dt)
    }

    private fun stepVisualParticles(dt: Float) {
        var si = sparks.size - 1
        while (si >= 0) {
            val sp = sparks[si]
            sp.x += sp.vx * dt
            sp.y += sp.vy * dt
            sp.life -= dt
            if (sp.life <= 0f) sparks.removeAt(si)
            si--
        }

        var fi = damageFloats.size - 1
        while (fi >= 0) {
            val df = damageFloats[fi]
            df.y += df.vy * dt
            df.life -= dt
            if (df.life <= 0f) damageFloats.removeAt(fi)
            fi--
        }

        var swi = shockwaves.size - 1
        while (swi >= 0) {
            val sw = shockwaves[swi]
            sw.life -= dt
            val prog = 1f - (sw.life / sw.maxLife).coerceIn(0f, 1f)
            sw.radius = sw.maxRadius * prog
            if (sw.life <= 0f) shockwaves.removeAt(swi)
            swi--
        }

        var lai = lightningArcs.size - 1
        while (lai >= 0) {
            val la = lightningArcs[lai]
            la.life -= dt
            if (la.life <= 0f) lightningArcs.removeAt(lai)
            lai--
        }

        var mfi = muzzleFlashes.size - 1
        while (mfi >= 0) {
            val mf = muzzleFlashes[mfi]
            mf.life -= dt
            if (mf.life <= 0f) muzzleFlashes.removeAt(mfi)
            mfi--
        }

        var bti = bulletTrails.size - 1
        while (bti >= 0) {
            val bt = bulletTrails[bti]
            bt.life -= dt
            if (bt.life <= 0f) bulletTrails.removeAt(bti)
            bti--
        }
    }

    private fun applyDamageToP2(rawDamage: Int, dangerColor: Color, onHit: () -> Unit, onGameOver: () -> Unit) {
        if (p2InvulnTimer > 0f || p2Hp <= 0) return
        val ps = p2Stats ?: return
        val mitigated = (rawDamage - ps.defense).coerceAtLeast(5)
        p2ShieldDelayTimer = if (ps.shieldRegenRate >= 10f) 2.0f else 3.2f
        p2InvulnTimer = 0.75f
        var rem = mitigated
        if (p2Shield > 0f) {
            val absorbed = minOf(p2Shield, rem.toFloat())
            p2Shield -= absorbed
            rem = (rem - absorbed).roundToInt().coerceAtLeast(0)
        }
        if (rem > 0) {
            p2Hp = (p2Hp - rem).coerceAtLeast(0)
            addFloat(p2X, p2Y - 24f * density, "队友-$rem", dangerColor)
        } else {
            addFloat(p2X, p2Y - 24f * density, "队友护盾", Color(0xFF38BDF8))
        }
        spawnBurst(p2X, p2Y, dangerColor, 8)
        if (p2Hp <= 0 && hp <= 0) {
            sfx?.invoke(GwSfx.GAME_OVER)
            onGameOver()
        } else {
            onHit()
        }
    }

    private fun stepP2Companion(dt: Float, d: Float, accentColor: Color, warningColor: Color) {
        val ps = p2Stats ?: return
        if (p2InvulnTimer > 0f) p2InvulnTimer = (p2InvulnTimer - dt).coerceAtLeast(0f)
        if (p2BurstTimer > 0f) p2BurstTimer = (p2BurstTimer - dt).coerceAtLeast(0f)
        if (p2MaxShield > 0 && p2Shield < p2MaxShield) {
            if (p2ShieldDelayTimer > 0f) p2ShieldDelayTimer = (p2ShieldDelayTimer - dt).coerceAtLeast(0f)
            else p2Shield = (p2Shield + (ps.shieldRegenRate + p2EndlessBuffs.shieldRegenBonus) * dt).coerceAtMost(p2MaxShield.toFloat())
        }
        if (p2UltRequested && p2SkillCharge >= 100f) {
            p2UltRequested = false
            p2SkillCharge = 0f
            p2BurstTimer = 4.0f
            p2InvulnTimer = maxOf(p2InvulnTimer, 1.4f)
            shockwaves.add(ShockwaveRing(p2X, p2Y, 10f * d, 120f * d, 0.45f, 0.45f, accentColor))
            val burstDmg = (45 + (ps.damage + p2EndlessBuffs.flatDmgAdd) * 2.2f) * p2EndlessBuffs.dmgMul * p2EndlessBuffs.ultDmgMul
            for (ei in enemies.indices.reversed()) {
                val e = enemies[ei]
                if (e.invulnBossTimer <= 0f) {
                    val bInt = burstDmg.roundToInt()
                    if (e.kind == 3) applyDamageToBoss(e, bInt) else e.hp -= bInt
                    e.hitFlash = 0.12f
                }
            }
            val uShot = weaponsForShip(ps.shipId).firstOrNull()?.previewShot ?: PlayerShot.LZ_VULCAN
            val spd = 560f * d
            val bDmg = ((ps.damage + p2EndlessBuffs.flatDmgAdd) * 1.25f * p2EndlessBuffs.dmgMul * p2EndlessBuffs.ultDmgMul).roundToInt().coerceAtLeast(1)
            for (k in 0 until 14) {
                val ang = k * (6.28318f / 14f)
                bullets.add(PlayerBullet(p2X, p2Y, cos(ang) * spd, sin(ang) * spd, bDmg, true, 2 + p2EndlessBuffs.extraPierce, true, uShot, chainLightning = p2EndlessBuffs.extraChainJumps))
            }
            addFloat(p2X, p2Y - 26f * d, "队友必杀!", warningColor, isLarge = true)
        } else {
            p2UltRequested = false
        }

        val interval = ((if (p2BurstTimer > 0f) ps.fireInterval * 0.65f else ps.fireInterval) / p2EndlessBuffs.fireRateMul).coerceAtLeast(0.07f)
        p2FireCooldown -= dt
        if (p2FireCooldown <= 0f) {
            p2FireCooldown = interval
            val shot = weaponsForShip(ps.shipId).firstOrNull { it.modeTag == ps.weaponModeTag }?.previewShot
                ?: weaponsForShip(ps.shipId).firstOrNull()?.previewShot ?: PlayerShot.BUBBLE
            val waveScale = if (mode == GameMode.ENDLESS) 1f + (wave - 1) * 0.045f else 1f
            val critRate = (ps.critChance + p2EndlessBuffs.critAdd).coerceIn(0f, 0.85f)
            val isCrit = Random.nextFloat() < critRate
            val base = (ps.damage + p2EndlessBuffs.flatDmgAdd) * p2EndlessBuffs.dmgMul * waveScale * (if (p2BurstTimer > 0f) 1.22f else 1f)
            val dmg = (if (isCrit) base * p2EndlessBuffs.critDmgMul else base).roundToInt().coerceAtLeast(1)
            val offsets = if (p2BurstTimer > 0f || p2EndlessBuffs.extraPierce > 0) floatArrayOf(-12f, 0f, 12f) else floatArrayOf(-10f, 10f)
            for (ox in offsets) {
                bullets.add(PlayerBullet(p2X + ox * d, p2Y - 18f * d, 0f, -640f * d, dmg, isCrit, 1 + p2EndlessBuffs.extraPierce, false, shot, radiusScale = 0.92f, chainLightning = p2EndlessBuffs.extraChainJumps))
            }
            if (p2EndlessBuffs.extraHomingShot > 0) {
                repeat(p2EndlessBuffs.extraHomingShot) { idx ->
                    val sx = (idx - (p2EndlessBuffs.extraHomingShot - 1) * 0.5f) * 20f * d
                    bullets.add(PlayerBullet(p2X + sx, p2Y - 16f * d, sx * 2f, -480f * d, (dmg * 0.26f).roundToInt().coerceAtLeast(1), false, 1, true, shot))
                }
            }
        }
    }

    internal fun encodeClientInputBinary(nx: Float, ny: Float, ult: Boolean): ByteArray {
        val now = (SystemClock.elapsedRealtime() and 0x7FFFFFFF).toInt()
        val bb = ByteBuffer.allocate(18).order(ByteOrder.BIG_ENDIAN)
        bb.put(2.toByte())
        bb.putInt(++lanOutInputSeq)
        bb.putInt(now)
        bb.putInt(lanLastHostPingEcho)
        bb.putShort((nx * 1000f).roundToInt().coerceIn(0, 1000).toShort())
        bb.putShort((ny * 1000f).roundToInt().coerceIn(0, 1000).toShort())
        bb.put((if (ult) 1 else 0).toByte())
        return bb.array()
    }

    internal fun handleHostUdpPacket(data: ByteArray, length: Int) {
        if (length < 18) return
        val bb = ByteBuffer.wrap(data, 0, length).order(ByteOrder.BIG_ENDIAN)
        if (bb.get().toInt() != 2) return
        val seq = bb.int
        if (seq <= lanLastInInputSeq && (lanLastInInputSeq - seq) < 1000) return
        lanLastInInputSeq = seq
        val clientTs = bb.int
        val hostEcho = bb.int
        val nx = bb.short.toInt().coerceIn(0, 1000) * 0.001f
        val ny = bb.short.toInt().coerceIn(0, 1000) * 0.001f
        val ult = bb.get().toInt() == 1
        lanLastClientPingEcho = clientTs
        if (hostEcho != 0) {
            val now = (SystemClock.elapsedRealtime() and 0x7FFFFFFF).toInt()
            val rtt = now - hostEcho
            if (rtt in 0..999) lanPingMs = rtt
        }
        p2TargetNormX = nx
        p2TargetNormY = ny
        p2HasNetworkTarget = true
        if (ult) p2UltRequested = true
    }

    internal fun encodeLanBinarySnapshot(): ByteArray {
        val w = width.coerceAtLeast(1f)
        val h = height.coerceAtLeast(1f)
        val invW = 1000f / w
        val invH = 1000f / h
        val invD = 1f / density
        val now = (SystemClock.elapsedRealtime() and 0x7FFFFFFF).toInt()

        val eCount = minOf(enemies.size, 36)

        // Select up to 100 player bullets (prioritize near P2/P1 + newest)
        val bLimit = 100
        val nearR2 = (260f * density) * (260f * density)
        val selectedBullets = ArrayList<PlayerBullet>(minOf(bullets.size, bLimit))
        val emitted = BooleanArray(bullets.size)
        for (i in bullets.indices.reversed()) {
            if (selectedBullets.size >= bLimit) break
            val b = bullets[i]
            val dx2 = b.x - p2X
            val dy2 = b.y - p2Y
            val dx1 = b.x - playerX
            val dy1 = b.y - playerY
            if (dx2 * dx2 + dy2 * dy2 <= nearR2 || dx1 * dx1 + dy1 * dy1 <= nearR2) {
                emitted[i] = true
                selectedBullets.add(b)
            }
        }
        for (i in bullets.indices.reversed()) {
            if (selectedBullets.size >= bLimit) break
            if (emitted[i]) continue
            selectedBullets.add(bullets[i])
        }
        val bCount = selectedBullets.size

        // Select up to 120 enemy bullets (closest to P2 first)
        val ebLimit = 120
        val ebIndices: List<Int> = if (enemyBullets.size <= ebLimit) {
            enemyBullets.indices.toList()
        } else {
            enemyBullets.indices.sortedBy { idx ->
                val eb = enemyBullets[idx]
                val dx2 = eb.x - p2X
                val dy2 = eb.y - p2Y
                val d2 = dx2 * dx2 + dy2 * dy2
                val dx1 = eb.x - playerX
                val dy1 = eb.y - playerY
                val d1 = dx1 * dx1 + dy1 * dy1
                minOf(d2, d1 * 1.35f)
            }.take(ebLimit)
        }
        val ebCount = ebIndices.size
        val dCount = minOf(drops.size, 16)

        val totalSize = 57 + eCount * 15 + bCount * 7 + ebCount * 11 + dCount * 7
        val bb = ByteBuffer.allocate(totalSize).order(ByteOrder.BIG_ENDIAN)

        bb.put(1.toByte())
        bb.putInt(++lanOutSnapSeq)
        bb.putInt(now)
        bb.putInt(lanLastClientPingEcho)
        bb.putShort(hp.coerceIn(0, 65535).toShort())
        bb.putShort(maxHp.coerceIn(1, 65535).toShort())
        bb.putShort(shield.roundToInt().coerceIn(0, 65535).toShort())
        bb.putShort(maxShield.coerceIn(0, 65535).toShort())
        bb.putShort(p2Hp.coerceIn(0, 65535).toShort())
        bb.putShort(p2MaxHp.coerceIn(1, 65535).toShort())
        bb.putShort(p2Shield.roundToInt().coerceIn(0, 65535).toShort())
        bb.putShort(p2MaxShield.coerceIn(0, 65535).toShort())
        bb.putInt(score)
        bb.putInt(bossHp)
        bb.putInt(bossMaxHp.coerceAtLeast(1))
        bb.putShort(wave.coerceIn(0, 32767).toShort())
        bb.putShort(combo.coerceIn(0, 32767).toShort())
        bb.put(p2SkillCharge.roundToInt().coerceIn(0, 100).toByte())
        val bFlags = (if (bossActive) 1 else 0) or ((bossPhase and 0x07) shl 1) or ((bossMaxPhases and 0x07) shl 4)
        bb.put(bFlags.toByte())
        bb.put(LAN_BOSS_IDS.indexOf(bossIdState).toByte())
        bb.put(bossDamageReductionPct.coerceIn(0, 100).toByte())
        bb.putShort((playerX * invW).roundToInt().coerceIn(0, 1000).toShort())
        bb.putShort((playerY * invH).roundToInt().coerceIn(0, 1000).toShort())
        bb.put(eCount.toByte())
        bb.put(bCount.toByte())
        bb.put(ebCount.toByte())
        bb.put(dCount.toByte())

        for (i in 0 until eCount) {
            val e = enemies[i]
            val eFlags = (e.bossPhase and 0x0F) or (if (e.hitFlash > 0f) 0x10 else 0)
            val hpPct = ((e.hp.toLong() * 1000L) / e.maxHp.coerceAtLeast(1)).toInt().coerceIn(0, 1000)
            bb.putShort((e.id and 0xFFFF).toShort())
            bb.put(e.kind.toByte())
            bb.put(eFlags.toByte())
            bb.put(LAN_BOSS_IDS.indexOf(e.bossId).toByte())
            bb.putShort((e.x * invW).roundToInt().coerceIn(-500, 1500).toShort())
            bb.putShort((e.y * invH).roundToInt().coerceIn(-500, 1500).toShort())
            bb.putShort((e.vx * invD).roundToInt().coerceIn(-32000, 32000).toShort())
            bb.putShort((e.vy * invD).roundToInt().coerceIn(-32000, 32000).toShort())
            bb.putShort(hpPct.toShort())
        }

        for (i in 0 until bCount) {
            val b = selectedBullets[i]
            val bMeta = (b.kind.ordinal and 0x7F) or (if (b.isCrit) 0x80 else 0)
            bb.put(bMeta.toByte())
            bb.putShort((b.x * invW).roundToInt().coerceIn(-500, 1500).toShort())
            bb.putShort((b.y * invH).roundToInt().coerceIn(-500, 1500).toShort())
            bb.put((b.vx * invD / 8f).roundToInt().coerceIn(-127, 127).toByte())
            bb.put((b.vy * invD / 8f).roundToInt().coerceIn(-127, 127).toByte())
        }

        for (idx in ebIndices) {
            val eb = enemyBullets[idx]
            val ebMeta = (eb.style.ordinal and 0x3F) or (if (eb.delay > 0f) 0x40 else 0)
            val qVx = if (eb.delay > 0f) 0 else (eb.vx * invD / 4f).roundToInt().coerceIn(-127, 127)
            val qVy = if (eb.delay > 0f) 0 else (eb.vy * invD / 4f).roundToInt().coerceIn(-127, 127)
            val rDp10 = (eb.radiusPx * invD * 10f).roundToInt().coerceIn(1, 255)
            val dmgEnc = if (eb.dmg <= 200) eb.dmg.coerceAtLeast(1) else 200 + ((eb.dmg - 200) / 10).coerceAtMost(55)
            bb.put(ebMeta.toByte())
            bb.putShort((eb.x * invW).roundToInt().coerceIn(-500, 1500).toShort())
            bb.putShort((eb.y * invH).roundToInt().coerceIn(-500, 1500).toShort())
            bb.put(qVx.toByte())
            bb.put(qVy.toByte())
            bb.put(rDp10.toByte())
            bb.put(dmgEnc.toByte())
            bb.putShort(colorToRgb565(eb.color))
        }

        for (i in 0 until dCount) {
            val dr = drops[i]
            bb.put(dr.kind.ordinal.toByte())
            bb.putShort((dr.x * invW).roundToInt().coerceIn(-500, 1500).toShort())
            bb.putShort((dr.y * invH).roundToInt().coerceIn(-500, 1500).toShort())
            bb.putShort((dr.vy * invD).roundToInt().coerceIn(-32000, 32000).toShort())
        }

        return bb.array()
    }

    internal fun applyLanBinarySnapshot(bytes: ByteArray) {
        if (bytes.size < 57) return
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        if (bb.get().toInt() != 1) return
        val seq = bb.int
        if (seq <= lanLastInSnapSeq && (lanLastInSnapSeq - seq) < 1000) return
        lanLastInSnapSeq = seq
        val hostTs = bb.int
        val clientEcho = bb.int
        lanLastHostPingEcho = hostTs
        if (clientEcho != 0) {
            val now = (SystemClock.elapsedRealtime() and 0x7FFFFFFF).toInt()
            val rtt = now - clientEcho
            if (rtt in 0..999) lanPingMs = rtt
        }

        val w = width.coerceAtLeast(1f)
        val h = height.coerceAtLeast(1f)
        val wScale = w * 0.001f
        val hScale = h * 0.001f
        val d = density

        p2Hp = bb.short.toInt() and 0xFFFF
        p2MaxHp = (bb.short.toInt() and 0xFFFF).coerceAtLeast(1)
        p2Shield = (bb.short.toInt() and 0xFFFF).toFloat()
        p2MaxShield = bb.short.toInt() and 0xFFFF
        hp = bb.short.toInt() and 0xFFFF
        maxHp = (bb.short.toInt() and 0xFFFF).coerceAtLeast(1)
        shield = (bb.short.toInt() and 0xFFFF).toFloat()
        maxShield = bb.short.toInt() and 0xFFFF
        score = bb.int
        bossHp = bb.int
        bossMaxHp = bb.int.coerceAtLeast(1)
        wave = bb.short.toInt()
        combo = bb.short.toInt()
        skillCharge = (bb.get().toInt() and 0xFF).toFloat()
        val bFlags = bb.get().toInt() and 0xFF
        bossActive = (bFlags and 1) != 0
        bossPhase = ((bFlags ushr 1) and 0x07).coerceAtLeast(1)
        bossMaxPhases = ((bFlags ushr 4) and 0x07).coerceAtLeast(1)
        val bossIdIdx = bb.get().toInt()
        bossIdState = LAN_BOSS_IDS.getOrNull(bossIdIdx)
        bossName = bossIdState?.let { WAR_BOSSES[it]?.name } ?: "迅猛怪"
        bossDamageReductionPct = bb.get().toInt() and 0xFF
        val hostX = bb.short.toInt() * wScale
        val hostY = bb.short.toInt() * hScale
        val eCount = bb.get().toInt() and 0xFF
        val bCount = bb.get().toInt() and 0xFF
        val ebCount = bb.get().toInt() and 0xFF
        val dCount = bb.get().toInt() and 0xFF

        if (!hasP2ClientTarget) {
            p2X = hostX
            p2Y = hostY
            p2PrevClientX = hostX
            p2PrevClientY = hostY
            hasP2ClientTarget = true
        } else {
            p2PrevClientX = p2X
            p2PrevClientY = p2Y
        }
        p2TargetClientX = hostX
        p2TargetClientY = hostY
        p2InterpTimer = 0f
        lanClientSnapInterval = lanClientSnapAge.coerceIn(0.018f, 0.065f)
        lanClientSnapAge = 0f
        p2Active = true

        val expected = 57 + eCount * 15 + bCount * 7 + ebCount * 11 + dCount * 7
        if (bytes.size < expected) return

        clientEnemyPosCache.clear()
        for (i in enemies.indices) {
            val e = enemies[i]
            clientEnemyPosCache[e.id] = e.x to e.y
        }
        enemies.clear()
        for (i in 0 until eCount) {
            val eid = bb.short.toInt() and 0xFFFF
            val kind = bb.get().toInt()
            val eFlags = bb.get().toInt() and 0xFF
            val bp = (eFlags and 0x0F).coerceAtLeast(1)
            val flash = if ((eFlags and 0x10) != 0) 0.08f else 0f
            val eBossId = LAN_BOSS_IDS.getOrNull(bb.get().toInt())
            val ex = bb.short.toInt() * wScale
            val ey = bb.short.toInt() * hScale
            val evx = bb.short.toInt() * d
            val evy = bb.short.toInt() * d
            val hpPct = bb.short.toInt().coerceIn(0, 1000)
            val prevPos = clientEnemyPosCache[eid]
            val startX = prevPos?.first ?: ex
            val startY = prevPos?.second ?: ey
            enemies.add(
                CombatEnemy(
                    id = eid,
                    x = startX,
                    y = startY,
                    vx = evx,
                    vy = evy,
                    hp = hpPct,
                    maxHp = 1000,
                    kind = kind,
                    bossId = eBossId,
                    bossPhase = bp,
                    hitFlash = flash,
                    targetSnapX = ex,
                    targetSnapY = ey
                )
            )
        }

        bullets.clear()
        val bShots = PlayerShot.entries
        for (i in 0 until bCount) {
            val meta = bb.get().toInt() and 0xFF
            val shot = bShots.getOrNull(meta and 0x7F) ?: PlayerShot.FLAME_DART
            val crit = (meta and 0x80) != 0
            val bx = bb.short.toInt() * wScale
            val by = bb.short.toInt() * hScale
            val bvx = bb.get().toInt() * 8f * d
            val bvy = bb.get().toInt() * 8f * d
            bullets.add(PlayerBullet(bx, by, bvx, bvy, 1, crit, 1, false, shot))
        }

        enemyBullets.clear()
        val styles = BulletStyle.entries
        for (i in 0 until ebCount) {
            val meta = bb.get().toInt() and 0xFF
            val style = styles.getOrNull(meta and 0x3F) ?: BulletStyle.ORB
            val isDelayed = (meta and 0x40) != 0
            val bx = bb.short.toInt() * wScale
            val by = bb.short.toInt() * hScale
            val bvx = bb.get().toInt() * 4f * d
            val bvy = bb.get().toInt() * 4f * d
            val rdp = (bb.get().toInt() and 0xFF) * 0.1f
            val dmgRaw = bb.get().toInt() and 0xFF
            val dmg = if (dmgRaw <= 200) dmgRaw.coerceAtLeast(1) else 200 + (dmgRaw - 200) * 10
            val col = rgb565ToColor(bb.short)
            enemyBullets.add(EnemyBullet(bx, by, bvx, bvy, dmg, rdp * d, col, style, delay = if (isDelayed) 0.1f else 0f))
        }

        drops.clear()
        val dKinds = DropKind.entries
        for (i in 0 until dCount) {
            val kind = dKinds.getOrNull(bb.get().toInt() and 0xFF) ?: DropKind.COIN
            val dx = bb.short.toInt() * wScale
            val dy = bb.short.toInt() * hScale
            val dvy = bb.short.toInt() * d
            drops.add(CombatDrop(dx, dy, 0f, dvy, kind, 1))
        }
    }
}
