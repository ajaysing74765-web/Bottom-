package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class LiquidSoundPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    fun playSelect() {
        playAsync { synthesizeTone(freqStart = 760.0, freqEnd = 920.0, durationMs = 65, volume = 0.22) }
    }

    fun playPour(units: Int) {
        val duration = (150 + units * 45).coerceAtMost(340)
        playAsync { synthesizeBubblePour(durationMs = duration, droplets = units.coerceIn(1, 4)) }
    }

    fun playInvalid() {
        playAsync { synthesizeTone(freqStart = 210.0, freqEnd = 150.0, durationMs = 110, volume = 0.24) }
    }

    fun playTubeComplete() {
        playAsync {
            synthesizeSequence(
                notes = listOf(587.33 to 85, 880.0 to 150),
                volume = 0.26
            )
        }
    }

    fun playLevelWin() {
        playAsync {
            synthesizeSequence(
                notes = listOf(523.25 to 90, 659.25 to 90, 783.99 to 95, 1046.5 to 230),
                volume = 0.28
            )
        }
    }

    fun release() {
        scope.cancel()
    }

    private fun playAsync(builder: () -> ShortArray) {
        scope.launch {
            runCatching {
                val pcm = builder()
                playPcm(pcm)
            }
        }
    }

    private fun synthesizeTone(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        volume: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / sampleRate
            val envelope = sin(PI * t) * exp(-2.8 * t)
            val sample = (sin(phase) * envelope * volume * Short.MAX_VALUE).toInt()
            out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeBubblePour(durationMs: Int, droplets: Int): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val segmentSize = (count / droplets).coerceAtLeast(1)
        for (d in 0 until droplets) {
            val offset = d * segmentSize
            val baseFreq = 320.0 + d * 85.0
            var phase = 0.0
            for (i in 0 until segmentSize) {
                val idx = offset + i
                if (idx >= count) break
                val t = i.toDouble() / segmentSize
                val freq = baseFreq + 220.0 * t * t
                phase += 2.0 * PI * freq / sampleRate
                val env = sin(PI * t) * exp(-1.6 * t)
                val wave = (sin(phase) + 0.3 * sin(phase * 2.0)) * env * 0.24
                out[idx] = (wave * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    private fun synthesizeSequence(
        notes: List<Pair<Double, Int>>,
        volume: Double
    ): ShortArray {
        val chunks = notes.map { (freq, dur) ->
            val n = (sampleRate * dur) / 1000
            ShortArray(n) { i ->
                val t = i.toDouble() / n
                val env = sin(PI * t.coerceAtMost(0.15) / 0.15) * exp(-2.4 * t)
                val angle = 2.0 * PI * freq * i / sampleRate
                val sample = (sin(angle) + 0.25 * sin(angle * 2.0)) * env * volume
                (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        val total = chunks.sumOf { it.size }
        val combined = ShortArray(total)
        var cursor = 0
        for (chunk in chunks) {
            chunk.copyInto(combined, cursor)
            cursor += chunk.size
        }
        return combined
    }

    private fun playPcm(pcm: ShortArray) {
        if (pcm.isEmpty()) return
        val byteSize = pcm.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(byteSize)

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
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = (pcm.size * 1000L / sampleRate) + 45L
            Thread.sleep(sleepMs)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}
