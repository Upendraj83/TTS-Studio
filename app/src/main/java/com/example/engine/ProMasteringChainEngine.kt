package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tanh

/**
 * Pure-Kotlin offline broadcast DSP mastering chain:
 * Noise Gate -> De-Esser (sibilance control) -> Soft-Knee Compressor -> Makeup Gain & Peak Limiter.
 */
enum class ProMasteringChainPreset(
    val id: String,
    val label: String,
    val shortHint: String,
) {
    VOICE_CLEAN("voice_clean", "Clean Voice", "Gate + light de-ess + gentle leveling"),
    PODCAST_WARM("podcast_warm", "Podcast Warm", "Warm glue compression & smooth sibilance"),
    BROADCAST_CRISP("broadcast_crisp", "Broadcast Pro", "Punchy radio-grade loudness & limiter"),
}

data class ProMasteringReport(
    val preset: ProMasteringChainPreset,
    val gatedSamplesPercent: Int,
    val deEssEvents: Int,
    val gainReductionDb: Float,
)

object ProMasteringChainEngine {

    fun process(
        pcm: WavPcmData,
        preset: ProMasteringChainPreset,
    ): Pair<WavPcmData, ProMasteringReport> {
        if (pcm.samples.isEmpty()) {
            return pcm to ProMasteringReport(preset, 0, 0, 0f)
        }
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val n = pcm.samples.size
        val buf = FloatArray(n) { pcm.samples[it] / 32768f }

        // Preset parameters
        val gateThreshold = when (preset) {
            ProMasteringChainPreset.VOICE_CLEAN -> 0.008f
            ProMasteringChainPreset.PODCAST_WARM -> 0.011f
            ProMasteringChainPreset.BROADCAST_CRISP -> 0.014f
        }
        val deEssThreshold = when (preset) {
            ProMasteringChainPreset.VOICE_CLEAN -> 0.14f
            ProMasteringChainPreset.PODCAST_WARM -> 0.11f
            ProMasteringChainPreset.BROADCAST_CRISP -> 0.09f
        }
        val deEssStrength = when (preset) {
            ProMasteringChainPreset.VOICE_CLEAN -> 0.42f
            ProMasteringChainPreset.PODCAST_WARM -> 0.55f
            ProMasteringChainPreset.BROADCAST_CRISP -> 0.62f
        }
        val compThresholdDb = when (preset) {
            ProMasteringChainPreset.VOICE_CLEAN -> -18f
            ProMasteringChainPreset.PODCAST_WARM -> -21f
            ProMasteringChainPreset.BROADCAST_CRISP -> -24f
        }
        val compRatio = when (preset) {
            ProMasteringChainPreset.VOICE_CLEAN -> 2.4f
            ProMasteringChainPreset.PODCAST_WARM -> 3.4f
            ProMasteringChainPreset.BROADCAST_CRISP -> 4.6f
        }
        val makeupGainDb = when (preset) {
            ProMasteringChainPreset.VOICE_CLEAN -> 2.0f
            ProMasteringChainPreset.PODCAST_WARM -> 4.0f
            ProMasteringChainPreset.BROADCAST_CRISP -> 6.0f
        }

        // 1. Soft Noise Gate (fast attack, smooth release so word tails never chop)
        val gateAttack = exp(-1.0 / (0.004 * sr)).toFloat()
        val gateRelease = exp(-1.0 / (0.085 * sr)).toFloat()
        var gateEnv = 0f
        var gatedCount = 0
        for (i in 0 until n) {
            val a = abs(buf[i])
            gateEnv = if (a > gateEnv) gateAttack * gateEnv + (1f - gateAttack) * a
            else gateRelease * gateEnv + (1f - gateRelease) * a
            if (gateEnv < gateThreshold) {
                val ratio = (gateEnv / gateThreshold).coerceIn(0f, 1f)
                buf[i] *= (0.12f + 0.88f * ratio * ratio)
                gatedCount++
            }
        }

        // 2. Dynamic De-Esser (targets 4.5–9 kHz sibilance energy via simple 1-pole HP detector)
        val hpRc = 1f / (2f * PI.toFloat() * 4800f)
        val dt = 1f / sr
        val hpAlpha = hpRc / (hpRc + dt)
        var prevIn = 0f
        var prevHp = 0f
        var sibEnv = 0f
        var deEssEvents = 0
        val sibSmooth = exp(-1.0 / (0.005 * sr)).toFloat()
        for (i in 0 until n) {
            val x = buf[i]
            val hp = hpAlpha * (prevHp + x - prevIn)
            prevIn = x
            prevHp = hp
            val absHp = abs(hp)
            sibEnv = sibSmooth * sibEnv + (1f - sibSmooth) * absHp
            if (sibEnv > deEssThreshold) {
                val excess = ((sibEnv - deEssThreshold) / (deEssThreshold + 0.25f)).coerceIn(0f, 1f)
                val atten = (1f - excess * deEssStrength).coerceIn(0.35f, 1f)
                buf[i] = (x - hp) + hp * atten
                deEssEvents++
            }
        }

        // 3. Soft-Knee Smart Compressor
        val compAttack = exp(-1.0 / (0.008 * sr)).toFloat()
        val compRelease = exp(-1.0 / (0.110 * sr)).toFloat()
        val kneeWidth = 6f
        val makeupLin = 10f.pow(makeupGainDb / 20f)
        var compEnv = 0f
        var maxGrDb = 0f
        for (i in 0 until n) {
            val absX = abs(buf[i])
            compEnv = if (absX > compEnv) compAttack * compEnv + (1f - compAttack) * absX
            else compRelease * compEnv + (1f - compRelease) * absX

            val envDb = if (compEnv > 1e-6f) 20f * log10(compEnv) else -96f
            val over = envDb - compThresholdDb
            val grDb = when {
                2f * over < -kneeWidth -> 0f
                2f * abs(over) <= kneeWidth -> {
                    val t = over + kneeWidth / 2f
                    ((1f / compRatio - 1f) * t * t) / (2f * kneeWidth)
                }
                else -> (1f / compRatio - 1f) * over
            }
            if (-grDb > maxGrDb) maxGrDb = -grDb
            val gainLin = 10f.pow(grDb / 20f) * makeupLin
            buf[i] = buf[i] * gainLin
        }

        // 4. Warm soft-knee peak safety limiter (-0.5 dBFS ceiling)
        val out = ShortArray(n) { i ->
            val limited = tanh((buf[i] * 0.96f).toDouble()).toFloat() * 0.94f
            (limited.coerceIn(-1f, 1f) * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
        }

        val gatedPct = ((gatedCount * 100f) / max(1, n)).roundToInt().coerceIn(0, 100)
        val report = ProMasteringReport(
            preset = preset,
            gatedSamplesPercent = gatedPct,
            deEssEvents = min(deEssEvents, 9999),
            gainReductionDb = maxGrDb.coerceIn(0f, 24f),
        )
        return WavPcmData(sampleRate = sr, samples = out) to report
    }
}
