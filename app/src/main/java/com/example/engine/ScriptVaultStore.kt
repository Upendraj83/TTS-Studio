package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class VaultCategory(val id: String, val label: String) {
    HORROR("horror", "ভূতের গল্প"),
    FAMILY("family", "পারিবারিক"),
    COMEDY("comedy", "হাসির"),
    MOTIVATION("motivation", "মোটিভেশনাল"),
    NEWS("news", "তথ্য/নিউজ"),
    OTHER("other", "অন্যান্য");

    companion object {
        fun fromId(raw: String?): VaultCategory =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: OTHER
    }
}

data class ScriptVaultItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val body: String,
    val category: VaultCategory = VaultCategory.FAMILY,
    val isDialogue: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
)

object ScriptVaultStore {
    const val PREFS_KEY = "script_vault_items_json"

    fun serialize(items: List<ScriptVaultItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("body", item.body)
                    .put("category", item.category.id)
                    .put("isDialogue", item.isDialogue)
                    .put("createdAtMs", item.createdAtMs),
            )
        }
        return arr.toString()
    }

    fun deserialize(raw: String?): List<ScriptVaultItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    val body = obj.optString("body").trim()
                    if (title.isBlank() && body.isBlank()) continue
                    add(
                        ScriptVaultItem(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = title.ifBlank { body.lineSequence().firstOrNull()?.take(36) ?: "Untitled Script" },
                            body = body,
                            category = VaultCategory.fromId(obj.optString("category")),
                            isDialogue = obj.optBoolean("isDialogue", false),
                            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
