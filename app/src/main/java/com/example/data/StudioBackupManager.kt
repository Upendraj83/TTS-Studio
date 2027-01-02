package com.example.data

import com.example.engine.ClonedSpeakerModel
import com.example.engine.GlobalPronunciationStore
import com.example.engine.LineEmotion
import com.example.engine.LineEmotionConfig
import com.example.engine.LineMasteringStage
import com.example.engine.LivePhraseEntry
import com.example.engine.LivePhrasebookStore
import com.example.engine.PronunciationRule
import com.example.engine.VoiceCloningEngine
import com.example.engine.VoicePreset
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Serializes & restores studio projects (lines, gains, pronunciation rules) and custom presets as JSON. */
object StudioBackupManager {

    fun serializeLines(
        lines: List<ProjectLineEntity>,
        emotions: Map<String, LineEmotionConfig> = emptyMap(),
        masteringStages: Map<String, LineMasteringStage> = emptyMap(),
    ): String {
        val arr = JSONArray()
        lines.sortedBy { it.orderIndex }.forEach { l ->
            val emo = emotions[l.id] ?: LineEmotionConfig()
            val stage = masteringStages[l.id]
            arr.put(
                JSONObject().apply {
                    put("id", l.id)
                    put("orderIndex", l.orderIndex)
                    put("speaker", l.speaker)
                    put("text", l.text)
                    put("voiceId", l.voiceId)
                    put("ratePercent", l.ratePercent)
                    put("pitchPercent", l.pitchPercent)
                    put("volumePercent", l.volumePercent)
                    put("pauseAfterMs", l.pauseAfterMs)
                    if (emo.emotion != LineEmotion.NEUTRAL || emo.clampedIntensity != 70) {
                        put("emotion", emo.emotion.id)
                        put("emotionIntensity", emo.clampedIntensity)
                    }
                    if (stage != null && !stage.isDefault) {
                        put("masteringStage", stage.toJson())
                    }
                },
            )
        }
        return arr.toString()
    }

