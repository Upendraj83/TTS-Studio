package com.example.engine

/** Curated or user-saved voice preset with rate/pitch/volume tuning. */
data class VoicePreset(
    val id: String,
    val name: String,
    val description: String,
    val preferredLocale: String,
    val ratePercent: Int,
    val pitchPercent: Int,
    val volumePercent: Int = 0,
    val isCustom: Boolean = false,
    val voiceId: String? = null,
)

/** Real-time analytics on input text (ported from TTSStudioEngine.analyze_text). */
data class TextMetrics(
    val charCount: Int = 0,
    val charCountNoSpaces: Int = 0,
    val wordCount: Int = 0,
    val sentenceCount: Int = 0,
    val estimatedDurationSeconds: Double = 0.0,
    val readingGradeLevel: String = "N/A",
)

/** Synchronized subtitle cue in milliseconds. */
data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val speaker: String? = null,
)

/** Parsed dialogue line from a multi-speaker script. */
data class DialogueLine(
    val id: String,
    val speaker: String,
    val text: String,
    val voiceId: String,
    val ratePercent: Int = 0,
    val pitchPercent: Int = 0,
    val volumePercent: Int = 0,
    val pauseAfterMs: Int = 350,
    val emotionConfig: LineEmotionConfig = LineEmotionConfig(),
    val masteringStage: LineMasteringStage = LineMasteringStage(),
    val customVoiceOverrideId: String? = null,
    val sfxStingId: String? = null,
    val sceneAmbienceId: String? = null,
    val acousticFilter: AcousticFilter = AcousticFilter.NONE,
    val voiceMorph: VoiceMorphEffect = VoiceMorphEffect.NONE,
)

/** Spelling-to-spoken pronunciation override rule (ported from studio_audio.pronunciation). */
data class PronunciationRule(
    val id: String,
    val word: String,
    val spoken: String,
    val locale: String = "",
)

/** Device-installed voice descriptor from Android TextToSpeech. */
data class DeviceVoiceInfo(
    val id: String,
    val displayName: String,
    val localeTag: String,
    val languageLabel: String,
    val quality: Int,
    val latency: Int,
    val requiresNetwork: Boolean,
    val genderHint: String,
)

/** Peak & RMS metering metadata matching studio_project.mix output. */
data class AudioMixStats(
    val durationSec: Double,
    val sampleRate: Int,
    val peakDbfs: Double?,
    val rmsDbfs: Double?,
    val clipCount: Int,
)

/** Output from synthesizing a clip or multi-speaker track. */
data class SynthesisResult(
    val id: String,
    val audioPath: String,
    val durationMs: Long,
    val charCount: Int,
    val wordCount: Int,
    val voiceLabel: String,
    val cues: List<SubtitleCue>,
    val srtContent: String,
    val vttContent: String,
    val waveformPeaks: List<Float>,
    val mixStats: AudioMixStats,
    val mode: String = "single",
)

