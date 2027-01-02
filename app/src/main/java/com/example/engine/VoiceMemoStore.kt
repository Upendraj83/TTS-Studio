package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class VoiceMemoItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val filePath: String,
    val durationMs: Long,
    val createdAtMs: Long = System.currentTimeMillis(),
)

/**
 * Offline SharedPreferences JSON store for quick recorded voice memos / scratchpad takes.
 */
object VoiceMemoStore {
    const val PREFS_KEY = "quick_voice_memos_json"

    fun serialize(items: List<VoiceMemoItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("filePath", item.filePath)
                    put("durationMs", item.durationMs)
                    put("createdAtMs", item.createdAtMs)
                },
            )
        }
        return arr.toString()
    }

    fun deserialize(raw: String?): List<VoiceMemoItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val path = o.optString("filePath").trim()
                    if (path.isBlank() || !File(path).exists()) continue
                    add(
                        VoiceMemoItem(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = o.optString("title", "Voice Memo").trim().ifBlank { "Voice Memo" },
                            filePath = path,
                            durationMs = o.optLong("durationMs", 0L).coerceAtLeast(0L),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
