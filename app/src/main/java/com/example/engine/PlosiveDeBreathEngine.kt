package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class PlosiveCleanStats(
    val hpfCutoffHz: Int,
    val plosiveBurstsTamed: Int,
    val breathFramesSoftened: Int,
    val peakDeltaDb: Float,
)

data class PlosiveCleanOutput(
    val pcm: WavPcmData,
    val stats: PlosiveCleanStats,
)

enum class PlosivePreset(
    val label: String,
    val hpfHz: Int,
    val plosiveThresholdRatio: Float,
    val deBreathEnabled: Boolean,
    val breathReductionDb: Float,
) {
    SUBTLE("Subtle", 85, 0.42f, true, 6f),
    PODCAST("Podcast", 115, 0.34f, true, 10f),
    BROADCAST("Broadcast Pop-Cut", 150, 0.28f, true, 14f),
}

/**
 * Pure-Kotlin offline plosive (P/B/F mic pop) and gentle breath-tail softener DSP.
 * Combines a 2nd-order Butterworth high-pass filter, low-band transient pop ducking,
 * and a soft downward expander targeting quiet inter-phrase breath noise.
 */
object PlosiveDeBreathEngine {

    fun process(
        pcm: WavPcmData,
        hpfCutoffHz: Int = 115,
        plosiveThresholdRatio: Float = 0.34f,
        deBreathEnabled: Boolean = true,
        breathReductionDb: Float = 10f,
    ): PlosiveCleanOutput {
        val input = pcm.samples
        if (input.isEmpty()) {
            return PlosiveCleanOutput(
                pcm = pcm,
                stats = PlosiveCleanStats(hpfCutoffHz, 0, 0, 0f),
            )
        }
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val cutoff = hpfCutoffHz.coerceIn(60, 220)
        val originalPeak = input.maxOf { abs(it.toInt()) }.coerceAtLeast(1)

        // Step 1: 2nd-order Butterworth High-Pass Filter to cut sub-bass rumble & mic pops
        val omega = 2.0 * PI * cutoff / sr
        val sn = sin(omega)
        val cs = cos(omega)
        val alpha = sn / sqrt(2.0)
        val b0 = (1.0 + cs) / 2.0
        val b1 = -(1.0 + cs)
        val b2 = (1.0 + cs) / 2.0
        val a0 = 1.0 + alpha
        val a1 = -2.0 * cs
        val a2 = 1.0 - alpha

        val nb0 = (b0 / a0).toFloat()
        val nb1 = (b1 / a0).toFloat()
        val nb2 = (b2 / a0).toFloat()
        val na1 = (a1 / a0).toFloat()
        val na2 = (a2 / a0).toFloat()

        val filtered = FloatArray(input.size)
        var x1 = 0f
        var x2 = 0f
        var y1 = 0f
        var y2 = 0f
        for (i in input.indices) {
            val x0 = input[i].toFloat()
            val y0 = nb0 * x0 + nb1 * x1 + nb2 * x2 - na1 * y1 - na2 * y2
            filtered[i] = y0
            x2 = x1
            x1 = x0
            y2 = y1
            y1 = y0
        }

        // Step 2: Low-band transient detector (~220Hz one-pole low-pass) to tame sharp P/B bursts
        val lpCoeff = (2.0 * PI * 220.0 / sr).toFloat().coerceIn(0.01f, 0.35f)
        val frameSize = ((sr * 15) / 1000).coerceAtLeast(64)
        var lpState = 0f
        var lowSum = 0.0
        var fullSum = 0.0
        var burstCount = 0
        var breathFrames = 0

        // Soft breath reduction range: ~ -46 dBFS to -27 dBFS
        val breathLowAmp = 32767f * 10f.pow(-46f / 20f)
        val breathHighAmp = 32767f * 10f.pow(-27f / 20f)
        val minBreathGain = 10f.pow(-breathReductionDb.coerceIn(0f, 18f) / 20f)
        var smoothedGain = 1f
        val gainAttack = 0.35f
        val gainRelease = 0.12f

        val outSamples = ShortArray(filtered.size)
        var f = 0
        while (f < filtered.size) {
            val end = minOf(f + frameSize, filtered.size)
            val len = (end - f).coerceAtLeast(1)
            lowSum = 0.0
            fullSum = 0.0
            for (i in f until end) {
                val s = filtered[i]
                lpState += (s - lpState) * lpCoeff
                lowSum += (lpState * lpState).toDouble()
                fullSum += (s * s).toDouble()
            }
            val lowRms = sqrt(lowSum / len).toFloat()
            val fullRms = sqrt(fullSum / len).toFloat()

            var targetGain = 1f
            // Strong low-end energy burst relative to overall frame => likely plosive pop
            if (fullRms > 1800f && lowRms / max(fullRms, 1f) > plosiveThresholdRatio) {
                targetGain = minOf(targetGain, 0.56f) // ~ -5 dB dip
                burstCount++
            }
            // Quiet phrase-gap breath noise => gentle downward expansion without clipping words
            if (deBreathEnabled && fullRms in breathLowAmp..breathHighAmp) {
                val norm = ((fullRms - breathLowAmp) / (breathHighAmp - breathLowAmp)).coerceIn(0f, 1f)
                val breathTarget = minBreathGain + (1f - minBreathGain) * (norm * norm)
                targetGain = minOf(targetGain, breathTarget)
                breathFrames++
            }

            for (i in f until end) {
                val coeff = if (targetGain < smoothedGain) gainAttack else gainRelease
                smoothedGain += (targetGain - smoothedGain) * coeff
                val v = filtered[i] * smoothedGain
                outSamples[i] = v.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            f = end
        }

        val newPeak = outSamples.maxOf { abs(it.toInt()) }.coerceAtLeast(1)
        val deltaDb = (20.0 * log10(newPeak.toDouble() / originalPeak.toDouble())).toFloat()
        return PlosiveCleanOutput(
            pcm = WavPcmData(sr, outSamples),
            stats = PlosiveCleanStats(
                hpfCutoffHz = cutoff,
                plosiveBurstsTamed = burstCount,
                breathFramesSoftened = breathFrames,
                peakDeltaDb = deltaDb,
            ),
        )
    }
}
