package com.example.engine

import java.util.Locale

/**
 * Pure-Kotlin subtitle editing, global time-shifting, and SRT/VTT formatting utility.
 */
object SubtitleEditorEngine {

    fun shiftCues(cues: List<SubtitleCue>, deltaMs: Long): List<SubtitleCue> {
        if (cues.isEmpty() || deltaMs == 0L) return cues
        return cues.map { cue ->
            val start = (cue.startMs + deltaMs).coerceAtLeast(0L)
            val end = (cue.endMs + deltaMs).coerceAtLeast(start + 250L)
            cue.copy(startMs = start, endMs = end)
        }
    }

    /** Builds fallback sentence cues when a render didn't attach pre-built cues. */
    fun fallbackCuesFromScript(script: String, totalDurationMs: Long): List<SubtitleCue> {
        val cleanLines = script.lineSequence()
            .map { it.replace(Regex("\\[[^\\]]+]"), " ").replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (cleanLines.isEmpty()) return emptyList()
        val safeTotal = totalDurationMs.coerceAtLeast(cleanLines.size * 1000L)
        val totalChars = cleanLines.sumOf { it.length }.coerceAtLeast(1).toFloat()
        var cursor = 0L
        return cleanLines.mapIndexed { idx, line ->
            val span = if (idx == cleanLines.lastIndex) {
                (safeTotal - cursor).coerceAtLeast(300L)
            } else {
                ((line.length / totalChars) * safeTotal).toLong().coerceAtLeast(450L)
            }
            val end = (cursor + span).coerceAtMost(safeTotal.coerceAtLeast(cursor + 300L))
            val cue = SubtitleCue(startMs = cursor, endMs = end, text = line)
            cursor = end
            cue
        }
    }

    fun formatSrt(cues: List<SubtitleCue>): String = buildString {
        cues.forEachIndexed { idx, cue ->
            appendLine(idx + 1)
            appendLine("${formatTime(cue.startMs, ",")} --> ${formatTime(cue.endMs, ",")}")
            appendLine(cue.text.trim())
            appendLine()
        }
    }.trimEnd()

    fun formatVtt(cues: List<SubtitleCue>): String = buildString {
        appendLine("WEBVTT")
        appendLine()
        cues.forEachIndexed { idx, cue ->
            appendLine(idx + 1)
            appendLine("${formatTime(cue.startMs, ".")} --> ${formatTime(cue.endMs, ".")}")
            appendLine(cue.text.trim())
            appendLine()
        }
    }.trimEnd()

    fun formatTime(ms: Long, msSep: String = ","): String {
        val safe = ms.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val mins = (safe % 3_600_000L) / 60_000L
        val secs = (safe % 60_000L) / 1_000L
        val remMs = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d%s%03d", hours, mins, secs, msSep, remMs)
    }
}
