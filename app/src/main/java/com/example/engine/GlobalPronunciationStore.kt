package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

/**
 * Persistence, preset, and precedence-merge helpers for the global pronunciation dictionary
 * shared across Single Studio, Dialogue Lab, and Project Timeline renders.
 */
object GlobalPronunciationStore {

    const val PREFS_KEY = "global_pronunciation_json"

    val starterPresets: List<PronunciationRule> = listOf(
        PronunciationRule(id = "preset_ai", word = "AI", spoken = "A I", locale = ""),
        PronunciationRule(id = "preset_tts", word = "TTS", spoken = "text to speech", locale = ""),
        PronunciationRule(id = "preset_api", word = "API", spoken = "A P I", locale = ""),
        PronunciationRule(id = "preset_bd", word = "BD", spoken = "Bangladesh", locale = ""),
        PronunciationRule(id = "preset_dr", word = "Dr.", spoken = "Doctor", locale = "en"),
        PronunciationRule(id = "preset_dhaka_bn", word = "BD", spoken = "বাংলাদেশ", locale = "bn-BD"),
    )

    val banglaPronunciationPack: List<PronunciationRule> = listOf(
        PronunciationRule(id = "bn_dr", word = "ড.", spoken = "ডাক্তার", locale = "bn-BD"),
        PronunciationRule(id = "bn_prof", word = "প্রফেসর", spoken = "অধ্যাপক", locale = "bn-BD"),
        PronunciationRule(id = "bn_md", word = "মো.", spoken = "মোহাম্মদ", locale = "bn-BD"),
        PronunciationRule(id = "bn_km", word = "কি.মি.", spoken = "কিলোমিটার", locale = "bn-BD"),
        PronunciationRule(id = "bn_no", word = "নং", spoken = "নম্বর", locale = "bn-BD"),
        PronunciationRule(id = "bn_bdt", word = "BDT", spoken = "টাকা", locale = "bn-BD"),
        PronunciationRule(id = "bn_ssc", word = "SSC", spoken = "এস এস সি", locale = "bn-BD"),
        PronunciationRule(id = "bn_hsc", word = "HSC", spoken = "এইচ এস সি", locale = "bn-BD"),
        PronunciationRule(id = "bn_du", word = "ঢাবি", spoken = "ঢাকা বিশ্ববিদ্যালয়", locale = "bn-BD"),
        PronunciationRule(id = "bn_buet", word = "বুয়েট", spoken = "বাংলাদেশ প্রকৌশল বিশ্ববিদ্যালয়", locale = "bn-BD"),
        PronunciationRule(id = "bn_ai", word = "AI", spoken = "এ আই", locale = "bn-BD"),
        PronunciationRule(id = "bn_tv", word = "TV", spoken = "টিভি", locale = "bn-BD"),
        PronunciationRule(id = "bn_sms", word = "SMS", spoken = "এস এম এস", locale = "bn-BD"),
        PronunciationRule(id = "bn_eg", word = "ইং", spoken = "ইংরেজি", locale = "bn-BD"),
        PronunciationRule(id = "bn_num_1", word = "৳", spoken = "টাকা ", locale = "bn-BD"),
    )

    fun serialize(rules: List<PronunciationRule>): String {
        val array = JSONArray()
        rules.forEach { rule ->
            array.put(
                JSONObject().apply {
                    put("id", rule.id)
                    put("word", rule.word)
                    put("spoken", rule.spoken)
                    put("locale", rule.locale)
                },
            )
        }
        return array.toString()
    }

    fun deserialize(rawJson: String?): List<PronunciationRule> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(rawJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val word = obj.optString("word").trim()
                    val spoken = obj.optString("spoken").trim()
                    if (word.isEmpty() || spoken.isEmpty()) continue
                    val id = obj.optString("id").ifBlank { UUID.randomUUID().toString().take(8) }
                    val locale = obj.optString("locale").trim()
                    add(PronunciationRule(id = id, word = word, spoken = spoken, locale = locale))
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Merges global and project-scoped pronunciation rules.
     * Project rules take precedence when the normalized (word + locale) key matches.
     */
    fun mergeRules(
        globalRules: List<PronunciationRule>,
        projectRules: List<PronunciationRule>,
    ): List<PronunciationRule> {
        if (globalRules.isEmpty()) return projectRules
        if (projectRules.isEmpty()) return globalRules
        val projectKeys = projectRules.map { ruleKey(it) }.toSet()
        return projectRules + globalRules.filterNot { ruleKey(it) in projectKeys }
    }

    private fun ruleKey(rule: PronunciationRule): String =
        "${rule.word.trim().lowercase(Locale.US)}|${rule.locale.trim().lowercase(Locale.US)}"

    fun mergeStarterPresets(existing: List<PronunciationRule>): List<PronunciationRule> {
        val existingKeys = existing.map { ruleKey(it) }.toSet()
        val toAdd = starterPresets.filterNot { ruleKey(it) in existingKeys }.map {
            it.copy(id = "global_${UUID.randomUUID().toString().take(8)}")
        }
        return existing + toAdd
    }

    fun mergeBanglaPack(existing: List<PronunciationRule>): Pair<List<PronunciationRule>, Int> {
        val existingKeys = existing.map { ruleKey(it) }.toSet()
        val toAdd = banglaPronunciationPack.filterNot { ruleKey(it) in existingKeys }.map {
            it.copy(id = "bn_${UUID.randomUUID().toString().take(8)}")
        }
        return (existing + toAdd) to toAdd.size
    }

    /**
     * Merges imported rules into existing rules by normalized (word + locale) key.
     * Matching keys are updated in place; new entries are prepended.
     */
    fun mergeImportedRules(
        existing: List<PronunciationRule>,
        imported: List<PronunciationRule>,
    ): Triple<List<PronunciationRule>, Int, Int> {
        if (imported.isEmpty()) return Triple(existing, 0, 0)
        val mergedByKey = LinkedHashMap<String, PronunciationRule>()
        existing.forEach { mergedByKey[ruleKey(it)] = it }
        var added = 0
        var updated = 0
        imported.forEach { raw ->
            val word = raw.word.trim()
            val spoken = raw.spoken.trim()
            if (word.isEmpty() || spoken.isEmpty()) return@forEach
            val clean = PronunciationRule(
                id = raw.id.ifBlank { "global_${UUID.randomUUID().toString().take(8)}" },
                word = word,
                spoken = spoken,
                locale = raw.locale.trim(),
            )
            val key = ruleKey(clean)
            val prev = mergedByKey[key]
            if (prev != null) {
                mergedByKey[key] = clean.copy(id = prev.id)
                updated++
            } else {
                mergedByKey[key] = clean
                added++
            }
        }
        return Triple(mergedByKey.values.toList(), added, updated)
    }
}
