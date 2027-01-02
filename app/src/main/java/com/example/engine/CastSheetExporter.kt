package com.example.engine

/**
 * Generates a structured Series Cast Bible card listing every character's voice,
 * pacing, emotion, Acoustic FX, Voice Morph, and cloned speaker model binding.
 */
data class CastSheetEntry(
    val speaker: String,
    val voiceLabel: String,
    val localeTag: String,
    val ratePercent: Int,
    val pitchPercent: Int,
    val defaultEmotion: String,
    val acousticFilter: String,
    val voiceMorph: String,
    val lineCount: Int,
    val cloneModelName: String? = null,
)

object CastSheetExporter {

    fun buildEntries(
        lines: List<DialogueLine>,
        voices: List<DeviceVoiceInfo>,
        speakerCloneModels: Map<String, String>,
        clonedModels: List<ClonedSpeakerModel>,
    ): List<CastSheetEntry> {
        if (lines.isEmpty()) return emptyList()
        val voiceMap = voices.associateBy { it.id }
        val cloneMap = clonedModels.associateBy { it.id }
        return lines.groupBy { it.speaker.trim().ifBlank { "Speaker" } }.map { (speaker, group) ->
            val sample = group.first()
            val vInfo = voiceMap[sample.voiceId]
            val cloneName = speakerCloneModels[speaker]?.let { cloneMap[it]?.name }
            CastSheetEntry(
                speaker = speaker,
                voiceLabel = vInfo?.displayName ?: sample.voiceId.ifBlank { "Default" },
                localeTag = vInfo?.localeTag ?: "auto",
                ratePercent = sample.ratePercent,
                pitchPercent = sample.pitchPercent,
                defaultEmotion = sample.emotionConfig.emotion.label,
                acousticFilter = sample.acousticFilter.label,
                voiceMorph = sample.voiceMorph.label,
                lineCount = group.size,
                cloneModelName = cloneName,
            )
        }
    }

    fun formatAsShareText(
        seriesTitle: String,
        entries: List<CastSheetEntry>,
        ambienceBed: DramaAmbienceBed,
        openingSting: DramaSfxSting,
    ): String = buildString {
        appendLine("🎭 ${seriesTitle.ifBlank { "Audio Drama" }} — Series Cast Bible")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("Ambience: ${ambienceBed.label} · Opening SFX: ${openingSting.label}")
        appendLine()
        entries.forEachIndexed { idx, e ->
            appendLine("${idx + 1}. ${e.speaker} (${e.lineCount} line${if (e.lineCount == 1) "" else "s"})")
            appendLine("   • Voice: ${e.voiceLabel} [${e.localeTag}]")
            appendLine("   • Rate: ${e.ratePercent}% · Pitch: ${e.pitchPercent}% · Emotion: ${e.defaultEmotion}")
            appendLine("   • FX: ${e.acousticFilter} · Morph: ${e.voiceMorph}")
            if (!e.cloneModelName.isNullOrBlank()) {
                appendLine("   • Clone Model: ${e.cloneModelName}")
            }
            appendLine()
        }
        append("Exported from TTS+Voice Studio Pro+AI")
    }
}
