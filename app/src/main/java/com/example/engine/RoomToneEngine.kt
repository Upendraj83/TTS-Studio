package com.example.engine

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class RoomTonePreset(
    val label: String,
    val description: String,
    val defaultLevelDb: Float,
) {
    STUDIO_AIR("Studio Room", "Ultra-soft warm room floor removing dead digital silence", -38f),
    WARM_TAPE("Warm Tape", "Gentle analog tape bed with subtle harmonic warmth", -36f),
    SOFT_VINYL("Soft Vinyl", "Cozy vintage bed with rare micro-crackle warmth", -37f),
    COURTYARD_AIR("Open Air", "Subtle drifting outdoor air bed for storytelling", -35f),
}

/**
 * Pure-Kotlin offline Room Tone & analog warmth comfort-noise generator.
 * Blends whisper-quiet organic room ambience beneath TTS renders so gaps
 * between sentences sound natural and human.
 */
object RoomToneEngine {

    fun applyRoomTone(
        pcm: WavPcmData,
        preset: RoomTonePreset,
        levelDb: Float = preset.defaultLevelDb,
        warmSaturation: Boolean = true,
    ): WavPcmData {
        val input = pcm.samples
        if (input.isEmpty()) return pcm
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val rng = Random(4207)
        val gainAmp = 32767f * 10f.pow(levelDb.coerceIn(-46f, -24f) / 20f)

        // Pink-ish smoothing states for organic low-mid noise
        var b0 = 0f
        var b1 = 0f
        var b2 = 0f
        var lpState = 0f

        val out = ShortArray(input.size) { i ->
            val white = rng.nextFloat() * 2f - 1f
            // Simple 3-pole pink filter
            b0 = 0.997f * b0 + white * 0.029f
            b1 = 0.985f * b1 + white * 0.032f
            b2 = 0.950f * b2 + white * 0.048f
            val pink = (b0 + b1 + b2 + white * 0.015f).coerceIn(-1.5f, 1.5f)

            val toneSample = when (preset) {
                RoomTonePreset.STUDIO_AIR -> {
                    lpState += (pink - lpState) * 0.14f
                    lpState
                }
                RoomTonePreset.WARM_TAPE -> {
                    lpState += (pink - lpState) * 0.28f
                    lpState * 0.85f + white * 0.08f
                }
                RoomTonePreset.SOFT_VINYL -> {
                    lpState += (pink - lpState) * 0.22f
                    val crackle = if (rng.nextInt(sr) < 2) (rng.nextFloat() * 1.4f - 0.7f) else 0f
                    lpState * 0.78f + crackle * 0.65f
                }
                RoomTonePreset.COURTYARD_AIR -> {
                    val breeze = (0.65f + 0.35f * sin(2.0 * PI * 0.17 * i / sr).toFloat())
                    lpState += (pink - lpState) * 0.10f
                    lpState * breeze * 1.15f
                }
            }

            val dry = input[i].toFloat()
            val mixed = dry + toneSample * gainAmp
            val shaped = if (warmSaturation) {
                (tanh((mixed / 32768.0) * 1.08) / tanh(1.08) * 32767.0).toFloat()
            } else {
                mixed
            }
            shaped.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return WavPcmData(sr, out)
    }
}
