package com.example.engine

import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure Kotlin port of TTSStudioEngine's text metrics, dialogue parser,
 * pronunciation dictionary substitution, and SRT/VTT subtitle formatter.
 */
object TextAnalyzer {

    private val WORD_REGEX = Regex("\\b\\w+\\b")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val SENTENCE_SPLIT_REGEX = Regex("[.!?。！？।؟]+")
    private val CJK_REGEX = Regex("[\\u4e00-\\u9fff\\u3040-\\u309f\\u30a0-\\u30ff\\uac00-\\ud7af]")
    private val BRACKET_LINE_REGEX = Regex("^\\[(.*?)]\\s*:\\s*(.+)$")
    private val COLON_LINE_REGEX = Regex("^([^\\s:][^:]*?)\\s*:\\s*(.+)$")
    private val SIGNED_INT_REGEX = Regex("([+-]?\\d+)")
    private val PHRASE_SPLIT_REGEX = Regex("(?<=[.!?。！？])\\s+|\\n+")

    fun analyzeText(text: String, ratePercent: Int = 0): TextMetrics {
        val stripped = text.trim()
        if (stripped.isEmpty()) return TextMetrics()

        val charCount = stripped.length
        val charNoSpaces = WHITESPACE_REGEX.replace(stripped, "").length
        val words = WORD_REGEX.findAll(stripped).count()
        val cjkChars = CJK_REGEX.findAll(stripped).count()
        val wordCount = if (cjkChars > words * 2) max(words, cjkChars) else words
        val sentenceCount = max(
            1,
            SENTENCE_SPLIT_REGEX.split(stripped).count { it.trim().isNotEmpty() },
        )

        val rateModifier = (1.0 + ratePercent / 100.0).coerceAtLeast(0.35)
        val estimatedSeconds = if (wordCount > 0) {
            (wordCount / (150.0 * rateModifier)) * 60.0
        } else {
            0.0
        }

        // Automated Readability Index (ARI)
        val grade = if (wordCount >= 10) {
            val ari = 4.71 * (charNoSpaces.toDouble() / wordCount) +
                0.5 * (wordCount.toDouble() / sentenceCount) - 21.43
            when {
                ari < 6 -> "Elementary (Grade 1-5)"
                ari < 9 -> "Middle School (Grade 6-8)"
                ari < 12 -> "High School (Grade 9-11)"
                ari < 15 -> "College / Pro"
                else -> "Academic / Technical"
            }
        } else {
            "Short Phrase"
        }

        return TextMetrics(
            charCount = charCount,
            charCountNoSpaces = charNoSpaces,
            wordCount = wordCount,
            sentenceCount = sentenceCount,
            estimatedDurationSeconds = (estimatedSeconds * 100.0).roundToInt() / 100.0,
            readingGradeLevel = grade,
        )
    }

    /** Split text into natural sentence/phrase segments for subtitle generation. */
    fun splitPhrases(text: String): List<String> =
        PHRASE_SPLIT_REGEX.split(text.trim())
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    /**
     * Apply pronunciation rules (case-insensitive whole-word replacement)
     * scoped to the selected voice's locale.
     */
    fun applyPronunciation(
        text: String,
        rules: List<PronunciationRule>,
        voiceLocale: String,
    ): String {
        val normLocale = voiceLocale.lowercase(Locale.US)
        val langPrefix = normLocale.substringBefore('-')
        val activeRules = rules.filter { rule ->
            rule.word.isNotBlank() && rule.spoken.isNotBlank() && (
                rule.locale.isBlank() ||
                    rule.locale.lowercase(Locale.US) == normLocale ||
                    rule.locale.lowercase(Locale.US) == langPrefix
                )
        }.sortedByDescending { it.word.length }

        var output = text
        for (rule in activeRules) {
            val pattern = Regex("(?<!\\w)${Regex.escape(rule.word.trim())}(?!\\w)", RegexOption.IGNORE_CASE)
            output = pattern.replace(output, rule.spoken.trim())
        }
        return output
    }