    fun deserializeLines(projectId: String, json: String): List<ProjectLineEntity> {
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ProjectLineEntity(
                    id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                    projectId = projectId,
                    orderIndex = o.optInt("orderIndex", i),
                    speaker = o.optString("speaker", "Narrator"),
                    text = o.optString("text", ""),
                    voiceId = o.optString("voiceId", "en-US"),
                    ratePercent = o.optInt("ratePercent", 0),
                    pitchPercent = o.optInt("pitchPercent", 0),
                    volumePercent = o.optInt("volumePercent", 0),
                    pauseAfterMs = o.optInt("pauseAfterMs", 350),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun deserializeLineEmotionsFromLinesJson(json: String): Map<String, LineEmotionConfig> {
        return runCatching {
            val arr = JSONArray(json)
            val result = mutableMapOf<String, LineEmotionConfig>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                val emoRaw = o.optString("emotion")
                if (id.isNotBlank() && emoRaw.isNotBlank()) {
                    result[id] = LineEmotionConfig(
                        emotion = LineEmotion.fromId(emoRaw),
                        intensityPercent = o.optInt("emotionIntensity", 70).coerceIn(0, 100),
                    )
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun deserializeLineMasteringStagesFromLinesJson(json: String): Map<String, LineMasteringStage> {
        return runCatching {
            val arr = JSONArray(json)
            val result = mutableMapOf<String, LineMasteringStage>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                val stageObj = o.optJSONObject("masteringStage")
                if (id.isNotBlank() && stageObj != null) {
                    result[id] = LineMasteringStage.fromJson(stageObj)
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun serializeRules(rules: List<PronunciationRule>): String {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("word", r.word)
                    put("spoken", r.spoken)
                    put("locale", r.locale)
                },
            )
        }
        return arr.toString()
    }

    fun deserializeRules(json: String): List<PronunciationRule> {
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val word = o.optString("word").trim()
                val spoken = o.optString("spoken").trim()
                if (word.isEmpty() || spoken.isEmpty()) null
                else PronunciationRule(
                    id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                    word = word,
                    spoken = spoken,
                    locale = o.optString("locale", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    data class FullBackup(
        val projects: List<Triple<ProjectEntity, List<ProjectLineEntity>, List<PronunciationRule>>>,
        val presets: List<VoicePreset>,
        val globalPronunciationRules: List<PronunciationRule> = emptyList(),
        val livePhrasebook: List<LivePhraseEntry> = emptyList(),
        val clonedModels: List<ClonedSpeakerModel> = emptyList(),
    )

    fun exportFullBackupJson(
        projects: List<Triple<ProjectEntity, List<ProjectLineEntity>, List<PronunciationRule>>>,
        presets: List<VoicePreset>,
        emotions: Map<String, LineEmotionConfig> = emptyMap(),
        masteringStages: Map<String, LineMasteringStage> = emptyMap(),
        globalPronunciationRules: List<PronunciationRule> = emptyList(),
        livePhrasebook: List<LivePhraseEntry> = emptyList(),
        clonedModels: List<ClonedSpeakerModel> = emptyList(),
    ): String {
        val root = JSONObject()
        root.put("format", "tts_studio_backup_v2")
        root.put("exportedAtMs", System.currentTimeMillis())

        val projArr = JSONArray()
        projects.forEach { (proj, lines, rules) ->
            projArr.put(
                JSONObject().apply {
                    put("id", proj.id)
                    put("name", proj.name)
                    put("updatedAtMs", proj.updatedAtMs)
                    put("speakerGainsJson", proj.speakerGainsJson)
                    put("linesJson", serializeLines(lines, emotions, masteringStages))
                    put("rulesJson", serializeRules(rules))
                },
            )
        }
        root.put("projects", projArr)

        val presetArr = JSONArray()
        presets.filter { it.isCustom }.forEach { p ->
            presetArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("description", p.description)
                    put("voiceId", p.voiceId ?: "")
                    put("preferredLocale", p.preferredLocale)
                    put("ratePercent", p.ratePercent)
                    put("pitchPercent", p.pitchPercent)
                    put("volumePercent", p.volumePercent)
                },
            )
        }
        root.put("presets", presetArr)
        root.put("globalPronunciationRules", JSONArray(GlobalPronunciationStore.serialize(globalPronunciationRules)))
        root.put("livePhrasebook", JSONArray(LivePhrasebookStore.serialize(livePhrasebook)))
        root.put("clonedModels", JSONArray(VoiceCloningEngine.serializeModels(clonedModels)))
        return root.toString(2)
    }

    fun parseFullBackupJson(json: String): FullBackup {
        val root = JSONObject(json)
        val projects = mutableListOf<Triple<ProjectEntity, List<ProjectLineEntity>, List<PronunciationRule>>>()
        val projArr = root.optJSONArray("projects") ?: JSONArray()
        for (i in 0 until projArr.length()) {
            val o = projArr.getJSONObject(i)
            val id = o.optString("id").ifBlank { "proj_${UUID.randomUUID().toString().take(8)}" }
            val entity = ProjectEntity(
                id = id,
                name = o.optString("name", "Imported Project").ifBlank { "Imported Project" },
                updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis()),
                speakerGainsJson = o.optString("speakerGainsJson", "{}").ifBlank { "{}" },
            )
            val lines = deserializeLines(id, o.optString("linesJson", "[]"))
            val rules = deserializeRules(o.optString("rulesJson", "[]"))
            projects += Triple(entity, lines, rules)
        }

        val presets = mutableListOf<VoicePreset>()
        val presetArr = root.optJSONArray("presets") ?: JSONArray()
        for (i in 0 until presetArr.length()) {
            val o = presetArr.getJSONObject(i)
            presets += VoicePreset(
                id = o.optString("id").ifBlank { "custom_${UUID.randomUUID().toString().take(8)}" },
                name = o.optString("name", "Imported Preset").ifBlank { "Imported Preset" },
                description = o.optString("description", ""),
                preferredLocale = o.optString("preferredLocale", "en-US"),
                ratePercent = o.optInt("ratePercent", 0),
                pitchPercent = o.optInt("pitchPercent", 0),
                volumePercent = o.optInt("volumePercent", 0),
                isCustom = true,
                voiceId = o.optString("voiceId").ifBlank { null },
            )
        }
        val globalRules = GlobalPronunciationStore.deserialize(root.optJSONArray("globalPronunciationRules")?.toString())
        val phrasebook = LivePhrasebookStore.deserialize(root.optJSONArray("livePhrasebook")?.toString())
        val clonedModels = root.optJSONArray("clonedModels")?.toString()?.let {
            VoiceCloningEngine.deserializeModels(it)
        }.orEmpty()

        return FullBackup(
            projects = projects,
            presets = presets,
            globalPronunciationRules = globalRules,
            livePhrasebook = phrasebook,
            clonedModels = clonedModels,
        )
    }
}
