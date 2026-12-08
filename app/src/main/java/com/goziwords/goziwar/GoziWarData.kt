package com.goziwords.goziwar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import kotlin.math.roundToInt

internal enum class WarScreen {
    HOME,
    WORLD_MAP,
    HANGAR,
    GEAR,
    SHOP,
    LAN_COOP,
    SETTINGS,
    PLAYING,
    PAUSED,
    RESULT
}

internal enum class GameMode {
    STAGE,
    ENDLESS
}

internal enum class GameDifficulty(
    val id: String,
    val label: String,
    val desc: String,
    val hpMul: Float,
    val dmgMul: Float,
    val spdMul: Float,
    val fireRateMul: Float,
    val densityAdd: Int,
    val coinMul: Float,
    val scoreMul: Float,
    val revengeBullets: Boolean
) {
    NORMAL("normal", "普通", "标准星域强度 · 适合推进剧情", 1.15f, 1.15f, 1.08f, 1.08f, 0, 1.0f, 1.0f, false),
    HARD("hard", "困难", "弹幕更密、敌机更硬 · 收益 1.4×", 1.65f, 1.45f, 1.22f, 1.32f, 2, 1.4f, 1.5f, false),
    HELL("hell", "地狱", "狂暴弹速与复仇弹 · 收益 2.0×", 2.40f, 1.85f, 1.38f, 1.65f, 4, 2.0f, 2.5f, true);

    companion object {
        fun fromId(id: String?): GameDifficulty = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

internal enum class DropKind {
    COIN,
    HEAL,
    OVERDRIVE
}

internal enum class PlayerShot {
    FLAME_DART,
    BANANA_CRESCENT,
    EMP_RAIL_BANANA,
    PAW_BLUE,
    PAW_HOMING,
    PAW_BOOMERANG,
    BUBBLE,
    TORPEDO_BUBBLE,
    GOLD_NEEDLE,
    GOLD_LANCE,
    MANTIS_BLADE,
    MANTIS_SCYTHE,
    DUCK_PELLET,
    DUCK_BIG,
    DUCK_GIANT,
    UFO_ORB,
    CROSS,
    TOMBSTONE,
    GHOST_FLAME,
    LZ_VULCAN,
    LZ_MISSILE,
    PRISM_BEAM,
    VOID_ORB,
    SERAPH_FEATHER,
    ZHENG_RAIL,
    ZHENG_BLADE,
    RAT_HYPER_RAIL,
    RAT_PLASMA_ORB,
    KAGERO_KUNAI,
    KAGERO_FLAME,
    FULL_CANNON,
    FULL_BEAM
}

internal enum class UltEffectKind {
    PAW_FLASH,
    PAW_DOMAIN,
    EMP_STORM,
    VORTEX,
    CROWN_FLASH,
    X_SLASH,
    BEAM,
    PRISM_MATRIX,
    BLACK_HOLE,
    SERAPH_WINGS,
    ZHENG_ORBITAL_STRIKE,
    RAT_HYPER_NOVA,
    KAGERO_MIRAGE,
    FULL_BARRAGE
}

internal data class WarShipDef(
    val id: String,
    val name: String,
    val shortName: String,
    val title: String,
    val desc: String,
    val artRes: Int?,
    val unlockCost: Int,
    val diamondCost: Int = 0,
    val unlockBossId: String? = null,
    val shopExclusive: Boolean = false,
    val isDeveloperShip: Boolean = false,
    val isSuperDeveloperShip: Boolean = false,
    val requiresRedeemCode: Boolean = false,
    val hiddenUntilUnlocked: Boolean = false,
    val baseDmg: Int,
    val baseInterval: Float,
    val specialCooldown: Float,
    val hpBonus: Int,
    val hitboxScale: Float,
    val normalName: String,
    val specialName: String,
    val ultName: String
)

internal data class RedeemCodeDef(
    val code: String,
    val shipId: String,
    val title: String,
    val isSuper: Boolean = false
)

internal val DEVELOPER_REDEEM_CODES = listOf(
    RedeemCodeDef("GOZIWAR2026", "goziwar", "次元突破·粉彩超电磁·零号型"),
    RedeemCodeDef("NEKOQIU01", "neko", "Neko-邱01"),
    RedeemCodeDef("LAOZHANG01", "laozhang", "老张一号"),
    RedeemCodeDef("ZHENGMK1", "zheng", "Zheng·Mk-I"),
    RedeemCodeDef("KAGERO01", "kagero", "Kagero-焦01号"),
    RedeemCodeDef("FULL01", "full", "Full-全01"),
    RedeemCodeDef("ZHIZIXING01", "zhizixing", "吱字形 1耗（隐藏超级开发者战机）", isSuper = true)
)

internal data class ShipWeaponDef(
    val id: String,
    val shipId: String,
    val name: String,
    val desc: String,
    val trait: String,
    val previewShot: PlayerShot,
    val unlockCost: Int,
    val dmgMult: Float,
    val intervalMult: Float,
    val modeTag: String
)

internal data class WarArmorDef(
    val id: String,
    val name: String,
    val desc: String,
    val unlockCost: Int,
    val bonusHp: Int,
    val bonusShield: Int,
    val defense: Int
)

internal data class WarCharmDef(
    val id: String,
    val name: String,
    val desc: String,
    val unlockCost: Int,
    val bonusCrit: Float,
    val fireRateBonus: Float,
    val magnet: Boolean,
    val shieldRegenRate: Float,
    val ultChargeMul: Float = 1.0f,
    val lifestealOnKill: Int = 0,
    val bulletSlowMul: Float = 1.0f,
    val hitboxBonusScale: Float = 1.0f,
    val coinBonusMul: Float = 1.0f
)

internal data class BossDef(
    val id: String,
    val name: String,
    val title: String,
    val world: Int,
    val artRes: Int?,
    val hp: Int,
    val drawWidthDp: Float,
    val isFinal: Boolean,
    val phaseNames: List<String>,
    val introLines: List<String>,
    val phaseLines: List<String>,
    val defeatLine: String
)

internal data class StageDef(
    val id: String,
    val world: Int,
    val indexInWorld: Int,
    val name: String,
    val desc: String,
    val waves: Int,
    val allowedKinds: List<Int>,
    val bossId: String?,
    val rewardCoins: Int
)

internal data class EndlessBuffDef(
    val id: String,
    val title: String,
    val desc: String,
    val badge: String
)

internal val ENDLESS_BUFF_POOL = listOf(
    EndlessBuffDef("atk_up", "超频火力矩阵", "全武器攻击力 +18% · 基础伤害 +2", "输出"),
    EndlessBuffDef("flat_dmg", "高能实弹扩容", "主/副炮基础伤害 +5 · 攻击 +10%", "核心"),
    EndlessBuffDef("boss_slay", "破舰穿甲弹头", "对首领与战舰伤害 +20% · 穿透 +1", "破甲"),
    EndlessBuffDef("spd_up", "极限射速超载", "全武器射速 +15% · 暴击 +5%", "射速"),
    EndlessBuffDef("crit_up", "超维暴击棱镜", "暴击率 +11% · 暴击倍率 +22%", "暴击"),
    EndlessBuffDef("hyper_evo", "全维战场进化", "攻击 +14% · 射速 +10% · 生命 +30", "进化"),
    EndlessBuffDef("chain_arc", "连锁超导电容", "全弹附带连锁闪电 +1 跳 · 攻击 +10%", "电弧"),
    EndlessBuffDef("hp_up", "泰坦装甲扩容", "生命上限 +55 并回复 65 生命 · 攻击 +8%", "生存"),
    EndlessBuffDef("shield_up", "复合纳米力场", "护盾上限 +40，回盾 +5/s 并充满", "防护"),
    EndlessBuffDef("ult_up", "超新星核反应", "必杀充能 +25% · 必杀伤害 +32%", "爆发"),
    EndlessBuffDef("vamp_up", "纳米战地汲取", "击杀 +3 生命 · 过关全队回复 +20", "续航"),
    EndlessBuffDef("wing_up", "战术追踪微弹", "额外发射 1 发低伤追踪微弹 · 敌弹 -8%", "协同")
)

internal val ENDLESS_BOSS_ORDER = listOf(
    "xunmeng",
    "slime_king",
    "eye_flower",
    "crimson_witch",
    "clock_reaper",
    "holy_angel",
    "moyin"
)

internal data class WarPlayerStats(
    val shipId: String,
    val shipName: String,
    val shipShortName: String,
    val isDeveloperShip: Boolean,
    val isSuperDeveloperShip: Boolean = false,
    val shipLevel: Int,
    val weaponId: String,
    val weaponName: String,
    val weaponLevel: Int,
    val weaponModeTag: String,
    val ultName: String,
    val maxHp: Int,
    val maxShield: Int,
    val defense: Int,
    val damage: Int,
    val fireInterval: Float,
    val specialCooldown: Float,
    val critChance: Float,
    val hasMagnet: Boolean,
    val shieldRegenRate: Float,
    val hitboxScale: Float,
    val ultChargeMul: Float = 1.0f,
    val lifestealOnKill: Int = 0,
    val bulletSlowMul: Float = 1.0f,
    val coinBonusMul: Float = 1.0f
)

internal val WAR_SHIPS = listOf(
    WarShipDef(
        id = "fishjet",
        name = "沧澜飞鱼",
        shortName = "沧澜飞鱼",
        title = "深海鱼雷艇 · 初始战机",
        desc = "波浪水泡 + 溅射爆破鱼雷，「水族领域」持续牵引并净化弹幕",
        artRes = R.drawable.ship_fishjet,
        unlockCost = 0,
        unlockBossId = null,
        baseDmg = 13,
        baseInterval = 0.20f,
        specialCooldown = 1.30f,
        hpBonus = 20,
        hitboxScale = 0.96f,
        normalName = "波纹气泡双射",
        specialName = "重装爆破鱼雷",
        ultName = "水族领域"
    ),
    WarShipDef(
        id = "kingair",
        name = "天穹空王",
        shortName = "天穹空王",
        title = "苍穹重型轰炸机",
        desc = "3 枚圣剑浮游炮护航 + 高穿刺黄金圣枪，「王者审判」贯穿全屏",
        artRes = R.drawable.ship_kingair,
        unlockCost = 0,
        unlockBossId = "crimson_witch",
        baseDmg = 16,
        baseInterval = 0.23f,
        specialCooldown = 1.25f,
        hpBonus = 15,
        hitboxScale = 0.94f,
        normalName = "圣剑齐射",
        specialName = "天罚贯穿枪阵",
        ultName = "王者审判"
    ),
    WarShipDef(
        id = "mantis",
        name = "翠影螳刃",
        shortName = "翠影螳刃",
        title = "高速突击螳螂机",
        desc = "高穿透交叉翠绿月牙镰刀，命中附带裂空风刃与震撼斩击波",
        artRes = R.drawable.ship_mantis,
        unlockCost = 0,
        unlockBossId = "eye_flower",
        baseDmg = 14,
        baseInterval = 0.19f,
        specialCooldown = 1.15f,
        hpBonus = 5,
        hitboxScale = 0.90f,
        normalName = "翠绿疾风刃",
        specialName = "双月交叉镰",
        ultName = "螳螂斩"
    ),
    WarShipDef(
        id = "duck",
        name = "爆裂机甲鸭",
        shortName = "爆裂机甲鸭",
        title = "重炮连射小黄鸭",
        desc = "弹壁反弹鸭鸭弹 + 命中分裂雏鸭，必杀召唤巨型神鸭撞穿全场",
        artRes = R.drawable.ship_duck,
        unlockCost = 200,
        baseDmg = 11,
        baseInterval = 0.17f,
        specialCooldown = 1.15f,
        hpBonus = 15,
        hitboxScale = 0.96f,
        normalName = "弹跳鸭鸭弹",
        specialName = "分裂大鸭嘴",
        ultName = "鸭鸭冲锋"
    ),
    WarShipDef(
        id = "ufo",
        name = "星际幽浮",
        shortName = "星际幽浮",
        title = "浮游卫星飞碟",
        desc = "周身三颗紫能卫星巡航射击，释放环形冲击脉冲与随动消灭光束",
        artRes = R.drawable.ship_ufo,
        unlockCost = 400,
        baseDmg = 12,
        baseInterval = 0.19f,
        specialCooldown = 1.40f,
        hpBonus = 10,
        hitboxScale = 0.88f,
        normalName = "星际三联球",
        specialName = "八方脉冲波",
        ultName = "外星光束"
    ),
    WarShipDef(
        id = "coffin",
        name = "暗夜冥棺",
        shortName = "暗夜冥棺",
        title = "重装幽冥驱逐舰",
        desc = "墓碑命中碎裂四向圣印，追踪幽灵火索敌，「亡者之怒」倾巢而出",
        artRes = R.drawable.ship_coffin,
        unlockCost = 0,
        unlockBossId = "clock_reaper",
        baseDmg = 15,
        baseInterval = 0.23f,
        specialCooldown = 1.40f,
        hpBonus = 25,
        hitboxScale = 0.96f,
        normalName = "紫光十字印",
        specialName = "碎裂重压墓碑",
        ultName = "亡者之怒"
    ),
    WarShipDef(
        id = "prism",
        name = "棱镜女武神",
        shortName = "棱镜女武神",
        title = "商店限定 · 折射光刃",
        desc = "水晶激光命中目标后向左右折射分裂出双束激光，精准连击",
        artRes = R.drawable.ship_prism,
        unlockCost = 800,
        diamondCost = 0,
        shopExclusive = true,
        baseDmg = 11,
        baseInterval = 0.19f,
        specialCooldown = 1.25f,
        hpBonus = 15,
        hitboxScale = 0.88f,
        normalName = "光棱折射束",
        specialName = "五彩散射棱镜",
        ultName = "光棱折射阵"
    ),
    WarShipDef(
        id = "leviathan",
        name = "深渊利维坦",
        shortName = "深渊利维坦",
        title = "钻石限定 · 重力巡洋",
        desc = "发射扭曲重力的暗紫虚空球牵引敌机并引爆暗影冲击波",
        artRes = R.drawable.ship_leviathan,
        unlockCost = 0,
        diamondCost = 1,
        shopExclusive = true,
        baseDmg = 13,
        baseInterval = 0.23f,
        specialCooldown = 1.35f,
        hpBonus = 25,
        hitboxScale = 0.92f,
        normalName = "虚空重力球",
        specialName = "深渊坍缩弹",
        ultName = "虚空黑洞"
    ),
    WarShipDef(
        id = "seraph",
        name = "超新星炽天使",
        shortName = "超新星炽天使",
        title = "钻石限定 · 圣翼型",
        desc = "双天使翼炮协同清场 + 累计命中微量回血，平衡全能圣翼战机",
        artRes = R.drawable.ship_seraph,
        unlockCost = 0,
        diamondCost = 2,
        shopExclusive = true,
        baseDmg = 12,
        baseInterval = 0.21f,
        specialCooldown = 1.25f,
        hpBonus = 20,
        hitboxScale = 0.88f,
        normalName = "圣光羽刃齐射",
        specialName = "炽天翼炮齐鸣",
        ultName = "天穹炽翼"
    ),
    WarShipDef(
        id = "goziwar",
        name = "次元突破·粉彩超电磁少女·零号型",
        shortName = "粉彩超电磁·零号型",
        title = "开发者战机 · 粉色少女",
        desc = "粉彩蝴蝶结机甲 + 双星光浮游伴飞连锁电弧，必杀召唤超电磁粉金风暴",
        artRes = R.drawable.ship_goziwar,
        unlockCost = 0,
        isDeveloperShip = true,
        requiresRedeemCode = true,
        hiddenUntilUnlocked = true,
        baseDmg = 14,
        baseInterval = 0.16f,
        specialCooldown = 1.05f,
        hpBonus = 20,
        hitboxScale = 0.88f,
        normalName = "电磁连锁飞镖",
        specialName = "电磁星辉轨炮",
        ultName = "次元超电磁风暴"
    ),
    WarShipDef(
        id = "neko",
        name = "Neko-邱01",
        shortName = "Neko-邱01",
        title = "开发者战机",
        desc = "双生全息猫娘幻影协同 + 回旋量子猫爪，必杀展开时空减速领域",
        artRes = R.drawable.ship_neko,
        unlockCost = 0,
        isDeveloperShip = true,
        requiresRedeemCode = true,
        hiddenUntilUnlocked = true,
        baseDmg = 12,
        baseInterval = 0.17f,
        specialCooldown = 0.90f,
        hpBonus = 15,
        hitboxScale = 0.88f,
        normalName = "幻影双联猫爪",
        specialName = "回旋星辉猫爪",
        ultName = "次元猫爪领域"
    ),
    WarShipDef(
        id = "laozhang",
        name = "老张一号",
        shortName = "老张一号",
        title = "开发者战机",
        desc = "重装红白王牌机甲！每 10 秒召唤两架随机友机协同作战",
        artRes = R.drawable.ship_laozhang,
        unlockCost = 0,
        isDeveloperShip = true,
        requiresRedeemCode = true,
        hiddenUntilUnlocked = true,
        baseDmg = 14,
        baseInterval = 0.15f,
        specialCooldown = 0.90f,
        hpBonus = 20,
        hitboxScale = 0.78f,
        normalName = "双联曳光火神炮",
        specialName = "追踪微型飞弹",
        ultName = "王牌编队总攻"
    ),
    WarShipDef(
        id = "zheng",
        name = "Zheng·Mk-I",
        shortName = "Zheng·Mk-I",
        title = "开发者战机",
        desc = "黑金前掠翼磁轨机，双磁轨伴飞浮游炮，必杀轰下五道天穹磁轨炮",
        artRes = R.drawable.ship_zheng,
        unlockCost = 0,
        isDeveloperShip = true,
        requiresRedeemCode = true,
        hiddenUntilUnlocked = true,
        baseDmg = 15,
        baseInterval = 0.15f,
        specialCooldown = 0.95f,
        hpBonus = 25,
        hitboxScale = 0.84f,
        normalName = "双联天穹磁轨",
        specialName = "电弧脉冲刃阵",
        ultName = "天基轨道打击"
    ),
    WarShipDef(
        id = "kagero",
        name = "Kagero-焦01号",
        shortName = "Kagero-焦01号",
        title = "开发者战机 · 阳炎忍",
        desc = "双阳炎赤影分身同步发射苦无，弹壁爆裂炎斩，「阳炎幻影阵」焚尽弹幕",
        artRes = R.drawable.ship_kagero,
        unlockCost = 0,
        isDeveloperShip = true,
        requiresRedeemCode = true,
        hiddenUntilUnlocked = true,
        baseDmg = 15,
        baseInterval = 0.14f,
        specialCooldown = 0.88f,
        hpBonus = 20,
        hitboxScale = 0.80f,
        normalName = "绯红阳炎苦无",
        specialName = "烈焰反弹忍刀",
        ultName = "阳炎赤影万华镜"
    ),
    WarShipDef(
        id = "full",
        name = "Full-全01",
        shortName = "Full-全01",
        title = "开发者战机 · 全武装",
        desc = "钛金翡翠重装旗舰！三座重炮浮游单元齐射，必杀全宽翡翠毁灭炮阵",
        artRes = R.drawable.ship_full,
        unlockCost = 0,
        isDeveloperShip = true,
        requiresRedeemCode = true,
        hiddenUntilUnlocked = true,
        baseDmg = 17,
        baseInterval = 0.17f,
        specialCooldown = 1.05f,
        hpBonus = 40,
        hitboxScale = 0.90f,
        normalName = "全装四联重炮",
        specialName = "翡翠超导光束",
        ultName = "全弹发射·碧穹裁决"
    ),
    WarShipDef(
        id = "zhizixing",
        name = "吱字形 1耗",
        shortName = "吱字形 1耗",
        title = "超级开发者 · 机械战鼠",
        desc = "隐藏终极机皇！4 架霓虹战鼠浮游炮 + 五道七彩电弧轨炮，全游最强火力与特效",
        artRes = R.drawable.ship_zhizixing,
        unlockCost = 0,
        isDeveloperShip = true,
        isSuperDeveloperShip = true,
        requiresRedeemCode = true,
        hiddenUntilUnlocked = true,
        baseDmg = 21,
        baseInterval = 0.12f,
        specialCooldown = 0.78f,
        hpBonus = 50,
        hitboxScale = 0.74f,
        normalName = "七彩鼠须超维轨炮",
        specialName = "量子等离子奇点",
        ultName = "终焉鼠皇超新星"
    )
)

internal val WAR_SHIP_WEAPONS = listOf(
    // Goziwar (开发者)
    ShipWeaponDef("goziwar_std", "goziwar", "电磁连射·橙焰", "三联高温飞镖，命中自动溅跳连锁电弧", "连锁雷电", PlayerShot.FLAME_DART, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("goziwar_sig", "goziwar", "扇焰超导·五连", "五向超导炎镖全扇面清场并引动电弧", "五向电弧", PlayerShot.FLAME_DART, 100, 0.80f, 1.02f, "sig"),
    ShipWeaponDef("goziwar_ovr", "goziwar", "超电磁金蕉轨炮", "高穿透青金电磁新月 + 高速穿甲轨炮", "超电磁轨炮", PlayerShot.EMP_RAIL_BANANA, 220, 1.26f, 1.04f, "ovr"),
    // Neko-邱01 (开发者)
    ShipWeaponDef("neko_std", "neko", "量子蓝爪·三连", "三向蓝白猫爪配合幻影猫伴协同齐射", "幻影协同", PlayerShot.PAW_BLUE, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("neko_sig", "neko", "灵猫追踪·瞬闪", "智能追踪粉猫爪，命中炸开小型震撼圈", "追踪震波", PlayerShot.PAW_HOMING, 120, 0.78f, 1.00f, "sig"),
    ShipWeaponDef("neko_ovr", "neko", "超载·回旋猫爪", "边缘弹跳两次的超导回旋猫爪风暴", "弹射回旋", PlayerShot.PAW_BOOMERANG, 240, 1.15f, 0.96f, "ovr"),
    // 老张一号 (开发者)
    ShipWeaponDef("laozhang_std", "laozhang", "火神机炮·标准", "高射速红白曳光弹 + 10秒战机协同支援", "双机协同", PlayerShot.LZ_VULCAN, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("laozhang_sig", "laozhang", "王牌蜂群·追踪", "曳光双炮混编制导追踪微型飞弹", "协同制导", PlayerShot.LZ_MISSILE, 110, 0.88f, 1.02f, "sig"),
    ShipWeaponDef("laozhang_ovr", "laozhang", "超载·重装穿甲", "三联穿透曳光重炮 + 高频爆炎飞弹", "穿透齐射", PlayerShot.LZ_VULCAN, 220, 1.28f, 0.92f, "ovr"),
    // Fish Jet
    ShipWeaponDef("fishjet_std", "fishjet", "波纹水泡·双发", "带正弦波浪游动轨迹的深海气泡", "波浪轨迹", PlayerShot.BUBBLE, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("fishjet_sig", "fishjet", "深海鱼雷·爆破", "大号溅射鱼雷泡（42dp 水压震荡）", "范围溅射", PlayerShot.TORPEDO_BUBBLE, 120, 1.28f, 1.22f, "sig"),
    ShipWeaponDef("fishjet_ovr", "fishjet", "激流三联·鱼雷", "三道波浪水泡配双倍范围溅射核心", "激流爆破", PlayerShot.TORPEDO_BUBBLE, 210, 1.04f, 0.94f, "ovr"),
    // King of Air
    ShipWeaponDef("kingair_std", "kingair", "黄金穿刺针", "双联极速黄金针配护航圣剑补射", "圣剑护航", PlayerShot.GOLD_NEEDLE, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("kingair_sig", "kingair", "贯穿弹·圣枪阵", "三道穿刺圣枪（穿透 3 个目标）", "高阶贯穿", PlayerShot.GOLD_LANCE, 140, 1.15f, 1.16f, "sig"),
    ShipWeaponDef("kingair_ovr", "kingair", "天罚王者审判", "重型黄金圣矛连发（穿透 5 + 暴击提升）", "天罚贯穿", PlayerShot.GOLD_LANCE, 240, 1.34f, 1.06f, "ovr"),
    // Mantis Blade
    ShipWeaponDef("mantis_std", "mantis", "翠绿疾风刃", "高速斜切疾风刃，清理侧翼虫群", "疾风斜切", PlayerShot.MANTIS_BLADE, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("mantis_sig", "mantis", "双镰破风斩", "宽幅双镰横扫（穿透 3 + 命中爆气）", "宽幅贯穿", PlayerShot.MANTIS_SCYTHE, 120, 1.18f, 1.12f, "sig"),
    ShipWeaponDef("mantis_ovr", "mantis", "超载·裂空弧镰", "弯曲内收的交叉弧线翠镰狂斩", "裂空弧线", PlayerShot.MANTIS_SCYTHE, 220, 1.26f, 0.95f, "ovr"),
    // Mecha Duck
    ShipWeaponDef("duck_std", "duck", "弹跳鸭鸭弹", "三向小黄鸭弹，碰壁后二次弹射", "碰壁弹跳", PlayerShot.DUCK_PELLET, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("duck_sig", "duck", "鸭嘴弹·大鸭齐射", "四向大鸭嘴扇形齐射并可多次反弹", "四向弹跳", PlayerShot.DUCK_BIG, 100, 0.96f, 1.04f, "sig"),
    ShipWeaponDef("duck_ovr", "duck", "超载·分裂鸭阵", "大鸭命中目标后分裂出 2 只小黄鸭", "命中分裂", PlayerShot.DUCK_BIG, 200, 1.16f, 1.00f, "ovr"),
    // UFO
    ShipWeaponDef("ufo_std", "ufo", "紫能三联球", "三向紫晶脉冲球配合三颗卫星护航", "卫星伴飞", PlayerShot.UFO_ORB, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("ufo_sig", "ufo", "环绕扩散脉冲", "扇形 6-8 向高能紫球波次推进", "扇形扩散", PlayerShot.UFO_ORB, 130, 0.84f, 1.12f, "sig"),
    ShipWeaponDef("ufo_ovr", "ufo", "引力折跃核心", "高速四联紫球外加中心强追踪主炮", "混合追踪", PlayerShot.UFO_ORB, 230, 1.08f, 0.90f, "ovr"),
    // Coffin Ship
    ShipWeaponDef("coffin_std", "coffin", "冥界圣印·双联", "高速紫光十字弹精准破甲", "高速圣印", PlayerShot.CROSS, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("coffin_sig", "coffin", "碎裂重压墓碑", "厚重墓碑贯穿并在命中时爆裂 4 发圣印", "碎裂散射", PlayerShot.TOMBSTONE, 130, 1.28f, 1.22f, "sig"),
    ShipWeaponDef("coffin_ovr", "coffin", "怨灵追魂火", "双发十字印 + 强追踪幽灵苍炎", "追踪苍炎", PlayerShot.GHOST_FLAME, 220, 1.12f, 1.00f, "ovr"),
    // Prism Valkyrie
    ShipWeaponDef("prism_std", "prism", "棱镜折射激光", "双发水晶激光，命中目标后左右折射分裂", "折射分裂", PlayerShot.PRISM_BEAM, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("prism_sig", "prism", "五棱炫光阵", "扇形五束折射激光全屏覆盖", "扇形折射", PlayerShot.PRISM_BEAM, 160, 0.86f, 1.04f, "sig"),
    ShipWeaponDef("prism_ovr", "prism", "超载·钻石聚束", "四联高穿透棱镜极光并二次折射", "高穿折射", PlayerShot.PRISM_BEAM, 280, 1.22f, 0.92f, "ovr"),
    // Abyss Leviathan
    ShipWeaponDef("leviathan_std", "leviathan", "虚空暗影球", "发射扭曲重力的暗紫球（轻微牵引周围小怪）", "重力牵引", PlayerShot.VOID_ORB, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("leviathan_sig", "leviathan", "坍缩双星球", "重型引力双星球，命中引爆暗影震荡波", "范围坍缩", PlayerShot.VOID_ORB, 180, 1.24f, 1.14f, "sig"),
    ShipWeaponDef("leviathan_ovr", "leviathan", "超载·深渊涡旋", "三联重力球外加追踪虚空核心弹", "牵引追踪", PlayerShot.VOID_ORB, 300, 1.15f, 0.94f, "ovr"),
    // Supernova Seraph
    ShipWeaponDef("seraph_std", "seraph", "天使圣羽·双联", "双联神圣光羽，每 40 击回复 1 生命", "圣愈光羽", PlayerShot.SERAPH_FEATHER, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("seraph_sig", "seraph", "炽翼四羽齐射", "四道黄金青翼圣羽均衡压制", "四羽扇射", PlayerShot.SERAPH_FEATHER, 200, 0.95f, 1.04f, "sig"),
    ShipWeaponDef("seraph_ovr", "seraph", "超新星·永恒之光", "三联高穿圣羽 + 卫星羽炮稳定连携", "圣愈连携", PlayerShot.SERAPH_FEATHER, 320, 1.15f, 0.96f, "ovr"),
    // Zheng·Mk-I (开发者)
    ShipWeaponDef("zheng_std", "zheng", "天穹磁轨·双联", "高速穿透青金磁轨弹配双浮游炮点射", "穿透磁轨", PlayerShot.ZHENG_RAIL, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("zheng_sig", "zheng", "电弧脉冲刃阵", "四向极光脉冲刃，碰壁反弹且附带电弧", "反弹电弧", PlayerShot.ZHENG_BLADE, 140, 0.92f, 0.98f, "sig"),
    ShipWeaponDef("zheng_ovr", "zheng", "超载·天基重炮", "三道高伤穿甲磁轨配天罚追踪斩击", "穿甲重炮", PlayerShot.ZHENG_RAIL, 260, 1.30f, 0.94f, "ovr"),
    // Kagero-焦01号 (开发者)
    ShipWeaponDef("kagero_std", "kagero", "阳炎苦无·三连", "三向炽红忍者苦无配双赤影分身同步齐射", "分身忍镖", PlayerShot.KAGERO_KUNAI, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("kagero_sig", "kagero", "烈焰反弹忍刃", "四向灼热炎刃，碰壁反弹 2 次并灼烧爆炸", "弹射炎刃", PlayerShot.KAGERO_FLAME, 150, 0.96f, 0.98f, "sig"),
    ShipWeaponDef("kagero_ovr", "kagero", "超载·千本红莲", "高射速五向穿甲苦无混编赤焰忍刃", "红莲忍阵", PlayerShot.KAGERO_KUNAI, 260, 1.24f, 0.92f, "ovr"),
    // Full-全01 (开发者)
    ShipWeaponDef("full_std", "full", "全装重炮·双联", "高伤爆破钛金重炮附带范围溅射震荡波", "溅射重炮", PlayerShot.FULL_CANNON, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("full_sig", "full", "翡翠超导贯穿束", "三道高能翡翠激光贯穿 4 个敌机并附带电弧", "多段贯穿", PlayerShot.FULL_BEAM, 160, 1.08f, 1.04f, "sig"),
    ShipWeaponDef("full_ovr", "full", "超载·饱和火力网", "重炮齐射混编三联翡翠光束覆盖全屏", "重装饱和", PlayerShot.FULL_CANNON, 280, 1.32f, 0.94f, "ovr"),
    // 吱字形 1耗 (超级开发者)
    ShipWeaponDef("zzx_std", "zhizixing", "鼠皇超维轨炮", "五道七彩超导轨炮贯穿敌阵并引动 3 跳电弧", "七彩电弧", PlayerShot.RAT_HYPER_RAIL, 0, 1.00f, 1.00f, "std"),
    ShipWeaponDef("zzx_sig", "zhizixing", "量子引力奇点", "高能紫金等离子球牵引周围敌机并溅射爆破", "奇点牵引", PlayerShot.RAT_PLASMA_ORB, 180, 1.18f, 1.02f, "sig"),
    ShipWeaponDef("zzx_ovr", "zhizixing", "终焉·鼠皇仲裁", "超维轨炮四连配全弹道追踪等离子核心", "全游最强", PlayerShot.RAT_HYPER_RAIL, 320, 1.38f, 0.88f, "ovr")
)

internal fun tryRedeemCode(save: GoziWarSave, rawCode: String): Pair<GoziWarSave?, String> {
    val clean = rawCode.trim().uppercase()
    if (clean.isEmpty()) return null to "请输入兑换码"
    val def = DEVELOPER_REDEEM_CODES.firstOrNull { it.code == clean }
        ?: return null to "无效兑换码：$clean"
    val unlocked = safeUnlockedShips(save)
    val redeemed = (save.redeemedCodes as List<String>?) ?: emptyList()
    if (unlocked.contains(def.shipId) && redeemed.contains(def.code)) {
        return null to "「${def.title}」已解锁过"
    }
    val updated = save.copy(
        redeemedCodes = (redeemed + def.code).distinct(),
        unlockedShips = (unlocked + def.shipId).distinct(),
        shipLevels = safeShipLevels(save) + (def.shipId to (safeShipLevels(save)[def.shipId] ?: 1)),
        selectedShip = def.shipId
    )
    return updated to "兑换成功！已解锁并装备「${def.title}」"
}

internal fun weaponsForShip(shipId: String): List<ShipWeaponDef> =
    WAR_SHIP_WEAPONS.filter { it.shipId == shipId }

@Suppress("USELESS_CAST", "UNCHECKED_CAST")
internal fun safeUnlockedShipWeapons(save: GoziWarSave): List<String> =
    (save.unlockedShipWeapons as List<String>?) ?: emptyList()

@Suppress("USELESS_CAST", "UNCHECKED_CAST")
internal fun safeEquippedShipWeapons(save: GoziWarSave): Map<String, String> =
    (save.equippedShipWeapons as Map<String, String>?) ?: emptyMap()

@Suppress("USELESS_CAST", "UNCHECKED_CAST")
internal fun safeShipWeaponLevels(save: GoziWarSave): Map<String, Int> =
    (save.shipWeaponLevels as Map<String, Int>?) ?: emptyMap()

internal fun isShipWeaponUnlocked(save: GoziWarSave, w: ShipWeaponDef): Boolean =
    w.unlockCost <= 0 || safeUnlockedShipWeapons(save).contains(w.id)

internal fun getEquippedShipWeapon(save: GoziWarSave, shipId: String): ShipWeaponDef {
    val list = weaponsForShip(shipId)
    val eqId = safeEquippedShipWeapons(save)[shipId]
    val found = list.firstOrNull { it.id == eqId }
    return if (found != null && isShipWeaponUnlocked(save, found)) found else list.first()
}

internal fun getShipWeaponLevel(save: GoziWarSave, weaponId: String): Int =
    (safeShipWeaponLevels(save)[weaponId] ?: 1).coerceIn(1, 5)

internal val WAR_ARMORS = listOf(
    WarArmorDef("leaf_vest", "树叶背心", "+20 生命 · +2 防御", 0, 20, 0, 2),
    WarArmorDef("cloud_coat", "云雾风衣", "+45 生命 · +35 护盾 · +4 防御", 100, 45, 35, 4),
    WarArmorDef("obsidian_mail", "石墨战甲", "+80 生命 · +60 护盾 · +7 防御", 220, 80, 60, 7),
    WarArmorDef("aether_aegis", "苍穹以太甲", "+120 生命 · +95 护盾 · +11 防御", 380, 120, 95, 11),
    WarArmorDef("void_plate", "虚空圣装", "+170 生命 · +135 护盾 · +16 防御", 560, 170, 135, 16)
)

internal val WAR_CHARMS = listOf(
    WarCharmDef("star_compass", "星轨罗盘", "+8% 暴击率 · +10% 必杀充能", 0, 0.08f, 0f, false, 3.5f, ultChargeMul = 1.10f),
    WarCharmDef("magnet_jade", "吸果灵玉", "自动吸附掉落 · +14% 暴击 · +20% 金币", 120, 0.14f, 0.05f, true, 4.5f, coinBonusMul = 1.20f),
    WarCharmDef("crimson_fang", "绯红吸血獠牙", "击杀回血 +3 · 命中Boss回血 · +12% 暴击", 180, 0.12f, 0.04f, false, 4.0f, lifestealOnKill = 3),
    WarCharmDef("chrono_badge", "极速徽章", "+22% 射速 · +20% 暴击 · 自动吸附", 240, 0.20f, 0.22f, true, 8.0f),
    WarCharmDef("prism_lens", "暴击棱镜", "+34% 暴击 · +8% 射速 · +15% 充能", 260, 0.34f, 0.08f, false, 4.5f, ultChargeMul = 1.15f),
    WarCharmDef("aegis_core", "神盾超容核", "极速回盾 13/s · 快速重启护盾 · 自动吸附", 280, 0.10f, 0.04f, true, 13.0f),
    WarCharmDef("void_hourglass", "时滞怀表", "敌弹减速 14% · 受击判定 -22% · +12% 暴击", 320, 0.12f, 0.05f, false, 5.5f, bulletSlowMul = 0.86f, hitboxBonusScale = 0.78f),
    WarCharmDef("nova_capacitor", "超新星电容", "必杀充能 +45% · +16% 射速 · +15% 暴击", 360, 0.15f, 0.16f, true, 6.5f, ultChargeMul = 1.45f)
)

internal val WAR_BOSSES = mapOf(
    "slime_king" to BossDef(
        id = "slime_king",
        name = "史莱姆王",
        title = "旋转木马守护者",
        world = 1,
        artRes = R.drawable.boss_slime_king,
        hp = 16000,
        drawWidthDp = 120f,
        isFinal = false,
        phaseNames = listOf("王冠弹跳", "粘液狂潮"),
        introLines = listOf("咕噜噜……谁敢打扰旋转木马！", "尝尝王冠史莱姆的弹力吧！"),
        phaseLines = listOf("分裂吧，小家伙们！"),
        defeatLine = "史莱姆王：咕噜……化掉啦……"
    ),
    "eye_flower" to BossDef(
        id = "eye_flower",
        name = "魔眼花",
        title = "荆棘马戏棚之主",
        world = 1,
        artRes = R.drawable.boss_eye_flower,
        hp = 22000,
        drawWidthDp = 120f,
        isFinal = false,
        phaseNames = listOf("花瓣舞曲", "双生魔眼"),
        introLines = listOf("千眼注视着你……无处可逃！", "在荆棘与花瓣中起舞吧！"),
        phaseLines = listOf("双生花涡，绽放！"),
        defeatLine = "魔眼花：花瓣……枯萎了……"
    ),
    "crimson_witch" to BossDef(
        id = "crimson_witch",
        name = "绯月魔女",
        title = "世界1 终极Boss",
        world = 1,
        artRes = R.drawable.boss_crimson_witch,
        hp = 38000,
        drawWidthDp = 170f,
        isFinal = true,
        phaseNames = listOf("月影降临", "血月之瞳", "永夜终章"),
        introLines = listOf("这片夜空……也将属于我。", "血色之月下，奏响终焉的圆舞曲吧！"),
        phaseLines = listOf("血月之瞳，睁开！", "永夜终章——漫天月华，倾泻而下！"),
        defeatLine = "绯月魔女：红月……竟被你们击碎了……"
    ),
    "clock_reaper" to BossDef(
        id = "clock_reaper",
        name = "时钟死神",
        title = "停摆钟楼守望者",
        world = 2,
        artRes = R.drawable.boss_clock_reaper,
        hp = 34000,
        drawWidthDp = 120f,
        isFinal = false,
        phaseNames = listOf("指针逼近", "时停幻影"),
        introLines = listOf("你的时间，即将归零。", "听见钟摆倒计时的声音了吗？"),
        phaseLines = listOf("时间停滞！"),
        defeatLine = "时钟死神：齿轮……卡住了……"
    ),
    "holy_angel" to BossDef(
        id = "holy_angel",
        name = "圣光天使",
        title = "圣光阶梯裁决者",
        world = 2,
        artRes = R.drawable.boss_holy_angel,
        hp = 42000,
        drawWidthDp = 120f,
        isFinal = false,
        phaseNames = listOf("神阶降临", "十字圣裁"),
        introLines = listOf("凡人，止步于天穹神阶。", "接受圣光柱的洗礼吧！"),
        phaseLines = listOf("圣光裁决！"),
        defeatLine = "圣光天使：光芒……竟然熄灭了……"
    ),
    "moyin" to BossDef(
        id = "moyin",
        name = "末阴从前",
        title = "世界2 终极Boss",
        world = 2,
        artRes = R.drawable.boss_moyin,
        hp = 58000,
        drawWidthDp = 170f,
        isFinal = true,
        phaseNames = listOf("时砂初现", "千眼凝视", "时间回溯"),
        introLines = listOf("过去与未来，皆在此刻凝固。", "在沙漏与指针之间迷失吧。"),
        phaseLines = listOf("千眼凝视，时之指针转动！", "时间回溯——一切重演！"),
        defeatLine = "末阴从前：时间……终于恢复流动了……"
    ),
    "dreadnought" to BossDef(
        id = "dreadnought",
        name = "虚空无畏战舰",
        title = "无尽20波 · 遮天母舰",
        world = 2,
        artRes = R.drawable.boss_dreadnought,
        hp = 92000,
        drawWidthDp = 360f,
        isFinal = true,
        phaseNames = listOf("舱门开启", "全舰齐射", "过载歼灭"),
        introLines = listOf("警告：检测到遮天母舰正在迫近！", "虚空无畏战舰封锁全空域，派遣护卫舰队！"),
        phaseLines = listOf("战舰机库全开，大量敌机出舱！", "主炮反应炉超载——准备迎接饱和轰炸！"),
        defeatLine = "虚空无畏战舰：反应堆失控……全舰解体！"
    )
)

internal val WAR_STAGES = listOf(
    StageDef("1-1", 1, 1, "午夜检票口", "4 波虫群、幽灵与分裂史莱姆", 4, listOf(0, 1, 8), null, 40),
    StageDef("1-2", 1, 2, "旋转木马", "3 波敌群 + 史莱姆王重压弹跳", 3, listOf(0, 1, 2, 8), "slime_king", 60),
    StageDef("1-3", 1, 3, "摩天轮之巅", "5 波自爆蝠与俯冲蜂高空突袭", 5, listOf(0, 1, 2, 4, 7, 8), null, 50),
    StageDef("1-4", 1, 4, "荆棘马戏棚", "4 波护盾重装 + 魔眼花荆棘牢笼", 4, listOf(0, 1, 2, 4, 6, 7, 8), "eye_flower", 80),
    StageDef("1-5", 1, 5, "绯月城堡", "4 波血月近卫 + 绯月魔女三阶段", 4, listOf(0, 1, 2, 4, 6, 7, 8), "crimson_witch", 150),

    StageDef("2-1", 2, 1, "云海回廊", "5 波激光炮台与护盾龟重防阵", 5, listOf(0, 1, 2, 4, 6, 9), null, 70),
    StageDef("2-2", 2, 2, "停摆钟楼", "4 波布雷机封锁 + 时钟死神时停", 4, listOf(0, 1, 2, 4, 6, 9, 10), "clock_reaper", 100),
    StageDef("2-3", 2, 3, "浮空神殿", "5 波狙击眼与激光炮台交叉封锁", 5, listOf(0, 1, 2, 4, 5, 6, 9, 10), null, 90),
    StageDef("2-4", 2, 4, "圣光阶梯", "4 波全编队压境 + 圣光天使十字圣柱", 4, listOf(0, 1, 2, 4, 5, 6, 7, 9, 10), "holy_angel", 130),
    StageDef("2-5", 2, 5, "星盘祭坛", "5 波终焉护卫 + 末阴从前时间回溯", 5, listOf(0, 1, 2, 4, 5, 6, 7, 9, 10), "moyin", 250)
)

@Suppress("USELESS_CAST", "UNCHECKED_CAST")
internal fun safeUnlockedShips(save: GoziWarSave): List<String> =
    (save.unlockedShips as List<String>?) ?: listOf("fishjet")

@Suppress("USELESS_CAST", "UNCHECKED_CAST")
internal fun safeShipLevels(save: GoziWarSave): Map<String, Int> =
    (save.shipLevels as Map<String, Int>?) ?: mapOf("fishjet" to 1)

@Suppress("USELESS_CAST", "UNCHECKED_CAST")
internal fun safeClearedStages(save: GoziWarSave): List<String> =
    (save.clearedStages as List<String>?) ?: emptyList()

@Suppress("USELESS_CAST", "UNCHECKED_CAST")
internal fun safeStageStars(save: GoziWarSave): Map<String, Int> =
    (save.stageStars as Map<String, Int>?) ?: emptyMap()

@Suppress("USELESS_CAST", "UNCHECKED_CAST")
internal fun safeDefeatedBosses(save: GoziWarSave): List<String> =
    (save.defeatedBosses as List<String>?) ?: emptyList()

@Suppress("USELESS_CAST", "UNCHECKED_CAST")
internal fun safeClaimedDiamondMilestones(save: GoziWarSave): List<String> =
    (save.claimedDiamondMilestones as List<String>?) ?: emptyList()

internal fun isShipUnlocked(save: GoziWarSave, shipId: String): Boolean =
    safeUnlockedShips(save).contains(shipId)

internal fun isWorld2Unlocked(save: GoziWarSave): Boolean =
    safeClearedStages(save).contains("1-5")

internal fun isEndlessUnlocked(save: GoziWarSave): Boolean =
    safeClearedStages(save).contains("1-5")

internal fun isStageUnlocked(save: GoziWarSave, stageId: String): Boolean {
    val idx = WAR_STAGES.indexOfFirst { it.id == stageId }
    if (idx <= 0) return idx == 0
    val prev = WAR_STAGES[idx - 1]
    return safeClearedStages(save).contains(prev.id)
}

internal fun computeWarStats(save: GoziWarSave): WarPlayerStats {
    val ship = WAR_SHIPS.firstOrNull { it.id == save.selectedShip } ?: WAR_SHIPS.first()
    val weapon = getEquippedShipWeapon(save, ship.id)
    val wLv = getShipWeaponLevel(save, weapon.id)
    val armor = WAR_ARMORS.firstOrNull { it.id == save.equippedArmor } ?: WAR_ARMORS.first()
    val charm = WAR_CHARMS.firstOrNull { it.id == save.equippedCharm } ?: WAR_CHARMS.first()
    val sLv = (safeShipLevels(save)[ship.id] ?: 1).coerceIn(1, 5)
    val dmg = (ship.baseDmg * (1f + 0.18f * (sLv - 1)) * (1f + 0.15f * (wLv - 1)) * weapon.dmgMult).roundToInt().coerceAtLeast(1)
    val interval = (ship.baseInterval * weapon.intervalMult * (1f - charm.fireRateBonus)).coerceAtLeast(0.08f)
    return WarPlayerStats(
        shipId = ship.id,
        shipName = ship.name,
        shipShortName = ship.shortName,
        isDeveloperShip = ship.isDeveloperShip,
        isSuperDeveloperShip = ship.isSuperDeveloperShip,
        shipLevel = sLv,
        weaponId = weapon.id,
        weaponName = weapon.name,
        weaponLevel = wLv,
        weaponModeTag = weapon.modeTag,
        ultName = ship.ultName,
        maxHp = (100 + armor.bonusHp + ship.hpBonus).coerceAtLeast(30),
        maxShield = armor.bonusShield,
        defense = armor.defense,
        damage = dmg,
        fireInterval = interval,
        specialCooldown = ship.specialCooldown,
        critChance = (0.06f + charm.bonusCrit).coerceIn(0f, 0.75f),
        hasMagnet = charm.magnet,
        shieldRegenRate = if (armor.bonusShield > 0) charm.shieldRegenRate else 0f,
        hitboxScale = ship.hitboxScale * charm.hitboxBonusScale,
        ultChargeMul = charm.ultChargeMul,
        lifestealOnKill = charm.lifestealOnKill,
        bulletSlowMul = charm.bulletSlowMul,
        coinBonusMul = charm.coinBonusMul
    )
}

internal fun shipQuote(shipId: String, event: String): String? = when (event) {
    "start" -> when (shipId) {
        "goziwar" -> "粉彩超电磁少女，闪耀登场！"
        "neko" -> "Neko-邱01，幻影展开！"
        "laozhang" -> "老张一号，王牌机甲出动！"
        "zheng" -> "Zheng·Mk-I，磁轨预热完成！"
        "kagero" -> "Kagero-焦01号，阳炎化影！"
        "full" -> "Full-全01，全武装解除锁定！"
        "zhizixing" -> "吱字形 1耗——超维模式全开！"
        "prism" -> "棱镜折射校准完毕！"
        "leviathan" -> "深渊重力场，启动。"
        "seraph" -> "炽天之翼，降临星域！"
        "duck" -> "嘎嘎！全速出击！"
        "ufo" -> "星际信号已接入……"
        "coffin" -> "冥火点亮，出发。"
        else -> "全速前进，准备迎敌！"
    }
    "boss" -> if (shipId == "laozhang") "老张见过大场面，兄弟们跟我上！" else "高能反应！小心弹幕！"
    "lowhp" -> if (shipId == "laozhang") "机身受损，还能坚持！" else "警报！装甲受损！"
    "burst" -> {
        val ship = WAR_SHIPS.firstOrNull { it.id == shipId }
        if (ship != null) "${ship.ultName}——！！" else "爆发清屏！"
    }
    "combo25" -> if (shipId == "laozhang") "手感来了！" else "连击势不可挡！"
    "bossdown" -> if (shipId == "laozhang") "收工，回家吃饭。" else "目标击破！漂亮！"
    else -> null
}

internal val XUNMENG_ENTER_LINES = arrayOf(
    "上课铃响了，都给我坐好！",
    "又是你？作业写完了吗？",
    "今天听写，错一个罚抄十遍！"
)
internal val XUNMENG_ENRAGE_LINES = arrayOf(
    "好啊，敢在我课上捣乱！",
    "全班起立——不，就你！",
    "我真的生气了！"
)
internal val XUNMENG_DASH_LINES = arrayOf("别跑！", "站住！")
internal val XUNMENG_IDLE_LINES = arrayOf(
    "专心！",
    "后排那位，看黑板！",
    "这题考过八百遍了！"
)

@Immutable
internal data class BattleArtCache(
    val ships: Map<String, ImageBitmap>,
    val bosses: Map<String, ImageBitmap>,
    val bgWorld1: ImageBitmap,
    val bgWorld2: ImageBitmap,
    val bgHome: ImageBitmap,
    val titleLogo: ImageBitmap,
    val sprites: PixelSpriteBank
)

@Composable
internal fun rememberBattleArtCache(): BattleArtCache {
    val goziwar = ImageBitmap.imageResource(R.drawable.ship_goziwar)
    val neko = ImageBitmap.imageResource(R.drawable.ship_neko)
    val fishjet = ImageBitmap.imageResource(R.drawable.ship_fishjet)
    val kingair = ImageBitmap.imageResource(R.drawable.ship_kingair)
    val mantis = ImageBitmap.imageResource(R.drawable.ship_mantis)
    val duck = ImageBitmap.imageResource(R.drawable.ship_duck)
    val ufo = ImageBitmap.imageResource(R.drawable.ship_ufo)
    val coffin = ImageBitmap.imageResource(R.drawable.ship_coffin)
    val prism = ImageBitmap.imageResource(R.drawable.ship_prism)
    val leviathan = ImageBitmap.imageResource(R.drawable.ship_leviathan)
    val seraph = ImageBitmap.imageResource(R.drawable.ship_seraph)
    val laozhang = ImageBitmap.imageResource(R.drawable.ship_laozhang)
    val zheng = ImageBitmap.imageResource(R.drawable.ship_zheng)
    val kagero = ImageBitmap.imageResource(R.drawable.ship_kagero)
    val full = ImageBitmap.imageResource(R.drawable.ship_full)
    val zhizixing = ImageBitmap.imageResource(R.drawable.ship_zhizixing)

    val slimeKing = ImageBitmap.imageResource(R.drawable.boss_slime_king)
    val eyeFlower = ImageBitmap.imageResource(R.drawable.boss_eye_flower)
    val crimsonWitch = ImageBitmap.imageResource(R.drawable.boss_crimson_witch)
    val clockReaper = ImageBitmap.imageResource(R.drawable.boss_clock_reaper)
    val holyAngel = ImageBitmap.imageResource(R.drawable.boss_holy_angel)
    val moyin = ImageBitmap.imageResource(R.drawable.boss_moyin)
    val dreadnought = ImageBitmap.imageResource(R.drawable.boss_dreadnought)

    val bg1 = ImageBitmap.imageResource(R.drawable.bg_world1)
    val bg2 = ImageBitmap.imageResource(R.drawable.bg_world2)
    val bgHome = ImageBitmap.imageResource(R.drawable.bg_home)
    val titleLogo = ImageBitmap.imageResource(R.drawable.goziwar_title_logo)

    return remember(
        goziwar, neko, fishjet, kingair, mantis, duck, ufo, coffin,
        prism, leviathan, seraph, laozhang, zheng, kagero, full, zhizixing,
        slimeKing, eyeFlower, crimsonWitch, clockReaper, holyAngel, moyin, dreadnought,
        bg1, bg2, bgHome, titleLogo
    ) {
        BattleArtCache(
            ships = mapOf(
                "goziwar" to goziwar,
                "neko" to neko,
                "fishjet" to fishjet,
                "kingair" to kingair,
                "mantis" to mantis,
                "duck" to duck,
                "ufo" to ufo,
                "coffin" to coffin,
                "prism" to prism,
                "leviathan" to leviathan,
                "seraph" to seraph,
                "laozhang" to laozhang,
                "zheng" to zheng,
                "kagero" to kagero,
                "full" to full,
                "zhizixing" to zhizixing
            ),
            bosses = mapOf(
                "slime_king" to slimeKing,
                "eye_flower" to eyeFlower,
                "crimson_witch" to crimsonWitch,
                "clock_reaper" to clockReaper,
                "holy_angel" to holyAngel,
                "moyin" to moyin,
                "dreadnought" to dreadnought
            ),
            bgWorld1 = bg1,
            bgWorld2 = bg2,
            bgHome = bgHome,
            titleLogo = titleLogo,
            sprites = buildPixelSpriteBank()
        )
    }
}
