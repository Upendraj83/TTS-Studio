package com.example.engine

import android.content.Context
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class TtsEngineStatus {
    INITIALIZING,
    READY,
    SYNTHESIZING,
    UNAVAILABLE,
}

/**
 * Thread-safe coroutine wrapper around Android's native TextToSpeech engine.
 * Synthesizes real playable WAV audio files, captures real word/range cues for
 * SRT/VTT subtitle sync, and exposes all installed device voices.
 */
class AndroidTtsEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private val rawVoices = mutableMapOf<String, Voice>()
    private val synthesisMutex = Mutex()
    private val pendingContinuations = mutableMapOf<String, CancellableContinuation<File>>()
    private val rangeEvents = mutableMapOf<String, MutableList<Pair<Long, String>>>()
    private val utteranceStartWallMs = mutableMapOf<String, Long>()
    private val utteranceSourceText = mutableMapOf<String, String>()
    private val utteranceAuditionKeys = mutableMapOf<String, String>()

    private val _status = MutableStateFlow(TtsEngineStatus.INITIALIZING)
    val status: StateFlow<TtsEngineStatus> = _status.asStateFlow()

    private val _voices = MutableStateFlow<List<DeviceVoiceInfo>>(emptyList())
    val voices: StateFlow<List<DeviceVoiceInfo>> = _voices.asStateFlow()

    private val _engineError = MutableStateFlow<String?>(null)
    val engineError: StateFlow<String?> = _engineError.asStateFlow()

    private val _activeAuditionKey = MutableStateFlow<String?>(null)
    val activeAuditionKey: StateFlow<String?> = _activeAuditionKey.asStateFlow()

    val exportsDir: File = File(context.filesDir, "exports").apply { mkdirs() }
    val takesDir: File = File(context.filesDir, "takes").apply { mkdirs() }

    init {
        initialize()
    }

    private fun initialize() {
        _status.value = TtsEngineStatus.INITIALIZING
        _engineError.value = null
        try {
            tts = TextToSpeech(context.applicationContext) { initCode ->
                if (initCode == TextToSpeech.SUCCESS) {
                    setupListener()
                    loadVoices()
                    _status.value = TtsEngineStatus.READY
                } else {
                    _status.value = TtsEngineStatus.UNAVAILABLE
                    _engineError.value = "Device speech engine failed to initialize (code $initCode)."
                }
            }
        } catch (e: Exception) {
            _status.value = TtsEngineStatus.UNAVAILABLE
            _engineError.value = e.message ?: "No speech engine installed on this device."
        }
    }

    fun retryInitialize() {
        shutdown()
        initialize()
    }

    private fun setupListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                utteranceId?.let { id ->
                    utteranceStartWallMs[id] = System.currentTimeMillis()
                    synchronized(utteranceAuditionKeys) { utteranceAuditionKeys[id] }?.let { key ->
                        _activeAuditionKey.value = key
                    }
                }
            }

            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                if (utteranceId == null) return
                val source = utteranceSourceText[utteranceId] ?: return
                val safeStart = start.coerceIn(0, source.length)
                val safeEnd = end.coerceIn(safeStart, source.length)
                val token = source.substring(safeStart, safeEnd).trim()
                if (token.isNotEmpty()) {
                    val startMs = utteranceStartWallMs[utteranceId] ?: System.currentTimeMillis()
                    val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
                    synchronized(rangeEvents) {
                        rangeEvents.getOrPut(utteranceId) { mutableListOf() }.add(elapsed to token)
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                utteranceId ?: return
                clearAuditionKeyIfMatches(utteranceId)
                val cont = synchronized(pendingContinuations) { pendingContinuations.remove(utteranceId) }
                val file = cont?.let { File(exportsDir, "$utteranceId.wav") }
                if (cont != null && cont.isActive && file != null) {
                    cont.resume(file)
                }
            }

            @Deprecated("Deprecated in API 21")
            override fun onError(utteranceId: String?) {
                utteranceId?.let { clearAuditionKeyIfMatches(it) }
                failUtterance(utteranceId, "Speech synthesis failed.")
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                utteranceId?.let { clearAuditionKeyIfMatches(it) }
                failUtterance(utteranceId, "Speech synthesis failed (error $errorCode).")
            }
        })
    }

    private fun clearAuditionKeyIfMatches(utteranceId: String) {
        val finishedKey = synchronized(utteranceAuditionKeys) { utteranceAuditionKeys.remove(utteranceId) }
        if (finishedKey != null && _activeAuditionKey.value == finishedKey) {
            _activeAuditionKey.value = null
        }
    }

    private fun failUtterance(utteranceId: String?, message: String) {
        utteranceId ?: return
        val cont = synchronized(pendingContinuations) { pendingContinuations.remove(utteranceId) }
        if (cont != null && cont.isActive) {
            cont.resumeWithException(IllegalStateException(message))
        }
    }

    private fun loadVoices() {
        val engine = tts ?: return
        val voiceList = try {
            engine.voices.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }

        rawVoices.clear()
        val mapped = voiceList
            .sortedWith(compareBy({ it.locale.toLanguageTag() }, { it.name }))
            .map { voice ->
                rawVoices[voice.name] = voice
                val tag = voice.locale.toLanguageTag()
                val langLabel = buildString {
                    append(voice.locale.getDisplayLanguage(Locale.ENGLISH).ifBlank { voice.locale.language })
                    val country = voice.locale.getDisplayCountry(Locale.ENGLISH)
                    if (country.isNotBlank()) append(" ($country)")
                }
                val genderHint = inferGenderHint(voice.name)
                DeviceVoiceInfo(
                    id = voice.name,
                    displayName = prettifyVoiceName(voice.name, langLabel),
                    localeTag = tag,
                    languageLabel = langLabel,
                    quality = voice.quality,
                    latency = voice.latency,
                    requiresNetwork = voice.isNetworkConnectionRequired,
                    genderHint = genderHint,
                )
            }

        if (mapped.isNotEmpty()) {
            _voices.value = mapped
        } else {
            // Device/emulator exposes only default locale voice
            val loc = try {
                engine.defaultVoice?.locale ?: engine.voice?.locale ?: Locale.US
            } catch (_: Exception) {
                Locale.US
            }
            _voices.value = listOf(
                DeviceVoiceInfo(
                    id = "default",
                    displayName = "System Default Voice",
                    localeTag = loc.toLanguageTag(),
                    languageLabel = loc.getDisplayName(Locale.ENGLISH),
                    quality = Voice.QUALITY_NORMAL,
                    latency = Voice.LATENCY_NORMAL,
                    requiresNetwork = false,
                    genderHint = "Neutral",
                ),
            )
        }
    }

    /** Find the best matching installed voice for a voice ID or locale hint (e.g., "bn-IN") and optional gender preference. */
    fun resolveVoiceId(voiceOrLocale: String, preferredGender: String? = null): String {
        val list = _voices.value
        if (list.isEmpty()) return "default"
        list.firstOrNull { it.id.equals(voiceOrLocale, ignoreCase = true) }?.let { return it.id }
        val wantGender = preferredGender?.takeIf { it.equals("Female", true) || it.equals("Male", true) }
        if (wantGender != null) {
            list.firstOrNull { it.localeTag.equals(voiceOrLocale, ignoreCase = true) && !it.requiresNetwork && it.genderHint.equals(wantGender, true) }?.let { return it.id }
            list.firstOrNull { it.localeTag.equals(voiceOrLocale, ignoreCase = true) && it.genderHint.equals(wantGender, true) }?.let { return it.id }
        }
        list.firstOrNull { it.localeTag.equals(voiceOrLocale, ignoreCase = true) && !it.requiresNetwork }?.let { return it.id }
        list.firstOrNull { it.localeTag.equals(voiceOrLocale, ignoreCase = true) }?.let { return it.id }
        val langPrefix = voiceOrLocale.substringBefore('-').lowercase(Locale.US)
        if (wantGender != null) {
            list.firstOrNull { it.localeTag.lowercase(Locale.US).startsWith(langPrefix) && !it.requiresNetwork && it.genderHint.equals(wantGender, true) }?.let { return it.id }
            list.firstOrNull { it.localeTag.lowercase(Locale.US).startsWith(langPrefix) && it.genderHint.equals(wantGender, true) }?.let { return it.id }
        }
        list.firstOrNull { it.localeTag.lowercase(Locale.US).startsWith(langPrefix) && !it.requiresNetwork }?.let { return it.id }
        list.firstOrNull { it.localeTag.lowercase(Locale.US).startsWith(langPrefix) }?.let { return it.id }
        return list.firstOrNull { it.localeTag.startsWith("en", ignoreCase = true) }?.id ?: list.first().id
    }

    /** Live audition playback through Android TTS speaker output. */
    fun auditionVoice(
        text: String,
        voiceId: String,
        ratePercent: Int = 0,
        pitchPercent: Int = 0,
    ) {
        auditionWithKey(
            auditionKey = voiceId,
            text = text,
            voiceId = voiceId,
            ratePercent = ratePercent,
            pitchPercent = pitchPercent,
        )
    }

    /** Live audition playback tracked under [auditionKey] so UI can display Stop / live bars. */
    fun auditionWithKey(
        auditionKey: String,
        text: String,
        voiceId: String,
        ratePercent: Int = 0,
        pitchPercent: Int = 0,
        preferredGender: String? = null,
    ) {
        val engine = tts ?: return
        if (_status.value == TtsEngineStatus.UNAVAILABLE) return
        val resolvedId = resolveVoiceId(voiceId, preferredGender)
        val sample = text.trim().ifBlank { "Hello! This is a preview from Text to Speech Studio." }
            .take(280)
        applyVoiceConfig(engine, resolvedId, ratePercent, pitchPercent)
        val id = "audition_${System.currentTimeMillis()}"
        synchronized(utteranceAuditionKeys) {
            utteranceAuditionKeys[id] = auditionKey
        }
        _activeAuditionKey.value = auditionKey
        engine.speak(sample, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    fun stopSpeaking() {
        synchronized(utteranceAuditionKeys) { utteranceAuditionKeys.clear() }
        _activeAuditionKey.value = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    /** Synthesize a single text clip to a real 16-bit PCM WAV with SRT/VTT subtitles. */
    suspend fun synthesizeSingle(
        text: String,
        voiceId: String,
        ratePercent: Int,
        pitchPercent: Int,
        volumePercent: Int,
        rules: List<PronunciationRule> = emptyList(),
        speaker: String? = null,
        outputDir: File = exportsDir,
        filePrefix: String = "tts",
        emotionConfig: LineEmotionConfig = LineEmotionConfig(),
        masteringStage: LineMasteringStage = LineMasteringStage(),
        acousticFilter: AcousticFilter = AcousticFilter.NONE,
        voiceMorph: VoiceMorphEffect = VoiceMorphEffect.NONE,
    ): SynthesisResult = synthesisMutex.withLock {
        val engine = tts ?: throw IllegalStateException("TTS engine is not initialized.")
        if (_status.value == TtsEngineStatus.UNAVAILABLE) {
            throw IllegalStateException(_engineError.value ?: "TTS engine is unavailable.")
        }

        val cleaned = text.trim()
        require(cleaned.isNotEmpty()) { "Enter text to synthesize." }

        val resolvedId = resolveVoiceId(voiceId)
        val voiceInfo = _voices.value.firstOrNull { it.id == resolvedId }
        val voiceLocale = voiceInfo?.localeTag ?: Locale.US.toLanguageTag()

        _status.value = TtsEngineStatus.SYNTHESIZING
        try {
            val id = "${filePrefix}_${UUID.randomUUID().toString().take(8)}"
            val targetFile = File(outputDir, "$id.wav")

            if (InlineScriptTags.hasTags(cleaned)) {
                val segments = InlineScriptTags.parseSegments(cleaned)
                val segPcms = mutableListOf<WavPcmData>()
                val segCues = mutableListOf<SubtitleCue>()
                var cursorMs = 0L
                var sampleRate = WavAudioProcessor.TARGET_SAMPLE_RATE
                val baseCueList = mutableListOf<String>()
                var lastEffRate = ratePercent

                for ((segIdx, seg) in segments.withIndex()) {
                    val segText = seg.text.trim()
                    val segEmotionCfg = if (seg.emotionOverride != null) {
                        LineEmotionConfig(
                            emotion = seg.emotionOverride,
                            intensityPercent = emotionConfig.clampedIntensity.takeIf { it > 0 } ?: 75,
                        )
                    } else {
                        emotionConfig
                    }
                    val effRate = EmotionModulation.effectiveRatePercent(ratePercent, segEmotionCfg)
                    val effPitch = EmotionModulation.effectivePitchPercent(pitchPercent, segEmotionCfg)
                    val effVolume = EmotionModulation.effectiveVolumePercent(volumePercent, segEmotionCfg)
                    lastEffRate = effRate

                    if (segText.isNotEmpty()) {
                        baseCueList.add(segText)
                        val spokenSeg = TextAnalyzer.applyPronunciation(segText, rules, voiceLocale)
                        val segId = "${id}_s$segIdx"
                        val segFile = File(exportsDir, "$segId.wav")
                        applyVoiceConfig(engine, resolvedId, effRate, effPitch)
                        utteranceSourceText[segId] = spokenSeg
                        synchronized(rangeEvents) { rangeEvents.remove(segId) }
                        synthesizeToFileSuspend(engine, spokenSeg, segFile, segId)
                        val segPcm = withContext(Dispatchers.IO) {
                            var pcm = WavAudioProcessor.readWav(segFile)
                            pcm = EmotionModulation.applyEmotionDsp(pcm, segEmotionCfg)
                            pcm = MasteringDspStage.applyMasteringStage(pcm, masteringStage)
                            pcm = VoiceMorphEngine.apply(pcm, voiceMorph)
                            pcm = AcousticFilterEngine.apply(pcm, acousticFilter)
                            pcm = WavAudioProcessor.applyVolumePercent(pcm, effVolume)
                            runCatching { segFile.delete() }
                            pcm
                        }
                        if (segPcm.samples.isNotEmpty()) {
                            sampleRate = segPcm.sampleRate
                            segPcms.add(segPcm)
                            val durMs = segPcm.durationMs
                            segCues.add(
                                SubtitleCue(
                                    startMs = cursorMs,
                                    endMs = cursorMs + durMs,
                                    text = segText,
                                    speaker = speaker,
                                ),
                            )
                            cursorMs += durMs
                        }
                    }

                    if (seg.pauseAfterMs > 0L) {
                        val silenceLen = ((sampleRate * seg.pauseAfterMs) / 1000L).toInt().coerceAtLeast(1)
                        segPcms.add(WavPcmData(sampleRate, ShortArray(silenceLen)))
                        cursorMs += seg.pauseAfterMs
                    }
                }

                val result = withContext(Dispatchers.IO) {
                    val totalSamples = segPcms.sumOf { it.samples.size }
                    val merged = ShortArray(totalSamples)
                    var offset = 0
                    for (p in segPcms) {
                        p.samples.copyInto(merged, destinationOffset = offset)
                        offset += p.samples.size
                    }
                    val finalPcm = WavPcmData(sampleRate, merged)
                    WavAudioProcessor.writeWav(targetFile, finalPcm)

                    val plainScript = baseCueList.joinToString(" ").ifBlank { InlineScriptTags.stripTags(cleaned) }
                    val durationMs = finalPcm.durationMs
                    val srt = TextAnalyzer.formatSrt(segCues)
                    val vtt = TextAnalyzer.formatVtt(segCues)
                    val metrics = TextAnalyzer.analyzeText(plainScript, lastEffRate)
                    val peaks = WavAudioProcessor.extractWaveformPeaks(finalPcm, 64)
                    val stats = WavAudioProcessor.computeStats(finalPcm, clipCount = segPcms.size.coerceAtLeast(1))

                    SynthesisResult(
                        id = id,
                        audioPath = targetFile.absolutePath,
                        durationMs = durationMs,
                        charCount = metrics.charCount,
                        wordCount = metrics.wordCount,
                        voiceLabel = voiceInfo?.displayName ?: resolvedId,
                        cues = segCues,
                        srtContent = srt,
                        vttContent = vtt,
                        waveformPeaks = peaks,
                        mixStats = stats,
                        mode = "single",
                    )
                }
                result
            } else {
                val spokenText = TextAnalyzer.applyPronunciation(
                    text = cleaned,
                    rules = rules,
                    voiceLocale = voiceLocale,
                )
                val rawFile = File(exportsDir, "$id.wav")

                val effRate = EmotionModulation.effectiveRatePercent(ratePercent, emotionConfig)
                val effPitch = EmotionModulation.effectivePitchPercent(pitchPercent, emotionConfig)
                val effVolume = EmotionModulation.effectiveVolumePercent(volumePercent, emotionConfig)

                applyVoiceConfig(engine, resolvedId, effRate, effPitch)
                utteranceSourceText[id] = spokenText
                synchronized(rangeEvents) { rangeEvents.remove(id) }

                synthesizeToFileSuspend(engine, spokenText, rawFile, id)

                val result = withContext(Dispatchers.IO) {
                    var pcm = WavAudioProcessor.readWav(rawFile)
                    pcm = EmotionModulation.applyEmotionDsp(pcm, emotionConfig)
                    pcm = MasteringDspStage.applyMasteringStage(pcm, masteringStage)
                    pcm = VoiceMorphEngine.apply(pcm, voiceMorph)
                    pcm = AcousticFilterEngine.apply(pcm, acousticFilter)
                    pcm = WavAudioProcessor.applyVolumePercent(pcm, effVolume)
                    val modified = effVolume != 0 ||
                        (emotionConfig.emotion != LineEmotion.NEUTRAL && emotionConfig.clampedIntensity > 0) ||
                        masteringStage.isActive ||
                        voiceMorph != VoiceMorphEffect.NONE ||
                        acousticFilter != AcousticFilter.NONE
                    if (targetFile != rawFile) {
                        WavAudioProcessor.writeWav(targetFile, pcm)
                        rawFile.delete()
                    } else if (modified) {
                        WavAudioProcessor.writeWav(rawFile, pcm)
                    }

                    val durationMs = pcm.durationMs
                    val cues = buildCuesFromRangesOrFallback(id, cleaned, durationMs, speaker)
                    val srt = TextAnalyzer.formatSrt(cues)
                    val vtt = TextAnalyzer.formatVtt(cues)
                    val metrics = TextAnalyzer.analyzeText(cleaned, effRate)
                    val peaks = WavAudioProcessor.extractWaveformPeaks(pcm, 64)
                    val stats = WavAudioProcessor.computeStats(pcm, clipCount = 1)

                    SynthesisResult(
                        id = id,
                        audioPath = targetFile.absolutePath,
                        durationMs = durationMs,
                        charCount = metrics.charCount,
                        wordCount = metrics.wordCount,
                        voiceLabel = voiceInfo?.displayName ?: resolvedId,
                        cues = cues,
                        srtContent = srt,
                        vttContent = vtt,
                        waveformPeaks = peaks,
                        mixStats = stats,
                        mode = "single",
                    )
                }
                result
            }
        } finally {
            _status.value = if (tts != null) TtsEngineStatus.READY else TtsEngineStatus.UNAVAILABLE
        }
    }

    /** Synthesize a multi-speaker list of lines and mix into a single master WAV with synced captions. */
    suspend fun synthesizeMultiLine(
        lines: List<DialogueLine>,
        speakerGainsDb: Map<String, Float> = emptyMap(),
        rules: List<PronunciationRule> = emptyList(),
        mode: String = "dialogue",
        onProgress: (current: Int, total: Int, speaker: String) -> Unit = { _, _, _ -> },
    ): SynthesisResult = synthesisMutex.withLock {
        val engine = tts ?: throw IllegalStateException("TTS engine is not initialized.")
        if (_status.value == TtsEngineStatus.UNAVAILABLE) {
            throw IllegalStateException(_engineError.value ?: "TTS engine is unavailable.")
        }
        val validLines = lines.filter { it.text.isNotBlank() }
        require(validLines.isNotEmpty()) { "Add at least one non-empty line." }

        _status.value = TtsEngineStatus.SYNTHESIZING
        val tempFiles = mutableListOf<File>()
        try {
            val clips = mutableListOf<MixClip>()
            var totalWords = 0
            var totalChars = 0

            validLines.forEachIndexed { index, line ->
                onProgress(index + 1, validLines.size, line.speaker)
                val resolvedId = resolveVoiceId(line.voiceId)
                val voiceInfo = _voices.value.firstOrNull { it.id == resolvedId }
                val spokenText = TextAnalyzer.applyPronunciation(
                    text = line.text.trim(),
                    rules = rules,
                    voiceLocale = voiceInfo?.localeTag ?: Locale.US.toLanguageTag(),
                )
                val uttId = "tmp_${UUID.randomUUID().toString().take(8)}"
                val tmpFile = File(exportsDir, "$uttId.wav")
                tempFiles += tmpFile

                val effRate = EmotionModulation.effectiveRatePercent(line.ratePercent, line.emotionConfig)
                val effPitch = EmotionModulation.effectivePitchPercent(line.pitchPercent, line.emotionConfig)
                val effVolume = EmotionModulation.effectiveVolumePercent(line.volumePercent, line.emotionConfig)

                applyVoiceConfig(engine, resolvedId, effRate, effPitch)
                utteranceSourceText[uttId] = spokenText
                synchronized(rangeEvents) { rangeEvents.remove(uttId) }

                synthesizeToFileSuspend(engine, spokenText, tmpFile, uttId)

                val pcm = withContext(Dispatchers.IO) {
                    val modulated = EmotionModulation.applyEmotionDsp(WavAudioProcessor.readWav(tmpFile), line.emotionConfig)
                    val mastered = MasteringDspStage.applyMasteringStage(modulated, line.masteringStage)
                    val morphed = VoiceMorphEngine.apply(mastered, line.voiceMorph)
                    val filtered = AcousticFilterEngine.apply(morphed, line.acousticFilter)
                    WavAudioProcessor.applyVolumePercent(filtered, effVolume)
                }
                val cues = buildCuesFromRangesOrFallback(uttId, line.text.trim(), pcm.durationMs, line.speaker)
                val metrics = TextAnalyzer.analyzeText(line.text, effRate)
                totalWords += metrics.wordCount
                totalChars += metrics.charCount

                clips += MixClip(
                    speaker = line.speaker,
                    pcm = pcm,
                    gainDb = speakerGainsDb[line.speaker] ?: 0f,
                    pauseAfterMs = line.pauseAfterMs,
                    cues = cues,
                )
                utteranceSourceText.remove(uttId)
                utteranceStartWallMs.remove(uttId)
                synchronized(rangeEvents) { rangeEvents.remove(uttId) }
            }

            val mixId = "${mode}_${UUID.randomUUID().toString().take(8)}"
            val masterFile = File(exportsDir, "$mixId.wav")

            withContext(Dispatchers.IO) {
                val (masterPcm, cuesAndStats) = WavAudioProcessor.mixClips(clips, masterFile)
                val (mergedCues, stats) = cuesAndStats
                val srt = TextAnalyzer.formatSrt(mergedCues)
                val vtt = TextAnalyzer.formatVtt(mergedCues)
                val peaks = WavAudioProcessor.extractWaveformPeaks(masterPcm, 72)

                SynthesisResult(
                    id = mixId,
                    audioPath = masterFile.absolutePath,
                    durationMs = masterPcm.durationMs,
                    charCount = totalChars,
                    wordCount = totalWords,
                    voiceLabel = "${validLines.map { it.speaker }.distinct().size} Speakers",
                    cues = mergedCues,
                    srtContent = srt,
                    vttContent = vtt,
                    waveformPeaks = peaks,
                    mixStats = stats,
                    mode = mode,
                )
            }
        } finally {
            tempFiles.forEach { it.delete() }
            _status.value = if (tts != null) TtsEngineStatus.READY else TtsEngineStatus.UNAVAILABLE
        }
    }

    private suspend fun synthesizeToFileSuspend(
        engine: TextToSpeech,
        text: String,
        targetFile: File,
        utteranceId: String,
    ): File = suspendCancellableCoroutine { cont ->
        synchronized(pendingContinuations) {
            pendingContinuations[utteranceId] = cont
        }
        cont.invokeOnCancellation {
            synchronized(pendingContinuations) { pendingContinuations.remove(utteranceId) }
            try {
                engine.stop()
            } catch (_: Exception) {
            }
        }
        val code = engine.synthesizeToFile(text, null, targetFile, utteranceId)
        if (code != TextToSpeech.SUCCESS) {
            synchronized(pendingContinuations) { pendingContinuations.remove(utteranceId) }
            if (cont.isActive) {
                cont.resumeWithException(IllegalStateException("TTS synthesizeToFile failed (code $code)."))
            }
        }
    }

    private fun buildCuesFromRangesOrFallback(
        utteranceId: String,
        originalText: String,
        durationMs: Long,
        speaker: String?,
    ): List<SubtitleCue> {
        val captured = synchronized(rangeEvents) { rangeEvents.remove(utteranceId).orEmpty() }
        utteranceSourceText.remove(utteranceId)
        utteranceStartWallMs.remove(utteranceId)

        // When multiple phrase ranges were captured cleanly, group them into readable subtitle lines
        if (captured.size >= 4 && durationMs > 0L) {
            val cues = mutableListOf<SubtitleCue>()
            val wordsPerCue = 6
            var i = 0
            while (i < captured.size) {
                val endIdx = (i + wordsPerCue).coerceAtMost(captured.size)
                val slice = captured.subList(i, endIdx)
                val start = slice.first().first.coerceIn(0L, (durationMs - 100L).coerceAtLeast(0L))
                val nextStart = if (endIdx < captured.size) {
                    captured[endIdx].first.coerceIn(start + 120L, durationMs)
                } else {
                    durationMs
                }
                cues += SubtitleCue(
                    startMs = start,
                    endMs = nextStart.coerceAtLeast(start + 100L),
                    text = slice.joinToString(" ") { it.second },
                    speaker = speaker,
                )
                i = endIdx
            }
            if (cues.isNotEmpty()) return cues
        }

        return TextAnalyzer.buildProportionalCues(originalText, durationMs, speaker = speaker)
    }

    private fun applyVoiceConfig(
        engine: TextToSpeech,
        voiceId: String,
        ratePercent: Int,
        pitchPercent: Int,
    ) {
        val targetVoice = rawVoices[voiceId]
        if (targetVoice != null) {
            try {
                engine.voice = targetVoice
            } catch (_: Exception) {
            }
        } else if (voiceId.contains('-')) {
            try {
                engine.language = Locale.forLanguageTag(voiceId)
            } catch (_: Exception) {
            }
        }
        val speechRate = (1.0f + ratePercent / 100f).coerceIn(0.35f, 2.5f)
        val pitch = (1.0f + pitchPercent / 100f).coerceIn(0.45f, 2.0f)
        engine.setSpeechRate(speechRate)
        engine.setPitch(pitch)
    }

    private fun prettifyVoiceName(rawName: String, langLabel: String): String {
        val cleaned = rawName
            .substringAfterLast('-')
            .replace("local", "", ignoreCase = true)
            .replace("network", "", ignoreCase = true)
            .trim('#', '-', '_', ' ')
        return if (cleaned.isNotBlank() && cleaned.length <= 14) {
            "$langLabel · ${cleaned.uppercase(Locale.US)}"
        } else {
            val short = rawName.takeLast(8).uppercase(Locale.US)
            "$langLabel · $short"
        }
    }

    private fun inferGenderHint(name: String): String {
        val low = name.lowercase(Locale.US)
        return when {
            low.contains("female") || low.contains("tpf") || low.contains("sfg") ||
                low.contains("iom") || low.contains("woman") ||
                low.contains("-bnf-") || low.contains("-bnx-") || low.contains("-ban-") -> "Female"
            low.contains("male") || low.contains("tpd") || low.contains("man") ||
                low.contains("-bnm-") || low.contains("-bng-") -> "Male"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && low.contains("en-us") -> "Neural"
            else -> "Standard"
        }
    }

    fun shutdown() {
        synchronized(pendingContinuations) {
            pendingContinuations.values.forEach { it.cancel() }
            pendingContinuations.clear()
        }
        synchronized(utteranceAuditionKeys) { utteranceAuditionKeys.clear() }
        _activeAuditionKey.value = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }
}
