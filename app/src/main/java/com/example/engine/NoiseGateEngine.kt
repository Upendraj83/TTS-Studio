package com.example.engine

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

data class NoiseGateConfig(
    val thresholdDb: Float = -38f,
    val attackMs: Float = 8f,
    val holdMs: Float = 120f,
    val releaseMs: Float = 180f,
    val reductionDb: Float = -24f,
)

enum class NoiseGatePreset(val label: String, val config: NoiseGateConfig) {
    GENTLE("Gentle", NoiseGateConfig(thresholdDb = -44f, attackMs = 10f, holdMs = 160f, releaseMs = 220f, reductionDb = -14f)),
    PODCAST("Podcast Clean", NoiseGateConfig(thresholdDb = -38f, attackMs = 8f, holdMs = 120f, releaseMs = 180f, reductionDb = -24f)),
    STUDIO_TIGHT("Studio Tight", NoiseGateConfig(thresholdDb = -32f, attackMs = 5f, holdMs = 80f, releaseMs = 130f, reductionDb = -36f)),
    BREATH_STRIP("Breath Strip", NoiseGateConfig(thresholdDb = -30f, attackMs = 4f, holdMs = 60f, releaseMs = 110f, reductionDb = -40f)),
}

data class NoiseGateResult(
    val pcm: WavPcmData,
    val gatedPercent: Int,
    val peakAfterDb: Float,
)

/**
 * Pure-Kotlin soft-knee noise gate & silence polisher with attack, hold, and release envelopes.
 */
object NoiseGateEngine {

    fun applyNoiseGate(pcm: WavPcmData, config: NoiseGateConfig): NoiseGateResult {
        val input = pcm.samples
        if (input.isEmpty()) return NoiseGateResult(pcm, 0, -96f)
        val sr = pcm.sampleRate.coerceAtLeast(8000)

        val threshLin = 10.0.pow(config.thresholdDb.coerceIn(-60f, -10f) / 20.0).toFloat()
        val floorGain = 10.0.pow(config.reductionDb.coerceIn(-60f, 0f) / 20.0).toFloat()
        val attackCoeff = exp(-1.0 / ((config.attackMs.coerceIn(1f, 100f) / 1000.0) * sr)).toFloat()
        val releaseCoeff = exp(-1.0 / ((config.releaseMs.coerceIn(10f, 800f) / 1000.0) * sr)).toFloat()
        val envCoeff = exp(-1.0 / (0.008 * sr)).toFloat()
        val holdSamples = ((config.holdMs.coerceIn(0f, 600f) / 1000f) * sr).roundToInt()

        var envelope = 0f
        var gain = 1f
        var holdCounter = 0
        var gatedCount = 0
        var peakAbs = 0f

        val out = ShortArray(input.size) { i ->
            val x = input[i] / 32768f
            val level = abs(x)
            envelope = if (level > envelope) {
                level + envCoeff * (envelope - level)
            } else {
                envCoeff * envelope + (1f - envCoeff) * level
            }

            val targetGain = if (envelope >= threshLin) {
                holdCounter = holdSamples
                1f
            } else if (holdCounter > 0) {
                holdCounter--
                1f
            } else {
                // Soft transition zone (3 dB below threshold) to prevent abrupt clicks
                val softRatio = ((envelope / threshLin.coerceAtLeast(1e-5f)).coerceIn(0f, 1f))
                val knee = softRatio * softRatio
                floorGain + (1f - floorGain) * knee * 0.25f
            }

            gain = if (targetGain > gain) {
                targetGain + attackCoeff * (gain - targetGain)
            } else {
                targetGain + releaseCoeff * (gain - targetGain)
            }
            if (gain < 0.7f) gatedCount++

            val y = (x * gain).coerceIn(-1f, 1f)
            val ay = abs(y)
            if (ay > peakAbs) peakAbs = ay
            (y * 32767f).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }

        val gatedPct = ((gatedCount * 100f) / input.size).roundToInt().coerceIn(0, 100)
        val peakDb = if (peakAbs > 1e-5f) (20f * log10(peakAbs)).coerceIn(-96f, 0f) else -96f
        return NoiseGateResult(WavPcmData(sr, out), gatedPct, peakDb)
    }
}
