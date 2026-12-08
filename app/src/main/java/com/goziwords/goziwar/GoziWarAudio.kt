package com.goziwords.goziwar

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.SystemClock
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.File
import java.io.FileOutputStream
import java.util.EnumMap
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.pow
import kotlin.math.roundToInt

internal enum class GwSfx {
    SHOOT,
    ENEMY_HIT,
    EXPLODE_S,
    EXPLODE_L,
    COIN,
    HEAL,
    POWERUP,
    PLAYER_HURT,
    ULT,
    BOSS_WARN,
    PHASE,
    STAGE_CLEAR,
    GAME_OVER,
    UI_CLICK,
    PAUSE
}

internal enum class GwTrack {
    HOME,
    WORLD1,
    WORLD2,
    BOSS
}

internal val LocalGoziWarAudio = staticCompositionLocalOf<GoziWarAudio?> { null }

internal class GoziWarAudio(context: Context) {
    private val appCtx = context.applicationContext
    private val sampleRate = 22050

    @Volatile
    private var sfxEnabled = true

    @Volatile
    private var musicEnabled = true

    @Volatile
    private var released = false

    @Volatile
    private var paused = false

    @Volatile
    private var desiredTrack: GwTrack? = null

    private var soundPool: SoundPool? = null
    private val sfxIds = EnumMap<GwSfx, Int>(GwSfx::class.java)
    private val lastSfxMs = ConcurrentHashMap<GwSfx, Long>()

    private val musicLock = Any()
    private var mediaPlayer: MediaPlayer? = null
    private var currentResId: Int? = null

    init {
        initSfxAsync()
    }

    fun setSfxEnabled(enabled: Boolean) {
        sfxEnabled = enabled
    }

    fun setMusicEnabled(enabled: Boolean) {
        if (musicEnabled == enabled) return
        musicEnabled = enabled
        syncMusicState()
    }

    fun playTrack(track: GwTrack) {
        desiredTrack = track
        syncMusicState()
    }

    fun pause() {
        paused = true
        syncMusicState()
    }

    fun resume() {
        paused = false
        syncMusicState()
    }

    fun play(sfx: GwSfx) {
        if (released || !sfxEnabled) return
        val now = SystemClock.uptimeMillis()
        val throttleMs = when (sfx) {
            GwSfx.SHOOT -> 90L
            GwSfx.ENEMY_HIT -> 50L
            else -> 0L
        }
        if (throttleMs > 0L) {
            val prev = lastSfxMs[sfx] ?: 0L
            if (now - prev < throttleMs) return
        }
        lastSfxMs[sfx] = now
        val id = sfxIds[sfx] ?: return
        if (id == 0) return
        val vol = when (sfx) {
            GwSfx.SHOOT -> 0.25f
            GwSfx.ENEMY_HIT -> 0.28f
            GwSfx.UI_CLICK -> 0.38f
            GwSfx.COIN -> 0.42f
            else -> 0.50f
        }
        try {
            soundPool?.play(id, vol, vol, 1, 0, 1.0f)
        } catch (_: Throwable) {
        }
    }

    fun release() {
        released = true
        synchronized(musicLock) {
            releasePlayerLocked()
        }
        try {
            soundPool?.release()
        } catch (_: Throwable) {
        }
        soundPool = null
    }

    private fun trackToResId(track: GwTrack): Int = when (track) {
        GwTrack.HOME -> R.raw.bgm_home
        GwTrack.WORLD1, GwTrack.WORLD2 -> R.raw.bgm_stage
        GwTrack.BOSS -> R.raw.bgm_boss
    }

