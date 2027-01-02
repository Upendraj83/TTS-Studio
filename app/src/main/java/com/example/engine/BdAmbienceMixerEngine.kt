package com.example.engine

import android.content.Context
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class BdAmbiencePreset(
    val id: String,
    val label: String,
    val bnLabel: String,
    val note: String,
) {
    VILLAGE_MORNING_BIRDS("village_birds", "Village Morning", "গ্রামের ভোর ও পাখি", "Soft breeze & gentle distant birdsong"),
    MONSOON_TIN_ROOF("monsoon_roof", "Monsoon Tin Roof", "বর্ষা ও টিনের চাল", "Warm rain texture with subtle tin-roof patter"),
    RIVER_WAVES("river_waves", "River Waves", "নদীর মৃদু ঢেউ", "Calm lapping riverside water ambience"),
    DHAKA_RICKSHAW_BELL("dhaka_street", "Dhaka & Rickshaw", "ঢাকার রাস্তা ও বেল", "Gentle city air & occasional rickshaw bell"),
    TEA_STALL_MURMUR("tea_murmur", "Cha Tong Murmur", "চায়ের দোকানের আবহ", "Subtle distant chatter & cup warmth"),
    NIGHT_CRICKETS("night_crickets", "Village Night", "গ্রামের রাত ও ঝিঁঝিঁ", "Peaceful night cricket bed for storytelling"),
}

/**
 * Pure-Kotlin Bangladeshi real-life ambience & foley soundscape synthesizer and mixer.
 */
object BdAmbienceMixerEngine {

    fun synthesizeBed(preset: BdAmbiencePreset, sampleRate: Int, sampleCount: Int): FloatArray {
        val sr = sampleRate.coerceAtLeast(8000)
        val out = FloatArray(sampleCount)
        val rng = Random(preset.id.hashCode() + 99)

        when (preset) {
            BdAmbiencePreset.VILLAGE_MORNING_BIRDS -> {
                var lp = 0f
                val chirpPeriod = (sr * 1.9f).roundToInt()
                for (i in 0 until sampleCount) {
                    val breeze = rng.nextFloat() * 2f - 1f
                    lp += 0.015f * (breeze - lp)
                    var bird = 0f
                    val mod = i % chirpPeriod
                    val chirpLen = (sr * 0.14f).roundToInt()
                    if (mod < chirpLen) {
                        val t = mod.toDouble() / sr
                        val f = 2600.0 + 1200.0 * sin(2.0 * PI * 14.0 * t)
                        bird = (sin(2.0 * PI * f * t) * sin(PI * mod / chirpLen) * 0.18).toFloat()
                    }
                    out[i] = lp * 0.25f + bird
                }
            }
            BdAmbiencePreset.MONSOON_TIN_ROOF -> {
                var lp = 0f
                var hpPrev = 0f
                for (i in 0 until sampleCount) {
                    val n = rng.nextFloat() * 2f - 1f
                    lp += 0.16f * (n - lp)
                    val rain = lp - hpPrev * 0.55f
                    hpPrev = lp
                    // Occasional tiny tin-roof droplet ping
                    var drop = 0f
                    if (rng.nextInt(sr / 14) == 0) {
                        drop = (rng.nextFloat() * 0.22f)
                    }
                    out[i] = (rain * 0.42f + drop).coerceIn(-1f, 1f)
                }
            }
            BdAmbiencePreset.RIVER_WAVES -> {
                var lp = 0f
                for (i in 0 until sampleCount) {
                    val t = i.toDouble() / sr
                    val waveEnv = (0.35 + 0.65 * (0.5 + 0.5 * sin(2.0 * PI * 0.22 * t))).toFloat()
                    val n = rng.nextFloat() * 2f - 1f
                    lp += 0.035f * (n - lp)
                    out[i] = lp * waveEnv * 0.85f
                }
            }
            BdAmbiencePreset.DHAKA_RICKSHAW_BELL -> {
                var lp = 0f
                val bellPeriod = (sr * 3.2f).roundToInt()
                for (i in 0 until sampleCount) {
                    val n = rng.nextFloat() * 2f - 1f
                    lp += 0.03f * (n - lp)
                    var bell = 0f
                    val m = i % bellPeriod
                    val bellLen = (sr * 0.35f).roundToInt()
                    if (m < bellLen) {
                        val dt = m.toDouble() / sr
                        val ring = (sin(2.0 * PI * 1960.0 * dt) * 0.5 + sin(2.0 * PI * 3920.0 * dt) * 0.25) * exp(-dt * 12.0)
                        val pulse = if (dt < 0.08 || (dt > 0.11 && dt < 0.19)) 1.0 else 0.45
                        bell = (ring * pulse * 0.26).toFloat()
                    }
                    out[i] = lp * 0.45f + bell
                }
            }
            BdAmbiencePreset.TEA_STALL_MURMUR -> {
                var lp1 = 0f
                var lp2 = 0f
                for (i in 0 until sampleCount) {
                    val t = i.toDouble() / sr
                    val n = rng.nextFloat() * 2f - 1f
                    lp1 += 0.06f * (n - lp1)
                    lp2 += 0.012f * (lp1 - lp2)
                    val swell = (0.55 + 0.45 * sin(2.0 * PI * 0.48 * t)).toFloat()
                    out[i] = (lp1 - lp2 * 0.8f) * swell * 0.72f
                }
            }
            BdAmbiencePreset.NIGHT_CRICKETS -> {
                var lp = 0f
                for (i in 0 until sampleCount) {
                    val t = i.toDouble() / sr
                    val air = rng.nextFloat() * 2f - 1f
                    lp += 0.018f * (air - lp)
                    val gate = ((sin(2.0 * PI * 2.8 * t) > 0.2) && (sin(2.0 * PI * 0.55 * t) > -0.1))
                    val chirp = if (gate) {
                        (sin(2.0 * PI * 4120.0 * t) * (0.5 + 0.5 * sin(2.0 * PI * 36.0 * t)) * 0.14).toFloat()
                    } else 0f
                    out[i] = lp * 0.18f + chirp
                }
            }
        }
        return out
    }

