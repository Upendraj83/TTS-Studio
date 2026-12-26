package com.example.firebase

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.LiveServerGoAway
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.example.data.ProjectLineEntity
import com.example.engine.ChapterMarker
import com.example.engine.CloneAiAnalysis
import com.example.engine.ImpulseResponsePreset
import com.example.engine.LineDirectionSuggestion
import com.example.engine.LineEmotion
import com.example.engine.ParametricEqPreset
import com.example.engine.ProjectShowNotes
import com.example.engine.SubtitleCue
import com.example.engine.TimelineDirectionPlan
import com.example.engine.VoiceAiInsight
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Transcription
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.util.UUID

private const val TAG = "GeminiAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_INLINE_AUDIO_BYTES = 18 * 1024 * 1024 // Stay safely under 20 MB

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeneratedMusicAsset(
    val id: String,
    val file: File,
    val mimeType: String,
    val modelId: String,
    val textNotes: String,
)

/**
 * Firebase AI Logic service powering audio transcription (gemini-4-hydrogen with
 * gemini-3.5-flash-lite failover), real-time voice conversations (gemini-4-live),
 * and music generation (lyria-4 / lyria-3.5 / lyria-3-clip-preview).
 */
@OptIn(PublicPreviewAPI::class)
class GeminiAiService(private val exportsDir: File) {

