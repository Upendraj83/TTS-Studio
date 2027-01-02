package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Pure-Kotlin real DSP voice morphing / character changer presets.
 */
enum class VoiceMorphEffect(
    val id: String,
    val label: String,
    val bnLabel: String,
    val shortHint: String,
) {
    NONE("none", "Off", "স্বাভাবিক", "Natural voice"),
    DEEP_GHOST("deep_ghost", "Ghost/Demon", "ভূত/দানব", "Deep pitch + eerie tremor"),
    ROBOT("robot", "Robot", "রোবট", "Sci-fi ring-mod metallic voice"),
    CHIPMUNK("chipmunk", "Kid/Cartoon", "শিশু/কার্টুন", "High playful cartoon pitch"),
    WHISPER("whisper", "Whisper", "ফিসফিসানি", "Breathy hushed secret voice");

    companion object {
        fun fromId(raw: String?): VoiceMorphEffect {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull { it.id.equals(clean, ignoreCase = true) } ?: NONE
        }
    }
}

object VoiceMorphEngine {

    fun apply(pcm: WavPcmData, effect: VoiceMorphEffect): WavPcmData {
        if (effect == VoiceMorphEffect.NONE || pcm.samples.isEmpty()) return pcm
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val input = FloatArray(pcm.samples.size) { pcm.samples[it] / 32768f }

        val processed = when (effect) {
            VoiceMorphEffect.NONE -> input
            VoiceMorphEffect.DEEP_GHOST -> applyDeepGhost(input, sr)
            VoiceMorphEffect.ROBOT -> applyRobot(input, sr)
            VoiceMorphEffect.CHIPMUNK -> applyChipmunk(input, sr)
            VoiceMorphEffect.WHISPER -> applyWhisper(input, sr)
        }

        // Peak safety clamp so morphed tracks stay clean and balanced
        var peak = 0f
        for (s in processed) {
            val a = abs(s)
            if (a > peak) peak = a
        }
        val gain = if (peak > 0.94f) 0.92f / peak else 1.0f

        val out = ShortArray(processed.size) { i ->
            val v = (processed[i] * gain).coerceIn(-1f, 1f)
            (v * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
        }
        return WavPcmData(sampleRate = sr, samples = out)
    }

    private fun applyDeepGhost(input: FloatArray, sr: Int): FloatArray {
        // Lower pitch cleanly by resampling ~0.72x then applying eerie tremolo + dark tail echo
        val lowered = pitchShiftSimple(input, ratio = 0.72f)
        val dark = onePoleLowPass(lowered, sr, cutoffHz = 2200f)
        val tap1 = (sr * 0.19f).roundToInt().coerceAtLeast(1)
        val tap2 = (sr * 0.41f).roundToInt().coerceAtLeast(1)
        val tail = (sr * 0.55f).roundToInt()
        val out = FloatArray(dark.size + tail)
        for (i in out.indices) {
            val dry = if (i < dark.size) dark[i] else 0f
            val tremor = 0.85f + 0.15f * sin(2.0 * PI * 4.2 * i / sr).toFloat()
            val e1 = if (i - tap1 >= 0) out[i - tap1] * 0.32f else 0f
            val e2 = if (i - tap2 >= 0) out[i - tap2] * 0.18f else 0f
            out[i] = tanh((dry * tremor * 0.82f + e1 + e2) * 1.35f).toFloat()
        }
        return out
    }

    private fun applyRobot(input: FloatArray, sr: Int): FloatArray {
        val out = FloatArray(input.size)
        val carrierHz = 58.0
        val modHz = 116.0
        for (i in input.indices) {
            val t = i.toDouble() / sr
            val carrier = (0.62 * sin(2.0 * PI * carrierHz * t) + 0.38 * cos(2.0 * PI * modHz * t)).toFloat()
            val ring = input[i] * carrier * 1.65f
            val blended = input[i] * 0.25f + ring * 0.75f
            // Subtle bitcrush quantization step for crisp sci-fi edge
            val stepped = (blended * 40f).roundToInt() / 40f
            out[i] = tanh(stepped * 1.4f).toFloat()
        }
        return out
    }

    private fun applyChipmunk(input: FloatArray, sr: Int): FloatArray {
        val raised = pitchShiftSimple(input, ratio = 1.42f)
        // Brighten slightly using simple pre-emphasis high boost
        val out = FloatArray(raised.size)
        var prev = 0f
        for (i in raised.indices) {
            val x = raised[i]
            out[i] = (x + (x - prev) * 0.32f).coerceIn(-1f, 1f)
            prev = x
        }
        return out
    }

    private fun applyWhisper(input: FloatArray, sr: Int): FloatArray {
        val rng = Random(99)
        var env = 0f
        val attack = 0.035f
        val release = 0.004f
        var hpPrevX = 0f
        var hpPrevY = 0f
        val alpha = 0.86f
        val out = FloatArray(input.size)
        for (i in input.indices) {
            val x = input[i]
            val mag = abs(x)
            env = if (mag > env) env + (mag - env) * attack else env + (mag - env) * release
            val noise = (rng.nextFloat() * 2f - 1f)
            // High-pass filter the white noise so it feels airy/breathy
            val breath = alpha * (hpPrevY + noise - hpPrevX)
            hpPrevX = noise
            hpPrevY = breath
            val shaped = breath * env * 2.8f + x * 0.14f
            out[i] = tanh(shaped * 1.15f).toFloat()
        }
        return out
    }

    private fun pitchShiftSimple(input: FloatArray, ratio: Float): FloatArray {
        if (input.isEmpty() || abs(ratio - 1f) < 0.01f) return input
        val outLen = (input.size / ratio).roundToInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        for (i in 0 until outLen) {
            val srcPos = i * ratio
            val idx = srcPos.toInt().coerceIn(0, input.lastIndex)
            val nextIdx = (idx + 1).coerceIn(0, input.lastIndex)
            val frac = (srcPos - idx).coerceIn(0f, 1f)
            out[i] = input[idx] * (1f - frac) + input[nextIdx] * frac
        }
        return out
    }

    private fun onePoleLowPass(input: FloatArray, sr: Int, cutoffHz: Float): FloatArray {
        val rc = 1.0 / (2.0 * PI * cutoffHz.coerceAtLeast(100f))
        val dt = 1.0 / sr
        val alpha = (dt / (rc + dt)).toFloat().coerceIn(0.01f, 0.99f)
        val out = FloatArray(input.size)
        var y = 0f
        for (i in input.indices) {
            y += alpha * (input[i] - y)
            out[i] = y
        }
        return out
    }
}