    private fun releasePlayerLocked() {
        try {
            mediaPlayer?.stop()
        } catch (_: Throwable) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Throwable) {
        }
        mediaPlayer = null
        currentResId = null
    }

    private fun syncMusicState() {
        synchronized(musicLock) {
            if (released) {
                releasePlayerLocked()
                return
            }
            val track = desiredTrack
            if (paused || !musicEnabled || track == null) {
                try {
                    if (mediaPlayer?.isPlaying == true) {
                        mediaPlayer?.pause()
                    }
                } catch (_: Throwable) {
                }
                return
            }

            val targetRes = trackToResId(track)
            if (targetRes == currentResId && mediaPlayer != null) {
                try {
                    if (mediaPlayer?.isPlaying != true) {
                        mediaPlayer?.start()
                    }
                } catch (_: Throwable) {
                    releasePlayerLocked()
                }
                if (mediaPlayer != null) return
            }

            releasePlayerLocked()
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    val afd = appCtx.resources.openRawResourceFd(targetRes)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    isLooping = true
                    setVolume(0.55f, 0.55f)
                    prepare()
                    start()
                }
                mediaPlayer = mp
                currentResId = targetRes
            } catch (_: Throwable) {
                releasePlayerLocked()
            }
        }
    }

    /* -------------------- SFX Synthesis -------------------- */

    private fun initSfxAsync() {
        Thread({
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val sp = SoundPool.Builder()
                    .setMaxStreams(8)
                    .setAudioAttributes(attrs)
                    .build()
                soundPool = sp
                val dir = File(appCtx.cacheDir, "gw_sfx")
                if (!dir.exists()) dir.mkdirs()

                for (sfx in GwSfx.entries) {
                    if (released) break
                    val file = File(dir, "${sfx.name.lowercase()}.wav")
                    val pcm = synthesizeSfx(sfx)
                    writeWav(file, pcm)
                    val loaded = sp.load(file.absolutePath, 1)
                    sfxIds[sfx] = loaded
                }
            } catch (_: Throwable) {
            }
        }, "gw-sfx-init").start()
    }

    private fun square(phase: Float, duty: Float = 0.5f): Float {
        val p = phase - phase.toInt().let { if (phase < it) it - 1 else it }
        return if (p < duty) 1f else -1f
    }

    private fun triangle(phase: Float): Float {
        val p = phase - phase.toInt().let { if (phase < it) it - 1 else it }
        return when {
            p < 0.25f -> p * 4f
            p < 0.75f -> 2f - p * 4f
            else -> p * 4f - 4f
        }
    }

    private class LfsrNoise(seed: Int = 0x7FFF) {
        private var reg = seed and 0x7FFF
        fun nextFloat(): Float {
            val bit = ((reg xor (reg ushr 1)) and 1)
            reg = (reg ushr 1) or (bit shl 14)
            if (reg == 0) reg = 0x7FFF
            return if ((reg and 1) == 1) 1f else -1f
        }
    }

    private fun envAdsr(t: Float, dur: Float, a: Float, d: Float, s: Float, r: Float): Float {
        if (t < 0f || t > dur) return 0f
        if (t < a && a > 0f) return t / a
        val relStart = (dur - r).coerceAtLeast(a)
        if (t >= relStart && r > 0f) {
            val sustainLevel = if (relStart < a + d && d > 0f) {
                1f - (1f - s) * ((relStart - a) / d)
            } else s
            return (sustainLevel * (1f - (t - relStart) / r)).coerceIn(0f, 1f)
        }
        val dt = t - a
        return if (dt < d && d > 0f) 1f - (1f - s) * (dt / d) else s
    }

    private fun synthTone(
        durSec: Float,
        f0: Float,
        f1: Float,
        duty: Float = 0.5f,
        isTri: Boolean = false,
        a: Float = 0.004f,
        d: Float = 0.04f,
        s: Float = 0.6f,
        r: Float = 0.02f,
        amp: Float = 0.55f
    ): ShortArray {
        val n = (durSec * sampleRate).roundToInt().coerceAtLeast(1)
        val out = ShortArray(n)
        var phase = 0f
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val prog = i.toFloat() / n
            val freq = f0 + (f1 - f0) * prog
            phase += freq / sampleRate
            val wave = if (isTri) triangle(phase) else square(phase, duty)
            val env = envAdsr(t, durSec, a, d, s, r)
            out[i] = (wave * env * amp * 32000f).roundToInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthSequence(notes: List<Pair<Float, Float>>, duty: Float = 0.25f, amp: Float = 0.55f): ShortArray {
        val chunks = notes.map { (freq, dur) ->
            if (freq <= 0f) ShortArray((dur * sampleRate).roundToInt())
            else synthTone(dur, freq, freq, duty = duty, a = 0.004f, d = dur * 0.35f, s = 0.55f, r = 0.015f, amp = amp)
        }
        val total = chunks.sumOf { it.size }
        val out = ShortArray(total)
        var off = 0
        for (c in chunks) {
            c.copyInto(out, off)
            off += c.size
        }
        return out
    }

    private fun synthesizeSfx(sfx: GwSfx): ShortArray {
        return when (sfx) {
            GwSfx.SHOOT -> synthTone(0.040f, 920f, 440f, duty = 0.25f, d = 0.02f, s = 0.35f, r = 0.01f, amp = 0.48f)
            GwSfx.ENEMY_HIT -> synthTone(0.045f, 340f, 180f, duty = 0.50f, d = 0.02f, s = 0.3f, r = 0.01f, amp = 0.45f)
            GwSfx.EXPLODE_S -> {
                val dur = 0.14f
                val n = (dur * sampleRate).roundToInt()
                val out = ShortArray(n)
                val lfsr = LfsrNoise(0x5A31)
                var hold = 0f
                for (i in 0 until n) {
                    if (i % 4 == 0) hold = lfsr.nextFloat()
                    val t = i.toFloat() / sampleRate
                    val env = envAdsr(t, dur, 0.003f, 0.06f, 0.2f, 0.05f)
                    out[i] = (hold * env * 0.55f * 32000f).roundToInt().coerceIn(-32767, 32767).toShort()
                }
                out
            }
            GwSfx.EXPLODE_L -> {
                val dur = 0.38f
                val n = (dur * sampleRate).roundToInt()
                val out = ShortArray(n)
                val lfsr = LfsrNoise(0x3C9D)
                var hold = 0f
                var phase = 0f
                for (i in 0 until n) {
                    val stepDiv = 3 + (i * 8) / n
                    if (i % stepDiv == 0) hold = lfsr.nextFloat()
                    val t = i.toFloat() / sampleRate
                    val freq = 180f - 135f * (i.toFloat() / n)
                    phase += freq / sampleRate
                    val env = envAdsr(t, dur, 0.005f, 0.15f, 0.28f, 0.12f)
                    val mix = hold * 0.65f + triangle(phase) * 0.35f
                    out[i] = (mix * env * 0.65f * 32000f).roundToInt().coerceIn(-32767, 32767).toShort()
                }
                out
            }
            GwSfx.COIN -> synthSequence(listOf(987.77f to 0.055f, 1318.51f to 0.11f), duty = 0.25f, amp = 0.52f)
            GwSfx.HEAL -> synthSequence(listOf(523.25f to 0.06f, 659.25f to 0.06f, 783.99f to 0.11f), duty = 0.50f, amp = 0.50f)
            GwSfx.POWERUP -> synthSequence(
                listOf(440f to 0.05f, 554.37f to 0.05f, 659.25f to 0.05f, 880f to 0.12f),
                duty = 0.25f,
                amp = 0.55f
            )
            GwSfx.PLAYER_HURT -> synthTone(0.18f, 420f, 110f, duty = 0.50f, d = 0.08f, s = 0.4f, r = 0.06f, amp = 0.65f)
            GwSfx.ULT -> synthTone(0.32f, 240f, 1280f, duty = 0.25f, d = 0.10f, s = 0.7f, r = 0.08f, amp = 0.62f)
            GwSfx.BOSS_WARN -> synthSequence(
                listOf(
                    587.33f to 0.09f, 440f to 0.09f,
                    587.33f to 0.09f, 440f to 0.09f,
                    587.33f to 0.09f, 440f to 0.12f
                ),
                duty = 0.50f,
                amp = 0.56f
            )
            GwSfx.PHASE -> synthSequence(listOf(330f to 0.07f, 493.88f to 0.07f, 659.25f to 0.14f), duty = 0.25f, amp = 0.58f)
            GwSfx.STAGE_CLEAR -> synthSequence(
                listOf(
                    523.25f to 0.08f, 659.25f to 0.08f, 783.99f to 0.08f,
                    1046.50f to 0.10f, 783.99f to 0.08f, 1046.50f to 0.24f
                ),
                duty = 0.25f,
                amp = 0.58f
            )
            GwSfx.GAME_OVER -> synthSequence(
                listOf(493.88f to 0.12f, 440f to 0.12f, 392f to 0.12f, 329.63f to 0.28f),
                duty = 0.50f,
                amp = 0.56f
            )
            GwSfx.UI_CLICK -> synthTone(0.028f, 760f, 980f, duty = 0.25f, d = 0.01f, s = 0.3f, r = 0.01f, amp = 0.45f)
            GwSfx.PAUSE -> synthSequence(listOf(659.25f to 0.05f, 440f to 0.08f), duty = 0.50f, amp = 0.48f)
        }
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val dataBytes = pcm.size * 2
        val totalLen = 36 + dataBytes
        val header = ByteArray(44)
        header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte(); header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
        writeIntLE(header, 4, totalLen)
        header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte(); header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte(); header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
        writeIntLE(header, 16, 16)
        writeShortLE(header, 20, 1)
        writeShortLE(header, 22, 1)
        writeIntLE(header, 24, sampleRate)
        writeIntLE(header, 28, sampleRate * 2)
        writeShortLE(header, 32, 2)
        writeShortLE(header, 34, 16)
        header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte(); header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
        writeIntLE(header, 40, dataBytes)

        val buf = ByteArray(dataBytes)
        for (i in pcm.indices) {
            val v = pcm[i].toInt()
            buf[i * 2] = (v and 0xFF).toByte()
            buf[i * 2 + 1] = ((v ushr 8) and 0xFF).toByte()
        }
        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(buf)
        }
    }

    private fun writeIntLE(arr: ByteArray, off: Int, v: Int) {
        arr[off] = (v and 0xFF).toByte()
        arr[off + 1] = ((v ushr 8) and 0xFF).toByte()
        arr[off + 2] = ((v ushr 16) and 0xFF).toByte()
        arr[off + 3] = ((v ushr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(arr: ByteArray, off: Int, v: Int) {
        arr[off] = (v and 0xFF).toByte()
        arr[off + 1] = ((v ushr 8) and 0xFF).toByte()
    }
}
