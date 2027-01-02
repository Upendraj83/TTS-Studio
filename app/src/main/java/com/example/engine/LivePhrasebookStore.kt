package com.example.engine

import org.json.JSONArray
import org.json.JSONObject

/** Saved phrasebook pair captured from Live Voice / Speech-to-Speech Translation. */
data class LivePhraseEntry(
    val id: String,
    val sourceText: String,
    val translatedText: String,
    val sourceLanguage: String,
    val targetLanguage: String,
    val isFavorite: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
)

object LivePhrasebookStore {

    private const val MAX_ENTRIES = 30

    fun serialize(items: List<LivePhraseEntry>): String {
        val arr = JSONArray()
        items.take(MAX_ENTRIES).forEach { entry ->
            val obj = JSONObject()
            obj.put("id", entry.id)
            obj.put("sourceText", entry.sourceText)
            obj.put("translatedText", entry.translatedText)
            obj.put("sourceLanguage", entry.sourceLanguage)
            obj.put("targetLanguage", entry.targetLanguage)
            obj.put("isFavorite", entry.isFavorite)
            obj.put("createdAtMs", entry.createdAtMs)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun deserialize(json: String?): List<LivePhraseEntry> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val translated = obj.optString("translatedText").trim()
                    if (translated.isEmpty()) continue
                    add(
                        LivePhraseEntry(
                            id = obj.optString("id").ifBlank { "phrase_$i" },
                            sourceText = obj.optString("sourceText"),
                            translatedText = translated,
                            sourceLanguage = obj.optString("sourceLanguage", "Auto"),
                            targetLanguage = obj.optString("targetLanguage", "English"),
                            isFavorite = obj.optBoolean("isFavorite", false),
                            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
