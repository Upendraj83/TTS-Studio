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
import com.example.engine.DocumentAnalysisResult
import com.example.engine.ImpulseResponsePreset
import com.example.engine.LineDirectionSuggestion
import com.example.engine.LineEmotion
import com.example.engine.ParametricEqPreset
import com.example.engine.PreparedDocument
import com.example.engine.ProjectShowNotes
import com.example.engine.PublishingKitResult
import com.example.engine.SubtitleCue
import com.example.engine.TimelineDirectionPlan
import com.example.engine.VoiceAiInsight
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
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
                                values = listOf("neutral", "joy", "anger", "sadness", "whisper", "fear", "heartbreak", "suspense", "heroic", "shout"),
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

    // --------------------------------------------------------- Document & File Analysis

    private val documentAnalysisSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Clean short title describing the document."),
                "executiveSummary" to Schema.string(description = "Clear 3-4 sentence summary grounded strictly in the attached document."),
                "keyPoints" to Schema.array(
                    description = "4 to 7 concise key takeaways from the document.",
                    items = Schema.string(),
                ),
                "extractedData" to Schema.array(
                    description = "Notable structured facts, figures, dates, metrics, or action items (max 8 items).",
                    items = Schema.string(),
                ),
                "suggestedNarrationScript" to Schema.string(
                    description = "Engaging 60-110 word spoken voiceover narration script summarizing the document cleanly for TTS.",
                ),
            ),
        )
    }

    private fun createDocumentAnalysisModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = documentAnalysisSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    /** Analyze a PDF, Office (.docx/.xlsx/.pptx), CSV, Markdown, or text file via Firebase AI Logic. */
    suspend fun analyzeDocument(doc: PreparedDocument): DocumentAnalysisResult {
        val instruction = """
            Analyze the attached ${doc.sourceKindLabel} ("${doc.fileName}").
            Ground every claim strictly in the document contents — do not invent facts.
            Return a structured executive summary, key takeaways, notable figures/dates/action items,
            and a crisp spoken narration script suitable for Text-to-Speech voiceover.
        """.trimIndent()

        val payload = content {
            val bytes = doc.pdfOrRawBytes
            if (bytes != null) {
                inlineData(bytes, doc.mimeType)
            } else {
                text("Document contents (${doc.fileName}):\n\n${doc.extractedText.orEmpty()}")
            }
            text(instruction)
        }

        val primary = createDocumentAnalysisModel("gemini-4-hydrogen", ThinkingLevel.LOW)
        val fallback = createDocumentAnalysisModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
        var usedModel = "gemini-4-hydrogen"
        val rawJson = runWithFallback(primary, fallback) { model ->
            usedModel = if (model === primary) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        if (rawJson.isBlank()) throw IllegalStateException("Document analysis returned empty response.")
        val root = JSONObject(rawJson)

        fun readList(key: String): List<String> = buildList {
            val arr = root.optJSONArray(key) ?: return@buildList
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }

        return DocumentAnalysisResult(
            title = root.optString("title", doc.fileName).ifBlank { doc.fileName },
            executiveSummary = root.optString("executiveSummary", "").trim(),
            keyPoints = readList("keyPoints"),
            extractedData = readList("extractedData"),
            suggestedNarrationScript = root.optString("suggestedNarrationScript", "").trim(),
            modelId = usedModel,
        )
    }

    /** Stream a grounded answer to a follow-up question about an attached document. */
    suspend fun askDocumentQuestionStream(
        doc: PreparedDocument,
        question: String,
        onChunk: (accumulatedText: String) -> Unit,
    ): Pair<String, String> {
        require(question.isNotBlank()) { "Enter a question about the document." }
        val payload = content {
            val bytes = doc.pdfOrRawBytes
            if (bytes != null) {
                inlineData(bytes, doc.mimeType)
            } else {
                text("Document contents (${doc.fileName}):\n\n${doc.extractedText.orEmpty()}")
            }
            text(
                "Answer the following question concisely and accurately using ONLY the attached document. " +
                    "If the answer is not in the document, say so clearly.\n\nQuestion: ${question.trim()}",
            )
        }

        var usedModel = "gemini-4-hydrogen"
        val answer = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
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
        if (answer.isBlank()) throw IllegalStateException("Document Q&A returned an empty answer.")
        return answer to usedModel
    }

    /** Convert an analyzed document into a lively 2-speaker podcast dialogue script. */
    suspend fun generatePodcastFromDocument(
        doc: PreparedDocument,
        language: String = "English",
    ): Pair<String, String> {
        val localeTag = if (language.contains("Bengali", true) || language.contains("বাংলা")) "bn-BD" else "en-US"
        val prompt = """
            Turn the attached ${doc.sourceKindLabel} ("${doc.fileName}") into a natural, engaging 2-speaker podcast discussion in $language.
            Use Host and Guest speakers. Ground every fact strictly in the attached document.
            Format EVERY line strictly as:
            [Host | $localeTag]: Spoken line
            [Guest | $localeTag]: Spoken line
            Write 8 to 12 concise, vivid lines ready for Text-to-Speech synthesis.
            Output ONLY the formatted script lines with no markdown or preamble.
        """.trimIndent()

        val payload = content {
            val bytes = doc.pdfOrRawBytes
            if (bytes != null) {
                inlineData(bytes, doc.mimeType)
            } else {
                text("Document contents (${doc.fileName}):\n\n${doc.extractedText.orEmpty()}")
            }
            text(prompt)
        }

        var usedModel = "gemini-4-hydrogen"
        val script = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        if (script.isBlank()) throw IllegalStateException("Podcast script generation returned empty output.")
        return script to usedModel
    }

    // --------------------------------------------------------- AI Scene Art (Nano Banana 2.1)

    /** Generate or restyle scene artwork via gemini-nano-banana-2.1 (Firebase AI Logic). */
    suspend fun generateSceneImage(
        prompt: String,
        inputBitmap: Bitmap? = null,
        isLandscape: Boolean = false,
    ): Pair<Bitmap, String> {
        require(prompt.isNotBlank()) { "Describe the scene you want to generate." }
        val modelId = "gemini-nano-banana-2.1"
        val model = Firebase.ai.generativeModel(
            modelName = modelId,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(if (isLandscape) AspectRatio.LANDSCAPE_16x9 else AspectRatio.PORTRAIT_9x16)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            },
        )
        val requestContent = content {
            if (inputBitmap != null) image(inputBitmap)
            text(prompt.trim())
        }
        val response = withTimeout(60_000L) {
            model.generateContent(requestContent)
        }
        val bitmap = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()?.image
            ?: throw IllegalStateException("No image was returned by $modelId. ${response.text.orEmpty()}".trim())
        return bitmap to modelId
    }

    // --------------------------------------------------------- YouTube & Reels Publishing Kit

    private val publishingKitSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "titles" to Schema.array(
                    description = "3 catchy, high-CTR titles tailored for YouTube / Reels / Shorts.",
                    items = Schema.string(),
                ),
                "hookLine" to Schema.string(
                    description = "One compelling 1-sentence opening hook for the first 3 seconds.",
                ),
                "description" to Schema.string(
                    description = "Engaging 3-5 sentence SEO-friendly description summarizing the episode.",
                ),
                "hashtags" to Schema.array(
                    description = "8 to 12 relevant hashtags starting with #.",
                    items = Schema.string(),
                ),
            ),
        )
    }

    private fun createPublishingKitModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = publishingKitSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    /** Generate YouTube/Reels titles, hook, description, and hashtags via Firebase AI Logic. */
    suspend fun generatePublishingKit(
        title: String,
        scriptOrSummary: String,
        preferBengali: Boolean = true,
    ): PublishingKitResult {
        val langLabel = if (preferBengali) "natural engaging Bengali (বাংলা)" else "clear engaging English"
        val prompt = """
            Create a complete YouTube / Reels / Audio Drama publishing kit in $langLabel.
            Episode Title / Hint: ${title.ifBlank { "Audio Story" }}
            Script / Content Summary:
            ${scriptOrSummary.take(4000)}

            Return 3 scroll-stopping titles, 1 short opening hook line, an SEO-friendly description, and 8-12 relevant hashtags (each starting with #).
        """.trimIndent()

        val payload = content { text(prompt) }
        val primary = createPublishingKitModel("gemini-4-hydrogen", ThinkingLevel.LOW)
        val fallback = createPublishingKitModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
        var usedModel = "gemini-4-hydrogen"
        val rawJson = runWithFallback(primary, fallback) { model ->
            usedModel = if (model === primary) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        if (rawJson.isBlank()) throw IllegalStateException("Publishing kit generation returned empty response.")
        val root = JSONObject(rawJson)
        val titlesArr = root.optJSONArray("titles")
        val titles = buildList {
            if (titlesArr != null) {
                for (i in 0 until titlesArr.length()) {
                    val t = titlesArr.optString(i).trim()
                    if (t.isNotBlank()) add(t)
                }
            }
        }.ifEmpty { listOf(title.ifBlank { "Audio Story" }) }

        val tagsArr = root.optJSONArray("hashtags")
        val hashtags = buildList {
            if (tagsArr != null) {
                for (i in 0 until tagsArr.length()) {
                    val raw = tagsArr.optString(i).trim()
                    if (raw.isNotBlank()) add(if (raw.startsWith("#")) raw else "#$raw")
                }
            }
        }

        return PublishingKitResult(
            titles = titles,
            hookLine = root.optString("hookLine", "").trim(),
            description = root.optString("description", "").trim(),
            hashtags = hashtags,
            modelId = usedModel,
        )
    }

    /** Generate a punchy 15–30 second dramatic promo/teaser trailer script from a longer story. */
    suspend fun generateTrailerScript(
        sourceStory: String,
        tone: String = "Suspense / Thriller",
        preferBengali: Boolean = true,
    ): Pair<String, String> {
        val lang = if (preferBengali) "Bengali (বাংলা)" else "English"
        val prompt = """
            Turn the following story or dialogue into an intense, hook-driven 15 to 30 second audio trailer / teaser script in $lang.
            Tone: $tone.
            Include an irresistible opening hook, 3-5 short punchy dramatic lines (no spoilers!), and a cliffhanger call-to-action at the end.
            Output ONLY the spoken trailer lines ready for Text-to-Speech (use [Narrator]: / [Character]: tags only if dialogue fits).

            Source story:
            ${sourceStory.take(4000)}
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val textOut = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        if (textOut.isBlank()) throw IllegalStateException("Trailer generation returned empty output.")
        return textOut to usedModel
    }

    /** Analyze pacing/hooks and tighten or rewrite a script to match a target spoken duration. */
    suspend fun analyzeScriptDoctor(
        script: String,
        targetDurationLabel: String,
        preserveDialogueSyntax: Boolean = false,
    ): ScriptDoctorResult {
        val syntaxRule = if (preserveDialogueSyntax) {
            "Preserve [Speaker | ...]: dialogue syntax strictly on every line."
        } else {
            "Output clean spoken narration paragraphs ready for Text-to-Speech."
        }
        val prompt = """
            You are a senior audio drama & podcast script doctor. Analyze the script below and rewrite it for maximum retention.
            Target duration: $targetDurationLabel.
            $syntaxRule
            Keep the same language as the input script (Bengali if Bengali, English if English).
            Respond ONLY with valid JSON (no markdown fences):
            {
              "hookScore": 82,
              "diagnosis": ["short actionable bullet 1", "bullet 2", "bullet 3"],
              "rewrittenScript": "full tightened/improved script"
            }

            Script:
            ${script.take(4500)}
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(extractJsonObject(raw))
        val diagArr = obj.optJSONArray("diagnosis")
        val diagList = buildList {
            if (diagArr != null) {
                for (i in 0 until diagArr.length()) {
                    val s = diagArr.optString(i).trim()
                    if (s.isNotBlank()) add(s)
                }
            }
        }
        return ScriptDoctorResult(
            hookScore = obj.optInt("hookScore", 75).coerceIn(1, 100),
            diagnosis = diagList.ifEmpty { listOf("Tightened pacing and strengthened the opening hook.") },
            rewrittenScript = obj.optString("rewrittenScript", script).trim().ifBlank { script },
            modelId = usedModel,
        )
    }

    /** Generate 5 viral audio story concepts with 3-second opening hooks. */
    suspend fun generateStoryIdeas(
        genre: String,
        preferBengali: Boolean = true,
    ): Pair<List<StoryIdeaItem>, String> {
        val lang = if (preferBengali) "Bengali (বাংলা)" else "English"
        val prompt = """
            Generate 5 original, gripping short audio story ideas for genre "$genre" in $lang.
            Each idea must have a catchy title, a punchy 3-second spoken opening hook, and a 2-sentence plot synopsis.
            Respond ONLY with a valid JSON array (no markdown fences):
            [
              {"title": "...", "hook": "...", "premise": "..."}
            ]
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val arr = org.json.JSONArray(extractJsonArray(raw))
        val ideas = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val t = obj.optString("title").trim()
                val h = obj.optString("hook").trim()
                val p = obj.optString("premise").trim()
                if (t.isNotBlank() && h.isNotBlank()) {
                    add(StoryIdeaItem(title = t, hook = h, premise = p))
                }
            }
        }
        if (ideas.isEmpty()) throw IllegalStateException("No story ideas returned.")
        return ideas to usedModel
    }

    /** Extract character profiles, plot facts, and unresolved cliffhangers from an episode script. */
    suspend fun extractSeriesMemory(
        seriesTitle: String,
        script: String,
    ): Pair<SeriesMemoryDraft, String> {
        val prompt = """
            You are a continuity editor for a serialized audio drama.
            Analyze the script below for series "${seriesTitle.ifBlank { "Untitled Series" }}" and summarize canon memory so future episodes stay consistent.
            Keep the same language as the script (Bengali if Bengali, English if English).
            Respond ONLY with valid JSON (no markdown fences):
            {
              "characters": "key characters, relationships, speech traits",
              "plotFacts": "established timeline events, locations, secrets revealed",
              "cliffhangers": "unresolved mysteries or next-episode hooks"
            }

            Script:
            ${script.take(5000)}
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(extractJsonObject(raw))
        return SeriesMemoryDraft(
            characters = obj.optString("characters", "").trim(),
            plotFacts = obj.optString("plotFacts", "").trim(),
            cliffhangers = obj.optString("cliffhangers", "").trim(),
        ) to usedModel
    }

    /** Write the next episode dialogue script strictly preserving the series continuity sheet. */
    suspend fun continueEpisodeFromMemory(
        memory: com.example.engine.SeriesMemoryEntry,
        nextBeatHint: String,
        preferBengali: Boolean = true,
    ): Pair<String, String> {
        val lang = if (preferBengali) "natural engaging Bengali (বাংলা)" else "clear engaging English"
        val prompt = """
            Write Episode ${memory.episodeCount + 1} of the audio drama "${memory.seriesTitle}" in $lang.
            STRICTLY respect all canon facts below (do not contradict names, relationships, or past events).

            Tone/Style: ${memory.toneStyle}
            Characters & Relationships:
            ${memory.characters.ifBlank { "Keep existing cast consistent." }}

            Established Plot Facts:
            ${memory.plotFacts.ifBlank { "Continue naturally from previous episode." }}

            Unresolved Cliffhangers to Pay Off:
            ${memory.cliffhangers.ifBlank { "Introduce a fresh twist." }}

            Creator direction for this episode:
            ${nextBeatHint.ifBlank { "Open with a gripping recap hook, advance the mystery, and end with a cliffhanger." }}

            Format EVERY line strictly as:
            [Speaker]: Spoken line
            Write 10 to 14 vivid lines ready for TTS audio drama synthesis. Output ONLY the script lines.
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val scriptOut = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        if (scriptOut.isBlank()) throw IllegalStateException("Episode continuation returned empty script.")
        return scriptOut to usedModel
    }

    /** Turn a viewer comment into a punchy 15–30 second Reels/Shorts reply script. */
    suspend fun generateCommentReplyScript(
        viewerComment: String,
        tone: String = "Friendly",
        preferBengali: Boolean = true,
    ): Pair<String, String> {
        require(viewerComment.isNotBlank()) { "Paste a viewer comment first." }
        val lang = if (preferBengali) "natural engaging Bengali (বাংলা)" else "clear engaging English"
        val prompt = """
            Turn the viewer comment below into a snappy 15 to 30 second Shorts/Reels voiceover reply script in $lang.
            Tone: $tone.
            Start by quoting or acknowledging the comment in the first 3 seconds, give a satisfying/memorable answer or mini-story twist, and close with a short follow/comment CTA.
            Output ONLY the spoken script ready for Text-to-Speech (no markdown or stage notes).

            Viewer comment:
            "${viewerComment.take(1000)}"
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val out = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        if (out.isBlank()) throw IllegalStateException("Reply script generation returned empty text.")
        return out to usedModel
    }

    /** Score 2–5 YouTube/Reels titles or opening hooks for CTR & retention potential. */
    suspend fun scoreTitlesAndHooks(
        candidates: List<String>,
        preferBengali: Boolean = true,
    ): Pair<List<TitleHookScoreItem>, String> {
        val cleanedList = candidates.map { it.trim() }.filter { it.isNotEmpty() }.take(5)
        if (cleanedList.isEmpty()) throw IllegalArgumentException("Enter at least one title or hook.")
        val lang = if (preferBengali) "Bengali (বাংলা)" else "English"
        val numbered = cleanedList.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("\n")
        val prompt = """
            You are a YouTube & Reels growth strategist. Evaluate each title or opening hook below for click-through rate (CTR), curiosity gap, clarity, and retention.
            Write feedback and improved alternatives in $lang.
            Respond ONLY with a valid JSON array (no markdown fences):
            [
              {
                "original": "...",
                "score": 84,
                "verdict": "short 1-sentence reason why it works or misses",
                "upgraded": "stronger rewritten version ready to use"
              }
            ]

            Candidates:
            $numbered
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val arr = org.json.JSONArray(extractJsonArray(raw))
        val results = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val orig = obj.optString("original").trim().ifBlank { cleanedList.getOrNull(i).orEmpty() }
                if (orig.isNotBlank()) {
                    add(
                        TitleHookScoreItem(
                            original = orig,
                            score = obj.optInt("score", 70).coerceIn(1, 100),
                            verdict = obj.optString("verdict").trim(),
                            upgraded = obj.optString("upgraded").trim().ifBlank { orig },
                        ),
                    )
                }
            }
        }.sortedByDescending { it.score }
        if (results.isEmpty()) throw IllegalStateException("Scorer returned empty results.")
        return results to usedModel
    }

    /** Generate 3 engaging YouTube Community / Facebook / Telegram polls or quizzes from a script. */
    suspend fun generateCommunityPolls(
        scriptText: String,
        preferBengali: Boolean = true,
    ): Pair<List<CommunityPollItem>, String> {
        val lang = if (preferBengali) "Bengali (বাংলা)" else "English"
        val prompt = """
            From the story/audio script below, write 3 engaging poll or quiz posts for YouTube Community, Facebook, or Telegram in $lang.
            Each post must have a short curiosity-driven question, 3 to 4 crisp poll options, and a 1-line comment prompt/tip.
            Respond ONLY with a valid JSON array (no markdown fences):
            [
              {
                "question": "...",
                "options": ["Option A", "Option B", "Option C"],
                "engagementTip": "..."
              }
            ]

            Script:
            ${scriptText.take(3600)}
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val arr = org.json.JSONArray(extractJsonArray(raw))
        val polls = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val q = obj.optString("question").trim()
                val optsArr = obj.optJSONArray("options")
                val opts = buildList {
                    if (optsArr != null) {
                        for (j in 0 until optsArr.length()) {
                            val o = optsArr.optString(j).trim()
                            if (o.isNotBlank()) add(o)
                        }
                    }
                }
                if (q.isNotBlank() && opts.size >= 2) {
                    add(
                        CommunityPollItem(
                            question = q,
                            options = opts,
                            engagementTip = obj.optString("engagementTip").trim(),
                        ),
                    )
                }
            }
        }
        if (polls.isEmpty()) throw IllegalStateException("Poll generator returned empty output.")
        return polls to usedModel
    }

    /** Analyze a script for listener drop-off / skip risk and suggest pattern interrupts. */
    suspend fun analyzeRetentionRisks(
        scriptText: String,
        preferBengali: Boolean = true,
    ): RetentionRiskReport {
        val lang = if (preferBengali) "Bengali (বাংলা)" else "English"
        val prompt = """
            You are a senior audio/video retention editor. Inspect the script below and pinpoint 2 to 5 spots where listeners might get bored, confused, or skip away (e.g. slow intro, info-dump, weak transition, repetitive line).
            Write explanations and concrete fix suggestions in $lang.
            Respond ONLY with valid JSON (no markdown fences):
            {
              "retentionScore": 78,
              "summary": "1-sentence overall retention verdict",
              "risks": [
                {
                  "spot": "Opening / Line snippet",
                  "severity": "High",
                  "reason": "why listeners may drop off",
                  "fix": "specific pattern-interrupt or rewrite tip"
                }
              ]
            }

            Script:
            ${scriptText.take(4000)}
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(extractJsonObject(raw))
        val risksArr = obj.optJSONArray("risks")
        val risks = buildList {
            if (risksArr != null) {
                for (i in 0 until risksArr.length()) {
                    val r = risksArr.optJSONObject(i) ?: continue
                    val spot = r.optString("spot").trim()
                    val reason = r.optString("reason").trim()
                    if (spot.isNotBlank() || reason.isNotBlank()) {
                        add(
                            RetentionRiskSpot(
                                spot = spot.ifBlank { "Segment ${i + 1}" },
                                severity = r.optString("severity", "Medium").trim(),
                                reason = reason,
                                fix = r.optString("fix").trim(),
                            ),
                        )
                    }
                }
            }
        }
        return RetentionRiskReport(
            retentionScore = obj.optInt("retentionScore", 74).coerceIn(1, 100),
            summary = obj.optString("summary").trim(),
            risks = risks,
            modelId = usedModel,
        )
    }

    /** Plan a beat-by-beat SFX, ambience, silence, and music cue sheet from a script. */
    suspend fun planSfxMusicCues(
        scriptText: String,
        preferBengali: Boolean = true,
    ): SfxCuePlanReport {
        val lang = if (preferBengali) "Bengali (বাংলা)" else "English"
        val prompt = """
            You are a veteran audio drama sound designer. Read the script below and produce a concise beat-by-beat SFX & music cue sheet in $lang.
            Include 4 to 7 cues covering ambience bed shifts, SFX stings, dramatic pauses/silence, or music ducking moments.
            Keep "suggestedTag" in ASCII script tag form like "[pause=650ms]", "[sfx=door_knock]", "[sfx=rain]", "[sfx=thunder]", "[sfx=chime]", or "[pause=900ms]".
            Respond ONLY with valid JSON (no markdown fences):
            {
              "overallMood": "e.g. Suspenseful Night Rain",
              "musicBedSuggestion": "short recommendation for background bed & level",
              "cues": [
                {
                  "lineHint": "short quote or moment in the script",
                  "cueType": "SFX",
                  "cueName": "name of sound/music cue",
                  "note": "level/ducking/timing tip",
                  "suggestedTag": "[pause=650ms]"
                }
              ]
            }

            Script:
            ${scriptText.take(4000)}
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(extractJsonObject(raw))
        val cuesArr = obj.optJSONArray("cues")
        val cues = buildList {
            if (cuesArr != null) {
                for (i in 0 until cuesArr.length()) {
                    val c = cuesArr.optJSONObject(i) ?: continue
                    val name = c.optString("cueName").trim()
                    if (name.isNotBlank()) {
                        add(
                            SfxCueItem(
                                lineHint = c.optString("lineHint").trim().ifBlank { "Beat ${i + 1}" },
                                cueType = c.optString("cueType", "SFX").trim().uppercase(),
                                cueName = name,
                                note = c.optString("note").trim(),
                                suggestedTag = c.optString("suggestedTag", "[pause=600ms]").trim().ifBlank { "[pause=600ms]" },
                            ),
                        )
                    }
                }
            }
        }
        return SfxCuePlanReport(
            overallMood = obj.optString("overallMood", "Atmospheric Drama").trim(),
            musicBedSuggestion = obj.optString("musicBedSuggestion", "").trim(),
            cues = cues,
            modelId = usedModel,
        )
    }

    /** Generate a natural host-read sponsor or affiliate ad-read script (15s / 30s / 60s). */
    suspend fun generateSponsorAdRead(
        brandName: String,
        productPitch: String,
        durationSec: Int = 30,
        tone: String = "Natural Host",
        preferBengali: Boolean = true,
    ): SponsorAdReadResult {
        val cleanBrand = brandName.trim().ifBlank { "Partner Brand" }
        val cleanPitch = productPitch.trim().ifBlank { "a useful service for listeners" }
        val targetWords = when {
            durationSec <= 15 -> "32-42"
            durationSec <= 30 -> "65-80"
            else -> "125-150"
        }
        val lang = if (preferBengali) "natural conversational Bengali (বাংলা)" else "clear conversational English"
        val prompt = """
            Write a smooth, non-pushy ${durationSec}-second host-read sponsor/affiliate ad script in $lang.
            Tone: $tone.
            Brand: $cleanBrand
            Key offer/benefit/CTA: $cleanPitch
            Target length: around $targetWords words, spoken cleanly for TTS voiceover.
            Respond ONLY with valid JSON (no markdown fences):
            {
              "hookLine": "short 1-sentence smooth transition hook",
              "fullScript": "complete ready-to-read sponsor script without markdown",
              "ctaLine": "short closing call-to-action line"
            }
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(extractJsonObject(raw))
        val full = obj.optString("fullScript").trim()
        if (full.isBlank()) throw IllegalStateException("Sponsor script returned empty text.")
        return SponsorAdReadResult(
            hookLine = obj.optString("hookLine").trim(),
            fullScript = full,
            ctaLine = obj.optString("ctaLine").trim(),
            durationSec = durationSec,
            modelId = usedModel,
        )
    }

    /** Generate YouTube pinned comment, Facebook caption, and Telegram/WhatsApp broadcast copy. */
    suspend fun generatePromoPostPack(
        scriptText: String,
        preferBengali: Boolean = true,
    ): PromoPostPack {
        val lang = if (preferBengali) "natural engaging Bengali (বাংলা)" else "clear engaging English"
        val prompt = """
            From the audio/story script below, write 3 ready-to-paste social promotion texts in $lang:
            1. pinnedComment: A short YouTube pinned comment with a curiosity question and gentle timestamp/cliffhanger tease.
            2. facebookCaption: A scroll-stopping Facebook post caption with a hook line and comment CTA.
            3. broadcastMessage: A concise Telegram/WhatsApp channel alert with emoji and a clear listen CTA.
            Respond ONLY with valid JSON (no markdown fences):
            {
              "pinnedComment": "...",
              "facebookCaption": "...",
              "broadcastMessage": "..."
            }

            Script:
            ${scriptText.take(3600)}
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(extractJsonObject(raw))
        val pinned = obj.optString("pinnedComment").trim()
        val fb = obj.optString("facebookCaption").trim()
        val bc = obj.optString("broadcastMessage").trim()
        if (pinned.isBlank() && fb.isBlank() && bc.isBlank()) {
            throw IllegalStateException("Promo post pack returned empty text.")
        }
        return PromoPostPack(
            pinnedComment = pinned,
            facebookCaption = fb,
            broadcastMessage = bc,
            modelId = usedModel,
        )
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1)
        }
        return trimmed
    }

    private fun extractJsonArray(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('[')
        val end = trimmed.lastIndexOf(']')
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1)
        }
        return trimmed
    }

    /** Generate listener quiz questions, episode trivia, FAQs, and end-of-episode CTAs. */
    suspend fun generateAudienceEngagementPack(
        script: String,
        titleHint: String = "",
        preferBengali: Boolean = true,
    ): AudienceEngagementPack {
        val lang = if (preferBengali) "natural engaging Bengali (বাংলা)" else "clear engaging English"
        val prompt = """
            You are an audio showrunner and community producer.
            Based on the script below, generate an Audience Engagement Pack in $lang:
            - 3 fun multiple-choice quiz questions (4 short options each, plus the correct answer text)
            - 2 bite-sized behind-the-scenes/episode trivia points
            - 3 listener FAQs with concise 1-sentence answers
            - 2 ready-to-speak end-of-episode CTA scripts for listeners

            Title / Hint: ${titleHint.ifBlank { "Audio Episode" }}
            Script:
            ${script.take(4000)}

            Respond ONLY with valid JSON (no markdown fences):
            {
              "quizzes": [
                {"question": "...", "options": ["...", "...", "...", "..."], "answer": "..."}
              ],
              "trivia": ["...", "..."],
              "faqs": [
                {"question": "...", "answer": "..."}
              ],
              "ctas": ["...", "..."]
            }
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(extractJsonObject(raw))

        val quizzes = buildList {
            val arr = obj.optJSONArray("quizzes")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val q = item.optString("question").trim()
                    val ans = item.optString("answer").trim()
                    val optArr = item.optJSONArray("options")
                    val opts = buildList {
                        if (optArr != null) {
                            for (j in 0 until optArr.length()) {
                                val o = optArr.optString(j).trim()
                                if (o.isNotBlank()) add(o)
                            }
                        }
                    }
                    if (q.isNotBlank() && opts.isNotEmpty()) {
                        add(AudienceQuizItem(question = q, options = opts, answer = ans.ifBlank { opts.first() }))
                    }
                }
            }
        }

        val trivia = buildList {
            val arr = obj.optJSONArray("trivia")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotBlank()) add(s)
                }
            }
        }

        val faqs = buildList {
            val arr = obj.optJSONArray("faqs")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val q = item.optString("question").trim()
                    val a = item.optString("answer").trim()
                    if (q.isNotBlank() && a.isNotBlank()) add(AudienceFaqItem(question = q, answer = a))
                }
            }
        }

        val ctas = buildList {
            val arr = obj.optJSONArray("ctas")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotBlank()) add(s)
                }
            }
        }

        if (quizzes.isEmpty() && trivia.isEmpty() && faqs.isEmpty() && ctas.isEmpty()) {
            throw IllegalStateException("Engagement pack returned empty results.")
        }
        return AudienceEngagementPack(
            quizzes = quizzes,
            trivia = trivia,
            faqs = faqs,
            ctas = ctas,
            modelId = usedModel,
        )
    }

    /** Generate character backstories, personalities, catchphrases, and studio voice casting settings. */
    suspend fun generateCharacterBible(
        script: String,
        preferBengali: Boolean = true,
    ): CharacterBibleReport {
        val lang = if (preferBengali) "natural engaging Bengali (বাংলা)" else "clear engaging English"
        val prompt = """
            You are a veteran audio drama casting director and story editor.
            Analyze the script below and build a concise Character Bible & Voice Casting Guide in $lang.
            For each distinct character (or Narrator + main archetype if solo narration, up to 6 characters), provide:
            - name
            - role (e.g., Protagonist, Antagonist, Narrator, Sidekick)
            - personality (1 concise sentence)
            - catchphrase (1 memorable spoken line or tagline)
            - ageAndTone (e.g., "Mid-30s, husky warm baritone")
            - recommendedPitch (e.g., "0.90x slightly deep", "1.0x natural", "1.12x bright")
            - recommendedSpeed (e.g., "0.92x measured", "1.0x steady", "1.08x brisk")
            - recommendedPan (e.g., "Center (0%)", "Left (-35%)", "Right (+35%)")
            - castingNote (1 actionable acting direction tip)

            Script:
            ${script.take(4500)}

            Respond ONLY with valid JSON (no markdown fences):
            {
              "ensembleNote": "...",
              "characters": [
                {
                  "name": "...",
                  "role": "...",
                  "personality": "...",
                  "catchphrase": "...",
                  "ageAndTone": "...",
                  "recommendedPitch": "...",
                  "recommendedSpeed": "...",
                  "recommendedPan": "...",
                  "castingNote": "..."
                }
              ]
            }
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(extractJsonObject(raw))
        val charsArr = obj.optJSONArray("characters")
        val list = buildList {
            if (charsArr != null) {
                for (i in 0 until charsArr.length()) {
                    val c = charsArr.optJSONObject(i) ?: continue
                    val name = c.optString("name").trim()
                    if (name.isBlank()) continue
                    add(
                        CharacterBibleProfile(
                            name = name,
                            role = c.optString("role", "Speaker").trim(),
                            personality = c.optString("personality", "").trim(),
                            catchphrase = c.optString("catchphrase", "").trim(),
                            ageAndTone = c.optString("ageAndTone", "").trim(),
                            recommendedPitch = c.optString("recommendedPitch", "1.0x").trim(),
                            recommendedSpeed = c.optString("recommendedSpeed", "1.0x").trim(),
                            recommendedPan = c.optString("recommendedPan", "Center").trim(),
                            castingNote = c.optString("castingNote", "").trim(),
                        ),
                    )
                }
            }
        }
        if (list.isEmpty()) throw IllegalStateException("No characters could be extracted.")
        return CharacterBibleReport(
            ensembleNote = obj.optString("ensembleNote", "").trim(),
            characters = list,
            modelId = usedModel,
        )
    }

    /** Generate 3 cold-open hook styles + a dramatic cliffhanger closing from the script. */
    suspend fun generateColdOpenAndCliffhanger(
        script: String,
        preferBengali: Boolean = true,
    ): ColdOpenPack {
        val lang = if (preferBengali) "natural dramatic Bengali (বাংলা)" else "clear dramatic English"
        val prompt = """
            You are an elite podcast & audio drama showrunner.
            Read the script below and craft:
            1. dramaticBeatNote: 1 short sentence identifying the sharpest dramatic moment in the script.
            2. coldOpens: exactly 3 distinct 10–20 second cold-open intros in $lang with different styles:
               - "In-Media-Res Suspense"
               - "Shock Question"
               - "Flash-Forward Teaser"
            3. cliffhangerClosing: a punchy 2–3 sentence end-of-episode cliffhanger closing in $lang that makes listeners desperate for the next episode.

            Script:
            ${script.take(4500)}

            Respond ONLY with valid JSON (no markdown fences):
            {
              "dramaticBeatNote": "...",
              "coldOpens": [
                {"style": "In-Media-Res Suspense", "script": "..."},
                {"style": "Shock Question", "script": "..."},
                {"style": "Flash-Forward Teaser", "script": "..."}
              ],
              "cliffhangerClosing": "..."
            }
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(extractJsonObject(raw))
        val opensArr = obj.optJSONArray("coldOpens")
        val opens = buildList {
            if (opensArr != null) {
                for (i in 0 until opensArr.length()) {
                    val o = opensArr.optJSONObject(i) ?: continue
                    val body = o.optString("script").trim()
                    if (body.isNotBlank()) {
                        add(
                            ColdOpenOption(
                                style = o.optString("style", "Option ${i + 1}").trim(),
                                script = body,
                            ),
                        )
                    }
                }
            }
        }
        val cliff = obj.optString("cliffhangerClosing").trim()
        if (opens.isEmpty() && cliff.isBlank()) {
            throw IllegalStateException("Cold-open generator returned empty output.")
        }
        return ColdOpenPack(
            dramaticBeatNote = obj.optString("dramaticBeatNote", "").trim(),
            coldOpens = opens,
            cliffhangerClosing = cliff,
            modelId = usedModel,
        )
    }

    /** Generate a locked character consistency sheet & storyboard prompts for Bangladeshi human-like cartoon visuals. */
    suspend fun generateBdCartoonConsistencyPack(
        script: String,
        characterName: String,
        preferBengali: Boolean = true,
    ): CartoonConsistencyPack {
        val noteLang = if (preferBengali) "Bengali (বাংলা)" else "English"
        val prompt = """
            You are a senior 2D/3D animation art director specializing in Bangladeshi human-like cartoon series.
            Using the script and character focus below, build a Character Consistency & Storyboard Prompt Pack:
            - Keep image/video generation prompts ("characterLockPrompt", "negativePrompt", "expressionSheetPrompt", and each panel's "imagePrompt") in crisp ENGLISH so they work reliably in Midjourney/Imagen/Veo/Runway.
            - Write "styleLock", "colorPalette", and each panel's "sceneTitle"/"actionNote" in $noteLang.
            - Depict authentic Bangladeshi clothing (panjabi, saree, lungi/fotua, salwar kameez, gamcha), warm South Asian skin tones, expressive human cartoon proportions, and local Bangladeshi settings (tea stall tong, village tin house, river ghat, Old Dhaka lane, paddy field, monsoon street).
            - Provide 4 to 6 sequential storyboard panels matching the script beats.

            Focus character: ${characterName.ifBlank { "Main Protagonist" }}
            Script:
            ${script.take(4200)}

            Respond ONLY with valid JSON (no markdown fences):
            {
              "styleLock": "...",
              "characterLockPrompt": "...",
              "negativePrompt": "...",
              "expressionSheetPrompt": "...",
              "colorPalette": "...",
              "panels": [
                {
                  "panelNumber": 1,
                  "sceneTitle": "...",
                  "cameraShot": "Wide / Medium / Close-Up",
                  "actionNote": "...",
                  "imagePrompt": "..."
                }
              ]
            }
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(extractJsonObject(raw))
        val pArr = obj.optJSONArray("panels")
        val panels = buildList {
            if (pArr != null) {
                for (i in 0 until pArr.length()) {
                    val p = pArr.optJSONObject(i) ?: continue
                    val imgP = p.optString("imagePrompt").trim()
                    if (imgP.isNotBlank()) {
                        add(
                            StoryboardPanel(
                                panelNumber = p.optInt("panelNumber", i + 1),
                                sceneTitle = p.optString("sceneTitle", "Scene ${i + 1}").trim(),
                                cameraShot = p.optString("cameraShot", "Medium").trim(),
                                actionNote = p.optString("actionNote", "").trim(),
                                imagePrompt = imgP,
                            ),
                        )
                    }
                }
            }
        }
        val lockPrompt = obj.optString("characterLockPrompt").trim()
        if (lockPrompt.isBlank() && panels.isEmpty()) {
            throw IllegalStateException("Consistency pack returned empty results.")
        }
        return CartoonConsistencyPack(
            styleLock = obj.optString("styleLock", "").trim(),
            characterLockPrompt = lockPrompt,
            negativePrompt = obj.optString("negativePrompt", "extra fingers, deformed face, inconsistent outfit, western architecture, blurry text").trim(),
            expressionSheetPrompt = obj.optString("expressionSheetPrompt", "").trim(),
            colorPalette = obj.optString("colorPalette", "").trim(),
            panels = panels,
            modelId = usedModel,
        )
    }

    /** Direct a script with lifelike human pauses, emphasis cues, and emotional delivery notes. */
    suspend fun directHumanProsody(
        script: String,
        preferBengali: Boolean = true,
    ): HumanProsodyReport {
        val lang = if (preferBengali) "Bengali (বাংলা)" else "English"
        val prompt = """
            You are a veteran film voice director helping a narrator/actor sound 100% like a real living human being.
            Take the script below and insert natural spoken pacing markers like [pause=450ms], [pause=750ms] where a human would breathe, reflect, or let emotion land. Keep the original meaning intact.
            Write "deliverySummary" and each highlight's "cueNote" in $lang.
            Respond ONLY with valid JSON (no markdown fences):
            {
              "deliverySummary": "1-2 sentences on overall warmth, pacing, and emotional arc",
              "directedScript": "full updated script ready for TTS or live teleprompter reading",
              "highlights": [
                {"phrase": "short snippet", "cueNote": "how to deliver (e.g. soft breath, warm smile, slow emphasis)"}
              ]
            }

            Script:
            ${script.take(4200)}
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(extractJsonObject(raw))
        val directed = obj.optString("directedScript").trim()
        if (directed.isBlank()) throw IllegalStateException("Prosody director returned empty script.")
        val arr = obj.optJSONArray("highlights")
        val highlights = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val h = arr.optJSONObject(i) ?: continue
                    val note = h.optString("cueNote").trim()
                    if (note.isNotBlank()) {
                        add(ProsodyCueNote(h.optString("phrase").trim(), note))
                    }
                }
            }
        }
        return HumanProsodyReport(
            deliverySummary = obj.optString("deliverySummary", "").trim(),
            directedScript = directed,
            highlights = highlights,
            modelId = usedModel,
        )
    }

    /** Generate photorealistic Bangladeshi real-human image & cinematic video prompts for Veo/Runway/Kling/Imagen. */
    suspend fun generatePhotorealBdHumanPack(
        script: String,
        subjectHint: String,
        lensStyle: String,
        preferBengali: Boolean = true,
    ): PhotorealHumanPack {
        val noteLang = if (preferBengali) "Bengali (বাংলা)" else "English"
        val prompt = """
            You are a cinematographer & AI film director specializing in ultra-realistic live-action Bangladeshi cinema.
            Based on the script, subject, and lens preference below, produce a Photorealistic Bangladeshi Human Prompt Pack:
            - Keep "heroImagePrompt", "videoMotionPrompt", "negativePrompt", and each shot's "prompt" in crisp ENGLISH tailored for Veo/Runway/Kling/Imagen photorealism (natural skin pores, realistic South Asian features, subtle eye micro-expressions, authentic Dhaka/rural Bangladesh locations, natural daylight/monsoon/golden-hour lighting, zero cartoon/plastic look).
            - Write "subjectProfile", "lightingAndLensNotes", and each shot's "title" in $noteLang.
            - Include 4 cinematic shots matching the script progression.

            Subject hint: ${subjectHint.ifBlank { "Bangladeshi person in natural everyday attire" }}
            Camera/Lens style: ${lensStyle.ifBlank { "35mm cinematic natural lighting" }}
            Script:
            ${script.take(4000)}

            Respond ONLY with valid JSON (no markdown fences):
            {
              "subjectProfile": "...",
              "lightingAndLensNotes": "...",
              "heroImagePrompt": "...",
              "videoMotionPrompt": "...",
              "negativePrompt": "...",
              "shots": [
                {"title": "...", "camera": "85mm close-up", "prompt": "..."}
              ]
            }
        """.trimIndent()

        val payload = content { text(prompt) }
        var usedModel = "gemini-4-hydrogen"
        val raw = runWithFallback(primaryTranscribeModel, fallbackTranscribeModel) { model ->
            usedModel = if (model === primaryTranscribeModel) "gemini-4-hydrogen" else "gemini-3.5-flash-lite"
            val sb = StringBuilder()
            model.generateContentStream(payload).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        val obj = JSONObject(extractJsonObject(raw))
        val sArr = obj.optJSONArray("shots")
        val shots = buildList {
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    val s = sArr.optJSONObject(i) ?: continue
                    val p = s.optString("prompt").trim()
                    if (p.isNotBlank()) {
                        add(
                            PhotorealShot(
                                title = s.optString("title", "Shot ${i + 1}").trim(),
                                camera = s.optString("camera", "35mm").trim(),
                                prompt = p,
                            ),
                        )
                    }
                }
            }
        }
        val hero = obj.optString("heroImagePrompt").trim()
        if (hero.isBlank() && shots.isEmpty()) throw IllegalStateException("Photoreal pack returned empty results.")
        return PhotorealHumanPack(
            subjectProfile = obj.optString("subjectProfile", "").trim(),
            lightingAndLensNotes = obj.optString("lightingAndLensNotes", "").trim(),
            heroImagePrompt = hero,
            videoMotionPrompt = obj.optString("videoMotionPrompt", "").trim(),
            negativePrompt = obj.optString("negativePrompt", "cartoon, 3d render, plastic skin, anime, extra fingers, deformed eyes, watermark").trim(),
            shots = shots,
            modelId = usedModel,
        )
    }
}

data class ScriptDoctorResult(
    val hookScore: Int,
    val diagnosis: List<String>,
    val rewrittenScript: String,
    val modelId: String,
)

data class StoryIdeaItem(
    val title: String,
    val hook: String,
    val premise: String,
)

data class SeriesMemoryDraft(
    val characters: String,
    val plotFacts: String,
    val cliffhangers: String,
)

data class TitleHookScoreItem(
    val original: String,
    val score: Int,
    val verdict: String,
    val upgraded: String,
)

data class CommunityPollItem(
    val question: String,
    val options: List<String>,
    val engagementTip: String,
)

data class RetentionRiskSpot(
    val spot: String,
    val severity: String,
    val reason: String,
    val fix: String,
)

data class RetentionRiskReport(
    val retentionScore: Int,
    val summary: String,
    val risks: List<RetentionRiskSpot>,
    val modelId: String,
)

data class SfxCueItem(
    val lineHint: String,
    val cueType: String,
    val cueName: String,
    val note: String,
    val suggestedTag: String,
)

data class SfxCuePlanReport(
    val overallMood: String,
    val musicBedSuggestion: String,
    val cues: List<SfxCueItem>,
    val modelId: String,
)

data class SponsorAdReadResult(
    val hookLine: String,
    val fullScript: String,
    val ctaLine: String,
    val durationSec: Int,
    val modelId: String,
)

data class PromoPostPack(
    val pinnedComment: String,
    val facebookCaption: String,
    val broadcastMessage: String,
    val modelId: String,
)

data class AudienceQuizItem(
    val question: String,
    val options: List<String>,
    val answer: String,
)

data class AudienceFaqItem(
    val question: String,
    val answer: String,
)

data class AudienceEngagementPack(
    val quizzes: List<AudienceQuizItem>,
    val trivia: List<String>,
    val faqs: List<AudienceFaqItem>,
    val ctas: List<String>,
    val modelId: String,
)

data class CharacterBibleProfile(
    val name: String,
    val role: String,
    val personality: String,
    val catchphrase: String,
    val ageAndTone: String,
    val recommendedPitch: String,
    val recommendedSpeed: String,
    val recommendedPan: String,
    val castingNote: String,
)

data class CharacterBibleReport(
    val ensembleNote: String,
    val characters: List<CharacterBibleProfile>,
    val modelId: String,
)

data class ColdOpenOption(
    val style: String,
    val script: String,
)

data class ColdOpenPack(
    val dramaticBeatNote: String,
    val coldOpens: List<ColdOpenOption>,
    val cliffhangerClosing: String,
    val modelId: String,
)

data class StoryboardPanel(
    val panelNumber: Int,
    val sceneTitle: String,
    val cameraShot: String,
    val actionNote: String,
    val imagePrompt: String,
)

data class CartoonConsistencyPack(
    val styleLock: String,
    val characterLockPrompt: String,
    val negativePrompt: String,
    val expressionSheetPrompt: String,
    val colorPalette: String,
    val panels: List<StoryboardPanel>,
    val modelId: String,
)

data class ProsodyCueNote(
    val phrase: String,
    val cueNote: String,
)

data class HumanProsodyReport(
    val deliverySummary: String,
    val directedScript: String,
    val highlights: List<ProsodyCueNote>,
    val modelId: String,
)

data class PhotorealShot(
    val title: String,
    val camera: String,
    val prompt: String,
)

data class PhotorealHumanPack(
    val subjectProfile: String,
    val lightingAndLensNotes: String,
    val heroImagePrompt: String,
    val videoMotionPrompt: String,
    val negativePrompt: String,
    val shots: List<PhotorealShot>,
    val modelId: String,
)
