package com.example.engine

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

enum class ComplianceStatus { PASS, WARN, FAIL }

data class PlatformCompliance(
    val platform: String,
    val targetLabel: String,
    val status: ComplianceStatus,
    val note: String,
)

data class BroadcastLoudnessReport(
    val integratedLufs: Float,
    val rmsDbfs: Float,
    val peakDbfs: Float,
    val crestFactorDb: Float,
    val dcOffsetPercent: Float,
    val clippedSamples: Int,
    val durationMs: Long,
    val sampleRate: Int,
    val checks: List<PlatformCompliance>,
    val advice: String,
)

/**
 * Pure-Kotlin broadcast loudness & ACX audit analyzer.
 * Computes gated K-weighted-approximated LUFS, RMS, peak dBFS, crest factor,
 * DC offset, and digital clipping count with platform compliance badges.
 */
object BroadcastLoudnessAnalyzer {

    fun analyze(pcm: WavPcmData): BroadcastLoudnessReport {
        val samples = pcm.samples
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        if (samples.isEmpty()) {
            return BroadcastLoudnessReport(
                integratedLufs = -70f,
                rmsDbfs = -70f,
                peakDbfs = -70f,
                crestFactorDb = 0f,
                dcOffsetPercent = 0f,
                clippedSamples = 0,
                durationMs = 0L,
                sampleRate = sr,
                checks = emptyList(),
                advice = "Render audio first to inspect broadcast loudness.",
            )
        }

        var sum = 0.0
        var sumSq = 0.0
        var peakInt = 0
        var clipped = 0
        val scale = 1.0 / 32768.0

        for (s in samples) {
            val v = s.toInt()
            val av = abs(v)
            if (av > peakInt) peakInt = av
            if (av >= 32760) clipped++
            val f = v * scale
            sum += f
            sumSq += f * f
        }

        val count = samples.size.toDouble()
        val mean = sum / count
        val rms = sqrt(max(sumSq / count, 1e-12))
        val peak = max(peakInt * scale, 1e-6)
        val rmsDb = (20.0 * log10(rms)).toFloat().coerceAtLeast(-70f)
        val peakDb = (20.0 * log10(peak)).toFloat().coerceAtLeast(-70f)
        val crestDb = (peakDb - rmsDb).coerceAtLeast(0f)
        val dcPct = (abs(mean) * 100.0).toFloat()

        // Gated loudness estimate using 400ms windows (ITU-R BS.1770-style gating)
        val blockSize = ((sr * 400) / 1000).coerceAtLeast(1024)
        val hop = (blockSize / 2).coerceAtLeast(512)
        val blockPowers = mutableListOf<Double>()
        var pos = 0
        while (pos + blockSize <= samples.size) {
            var bSumSq = 0.0
            for (i in pos until pos + blockSize) {
                val f = samples[i] * scale
                bSumSq += f * f
            }
            val p = bSumSq / blockSize
            if (p > 1e-7) blockPowers += p // above -70 dBFS absolute gate
            pos += hop
        }

        val lufs = if (blockPowers.isEmpty()) {
            (rmsDb - 0.691f).coerceAtLeast(-70f)
        } else {
            val ungatedMean = blockPowers.average()
            val relGate = ungatedMean * 0.1 // -10 dB relative gate
            val gated = blockPowers.filter { it >= relGate }
            val meanPower = if (gated.isNotEmpty()) gated.average() else ungatedMean
            (-0.691 + 10.0 * log10(max(meanPower, 1e-12))).toFloat().coerceAtLeast(-70f)
        }

        fun checkTarget(
            name: String,
            targetLabel: String,
            low: Float,
            high: Float,
            maxPeak: Float,
            value: Float,
            metricName: String,
        ): PlatformCompliance {
            val inRange = value in low..high
            val peakOk = peakDb <= maxPeak
            val near = value in (low - 2.5f)..(high + 2.5f)
            return when {
                inRange && peakOk && clipped == 0 ->
                    PlatformCompliance(name, targetLabel, ComplianceStatus.PASS, "Ready ($metricName %.1f, peak %.1f dB)".format(value, peakDb))
                near && peakDb <= maxPeak + 1.0f ->
                    PlatformCompliance(name, targetLabel, ComplianceStatus.WARN, "Close ($metricName %.1f, peak %.1f dB)".format(value, peakDb))
                else ->
                    PlatformCompliance(name, targetLabel, ComplianceStatus.FAIL, "Off target ($metricName %.1f, peak %.1f dB)".format(value, peakDb))
            }
        }

        val checks = listOf(
            checkTarget("YouTube / Reels", "-14 LUFS · Peak ≤ -1 dB", -16f, -12f, -1.0f, lufs, "LUFS"),
            checkTarget("Spotify Audio", "-14 LUFS · Peak ≤ -1 dB", -16f, -12f, -1.0f, lufs, "LUFS"),
            checkTarget("Podcast (Apple/RSS)", "-16 LUFS · Peak ≤ -1 dB", -18f, -14f, -1.0f, lufs, "LUFS"),
            checkTarget("Audiobook / ACX", "-23 to -18 dB RMS · Peak ≤ -3 dB", -23f, -18f, -3.0f, rmsDb, "RMS"),
        )

        val advice = when {
            clipped > 20 -> "Digital clipping detected ($clipped samples). Apply Limiter or Broadcast Pro mastering."
            lufs < -20f -> "Audio is quite quiet (${"%.1f".format(lufs)} LUFS). Boost loudness using Export Pack or Mastering."
            lufs > -11f -> "Audio is hot (${"%.1f".format(lufs)} LUFS). Ease compression to preserve vocal warmth."
            peakDb > -0.8f -> "Peak headroom is tight (${"%.1f".format(peakDb)} dBFS). Leave at least -1 dB for MP4/AAC encoding."
            else -> "Balanced broadcast dynamics (${"%.1f".format(crestDb)} dB crest factor). Ready for release!"
        }

        return BroadcastLoudnessReport(
            integratedLufs = lufs,
            rmsDbfs = rmsDb,
            peakDbfs = peakDb,
            crestFactorDb = crestDb,
            dcOffsetPercent = dcPct,
            clippedSamples = clipped,
            durationMs = (samples.size.toLong() * 1000L) / sr,
            sampleRate = sr,
            checks = checks,
            advice = advice,
        )
    }
}