    private fun createGeneralModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryTranscribeModel by lazy {
        createGeneralModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTranscribeModel by lazy {
        createGeneralModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val voiceAnalysisSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string(description = "Concise 1-2 sentence description of vocal timbre, resonance, and energy."),
                "detectedLanguage" to Schema.string(description = "Detected spoken language and accent region (e.g. English US, Bengali IN)."),
                "speakingStyle" to Schema.string(description = "Short speaking style descriptor (e.g. Warm conversational, Crisp broadcast)."),
                "suggestedTone" to Schema.enumeration(
                    values = listOf("Warm", "Energetic", "Calm", "Dramatic", "Authoritative", "Storytelling", "Futuristic"),
                    description = "Closest emotional tone category.",
                ),
                "recommendedRatePercent" to Schema.integer(description = "Recommended TTS rate offset between -35 and 35."),
                "recommendedPitchPercent" to Schema.integer(description = "Recommended TTS pitch offset between -30 and 30."),
            ),
        )
    }

    private fun createVoiceAnalysisModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = voiceAnalysisSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryVoiceAnalysisModel by lazy {
        createVoiceAnalysisModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackVoiceAnalysisModel by lazy {
        createVoiceAnalysisModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /** Stream verbatim audio transcription via Firebase AI Logic (gemini-4-hydrogen -> flash-lite failover). */
    suspend fun transcribeAudioStream(
        audioBytes: ByteArray,
        mimeType: String,
        includeTimestamps: Boolean,
        languageHint: String,
        onChunk: (accumulatedText: String) -> Unit,
    ): Pair<String, String> {
        require(audioBytes.isNotEmpty()) { "Selected audio file is empty." }
        require(audioBytes.size <= MAX_INLINE_AUDIO_BYTES) {
            "Audio file exceeds the 18 MB inline upload limit. Trim the clip and try again."
        }

        val instruction = buildString {
            append("Provide an accurate, clean verbatim transcription of the attached audio.")
            if (languageHint.isNotBlank()) {
                append(" Primary language hint: ${languageHint.trim()}.")
            }
            if (includeTimestamps) {
                append(" Include approximate [MM:SS] timestamps and speaker labels (e.g. Speaker 1:) when speakers change.")
            }
            append(" Output only the transcript with no preamble.")
        }

        val payload = content {
            inlineData(audioBytes, mimeType.ifBlank { "audio/wav" })
            text(instruction)
        }

        var usedModel = "gemini-4-hydrogen"
        val transcript = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onChunk(sb.toString())
                }
            }
            sb.toString().trim()
        }

        if (transcript.isBlank()) {
            throw IllegalStateException("Transcription returned empty text.")
        }
        return transcript to usedModel
    }

    /** Translate transcript or script text into [targetLanguage] while preserving speaker labels and timestamps. */
    suspend fun translateText(
        sourceText: String,
        targetLanguage: String,
    ): Pair<String, String> {
        require(sourceText.isNotBlank()) { "Nothing to translate." }
        require(targetLanguage.isNotBlank()) { "Pick a target language." }

        val prompt = buildString {
            append("Translate the following transcript faithfully into $targetLanguage. ")
            append("Preserve any [MM:SS] timestamps and speaker labels (e.g. Speaker 1: or Alice:) cleanly. ")
            append("Output only the translated text with no commentary.\n\n")
            append(sourceText.trim())
        }

        var usedModel = "gemini-4-hydrogen"
        val translated = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            model.generateContent(prompt).text.orEmpty().trim()
        }
        if (translated.isBlank()) {
            throw IllegalStateException("Translation returned empty text.")
        }
        return translated to usedModel
    }

    /** Generate a narration or multi-speaker dialogue script from a topic prompt. */
    suspend fun generateScript(
        topic: String,
        isDialogue: Boolean,
        tone: String,
        language: String,
        speakerCount: Int = 2,
    ): Pair<String, String> {
        require(topic.isNotBlank()) { "Enter a topic or idea for the script." }
        val localeTag = when (language.lowercase()) {
            "bengali" -> "bn-IN"
            "hindi" -> "hi-IN"
            "spanish" -> "es-ES"
            "french" -> "fr-FR"
            "japanese" -> "ja-JP"
            else -> "en-US"
        }
        val prompt = if (isDialogue) {
            """
            Write an engaging, natural ${tone.lowercase()} multi-speaker script in $language about: "$topic".
            Use exactly $speakerCount distinct realistic speakers.
            Format EVERY line strictly as:
            [SpeakerName | $localeTag]: Spoken line text
            Keep it concise (6 to 10 lines total), vivid, and ready for text-to-speech synthesis.
            Output only the formatted script lines with no markdown or commentary.
            """.trimIndent()
        } else {
            """
            Write an engaging, natural ${tone.lowercase()} voiceover narration script in $language about: "$topic".
            Optimize punctuation and sentence rhythm for natural text-to-speech delivery.
            Keep it around 80 to 140 words.
            Output only the spoken script text with no titles, stage directions, or markdown.
            """.trimIndent()
        }

        var usedModel = "gemini-4-hydrogen"
        val result = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            model.generateContent(prompt).text.orEmpty().trim()
        }
        if (result.isBlank()) throw IllegalStateException("Script generation returned empty text.")
        return result to usedModel
    }

    /** Rewrite or polish an existing script for voiceover pacing, tone, or translation. */
    suspend fun rewriteScript(
        sourceText: String,
        instruction: String,
        preserveDialogueSyntax: Boolean,
    ): Pair<String, String> {
        require(sourceText.isNotBlank()) { "Enter script text first." }
        val syntaxNote = if (preserveDialogueSyntax) {
            "Preserve every [Speaker | locale ...]: prefix cleanly."
        } else {
            "Output plain spoken prose with clean punctuation."
        }
        val prompt = """
            Rewrite the following text-to-speech script with this goal: $instruction.
            $syntaxNote
            Output only the rewritten script with no commentary or markdown fences.

            $sourceText
        """.trimIndent()

        var usedModel = "gemini-4-hydrogen"
        val result = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            model.generateContent(prompt).text.orEmpty().trim()
        }
        if (result.isBlank()) throw IllegalStateException("Script rewrite returned empty text.")
        return result to usedModel
    }

    /** Analyze a recorded/imported voice sample with Gemini audio understanding and return structured character insights. */
    suspend fun analyzeVoiceSample(
        audioBytes: ByteArray,
        mimeType: String,
    ): Pair<VoiceAiInsight, String> {
        require(audioBytes.isNotEmpty()) { "Voice sample is empty." }
        require(audioBytes.size <= MAX_INLINE_AUDIO_BYTES) {
            "Audio file exceeds the 18 MB inline upload limit. Trim the clip and try again."
        }

        val payload = content {
            inlineData(audioBytes, mimeType.ifBlank { "audio/wav" })
            text(
                "Listen carefully to the speaker's vocal timbre, pitch register, pacing, warmth, brightness, and accent. " +
                    "Return structured vocal profile insights and recommended TTS rate/pitch adjustments to match this speaker's delivery.",
            )
        }

        var usedModel = "gemini-4-hydrogen"
        val jsonString = runWithFallback(primaryVoiceAnalysisModel, fallbackVoiceAnalysisModel) { model ->
            usedModel = if (model === primaryVoiceAnalysisModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                }
            }
            sb.toString().trim()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Voice analysis returned empty output.")
        }

        val obj = JSONObject(jsonString)
        val insight = VoiceAiInsight(
            summary = obj.optString("summary", "Balanced vocal profile analyzed from your sample.").trim(),
            detectedLanguage = obj.optString("detectedLanguage", "Unknown").trim(),
            speakingStyle = obj.optString("speakingStyle", "Conversational").trim(),
            suggestedTone = obj.optString("suggestedTone", "Warm").trim(),
            recommendedRatePercent = obj.optInt("recommendedRatePercent", 0).coerceIn(-35, 35),
            recommendedPitchPercent = obj.optInt("recommendedPitchPercent", 0).coerceIn(-30, 30),
            modelId = usedModel,
        )
        return insight to usedModel
    }

    /** Open a real-time bidirectional Gemini Live audio session using gemini-4-live. */
    suspend fun connectLiveVoiceSession(
        voiceName: String,
        systemInstructionText: String,
    ): LiveSession {
        val liveModel = Firebase.ai.liveModel(
            modelName = "gemini-4-live",
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice(voiceName))
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
            },
            systemInstruction = content {
                text(
                    systemInstructionText.trim().ifBlank {
                        "You are a warm, concise voice assistant inside TTS Studio. Reply naturally in short conversational turns."
                    },
                )
            },
        )
        return liveModel.connect()
    }

    /** Starts managed mic+speaker bidirectional conversation on an active LiveSession. */
    suspend fun startManagedAudioConversation(
        session: LiveSession,
        onTranscript: (userText: String?, modelText: String?) -> Unit,
        onGoAway: (LiveServerGoAway) -> Unit,
    ) {
        try {
            session.startAudioConversation(
                functionCallHandler = null,
                transcriptHandler = { input: Transcription?, output: Transcription? ->
                    onTranscript(input?.text, output?.text)
                },
                goAwayHandler = onGoAway,
                enableInterruptions = true,
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "Microphone permission denied for live voice conversation", e)
            throw IllegalStateException("Microphone permission is required for live voice conversation.", e)
        }
    }

    /**
     * Generates music using Lyria models through Firebase AI Logic.
     * Supports lyria-4 (default full-length/instrumental/editing), lyria-3.5 (image-to-music),
     * and lyria-3-clip-preview (30-second loops/clips).
     */
    suspend fun generateMusic(
        prompt: String,
        modelId: String,
        instrumentalOnly: Boolean,
        referenceImage: Bitmap? = null,
        referenceAudioBytes: ByteArray? = null,
        referenceAudioMime: String = "audio/wav",
    ): GeneratedMusicAsset {
        require(prompt.isNotBlank()) { "Describe the music you want to generate." }

        val fullPrompt = buildString {
            append(prompt.trim())
            if (instrumentalOnly) {
                append("\nInstrumental only, no vocals.")
            }
        }

        val musicModel = Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
            },
        )

        val requestContent = content {
            if (referenceImage != null) {
                image(referenceImage)
            }
            if (referenceAudioBytes != null && referenceAudioBytes.isNotEmpty() && referenceAudioBytes.size <= MAX_INLINE_AUDIO_BYTES) {
                inlineData(referenceAudioBytes, referenceAudioMime)
            }
            text(fullPrompt)
        }

        val response = withTimeout(60_000L) {
            musicModel.generateContent(requestContent)
        }

        val parts = response.candidates.firstOrNull()?.content?.parts.orEmpty()
        val audioPart = parts.filterIsInstance<InlineDataPart>()
            .firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) || it.inlineData.isNotEmpty() }
            ?: throw IllegalStateException(
                "Model $modelId did not return playable audio bytes. ${response.text.orEmpty()}".trim(),
            )

        val notes = parts.filterIsInstance<TextPart>().joinToString("\n") { it.text }.trim()
        val ext = when {
            audioPart.mimeType.contains("mpeg", true) || audioPart.mimeType.contains("mp3", true) -> "mp3"
            audioPart.mimeType.contains("ogg", true) -> "ogg"
            audioPart.mimeType.contains("mp4", true) || audioPart.mimeType.contains("m4a", true) -> "m4a"
            else -> "wav"
        }
        val id = "music_${UUID.randomUUID().toString().take(8)}"
        val outFile = File(exportsDir, "$id.$ext")
        withContext(Dispatchers.IO) {
            outFile.parentFile?.mkdirs()
            outFile.writeBytes(audioPart.inlineData)
        }

        return GeneratedMusicAsset(
            id = id,
            file = outFile,
            mimeType = audioPart.mimeType.ifBlank { "audio/$ext" },
            modelId = modelId,
            textNotes = notes,
        )
    }

    // --------------------------------------------------------- AI Auto-Director & Show Notes

    private val timelineDirectorSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string(description = "One-sentence overall directing style summary."),
                "lines" to Schema.array(
                    description = "Per-line directing cues aligned by lineIndex.",
                    items = Schema.obj(
                        properties = mapOf(
                            "lineIndex" to Schema.integer(description = "Zero-based index of the input line."),
                            "emotion" to Schema.enumeration(
                                values = listOf("neutral", "joy", "anger", "sadness", "whisper"),
                                description = "Best emotional delivery for the line.",
                            ),
                            "intensityPercent" to Schema.integer(description = "Emotion intensity from 25 to 95."),
                            "ratePercent" to Schema.integer(description = "Speech pace offset from -25 to 35."),
                            "pitchPercent" to Schema.integer(description = "Speech pitch offset from -20 to 20."),
                            "pauseAfterMs" to Schema.integer(description = "Natural pause after this line in ms (150 to 1200)."),
                            "eqPreset" to Schema.enumeration(
                                values = listOf("flat", "broadcast", "warm_radio", "crisp_air", "de_mud"),
                                description = "Recommended parametric EQ curve.",
                            ),
                            "reverbPreset" to Schema.enumeration(
                                values = listOf("dry", "booth", "room", "hall", "plate", "slapback"),
                                description = "Recommended acoustic space IR.",
                            ),
                            "rationale" to Schema.string(description = "Very short reason (max 8 words)."),
                        ),
                    ),
                ),
            ),
        )
    }

    private fun createDirectorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = timelineDirectorSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val showNotesSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "episodeTitle" to Schema.string(description = "Catchy concise podcast/video episode title."),
                "summary" to Schema.string(description = "2-3 sentence engaging episode description."),
                "keyTakeaways" to Schema.array(
                    description = "3 to 5 concise bullet takeaways.",
                    items = Schema.string(),
                ),
                "chapters" to Schema.array(
                    description = "3 to 6 timestamped chapters matching input cue timings.",
                    items = Schema.obj(
                        properties = mapOf(
                            "timestampMs" to Schema.integer(description = "Start timestamp in milliseconds."),
                            "title" to Schema.string(description = "Short chapter title (2-6 words)."),
                        ),
                    ),
                ),
            ),
        )
    }

    private fun createShowNotesModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = showNotesSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    /** Analyze a project timeline and return expressive emotion, pacing, EQ, and reverb cues per line. */
    suspend fun autoDirectTimeline(
        projectName: String,
        lines: List<ProjectLineEntity>,
    ): TimelineDirectionPlan {
        require(lines.isNotEmpty()) { "Add at least one script line before running AI Director." }
        val scriptDigest = lines.mapIndexed { idx, line ->
            "[$idx] ${line.speaker}: ${line.text.trim().take(280)}"
        }.joinToString("\n")

        val prompt = """
            You are an expert audio drama & podcast voice director.
            Analyze the script "$projectName" below and assign expressive, natural voice direction for EVERY line index (0..${lines.lastIndex}).
            Vary emotion, pacing, pauseAfterMs, eqPreset, and reverbPreset thoughtfully so the dialogue sounds alive and broadcast-ready.
            Keep most normal narration neutral/broadcast/booth, save hall/plate/slapback for dramatic or stylized moments, and keep intensity realistic (35..90).

            Script:
            $scriptDigest
        """.trimIndent()

        val primary = createDirectorModel("gemini-4-hydrogen", ThinkingLevel.LOW)
        val fallback = createDirectorModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
        var usedModel = "gemini-4-hydrogen"
        val rawJson = runWithFallback(primary, fallback) { model ->
            usedModel = if (model === primary) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        if (rawJson.isBlank()) throw IllegalStateException("AI Director returned an empty plan.")

        val root = JSONObject(rawJson)
        val summary = root.optString("summary", "Applied AI vocal direction across ${lines.size} lines.")
        val arr = root.optJSONArray("lines")
        val suggestions = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val idx = item.optInt("lineIndex", i).coerceIn(0, lines.lastIndex)
                    val emotion = LineEmotion.fromId(item.optString("emotion"))
                    val eqId = item.optString("eqPreset", "flat")
                    val eqPreset = ParametricEqPreset.entries.firstOrNull { it.id.equals(eqId, ignoreCase = true) }
                        ?: ParametricEqPreset.FLAT
                    val reverb = ImpulseResponsePreset.fromId(item.optString("reverbPreset"))
                    add(
                        LineDirectionSuggestion(
                            lineIndex = idx,
                            emotion = emotion,
                            intensityPercent = item.optInt("intensityPercent", 65).coerceIn(0, 100),
                            ratePercent = item.optInt("ratePercent", 0).coerceIn(-25, 35),
                            pitchPercent = item.optInt("pitchPercent", 0).coerceIn(-20, 20),
                            pauseAfterMs = item.optInt("pauseAfterMs", 350).coerceIn(120, 1500),
                            eqPreset = eqPreset,
                            reverbPreset = reverb,
                            rationale = item.optString("rationale", ""),
                        ),
                    )
                }
            }
        }
        return TimelineDirectionPlan(
            summary = summary,
            suggestions = suggestions,
            modelId = usedModel,
        )
    }

    /** Generate an episode title, summary, key takeaways, and timestamped chapters from timeline cues. */
    suspend fun generateShowNotes(
        projectName: String,
        cues: List<SubtitleCue>,
    ): ProjectShowNotes {
        require(cues.isNotEmpty()) { "Add lines with text to generate show notes." }
        val timelineText = cues.take(60).joinToString("\n") { cue ->
            "[${cue.startMs}ms] ${cue.speaker}: ${cue.text.trim().take(180)}"
        }
        val maxMs = cues.maxOf { it.endMs }.coerceAtLeast(1000L)
        val prompt = """
            Generate polished podcast/video show notes for "$projectName".
            Use the real millisecond timestamps below to anchor 3 to 6 chapter markers starting at 0ms.

            Timeline cues:
            $timelineText
        """.trimIndent()

        val primary = createShowNotesModel("gemini-4-hydrogen", ThinkingLevel.LOW)
        val fallback = createShowNotesModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
        var usedModel = "gemini-4-hydrogen"
        val rawJson = runWithFallback(primary, fallback) { model ->
            usedModel = if (model === primary) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        if (rawJson.isBlank()) throw IllegalStateException("Show notes generator returned empty text.")

        val root = JSONObject(rawJson)
        val takeawaysArr = root.optJSONArray("keyTakeaways")
        val takeaways = buildList {
            if (takeawaysArr != null) {
                for (i in 0 until takeawaysArr.length()) {
                    val s = takeawaysArr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }
        val chaptersArr = root.optJSONArray("chapters")
        val chapters = buildList {
            if (chaptersArr != null) {
                for (i in 0 until chaptersArr.length()) {
                    val obj = chaptersArr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isEmpty()) continue
                    val ts = obj.optLong("timestampMs", 0L).coerceIn(0L, maxMs)
                    add(ChapterMarker(timestampMs = ts, title = title))
                }
            }
        }.sortedBy { it.timestampMs }

        return ProjectShowNotes(
            episodeTitle = root.optString("episodeTitle", projectName).ifBlank { projectName },
            summary = root.optString("summary", ""),
            keyTakeaways = takeaways,
            chapters = chapters,
            modelId = usedModel,
        )
    }

    // --------------------------------------------------------- Few-Shot Voice Cloning Analysis

    private val cloneAnalysisSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "voicePersona" to Schema.string(description = "1-2 sentence vocal character summary (timbre, warmth, projection)."),
                "accentAndCadence" to Schema.string(description = "Detected language/accent and speaking rhythm style."),
                "coachingNotes" to Schema.string(description = "Concrete recording or fine-tuning tip to boost clone similarity."),
                "suggestedRatePercent" to Schema.integer(description = "Recommended TTS rate offset (-30..35)."),
                "suggestedPitchPercent" to Schema.integer(description = "Recommended TTS pitch offset (-30..30)."),
                "suggestedWarmth" to Schema.integer(description = "Recommended low-shelf chest warmth (-60..60)."),
                "suggestedBreathiness" to Schema.integer(description = "Recommended air/breathiness percentage (0..55)."),
            ),
        )
    }

    private fun createCloneAnalysisModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = cloneAnalysisSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    /** Analyze a few-shot voice cloning sample clip and acoustic dataset stats via Gemini multimodal AI. */
    suspend fun analyzeVoiceCloneSamples(
        modelName: String,
        sampleCount: Int,
        totalDurationMs: Long,
        consistencyPercent: Int,
        avgPitchHz: Float,
        audioBytes: ByteArray,
        mimeType: String,
    ): CloneAiAnalysis {
        require(audioBytes.isNotEmpty() && audioBytes.size <= MAX_INLINE_AUDIO_BYTES) {
            "Reference sample is empty or exceeds the 18 MB upload limit."
        }
        val prompt = """
            You are a neural voice cloning engineer assessing a few-shot speaker dataset named "$modelName".
            Dataset stats: $sampleCount clips, ${totalDurationMs / 1000}s total audio, $consistencyPercent% inter-clip consistency, ~${avgPitchHz.toInt()} Hz average F0 pitch.
            Listen carefully to the attached reference sample and return structured persona traits, accent/cadence, practical coaching advice, and optimal adaptation tuning offsets.
        """.trimIndent()

        val payload = content {
            inlineData(audioBytes, mimeType.ifBlank { "audio/wav" })
            text(prompt)
        }
        val primary = createCloneAnalysisModel("gemini-4-hydrogen", ThinkingLevel.LOW)
        val fallback = createCloneAnalysisModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
        var usedModel = "gemini-4-hydrogen"
        val rawJson = runWithFallback(primary, fallback) { model ->
            usedModel = if (model === primary) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        if (rawJson.isBlank()) throw IllegalStateException("AI speaker analysis returned empty response.")
        val root = JSONObject(rawJson)
        return CloneAiAnalysis(
            voicePersona = root.optString("voicePersona", "Balanced expressive speaking voice."),
            accentAndCadence = root.optString("accentAndCadence", "Neutral conversational cadence."),
            coachingNotes = root.optString("coachingNotes", "Record 3+ clean clips in a quiet room for higher similarity."),
            suggestedRatePercent = root.optInt("suggestedRatePercent", 0).coerceIn(-30, 35),
            suggestedPitchPercent = root.optInt("suggestedPitchPercent", 0).coerceIn(-30, 30),
            suggestedWarmth = root.optInt("suggestedWarmth", 0).coerceIn(-60, 60),
            suggestedBreathiness = root.optInt("suggestedBreathiness", 12).coerceIn(0, 55),
            modelId = usedModel,
        )
    }
}
