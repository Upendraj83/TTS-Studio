package com.example.engine

data class SanitizeResult(
    val cleanedText: String,
    val changesCount: Int,
    val summary: String,
)

/**
 * One-tap TTS script sanitizer that strips emojis, URLs, hashtags, markdown
 * tokens, invisible Unicode chars, and messy whitespace while preserving
 * Dialogue speaker brackets like `[Narrator]:` and `[pause=500]` tags.
 */
object ScriptSanitizer {

    private val urlRegex = Regex("https?://\\S+|www\\.\\S+", RegexOption.IGNORE_CASE)
    private val hashtagRegex = Regex("(?<=\\s|^)#[\\p{L}\\p{N}_]+")
    private val invisibleRegex = Regex("[\\u200B-\\u200D\\uFEFF\\u2060\\u00AD]")
    private val emojiRegex = Regex("[\\p{So}\\p{Sk}]+")
    private val markdownRegex = Regex("\\*{1,3}|_{1,3}|`{1,3}|^#{1,6}\\s+", setOf(RegexOption.MULTILINE))
    private val multiSpaceRegex = Regex("[ \\t]{2,}")
    private val multiNewlineRegex = Regex("\\n{3,}")

    fun sanitize(raw: String): SanitizeResult {
        if (raw.isBlank()) return SanitizeResult("", 0, "Nothing to clean.")
        var text = raw.replace("\r\n", "\n").replace("\r", "\n")
        var changes = 0
        val notes = mutableListOf<String>()

        fun strip(regex: Regex, label: String, replacement: String = "") {
            val matches = regex.findAll(text).count()
            if (matches > 0) {
                text = regex.replace(text, replacement)
                changes += matches
                notes.add("$matches $label")
            }
        }

        strip(invisibleRegex, "invisible char(s)")
        strip(urlRegex, "link(s)")
        strip(hashtagRegex, "hashtag(s)")
        strip(markdownRegex, "markdown mark(s)")
        strip(emojiRegex, "emoji/symbol(s)")

        val normalizedQuotes = text
            .replace('“', '"')
            .replace('”', '"')
            .replace('‘', '\'')
            .replace('’', '\'')
        if (normalizedQuotes != text) {
            text = normalizedQuotes
            changes++
            notes.add("quotes normalized")
        }

        val spaced = text.lines().joinToString("\n") { line ->
            multiSpaceRegex.replace(line.trim(), " ")
        }
        val collapsed = multiNewlineRegex.replace(spaced, "\n\n").trim()
        if (collapsed != text.trim()) {
            changes++
            notes.add("spacing cleaned")
        }
        text = collapsed

        val summary = if (changes == 0) {
            "Script is already clean and TTS-ready."
        } else {
            "Cleaned: ${notes.joinToString(", ")}"
        }
        return SanitizeResult(text, changes, summary)
    }
}
