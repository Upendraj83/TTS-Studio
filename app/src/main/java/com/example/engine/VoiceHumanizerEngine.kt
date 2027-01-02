package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

data class HumanizerConfig(
    val microPitchDepth: Float = 0.25f,
    val proximityWarmthDb: Float = 2.5f,
    val breathAmount: Float = 0.30f,
    val softDriftRateHz: Float = 0.35f,
)

enum class HumanizerPreset(val label: String, val config: HumanizerConfig) {
    NATURAL_HUMAN("Natural Human", HumanizerConfig(0.22f, 2.2f, 0.28f, 0.35f)),
    CLOSE_MIC_HOST("Close-Mic Host", HumanizerConfig(0.18f, 4.0f, 0.22f, 0.28f)),
    STORYTELLER("Storyteller", HumanizerConfig(0.32f, 3.0f, 0.40f, 0.42f)),
    SUBTLE_POLISH("Subtle Polish", HumanizerConfig(0.12f, 1.5f, 0.16f, 0.25f)),
}

/**
 * Pure-Kotlin Voice Humanizer & Natural Breath Engine.
 * Adds organic micro-pitch drift, close-mic low-mid warmth, and gentle breath air
 * before speech resumes after long silent pauses.
 */
object VoiceHumanizerEngine {

    private class LowShelf(sr: Int, freqHz: Float, gainDb: Float) {
        private val b0: Float
        private val b1: Float
        private val b2: Float
        private val a1: Float
        private val a2: Float
        private var z1 = 0f
        private var z2 = 0f

        init {
            val a = 10.0.pow(gainDb.coerceIn(-4f, 8f) / 40.0)
            val w0 = 2.0 * PI * freqHz.coerceIn(60f, sr * 0.4f) / sr
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / 2.0 * sqrt(2.0)
            val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
            val rawB0 = a * ((a + 1) - (a - 1) * cosW0 + twoSqrtAAlpha)
            val rawB1 = 2 * a * ((a - 1) - (a + 1) * cosW0)
            val rawB2 = a * ((a + 1) - (a - 1) * cosW0 - twoSqrtAAlpha)
            val rawA0 = (a + 1) + (a - 1) * cosW0 + twoSqrtAAlpha
            val rawA1 = -2 * ((a - 1) + (a + 1) * cosW0)
            val rawA2 = (a + 1) + (a - 1) * cosW0 - twoSqrtAAlpha
            b0 = (rawB0 / rawA0).toFloat()
            b1 = (rawB1 / rawA0).toFloat()
            b2 = (rawB2 / rawA0).toFloat()
            a1 = (rawA1 / rawA0).toFloat()
            a2 = (rawA2 / rawA0).toFloat()
        }

        fun process(x: Float): Float {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }
    }

    fun applyHumanizer(pcm: WavPcmData, config: HumanizerConfig): WavPcmData {
        val input = pcm.samples
        if (input.isEmpty()) return pcm
        val sr = pcm.sampleRate.coerceAtLeast(8000)

        // 1. Subtle organic micro-pitch drift using a tiny modulated fractional delay line
        val maxDelay = (sr * 0.008f).roundToInt().coerceAtLeast(32)
        val buf = FloatArray(maxDelay)
        val depthSamples = config.microPitchDepth.coerceIn(0f, 1f) * (sr * 0.00065f)
        val warmth = LowShelf(sr, 185f, config.proximityWarmthDb)
        val baseDelay = maxDelay * 0.45f
        val rate1 = config.softDriftRateHz.coerceIn(0.1f, 1.5f)
        val rate2 = rate1 * 1.73f

        val stage1 = FloatArray(input.size)
        var writeIdx = 0
        for (i in input.indices) {
            val x = input[i] / 32768f
            buf[writeIdx] = x
            val t = i.toDouble() / sr
            val mod = (sin(2.0 * PI * rate1 * t) * 0.65 + sin(2.0 * PI * rate2 * t) * 0.35).toFloat()
            val delay = (baseDelay + mod * depthSamples).coerceIn(1f, (maxDelay - 2).toFloat())
            var readPos = writeIdx - delay
            if (readPos < 0f) readPos += maxDelay
            val r0 = readPos.toInt()
            val r1 = (r0 + 1) % maxDelay
            val frac = readPos - r0
            val drifted = buf[r0] * (1f - frac) + buf[r1] * frac
            stage1[i] = warmth.process(drifted)
            writeIdx = (writeIdx + 1) % maxDelay
        }

        // 2. Softly inject natural inhale breath right before speech resumes after pauses >= 420ms
        val breathGain = config.breathAmount.coerceIn(0f, 1f) * 0.042f
        if (breathGain > 0.001f) {
            val minPauseSamples = (sr * 0.42f).roundToInt()
            val breathLen = (sr * 0.22f).roundToInt().coerceAtLeast(256)
            val rng = Random(42)
            var silentRun = 0
            var i = 0
            while (i < stage1.size) {
                if (abs(stage1[i]) < 0.012f) {
                    silentRun++
                } else {
                    if (silentRun >= minPauseSamples && i > breathLen + 100) {
                        val start = i - breathLen - (sr * 0.05f).roundToInt().coerceAtLeast(20)
                        if (start >= 0) {
                            var lp = 0f
                            for (k in 0 until breathLen) {
                                val u = k.toFloat() / breathLen
                                val env = sin(PI * u).toFloat() * sin(PI * u).toFloat()
                                val n = (rng.nextFloat() * 2f - 1f)
                                lp += 0.24f * (n - lp)
                                stage1[start + k] += lp * env * breathGain
                            }
                        }
                    }
                    silentRun = 0
                }
                i++
            }
        }

        val out = ShortArray(stage1.size) { i ->
            val safe = tanh(stage1[i].toDouble()).toFloat()
            (safe * 32767f).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return WavPcmData(sr, out)
    }
}
