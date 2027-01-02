package com.example.engine

import kotlin.math.roundToInt

enum class PaceBucket(val label: String) {
    SLOW("Slow"),
    IDEAL("Ideal"),
    FAST("Fast"),
}

data class LinePaceMetric(
    val index: Int,
    val speaker: String,
    val snippet: String,
    val wordCount: Int,
    val estimatedWpm: Int,
    val estimatedDurationSec: Float,
    val pauseAfterMs: Int,
    val bucket: PaceBucket,
)

data class SpeakerPaceSummary(
    val speaker: String,
    val turnCount: Int,
    val totalWords: Int,
    val averageWpm: Int,
    val bucket: PaceBucket,
)

data class SpeakingPaceReport(
    val lineMetrics: List<LinePaceMetric>,
    val speakerSummaries: List<SpeakerPaceSummary>,
    val averageWpm: Int,
    val totalDurationSec: Float,
    val totalPauseSec: Float,
    val fastCount: Int,
    val slowCount: Int,
)

/**
 * Estimates speaking pace (WPM), pause density, and pacing balance across
 * Single Studio narration paragraphs or multi-speaker Dialogue Lab turns.
 */
object SpeakingPaceAnalyzer {

    private const val BASE_WPM = 138f
    private val whitespaceRegex = Regex("\\s+")
    private val pauseTagRegex = Regex("\\[pause=(\\d+)]", RegexOption.IGNORE_CASE)
    private val anyTagRegex = Regex("\\[[^]]+]")

    fun analyzeSingle(scriptText: String, ratePercent: Int): SpeakingPaceReport {
        val rateMult = (1f + ratePercent / 100f).coerceIn(0.5f, 1.9f)
        val rawBlocks = scriptText
            .split(Regex("\\r?\\n+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val metrics = mutableListOf<LinePaceMetric>()
        var totalDur = 0f
        var totalPause = 0f

        rawBlocks.forEachIndexed { idx, block ->
            val pauseMs = pauseTagRegex.findAll(block)
                .sumOf { it.groupValues[1].toIntOrNull() ?: 0 }
                .coerceAtLeast(if (idx < rawBlocks.lastIndex) 350 else 0)
            val clean = block.replace(anyTagRegex, " ").trim()
            val words = countWords(clean)
            if (words == 0) return@forEachIndexed
            val punctuationWeight = clean.count { it == ',' || it == ';' || it == '।' || it == '.' || it == '?' || it == '!' }
            val effectiveWpm = ((BASE_WPM * rateMult) - (punctuationWeight * 1.4f)).roundToInt().coerceIn(70, 240)
            val durSec = (words * 60f) / effectiveWpm.coerceAtLeast(1)
            val pauseSec = pauseMs / 1000f
            totalDur += durSec + pauseSec
            totalPause += pauseSec
            metrics.add(
                LinePaceMetric(
                    index = metrics.size + 1,
                    speaker = "Narrator",
                    snippet = clean.take(56),
                    wordCount = words,
                    estimatedWpm = effectiveWpm,
                    estimatedDurationSec = durSec,
                    pauseAfterMs = pauseMs,
                    bucket = classify(effectiveWpm),
                ),
            )
        }

        val avgWpm = if (metrics.isNotEmpty()) metrics.map { it.estimatedWpm }.average().roundToInt() else 0
        val summaries = if (metrics.isNotEmpty()) {
            listOf(
                SpeakerPaceSummary(
                    speaker = "Narrator",
                    turnCount = metrics.size,
                    totalWords = metrics.sumOf { it.wordCount },
                    averageWpm = avgWpm,
                    bucket = classify(avgWpm),
                ),
            )
        } else emptyList()

        return SpeakingPaceReport(
            lineMetrics = metrics,
            speakerSummaries = summaries,
            averageWpm = avgWpm,
            totalDurationSec = totalDur,
            totalPauseSec = totalPause,
            fastCount = metrics.count { it.bucket == PaceBucket.FAST },
            slowCount = metrics.count { it.bucket == PaceBucket.SLOW },
        )
    }

    fun analyzeDialogue(lines: List<DialogueLine>): SpeakingPaceReport {
        val metrics = mutableListOf<LinePaceMetric>()
        var totalDur = 0f
        var totalPause = 0f

        lines.forEach { line ->
            val rateMult = (1f + line.ratePercent / 100f).coerceIn(0.5f, 1.9f)
            val clean = line.text.replace(anyTagRegex, " ").trim()
            val words = countWords(clean)
            if (words == 0) return@forEach
            val punctuationWeight = clean.count { it == ',' || it == ';' || it == '।' || it == '.' || it == '?' || it == '!' }
            val effectiveWpm = ((BASE_WPM * rateMult) - (punctuationWeight * 1.2f)).roundToInt().coerceIn(70, 240)
            val durSec = (words * 60f) / effectiveWpm.coerceAtLeast(1)
            val pauseSec = line.pauseAfterMs / 1000f
            totalDur += durSec + pauseSec
            totalPause += pauseSec
            metrics.add(
                LinePaceMetric(
                    index = metrics.size + 1,
                    speaker = line.speaker.ifBlank { "Speaker" },
                    snippet = clean.take(56),
                    wordCount = words,
                    estimatedWpm = effectiveWpm,
                    estimatedDurationSec = durSec,
                    pauseAfterMs = line.pauseAfterMs,
                    bucket = classify(effectiveWpm),
                ),
            )
        }

        val summaries = metrics.groupBy { it.speaker }.map { (speaker, list) ->
            val avg = list.map { it.estimatedWpm }.average().roundToInt()
            SpeakerPaceSummary(
                speaker = speaker,
                turnCount = list.size,
                totalWords = list.sumOf { it.wordCount },
                averageWpm = avg,
                bucket = classify(avg),
            )
        }

        val avgWpm = if (metrics.isNotEmpty()) metrics.map { it.estimatedWpm }.average().roundToInt() else 0
        return SpeakingPaceReport(
            lineMetrics = metrics,
            speakerSummaries = summaries,
            averageWpm = avgWpm,
            totalDurationSec = totalDur,
            totalPauseSec = totalPause,
            fastCount = metrics.count { it.bucket == PaceBucket.FAST },
            slowCount = metrics.count { it.bucket == PaceBucket.SLOW },
        )
    }

    private fun countWords(text: String): Int =
        text.split(whitespaceRegex).count { it.isNotBlank() }

    private fun classify(wpm: Int): PaceBucket = when {
        wpm < 118 -> PaceBucket.SLOW
        wpm > 164 -> PaceBucket.FAST
        else -> PaceBucket.IDEAL
    }
}
