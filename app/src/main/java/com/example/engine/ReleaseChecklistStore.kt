package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ReleaseStep(val key: String, val label: String) {
    SCRIPT("script", "Script Finalized"),
    CLEANED("cleaned", "Clean & Proofread"),
    VOICED("voiced", "Voice Rendered"),
    MASTERED("mastered", "Master & Polished"),
    SUBTITLES("subtitles", "SRT / Captions"),
    THUMBNAIL("thumbnail", "Cover Art PNG"),
    PROMO("promo", "Titles & Polls"),
    PUBLISHED("published", "Published Live"),
}

data class ReleaseEpisodePlan(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val platform: String = "YouTube",
    val targetDate: String = "Tomorrow",
    val notes: String = "",
    val completedSteps: Set<String> = emptySet(),
    val updatedAtMs: Long = System.currentTimeMillis(),
) {
    val progressFraction: Float
        get() = (completedSteps.size.toFloat() / ReleaseStep.entries.size.toFloat()).coerceIn(0f, 1f)

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt()
}

/**
 * Offline SharedPreferences JSON store for episode release checklists & scheduling.
 */
object ReleaseChecklistStore {
    const val PREFS_KEY = "release_checklist_plans_json"

    fun serialize(items: List<ReleaseEpisodePlan>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val stepsArr = JSONArray()
            item.completedSteps.forEach { stepsArr.put(it) }
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("platform", item.platform)
                    put("targetDate", item.targetDate)
                    put("notes", item.notes)
                    put("completedSteps", stepsArr)
                    put("updatedAtMs", item.updatedAtMs)
                },
            )
        }
        return arr.toString()
    }

    fun deserialize(raw: String?): List<ReleaseEpisodePlan> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val title = o.optString("title").trim()
                    if (title.isBlank()) continue
                    val stepsArr = o.optJSONArray("completedSteps")
                    val steps = buildSet {
                        if (stepsArr != null) {
                            for (j in 0 until stepsArr.length()) {
                                val k = stepsArr.optString(j).trim()
                                if (k.isNotEmpty()) add(k)
                            }
                        }
                    }
                    add(
                        ReleaseEpisodePlan(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = title,
                            platform = o.optString("platform", "YouTube"),
                            targetDate = o.optString("targetDate", "Tomorrow"),
                            notes = o.optString("notes", ""),
                            completedSteps = steps,
                            updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
