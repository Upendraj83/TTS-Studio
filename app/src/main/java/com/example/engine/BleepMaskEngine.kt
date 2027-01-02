package com.example.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class MaskReplacementMode(
    val label: String,
    val description: String,
) {
    BLEEP_1KHZ("1000 Hz Bleep", "Classic broadcast censor tone"),
    SOFT_CHIME("Soft Chime", "Gentle harmonic tone mask"),
    CLEAN_MUTE("Clean Mute", "Smooth tapered silence"),
}

data class MaskSegment(
    val id: Long,
    val startMs: Long,
    val endMs: Long,
    val mode: MaskReplacementMode = MaskReplacementMode.BLEEP_1KHZ,
    val label: String = "",
)

/**
 * Pure-Kotlin offline Bleep Censor & Timestamp Muter with 8 ms cosine tapers
 * so censored transitions never produce audible clicks or pops.
 */
object BleepMaskEngine {

    fun applyMasks(
        pcm: WavPcmData,
        segments: List<MaskSegment>,
        toneVolume: Float = 0.35f,
    ): WavPcmData {
        val input = pcm.samples
        if (input.isEmpty() || segments.isEmpty()) return pcm
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val totalMs = pcm.durationMs
        val clampedVol = toneVolume.coerceIn(0.05f, 0.85f)
        val fadeSamples = (sr * 0.008f).roundToInt().coerceAtLeast(8)

        val out = input.copyOf()

        for (seg in segments) {
            val startMs = seg.startMs.coerceIn(0L, totalMs)
            val endMs = seg.endMs.coerceIn(startMs + 20L, totalMs)
            val startIdx = ((startMs * sr) / 1000L).toInt().coerceIn(0, out.size - 1)
            val endIdx = ((endMs * sr) / 1000L).toInt().coerceIn(startIdx + 1, out.size)
            val len = endIdx - startIdx
            val localFade = minOf(fadeSamples, len / 3).coerceAtLeast(1)

            for (k in 0 until len) {
                val idx = startIdx + k
                val env = when {
                    k < localFade -> 0.5f * (1f - cos(PI * k / localFade).toFloat())
                    k >= len - localFade -> {
                        val rem = len - 1 - k
                        0.5f * (1f - cos(PI * rem / localFade).toFloat())
                    }
                    else -> 1f
                }

                val t = k.toDouble() / sr.toDouble()
                val replacement = when (seg.mode) {
                    MaskReplacementMode.CLEAN_MUTE -> 0f
                    MaskReplacementMode.BLEEP_1KHZ -> {
                        (sin(2.0 * PI * 1000.0 * t) * 32767.0 * clampedVol).toFloat()
                    }
                    MaskReplacementMode.SOFT_CHIME -> {
                        val f1 = sin(2.0 * PI * 523.25 * t)
                        val f2 = sin(2.0 * PI * 659.25 * t) * 0.55
                        val f3 = sin(2.0 * PI * 783.99 * t) * 0.35
                        val chimeDecay = kotlin.math.exp(-t * 2.2)
                        ((f1 + f2 + f3) / 1.9 * chimeDecay * 32767.0 * clampedVol * 1.15).toFloat()
                    }
                }

                val dry = out[idx].toFloat()
                val blended = dry * (1f - env) + replacement * env
                out[idx] = blended.roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }
        return WavPcmData(sr, out)
    }
}
