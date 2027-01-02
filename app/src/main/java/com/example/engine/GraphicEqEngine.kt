package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

data class EqBandConfig(
    val bass80HzDb: Float = 0f,
    val warmth250HzDb: Float = 0f,
    val mid1kHzDb: Float = 0f,
    val presence3k5HzDb: Float = 0f,
    val air9kHzDb: Float = 0f,
) {
    fun asList(): List<Pair<Float, Float>> = listOf(
        80f to bass80HzDb,
        250f to warmth250HzDb,
        1000f to mid1kHzDb,
        3500f to presence3k5HzDb,
        9000f to air9kHzDb,
    )
}

enum class EqPreset(val label: String, val config: EqBandConfig) {
    FLAT("Flat", EqBandConfig(0f, 0f, 0f, 0f, 0f)),
    PODCAST_WARM("Podcast Warm", EqBandConfig(2.5f, 3.0f, -1.0f, 2.5f, 2.0f)),
    RADIO_CRISP("Radio Crisp", EqBandConfig(1.5f, -1.5f, 1.5f, 4.0f, 3.5f)),
    DEEP_NARRATOR("Deep Narrator", EqBandConfig(5.0f, 3.5f, -1.5f, 1.5f, 1.0f)),
    AIRY_VOCAL("Airy Vocal", EqBandConfig(-1.0f, -1.0f, 0.5f, 3.0f, 5.5f)),
    DE_MUDDY("De-Muddy", EqBandConfig(-2.0f, -4.5f, 1.0f, 2.5f, 2.0f)),
}

/**
 * Pure-Kotlin 5-band RBJ biquad graphic equalizer & tone shaper (offline DSP).
 */
object GraphicEqEngine {

    private class Biquad(
        private val b0: Float,
        private val b1: Float,
        private val b2: Float,
        private val a1: Float,
        private val a2: Float,
    ) {
        private var z1 = 0f
        private var z2 = 0f

        fun process(x: Float): Float {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }
    }

    private fun peakingFilter(sr: Int, freqHz: Float, gainDb: Float, q: Float = 1.15f): Biquad {
        val safeFreq = freqHz.coerceIn(20f, sr * 0.45f)
        val a = 10.0.pow(gainDb.coerceIn(-12f, 12f) / 40.0)
        val w0 = 2.0 * PI * safeFreq / sr
        val alpha = sin(w0) / (2.0 * q)
        val cosW0 = cos(w0)

        val b0 = 1.0 + alpha * a
        val b1 = -2.0 * cosW0
        val b2 = 1.0 - alpha * a
        val a0 = 1.0 + alpha / a
        val a1 = -2.0 * cosW0
        val a2 = 1.0 - alpha / a

        return Biquad(
            (b0 / a0).toFloat(),
            (b1 / a0).toFloat(),
            (b2 / a0).toFloat(),
            (a1 / a0).toFloat(),
            (a2 / a0).toFloat(),
        )
    }

    private fun shelfFilter(sr: Int, freqHz: Float, gainDb: Float, isHigh: Boolean): Biquad {
        val safeFreq = freqHz.coerceIn(20f, sr * 0.45f)
        val a = 10.0.pow(gainDb.coerceIn(-12f, 12f) / 40.0)
        val w0 = 2.0 * PI * safeFreq / sr
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / 2.0 * sqrt(2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha

        val b0: Double
        val b1: Double
        val b2: Double
        val a0: Double
        val a1: Double
        val a2: Double
        if (isHigh) {
            b0 = a * ((a + 1) + (a - 1) * cosW0 + twoSqrtAAlpha)
            b1 = -2 * a * ((a - 1) + (a + 1) * cosW0)
            b2 = a * ((a + 1) + (a - 1) * cosW0 - twoSqrtAAlpha)
            a0 = (a + 1) - (a - 1) * cosW0 + twoSqrtAAlpha
            a1 = 2 * ((a - 1) - (a + 1) * cosW0)
            a2 = (a + 1) - (a - 1) * cosW0 - twoSqrtAAlpha
        } else {
            b0 = a * ((a + 1) - (a - 1) * cosW0 + twoSqrtAAlpha)
            b1 = 2 * a * ((a - 1) - (a + 1) * cosW0)
            b2 = a * ((a + 1) - (a - 1) * cosW0 - twoSqrtAAlpha)
            a0 = (a + 1) + (a - 1) * cosW0 + twoSqrtAAlpha
            a1 = -2 * ((a - 1) + (a + 1) * cosW0)
            a2 = (a + 1) + (a - 1) * cosW0 - twoSqrtAAlpha
        }
        return Biquad(
            (b0 / a0).toFloat(),
            (b1 / a0).toFloat(),
            (b2 / a0).toFloat(),
            (a1 / a0).toFloat(),
            (a2 / a0).toFloat(),
        )
    }

    fun applyEq(pcm: WavPcmData, config: EqBandConfig): WavPcmData {
        val input = pcm.samples
        if (input.isEmpty()) return pcm
        val sr = pcm.sampleRate.coerceAtLeast(8000)

        val filters = buildList {
            if (config.bass80HzDb != 0f) add(shelfFilter(sr, 95f, config.bass80HzDb, isHigh = false))
            if (config.warmth250HzDb != 0f) add(peakingFilter(sr, 250f, config.warmth250HzDb, 1.0f))
            if (config.mid1kHzDb != 0f) add(peakingFilter(sr, 1000f, config.mid1kHzDb, 1.2f))
            if (config.presence3k5HzDb != 0f) add(peakingFilter(sr, 3500f, config.presence3k5HzDb, 1.25f))
            if (config.air9kHzDb != 0f && sr > 18000) add(shelfFilter(sr, 7500f, config.air9kHzDb, isHigh = true))
        }
        if (filters.isEmpty()) return pcm

        val out = ShortArray(input.size) { i ->
            var v = input[i] / 32768f
            for (f in filters) {
                v = f.process(v)
            }
            val safe = tanh((v * 1.03).toDouble()).toFloat() / tanh(1.03).toFloat()
            (safe * 32767f).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return WavPcmData(sr, out)
    }
}
