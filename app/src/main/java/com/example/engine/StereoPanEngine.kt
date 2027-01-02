package com.example.engine

import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class SpeakerPanTarget(
    val speaker: String,
    /** -1.0f = Full Left, 0.0f = Center, +1.0f = Full Right */
    val pan: Float,
    val proportion: Float,
)

data class StereoPanResult(
    val file: File,
    val sampleRate: Int,
    val durationMs: Long,
    val speakerCount: Int,
    val roomWidth: Float,
)

/**
 * Pure-Kotlin offline stereo panning and spatial width engine.
 * Converts mono WAV narration/drama masters into 16-bit 2-channel stereo WAV
 * using equal-power panning (cos/sin law) plus subtle Haas/room crossfeed.
 */
object StereoPanEngine {

    /**
     * Extracts speakers and word-weighted proportions from a dialogue script
     * so each segment gets a realistic pan window on the timeline.
     */
    fun extractSpeakers(script: String): List<SpeakerPanTarget> {
        val tagRegex = Regex("^\\[([^\\]]+)]\\s*:\\s*(.+)$")
        val orderedSpeakers = linkedMapOf<String, Int>()
        script.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                val match = tagRegex.find(line)
                if (match != null) {
                    val speaker = match.groupValues[1].trim()
                    val words = match.groupValues[2].split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(1)
                    orderedSpeakers[speaker] = (orderedSpeakers[speaker] ?: 0) + words
                }
            }
        if (orderedSpeakers.isEmpty()) {
            return listOf(SpeakerPanTarget(speaker = "Narrator", pan = 0f, proportion = 1f))
        }
        val total = orderedSpeakers.values.sum().coerceAtLeast(1).toFloat()
        val entries = orderedSpeakers.entries.toList()
        return entries.mapIndexed { idx, (name, count) ->
            val defaultPan = when {
                name.contains("narrator", ignoreCase = true) ||
                    name.contains("কথক") ||
                    name.contains("সূত্রধার") -> 0f
                entries.size == 1 -> 0f
                entries.size == 2 -> if (idx == 0) -0.42f else 0.42f
                else -> {
                    val spread = -0.65f + (1.30f * idx / (entries.size - 1).coerceAtLeast(1))
                    spread.coerceIn(-0.85f, 0.85f)
                }
            }
            SpeakerPanTarget(
                speaker = name,
                pan = defaultPan,
                proportion = count / total,
            )
        }
    }

    /**
     * Builds per-turn timeline spans from the script (word-weighted), falling back to
     * a single Narrator span for single-voice studio audio.
     */
    private fun buildTurnSegments(
        script: String,
        speakerPans: Map<String, Float>,
        totalSamples: Int,
    ): List<Triple<Int, Int, Float>> {
        val tagRegex = Regex("^\\[([^\\]]+)]\\s*:\\s*(.+)$")
        val turns = mutableListOf<Pair<String, Int>>()
        script.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                val match = tagRegex.find(line)
                if (match != null) {
                    val speaker = match.groupValues[1].trim()
                    val words = match.groupValues[2].split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(2)
                    turns += speaker to words
                }
            }
        if (turns.isEmpty()) {
            val pan = speakerPans.values.firstOrNull() ?: 0f
            return listOf(Triple(0, totalSamples, pan.coerceIn(-1f, 1f)))
        }
        val totalWords = turns.sumOf { it.second }.coerceAtLeast(1).toFloat()
        val spans = mutableListOf<Triple<Int, Int, Float>>()
        var cursor = 0
        turns.forEachIndexed { i, (speaker, words) ->
            val end = if (i == turns.lastIndex) {
                totalSamples
            } else {
                (cursor + ((words / totalWords) * totalSamples).roundToInt()).coerceIn(cursor, totalSamples)
            }
            val pan = (speakerPans[speaker] ?: 0f).coerceIn(-1f, 1f)
            spans += Triple(cursor, end, pan)
            cursor = end
        }
        return spans
    }

    fun renderStereoPannedWav(
        inputWav: File,
        outputWav: File,
        script: String,
        speakerPans: Map<String, Float>,
        roomWidth: Float = 0.25f,
    ): StereoPanResult {
        val pcm = WavAudioProcessor.readWav(inputWav)
        val samples = pcm.samples
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        if (samples.isEmpty()) error("Audio file has no samples.")

        val left = ShortArray(samples.size)
        val right = ShortArray(samples.size)
        val spans = buildTurnSegments(script, speakerPans, samples.size)

        // Smooth pan transitions over ~28ms so moving between speakers never clicks.
        val smoothSamples = ((sr * 28) / 1000).coerceAtLeast(16)
        val haasDelay = ((sr * 0.00045f) * roomWidth.coerceIn(0f, 1f)).roundToInt().coerceIn(0, 64)
        val crossfeed = 0.14f * roomWidth.coerceIn(0f, 1f)

        val panPerSample = FloatArray(samples.size)
        for ((start, end, pan) in spans) {
            for (i in start until end) {
                panPerSample[i] = pan
            }
        }

        // Running one-pole smoothing over pan automation curve
        var currentPan = panPerSample[0]
        val alpha = (1f / smoothSamples).coerceIn(0.001f, 0.2f)

        for (i in samples.indices) {
            currentPan += (panPerSample[i] - currentPan) * alpha
            val angle = ((currentPan + 1f) * 0.25f * PI).toFloat()
            val gainL = cos(angle)
            val gainR = sin(angle)

            val dry = samples[i].toFloat()
            val delayed = if (haasDelay > 0 && i >= haasDelay) samples[i - haasDelay].toFloat() else 0f

            // Equal-power pan + subtle delayed room crossfeed for headphone spatial depth
            val outL = dry * gainL + delayed * gainR * crossfeed
            val outR = dry * gainR + delayed * gainL * crossfeed

            left[i] = outL.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            right[i] = outR.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        writeStereoWav(outputWav, sr, left, right)
        val durationMs = (samples.size.toLong() * 1000L) / sr
        return StereoPanResult(
            file = outputWav,
            sampleRate = sr,
            durationMs = durationMs,
            speakerCount = speakerPans.size.coerceAtLeast(1),
            roomWidth = roomWidth.coerceIn(0f, 1f),
        )
    }

    private fun writeStereoWav(file: File, sampleRate: Int, left: ShortArray, right: ShortArray) {
        file.parentFile?.mkdirs()
        val frameCount = minOf(left.size, right.size)
        val numChannels = 2
        val bitsPerSample = 16
        val byteRate = sampleRate * numChannels * (bitsPerSample / 8)
        val blockAlign = numChannels * (bitsPerSample / 8)
        val dataSize = frameCount * blockAlign

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(numChannels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcmBuffer = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frameCount) {
            pcmBuffer.putShort(left[i])
            pcmBuffer.putShort(right[i])
        }

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBuffer.array())
        }
    }
}