    /** Parse multi-speaker dialogue scripts matching the repository syntax. */
    fun parseDialogueScript(
        scriptText: String,
        defaultVoiceId: String = "",
        speakerVoiceMap: Map<String, String> = emptyMap(),
    ): List<DialogueLine> {
        val lines = mutableListOf<DialogueLine>()
        for (rawLine in scriptText.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue

            val bracketMatch = BRACKET_LINE_REGEX.matchEntire(trimmed)
            if (bracketMatch != null) {
                val header = bracketMatch.groupValues[1].trim()
                val textContent = bracketMatch.groupValues[2].trim()
                val tokens = header.split("|").map { it.trim() }.filter { it.isNotEmpty() }
                val speaker = tokens.firstOrNull() ?: "Narrator"
                var voiceId = speakerVoiceMap[speaker] ?: defaultVoiceId
                var rate = 0
                var pitch = 0
                var volume = 0
                var pauseMs = 350
                var emotion = LineEmotion.NEUTRAL
                var customVoiceOverrideId: String? = null
                var sfxStingId: String? = null
                var sceneAmbienceId: String? = null
                var acousticFilter = AcousticFilter.NONE
                var voiceMorph = VoiceMorphEffect.NONE

                for (token in tokens.drop(1)) {
                    when {
                        token.startsWith("rate=", ignoreCase = true) ->
                            rate = parseSignedInt(token.substringAfter('='), 0).coerceIn(-50, 100)
                        token.startsWith("pitch=", ignoreCase = true) ->
                            pitch = parseSignedInt(token.substringAfter('='), 0).coerceIn(-50, 50)
                        token.startsWith("volume=", ignoreCase = true) ->
                            volume = parseSignedInt(token.substringAfter('='), 0).coerceIn(-50, 50)
                        token.startsWith("pause=", ignoreCase = true) ->
                            pauseMs = parseSignedInt(token.substringAfter('='), 350).coerceIn(0, 5000)
                        token.startsWith("emotion=", ignoreCase = true) ->
                            emotion = LineEmotion.fromId(token.substringAfter('=').trim())
                        token.startsWith("voice_override=", ignoreCase = true) ->
                            customVoiceOverrideId = token.substringAfter('=').trim().ifBlank { null }
                        token.startsWith("sfx=", ignoreCase = true) ->
                            sfxStingId = token.substringAfter('=').trim().ifBlank { null }
                        token.startsWith("scene=", ignoreCase = true) ->
                            sceneAmbienceId = token.substringAfter('=').trim().ifBlank { null }
                        token.startsWith("fx=", ignoreCase = true) ->
                            acousticFilter = AcousticFilter.fromId(token.substringAfter('=').trim())
                        token.startsWith("morph=", ignoreCase = true) ->
                            voiceMorph = VoiceMorphEffect.fromId(token.substringAfter('=').trim())
                        else -> voiceId = token
                    }
                }

                lines += DialogueLine(
                    id = UUID.randomUUID().toString(),
                    speaker = speaker,
                    text = textContent,
                    voiceId = customVoiceOverrideId ?: voiceId,
                    ratePercent = rate,
                    pitchPercent = pitch,
                    volumePercent = volume,
                    pauseAfterMs = pauseMs,
                    emotionConfig = LineEmotionConfig(emotion = emotion),
                    customVoiceOverrideId = customVoiceOverrideId,
                    sfxStingId = sfxStingId,
                    sceneAmbienceId = sceneAmbienceId,
                    acousticFilter = acousticFilter,
                    voiceMorph = voiceMorph,
                )
                continue
            }

            val colonMatch = COLON_LINE_REGEX.matchEntire(trimmed)
            if (colonMatch != null) {
                val speaker = colonMatch.groupValues[1].trim()
                val textContent = colonMatch.groupValues[2].trim()
                lines += DialogueLine(
                    id = UUID.randomUUID().toString(),
                    speaker = speaker,
                    text = textContent,
                    voiceId = speakerVoiceMap[speaker] ?: defaultVoiceId,
                )
                continue
            }

            lines += DialogueLine(
                id = UUID.randomUUID().toString(),
                speaker = "Narrator",
                text = trimmed,
                voiceId = speakerVoiceMap["Narrator"] ?: defaultVoiceId,
            )
        }
        return lines
    }

