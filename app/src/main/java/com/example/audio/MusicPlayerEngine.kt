package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.sin

enum class MusicTrackId(
    val number: Int,
    val titleAr: String,
    val titleEn: String,
    val bpm: Int,
    val barsPerLoop: Int
) {
    TRACK_1(
        number = 1,
        titleAr = "نبض النيون",
        titleEn = "Neon Pulse",
        bpm = 124,
        barsPerLoop = 10
    ),
    TRACK_2(
        number = 2,
        titleAr = "اندفاع الحلبة",
        titleEn = "Arena Rush",
        bpm = 132,
        barsPerLoop = 10
    ),
    TRACK_3(
        number = 3,
        titleAr = "فجر الأبطال",
        titleEn = "Champion Dawn",
        bpm = 118,
        barsPerLoop = 10
    );

    fun next(): MusicTrackId = when (this) {
        TRACK_1 -> TRACK_2
        TRACK_2 -> TRACK_3
        TRACK_3 -> TRACK_1
    }
}

/**
 * Pure offline procedural music synthesizer generating 3 original tracks in code.
 * Automatically plays sequentially in an endless loop: TRACK_1 -> TRACK_2 -> TRACK_3 -> TRACK_1.
 */
class MusicPlayerEngine(
    context: Context,
    private val onTrackChanged: (MusicTrackId) -> Unit = {}
) {
    private val prefs = context.getSharedPreferences("party4_music_v2", Context.MODE_PRIVATE)
    private var synthThread: Thread? = null
    private val running = AtomicBoolean(false)
    private val switchGeneration = AtomicInteger(0)

    @Volatile var volume: Float = prefs.getFloat("music_volume", 0.30f).coerceIn(0f, 1f)
        private set
    @Volatile var isPlaying: Boolean = false
        private set
    @Volatile var currentTrack: MusicTrackId = MusicTrackId.TRACK_1
        private set

    fun setVolume(newVolume: Float) {
        volume = newVolume.coerceIn(0f, 1f)
        prefs.edit().putFloat("music_volume", volume).apply()
    }

    fun selectTrack(track: MusicTrackId) {
        currentTrack = track
        onTrackChanged(track)
        if (isPlaying) {
            restartLoopFrom(track)
        } else {
            play()
        }
    }

    fun skipToNextTrack() {
        selectTrack(currentTrack.next())
    }

    fun togglePlayPause(): Boolean {
        if (isPlaying) {
            pause()
        } else {
            play()
        }
        return isPlaying
    }

    fun play() {
        isPlaying = true
        restartLoopFrom(currentTrack)
    }

    fun pause() {
        isPlaying = false
        stopThread()
    }

    private fun restartLoopFrom(startTrack: MusicTrackId) {
        currentTrack = startTrack
        stopThread()
        val gen = switchGeneration.incrementAndGet()
        running.set(true)

        val thread = Thread {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val audioTrack = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBuf)
                    .build()
            }.getOrNull() ?: run {
                running.set(false)
                return@Thread
            }

            try {
                audioTrack.play()
                var trackId = startTrack
                var phaseLead = 0.0
                var phaseHarmony = 0.0
                var phaseBass = 0.0
                var noiseSeed = 1337

                while (running.get() && gen == switchGeneration.get() && !Thread.currentThread().isInterrupted) {
                    currentTrack = trackId
                    onTrackChanged(trackId)

                    val stepSec = (60.0 / trackId.bpm) / 2.0 // Eighth-note step
                    val stepSamples = (sampleRate * stepSec).toInt().coerceAtLeast(512)
                    val totalSteps = trackId.barsPerLoop * 8 // 8 eighth notes per bar
                    val buf = ShortArray(stepSamples)

                    val (leadNotes, bassNotes, chordRatio) = getTrackScore(trackId)

                    for (step in 0 until totalSteps) {
                        if (!running.get() || gen != switchGeneration.get()) break

                        val barIdx = (step / 8) % bassNotes.size
                        val leadFreq = leadNotes[step % leadNotes.size]
                        val bassFreq = bassNotes[barIdx]
                        val harmonyFreq = leadFreq * chordRatio
                        val isKick = step % 2 == 0
                        val isHat = step % 2 == 1
                        val vol = volume * 0.24

                        for (i in 0 until stepSamples) {
                            val t = i.toDouble() / stepSamples
                            val sec = i.toDouble() / sampleRate

                            phaseLead += 2.0 * PI * leadFreq / sampleRate
                            phaseHarmony += 2.0 * PI * harmonyFreq / sampleRate
                            phaseBass += 2.0 * PI * bassFreq / sampleRate

                            // Smooth synth pluck envelope
                            val leadEnv = (if (t < 0.04) t / 0.04 else (1.0 - t) * (1.0 - t)).coerceIn(0.0, 1.0)
                            val harmEnv = (1.0 - t * 0.72).coerceIn(0.0, 1.0)
                            val bassEnv = (1.0 - t * 0.55).coerceIn(0.0, 1.0)

                            // Blend sine + subtle odd harmonic for warmer arcade texture
                            val lead = (sin(phaseLead) * 0.75 + sin(phaseLead * 2.0) * 0.25) * leadEnv * 0.42
                            val harm = sin(phaseHarmony) * harmEnv * 0.16
                            val bass = sin(phaseBass) * bassEnv * 0.34

                            val kick = if (isKick && t < 0.32) {
                                val kEnv = 1.0 - (t / 0.32)
                                sin(2.0 * PI * (128.0 - 78.0 * t) * sec) * kEnv * 0.42
                            } else 0.0

                            // Soft percussive shimmer hi-hat
                            val hat = if (isHat && t < 0.18) {
                                noiseSeed = (noiseSeed * 1103515245 + 12345) and 0x7fffffff
                                val white = ((noiseSeed / 1073741824.0) - 1.0)
                                white * (1.0 - t / 0.18) * 0.09
                            } else 0.0

                            val mixed = ((lead + harm + bass + kick + hat) * vol * Short.MAX_VALUE).toInt()
                            buf[i] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        }

                        audioTrack.write(buf, 0, buf.size)
                    }

                    // Advance automatically: 1 -> 2 -> 3 -> 1
                    trackId = trackId.next()
                }
            } catch (_: Throwable) {
                // Clean exit on interrupt or stop
            } finally {
                runCatching {
                    audioTrack.pause()
                    audioTrack.flush()
                    audioTrack.stop()
                    audioTrack.release()
                }
            }
        }.apply {
            name = "PartySeqMusicThread-$gen"
            isDaemon = true
        }
        synthThread = thread
        thread.start()
    }

    private fun getTrackScore(track: MusicTrackId): Triple<DoubleArray, DoubleArray, Double> {
        return when (track) {
            // Track 1: Neon Pulse — upbeat C-major arcade groove
            MusicTrackId.TRACK_1 -> Triple(
                doubleArrayOf(
                    261.6, 329.6, 392.0, 523.3, 392.0, 329.6, 293.7, 392.0,
                    329.6, 392.0, 493.9, 587.3, 493.9, 392.0, 349.2, 440.0
                ),
                doubleArrayOf(130.8, 146.8, 164.8, 130.8),
                1.25 // Major third shimmer
            )
            // Track 2: Arena Rush — high-energy A-minor battle rhythm
            MusicTrackId.TRACK_2 -> Triple(
                doubleArrayOf(
                    220.0, 261.6, 329.6, 392.0, 329.6, 440.0, 392.0, 329.6,
                    293.7, 329.6, 349.2, 440.0, 349.2, 329.6, 261.6, 246.9
                ),
                doubleArrayOf(110.0, 130.8, 146.8, 98.0),
                1.20 // Minor third tension
            )
            // Track 3: Champion Dawn — bright uplifting F-major finale
            MusicTrackId.TRACK_3 -> Triple(
                doubleArrayOf(
                    349.2, 440.0, 523.3, 440.0, 392.0, 440.0, 523.3, 659.3,
                    587.3, 523.3, 440.0, 392.0, 349.2, 392.0, 440.0, 523.3
                ),
                doubleArrayOf(174.6, 130.8, 146.8, 130.8),
                1.50 // Open fifth glow
            )
        }
    }

    private fun stopThread() {
        running.set(false)
        switchGeneration.incrementAndGet()
        synthThread?.interrupt()
        synthThread = null
    }

    fun release() {
        isPlaying = false
        stopThread()
    }
}
