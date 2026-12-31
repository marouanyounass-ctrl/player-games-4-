package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Original copyright-free calm ambient background music synthesizer.
 * Loops a gentle, warm Cmaj7 -> Am7 -> Fmaj7 -> G6 arpeggio pad using streaming PCM AudioTrack.
 * Starts automatically in foreground when enabled and stops cleanly on pause/background/release.
 */
class BackgroundMusicEngine(initialEnabled: Boolean = true) {
    private val sampleRate = 22050
    private val lock = Any()

    @Volatile private var enabled = initialEnabled
    @Volatile private var foreground = false
    @Volatile private var released = false
    @Volatile private var playingThread: Thread? = null
    @Volatile private var activeTrack: AudioTrack? = null

    private val loopPcm: ShortArray by lazy { synthesizeCalmLoop() }

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        if (enabled && foreground && !released) {
            startPlayback()
        } else {
            stopPlayback()
        }
    }

    fun resume() {
        foreground = true
        if (enabled && !released) {
            startPlayback()
        }
    }

    fun pause() {
        foreground = false
        stopPlayback()
    }

    fun release() {
        released = true
        foreground = false
        stopPlayback()
    }

    private fun startPlayback() {
        synchronized(lock) {
            if (released || !enabled || !foreground) return
            if (playingThread?.isAlive == true) return

            val pcm = loopPcm
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val thread = Thread({
                val track = runCatching {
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
                        .setBufferSizeInBytes(minBuf * 2)
                        .build()
                }.getOrNull() ?: return@Thread

                synchronized(lock) {
                    if (released || !enabled || !foreground) {
                        runCatching { track.release() }
                        return@Thread
                    }
                    activeTrack = track
                }

                try {
                    runCatching { track.play() }
                    var offset = 0
                    val chunkSize = 2048
                    while (!released && enabled && foreground && !Thread.currentThread().isInterrupted) {
                        val remaining = pcm.size - offset
                        val count = remaining.coerceAtMost(chunkSize)
                        val written = runCatching { track.write(pcm, offset, count) }.getOrDefault(-1)
                        if (written < 0) break
                        offset += count
                        if (offset >= pcm.size) {
                            offset = 0
                        }
                    }
                } finally {
                    synchronized(lock) {
                        if (activeTrack === track) activeTrack = null
                        if (playingThread === Thread.currentThread()) playingThread = null
                    }
                    runCatching {
                        track.pause()
                        track.flush()
                        track.stop()
                    }
                    runCatching { track.release() }
                }
            }, "PartyCalmMusicThread").apply {
                isDaemon = true
                priority = Thread.MIN_PRIORITY + 1
            }

            playingThread = thread
            thread.start()
        }
    }

    private fun stopPlayback() {
        val threadToJoin: Thread?
        synchronized(lock) {
            threadToJoin = playingThread
            playingThread = null
            activeTrack?.let { track ->
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                }
            }
        }
        threadToJoin?.interrupt()
    }

    /**
     * Synthesizes a soothing ~16-second original ambient loop:
     * 4 bars x 4 seconds each (Cmaj7 -> Am7 -> Fmaj7 -> G6)
     * with soft sine pad chords and gentle plucked music-box notes.
     */
    private fun synthesizeCalmLoop(): ShortArray {
        val barDurationSec = 4.0
        val barCount = 4
        val totalSamples = (sampleRate * barDurationSec * barCount).toInt()
        val out = ShortArray(totalSamples)

        // Warm chord pads (root, 3rd, 5th/7th in Hz)
        val chords = arrayOf(
            doubleArrayOf(130.81, 196.00, 246.94, 329.63), // Cmaj7
            doubleArrayOf(110.00, 164.81, 196.00, 261.63), // Am7
            doubleArrayOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
            doubleArrayOf(146.83, 196.00, 246.94, 293.66)  // G6
        )

        // Gentle music-box / kalimba melody notes (time offset inside bar, freq Hz)
        val melodies = arrayOf(
            arrayOf(0.0 to 523.25, 0.75 to 659.25, 1.5 to 587.33, 2.25 to 493.88, 3.0 to 392.00),
            arrayOf(0.0 to 523.25, 0.75 to 440.00, 1.5 to 392.00, 2.25 to 523.25, 3.0 to 440.00),
            arrayOf(0.0 to 440.00, 0.75 to 523.25, 1.5 to 659.25, 2.25 to 523.25, 3.0 to 440.00),
            arrayOf(0.0 to 392.00, 0.75 to 493.88, 1.5 to 587.33, 2.25 to 493.88, 3.0 to 440.00)
        )

        val twoPi = 2.0 * PI
        val barSamples = (sampleRate * barDurationSec).toInt()
        val melodyDecay = 2.3

        for (i in 0 until totalSamples) {
            val barIdx = (i / barSamples).coerceIn(0, barCount - 1)
            val localSample = i % barSamples
            val localSec = localSample.toDouble() / sampleRate
            val barProgress = localSec / barDurationSec

            // Smooth pad fade in/out across each 4s bar so chords blend effortlessly
            val padEnv = when {
                barProgress < 0.14 -> barProgress / 0.14
                barProgress > 0.86 -> (1.0 - barProgress) / 0.14
                else -> 1.0
            }

            // Very soft slow breathing modulation
            val lfo = 0.88 + 0.12 * sin(twoPi * 0.25 * (i.toDouble() / sampleRate))

            var padSum = 0.0
            val chord = chords[barIdx]
            for (noteFreq in chord) {
                padSum += sin(twoPi * noteFreq * (i.toDouble() / sampleRate))
            }
            padSum *= (0.048 * padEnv * lfo) / chord.size * 2.2

            // Soft music-box melody chimes
            var chimeSum = 0.0
            for ((startSec, freq) in melodies[barIdx]) {
                val dt = localSec - startSec
                if (dt >= 0.0 && dt < 2.2) {
                    val attack = if (dt < 0.025) dt / 0.025 else 1.0
                    val decay = exp(-melodyDecay * dt)
                    val fundamental = sin(twoPi * freq * dt)
                    val overtone = sin(twoPi * freq * 2.0 * dt) * 0.18
                    chimeSum += (fundamental + overtone) * attack * decay * 0.052
                }
            }

            // Subtle crossfade at loop boundaries for zero click
            val edgeFadeSamples = sampleRate / 10
            val loopEnv = when {
                i < edgeFadeSamples -> i.toDouble() / edgeFadeSamples
                i > totalSamples - edgeFadeSamples -> (totalSamples - i).toDouble() / edgeFadeSamples
                else -> 1.0
            }

            val mixed = ((padSum + chimeSum) * loopEnv).coerceIn(-0.45, 0.45)
            out[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
