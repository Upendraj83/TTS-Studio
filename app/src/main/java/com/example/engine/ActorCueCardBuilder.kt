package com.example.engine

data class ActorCueLine(
    val index: Int,
    val speaker: String,
    val spokenText: String,
    val emotionBadge: String?,
    val pauseNote: String?,
    val fxNote: String?,
    val paceHint: String,
    val trickyWords: List<String>,
)

data class ActorCueCard(
    val speakers: List<String>,
    val lines: List<ActorCueLine>,
    val estimatedMinutes: Float,
)

/**
 * Pure-Kotlin builder producing a printable/shareable Voice Actor Delivery Cue Card
 * from Single Studio or Dialogue Lab scripts with emotion, pause, FX, pace, and tricky word cues.
 */
object ActorCueCardBuilder {

    private val speakerRegex = Regex("^\\[([^\\]]+)]\\s*:\\s*(.+)$")
    private val inlinePauseRegex = Regex("\\[pause(?:=|\\s+)([^\\]]+)]", RegexOption.IGNORE_CASE)
    private val fxTagRegex = Regex("(fx|morph|sfx|scene)=([a-zA-Z0-9_]+)", RegexOption.IGNORE_CASE)
    private val emotionKeywords = listOf("whisper", "excited", "dramatic", "sad", "angry", "calm", "fear", "happy")
    private val abbrevSet = setOf("ড.", "মো.", "নং", "কি.মি.", "SSC", "HSC", "BDT", "AI", "TTS", "CEO", "TV")

    fun build(script: String): ActorCueCard {
        val rawLines = script.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val speakers = linkedSetOf<String>()
        var totalWords = 0

        val items = rawLines.mapIndexed { idx, line ->
            val spMatch = speakerRegex.find(line)
            val speaker = spMatch?.groupValues?.get(1)?.trim().orEmpty().ifBlank { "Narrator" }
            speakers += speaker
            val body = spMatch?.groupValues?.get(2)?.trim() ?: line

            val lower = body.lowercase()
            val emotion = emotionKeywords.firstOrNull { lower.contains("[$it]") }?.replaceFirstChar { it.uppercase() }
                ?: when {
                    body.contains("!") -> "Energetic"
                    body.contains("?") -> "Curious / Upward"
                    body.contains("…") || body.contains("...") -> "Suspense / Soft"
                    else -> null
                }

            val pauses = inlinePauseRegex.findAll(body).map { it.groupValues[1].trim() }.toList()
            val pauseNote = if (pauses.isNotEmpty()) "Pause: ${pauses.joinToString(", ")}" else null

            val fxMatches = fxTagRegex.findAll(body).map { "${it.groupValues[1].uppercase()}: ${it.groupValues[2]}" }.toList()
            val fxNote = fxMatches.takeIf { it.isNotEmpty() }?.joinToString(" · ")

            val spoken = body
                .replace(Regex("\\[[^\\]]+]"), " ")
                .replace(fxTagRegex, " ")
                .replace(Regex("\\s+"), " ")
                .trim()

            val words = spoken.split(Regex("\\s+")).filter { it.isNotBlank() }
            totalWords += words.size

            val pace = when {
                emotion == "Suspense / Soft" || emotion == "Whisper" || emotion == "Dramatic" -> "Slow & Measured"
                words.size > 22 || emotion == "Excited" || emotion == "Energetic" -> "Brisk"
                else -> "Steady"
            }

            val tricky = words.filter { w ->
                val bare = w.trim('.', ',', '।', '!', '?', '"', '\'', '(', ')')
                bare.length >= 11 ||
                    bare.any { it.isDigit() || it in '০'..'৯' } ||
                    bare in abbrevSet ||
                    bare.contains("৳") || bare.contains("%")
            }.distinct().take(4)

            ActorCueLine(
                index = idx + 1,
                speaker = speaker,
                spokenText = spoken.ifBlank { body },
                emotionBadge = emotion,
                pauseNote = pauseNote,
                fxNote = fxNote,
                paceHint = pace,
                trickyWords = tricky,
            )
        }

        return ActorCueCard(
            speakers = speakers.toList(),
            lines = items,
            estimatedMinutes = totalWords / 135f,
        )
    }

    fun formatPlainText(card: ActorCueCard, speakerFilter: String? = null): String = buildString {
        appendLine("DIRECTOR'S VOICE CUE CARD")
        appendLine("Est. Read Time: ${"%.1f".format(card.estimatedMinutes)} min")
        appendLine("--------------------------------")
        val list = if (speakerFilter == null) card.lines else card.lines.filter { it.speaker == speakerFilter }
        list.forEach { ln ->
            appendLine("#${ln.index} [${ln.speaker}] · ${ln.paceHint}")
            ln.emotionBadge?.let { appendLine("   Mood: $it") }
            ln.pauseNote?.let { appendLine("   $it") }
            ln.fxNote?.let { appendLine("   FX: $it") }
            if (ln.trickyWords.isNotEmpty()) appendLine("   Watch words: ${ln.trickyWords.joinToString(", ")}")
            appendLine("   \"${ln.spokenText}\"")
            appendLine()
        }
    }.trimEnd()
}
