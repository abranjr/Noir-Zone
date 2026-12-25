package com.example.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Offline synthesized sound effects, gentle ambient village melody, and haptic feedback manager.
 * Zero external audio files required; respects user settings for sound, music, and vibration.
 */
class SoundFeedbackManager(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile var soundEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = false
    @Volatile var vibrationEnabled: Boolean = true

    private var musicJob: Job? = null

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun updateSettings(sound: Boolean, music: Boolean, vibration: Boolean) {
        soundEnabled = sound
        vibrationEnabled = vibration
        val wasMusic = musicEnabled
        musicEnabled = music
        if (music && !wasMusic) {
            startAmbientMusic()
        } else if (!music) {
            stopAmbientMusic()
        }
    }

    fun playTap() {
        if (soundEnabled) playToneSequence(listOf(ToneNote(520.0, 45, 0.22f)))
        vibrate(18L)
    }

    fun playDiceRoll() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(260.0, 35, 0.24f),
                    ToneNote(340.0, 35, 0.24f),
                    ToneNote(430.0, 40, 0.26f),
                    ToneNote(310.0, 35, 0.22f),
                    ToneNote(540.0, 55, 0.28f),
                ),
            )
        }
        vibrate(32L)
    }

    fun playTokenStep() {
        if (soundEnabled) playToneSequence(listOf(ToneNote(620.0, 50, 0.20f)))
        vibrate(12L)
    }

    fun playCapture() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(440.0, 60, 0.30f),
                    ToneNote(290.0, 80, 0.32f),
                    ToneNote(580.0, 110, 0.30f),
                ),
            )
        }
        vibrate(55L)
    }

    fun playTripleSixCancel() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(330.0, 110, 0.28f),
                    ToneNote(220.0, 180, 0.30f),
                ),
            )
        }
        vibrate(75L)
    }

    fun playCorrect() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(523.25, 80, 0.28f),
                    ToneNote(659.25, 90, 0.28f),
                    ToneNote(783.99, 130, 0.32f),
                ),
            )
        }
        vibrate(28L)
    }

    fun playWrong() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(293.66, 120, 0.26f),
                    ToneNote(220.0, 180, 0.26f),
                ),
            )
        }
        vibrate(60L)
    }

    fun playVictory() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(523.25, 95, 0.30f),
                    ToneNote(659.25, 95, 0.30f),
                    ToneNote(783.99, 110, 0.32f),
                    ToneNote(1046.50, 260, 0.35f),
                ),
            )
        }
        vibratePattern(longArrayOf(0, 45, 50, 45, 50, 90))
    }

    fun playHint() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(783.99, 65, 0.22f),
                    ToneNote(987.77, 110, 0.26f),
                ),
            )
        }
        vibrate(22L)
    }

    fun playCarromStrike() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(190.0, 28, 0.32f),
                    ToneNote(860.0, 38, 0.24f),
                ),
            )
        }
        vibrate(24L)
    }

    fun playCarromCoinHit(intensity: Float = 0.6f) {
        if (!soundEnabled) return
        val vol = (0.12f + intensity.coerceIn(0f, 1f) * 0.22f)
        playToneSequence(listOf(ToneNote(720.0 + intensity * 260.0, 24, vol)))
    }

    fun playCarromPocket() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(220.0, 55, 0.26f),
                    ToneNote(523.25, 75, 0.24f),
                    ToneNote(659.25, 110, 0.26f),
                ),
            )
        }
        vibrate(38L)
    }

    fun playSnakeBite() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(620.0, 65, 0.26f),
                    ToneNote(460.0, 75, 0.26f),
                    ToneNote(310.0, 110, 0.28f),
                    ToneNote(200.0, 150, 0.26f),
                ),
            )
        }
        vibrate(65L)
    }

    fun playLadderClimb() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(392.0, 55, 0.22f),
                    ToneNote(493.88, 55, 0.24f),
                    ToneNote(587.33, 60, 0.26f),
                    ToneNote(783.99, 100, 0.28f),
                ),
            )
        }
        vibrate(28L)
    }

    fun playDholBeat() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(118.0, 90, 0.34f),
                    ToneNote(165.0, 70, 0.26f),
                ),
            )
        }
    }

    fun playEktaraPluck() {
        if (soundEnabled) {
            playToneSequence(listOf(ToneNote(293.66, 170, 0.22f)))
        }
    }

    fun playBirdChirp() {
        if (soundEnabled) {
            playToneSequence(
                listOf(
                    ToneNote(1950.0, 40, 0.10f),
                    ToneNote(2450.0, 50, 0.10f),
                ),
            )
        }
    }

    private fun startAmbientMusic() {
        musicJob?.cancel()
        musicJob = scope.launch {
            // Soft original Bhatiali-inspired flute, ektara drone, gentle dhol pulse & birdsong
            val melody = listOf(
                392.0 to 520, 440.0 to 520, 523.25 to 780, 440.0 to 520,
                392.0 to 620, 329.63 to 520, 293.66 to 900, 0.0 to 420,
                329.63 to 520, 392.0 to 520, 523.25 to 680, 587.33 to 520,
                523.25 to 840, 440.0 to 520, 392.0 to 950, 0.0 to 550,
            )
            var phrase = 0
            while (isActive && musicEnabled) {
                for ((idx, pair) in melody.withIndex()) {
                    if (!isActive || !musicEnabled) break
                    val (freq, durationMs) = pair
                    if (freq > 0.0) {
                        writeSoftChime(freq, durationMs, 0.055f)
                        if (idx % 4 == 0) {
                            // Subtle ektara open-string pluck feel
                            writeSoftChime(196.0, 240, 0.025f)
                        }
                    } else {
                        if (phrase % 2 == 1 && idx == 7) {
                            writeSoftChime(2150.0, 55, 0.015f) // gentle distant bird chirp
                        }
                        delay(durationMs.toLong())
                    }
                }
                phrase++
            }
        }
    }

    fun stopAmbientMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun release() {
        stopAmbientMusic()
    }

    private fun vibrate(ms: Long) {
        if (!vibrationEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Exception) {
            // Ignore devices that disallow vibration
        }
    }

    private fun vibratePattern(pattern: LongArray) {
        if (!vibrationEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(pattern, -1)
            }
        } catch (_: Exception) {
            // Ignore
        }
    }

    private fun playToneSequence(notes: List<ToneNote>) {
        scope.launch {
            try {
                val sampleRate = 22050
                val totalSamples = notes.sumOf { (sampleRate * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@launch
                val buffer = ShortArray(totalSamples)
                var offset = 0
                for (note in notes) {
                    val count = (sampleRate * note.durationMs) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / sampleRate
                        val progress = i.toDouble() / count.coerceAtLeast(1)
                        val envelope = (1.0 - exp(-progress * 18.0)) * exp(-progress * 3.8)
                        val sample = sin(2.0 * PI * note.freqHz * t) * envelope * note.volume
                        if (offset + i < buffer.size) {
                            buffer[offset + i] = (sample * Short.MAX_VALUE).toInt()
                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                .toShort()
                        }
                    }
                    offset += count
                }
                writePcmBlocking(buffer, sampleRate)
            } catch (_: Exception) {
                // Safe fallback in headless/unit-test environments
            }
        }
    }

    private fun writeSoftChime(freqHz: Double, durationMs: Int, volume: Float) {
        try {
            val sampleRate = 22050
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val progress = i.toDouble() / count.coerceAtLeast(1)
                val envelope = sin(PI * progress) * exp(-progress * 2.2)
                val sample = (sin(2.0 * PI * freqHz * t) + 0.2 * sin(4.0 * PI * freqHz * t)) * envelope * volume
                buffer[i] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
            writePcmBlocking(buffer, sampleRate)
        } catch (_: Exception) {
            // Safe fallback
        }
    }

    private fun writePcmBlocking(samples: ShortArray, sampleRate: Int) {
        val byteSize = samples.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(byteSize)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L) / sampleRate + 20L
            Thread.sleep(sleepMs)
        } finally {
            track.release()
        }
    }

    private data class ToneNote(
        val freqHz: Double,
        val durationMs: Int,
        val volume: Float,
    )
}
