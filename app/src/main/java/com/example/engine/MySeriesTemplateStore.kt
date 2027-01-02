package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Reusable user-authored Dialogue Lab series template (cast + voices + ambience + script).
 */
data class CustomSeriesTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val script: String,
    val speakerVoices: Map<String, String> = emptyMap(),
    val speakerPresetIds: Map<String, String> = emptyMap(),
    val ambienceBedId: String = "NONE",
    val openingStingId: String = "NONE",
    val createdAtMs: Long = System.currentTimeMillis()
)

object MySeriesTemplateStore {
    const val PREFS_KEY = "my_series_templates_json"

    fun serialize(list: List<CustomSeriesTemplate>): String {
        val arr = JSONArray()
        list.forEach { item ->
            val obj = JSONObject()
                .put("id", item.id)
                .put("name", item.name)
                .put("script", item.script)
                .put("ambienceBedId", item.ambienceBedId)
                .put("openingStingId", item.openingStingId)
                .put("createdAtMs", item.createdAtMs)

            val voicesObj = JSONObject()
            item.speakerVoices.forEach { (k, v) -> voicesObj.put(k, v) }
            obj.put("speakerVoices", voicesObj)

            val presetsObj = JSONObject()
            item.speakerPresetIds.forEach { (k, v) -> presetsObj.put(k, v) }
            obj.put("speakerPresetIds", presetsObj)

            arr.put(obj)
        }
        return arr.toString()
    }

    fun deserialize(raw: String?): List<CustomSeriesTemplate> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val name = obj.optString("name").trim()
                    val script = obj.optString("script")
                    if (name.isBlank()) continue

                    val voicesMap = linkedMapOf<String, String>()
                    obj.optJSONObject("speakerVoices")?.let { vObj ->
                        val keys = vObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            voicesMap[k] = vObj.optString(k)
                        }
                    }

                    val presetsMap = linkedMapOf<String, String>()
                    obj.optJSONObject("speakerPresetIds")?.let { pObj ->
                        val keys = pObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            presetsMap[k] = pObj.optString(k)
                        }
                    }

                    add(
                        CustomSeriesTemplate(
                            id = id,
                            name = name,
                            script = script,
                            speakerVoices = voicesMap,
                            speakerPresetIds = presetsMap,
                            ambienceBedId = obj.optString("ambienceBedId", "NONE").ifBlank { "NONE" },
                            openingStingId = obj.optString("openingStingId", "NONE").ifBlank { "NONE" },
                            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
