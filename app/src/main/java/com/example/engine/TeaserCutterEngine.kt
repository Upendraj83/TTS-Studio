package com.example.engine

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class TeaserHighlight(
    val index: Int,
    val startMs: Long,
    val durationMs: Long,
    val energyScore: Int,
    val label: String,
)

/**
 * Pure-Kotlin auto high-energy highlight detector and teaser/shorts/ringtone clipper.
 */
object TeaserCutterEngine {

    fun detectHighlights(
        pcm: WavPcmData,
        clipDurationSec: Int = 30,
        maxCandidates: Int = 3,
    ): List<TeaserHighlight> {
        val samples = pcm.samples
        if (samples.isEmpty()) return emptyList()
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val totalMs = (samples.size * 1000L) / sr
        val targetMs = (clipDurationSec.coerceIn(5, 90) * 1000L).coerceAtMost(totalMs)
        if (totalMs <= targetMs + 250L) {
            return listOf(
                TeaserHighlight(
                    index = 1,
                    startMs = 0L,
                    durationMs = totalMs,
                    energyScore = 100,
                    label = "Full Clip Highlight",
                ),
            )
        }

        // Compute 250ms RMS energy frames
        val frameSize = (sr / 4).coerceAtLeast(256)
        val frameCount = (samples.size + frameSize - 1) / frameSize
        val frameRms = FloatArray(frameCount)
        val frameActive = FloatArray(frameCount)
        for (f in 0 until frameCount) {
            val start = f * frameSize
            val end = min(samples.size, start + frameSize)
            var sumSq = 0.0
            var active = 0
            for (i in start until end) {
                val v = samples[i] / 32768.0
                sumSq += v * v
                if (abs(v) > 0.04) active++
            }
            val n = (end - start).coerceAtLeast(1)
            frameRms[f] = sqrt(sumSq / n).toFloat()
            frameActive[f] = active.toFloat() / n
        }

        val winFrames = ((targetMs / 250L).toInt()).coerceIn(1, frameCount)
        val scored = mutableListOf<Pair<Int, Float>>()
        var maxScore = 1e-6f
        val step = 2 // 500ms sliding step
        var f = 0
        while (f + winFrames <= frameCount) {
            var sumE = 0f
            var sumAct = 0f
            var peaks = 0f
            for (k in f until f + winFrames) {
                sumE += frameRms[k]
                sumAct += frameActive[k]
                if (k > f) peaks += abs(frameRms[k] - frameRms[k - 1])
            }
            // Favor loud, speech-dense, dynamically expressive segments
            val score = (sumE / winFrames) * 0.55f + (sumAct / winFrames) * 0.25f + (peaks / winFrames) * 0.20f
            if (score > maxScore) maxScore = score
            scored.add(f to score)
            f += step
        }

        val sorted = scored.sortedByDescending { it.second }
        val chosen = mutableListOf<Pair<Int, Float>>()
        val minGapFrames = (winFrames * 0.55f).roundToInt().coerceAtLeast(4)
        for (cand in sorted) {
            if (chosen.size >= maxCandidates) break
            if (chosen.all { abs(it.first - cand.first) >= minGapFrames }) {
                chosen.add(cand)
            }
        }
        val names = listOf("Peak Hook", "Dynamic Moment", "Alternate Cut")
        return chosen.mapIndexed { idx, (startFrame, rawScore) ->
            val startMs = (startFrame * 250L).coerceIn(0L, (totalMs - targetMs).coerceAtLeast(0L))
            val normScore = ((rawScore / maxScore) * 100f).roundToInt().coerceIn(45, 100)
            TeaserHighlight(
                index = idx + 1,
                startMs = startMs,
                durationMs = targetMs,
                energyScore = normScore,
                label = names.getOrElse(idx) { "Highlight ${idx + 1}" },
            )
        }
    }

    fun sliceWithFades(
        pcm: WavPcmData,
        startMs: Long,
        durationMs: Long,
        fadeMs: Long = 220L,
    ): WavPcmData {
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val startIdx = ((startMs.coerceAtLeast(0L) * sr) / 1000L).toInt().coerceIn(0, pcm.samples.size)
        val count = ((durationMs.coerceAtLeast(500L) * sr) / 1000L).toInt()
            .coerceIn(0, (pcm.samples.size - startIdx).coerceAtLeast(0))
        if (count == 0) return pcm
        val fadeSamples = ((fadeMs.coerceIn(20L, 1500L) * sr) / 1000L).toInt().coerceAtMost(count / 3)
        val out = ShortArray(count) { i ->
            var env = 1f
            if (fadeSamples > 0) {
                if (i < fadeSamples) {
                    env = i.toFloat() / fadeSamples
                } else if (i >= count - fadeSamples) {
                    env = (count - 1 - i).toFloat() / fadeSamples
                }
            }
            (pcm.samples[startIdx + i] * env).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return WavPcmData(sr, out)
    }

    fun formatTimestamp(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        return "%d:%02d".format(min, sec)
    }
}
