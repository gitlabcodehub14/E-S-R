package com.example.client.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.*
import kotlin.math.PI
import kotlin.math.sin

class RetroAudioEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null

    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true
    @Volatile var isWildernessTheme: Boolean = false

    // Classic adventure melody frequencies (Hz)
    private val adventureMelody = listOf(
        261.63, 329.63, 392.00, 523.25,
        493.88, 392.00, 329.63, 293.66,
        261.63, 293.66, 329.63, 392.00,
        440.00, 392.00, 329.63, 261.63
    )

    // Tense minor-key Wilderness synth theme frequencies (Hz)
    private val wildernessMelody = listOf(
        220.00, 233.08, 261.63, 220.00,
        196.00, 220.00, 277.18, 220.00,
        293.66, 261.63, 233.08, 220.00,
        185.00, 196.00, 220.00, 164.81
    )

    fun startMusic() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()

                var noteIndex = 0
                val noteDurationSec = 0.36
                val samplesPerNote = (sampleRate * noteDurationSec).toInt()
                val buffer = ShortArray(samplesPerNote)

                while (isActive) {
                    if (!musicEnabled) {
                        delay(200)
                        continue
                    }
                    val melody = if (isWildernessTheme) wildernessMelody else adventureMelody
                    val freq = melody[noteIndex % melody.size]
                    val bassFreq = freq * 0.5
                    noteIndex++

                    for (i in 0 until samplesPerNote) {
                        val t = i.toDouble() / sampleRate
                        val env = (1.0 - (i.toDouble() / samplesPerNote) * 0.7).coerceIn(0.0, 1.0)
                        // Retro triangle + square hybrid wave
                        val sq = if (sin(2.0 * PI * freq * t) >= 0) 0.35 else -0.35
                        val tri = 2.0 * kotlin.math.abs(2.0 * (t * bassFreq - kotlin.math.floor(t * bassFreq + 0.5))) - 1.0
                        val sample = ((sq * 0.45 + tri * 0.35) * env * 2200.0).toInt().coerceIn(-32767, 32767)
                        buffer[i] = sample.toShort()
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (_: Throwable) {
                // Ignore if audio device unavailable in headless environment
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun playSwordSlash() = playToneSweep(520.0, 180.0, 0.11, wave = WaveType.SQUARE)
    fun playHitImpact(isZero: Boolean) {
        if (isZero) playToneSweep(280.0, 220.0, 0.08, wave = WaveType.TRIANGLE)
        else playToneSweep(190.0, 65.0, 0.14, wave = WaveType.SQUARE)
    }
    fun playWoodChop() = playToneSweep(240.0, 110.0, 0.09, wave = WaveType.SQUARE)
    fun playMiningClink() = playToneSweep(1180.0, 880.0, 0.12, wave = WaveType.SINE)
    fun playCoinJingle() = playSequence(listOf(1046.5 to 0.06, 1318.5 to 0.08, 1567.98 to 0.10))
    fun playEatFood() = playSequence(listOf(330.0 to 0.06, 260.0 to 0.07))
    fun playPrayerChime() = playSequence(listOf(523.25 to 0.08, 659.25 to 0.08, 783.99 to 0.14))
    fun playMagicCast() = playToneSweep(440.0, 980.0, 0.22, wave = WaveType.SINE)
    fun playHammerBuild() = playSequence(listOf(220.0 to 0.07, 180.0 to 0.07))
    fun playLevelUpFanfare() = playSequence(
        listOf(392.0 to 0.11, 523.25 to 0.11, 659.25 to 0.11, 783.99 to 0.26)
    )
    fun playQuestCompleteFanfare() = playSequence(
        listOf(261.63 to 0.12, 329.63 to 0.12, 392.00 to 0.12, 523.25 to 0.16, 659.25 to 0.14, 783.99 to 0.34)
    )

    private enum class WaveType { SINE, SQUARE, TRIANGLE }

    private fun playToneSweep(startFreq: Double, endFreq: Double, durationSec: Double, wave: WaveType) {
        if (!sfxEnabled) return
        scope.launch {
            val count = (sampleRate * durationSec).toInt().coerceAtLeast(256)
            val samples = ShortArray(count)
            for (i in 0 until count) {
                val frac = i.toDouble() / count
                val freq = startFreq + (endFreq - startFreq) * frac
                val t = i.toDouble() / sampleRate
                val env = (1.0 - frac).coerceIn(0.0, 1.0)
                val raw = when (wave) {
                    WaveType.SINE -> sin(2.0 * PI * freq * t)
                    WaveType.SQUARE -> if (sin(2.0 * PI * freq * t) >= 0) 0.7 else -0.7
                    WaveType.TRIANGLE -> 2.0 * kotlin.math.abs(2.0 * (t * freq - kotlin.math.floor(t * freq + 0.5))) - 1.0
                }
                samples[i] = (raw * env * 6500.0).toInt().coerceIn(-32767, 32767).toShort()
            }
            playBuffer(samples)
        }
    }

    private fun playSequence(notes: List<Pair<Double, Double>>) {
        if (!sfxEnabled) return
        scope.launch {
            val totalSamples = notes.sumOf { (sampleRate * it.second).toInt() }
            val samples = ShortArray(totalSamples.coerceAtLeast(256))
            var offset = 0
            for ((freq, dur) in notes) {
                val count = (sampleRate * dur).toInt()
                for (i in 0 until count) {
                    if (offset + i >= samples.size) break
                    val t = i.toDouble() / sampleRate
                    val env = (1.0 - (i.toDouble() / count) * 0.65).coerceIn(0.0, 1.0)
                    val raw = sin(2.0 * PI * freq * t) * 0.65 + (if (sin(2.0 * PI * freq * t) >= 0) 0.25 else -0.25)
                    samples[offset + i] = (raw * env * 6500.0).toInt().coerceIn(-32767, 32767).toShort()
                }
                offset += count
            }
            playBuffer(samples)
        }
    }

    private fun playBuffer(samples: ShortArray) {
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
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 30L)
        } catch (_: Throwable) {
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun release() {
        stopMusic()
        scope.cancel()
    }
}
