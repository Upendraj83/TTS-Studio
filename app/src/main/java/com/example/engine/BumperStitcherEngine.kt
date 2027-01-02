package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure-Kotlin offline Intro & Outro audio bumper stitcher with smooth
 * equal-power cosine crossfades and automatic sample-rate alignment.
 */
object BumperStitcherEngine {

    fun stitch(
        mainPcm: WavPcmData,
        introPcm: WavPcmData? = null,
        outroPcm: WavPcmData? = null,
        crossfadeMs: Int = 280,
    ): WavPcmData {
        if (mainPcm.samples.isEmpty()) return mainPcm
        val sr = mainPcm.sampleRate.coerceAtLeast(8000)
        var current = mainPcm

        if (introPcm != null && introPcm.samples.isNotEmpty()) {
            val alignedIntro = WavAudioProcessor.resample(introPcm, sr)
            current = joinWithCrossfade(alignedIntro, current, sr, crossfadeMs)
        }
        if (outroPcm != null && outroPcm.samples.isNotEmpty()) {
            val alignedOutro = WavAudioProcessor.resample(outroPcm, sr)
            current = joinWithCrossfade(current, alignedOutro, sr, crossfadeMs)
        }
        return current
    }

    private fun joinWithCrossfade(
        first: WavPcmData,
        second: WavPcmData,
        sampleRate: Int,
        crossfadeMs: Int,
    ): WavPcmData {
        val maxFade = minOf(first.samples.size, second.samples.size) / 2
        val fadeSamples = ((sampleRate.toLong() * crossfadeMs.coerceIn(0, 1200)) / 1000L)
            .toInt()
            .coerceIn(0, maxFade)
        val outLen = first.samples.size + second.samples.size - fadeSamples
        val out = ShortArray(outLen.coerceAtLeast(1))

        val firstCopyLen = first.samples.size - fadeSamples
        if (firstCopyLen > 0) {
            System.arraycopy(first.samples, 0, out, 0, firstCopyLen)
        }

        for (i in 0 until fadeSamples) {
            val t = i.toFloat() / fadeSamples.coerceAtLeast(1)
            val gainA = cos(t * PI * 0.5).toFloat()
            val gainB = sin(t * PI * 0.5).toFloat()
            val sampleA = first.samples[firstCopyLen + i].toFloat() * gainA
            val sampleB = second.samples[i].toFloat() * gainB
            out[firstCopyLen + i] = (sampleA + sampleB)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }

        val secondCopyLen = second.samples.size - fadeSamples
        if (secondCopyLen > 0) {
            System.arraycopy(second.samples, fadeSamples, out, first.samples.size, secondCopyLen)
        }

        return WavPcmData(sampleRate, out)
    }
}
