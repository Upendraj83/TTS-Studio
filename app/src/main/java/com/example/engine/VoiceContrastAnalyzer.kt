package com.example.engine

import kotlin.math.abs

data class SpeakerContrastProfile(
    val speaker: String,
    val voiceId: String,
    val voiceLabel: String,
    val ratePercent: Int,
    val pitchPercent: Int,
    val fxLabel: String,
    val morphLabel: String,
    val lineCount: Int,
)

data class ContrastWarning(
    val speakerA: String,
    val speakerB: String,
    val separationScore: Int,
    val reason: String,
    val suggestion: String,
)

data class VoiceContrastReport(
    val overallScore: Int,
    val profiles: List<SpeakerContrastProfile>,
    val warnings: List<ContrastWarning>,
)

/**
 * Offline analyzer that inspects Dialogue Lab speakers and warns if any pair
 * shares nearly identical voice, pitch, rate, and FX settings.
 */
object VoiceContrastAnalyzer {

    fun analyze(
        lines: List<DialogueLine>,
        voices: List<DeviceVoiceInfo>,
    ): VoiceContrastReport {
        if (lines.isEmpty()) return VoiceContrastReport(100, emptyList(), emptyList())
        val voiceMap = voices.associateBy { it.id }
        val profiles = lines.groupBy { it.speaker.trim().ifBlank { "Speaker" } }
            .map { (speaker, group) ->
                val sample = group.first()
                SpeakerContrastProfile(
                    speaker = speaker,
                    voiceId = sample.voiceId,
                    voiceLabel = voiceMap[sample.voiceId]?.displayName ?: sample.voiceId.ifBlank { "Default" },
                    ratePercent = sample.ratePercent,
                    pitchPercent = sample.pitchPercent,
                    fxLabel = sample.acousticFilter.label,
                    morphLabel = sample.voiceMorph.label,
                    lineCount = group.size,
                )
            }

        if (profiles.size < 2) {
            return VoiceContrastReport(100, profiles, emptyList())
        }

        val warnings = mutableListOf<ContrastWarning>()
        var sumScore = 0
        var pairCount = 0

        for (i in 0 until profiles.size) {
            for (j in i + 1 until profiles.size) {
                val a = profiles[i]
                val b = profiles[j]
                val diffVoice = a.voiceId != b.voiceId || (a.voiceId.isBlank() && b.voiceId.isBlank() && false)
                val pitchGap = abs(a.pitchPercent - b.pitchPercent)
                val rateGap = abs(a.ratePercent - b.ratePercent)
                val diffFx = a.fxLabel != b.fxLabel
                val diffMorph = a.morphLabel != b.morphLabel

                var score = 0
                if (diffVoice) score += 45
                score += (pitchGap * 2.2f).toInt().coerceAtMost(35)
                score += (rateGap * 1.1f).toInt().coerceAtMost(20)
                if (diffFx) score += 12
                if (diffMorph) score += 20
                val clamped = score.coerceIn(0, 100)
                sumScore += clamped
                pairCount++

                if (clamped < 48) {
                    val reason = if (!diffVoice) {
                        "Same voice (${a.voiceLabel}) with only ${pitchGap}% pitch gap and ${rateGap}% rate gap."
                    } else {
                        "Very similar pacing/pitch tuning (gap ${pitchGap}% pitch / ${rateGap}% rate)."
                    }
                    val suggestion = "Shift ${b.speaker}'s pitch by ${if (b.pitchPercent >= 0) "-12%" else "+12%"} or assign a different voice/morph."
                    warnings += ContrastWarning(
                        speakerA = a.speaker,
                        speakerB = b.speaker,
                        separationScore = clamped,
                        reason = reason,
                        suggestion = suggestion,
                    )
                }
            }
        }

        val overall = if (pairCount > 0) (sumScore / pairCount).coerceIn(0, 100) else 100
        return VoiceContrastReport(overall, profiles, warnings)
    }

    /** Automatically space out pitch/rate across speakers sharing similar tuning. */
    fun autoSeparateTurns(lines: List<DialogueLine>): List<DialogueLine> {
        val speakers = lines.map { it.speaker.trim().ifBlank { "Speaker" } }.distinct()
        if (speakers.size < 2) return lines
        val pitchOffsets = listOf(0, -14, 14, -8, 10, -18, 18)
        val rateOffsets = listOf(0, -6, 8, -10, 12, -4, 6)
        val map = speakers.mapIndexed { idx, spk ->
            spk to (pitchOffsets[idx % pitchOffsets.size] to rateOffsets[idx % rateOffsets.size])
        }.toMap()
        return lines.map { line ->
            val spk = line.speaker.trim().ifBlank { "Speaker" }
            val (p, r) = map[spk] ?: (0 to 0)
            line.copy(
                pitchPercent = p.coerceIn(-45, 45),
                ratePercent = r.coerceIn(-35, 50),
            )
        }
    }
}
