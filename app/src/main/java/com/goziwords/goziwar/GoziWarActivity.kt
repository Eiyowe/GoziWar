package com.goziwords.goziwar

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.gson.Gson

@Immutable
data class GoziWarSave(
    val highScore: Int = 0,
    val coins: Int = 60,
    val diamonds: Int = 0,
    val bossKills: Int = 0,
    val equippedWeapon: String = "banana",
    val equippedArmor: String = "leaf_vest",
    val equippedCharm: String = "star_compass",
    val unlockedWeapons: List<String> = listOf("banana"),
    val unlockedArmors: List<String> = listOf("leaf_vest"),
    val unlockedCharms: List<String> = listOf("star_compass"),
    val weaponLevels: Map<String, Int> = mapOf("banana" to 1),
    val selectedPilot: String = "monkey",
    val unlockedPilots: List<String> = listOf("monkey"),
    val selectedShip: String = "fishjet",
    val unlockedShips: List<String> = listOf("fishjet"),
    val shipLevels: Map<String, Int> = mapOf("fishjet" to 1),
    val clearedStages: List<String> = emptyList(),
    val stageStars: Map<String, Int> = emptyMap(),
    val defeatedBosses: List<String> = emptyList(),
    val claimedDiamondMilestones: List<String> = emptyList(),
    val redeemedCodes: List<String> = emptyList(),
    val equippedShipWeapons: Map<String, String> = emptyMap(),
    val unlockedShipWeapons: List<String> = emptyList(),
    val shipWeaponLevels: Map<String, Int> = emptyMap(),
    val selectedDifficulty: String = "normal",
    val accentId: String = "cyan",
    val hapticEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true
)

private val VALID_CHARM_IDS = setOf(
    "star_compass",
    "magnet_jade",
    "crimson_fang",
    "chrono_badge",
    "prism_lens",
    "aegis_core",
    "void_hourglass",
    "nova_capacitor"
)

@Suppress("USELESS_ELVIS", "UNCHECKED_CAST")
private fun normalizeSave(raw: GoziWarSave): GoziWarSave {
    val oldPilots = (raw.unlockedPilots as List<String>?) ?: listOf("monkey")
    val redeemed = ((raw.redeemedCodes as List<String>?) ?: emptyList())
        .map { it.trim().uppercase() }
        .distinct()
    val redeemedDevShipIds = DEVELOPER_REDEEM_CODES
        .filter { redeemed.contains(it.code) }
        .map { it.shipId }
        .toSet()
    val allDevIds = setOf("goziwar", "neko", "laozhang", "zheng", "kagero", "full", "zhizixing")

    val baseShips = (raw.unlockedShips as List<String>?) ?: listOf("fishjet")
    val mergedShips = buildList {
        add("fishjet")
        baseShips.forEach { id ->
            if (id !in allDevIds && !contains(id)) add(id)
        }
        redeemedDevShipIds.forEach { devId ->
            if (!contains(devId)) add(devId)
        }
    }.distinct()
    val rawShipLevels = (raw.shipLevels as Map<String, Int>?) ?: mapOf("fishjet" to 1)
    val fixedLevels = if (rawShipLevels.containsKey("fishjet")) rawShipLevels else rawShipLevels + ("fishjet" to 1)
    val chosenShip = raw.selectedShip ?: "fishjet"
    val diff = raw.selectedDifficulty ?: "normal"

    val rawCharms = ((raw.unlockedCharms as List<String>?) ?: emptyList()).filter { it != "acorn_bell" && it in VALID_CHARM_IDS }
    val fixedCharms = (listOf("star_compass") + rawCharms).distinct()
    val rawEquippedCharm = raw.equippedCharm ?: "star_compass"
    val fixedEquippedCharm = if (rawEquippedCharm == "acorn_bell" || rawEquippedCharm !in fixedCharms) "star_compass" else rawEquippedCharm

    return raw.copy(
        equippedWeapon = raw.equippedWeapon ?: "banana",
        equippedArmor = raw.equippedArmor ?: "leaf_vest",
        equippedCharm = fixedEquippedCharm,
        unlockedWeapons = (raw.unlockedWeapons as List<String>?) ?: listOf("banana"),
        unlockedArmors = (raw.unlockedArmors as List<String>?) ?: listOf("leaf_vest"),
        unlockedCharms = fixedCharms,
        weaponLevels = (raw.weaponLevels as Map<String, Int>?) ?: mapOf("banana" to 1),
        selectedPilot = raw.selectedPilot ?: "monkey",
        unlockedPilots = oldPilots,
        selectedShip = if (mergedShips.contains(chosenShip)) chosenShip else "fishjet",
        unlockedShips = mergedShips,
        shipLevels = fixedLevels,
        clearedStages = (raw.clearedStages as List<String>?) ?: emptyList(),
        stageStars = (raw.stageStars as Map<String, Int>?) ?: emptyMap(),
        defeatedBosses = (raw.defeatedBosses as List<String>?) ?: emptyList(),
        claimedDiamondMilestones = (raw.claimedDiamondMilestones as List<String>?) ?: emptyList(),
        redeemedCodes = redeemed,
        diamonds = raw.diamonds.coerceAtLeast(0),
        equippedShipWeapons = (raw.equippedShipWeapons as Map<String, String>?) ?: emptyMap(),
        unlockedShipWeapons = (raw.unlockedShipWeapons as List<String>?) ?: emptyList(),
        shipWeaponLevels = (raw.shipWeaponLevels as Map<String, Int>?) ?: emptyMap(),
        selectedDifficulty = if (diff in listOf("normal", "hard", "hell")) diff else "normal",
        accentId = "cyan"
    )
}

class GoziWarRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("goziwar_save_v1", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadSave(): GoziWarSave {
        val raw = prefs.getString("save_json", null) ?: return GoziWarSave()
        return try {
            val parsed = gson.fromJson(raw, GoziWarSave::class.java) ?: GoziWarSave()
            normalizeSave(parsed)
        } catch (_: Exception) {
            GoziWarSave()
        }
    }

    fun writeSave(save: GoziWarSave) {
        prefs.edit().putString("save_json", gson.toJson(save)).apply()
    }
}

class GoziWarActivity : ComponentActivity() {
    private lateinit var repo: GoziWarRepository
    private lateinit var haptics: GoziWarHaptics
    private lateinit var audio: GoziWarAudio

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = GoziWarRepository(this)
        haptics = GoziWarHaptics(this)
        audio = GoziWarAudio(this)

        val darkStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = darkStyle, navigationBarStyle = darkStyle)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        setContent {
            var save by remember { mutableStateOf(repo.loadSave()) }
            val colors = remember { buildGoziWarColors() }

            val view = LocalView.current
            SideEffect {
                haptics.attachView(view)
                haptics.enabled = save.hapticEnabled
                haptics.soundEnabled = save.soundEnabled
                audio.setSfxEnabled(save.soundEnabled)
                audio.setMusicEnabled(save.musicEnabled)
            }
            DisposableEffect(Unit) {
                onDispose {
                    haptics.release()
                    audio.release()
                }
            }

            CompositionLocalProvider(
                LocalGoziWarColors provides colors,
                LocalGoziWarHaptics provides haptics,
                LocalGoziWarAudio provides audio
            ) {
                GoziWarScreen(
                    save = save,
                    onUpdateSave = { updated ->
                        save = updated
                        repo.writeSave(updated)
                    },
                    onExitApp = { finish() }
                )
            }
        }
    }
}
