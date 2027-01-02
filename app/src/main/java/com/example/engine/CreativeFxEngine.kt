package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

enum class CreativeFxMode(
    val label: String,
    val description: String,
) {
    REVERSE("Reverse Audio", "Play speech backwards for surreal & horror moments"),
    TAPE_STOP("Tape-Stop Slowdown", "Dramatic vinyl/cassette brake deceleration at the end"),
    UNDERWATER("Underwater Muffle", "Deep submerged low-pass resonance with slow drift"),
    GLITCH_STUTTER("Glitch Stutter", "Rhythmic sci-fi micro-repeat slices"),
    EERIE_TREMOLO("Eerie Tremolo", "Haunted pulsing amplitude modulation"),
}

/**
 * Pure-Kotlin offline creative audio FX processor for dramatic storytelling,
 * sci-fi intros, horror scenes, and cliffhanger endings.
 */
object CreativeFxEngine {

    fun applyFx(
        pcm: WavPcmData,
        mode: CreativeFxMode,
        intensity: Float = 0.65f,
    ): WavPcmData {
        val input = pcm.samples
        if (input.isEmpty()) return pcm
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val k = intensity.coerceIn(0.15f, 1.0f)

        val out: ShortArray = when (mode) {
            CreativeFxMode.REVERSE -> {
                ShortArray(input.size) { i -> input[input.size - 1 - i] }
            }
            CreativeFxMode.TAPE_STOP -> applyTapeStop(input, sr, k)
            CreativeFxMode.UNDERWATER -> applyUnderwater(input, sr, k)
            CreativeFxMode.GLITCH_STUTTER -> applyGlitchStutter(input, sr, k)
            CreativeFxMode.EERIE_TREMOLO -> applyTremolo(input, sr, k)
        }
        return WavPcmData(sr, out)
    }

    private fun applyTapeStop(input: ShortArray, sr: Int, intensity: Float): ShortArray {
        val n = input.size
        // Brake engages during the last 20%..65% of the clip depending on intensity
        val brakeFraction = 0.20f + intensity * 0.45f
        val brakeStart = (n * (1f - brakeFraction)).roundToInt().coerceIn(0, n - 1)
        val out = ShortArray(n)
        var readPos = 0.0
        for (i in 0 until n) {
            val speed = if (i < brakeStart) {
                1.0
            } else {
                val progress = ((i - brakeStart).toDouble() / (n - brakeStart).coerceAtLeast(1)).coerceIn(0.0, 1.0)
                (1.0 - progress * progress * (0.85 + 0.12 * intensity)).coerceAtLeast(0.08)
            }
            val idx0 = readPos.toInt().coerceIn(0, n - 1)
            val idx1 = (idx0 + 1).coerceIn(0, n - 1)
            val frac = (readPos - idx0).toFloat()
            val sample = input[idx0] * (1f - frac) + input[idx1] * frac
            val tailFade = if (i > n - sr / 10) ((n - 1 - i).toFloat() / (sr / 10f).coerceAtLeast(1f)).coerceIn(0f, 1f) else 1f
            out[i] = (sample * tailFade).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            readPos += speed
            if (readPos >= n - 1) break
        }
        return out
    }

    private fun applyUnderwater(input: ShortArray, sr: Int, intensity: Float): ShortArray {
        var lp1 = 0f
        var lp2 = 0f
        val baseAlpha = 0.14f - intensity * 0.09f // tighter muffle with higher intensity
        return ShortArray(input.size) { i ->
            val lfo = 0.65f + 0.35f * sin(2.0 * PI * 0.38 * i / sr).toFloat()
            val alpha = (baseAlpha * lfo).coerceIn(0.025f, 0.22f)
            val x = input[i] / 32768f
            lp1 += (x - lp1) * alpha
            lp2 += (lp1 - lp2) * alpha
            val wet = lp2 * (1.2f + intensity * 0.6f)
            val mixed = x * (1f - intensity * 0.85f) + wet * (intensity * 0.85f)
            val safe = tanh((mixed * 1.1).toDouble()).toFloat() / tanh(1.1).toFloat()
            (safe * 32767f).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun applyGlitchStutter(input: ShortArray, sr: Int, intensity: Float): ShortArray {
        val out = input.copyOf()
        val sliceLen = (sr * (0.06f + (1f - intensity) * 0.06f)).roundToInt().coerceAtLeast(240)
        val stride = (sr * (1.6f - intensity * 0.85f)).roundToInt().coerceAtLeast(sliceLen * 3)
        var pos = stride
        while (pos + sliceLen * 2 < out.size) {
            val repeats = if (intensity > 0.6f) 3 else 2
            for (r in 1 until repeats) {
                val destStart = pos + r * sliceLen
                if (destStart + sliceLen >= out.size) break
                for (k in 0 until sliceLen) {
                    val decay = 1f - (r * 0.18f)
                    val fade = when {
                        k < 48 -> k / 48f
                        k > sliceLen - 48 -> (sliceLen - k) / 48f
                        else -> 1f
                    }
                    out[destStart + k] = (input[pos + k] * decay * fade).roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
            }
            pos += stride
        }
        return out
    }

    private fun applyTremolo(input: ShortArray, sr: Int, intensity: Float): ShortArray {
        val rateHz = 3.5 + intensity * 5.0
        val depth = 0.35f + intensity * 0.55f
        return ShortArray(input.size) { i ->
            val mod = (1f - depth) + depth * abs(sin(PI * rateHz * i / sr).toFloat())
            val v = input[i] * mod
            v.roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }
}
