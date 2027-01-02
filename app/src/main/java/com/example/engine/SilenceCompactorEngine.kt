package com.example.engine

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

data class SilenceCompactionReport(
    val pcm: WavPcmData,
    val gapsTightened: Int,
    val savedMs: Long,
    val originalDurationMs: Long,
    val newDurationMs: Long,
)

/**
 * Pure-Kotlin offline PCM silence & dead-air gap compactor.
 * Detects sustained low-energy runs exceeding [maxGapMs] and compresses them
 * down to [targetGapMs] with a tiny linear crossfade to prevent clicks.
 */
object SilenceCompactorEngine {

    fun compact(
        pcm: WavPcmData,
        thresholdDb: Float = -38f,
        maxGapMs: Int = 900,
        targetGapMs: Int = 340,
    ): SilenceCompactionReport {
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val origMs = pcm.durationMs
        if (pcm.samples.size < sr / 2) {
            return SilenceCompactionReport(pcm, 0, 0L, origMs, origMs)
        }

        val thresholdLinear = (10.0.pow(thresholdDb.toDouble() / 20.0) * 32767.0).roundToInt().coerceAtLeast(30)
        val windowSamples = ((sr * 20) / 1000).coerceAtLeast(64)
        val maxGapSamples = ((sr.toLong() * maxGapMs.coerceIn(300, 4000)) / 1000L).toInt()
        val targetGapSamples = ((sr.toLong() * targetGapMs.coerceIn(120, 1200)) / 1000L).toInt()
            .coerceAtMost(maxGapSamples)
        val halfKeep = targetGapSamples / 2
        val fadeSamples = ((sr * 12) / 1000).coerceIn(16, halfKeep.coerceAtLeast(16))

        val n = pcm.samples.size
        val outList = ArrayList<Short>(n)
        var gapsTightened = 0
        var i = 0

        while (i < n) {
            // Check peak amplitude in current window
            val winEnd = (i + windowSamples).coerceAtMost(n)
            var peak = 0
            for (j in i until winEnd) {
                val a = abs(pcm.samples[j].toInt())
                if (a > peak) peak = a
            }

            if (peak > thresholdLinear) {
                for (j in i until winEnd) outList.add(pcm.samples[j])
                i = winEnd
                continue
            }

            // Measure full silent run
            var runEnd = winEnd
            while (runEnd < n) {
                val nextEnd = (runEnd + windowSamples).coerceAtMost(n)
                var wPeak = 0
                for (j in runEnd until nextEnd) {
                    val a = abs(pcm.samples[j].toInt())
                    if (a > wPeak) wPeak = a
                }
                if (wPeak > thresholdLinear) break
                runEnd = nextEnd
            }

            val runLen = runEnd - i
            // Do not crush leading/trailing silence aggressively; focus on internal dead-air gaps
            val isEdge = i == 0 || runEnd >= n
            if (!isEdge && runLen > maxGapSamples) {
                gapsTightened++
                val leadEnd = (i + halfKeep).coerceAtMost(runEnd)
                val trailStart = (runEnd - halfKeep).coerceAtLeast(leadEnd)
                for (j in i until leadEnd) {
                    val idxFromEnd = leadEnd - j
                    val s = if (idxFromEnd <= fadeSamples) {
                        val g = idxFromEnd.toFloat() / fadeSamples.toFloat()
                        (pcm.samples[j] * g).roundToInt().toShort()
                    } else {
                        pcm.samples[j]
                    }
                    outList.add(s)
                }
                for (j in trailStart until runEnd) {
                    val idxFromStart = j - trailStart
                    val s = if (idxFromStart < fadeSamples) {
                        val g = idxFromStart.toFloat() / fadeSamples.toFloat()
                        (pcm.samples[j] * g).roundToInt().toShort()
                    } else {
                        pcm.samples[j]
                    }
                    outList.add(s)
                }
            } else {
                for (j in i until runEnd) outList.add(pcm.samples[j])
            }
            i = runEnd
        }

        val resultSamples = ShortArray(outList.size) { outList[it] }
        val resultPcm = WavPcmData(sr, resultSamples)
        val newMs = resultPcm.durationMs
        val savedMs = (origMs - newMs).coerceAtLeast(0L)
        return SilenceCompactionReport(
            pcm = resultPcm,
            gapsTightened = gapsTightened,
            savedMs = savedMs,
            originalDurationMs = origMs,
            newDurationMs = newMs,
        )
    }
}
