package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Pure-Kotlin real DSP acoustic voice filters for Single Studio & per-line Dialogue Lab.
 */
enum class AcousticFilter(
    val id: String,
    val label: String,
    val shortHint: String,
) {
    NONE("none", "Off", "Clean dry voice"),
    TELEPHONE("telephone", "Telephone", "350–3.2kHz phone line"),
    OLD_RADIO("old_radio", "Old Radio", "Warm vintage AM broadcast"),
    DREAM_ECHO("dream_echo", "Dream Echo", "Soft memory flashback echo"),
    HALL_REVERB("hall_reverb", "Hall Reverb", "Lush spacious auditorium"),
    OPEN_FIELD("open_field", "Open Field", "Wide outdoor slapback");

    companion object {
        fun fromId(raw: String?): AcousticFilter {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull { it.id.equals(clean, ignoreCase = true) } ?: NONE
        }
    }
}

object AcousticFilterEngine {

    fun apply(pcm: WavPcmData, filter: AcousticFilter): WavPcmData {
        if (filter == AcousticFilter.NONE || pcm.samples.isEmpty()) return pcm
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val input = FloatArray(pcm.samples.size) { pcm.samples[it] / 32768f }

        val processed = when (filter) {
            AcousticFilter.NONE -> input
            AcousticFilter.TELEPHONE -> applyTelephone(input, sr)
            AcousticFilter.OLD_RADIO -> applyOldRadio(input, sr)
            AcousticFilter.DREAM_ECHO -> applyDreamEcho(input, sr)
            AcousticFilter.HALL_REVERB -> applyHallReverb(input, sr)
            AcousticFilter.OPEN_FIELD -> applyOpenField(input, sr)
        }

        // Gentle peak normalization safeguard so filters never clip harshly.
        var peak = 0f
        for (s in processed) {
            val a = abs(s)
            if (a > peak) peak = a
        }
        val gain = if (peak > 0.96f) 0.94f / peak else 1.0f

        val out = ShortArray(processed.size) { i ->
            val v = (processed[i] * gain).coerceIn(-1f, 1f)
            (v * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
        }
        return WavPcmData(sampleRate = sr, samples = out)
    }

    private fun applyTelephone(input: FloatArray, sr: Int): FloatArray {
        val hp = biquadFilter(input, sr, freqHz = 360f, q = 0.85f, highPass = true)
        val bp = biquadFilter(hp, sr, freqHz = 3100f, q = 0.9f, highPass = false)
        val out = FloatArray(bp.size)
        for (i in bp.indices) {
            out[i] = (tanh(bp[i] * 2.2f) * 0.92f).toFloat()
        }
        return out
    }

    private fun applyOldRadio(input: FloatArray, sr: Int): FloatArray {
        val hp = biquadFilter(input, sr, freqHz = 480f, q = 0.95f, highPass = true)
        val bp = biquadFilter(hp, sr, freqHz = 2650f, q = 1.0f, highPass = false)
        val rng = Random(42)
        val out = FloatArray(bp.size)
        var lastCrackle = 0f
        for (i in bp.indices) {
            val sat = tanh(bp[i] * 2.6f).toFloat() * 0.85f
            val hiss = (rng.nextFloat() * 2f - 1f) * 0.008f
            val crackle = if (rng.nextFloat() < 0.00045f) (rng.nextFloat() * 2f - 1f) * 0.08f else 0f
            lastCrackle = lastCrackle * 0.45f + crackle * 0.55f
            out[i] = (sat + hiss + lastCrackle).coerceIn(-1f, 1f)
        }
        return out
    }

    private fun applyDreamEcho(input: FloatArray, sr: Int): FloatArray {
        val warm = biquadFilter(input, sr, freqHz = 3800f, q = 0.7f, highPass = false)
        val tap1 = (sr * 0.25f).roundToInt().coerceAtLeast(1)
        val tap2 = (sr * 0.51f).roundToInt().coerceAtLeast(1)
        val tailExtra = (sr * 0.9f).roundToInt()
        val out = FloatArray(warm.size + tailExtra)
        for (i in out.indices) {
            val dry = if (i < warm.size) warm[i] else 0f
            val e1 = if (i - tap1 >= 0) out[i - tap1] * 0.36f else 0f
            val e2 = if (i - tap2 >= 0) out[i - tap2] * 0.20f else 0f
            out[i] = (dry * 0.76f + e1 + e2).coerceIn(-1f, 1f)
        }
        return trimTrailingSilence(out, sr)
    }

    private fun applyHallReverb(input: FloatArray, sr: Int): FloatArray {
        val tailExtra = (sr * 1.15f).roundToInt()
        val len = input.size + tailExtra
        val delays = intArrayOf(
            (sr * 0.0297f).roundToInt().coerceAtLeast(8),
            (sr * 0.0371f).roundToInt().coerceAtLeast(8),
            (sr * 0.0411f).roundToInt().coerceAtLeast(8),
            (sr * 0.0437f).roundToInt().coerceAtLeast(8),
        )
        val gains = floatArrayOf(0.70f, 0.68f, 0.65f, 0.62f)
        val wet = FloatArray(len)

        for (dIdx in delays.indices) {
            val d = delays[dIdx]
            val g = gains[dIdx]
            val buf = FloatArray(d)
            var pos = 0
            var lp = 0f
            for (i in 0 until len) {
                val x = if (i < input.size) input[i] else 0f
                val delayed = buf[pos]
                lp = lp * 0.32f + delayed * 0.68f
                buf[pos] = x + lp * g
                wet[i] += lp * 0.25f
                pos++
                if (pos >= d) pos = 0
            }
        }

        val out = FloatArray(len)
        for (i in 0 until len) {
            val dry = if (i < input.size) input[i] else 0f
            out[i] = (dry * 0.70f + wet[i] * 0.60f).coerceIn(-1f, 1f)
        }
        return trimTrailingSilence(out, sr)
    }

    private fun applyOpenField(input: FloatArray, sr: Int): FloatArray {
        val airy = biquadFilter(input, sr, freqHz = 180f, q = 0.7f, highPass = true)
        val slap1 = (sr * 0.36f).roundToInt().coerceAtLeast(1)
        val slap2 = (sr * 0.74f).roundToInt().coerceAtLeast(1)
        val tailExtra = (sr * 0.85f).roundToInt()
        val out = FloatArray(airy.size + tailExtra)
        for (i in out.indices) {
            val dry = if (i < airy.size) airy[i] else 0f
            val e1 = if (i - slap1 >= 0 && i - slap1 < airy.size) airy[i - slap1] * 0.22f else 0f
            val e2 = if (i - slap2 >= 0 && i - slap2 < airy.size) airy[i - slap2] * 0.11f else 0f
            out[i] = (dry * 0.88f + e1 + e2).coerceIn(-1f, 1f)
        }
        return trimTrailingSilence(out, sr)
    }

    private fun biquadFilter(
        input: FloatArray,
        sampleRate: Int,
        freqHz: Float,
        q: Float,
        highPass: Boolean,
    ): FloatArray {
        val omega = 2.0 * PI * (freqHz / sampleRate.toDouble()).coerceIn(0.001, 0.45)
        val sinW = sin(omega)
        val cosW = cos(omega)
        val alpha = sinW / (2.0 * q.toDouble().coerceAtLeast(0.1))

        val b0: Double
        val b1: Double
        val b2: Double
        if (highPass) {
            b0 = (1.0 + cosW) / 2.0
            b1 = -(1.0 + cosW)
            b2 = (1.0 + cosW) / 2.0
        } else {
            b0 = (1.0 - cosW) / 2.0
            b1 = 1.0 - cosW
            b2 = (1.0 - cosW) / 2.0
        }
        val a0 = 1.0 + alpha
        val a1 = -2.0 * cosW
        val a2 = 1.0 - alpha

        val nb0 = (b0 / a0).toFloat()
        val nb1 = (b1 / a0).toFloat()
        val nb2 = (b2 / a0).toFloat()
        val na1 = (a1 / a0).toFloat()
        val na2 = (a2 / a0).toFloat()

        var x1 = 0f
        var x2 = 0f
        var y1 = 0f
        var y2 = 0f
        val out = FloatArray(input.size)
        for (i in input.indices) {
            val x0 = input[i]
            val y0 = nb0 * x0 + nb1 * x1 + nb2 * x2 - na1 * y1 - na2 * y2
            out[i] = y0
            x2 = x1
            x1 = x0
            y2 = y1
            y1 = y0
        }
        return out
    }

    private fun trimTrailingSilence(samples: FloatArray, sr: Int): FloatArray {
        val threshold = 0.004f
        var end = samples.size - 1
        while (end > 0 && abs(samples[end]) < threshold) {
            end--
        }
        val pad = (sr * 0.08f).roundToInt()
        val finalLen = (end + 1 + pad).coerceAtMost(samples.size).coerceAtLeast(1)
        return samples.copyOf(finalLen)
    }
}
