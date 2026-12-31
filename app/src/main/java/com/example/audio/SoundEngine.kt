package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight zero-asset offline arcade sound synthesizer using PCM AudioTrack.
 * Includes per-sound throttling, bounded queue, and instant stopAll() cancellation
 * so looping/queued sounds never continue after a round ends or screen exits.
 */
class SoundEngine(var enabled: Boolean = true) {
    private val sampleRate = 22050
    private val generation = AtomicInteger(0)
    private val lastPlayedMs = ConcurrentHashMap<String, Long>()
    private val trackLock = Any()
    @Volatile private var activeTrack: AudioTrack? = null
    @Volatile private var released = false

    private val queue = LinkedBlockingQueue<Runnable>(4)
    private val executor = ThreadPoolExecutor(
        1,
        1,
        0L,
        TimeUnit.MILLISECONDS,
        queue
    ) { r ->
        Thread(r, "PartySoundThread").apply { isDaemon = true }
    }

    fun playCountdownTick() = playTone("tick", 520.0, 85, 0.22, minCooldownMs = 120)
    fun playGo() = playSequence("go", listOf(660.0 to 65, 880.0 to 120), 0.25, minCooldownMs = 180)
    fun playPickup() = playSequence("pickup", listOf(580.0 to 45, 920.0 to 65), 0.19, minCooldownMs = 65)
    fun playGoldenPickup() = playSequence(
        "golden",
        listOf(784.0 to 45, 1046.0 to 45, 1318.0 to 80),
        0.23,
        minCooldownMs = 100
    )
    fun playTap() = playTone("tap", 440.0, 32, 0.13, minCooldownMs = 45)
    fun playRaceTap(pitchBoost: Float) = playTone(
        "race_tap",
        (360.0 + pitchBoost * 240.0).coerceIn(320.0, 680.0),
        30,
        0.13,
        minCooldownMs = 40
    )
    fun playSwipe() = playSweep("swipe", 300.0, 520.0, 48, 0.13, minCooldownMs = 70)
    fun playDash() = playSweep("dash", 240.0, 560.0, 80, 0.20, minCooldownMs = 150)
    fun playBump() = playSweep("bump", 190.0, 75.0, 68, 0.24, minCooldownMs = 170)
    fun playPuckHit() = playSweep("puck", 340.0, 140.0, 48, 0.22, minCooldownMs = 70)
    fun playGoal() = playSequence(
        "goal",
        listOf(523.0 to 65, 659.0 to 65, 1046.0 to 160),
        0.26,
        minCooldownMs = 300
    )
    fun playCluck() = playSequence("cluck", listOf(680.0 to 35, 900.0 to 40), 0.18, minCooldownMs = 110)
    fun playSteal() = playSweep("steal", 560.0, 260.0, 95, 0.22, minCooldownMs = 160)
    fun playDeposit() = playSequence("deposit", listOf(620.0 to 45, 960.0 to 80), 0.22, minCooldownMs = 80)
    fun playBomb() = playSweep("bomb", 220.0, 62.0, 160, 0.28, minCooldownMs = 160)
    fun playCrash() = playSweep("crash", 160.0, 50.0, 150, 0.24, minCooldownMs = 150)
    fun playPowerUp() = playSequence(
        "powerup",
        listOf(587.0 to 40, 880.0 to 45, 1175.0 to 75),
        0.24,
        minCooldownMs = 90
    )
    fun playShieldBlock() = playSequence(
        "shield_block",
        listOf(980.0 to 35, 660.0 to 70),
        0.23,
        minCooldownMs = 120
    )
    fun playWin() {
        stopAll()
        playSequence(
            "win",
            listOf(
                523.25 to 75,
                659.25 to 75,
                783.99 to 75,
                1046.50 to 110,
                783.99 to 65,
                1046.50 to 270
            ),
            0.26,
            minCooldownMs = 300,
            force = true
        )
    }

    fun playLose() {
        stopAll()
        playSequence(
            "lose",
            listOf(
                392.00 to 115,
                349.23 to 115,
                311.13 to 140,
                261.63 to 260
            ),
            0.21,
            minCooldownMs = 300,
            force = true
        )
    }

    fun playXoMark(isX: Boolean) {
        if (isX) {
            playSweep("xo_x", 520.0, 740.0, 58, 0.20, minCooldownMs = 45)
        } else {
            playSweep("xo_o", 680.0, 480.0, 62, 0.20, minCooldownMs = 45)
        }
    }

