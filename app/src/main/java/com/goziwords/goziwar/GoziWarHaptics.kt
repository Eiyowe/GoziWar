package com.goziwords.goziwar

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Collections

class GoziWarHaptics(context: Context) {
    private val appCtx = context.applicationContext
    private val vibrator: Vibrator? = run {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
    private val hasVibrator = vibrator?.hasVibrator() == true
    private val hasAmplitude = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator?.hasAmplitudeControl() == true

    private var hostView: View? = null
    var enabled: Boolean = true
    var soundEnabled: Boolean = true

    private val loadedSfx = Collections.synchronizedSet(mutableSetOf<Int>())
    private val soundPool: SoundPool? = try {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()
            .apply {
                setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) loadedSfx.add(sampleId)
                }
            }
    } catch (_: Throwable) {
        null
    }

    private val sfxTick: Int = loadRawSfx(R.raw.sfx_tick)
    private val sfxTap: Int = loadRawSfx(R.raw.sfx_tap)
    private val sfxSuccess: Int = loadRawSfx(R.raw.sfx_success)
    private val sfxSoftWarn: Int = loadRawSfx(R.raw.sfx_soft_warn)
    private val sfxAccent: Int = loadRawSfx(R.raw.sfx_accent)

    private fun loadRawSfx(resId: Int): Int {
        return try {
            soundPool?.load(appCtx, resId, 1) ?: 0
        } catch (_: Throwable) {
            0
        }
    }

    private fun playSfx(soundId: Int, volume: Float, rate: Float = 1.0f) {
        if (!soundEnabled || soundId == 0 || !loadedSfx.contains(soundId)) return
        try {
            soundPool?.play(soundId, volume, volume, 1, 0, rate)
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            soundPool?.release()
        } catch (_: Throwable) {
        }
    }

    fun attachView(view: View) {
        hostView = view
    }

    fun tick(withSound: Boolean = true) {
        if (withSound) playSfx(sfxTick, 0.26f, 1.0f)
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && playPrimitives(
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK to 0.42f
            )
        ) return
        val flag = HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
        val ok = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            performView(HapticFeedbackConstants.SEGMENT_FREQUENT_TICK, flag)
        } else {
            performView(HapticFeedbackConstants.CLOCK_TICK, flag)
        }
        if (!ok) vibrateOneShot(8L, 85)
    }

    fun tap() {
        playSfx(sfxTap, 0.34f, 1.0f)
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && playPrimitives(
                VibrationEffect.Composition.PRIMITIVE_CLICK to 0.58f
            )
        ) return
        val ok = performView(
            HapticFeedbackConstants.CONTEXT_CLICK,
            HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
        )
        if (!ok) vibrateOneShot(12L, 130)
    }

    fun success(withSound: Boolean = true) {
        if (withSound) playSfx(sfxSuccess, 0.30f, 1.0f)
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasVibrator) {
            try {
                if (vibrator?.areAllPrimitivesSupported(
                        VibrationEffect.Composition.PRIMITIVE_TICK,
                        VibrationEffect.Composition.PRIMITIVE_CLICK
                    ) == true
                ) {
                    val comp = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f, 45)
                        .compose()
                    vibrateEffect(comp)
                    return
                }
            } catch (_: Throwable) {
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            performView(HapticFeedbackConstants.CONFIRM, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        ) return
        vibrateWaveform(longArrayOf(0L, 12L, 46L, 18L), intArrayOf(0, 140, 0, 220), 20L)
    }

    fun softWarn(withSound: Boolean = true) {
        if (withSound) playSfx(sfxSoftWarn, 0.28f, 1.0f)
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && playPrimitives(
                VibrationEffect.Composition.PRIMITIVE_THUD to 0.65f
            )
        ) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            performView(HapticFeedbackConstants.REJECT, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        ) return
        vibrateWaveform(longArrayOf(0L, 18L, 34L, 14L), intArrayOf(0, 165, 0, 110), 22L)
    }

    fun accent() {
        playSfx(sfxAccent, 0.34f, 1.0f)
        if (!enabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && playPrimitives(
                VibrationEffect.Composition.PRIMITIVE_TICK to 0.65f
            )
        ) return
        val flag = HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
        val ok = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            performView(HapticFeedbackConstants.TOGGLE_ON, flag)
        } else {
            performView(HapticFeedbackConstants.KEYBOARD_TAP, flag)
        }
        if (!ok) vibrateOneShot(10L, 150)
    }

    private fun performView(constant: Int, flags: Int): Boolean {
        val v = hostView ?: return false
        return try {
            v.performHapticFeedback(constant, flags)
        } catch (_: Throwable) {
            false
        }
    }

    private fun playPrimitives(vararg items: Pair<Int, Float>): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !hasVibrator) return false
        val vib = vibrator ?: return false
        return try {
            val ids = items.map { it.first }.toIntArray()
            if (!vib.areAllPrimitivesSupported(*ids)) return false
            val builder = VibrationEffect.startComposition()
            for ((id, scale) in items) {
                builder.addPrimitive(id, scale)
            }
            vibrateEffect(builder.compose())
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun vibrateOneShot(ms: Long, amp: Int) {
        if (!hasVibrator) return
        val vib = vibrator ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val eff = VibrationEffect.createOneShot(
                    ms,
                    if (hasAmplitude) amp.coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
                )
                vibrateEffect(eff)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(ms)
            }
        } catch (_: Throwable) {
        }
    }

    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray, legacyMs: Long) {
        if (!hasVibrator) return
        val vib = vibrator ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val eff = if (hasAmplitude) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                vibrateEffect(eff)
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(legacyMs)
            }
        } catch (_: Throwable) {
        }
    }

    private fun vibrateEffect(effect: VibrationEffect) {
        val vib = vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_TOUCH)
                .build()
            vib.vibrate(effect, attrs)
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(effect)
        }
    }
}

val LocalGoziWarHaptics = staticCompositionLocalOf<GoziWarHaptics?> { null }