    fun mixOntoMaster(pcm: WavPcmData, preset: BdAmbiencePreset, levelDb: Float = -18f): WavPcmData {
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val input = pcm.samples
        if (input.isEmpty()) return pcm
        val bed = synthesizeBed(preset, sr, input.size)
        val gain = 10.0.pow(levelDb.coerceIn(-36f, -4f) / 20.0).toFloat()
        val fadeSamples = (sr * 0.6f).roundToInt().coerceAtMost(input.size / 4)

        val out = ShortArray(input.size) { i ->
            var fEnv = 1f
            if (fadeSamples > 0) {
                if (i < fadeSamples) fEnv = i.toFloat() / fadeSamples
                else if (i >= input.size - fadeSamples) fEnv = (input.size - 1 - i).toFloat() / fadeSamples
            }
            val dry = input[i] / 32768f
            val mixed = dry + bed[i] * gain * fEnv
            val safe = tanh(mixed.toDouble()).toFloat()
            (safe * 32767f).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return WavPcmData(sr, out)
    }

    fun renderPreviewWav(context: Context, preset: BdAmbiencePreset): File {
        val dir = File(context.cacheDir, "bd_ambience").apply { mkdirs() }
        val file = File(dir, "amb_${preset.id}.wav")
        if (!file.exists()) {
            val sr = 24000
            val len = sr * 4
            val bed = synthesizeBed(preset, sr, len)
            val samples = ShortArray(len) { i ->
                (bed[i].coerceIn(-1f, 1f) * 26000f).roundToInt().toShort()
            }
            WavAudioProcessor.writeWav(file, WavPcmData(sr, samples))
        }
        return file
    }
}
