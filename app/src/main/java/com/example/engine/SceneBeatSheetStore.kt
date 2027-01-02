package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

enum class BeatMarkerType(val label: String) {
    HOOK("Hook"),
    SETUP("Setup"),
    TWIST("Twist"),
    CLIMAX("Climax"),
    AD_BREAK("Ad Break"),
    SFX_CUE("SFX Cue"),
    OUTRO("Outro"),
}

data class SceneBeatMarker(
    val id: String = UUID.randomUUID().toString(),
    val timestampSec: Int,
    val type: BeatMarkerType,
    val title: String,
    val note: String = "",
)

/**
 * SharedPreferences-backed Production Beat Sheet & Scene Marker store.
 */
object SceneBeatSheetStore {
    const val PREFS_KEY = "scene_beat_markers_v1_json"

    fun serialize(items: List<SceneBeatMarker>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("timestampSec", item.timestampSec)
                    put("type", item.type.name)
                    put("title", item.title)
                    put("note", item.note)
                },
            )
        }
        return arr.toString()
    }

    fun deserialize(raw: String?): List<SceneBeatMarker> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isBlank()) continue
                    val type = runCatching {
                        BeatMarkerType.valueOf(obj.optString("type", BeatMarkerType.SETUP.name))
                    }.getOrDefault(BeatMarkerType.SETUP)
                    add(
                        SceneBeatMarker(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            timestampSec = obj.optInt("timestampSec", 0).coerceAtLeast(0),
                            type = type,
                            title = title,
                            note = obj.optString("note").trim(),
                        ),
                    )
                }
            }.sortedBy { it.timestampSec }
        }.getOrDefault(emptyList())
    }

    fun exportAsText(markers: List<SceneBeatMarker>, episodeTitle: String = "Episode"): String {
        return buildString {
            appendLine("=== PRODUCTION BEAT SHEET: $episodeTitle ===")
            markers.sortedBy { it.timestampSec }.forEach { m ->
                val mm = m.timestampSec / 60
                val ss = m.timestampSec % 60
                appendLine(String.format(Locale.US, "[%02d:%02d] (%s) %s", mm, ss, m.type.label.uppercase(Locale.US), m.title))
                if (m.note.isNotBlank()) appendLine("        Note: ${m.note}")
            }
        }.trim()
    }
}
