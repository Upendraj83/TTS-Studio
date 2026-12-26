package com.example.data

import com.example.engine.PronunciationRule
import com.example.engine.SynthesisResult
import com.example.engine.VoicePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/** Repository abstracting local Room persistence and exported audio file cleanup. */
class StudioRepository(private val db: StudioDatabase) {

    private val historyDao = db.historyDao()
    private val presetDao = db.customPresetDao()
    private val projectDao = db.projectDao()

    val history: Flow<List<HistoryEntity>> = historyDao.observeAll()

    val customPresets: Flow<List<VoicePreset>> = presetDao.observeAll().map { list ->
        list.map {
            VoicePreset(
                id = it.id,
                name = it.name,
                description = it.description,
                preferredLocale = it.preferredLocale,
                ratePercent = it.ratePercent,
                pitchPercent = it.pitchPercent,
                volumePercent = it.volumePercent,
                isCustom = true,
                voiceId = it.voiceId,
            )
        }
    }

    val projects: Flow<List<ProjectEntity>> = projectDao.observeAllProjects()

    fun observeProject(projectId: String): Flow<ProjectEntity?> = projectDao.observeProject(projectId)
    fun observeProjectLines(projectId: String): Flow<List<ProjectLineEntity>> = projectDao.observeLines(projectId)
    fun observePronunciationRules(projectId: String): Flow<List<PronunciationRule>> =
        projectDao.observeRules(projectId).map { list ->
            list.map { PronunciationRule(it.id, it.word, it.spoken, it.locale) }
        }

    suspend fun recordHistory(result: SynthesisResult, textPreview: String, title: String) {
        historyDao.insert(
            HistoryEntity(
                id = result.id,
                createdAtMs = System.currentTimeMillis(),
                title = title.take(64),
                textPreview = textPreview.trim().take(180),
                voiceLabel = result.voiceLabel,
                audioPath = result.audioPath,
                durationMs = result.durationMs,
                charCount = result.charCount,
                wordCount = result.wordCount,
                srtContent = result.srtContent,
                vttContent = result.vttContent,
                mode = result.mode,
                peakDbfs = result.mixStats.peakDbfs,
                rmsDbfs = result.mixStats.rmsDbfs,
            ),
        )
    }

    suspend fun deleteHistoryItem(item: HistoryEntity) {
        withContext(Dispatchers.IO) {
            runCatching { File(item.audioPath).delete() }
        }
        historyDao.deleteById(item.id)
    }

    suspend fun clearAllHistory(items: List<HistoryEntity>) {
        withContext(Dispatchers.IO) {
            items.forEach { runCatching { File(it.audioPath).delete() } }
        }
        historyDao.clearAll()
    }

    suspend fun saveCustomPreset(
        name: String,
        description: String,
        voiceId: String,
        locale: String,
        ratePercent: Int,
        pitchPercent: Int,
        volumePercent: Int,
    ): CustomPresetEntity {
        val entity = CustomPresetEntity(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            description = description.trim().ifBlank { "Custom saved studio preset" },
            voiceId = voiceId,
            preferredLocale = locale,
            ratePercent = ratePercent,
            pitchPercent = pitchPercent,
            volumePercent = volumePercent,
        )
        presetDao.insert(entity)
        return entity
    }

    suspend fun upsertPresetEntity(entity: CustomPresetEntity) {
        presetDao.insert(entity)
    }

    suspend fun getAllCustomPresetsOnce(): List<VoicePreset> =
        presetDao.getAllOnce().map {
            VoicePreset(
                id = it.id,
                name = it.name,
                description = it.description,
                preferredLocale = it.preferredLocale,
                ratePercent = it.ratePercent,
                pitchPercent = it.pitchPercent,
                volumePercent = it.volumePercent,
                isCustom = true,
                voiceId = it.voiceId,
            )
        }

    suspend fun deleteCustomPreset(id: String) = presetDao.deleteById(id)

    suspend fun createProject(name: String): ProjectEntity {
        val project = ProjectEntity(
            id = "proj_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "Untitled session" },
            updatedAtMs = System.currentTimeMillis(),
        )
        projectDao.upsertProject(project)
        return project
    }

