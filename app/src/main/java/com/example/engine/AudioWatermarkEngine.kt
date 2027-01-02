package com.example.engine

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

enum class WatermarkStyle(
    val label: String,
    val description: String,
) {
    SONIC_CHIME("Sonic Chime", "Warm 3-note harmonic preview signature"),
    STUDIO_TAG("Two-Tone Tag", "Clean modern double-ping audio mark"),
    BROADCAST_PING("Broadcast Ping", "Crisp subtle high-frequency stamp"),
    CUSTOM_AUDIO("Custom Audio", "Use your own imported sonic logo file"),
}

enum class WatermarkPlacement(val label: String) {
    PERIODIC("Periodic Repeat"),
    INTRO_OUTRO("Intro + Outro"),
}

data class WatermarkConfig(
    val style: WatermarkStyle = WatermarkStyle.SONIC_CHIME,
    val placement: WatermarkPlacement = WatermarkPlacement.PERIODIC,
    val intervalSec: Int = 15,
    val initialOffsetSec: Int = 2,
    val volumePercent: Int = 18,
)

/**
 * Pure-Kotlin offline Audio Watermark & Sonic Logo Injector so creators can
 * safely share unreleased previews with clients or sponsors.
 */
object AudioWatermarkEngine {

    fun applyWatermark(
        pcm: WavPcmData,
        config: WatermarkConfig,
        customStampPcm: WavPcmData? = null,
    ): WavPcmData {
        val input = pcm.samples
        if (input.isEmpty()) return pcm
        val sr = pcm.sampleRate.coerceAtLeast(8000)

        val stamp: ShortArray = if (config.style == WatermarkStyle.CUSTOM_AUDIO &&
            customStampPcm != null &&
            customStampPcm.samples.isNotEmpty()
        ) {
            val resampled = if (customStampPcm.sampleRate != sr) {
                WavAudioProcessor.resample(customStampPcm, sr)
            } else {
                customStampPcm
            }
            resampled.samples
        } else {
            generateStamp(sr, config.style)
        }

        if (stamp.isEmpty()) return pcm
        val gain = (config.volumePercent.coerceIn(5, 50)) / 100f
        val out = input.copyOf()

        val positions = buildList {
            when (config.placement) {
                WatermarkPlacement.INTRO_OUTRO -> {
                    val start = (config.initialOffsetSec.coerceIn(0, 15) * sr).coerceAtMost(out.size - 1)
                    add(start)
                    val outroStart = (out.size - stamp.size - sr / 2).coerceAtLeast(0)
                    if (outroStart > start + stamp.size) add(outroStart)
                }
                WatermarkPlacement.PERIODIC -> {
                    val step = config.intervalSec.coerceIn(5, 60) * sr
                    var pos = config.initialOffsetSec.coerceIn(0, 15) * sr
                    while (pos < out.size) {
                        add(pos)
                        pos += step
                    }
                    if (isEmpty()) add(0)
                }
            }
        }

        for (startIdx in positions) {
            val maxLen = minOf(stamp.size, out.size - startIdx)
            for (k in 0 until maxLen) {
                val mixed = out[startIdx + k] / 32768f + (stamp[k] / 32768f) * gain
                val safe = tanh((mixed * 1.02).toDouble()).toFloat() / tanh(1.02).toFloat()
                out[startIdx + k] = (safe * 32767f).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }

        return WavPcmData(sr, out)
    }

    private fun generateStamp(sr: Int, style: WatermarkStyle): ShortArray {
        val durationSec = when (style) {
            WatermarkStyle.SONIC_CHIME -> 0.95
            WatermarkStyle.STUDIO_TAG -> 0.55
            WatermarkStyle.BROADCAST_PING -> 0.40
            WatermarkStyle.CUSTOM_AUDIO -> 0.65
        }
        val len = (sr * durationSec).roundToInt().coerceAtLeast(100)
        return ShortArray(len) { i ->
            val t = i.toDouble() / sr.toDouble()
            val v = when (style) {
                WatermarkStyle.SONIC_CHIME, WatermarkStyle.CUSTOM_AUDIO -> {
                    val n1 = if (t >= 0.0) sin(2.0 * PI * 523.25 * t) * exp(-t * 4.2) else 0.0
                    val n2 = if (t >= 0.14) sin(2.0 * PI * 659.25 * (t - 0.14)) * exp(-(t - 0.14) * 4.5) else 0.0
                    val n3 = if (t >= 0.28) sin(2.0 * PI * 783.99 * (t - 0.28)) * exp(-(t - 0.28) * 3.8) else 0.0
                    (n1 * 0.45 + n2 * 0.45 + n3 * 0.55)
                }
                WatermarkStyle.STUDIO_TAG -> {
                    val p1 = if (t < 0.18) sin(2.0 * PI * 880.0 * t) * exp(-t * 8.0) else 0.0
                    val p2 = if (t >= 0.20) sin(2.0 * PI * 1174.66 * (t - 0.20)) * exp(-(t - 0.20) * 6.5) else 0.0
                    (p1 + p2) * 0.72
                }
                WatermarkStyle.BROADCAST_PING -> {
                    val env = exp(-t * 7.5) * (1.0 - exp(-t * 140.0))
                    (sin(2.0 * PI * 1320.0 * t) * 0.6 + sin(2.0 * PI * 1980.0 * t) * 0.3) * env
                }
            }
            (v.coerceIn(-1.0, 1.0) * 32767.0).roundToInt().toShort()
        }
    }
}
