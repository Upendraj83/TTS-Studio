package com.example.engine

import android.content.Context
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class CartoonSfx(
    val id: String,
    val label: String,
    val bnLabel: String,
    val tag: String,
    val durationMs: Int,
) {
    BOING("boing", "Cartoon Boing", "কার্টুন বোয়িং", "[sfx=boing]", 520),
    POP("pop", "Mouth Pop", "পপ সাউন্ড", "[sfx=pop]", 180),
    WHOOSH("whoosh", "Fast Whoosh", "হুশ ট্রানজিশন", "[sfx=whoosh]", 420),
    DOOR_KNOCK("door_knock", "Door Knock", "দরজায় নক", "[sfx=door_knock]", 760),
    TEA_POUR("tea_pour", "Tea Pour & Clink", "চা ঢালা ও কাপ", "[sfx=tea_pour]", 950),
    CLOCK_TICK("clock_tick", "Tick-Tock", "ঘড়ির টিকটিক", "[sfx=clock_tick]", 900),
    SHOCK_STING("shock_sting", "Shock Sting", "নাটকীয় শক", "[sfx=shock_sting]", 780),
    LAUGH_HIT("laugh_hit", "Comedy Rimshot", "কমেডি বা-দুম-ৎস", "[sfx=laugh_hit]", 880),
}

/**
 * Pure-Kotlin offline cartoon & Bangladeshi drama reaction SFX synthesizer.
 */
object CartoonSfxEngine {
    private const val SAMPLE_RATE = 24000

    fun synthesize(sfx: CartoonSfx): WavPcmData {
        val count = (SAMPLE_RATE * sfx.durationMs) / 1000
        val samples = ShortArray(count)
        val rng = Random(sfx.id.hashCode())
        var phase = 0.0

        when (sfx) {
            CartoonSfx.BOING -> {
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val freq = 180.0 + 340.0 * (t / 0.52) + 65.0 * sin(2.0 * PI * 18.0 * t)
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val env = exp(-t * 4.2) * (t / 0.015).coerceAtMost(1.0)
                    samples[i] = toSample(sin(phase) * env * 0.8)
                }
            }
            CartoonSfx.POP -> {
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val freq = 260.0 + 720.0 * exp(-t * 28.0)
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val env = exp(-t * 32.0) * (t / 0.005).coerceAtMost(1.0)
                    samples[i] = toSample(sin(phase) * env * 0.9)
                }
            }
            CartoonSfx.WHOOSH -> {
                var lp = 0.0
                for (i in 0 until count) {
                    val u = i.toDouble() / count
                    val env = sin(PI * u) * sin(PI * u)
                    val noise = rng.nextDouble() * 2.0 - 1.0
                    val alpha = 0.04 + 0.35 * sin(PI * u)
                    lp += alpha * (noise - lp)
                    samples[i] = toSample(lp * env * 1.15)
                }
            }
            CartoonSfx.DOOR_KNOCK -> {
                val hits = listOf(0.05, 0.28, 0.50)
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    var acc = 0.0
                    for (h in hits) {
                        val dt = t - h
                        if (dt >= 0.0 && dt < 0.14) {
                            val env = exp(-dt * 42.0)
                            val body = sin(2.0 * PI * 135.0 * dt) * 0.65 +
                                sin(2.0 * PI * 270.0 * dt) * 0.25 +
                                (rng.nextDouble() * 2.0 - 1.0) * 0.22 * exp(-dt * 95.0)
                            acc += body * env
                        }
                    }
                    samples[i] = toSample(acc * 0.85)
                }
            }
            CartoonSfx.TEA_POUR -> {
                var lp = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val pourEnv = if (t < 0.68) (t / 0.08).coerceAtMost(1.0) * (1.0 - (t - 0.55).coerceAtLeast(0.0) / 0.15).coerceIn(0.0, 1.0) else 0.0
                    val noise = rng.nextDouble() * 2.0 - 1.0
                    val mod = 0.09 + 0.08 * sin(2.0 * PI * (12.0 + t * 14.0) * t)
                    lp += mod * (noise - lp)
                    var clink = 0.0
                    val ct = t - 0.72
                    if (ct >= 0.0) {
                        clink = (sin(2.0 * PI * 2450.0 * ct) * 0.45 + sin(2.0 * PI * 3820.0 * ct) * 0.25) * exp(-ct * 18.0)
                    }
                    samples[i] = toSample(lp * pourEnv * 0.85 + clink * 0.75)
                }
            }
            CartoonSfx.CLOCK_TICK -> {
                val ticks = listOf(0.08 to 1200.0, 0.50 to 920.0)
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    var acc = 0.0
                    for ((at, f) in ticks) {
                        val dt = t - at
                        if (dt >= 0.0 && dt < 0.08) {
                            acc += sin(2.0 * PI * f * dt) * exp(-dt * 90.0)
                        }
                    }
                    samples[i] = toSample(acc * 0.8)
                }
            }
            CartoonSfx.SHOCK_STING -> {
                val freqs = listOf(220.0, 261.63, 311.13, 415.30) // dramatic diminished/minor hit
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val env = exp(-t * 3.8) * (t / 0.012).coerceAtMost(1.0)
                    var acc = 0.0
                    for (f in freqs) {
                        acc += sin(2.0 * PI * f * t) * 0.22 + sin(4.0 * PI * f * t) * 0.08
                    }
                    samples[i] = toSample(acc * env * 1.1)
                }
            }
            CartoonSfx.LAUGH_HIT -> {
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    var acc = 0.0
                    // Ba (kick/tom)
                    if (t in 0.04..0.22) {
                        val dt = t - 0.04
                        acc += sin(2.0 * PI * (110.0 + 70.0 * exp(-dt * 24.0)) * dt) * exp(-dt * 18.0) * 0.8
                    }
                    // Dum (snare)
                    if (t in 0.26..0.44) {
                        val dt = t - 0.26
                        acc += (sin(2.0 * PI * 180.0 * dt) * 0.4 + (rng.nextDouble() * 2.0 - 1.0) * 0.5) * exp(-dt * 22.0) * 0.75
                    }
                    // Tss (cymbal)
                    if (t >= 0.48) {
                        val dt = t - 0.48
                        acc += (rng.nextDouble() * 2.0 - 1.0) * exp(-dt * 7.5) * 0.55
                    }
                    samples[i] = toSample(acc)
                }
            }
        }
        return WavPcmData(SAMPLE_RATE, samples)
    }

    fun renderToWavFile(context: Context, sfx: CartoonSfx): File {
        val dir = File(context.cacheDir, "cartoon_sfx").apply { mkdirs() }
        val file = File(dir, "sfx_${sfx.id}.wav")
        if (!file.exists()) {
            WavAudioProcessor.writeWav(file, synthesize(sfx))
        }
        return file
    }

    private fun toSample(v: Double): Short =
        (v.coerceIn(-1.0, 1.0) * 32767.0).roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
}
