package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class GameSfx {
    TAP,
    SEAT,
    CASH,
    SNACK,
    UPGRADE,
    LEVEL_UP,
    CLOSING_BELL,
    ERROR
}

/**
 * Pure-Kotlin procedural audio engine for cozy lo-fi lounge background music
 * and zero-latency game sound effects via Android AudioTrack.
 */
class GameAudioManager(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _bgmEnabled = MutableStateFlow(prefs.getBoolean(KEY_BGM, true))
    val bgmEnabled: StateFlow<Boolean> = _bgmEnabled.asStateFlow()

    private val _sfxEnabled = MutableStateFlow(prefs.getBoolean(KEY_SFX, true))
    val sfxEnabled: StateFlow<Boolean> = _sfxEnabled.asStateFlow()

    private var bgmJob: Job? = null
    private var bgmTrack: AudioTrack? = null
    private var isAppForeground = true
    private var isVoiceScreenActive = false
    private var isReleased = false

    private val bgmLoopBuffer: ShortArray by lazy { generateLoungeBgmLoop() }
    private val sfxBuffers: Map<GameSfx, ShortArray> by lazy {
        mapOf(
            GameSfx.TAP to synthesizeTap(),
            GameSfx.SEAT to synthesizeSeatChime(),
            GameSfx.CASH to synthesizeCashRegister(),
            GameSfx.SNACK to synthesizeSnackPop(),
            GameSfx.UPGRADE to synthesizeUpgradeSweep(),
            GameSfx.LEVEL_UP to synthesizeLevelUpFanfare(),
            GameSfx.CLOSING_BELL to synthesizeClosingBell(),
            GameSfx.ERROR to synthesizeErrorBuzz()
        )
    }

    fun toggleBgm() {
        val next = !_bgmEnabled.value
        _bgmEnabled.value = next
        prefs.edit().putBoolean(KEY_BGM, next).apply()
        if (next) {
            if (_sfxEnabled.value) play(GameSfx.TAP)
            syncBgmPlayback()
        } else {
            stopBgmLoop()
        }
    }

    fun toggleSfx() {
        val next = !_sfxEnabled.value
        _sfxEnabled.value = next
        prefs.edit().putBoolean(KEY_SFX, next).apply()
        if (next) play(GameSfx.CASH)
    }

    fun setAppForeground(foreground: Boolean) {
        isAppForeground = foreground
        syncBgmPlayback()
    }

    fun setVoiceScreenActive(active: Boolean) {
        isVoiceScreenActive = active
        syncBgmPlayback()
    }

    fun play(sfx: GameSfx) {
        if (isReleased || !_sfxEnabled.value) return
        scope.launch {
            playSfxBuffer(sfxBuffers[sfx] ?: return@launch)
        }
    }

    private fun syncBgmPlayback() {
        if (isReleased) return
        val shouldPlay = _bgmEnabled.value && isAppForeground && !isVoiceScreenActive
        if (shouldPlay) {
            startBgmLoop()
        } else {
            stopBgmLoop()
        }
    }

    private fun startBgmLoop() {
        if (bgmJob?.isActive == true) return
        bgmJob = scope.launch {
            val loopData = bgmLoopBuffer
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }

            bgmTrack = track
            try {
                track.setVolume(BGM_VOLUME)
                track.play()
                val chunkSize = 2048
                var offset = 0
                while (isActive && !isReleased) {
                    val end = (offset + chunkSize).coerceAtMost(loopData.size)
                    val written = track.write(loopData, offset, end - offset)
                    if (written < 0) break
                    offset = if (end >= loopData.size) 0 else end
                }
            } catch (_: Throwable) {
                // Gracefully ignore audio errors on headless/unsupported devices
            } finally {
                try {
                    track.pause()
                    track.flush()
                    track.release()
                } catch (_: Throwable) {
                }
                if (bgmTrack === track) bgmTrack = null
            }
        }
    }

    private fun stopBgmLoop() {
        bgmJob?.cancel()
        bgmJob = null
        val track = bgmTrack
        bgmTrack = null
        if (track != null) {
            try {
                track.pause()
                track.flush()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun playSfxBuffer(samples: ShortArray) {
        if (samples.isEmpty()) return
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes((samples.size * 2).coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.setVolume(SFX_VOLUME)
            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = (samples.size * 1000L) / SAMPLE_RATE + 80L
            Thread.sleep(durationMs)
        } catch (_: Throwable) {
            // Gracefully ignore on environments without audio device
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun release() {
        isReleased = true
        stopBgmLoop()
        scope.cancel()
    }

    // ---- Procedural Audio Synthesis ----

    private fun generateLoungeBgmLoop(): ShortArray {
        // Warm cozy lo-fi progression: Fmaj7 -> Em7 -> Dm7 -> Cmaj7 (12 seconds seamless loop)
        val chordSeconds = 3.0
        val totalSamples = (SAMPLE_RATE * chordSeconds * 4).toInt()
        val mix = FloatArray(totalSamples)

        val chords = arrayOf(
            floatArrayOf(174.61f, 220.00f, 261.63f, 329.63f), // Fmaj7
            floatArrayOf(164.81f, 196.00f, 246.94f, 293.66f), // Em7
            floatArrayOf(146.83f, 174.61f, 220.00f, 261.63f), // Dm7
            floatArrayOf(130.81f, 164.81f, 196.00f, 246.94f)  // Cmaj7
        )
        val bassNotes = floatArrayOf(87.31f, 82.41f, 73.42f, 65.41f)
        val melodyNotes = arrayOf(
            floatArrayOf(523.25f, 440.00f, 659.25f, 587.33f),
            floatArrayOf(493.88f, 392.00f, 587.33f, 440.00f),
            floatArrayOf(440.00f, 349.23f, 523.25f, 392.00f),
            floatArrayOf(392.00f, 329.63f, 493.88f, 523.25f)
        )

        val chordSamples = (SAMPLE_RATE * chordSeconds).toInt()
        for (c in 0..3) {
            val chordStart = c * chordSamples
            val chord = chords[c]
            val bassFreq = bassNotes[c]
            val arp = melodyNotes[c]

            for (i in 0 until chordSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val norm = i.toFloat() / chordSamples

                // Smooth fade in/out envelope for each pad chord
                val padEnv = when {
                    norm < 0.08f -> norm / 0.08f
                    norm > 0.88f -> (1f - norm) / 0.12f
                    else -> 1f
                }

                // Soft electric-piano pad chord
                var pad = 0.0
                for (f in chord) {
                    pad += sin(2.0 * PI * f * t) * 0.10
                    pad += sin(2.0 * PI * (f * 2.0) * t) * 0.025
                }

                // Warm pulsing sub-bass on quarter beats
                val beatT = t % 0.75
                val bassEnv = exp(-beatT * 4.5) * 0.24
                val bass = sin(2.0 * PI * bassFreq * t) * bassEnv

                // Gentle sparkling lo-fi bell melody on each beat
                val stepIdx = (t / 0.75).toInt().coerceIn(0, 3)
                val stepT = t - stepIdx * 0.75
                val bellFreq = arp[stepIdx]
                val bellEnv = exp(-stepT * 5.2) * (1.0 - exp(-stepT * 80.0)) * 0.16
                val bell = (sin(2.0 * PI * bellFreq * t) + 0.3 * sin(2.0 * PI * bellFreq * 2.0 * t)) * bellEnv

                // Subtle soft marimba/lofi pulse
                val pulseEnv = if ((t % 0.375) < 0.04) (1.0 - (t % 0.375) / 0.04) * 0.03 else 0.0
                val pulse = sin(2.0 * PI * 900.0 * t) * pulseEnv

                mix[chordStart + i] = (pad * padEnv + bass + bell + pulse).toFloat()
            }
        }

        return floatArrayToPcm16(mix)
    }

    private fun synthesizeTap(): ShortArray {
        val len = (SAMPLE_RATE * 0.07).toInt()
        val data = FloatArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 760.0 - 240.0 * (i.toDouble() / len)
            val env = exp(-t * 48.0) * 0.45
            data[i] = (sin(2.0 * PI * freq * t) * env).toFloat()
        }
        return floatArrayToPcm16(data)
    }

    private fun synthesizeSeatChime(): ShortArray {
        return synthesizeSequence(
            notes = listOf(523.25 to 0.08, 659.25 to 0.08, 783.99 to 0.18),
            gain = 0.36,
            decay = 10.0,
            addHarmonic = true
        )
    }

    private fun synthesizeCashRegister(): ShortArray {
        return synthesizeSequence(
            notes = listOf(1046.50 to 0.07, 1396.91 to 0.24),
            gain = 0.38,
            decay = 9.0,
            addHarmonic = true
        )
    }

    private fun synthesizeSnackPop(): ShortArray {
        val len = (SAMPLE_RATE * 0.16).toInt()
        val data = FloatArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / len
            val freq = if (progress < 0.45) 380.0 + progress * 600.0 else 660.0 + (progress - 0.45) * 420.0
            val env = exp(-t * 18.0) * 0.42
            data[i] = (sin(2.0 * PI * freq * t) * env).toFloat()
        }
        return floatArrayToPcm16(data)
    }

    private fun synthesizeUpgradeSweep(): ShortArray {
        return synthesizeSequence(
            notes = listOf(440.0 to 0.06, 554.37 to 0.06, 659.25 to 0.06, 880.0 to 0.22),
            gain = 0.35,
            decay = 8.5,
            addHarmonic = true
        )
    }

    private fun synthesizeLevelUpFanfare(): ShortArray {
        return synthesizeSequence(
            notes = listOf(523.25 to 0.09, 659.25 to 0.09, 783.99 to 0.09, 1046.50 to 0.36),
            gain = 0.42,
            decay = 6.5,
            addHarmonic = true
        )
    }

    private fun synthesizeClosingBell(): ShortArray {
        return synthesizeSequence(
            notes = listOf(783.99 to 0.22, 659.25 to 0.38),
            gain = 0.34,
            decay = 5.5,
            addHarmonic = true
        )
    }

    private fun synthesizeErrorBuzz(): ShortArray {
        return synthesizeSequence(
            notes = listOf(220.0 to 0.09, 175.0 to 0.14),
            gain = 0.32,
            decay = 14.0,
            addHarmonic = false
        )
    }

    private fun synthesizeSequence(
        notes: List<Pair<Double, Double>>,
        gain: Double,
        decay: Double,
        addHarmonic: Boolean
    ): ShortArray {
        val totalLen = notes.sumOf { (SAMPLE_RATE * it.second).toInt() }
        val data = FloatArray(totalLen)
        var cursor = 0
        for ((freq, dur) in notes) {
            val nLen = (SAMPLE_RATE * dur).toInt()
            for (i in 0 until nLen) {
                val t = i.toDouble() / SAMPLE_RATE
                val attack = (1.0 - exp(-t * 140.0))
                val env = attack * exp(-t * decay) * gain
                val tone = sin(2.0 * PI * freq * t) +
                    if (addHarmonic) 0.28 * sin(2.0 * PI * freq * 2.0 * t) else 0.0
                if (cursor + i < data.size) {
                    data[cursor + i] = (tone * env).toFloat()
                }
            }
            cursor += nLen
        }
        return floatArrayToPcm16(data)
    }

    private fun floatArrayToPcm16(input: FloatArray): ShortArray {
        val out = ShortArray(input.size)
        for (i in input.indices) {
            val clamped = input[i].coerceIn(-0.98f, 0.98f)
            out[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    companion object {
        private const val SAMPLE_RATE = 22_050
        private const val BGM_VOLUME = 0.34f
        private const val SFX_VOLUME = 0.85f
        private const val PREFS_NAME = "bos_rental_audio_prefs"
        private const val KEY_BGM = "bgm_enabled"
        private const val KEY_SFX = "sfx_enabled"
    }
}
