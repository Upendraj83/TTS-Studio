package com.example.engine

import kotlin.math.roundToInt

data class ReadabilityFlag(
    val sentencePreview: String,
    val wordCount: Int,
    val reason: String,
)

data class ReadabilityReport(
    val listenScore: Int,
    val gradeLabel: String,
    val totalWords: Int,
    val sentenceCount: Int,
    val avgWordsPerSentence: Float,
    val complexWordPercent: Int,
    val breathLoadNote: String,
    val flaggedSentences: List<ReadabilityFlag>,
)

/**
 * Offline script readability & ear-friendly listening grade analyzer for Bengali & English scripts.
 */
object ReadabilityAnalyzer {

    private val sentenceSplitRegex = Regex("[।.!?\\n]+")
    private val wordSplitRegex = Regex("\\s+")
    private val tagStripRegex = Regex("\\[[^\\]]*]")

    fun analyze(rawScript: String): ReadabilityReport {
        val cleaned = rawScript.replace(tagStripRegex, " ").trim()
        if (cleaned.isBlank()) {
            return ReadabilityReport(
                listenScore = 0,
                gradeLabel = "No Script",
                totalWords = 0,
                sentenceCount = 0,
                avgWordsPerSentence = 0f,
                complexWordPercent = 0,
                breathLoadNote = "Add script text to calculate listening comfort.",
                flaggedSentences = emptyList(),
            )
        }

        val sentences = cleaned
            .split(sentenceSplitRegex)
            .map { it.substringAfter(":").trim() }
            .filter { it.isNotBlank() }

        val allWords = sentences.flatMap { s ->
            s.split(wordSplitRegex).map { it.trim(',', ';', ':', '"', '\'', '(', ')', '—', '-') }
                .filter { it.isNotBlank() }
        }
        val totalWords = allWords.size
        val sentenceCount = sentences.size.coerceAtLeast(1)
        val avgWords = totalWords.toFloat() / sentenceCount.toFloat()

        // Heuristic for long/complex spoken words in both Bengali (conjunct/long glyph length) & English
        val complexCount = allWords.count { w ->
            val hasBengali = w.any { it in '\u0980'..'\u09FF' }
            if (hasBengali) w.length >= 10 else w.length >= 9
        }
        val complexPct = if (totalWords > 0) ((complexCount * 100f) / totalWords).roundToInt() else 0

        val flagged = mutableListOf<ReadabilityFlag>()
        for (s in sentences) {
            val words = s.split(wordSplitRegex).filter { it.isNotBlank() }
            val wc = words.size
            val preview = if (s.length > 72) s.take(72) + "…" else s
            if (wc >= 24) {
                flagged.add(ReadabilityFlag(preview, wc, "Too long for one breath — split into 2 short lines."))
            } else if (wc >= 18) {
                flagged.add(ReadabilityFlag(preview, wc, "Slightly dense — add a pause comma or trim filler."))
            } else if (words.count { it.length >= 10 } >= 3) {
                flagged.add(ReadabilityFlag(preview, wc, "Multiple heavy words — swap with simpler spoken wording."))
            }
        }

        // Compute ear-friendly listening score (0-100)
        var score = 100f
        if (avgWords > 15f) score -= (avgWords - 15f) * 3.8f
        else if (avgWords < 5f && sentenceCount > 3) score -= (5f - avgWords) * 2.5f
        score -= (complexPct * 0.85f)
        score -= (flagged.size * 3.5f).coerceAtMost(24f)
        val finalScore = score.roundToInt().coerceIn(15, 100)

        val gradeLabel = when {
            finalScore >= 85 -> "Broadcast Easy"
            finalScore >= 70 -> "Podcast Friendly"
            finalScore >= 52 -> "Moderate / Dense"
            else -> "Heavy Read"
        }

        val breathNote = when {
            avgWords <= 12f -> "Crisp phrasing — comfortable natural breathing room."
            avgWords <= 17f -> "Balanced flow — keep commas clear for steady TTS pacing."
            else -> "High breath load — break long clauses with periods or [pause=450ms]."
        }

        return ReadabilityReport(
            listenScore = finalScore,
            gradeLabel = gradeLabel,
            totalWords = totalWords,
            sentenceCount = sentenceCount,
            avgWordsPerSentence = avgWords,
            complexWordPercent = complexPct,
            breathLoadNote = breathNote,
            flaggedSentences = flagged.take(6),
        )
    }
}
