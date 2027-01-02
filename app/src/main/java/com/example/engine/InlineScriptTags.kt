package com.example.engine

/**
 * Lightweight inline script tag parser for Single Studio scripts.
 * Supports real PCM silence pauses and per-segment emotion shifts:
 *  - [pause 0.5s], [pause 1s], [pause 2s]
 *  - [whisper], [excited], [dramatic], [neutral]
 */
data class ScriptSegment(
    val text: String,
    val pauseAfterMs: Long = 0L,
    val emotionOverride: LineEmotion? = null,
)

object InlineScriptTags {

    private val tagRegex = Regex(
        """\[(pause\s+(\d+(?:\.\d+)?)s?|whisper|excited|dramatic|neutral)]""",
        RegexOption.IGNORE_CASE,
    )

    val quickChips: List<Pair<String, String>> = listOf(
        "Pause 0.5s" to "[pause 0.5s]",
        "Pause 1s" to "[pause 1s]",
        "Whisper" to "[whisper]",
        "Excited" to "[excited]",
        "Dramatic" to "[dramatic]",
    )

    fun hasTags(raw: String): Boolean = tagRegex.containsMatchIn(raw)

    fun stripTags(raw: String): String =
        tagRegex.replace(raw, " ").replace(Regex("\\s+"), " ").trim()

    fun parseSegments(raw: String): List<ScriptSegment> {
        val segments = mutableListOf<ScriptSegment>()
        var currentEmotion: LineEmotion? = null
        var lastIndex = 0

        for (match in tagRegex.findAll(raw)) {
            val chunk = raw.substring(lastIndex, match.range.first).trim()
            val token = match.groupValues[1].lowercase()
            val pauseSecondsStr = match.groupValues.getOrNull(2).orEmpty()

            if (token.startsWith("pause")) {
                val secs = pauseSecondsStr.toDoubleOrNull()?.coerceIn(0.2, 5.0) ?: 0.5
                val pauseMs = (secs * 1000.0).toLong()
                if (chunk.isNotEmpty()) {
                    segments.add(
                        ScriptSegment(
                            text = chunk,
                            pauseAfterMs = pauseMs,
                            emotionOverride = currentEmotion,
                        ),
                    )
                } else if (segments.isNotEmpty()) {
                    val prev = segments.last()
                    segments[segments.lastIndex] = prev.copy(pauseAfterMs = prev.pauseAfterMs + pauseMs)
                } else {
                    segments.add(ScriptSegment(text = "", pauseAfterMs = pauseMs, emotionOverride = currentEmotion))
                }
            } else {
                if (chunk.isNotEmpty()) {
                    segments.add(ScriptSegment(text = chunk, pauseAfterMs = 0L, emotionOverride = currentEmotion))
                }
                currentEmotion = when (token) {
                    "whisper" -> LineEmotion.WHISPER
                    "excited" -> LineEmotion.JOY
                    "dramatic" -> LineEmotion.HEROIC
                    else -> null
                }
            }
            lastIndex = match.range.last + 1
        }

        val tail = raw.substring(lastIndex).trim()
        if (tail.isNotEmpty()) {
            segments.add(ScriptSegment(text = tail, pauseAfterMs = 0L, emotionOverride = currentEmotion))
        }
        return segments
    }
}
