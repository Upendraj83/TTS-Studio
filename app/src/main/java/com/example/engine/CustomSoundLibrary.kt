package com.example.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** User-imported reusable sound asset (either a looping ambience bed or a one-shot SFX sting). */
data class CustomSoundItem(
    val id: String,
    val name: String,
    val filePath: String,
    val isAmbience: Boolean,
    val durationMs: Long = 0L,
)

/** Persistent SharedPreferences metadata store & file helper for imported user sounds. */
object CustomSoundStore {
    const val PREFS_KEY = "custom_sound_library_json"

    fun serialize(items: List<CustomSoundItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("filePath", item.filePath)
                    put("isAmbience", item.isAmbience)
                    put("durationMs", item.durationMs)
                },
            )
        }
        return array.toString()
    }

    fun deserialize(rawJson: String?): List<CustomSoundItem> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(rawJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val path = obj.optString("filePath").trim()
                    if (path.isEmpty() || !File(path).exists()) continue
                    val name = obj.optString("name").trim().ifBlank { "Custom Sound" }
                    add(
                        CustomSoundItem(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString().take(8) },
                            name = name,
                            filePath = path,
                            isAmbience = obj.optBoolean("isAmbience", true),
                            durationMs = obj.optLong("durationMs", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /** Copy an audio URI picked via OpenDocument into internal app storage and return its local file & display name. */
    fun copyUriToLibrary(context: Context, uri: Uri): Pair<File, String> {
        val dir = File(context.filesDir, "custom_sounds").apply { mkdirs() }
        val displayName = resolveDisplayName(context, uri)
            .substringBeforeLast('.')
            .trim()
            .ifBlank { "Custom Sound" }
        val ext = resolveDisplayName(context, uri)
            .substringAfterLast('.', missingDelimiterValue = "audio")
            .lowercase()
            .takeIf { it in setOf("wav", "mp3", "m4a", "ogg", "aac", "flac") }
            ?: "m4a"
        val dest = File(dir, "snd_${UUID.randomUUID().toString().take(8)}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Could not read selected audio file.")
        return dest to displayName
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx).orEmpty()
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/').orEmpty()
    }
}
