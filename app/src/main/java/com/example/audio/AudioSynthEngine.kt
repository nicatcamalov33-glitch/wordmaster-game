package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Procedural zero-dependency AudioTrack PCM synthesizer for subtle dark ambient music
 * and tactile gaming sound effects with independent mute controls.
 */
class AudioSynthEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null
    private var isAppForeground = true

    @Volatile
    var musicMuted: Boolean = false
        private set

    @Volatile
    var sfxMuted: Boolean = false
        private set

    private val sampleRate = 22050

    fun updateSettings(musicMuted: Boolean, sfxMuted: Boolean) {
        val wasMuted = this.musicMuted
        this.musicMuted = musicMuted
        this.sfxMuted = sfxMuted
        if (musicMuted) {
            stopMusicLoop()
        } else if ((wasMuted || musicJob == null) && isAppForeground) {
            startMusicLoop()
        }
    }

    fun onForeground() {
        isAppForeground = true
        if (!musicMuted && musicJob == null) {
            startMusicLoop()
        }
    }

    fun onBackground() {
        isAppForeground = false
        stopMusicLoop()
    }

    private fun startMusicLoop() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            // Subtle dark ambient chord progression: Am9 -> Fmaj7 -> Dm9 -> Em7
            val chords = listOf(
                doubleArrayOf(220.0, 261.63, 329.63, 493.88),
                doubleArrayOf(174.61, 220.0, 261.63, 329.63),
                doubleArrayOf(146.83, 220.0, 261.63, 329.63),
                doubleArrayOf(164.81, 246.94, 293.66, 392.0)
            )
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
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
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }

            try {
                track.play()
                val chunkSamples = 2048
                val buffer = ShortArray(chunkSamples)
                val chordDurationSamples = sampleRate * 4.0
                var sampleIndex = 0L

                while (isActive && !musicMuted && isAppForeground) {
                    for (i in 0 until chunkSamples) {
                        val t = sampleIndex.toDouble() / sampleRate
                        val chordIdx = ((sampleIndex / chordDurationSamples).toInt()) % chords.size
                        val posInChord = (sampleIndex % chordDurationSamples.toLong()) / chordDurationSamples
                        // Smooth fade envelope per chord
                        val env = sin(posInChord * PI).coerceIn(0.0, 1.0)
                        val chord = chords[chordIdx]
                        var sample = 0.0
                        for (freq in chord) {
                            sample += sin(2.0 * PI * freq * t) * 0.22
                        }
                        // Gentle shimmer pulse on fifth
                        val pulse = 0.5 + 0.5 * sin(2.0 * PI * 0.5 * t)
                        sample += sin(2.0 * PI * (chord[2] * 2.0) * t) * 0.06 * pulse
                        // Very subtle volume so it never overwhelms gameplay
                        val scaled = (sample * env * 0.08 * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[i] = scaled.toShort()
                        sampleIndex++
                    }
                    val written = track.write(buffer, 0, chunkSamples)
                    if (written < 0) break
                }
            } catch (_: Throwable) {
                // Ignore audio backend errors on headless devices
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun stopMusicLoop() {
        musicJob?.cancel()
        musicJob = null
    }

    fun playTileTap() {
        if (sfxMuted) return
        playToneSequence(listOf(ToneStep(540.0, 42, 0.20)))
    }

    fun playWheelStep(stepIndex: Int) {
        if (sfxMuted) return
        val pentatonic = doubleArrayOf(392.0, 440.0, 523.25, 587.33, 659.25, 783.99, 880.0, 1046.5)
        val freq = pentatonic[stepIndex.coerceIn(0, pentatonic.lastIndex)]
        playToneSequence(listOf(ToneStep(freq, 55, 0.22)))
    }

    fun playWordValid(isRare: Boolean = false, combo: Int = 1) {
        if (sfxMuted) return
        val pitchShift = 1.0 + (combo.coerceAtMost(8) - 1) * 0.035
        val notes = if (isRare) {
            listOf(
                ToneStep(523.25 * pitchShift, 70, 0.26),
                ToneStep(659.25 * pitchShift, 70, 0.28),
                ToneStep(783.99 * pitchShift, 80, 0.30),
                ToneStep(1046.5 * pitchShift, 150, 0.28)
            )
        } else {
            listOf(
                ToneStep(523.25 * pitchShift, 60, 0.24),
                ToneStep(659.25 * pitchShift, 70, 0.25),
                ToneStep(783.99 * pitchShift, 100, 0.22)
            )
        }
        playToneSequence(notes)
    }

    fun playWordInvalid() {
        if (sfxMuted) return
        playToneSequence(
            listOf(
                ToneStep(210.0, 75, 0.18),
                ToneStep(165.0, 95, 0.16)
            )
        )
    }

    fun playHint() {
        if (sfxMuted) return
        playToneSequence(
            listOf(
                ToneStep(698.46, 65, 0.20),
                ToneStep(880.0, 110, 0.22)
            )
        )
    }

    fun playCountdownTick(isGo: Boolean = false) {
        if (sfxMuted) return
        if (isGo) {
            playToneSequence(
                listOf(
                    ToneStep(587.33, 75, 0.25),
                    ToneStep(880.0, 160, 0.28)
                )
            )
        } else {
            playToneSequence(listOf(ToneStep(440.0, 75, 0.20)))
        }
    }

    fun playVictory() {
        if (sfxMuted) return
        playToneSequence(
            listOf(
                ToneStep(523.25, 85, 0.26),
                ToneStep(659.25, 85, 0.26),
                ToneStep(783.99, 95, 0.28),
                ToneStep(1046.5, 220, 0.30)
            )
        )
    }

    private data class ToneStep(val freqHz: Double, val durationMs: Int, val volume: Double)

    private fun playToneSequence(steps: List<ToneStep>) {
        scope.launch {
            val totalSamples = steps.sumOf { (sampleRate * it.durationMs) / 1000 }.coerceAtLeast(1)
            val pcm = ShortArray(totalSamples)
            var offset = 0
            for (step in steps) {
                val count = ((sampleRate * step.durationMs) / 1000).coerceAtLeast(1)
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val progress = i.toDouble() / count
                    val attack = (progress * 14.0).coerceAtMost(1.0)
                    val decay = exp(-progress * 4.2)
                    val wave = sin(2.0 * PI * step.freqHz * t) * 0.78 +
                        sin(4.0 * PI * step.freqHz * t) * 0.22
                    val sample = (wave * attack * decay * step.volume * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    if (offset + i < pcm.size) {
                        pcm[offset + i] = sample.toShort()
                    }
                }
                offset += count
            }

            val byteSize = (pcm.size * 2).coerceAtLeast(
                AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(1024)
            )

            val track = try {
                AudioTrack.Builder()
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
                    .setBufferSizeInBytes(byteSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }

            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = steps.sumOf { it.durationMs }.toLong() + 45L
                kotlinx.coroutines.delay(sleepMs)
            } catch (_: Throwable) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun release() {
        stopMusicLoop()
        scope.cancel()
    }
}
