package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class SnippetCategory(val label: String) {
    INTRO("Intro"),
    OUTRO("Outro"),
    DISCLAIMER("Disclaimer"),
    SPONSOR("Sponsor Plug"),
    SOCIAL("Social / Link"),
}

data class BrandSnippetItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: SnippetCategory,
    val body: String,
)

/**
 * SharedPreferences-backed vault for reusable show intros, outros, disclaimers,
 * sponsor plugs, and social links (leaves Room v1 schema unchanged).
 */
object BrandSnippetStore {
    const val PREFS_KEY = "brand_snippets_v1_json"

    fun serialize(items: List<BrandSnippetItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("category", item.category.name)
                    put("body", item.body)
                },
            )
        }
        return arr.toString()
    }

    fun deserialize(raw: String?): List<BrandSnippetItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    val body = obj.optString("body").trim()
                    if (title.isBlank() || body.isBlank()) continue
                    val cat = runCatching {
                        SnippetCategory.valueOf(obj.optString("category", SnippetCategory.INTRO.name))
                    }.getOrDefault(SnippetCategory.INTRO)
                    add(
                        BrandSnippetItem(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = title,
                            category = cat,
                            body = body,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
