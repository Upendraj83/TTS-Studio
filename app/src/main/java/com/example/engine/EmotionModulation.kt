package com.example.engine

import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/** Expressive emotional delivery modes for project timeline mixer blocks. */
enum class LineEmotion(
    val id: String,
    val label: String,
    val shortHint: String,
) {
    NEUTRAL("neutral", "Neutral", "Balanced natural delivery"),
    JOY("joy", "Joy", "Bright lift, buoyant pace & crisp presence"),
    ANGER("anger", "Anger", "Intense punch, bold mids & tight grit"),
    SADNESS("sadness", "Sadness", "Somber warmth & slower cadence"),
    WHISPER("whisper", "Whisper", "Airy breathy tone, rolled-off lows & hush"),
    FEAR("fear", "Fear", "Trembling tension, breathless edge & urgency"),
    HEARTBREAK("heartbreak", "Heartbreak", "Fragile slow vibrato & tearful warmth"),
    SUSPENSE("suspense", "Suspense", "Hushed low-mid tension & dark mystery"),
    HEROIC("heroic", "Heroic", "Bold chest drive, clarity & epic lift"),
    SHOUT("shout", "Shout", "High-energy projection & tight dramatic grit");

    companion object {
        fun fromId(raw: String?): LineEmotion =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: NEUTRAL
    }
}

/** Per-line emotion selection and intensity (0..100%). */
data class LineEmotionConfig(
    val emotion: LineEmotion = LineEmotion.NEUTRAL,
    val intensityPercent: Int = 70,
) {
    val clampedIntensity: Int
        get() = intensityPercent.coerceIn(0, 100)

    val intensityFraction: Float
        get() = clampedIntensity / 100f
}

/**
 * Pure Kotlin prosody offset mapper and DSP waveform modulator that gives each
 * timeline emotion (Joy, Anger, Sadness, Whisper, Neutral) audible vocal character
 * on top of Android TextToSpeech synthesis.
 */
object EmotionModulation {

    fun effectiveRatePercent(baseRate: Int, config: LineEmotionConfig): Int {
        val k = config.intensityFraction
        val delta = when (config.emotion) {
            LineEmotion.NEUTRAL -> 0f
            LineEmotion.JOY -> 12f * k
            LineEmotion.ANGER -> 14f * k
            LineEmotion.SADNESS -> -18f * k
            LineEmotion.WHISPER -> -12f * k
            LineEmotion.FEAR -> 10f * k
            LineEmotion.HEARTBREAK -> -22f * k
            LineEmotion.SUSPENSE -> -15f * k
            LineEmotion.HEROIC -> -4f * k
            LineEmotion.SHOUT -> 16f * k
        }
        return (baseRate + delta.roundToInt()).coerceIn(-50, 100)
    }

    fun effectivePitchPercent(basePitch: Int, config: LineEmotionConfig): Int {
        val k = config.intensityFraction
        val delta = when (config.emotion) {
            LineEmotion.NEUTRAL -> 0f
            LineEmotion.JOY -> 16f * k
            LineEmotion.ANGER -> -8f * k
            LineEmotion.SADNESS -> -14f * k
            LineEmotion.WHISPER -> 4f * k
            LineEmotion.FEAR -> 14f * k
            LineEmotion.HEARTBREAK -> -10f * k
            LineEmotion.SUSPENSE -> -12f * k
            LineEmotion.HEROIC -> -10f * k
            LineEmotion.SHOUT -> 10f * k
        }
        return (basePitch + delta.roundToInt()).coerceIn(-50, 50)
    }

    fun effectiveVolumePercent(baseVolume: Int, config: LineEmotionConfig): Int {
        val k = config.intensityFraction
        val delta = when (config.emotion) {
            LineEmotion.NEUTRAL -> 0f
            LineEmotion.JOY -> 6f * k
            LineEmotion.ANGER -> 14f * k
            LineEmotion.SADNESS -> -8f * k
            LineEmotion.WHISPER -> -18f * k
            LineEmotion.FEAR -> -4f * k
            LineEmotion.HEARTBREAK -> -10f * k
            LineEmotion.SUSPENSE -> -12f * k
            LineEmotion.HEROIC -> 12f * k
            LineEmotion.SHOUT -> 20f * k
        }
        return (baseVolume + delta.roundToInt()).coerceIn(-50, 50)
    }

