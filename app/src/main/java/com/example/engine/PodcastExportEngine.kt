package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class PodcastChapterItem(
    val startTimeSec: Double,
    val title: String,
    val speaker: String? = null,
)

data class PodcastExportBundle(
    val episodeTitle: String,
    val youtubeTimestamps: String,
    val podcastChaptersJson: String,
    val rssItemXml: String,
    val chapterCount: Int,
)

/**
 * Generates creator-ready YouTube timestamps, Podcasting 2.0 Chapters JSON,
 * and standard RSS 2.0 <item> episode XML directly from synthesized subtitle cues.
 */
object PodcastExportEngine {

    fun buildExport(
        episodeTitle: String,
        showTitle: String,
        authorName: String,
        summary: String,
        audioFileName: String,
        durationMs: Long,
        cues: List<SubtitleCue>,
    ): PodcastExportBundle {
        val safeTitle = episodeTitle.trim().ifBlank { "Audio Episode" }
        val safeShow = showTitle.trim().ifBlank { "TTS Voice Studio Podcast" }
        val safeAuthor = authorName.trim().ifBlank { "Creator" }
        val safeSummary = summary.trim().ifBlank { "Produced with TTS+Voice Studio Pro+AI." }
        val chapters = buildChapters(cues, durationMs)

        val ytText = buildString {
            chapters.forEachIndexed { idx, ch ->
                append(formatTimestamp(ch.startTimeSec.toLong()))
                append(' ')
                append(ch.title)
                if (idx < chapters.lastIndex) appendLine()
            }
        }

        val chaptersJsonObj = JSONObject().apply {
            put("version", "1.2.0")
            put("title", safeTitle)
            put("author", safeAuthor)
            put(
                "chapters",
                JSONArray().apply {
                    chapters.forEach { ch ->
                        put(
                            JSONObject().apply {
                                put("startTime", ((ch.startTimeSec * 10).toLong() / 10.0))
                                put("title", ch.title)
                            },
                        )
                    }
                },
            )
        }

        val pubDate = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        val durFormatted = formatHms((durationMs / 1000L).coerceAtLeast(1L))
        val safeFile = audioFileName.trim().ifBlank { "episode.wav" }

        val rssXml = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<rss version="2.0" xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd" xmlns:podcast="https://podcastindex.org/namespace/1.0">""")
            appendLine("  <channel>")
            appendLine("    <title>${xmlEscape(safeShow)}</title>")
            appendLine("    <description>${xmlEscape(safeSummary)}</description>")
            appendLine("    <language>bn</language>")
            appendLine("    <itunes:author>${xmlEscape(safeAuthor)}</itunes:author>")
            appendLine("    <item>")
            appendLine("      <title>${xmlEscape(safeTitle)}</title>")
            appendLine("      <description>${xmlEscape("$safeSummary\n\nChapters:\n$ytText")}</description>")
            appendLine("      <pubDate>$pubDate</pubDate>")
            appendLine("      <itunes:duration>$durFormatted</itunes:duration>")
            appendLine("""      <enclosure url="https://your-cdn.example.com/${xmlEscape(safeFile)}" length="0" type="audio/wav" />""")
            appendLine("""      <podcast:chapters url="https://your-cdn.example.com/${xmlEscape(safeFile.substringBeforeLast('.'))}.chapters.json" type="application/json+chapters" />""")
            appendLine("    </item>")
            appendLine("  </channel>")
            append("</rss>")
        }

        return PodcastExportBundle(
            episodeTitle = safeTitle,
            youtubeTimestamps = ytText,
            podcastChaptersJson = chaptersJsonObj.toString(2),
            rssItemXml = rssXml,
            chapterCount = chapters.size,
        )
    }

    private fun buildChapters(cues: List<SubtitleCue>, durationMs: Long): List<PodcastChapterItem> {
        if (cues.isEmpty()) {
            return listOf(PodcastChapterItem(0.0, "Intro & Episode Start"))
        }
        val items = mutableListOf<PodcastChapterItem>()
        var lastSpeaker: String? = null
        var lastChapterMs = -999_999L
        val minSpacingMs = if (durationMs > 90_000L) 15_000L else 6_000L

        cues.sortedBy { it.startMs }.forEachIndexed { idx, cue ->
            val spk = cue.speaker?.trim()?.takeIf { it.isNotBlank() }
            val isStart = idx == 0
            val speakerChanged = spk != null && spk != lastSpeaker
            val farEnough = (cue.startMs - lastChapterMs) >= minSpacingMs
            if (isStart || (speakerChanged && farEnough) || (cue.startMs - lastChapterMs) >= minSpacingMs * 2L) {
                val snippet = cue.text.trim().replace(Regex("\\s+"), " ").take(42)
                val title = when {
                    isStart && spk != null -> "$spk — $snippet"
                    isStart -> snippet.ifBlank { "Opening" }
                    spk != null -> "$spk: $snippet"
                    else -> snippet.ifBlank { "Chapter ${items.size + 1}" }
                }
                items += PodcastChapterItem(
                    startTimeSec = (cue.startMs / 1000.0).coerceAtLeast(0.0),
                    title = title,
                    speaker = spk,
                )
                lastChapterMs = cue.startMs
                lastSpeaker = spk
            }
        }
        return items.take(24)
    }

    private fun formatTimestamp(totalSec: Long): String {
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0L) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    private fun formatHms(totalSec: Long): String {
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    private fun xmlEscape(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