    /** Serialize structured dialogue turns back into editable script syntax for two-way sync. */
    fun formatDialogueScript(lines: List<DialogueLine>): String {
        return lines.joinToString("\n") { line ->
            val parts = mutableListOf(line.speaker.trim().ifBlank { "Speaker" })
            if (line.voiceId.isNotBlank()) parts += line.voiceId.trim()
            if (!line.customVoiceOverrideId.isNullOrBlank()) {
                parts += "voice_override=${line.customVoiceOverrideId.trim()}"
            }
            if (line.ratePercent != 0) parts += "rate=${formatSignedPercent(line.ratePercent)}"
            if (line.pitchPercent != 0) parts += "pitch=${formatSignedHz(line.pitchPercent)}"
            if (line.volumePercent != 0) parts += "volume=${formatSignedPercent(line.volumePercent)}"
            if (line.pauseAfterMs != 350) parts += "pause=${line.pauseAfterMs}"
            if (line.emotionConfig.emotion != LineEmotion.NEUTRAL) {
                parts += "emotion=${line.emotionConfig.emotion.id}"
            }
            if (!line.sfxStingId.isNullOrBlank() && line.sfxStingId != "none") {
                parts += "sfx=${line.sfxStingId.trim()}"
            }
            if (!line.sceneAmbienceId.isNullOrBlank() && line.sceneAmbienceId != "none") {
                parts += "scene=${line.sceneAmbienceId.trim()}"
            }
            if (line.acousticFilter != AcousticFilter.NONE) {
                parts += "fx=${line.acousticFilter.id}"
            }
            if (line.voiceMorph != VoiceMorphEffect.NONE) {
                parts += "morph=${line.voiceMorph.id}"
            }
            "[${parts.joinToString(" | ")}]: ${line.text.trim()}"
        }
    }

    /** Generate proportional subtitle cues from phrases when range events aren't available. */
    fun buildProportionalCues(
        text: String,
        totalDurationMs: Long,
        offsetMs: Long = 0L,
        speaker: String? = null,
    ): List<SubtitleCue> {
        val phrases = splitPhrases(text)
        if (phrases.isEmpty() || totalDurationMs <= 0L) return emptyList()

        val weights = phrases.map { max(1, it.length) }
        val totalWeight = weights.sum().toDouble()
        var cursor = offsetMs
        return phrases.mapIndexed { index, phrase ->
            val share = (totalDurationMs * (weights[index] / totalWeight)).toLong().coerceAtLeast(150L)
            val end = if (index == phrases.lastIndex) {
                offsetMs + totalDurationMs
            } else {
                (cursor + share).coerceAtMost(offsetMs + totalDurationMs)
            }
            val cue = SubtitleCue(
                startMs = cursor,
                endMs = end.coerceAtLeast(cursor + 1L),
                text = phrase,
                speaker = speaker,
            )
            cursor = cue.endMs
            cue
        }
    }

    /** Format cues into standard SubRip (.SRT) format. */
    fun formatSrt(cues: List<SubtitleCue>): String {
        val sb = StringBuilder()
        cues.sortedBy { it.startMs }.forEachIndexed { idx, cue ->
            sb.append(idx + 1).append('\n')
            sb.append(formatTimestamp(cue.startMs, comma = true))
            sb.append(" --> ")
            sb.append(formatTimestamp(cue.endMs, comma = true))
            sb.append('\n')
            if (!cue.speaker.isNullOrBlank()) {
                sb.append('[').append(cue.speaker).append("] ")
            }
            sb.append(cue.text.trim()).append("\n\n")
        }
        return sb.toString().trim()
    }

    /** Convert cues into standard WebVTT (.VTT) format. */
    fun formatVtt(cues: List<SubtitleCue>): String {
        val sb = StringBuilder("WEBVTT\n\n")
        cues.sortedBy { it.startMs }.forEach { cue ->
            sb.append(formatTimestamp(cue.startMs, comma = false))
            sb.append(" --> ")
            sb.append(formatTimestamp(cue.endMs, comma = false))
            sb.append('\n')
            if (!cue.speaker.isNullOrBlank()) {
                sb.append("<v ").append(cue.speaker).append('>').append(cue.text.trim())
            } else {
                sb.append(cue.text.trim())
            }
            sb.append("\n\n")
        }
        return sb.toString().trim()
    }

    fun formatTimestamp(ms: Long, comma: Boolean): String {
        val safe = ms.coerceAtLeast(0L)
        val hours = safe / 3_600_000L
        val minutes = (safe % 3_600_000L) / 60_000L
        val seconds = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        val sep = if (comma) ',' else '.'
        return String.format(Locale.US, "%02d:%02d:%02d%c%03d", hours, minutes, seconds, sep, millis)
    }