    fun playDraw() {
        stopAll()
        playSequence(
            "draw",
            listOf(
                440.00 to 110,
                440.00 to 90,
                392.00 to 190
            ),
            0.20,
            minCooldownMs = 300,
            force = true
        )
    }

    /**
     * Immediately drops all queued sounds and stops/releases the currently playing AudioTrack.
     * Safe to call from any thread (including Compose onDispose and ViewModel navigation).
     */
    fun stopAll() {
        generation.incrementAndGet()
        queue.clear()
        synchronized(trackLock) {
            activeTrack?.let { track ->
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                }
                runCatching { track.release() }
            }
            activeTrack = null
        }
    }

    private fun canPlay(key: String, minCooldownMs: Long, force: Boolean): Boolean {
        if (!enabled || released) return false
        if (force) return true
        val now = System.currentTimeMillis()
        val prev = lastPlayedMs[key] ?: 0L
        if (now - prev < minCooldownMs) return false
        lastPlayedMs[key] = now
        return true
    }

    private fun enqueue(token: Int, block: () -> Unit) {
        if (released || token != generation.get()) return
        if (queue.remainingCapacity() == 0) {
            queue.poll() // Drop oldest queued sound instead of building a backlog
        }
        runCatching {
            executor.execute {
                if (released || token != generation.get()) return@execute
                runCatching(block)
            }
        }
    }

    private fun playTone(
        key: String,
        freq: Double,
        durationMs: Int,
        volume: Double,
        minCooldownMs: Long,
        force: Boolean = false
    ) {
        if (!canPlay(key, minCooldownMs, force)) return
        val token = generation.get()
        enqueue(token) {
            val samples = generateSine(freq, freq, durationMs, volume)
            writeSamples(samples, token)
        }
    }

    private fun playSweep(
        key: String,
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        volume: Double,
        minCooldownMs: Long,
        force: Boolean = false
    ) {
        if (!canPlay(key, minCooldownMs, force)) return
        val token = generation.get()
        enqueue(token) {
            val samples = generateSine(startFreq, endFreq, durationMs, volume)
            writeSamples(samples, token)
        }
    }

    private fun playSequence(
        key: String,
        notes: List<Pair<Double, Int>>,
        volume: Double,
        minCooldownMs: Long,
        force: Boolean = false
    ) {
        if (!canPlay(key, minCooldownMs, force)) return
        val token = generation.get()
        enqueue(token) {
            val chunks = notes.map { (freq, dur) -> generateSine(freq, freq, dur, volume) }
            val total = chunks.sumOf { it.size }
            val merged = ShortArray(total)
            var offset = 0
            for (c in chunks) {
                System.arraycopy(c, 0, merged, offset, c.size)
                offset += c.size
            }
            writeSamples(merged, token)
        }
    }

    private fun generateSine(
        startFreq: Double,
        endFreq: Double,
        durationMs: Int,
        volume: Double
    ): ShortArray {
        val count = ((sampleRate * durationMs) / 1000).coerceAtLeast(1)
        val buffer = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = when {
                t < 0.08 -> t / 0.08
                t > 0.72 -> (1.0 - t) / 0.28
                else -> 1.0
            }.coerceIn(0.0, 1.0)
            val sample = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
            buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun writeSamples(samples: ShortArray, token: Int) {
        if (released || token != generation.get()) return
        val byteSize = samples.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(byteSize.coerceAtLeast(1024))
            .build()

        synchronized(trackLock) {
            if (released || token != generation.get()) {
                runCatching { track.release() }
                return
            }
            activeTrack?.let { prev ->
                runCatching {
                    prev.pause()
                    prev.flush()
                    prev.stop()
                    prev.release()
                }
            }
            activeTrack = track
        }

        try {
            track.write(samples, 0, samples.size)
            track.play()
            val totalWaitMs = ((samples.size * 1000L) / sampleRate) + 25L
            var waited = 0L
            while (waited < totalWaitMs && !released && token == generation.get()) {
                val slice = (totalWaitMs - waited).coerceAtMost(20L)
                Thread.sleep(slice)
                waited += slice
            }
        } finally {
            synchronized(trackLock) {
                if (activeTrack === track) {
                    activeTrack = null
                }
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun release() {
        released = true
        stopAll()
        executor.shutdownNow()
    }
}
