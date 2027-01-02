package com.example.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class EpisodeChapter(
    val timestamp: String,
    val title: String,
)

data class EpisodeMetadata(
    val title: String = "Untitled Episode",
    val showName: String = "My Audio Studio",
    val artist: String = "",
    val season: String = "1",
    val episodeNumber: String = "1",
    val genre: String = "Podcast",
    val description: String = "",
    val copyright: String = "",
    val chapters: List<EpisodeChapter> = emptyList(),
)

/**
 * Offline Episode Metadata, Show-Notes & Chapter Packager with SharedPreferences draft persistence.
 */
object EpisodeMetadataPackager {
    private const val PREFS = "episode_metadata_prefs"
    private const val KEY_JSON = "last_episode_metadata_v1"

    fun parseChaptersFromScript(script: String, durationMs: Long): List<EpisodeChapter> {
        val lines = script.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toList()
        if (lines.isEmpty()) return listOf(EpisodeChapter("00:00", "Opening"))

        val explicit = lines.filter {
            it.startsWith("#") || it.startsWith("Chapter", ignoreCase = true) ||
                it.startsWith("Scene", ignoreCase = true) || it.startsWith("অধ্যায়") ||
                it.startsWith("দৃশ্য")
        }
        val picks = if (explicit.isNotEmpty()) explicit.take(8) else {
            val step = (lines.size / 4).coerceAtLeast(1)
            lines.filterIndexed { idx, _ -> idx % step == 0 }.take(5)
        }
        val totalSec = (durationMs / 1000L).coerceAtLeast(picks.size * 20L)
        return picks.mapIndexed { idx, raw ->
            val sec = (totalSec * idx) / picks.size.coerceAtLeast(1)
            val stamp = "%02d:%02d".format(sec / 60L, sec % 60L)
            val cleanTitle = raw.removePrefix("#").trim().take(46).ifBlank { "Part ${idx + 1}" }
            EpisodeChapter(stamp, cleanTitle)
        }
    }

    fun buildShowNotesText(meta: EpisodeMetadata): String = buildString {
        appendLine("${meta.title.ifBlank { "Untitled Episode" }}")
        appendLine("${meta.showName} · S${meta.season.ifBlank { "1" }}E${meta.episodeNumber.ifBlank { "1" }}")
        if (meta.artist.isNotBlank()) appendLine("Host / Voice: ${meta.artist}")
        appendLine("Genre: ${meta.genre.ifBlank { "Podcast" }}")
        appendLine()
        if (meta.description.isNotBlank()) {
            appendLine(meta.description.trim())
            appendLine()
        }
        if (meta.chapters.isNotEmpty()) {
            appendLine("CHAPTERS")
            meta.chapters.forEach { ch ->
                appendLine("${ch.timestamp} - ${ch.title}")
            }
            appendLine()
        }
        if (meta.copyright.isNotBlank()) {
            appendLine("© ${meta.copyright.trim()}")
        }
    }.trim()

    fun buildJsonManifest(meta: EpisodeMetadata): String {
        val obj = JSONObject().apply {
            put("title", meta.title)
            put("showName", meta.showName)
            put("artist", meta.artist)
            put("season", meta.season)
            put("episodeNumber", meta.episodeNumber)
            put("genre", meta.genre)
            put("description", meta.description)
            put("copyright", meta.copyright)
            put(
                "chapters",
                JSONArray().apply {
                    meta.chapters.forEach { ch ->
                        put(
                            JSONObject().apply {
                                put("timestamp", ch.timestamp)
                                put("title", ch.title)
                            },
                        )
                    }
                },
            )
        }
        return obj.toString(2)
    }

    fun saveDraft(context: Context, meta: EpisodeMetadata) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_JSON, buildJsonManifest(meta)).apply()
    }

    fun loadDraft(context: Context): EpisodeMetadata? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_JSON, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("chapters")
            val chs = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val c = arr.optJSONObject(i) ?: continue
                        val t = c.optString("title").trim()
                        val ts = c.optString("timestamp").trim()
                        if (t.isNotBlank() && ts.isNotBlank()) add(EpisodeChapter(ts, t))
                    }
                }
            }
            EpisodeMetadata(
                title = obj.optString("title", "Untitled Episode"),
                showName = obj.optString("showName", "My Audio Studio"),
                artist = obj.optString("artist", ""),
                season = obj.optString("season", "1"),
                episodeNumber = obj.optString("episodeNumber", "1"),
                genre = obj.optString("genre", "Podcast"),
                description = obj.optString("description", ""),
                copyright = obj.optString("copyright", ""),
                chapters = chs,
            )
        }.getOrNull()
    }
}