    /** Parse standard SubRip (.SRT) text back into time-coded SubtitleCue entries. */
    fun parseSrt(srt: String): List<SubtitleCue> {
        if (srt.isBlank()) return emptyList()
        val timeRegex = Regex("""(\d{2}:\d{2}:\d{2}[,.]\d{3})\s*-->\s*(\d{2}:\d{2}:\d{2}[,.]\d{3})""")
        val speakerRegex = Regex("""^\[([^\]]+)]\s*(.+)$""")
        val blocks = srt.trim().split(Regex("""\r?\n\s*\r?\n"""))
        return buildList {
            blocks.forEach { block ->
                val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
                if (lines.size < 2) return@forEach
                val timeLineIdx = lines.indexOfFirst { timeRegex.containsMatchIn(it) }
                if (timeLineIdx < 0 || timeLineIdx >= lines.lastIndex) return@forEach
                val match = timeRegex.find(lines[timeLineIdx]) ?: return@forEach
                val startMs = parseTimestampMs(match.groupValues[1])
                val endMs = parseTimestampMs(match.groupValues[2]).coerceAtLeast(startMs + 250L)
                val rawBody = lines.drop(timeLineIdx + 1).joinToString(" ").trim()
                if (rawBody.isEmpty()) return@forEach
                val spkMatch = speakerRegex.matchEntire(rawBody)
                if (spkMatch != null) {
                    add(
                        SubtitleCue(
                            startMs = startMs,
                            endMs = endMs,
                            text = spkMatch.groupValues[2].trim(),
                            speaker = spkMatch.groupValues[1].trim(),
                        ),
                    )
                } else {
                    add(SubtitleCue(startMs = startMs, endMs = endMs, text = rawBody))
                }
            }
        }
    }

    private fun parseTimestampMs(ts: String): Long {
        val norm = ts.replace(',', '.')
        val parts = norm.split(':', '.')
        if (parts.size != 4) return 0L
        val h = parts[0].toLongOrNull() ?: 0L
        val m = parts[1].toLongOrNull() ?: 0L
        val s = parts[2].toLongOrNull() ?: 0L
        val ms = parts[3].toLongOrNull() ?: 0L
        return h * 3_600_000L + m * 60_000L + s * 1_000L + ms
    }

    /** Build standard SubRip (.SRT) cues from a transcript containing optional [MM:SS] or [HH:MM:SS] timestamps. */
    fun buildSrtFromTranscript(transcript: String, fallbackDurationMs: Long = 30_000L): String {
        val clean = transcript.trim()
        if (clean.isEmpty()) return ""
        val stampRegex = Regex("""\[(?:(\d{1,2}):)?(\d{1,2}):(\d{2})]""")
        val rawLines = clean.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val timedEntries = mutableListOf<Triple<Long, String?, String>>()
        for (line in rawLines) {
            val match = stampRegex.find(line) ?: continue
            val h = match.groupValues[1].toLongOrNull() ?: 0L
            val m = match.groupValues[2].toLongOrNull() ?: 0L
            val s = match.groupValues[3].toLongOrNull() ?: 0L
            val startMs = (h * 3600L + m * 60L + s) * 1000L
            val body = line.removeRange(match.range).trim().trimStart('-', '–', ':', ' ')
            if (body.isEmpty()) continue
            val colonIdx = body.indexOf(':')
            val speaker = if (colonIdx in 1..28) body.substring(0, colonIdx).trim() else null
            val text = if (speaker != null) body.substring(colonIdx + 1).trim() else body
            if (text.isNotEmpty()) timedEntries.add(Triple(startMs, speaker, text))
        }
        val cues = if (timedEntries.isNotEmpty()) {
            timedEntries.mapIndexed { idx, (startMs, speaker, text) ->
                val nextStart = timedEntries.getOrNull(idx + 1)?.first
                val estEnd = if (nextStart != null && nextStart > startMs + 400L) {
                    nextStart
                } else {
                    startMs + (text.length * 65L).coerceIn(2500L, 8000L)
                }
                SubtitleCue(startMs = startMs, endMs = estEnd, text = text, speaker = speaker)
            }
        } else {
            val estTotal = fallbackDurationMs.coerceAtLeast((clean.length * 65L).coerceIn(4000L, 600_000L))
            buildProportionalCues(clean, estTotal)
        }
        return formatSrt(cues)
    }

    fun formatSignedPercent(value: Int): String = if (value >= 0) "+$value%" else "$value%"
    fun formatSignedHz(value: Int): String = if (value >= 0) "+${value}Hz" else "${value}Hz"
    fun formatSignedDb(value: Float): String = String.format(Locale.US, "%+.1f dB", value)

    fun formatShortDuration(ms: Long): String {
        val totalSec = (ms / 1000.0).coerceAtLeast(0.0)
        return if (totalSec >= 60.0) {
            val mins = (totalSec / 60).toInt()
            val secs = (totalSec % 60).toInt()
            String.format(Locale.US, "%d:%02d", mins, secs)
        } else {
            String.format(Locale.US, "%.1fs", totalSec)
        }
    }

    private fun parseSignedInt(raw: String, fallback: Int): Int =
        SIGNED_INT_REGEX.find(raw)?.groupValues?.get(1)?.toIntOrNull() ?: fallback
}
