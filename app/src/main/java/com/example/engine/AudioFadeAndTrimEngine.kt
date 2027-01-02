package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

/**
 * Pure-Kotlin offline PCM utilities for smooth cosine Fade-In/Fade-Out,
 * trailing silence tail polish, and precise Start/End clip trimming.
 */
object AudioFadeAndTrimEngine {

    fun applyFadeAndTail(
        pcm: WavPcmData,
        fadeInMs: Int = 1000,
        fadeOutMs: Int = 1500,
        tailSilenceMs: Int = 400,
    ): WavPcmData {
        if (pcm.samples.isEmpty()) return pcm
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val tailSamples = ((sr.toLong() * tailSilenceMs.coerceIn(0, 3000)) / 1000L).toInt()
        val out = ShortArray(pcm.samples.size + tailSamples)
        System.arraycopy(pcm.samples, 0, out, 0, pcm.samples.size)

        val fadeInSamples = ((sr.toLong() * fadeInMs.coerceIn(0, 5000)) / 1000L)
            .toInt().coerceAtMost(pcm.samples.size / 2)
        for (i in 0 until fadeInSamples) {
            val t = i.toFloat() / fadeInSamples.coerceAtLeast(1)
            val gain = 0.5f - 0.5f * cos(t * PI).toFloat()
            out[i] = (out[i] * gain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        val fadeOutSamples = ((sr.toLong() * fadeOutMs.coerceIn(0, 5000)) / 1000L)
            .toInt().coerceAtMost(pcm.samples.size / 2)
        val fadeStart = pcm.samples.size - fadeOutSamples
        for (i in 0 until fadeOutSamples) {
            val t = i.toFloat() / fadeOutSamples.coerceAtLeast(1)
            val gain = 0.5f + 0.5f * cos(t * PI).toFloat()
            val idx = fadeStart + i
            out[idx] = (out[idx] * gain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        return WavPcmData(sr, out)
    }

    fun trimWav(
        pcm: WavPcmData,
        startMs: Long,
        endMs: Long,
        applyMicroFade: Boolean = true,
    ): WavPcmData {
        if (pcm.samples.isEmpty()) return pcm
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val totalSamples = pcm.samples.size
        val sIdx = ((startMs.coerceAtLeast(0L) * sr) / 1000L).toInt().coerceIn(0, (totalSamples - 1).coerceAtLeast(0))
        val eIdx = ((endMs.coerceAtLeast(startMs + 200L) * sr) / 1000L).toInt().coerceIn(sIdx + 1, totalSamples)
        val sliced = pcm.samples.copyOfRange(sIdx, eIdx)
        val result = WavPcmData(sr, sliced)
        return if (applyMicroFade) {
            applyFadeAndTail(result, fadeInMs = 120, fadeOutMs = 220, tailSilenceMs = 0)
        } else result
    }
}
