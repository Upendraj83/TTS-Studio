package com.example.engine

data class SplitChapter(
    val index: Int,
    val title: String,
    val content: String,
    val wordCount: Int,
    val estimatedSeconds: Int,
)

/**
 * Splits long Bengali/English stories into episode-sized chapters using explicit
 * headings (পর্ব, অধ্যায়, Chapter, Scene) or balanced word-count chunks.
 */
object ChapterSplitterEngine {

    private val HEADING_REGEX = Regex(
        pattern = "^\\s*(পর্ব|অধ্যায়|দৃশ্য|Chapter|Episode|Part|Scene)\\s*[০-৯0-9a-zA-Z]+.*$",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE),
    )

    private val DIVIDER_REGEX = Regex("^\\s*[-=*]{3,}\\s*$", setOf(RegexOption.MULTILINE))
    private val SENTENCE_SPLIT = Regex("(?<=[।.!?])\\s+")

    fun splitIntoChapters(rawText: String, targetWordsPerChapter: Int = 180): List<SplitChapter> {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return emptyList()

        // 1. Check for explicit dividers (--- / ***)
        if (DIVIDER_REGEX.containsMatchIn(cleaned)) {
            val parts = DIVIDER_REGEX.split(cleaned).map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size >= 2) {
                return parts.mapIndexed { idx, part ->
                    val firstLine = part.lineSequence().firstOrNull()?.trim().orEmpty()
                    val title = if (firstLine.length in 3..46) firstLine else "পর্ব ${idx + 1}"
                    makeChapter(idx + 1, title, part)
                }
            }
        }

        // 2. Check for explicit chapter/episode headings
        val matches = HEADING_REGEX.findAll(cleaned).toList()
        if (matches.size >= 2) {
            val chapters = mutableListOf<SplitChapter>()
            matches.forEachIndexed { idx, match ->
                val start = match.range.first
                val end = if (idx < matches.lastIndex) matches[idx + 1].range.first else cleaned.length
                val slice = cleaned.substring(start, end).trim()
                val title = match.value.trim().take(48)
                if (slice.isNotEmpty()) {
                    chapters += makeChapter(chapters.size + 1, title, slice)
                }
            }
            if (chapters.isNotEmpty()) return chapters
        }

        // 3. Fallback: Smart sentence-boundary chunking
        val sentences = SENTENCE_SPLIT.split(cleaned.replace(Regex("\\n+"), " "))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val target = targetWordsPerChapter.coerceIn(60, 800)
        val result = mutableListOf<SplitChapter>()
        val buf = StringBuilder()
        var bufWords = 0

        for (sent in sentences) {
            val w = countWords(sent)
            if (bufWords > 0 && bufWords + w > target) {
                result += makeChapter(result.size + 1, "পর্ব ${result.size + 1}", buf.toString().trim())
                buf.clear()
                bufWords = 0
            }
            if (buf.isNotEmpty()) buf.append(' ')
            buf.append(sent)
            bufWords += w
        }
        if (buf.isNotEmpty()) {
            result += makeChapter(result.size + 1, "পর্ব ${result.size + 1}", buf.toString().trim())
        }
        return result
    }

    private fun makeChapter(index: Int, title: String, content: String): SplitChapter {
        val words = countWords(content)
        val estSec = ((words / 145.0) * 60.0).toInt().coerceAtLeast(3)
        return SplitChapter(
            index = index,
            title = title,
            content = content,
            wordCount = words,
            estimatedSeconds = estSec,
        )
    }

    private fun countWords(text: String): Int =
        text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
}
