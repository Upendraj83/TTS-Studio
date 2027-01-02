package com.example.engine

data class RepeatedWordItem(
    val word: String,
    val count: Int,
)

data class FillerWordHit(
    val filler: String,
    val count: Int,
)

data class ScriptQualityReport(
    val totalWords: Int,
    val repeatedWords: List<RepeatedWordItem>,
    val fillerHits: List<FillerWordHit>,
    val consecutiveDuplicates: List<String>,
)

/**
 * Offline script quality analyzer detecting overused words, filler words,
 * and accidental consecutive duplicate words across Bengali and English scripts.
 */
object ScriptQualityAnalyzer {

    private val tagRegex = Regex("\\[[^]]+]")
    private val cleanTokenRegex = Regex("[^\\p{L}\\p{M}\\p{N}'-]+")
    private val consecutiveDupRegex = Regex("\\b([\\p{L}\\p{M}]{2,})\\s+\\1\\b", RegexOption.IGNORE_CASE)

    private val stopWords = setOf(
        "the", "and", "for", "that", "this", "with", "from", "have", "were", "your",
        "into", "about", "what", "when", "will", "they", "them", "been", "just", "very",
        "আর", "এবং", "কিন্তু", "তবে", "তার", "তারপর", "এই", "সেই", "এটি", "সেটি", "করে",
        "হয়", "হয়", "হয়ে", "ছিল", "নিয়ে", "নিয়ে", "থেকে", "সাথে", "জন্য", "আমি", "তুমি", "সে",
        "না", "যে", "ও", "এ", "বা", "তো", "কে", "কি", "কী", "যখন", "তখন",
    )

    private val fillers = listOf(
        "আসলে", "মানে", "একচুয়ালি", "বেসিক্যালি", "যাইহোক", "হয়তো", "ধরুন", "জানেন",
        "basically", "actually", "literally", "kind of", "sort of", "you know", "umm", "uhh", "like",
    )

    fun analyze(rawScript: String): ScriptQualityReport {
        val noTags = tagRegex.replace(rawScript, " ")
        val tokens = noTags
            .split(Regex("\\s+"))
            .map { cleanTokenRegex.replace(it, "").trim().lowercase() }
            .filter { it.length >= 2 }

        val freq = mutableMapOf<String, Int>()
        tokens.forEach { w ->
            if (w !in stopWords && w.length >= 3) {
                freq[w] = (freq[w] ?: 0) + 1
            }
        }
        val repeated = freq.entries
            .filter { it.value >= 3 }
            .sortedByDescending { it.value }
            .take(12)
            .map { RepeatedWordItem(it.key, it.value) }

        val lowerText = noTags.lowercase()
        val fillerHits = fillers.mapNotNull { f ->
            val regex = if (f.all { it.isLetter() && it.code < 128 }) {
                Regex("\\b${Regex.escape(f)}\\b")
            } else {
                Regex(Regex.escape(f))
            }
            val count = regex.findAll(lowerText).count()
            if (count > 0) FillerWordHit(f, count) else null
        }.sortedByDescending { it.count }

        val consec = consecutiveDupRegex.findAll(noTags)
            .map { it.groupValues[1] }
            .distinct()
            .take(10)
            .toList()

        return ScriptQualityReport(
            totalWords = tokens.size,
            repeatedWords = repeated,
            fillerHits = fillerHits,
            consecutiveDuplicates = consec,
        )
    }

    fun removeConsecutiveDuplicates(text: String): Pair<String, Int> {
        var count = 0
        val cleaned = consecutiveDupRegex.replace(text) { match ->
            count++
            match.groupValues[1]
        }
        return cleaned to count
    }
}