    suspend fun saveProject(project: ProjectEntity) {
        projectDao.upsertProject(project.copy(updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun deleteProject(project: ProjectEntity) {
        withContext(Dispatchers.IO) {
            project.lastMixPath?.let { runCatching { File(it).delete() } }
        }
        projectDao.deleteProjectById(project.id)
    }

    suspend fun saveProjectLine(line: ProjectLineEntity) {
        projectDao.upsertLine(line)
    }

    suspend fun saveProjectLines(lines: List<ProjectLineEntity>) {
        if (lines.isNotEmpty()) projectDao.upsertLines(lines)
    }

    suspend fun deleteProjectLine(line: ProjectLineEntity) {
        withContext(Dispatchers.IO) {
            line.renderedTakePath?.let { runCatching { File(it).delete() } }
        }
        projectDao.deleteLineById(line.id)
    }

    suspend fun savePronunciationRule(projectId: String, rule: PronunciationRule) {
        projectDao.upsertRule(
            PronunciationRuleEntity(
                id = rule.id,
                projectId = projectId,
                word = rule.word.trim(),
                spoken = rule.spoken.trim(),
                locale = rule.locale.trim(),
            ),
        )
    }

    suspend fun deletePronunciationRule(ruleId: String) = projectDao.deleteRuleById(ruleId)

    suspend fun getAllProjectsOnce(): List<ProjectEntity> = projectDao.getAllProjectsOnce()

    suspend fun getLinesOnce(projectId: String): List<ProjectLineEntity> = projectDao.getLinesOnce(projectId)

    suspend fun getRulesOnce(projectId: String): List<PronunciationRule> =
        projectDao.getRulesOnce(projectId).map { PronunciationRule(it.id, it.word, it.spoken, it.locale) }

    suspend fun upsertProjectEntity(project: ProjectEntity) {
        projectDao.upsertProject(project)
    }

    suspend fun replaceProjectLinesAndRules(
        projectId: String,
        lines: List<ProjectLineEntity>,
        rules: List<PronunciationRule>,
    ) {
        projectDao.deleteLinesByProjectId(projectId)
        if (lines.isNotEmpty()) {
            projectDao.upsertLines(lines.map { it.copy(projectId = projectId) })
        }
        projectDao.deleteRulesByProjectId(projectId)
        if (rules.isNotEmpty()) {
            projectDao.upsertRules(
                rules.map {
                    PronunciationRuleEntity(
                        id = it.id,
                        projectId = projectId,
                        word = it.word.trim(),
                        spoken = it.spoken.trim(),
                        locale = it.locale.trim(),
                    )
                },
            )
        }
    }

    companion object {
        fun computeLineSignature(
            line: ProjectLineEntity,
            rules: List<PronunciationRule>,
            emotionConfig: com.example.engine.LineEmotionConfig = com.example.engine.LineEmotionConfig(),
            masteringStage: com.example.engine.LineMasteringStage = com.example.engine.LineMasteringStage(),
        ): String {
            val payload = buildString {
                append(line.text.trim()).append('|')
                append(line.voiceId).append('|')
                append(line.ratePercent).append('|')
                append(line.pitchPercent).append('|')
                append(line.volumePercent).append('|')
                append(emotionConfig.emotion.id).append('@').append(emotionConfig.clampedIntensity).append('|')
                append(masteringStage.signatureToken()).append('|')
                rules.sortedBy { it.word }.forEach {
                    append(it.word).append('=').append(it.spoken).append('@').append(it.locale).append(';')
                }
            }
            val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray())
            return digest.joinToString("") { "%02x".format(it) }.take(16)
        }

        fun parseSpeakerGains(json: String): Map<String, Float> {
            return runCatching {
                val obj = JSONObject(json)
                val map = mutableMapOf<String, Float>()
                obj.keys().forEach { key -> map[key] = obj.optDouble(key, 0.0).toFloat() }
                map
            }.getOrDefault(emptyMap())
        }

        fun serializeSpeakerGains(gains: Map<String, Float>): String {
            val obj = JSONObject()
            gains.forEach { (speaker, db) -> obj.put(speaker, db.toDouble()) }
            return obj.toString()
        }
    }
}
