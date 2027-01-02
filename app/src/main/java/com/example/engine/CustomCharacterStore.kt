package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class CharacterAgeGroup(
    val id: String,
    val label: String,
    val defaultRateOffset: Int,
    val defaultPitchOffset: Int,
) {
    CHILD("child", "শিশু (Child)", 10, 34),
    YOUTH("youth", "তরুণ (Youth)", 6, 4),
    ADULT("adult", "প্রাপ্তবয়স্ক (Adult)", -4, -6),
    ELDER("elder", "বয়স্ক (Elder)", -20, -20);

    companion object {
        fun fromId(raw: String?): CharacterAgeGroup =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: ADULT
    }
}

/** User-created custom family or story character saved persistently on device. */
data class CustomCharacter(
    val id: String,
    val name: String,
    val role: String,
    val ageGroup: CharacterAgeGroup = CharacterAgeGroup.ADULT,
    val gender: String = "Male",
    val localeTag: String = "bn-BD",
    val ratePercent: Int = 0,
    val pitchPercent: Int = 0,
    val volumePercent: Int = 2,
    val sampleText: String = "নমস্কার! আমি আজকের গল্পের একটি নতুন চরিত্র।",
) {
    fun toNeuralVoiceProfile(): NeuralVoiceProfile {
        val initials = name.trim().split(Regex("\\s+")).take(2).joinToString("") {
            it.firstOrNull()?.toString().orEmpty()
        }.ifBlank { "চ" }
        val accent = if (localeTag.startsWith("bn", ignoreCase = true)) AccentTag.BENGALI else AccentTag.AMERICAN
        return NeuralVoiceProfile(
            id = "custom_char_$id",
            name = name,
            initials = initials,
            roleTitle = "$role · ${ageGroup.label}",
            tagline = "Custom saved character ($gender, $localeTag)",
            accent = accent,
            localeTag = localeTag,
            tones = listOf(EmotionalTone.WARM, EmotionalTone.STORYTELLING),
            bestFor = listOf("Custom", role, ageGroup.label, "BD Family"),
            previewSampleText = sampleText,
            ratePercent = ratePercent,
            pitchPercent = pitchPercent,
            volumePercent = volumePercent,
            qualityBadge = "Custom",
            colorSlot = kotlin.math.abs(id.hashCode()) % 5,
            signatureWaveform = listOf(0.24f, 0.56f, 0.78f, 0.44f, 0.72f, 0.64f, 0.80f, 0.50f, 0.70f, 0.62f, 0.76f, 0.48f, 0.60f, 0.42f, 0.30f, 0.18f),
            gender = gender,
        )
    }

    fun toDialogueCastPreset(): DialogueCastPreset =
        DialogueCastPreset.fromNeuralProfile(toNeuralVoiceProfile()).copy(sourceTag = "Custom")
}

object CustomCharacterStore {
    const val PREFS_KEY = "custom_characters_json"

    fun serialize(items: List<CustomCharacter>): String {
        val array = JSONArray()
        items.forEach { c ->
            array.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("role", c.role)
                    put("ageGroup", c.ageGroup.id)
                    put("gender", c.gender)
                    put("localeTag", c.localeTag)
                    put("ratePercent", c.ratePercent)
                    put("pitchPercent", c.pitchPercent)
                    put("volumePercent", c.volumePercent)
                    put("sampleText", c.sampleText)
                },
            )
        }
        return array.toString()
    }

    fun deserialize(rawJson: String?): List<CustomCharacter> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(rawJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    if (name.isEmpty()) continue
                    add(
                        CustomCharacter(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString().take(8) },
                            name = name,
                            role = obj.optString("role").trim().ifBlank { "পরিবারের সদস্য" },
                            ageGroup = CharacterAgeGroup.fromId(obj.optString("ageGroup")),
                            gender = obj.optString("gender").ifBlank { "Male" },
                            localeTag = obj.optString("localeTag").ifBlank { "bn-BD" },
                            ratePercent = obj.optInt("ratePercent", 0).coerceIn(-50, 50),
                            pitchPercent = obj.optInt("pitchPercent", 0).coerceIn(-45, 45),
                            volumePercent = obj.optInt("volumePercent", 0).coerceIn(-30, 30),
                            sampleText = obj.optString("sampleText").ifBlank { "নমস্কার! আমি আজকের গল্পের একটি নতুন চরিত্র।" },
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Merge imported characters into [existing] by matching ID or case-insensitive name.
     * Returns (mergedList, addedCount, updatedCount).
     */
    fun mergeImported(
        existing: List<CustomCharacter>,
        imported: List<CustomCharacter>,
    ): Triple<List<CustomCharacter>, Int, Int> {
        if (imported.isEmpty()) return Triple(existing, 0, 0)
        val merged = existing.toMutableList()
        var added = 0
        var updated = 0
        imported.forEach { incoming ->
            val matchIdx = merged.indexOfFirst {
                it.id == incoming.id || it.name.equals(incoming.name, ignoreCase = true)
            }
            if (matchIdx >= 0) {
                merged[matchIdx] = incoming.copy(id = merged[matchIdx].id)
                updated++
            } else {
                merged.add(0, incoming)
                added++
            }
        }
        return Triple(merged, added, updated)
    }
}