    /** Apply intensity-scaled emotional timbre & dynamics DSP to a mono 16-bit PCM clip. */
    fun applyEmotionDsp(pcm: WavPcmData, config: LineEmotionConfig): WavPcmData {
        if (pcm.samples.isEmpty() || config.emotion == LineEmotion.NEUTRAL || config.clampedIntensity == 0) {
            return pcm
        }

        val k = config.intensityFraction.toDouble()
        val sr = pcm.sampleRate.toDouble().coerceAtLeast(8000.0)
        val buf = DoubleArray(pcm.samples.size) { pcm.samples[it].toDouble() / 32_768.0 }

        when (config.emotion) {
            LineEmotion.NEUTRAL -> Unit

            LineEmotion.JOY -> {
                // Bright upper-mid sparkle, gentle low-end cleanup, lively presence
                applyBiquad(buf, Biquad.highPass(sr, 95.0, 0.707))
                applyBiquad(buf, Biquad.peaking(sr, 2100.0, 1.0, 2.8 * k))
                applyBiquad(buf, Biquad.highShelf(sr, 3800.0, 4.6 * k))
                val gain = 1.0 + 0.14 * k
                for (i in buf.indices) {
                    buf[i] = tanh(buf[i] * gain) * 0.96
                }
            }

            LineEmotion.ANGER -> {
                // Assertive low-mid bark, fierce upper-mid edge, soft harmonic saturation
                applyBiquad(buf, Biquad.highPass(sr, 85.0, 0.707))
                applyBiquad(buf, Biquad.peaking(sr, 420.0, 1.1, 4.0 * k))
                applyBiquad(buf, Biquad.peaking(sr, 2400.0, 0.95, 5.2 * k))
                val drive = 1.0 + 1.65 * k
                val norm = 1.0 / tanh(drive)
                for (i in buf.indices) {
                    buf[i] = tanh(buf[i] * drive) * norm * (0.95 + 0.12 * k)
                }
            }

            LineEmotion.SADNESS -> {
                // Subdued treble, gentle low-mid weight, softer dynamic envelope
                val cutoff = 7600.0 - 4100.0 * k
                applyBiquad(buf, Biquad.lowPass(sr, cutoff, 0.72))
                applyBiquad(buf, Biquad.lowShelf(sr, 230.0, 2.4 * k))
                val atten = 1.0 - 0.18 * k
                for (i in buf.indices) {
                    buf[i] *= atten
                }
            }

            LineEmotion.WHISPER -> {
                // Remove chest fundamentals and blend speech-envelope-shaped airy breath noise
                val dry = buf.copyOf()
                applyBiquad(dry, Biquad.highPass(sr, 360.0 + 260.0 * k, 0.85))
                applyBiquad(dry, Biquad.peaking(sr, 3600.0, 0.9, 4.2 * k))
                applyBiquad(dry, Biquad.lowPass(sr, 6800.0, 0.7))

                val noise = DoubleArray(buf.size)
                val rng = Random(42)
                var env = 0.0
                val attack = kotlin.math.exp(-1.0 / (0.008 * sr))
                val release = kotlin.math.exp(-1.0 / (0.065 * sr))
                for (i in buf.indices) {
                    val mag = abs(buf[i])
                    env = if (mag > env) attack * env + (1.0 - attack) * mag else release * env + (1.0 - release) * mag
                    noise[i] = (rng.nextDouble() * 2.0 - 1.0) * env * 0.95
                }
                applyBiquad(noise, Biquad.highPass(sr, 1100.0, 0.75))
                applyBiquad(noise, Biquad.lowPass(sr, 6200.0, 0.75))

                val dryMix = 1.0 - 0.58 * k
                val breathMix = 0.82 * k
                val hushGain = 1.0 - 0.22 * k
                for (i in buf.indices) {
                    buf[i] = (dry[i] * dryMix + noise[i] * breathMix) * hushGain
                }
            }

            LineEmotion.FEAR -> {
                // Thin tense mids, nervous 6.8 Hz amplitude tremor, light breath edge
                applyBiquad(buf, Biquad.highPass(sr, 210.0 + 110.0 * k, 0.8))
                applyBiquad(buf, Biquad.peaking(sr, 1850.0, 1.3, 3.6 * k))
                applyBiquad(buf, Biquad.peaking(sr, 3400.0, 1.0, 2.8 * k))
                val rng = Random(13)
                val tremorDepth = 0.24 * k
                val tremorOmega = 2.0 * PI * 6.8 / sr
                for (i in buf.indices) {
                    val lfo = 1.0 - tremorDepth * 0.5 + tremorDepth * 0.5 * sin(i * tremorOmega)
                    val flutter = 1.0 + (rng.nextDouble() * 2.0 - 1.0) * 0.03 * k
                    buf[i] *= lfo * flutter
                }
            }

            LineEmotion.HEARTBREAK -> {
                // Warm somber lows, rolled-off highs, slow fragile 4.4 Hz vocal tremor
                applyBiquad(buf, Biquad.lowPass(sr, 6400.0 - 2900.0 * k, 0.72))
                applyBiquad(buf, Biquad.lowShelf(sr, 260.0, 3.2 * k))
                applyBiquad(buf, Biquad.peaking(sr, 950.0, 1.2, -2.0 * k))
                val depth = 0.19 * k
                val omega = 2.0 * PI * 4.4 / sr
                val atten = 1.0 - 0.16 * k
                for (i in buf.indices) {
                    val swell = 1.0 - depth * 0.5 + depth * 0.5 * sin(i * omega)
                    buf[i] *= swell * atten
                }
            }

            LineEmotion.SUSPENSE -> {
                // Dark cinematic focus: low-mid brooding weight, hushed top end, subtle proximity boost
                applyBiquad(buf, Biquad.highPass(sr, 70.0, 0.707))
                applyBiquad(buf, Biquad.lowShelf(sr, 190.0, 3.8 * k))
                applyBiquad(buf, Biquad.peaking(sr, 3200.0, 1.1, 2.2 * k))
                applyBiquad(buf, Biquad.lowPass(sr, 5600.0 - 1400.0 * k, 0.75))
                val drive = 1.0 + 0.45 * k
                val norm = 1.0 / tanh(drive)
                val hush = 1.0 - 0.14 * k
                for (i in buf.indices) {
                    buf[i] = tanh(buf[i] * drive) * norm * hush
                }
            }

            LineEmotion.HEROIC -> {
                // Confident chest resonance, articulate upper presence, smooth broadcast glue
                applyBiquad(buf, Biquad.highPass(sr, 75.0, 0.707))
                applyBiquad(buf, Biquad.lowShelf(sr, 165.0, 3.6 * k))
                applyBiquad(buf, Biquad.peaking(sr, 2800.0, 0.9, 3.4 * k))
                applyBiquad(buf, Biquad.highShelf(sr, 5200.0, 2.4 * k))
                val drive = 1.0 + 0.85 * k
                val norm = 1.0 / tanh(drive)
                for (i in buf.indices) {
                    buf[i] = tanh(buf[i] * drive) * norm * (0.98 + 0.12 * k)
                }
            }

            LineEmotion.SHOUT -> {
                // Projecting midrange cut, tight energy compression, aggressive soft-clip edge
                applyBiquad(buf, Biquad.highPass(sr, 150.0, 0.75))
                applyBiquad(buf, Biquad.peaking(sr, 1250.0, 1.0, 4.8 * k))
                applyBiquad(buf, Biquad.peaking(sr, 2900.0, 0.9, 6.0 * k))
                val drive = 1.0 + 2.4 * k
                val norm = 1.0 / tanh(drive)
                for (i in buf.indices) {
                    buf[i] = tanh(buf[i] * drive) * norm * (0.98 + 0.16 * k)
                }
            }
        }

        // Transparent peak ceiling at -0.9 dBFS
        var maxAbs = 0.0
        for (v in buf) {
            val a = abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val limiter = if (maxAbs > 0.90) 0.90 / maxAbs else 1.0
        val out = ShortArray(buf.size) { idx ->
            (buf[idx] * limiter * 32_767.0).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return WavPcmData(pcm.sampleRate, out)
    }

    // --------------------------------------------------------- JSON Persistence

    fun serializeLineEmotions(map: Map<String, LineEmotionConfig>): String {
        val root = JSONObject()
        map.forEach { (lineId, cfg) ->
            if (cfg.emotion != LineEmotion.NEUTRAL || cfg.clampedIntensity != 70) {
                root.put(
                    lineId,
                    JSONObject().apply {
                        put("emotion", cfg.emotion.id)
                        put("intensity", cfg.clampedIntensity)
                    },
                )
            }
        }
        return root.toString()
    }

    fun deserializeLineEmotions(rawJson: String?): Map<String, LineEmotionConfig> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(rawJson)
            val result = mutableMapOf<String, LineEmotionConfig>()
            root.keys().forEach { key ->
                val obj = root.optJSONObject(key) ?: return@forEach
                val emotion = LineEmotion.fromId(obj.optString("emotion"))
                val intensity = obj.optInt("intensity", 70).coerceIn(0, 100)
                result[key] = LineEmotionConfig(emotion = emotion, intensityPercent = intensity)
            }
            result
        }.getOrDefault(emptyMap())
    }

