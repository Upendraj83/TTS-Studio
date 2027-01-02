package com.example.engine

import kotlin.math.ceil
import kotlin.math.roundToInt

data class BroadcastSlot(
    val id: String,
    val label: String,
    val targetSeconds: Int,
)

enum class SlotFitStatus(val label: String) {
    PERFECT("Perfect Fit"),
    TOO_SHORT("Under Time"),
    SLIGHTLY_LONG("Slightly Over"),
    TOO_LONG("Over Time"),
}

data class ReadTimeReport(
    val wordCount: Int,
    val charCount: Int,
    val sentenceCount: Int,
    val estimatedSyllables: Int,
    val avgWordsPerSentence: Float,
    val longWordCount: Int,
    val readabilityLabel: String,
    val slowSeconds: Int,
    val normalSeconds: Int,
    val fastSeconds: Int,
    val customWpm: Int,
    val customSeconds: Int,
    val targetSeconds: Int,
    val deltaSeconds: Int,
    val wordsDelta: Int,
    val fitStatus: SlotFitStatus,
)

/**
 * Pure-Kotlin Bengali & English voice-over read-time, readability, and
 * broadcast slot-fit calculator (works offline before synthesis).
 */
object ReadTimeCalculator {

    val STANDARD_SLOTS = listOf(
        BroadcastSlot("bumper_15", "15s Bumper", 15),
        BroadcastSlot("ad_30", "30s Ad Spot", 30),
        BroadcastSlot("reel_60", "60s Reel / Short", 60),
        BroadcastSlot("explainer_180", "3m Explainer", 180),
        BroadcastSlot("story_300", "5m Story", 300),
        BroadcastSlot("podcast_600", "10m Podcast", 600),
    )

    const val WPM_SLOW = 110
    const val WPM_NORMAL = 140
    const val WPM_FAST = 175

    fun analyze(
        rawScript: String,
        customWpm: Int = WPM_NORMAL,
        targetSeconds: Int = 60,
    ): ReadTimeReport {
        val cleaned = rawScript
            .replace(Regex("""\[[^\]\n]{1,60}\]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (cleaned.isEmpty()) {
            return ReadTimeReport(
                wordCount = 0,
                charCount = 0,
                sentenceCount = 0,
                estimatedSyllables = 0,
                avgWordsPerSentence = 0f,
                longWordCount = 0,
                readabilityLabel = "Empty",
                slowSeconds = 0,
                normalSeconds = 0,
                fastSeconds = 0,
                customWpm = customWpm.coerceIn(80, 240),
                customSeconds = 0,
                targetSeconds = targetSeconds.coerceAtLeast(5),
                deltaSeconds = -targetSeconds.coerceAtLeast(5),
                wordsDelta = -((targetSeconds.coerceAtLeast(5) * customWpm.coerceIn(80, 240)) / 60),
                fitStatus = SlotFitStatus.TOO_SHORT,
            )
        }

        val words = cleaned.split(Regex("""[\s,;:()"]+"""))
            .map { it.trim('.', '?', '!', '।', '-', '—') }
            .filter { it.isNotEmpty() }

        val wordCount = words.size
        val charCount = cleaned.length
        val sentenceCount = cleaned
            .split(Regex("""[.?!।]+"""))
            .count { it.trim().isNotEmpty() }
            .coerceAtLeast(1)

        var totalSyllables = 0
        var longWords = 0
        for (w in words) {
            val isBengali = w.any { it in '\u0980'..'\u09FF' }
            val syl = if (isBengali) estimateBengaliSyllables(w) else estimateEnglishSyllables(w)
            totalSyllables += syl
            if (w.length >= 9 || syl >= 4) longWords++
        }

        val avgWps = wordCount.toFloat() / sentenceCount.toFloat()
        val readabilityLabel = when {
            avgWps <= 12f && longWords.toFloat() / wordCount.coerceAtLeast(1) < 0.14f -> "Crisp & Broadcast-Ready"
            avgWps <= 18f -> "Natural Conversational"
            avgWps <= 24f -> "Dense — Add Breaths"
            else -> "Heavy — Split Sentences"
        }

        val safeWpm = customWpm.coerceIn(80, 240)
        val slowSec = ceil(wordCount * 60.0 / WPM_SLOW).toInt()
        val normSec = ceil(wordCount * 60.0 / WPM_NORMAL).toInt()
        val fastSec = ceil(wordCount * 60.0 / WPM_FAST).toInt()
        val customSec = ceil(wordCount * 60.0 / safeWpm).toInt()

        val safeTarget = targetSeconds.coerceAtLeast(5)
        val deltaSec = customSec - safeTarget
        val targetWords = ((safeTarget * safeWpm) / 60f).roundToInt()
        val wordsDelta = wordCount - targetWords

        val tolerance = (safeTarget * 0.10f).roundToInt().coerceAtLeast(3)
        val status = when {
            deltaSec in -tolerance..tolerance -> SlotFitStatus.PERFECT
            deltaSec < -tolerance -> SlotFitStatus.TOO_SHORT
            deltaSec <= tolerance * 2 -> SlotFitStatus.SLIGHTLY_LONG
            else -> SlotFitStatus.TOO_LONG
        }

        return ReadTimeReport(
            wordCount = wordCount,
            charCount = charCount,
            sentenceCount = sentenceCount,
            estimatedSyllables = totalSyllables,
            avgWordsPerSentence = avgWps,
            longWordCount = longWords,
            readabilityLabel = readabilityLabel,
            slowSeconds = slowSec,
            normalSeconds = normSec,
            fastSeconds = fastSec,
            customWpm = safeWpm,
            customSeconds = customSec,
            targetSeconds = safeTarget,
            deltaSeconds = deltaSec,
            wordsDelta = wordsDelta,
            fitStatus = status,
        )
    }

    private fun estimateBengaliSyllables(word: String): Int {
        // Approximate Bengali akshara/syllable count from vowel signs + independent vowels
        val vowelSigns = setOf('া', 'ি', 'ী', 'ু', 'ূ', 'ৃ', 'ে', 'ৈ', 'ো', 'ৌ')
        val indepVowels = setOf('অ', 'আ', 'ই', 'ঈ', 'উ', 'ঊ', 'ঋ', 'এ', 'ঐ', 'ও', 'ঔ')
        var count = 0
        for (c in word) {
            if (c in vowelSigns || c in indepVowels) count++
        }
        return count.coerceAtLeast((word.length + 2) / 3).coerceAtLeast(1)
    }

    private fun estimateEnglishSyllables(word: String): Int {
        val lower = word.lowercase().filter { it in 'a'..'z' }
        if (lower.length <= 3) return 1
        var count = 0
        var prevVowel = false
        val vowels = "aeiouy"
        for (c in lower) {
            val isV = c in vowels
            if (isV && !prevVowel) count++
            prevVowel = isV
        }
        if (lower.endsWith("e") && count > 1) count--
        return count.coerceAtLeast(1)
    }

    fun formatDuration(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        val m = s / 60
        val r = s % 60
        return if (m > 0) String.format("%d:%02d", m, r) else "${r}s"
    }
}
