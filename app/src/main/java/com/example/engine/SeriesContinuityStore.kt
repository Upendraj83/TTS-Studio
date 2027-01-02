package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class SeriesMemoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val seriesTitle: String,
    val characters: String,
    val plotFacts: String,
    val cliffhangers: String,
    val toneStyle: String = "Bengali Audio Drama",
    val episodeCount: Int = 1,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Offline SharedPreferences JSON store for multi-episode AI continuity bibles.
 */
object SeriesContinuityStore {
    const val PREFS_KEY = "series_continuity_memory_json"

    fun serialize(items: List<SeriesMemoryEntry>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("seriesTitle", item.seriesTitle)
                    put("characters", item.characters)
                    put("plotFacts", item.plotFacts)
                    put("cliffhangers", item.cliffhangers)
                    put("toneStyle", item.toneStyle)
                    put("episodeCount", item.episodeCount)
                    put("updatedAtMs", item.updatedAtMs)
                },
            )
        }
        return arr.toString()
    }

    fun deserialize(raw: String?): List<SeriesMemoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("seriesTitle").trim()
                    if (title.isBlank()) continue
                    add(
                        SeriesMemoryEntry(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            seriesTitle = title,
                            characters = o.optString("characters"),
                            plotFacts = o.optString("plotFacts"),
                            cliffhangers = o.optString("cliffhangers"),
                            toneStyle = o.optString("toneStyle", "Bengali Audio Drama"),
                            episodeCount = o.optInt("episodeCount", 1).coerceAtLeast(1),
                            updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
