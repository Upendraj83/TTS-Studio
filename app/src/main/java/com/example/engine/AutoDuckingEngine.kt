package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

enum class BuiltInDuckBed(
    val label: String,
    val description: String,
) {
    WARM_LOFI_PAD("Warm Lo-fi Pad", "Soft drifting chord pad for stories & essays"),
    CINEMATIC_PULSE("Cinematic Pulse", "Gentle rhythmic pulse for thrillers & trailers"),
    NEWSROOM_BED("Newsroom Bed", "Clean minimal pulse for updates & explainers"),
    CALM_DRONE("Calm Drone", "Deep meditative harmonic drone for documentaries"),
}

data class AutoDuckingConfig(
    val baseBgmLevelPercent: Int = 28,
    val duckDepthDb: Float = 12f,
    val thresholdDb: Float = -34f,
    val attackMs: Int = 60,
    val releaseMs: Int = 380,
)

data class AutoDuckingResult(
    val pcm: WavPcmData,
    val duckedPercentOfTimeline: Int,
    val avgReductionDb: Float,
)

/**
 * Pure-Kotlin offline envelope-following Sidechain Auto-Ducking BGM Engine.
 * Smoothly pulls background music down during active speech and restores it
 * gently during pauses using configurable threshold, depth, attack and release.
 */
object AutoDuckingEngine {

    fun applyDucking(
        voicePcm: WavPcmData,
        bgmPcm: WavPcmData?,
        builtInBed: BuiltInDuckBed,
        config: AutoDuckingConfig,
    ): AutoDuckingResult {
        val voice = voicePcm.samples
        if (voice.isEmpty()) return AutoDuckingResult(voicePcm, 0, 0f)
        val sr = voicePcm.sampleRate.coerceAtLeast(8000)

        val bgmSource: ShortArray = if (bgmPcm != null && bgmPcm.samples.isNotEmpty()) {
            val resampled = if (bgmPcm.sampleRate != sr) {
                WavAudioProcessor.resample(bgmPcm, sr)
            } else {
                bgmPcm
            }
            resampled.samples
        } else {
            generateBedSamples(voice.size, sr, builtInBed)
        }

        val baseGain = (config.baseBgmLevelPercent.coerceIn(5, 85)) / 100f
        val duckGainMin = 10f.pow(-config.duckDepthDb.coerceIn(2f, 24f) / 20f)
        val thresholdLinear = 10f.pow(config.thresholdDb.coerceIn(-55f, -15f) / 20f)

        val envAttack = exp(-1.0 / (sr * 0.012)).toFloat()
        val envRelease = exp(-1.0 / (sr * 0.090)).toFloat()
        val gainAttack = exp(-1.0 / (sr * (config.attackMs.coerceIn(10, 400) / 1000.0))).toFloat()
        val gainRelease = exp(-1.0 / (sr * (config.releaseMs.coerceIn(80, 1800) / 1000.0))).toFloat()

        var speechEnv = 0f
        var currentDuckGain = 1f
        var duckedCount = 0L
        var reductionDbSum = 0.0

        val fadeLen = (sr * 0.6f).roundToInt().coerceAtLeast(1).coerceAtMost(voice.size / 4)

        val out = ShortArray(voice.size) { i ->
            val v = voice[i] / 32768f
            val absV = abs(v)
            speechEnv = if (absV > speechEnv) {
                envAttack * speechEnv + (1f - envAttack) * absV
            } else {
                envRelease * speechEnv + (1f - envRelease) * absV
            }

            val isSpeaking = speechEnv > thresholdLinear
            val targetDuck = if (isSpeaking) duckGainMin else 1f
            currentDuckGain = if (targetDuck < currentDuckGain) {
                gainAttack * currentDuckGain + (1f - gainAttack) * targetDuck
            } else {
                gainRelease * currentDuckGain + (1f - gainRelease) * targetDuck
            }

            if (currentDuckGain < 0.88f) duckedCount++
            if (currentDuckGain > 0.001f) {
                reductionDbSum += (-20.0 * log10(currentDuckGain.toDouble())).coerceAtLeast(0.0)
            }

            val musicSample = bgmSource[i % bgmSource.size] / 32768f
            val edgeFade = when {
                i < fadeLen -> i.toFloat() / fadeLen
                i >= voice.size - fadeLen -> (voice.size - 1 - i).toFloat() / fadeLen
                else -> 1f
            }

            val mixed = v + musicSample * baseGain * currentDuckGain * edgeFade
            val limited = tanh((mixed * 1.04).toDouble()).toFloat() / tanh(1.04).toFloat()
            (limited * 32767f).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }

        val duckedPct = ((duckedCount * 100L) / voice.size.coerceAtLeast(1)).toInt().coerceIn(0, 100)
        val avgReduction = (reductionDbSum / voice.size.coerceAtLeast(1)).toFloat()
        return AutoDuckingResult(
            pcm = WavPcmData(sr, out),
            duckedPercentOfTimeline = duckedPct,
            avgReductionDb = avgReduction,
        )
    }

    private fun generateBedSamples(length: Int, sr: Int, bed: BuiltInDuckBed): ShortArray {
        return ShortArray(length) { i ->
            val t = i.toDouble() / sr.toDouble()
            val sample = when (bed) {
                BuiltInDuckBed.WARM_LOFI_PAD -> {
                    val lfo = 0.72 + 0.28 * sin(2.0 * PI * 0.14 * t)
                    (sin(2.0 * PI * 130.81 * t) * 0.42 +
                        sin(2.0 * PI * 196.00 * t) * 0.28 +
                        sin(2.0 * PI * 246.94 * t) * 0.22 +
                        sin(2.0 * PI * 329.63 * t) * 0.12) * lfo * 0.55
                }
                BuiltInDuckBed.CINEMATIC_PULSE -> {
                    val pulseEnv = 0.45 + 0.55 * abs(sin(PI * 1.15 * t)).pow(3.0)
                    (sin(2.0 * PI * 73.42 * t) * 0.55 +
                        sin(2.0 * PI * 146.83 * t) * 0.30 +
                        sin(2.0 * PI * 220.00 * t) * 0.15) * pulseEnv * 0.58
                }
                BuiltInDuckBed.NEWSROOM_BED -> {
                    val tick = 0.60 + 0.40 * abs(sin(PI * 2.0 * t)).pow(6.0)
                    (sin(2.0 * PI * 110.00 * t) * 0.38 +
                        sin(2.0 * PI * 164.81 * t) * 0.26 +
                        sin(2.0 * PI * 220.00 * t) * 0.18 +
                        sin(2.0 * PI * 329.63 * t) * 0.08 * tick) * 0.52
                }
                BuiltInDuckBed.CALM_DRONE -> {
                    val breath = 0.78 + 0.22 * sin(2.0 * PI * 0.09 * t)
                    (sin(2.0 * PI * 98.00 * t) * 0.48 +
                        sin(2.0 * PI * 146.83 * t) * 0.32 +
                        sin(2.0 * PI * 293.66 * t) * 0.10) * breath * 0.55
                }
            }
            (sample.coerceIn(-1.0, 1.0) * 32767.0).roundToInt().toShort()
        }
    }
}
