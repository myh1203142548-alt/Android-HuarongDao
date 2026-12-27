package com.huarongdao.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine {
    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    private val slideSamples = synthesizeWoodKnock(freqHz = 320.0, bodyFreqHz = 155.0, durationMs = 45, amp = 0.50)
    private val undoSamples = synthesizeWoodKnock(freqHz = 480.0, bodyFreqHz = 230.0, durationMs = 35, amp = 0.40)
    private val hintSamples = synthesizeJadeBell()
    private val winSamples = synthesizePentatonicWin()

    private var slideTrack: AudioTrack? = null
    private var undoTrack: AudioTrack? = null
    private var hintTrack: AudioTrack? = null
    private var winTrack: AudioTrack? = null

    fun playSlide() = playAsync {
        if (slideTrack == null) slideTrack = createStaticTrack(slideSamples)
        replayTrack(slideTrack)
    }

    fun playUndo() = playAsync {
        if (undoTrack == null) undoTrack = createStaticTrack(undoSamples)
        replayTrack(undoTrack)
    }

    fun playHint() = playAsync {
        if (hintTrack == null) hintTrack = createStaticTrack(hintSamples)
        replayTrack(hintTrack)
    }

    fun playWin() = playAsync {
        if (winTrack == null) winTrack = createStaticTrack(winSamples)
        replayTrack(winTrack)
    }

    private fun playAsync(block: () -> Unit) {
        runCatching {
            if (!executor.isShutdown) {
                executor.execute { runCatching(block) }
            }
        }
    }

    private fun createStaticTrack(samples: ShortArray): AudioTrack? {
        return runCatching {
            val bufferBytes = samples.size * 2
            val track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return@runCatching null
            }
            track.write(samples, 0, samples.size)
            track
        }.getOrNull()
    }

    private fun replayTrack(track: AudioTrack?) {
        if (track == null || track.state != AudioTrack.STATE_INITIALIZED) return
        runCatching {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.pause()
            }
            track.flush()
            track.setPlaybackHeadPosition(0)
            track.play()
        }
    }

    fun release() {
        runCatching {
            executor.execute {
                listOf(slideTrack, undoTrack, hintTrack, winTrack).forEach { track ->
                    runCatching {
                        track?.stop()
                        track?.release()
                    }
                }
                slideTrack = null
                undoTrack = null
                hintTrack = null
                winTrack = null
            }
            executor.shutdown()
        }
    }

    private fun synthesizeWoodKnock(
        freqHz: Double,
        bodyFreqHz: Double,
        durationMs: Int,
        amp: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 90.0)
            val attack = if (i < 25) i / 25.0 else 1.0
            val signal = 0.65 * sin(2.0 * PI * freqHz * t) +
                0.35 * sin(2.0 * PI * bodyFreqHz * t)
            (signal * env * attack * amp * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun synthesizeJadeBell(): ShortArray {
        val count = (sampleRate * 130) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 24.0)
            val attack = if (i < 40) i / 40.0 else 1.0
            val signal = 0.72 * sin(2.0 * PI * 880.0 * t) +
                0.28 * sin(2.0 * PI * 1320.0 * t)
            (signal * env * attack * 0.36 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun synthesizePentatonicWin(): ShortArray {
        // C5, D5, E5, G5, A5, C6
        val notes = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.00, 1046.50)
        val noteStepSamples = (sampleRate * 90) / 1000
        val tailSamples = (sampleRate * 260) / 1000
        val total = (notes.size - 1) * noteStepSamples + tailSamples
        val buffer = DoubleArray(total)

        for ((idx, freq) in notes.withIndex()) {
            val start = idx * noteStepSamples
            val len = if (idx == notes.lastIndex) tailSamples else (sampleRate * 190) / 1000
            for (j in 0 until len) {
                val pos = start + j
                if (pos >= total) break
                val t = j.toDouble() / sampleRate
                val attack = if (j < 45) j / 45.0 else 1.0
                val decay = exp(-t * if (idx == notes.lastIndex) 9.0 else 16.0)
                val tone = 0.75 * sin(2.0 * PI * freq * t) + 0.25 * sin(2.0 * PI * freq * 2.0 * t)
                buffer[pos] += tone * attack * decay * 0.28
            }
        }

        return ShortArray(total) { i ->
            (buffer[i] * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }
}
