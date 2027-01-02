package com.example.engine

import org.json.JSONArray
import org.json.JSONObject

data class StudioBackupBundle(
    val customCharacters: List<CustomCharacter> = emptyList(),
    val seriesTemplates: List<CustomSeriesTemplate> = emptyList(),
    val scriptVaultItems: List<ScriptVaultItem> = emptyList(),
    val pronunciationRules: List<PronunciationRule> = emptyList(),
    val exportedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Exports and imports a single portable JSON backup of user-authored studio assets:
 * custom characters, series templates, script vault items, and pronunciation dictionary.
 */
object StudioBackupCodec {
    private const val BACKUP_FORMAT = "tts_studio_backup_v1"

    fun encode(bundle: StudioBackupBundle): String {
        val root = JSONObject()
            .put("format", BACKUP_FORMAT)
            .put("exportedAtMs", bundle.exportedAtMs)
            .put("customCharacters", JSONArray(CustomCharacterStore.serialize(bundle.customCharacters)))
            .put("seriesTemplates", JSONArray(MySeriesTemplateStore.serialize(bundle.seriesTemplates)))
            .put("scriptVaultItems", JSONArray(ScriptVaultStore.serialize(bundle.scriptVaultItems)))
            .put("pronunciationRules", JSONArray(GlobalPronunciationStore.serialize(bundle.pronunciationRules)))
        return root.toString(2)
    }

    fun decode(rawJson: String): StudioBackupBundle {
        val root = JSONObject(rawJson.trim())
        val chars = root.optJSONArray("customCharacters")?.toString()
            ?.let { CustomCharacterStore.deserialize(it) }.orEmpty()
        val series = root.optJSONArray("seriesTemplates")?.toString()
            ?.let { MySeriesTemplateStore.deserialize(it) }.orEmpty()
        val vault = root.optJSONArray("scriptVaultItems")?.toString()
            ?.let { ScriptVaultStore.deserialize(it) }.orEmpty()
        val rules = root.optJSONArray("pronunciationRules")?.toString()
            ?.let { GlobalPronunciationStore.deserialize(it) }.orEmpty()
        return StudioBackupBundle(
            customCharacters = chars,
            seriesTemplates = series,
            scriptVaultItems = vault,
            pronunciationRules = rules,
            exportedAtMs = root.optLong("exportedAtMs", System.currentTimeMillis()),
        )
    }
}
