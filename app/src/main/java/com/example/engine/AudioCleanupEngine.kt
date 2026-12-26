package com.example.engine

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Parameters for non-destructive audio noise reduction and trimming on synthesized PCM audio. */
data class AudioCleanupConfig(
    val highPassEnabled: Boolean = true,
    val noiseReductionPercent: Int = 35,
    val startTrimMs: Long = 0L,
    val endTrimMs: Long = 0L, // 0 means keep through end of clip
)

/**
 * Pure-Kotlin PCM audio cleanup & trimmer engine:
 *  - Optional 80 Hz 1-pole high-pass rumble cut
 *  - Adaptive frame noise-floor estimator + smooth downward expander/gate
 *  - Automatic leading/trailing silence detection
 *  - Sample-accurate start/end trimming with 6 ms anti-click fades
 */
object AudioCleanupEngine {

    /** Returns (startMs, endMs) trimming leading and trailing silence below threshold. */
    fun detectSilenceTrimBounds(
        pcm: WavPcmData,
        thresholdDb: Float = -42f,
        paddingMs: Long = 60L,
    ): Pair<Long, Long> {
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val totalMs = ((pcm.samples.size.toLong() * 1000L) / sr).coerceAtLeast(0L)
        if (pcm.samples.isEmpty() || totalMs < 250L) return 0L to totalMs

        val ampThresh = Math.pow(10.0, thresholdDb / 20.0) * 32_768.0
        val frameSize = (sr * 0.015).toInt().coerceAtLeast(64)
        var firstActive = 0
        var lastActive = pcm.samples.size - 1

        var i = 0
        while (i < pcm.samples.size) {
            val end = min(pcm.samples.size, i + frameSize)
            var peak = 0
            for (j in i until end) {
                val v = abs(pcm.samples[j].toInt())
                if (v > peak) peak = v
            }
            if (peak >= ampThresh) {
                firstActive = i
                break
            }
            i = end
        }

        i = pcm.samples.size
        while (i > firstActive) {
            val start = max(firstActive, i - frameSize)
            var peak = 0
            for (j in start until i) {
                val v = abs(pcm.samples[j].toInt())
                if (v > peak) peak = v
            }
            if (peak >= ampThresh) {
                lastActive = i - 1
                break
            }
            i = start
        }

        val padSamples = ((paddingMs * sr) / 1000L).toInt()
        val trimmedStartSample = (firstActive - padSamples).coerceAtLeast(0)
        val trimmedEndSample = (lastActive + padSamples).coerceAtMost(pcm.samples.size - 1)
        val startMs = (trimmedStartSample.toLong() * 1000L) / sr
        val endMs = ((trimmedEndSample.toLong() + 1L) * 1000L) / sr
        return startMs.coerceIn(0L, totalMs) to endMs.coerceIn(min(totalMs, startMs + 120L), totalMs)
    }

    /** Apply trim, rumble high-pass filter, adaptive noise reduction, and anti-click fades. */
    fun applyCleanupAndTrim(
        pcm: WavPcmData,
        config: AudioCleanupConfig,
    ): WavPcmData {
        if (pcm.samples.isEmpty()) return pcm
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val totalSamples = pcm.samples.size

        val startIdx = ((config.startTrimMs.coerceAtLeast(0L) * sr) / 1000L).toInt()
            .coerceIn(0, (totalSamples - 1).coerceAtLeast(0))
        val requestedEnd = if (config.endTrimMs <= 0L) {
            totalSamples
        } else {
            ((config.endTrimMs * sr) / 1000L).toInt().coerceIn(startIdx + 1, totalSamples)
        }
        val sliceLen = (requestedEnd - startIdx).coerceAtLeast(1)
        val buf = DoubleArray(sliceLen) { pcm.samples[startIdx + it] / 32_768.0 }

        // 1. Optional 80 Hz 1-pole high-pass filter to remove low-end rumble/hum
        if (config.highPassEnabled && buf.size > 16) {
            val rc = 1.0 / (2.0 * Math.PI * 80.0)
            val dt = 1.0 / sr.toDouble()
            val alpha = rc / (rc + dt)
            var prevX = buf[0]
            var prevY = 0.0
            for (i in buf.indices) {
                val x = buf[i]
                val y = alpha * (prevY + x - prevX)
                buf[i] = y
                prevX = x
                prevY = y
            }
        }

        // 2. Adaptive noise-floor estimator + smooth soft-knee downward expander
        val nr = config.noiseReductionPercent.coerceIn(0, 100) / 100.0
        if (nr > 0.02 && buf.size > 256) {
            val frameLen = (sr * 0.02).toInt().coerceAtLeast(64)
            val frameRmsList = ArrayList<Double>(buf.size / frameLen + 1)
            var pos = 0
            while (pos < buf.size) {
                val end = min(buf.size, pos + frameLen)
                var sumSq = 0.0
                for (j in pos until end) sumSq += buf[j] * buf[j]
                frameRmsList.add(sqrt(sumSq / (end - pos).coerceAtLeast(1)))
                pos = end
            }
            frameRmsList.sort()
            val p10Idx = ((frameRmsList.size - 1) * 0.12).roundToInt().coerceIn(0, frameRmsList.lastIndex)
            val noiseFloor = (frameRmsList[p10Idx] * (1.2 + nr * 2.4)).coerceIn(0.002, 0.09)
            val maxAttenuation = (1.0 - nr * 0.85).coerceIn(0.12, 1.0)

            var env = 0.0
            var gain = 1.0
            val envAtk = exp(-1.0 / (0.006 * sr))
            val envRel = exp(-1.0 / (0.08 * sr))
            val gainAtk = exp(-1.0 / (0.004 * sr))
            val gainRel = exp(-1.0 / (0.09 * sr))

            for (i in buf.indices) {
                val mag = abs(buf[i])
                env = if (mag > env) envAtk * env + (1.0 - envAtk) * mag else envRel * env + (1.0 - envRel) * mag
                val targetGain = if (env >= noiseFloor * 1.35) {
                    1.0
                } else {
                    val ratio = (env / (noiseFloor * 1.35)).coerceIn(0.0, 1.0)
                    maxAttenuation + (1.0 - maxAttenuation) * (ratio * ratio)
                }
                gain = if (targetGain > gain) gainAtk * gain + (1.0 - gainAtk) * targetGain
                else gainRel * gain + (1.0 - gainRel) * targetGain
                buf[i] *= gain
            }
        }

        // 3. Tiny 6 ms fade-in / fade-out to avoid splice clicks after trimming
        val fadeSamples = min((sr * 0.006).toInt().coerceAtLeast(8), buf.size / 2)
        for (i in 0 until fadeSamples) {
            val f = i.toDouble() / fadeSamples.coerceAtLeast(1)
            buf[i] *= f
            buf[buf.size - 1 - i] *= f
        }

        val out = ShortArray(buf.size) { idx ->
            (buf[idx] * 32_767.0).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return WavPcmData(sr, out)
    }
}
