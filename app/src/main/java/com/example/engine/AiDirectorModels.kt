package com.example.engine

/** Per-line AI directing suggestion produced by Gemini for a project timeline. */
data class LineDirectionSuggestion(
    val lineIndex: Int,
    val emotion: LineEmotion,
    val intensityPercent: Int,
    val ratePercent: Int,
    val pitchPercent: Int,
    val pauseAfterMs: Int,
    val eqPreset: ParametricEqPreset,
    val reverbPreset: ImpulseResponsePreset,
    val rationale: String,
)

/** Complete AI Auto-Director plan for a project timeline. */
data class TimelineDirectionPlan(
    val summary: String,
    val suggestions: List<LineDirectionSuggestion>,
    val modelId: String,
)

/** Timestamped chapter marker for podcast/audiobook exports and show notes. */
data class ChapterMarker(
    val timestampMs: Long,
    val title: String,
) {
    fun formatTimestamp(): String {
        val totalSec = (timestampMs / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) "%d:%02d:%02d".format(hours, mins, secs)
        else "%02d:%02d".format(mins, secs)
    }
}

/** Generated show notes, episode title, key takeaways, and chapter markers. */
data class ProjectShowNotes(
    val episodeTitle: String,
    val summary: String,
    val keyTakeaways: List<String>,
    val chapters: List<ChapterMarker>,
    val modelId: String,
) {
    fun toMarkdown(projectName: String): String = buildString {
        append("# ").append(episodeTitle.ifBlank { projectName }).append("\n\n")
        if (summary.isNotBlank()) {
            append(summary.trim()).append("\n\n")
        }
        if (keyTakeaways.isNotEmpty()) {
            append("## Key Takeaways\n")
            keyTakeaways.forEach { append("- ").append(it.trim()).append('\n') }
            append('\n')
        }
        if (chapters.isNotEmpty()) {
            append("## Chapters\n")
            chapters.forEach { ch ->
                append(ch.formatTimestamp()).append(' ').append(ch.title.trim()).append('\n')
            }
        }
    }.trimEnd()

    fun toChaptersText(): String = buildString {
        chapters.forEach { ch ->
            append(ch.formatTimestamp()).append(' ').append(ch.title.trim()).append('\n')
        }
    }.trimEnd()
}