    // --------------------------------------------------------- Biquad DSP Helpers

    private fun applyBiquad(buf: DoubleArray, c: Biquad) {
        var x1 = 0.0
        var x2 = 0.0
        var y1 = 0.0
        var y2 = 0.0
        for (i in buf.indices) {
            val x0 = buf[i]
            val y0 = c.b0 * x0 + c.b1 * x1 + c.b2 * x2 - c.a1 * y1 - c.a2 * y2
            x2 = x1
            x1 = x0
            y2 = y1
            y1 = y0
            buf[i] = y0
        }
    }

    private class Biquad(
        val b0: Double,
        val b1: Double,
        val b2: Double,
        val a1: Double,
        val a2: Double,
    ) {
        companion object {
            fun highPass(sr: Double, freq: Double, q: Double): Biquad {
                val w0 = 2.0 * PI * (freq.coerceIn(20.0, sr * 0.45)) / sr
                val alpha = sin(w0) / (2.0 * q)
                val cw = cos(w0)
                val a0 = 1.0 + alpha
                return Biquad(
                    b0 = ((1.0 + cw) / 2.0) / a0,
                    b1 = (-(1.0 + cw)) / a0,
                    b2 = ((1.0 + cw) / 2.0) / a0,
                    a1 = (-2.0 * cw) / a0,
                    a2 = (1.0 - alpha) / a0,
                )
            }

            fun lowPass(sr: Double, freq: Double, q: Double): Biquad {
                val w0 = 2.0 * PI * (freq.coerceIn(40.0, sr * 0.45)) / sr
                val alpha = sin(w0) / (2.0 * q)
                val cw = cos(w0)
                val a0 = 1.0 + alpha
                return Biquad(
                    b0 = ((1.0 - cw) / 2.0) / a0,
                    b1 = (1.0 - cw) / a0,
                    b2 = ((1.0 - cw) / 2.0) / a0,
                    a1 = (-2.0 * cw) / a0,
                    a2 = (1.0 - alpha) / a0,
                )
            }

            fun peaking(sr: Double, freq: Double, q: Double, gainDb: Double): Biquad {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * (freq.coerceIn(40.0, sr * 0.45)) / sr
                val alpha = sin(w0) / (2.0 * q)
                val cw = cos(w0)
                val a0 = 1.0 + alpha / a
                return Biquad(
                    b0 = (1.0 + alpha * a) / a0,
                    b1 = (-2.0 * cw) / a0,
                    b2 = (1.0 - alpha * a) / a0,
                    a1 = (-2.0 * cw) / a0,
                    a2 = (1.0 - alpha / a) / a0,
                )
            }

            fun lowShelf(sr: Double, freq: Double, gainDb: Double): Biquad {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * (freq.coerceIn(30.0, sr * 0.4)) / sr
                val cw = cos(w0)
                val alpha = sin(w0) / 2.0 * kotlin.math.sqrt(2.0)
                val twoSqrtAAlpha = 2.0 * kotlin.math.sqrt(a) * alpha
                val a0 = (a + 1.0) + (a - 1.0) * cw + twoSqrtAAlpha
                return Biquad(
                    b0 = (a * ((a + 1.0) - (a - 1.0) * cw + twoSqrtAAlpha)) / a0,
                    b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cw)) / a0,
                    b2 = (a * ((a + 1.0) - (a - 1.0) * cw - twoSqrtAAlpha)) / a0,
                    a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cw)) / a0,
                    a2 = ((a + 1.0) + (a - 1.0) * cw - twoSqrtAAlpha) / a0,
                )
            }

            fun highShelf(sr: Double, freq: Double, gainDb: Double): Biquad {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * (freq.coerceIn(100.0, sr * 0.45)) / sr
                val cw = cos(w0)
                val alpha = sin(w0) / 2.0 * kotlin.math.sqrt(2.0)
                val twoSqrtAAlpha = 2.0 * kotlin.math.sqrt(a) * alpha
                val a0 = (a + 1.0) - (a - 1.0) * cw + twoSqrtAAlpha
                return Biquad(
                    b0 = (a * ((a + 1.0) + (a - 1.0) * cw + twoSqrtAAlpha)) / a0,
                    b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cw)) / a0,
                    b2 = (a * ((a + 1.0) + (a - 1.0) * cw - twoSqrtAAlpha)) / a0,
                    a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cw)) / a0,
                    a2 = ((a + 1.0) - (a - 1.0) * cw - twoSqrtAAlpha) / a0,
                )
            }
        }
    }
}
