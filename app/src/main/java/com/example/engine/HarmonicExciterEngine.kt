package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

data class ExciterConfig(
    val harmonicDrive: Float = 0.35f,
    val airShelfDb: Float = 3.0f,
    val presenceBoostDb: Float = 2.0f,
    val wetMix: Float = 0.65f,
)

enum class ExciterPreset(val label: String, val config: ExciterConfig) {
    PODCAST_CLARITY("Podcast Clarity", ExciterConfig(0.32f, 3.0f, 2.2f, 0.65f)),
    PHONE_SPEAKER("Phone Speaker Cut", ExciterConfig(0.42f, 4.5f, 3.5f, 0.78f)),
    TUBE_AIR("Tube Air", ExciterConfig(0.55f, 3.5f, 1.5f, 0.55f)),
    SUBTLE_SHEEN("Subtle Sheen", ExciterConfig(0.18f, 2.0f, 1.2f, 0.45f)),
}

/**
 * Pure-Kotlin harmonic exciter & air/presence clarity booster for crisp voice playback
 * even on small smartphone speakers (offline DSP).
 */
object HarmonicExciterEngine {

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

    private fun highPass(sr: Int, freqHz: Float, q: Float = 0.707f): Biquad {
        val safeF = freqHz.coerceIn(200f, sr * 0.45f)
        val w0 = 2.0 * PI * safeF / sr
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val b0 = (1.0 + cosW0) / 2.0
        val b1 = -(1.0 + cosW0)
        val b2 = (1.0 + cosW0) / 2.0
        val a0 = 1.0 + alpha
        val a1 = -2.0 * cosW0
        val a2 = 1.0 - alpha
        return Biquad((b0 / a0).toFloat(), (b1 / a0).toFloat(), (b2 / a0).toFloat(), (a1 / a0).toFloat(), (a2 / a0).toFloat())
    }

    private fun peaking(sr: Int, freqHz: Float, gainDb: Float, q: Float = 1.3f): Biquad {
        val safeF = freqHz.coerceIn(100f, sr * 0.45f)
        val a = 10.0.pow(gainDb.coerceIn(-6f, 8f) / 40.0)
        val w0 = 2.0 * PI * safeF / sr
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val b0 = 1.0 + alpha * a
        val b1 = -2.0 * cosW0
        val b2 = 1.0 - alpha * a
        val a0 = 1.0 + alpha / a
        val a1 = -2.0 * cosW0
        val a2 = 1.0 - alpha / a
        return Biquad((b0 / a0).toFloat(), (b1 / a0).toFloat(), (b2 / a0).toFloat(), (a1 / a0).toFloat(), (a2 / a0).toFloat())
    }

    private fun highShelf(sr: Int, freqHz: Float, gainDb: Float): Biquad {
        val safeF = freqHz.coerceIn(1200f, sr * 0.45f)
        val a = 10.0.pow(gainDb.coerceIn(-6f, 9f) / 40.0)
        val w0 = 2.0 * PI * safeF / sr
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / 2.0 * sqrt(2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        val b0 = a * ((a + 1) + (a - 1) * cosW0 + twoSqrtAAlpha)
        val b1 = -2 * a * ((a - 1) + (a + 1) * cosW0)
        val b2 = a * ((a + 1) + (a - 1) * cosW0 - twoSqrtAAlpha)
        val a0 = (a + 1) - (a - 1) * cosW0 + twoSqrtAAlpha
        val a1 = 2 * ((a - 1) - (a + 1) * cosW0)
        val a2 = (a + 1) - (a - 1) * cosW0 - twoSqrtAAlpha
        return Biquad((b0 / a0).toFloat(), (b1 / a0).toFloat(), (b2 / a0).toFloat(), (a1 / a0).toFloat(), (a2 / a0).toFloat())
    }

    fun applyExciter(pcm: WavPcmData, config: ExciterConfig): WavPcmData {
        val input = pcm.samples
        if (input.isEmpty()) return pcm
        val sr = pcm.sampleRate.coerceAtLeast(8000)

        val splitHp = highPass(sr, 2400f)
        val dcBlocker = highPass(sr, 220f)
        val presence = peaking(sr, 3800f, config.presenceBoostDb, 1.35f)
        val air = if (sr > 18000) highShelf(sr, 7600f, config.airShelfDb) else null
        val drive = 1.0f + config.harmonicDrive.coerceIn(0f, 1f) * 3.8f
        val normDrive = tanh(drive.toDouble()).toFloat().coerceAtLeast(0.1f)
        val wet = config.wetMix.coerceIn(0f, 1f)
        val exciteGain = 0.28f + config.harmonicDrive.coerceIn(0f, 1f) * 0.42f

        val out = ShortArray(input.size) { i ->
            val dry = input[i] / 32768f
            val highs = splitHp.process(dry)
            // Blend even-order warmth (x^2) with odd-order harmonic crispness (tanh)
            val shaped = tanh((highs * drive).toDouble()).toFloat() / normDrive
            val even = highs * highs * 0.22f
            val harmonics = dcBlocker.process(shaped + even) * exciteGain
            var mixed = dry * (1f - wet * 0.15f) + harmonics * wet
            mixed = presence.process(mixed)
            if (air != null) {
                mixed = air.process(mixed)
            }
            val safe = tanh((mixed * 1.02).toDouble()).toFloat() / tanh(1.02).toFloat()
            (safe * 32767f).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return WavPcmData(sr, out)
    }
}
