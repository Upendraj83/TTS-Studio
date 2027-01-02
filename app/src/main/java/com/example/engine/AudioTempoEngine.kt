package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

/**
 * Pure-Kotlin offline pitch-preserving time-stretch (WSOLA-lite) engine.
 * Adjusts audio playback tempo between 0.75x (slower dramatic mood) and 1.45x
 * (brisk Reels/Shorts pacing) without shifting vocal pitch.
 */
object AudioTempoEngine {

    fun adjustTempo(pcm: WavPcmData, speedFactor: Float): WavPcmData {
        val factor = speedFactor.coerceIn(0.75f, 1.45f)
        if (pcm.samples.isEmpty() || abs(factor - 1f) < 0.02f) return pcm

        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val input = pcm.samples
        val winSize = ((sr * 42) / 1000).coerceIn(512, 2048).let { it - (it % 2) }
        val halfWin = winSize / 2
        val searchRadius = ((sr * 12) / 1000).coerceIn(64, 512)

        if (input.size <= winSize * 2) return pcm

        val hann = FloatArray(winSize) { i ->
            (0.5 - 0.5 * cos(2.0 * PI * i / (winSize - 1))).toFloat()
        }

        val outLen = ((input.size.toDouble() / factor) + winSize).roundToInt().coerceAtLeast(winSize)
        val acc = FloatArray(outLen)
        val norm = FloatArray(outLen)

        var outPos = 0
        var inPos = 0.0

        while (outPos + winSize < outLen && inPos.roundToInt() + winSize < input.size) {
            val nominalIn = inPos.roundToInt()
            val bestIn = if (outPos == 0) {
                nominalIn
            } else {
                findBestOffset(
                    input = input,
                    acc = acc,
                    outPos = outPos,
                    nominalIn = nominalIn,
                    searchRadius = searchRadius,
                    compareLen = halfWin / 2,
                )
            }

            for (i in 0 until winSize) {
                val w = hann[i]
                acc[outPos + i] += input[bestIn + i] * w
                norm[outPos + i] += w
            }

            outPos += halfWin
            inPos += halfWin * factor
        }

        val finalLen = (outPos + halfWin).coerceAtMost(outLen)
        val out = ShortArray(finalLen) { i ->
            val denom = norm[i]
            val v = if (denom > 1e-4f) acc[i] / denom else acc[i]
            v.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return WavPcmData(sr, out)
    }

    private fun findBestOffset(
        input: ShortArray,
        acc: FloatArray,
        outPos: Int,
        nominalIn: Int,
        searchRadius: Int,
        compareLen: Int,
    ): Int {
        val minStart = (nominalIn - searchRadius).coerceAtLeast(0)
        val maxStart = (nominalIn + searchRadius).coerceAtMost(input.size - compareLen - 1)
        if (maxStart <= minStart) return nominalIn.coerceIn(0, input.size - compareLen - 1)

        var bestPos = nominalIn.coerceIn(minStart, maxStart)
        var bestScore = -1.0
        var cand = minStart
        val step = 4
        while (cand <= maxStart) {
            var num = 0.0
            var dA = 0.0
            var dB = 0.0
            var j = 0
            while (j < compareLen) {
                val a = acc[outPos + j].toDouble()
                val b = input[cand + j].toDouble()
                num += a * b
                dA += a * a
                dB += b * b
                j += 2
            }
            val denom = kotlin.math.sqrt(dA * dB)
            val score = if (denom > 1e-6) num / denom else 0.0
            if (score > bestScore) {
                bestScore = score
                bestPos = cand
            }
            cand += step
        }
        return bestPos
    }
}
