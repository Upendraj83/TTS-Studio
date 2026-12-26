package com.example.engine

import com.example.data.ProjectLineEntity
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

/** Controls how long timeline lines are segmented into SRT / VTT subtitle cues. */
enum class CueSplitMode(val label: String, val maxChars: Int?) {
    AUTO("Balanced", 64),
    COMPACT("Compact 42", 42),
    FULL_BLOCK("Full Block", null),
}

/** Generated synchronized subtitle package computed from project timeline blocks and pacing. */
data class TimelineSubtitleResult(
    val cues: List<SubtitleCue>,
    val srt: String,
    val vtt: String,
    val totalDurationMs: Long,
    val exactTakeCount: Int,
    val totalLineCount: Int,
)

/**
 * Generates synchronized SRT and VTT subtitles directly from project timeline blocks,
 * honoring per-line speech pace (plus active emotion rate offset), pause-after gaps,
 * and exact rendered take durations whenever available.
 */
object TimelineSubtitleBuilder {

    fun buildFromProjectTimeline(
        lines: List<ProjectLineEntity>,
        emotions: Map<String, LineEmotionConfig>,
        splitMode: CueSplitMode = CueSplitMode.AUTO,
        includeSpeakers: Boolean = true,
    ): TimelineSubtitleResult {
        val activeLines = lines
            .sortedBy { it.orderIndex }
            .filter { it.text.isNotBlank() }

        if (activeLines.isEmpty()) {
            return TimelineSubtitleResult(
                cues = emptyList(),
                srt = "",
                vtt = "WEBVTT",
                totalDurationMs = 0L,
                exactTakeCount = 0,
                totalLineCount = 0,
            )
        }

        val cues = mutableListOf<SubtitleCue>()
        var cursorMs = 0L
        var exactCount = 0

        for (line in activeLines) {
            val cleanText = line.text.trim().replace(Regex("\\s+"), " ")
            val emotion = emotions[line.id] ?: LineEmotionConfig()
            val effectiveRate = EmotionModulation.effectiveRatePercent(line.ratePercent, emotion)

            val durationMs = if (line.renderedDurationMs > 0L) {
                exactCount++
                line.renderedDurationMs
            } else {
                val estSec = TextAnalyzer.analyzeText(cleanText, effectiveRate).estimatedDurationSeconds
                (estSec * 1000.0).roundToLong().coerceAtLeast(650L)
            }

            val segments = segmentLineText(cleanText, splitMode.maxChars)
            val weights = segments.map { max(1, it.length) }
            val totalWeight = weights.sum().toDouble()
            val speakerLabel = if (includeSpeakers) line.speaker.trim().ifBlank { null } else null

            var segStart = cursorMs
            segments.forEachIndexed { idx, segment ->
                val share = (durationMs * (weights[idx] / totalWeight)).roundToLong().coerceAtLeast(250L)
                val segEnd = if (idx == segments.lastIndex) {
                    cursorMs + durationMs
                } else {
                    (segStart + share).coerceAtMost(cursorMs + durationMs)
                }
                cues += SubtitleCue(
                    startMs = segStart,
                    endMs = segEnd.coerceAtLeast(segStart + 200L),
                    text = segment,
                    speaker = speakerLabel,
                )
                segStart = segEnd
            }

            cursorMs += durationMs + line.pauseAfterMs.coerceIn(0, 5000).toLong()
        }

        val totalMs = cues.lastOrNull()?.endMs ?: 0L
        return TimelineSubtitleResult(
            cues = cues,
            srt = TextAnalyzer.formatSrt(cues),
            vtt = TextAnalyzer.formatVtt(cues),
            totalDurationMs = totalMs,
            exactTakeCount = exactCount,
            totalLineCount = activeLines.size,
        )
    }

    /** Produces a filesystem-safe slug for downloaded subtitle filenames. */
    fun safeFileSlug(projectName: String): String {
        val cleaned = projectName
            .trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return cleaned.take(40).ifBlank { "tts_studio_timeline" }
    }

    private fun segmentLineText(text: String, maxChars: Int?): List<String> {
        if (maxChars == null || text.length <= maxChars) return listOf(text)

        // Split on natural punctuation clauses first, then wrap any remaining long clause on word boundaries.
        val clauses = text
            .split(Regex("(?<=[.!?।;:,])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val packed = mutableListOf<String>()
        var current = StringBuilder()

        fun flush() {
            if (current.isNotEmpty()) {
                packed += current.toString().trim()
                current = StringBuilder()
            }
        }

        for (clause in clauses) {
            if (clause.length > maxChars) {
                flush()
                val words = clause.split(" ").filter { it.isNotEmpty() }
                for (word in words) {
                    val candidateLen = if (current.isEmpty()) word.length else current.length + 1 + word.length
                    if (candidateLen > maxChars && current.isNotEmpty()) {
                        flush()
                    }
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(word)
                }
                flush()
            } else {
                val candidateLen = if (current.isEmpty()) clause.length else current.length + 1 + clause.length
                if (candidateLen > maxChars && current.isNotEmpty()) {
                    flush()
                }
                if (current.isNotEmpty()) current.append(' ')
                current.append(clause)
            }
        }
        flush()

        return packed.ifEmpty { listOf(text) }
    }
}