/** Curated studio presets ported from AIwolfie/text-to-speech-studio. */
object BuiltInPresets {
    val all: List<VoicePreset> = listOf(
        VoicePreset(
            id = "tiktok",
            name = "TikTok / Reel",
            description = "High-energy, punchy cadence for short-form video",
            preferredLocale = "en-US",
            ratePercent = 18,
            pitchPercent = 6,
            volumePercent = 5,
        ),
        VoicePreset(
            id = "podcast",
            name = "Podcast Host",
            description = "Deep, warm, balanced broadcast quality",
            preferredLocale = "en-US",
            ratePercent = 0,
            pitchPercent = -10,
            volumePercent = 0,
        ),
        VoicePreset(
            id = "storyteller",
            name = "Storyteller",
            description = "Expressive British cadence for audiobooks & lore",
            preferredLocale = "en-GB",
            ratePercent = -8,
            pitchPercent = -4,
            volumePercent = 0,
        ),
        VoicePreset(
            id = "trailer",
            name = "Movie Trailer",
            description = "Deep, dramatic, cinematic heavyweight tone",
            preferredLocale = "en-US",
            ratePercent = -18,
            pitchPercent = -30,
            volumePercent = 15,
        ),
        VoicePreset(
            id = "calm_asmr",
            name = "Calm / ASMR",
            description = "Gentle, soothing pace for mindfulness & sleep",
            preferredLocale = "en-US",
            ratePercent = -24,
            pitchPercent = -8,
            volumePercent = -10,
        ),
        VoicePreset(
            id = "news_anchor",
            name = "News Anchor",
            description = "Crisp, authoritative journalistic delivery",
            preferredLocale = "en-US",
            ratePercent = 8,
            pitchPercent = 0,
            volumePercent = 0,
        ),
        VoicePreset(
            id = "anime_upbeat",
            name = "Anime Upbeat",
            description = "Energetic, bright, youthful acting tone",
            preferredLocale = "en-US",
            ratePercent = 20,
            pitchPercent = 24,
            volumePercent = 5,
        ),
        VoicePreset(
            id = "cyberpunk_ai",
            name = "Sci-Fi AI",
            description = "Sharp, crisp, futuristic digital assistant",
            preferredLocale = "en-US",
            ratePercent = 12,
            pitchPercent = 32,
            volumePercent = 5,
        ),
        VoicePreset(
            id = "hindi_rj",
            name = "Hindi Radio RJ",
            description = "Expressive Hindi / Hinglish radio host cadence",
            preferredLocale = "hi-IN",
            ratePercent = 8,
            pitchPercent = 2,
            volumePercent = 0,
        ),
        VoicePreset(
            id = "spanish_latam",
            name = "Spanish LatAm",
            description = "Warm Latin American Spanish narration",
            preferredLocale = "es-MX",
            ratePercent = 0,
            pitchPercent = 0,
            volumePercent = 0,
        ),
        VoicePreset(
            id = "french_chic",
            name = "French Chic",
            description = "Smooth Parisian French storytelling diction",
            preferredLocale = "fr-FR",
            ratePercent = -5,
            pitchPercent = 0,
            volumePercent = 0,
        ),
        VoicePreset(
            id = "japanese_anime",
            name = "Japanese Tokyo",
            description = "Expressive Tokyo Japanese narration & dialogue",
            preferredLocale = "ja-JP",
            ratePercent = 6,
            pitchPercent = 12,
            volumePercent = 0,
        ),
        VoicePreset(
            id = "bengali_female",
            name = "Bengali Female",
            description = "Warm Kolkata Bengali narration & podcast host",
            preferredLocale = "bn-IN",
            ratePercent = -2,
            pitchPercent = 6,
            volumePercent = 2,
        ),
        VoicePreset(
            id = "bengali_male",
            name = "Bengali Male",
            description = "Deep, clear Bengali news & documentary voice",
            preferredLocale = "bn-IN",
            ratePercent = -6,
            pitchPercent = -18,
            volumePercent = 6,
        ),
        VoicePreset(
            id = "bn_bd_drama_female",
            name = "BD Drama Female",
            description = "Emotional Bangladeshi Bengali lead for AI drama & heartbreak",
            preferredLocale = "bn-BD",
            ratePercent = -12,
            pitchPercent = 6,
            volumePercent = 4,
        ),
        VoicePreset(
            id = "bn_bd_drama_male",
            name = "BD Drama Male",
            description = "Deep Dhaka cinema baritone for thrillers & dramatic narration",
            preferredLocale = "bn-BD",
            ratePercent = -16,
            pitchPercent = -26,
            volumePercent = 10,
        ),
        VoicePreset(
            id = "en_drama_female",
            name = "Drama Heroine (EN)",
            description = "Tense British thriller lead for noir & prestige AI drama",
            preferredLocale = "en-GB",
            ratePercent = -12,
            pitchPercent = -6,
            volumePercent = 4,
        ),
        VoicePreset(
            id = "en_villain_male",
            name = "Dark Villain (EN)",
            description = "Menacing slow-burn baritone for antagonists & suspense",
            preferredLocale = "en-GB",
            ratePercent = -15,
            pitchPercent = -24,
            volumePercent = 8,
        ),
        VoicePreset(
            id = "en_suspense_whisper",
            name = "Suspense Whisper",
            description = "Hushed dramatic cadence for horror, mystery & eerie twists",
            preferredLocale = "en-US",
            ratePercent = -20,
            pitchPercent = -10,
            volumePercent = -6,
        ),
    )

    val SAMPLE_DIALOGUE_SCRIPT: String = """
        # Supported formats:
        #   [Speaker | en-US | rate=+5% | pitch=-4Hz]: Text
        #   Speaker: Text
        [Narrator | en-US | rate=-4% | pitch=-10Hz]: In a world crowded with complex voice tools, a pocket studio emerged.
        [Alice | en-US | rate=+6% | pitch=+12Hz]: Hey Bob! Did you see the new Text to Speech Studio? It renders real WAV tracks and synced subtitles right on device.
        [Bob | en-US | rate=+0% | pitch=-12Hz]: Not only that, Alice! You can tune speed, pitch, speaker gains, and pronunciation rules in one timeline.
        [Alice | en-US | rate=+4% | pitch=+10Hz]: And we can build entire podcasts, scripts, and voiceovers offline?
        [Bob | en-US | rate=+10% | pitch=-8Hz]: Absolutely. Fast, private, and export-ready in seconds.
        [Narrator | en-US | rate=-5% | pitch=-12Hz]: Welcome to the next generation of voice synthesis.
    """.trimIndent()
}
