package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CustomPresetEntity
import com.example.data.HistoryEntity
import com.example.data.ProjectEntity
import com.example.data.ProjectLineEntity
import com.example.data.ShareUtils
import com.example.data.StudioBackupManager
import com.example.data.StudioRepository
import com.example.engine.AndroidTtsEngine
import com.example.engine.AudioCleanupConfig
import com.example.engine.AudioCleanupEngine
import com.example.engine.AudioFadeAndTrimEngine
import com.example.engine.AudioTempoEngine
import com.example.engine.BumperStitcherEngine
import com.example.engine.PlosiveCleanStats
import com.example.engine.PlosiveDeBreathEngine
import com.example.engine.ReleaseChecklistStore
import com.example.engine.ReleaseEpisodePlan
import com.example.engine.AbCompareEngine
import com.example.engine.AudioWatermarkEngine
import com.example.engine.AutoDuckingConfig
import com.example.engine.AutoDuckingEngine
import com.example.engine.BleepMaskEngine
import com.example.engine.BuiltInDuckBed
import com.example.engine.MaskSegment
import com.example.engine.RoomToneEngine
import com.example.engine.RoomTonePreset
import com.example.engine.SilenceCompactorEngine
import com.example.engine.StereoPanEngine
import com.example.engine.SubtitleEditorEngine
import com.example.engine.VoiceMemoItem
import com.example.engine.VoiceMemoStore
import com.example.engine.BeatMarkerType
import com.example.engine.BrandSnippetItem
import com.example.engine.BrandSnippetStore
import com.example.engine.CreativeFxEngine
import com.example.engine.CreativeFxMode
import com.example.engine.EqBandConfig
import com.example.engine.GraphicEqEngine
import com.example.engine.SceneBeatMarker
import com.example.engine.SceneBeatSheetStore
import com.example.engine.SnippetCategory
import com.example.engine.ExciterConfig
import com.example.engine.HarmonicExciterEngine
import com.example.engine.NoiseGateConfig
import com.example.engine.NoiseGateEngine
import com.example.engine.TeaserCutterEngine
import com.example.engine.TeaserHighlight
import com.example.engine.WatermarkConfig
import com.example.engine.AudioDecoder
import com.example.engine.BdAmbienceMixerEngine
import com.example.engine.BdAmbiencePreset
import com.example.engine.HumanizerConfig
import com.example.engine.VoiceHumanizerEngine
import com.example.ui.components.CartoonConsistencyUiState
import com.example.ui.components.ColdOpenUiState
import com.example.ui.components.HumanProsodyUiState
import com.example.ui.components.PhotorealHumanUiState
import com.example.firebase.AudienceEngagementPack
import com.example.firebase.CharacterBibleReport
import com.example.firebase.CommunityPollItem
import com.example.firebase.PromoPostPack
import com.example.firebase.RetentionRiskReport
import com.example.firebase.SfxCuePlanReport
import com.example.firebase.SponsorAdReadResult
import com.example.firebase.TitleHookScoreItem
import com.example.ui.components.PromoSlotPosition
import com.example.engine.AudioMastering
import com.example.engine.AudioMixStats
import com.example.engine.AudioPlayerController
import com.example.engine.AudioTelemetryFrame
import com.example.engine.AudiogramAspectRatio
import com.example.engine.AudiogramCaptionPosition
import com.example.engine.AudiogramExportConfig
import com.example.engine.AudiogramExporter
import com.example.engine.AudiogramVisualMode
import com.example.engine.BdStoryVibe
import com.example.engine.BuiltInPresets
import com.example.engine.CloneAiAnalysis
import com.example.engine.CloneSampleClip
import com.example.engine.CloneTrainingHyperparams
import com.example.engine.ClonedSpeakerModel
import com.example.engine.CustomCharacter
import com.example.engine.CustomCharacterStore
import com.example.engine.CustomSoundItem
import com.example.engine.CustomSoundStore
import com.example.engine.DeviceVoiceInfo
import com.example.engine.DialogueAutoDirector
import com.example.engine.DialogueCastPreset
import com.example.engine.DialogueLine
import com.example.engine.DialogueTemplates
import com.example.engine.DocAnalysisEngine
import com.example.engine.DocQaMessage
import com.example.engine.DocumentAnalysisResult
import com.example.engine.DocumentHistoryItem
import com.example.engine.AcousticFilter
import com.example.engine.BanglaNumberToWords
import com.example.engine.BanglaPacingPolisher
import com.example.engine.BengaliDialect
import com.example.engine.CustomSeriesTemplate
import com.example.engine.DramaAmbienceBed
import com.example.engine.DramaSfxEngine
import com.example.engine.DramaSfxSting
import com.example.engine.EmotionModulation
import com.example.engine.GlobalPronunciationStore
import com.example.engine.MySeriesTemplateStore
import com.example.engine.PreparedDocument
import com.example.engine.ProMasteringChainEngine
import com.example.engine.ProMasteringChainPreset
import com.example.engine.SceneColorFilter
import com.example.engine.ScriptVaultItem
import com.example.engine.ScriptVaultStore
import com.example.engine.SplitChapter
import com.example.engine.StudioBackupBundle
import com.example.engine.StudioBackupCodec
import com.example.engine.VaultCategory
import com.example.engine.VoiceMorphEffect
import com.example.ui.components.PublishingKitUiState
import com.example.engine.SceneAudioSource
import com.example.engine.SceneMotionStyle
import com.example.engine.SceneSlide
import com.example.engine.SceneSubtitlePosition
import com.example.engine.SceneSubtitleSize
import com.example.engine.SceneSubtitleStyle
import com.example.engine.SceneVideoExporter
import com.example.engine.SceneVisualizerStyle
import com.example.engine.SeriesContinuityStore
import com.example.engine.SeriesMemoryEntry
import com.example.engine.VideoExportItem
import com.example.engine.VideoExportScanner
import com.example.engine.ImpulseResponsePreset
import com.example.engine.LineEmotion
import com.example.engine.LineEmotionConfig
import com.example.engine.LineMasteringStage
import com.example.engine.LivePhraseEntry
import com.example.engine.LivePhrasebookStore
import com.example.engine.LoudnessTarget
import com.example.engine.MasteringDspStage
import com.example.engine.MasteringPreset
import com.example.engine.MicAudioRecorder
import com.example.engine.NeuralVoiceProfile
import com.example.engine.ParametricEqConfig
import com.example.engine.ParametricEqPreset
import com.example.engine.PlaybackState
import com.example.engine.PresetShareCodec
import com.example.engine.ProjectShowNotes
import com.example.engine.PronunciationRule
import com.example.engine.PublishingBundleExporter
import com.example.engine.ReverbIrConfig
import com.example.engine.SubtitleCue
import com.example.engine.SynthesisResult
import com.example.engine.TextAnalyzer
import com.example.engine.TextMetrics
import com.example.engine.TimelineSubtitleBuilder
import com.example.engine.TtsEngineStatus
import com.example.engine.VoiceCloningEngine
import com.example.engine.VoiceDirectoryCatalog
import com.example.engine.VoiceEmbeddingProfile
import com.example.engine.VoicePreset
import com.example.engine.VoiceSampleAnalyzer
import com.example.engine.WavAudioProcessor
import com.example.engine.WavPcmData
import com.example.ui.screens.AiLabMode
import com.example.firebase.CloudPreset
import com.example.firebase.CloudProject
import com.example.firebase.CloudSpeakerModel
import com.example.firebase.CloudStudioRepository
import com.example.firebase.CloudVoiceEmbedding
import com.example.firebase.GeminiAiService
import com.example.firebase.GeneratedMusicAsset
import com.example.firebase.MusicTrackRecord
import com.example.firebase.ScriptDoctorResult
import com.example.firebase.StoryIdeaItem
import com.example.firebase.TranscriptRecord
import com.google.firebase.Firebase
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import org.json.JSONObject

private const val TAG = "StudioViewModel"
private const val MAX_PICKED_AUDIO_BYTES = 18 * 1024 * 1024

enum class StudioTab(val label: String) {
    STUDIO("Studio"),
    DIALOGUE("Dialogue"),
    AI_LAB("AI Lab"),
    PROJECTS("Projects"),
    VOICES("Voices"),
    HISTORY("History"),
    HELP("Help"),
}

enum class MusicModelOption(val id: String, val label: String, val subtitle: String) {
    LYRIA_4("lyria-4", "Lyria 4", "Full-length tracks · Instrumental · Audio reference"),
    LYRIA_3_5("lyria-3.5", "Lyria 3.5", "Image-to-music · High fidelity synthesis"),
    LYRIA_3_CLIP("lyria-3-clip-preview", "Lyria 3 Clip", "Fast 30-second loops and preview cues"),
}

data class SingleStudioUiState(
    val text: String = "Welcome to Text to Speech Studio! Select any curated preset, tune speed and pitch, and generate crisp WAV audio with synchronized SRT and VTT subtitles.",
    val selectedVoiceId: String = "",
    val activePresetId: String? = "podcast",
    val ratePercent: Int = 0,
    val pitchPercent: Int = -10,
    val volumePercent: Int = 0,
    val masteringPreset: MasteringPreset = MasteringPreset.CLEAN,
    val loudnessTarget: LoudnessTarget = LoudnessTarget.NONE,
    val isAiBusy: Boolean = false,
    val isSynthesizing: Boolean = false,
    val isCleaningAudio: Boolean = false,
    val activeClonedModelId: String? = null,
    val originalAudioPath: String? = null,
    val emotionConfig: LineEmotionConfig = LineEmotionConfig(),
    val acousticFilter: AcousticFilter = AcousticFilter.NONE,
    val voiceMorph: VoiceMorphEffect = VoiceMorphEffect.NONE,
    val lastResult: SynthesisResult? = null,
) {
    val metrics: TextMetrics
        get() = TextAnalyzer.analyzeText(text, ratePercent)
}

data class DialogueLabUiState(
    val script: String = BuiltInPresets.SAMPLE_DIALOGUE_SCRIPT,
    val speakerVoices: Map<String, String> = emptyMap(),
    val speakerPresets: Map<String, DialogueCastPreset> = emptyMap(),
    val speakerCloneModelIds: Map<String, String> = emptyMap(),
    val extraSpeakers: List<String> = emptyList(),
    val previewingTurnIndex: Int? = null,
    val masteringPreset: MasteringPreset = MasteringPreset.CLEAN,
    val loudnessTarget: LoudnessTarget = LoudnessTarget.NONE,
    val ambienceBed: DramaAmbienceBed = DramaAmbienceBed.NONE,
    val openingSting: DramaSfxSting = DramaSfxSting.NONE,
    val ambienceGainDb: Float = -14f,
    val stingGainDb: Float = -6f,
    val customAmbienceId: String? = null,
    val customSfxId: String? = null,
    val isAiBusy: Boolean = false,
    val isSynthesizing: Boolean = false,
    val isApplyingProChain: Boolean = false,
    val progressLabel: String = "",
    val lastResult: SynthesisResult? = null,
    val lastVoiceStemPath: String? = null,
    val lastBedStemPath: String? = null,
)

data class ProjectEditorUiState(
    val isRendering: Boolean = false,
    val statusText: String = "",
    val activeMixResult: SynthesisResult? = null,
    val rawMixPath: String? = null,
    val abModeRaw: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val bgMusicLabel: String? = null,
    val bgMusicGainDb: Float = -10f,
    val bgDuckDepthDb: Float = -12f,
    val ambienceBed: DramaAmbienceBed = DramaAmbienceBed.NONE,
    val customAmbienceId: String? = null,
    val openingSting: DramaSfxSting = DramaSfxSting.NONE,
    val stingGainDb: Float = -6f,
    val lineSfxStings: Map<String, DramaSfxSting> = emptyMap(),
    val masteringPreset: MasteringPreset = MasteringPreset.CLEAN,
    val loudnessTarget: LoudnessTarget = LoudnessTarget.NONE,
    val previewingLineId: String? = null,
    val isDirecting: Boolean = false,
    val lastDirectionSummary: String? = null,
    val isGeneratingNotes: Boolean = false,
    val showNotes: ProjectShowNotes? = null,
    val isExportingVideo: Boolean = false,
    val videoProgress: Float = 0f,
    val lastAudiogramPath: String? = null,
    val audiogramConfig: AudiogramExportConfig = AudiogramExportConfig(),
    val audiogramCoverLabel: String? = null,
    val isExportingBundle: Boolean = false,
    val lastBundlePath: String? = null,
)

data class TranscribeUiState(
    val isRecording: Boolean = false,
    val recordingAmplitude: Float = 0f,
    val recordingElapsedMs: Long = 0L,
    val recordingTelemetry: AudioTelemetryFrame = AudioTelemetryFrame.SILENT,
    val recordingSnrDb: Float = 0f,
    val recordingTimeline: List<Float> = emptyList(),
    val isTranscribing: Boolean = false,
    val languageHint: String = "",
    val includeTimestamps: Boolean = true,
    val selectedFileName: String? = null,
    val activeModelId: String = "",
    val transcriptText: String = "",
    val errorMessage: String? = null,
    val lastDurationMs: Long = 0L,
)

data class LiveTurn(
    val id: String,
    val speaker: String,
    val text: String,
    val isUser: Boolean,
)

data class LiveVoiceUiState(
    val isConnecting: Boolean = false,
    val isActive: Boolean = false,
    val isTranslateMode: Boolean = false,
    val sourceLanguage: String = "Auto",
    val targetLanguage: String = "Bengali (BD)",
    val selectedVoice: String = "PUCK",
    val systemPrompt: String = "You are a warm, concise voice partner inside TTS Studio. Reply naturally in short conversational turns.",
    val turns: List<LiveTurn> = emptyList(),
    val goAwayNotice: String? = null,
    val errorMessage: String? = null,
)

data class DocsAnalyzerUiState(
    val fileName: String? = null,
    val sourceKindLabel: String = "",
    val fileSizeBytes: Long = 0L,
    val isAnalyzing: Boolean = false,
    val isConvertingPodcast: Boolean = false,
    val canConvertPodcast: Boolean = false,
    val analysis: DocumentAnalysisResult? = null,
    val questionInput: String = "",
    val isAsking: Boolean = false,
    val qaMessages: List<DocQaMessage> = emptyList(),
    val errorMessage: String? = null,
)

data class SceneVideoUiState(
    val prompt: String = "",
    val captionText: String = "",
    val aspectRatio: AudiogramAspectRatio = AudiogramAspectRatio.PORTRAIT_9_16,
    val motionStyle: SceneMotionStyle = SceneMotionStyle.ZOOM_IN,
    val durationSeconds: Int = 5,
    val activeBitmap: Bitmap? = null,
    val slides: List<SceneSlide> = emptyList(),
    val sourceLabel: String = "",
    val audioSource: SceneAudioSource = SceneAudioSource.NONE,
    val audioTrackLabel: String? = null,
    val audioWavPath: String? = null,
    val audioDurationMs: Long? = null,
    val subtitleCues: List<SubtitleCue> = emptyList(),
    val waveformPeaks: List<Float> = emptyList(),
    val showSyncedSubtitles: Boolean = true,
    val showWaveformOverlay: Boolean = true,
    val karaokeHighlight: Boolean = false,
    val colorFilter: SceneColorFilter = SceneColorFilter.NONE,
    val visualizerStyle: SceneVisualizerStyle = SceneVisualizerStyle.CLASSIC_BARS,
    val showSafeZoneGuide: Boolean = false,
    val subtitleStyle: SceneSubtitleStyle = SceneSubtitleStyle.CLASSIC_PILL,
    val subtitlePosition: SceneSubtitlePosition = SceneSubtitlePosition.BOTTOM,
    val subtitleSize: SceneSubtitleSize = SceneSubtitleSize.NORMAL,
    val watermarkText: String = "",
    val introTitleCardText: String = "",
    val outroCtaText: String = "",
    val bgMusicWavPath: String? = null,
    val bgMusicLabel: String? = null,
    val bgMusicGainDb: Float = -10f,
    val bgMusicDuckDepthDb: Float = -12f,
    val isGeneratingImage: Boolean = false,
    val isExportingVideo: Boolean = false,
    val exportProgress: Float = 0f,
    val lastVideoPath: String? = null,
    val errorMessage: String? = null,
)

data class MusicLabUiState(
    val selectedModelId: String = MusicModelOption.LYRIA_4.id,
    val prompt: String = "Warm ambient synthwave underscore with subtle analog arpeggios and gentle vinyl warmth",
    val instrumentalOnly: Boolean = true,
    val referenceImageLabel: String? = null,
    val referenceAudioLabel: String? = null,
    val isGenerating: Boolean = false,
    val errorMessage: String? = null,
    val lastGeneratedAsset: GeneratedMusicAsset? = null,
    val lastGeneratedDurationMs: Long = 0L,
    val lastGeneratedPeaks: List<Float> = emptyList(),
)

data class VoiceEmbeddingUiState(
    val isRecording: Boolean = false,
    val recordingAmplitude: Float = 0f,
    val recordingElapsedMs: Long = 0L,
    val recordingTelemetry: AudioTelemetryFrame = AudioTelemetryFrame.SILENT,
    val recordingSnrDb: Float = 0f,
    val recordingTimeline: List<Float> = emptyList(),
    val isAnalyzing: Boolean = false,
    val isAiAnalyzing: Boolean = false,
    val currentProfile: VoiceEmbeddingProfile? = null,
    val compareEmbeddingId: String? = null,
    val errorMessage: String? = null,
)

data class VoiceCloningUiState(
    val modelName: String = "Custom Speaker",
    val baseVoiceId: String = "",
    val clips: List<CloneSampleClip> = emptyList(),
    val isRecording: Boolean = false,
    val recordingAmplitude: Float = 0f,
    val recordingElapsedMs: Long = 0L,
    val recordingTelemetry: AudioTelemetryFrame = AudioTelemetryFrame.SILENT,
    val recordingSnrDb: Float = 0f,
    val recordingTimeline: List<Float> = emptyList(),
    val isAnalyzingClip: Boolean = false,
    val isAiAnalyzing: Boolean = false,
    val isTraining: Boolean = false,
    val currentEpoch: Int = 0,
    val totalEpochs: Int = 0,
    val trainingStatus: String = "",
    val liveEpochLosses: List<Float> = emptyList(),
    val liveSimilarityPercent: Int = 0,
    val hyperparams: CloneTrainingHyperparams = CloneTrainingHyperparams(),
    val aiAnalysis: CloneAiAnalysis? = null,
    val trainedModel: ClonedSpeakerModel? = null,
    val editingModelId: String? = null,
    val editingVersion: Int = 1,
    val lastAddedClipId: String? = null,
    val testText: String = "Hello, this is a live preview of my fine-tuned custom speaker voice.",
    val isSynthesizingPreview: Boolean = false,
    val previewResult: SynthesisResult? = null,
    val errorMessage: String? = null,
)

private enum class MicOwner { NONE, TRANSCRIBE, EMBEDDING, CLONING }

enum class CloudSyncPhase {
    IDLE,
    SYNCING,
    SYNCED,
    ERROR,
}

data class CloudSyncState(
    val phase: CloudSyncPhase = CloudSyncPhase.IDLE,
    val lastSyncedAtMs: Long = 0L,
    val cloudProjectCount: Int = 0,
    val cloudPresetCount: Int = 0,
    val cloudEmbeddingCount: Int = 0,
    val cloudSpeakerModelCount: Int = 0,
    val errorMessage: String? = null,
)

data class BatchQueueUiState(
    val isRunning: Boolean = false,
    val currentIndex: Int = 0,
    val totalCount: Int = 0,
    val currentTitle: String = "",
)

data class TrailerBuilderUiState(
    val isGenerating: Boolean = false,
    val generatedScript: String = "",
    val usedModel: String = "",
    val errorMessage: String? = null,
)

data class ScriptDoctorUiState(
    val isAnalyzing: Boolean = false,
    val isDialogueMode: Boolean = false,
    val result: ScriptDoctorResult? = null,
    val errorMessage: String? = null,
)

data class StoryIdeasUiState(
    val isGenerating: Boolean = false,
    val ideas: List<StoryIdeaItem> = emptyList(),
    val usedModel: String = "",
    val errorMessage: String? = null,
)

data class SeriesContinuityUiState(
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
)

data class CommentReplyUiState(
    val isGenerating: Boolean = false,
    val generatedScript: String = "",
    val usedModel: String = "",
    val errorMessage: String? = null,
)

data class TitleHookScorerUiState(
    val isScoring: Boolean = false,
    val results: List<TitleHookScoreItem> = emptyList(),
    val usedModel: String = "",
    val errorMessage: String? = null,
)

data class BumperStitcherUiState(
    val introPath: String? = null,
    val introLabel: String? = null,
    val outroPath: String? = null,
    val outroLabel: String? = null,
    val isProcessing: Boolean = false,
)

data class CommunityPollUiState(
    val isGenerating: Boolean = false,
    val polls: List<CommunityPollItem> = emptyList(),
    val usedModel: String = "",
    val errorMessage: String? = null,
)

data class RetentionRiskUiState(
    val isAnalyzing: Boolean = false,
    val report: RetentionRiskReport? = null,
    val errorMessage: String? = null,
)

data class SfxCuePlanUiState(
    val isPlanning: Boolean = false,
    val report: SfxCuePlanReport? = null,
    val errorMessage: String? = null,
)

data class SponsorWriterUiState(
    val isGenerating: Boolean = false,
    val result: SponsorAdReadResult? = null,
    val errorMessage: String? = null,
)

data class PromoPostPackUiState(
    val isGenerating: Boolean = false,
    val pack: PromoPostPack? = null,
    val errorMessage: String? = null,
)

data class AudienceEngagementUiState(
    val isLoading: Boolean = false,
    val pack: AudienceEngagementPack? = null,
    val errorMessage: String? = null,
)

data class CharacterBibleUiState(
    val isLoading: Boolean = false,
    val report: CharacterBibleReport? = null,
    val errorMessage: String? = null,
)

data class TeaserCutterUiState(
    val isScanning: Boolean = false,
    val highlights: List<TeaserHighlight> = emptyList(),
    val lastExportedPath: String? = null,
)

private data class TimelineSnapshot(
    val lines: List<ProjectLineEntity>,
    val emotions: Map<String, LineEmotionConfig>,
    val masteringStages: Map<String, LineMasteringStage>,
    val speakerGainsJson: String,
)

@OptIn(ExperimentalCoroutinesApi::class, PublicPreviewAPI::class)
class StudioViewModel(
    private val appContext: Context,
    val ttsEngine: AndroidTtsEngine,
    private val repository: StudioRepository,
    private val cloudRepo: CloudStudioRepository,
    private val aiService: GeminiAiService,
) : ViewModel() {

    val player: AudioPlayerController = AudioPlayerController(viewModelScope)

    private val micRecorder = MicAudioRecorder(
        scope = viewModelScope,
        outputDir = File(appContext.filesDir, "recordings").apply { mkdirs() },
    )

    private var activeLiveSession: LiveSession? = null
    private var liveConversationJob: Job? = null
    private var referenceImageBitmap: Bitmap? = null
    private var referenceAudioBytes: ByteArray? = null
    private var referenceAudioMime: String = "audio/wav"
    private var bgMusicPcm: WavPcmData? = null
    private var micOwner: MicOwner = MicOwner.NONE

    private val favoritesPrefs = appContext.getSharedPreferences(
        "tts_studio_prefs_${Firebase.auth.currentUser?.uid ?: "local"}",
        Context.MODE_PRIVATE,
    )

    val engineStatus: StateFlow<TtsEngineStatus> = ttsEngine.status
    val engineError: StateFlow<String?> = ttsEngine.engineError
    val voices: StateFlow<List<DeviceVoiceInfo>> = ttsEngine.voices
    val playbackState: StateFlow<PlaybackState> = player.state
    val activeAuditionKey: StateFlow<String?> = ttsEngine.activeAuditionKey

    private val _activeProfileId = MutableStateFlow<String?>(null)
    val activeProfileId: StateFlow<String?> = _activeProfileId.asStateFlow()

    private val _favoriteProfileIds = MutableStateFlow(
        favoritesPrefs.getStringSet("favorite_voices", emptySet())?.toSet().orEmpty(),
    )
    val favoriteProfileIds: StateFlow<Set<String>> = _favoriteProfileIds.asStateFlow()

    private val _selectedTab = MutableStateFlow(StudioTab.STUDIO)
    val selectedTab: StateFlow<StudioTab> = _selectedTab.asStateFlow()

    private val _singleState = MutableStateFlow(SingleStudioUiState())
    val singleState: StateFlow<SingleStudioUiState> = _singleState.asStateFlow()

    private val _dialogueState = MutableStateFlow(DialogueLabUiState())
    val dialogueState: StateFlow<DialogueLabUiState> = _dialogueState.asStateFlow()

    private val _openProjectId = MutableStateFlow<String?>(null)
    val openProjectId: StateFlow<String?> = _openProjectId.asStateFlow()

    private val _projectEditorState = MutableStateFlow(ProjectEditorUiState())
    val projectEditorState: StateFlow<ProjectEditorUiState> = _projectEditorState.asStateFlow()

    private val _transcribeState = MutableStateFlow(TranscribeUiState())
    val transcribeState: StateFlow<TranscribeUiState> = _transcribeState.asStateFlow()

    private val _liveState = MutableStateFlow(LiveVoiceUiState())
    val liveState: StateFlow<LiveVoiceUiState> = _liveState.asStateFlow()

    private val _livePhrasebook = MutableStateFlow(
        LivePhrasebookStore.deserialize(favoritesPrefs.getString("live_phrasebook_json", null)),
    )
    val livePhrasebook: StateFlow<List<LivePhraseEntry>> = _livePhrasebook.asStateFlow()

    private val _musicState = MutableStateFlow(MusicLabUiState())
    val musicState: StateFlow<MusicLabUiState> = _musicState.asStateFlow()

    private val _docsState = MutableStateFlow(DocsAnalyzerUiState())
    val docsState: StateFlow<DocsAnalyzerUiState> = _docsState.asStateFlow()
    private val _docsHistory = MutableStateFlow(
        DocAnalysisEngine.deserializeHistory(favoritesPrefs.getString("docs_history_json", null)),
    )
    val docsHistory: StateFlow<List<DocumentHistoryItem>> = _docsHistory.asStateFlow()
    private var activePreparedDocument: PreparedDocument? = null

    private val _sceneVideoState = MutableStateFlow(SceneVideoUiState())
    val sceneVideoState: StateFlow<SceneVideoUiState> = _sceneVideoState.asStateFlow()

    private val _aiLabShowingHub = MutableStateFlow(true)
    val aiLabShowingHub: StateFlow<Boolean> = _aiLabShowingHub.asStateFlow()

    private val _aiLabMode = MutableStateFlow(AiLabMode.TRANSCRIBE)
    val aiLabMode: StateFlow<AiLabMode> = _aiLabMode.asStateFlow()

    private val _embeddingState = MutableStateFlow(VoiceEmbeddingUiState())
    val embeddingState: StateFlow<VoiceEmbeddingUiState> = _embeddingState.asStateFlow()

    private val _savedVoiceEmbeddings = MutableStateFlow(
        VoiceSampleAnalyzer.deserializeProfiles(favoritesPrefs.getString("voice_embeddings_json", null)),
    )
    val savedVoiceEmbeddings: StateFlow<List<VoiceEmbeddingProfile>> = _savedVoiceEmbeddings.asStateFlow()

    private val _cloningState = MutableStateFlow(VoiceCloningUiState())
    val cloningState: StateFlow<VoiceCloningUiState> = _cloningState.asStateFlow()

    private val _savedSpeakerModels = MutableStateFlow(
        VoiceCloningEngine.deserializeModels(favoritesPrefs.getString("cloned_speaker_models_json", null)),
    )
    val savedSpeakerModels: StateFlow<List<ClonedSpeakerModel>> = _savedSpeakerModels.asStateFlow()

    private val _globalPronunciationRules = MutableStateFlow(
        GlobalPronunciationStore.deserialize(favoritesPrefs.getString(GlobalPronunciationStore.PREFS_KEY, null)),
    )
    val globalPronunciationRules: StateFlow<List<PronunciationRule>> = _globalPronunciationRules.asStateFlow()

    private val _customSounds = MutableStateFlow(
        CustomSoundStore.deserialize(favoritesPrefs.getString(CustomSoundStore.PREFS_KEY, null)),
    )
    val customSounds: StateFlow<List<CustomSoundItem>> = _customSounds.asStateFlow()

    private val _customCharacters = MutableStateFlow(
        CustomCharacterStore.deserialize(favoritesPrefs.getString(CustomCharacterStore.PREFS_KEY, null)),
    )
    val customCharacters: StateFlow<List<CustomCharacter>> = _customCharacters.asStateFlow()

    private val _favoriteHistoryIds = MutableStateFlow(
        favoritesPrefs.getStringSet("favorite_history_ids", emptySet())?.toSet().orEmpty(),
    )
    val favoriteHistoryIds: StateFlow<Set<String>> = _favoriteHistoryIds.asStateFlow()

    private val _mySeriesTemplates = MutableStateFlow(
        MySeriesTemplateStore.deserialize(favoritesPrefs.getString(MySeriesTemplateStore.PREFS_KEY, null)),
    )
    val mySeriesTemplates: StateFlow<List<CustomSeriesTemplate>> = _mySeriesTemplates.asStateFlow()

    private val playbackResumePositions = mutableMapOf<String, Long>().apply {
        val raw = favoritesPrefs.getString("playback_resume_map_json", null)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val obj = org.json.JSONObject(raw)
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optLong(k, 0L)
                    if (v > 0L) put(k, v)
                }
            }
        }
    }

    private val _lastMergeChapters = MutableStateFlow<String?>(null)
    val lastMergeChapters: StateFlow<String?> = _lastMergeChapters.asStateFlow()

    private val _publishingKitState = MutableStateFlow(PublishingKitUiState())
    val publishingKitState: StateFlow<PublishingKitUiState> = _publishingKitState.asStateFlow()

    private val _scriptVaultItems = MutableStateFlow(
        ScriptVaultStore.deserialize(favoritesPrefs.getString(ScriptVaultStore.PREFS_KEY, null)),
    )
    val scriptVaultItems: StateFlow<List<ScriptVaultItem>> = _scriptVaultItems.asStateFlow()

    private val _batchQueueState = MutableStateFlow(BatchQueueUiState())
    val batchQueueState: StateFlow<BatchQueueUiState> = _batchQueueState.asStateFlow()
    private var batchRenderJob: Job? = null

    private val _voiceCompareBusySide = MutableStateFlow<String?>(null)
    val voiceCompareBusySide: StateFlow<String?> = _voiceCompareBusySide.asStateFlow()

    private val _trailerBuilderState = MutableStateFlow(TrailerBuilderUiState())
    val trailerBuilderState: StateFlow<TrailerBuilderUiState> = _trailerBuilderState.asStateFlow()

    private val _scriptDoctorState = MutableStateFlow(ScriptDoctorUiState())
    val scriptDoctorState: StateFlow<ScriptDoctorUiState> = _scriptDoctorState.asStateFlow()

    private val _storyIdeasState = MutableStateFlow(StoryIdeasUiState())
    val storyIdeasState: StateFlow<StoryIdeasUiState> = _storyIdeasState.asStateFlow()

    private val _seriesMemories = MutableStateFlow(
        SeriesContinuityStore.deserialize(favoritesPrefs.getString(SeriesContinuityStore.PREFS_KEY, null)),
    )
    val seriesMemories: StateFlow<List<SeriesMemoryEntry>> = _seriesMemories.asStateFlow()

    private val _continuityState = MutableStateFlow(SeriesContinuityUiState())
    val continuityState: StateFlow<SeriesContinuityUiState> = _continuityState.asStateFlow()

    private val _commentReplyState = MutableStateFlow(CommentReplyUiState())
    val commentReplyState: StateFlow<CommentReplyUiState> = _commentReplyState.asStateFlow()

    private val _titleScorerState = MutableStateFlow(TitleHookScorerUiState())
    val titleScorerState: StateFlow<TitleHookScorerUiState> = _titleScorerState.asStateFlow()

    private val _bumperState = MutableStateFlow(
        BumperStitcherUiState(
            introPath = favoritesPrefs.getString("bumper_intro_path", null)?.takeIf { File(it).exists() },
            introLabel = favoritesPrefs.getString("bumper_intro_label", null),
            outroPath = favoritesPrefs.getString("bumper_outro_path", null)?.takeIf { File(it).exists() },
            outroLabel = favoritesPrefs.getString("bumper_outro_label", null),
        ),
    )
    val bumperState: StateFlow<BumperStitcherUiState> = _bumperState.asStateFlow()

    private val _pollState = MutableStateFlow(CommunityPollUiState())
    val pollState: StateFlow<CommunityPollUiState> = _pollState.asStateFlow()

    private val _retentionState = MutableStateFlow(RetentionRiskUiState())
    val retentionState: StateFlow<RetentionRiskUiState> = _retentionState.asStateFlow()

    private val _sfxCueState = MutableStateFlow(SfxCuePlanUiState())
    val sfxCueState: StateFlow<SfxCuePlanUiState> = _sfxCueState.asStateFlow()

    private val _sponsorWriterState = MutableStateFlow(SponsorWriterUiState())
    val sponsorWriterState: StateFlow<SponsorWriterUiState> = _sponsorWriterState.asStateFlow()

    private val _isRenderingStereo = MutableStateFlow(false)
    val isRenderingStereo: StateFlow<Boolean> = _isRenderingStereo.asStateFlow()

    private val _lastStereoPath = MutableStateFlow<String?>(null)
    val lastStereoPath: StateFlow<String?> = _lastStereoPath.asStateFlow()

    private val _isCleaningPlosives = MutableStateFlow(false)
    val isCleaningPlosives: StateFlow<Boolean> = _isCleaningPlosives.asStateFlow()

    private val _lastPlosiveStats = MutableStateFlow<PlosiveCleanStats?>(null)
    val lastPlosiveStats: StateFlow<PlosiveCleanStats?> = _lastPlosiveStats.asStateFlow()

    private val _releasePlans = MutableStateFlow(
        ReleaseChecklistStore.deserialize(favoritesPrefs.getString(ReleaseChecklistStore.PREFS_KEY, null)),
    )
    val releasePlans: StateFlow<List<ReleaseEpisodePlan>> = _releasePlans.asStateFlow()

    private val _singleBaselineScript = MutableStateFlow("")
    val singleBaselineScript: StateFlow<String> = _singleBaselineScript.asStateFlow()

    private val _dialogueBaselineScript = MutableStateFlow("")
    val dialogueBaselineScript: StateFlow<String> = _dialogueBaselineScript.asStateFlow()

    private val _promoPostState = MutableStateFlow(PromoPostPackUiState())
    val promoPostState: StateFlow<PromoPostPackUiState> = _promoPostState.asStateFlow()

    private val _isApplyingRoomTone = MutableStateFlow(false)
    val isApplyingRoomTone: StateFlow<Boolean> = _isApplyingRoomTone.asStateFlow()

    private val _voiceMemos = MutableStateFlow(
        VoiceMemoStore.deserialize(favoritesPrefs.getString(VoiceMemoStore.PREFS_KEY, null)),
    )
    val voiceMemos: StateFlow<List<VoiceMemoItem>> = _voiceMemos.asStateFlow()

    private val _audienceEngagementState = MutableStateFlow(AudienceEngagementUiState())
    val audienceEngagementState: StateFlow<AudienceEngagementUiState> = _audienceEngagementState.asStateFlow()

    private val _isApplyingDucking = MutableStateFlow(false)
    val isApplyingDucking: StateFlow<Boolean> = _isApplyingDucking.asStateFlow()

    private val _isApplyingBleepMasks = MutableStateFlow(false)
    val isApplyingBleepMasks: StateFlow<Boolean> = _isApplyingBleepMasks.asStateFlow()

    private val _isApplyingWatermark = MutableStateFlow(false)
    val isApplyingWatermark: StateFlow<Boolean> = _isApplyingWatermark.asStateFlow()

    private val _singleRawSnapshotPath = MutableStateFlow<String?>(null)
    val singleRawSnapshotPath: StateFlow<String?> = _singleRawSnapshotPath.asStateFlow()

    private val _dialogueRawSnapshotPath = MutableStateFlow<String?>(null)
    val dialogueRawSnapshotPath: StateFlow<String?> = _dialogueRawSnapshotPath.asStateFlow()

    private val _isApplyingEq = MutableStateFlow(false)
    val isApplyingEq: StateFlow<Boolean> = _isApplyingEq.asStateFlow()

    private val _isApplyingCreativeFx = MutableStateFlow(false)
    val isApplyingCreativeFx: StateFlow<Boolean> = _isApplyingCreativeFx.asStateFlow()

    private val _brandSnippets = MutableStateFlow(
        BrandSnippetStore.deserialize(favoritesPrefs.getString(BrandSnippetStore.PREFS_KEY, null)),
    )
    val brandSnippets: StateFlow<List<BrandSnippetItem>> = _brandSnippets.asStateFlow()

    private val _beatMarkers = MutableStateFlow(
        SceneBeatSheetStore.deserialize(favoritesPrefs.getString(SceneBeatSheetStore.PREFS_KEY, null)),
    )
    val beatMarkers: StateFlow<List<SceneBeatMarker>> = _beatMarkers.asStateFlow()

    private val _characterBibleState = MutableStateFlow(CharacterBibleUiState())
    val characterBibleState: StateFlow<CharacterBibleUiState> = _characterBibleState.asStateFlow()

    // Chapter 36 state
    private val _isApplyingNoiseGate = MutableStateFlow(false)
    val isApplyingNoiseGate: StateFlow<Boolean> = _isApplyingNoiseGate.asStateFlow()

    private val _lastGatedPercent = MutableStateFlow<Int?>(null)
    val lastGatedPercent: StateFlow<Int?> = _lastGatedPercent.asStateFlow()

    private val _isApplyingExciter = MutableStateFlow(false)
    val isApplyingExciter: StateFlow<Boolean> = _isApplyingExciter.asStateFlow()

    private val _teaserCutterState = MutableStateFlow(TeaserCutterUiState())
    val teaserCutterState: StateFlow<TeaserCutterUiState> = _teaserCutterState.asStateFlow()

    private val _coldOpenState = MutableStateFlow(ColdOpenUiState())
    val coldOpenState: StateFlow<ColdOpenUiState> = _coldOpenState.asStateFlow()

    // Chapter 37 state
    private val _cartoonConsistencyState = MutableStateFlow(CartoonConsistencyUiState())
    val cartoonConsistencyState: StateFlow<CartoonConsistencyUiState> = _cartoonConsistencyState.asStateFlow()

    // Chapter 38 Lifelike Human state
    private val _isApplyingHumanizer = MutableStateFlow(false)
    val isApplyingHumanizer: StateFlow<Boolean> = _isApplyingHumanizer.asStateFlow()

    private val _isMixingBdAmbience = MutableStateFlow(false)
    val isMixingBdAmbience: StateFlow<Boolean> = _isMixingBdAmbience.asStateFlow()

    private val _humanProsodyState = MutableStateFlow(HumanProsodyUiState())
    val humanProsodyState: StateFlow<HumanProsodyUiState> = _humanProsodyState.asStateFlow()

    private val _photorealHumanState = MutableStateFlow(PhotorealHumanUiState())
    val photorealHumanState: StateFlow<PhotorealHumanUiState> = _photorealHumanState.asStateFlow()

    private val _isAdjustingTempo = MutableStateFlow(false)
    val isAdjustingTempo: StateFlow<Boolean> = _isAdjustingTempo.asStateFlow()

    private val dialogueUndoStack = ArrayDeque<String>()
    private val dialogueRedoStack = ArrayDeque<String>()
    private val _canUndoDialogue = MutableStateFlow(false)
    val canUndoDialogue: StateFlow<Boolean> = _canUndoDialogue.asStateFlow()
    private val _canRedoDialogue = MutableStateFlow(false)
    val canRedoDialogue: StateFlow<Boolean> = _canRedoDialogue.asStateFlow()

    private val _exportedVideos = MutableStateFlow<List<VideoExportItem>>(emptyList())
    val exportedVideos: StateFlow<List<VideoExportItem>> = _exportedVideos.asStateFlow()

    private val _lineEmotions = MutableStateFlow(
        EmotionModulation.deserializeLineEmotions(favoritesPrefs.getString("line_emotions_json", null)),
    )
    val lineEmotions: StateFlow<Map<String, LineEmotionConfig>> = _lineEmotions.asStateFlow()

    private val _lineMasteringStages = MutableStateFlow(
        MasteringDspStage.deserializeLineMasteringStages(
            favoritesPrefs.getString("line_mastering_stages_json", null),
        ),
    )
    val lineMasteringStages: StateFlow<Map<String, LineMasteringStage>> = _lineMasteringStages.asStateFlow()

    private val _lineCloneModels = MutableStateFlow(
        deserializeStringMap(favoritesPrefs.getString("line_clone_models_json", null)),
    )
    val lineCloneModels: StateFlow<Map<String, String>> = _lineCloneModels.asStateFlow()

    private val _showOnboardingTour = MutableStateFlow(
        !favoritesPrefs.getBoolean("has_seen_onboarding_tour", false),
    )
    val showOnboardingTour: StateFlow<Boolean> = _showOnboardingTour.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val customPresets: StateFlow<List<VoicePreset>> = repository.customPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPresets: StateFlow<List<VoicePreset>> = combine(
        flowOf(BuiltInPresets.all),
        customPresets,
    ) { builtIn, custom -> builtIn + custom }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BuiltInPresets.all)

    val historyItems: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projects: StateFlow<List<ProjectEntity>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProject: StateFlow<ProjectEntity?> = _openProjectId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeProject(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeProjectLines: StateFlow<List<ProjectLineEntity>> = _openProjectId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeProjectLines(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProjectRules: StateFlow<List<PronunciationRule>> = _openProjectId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observePronunciationRules(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _cloudSyncState = MutableStateFlow(CloudSyncState())
    val cloudSyncState: StateFlow<CloudSyncState> = _cloudSyncState.asStateFlow()

    private val knownCloudProjectIds = mutableSetOf<String>()
    private val knownCloudPresetIds = mutableSetOf<String>()
    private val knownCloudEmbeddingIds = mutableSetOf<String>()
    private val knownCloudSpeakerModelIds = mutableSetOf<String>()
    private val projectSyncJobs = mutableMapOf<String, Job>()
    private val undoStack = ArrayDeque<TimelineSnapshot>()
    private val redoStack = ArrayDeque<TimelineSnapshot>()

    val cloudProjects: StateFlow<List<CloudProject>> = cloudRepo.observeProjects()
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            Log.e(TAG, "Cloud projects listener error", fsErr ?: error)
            _cloudSyncState.update {
                it.copy(phase = CloudSyncPhase.ERROR, errorMessage = fsErr?.localizedMessage ?: "Cloud project sync unavailable.")
            }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cloudPresets: StateFlow<List<CloudPreset>> = cloudRepo.observePresets()
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            Log.e(TAG, "Cloud presets listener error", fsErr ?: error)
            _cloudSyncState.update {
                it.copy(phase = CloudSyncPhase.ERROR, errorMessage = fsErr?.localizedMessage ?: "Cloud preset sync unavailable.")
            }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cloudTranscripts: StateFlow<List<TranscriptRecord>> = cloudRepo.observeTranscripts()
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            Log.e(TAG, "Cloud transcripts listener error", fsErr ?: error)
            notify(fsErr?.localizedMessage ?: "Cloud transcript sync unavailable.")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cloudMusicTracks: StateFlow<List<MusicTrackRecord>> = cloudRepo.observeMusicTracks()
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            Log.e(TAG, "Cloud music listener error", fsErr ?: error)
            notify(fsErr?.localizedMessage ?: "Cloud music sync unavailable.")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        player.onPositionSaved = { path, pos ->
            savePlaybackResumePosition(path, pos)
        }
        viewModelScope.launch {
            voices.collect { list ->
                if (list.isNotEmpty() && _singleState.value.selectedVoiceId.isBlank()) {
                    val defaultId = ttsEngine.resolveVoiceId("en-US")
                    _singleState.update { it.copy(selectedVoiceId = defaultId) }
                }
            }
        }
        viewModelScope.launch {
            combine(
                micRecorder.isRecording,
                micRecorder.amplitude,
                micRecorder.elapsedMs,
            ) { rec, amp, elapsed -> Triple(rec, amp, elapsed) }
                .collect { (rec, amp, elapsed) ->
                    when (micOwner) {
                        MicOwner.CLONING -> _cloningState.update {
                            it.copy(
                                isRecording = rec,
                                recordingAmplitude = amp,
                                recordingElapsedMs = elapsed,
                            )
                        }
                        MicOwner.EMBEDDING -> _embeddingState.update {
                            it.copy(
                                isRecording = rec,
                                recordingAmplitude = amp,
                                recordingElapsedMs = elapsed,
                            )
                        }
                        MicOwner.TRANSCRIBE -> _transcribeState.update {
                            it.copy(
                                isRecording = rec,
                                recordingAmplitude = amp,
                                recordingElapsedMs = elapsed,
                            )
                        }
                        MicOwner.NONE -> {
                            _transcribeState.update {
                                it.copy(
                                    isRecording = false,
                                    recordingAmplitude = 0f,
                                    recordingTelemetry = AudioTelemetryFrame.SILENT,
                                )
                            }
                            _embeddingState.update {
                                it.copy(
                                    isRecording = false,
                                    recordingAmplitude = 0f,
                                    recordingTelemetry = AudioTelemetryFrame.SILENT,
                                )
                            }
                            _cloningState.update {
                                it.copy(
                                    isRecording = false,
                                    recordingAmplitude = 0f,
                                    recordingTelemetry = AudioTelemetryFrame.SILENT,
                                )
                            }
                        }
                    }
                }
        }
        viewModelScope.launch {
            combine(
                micRecorder.telemetry,
                micRecorder.liveSnrDb,
                micRecorder.timelineHistory,
            ) { frame, snr, timeline -> Triple(frame, snr, timeline) }
                .collect { (frame, snr, timeline) ->
                    when (micOwner) {
                        MicOwner.CLONING -> _cloningState.update {
                            it.copy(
                                recordingTelemetry = frame,
                                recordingSnrDb = snr,
                                recordingTimeline = timeline,
                            )
                        }
                        MicOwner.EMBEDDING -> _embeddingState.update {
                            it.copy(
                                recordingTelemetry = frame,
                                recordingSnrDb = snr,
                                recordingTimeline = timeline,
                            )
                        }
                        MicOwner.TRANSCRIBE -> _transcribeState.update {
                            it.copy(
                                recordingTelemetry = frame,
                                recordingSnrDb = snr,
                                recordingTimeline = timeline,
                            )
                        }
                        MicOwner.NONE -> Unit
                    }
                }
        }
        refreshExportedVideos()
        // Real-time multi-device Firestore sync for projects & custom voice presets
        if (Firebase.auth.currentUser != null) {
            startRealtimeCloudSync()
        }
    }

    private fun startRealtimeCloudSync() {
        _cloudSyncState.update { it.copy(phase = CloudSyncPhase.SYNCING, errorMessage = null) }

        viewModelScope.launch {
            cloudRepo.observePresets()
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    Log.e(TAG, "Realtime presets sync error", fsErr ?: error)
                    _cloudSyncState.update {
                        it.copy(
                            phase = CloudSyncPhase.ERROR,
                            errorMessage = fsErr?.localizedMessage ?: "Preset sync unavailable.",
                        )
                    }
                }
                .collect { remotePresets ->
                    val remoteIds = remotePresets.mapNotNull { it.id.ifBlank { null } }.toSet()
                    // Remove local presets that were previously cloud-synced and deleted on another device
                    val deletedIds = knownCloudPresetIds - remoteIds
                    deletedIds.forEach { removedId -> repository.deleteCustomPreset(removedId) }
                    knownCloudPresetIds.clear()
                    knownCloudPresetIds.addAll(remoteIds)

                    remotePresets.forEach { cp ->
                        val presetId = cp.id.ifBlank { return@forEach }
                        repository.upsertPresetEntity(
                            CustomPresetEntity(
                                id = presetId,
                                name = cp.name.ifBlank { "Cloud Preset" },
                                description = cp.description,
                                voiceId = cp.voiceId,
                                preferredLocale = cp.preferredLocale.ifBlank { "en-US" },
                                ratePercent = cp.ratePercent.toInt(),
                                pitchPercent = cp.pitchPercent.toInt(),
                                volumePercent = cp.volumePercent.toInt(),
                            ),
                        )
                    }
                    _cloudSyncState.update {
                        it.copy(
                            phase = CloudSyncPhase.SYNCED,
                            lastSyncedAtMs = System.currentTimeMillis(),
                            cloudPresetCount = remoteIds.size,
                            errorMessage = null,
                        )
                    }
                }
        }

        viewModelScope.launch {
            cloudRepo.observeProjects()
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    Log.e(TAG, "Realtime projects sync error", fsErr ?: error)
                    _cloudSyncState.update {
                        it.copy(
                            phase = CloudSyncPhase.ERROR,
                            errorMessage = fsErr?.localizedMessage ?: "Project sync unavailable.",
                        )
                    }
                }
                .collect { remoteProjects ->
                    applyRemoteProjectsSnapshot(remoteProjects, forceOverwrite = false)
                }
        }

        viewModelScope.launch {
            cloudRepo.observeEmbeddings()
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    Log.e(TAG, "Realtime embeddings sync error", fsErr ?: error)
                }
                .collect { remoteEmbeddings ->
                    applyRemoteEmbeddingsSnapshot(remoteEmbeddings)
                }
        }

        viewModelScope.launch {
            cloudRepo.observeSpeakerModels()
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    Log.e(TAG, "Realtime speaker models sync error", fsErr ?: error)
                }
                .collect { remoteModels ->
                    applyRemoteSpeakerModelsSnapshot(remoteModels)
                }
        }
    }

    private fun applyRemoteEmbeddingsSnapshot(remoteEmbeddings: List<CloudVoiceEmbedding>) {
        val localById = _savedVoiceEmbeddings.value.associateBy { it.id }
        val remoteIds = remoteEmbeddings.mapNotNull { it.id.ifBlank { null } }.toSet()
        val deletedIds = knownCloudEmbeddingIds - remoteIds
        knownCloudEmbeddingIds.clear()
        knownCloudEmbeddingIds.addAll(remoteIds)

        val mergedMap = localById.toMutableMap()
        deletedIds.forEach { mergedMap.remove(it) }
        remoteEmbeddings.forEach { ce ->
            val decoded = VoiceSampleAnalyzer.deserializeProfiles("[${ce.profileJson}]").firstOrNull()
                ?: return@forEach
            val existingLocalPath = localById[decoded.id]?.samplePath
            val safePath = if (!existingLocalPath.isNullOrBlank() && File(existingLocalPath).exists()) {
                existingLocalPath
            } else {
                decoded.samplePath
            }
            mergedMap[decoded.id] = decoded.copy(samplePath = safePath)
        }
        val mergedList = mergedMap.values.sortedByDescending { it.createdAtMs }
        persistSavedEmbeddings(mergedList)
        _cloudSyncState.update {
            it.copy(
                phase = CloudSyncPhase.SYNCED,
                lastSyncedAtMs = System.currentTimeMillis(),
                cloudEmbeddingCount = remoteIds.size,
            )
        }
    }

    private fun applyRemoteSpeakerModelsSnapshot(remoteModels: List<CloudSpeakerModel>) {
        val localById = _savedSpeakerModels.value.associateBy { it.id }
        val remoteIds = remoteModels.mapNotNull { it.id.ifBlank { null } }.toSet()
        val deletedIds = knownCloudSpeakerModelIds - remoteIds
        knownCloudSpeakerModelIds.clear()
        knownCloudSpeakerModelIds.addAll(remoteIds)

        val mergedMap = localById.toMutableMap()
        deletedIds.forEach { mergedMap.remove(it) }
        remoteModels.forEach { cm ->
            val decoded = VoiceCloningEngine.deserializeSingleModel(cm.modelJson) ?: return@forEach
            val local = localById[decoded.id]
            if (local == null || decoded.updatedAtMs >= local.updatedAtMs) {
                mergedMap[decoded.id] = decoded
            }
        }
        val mergedList = mergedMap.values.sortedByDescending { it.updatedAtMs }
        persistSavedSpeakerModels(mergedList)
        _cloudSyncState.update {
            it.copy(
                phase = CloudSyncPhase.SYNCED,
                lastSyncedAtMs = System.currentTimeMillis(),
                cloudSpeakerModelCount = remoteIds.size,
            )
        }
    }

    private suspend fun applyRemoteProjectsSnapshot(
        remoteProjects: List<CloudProject>,
        forceOverwrite: Boolean,
    ): Int {
        val localProjectsById = repository.getAllProjectsOnce().associateBy { it.id }
        val remoteIds = remoteProjects.mapNotNull { it.id.ifBlank { null } }.toSet()

        // Remove local projects that were previously cloud-synced and deleted on another device
        val deletedIds = knownCloudProjectIds - remoteIds
        deletedIds.forEach { removedId ->
            localProjectsById[removedId]?.let { localProj ->
                repository.deleteProject(localProj)
                if (_openProjectId.value == removedId) {
                    bgMusicPcm = null
                    _openProjectId.value = null
                }
            }
        }
        knownCloudProjectIds.clear()
        knownCloudProjectIds.addAll(remoteIds)

        val restoredEmotions = _lineEmotions.value.toMutableMap()
        val restoredStages = _lineMasteringStages.value.toMutableMap()
        var mergedCount = 0

        remoteProjects.forEach { cp ->
            val projId = cp.id.ifBlank { return@forEach }
            val remoteUpdatedMs = (cp.updatedAt?.seconds ?: 0L) * 1000L + (cp.updatedAt?.nanoseconds ?: 0) / 1_000_000L
            val existingLocal = localProjectsById[projId]
            val shouldApply = forceOverwrite || existingLocal == null || remoteUpdatedMs > (existingLocal.updatedAtMs + 1500L)
            if (shouldApply) {
                val existingLinesById = if (existingLocal != null) {
                    repository.getLinesOnce(projId).associateBy { it.id }
                } else {
                    emptyMap()
                }
                val entity = ProjectEntity(
                    id = projId,
                    name = cp.name.ifBlank { "Cloud Project" },
                    updatedAtMs = if (remoteUpdatedMs > 0L) remoteUpdatedMs else System.currentTimeMillis(),
                    speakerGainsJson = cp.speakerGainsJson.ifBlank { "{}" },
                    lastMixPath = existingLocal?.lastMixPath,
                    lastMixSrt = existingLocal?.lastMixSrt,
                    lastMixVtt = existingLocal?.lastMixVtt,
                    lastMixDurationMs = cp.durationMs.coerceAtLeast(existingLocal?.lastMixDurationMs ?: 0L),
                    lastPeakDbfs = existingLocal?.lastPeakDbfs,
                    lastRmsDbfs = existingLocal?.lastRmsDbfs,
                )
                repository.upsertProjectEntity(entity)
                val incomingLines = StudioBackupManager.deserializeLines(projId, cp.linesJson)
                val mergedLines = incomingLines.map { inc ->
                    val prev = existingLinesById[inc.id]
                    if (prev != null &&
                        prev.text == inc.text &&
                        prev.voiceId == inc.voiceId &&
                        prev.ratePercent == inc.ratePercent &&
                        prev.pitchPercent == inc.pitchPercent &&
                        prev.volumePercent == inc.volumePercent
                    ) {
                        inc.copy(
                            renderedTakePath = prev.renderedTakePath,
                            renderedDurationMs = prev.renderedDurationMs,
                            renderedSignature = prev.renderedSignature,
                        )
                    } else {
                        inc
                    }
                }
                restoredEmotions.putAll(StudioBackupManager.deserializeLineEmotionsFromLinesJson(cp.linesJson))
                restoredStages.putAll(StudioBackupManager.deserializeLineMasteringStagesFromLinesJson(cp.linesJson))
                val rules = StudioBackupManager.deserializeRules(cp.rulesJson)
                repository.replaceProjectLinesAndRules(projId, mergedLines, rules)
                mergedCount++
            }
        }

        if (mergedCount > 0) {
            persistLineEmotions(restoredEmotions)
            persistLineMasteringStages(restoredStages)
        }
        _cloudSyncState.update {
            it.copy(
                phase = CloudSyncPhase.SYNCED,
                lastSyncedAtMs = System.currentTimeMillis(),
                cloudProjectCount = remoteIds.size,
                errorMessage = null,
            )
        }
        return mergedCount
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun selectTab(tab: StudioTab) {
        _selectedTab.value = tab
        if (tab == StudioTab.HISTORY) {
            refreshExportedVideos()
        }
    }

    fun openAiLabHub() {
        _aiLabShowingHub.value = true
    }

    fun selectAiLabMode(mode: AiLabMode) {
        _aiLabMode.value = mode
        _aiLabShowingHub.value = false
    }

    fun openVoiceLab() {
        _aiLabMode.value = AiLabMode.VOICE_LAB
        _aiLabShowingHub.value = false
        _selectedTab.value = StudioTab.AI_LAB
    }

    fun notify(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    // --------------------------------------------------------- Single Studio

    fun updateSingleText(text: String) {
        _singleState.update { it.copy(text = text) }
    }

    fun updateSingleRate(rate: Int) {
        _singleState.update { it.copy(ratePercent = rate.coerceIn(-50, 100), activePresetId = null) }
    }

    fun updateSinglePitch(pitch: Int) {
        _singleState.update { it.copy(pitchPercent = pitch.coerceIn(-50, 50), activePresetId = null) }
    }

    fun updateSingleVolume(volume: Int) {
        _singleState.update { it.copy(volumePercent = volume.coerceIn(-50, 50), activePresetId = null) }
    }

    fun selectSingleVoice(voiceId: String, switchToStudio: Boolean = false) {
        _activeProfileId.value = null
        _singleState.update { it.copy(selectedVoiceId = voiceId) }
        if (switchToStudio) {
            _selectedTab.value = StudioTab.STUDIO
            val name = voices.value.firstOrNull { it.id == voiceId }?.displayName ?: voiceId
            notify("Selected voice: $name")
        }
    }

    fun selectSingleCloneModel(modelId: String?) {
        if (modelId == null) {
            _singleState.update { it.copy(activeClonedModelId = null) }
            notify("Cleared cloned speaker DSP")
            return
        }
        val model = _savedSpeakerModels.value.firstOrNull { it.id == modelId } ?: return
        val resolvedBaseVoice = ttsEngine.resolveVoiceId(model.baseVoiceId.ifBlank { "en-US" })
        _singleState.update {
            it.copy(
                activeClonedModelId = model.id,
                selectedVoiceId = resolvedBaseVoice,
                ratePercent = model.matchedRatePercent.coerceIn(-50, 100),
                pitchPercent = model.matchedPitchPercent.coerceIn(-50, 50),
                activePresetId = null,
            )
        }
        notify("Applied clone model: ${model.name}")
    }

    fun openOnboardingTour() {
        _showOnboardingTour.value = true
    }

    fun dismissOnboardingTour() {
        _showOnboardingTour.value = false
        favoritesPrefs.edit { putBoolean("has_seen_onboarding_tour", true) }
    }

    fun toggleFavoriteProfile(profileId: String) {
        val current = _favoriteProfileIds.value
        val updated = if (profileId in current) current - profileId else current + profileId
        _favoriteProfileIds.value = updated
        favoritesPrefs.edit { putStringSet("favorite_voices", updated) }
    }

    fun previewVoiceProfile(profile: NeuralVoiceProfile, customText: String = "") {
        player.stop()
        val sample = customText.trim().ifBlank { profile.previewSampleText }
        ttsEngine.auditionWithKey(
            auditionKey = profile.id,
            text = sample,
            voiceId = profile.localeTag,
            ratePercent = profile.ratePercent,
            pitchPercent = profile.pitchPercent,
            preferredGender = profile.gender,
        )
    }

    fun stopVoiceAudition() {
        ttsEngine.stopSpeaking()
    }

    fun applyVoiceProfileToStudio(profile: NeuralVoiceProfile) {
        val targetVoice = ttsEngine.resolveVoiceId(profile.localeTag, profile.gender)
        _activeProfileId.value = profile.id
        _singleState.update {
            it.copy(
                activePresetId = null,
                selectedVoiceId = targetVoice,
                ratePercent = profile.ratePercent,
                pitchPercent = profile.pitchPercent,
                volumePercent = profile.volumePercent,
            )
        }
        _selectedTab.value = StudioTab.STUDIO
        notify("Loaded profile: ${profile.name} (${profile.accent.label})")
    }

    fun sendVoiceProfileToDialogue(profile: NeuralVoiceProfile) {
        val preset = DialogueCastPreset.fromNeuralProfile(profile)
        assignSpeakerCastPreset(profile.name, preset)
        _selectedTab.value = StudioTab.DIALOGUE
    }

    fun sendDeviceVoiceToDialogue(voice: DeviceVoiceInfo) {
        val preset = DialogueCastPreset.fromDeviceVoice(voice)
        val speakerName = voice.displayName.substringBefore('(').trim().ifBlank { voice.localeTag }
        assignSpeakerCastPreset(speakerName, preset)
        _selectedTab.value = StudioTab.DIALOGUE
    }

    fun applyPreset(preset: VoicePreset) {
        val targetVoice = preset.voiceId?.takeIf { it.isNotBlank() }
            ?: ttsEngine.resolveVoiceId(preset.preferredLocale)
        _singleState.update {
            it.copy(
                activePresetId = preset.id,
                selectedVoiceId = targetVoice,
                ratePercent = preset.ratePercent,
                pitchPercent = preset.pitchPercent,
                volumePercent = preset.volumePercent,
            )
        }
        notify("Applied preset: ${preset.name}")
    }

    fun saveCurrentAsPreset(name: String, description: String) {
        val state = _singleState.value
        val voice = voices.value.firstOrNull { it.id == state.selectedVoiceId }
        viewModelScope.launch {
            val saved = repository.saveCustomPreset(
                name = name,
                description = description,
                voiceId = state.selectedVoiceId,
                locale = voice?.localeTag ?: "en-US",
                ratePercent = state.ratePercent,
                pitchPercent = state.pitchPercent,
                volumePercent = state.volumePercent,
            )
            launch {
                cloudRepo.upsertPreset(
                    presetId = saved.id,
                    name = saved.name,
                    description = saved.description,
                    voiceId = saved.voiceId,
                    preferredLocale = saved.preferredLocale,
                    ratePercent = saved.ratePercent,
                    pitchPercent = saved.pitchPercent,
                    volumePercent = saved.volumePercent,
                )
            }
            notify("Saved custom preset \"$name\"")
        }
    }

    fun deleteCustomPreset(presetId: String) {
        viewModelScope.launch {
            repository.deleteCustomPreset(presetId)
            launch { cloudRepo.deletePreset(presetId) }
            if (_singleState.value.activePresetId == presetId) {
                _singleState.update { it.copy(activePresetId = null) }
            }
            notify("Deleted preset")
        }
    }

    fun updateCustomPreset(presetId: String, newName: String, newDescription: String, overwriteTuning: Boolean) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) {
            notify("Preset name cannot be empty.")
            return
        }
        viewModelScope.launch {
            val existing = repository.getAllCustomPresetsOnce().firstOrNull { it.id == presetId } ?: return@launch
            val state = _singleState.value
            val voice = voices.value.firstOrNull { it.id == state.selectedVoiceId }
            val updated = if (overwriteTuning) {
                existing.copy(
                    name = cleanName,
                    description = newDescription.trim(),
                    voiceId = state.selectedVoiceId,
                    preferredLocale = voice?.localeTag ?: existing.preferredLocale,
                    ratePercent = state.ratePercent,
                    pitchPercent = state.pitchPercent,
                    volumePercent = state.volumePercent,
                )
            } else {
                existing.copy(
                    name = cleanName,
                    description = newDescription.trim(),
                )
            }
            repository.upsertPresetEntity(
                CustomPresetEntity(
                    id = updated.id,
                    name = updated.name,
                    description = updated.description,
                    voiceId = updated.voiceId.orEmpty(),
                    preferredLocale = updated.preferredLocale,
                    ratePercent = updated.ratePercent,
                    pitchPercent = updated.pitchPercent,
                    volumePercent = updated.volumePercent,
                ),
            )
            launch {
                cloudRepo.upsertPreset(
                    presetId = updated.id,
                    name = updated.name,
                    description = updated.description,
                    voiceId = updated.voiceId.orEmpty(),
                    preferredLocale = updated.preferredLocale,
                    ratePercent = updated.ratePercent,
                    pitchPercent = updated.pitchPercent,
                    volumePercent = updated.volumePercent,
                )
            }
            notify(if (overwriteTuning) "Updated \"$cleanName\" with current tuning" else "Renamed preset to \"$cleanName\"")
        }
    }

    fun duplicateCustomPreset(presetId: String) {
        viewModelScope.launch {
            val source = repository.getAllCustomPresetsOnce().firstOrNull { it.id == presetId } ?: return@launch
            val copyName = "${source.name} Copy"
            val saved = repository.saveCustomPreset(
                name = copyName,
                description = source.description,
                voiceId = source.voiceId.orEmpty(),
                locale = source.preferredLocale,
                ratePercent = source.ratePercent,
                pitchPercent = source.pitchPercent,
                volumePercent = source.volumePercent,
            )
            launch {
                cloudRepo.upsertPreset(
                    presetId = saved.id,
                    name = saved.name,
                    description = saved.description,
                    voiceId = saved.voiceId,
                    preferredLocale = saved.preferredLocale,
                    ratePercent = saved.ratePercent,
                    pitchPercent = saved.pitchPercent,
                    volumePercent = saved.volumePercent,
                )
            }
            _singleState.update { it.copy(activePresetId = saved.id) }
            notify("Duplicated preset as \"$copyName\"")
        }
    }

    fun importPresetFromShareCode(rawCode: String) {
        val decoded = PresetShareCodec.decode(rawCode)
        decoded.onFailure { err ->
            notify(err.localizedMessage ?: "Invalid preset share code.")
            return
        }
        val preset = decoded.getOrThrow()
        viewModelScope.launch {
            repository.upsertPresetEntity(preset)
            launch {
                val res = cloudRepo.upsertPreset(
                    presetId = preset.id,
                    name = preset.name,
                    description = preset.description,
                    voiceId = preset.voiceId,
                    preferredLocale = preset.preferredLocale,
                    ratePercent = preset.ratePercent,
                    pitchPercent = preset.pitchPercent,
                    volumePercent = preset.volumePercent,
                )
                if (res.isSuccess) knownCloudPresetIds.add(preset.id)
            }
            notify("Imported preset \"${preset.name}\"")
        }
    }

    fun auditionVoice(voiceId: String, customText: String? = null) {
        val text = customText ?: _singleState.value.text.take(180)
        val rate = _singleState.value.ratePercent
        val pitch = _singleState.value.pitchPercent
        ttsEngine.auditionVoice(text, voiceId, rate, pitch)
    }

    fun selectSingleMasteringPreset(preset: MasteringPreset) {
        _singleState.update { it.copy(masteringPreset = preset) }
    }

    fun selectSingleLoudnessTarget(target: LoudnessTarget) {
        _singleState.update { it.copy(loudnessTarget = target) }
    }

    fun importSingleScriptUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val imported = withContext(Dispatchers.IO) {
                    val raw = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("Could not open selected file.")
                    val name = queryDisplayName(uri).orEmpty()
                    if (name.endsWith(".srt", ignoreCase = true) || name.endsWith(".vtt", ignoreCase = true)) {
                        raw.lineSequence()
                            .map { it.trim() }
                            .filter { line ->
                                line.isNotEmpty() &&
                                    !line.startsWith("WEBVTT", ignoreCase = true) &&
                                    !line.matches(Regex("^\\d+$")) &&
                                    !line.contains("-->")
                            }
                            .joinToString(" ")
                    } else {
                        raw.trim()
                    }
                }
                if (imported.isNotBlank()) {
                    _singleState.update { it.copy(text = imported) }
                    notify("Imported script (${imported.length} chars)")
                } else {
                    notify("Selected file had no readable text.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Import failed: ${e.localizedMessage}")
            }
        }
    }

    fun aiGenerateSingleScript(topic: String, tone: String, language: String, onDone: () -> Unit) {
        if (topic.isBlank() || _singleState.value.isAiBusy) return
        viewModelScope.launch {
            _singleState.update { it.copy(isAiBusy = true) }
            try {
                val (script, model) = aiService.generateScript(
                    topic = topic,
                    isDialogue = false,
                    tone = tone,
                    language = language,
                )
                _singleState.update { it.copy(text = script) }
                notify("Generated script with $model")
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("AI script failed: ${e.localizedMessage}")
            } finally {
                _singleState.update { it.copy(isAiBusy = false) }
            }
        }
    }

    fun aiRewriteSingleScript(instruction: String, onDone: () -> Unit) {
        val current = _singleState.value.text.trim()
        if (current.isEmpty() || _singleState.value.isAiBusy) return
        viewModelScope.launch {
            _singleState.update { it.copy(isAiBusy = true) }
            try {
                val (rewritten, model) = aiService.rewriteScript(current, instruction, preserveDialogueSyntax = false)
                _singleState.update { it.copy(text = rewritten) }
                notify("Rewrote script with $model")
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Rewrite failed: ${e.localizedMessage}")
            } finally {
                _singleState.update { it.copy(isAiBusy = false) }
            }
        }
    }

    fun updateSingleAcousticFilter(filter: AcousticFilter) {
        _singleState.update { it.copy(acousticFilter = filter) }
    }

    fun aiConvertSingleDialect(dialect: BengaliDialect, onDone: () -> Unit) {
        val current = _singleState.value.text.trim()
        if (current.isEmpty() || _singleState.value.isAiBusy) return
        viewModelScope.launch {
            _singleState.update { it.copy(isAiBusy = true) }
            try {
                val (rewritten, model) = aiService.rewriteScript(
                    current,
                    dialect.instruction,
                    preserveDialogueSyntax = false,
                )
                _singleState.update { it.copy(text = rewritten) }
                notify("Converted to ${dialect.label} ($model)")
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Dialect conversion failed: ${e.localizedMessage}")
            } finally {
                _singleState.update { it.copy(isAiBusy = false) }
            }
        }
    }

    fun aiTranslateSingleScript(targetLanguage: String, onDone: () -> Unit) {
        val current = _singleState.value.text.trim()
        if (current.isEmpty() || _singleState.value.isAiBusy) return
        viewModelScope.launch {
            _singleState.update { it.copy(isAiBusy = true) }
            try {
                val (translated, model) = aiService.translateText(current, targetLanguage)
                _singleState.update { it.copy(text = translated) }
                notify("Translated to $targetLanguage ($model)")
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Translation failed: ${e.localizedMessage}")
            } finally {
                _singleState.update { it.copy(isAiBusy = false) }
            }
        }
    }

    fun sendSingleScriptToProject() {
        val text = _singleState.value.text.trim()
        if (text.isEmpty()) {
            notify("Write or import a script first.")
            return
        }
        viewModelScope.launch {
            val title = text.lineSequence().firstOrNull()?.take(32)?.ifBlank { "Studio Script" } ?: "Studio Script"
            val project = repository.createProject(title)
            val voiceId = _singleState.value.selectedVoiceId.ifBlank { ttsEngine.resolveVoiceId("en-US") }
            val lines = TextAnalyzer.parseDialogueScript(text, defaultVoiceId = voiceId).ifEmpty {
                listOf(DialogueLine(UUID.randomUUID().toString(), "Narrator", text, voiceId))
            }
            val entities = lines.mapIndexed { idx, l ->
                ProjectLineEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = project.id,
                    orderIndex = idx,
                    speaker = l.speaker,
                    text = l.text,
                    voiceId = ttsEngine.resolveVoiceId(l.voiceId.ifBlank { voiceId }),
                    ratePercent = _singleState.value.ratePercent,
                    pitchPercent = _singleState.value.pitchPercent,
                    volumePercent = _singleState.value.volumePercent,
                )
            }
            repository.saveProjectLines(entities)
            bgMusicPcm = null
            _openProjectId.value = project.id
            _projectEditorState.value = ProjectEditorUiState(
                masteringPreset = _singleState.value.masteringPreset,
                loudnessTarget = _singleState.value.loudnessTarget,
            )
            _selectedTab.value = StudioTab.PROJECTS
            launch { syncProjectToCloud(project.id) }
            notify("Created project \"$title\"")
        }
    }

    fun synthesizeSingle() {
        val state = _singleState.value
        if (state.text.isBlank()) {
            notify("Enter text before synthesizing.")
            return
        }
        if (state.isSynthesizing) return

        val cloneModel = state.activeClonedModelId?.let { cid ->
            _savedSpeakerModels.value.firstOrNull { it.id == cid }
        }

        viewModelScope.launch {
            _singleState.update { it.copy(isSynthesizing = true) }
            try {
                val baseResult = ttsEngine.synthesizeSingle(
                    text = state.text,
                    voiceId = state.selectedVoiceId.ifBlank { ttsEngine.resolveVoiceId("en-US") },
                    ratePercent = state.ratePercent,
                    pitchPercent = state.pitchPercent,
                    volumePercent = state.volumePercent,
                    rules = mergedPronunciationRules(emptyList()),
                    emotionConfig = state.emotionConfig,
                    acousticFilter = state.acousticFilter,
                    voiceMorph = state.voiceMorph,
                )
                val cloneApplied = if (cloneModel != null) {
                    val adapted = applyCloneDspToFile(baseResult.audioPath, cloneModel)
                    withUpdatedPcmTelemetry(baseResult, baseResult.audioPath, adapted, minDurationMs = baseResult.durationMs)
                        .copy(voiceLabel = "${cloneModel.name} (Clone)")
                } else {
                    baseResult
                }
                val result = applyMasteringToResult(cloneApplied, state.masteringPreset, state.loudnessTarget, clipCount = 1)
                val title = state.text.trim().lineSequence().firstOrNull()?.take(42) ?: "Studio Clip"
                repository.recordHistory(
                    result = result,
                    textPreview = state.text,
                    title = title,
                )
                launch {
                    cloudRepo.saveHistoryRecord(
                        itemId = result.id,
                        title = title,
                        textPreview = state.text.take(500),
                        voiceLabel = result.voiceLabel,
                        mode = result.mode,
                        durationMs = result.durationMs,
                        wordCount = state.metrics.wordCount.toLong(),
                    )
                }
                _singleState.update { it.copy(lastResult = result, originalAudioPath = null) }
                player.playFile(result.audioPath, label = title)
                notify("Generated ${TextAnalyzer.formatShortDuration(result.durationMs)} WAV + subtitles")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify(e.message ?: "Synthesis failed.")
            } finally {
                _singleState.update { it.copy(isSynthesizing = false) }
            }
        }
    }

    fun applySingleAudioCleanup(config: AudioCleanupConfig) {
        val state = _singleState.value
        val result = state.lastResult ?: return
        if (state.isCleaningAudio) return
        viewModelScope.launch {
            _singleState.update { it.copy(isCleaningAudio = true) }
            try {
                val (backupPath, updated) = withContext(Dispatchers.IO) {
                    val srcFile = File(result.audioPath)
                    val backupFile = state.originalAudioPath?.let { File(it) }
                        ?.takeIf { it.exists() }
                        ?: File(ttsEngine.exportsDir, "orig_${result.id}.wav").also { dest ->
                            srcFile.copyTo(dest, overwrite = true)
                        }
                    val sourcePcm = WavAudioProcessor.readWav(backupFile)
                    val cleaned = AudioCleanupEngine.applyCleanupAndTrim(sourcePcm, config)
                    val outFile = File(ttsEngine.exportsDir, "clean_${result.id}_${System.currentTimeMillis()}.wav")
                    WavAudioProcessor.writeWav(outFile, cleaned)
                    backupFile.absolutePath to withUpdatedPcmTelemetry(result, outFile.absolutePath, cleaned)
                }
                _singleState.update { it.copy(lastResult = updated, originalAudioPath = backupPath) }
                player.playFile(updated.audioPath, label = "Cleaned · ${TextAnalyzer.formatShortDuration(updated.durationMs)}")
                notify("Applied noise reduction & trim (${TextAnalyzer.formatShortDuration(updated.durationMs)})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Cleanup failed: ${e.localizedMessage}")
            } finally {
                _singleState.update { it.copy(isCleaningAudio = false) }
            }
        }
    }

    fun autoTrimSingleAudioSilence(config: AudioCleanupConfig) {
        val state = _singleState.value
        val result = state.lastResult ?: return
        if (state.isCleaningAudio) return
        viewModelScope.launch {
            _singleState.update { it.copy(isCleaningAudio = true) }
            try {
                val (startMs, endMs) = withContext(Dispatchers.IO) {
                    val refPath = state.originalAudioPath?.takeIf { File(it).exists() } ?: result.audioPath
                    val pcm = WavAudioProcessor.readWav(File(refPath))
                    AudioCleanupEngine.detectSilenceTrimBounds(pcm)
                }
                _singleState.update { it.copy(isCleaningAudio = false) }
                applySingleAudioCleanup(config.copy(startTrimMs = startMs, endTrimMs = endMs))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _singleState.update { it.copy(isCleaningAudio = false) }
                notify("Auto-trim failed: ${e.localizedMessage}")
            }
        }
    }

    fun restoreOriginalSingleAudio() {
        val state = _singleState.value
        val result = state.lastResult ?: return
        val backupPath = state.originalAudioPath ?: return
        val backupFile = File(backupPath)
        if (!backupFile.exists()) {
            _singleState.update { it.copy(originalAudioPath = null) }
            return
        }
        viewModelScope.launch {
            _singleState.update { it.copy(isCleaningAudio = true) }
            try {
                val restored = withContext(Dispatchers.IO) {
                    val pcm = WavAudioProcessor.readWav(backupFile)
                    withUpdatedPcmTelemetry(result, backupFile.absolutePath, pcm)
                }
                _singleState.update { it.copy(lastResult = restored, originalAudioPath = null) }
                player.playFile(restored.audioPath, label = "Original Master")
                notify("Restored original synthesized audio")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Restore failed: ${e.localizedMessage}")
            } finally {
                _singleState.update { it.copy(isCleaningAudio = false) }
            }
        }
    }

    // --------------------------------------------------------- Dialogue Lab

    private fun pushDialogueUndoSnapshot(snapshot: String = _dialogueState.value.script) {
        if (dialogueUndoStack.lastOrNull() == snapshot) return
        dialogueUndoStack.addLast(snapshot)
        while (dialogueUndoStack.size > 30) dialogueUndoStack.removeFirst()
        dialogueRedoStack.clear()
        _canUndoDialogue.value = dialogueUndoStack.isNotEmpty()
        _canRedoDialogue.value = false
    }

    fun undoDialogueEdit() {
        val prev = dialogueUndoStack.removeLastOrNull() ?: return
        dialogueRedoStack.addLast(_dialogueState.value.script)
        _dialogueState.update { it.copy(script = prev) }
        _canUndoDialogue.value = dialogueUndoStack.isNotEmpty()
        _canRedoDialogue.value = dialogueRedoStack.isNotEmpty()
        notify("Undid last dialogue change")
    }

    fun redoDialogueEdit() {
        val next = dialogueRedoStack.removeLastOrNull() ?: return
        dialogueUndoStack.addLast(_dialogueState.value.script)
        _dialogueState.update { it.copy(script = next) }
        _canUndoDialogue.value = dialogueUndoStack.isNotEmpty()
        _canRedoDialogue.value = dialogueRedoStack.isNotEmpty()
        notify("Redid dialogue change")
    }

    fun autoDirectDialogue() {
        val state = _dialogueState.value
        val defaultVoice = _singleState.value.selectedVoiceId.ifBlank { ttsEngine.resolveVoiceId("bn-BD") }
        val parsed = TextAnalyzer.parseDialogueScript(
            scriptText = state.script,
            defaultVoiceId = defaultVoice,
            speakerVoiceMap = state.speakerVoices,
        )
        if (parsed.isEmpty()) {
            notify("Add at least one dialogue line to auto-direct.")
            return
        }
        val result = DialogueAutoDirector.autoDirect(parsed)
        val formatted = TextAnalyzer.formatDialogueScript(result.lines)
        if (formatted != state.script) {
            pushDialogueUndoSnapshot(state.script)
        }
        // Also promote first detected scene cue to the global bed if none selected yet
        val firstSceneBed = result.lines.firstNotNullOfOrNull { line ->
            line.sceneAmbienceId?.let { DramaAmbienceBed.fromId(it) }?.takeIf { it != DramaAmbienceBed.NONE }
        }
        val nextAmbience = if (state.ambienceBed == DramaAmbienceBed.NONE && state.customAmbienceId == null && firstSceneBed != null) {
            firstSceneBed
        } else {
            state.ambienceBed
        }
        _dialogueState.update {
            it.copy(
                script = formatted,
                ambienceBed = nextAmbience,
            )
        }
        notify(result.toSummaryMessage())
    }

    fun updateDialogueScript(script: String) {
        if (script != _dialogueState.value.script) {
            pushDialogueUndoSnapshot(_dialogueState.value.script)
        }
        _dialogueState.update { it.copy(script = script) }
    }

    fun assignSpeakerCastPreset(speaker: String, preset: DialogueCastPreset) {
        val resolvedId = ttsEngine.resolveVoiceId(preset.voiceId.ifBlank { preset.localeTag }, preset.genderHint)
        _dialogueState.update { state ->
            val nextExtras = if (speaker in state.extraSpeakers) state.extraSpeakers else state.extraSpeakers + speaker
            state.copy(
                speakerVoices = state.speakerVoices + (speaker to resolvedId),
                speakerPresets = state.speakerPresets + (speaker to preset.copy(voiceId = resolvedId)),
                extraSpeakers = nextExtras,
            )
        }
        notify("Cast $speaker as ${preset.displayName}")
    }

    fun addDialogueSpeaker(name: String, preset: DialogueCastPreset) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        assignSpeakerCastPreset(clean, preset)
    }

    fun assignDialogueSpeakerCloneModel(speaker: String, modelId: String?) {
        _dialogueState.update { state ->
            val nextClones = if (modelId == null) {
                state.speakerCloneModelIds - speaker
            } else {
                state.speakerCloneModelIds + (speaker to modelId)
            }
            val model = modelId?.let { cid -> _savedSpeakerModels.value.firstOrNull { it.id == cid } }
            val nextVoices = if (model != null) {
                state.speakerVoices + (speaker to ttsEngine.resolveVoiceId(model.baseVoiceId.ifBlank { "en-US" }))
            } else {
                state.speakerVoices
            }
            state.copy(speakerCloneModelIds = nextClones, speakerVoices = nextVoices)
        }
        val label = modelId?.let { cid -> _savedSpeakerModels.value.firstOrNull { it.id == cid }?.name }
        notify(if (label != null) "Bound $speaker to clone: $label" else "Cleared clone model for $speaker")
    }

    fun auditionCastPreset(preset: DialogueCastPreset) {
        val resolved = ttsEngine.resolveVoiceId(preset.voiceId.ifBlank { preset.localeTag }, preset.genderHint)
        ttsEngine.auditionWithKey(
            auditionKey = preset.id,
            text = "Hello! I am ${preset.displayName}, ready for your multi-speaker dialogue.",
            voiceId = resolved,
            ratePercent = preset.ratePercent,
            pitchPercent = preset.pitchPercent,
            preferredGender = preset.genderHint,
        )
    }

    fun updateDialogueTurns(lines: List<DialogueLine>) {
        val formatted = TextAnalyzer.formatDialogueScript(lines)
        if (formatted != _dialogueState.value.script) {
            pushDialogueUndoSnapshot(_dialogueState.value.script)
        }
        _dialogueState.update { it.copy(script = formatted) }
    }

    fun loadDialogueTemplate(templateId: String) {
        val template = DialogueTemplates.all.firstOrNull { it.id == templateId } ?: return
        pushDialogueUndoSnapshot(_dialogueState.value.script)
        val newPresets = mutableMapOf<String, DialogueCastPreset>()
        val newVoices = mutableMapOf<String, String>()
        template.speakerProfileIds.forEach { (speaker, profileId) ->
            val profile = VoiceDirectoryCatalog.profiles.firstOrNull { it.id == profileId }
            if (profile != null) {
                val resolved = ttsEngine.resolveVoiceId(profile.localeTag, profile.gender)
                newPresets[speaker] = DialogueCastPreset.fromNeuralProfile(profile).copy(voiceId = resolved)
                newVoices[speaker] = resolved
            }
        }
        val lines = template.turns.mapIndexed { idx, turn ->
            DialogueLine(
                id = "tpl_${template.id}_$idx",
                speaker = turn.speaker,
                text = turn.text,
                voiceId = newVoices[turn.speaker] ?: ttsEngine.resolveVoiceId("en-US"),
                pauseAfterMs = turn.pauseAfterMs,
                emotionConfig = LineEmotionConfig(emotion = turn.emotion),
            )
        }
        _dialogueState.update {
            it.copy(
                script = TextAnalyzer.formatDialogueScript(lines),
                speakerVoices = newVoices,
                speakerPresets = newPresets,
                extraSpeakers = template.speakerProfileIds.keys.toList(),
            )
        }
        notify("Loaded \"${template.label}\" with ${newPresets.size} neural voices")
    }

    fun previewDialogueTurn(turnIndex: Int, line: DialogueLine) {
        if (line.text.isBlank() || _dialogueState.value.previewingTurnIndex != null) return
        val state = _dialogueState.value
        val preset = state.speakerPresets[line.speaker]
        val resolvedVoice = line.customVoiceOverrideId?.takeIf { it.isNotBlank() }?.let { ttsEngine.resolveVoiceId(it) }
            ?: preset?.voiceId?.takeIf { it.isNotBlank() }
            ?: state.speakerVoices[line.speaker]
            ?: line.voiceId.ifBlank { _singleState.value.selectedVoiceId.ifBlank { ttsEngine.resolveVoiceId("en-US") } }
        val effRate = ((preset?.ratePercent ?: 0) + line.ratePercent).coerceIn(-50, 100)
        val effPitch = ((preset?.pitchPercent ?: 0) + line.pitchPercent).coerceIn(-50, 50)
        val effVolume = ((preset?.volumePercent ?: 0) + line.volumePercent).coerceIn(-50, 50)

        viewModelScope.launch {
            _dialogueState.update { it.copy(previewingTurnIndex = turnIndex) }
            try {
                val res = ttsEngine.synthesizeSingle(
                    text = line.text,
                    voiceId = resolvedVoice,
                    ratePercent = effRate,
                    pitchPercent = effPitch,
                    volumePercent = effVolume,
                    speaker = line.speaker,
                    outputDir = ttsEngine.takesDir,
                    filePrefix = "turn",
                    emotionConfig = line.emotionConfig,
                    acousticFilter = line.acousticFilter,
                    voiceMorph = line.voiceMorph,
                )
                player.playFile(
                    res.audioPath,
                    label = "${line.speaker} · ${if (!line.customVoiceOverrideId.isNullOrBlank()) "Custom Voice" else (preset?.displayName ?: line.emotionConfig.emotion.label)}",
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Turn preview failed: ${e.localizedMessage}")
            } finally {
                _dialogueState.update { it.copy(previewingTurnIndex = null) }
            }
        }
    }

    private fun resolveLinesWithCastPresets(state: DialogueLabUiState): List<DialogueLine> {
        val defaultVoice = _singleState.value.selectedVoiceId.ifBlank { ttsEngine.resolveVoiceId("en-US") }
        val raw = TextAnalyzer.parseDialogueScript(
            scriptText = state.script,
            defaultVoiceId = defaultVoice,
            speakerVoiceMap = state.speakerVoices,
        )
        return raw.map { line ->
            val preset = state.speakerPresets[line.speaker]
            val cloneModel = state.speakerCloneModelIds[line.speaker]?.let { cid ->
                _savedSpeakerModels.value.firstOrNull { it.id == cid }
            }
            val explicitOverride = line.customVoiceOverrideId?.takeIf { it.isNotBlank() }
            val resolvedVoice = explicitOverride?.let { ttsEngine.resolveVoiceId(it) }
                ?: cloneModel?.baseVoiceId?.takeIf { it.isNotBlank() }?.let { ttsEngine.resolveVoiceId(it) }
                ?: preset?.voiceId?.takeIf { it.isNotBlank() }
                ?: state.speakerVoices[line.speaker]
                ?: ttsEngine.resolveVoiceId(line.voiceId.ifBlank { defaultVoice })
            val baseRate = if (explicitOverride != null) 0 else (cloneModel?.matchedRatePercent ?: preset?.ratePercent ?: 0)
            val basePitch = if (explicitOverride != null) 0 else (cloneModel?.matchedPitchPercent ?: preset?.pitchPercent ?: 0)
            val stage = if (cloneModel != null && explicitOverride == null) {
                mergeCloneMasteringStage(line.masteringStage, cloneModel)
            } else {
                line.masteringStage
            }
            line.copy(
                voiceId = resolvedVoice,
                ratePercent = (baseRate + line.ratePercent).coerceIn(-50, 100),
                pitchPercent = (basePitch + line.pitchPercent).coerceIn(-50, 50),
                volumePercent = ((preset?.volumePercent ?: 0) + line.volumePercent).coerceIn(-50, 50),
                masteringStage = stage,
            )
        }
    }

    private fun mergeCloneMasteringStage(base: LineMasteringStage, model: ClonedSpeakerModel): LineMasteringStage {
        val eq = if (base.eq.hasEffect) base.eq else model.learnedEq
        val reverb = if (base.reverb.hasEffect) base.reverb else model.learnedReverb
        return LineMasteringStage(eq = eq, reverb = reverb)
    }

    fun selectDialogueMasteringPreset(preset: MasteringPreset) {
        _dialogueState.update { it.copy(masteringPreset = preset) }
    }

    fun selectDialogueLoudnessTarget(target: LoudnessTarget) {
        _dialogueState.update { it.copy(loudnessTarget = target) }
    }

    fun aiGenerateDialogueScript(topic: String, tone: String, language: String, speakerCount: Int, onDone: () -> Unit) {
        if (topic.isBlank() || _dialogueState.value.isAiBusy) return
        viewModelScope.launch {
            _dialogueState.update { it.copy(isAiBusy = true) }
            try {
                val (script, model) = aiService.generateScript(
                    topic = topic,
                    isDialogue = true,
                    tone = tone,
                    language = language,
                    speakerCount = speakerCount,
                )
                _dialogueState.update { it.copy(script = script) }
                notify("Generated dialogue with $model")
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("AI dialogue failed: ${e.localizedMessage}")
            } finally {
                _dialogueState.update { it.copy(isAiBusy = false) }
            }
        }
    }

    fun aiGenerateBdStory(vibe: BdStoryVibe, customTopic: String, onDone: () -> Unit) {
        if (_dialogueState.value.isAiBusy) return
        val storyIdea = customTopic.ifBlank { vibe.defaultTopic }
        val castList = vibe.castProfileIds.keys.joinToString(", ")
        val prompt = """
            Write an expressive, natural Bangladeshi Bengali family audio drama script about: $storyIdea.
            Use ONLY these speaker names in Bengali: $castList.
            Format every single line strictly as: [Speaker | bn-BD | emotion=neutral]: Bengali dialogue
            Include 6 to 10 vivid alternating lines suitable for spoken narration. Keep lines concise and heartfelt.
        """.trimIndent()
        viewModelScope.launch {
            _dialogueState.update { it.copy(isAiBusy = true) }
            try {
                val (script, model) = aiService.generateScript(
                    topic = prompt,
                    isDialogue = true,
                    tone = vibe.tone,
                    language = "Bengali (Bangladesh / bn-BD)",
                    speakerCount = vibe.castProfileIds.size.coerceAtLeast(2),
                )
                val autoPresets = mutableMapOf<String, DialogueCastPreset>()
                val autoVoices = mutableMapOf<String, String>()
                vibe.castProfileIds.forEach { (speaker, profileId) ->
                    val profile = VoiceDirectoryCatalog.profiles.firstOrNull { it.id == profileId } ?: return@forEach
                    val cast = DialogueCastPreset.fromNeuralProfile(profile)
                    autoPresets[speaker] = cast
                    autoVoices[speaker] = cast.voiceId
                }
                pushDialogueUndoSnapshot(_dialogueState.value.script)
                _dialogueState.update {
                    it.copy(
                        script = script,
                        speakerPresets = autoPresets,
                        speakerVoices = autoVoices,
                        extraSpeakers = vibe.castProfileIds.keys.toList(),
                        ambienceBed = vibe.ambienceBed,
                        openingSting = vibe.openingSting,
                        customAmbienceId = null,
                        customSfxId = null,
                    )
                }
                notify("Generated BD story (${vibe.label}) with $model")
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("BD Story Wizard failed: ${e.localizedMessage}")
            } finally {
                _dialogueState.update { it.copy(isAiBusy = false) }
            }
        }
    }

    fun aiRewriteDialogueScript(instruction: String, onDone: () -> Unit) {
        val current = _dialogueState.value.script.trim()
        if (current.isEmpty() || _dialogueState.value.isAiBusy) return
        viewModelScope.launch {
            _dialogueState.update { it.copy(isAiBusy = true) }
            try {
                val (rewritten, model) = aiService.rewriteScript(current, instruction, preserveDialogueSyntax = true)
                _dialogueState.update { it.copy(script = rewritten) }
                notify("Rewrote dialogue with $model")
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Rewrite failed: ${e.localizedMessage}")
            } finally {
                _dialogueState.update { it.copy(isAiBusy = false) }
            }
        }
    }

    fun aiConvertDialogueDialect(dialect: BengaliDialect, onDone: () -> Unit) {
        val current = _dialogueState.value.script.trim()
        if (current.isEmpty() || _dialogueState.value.isAiBusy) return
        viewModelScope.launch {
            _dialogueState.update { it.copy(isAiBusy = true) }
            try {
                pushDialogueUndoSnapshot(current)
                val (rewritten, model) = aiService.rewriteScript(
                    current,
                    dialect.instruction,
                    preserveDialogueSyntax = true,
                )
                _dialogueState.update { it.copy(script = rewritten) }
                notify("Dialogue converted to ${dialect.label} ($model)")
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Dialect conversion failed: ${e.localizedMessage}")
            } finally {
                _dialogueState.update { it.copy(isAiBusy = false) }
            }
        }
    }

    fun saveCurrentAsSeriesTemplate(rawName: String) {
        val name = rawName.trim()
        if (name.isEmpty()) {
            notify("Enter a name for this series template.")
            return
        }
        val state = _dialogueState.value
        val presetIds = state.speakerPresets.mapValues { (_, p) -> p.id.removePrefix("neural_") }
        val item = CustomSeriesTemplate(
            name = name,
            script = state.script,
            speakerVoices = state.speakerVoices,
            speakerPresetIds = presetIds,
            ambienceBedId = state.ambienceBed.id,
            openingStingId = state.openingSting.id,
        )
        val updated = listOf(item) + _mySeriesTemplates.value.filterNot { it.name.equals(name, ignoreCase = true) }
        _mySeriesTemplates.value = updated
        favoritesPrefs.edit { putString(MySeriesTemplateStore.PREFS_KEY, MySeriesTemplateStore.serialize(updated)) }
        notify("Saved series template \"$name\"")
    }

    fun loadSeriesTemplate(template: CustomSeriesTemplate) {
        pushDialogueUndoSnapshot(_dialogueState.value.script)
        val restoredPresets = mutableMapOf<String, DialogueCastPreset>()
        val restoredVoices = template.speakerVoices.toMutableMap()
        template.speakerPresetIds.forEach { (speaker, profileId) ->
            val profile = VoiceDirectoryCatalog.profiles.firstOrNull { it.id == profileId }
            if (profile != null) {
                val resolved = restoredVoices[speaker]?.takeIf { it.isNotBlank() }
                    ?: ttsEngine.resolveVoiceId(profile.localeTag, profile.gender)
                restoredPresets[speaker] = DialogueCastPreset.fromNeuralProfile(profile).copy(voiceId = resolved)
                restoredVoices[speaker] = resolved
            }
        }
        _dialogueState.update {
            it.copy(
                script = template.script,
                speakerVoices = restoredVoices,
                speakerPresets = restoredPresets,
                extraSpeakers = (restoredVoices.keys + restoredPresets.keys).distinct(),
                ambienceBed = DramaAmbienceBed.fromId(template.ambienceBedId),
                openingSting = DramaSfxSting.fromId(template.openingStingId),
            )
        }
        notify("Loaded series \"${template.name}\"")
    }

    fun deleteSeriesTemplate(id: String) {
        val updated = _mySeriesTemplates.value.filterNot { it.id == id }
        _mySeriesTemplates.value = updated
        favoritesPrefs.edit { putString(MySeriesTemplateStore.PREFS_KEY, MySeriesTemplateStore.serialize(updated)) }
        notify("Removed series template")
    }

    fun aiTranslateDialogueScript(targetLanguage: String, onDone: () -> Unit) {
        val current = _dialogueState.value.script.trim()
        if (current.isEmpty() || _dialogueState.value.isAiBusy) return
        viewModelScope.launch {
            _dialogueState.update { it.copy(isAiBusy = true) }
            try {
                val (translated, model) = aiService.translateText(current, targetLanguage)
                _dialogueState.update { it.copy(script = translated) }
                notify("Translated dialogue to $targetLanguage ($model)")
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Translation failed: ${e.localizedMessage}")
            } finally {
                _dialogueState.update { it.copy(isAiBusy = false) }
            }
        }
    }

    fun saveDialogueAsProject() {
        val state = _dialogueState.value
        val parsed = resolveLinesWithCastPresets(state)
        if (parsed.isEmpty()) {
            notify("Add at least one dialogue line first.")
            return
        }
        viewModelScope.launch {
            val speakers = parsed.map { it.speaker }.distinct()
            val title = "Dialogue (${speakers.take(2).joinToString(" & ")})"
            val project = repository.createProject(title)
            val newEmotions = _lineEmotions.value.toMutableMap()
            val carriedLineSfx = mutableMapOf<String, DramaSfxSting>()
            val entities = parsed.mapIndexed { idx, line ->
                val entityId = UUID.randomUUID().toString()
                if (line.emotionConfig.emotion != LineEmotion.NEUTRAL) {
                    newEmotions[entityId] = line.emotionConfig
                }
                val sting = DramaSfxSting.fromId(line.sfxStingId)
                if (sting != DramaSfxSting.NONE) {
                    carriedLineSfx[entityId] = sting
                }
                ProjectLineEntity(
                    id = entityId,
                    projectId = project.id,
                    orderIndex = idx,
                    speaker = line.speaker,
                    text = line.text,
                    voiceId = line.voiceId,
                    ratePercent = line.ratePercent,
                    pitchPercent = line.pitchPercent,
                    volumePercent = line.volumePercent,
                    pauseAfterMs = line.pauseAfterMs,
                )
            }
            persistLineEmotions(newEmotions)
            repository.saveProjectLines(entities)
            val customAmb = _customSounds.value.firstOrNull { it.id == state.customAmbienceId }
            val bedLabel = when {
                customAmb != null -> "Custom: ${customAmb.name}"
                state.ambienceBed != DramaAmbienceBed.NONE -> "Ambient: ${state.ambienceBed.label}"
                else -> null
            }
            bgMusicPcm = withContext(Dispatchers.IO) {
                when {
                    customAmb != null -> AudioDecoder.decodeFileToPcm(File(customAmb.filePath))
                    state.ambienceBed != DramaAmbienceBed.NONE -> DramaSfxEngine.generateAmbienceBed(state.ambienceBed)
                    else -> null
                }
            }
            _openProjectId.value = project.id
            _projectEditorState.value = ProjectEditorUiState(
                masteringPreset = state.masteringPreset,
                loudnessTarget = state.loudnessTarget,
                ambienceBed = state.ambienceBed,
                openingSting = state.openingSting,
                bgMusicGainDb = state.ambienceGainDb,
                stingGainDb = state.stingGainDb,
                bgMusicLabel = bedLabel,
                lineSfxStings = carriedLineSfx,
            )
            persistActiveProjectDramaSettings()
            _selectedTab.value = StudioTab.PROJECTS
            launch { syncProjectToCloud(project.id) }
            notify("Saved dialogue + soundscape to \"$title\"")
        }
    }

    fun synthesizeDialogue() {
        val state = _dialogueState.value
        val parsed = resolveLinesWithCastPresets(state)
        if (parsed.isEmpty()) {
            notify("Add at least one speaker line.")
            return
        }
        if (state.isSynthesizing) return

        viewModelScope.launch {
            _dialogueState.update {
                it.copy(isSynthesizing = true, progressLabel = "Starting ${parsed.size} lines…")
            }
            try {
                val baseResult = ttsEngine.synthesizeMultiLine(
                    lines = parsed,
                    rules = mergedPronunciationRules(emptyList()),
                    mode = "dialogue",
                    onProgress = { cur, total, speaker ->
                        _dialogueState.update {
                            it.copy(progressLabel = "Rendering $cur/$total · $speaker")
                        }
                    },
                )
                val customAmbItem = _customSounds.value.firstOrNull { it.id == state.customAmbienceId }
                val hasPerLineScene = parsed.any { DramaAmbienceBed.fromId(it.sceneAmbienceId) != DramaAmbienceBed.NONE }
                var savedVoiceStemPath: String? = null
                var savedBedStemPath: String? = null
                val afterAmbienceResult = if (customAmbItem != null || state.ambienceBed != DramaAmbienceBed.NONE || hasPerLineScene) {
                    _dialogueState.update {
                        it.copy(progressLabel = "Blending scene ambience…")
                    }
                    val (duckedPcm, duckedStats, duckedPeaks) = withContext(Dispatchers.IO) {
                        val masterFile = File(baseResult.audioPath)
                        val voicePcm = WavAudioProcessor.readWav(masterFile)
                        // Preserve dry voice stem before mixing ambience
                        val voiceStemFile = File(ttsEngine.exportsDir, "stem_voice_${baseResult.id}.wav")
                        runCatching { masterFile.copyTo(voiceStemFile, overwrite = true); savedVoiceStemPath = voiceStemFile.absolutePath }
                        val bedPcm = when {
                            customAmbItem != null -> AudioDecoder.decodeFileToPcm(File(customAmbItem.filePath))
                            hasPerLineScene -> {
                                // Build a multi-scene stitched ambience bed aligned to cue timings
                                val totalSamples = voicePcm.samples.size.coerceAtLeast(1)
                                val sr = voicePcm.sampleRate.coerceAtLeast(8000)
                                val stitched = ShortArray(totalSamples)
                                val cache = mutableMapOf<DramaAmbienceBed, ShortArray>()
                                var activeBed = state.ambienceBed
                                parsed.forEachIndexed { idx, line ->
                                    val overrideBed = DramaAmbienceBed.fromId(line.sceneAmbienceId)
                                    if (overrideBed != DramaAmbienceBed.NONE) activeBed = overrideBed
                                    val startMs = baseResult.cues.getOrNull(idx)?.startMs ?: ((idx * totalSamples * 1000L) / (parsed.size * sr))
                                    val endMs = if (idx == parsed.lastIndex) {
                                        (totalSamples * 1000L) / sr
                                    } else {
                                        baseResult.cues.getOrNull(idx + 1)?.startMs ?: (((idx + 1) * totalSamples * 1000L) / (parsed.size * sr))
                                    }
                                    val sIdx = ((startMs * sr) / 1000L).toInt().coerceIn(0, totalSamples)
                                    val eIdx = ((endMs * sr) / 1000L).toInt().coerceIn(sIdx, totalSamples)
                                    if (activeBed != DramaAmbienceBed.NONE && eIdx > sIdx) {
                                        val bedSamples = cache.getOrPut(activeBed) {
                                            val raw = DramaSfxEngine.generateAmbienceBed(activeBed)
                                            if (raw.sampleRate == sr) raw.samples else WavAudioProcessor.resample(raw, sr).samples
                                        }
                                        if (bedSamples.isNotEmpty()) {
                                            val fadeLen = minOf((sr * 0.25).toInt(), (eIdx - sIdx) / 3).coerceAtLeast(1)
                                            for (k in sIdx until eIdx) {
                                                val local = k - sIdx
                                                val gain = if (local < fadeLen) local.toFloat() / fadeLen else 1f
                                                stitched[k] = (bedSamples[local % bedSamples.size] * gain).toInt()
                                                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                                            }
                                        }
                                    }
                                }
                                WavPcmData(sr, stitched)
                            }
                            else -> DramaSfxEngine.generateAmbienceBed(state.ambienceBed)
                        }
                        // Preserve isolated ambience bed stem for external editors
                        val bedStemFile = File(ttsEngine.exportsDir, "stem_bed_${baseResult.id}.wav")
                        runCatching {
                            WavAudioProcessor.writeWav(bedStemFile, bedPcm)
                            savedBedStemPath = bedStemFile.absolutePath
                        }
                        val (mixedPcm, stats) = WavAudioProcessor.mixBackgroundMusicWithDucking(
                            voicePcm = voicePcm,
                            musicPcm = bedPcm,
                            outputFile = masterFile,
                            musicGainDb = state.ambienceGainDb,
                            duckDepthDb = -10f,
                            clipCount = parsed.size,
                        )
                        val peaks = WavAudioProcessor.extractWaveformPeaks(mixedPcm, 56)
                        Triple(mixedPcm, stats, peaks)
                    }
                    baseResult.copy(
                        mixStats = duckedStats,
                        waveformPeaks = duckedPeaks,
                        durationMs = ((duckedPcm.samples.size * 1000L) / duckedPcm.sampleRate).coerceAtLeast(baseResult.durationMs),
                    )
                } else {
                    savedVoiceStemPath = baseResult.audioPath
                    baseResult
                }
                val customSfxItem = _customSounds.value.firstOrNull { it.id == state.customSfxId }
                val hasPerLineSfx = parsed.any { DramaSfxSting.fromId(it.sfxStingId) != DramaSfxSting.NONE }
                val afterStingResult = if (customSfxItem != null || state.openingSting != DramaSfxSting.NONE || hasPerLineSfx) {
                    _dialogueState.update {
                        it.copy(progressLabel = "Overlaying scene SFX…")
                    }
                    val (stungPcm, stungStats, stungPeaks) = withContext(Dispatchers.IO) {
                        val masterFile = File(afterAmbienceResult.audioPath)
                        var curPcm = WavAudioProcessor.readWav(masterFile)
                        if (customSfxItem != null) {
                            val stingPcm = AudioDecoder.decodeFileToPcm(File(customSfxItem.filePath))
                            curPcm = DramaSfxEngine.overlayStingOntoPcm(
                                basePcm = curPcm,
                                stingPcm = stingPcm,
                                gainDb = state.stingGainDb,
                                atOffsetMs = 0L,
                            )
                        } else if (state.openingSting != DramaSfxSting.NONE) {
                            val stingPcm = DramaSfxEngine.generateSting(state.openingSting)
                            curPcm = DramaSfxEngine.overlayStingOntoPcm(
                                basePcm = curPcm,
                                stingPcm = stingPcm,
                                gainDb = state.stingGainDb,
                                atOffsetMs = 0L,
                            )
                        }
                        if (hasPerLineSfx) {
                            parsed.forEachIndexed { idx, line ->
                                val lineSting = DramaSfxSting.fromId(line.sfxStingId)
                                if (lineSting != DramaSfxSting.NONE) {
                                    val offsetMs = afterAmbienceResult.cues.getOrNull(idx)?.startMs ?: (idx * 2500L)
                                    val stingPcm = DramaSfxEngine.generateSting(lineSting)
                                    curPcm = DramaSfxEngine.overlayStingOntoPcm(
                                        basePcm = curPcm,
                                        stingPcm = stingPcm,
                                        gainDb = state.stingGainDb,
                                        atOffsetMs = offsetMs,
                                    )
                                }
                            }
                        }
                        WavAudioProcessor.writeWav(masterFile, curPcm)
                        val stats = WavAudioProcessor.computeStats(curPcm, parsed.size)
                        val peaks = WavAudioProcessor.extractWaveformPeaks(curPcm, 56)
                        Triple(curPcm, stats, peaks)
                    }
                    afterAmbienceResult.copy(
                        mixStats = stungStats,
                        waveformPeaks = stungPeaks,
                        durationMs = ((stungPcm.samples.size * 1000L) / stungPcm.sampleRate).coerceAtLeast(afterAmbienceResult.durationMs),
                    )
                } else {
                    afterAmbienceResult
                }
                val result = applyMasteringToResult(afterStingResult, state.masteringPreset, state.loudnessTarget, clipCount = parsed.size)
                val title = "Dialogue (${parsed.map { it.speaker }.distinct().size} speakers)"
                val preview = parsed.joinToString(" / ") { "${it.speaker}: ${it.text}" }
                repository.recordHistory(
                    result = result,
                    textPreview = preview,
                    title = title,
                )
                launch {
                    cloudRepo.saveHistoryRecord(
                        itemId = result.id,
                        title = title,
                        textPreview = preview.take(500),
                        voiceLabel = result.voiceLabel,
                        mode = result.mode,
                        durationMs = result.durationMs,
                        wordCount = preview.split(Regex("\\s+")).count { it.isNotBlank() }.toLong(),
                    )
                }
                _dialogueState.update {
                    it.copy(
                        lastResult = result,
                        lastVoiceStemPath = savedVoiceStemPath,
                        lastBedStemPath = savedBedStemPath,
                        progressLabel = "",
                    )
                }
                player.playFile(result.audioPath, label = title)
                notify("Master dialogue ready (${TextAnalyzer.formatShortDuration(result.durationMs)})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify(e.message ?: "Dialogue rendering failed.")
            } finally {
                _dialogueState.update { it.copy(isSynthesizing = false, progressLabel = "") }
            }
        }
    }

    // --------------------------------------------------------- AI Transcribe

    fun updateLanguageHint(hint: String) {
        _transcribeState.update { it.copy(languageHint = hint) }
    }

    fun toggleTranscribeTimestamps(enabled: Boolean) {
        _transcribeState.update { it.copy(includeTimestamps = enabled) }
    }

    fun startMicRecording() {
        if (micOwner != MicOwner.NONE && micOwner != MicOwner.TRANSCRIBE && micRecorder.isRecording.value) {
            notify("Stop the active recording first.")
            return
        }
        player.stop()
        ttsEngine.stopSpeaking()
        micOwner = MicOwner.TRANSCRIBE
        val started = micRecorder.startRecording()
        if (!started) {
            micOwner = MicOwner.NONE
            _transcribeState.update {
                it.copy(errorMessage = "Unable to access microphone. Check audio settings and try again.")
            }
        } else {
            _transcribeState.update {
                it.copy(errorMessage = null, selectedFileName = "Mic recording")
            }
        }
    }

    fun discardTranscribeRecording() {
        viewModelScope.launch {
            if (micOwner == MicOwner.TRANSCRIBE) {
                micRecorder.discardRecording()
                micOwner = MicOwner.NONE
            }
            _transcribeState.update {
                it.copy(
                    isRecording = false,
                    recordingAmplitude = 0f,
                    recordingElapsedMs = 0L,
                    recordingTelemetry = AudioTelemetryFrame.SILENT,
                    recordingSnrDb = 0f,
                    recordingTimeline = emptyList(),
                    errorMessage = null,
                )
            }
        }
    }

    fun stopMicAndTranscribe() {
        viewModelScope.launch {
            val durationMs = _transcribeState.value.recordingElapsedMs
            val wavFile = micRecorder.stopRecording()
            micOwner = MicOwner.NONE
            _transcribeState.update {
                it.copy(
                    isRecording = false,
                    recordingAmplitude = 0f,
                    recordingTelemetry = AudioTelemetryFrame.SILENT,
                    recordingSnrDb = 0f,
                    recordingTimeline = emptyList(),
                )
            }
            if (wavFile == null || !wavFile.exists()) {
                _transcribeState.update { it.copy(errorMessage = "Recording was too short. Try again.") }
                return@launch
            }
            val bytes = try {
                withContext(Dispatchers.IO) { wavFile.readBytes() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _transcribeState.update {
                    it.copy(errorMessage = e.localizedMessage ?: "Failed to read recorded audio.")
                }
                return@launch
            }
            runTranscription(
                bytes = bytes,
                mimeType = "audio/wav",
                fileName = "Mic recording (${TextAnalyzer.formatShortDuration(durationMs)})",
                durationMs = durationMs,
            )
        }
    }

    fun transcribeUri(uri: Uri) {
        viewModelScope.launch {
            _transcribeState.update { it.copy(isTranscribing = true, errorMessage = null, transcriptText = "") }
            try {
                val (bytes, mimeType, displayName, durationMs) = withContext(Dispatchers.IO) {
                    val mime = appContext.contentResolver.getType(uri) ?: "audio/mpeg"
                    val name = queryDisplayName(uri) ?: "Imported audio"
                    val data = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Could not open selected audio file.")
                    if (data.size > MAX_PICKED_AUDIO_BYTES) {
                        throw IllegalArgumentException("Audio exceeds the 18 MB inline upload limit.")
                    }
                    val dur = readAudioDurationMs(uri)
                    Quad(data, mime, name, dur)
                }
                runTranscription(
                    bytes = bytes,
                    mimeType = mimeType,
                    fileName = displayName,
                    durationMs = durationMs,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _transcribeState.update {
                    it.copy(isTranscribing = false, errorMessage = e.localizedMessage ?: "Failed to read audio file.")
                }
            }
        }
    }

    private suspend fun runTranscription(
        bytes: ByteArray,
        mimeType: String,
        fileName: String,
        durationMs: Long,
    ) {
        val state = _transcribeState.value
        _transcribeState.update {
            it.copy(
                isTranscribing = true,
                selectedFileName = fileName,
                transcriptText = "",
                errorMessage = null,
                activeModelId = "",
                lastDurationMs = durationMs,
            )
        }
        try {
            val (finalText, usedModel) = aiService.transcribeAudioStream(
                audioBytes = bytes,
                mimeType = mimeType,
                includeTimestamps = state.includeTimestamps,
                languageHint = state.languageHint,
                onChunk = { accumulated ->
                    _transcribeState.update { it.copy(transcriptText = accumulated) }
                },
            )
            _transcribeState.update {
                it.copy(
                    transcriptText = finalText,
                    activeModelId = usedModel,
                    isTranscribing = false,
                )
            }
            val id = "tr_${UUID.randomUUID().toString().take(8)}"
            val saveResult = cloudRepo.saveTranscript(
                transcriptId = id,
                title = fileName,
                mimeType = mimeType,
                transcriptText = finalText,
                durationMs = durationMs,
                modelId = usedModel,
            )
            if (saveResult.isSuccess) {
                notify("Transcript saved to cloud")
            } else {
                notify("Transcribed locally; cloud save failed.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _transcribeState.update {
                it.copy(
                    isTranscribing = false,
                    errorMessage = e.localizedMessage ?: "Transcription failed.",
                )
            }
        }
    }

    fun translateActiveTranscript(targetLanguage: String) {
        val source = _transcribeState.value.transcriptText.trim()
        if (source.isEmpty()) {
            notify("Record or import audio before translating.")
            return
        }
        if (_transcribeState.value.isTranscribing) return
        viewModelScope.launch {
            _transcribeState.update { it.copy(isTranscribing = true, errorMessage = null) }
            try {
                val (translated, usedModel) = aiService.translateText(source, targetLanguage)
                _transcribeState.update {
                    it.copy(
                        transcriptText = translated,
                        activeModelId = "$usedModel · $targetLanguage",
                        isTranscribing = false,
                    )
                }
                notify("Translated transcript to $targetLanguage")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _transcribeState.update {
                    it.copy(
                        isTranscribing = false,
                        errorMessage = e.localizedMessage ?: "Translation failed.",
                    )
                }
            }
        }
    }

    fun sendTranscriptToStudio(text: String) {
        _singleState.update { it.copy(text = text) }
        _selectedTab.value = StudioTab.STUDIO
        notify("Loaded transcript into Studio")
    }

    fun sendTranscriptToDialogue(text: String) {
        val formatted = text.trim()
        if (formatted.isEmpty()) return
        _dialogueState.update { it.copy(script = formatted) }
        _selectedTab.value = StudioTab.DIALOGUE
        notify("Loaded transcript into Dialogue Lab")
    }

    fun deleteCloudTranscript(transcriptId: String) {
        viewModelScope.launch {
            val res = cloudRepo.deleteTranscript(transcriptId)
            notify(if (res.isSuccess) "Deleted transcript" else "Failed to delete transcript")
        }
    }

    // --------------------------------------------------------- Voice Embedding Lab

    fun startEmbeddingRecording() {
        if (micOwner != MicOwner.NONE && micOwner != MicOwner.EMBEDDING && micRecorder.isRecording.value) {
            notify("Stop the active recording first.")
            return
        }
        player.stop()
        ttsEngine.stopSpeaking()
        micOwner = MicOwner.EMBEDDING
        val started = micRecorder.startRecording()
        if (!started) {
            micOwner = MicOwner.NONE
            _embeddingState.update {
                it.copy(errorMessage = "Unable to access microphone. Check audio permissions and try again.")
            }
        } else {
            _embeddingState.update {
                it.copy(
                    errorMessage = null,
                    recordingElapsedMs = 0L,
                    recordingAmplitude = 0f,
                    recordingTelemetry = AudioTelemetryFrame.SILENT,
                    recordingSnrDb = 0f,
                    recordingTimeline = emptyList(),
                )
            }
        }
    }

    fun discardEmbeddingRecording() {
        viewModelScope.launch {
            if (micOwner == MicOwner.EMBEDDING) {
                micRecorder.discardRecording()
                micOwner = MicOwner.NONE
            }
            _embeddingState.update {
                it.copy(
                    isRecording = false,
                    recordingAmplitude = 0f,
                    recordingElapsedMs = 0L,
                    recordingTelemetry = AudioTelemetryFrame.SILENT,
                    recordingSnrDb = 0f,
                    recordingTimeline = emptyList(),
                    errorMessage = null,
                )
            }
        }
    }

    fun stopEmbeddingRecordingAndAnalyze() {
        viewModelScope.launch {
            val elapsedMs = _embeddingState.value.recordingElapsedMs
            val wavFile = micRecorder.stopRecording()
            micOwner = MicOwner.NONE
            _embeddingState.update {
                it.copy(
                    isRecording = false,
                    recordingAmplitude = 0f,
                    recordingTelemetry = AudioTelemetryFrame.SILENT,
                    recordingSnrDb = 0f,
                    recordingTimeline = emptyList(),
                )
            }
            if (wavFile == null || !wavFile.exists()) {
                _embeddingState.update {
                    it.copy(errorMessage = "Recording was too short. Speak for at least 2 seconds.")
                }
                return@launch
            }
            analyzeSampleFile(
                file = wavFile,
                label = "Voice Sample (${TextAnalyzer.formatShortDuration(elapsedMs)})",
            )
        }
    }

    fun importEmbeddingSampleUri(uri: Uri) {
        viewModelScope.launch {
            _embeddingState.update { it.copy(isAnalyzing = true, errorMessage = null) }
            try {
                val (wavFile, displayName) = withContext(Dispatchers.IO) {
                    val name = queryDisplayName(uri)?.substringBeforeLast('.')?.take(36).orEmpty()
                        .ifBlank { "Imported Voice" }
                    val pcm = AudioDecoder.decodeUriToPcm(appContext, uri)
                    if (pcm.samples.isEmpty()) {
                        throw IllegalStateException("Could not decode the selected audio file.")
                    }
                    val outDir = File(appContext.filesDir, "voice_samples").apply { mkdirs() }
                    val outFile = File(outDir, "sample_${System.currentTimeMillis()}.wav")
                    WavAudioProcessor.writeWav(outFile, pcm)
                    outFile to name
                }
                analyzeSampleFile(wavFile, displayName)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _embeddingState.update {
                    it.copy(isAnalyzing = false, errorMessage = e.localizedMessage ?: "Failed to import audio sample.")
                }
            }
        }
    }

    private suspend fun analyzeSampleFile(file: File, label: String) {
        _embeddingState.update { it.copy(isAnalyzing = true, errorMessage = null) }
        try {
            val profile = withContext(Dispatchers.IO) {
                val pcm = WavAudioProcessor.readWav(file)
                if (pcm.samples.isEmpty()) {
                    throw IllegalStateException("Audio sample contains no readable PCM frames.")
                }
                val id = "emb_${UUID.randomUUID().toString().take(8)}"
                VoiceSampleAnalyzer.analyzePcm(
                    pcm = pcm,
                    samplePath = file.absolutePath,
                    label = label,
                    id = id,
                )
            }
            _embeddingState.update {
                it.copy(
                    isAnalyzing = false,
                    currentProfile = profile,
                    errorMessage = null,
                )
            }
            notify("Extracted voice embedding EMB-${profile.embeddingHash.take(6)}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _embeddingState.update {
                it.copy(
                    isAnalyzing = false,
                    errorMessage = e.localizedMessage ?: "Failed to analyze voice sample.",
                )
            }
        }
    }

    fun analyzeCurrentEmbeddingWithAi() {
        val current = _embeddingState.value.currentProfile ?: return
        if (_embeddingState.value.isAiAnalyzing) return
        val file = File(current.samplePath)
        if (!file.exists()) {
            _embeddingState.update { it.copy(errorMessage = "Audio sample file is missing on device.") }
            return
        }
        viewModelScope.launch {
            _embeddingState.update { it.copy(isAiAnalyzing = true, errorMessage = null) }
            try {
                val bytes = withContext(Dispatchers.IO) { file.readBytes() }
                val (insight, usedModel) = aiService.analyzeVoiceSample(bytes, "audio/wav")
                val updated = current.copy(aiInsight = insight)
                _embeddingState.update {
                    it.copy(isAiAnalyzing = false, currentProfile = updated)
                }
                // Update persisted copy if already saved
                val savedList = _savedVoiceEmbeddings.value
                if (savedList.any { it.id == updated.id }) {
                    persistSavedEmbeddings(savedList.map { if (it.id == updated.id) updated else it })
                }
                notify("AI vocal analysis ready ($usedModel)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _embeddingState.update {
                    it.copy(
                        isAiAnalyzing = false,
                        errorMessage = e.localizedMessage ?: "AI voice analysis failed.",
                    )
                }
            }
        }
    }

    fun saveCurrentEmbeddingProfile(label: String) {
        val current = _embeddingState.value.currentProfile ?: return
        val cleanLabel = label.trim().ifBlank { current.label }
        val toSave = current.copy(label = cleanLabel, createdAtMs = System.currentTimeMillis())
        val updated = listOf(toSave) + _savedVoiceEmbeddings.value.filterNot { it.id == toSave.id }
        persistSavedEmbeddings(updated)
        _embeddingState.update { it.copy(currentProfile = toSave) }
        viewModelScope.launch {
            val singleJson = VoiceSampleAnalyzer.serializeProfiles(listOf(toSave))
                .removePrefix("[")
                .removeSuffix("]")
            val res = cloudRepo.upsertEmbedding(
                embeddingId = toSave.id,
                label = toSave.label,
                embeddingHash = toSave.embeddingHash,
                qualityScore = toSave.qualityScore,
                profileJson = singleJson,
            )
            if (res.isSuccess) knownCloudEmbeddingIds.add(toSave.id)
        }
        notify("Saved \"$cleanLabel\" to Voice Lab")
    }

    fun selectSavedEmbedding(profile: VoiceEmbeddingProfile) {
        _embeddingState.update { it.copy(currentProfile = profile, errorMessage = null) }
        if (File(profile.samplePath).exists()) {
            player.playFile(profile.samplePath, label = profile.label)
        }
    }

    fun toggleCompareEmbedding(profileId: String) {
        _embeddingState.update {
            it.copy(compareEmbeddingId = if (it.compareEmbeddingId == profileId) null else profileId)
        }
    }

    fun deleteSavedEmbedding(profileId: String) {
        val target = _savedVoiceEmbeddings.value.firstOrNull { it.id == profileId }
        val updated = _savedVoiceEmbeddings.value.filterNot { it.id == profileId }
        persistSavedEmbeddings(updated)
        if (_embeddingState.value.compareEmbeddingId == profileId) {
            _embeddingState.update { it.copy(compareEmbeddingId = null) }
        }
        if (target != null && target.samplePath.contains("voice_samples")) {
            runCatching { File(target.samplePath).delete() }
        }
        viewModelScope.launch {
            knownCloudEmbeddingIds.remove(profileId)
            cloudRepo.deleteEmbedding(profileId)
        }
        notify("Deleted saved voice embedding")
    }

    fun renameSavedEmbedding(profileId: String, newLabel: String) {
        val clean = newLabel.trim()
        if (clean.isEmpty()) return
        val existing = _savedVoiceEmbeddings.value.firstOrNull { it.id == profileId } ?: return
        val renamed = existing.copy(label = clean)
        val updated = _savedVoiceEmbeddings.value.map { if (it.id == profileId) renamed else it }
        persistSavedEmbeddings(updated)
        if (_embeddingState.value.currentProfile?.id == profileId) {
            _embeddingState.update { it.copy(currentProfile = renamed) }
        }
        if (Firebase.auth.currentUser != null) {
            viewModelScope.launch {
                val singleJson = VoiceSampleAnalyzer.serializeProfiles(listOf(renamed))
                    .removePrefix("[")
                    .removeSuffix("]")
                runCatching {
                    cloudRepo.upsertEmbedding(
                        embeddingId = renamed.id,
                        label = renamed.label,
                        embeddingHash = renamed.embeddingHash,
                        qualityScore = renamed.qualityScore,
                        profileJson = singleJson,
                    )
                }
            }
        }
        notify("Renamed embedding to \"$clean\"")
    }

    fun exportSavedEmbeddingsJson(
        profiles: List<VoiceEmbeddingProfile>,
        context: Context,
        label: String = "voice_embeddings_library",
    ) {
        if (profiles.isEmpty()) {
            notify("No saved voice embeddings to export.")
            return
        }
        val json = VoiceSampleAnalyzer.serializeProfiles(profiles)
        val slug = label.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "voice_embeddings" }
        ShareUtils.shareSubtitleFile(
            context = context,
            content = json,
            fileName = "${slug}.json",
            mimeType = "application/json",
        )
        notify("Exported ${profiles.size} voice embedding(s) as JSON")
    }

    fun importSavedEmbeddingsFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: throw IllegalStateException("Could not open selected JSON file.")
                }
                val imported = VoiceSampleAnalyzer.deserializeProfiles(raw).map { p ->
                    val safeId = p.id.ifBlank { "emb_${java.util.UUID.randomUUID().toString().take(8)}" }
                    p.copy(id = safeId, label = p.label.ifBlank { "Imported Voice" })
                }
                if (imported.isEmpty()) {
                    notify("No valid voice embeddings found in that JSON file.")
                    return@launch
                }
                val existingIds = _savedVoiceEmbeddings.value.map { it.id }.toMutableSet()
                var addedCount = 0
                var updatedCount = 0
                val mergedMap = _savedVoiceEmbeddings.value.associateBy { it.id }.toMutableMap()
                imported.forEach { profile ->
                    if (profile.id in existingIds) {
                        updatedCount++
                    } else {
                        addedCount++
                        existingIds.add(profile.id)
                    }
                    mergedMap[profile.id] = profile
                }
                val updatedList = mergedMap.values.sortedByDescending { it.createdAtMs }
                persistSavedEmbeddings(updatedList)
                if (Firebase.auth.currentUser != null) {
                    imported.forEach { profile ->
                        launch {
                            val singleJson = VoiceSampleAnalyzer.serializeProfiles(listOf(profile))
                                .removePrefix("[")
                                .removeSuffix("]")
                            runCatching {
                                val res = cloudRepo.upsertEmbedding(
                                    embeddingId = profile.id,
                                    label = profile.label,
                                    embeddingHash = profile.embeddingHash,
                                    qualityScore = profile.qualityScore,
                                    profileJson = singleJson,
                                )
                                if (res.isSuccess) knownCloudEmbeddingIds.add(profile.id)
                            }
                        }
                    }
                }
                notify("Imported embeddings: $addedCount added, $updatedCount updated")
            } catch (e: Exception) {
                notify(e.message ?: "Failed to import voice embeddings JSON.")
            }
        }
    }

    fun applyEmbeddingToStudio(profile: VoiceEmbeddingProfile, useAiTuning: Boolean) {
        val ai = profile.aiInsight
        val targetRate = if (useAiTuning && ai != null) ai.recommendedRatePercent else profile.recommendedRatePercent
        val targetPitch = if (useAiTuning && ai != null) ai.recommendedPitchPercent else profile.recommendedPitchPercent
        val bestMatch = VoiceSampleAnalyzer.matchNeuralProfiles(profile, topCount = 1).firstOrNull()?.profile
        val resolvedVoice = bestMatch?.let { ttsEngine.resolveVoiceId(it.localeTag, it.gender) }
            ?: _singleState.value.selectedVoiceId.ifBlank { ttsEngine.resolveVoiceId("en-US") }

        _activeProfileId.value = bestMatch?.id
        _singleState.update {
            it.copy(
                activePresetId = null,
                selectedVoiceId = resolvedVoice,
                ratePercent = targetRate.coerceIn(-50, 100),
                pitchPercent = targetPitch.coerceIn(-50, 50),
            )
        }
        _selectedTab.value = StudioTab.STUDIO
        notify(
            if (useAiTuning && ai != null) {
                "Applied AI tuning (${profile.label}) to Studio"
            } else {
                "Applied embedding tuning (${profile.label}) to Studio"
            },
        )
    }

    private fun persistSavedEmbeddings(list: List<VoiceEmbeddingProfile>) {
        _savedVoiceEmbeddings.value = list
        favoritesPrefs.edit {
            putString("voice_embeddings_json", VoiceSampleAnalyzer.serializeProfiles(list))
        }
    }

    // --------------------------------------------------------- Voice Cloning Studio

    fun updateCloneModelName(name: String) {
        _cloningState.update { it.copy(modelName = name.take(48)) }
    }

    fun selectCloneBaseVoice(voiceId: String) {
        _cloningState.update { it.copy(baseVoiceId = voiceId) }
    }

    fun updateCloneHyperparams(hyperparams: CloneTrainingHyperparams) {
        _cloningState.update { it.copy(hyperparams = hyperparams) }
    }

    fun updateCloneTestText(text: String) {
        _cloningState.update { it.copy(testText = text.take(420)) }
    }

    fun startCloneRecording() {
        if ((micOwner == MicOwner.TRANSCRIBE || micOwner == MicOwner.EMBEDDING) && micRecorder.isRecording.value) {
            notify("Stop the active recording first.")
            return
        }
        player.stop()
        ttsEngine.stopSpeaking()
        micOwner = MicOwner.CLONING
        val started = micRecorder.startRecording()
        if (!started) {
            micOwner = MicOwner.NONE
            _cloningState.update {
                it.copy(errorMessage = "Unable to access microphone. Check audio permissions and try again.")
            }
        } else {
            _cloningState.update {
                it.copy(
                    errorMessage = null,
                    recordingElapsedMs = 0L,
                    recordingAmplitude = 0f,
                    recordingTelemetry = AudioTelemetryFrame.SILENT,
                    recordingSnrDb = 0f,
                    recordingTimeline = emptyList(),
                )
            }
        }
    }

    fun discardCloneRecording() {
        viewModelScope.launch {
            micRecorder.discardRecording()
            micOwner = MicOwner.NONE
            _cloningState.update {
                it.copy(
                    isRecording = false,
                    recordingAmplitude = 0f,
                    recordingElapsedMs = 0L,
                    recordingTelemetry = AudioTelemetryFrame.SILENT,
                    recordingSnrDb = 0f,
                    recordingTimeline = emptyList(),
                    errorMessage = null,
                )
            }
            notify("Discarded take")
        }
    }

    fun stopCloneRecordingAndAddClip() {
        stopCloneRecordingAndAddWizardClip(customLabel = null, replaceClipId = null)
    }

    fun stopCloneRecordingAndAddWizardClip(
        customLabel: String?,
        replaceClipId: String? = null,
    ) {
        viewModelScope.launch {
            val elapsedMs = _cloningState.value.recordingElapsedMs
            val wavFile = micRecorder.stopRecording()
            micOwner = MicOwner.NONE
            _cloningState.update {
                it.copy(
                    isRecording = false,
                    recordingAmplitude = 0f,
                    recordingTelemetry = AudioTelemetryFrame.SILENT,
                )
            }
            if (wavFile == null || !wavFile.exists()) {
                _cloningState.update {
                    it.copy(errorMessage = "Recording was too short. Speak for at least 2 seconds.")
                }
                return@launch
            }
            val clipNum = _cloningState.value.clips.size + 1
            val finalLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() }
                ?: "Take $clipNum (${TextAnalyzer.formatShortDuration(elapsedMs)})"
            analyzeAndAddCloneClip(
                file = wavFile,
                label = finalLabel,
                replaceClipId = replaceClipId,
            )
        }
    }

    fun importCloneClipUri(uri: Uri) {
        viewModelScope.launch {
            _cloningState.update { it.copy(isAnalyzingClip = true, errorMessage = null) }
            try {
                val (wavFile, displayName) = withContext(Dispatchers.IO) {
                    val name = queryDisplayName(uri)?.substringBeforeLast('.')?.take(32).orEmpty()
                        .ifBlank { "Imported Take ${_cloningState.value.clips.size + 1}" }
                    val pcm = AudioDecoder.decodeUriToPcm(appContext, uri)
                    if (pcm.samples.isEmpty()) {
                        throw IllegalStateException("Could not decode the selected audio file.")
                    }
                    val outDir = File(appContext.filesDir, "clone_samples").apply { mkdirs() }
                    val outFile = File(outDir, "clone_${System.currentTimeMillis()}.wav")
                    WavAudioProcessor.writeWav(outFile, pcm)
                    outFile to name
                }
                analyzeAndAddCloneClip(wavFile, displayName)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _cloningState.update {
                    it.copy(
                        isAnalyzingClip = false,
                        errorMessage = e.localizedMessage ?: "Failed to import reference clip.",
                    )
                }
            }
        }
    }

    private suspend fun analyzeAndAddCloneClip(
        file: File,
        label: String,
        replaceClipId: String? = null,
    ) {
        _cloningState.update { it.copy(isAnalyzingClip = true, errorMessage = null) }
        try {
            val clip = withContext(Dispatchers.IO) {
                val pcm = WavAudioProcessor.readWav(file)
                if (pcm.samples.isEmpty()) {
                    throw IllegalStateException("Audio clip contains no readable PCM frames.")
                }
                val profile = VoiceSampleAnalyzer.analyzePcm(
                    pcm = pcm,
                    samplePath = file.absolutePath,
                    label = label,
                    id = "clip_${UUID.randomUUID().toString().take(8)}",
                )
                VoiceCloningEngine.clipFromEmbedding(profile)
            }
            val replacedTarget = if (replaceClipId != null) {
                _cloningState.value.clips.firstOrNull { it.id == replaceClipId }
            } else null
            _cloningState.update { state ->
                val updatedClips = if (replaceClipId != null && state.clips.any { it.id == replaceClipId }) {
                    state.clips.map { if (it.id == replaceClipId) clip else it }
                } else {
                    (state.clips + clip).take(8)
                }
                state.copy(
                    isAnalyzingClip = false,
                    clips = updatedClips,
                    lastAddedClipId = clip.id,
                    errorMessage = null,
                )
            }
            if (replacedTarget != null && replacedTarget.samplePath != file.absolutePath && replacedTarget.samplePath.contains("clone_samples")) {
                runCatching { File(replacedTarget.samplePath).delete() }
            }
            notify(
                if (replacedTarget != null) "Replaced \"$label\" (quality ${clip.qualityScore}%)"
                else "Added \"$label\" (quality ${clip.qualityScore}%)",
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _cloningState.update {
                it.copy(
                    isAnalyzingClip = false,
                    errorMessage = e.localizedMessage ?: "Failed to analyze reference clip.",
                )
            }
        }
    }

    fun removeCloneClip(clipId: String) {
        val target = _cloningState.value.clips.firstOrNull { it.id == clipId }
        _cloningState.update { it.copy(clips = it.clips.filterNot { c -> c.id == clipId }) }
        if (target != null && target.samplePath.contains("clone_samples")) {
            runCatching { File(target.samplePath).delete() }
        }
    }

    fun analyzeCloneWithAi() {
        val state = _cloningState.value
        if (state.isAiAnalyzing || state.clips.isEmpty()) return
        val bestClip = state.clips
            .filter { File(it.samplePath).exists() }
            .maxByOrNull { it.qualityScore }
        if (bestClip == null) {
            _cloningState.update { it.copy(errorMessage = "Record or import at least one playable reference clip.") }
            return
        }
        viewModelScope.launch {
            _cloningState.update { it.copy(isAiAnalyzing = true, errorMessage = null) }
            try {
                val bytes = withContext(Dispatchers.IO) { File(bestClip.samplePath).readBytes() }
                val avgPitch = state.clips.map { it.pitchMeanHz }.filter { it > 0f }.average()
                    .takeIf { !it.isNaN() }?.toFloat() ?: 165f
                val consistency = VoiceCloningEngine.computeDatasetConsistency(state.clips)
                val analysis = aiService.analyzeVoiceCloneSamples(
                    modelName = state.modelName.ifBlank { "Custom Speaker" },
                    sampleCount = state.clips.size,
                    totalDurationMs = state.clips.sumOf { it.durationMs },
                    consistencyPercent = consistency,
                    avgPitchHz = avgPitch,
                    audioBytes = bytes,
                    mimeType = "audio/wav",
                )
                _cloningState.update {
                    it.copy(
                        isAiAnalyzing = false,
                        aiAnalysis = analysis,
                        hyperparams = it.hyperparams.copy(
                            warmthPercent = analysis.suggestedWarmth.coerceIn(-100, 100),
                            breathinessPercent = analysis.suggestedBreathiness.coerceIn(0, 100),
                        ),
                    )
                }
                notify("AI persona & coaching analysis ready (${analysis.modelId})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _cloningState.update {
                    it.copy(
                        isAiAnalyzing = false,
                        errorMessage = e.localizedMessage ?: "AI sample analysis failed.",
                    )
                }
            }
        }
    }

    fun trainSpeakerModel() {
        val state = _cloningState.value
        if (state.isTraining) return
        if (state.clips.isEmpty()) {
            _cloningState.update { it.copy(errorMessage = "Add at least one reference voice clip before training.") }
            return
        }
        viewModelScope.launch {
            val steps = state.hyperparams.clampedSteps
            _cloningState.update {
                it.copy(
                    isTraining = true,
                    currentEpoch = 0,
                    totalEpochs = steps,
                    liveEpochLosses = emptyList(),
                    liveSimilarityPercent = 0,
                    trainingStatus = "Preparing target speaker embedding…",
                    errorMessage = null,
                )
            }
            try {
                val baseVoice = state.baseVoiceId.ifBlank {
                    _singleState.value.selectedVoiceId.ifBlank { ttsEngine.resolveVoiceId("en-US") }
                }
                val model = VoiceCloningEngine.trainSpeakerModel(
                    existingId = state.editingModelId,
                    existingVersion = state.editingVersion,
                    name = state.modelName.trim().ifBlank { "Custom Speaker" },
                    description = state.aiAnalysis?.voicePersona
                        ?.take(140)
                        ?: "${state.clips.size}-shot adapted speaker model",
                    clips = state.clips,
                    baseVoiceId = baseVoice,
                    baseProfileId = null,
                    hyperparams = state.hyperparams,
                    aiAnalysis = state.aiAnalysis,
                    existingCreatedAtMs = _savedSpeakerModels.value
                        .firstOrNull { it.id == state.editingModelId }
                        ?.createdAtMs,
                    onEpoch = { update ->
                        _cloningState.update {
                            it.copy(
                                currentEpoch = update.epoch,
                                totalEpochs = update.totalEpochs,
                                liveEpochLosses = (it.liveEpochLosses + update.loss).takeLast(48),
                                liveSimilarityPercent = update.similarityPercent,
                                trainingStatus = "${update.statusText} · Loss ${"%.3f".format(update.loss)} · ${update.similarityPercent}%",
                            )
                        }
                    },
                )
                _cloningState.update {
                    it.copy(
                        isTraining = false,
                        baseVoiceId = baseVoice,
                        trainedModel = model,
                        editingModelId = model.id,
                        editingVersion = model.version,
                        liveEpochLosses = model.convergenceLosses,
                        liveSimilarityPercent = model.similarityScore,
                        trainingStatus = "Converged · ${model.similarityScore}% similarity (v${model.version})",
                    )
                }
                notify("Trained \"${model.name}\" v${model.version} (${model.similarityScore}% similarity)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _cloningState.update {
                    it.copy(
                        isTraining = false,
                        trainingStatus = "",
                        errorMessage = e.localizedMessage ?: "Speaker adaptation training failed.",
                    )
                }
            }
        }
    }

    fun synthesizeClonePreview() {
        val state = _cloningState.value
        val model = state.trainedModel ?: return
        val text = state.testText.trim()
        if (text.isEmpty()) {
            _cloningState.update { it.copy(errorMessage = "Enter a preview sentence first.") }
            return
        }
        if (state.isSynthesizingPreview) return
        viewModelScope.launch {
            _cloningState.update { it.copy(isSynthesizingPreview = true, errorMessage = null) }
            try {
                val baseVoice = model.baseVoiceId.ifBlank { ttsEngine.resolveVoiceId("en-US") }
                val baseResult = ttsEngine.synthesizeSingle(
                    text = text,
                    voiceId = baseVoice,
                    ratePercent = model.matchedRatePercent,
                    pitchPercent = model.matchedPitchPercent,
                    volumePercent = 0,
                    filePrefix = "clone_preview",
                )
                val finalResult = withContext(Dispatchers.IO) {
                    val wavFile = File(baseResult.audioPath)
                    if (!wavFile.exists()) return@withContext baseResult
                    val rawPcm = WavAudioProcessor.readWav(wavFile)
                    val adaptedPcm = VoiceCloningEngine.applyClonedModelDsp(rawPcm, model)
                    WavAudioProcessor.writeWav(wavFile, adaptedPcm)
                    val peaks = WavAudioProcessor.extractWaveformPeaks(adaptedPcm, 56)
                    val stats = WavAudioProcessor.computeStats(adaptedPcm, clipCount = 1)
                    baseResult.copy(
                        voiceLabel = "${model.name} (v${model.version})",
                        mode = "Cloned Preview",
                        waveformPeaks = peaks,
                        mixStats = stats,
                    )
                }
                _cloningState.update {
                    it.copy(isSynthesizingPreview = false, previewResult = finalResult)
                }
                player.playFile(finalResult.audioPath, label = "${model.name} Preview")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _cloningState.update {
                    it.copy(
                        isSynthesizingPreview = false,
                        errorMessage = e.localizedMessage ?: "Preview synthesis failed.",
                    )
                }
            }
        }
    }

    fun saveTrainedSpeakerModel() {
        val model = _cloningState.value.trainedModel ?: return
        val cleanName = _cloningState.value.modelName.trim().ifBlank { model.name }
        val toSave = model.copy(name = cleanName, updatedAtMs = System.currentTimeMillis())
        val updated = listOf(toSave) + _savedSpeakerModels.value.filterNot { it.id == toSave.id }
        persistSavedSpeakerModels(updated)
        _cloningState.update {
            it.copy(trainedModel = toSave, editingModelId = toSave.id, editingVersion = toSave.version)
        }
        viewModelScope.launch {
            val res = cloudRepo.upsertSpeakerModel(
                modelId = toSave.id,
                name = toSave.name,
                similarityScore = toSave.similarityScore,
                sampleCount = toSave.sampleCount,
                version = toSave.version,
                modelJson = VoiceCloningEngine.serializeSingleModel(toSave),
            )
            if (res.isSuccess) knownCloudSpeakerModelIds.add(toSave.id)
        }
        notify("Saved speaker model \"${toSave.name}\" v${toSave.version}")
    }

    fun deploySpeakerModelAsPreset(model: ClonedSpeakerModel) {
        val voice = voices.value.firstOrNull { it.id == model.baseVoiceId }
        viewModelScope.launch {
            val saved = repository.saveCustomPreset(
                name = model.name,
                description = "Clone v${model.version} · ${model.similarityScore}% match",
                voiceId = model.baseVoiceId,
                locale = voice?.localeTag ?: "en-US",
                ratePercent = model.matchedRatePercent.coerceIn(-50, 100),
                pitchPercent = model.matchedPitchPercent.coerceIn(-50, 50),
                volumePercent = 0,
            )
            launch {
                val res = cloudRepo.upsertPreset(
                    presetId = saved.id,
                    name = saved.name,
                    description = saved.description,
                    voiceId = saved.voiceId,
                    preferredLocale = saved.preferredLocale,
                    ratePercent = saved.ratePercent,
                    pitchPercent = saved.pitchPercent,
                    volumePercent = saved.volumePercent,
                )
                if (res.isSuccess) knownCloudPresetIds.add(saved.id)
            }
            notify("Deployed \"${model.name}\" as a Studio preset")
        }
    }

    fun loadSavedSpeakerModel(model: ClonedSpeakerModel) {
        _cloningState.update {
            it.copy(
                modelName = model.name,
                baseVoiceId = model.baseVoiceId,
                hyperparams = model.hyperparams,
                aiAnalysis = model.aiAnalysis,
                trainedModel = model,
                editingModelId = model.id,
                editingVersion = model.version,
                trainingStatus = "Loaded v${model.version} · ${model.similarityScore}% match",
                errorMessage = null,
            )
        }
        notify("Loaded \"${model.name}\" v${model.version} for audition or fine-tuning")
    }

    fun deleteSavedSpeakerModel(modelId: String) {
        val updated = _savedSpeakerModels.value.filterNot { it.id == modelId }
        persistSavedSpeakerModels(updated)
        if (_cloningState.value.editingModelId == modelId) {
            _cloningState.update { it.copy(editingModelId = null, editingVersion = 1) }
        }
        viewModelScope.launch {
            knownCloudSpeakerModelIds.remove(modelId)
            cloudRepo.deleteSpeakerModel(modelId)
        }
        notify("Deleted speaker model")
    }

    fun resetCloneDraft() {
        _cloningState.value = VoiceCloningUiState(
            baseVoiceId = _singleState.value.selectedVoiceId,
        )
        notify("Started a new speaker cloning draft")
    }

    private fun persistSavedSpeakerModels(list: List<ClonedSpeakerModel>) {
        _savedSpeakerModels.value = list
        favoritesPrefs.edit {
            putString("cloned_speaker_models_json", VoiceCloningEngine.serializeModels(list))
        }
    }

    fun exportClonedModelsJson(models: List<ClonedSpeakerModel>, context: Context, label: String = "cloned_voice_models") {
        if (models.isEmpty()) {
            notify("No custom speaker models to export.")
            return
        }
        val json = VoiceCloningEngine.serializeModels(models)
        val safeSlug = label.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "voice_models" }
        ShareUtils.shareSubtitleFile(
            context = context,
            content = json,
            fileName = "${safeSlug}.json",
            mimeType = "application/json",
        )
        notify("Exported ${models.size} speaker model(s) as JSON")
    }

    fun importClonedModelsFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: throw IllegalStateException("Could not open selected JSON file.")
                }
                val imported = VoiceCloningEngine.deserializeModels(raw)
                if (imported.isEmpty()) {
                    notify("No valid speaker models found in that JSON file.")
                    return@launch
                }
                val existingIds = _savedSpeakerModels.value.map { it.id }.toMutableSet()
                var addedCount = 0
                var updatedCount = 0
                val mergedMap = _savedSpeakerModels.value.associateBy { it.id }.toMutableMap()
                imported.forEach { model ->
                    if (model.id in existingIds) {
                        updatedCount++
                    } else {
                        addedCount++
                        existingIds.add(model.id)
                    }
                    mergedMap[model.id] = model
                }
                val updatedList = mergedMap.values.sortedByDescending { it.updatedAtMs }
                persistSavedSpeakerModels(updatedList)
                if (Firebase.auth.currentUser != null) {
                    updatedList.filter { m -> imported.any { it.id == m.id } }.forEach { model ->
                        launch {
                            runCatching {
                                val res = cloudRepo.upsertSpeakerModel(
                                    modelId = model.id,
                                    name = model.name,
                                    similarityScore = model.similarityScore,
                                    sampleCount = model.sampleCount,
                                    version = model.version,
                                    modelJson = VoiceCloningEngine.serializeSingleModel(model),
                                )
                                if (res.isSuccess) knownCloudSpeakerModelIds.add(model.id)
                            }
                        }
                    }
                }
                notify("Imported $addedCount new, $updatedCount updated speaker model(s)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Import failed: ${e.localizedMessage ?: "Invalid JSON"}")
            }
        }
    }

    // --------------------------------------------------------- Global Pronunciation Dictionary

    private fun mergedPronunciationRules(projectRules: List<PronunciationRule>): List<PronunciationRule> =
        GlobalPronunciationStore.mergeRules(_globalPronunciationRules.value, projectRules)

    fun addGlobalPronunciationRule(word: String, spoken: String, locale: String) {
        val cleanWord = word.trim()
        val cleanSpoken = spoken.trim()
        if (cleanWord.isEmpty() || cleanSpoken.isEmpty()) return
        val newRule = PronunciationRule(
            id = "global_${java.util.UUID.randomUUID().toString().take(8)}",
            word = cleanWord,
            spoken = cleanSpoken,
            locale = locale.trim(),
        )
        val updated = listOf(newRule) + _globalPronunciationRules.value.filterNot {
            it.word.equals(cleanWord, ignoreCase = true) && it.locale.equals(locale.trim(), ignoreCase = true)
        }
        persistGlobalPronunciationRules(updated)
        notify("Added rule: $cleanWord → $cleanSpoken")
    }

    fun deleteGlobalPronunciationRule(ruleId: String) {
        val updated = _globalPronunciationRules.value.filterNot { it.id == ruleId }
        persistGlobalPronunciationRules(updated)
    }

    fun addStarterGlobalPronunciationRules() {
        val before = _globalPronunciationRules.value.size
        val updated = GlobalPronunciationStore.mergeStarterPresets(_globalPronunciationRules.value)
        persistGlobalPronunciationRules(updated)
        val added = updated.size - before
        notify(if (added > 0) "Added $added EN & Bengali starter rules" else "Starter presets are already loaded")
    }

    fun addBanglaPronunciationPack() {
        val (updated, added) = GlobalPronunciationStore.mergeBanglaPack(_globalPronunciationRules.value)
        persistGlobalPronunciationRules(updated)
        notify(if (added > 0) "Added $added Bangla pronunciation rules" else "Bangla Pack is already loaded")
    }

    fun updateGlobalPronunciationRule(ruleId: String, word: String, spoken: String, locale: String) {
        val cleanWord = word.trim()
        val cleanSpoken = spoken.trim()
        if (cleanWord.isEmpty() || cleanSpoken.isEmpty()) return
        val cleanLocale = locale.trim()
        val updated = _globalPronunciationRules.value.map { rule ->
            if (rule.id == ruleId) {
                rule.copy(word = cleanWord, spoken = cleanSpoken, locale = cleanLocale)
            } else {
                rule
            }
        }
        persistGlobalPronunciationRules(updated)
        notify("Updated rule: $cleanWord → $cleanSpoken")
    }

    fun importGlobalPronunciationRulesJson(rawJson: String) {
        val parsed = GlobalPronunciationStore.deserialize(rawJson)
        if (parsed.isEmpty()) {
            notify("No valid pronunciation rules found in JSON.")
            return
        }
        val (merged, added, updated) = GlobalPronunciationStore.mergeImportedRules(_globalPronunciationRules.value, parsed)
        persistGlobalPronunciationRules(merged)
        notify("Dictionary imported: $added added, $updated updated")
    }

    private fun persistGlobalPronunciationRules(rules: List<PronunciationRule>) {
        _globalPronunciationRules.value = rules
        favoritesPrefs.edit {
            putString(GlobalPronunciationStore.PREFS_KEY, GlobalPronunciationStore.serialize(rules))
        }
    }

    // --------------------------------------------------------- Exported Video Gallery

    fun refreshExportedVideos() {
        viewModelScope.launch {
            val scanned = withContext(Dispatchers.IO) {
                VideoExportScanner.scanExports(ttsEngine.exportsDir)
            }
            _exportedVideos.value = scanned
        }
    }

    fun deleteExportedVideo(item: VideoExportItem) {
        viewModelScope.launch {
            val deleted = withContext(Dispatchers.IO) {
                runCatching { item.file.delete() }.getOrDefault(false)
            }
            if (deleted) {
                _exportedVideos.value = _exportedVideos.value.filterNot { it.file.absolutePath == item.file.absolutePath }
                notify("Deleted ${item.name}")
            } else {
                refreshExportedVideos()
            }
        }
    }

    fun clearAllExportedVideos() {
        val current = _exportedVideos.value
        if (current.isEmpty()) return
        viewModelScope.launch {
            val deletedCount = withContext(Dispatchers.IO) {
                current.count { runCatching { it.file.delete() }.getOrDefault(false) }
            }
            _exportedVideos.value = emptyList()
            refreshExportedVideos()
            notify("Deleted $deletedCount exported video(s)")
        }
    }

    // --------------------------------------------------------- AI Live Voice

    fun selectLiveVoice(voiceName: String) {
        _liveState.update { it.copy(selectedVoice = voiceName) }
    }

    fun updateLiveSystemPrompt(prompt: String) {
        _liveState.update { it.copy(systemPrompt = prompt) }
    }

    fun toggleLiveTranslateMode(enabled: Boolean) {
        _liveState.update { it.copy(isTranslateMode = enabled, errorMessage = null) }
    }

    fun selectLiveSourceLanguage(language: String) {
        _liveState.update { it.copy(sourceLanguage = language) }
    }

    fun selectLiveTargetLanguage(language: String) {
        _liveState.update { it.copy(targetLanguage = language) }
    }

    fun swapLiveLanguages() {
        _liveState.update { st ->
            if (st.sourceLanguage == "Auto") st
            else st.copy(sourceLanguage = st.targetLanguage, targetLanguage = st.sourceLanguage)
        }
    }

    fun startLiveConversation() {
        val state = _liveState.value
        if (state.isConnecting || state.isActive) return
        player.stop()
        val effectiveInstruction = if (state.isTranslateMode) {
            val srcDesc = if (state.sourceLanguage == "Auto") "whatever language the speaker uses" else state.sourceLanguage
            "You are a simultaneous real-time speech-to-speech translator. Listen to $srcDesc and IMMEDIATELY speak back ONLY the accurate, natural translation in ${state.targetLanguage}. Preserve tone and emotion. Do not answer questions, chat, explain, or add preamble — only translate aloud."
        } else {
            state.systemPrompt
        }
        _liveState.update {
            it.copy(
                isConnecting = true,
                errorMessage = null,
                goAwayNotice = null,
                turns = emptyList(),
            )
        }
        liveConversationJob = viewModelScope.launch {
            try {
                val session = aiService.connectLiveVoiceSession(
                    voiceName = state.selectedVoice,
                    systemInstructionText = effectiveInstruction,
                )
                activeLiveSession = session
                _liveState.update { it.copy(isConnecting = false, isActive = true) }
                aiService.startManagedAudioConversation(
                    session = session,
                    onTranscript = { userText, modelText ->
                        if (!userText.isNullOrBlank()) {
                            appendOrMergeLiveTurn(isUser = true, delta = userText)
                        }
                        if (!modelText.isNullOrBlank()) {
                            appendOrMergeLiveTurn(isUser = false, delta = modelText)
                        }
                    },
                    onGoAway = { goAway ->
                        val left = goAway.timeLeft?.toString()
                        _liveState.update {
                            it.copy(
                                goAwayNotice = if (!left.isNullOrBlank()) {
                                    "Session closing soon ($left). Start a new turn if needed."
                                } else {
                                    "Session closing soon."
                                },
                            )
                        }
                    },
                )
            } catch (e: CancellationException) {
                _liveState.update { it.copy(isConnecting = false, isActive = false) }
                throw e
            } catch (e: Exception) {
                _liveState.update {
                    it.copy(
                        isConnecting = false,
                        isActive = false,
                        errorMessage = e.localizedMessage ?: "Unable to start live voice session.",
                    )
                }
            }
        }
    }

    private fun appendOrMergeLiveTurn(isUser: Boolean, delta: String) {
        _liveState.update { current ->
            val list = current.turns.toMutableList()
            val last = list.lastOrNull()
            if (last != null && last.isUser == isUser) {
                val merged = if (last.text.endsWith(delta)) last.text else (last.text + delta)
                list[list.lastIndex] = last.copy(text = merged)
            } else {
                list.add(
                    LiveTurn(
                        id = UUID.randomUUID().toString(),
                        speaker = if (isUser) "You" else "Gemini",
                        text = delta,
                        isUser = isUser,
                    ),
                )
            }
            current.copy(turns = list)
        }
    }

    fun stopLiveConversation() {
        val session = activeLiveSession
        activeLiveSession = null
        liveConversationJob?.cancel()
        liveConversationJob = null
        val snapshot = _liveState.value
        _liveState.update { it.copy(isConnecting = false, isActive = false, goAwayNotice = null) }
        if (snapshot.isTranslateMode && snapshot.turns.isNotEmpty()) {
            autoSaveTranslationPairs(snapshot)
        }
        if (session != null) {
            runCatching { session.stopAudioConversation() }
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    session.close()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun persistLivePhrasebook(items: List<LivePhraseEntry>) {
        val capped = items.take(30)
        _livePhrasebook.value = capped
        favoritesPrefs.edit {
            putString("live_phrasebook_json", LivePhrasebookStore.serialize(capped))
        }
    }

    private fun autoSaveTranslationPairs(snapshot: LiveVoiceUiState) {
        val turns = snapshot.turns
        val newEntries = mutableListOf<LivePhraseEntry>()
        for (i in turns.indices) {
            val t = turns[i]
            if (!t.isUser && t.text.isNotBlank()) {
                val prevUser = turns.getOrNull(i - 1)?.takeIf { it.isUser }?.text?.trim().orEmpty()
                newEntries.add(
                    LivePhraseEntry(
                        id = UUID.randomUUID().toString(),
                        sourceText = prevUser,
                        translatedText = t.text.trim(),
                        sourceLanguage = snapshot.sourceLanguage,
                        targetLanguage = snapshot.targetLanguage,
                    ),
                )
            }
        }
        if (newEntries.isNotEmpty()) {
            val existingKeys = _livePhrasebook.value.map { it.translatedText.lowercase() }.toSet()
            val fresh = newEntries.filter { it.translatedText.lowercase() !in existingKeys }
            if (fresh.isNotEmpty()) {
                persistLivePhrasebook(fresh.reversed() + _livePhrasebook.value)
            }
        }
    }

    fun saveLiveTurnToPhrasebook(turn: LiveTurn) {
        val clean = turn.text.trim()
        if (clean.isEmpty()) return
        val snapshot = _liveState.value
        val idx = snapshot.turns.indexOfFirst { it.id == turn.id }
        val prevUser = if (idx > 0) snapshot.turns[idx - 1].takeIf { it.isUser }?.text?.trim().orEmpty() else ""
        val entry = LivePhraseEntry(
            id = UUID.randomUUID().toString(),
            sourceText = prevUser,
            translatedText = clean,
            sourceLanguage = if (snapshot.isTranslateMode) snapshot.sourceLanguage else "Auto",
            targetLanguage = if (snapshot.isTranslateMode) snapshot.targetLanguage else "English",
        )
        val deduped = _livePhrasebook.value.filterNot {
            it.translatedText.equals(clean, ignoreCase = true)
        }
        persistLivePhrasebook(listOf(entry) + deduped)
        notify("Saved to Phrasebook")
    }

    fun toggleLivePhraseFavorite(id: String) {
        val updated = _livePhrasebook.value.map {
            if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it
        }
        persistLivePhrasebook(updated)
    }

    fun deleteLivePhrase(id: String) {
        persistLivePhrasebook(_livePhrasebook.value.filterNot { it.id == id })
        notify("Removed phrase")
    }

    fun saveLiveVoiceTranscript() {
        val turns = _liveState.value.turns
        if (turns.isEmpty()) {
            notify("Start a conversation first to save a transcript.")
            return
        }
        val text = turns.joinToString("\n") { "${it.speaker}: ${it.text.trim()}" }
        val title = "Live Voice (${turns.size} turns)"
        viewModelScope.launch {
            val res = cloudRepo.saveTranscript(
                transcriptId = "live_${UUID.randomUUID().toString().take(8)}",
                title = title,
                mimeType = "audio/pcm",
                transcriptText = text,
                durationMs = 0L,
                modelId = "gemini-4-live",
            )
            notify(if (res.isSuccess) "Saved live transcript to cloud" else "Failed to save live transcript")
        }
    }

    fun sendLiveVoiceToDialogue() {
        val turns = _liveState.value.turns
        if (turns.isEmpty()) {
            notify("No live conversation turns to send yet.")
            return
        }
        val script = turns.joinToString("\n") { "${it.speaker}: ${it.text.trim()}" }
        _dialogueState.update { it.copy(script = script) }
        _selectedTab.value = StudioTab.DIALOGUE
        notify("Sent live conversation to Dialogue Lab")
    }

    fun speakLiveTranslation(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        _singleState.update { it.copy(text = clean) }
        _selectedTab.value = StudioTab.STUDIO
        synthesizeSingle()
        notify("Speaking translation in Studio voice")
    }

    // --------------------------------------------------------- AI Docs & File Analyzer

    private fun persistDocsHistory(items: List<DocumentHistoryItem>) {
        val capped = items.take(12)
        _docsHistory.value = capped
        favoritesPrefs.edit {
            putString("docs_history_json", DocAnalysisEngine.serializeHistory(capped))
        }
    }

    fun analyzeDocumentUri(uri: Uri) {
        viewModelScope.launch {
            _docsState.update {
                it.copy(
                    isAnalyzing = true,
                    errorMessage = null,
                    analysis = null,
                    canConvertPodcast = false,
                    qaMessages = emptyList(),
                )
            }
            try {
                val name = queryDisplayName(uri) ?: "Document"
                val mime = appContext.contentResolver.getType(uri)
                val prepared = DocAnalysisEngine.prepareDocument(appContext, uri, name, mime)
                activePreparedDocument = prepared
                _docsState.update {
                    it.copy(
                        fileName = prepared.fileName,
                        sourceKindLabel = prepared.sourceKindLabel,
                        fileSizeBytes = prepared.fileSizeBytes,
                    )
                }
                val result = aiService.analyzeDocument(prepared)
                _docsState.update {
                    it.copy(
                        isAnalyzing = false,
                        canConvertPodcast = true,
                        analysis = result,
                    )
                }
                val newEntry = DocumentHistoryItem(
                    id = UUID.randomUUID().toString(),
                    fileName = prepared.fileName,
                    sourceKindLabel = prepared.sourceKindLabel,
                    fileSizeBytes = prepared.fileSizeBytes,
                    analysis = result,
                )
                val deduped = _docsHistory.value.filterNot {
                    it.fileName == newEntry.fileName && it.fileSizeBytes == newEntry.fileSizeBytes
                }
                persistDocsHistory(listOf(newEntry) + deduped)
                notify("Analyzed ${prepared.fileName} (${result.modelId})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "Document analysis failed", e)
                _docsState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = e.localizedMessage ?: "Could not analyze document.",
                    )
                }
            }
        }
    }

    fun loadDocsHistoryItem(item: DocumentHistoryItem) {
        activePreparedDocument = null
        _docsState.update {
            it.copy(
                fileName = item.fileName,
                sourceKindLabel = item.sourceKindLabel,
                fileSizeBytes = item.fileSizeBytes,
                isAnalyzing = false,
                isConvertingPodcast = false,
                canConvertPodcast = false,
                analysis = item.analysis,
                qaMessages = emptyList(),
                errorMessage = null,
            )
        }
        notify("Opened saved analysis: ${item.fileName}")
    }

    fun deleteDocsHistoryItem(id: String) {
        val updated = _docsHistory.value.filterNot { it.id == id }
        persistDocsHistory(updated)
        notify("Removed saved document analysis")
    }

    fun convertDocumentToPodcast(language: String = "English") {
        val doc = activePreparedDocument
        if (doc == null) {
            notify("Upload a document file first to generate a full 2-speaker podcast.")
            return
        }
        if (_docsState.value.isConvertingPodcast) return
        viewModelScope.launch {
            _docsState.update { it.copy(isConvertingPodcast = true, errorMessage = null) }
            try {
                val (script, modelId) = aiService.generatePodcastFromDocument(doc, language)
                _docsState.update { it.copy(isConvertingPodcast = false) }
                _dialogueState.update { it.copy(script = script) }
                _selectedTab.value = StudioTab.DIALOGUE
                notify("Created $language 2-speaker podcast ($modelId)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "Podcast conversion failed", e)
                _docsState.update {
                    it.copy(
                        isConvertingPodcast = false,
                        errorMessage = e.localizedMessage ?: "Could not convert document to podcast.",
                    )
                }
            }
        }
    }

    fun updateDocsQuestionInput(text: String) {
        _docsState.update { it.copy(questionInput = text.take(400)) }
    }

    fun askDocumentQuestion() {
        val doc = activePreparedDocument ?: return
        val q = _docsState.value.questionInput.trim()
        if (q.isEmpty() || _docsState.value.isAsking) return
        val userMsg = DocQaMessage(id = UUID.randomUUID().toString(), isUser = true, text = q)
        val replyId = UUID.randomUUID().toString()
        _docsState.update {
            it.copy(
                questionInput = "",
                isAsking = true,
                errorMessage = null,
                qaMessages = it.qaMessages + userMsg + DocQaMessage(replyId, isUser = false, text = "…"),
            )
        }
        viewModelScope.launch {
            try {
                val (answer, _) = aiService.askDocumentQuestionStream(doc, q) { accumulated ->
                    _docsState.update { st ->
                        st.copy(
                            qaMessages = st.qaMessages.map { msg ->
                                if (msg.id == replyId) msg.copy(text = accumulated) else msg
                            },
                        )
                    }
                }
                _docsState.update { st ->
                    st.copy(
                        isAsking = false,
                        qaMessages = st.qaMessages.map { msg ->
                            if (msg.id == replyId) msg.copy(text = answer) else msg
                        },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "Document Q&A failed", e)
                _docsState.update { st ->
                    st.copy(
                        isAsking = false,
                        qaMessages = st.qaMessages.filterNot { it.id == replyId },
                        errorMessage = e.localizedMessage ?: "Document Q&A failed.",
                    )
                }
            }
        }
    }

    // --------------------------------------------------------- AI Scene Art & MP4 Animator

    fun updateScenePrompt(prompt: String) {
        _sceneVideoState.update { it.copy(prompt = prompt.take(500)) }
    }

    fun updateSceneCaption(caption: String) {
        _sceneVideoState.update { it.copy(captionText = caption.take(180)) }
    }

    fun selectSceneAspectRatio(ratio: AudiogramAspectRatio) {
        _sceneVideoState.update { it.copy(aspectRatio = ratio) }
    }

    fun selectSceneMotionStyle(style: SceneMotionStyle) {
        _sceneVideoState.update { it.copy(motionStyle = style) }
    }

    fun updateSceneDuration(seconds: Int) {
        val maxSec = if (_sceneVideoState.value.slides.size > 1) 24 else 12
        _sceneVideoState.update { it.copy(durationSeconds = seconds.coerceIn(3, maxSec)) }
    }

    fun toggleSceneSyncedSubtitles(enabled: Boolean) {
        _sceneVideoState.update { it.copy(showSyncedSubtitles = enabled, lastVideoPath = null) }
    }

    fun toggleSceneWaveformOverlay(enabled: Boolean) {
        _sceneVideoState.update { it.copy(showWaveformOverlay = enabled, lastVideoPath = null) }
    }

    fun toggleSceneKaraokeHighlight(enabled: Boolean) {
        _sceneVideoState.update { it.copy(karaokeHighlight = enabled, lastVideoPath = null) }
    }

    fun selectSceneColorFilter(filter: SceneColorFilter) {
        _sceneVideoState.update { it.copy(colorFilter = filter, lastVideoPath = null) }
    }

    fun selectSceneVisualizerStyle(style: SceneVisualizerStyle) {
        _sceneVideoState.update { it.copy(visualizerStyle = style, lastVideoPath = null) }
    }

    fun toggleSceneSafeZoneGuide(enabled: Boolean) {
        _sceneVideoState.update { it.copy(showSafeZoneGuide = enabled) }
    }

    fun sendStudioToScenesMp4() {
        val res = _singleState.value.lastResult
        if (res == null) {
            notify("Synthesize a Studio Voice clip first.")
            return
        }
        val hintPrompt = _singleState.value.text.trim().lineSequence().firstOrNull()?.take(90).orEmpty()
        _sceneVideoState.update {
            it.copy(
                prompt = it.prompt.ifBlank { hintPrompt },
                audioSource = SceneAudioSource.STUDIO,
                audioTrackLabel = res.voiceLabel.ifBlank { "Studio Voice" },
                audioWavPath = res.audioPath,
                audioDurationMs = res.durationMs,
                subtitleCues = res.cues,
                waveformPeaks = res.waveformPeaks,
                showSyncedSubtitles = res.cues.isNotEmpty(),
                lastVideoPath = null,
            )
        }
        _aiLabMode.value = AiLabMode.SCENES
        _aiLabShowingHub.value = false
        _selectedTab.value = StudioTab.AI_LAB
        notify("Loaded Studio Voice & ${res.cues.size} synced cues into Scenes MP4")
    }

    fun sendDialogueToScenesMp4() {
        val res = _dialogueState.value.lastResult
        if (res == null) {
            notify("Render a Dialogue Master track first.")
            return
        }
        _sceneVideoState.update {
            it.copy(
                audioSource = SceneAudioSource.DIALOGUE,
                audioTrackLabel = "Dialogue Mix (${res.voiceLabel})",
                audioWavPath = res.audioPath,
                audioDurationMs = res.durationMs,
                subtitleCues = res.cues,
                waveformPeaks = res.waveformPeaks,
                showSyncedSubtitles = res.cues.isNotEmpty(),
                lastVideoPath = null,
            )
        }
        _aiLabMode.value = AiLabMode.SCENES
        _aiLabShowingHub.value = false
        _selectedTab.value = StudioTab.AI_LAB
        notify("Loaded Dialogue Mix & ${res.cues.size} synced cues into Scenes MP4")
    }

    fun sendHistoryToScenesMp4(item: HistoryEntity) {
        val wavFile = File(item.audioPath)
        if (!wavFile.exists() || wavFile.length() <= 44L) {
            notify("Audio file for this render is no longer on device.")
            return
        }
        viewModelScope.launch {
            val (cues, peaks, realDurationMs) = withContext(Dispatchers.IO) {
                val parsedCues = TextAnalyzer.parseSrt(item.srtContent)
                val (wave, dur) = runCatching {
                    val pcm = WavAudioProcessor.readWav(wavFile)
                    val p = WavAudioProcessor.extractWaveformPeaks(pcm, 64)
                    val d = (pcm.samples.size * 1000L) / pcm.sampleRate.coerceAtLeast(1)
                    p to d
                }.getOrDefault(emptyList<Float>() to item.durationMs)
                Triple(parsedCues, wave, dur.coerceAtLeast(item.durationMs))
            }
            val hintPrompt = item.textPreview.trim().lineSequence().firstOrNull()?.take(90).orEmpty()
            _sceneVideoState.update {
                it.copy(
                    prompt = it.prompt.ifBlank { hintPrompt },
                    audioSource = SceneAudioSource.IMPORTED,
                    audioTrackLabel = item.title.ifBlank { "History Audio" },
                    audioWavPath = wavFile.absolutePath,
                    audioDurationMs = realDurationMs,
                    subtitleCues = cues,
                    waveformPeaks = peaks,
                    showSyncedSubtitles = cues.isNotEmpty(),
                    lastVideoPath = null,
                    errorMessage = null,
                )
            }
            _aiLabMode.value = AiLabMode.SCENES
            _aiLabShowingHub.value = false
            _selectedTab.value = StudioTab.AI_LAB
            val cueNote = if (cues.isNotEmpty()) " & ${cues.size} synced cues" else ""
            notify("Loaded \"${item.title.take(28)}\"$cueNote into Scenes MP4")
        }
    }

    fun selectSceneSubtitleStyle(style: SceneSubtitleStyle) {
        _sceneVideoState.update { it.copy(subtitleStyle = style, lastVideoPath = null) }
    }

    fun selectSceneSubtitlePosition(position: SceneSubtitlePosition) {
        _sceneVideoState.update { it.copy(subtitlePosition = position, lastVideoPath = null) }
    }

    fun selectSceneSubtitleSize(size: SceneSubtitleSize) {
        _sceneVideoState.update { it.copy(subtitleSize = size, lastVideoPath = null) }
    }

    fun attachAiMusicBedToScene() {
        val asset = _musicState.value.lastGeneratedAsset
        if (asset == null || !asset.file.exists()) {
            notify("Generate a track in Music Lab first.")
            return
        }
        viewModelScope.launch {
            try {
                val (wavFile, _) = withContext(Dispatchers.IO) {
                    ensureSceneWavFile(asset.file, "scene_bg_music_ai.wav")
                }
                _sceneVideoState.update {
                    it.copy(
                        bgMusicWavPath = wavFile.absolutePath,
                        bgMusicLabel = _musicState.value.prompt.trim().take(24).ifBlank { "AI Music Bed" },
                        lastVideoPath = null,
                    )
                }
                notify("Attached AI Music as ducked background bed")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "Attach AI music bed failed", e)
                notify("Could not prepare AI music bed.")
            }
        }
    }

    fun importSceneBgMusicUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val label = queryDisplayName(uri)?.take(24) ?: "Music Bed"
                val (wavFile, _) = withContext(Dispatchers.IO) {
                    val tempInput = File(ttsEngine.exportsDir, "tmp_scene_bed_in_${System.currentTimeMillis()}")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        tempInput.outputStream().use { out -> input.copyTo(out) }
                    } ?: throw IllegalStateException("Could not open selected music file.")
                    try {
                        ensureSceneWavFile(tempInput, "scene_bg_music_import.wav")
                    } finally {
                        runCatching { tempInput.delete() }
                    }
                }
                _sceneVideoState.update {
                    it.copy(
                        bgMusicWavPath = wavFile.absolutePath,
                        bgMusicLabel = label,
                        lastVideoPath = null,
                    )
                }
                notify("Attached \"$label\" as ducked music bed")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "Import scene music bed failed", e)
                notify("Could not decode background music file.")
            }
        }
    }

    fun clearSceneBgMusicBed() {
        _sceneVideoState.update { it.copy(bgMusicWavPath = null, bgMusicLabel = null, lastVideoPath = null) }
    }

    fun updateSceneBgMusicGain(gainDb: Float) {
        _sceneVideoState.update { it.copy(bgMusicGainDb = gainDb.coerceIn(-24f, -2f), lastVideoPath = null) }
    }

    fun updateSceneBgMusicDuckDepth(duckDepthDb: Float) {
        _sceneVideoState.update { it.copy(bgMusicDuckDepthDb = duckDepthDb.coerceIn(-24f, -4f), lastVideoPath = null) }
    }

    fun sendDocSummaryToScenesMp4(title: String, summary: String) {
        val cleanTitle = title.trim().ifBlank { "Document Summary" }
        val cleanSummary = summary.trim()
        _sceneVideoState.update {
            it.copy(
                prompt = "Editorial minimalist visual illustration representing: $cleanTitle".take(180),
                captionText = cleanSummary.take(110),
                lastVideoPath = null,
                errorMessage = null,
            )
        }
        _aiLabMode.value = AiLabMode.SCENES
        _aiLabShowingHub.value = false
        _selectedTab.value = StudioTab.AI_LAB
        notify("Sent summary to Scenes MP4")
    }

    fun sendMusicToScenesMp4() {
        val asset = _musicState.value.lastGeneratedAsset
        if (asset == null || !asset.file.exists()) {
            notify("Generate a track in Music Lab first.")
            return
        }
        viewModelScope.launch {
            try {
                val (wavFile, durationMs) = withContext(Dispatchers.IO) {
                    ensureSceneWavFile(asset.file, "scene_music_sync.wav")
                }
                val promptHint = _musicState.value.prompt.trim().take(160)
                _sceneVideoState.update {
                    it.copy(
                        prompt = it.prompt.ifBlank { promptHint },
                        audioSource = SceneAudioSource.MUSIC,
                        audioTrackLabel = _musicState.value.prompt.trim().take(28).ifBlank { "AI Music Track" },
                        audioWavPath = wavFile.absolutePath,
                        audioDurationMs = durationMs,
                        subtitleCues = emptyList(),
                        waveformPeaks = _musicState.value.lastGeneratedPeaks,
                        lastVideoPath = null,
                        errorMessage = null,
                    )
                }
                _aiLabMode.value = AiLabMode.SCENES
                _aiLabShowingHub.value = false
                _selectedTab.value = StudioTab.AI_LAB
                notify("Music track loaded into Scenes MP4")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "Music to Scenes MP4 failed", e)
                notify("Could not prepare AI music track for MP4 muxing.")
            }
        }
    }

    fun loadSavedMusicPrompt(track: MusicTrackRecord) {
        val matchedModel = MusicModelOption.entries.firstOrNull { it.id == track.modelId }?.id
        _musicState.update {
            it.copy(
                prompt = track.prompt.ifBlank { it.prompt },
                selectedModelId = matchedModel ?: it.selectedModelId,
                errorMessage = null,
            )
        }
        notify("Loaded prompt from \"${track.title.ifBlank { "Saved Track" }.take(28)}\"")
    }

    fun addCurrentSceneToStoryboard() {
        val state = _sceneVideoState.value
        val bmp = state.activeBitmap ?: return
        if (state.slides.size >= 6) {
            notify("Storyboard supports up to 6 slides.")
            return
        }
        val nextNum = state.slides.size + 1
        val slide = SceneSlide(
            id = "slide_${java.util.UUID.randomUUID().toString().take(8)}",
            bitmap = bmp,
            label = state.sourceLabel.ifBlank { "Scene $nextNum" }.take(28),
            caption = state.captionText.trim(),
            motionStyle = state.motionStyle,
        )
        val updated = state.slides + slide
        _sceneVideoState.update {
            it.copy(
                slides = updated,
                durationSeconds = if (updated.size > 1) it.durationSeconds.coerceAtLeast(updated.size * 3).coerceAtMost(24) else it.durationSeconds,
                lastVideoPath = null,
            )
        }
        notify("Added slide $nextNum/6 to storyboard")
    }

    fun pickSceneStoryboardPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val remainingSlots = (6 - _sceneVideoState.value.slides.size).coerceAtLeast(0)
        if (remainingSlots == 0) {
            notify("Storyboard already has 6 slides. Remove one first.")
            return
        }
        viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) {
                    uris.take(remainingSlots).mapIndexedNotNull { idx, uri ->
                        runCatching {
                            val bmp = decodeBitmap(uri)
                            val name = (queryDisplayName(uri) ?: "Slide ${idx + 1}").substringBeforeLast('.').take(26)
                            SceneSlide(
                                id = "slide_${java.util.UUID.randomUUID().toString().take(8)}",
                                bitmap = bmp,
                                label = name,
                                motionStyle = SceneMotionStyle.entries[(_sceneVideoState.value.slides.size + idx) % SceneMotionStyle.entries.size],
                            )
                        }.getOrNull()
                    }
                }
                if (loaded.isEmpty()) {
                    notify("Could not decode the selected photos.")
                    return@launch
                }
                _sceneVideoState.update { st ->
                    val merged = (st.slides + loaded).take(6)
                    val firstBmp = st.activeBitmap ?: merged.firstOrNull()?.bitmap
                    st.copy(
                        activeBitmap = firstBmp,
                        sourceLabel = if (st.activeBitmap == null) "Storyboard (${merged.size} slides)" else st.sourceLabel,
                        slides = merged,
                        durationSeconds = if (merged.size > 1) st.durationSeconds.coerceAtLeast(merged.size * 3).coerceAtMost(24) else st.durationSeconds,
                        errorMessage = null,
                        lastVideoPath = null,
                    )
                }
                notify("Added ${loaded.size} slide(s) to storyboard")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sceneVideoState.update { it.copy(errorMessage = "Could not load photos: ${e.localizedMessage}") }
            }
        }
    }

    fun removeSceneSlide(slideId: String) {
        _sceneVideoState.update { st ->
            val updated = st.slides.filterNot { it.id == slideId }
            st.copy(slides = updated, lastVideoPath = null)
        }
    }

    fun moveSceneSlide(slideId: String, delta: Int) {
        _sceneVideoState.update { st ->
            val idx = st.slides.indexOfFirst { it.id == slideId }
            val target = idx + delta
            if (idx < 0 || target !in st.slides.indices) return@update st
            val mutable = st.slides.toMutableList()
            val item = mutable.removeAt(idx)
            mutable.add(target, item)
            st.copy(slides = mutable, lastVideoPath = null)
        }
    }

    fun updateSceneSlideCaption(slideId: String, caption: String) {
        _sceneVideoState.update { st ->
            st.copy(
                slides = st.slides.map { s -> if (s.id == slideId) s.copy(caption = caption.take(140)) else s },
                lastVideoPath = null,
            )
        }
    }

    fun clearSceneStoryboard() {
        _sceneVideoState.update { it.copy(slides = emptyList(), lastVideoPath = null) }
    }

    fun selectSceneAudioSource(source: SceneAudioSource) {
        when (source) {
            SceneAudioSource.NONE -> {
                _sceneVideoState.update {
                    it.copy(
                        audioSource = SceneAudioSource.NONE,
                        audioTrackLabel = null,
                        audioWavPath = null,
                        audioDurationMs = null,
                        subtitleCues = emptyList(),
                        waveformPeaks = emptyList(),
                        lastVideoPath = null,
                    )
                }
            }

            SceneAudioSource.STUDIO -> {
                val res = _singleState.value.lastResult
                if (res == null) {
                    notify("Synthesize a Studio Voice clip first.")
                    return
                }
                _sceneVideoState.update {
                    it.copy(
                        audioSource = SceneAudioSource.STUDIO,
                        audioTrackLabel = res.voiceLabel.ifBlank { "Studio Voice" },
                        audioWavPath = res.audioPath,
                        audioDurationMs = res.durationMs,
                        subtitleCues = res.cues,
                        waveformPeaks = res.waveformPeaks,
                        lastVideoPath = null,
                    )
                }
            }

            SceneAudioSource.DIALOGUE -> {
                val res = _dialogueState.value.lastResult
                if (res == null) {
                    notify("Render a Dialogue Master track first.")
                    return
                }
                _sceneVideoState.update {
                    it.copy(
                        audioSource = SceneAudioSource.DIALOGUE,
                        audioTrackLabel = "Dialogue Mix",
                        audioWavPath = res.audioPath,
                        audioDurationMs = res.durationMs,
                        subtitleCues = res.cues,
                        waveformPeaks = res.waveformPeaks,
                        lastVideoPath = null,
                    )
                }
            }

            SceneAudioSource.PROJECT -> {
                val mix = _projectEditorState.value.activeMixResult
                if (mix == null) {
                    notify("Render a Project Mix first.")
                    return
                }
                _sceneVideoState.update {
                    it.copy(
                        audioSource = SceneAudioSource.PROJECT,
                        audioTrackLabel = "Active Project Mix",
                        audioWavPath = mix.audioPath,
                        audioDurationMs = mix.durationMs,
                        subtitleCues = mix.cues,
                        waveformPeaks = mix.waveformPeaks,
                        lastVideoPath = null,
                    )
                }
            }

            SceneAudioSource.MUSIC -> {
                val asset = _musicState.value.lastGeneratedAsset
                if (asset == null || !asset.file.exists()) {
                    notify("Generate a track in AI Music Lab first.")
                    return
                }
                viewModelScope.launch {
                    try {
                        val (wavFile, durationMs) = withContext(Dispatchers.IO) {
                            ensureSceneWavFile(asset.file, "scene_music_sync.wav")
                        }
                        _sceneVideoState.update {
                            it.copy(
                                audioSource = SceneAudioSource.MUSIC,
                                audioTrackLabel = _musicState.value.prompt.trim().take(28).ifBlank { "AI Music Track" },
                                audioWavPath = wavFile.absolutePath,
                                audioDurationMs = durationMs,
                                subtitleCues = emptyList(),
                                waveformPeaks = _musicState.value.lastGeneratedPeaks,
                                lastVideoPath = null,
                                errorMessage = null,
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e("StudioViewModel", "Music audio decode failed", e)
                        notify("Could not prepare AI music track for MP4 muxing.")
                    }
                }
            }

            SceneAudioSource.IMPORTED -> Unit
        }
    }

    fun importSceneAudioUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val name = queryDisplayName(uri) ?: "Imported Audio"
                val (wavFile, durationMs) = withContext(Dispatchers.IO) {
                    val pcm = AudioDecoder.decodeUriToPcm(appContext, uri)
                    if (pcm.samples.isEmpty()) {
                        error("Unsupported or empty audio file.")
                    }
                    val dir = File(appContext.filesDir, "scene_audio").apply { mkdirs() }
                    val out = File(dir, "scene_import_${System.currentTimeMillis()}.wav")
                    WavAudioProcessor.writeWav(out, pcm)
                    out to (pcm.samples.size * 1000L / pcm.sampleRate.coerceAtLeast(1))
                }
                _sceneVideoState.update {
                    it.copy(
                        audioSource = SceneAudioSource.IMPORTED,
                        audioTrackLabel = name,
                        audioWavPath = wavFile.absolutePath,
                        audioDurationMs = durationMs,
                        lastVideoPath = null,
                        errorMessage = null,
                    )
                }
                notify("Attached audio: $name")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "Scene audio import failed", e)
                _sceneVideoState.update {
                    it.copy(errorMessage = "Could not load audio: ${e.localizedMessage}")
                }
            }
        }
    }

    private suspend fun ensureSceneWavFile(source: File, tempName: String): Pair<File, Long> {
        if (source.extension.equals("wav", ignoreCase = true)) {
            val wav = WavAudioProcessor.readWav(source)
            val durMs = if (wav.samples.isNotEmpty()) {
                wav.samples.size * 1000L / wav.sampleRate.coerceAtLeast(1)
            } else {
                _musicState.value.lastGeneratedDurationMs
            }
            return source to durMs
        }
        val pcm = AudioDecoder.decodeFileToPcm(source)
        if (pcm.samples.isEmpty()) {
            error("Could not decode audio file.")
        }
        val dir = File(appContext.filesDir, "scene_audio").apply { mkdirs() }
        val out = File(dir, tempName)
        WavAudioProcessor.writeWav(out, pcm)
        val durMs = pcm.samples.size * 1000L / pcm.sampleRate.coerceAtLeast(1)
        return out to durMs
    }

    fun pickScenePhoto(uri: Uri) {
        viewModelScope.launch {
            try {
                val (bmp, name) = withContext(Dispatchers.IO) {
                    decodeBitmap(uri) to (queryDisplayName(uri) ?: "Uploaded Photo")
                }
                _sceneVideoState.update {
                    it.copy(activeBitmap = bmp, sourceLabel = "Photo: $name", errorMessage = null, lastVideoPath = null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sceneVideoState.update { it.copy(errorMessage = "Could not load photo: ${e.localizedMessage}") }
            }
        }
    }

    fun clearScenePhoto() {
        _sceneVideoState.update { it.copy(activeBitmap = null, sourceLabel = "", lastVideoPath = null) }
    }

    fun generateSceneArt() {
        val state = _sceneVideoState.value
        if (state.prompt.isBlank() || state.isGeneratingImage) return
        viewModelScope.launch {
            _sceneVideoState.update { it.copy(isGeneratingImage = true, errorMessage = null) }
            try {
                val (bmp, modelId) = aiService.generateSceneImage(
                    prompt = state.prompt,
                    inputBitmap = state.activeBitmap,
                    isLandscape = state.aspectRatio == AudiogramAspectRatio.LANDSCAPE_16_9,
                )
                _sceneVideoState.update {
                    it.copy(
                        isGeneratingImage = false,
                        activeBitmap = bmp,
                        sourceLabel = "Generated via $modelId",
                        lastVideoPath = null,
                    )
                }
                notify("Scene artwork ready ($modelId)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "Scene image generation failed", e)
                _sceneVideoState.update {
                    it.copy(
                        isGeneratingImage = false,
                        errorMessage = e.localizedMessage ?: "Scene image generation failed.",
                    )
                }
            }
        }
    }

    fun updateSceneWatermarkText(text: String) {
        _sceneVideoState.update { it.copy(watermarkText = text.take(28)) }
    }

    fun updateSceneIntroTitleCardText(text: String) {
        _sceneVideoState.update { it.copy(introTitleCardText = text.take(56)) }
    }

    fun updateSceneOutroCtaText(text: String) {
        _sceneVideoState.update { it.copy(outroCtaText = text.take(72)) }
    }

    fun exportSceneAnimatedMp4() {
        val state = _sceneVideoState.value
        val bmp = state.activeBitmap ?: state.slides.firstOrNull()?.bitmap ?: return
        if (state.isExportingVideo) return
        viewModelScope.launch {
            _sceneVideoState.update { it.copy(isExportingVideo = true, exportProgress = 0f, errorMessage = null) }
            try {
                val outFile = File(ttsEngine.exportsDir, "scene_${System.currentTimeMillis()}.mp4")
                val rawVoiceWav = state.audioWavPath?.let(::File)?.takeIf { it.exists() }
                val bgMusicWav = if (state.audioSource != SceneAudioSource.MUSIC) {
                    state.bgMusicWavPath?.let(::File)?.takeIf { it.exists() }
                } else {
                    null
                }
                val tempMixedWav = if (rawVoiceWav != null && bgMusicWav != null) {
                    File(ttsEngine.exportsDir, "tmp_scene_mix_${System.currentTimeMillis()}.wav")
                } else {
                    null
                }
                val wavFile = try {
                    if (rawVoiceWav != null && bgMusicWav != null && tempMixedWav != null) {
                        withContext(Dispatchers.IO) {
                            val voicePcm = WavAudioProcessor.readWav(rawVoiceWav)
                            val musicPcm = WavAudioProcessor.readWav(bgMusicWav)
                            WavAudioProcessor.mixBackgroundMusicWithDucking(
                                voicePcm = voicePcm,
                                musicPcm = musicPcm,
                                outputFile = tempMixedWav,
                                musicGainDb = state.bgMusicGainDb,
                                duckDepthDb = state.bgMusicDuckDepthDb,
                            )
                        }
                        tempMixedWav
                    } else {
                        rawVoiceWav
                    }
                } catch (e: Exception) {
                    Log.w("StudioViewModel", "Music bed mix failed; falling back to voice track", e)
                    rawVoiceWav
                }
                try {
                    SceneVideoExporter.exportAnimatedSceneMp4(
                        sourceBitmap = bmp,
                        outputFile = outFile,
                        aspectRatio = state.aspectRatio,
                        motionStyle = state.motionStyle,
                        durationSeconds = state.durationSeconds,
                        captionText = state.captionText,
                        audioWavFile = wavFile,
                        audioDurationMs = state.audioDurationMs,
                        subtitleCues = state.subtitleCues,
                        showSyncedSubtitles = state.showSyncedSubtitles,
                        showWaveformOverlay = state.showWaveformOverlay,
                        waveformPeaks = state.waveformPeaks,
                        slides = state.slides,
                        subtitleStyle = state.subtitleStyle,
                        subtitlePosition = state.subtitlePosition,
                        subtitleSize = state.subtitleSize,
                        watermarkText = state.watermarkText,
                        introTitleCardText = state.introTitleCardText,
                        outroCtaText = state.outroCtaText,
                        karaokeHighlight = state.karaokeHighlight,
                        colorFilter = state.colorFilter,
                        visualizerStyle = state.visualizerStyle,
                        onProgress = { p -> _sceneVideoState.update { it.copy(exportProgress = p) } },
                    )
                } finally {
                    tempMixedWav?.let { runCatching { it.delete() } }
                }
                _sceneVideoState.update {
                    it.copy(isExportingVideo = false, exportProgress = 1f, lastVideoPath = outFile.absolutePath)
                }
                refreshExportedVideos()
                val suffix = buildString {
                    if (state.slides.size > 1) append(" · ${state.slides.size} slides")
                    if (rawVoiceWav != null && bgMusicWav != null) append(" + ducked bed")
                    else if (wavFile != null) append(" + audio")
                }
                notify("Animated MP4 ready (${state.aspectRatio.label}$suffix)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("StudioViewModel", "Scene MP4 export failed", e)
                _sceneVideoState.update {
                    it.copy(
                        isExportingVideo = false,
                        errorMessage = e.localizedMessage ?: "Failed to render MP4 video.",
                    )
                }
            }
        }
    }

    // --------------------------------------------------------- AI Music Lab

    fun selectMusicModel(modelId: String) {
        _musicState.update { it.copy(selectedModelId = modelId, errorMessage = null) }
    }

    fun updateMusicPrompt(prompt: String) {
        _musicState.update { it.copy(prompt = prompt) }
    }

    fun toggleMusicInstrumental(instrumental: Boolean) {
        _musicState.update { it.copy(instrumentalOnly = instrumental) }
    }

    fun selectMusicReferenceImage(uri: Uri) {
        viewModelScope.launch {
            try {
                val (bitmap, label) = withContext(Dispatchers.IO) {
                    val bmp = decodeBitmap(uri)
                    val name = queryDisplayName(uri) ?: "Image attached"
                    bmp to name
                }
                referenceImageBitmap = bitmap
                _musicState.update { it.copy(referenceImageLabel = label, errorMessage = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _musicState.update { it.copy(errorMessage = "Could not load image: ${e.localizedMessage}") }
            }
        }
    }

    fun clearMusicReferenceImage() {
        referenceImageBitmap = null
        _musicState.update { it.copy(referenceImageLabel = null) }
    }

    fun selectMusicReferenceAudio(uri: Uri) {
        viewModelScope.launch {
            try {
                val (bytes, mime, label) = withContext(Dispatchers.IO) {
                    val m = appContext.contentResolver.getType(uri) ?: "audio/wav"
                    val name = queryDisplayName(uri) ?: "Audio attached"
                    val data = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Could not read audio reference.")
                    if (data.size > MAX_PICKED_AUDIO_BYTES) {
                        throw IllegalArgumentException("Reference audio exceeds 18 MB limit.")
                    }
                    Triple(data, m, name)
                }
                referenceAudioBytes = bytes
                referenceAudioMime = mime
                _musicState.update { it.copy(referenceAudioLabel = label, errorMessage = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _musicState.update { it.copy(errorMessage = e.localizedMessage ?: "Failed to attach audio.") }
            }
        }
    }

    fun clearMusicReferenceAudio() {
        referenceAudioBytes = null
        _musicState.update { it.copy(referenceAudioLabel = null) }
    }

    fun generateMusic() {
        val state = _musicState.value
        if (state.prompt.isBlank() || state.isGenerating) return

        viewModelScope.launch {
            _musicState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val asset = aiService.generateMusic(
                    prompt = state.prompt,
                    modelId = state.selectedModelId,
                    instrumentalOnly = state.instrumentalOnly,
                    referenceImage = if (state.selectedModelId == MusicModelOption.LYRIA_3_5.id) referenceImageBitmap else null,
                    referenceAudioBytes = if (state.selectedModelId == MusicModelOption.LYRIA_4.id) referenceAudioBytes else null,
                    referenceAudioMime = referenceAudioMime,
                )
                val (durationMs, peaks) = withContext(Dispatchers.IO) {
                    val dur = readAudioFileDurationMs(asset.file)
                    val p = if (asset.file.extension.equals("wav", ignoreCase = true)) {
                        runCatching {
                            WavAudioProcessor.extractWaveformPeaks(WavAudioProcessor.readWav(asset.file), 56)
                        }.getOrDefault(emptyList())
                    } else {
                        List(48) { idx -> 0.2f + 0.55f * kotlin.math.abs(kotlin.math.sin(idx * 0.45f)) }
                    }
                    dur to p
                }
                _musicState.update {
                    it.copy(
                        isGenerating = false,
                        lastGeneratedAsset = asset,
                        lastGeneratedDurationMs = durationMs,
                        lastGeneratedPeaks = peaks,
                    )
                }
                player.playFile(asset.file.absolutePath)
                cloudRepo.saveMusicTrack(
                    trackId = asset.id,
                    title = state.prompt.trim().take(48),
                    prompt = state.prompt,
                    modelId = asset.modelId,
                    mimeType = asset.mimeType,
                    durationMs = durationMs,
                )
                notify("Music track generated with ${asset.modelId}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _musicState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Music generation failed on ${state.selectedModelId}.",
                    )
                }
            }
        }
    }

    fun deleteCloudMusicTrack(trackId: String) {
        viewModelScope.launch {
            val res = cloudRepo.deleteMusicTrack(trackId)
            notify(if (res.isSuccess) "Deleted music track" else "Failed to delete track")
        }
    }

    // --------------------------------------------------------- Project Studio

    fun createProject(name: String) {
        viewModelScope.launch {
            val project = repository.createProject(name)
            bgMusicPcm = null
            _openProjectId.value = project.id
            _projectEditorState.value = ProjectEditorUiState()
            launch { syncProjectToCloud(project.id) }
        }
    }

    fun createSampleProject() {
        viewModelScope.launch {
            val hostVoice = ttsEngine.resolveVoiceId("en-US", "male")
            val guestVoice = ttsEngine.resolveVoiceId("en-US", "female")
            val project = repository.createProject("Sample: AI Voice Podcast")
            val sampleTurns = listOf(
                Triple("Host", hostVoice, "Welcome back to Voice Studio Weekly! Today we're exploring how few-shot voice cloning and parametric EQ transform mobile audio production."),
                Triple("Guest", guestVoice, "Thanks for having me! What excites me most is keeping everything fast and hands-on—you can trim silence, tame rumble, and mix music beds right on your phone."),
                Triple("Host", hostVoice, "And with multi-speaker timelines, each character gets its own pace, emotion, and acoustic room IR before exporting straight to MP4 audiograms."),
                Triple("Guest", guestVoice, "Hit Render & Mix to hear this demo come alive, then customize the lines or bind one of your own trained clone models!"),
            )
            val newEmotions = _lineEmotions.value.toMutableMap()
            val newStages = _lineMasteringStages.value.toMutableMap()
            val entities = sampleTurns.mapIndexed { idx, (speaker, voice, text) ->
                val lineId = UUID.randomUUID().toString()
                newEmotions[lineId] = LineEmotionConfig(
                    emotion = if (idx % 2 == 0) LineEmotion.JOY else LineEmotion.NEUTRAL,
                    intensityPercent = if (idx % 2 == 0) 55 else 65,
                )
                newStages[lineId] = LineMasteringStage(
                    eq = ParametricEqConfig().withPreset(
                        if (speaker == "Host") ParametricEqPreset.BROADCAST
                        else ParametricEqPreset.CRISP_AIR,
                    ),
                    reverb = ReverbIrConfig(
                        preset = ImpulseResponsePreset.BOOTH,
                        mixPercent = 14,
                    ),
                )
                ProjectLineEntity(
                    id = lineId,
                    projectId = project.id,
                    orderIndex = idx,
                    speaker = speaker,
                    text = text,
                    voiceId = voice,
                    ratePercent = if (speaker == "Host") 2 else 6,
                    pitchPercent = if (speaker == "Host") -6 else 4,
                    volumePercent = 0,
                    pauseAfterMs = 420,
                )
            }
            persistLineEmotions(newEmotions)
            persistLineMasteringStages(newStages)
            repository.saveProjectLines(entities)
            bgMusicPcm = null
            _openProjectId.value = project.id
            _projectEditorState.value = ProjectEditorUiState(
                masteringPreset = MasteringPreset.PODCAST,
                loudnessTarget = LoudnessTarget.PODCAST,
            )
            _selectedTab.value = StudioTab.PROJECTS
            launch { syncProjectToCloud(project.id) }
            notify("Loaded sample podcast project — tap Render & Mix!")
        }
    }

    fun openProject(projectId: String) {
        bgMusicPcm = null
        undoStack.clear()
        redoStack.clear()
        _openProjectId.value = projectId
        val rawPath = File(ttsEngine.exportsDir, "raw_$projectId.wav").takeIf { it.exists() }?.absolutePath
        val restored = loadProjectDramaSettings(projectId, rawPath)
        _projectEditorState.value = restored
        if (restored.ambienceBed != DramaAmbienceBed.NONE) {
            viewModelScope.launch {
                val pcm = withContext(Dispatchers.Default) {
                    DramaSfxEngine.generateAmbienceBed(restored.ambienceBed)
                }
                if (_openProjectId.value == projectId) {
                    bgMusicPcm = pcm
                }
            }
        }
        viewModelScope.launch {
            val proj = repository.getAllProjectsOnce().firstOrNull { it.id == projectId } ?: return@launch
            val mixPath = proj.lastMixPath ?: return@launch
            val file = File(mixPath)
            if (!file.exists()) return@launch
            val peaks = loadWaveformPeaks(mixPath, 56)
            val lines = repository.getLinesOnce(projectId)
            val reloaded = SynthesisResult(
                id = proj.id,
                audioPath = mixPath,
                durationMs = proj.lastMixDurationMs,
                charCount = lines.sumOf { it.text.length },
                wordCount = lines.sumOf { it.text.split(Regex("\\s+")).count { w -> w.isNotBlank() } },
                voiceLabel = "${lines.map { it.speaker }.distinct().size} speakers",
                cues = parseSrtToCues(proj.lastMixSrt.orEmpty()),
                srtContent = proj.lastMixSrt.orEmpty(),
                vttContent = proj.lastMixVtt.orEmpty(),
                waveformPeaks = peaks,
                mixStats = AudioMixStats(
                    durationSec = proj.lastMixDurationMs / 1000.0,
                    sampleRate = WavAudioProcessor.TARGET_SAMPLE_RATE,
                    peakDbfs = proj.lastPeakDbfs,
                    rmsDbfs = proj.lastRmsDbfs,
                    clipCount = lines.size,
                ),
                mode = "project",
            )
            if (_openProjectId.value == projectId) {
                _projectEditorState.update { it.copy(activeMixResult = reloaded) }
            }
        }
    }

    fun closeProject() {
        bgMusicPcm = null
        undoStack.clear()
        redoStack.clear()
        _openProjectId.value = null
        _projectEditorState.value = ProjectEditorUiState()
    }

    private fun captureCurrentTimelineSnapshot(): TimelineSnapshot? {
        val project = activeProject.value ?: return null
        return TimelineSnapshot(
            lines = activeProjectLines.value.sortedBy { it.orderIndex },
            emotions = _lineEmotions.value.toMap(),
            masteringStages = _lineMasteringStages.value.toMap(),
            speakerGainsJson = project.speakerGainsJson,
        )
    }

    private fun pushUndoSnapshot() {
        val snap = captureCurrentTimelineSnapshot() ?: return
        undoStack.addLast(snap)
        while (undoStack.size > 30) undoStack.removeFirst()
        redoStack.clear()
        _projectEditorState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
    }

    private fun applyTimelineSnapshot(snapshot: TimelineSnapshot, projectId: String) {
        viewModelScope.launch {
            val rules = activeProjectRules.value
            repository.replaceProjectLinesAndRules(projectId, snapshot.lines, rules)
            val proj = activeProject.value
            if (proj != null && proj.id == projectId) {
                repository.saveProject(proj.copy(speakerGainsJson = snapshot.speakerGainsJson))
            }
            persistLineEmotions(snapshot.emotions)
            persistLineMasteringStages(snapshot.masteringStages)
            scheduleProjectCloudSync(projectId)
        }
    }

    fun undoTimelineEdit() {
        val projectId = _openProjectId.value ?: return
        val previous = undoStack.removeLastOrNull() ?: return
        captureCurrentTimelineSnapshot()?.let { redoStack.addLast(it) }
        _projectEditorState.update {
            it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
        applyTimelineSnapshot(previous, projectId)
        notify("Undid timeline edit")
    }

    fun redoTimelineEdit() {
        val projectId = _openProjectId.value ?: return
        val next = redoStack.removeLastOrNull() ?: return
        captureCurrentTimelineSnapshot()?.let { undoStack.addLast(it) }
        _projectEditorState.update {
            it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
        }
        applyTimelineSnapshot(next, projectId)
        notify("Redid timeline edit")
    }

    fun toggleAbMix(useRaw: Boolean) {
        val state = _projectEditorState.value
        val targetPath = if (useRaw) state.rawMixPath else state.activeMixResult?.audioPath
        if (targetPath.isNullOrBlank() || !File(targetPath).exists()) return
        val currentPlayback = playbackState.value
        val preserveFraction = if (currentPlayback.durationMs > 0L) {
            (currentPlayback.positionMs.toFloat() / currentPlayback.durationMs.toFloat()).coerceIn(0f, 0.99f)
        } else {
            0f
        }
        _projectEditorState.update { it.copy(abModeRaw = useRaw) }
        val label = if (useRaw) "A · Raw Mix" else "B · Mastered Mix"
        player.playFile(targetPath, label = label)
        if (preserveFraction > 0.02f) {
            player.seekToFraction(preserveFraction, targetPath)
        }
    }

    fun autoDirectActiveProject() {
        val project = activeProject.value ?: return
        val lines = activeProjectLines.value.sortedBy { it.orderIndex }.filter { it.text.isNotBlank() }
        if (lines.isEmpty()) {
            notify("Add script lines before running AI Director.")
            return
        }
        if (_projectEditorState.value.isDirecting) return
        viewModelScope.launch {
            _projectEditorState.update { it.copy(isDirecting = true) }
            try {
                val plan = aiService.autoDirectTimeline(project.name, lines)
                pushUndoSnapshot()
                val updatedLines = lines.toMutableList()
                val updatedEmotions = _lineEmotions.value.toMutableMap()
                val updatedStages = _lineMasteringStages.value.toMutableMap()

                plan.suggestions.forEach { s ->
                    val idx = s.lineIndex.coerceIn(0, updatedLines.lastIndex)
                    val target = updatedLines[idx]
                    updatedLines[idx] = target.copy(
                        ratePercent = s.ratePercent.coerceIn(-50, 100),
                        pitchPercent = s.pitchPercent.coerceIn(-50, 50),
                        pauseAfterMs = s.pauseAfterMs.coerceIn(0, 2500),
                    )
                    updatedEmotions[target.id] = LineEmotionConfig(
                        emotion = s.emotion,
                        intensityPercent = s.intensityPercent.coerceIn(0, 100),
                    )
                    updatedStages[target.id] = LineMasteringStage(
                        eq = ParametricEqConfig().withPreset(s.eqPreset),
                        reverb = ReverbIrConfig(preset = s.reverbPreset, mixPercent = 20),
                    )
                }

                repository.saveProjectLines(updatedLines)
                persistLineEmotions(updatedEmotions)
                persistLineMasteringStages(updatedStages)
                scheduleProjectCloudSync(project.id)
                _projectEditorState.update {
                    it.copy(lastDirectionSummary = "${plan.summary} (${plan.modelId})")
                }
                notify("AI Director styled ${plan.suggestions.size} lines · Undo anytime")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("AI Director failed: ${e.localizedMessage}")
            } finally {
                _projectEditorState.update { it.copy(isDirecting = false) }
            }
        }
    }

    fun generateProjectShowNotes() {
        val project = activeProject.value ?: return
        val lines = activeProjectLines.value.sortedBy { it.orderIndex }.filter { it.text.isNotBlank() }
        if (lines.isEmpty()) {
            notify("Add script lines before generating show notes.")
            return
        }
        if (_projectEditorState.value.isGeneratingNotes) return
        viewModelScope.launch {
            _projectEditorState.update { it.copy(isGeneratingNotes = true) }
            try {
                val cues = _projectEditorState.value.activeMixResult?.cues?.takeIf { it.isNotEmpty() }
                    ?: TimelineSubtitleBuilder.buildFromProjectTimeline(lines, _lineEmotions.value).cues
                val notes = aiService.generateShowNotes(project.name, cues)
                _projectEditorState.update { it.copy(showNotes = notes) }
                notify("Generated show notes & ${notes.chapters.size} chapters")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Show notes failed: ${e.localizedMessage}")
            } finally {
                _projectEditorState.update { it.copy(isGeneratingNotes = false) }
            }
        }
    }

    fun exportProjectAudiogram() {
        val project = activeProject.value ?: return
        val mix = _projectEditorState.value.activeMixResult
        val wavPath = mix?.audioPath ?: project.lastMixPath
        if (wavPath.isNullOrBlank() || !File(wavPath).exists()) {
            notify("Render the master mix first to export an MP4 audiogram.")
            return
        }
        if (_projectEditorState.value.isExportingVideo) return
        viewModelScope.launch {
            _projectEditorState.update { it.copy(isExportingVideo = true, videoProgress = 0f) }
            try {
                val slug = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "project" }
                val outFile = File(ttsEngine.exportsDir, "${slug}_audiogram.mp4")
                val cues = mix?.cues?.takeIf { it.isNotEmpty() }
                    ?: TimelineSubtitleBuilder.buildFromProjectTimeline(activeProjectLines.value, _lineEmotions.value).cues
                val cfg = _projectEditorState.value.audiogramConfig
                AudiogramExporter.exportAudiogramMp4(
                    title = project.name,
                    subtitleLabel = mix?.voiceLabel ?: "Multi-Speaker Mix",
                    wavFile = File(wavPath),
                    cues = cues,
                    outputFile = outFile,
                    config = cfg,
                    onProgress = { p -> _projectEditorState.update { it.copy(videoProgress = p) } },
                )
                _projectEditorState.update { it.copy(lastAudiogramPath = outFile.absolutePath) }
                refreshExportedVideos()
                notify("MP4 video (${cfg.aspectRatio.label}) ready to share or save!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Audiogram export failed: ${e.localizedMessage}")
            } finally {
                _projectEditorState.update { it.copy(isExportingVideo = false, videoProgress = 0f) }
            }
        }
    }

    fun exportProjectZipBundle() {
        val project = activeProject.value ?: return
        val lines = activeProjectLines.value.sortedBy { it.orderIndex }
        if (lines.isEmpty()) {
            notify("Add timeline lines before exporting a bundle.")
            return
        }
        if (_projectEditorState.value.isExportingBundle) return
        viewModelScope.launch {
            _projectEditorState.update { it.copy(isExportingBundle = true) }
            try {
                val slug = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "project" }
                val outZip = File(ttsEngine.exportsDir, "${slug}_bundle.zip")
                val wavPath = _projectEditorState.value.activeMixResult?.audioPath ?: project.lastMixPath
                PublishingBundleExporter.createProjectBundleZip(
                    projectName = project.name,
                    lines = lines,
                    lineEmotions = _lineEmotions.value,
                    masterWavFile = wavPath?.let { File(it) }?.takeIf { it.exists() },
                    showNotes = _projectEditorState.value.showNotes,
                    outputZip = outZip,
                )
                _projectEditorState.update { it.copy(lastBundlePath = outZip.absolutePath) }
                notify("ZIP publishing bundle ready!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Bundle export failed: ${e.localizedMessage}")
            } finally {
                _projectEditorState.update { it.copy(isExportingBundle = false) }
            }
        }
    }

    fun saveMasterM4aToUri(context: Context, uri: Uri) {
        val project = activeProject.value ?: return
        val wavPath = _projectEditorState.value.activeMixResult?.audioPath ?: project.lastMixPath
        if (wavPath.isNullOrBlank() || !File(wavPath).exists()) {
            notify("Render the master mix first.")
            return
        }
        viewModelScope.launch {
            try {
                val tempM4a = File(ttsEngine.exportsDir, "save_${System.currentTimeMillis()}.m4a")
                AudioMastering.encodeWavToM4a(File(wavPath), tempM4a)
                ShareUtils.copyFileToUri(context, tempM4a, uri)
                    .onSuccess { notify("Saved M4A master audio!") }
                    .onFailure { notify("Save failed: ${it.localizedMessage}") }
                runCatching { tempM4a.delete() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("M4A export failed: ${e.localizedMessage}")
            }
        }
    }

    fun selectProjectMasteringPreset(preset: MasteringPreset) {
        _projectEditorState.update { it.copy(masteringPreset = preset) }
    }

    fun selectProjectLoudnessTarget(target: LoudnessTarget) {
        _projectEditorState.update { it.copy(loudnessTarget = target) }
    }

    fun moveProjectLine(line: ProjectLineEntity, delta: Int) {
        val current = activeProjectLines.value.sortedBy { it.orderIndex }
        val idx = current.indexOfFirst { it.id == line.id }
        if (idx < 0) return
        val target = (idx + delta).coerceIn(0, current.lastIndex)
        if (idx == target) return
        pushUndoSnapshot()
        val mutable = current.toMutableList()
        val moved = mutable.removeAt(idx)
        mutable.add(target, moved)
        val reindexed = mutable.mapIndexed { newIdx, item -> item.copy(orderIndex = newIdx) }
        viewModelScope.launch {
            repository.saveProjectLines(reindexed)
            launch { syncProjectToCloud(line.projectId) }
        }
    }

    fun duplicateProjectLine(line: ProjectLineEntity) {
        val current = activeProjectLines.value.sortedBy { it.orderIndex }
        val idx = current.indexOfFirst { it.id == line.id }.coerceAtLeast(0)
        val cloneId = UUID.randomUUID().toString()
        val clone = line.copy(
            id = cloneId,
            orderIndex = idx + 1,
            renderedTakePath = null,
            renderedSignature = null,
            renderedDurationMs = 0L,
        )
        _lineEmotions.value[line.id]?.let { existingEmotion ->
            persistLineEmotions(_lineEmotions.value + (cloneId to existingEmotion))
        }
        _lineMasteringStages.value[line.id]?.let { existingStage ->
            persistLineMasteringStages(_lineMasteringStages.value + (cloneId to existingStage))
        }
        _lineCloneModels.value[line.id]?.let { existingClone ->
            persistLineCloneModels(_lineCloneModels.value + (cloneId to existingClone))
        }
        val mutable = current.toMutableList()
        mutable.add((idx + 1).coerceAtMost(mutable.size), clone)
        val reindexed = mutable.mapIndexed { newIdx, item -> item.copy(orderIndex = newIdx) }
        viewModelScope.launch {
            repository.saveProjectLines(reindexed)
            launch { syncProjectToCloud(line.projectId) }
            notify("Duplicated line")
        }
    }

    fun renameOpenProject(newName: String) {
        val project = activeProject.value ?: return
        val cleanName = newName.trim().ifBlank { "Untitled session" }
        viewModelScope.launch {
            repository.saveProject(project.copy(name = cleanName))
            launch { syncProjectToCloud(project.id) }
        }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch {
            repository.deleteProject(project)
            if (_openProjectId.value == project.id) {
                bgMusicPcm = null
                _openProjectId.value = null
            }
            launch { cloudRepo.deleteProject(project.id) }
            notify("Deleted project")
        }
    }

    fun importScriptToProject(scriptText: String) {
        val projectId = _openProjectId.value ?: return
        val existingCount = activeProjectLines.value.size
        val defaultVoice = _singleState.value.selectedVoiceId.ifBlank { ttsEngine.resolveVoiceId("en-US") }
        val parsed = TextAnalyzer.parseDialogueScript(scriptText, defaultVoiceId = defaultVoice)
        if (parsed.isEmpty()) {
            notify("No valid dialogue lines found.")
            return
        }
        viewModelScope.launch {
            val entities = parsed.mapIndexed { idx, line ->
                ProjectLineEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projectId,
                    orderIndex = existingCount + idx,
                    speaker = line.speaker,
                    text = line.text,
                    voiceId = ttsEngine.resolveVoiceId(line.voiceId.ifBlank { defaultVoice }),
                    ratePercent = line.ratePercent,
                    pitchPercent = line.pitchPercent,
                    volumePercent = line.volumePercent,
                    pauseAfterMs = line.pauseAfterMs,
                )
            }
            repository.saveProjectLines(entities)
            launch { syncProjectToCloud(projectId) }
            notify("Added ${entities.size} lines to timeline")
        }
    }

    fun addBlankProjectLine() {
        val projectId = _openProjectId.value ?: return
        val order = activeProjectLines.value.size
        val defaultVoice = _singleState.value.selectedVoiceId.ifBlank { ttsEngine.resolveVoiceId("en-US") }
        viewModelScope.launch {
            repository.saveProjectLine(
                ProjectLineEntity(
                    id = UUID.randomUUID().toString(),
                    projectId = projectId,
                    orderIndex = order,
                    speaker = "Narrator",
                    text = "",
                    voiceId = defaultVoice,
                ),
            )
            launch { syncProjectToCloud(projectId) }
        }
    }

    fun updateProjectLine(line: ProjectLineEntity) {
        pushUndoSnapshot()
        viewModelScope.launch {
            repository.saveProjectLine(line)
            scheduleProjectCloudSync(line.projectId)
        }
    }

    fun deleteProjectLine(line: ProjectLineEntity) {
        pushUndoSnapshot()
        if (line.id in _lineEmotions.value) {
            persistLineEmotions(_lineEmotions.value - line.id)
        }
        if (line.id in _lineMasteringStages.value) {
            persistLineMasteringStages(_lineMasteringStages.value - line.id)
        }
        if (line.id in _lineCloneModels.value) {
            persistLineCloneModels(_lineCloneModels.value - line.id)
        }
        viewModelScope.launch {
            repository.deleteProjectLine(line)
            launch { syncProjectToCloud(line.projectId) }
        }
    }

    fun updateLineEmotion(line: ProjectLineEntity, config: LineEmotionConfig) {
        val normalized = config.copy(intensityPercent = config.intensityPercent.coerceIn(0, 100))
        val updated = if (normalized.emotion == LineEmotion.NEUTRAL && normalized.intensityPercent == 70) {
            _lineEmotions.value - line.id
        } else {
            _lineEmotions.value + (line.id to normalized)
        }
        persistLineEmotions(updated)
        scheduleProjectCloudSync(line.projectId)
    }

    fun updateLineMasteringStage(line: ProjectLineEntity, stage: LineMasteringStage) {
        val updated = if (stage.isDefault) {
            _lineMasteringStages.value - line.id
        } else {
            _lineMasteringStages.value + (line.id to stage)
        }
        persistLineMasteringStages(updated)
        scheduleProjectCloudSync(line.projectId)
    }

    fun updateLineCloneModel(line: ProjectLineEntity, modelId: String?) {
        val updated = if (modelId.isNullOrBlank()) {
            _lineCloneModels.value - line.id
        } else {
            _lineCloneModels.value + (line.id to modelId)
        }
        persistLineCloneModels(updated)
        val model = modelId?.let { cid -> _savedSpeakerModels.value.firstOrNull { it.id == cid } }
        if (model != null) {
            val resolvedVoice = ttsEngine.resolveVoiceId(model.baseVoiceId.ifBlank { line.voiceId })
            viewModelScope.launch {
                repository.saveProjectLine(
                    line.copy(
                        voiceId = resolvedVoice,
                        ratePercent = model.matchedRatePercent.coerceIn(-50, 100),
                        pitchPercent = model.matchedPitchPercent.coerceIn(-50, 50),
                    ),
                )
            }
            notify("Line bound to clone: ${model.name}")
        }
    }

    fun previewProjectLine(line: ProjectLineEntity) {
        if (line.text.isBlank()) {
            notify("Enter line text before previewing.")
            return
        }
        if (_projectEditorState.value.previewingLineId != null) return
        val rules = activeProjectRules.value
        val emotion = _lineEmotions.value[line.id] ?: LineEmotionConfig()
        val baseStage = _lineMasteringStages.value[line.id] ?: LineMasteringStage()
        val cloneModel = _lineCloneModels.value[line.id]?.let { cid ->
            _savedSpeakerModels.value.firstOrNull { it.id == cid }
        }
        val masteringStage = if (cloneModel != null) mergeCloneMasteringStage(baseStage, cloneModel) else baseStage
        viewModelScope.launch {
            _projectEditorState.update { it.copy(previewingLineId = line.id) }
            try {
                val sig = StudioRepository.computeLineSignature(line, rules, emotion, masteringStage)
                val take = ttsEngine.synthesizeSingle(
                    text = line.text,
                    voiceId = line.voiceId,
                    ratePercent = line.ratePercent,
                    pitchPercent = line.pitchPercent,
                    volumePercent = line.volumePercent,
                    rules = rules,
                    speaker = line.speaker,
                    outputDir = ttsEngine.takesDir,
                    filePrefix = "take",
                    emotionConfig = emotion,
                    masteringStage = if (cloneModel != null) baseStage else masteringStage,
                )
                if (cloneModel != null) {
                    applyCloneDspToFile(take.audioPath, cloneModel)
                }
                repository.saveProjectLine(
                    line.copy(
                        renderedTakePath = take.audioPath,
                        renderedDurationMs = take.durationMs,
                        renderedSignature = sig,
                    ),
                )
                val badge = buildString {
                    append(emotion.emotion.label)
                    if (cloneModel != null) append(" · Clone")
                    if (masteringStage.eq.hasEffect) append(" · EQ")
                    if (masteringStage.reverb.hasEffect) append(" · ${masteringStage.reverb.preset.shortLabel}")
                }
                player.playFile(take.audioPath, label = "${line.speaker} ($badge)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Line preview failed: ${e.localizedMessage}")
            } finally {
                _projectEditorState.update { it.copy(previewingLineId = null) }
            }
        }
    }

    private fun persistLineEmotions(map: Map<String, LineEmotionConfig>) {
        _lineEmotions.value = map
        favoritesPrefs.edit {
            putString("line_emotions_json", EmotionModulation.serializeLineEmotions(map))
        }
    }

    private fun persistLineMasteringStages(map: Map<String, LineMasteringStage>) {
        _lineMasteringStages.value = map
        favoritesPrefs.edit {
            putString("line_mastering_stages_json", MasteringDspStage.serializeLineMasteringStages(map))
        }
    }

    private fun persistLineCloneModels(map: Map<String, String>) {
        _lineCloneModels.value = map
        favoritesPrefs.edit {
            putString("line_clone_models_json", serializeStringMap(map))
        }
    }

    private suspend fun applyCloneDspToFile(path: String, model: ClonedSpeakerModel): WavPcmData =
        withContext(Dispatchers.IO) {
            val file = File(path)
            val adapted = VoiceCloningEngine.applyClonedModelDsp(WavAudioProcessor.readWav(file), model)
            WavAudioProcessor.writeWav(file, adapted)
            adapted
        }

    private fun withUpdatedPcmTelemetry(
        base: SynthesisResult,
        audioPath: String,
        pcm: WavPcmData,
        minDurationMs: Long = 100L,
    ): SynthesisResult {
        val durMs = ((pcm.samples.size.toLong() * 1000L) / pcm.sampleRate.coerceAtLeast(8000))
            .coerceAtLeast(minDurationMs)
        return base.copy(
            audioPath = audioPath,
            durationMs = durMs,
            waveformPeaks = WavAudioProcessor.extractWaveformPeaks(pcm, 56),
            mixStats = WavAudioProcessor.computeStats(pcm, clipCount = 1),
        )
    }

    private fun serializeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) obj.put(k, v) }
        return obj.toString()
    }

    private fun deserializeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k ->
                    val v = obj.optString(k, "")
                    if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun updateSpeakerGain(speaker: String, gainDb: Float) {
        val project = activeProject.value ?: return
        val updated = StudioRepository.parseSpeakerGains(project.speakerGainsJson) +
            (speaker to gainDb.coerceIn(-24f, 12f))
        viewModelScope.launch {
            repository.saveProject(project.copy(speakerGainsJson = StudioRepository.serializeSpeakerGains(updated)))
            launch { syncProjectToCloud(project.id) }
        }
    }

    fun addPronunciationRule(word: String, spoken: String, locale: String) {
        val projectId = _openProjectId.value ?: return
        if (word.isBlank() || spoken.isBlank()) return
        viewModelScope.launch {
            repository.savePronunciationRule(
                projectId = projectId,
                rule = PronunciationRule(
                    id = UUID.randomUUID().toString(),
                    word = word.trim(),
                    spoken = spoken.trim(),
                    locale = locale.trim(),
                ),
            )
            launch { syncProjectToCloud(projectId) }
            notify("Added rule: $word → $spoken")
        }
    }

    fun deletePronunciationRule(ruleId: String) {
        val projectId = _openProjectId.value
        viewModelScope.launch {
            repository.deletePronunciationRule(ruleId)
            if (projectId != null) launch { syncProjectToCloud(projectId) }
        }
    }

    fun pickBgMusicUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val label = withContext(Dispatchers.IO) { queryDisplayName(uri) ?: "Background audio" }
                val pcm = AudioDecoder.decodeUriToPcm(appContext, uri)
                if (pcm.samples.isEmpty()) {
                    notify("Could not decode audio file for mixing.")
                    return@launch
                }
                bgMusicPcm = pcm
                _projectEditorState.update { it.copy(bgMusicLabel = label, customAmbienceId = null) }
                notify("Loaded background music: $label")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Failed to load music: ${e.localizedMessage}")
            }
        }
    }

    fun useLastMusicLabTrack() {
        val asset = _musicState.value.lastGeneratedAsset
        if (asset == null || !asset.file.exists()) {
            notify("Generate a track in AI Lab → Music first.")
            return
        }
        viewModelScope.launch {
            try {
                val pcm = AudioDecoder.decodeFileToPcm(asset.file)
                if (pcm.samples.isEmpty()) {
                    notify("Could not decode Music Lab track.")
                    return@launch
                }
                val label = _musicState.value.prompt.trim().take(28).ifBlank { asset.modelId }
                bgMusicPcm = pcm
                _projectEditorState.update { it.copy(bgMusicLabel = label, customAmbienceId = null) }
                notify("Attached Music Lab track: $label")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Failed to attach track: ${e.localizedMessage}")
            }
        }
    }

    fun clearBgMusic() {
        bgMusicPcm = null
        _projectEditorState.update {
            it.copy(
                bgMusicLabel = null,
                ambienceBed = DramaAmbienceBed.NONE,
                customAmbienceId = null,
            )
        }
    }

    fun selectDramaAmbienceBed(bed: DramaAmbienceBed) {
        if (bed == DramaAmbienceBed.NONE) {
            bgMusicPcm = null
            _projectEditorState.update {
                it.copy(ambienceBed = DramaAmbienceBed.NONE, bgMusicLabel = null, customAmbienceId = null)
            }
            persistActiveProjectDramaSettings()
            notify("Ambient bed turned off")
            return
        }
        viewModelScope.launch {
            val pcm = withContext(Dispatchers.Default) { DramaSfxEngine.generateAmbienceBed(bed) }
            bgMusicPcm = pcm
            _projectEditorState.update {
                it.copy(
                    ambienceBed = bed,
                    bgMusicLabel = "Ambient: ${bed.label}",
                    customAmbienceId = null,
                )
            }
            persistActiveProjectDramaSettings()
            notify("Loaded ${bed.label} bed with auto-ducking")
        }
    }

    fun selectProjectCustomAmbience(item: CustomSoundItem?) {
        if (item == null) {
            clearBgMusic()
            notify("Custom ambience cleared")
            return
        }
        viewModelScope.launch {
            try {
                val file = File(item.filePath)
                if (!file.exists()) {
                    notify("Audio file missing from device library.")
                    return@launch
                }
                val pcm = withContext(Dispatchers.IO) { AudioDecoder.decodeFileToPcm(file) }
                if (pcm.samples.isEmpty()) {
                    notify("Could not decode custom ambience file.")
                    return@launch
                }
                bgMusicPcm = pcm
                _projectEditorState.update {
                    it.copy(
                        customAmbienceId = item.id,
                        ambienceBed = DramaAmbienceBed.NONE,
                        bgMusicLabel = "Custom: ${item.name}",
                    )
                }
                persistActiveProjectDramaSettings()
                notify("Loaded custom ambience: ${item.name}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Failed to load custom sound: ${e.localizedMessage}")
            }
        }
    }

    fun selectOpeningSfxSting(sting: DramaSfxSting) {
        _projectEditorState.update { it.copy(openingSting = sting) }
        persistActiveProjectDramaSettings()
        if (sting != DramaSfxSting.NONE) {
            notify("Opening SFX set to ${sting.label}")
        }
    }

    fun updateLineSfxSting(lineId: String, sting: DramaSfxSting) {
        _projectEditorState.update { current ->
            val updated = current.lineSfxStings.toMutableMap()
            if (sting == DramaSfxSting.NONE) updated.remove(lineId) else updated[lineId] = sting
            current.copy(lineSfxStings = updated)
        }
        persistActiveProjectDramaSettings()
    }

    fun updateSingleEmotionConfig(config: LineEmotionConfig) {
        _singleState.update { it.copy(emotionConfig = config) }
    }

    fun updateAudiogramWatermark(text: String) {
        _projectEditorState.update {
            it.copy(audiogramConfig = it.audiogramConfig.copy(watermarkText = text.take(32)))
        }
        persistActiveProjectDramaSettings()
    }

    fun previewDramaSfxSting(sting: DramaSfxSting) {
        if (sting == DramaSfxSting.NONE) return
        viewModelScope.launch {
            try {
                val outFile = File(ttsEngine.exportsDir, "sfx_preview_${sting.id}.wav")
                withContext(Dispatchers.IO) {
                    val pcm = DramaSfxEngine.generateSting(sting)
                    WavAudioProcessor.writeWav(outFile, pcm)
                }
                player.togglePlay(outFile.absolutePath, "SFX: ${sting.label}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("SFX preview failed: ${e.localizedMessage}")
            }
        }
    }

    fun selectDialogueAmbienceBed(bed: DramaAmbienceBed) {
        _dialogueState.update { it.copy(ambienceBed = bed, customAmbienceId = null) }
        if (bed != DramaAmbienceBed.NONE) {
            previewDramaAmbienceBed(bed)
            notify("Background scene: ${bed.label}")
        } else {
            player.stop()
            notify("Background scene turned off")
        }
    }

    fun selectDialogueOpeningSting(sting: DramaSfxSting) {
        _dialogueState.update { it.copy(openingSting = sting, customSfxId = null) }
        if (sting != DramaSfxSting.NONE) {
            previewDramaSfxSting(sting)
            notify("Opening SFX: ${sting.label}")
        }
    }

    fun updateDialogueAmbienceGain(gainDb: Float) {
        _dialogueState.update { it.copy(ambienceGainDb = gainDb.coerceIn(-30f, -2f)) }
    }

    fun previewDramaAmbienceBed(bed: DramaAmbienceBed) {
        if (bed == DramaAmbienceBed.NONE) return
        viewModelScope.launch {
            try {
                val outFile = File(ttsEngine.exportsDir, "ambience_preview_${bed.id}.wav")
                withContext(Dispatchers.IO) {
                    val pcm = DramaSfxEngine.generateAmbienceBed(bed, durationSec = 6f)
                    WavAudioProcessor.writeWav(outFile, pcm)
                }
                player.togglePlay(outFile.absolutePath, "Ambience: ${bed.label}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Ambience preview failed: ${e.localizedMessage}")
            }
        }
    }

    fun importCustomSound(context: Context, uri: Uri, isAmbience: Boolean) {
        viewModelScope.launch {
            try {
                val (file, name) = withContext(Dispatchers.IO) {
                    CustomSoundStore.copyUriToLibrary(context, uri)
                }
                val item = CustomSoundItem(
                    id = UUID.randomUUID().toString().take(8),
                    name = name,
                    filePath = file.absolutePath,
                    isAmbience = isAmbience,
                )
                val updated = listOf(item) + _customSounds.value
                _customSounds.value = updated
                favoritesPrefs.edit { putString(CustomSoundStore.PREFS_KEY, CustomSoundStore.serialize(updated)) }
                if (isAmbience) {
                    _dialogueState.update { it.copy(customAmbienceId = item.id, ambienceBed = DramaAmbienceBed.NONE) }
                } else {
                    _dialogueState.update { it.copy(customSfxId = item.id, openingSting = DramaSfxSting.NONE) }
                }
                notify("Imported ${if (isAmbience) "ambience" else "SFX"}: $name")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Could not import sound: ${e.localizedMessage}")
            }
        }
    }

    fun deleteCustomSound(id: String) {
        val target = _customSounds.value.firstOrNull { it.id == id }
        val updated = _customSounds.value.filterNot { it.id == id }
        _customSounds.value = updated
        favoritesPrefs.edit { putString(CustomSoundStore.PREFS_KEY, CustomSoundStore.serialize(updated)) }
        _dialogueState.update {
            it.copy(
                customAmbienceId = if (it.customAmbienceId == id) null else it.customAmbienceId,
                customSfxId = if (it.customSfxId == id) null else it.customSfxId,
            )
        }
        _projectEditorState.update {
            if (it.customAmbienceId == id) {
                bgMusicPcm = null
                it.copy(customAmbienceId = null, bgMusicLabel = null)
            } else it
        }
        if (target != null) {
            runCatching { File(target.filePath).delete() }
            notify("Removed ${target.name}")
        }
    }

    fun previewCustomSound(item: CustomSoundItem) {
        player.togglePlay(item.filePath, item.name)
    }

    fun selectDialogueCustomAmbience(item: CustomSoundItem?) {
        _dialogueState.update {
            it.copy(
                customAmbienceId = item?.id,
                ambienceBed = if (item != null) DramaAmbienceBed.NONE else it.ambienceBed,
            )
        }
    }

    fun selectDialogueCustomSfx(item: CustomSoundItem?) {
        _dialogueState.update {
            it.copy(
                customSfxId = item?.id,
                openingSting = if (item != null) DramaSfxSting.NONE else it.openingSting,
            )
        }
    }

    fun saveCustomCharacter(character: CustomCharacter) {
        val updated = listOf(character) + _customCharacters.value.filterNot { it.id == character.id }
        _customCharacters.value = updated
        favoritesPrefs.edit { putString(CustomCharacterStore.PREFS_KEY, CustomCharacterStore.serialize(updated)) }
        notify("Saved character: ${character.name}")
    }

    fun deleteCustomCharacter(id: String) {
        val target = _customCharacters.value.firstOrNull { it.id == id }
        val updated = _customCharacters.value.filterNot { it.id == id }
        _customCharacters.value = updated
        favoritesPrefs.edit { putString(CustomCharacterStore.PREFS_KEY, CustomCharacterStore.serialize(updated)) }
        if (target != null) notify("Deleted character: ${target.name}")
    }

    fun sendCustomCharacterToDialogue(character: CustomCharacter) {
        sendVoiceProfileToDialogue(character.toNeuralVoiceProfile())
    }

    fun importCustomCharactersJson(rawJson: String) {
        val parsed = CustomCharacterStore.deserialize(rawJson)
        if (parsed.isEmpty()) {
            notify("No valid custom characters found in JSON file.")
            return
        }
        val (merged, added, updated) = CustomCharacterStore.mergeImported(_customCharacters.value, parsed)
        _customCharacters.value = merged
        favoritesPrefs.edit { putString(CustomCharacterStore.PREFS_KEY, CustomCharacterStore.serialize(merged)) }
        notify("Imported characters: $added added, $updated updated")
    }

    fun updateAudiogramAspectRatio(ratio: AudiogramAspectRatio) {
        _projectEditorState.update {
            it.copy(audiogramConfig = it.audiogramConfig.copy(aspectRatio = ratio))
        }
        persistActiveProjectDramaSettings()
    }

    fun updateAudiogramVisualMode(mode: AudiogramVisualMode) {
        _projectEditorState.update {
            it.copy(audiogramConfig = it.audiogramConfig.copy(visualMode = mode))
        }
        persistActiveProjectDramaSettings()
    }

    fun updateAudiogramCaptionPosition(pos: AudiogramCaptionPosition) {
        _projectEditorState.update {
            it.copy(audiogramConfig = it.audiogramConfig.copy(captionPosition = pos))
        }
        persistActiveProjectDramaSettings()
    }

    fun pickAudiogramCoverUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val outFile = File(ttsEngine.exportsDir, "audiogram_cover.jpg")
                val copied = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                        true
                    } ?: false
                }
                if (!copied) {
                    notify("Could not read selected cover image.")
                    return@launch
                }
                val label = queryDisplayName(uri) ?: "Cover Image"
                _projectEditorState.update {
                    it.copy(
                        audiogramConfig = it.audiogramConfig.copy(coverImagePath = outFile.absolutePath),
                        audiogramCoverLabel = label,
                    )
                }
                persistActiveProjectDramaSettings()
                notify("Cover image ready for MP4 export")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Cover load failed: ${e.localizedMessage}")
            }
        }
    }

    fun clearAudiogramCover() {
        _projectEditorState.update {
            it.copy(
                audiogramConfig = it.audiogramConfig.copy(coverImagePath = null),
                audiogramCoverLabel = null,
            )
        }
        persistActiveProjectDramaSettings()
    }

    private fun persistActiveProjectDramaSettings() {
        val projectId = _openProjectId.value ?: return
        val s = _projectEditorState.value
        val sfxJson = JSONObject().apply {
            s.lineSfxStings.forEach { (lineId, sting) -> put(lineId, sting.id) }
        }
        val root = JSONObject().apply {
            put("ambienceBed", s.ambienceBed.id)
            put("openingSting", s.openingSting.id)
            put("bgMusicGainDb", s.bgMusicGainDb.toDouble())
            put("bgDuckDepthDb", s.bgDuckDepthDb.toDouble())
            put("aspectRatio", s.audiogramConfig.aspectRatio.id)
            put("visualMode", s.audiogramConfig.visualMode.id)
            put("captionPosition", s.audiogramConfig.captionPosition.id)
            put("watermarkText", s.audiogramConfig.watermarkText)
            put("coverImagePath", s.audiogramConfig.coverImagePath.orEmpty())
            put("coverLabel", s.audiogramCoverLabel.orEmpty())
            put("lineSfx", sfxJson)
        }
        favoritesPrefs.edit { putString("drama_settings_$projectId", root.toString()) }
    }

    private fun loadProjectDramaSettings(projectId: String, rawMixPath: String?): ProjectEditorUiState {
        val raw = favoritesPrefs.getString("drama_settings_$projectId", null)
            ?: return ProjectEditorUiState(rawMixPath = rawMixPath)
        return runCatching {
            val root = JSONObject(raw)
            val bed = DramaAmbienceBed.fromId(root.optString("ambienceBed"))
            val opening = DramaSfxSting.fromId(root.optString("openingSting"))
            val ratioId = root.optString("aspectRatio")
            val ratio = AudiogramAspectRatio.entries.firstOrNull { it.id == ratioId } ?: AudiogramAspectRatio.PORTRAIT_9_16
            val modeId = root.optString("visualMode")
            val mode = AudiogramVisualMode.entries.firstOrNull { it.id == modeId } ?: AudiogramVisualMode.FFT_SPECTRUM
            val posId = root.optString("captionPosition")
            val pos = AudiogramCaptionPosition.entries.firstOrNull { it.id == posId } ?: AudiogramCaptionPosition.BOTTOM
            val coverPath = root.optString("coverImagePath").takeIf { it.isNotBlank() && File(it).exists() }
            val coverLabel = root.optString("coverLabel").takeIf { it.isNotBlank() && coverPath != null }
            val sfxMap = mutableMapOf<String, DramaSfxSting>()
            val sfxObj = root.optJSONObject("lineSfx")
            sfxObj?.keys()?.forEach { key ->
                val sting = DramaSfxSting.fromId(sfxObj.optString(key))
                if (sting != DramaSfxSting.NONE) sfxMap[key] = sting
            }
            ProjectEditorUiState(
                rawMixPath = rawMixPath,
                ambienceBed = bed,
                bgMusicLabel = if (bed != DramaAmbienceBed.NONE) "Ambient: ${bed.label}" else null,
                openingSting = opening,
                lineSfxStings = sfxMap,
                bgMusicGainDb = root.optDouble("bgMusicGainDb", -10.0).toFloat().coerceIn(-30f, 0f),
                bgDuckDepthDb = root.optDouble("bgDuckDepthDb", -12.0).toFloat().coerceIn(-24f, 0f),
                audiogramConfig = AudiogramExportConfig(
                    aspectRatio = ratio,
                    visualMode = mode,
                    captionPosition = pos,
                    coverImagePath = coverPath,
                    watermarkText = root.optString("watermarkText").take(32),
                ),
                audiogramCoverLabel = coverLabel,
            )
        }.getOrElse { ProjectEditorUiState(rawMixPath = rawMixPath) }
    }

    fun launchDramaTemplate(templateId: String) {
        selectTab(StudioTab.DIALOGUE)
        loadDialogueTemplate(templateId)
    }

    fun updateBgMusicGain(gainDb: Float) {
        _projectEditorState.update { it.copy(bgMusicGainDb = gainDb.coerceIn(-30f, 0f)) }
        persistActiveProjectDramaSettings()
    }

    fun updateBgDuckDepth(depthDb: Float) {
        _projectEditorState.update { it.copy(bgDuckDepthDb = depthDb.coerceIn(-24f, 0f)) }
        persistActiveProjectDramaSettings()
    }

    private fun scheduleProjectCloudSync(projectId: String) {
        projectSyncJobs[projectId]?.cancel()
        projectSyncJobs[projectId] = viewModelScope.launch {
            delay(700L)
            syncProjectToCloud(projectId)
        }
    }

    private suspend fun syncProjectToCloud(projectId: String) {
        if (Firebase.auth.currentUser == null) return
        val proj = repository.getAllProjectsOnce().firstOrNull { it.id == projectId } ?: return
        val lines = repository.getLinesOnce(projectId)
        val rules = repository.getRulesOnce(projectId)
        _cloudSyncState.update { it.copy(phase = CloudSyncPhase.SYNCING) }
        val result = cloudRepo.upsertProject(
            projectId = proj.id,
            name = proj.name,
            lineCount = lines.size.toLong(),
            durationMs = proj.lastMixDurationMs,
            speakerGainsJson = proj.speakerGainsJson,
            linesJson = StudioBackupManager.serializeLines(
                lines = lines,
                emotions = _lineEmotions.value,
                masteringStages = _lineMasteringStages.value,
            ),
            rulesJson = StudioBackupManager.serializeRules(rules),
        )
        if (result.isSuccess) {
            knownCloudProjectIds.add(proj.id)
            _cloudSyncState.update {
                it.copy(
                    phase = CloudSyncPhase.SYNCED,
                    lastSyncedAtMs = System.currentTimeMillis(),
                    cloudProjectCount = knownCloudProjectIds.size,
                    errorMessage = null,
                )
            }
        } else {
            _cloudSyncState.update {
                it.copy(
                    phase = CloudSyncPhase.ERROR,
                    errorMessage = result.exceptionOrNull()?.localizedMessage ?: "Project cloud sync failed.",
                )
            }
        }
    }

    fun syncFromCloud() {
        viewModelScope.launch {
            _cloudSyncState.update { it.copy(phase = CloudSyncPhase.SYNCING, errorMessage = null) }
            try {
                // 1. Fetch current remote snapshots
                val remoteProjects = cloudRepo.fetchProjectsOnce()
                val remotePresets = cloudRepo.fetchPresetsOnce()
                val remoteEmbeddings = cloudRepo.fetchEmbeddingsOnce()
                val remoteSpeakerModels = cloudRepo.fetchSpeakerModelsOnce()
                val remoteProjIds = remoteProjects.mapNotNull { it.id.ifBlank { null } }.toSet()
                val remotePresetIds = remotePresets.mapNotNull { it.id.ifBlank { null } }.toSet()
                val remoteEmbedIds = remoteEmbeddings.mapNotNull { it.id.ifBlank { null } }.toSet()
                val remoteModelIds = remoteSpeakerModels.mapNotNull { it.id.ifBlank { null } }.toSet()

                // 2. Push any local-only projects, custom presets, embeddings & speaker models created offline
                var pushedCount = 0
                repository.getAllProjectsOnce().filter { it.id !in remoteProjIds }.forEach { localProj ->
                    syncProjectToCloud(localProj.id)
                    pushedCount++
                }
                repository.getAllCustomPresetsOnce().filter { it.id !in remotePresetIds }.forEach { p ->
                    val res = cloudRepo.upsertPreset(
                        presetId = p.id,
                        name = p.name,
                        description = p.description,
                        voiceId = p.voiceId.orEmpty(),
                        preferredLocale = p.preferredLocale,
                        ratePercent = p.ratePercent,
                        pitchPercent = p.pitchPercent,
                        volumePercent = p.volumePercent,
                    )
                    if (res.isSuccess) {
                        knownCloudPresetIds.add(p.id)
                        pushedCount++
                    }
                }
                _savedVoiceEmbeddings.value.filter { it.id !in remoteEmbedIds }.forEach { emb ->
                    val singleJson = VoiceSampleAnalyzer.serializeProfiles(listOf(emb))
                        .removePrefix("[")
                        .removeSuffix("]")
                    val res = cloudRepo.upsertEmbedding(
                        embeddingId = emb.id,
                        label = emb.label,
                        embeddingHash = emb.embeddingHash,
                        qualityScore = emb.qualityScore,
                        profileJson = singleJson,
                    )
                    if (res.isSuccess) {
                        knownCloudEmbeddingIds.add(emb.id)
                        pushedCount++
                    }
                }
                _savedSpeakerModels.value.filter { it.id !in remoteModelIds }.forEach { model ->
                    val res = cloudRepo.upsertSpeakerModel(
                        modelId = model.id,
                        name = model.name,
                        similarityScore = model.similarityScore,
                        sampleCount = model.sampleCount,
                        version = model.version,
                        modelJson = VoiceCloningEngine.serializeSingleModel(model),
                    )
                    if (res.isSuccess) {
                        knownCloudSpeakerModelIds.add(model.id)
                        pushedCount++
                    }
                }

                // 3. Apply all remote projects, presets, embeddings, and speaker models
                applyRemoteProjectsSnapshot(remoteProjects, forceOverwrite = true)
                var restoredPresets = 0
                remotePresets.forEach { cp ->
                    val presetId = cp.id.ifBlank { return@forEach }
                    repository.upsertPresetEntity(
                        CustomPresetEntity(
                            id = presetId,
                            name = cp.name.ifBlank { "Cloud Preset" },
                            description = cp.description,
                            voiceId = cp.voiceId,
                            preferredLocale = cp.preferredLocale.ifBlank { "en-US" },
                            ratePercent = cp.ratePercent.toInt(),
                            pitchPercent = cp.pitchPercent.toInt(),
                            volumePercent = cp.volumePercent.toInt(),
                        ),
                    )
                    knownCloudPresetIds.add(presetId)
                    restoredPresets++
                }
                applyRemoteEmbeddingsSnapshot(remoteEmbeddings)
                applyRemoteSpeakerModelsSnapshot(remoteSpeakerModels)

                val totalProjects = repository.getAllProjectsOnce().size
                _cloudSyncState.update {
                    it.copy(
                        phase = CloudSyncPhase.SYNCED,
                        lastSyncedAtMs = System.currentTimeMillis(),
                        cloudProjectCount = totalProjects,
                        cloudPresetCount = knownCloudPresetIds.size,
                        cloudEmbeddingCount = knownCloudEmbeddingIds.size,
                        cloudSpeakerModelCount = knownCloudSpeakerModelIds.size,
                        errorMessage = null,
                    )
                }
                notify("Synced · $totalProjects projects, $restoredPresets presets & ${remoteSpeakerModels.size} clones")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _cloudSyncState.update {
                    it.copy(
                        phase = CloudSyncPhase.ERROR,
                        errorMessage = e.localizedMessage ?: "Cloud sync failed.",
                    )
                }
                notify("Cloud sync failed: ${e.localizedMessage}")
            }
        }
    }

    fun exportBackupJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    val projs = repository.getAllProjectsOnce().map { p ->
                        Triple(p, repository.getLinesOnce(p.id), repository.getRulesOnce(p.id))
                    }
                    val presets = repository.getAllCustomPresetsOnce()
                    StudioBackupManager.exportFullBackupJson(
                        projects = projs,
                        presets = presets,
                        emotions = _lineEmotions.value,
                        masteringStages = _lineMasteringStages.value,
                        globalPronunciationRules = _globalPronunciationRules.value,
                        livePhrasebook = _livePhrasebook.value,
                        clonedModels = _savedSpeakerModels.value,
                    )
                }
                onReady(json)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Export failed: ${e.localizedMessage}")
            }
        }
    }

    fun importBackupUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val backup = withContext(Dispatchers.IO) {
                    val raw = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("Could not read backup file.")
                    StudioBackupManager.parseFullBackupJson(raw)
                }
                backup.projects.forEach { (proj, lines, rules) ->
                    repository.upsertProjectEntity(proj)
                    repository.replaceProjectLinesAndRules(proj.id, lines, rules)
                    launch { syncProjectToCloud(proj.id) }
                }
                backup.presets.forEach { p ->
                    repository.upsertPresetEntity(
                        CustomPresetEntity(
                            id = p.id,
                            name = p.name,
                            description = p.description,
                            voiceId = p.voiceId.orEmpty(),
                            preferredLocale = p.preferredLocale,
                            ratePercent = p.ratePercent,
                            pitchPercent = p.pitchPercent,
                            volumePercent = p.volumePercent,
                        ),
                    )
                    launch {
                        cloudRepo.upsertPreset(
                            presetId = p.id,
                            name = p.name,
                            description = p.description,
                            voiceId = p.voiceId.orEmpty(),
                            preferredLocale = p.preferredLocale,
                            ratePercent = p.ratePercent,
                            pitchPercent = p.pitchPercent,
                            volumePercent = p.volumePercent,
                        )
                    }
                }
                if (backup.globalPronunciationRules.isNotEmpty()) {
                    val mergedRules = GlobalPronunciationStore.mergeRules(
                        globalRules = _globalPronunciationRules.value,
                        projectRules = backup.globalPronunciationRules,
                    )
                    persistGlobalPronunciationRules(mergedRules)
                }
                if (backup.livePhrasebook.isNotEmpty()) {
                    val byKey = LinkedHashMap<String, LivePhraseEntry>()
                    (_livePhrasebook.value + backup.livePhrasebook).forEach { entry ->
                        val key = entry.translatedText.trim().lowercase()
                        val existing = byKey[key]
                        if (existing == null) {
                            byKey[key] = entry
                        } else if (entry.isFavorite && !existing.isFavorite) {
                            byKey[key] = existing.copy(isFavorite = true)
                        }
                    }
                    persistLivePhrasebook(byKey.values.sortedByDescending { it.createdAtMs })
                }
                if (backup.clonedModels.isNotEmpty()) {
                    val mergedModels = _savedSpeakerModels.value.associateBy { it.id }.toMutableMap()
                    backup.clonedModels.forEach { model -> mergedModels[model.id] = model }
                    val updatedList = mergedModels.values.sortedByDescending { it.updatedAtMs }
                    persistSavedSpeakerModels(updatedList)
                    if (Firebase.auth.currentUser != null) {
                        backup.clonedModels.forEach { model ->
                            launch {
                                runCatching {
                                    val res = cloudRepo.upsertSpeakerModel(
                                        modelId = model.id,
                                        name = model.name,
                                        similarityScore = model.similarityScore,
                                        sampleCount = model.sampleCount,
                                        version = model.version,
                                        modelJson = VoiceCloningEngine.serializeSingleModel(model),
                                    )
                                    if (res.isSuccess) knownCloudSpeakerModelIds.add(model.id)
                                }
                            }
                        }
                    }
                }
                val parts = buildList {
                    add("${backup.projects.size} projects")
                    add("${backup.presets.size} presets")
                    if (backup.globalPronunciationRules.isNotEmpty()) add("${backup.globalPronunciationRules.size} dict rules")
                    if (backup.livePhrasebook.isNotEmpty()) add("${backup.livePhrasebook.size} phrases")
                    if (backup.clonedModels.isNotEmpty()) add("${backup.clonedModels.size} clones")
                }
                notify("Imported ${parts.joinToString(", ")}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Import failed: ${e.localizedMessage}")
            }
        }
    }

    fun renderAndMixProject() {
        val project = activeProject.value ?: return
        val lines = activeProjectLines.value.filter { it.text.isNotBlank() }
        val rules = mergedPronunciationRules(activeProjectRules.value)
        if (lines.isEmpty()) {
            notify("Add at least one line with text.")
            return
        }
        if (_projectEditorState.value.isRendering) return

        val gains = StudioRepository.parseSpeakerGains(project.speakerGainsJson)
        viewModelScope.launch {
            _projectEditorState.update { it.copy(isRendering = true, statusText = "Preparing timeline…") }
            try {
                lines.forEachIndexed { idx, line ->
                    val emotion = _lineEmotions.value[line.id] ?: LineEmotionConfig()
                    val baseStage = _lineMasteringStages.value[line.id] ?: LineMasteringStage()
                    val cloneModel = _lineCloneModels.value[line.id]?.let { cid ->
                        _savedSpeakerModels.value.firstOrNull { it.id == cid }
                    }
                    val masteringStage = if (cloneModel != null) mergeCloneMasteringStage(baseStage, cloneModel) else baseStage
                    val sig = StudioRepository.computeLineSignature(line, rules, emotion, masteringStage)
                    val takeExists = !line.renderedTakePath.isNullOrBlank() && File(line.renderedTakePath).exists()
                    if (line.renderedSignature != sig || !takeExists) {
                        _projectEditorState.update {
                            it.copy(statusText = "Rendering line ${idx + 1}/${lines.size} (${line.speaker} · ${emotion.emotion.label})…")
                        }
                        val take = ttsEngine.synthesizeSingle(
                            text = line.text,
                            voiceId = line.voiceId,
                            ratePercent = line.ratePercent,
                            pitchPercent = line.pitchPercent,
                            volumePercent = line.volumePercent,
                            rules = rules,
                            speaker = line.speaker,
                            outputDir = ttsEngine.takesDir,
                            filePrefix = "take",
                            emotionConfig = emotion,
                            masteringStage = if (cloneModel != null) baseStage else masteringStage,
                        )
                        if (cloneModel != null) {
                            applyCloneDspToFile(take.audioPath, cloneModel)
                        }
                        repository.saveProjectLine(
                            line.copy(
                                renderedTakePath = take.audioPath,
                                renderedDurationMs = take.durationMs,
                                renderedSignature = sig,
                            ),
                        )
                    }
                }

                _projectEditorState.update { it.copy(statusText = "Mixing master track…") }
                val dialogueLines = lines.map {
                    val baseStage = _lineMasteringStages.value[it.id] ?: LineMasteringStage()
                    val cloneModel = _lineCloneModels.value[it.id]?.let { cid ->
                        _savedSpeakerModels.value.firstOrNull { m -> m.id == cid }
                    }
                    DialogueLine(
                        id = it.id,
                        speaker = it.speaker,
                        text = it.text,
                        voiceId = it.voiceId,
                        ratePercent = it.ratePercent,
                        pitchPercent = it.pitchPercent,
                        volumePercent = it.volumePercent,
                        pauseAfterMs = it.pauseAfterMs,
                        emotionConfig = _lineEmotions.value[it.id] ?: LineEmotionConfig(),
                        masteringStage = if (cloneModel != null) mergeCloneMasteringStage(baseStage, cloneModel) else baseStage,
                    )
                }
                val baseMixResult = ttsEngine.synthesizeMultiLine(
                    lines = dialogueLines,
                    speakerGainsDb = gains,
                    rules = rules,
                    mode = "project",
                    onProgress = { cur, total, speaker ->
                        _projectEditorState.update {
                            it.copy(statusText = "Mixing $cur/$total · $speaker")
                        }
                    },
                )
                val musicPcm = bgMusicPcm
                val editorSnap = _projectEditorState.value
                val afterMusicResult = if (musicPcm != null && musicPcm.samples.isNotEmpty()) {
                    _projectEditorState.update { it.copy(statusText = "Ducking ambient/music bed…") }
                    val (duckedPcm, duckedStats, duckedPeaks) = withContext(Dispatchers.IO) {
                        val masterFile = File(baseMixResult.audioPath)
                        val voicePcm = WavAudioProcessor.readWav(masterFile)
                        val (mixedPcm, stats) = WavAudioProcessor.mixBackgroundMusicWithDucking(
                            voicePcm = voicePcm,
                            musicPcm = musicPcm,
                            outputFile = masterFile,
                            musicGainDb = editorSnap.bgMusicGainDb,
                            duckDepthDb = editorSnap.bgDuckDepthDb,
                            clipCount = lines.size,
                        )
                        val peaks = WavAudioProcessor.extractWaveformPeaks(mixedPcm, 56)
                        Triple(mixedPcm, stats, peaks)
                    }
                    baseMixResult.copy(
                        mixStats = duckedStats,
                        waveformPeaks = duckedPeaks,
                        durationMs = ((duckedPcm.samples.size * 1000L) / duckedPcm.sampleRate).coerceAtLeast(baseMixResult.durationMs),
                    )
                } else {
                    baseMixResult
                }
                val hasPerLineSfx = editorSnap.lineSfxStings.isNotEmpty()
                val mixResult = if (editorSnap.openingSting != DramaSfxSting.NONE || hasPerLineSfx) {
                    _projectEditorState.update { it.copy(statusText = "Mixing drama SFX cues…") }
                    val (stungPcm, stungStats, stungPeaks) = withContext(Dispatchers.IO) {
                        val masterFile = File(afterMusicResult.audioPath)
                        var curPcm = WavAudioProcessor.readWav(masterFile)
                        if (editorSnap.openingSting != DramaSfxSting.NONE) {
                            val stingPcm = DramaSfxEngine.generateSting(editorSnap.openingSting)
                            curPcm = DramaSfxEngine.overlayStingOntoPcm(
                                basePcm = curPcm,
                                stingPcm = stingPcm,
                                gainDb = editorSnap.stingGainDb,
                                atOffsetMs = 0L,
                            )
                        }
                        if (hasPerLineSfx) {
                            val cueMap = afterMusicResult.cues
                            lines.forEachIndexed { idx, line ->
                                val lineSting = editorSnap.lineSfxStings[line.id]
                                if (lineSting != null && lineSting != DramaSfxSting.NONE) {
                                    val offsetMs = cueMap.getOrNull(idx)?.startMs ?: (idx * 2500L)
                                    val stingPcm = DramaSfxEngine.generateSting(lineSting)
                                    curPcm = DramaSfxEngine.overlayStingOntoPcm(
                                        basePcm = curPcm,
                                        stingPcm = stingPcm,
                                        gainDb = editorSnap.stingGainDb,
                                        atOffsetMs = offsetMs,
                                    )
                                }
                            }
                        }
                        WavAudioProcessor.writeWav(masterFile, curPcm)
                        val stats = WavAudioProcessor.computeStats(curPcm, lines.size)
                        val peaks = WavAudioProcessor.extractWaveformPeaks(curPcm, 56)
                        Triple(curPcm, stats, peaks)
                    }
                    afterMusicResult.copy(
                        mixStats = stungStats,
                        waveformPeaks = stungPeaks,
                        durationMs = ((stungPcm.samples.size * 1000L) / stungPcm.sampleRate).coerceAtLeast(afterMusicResult.durationMs),
                    )
                } else {
                    afterMusicResult
                }
                // Save unmastered raw mix copy for instant A/B comparison playback
                val rawMixFile = File(ttsEngine.exportsDir, "raw_${project.id}.wav")
                withContext(Dispatchers.IO) {
                    runCatching { File(mixResult.audioPath).copyTo(rawMixFile, overwrite = true) }
                }
                val masteredResult = applyMasteringToResult(
                    result = mixResult,
                    preset = editorSnap.masteringPreset,
                    target = editorSnap.loudnessTarget,
                    clipCount = lines.size,
                )
                repository.saveProject(
                    project.copy(
                        lastMixPath = masteredResult.audioPath,
                        lastMixSrt = masteredResult.srtContent,
                        lastMixVtt = masteredResult.vttContent,
                        lastMixDurationMs = masteredResult.durationMs,
                        lastPeakDbfs = masteredResult.mixStats.peakDbfs,
                        lastRmsDbfs = masteredResult.mixStats.rmsDbfs,
                    ),
                )
                val preview = lines.joinToString(" · ") { "${it.speaker}: ${it.text}" }
                val title = "Project: ${project.name}"
                repository.recordHistory(
                    result = masteredResult,
                    textPreview = preview,
                    title = title,
                )
                launch {
                    syncProjectToCloud(project.id)
                    cloudRepo.saveHistoryRecord(
                        itemId = masteredResult.id,
                        title = title,
                        textPreview = preview.take(500),
                        voiceLabel = masteredResult.voiceLabel,
                        mode = masteredResult.mode,
                        durationMs = masteredResult.durationMs,
                        wordCount = preview.split(Regex("\\s+")).count { it.isNotBlank() }.toLong(),
                    )
                }
                _projectEditorState.update {
                    it.copy(
                        activeMixResult = masteredResult,
                        rawMixPath = rawMixFile.takeIf { f -> f.exists() }?.absolutePath,
                        abModeRaw = false,
                        statusText = "",
                    )
                }
                player.playFile(masteredResult.audioPath, label = title)
                notify(
                    if (musicPcm != null && musicPcm.samples.isNotEmpty()) {
                        "Exported ducked mix (${TextAnalyzer.formatShortDuration(masteredResult.durationMs)})"
                    } else {
                        "Exported master mix (${TextAnalyzer.formatShortDuration(masteredResult.durationMs)})"
                    },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify(e.message ?: "Project mix failed.")
            } finally {
                _projectEditorState.update { it.copy(isRendering = false, statusText = "") }
            }
        }
    }

    // --------------------------------------------------------- History

    fun toggleFavoriteHistory(id: String) {
        val current = _favoriteHistoryIds.value
        val updated = if (id in current) current - id else current + id
        _favoriteHistoryIds.value = updated
        favoritesPrefs.edit { putStringSet("favorite_history_ids", updated) }
    }

    fun savePlaybackResumePosition(filePath: String, positionMs: Long) {
        if (filePath.isBlank()) return
        if (positionMs <= 1200L) {
            playbackResumePositions.remove(filePath)
        } else {
            playbackResumePositions[filePath] = positionMs
        }
        val obj = org.json.JSONObject()
        playbackResumePositions.forEach { (k, v) -> obj.put(k, v) }
        favoritesPrefs.edit { putString("playback_resume_map_json", obj.toString()) }
    }

    fun getResumePositionMs(filePath: String): Long = playbackResumePositions[filePath] ?: 0L

    fun togglePlayWithResume(filePath: String, label: String = "") {
        val resumeMs = playbackResumePositions[filePath] ?: 0L
        player.togglePlay(filePath, label, startPositionMs = resumeMs)
    }

    fun clearLastMergeChapters() {
        _lastMergeChapters.value = null
    }

    fun mergeHistoryEpisodes(
        selected: List<HistoryEntity>,
        transitionSting: DramaSfxSting = DramaSfxSting.NONE,
        includeIntroOutro: Boolean = false,
    ) {
        if (selected.size < 2) {
            notify("Select at least 2 audio renders to merge.")
            return
        }
        viewModelScope.launch {
            try {
                notify("Merging ${selected.size} episodes…")
                val ordered = selected.sortedBy { it.createdAtMs }
                val targetSr = WavAudioProcessor.TARGET_SAMPLE_RATE
                val gapSamples = (targetSr * 0.55).toInt()

                val outcome = withContext(Dispatchers.IO) {
                    val buffers = mutableListOf<ShortArray>()
                    val combinedCues = mutableListOf<SubtitleCue>()
                    val chapters = mutableListOf<String>()
                    var cursorMs = 0L
                    var totalChars = 0
                    var totalWords = 0

                    val introStingPcm = if (includeIntroOutro) {
                        val raw = DramaSfxEngine.generateSting(
                            if (transitionSting != DramaSfxSting.NONE) transitionSting else DramaSfxSting.BIRD_CHIRP,
                        )
                        WavAudioProcessor.resample(raw, targetSr)
                    } else null

                    val partTransitionPcm = if (transitionSting != DramaSfxSting.NONE) {
                        val raw = DramaSfxEngine.generateSting(transitionSting)
                        WavAudioProcessor.resample(raw, targetSr)
                    } else null

                    if (introStingPcm != null && introStingPcm.samples.isNotEmpty()) {
                        chapters += "00:00 সূচনা (Intro)"
                        buffers += introStingPcm.samples
                        cursorMs += introStingPcm.durationMs
                        buffers += ShortArray((targetSr * 0.3).toInt())
                        cursorMs += 300L
                    }

                    ordered.forEachIndexed { idx, item ->
                        val file = File(item.audioPath)
                        if (!file.exists()) return@forEachIndexed
                        val rawPcm = WavAudioProcessor.readWav(file)
                        if (rawPcm.samples.isEmpty()) return@forEachIndexed
                        val aligned = WavAudioProcessor.resample(rawPcm, targetSr)

                        chapters += "${formatChapterTimestamp(cursorMs)} পর্ব ${idx + 1}: ${item.title.take(40)}"
                        buffers += aligned.samples
                        val clipDurationMs = aligned.durationMs

                        val parsedCues = TextAnalyzer.parseSrt(item.srtContent)
                        if (parsedCues.isNotEmpty()) {
                            parsedCues.forEach { c ->
                                combinedCues += c.copy(
                                    startMs = c.startMs + cursorMs,
                                    endMs = c.endMs + cursorMs,
                                )
                            }
                        } else if (item.textPreview.isNotBlank()) {
                            combinedCues += SubtitleCue(
                                startMs = cursorMs,
                                endMs = cursorMs + clipDurationMs.coerceAtLeast(500L),
                                text = item.textPreview.trim(),
                                speaker = item.title,
                            )
                        }

                        totalChars += item.charCount
                        totalWords += item.wordCount
                        cursorMs += clipDurationMs

                        if (idx < ordered.lastIndex) {
                            if (partTransitionPcm != null && partTransitionPcm.samples.isNotEmpty()) {
                                buffers += ShortArray((targetSr * 0.25).toInt())
                                cursorMs += 250L
                                buffers += partTransitionPcm.samples
                                cursorMs += partTransitionPcm.durationMs
                                buffers += ShortArray((targetSr * 0.25).toInt())
                                cursorMs += 250L
                            } else {
                                buffers += ShortArray(gapSamples)
                                cursorMs += 550L
                            }
                        }
                    }

                    if (introStingPcm != null && introStingPcm.samples.isNotEmpty()) {
                        buffers += ShortArray((targetSr * 0.35).toInt())
                        cursorMs += 350L
                        chapters += "${formatChapterTimestamp(cursorMs)} সমাপ্তি (Outro)"
                        buffers += introStingPcm.samples
                        cursorMs += introStingPcm.durationMs
                    }

                    val totalSamples = buffers.sumOf { it.size }
                    if (totalSamples == 0) return@withContext null

                    val stitched = ShortArray(totalSamples)
                    var writeOffset = 0
                    buffers.forEach { chunk ->
                        chunk.copyInto(stitched, destinationOffset = writeOffset)
                        writeOffset += chunk.size
                    }

                    val masterPcm = WavPcmData(targetSr, stitched)
                    val id = "ep_${UUID.randomUUID().toString().take(8)}"
                    val outFile = File(ttsEngine.exportsDir, "full_episode_$id.wav")
                    WavAudioProcessor.writeWav(outFile, masterPcm)

                    val srt = TextAnalyzer.formatSrt(combinedCues)
                    val vtt = TextAnalyzer.formatVtt(combinedCues)
                    val stats = WavAudioProcessor.computeStats(masterPcm, 0)
                    val peaks = WavAudioProcessor.extractWaveformPeaks(masterPcm, 56)

                    SynthesisResult(
                        id = id,
                        audioPath = outFile.absolutePath,
                        durationMs = masterPcm.durationMs,
                        charCount = totalChars,
                        wordCount = totalWords,
                        voiceLabel = "${ordered.size} Episodes Merged",
                        cues = combinedCues,
                        srtContent = srt,
                        vttContent = vtt,
                        waveformPeaks = peaks,
                        mixStats = stats,
                        mode = "project",
                    ) to chapters.joinToString("\n")
                }

                if (outcome == null) {
                    notify("Selected audio files could not be read.")
                    return@launch
                }
                val (result, chapterText) = outcome
                _lastMergeChapters.value = chapterText
                val mergedTitle = "Full Episode (${ordered.size} parts)"
                val preview = "YouTube Chapters:\n$chapterText"
                repository.recordHistory(result, preview, mergedTitle)
                player.playFile(result.audioPath, mergedTitle)
                notify("Merged ${ordered.size} episodes + YouTube chapters")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Episode merge failed: ${e.localizedMessage}")
            }
        }
    }

    private fun formatChapterTimestamp(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0) {
            String.format(java.util.Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
        }
    }

    // --------------------------------------------------------- YouTube & Reels Publishing Kit

    fun openPublishingKit(title: String, sourceScript: String) {
        _publishingKitState.value = PublishingKitUiState(
            isVisible = true,
            sourceTitle = title.ifBlank { "Audio Story" },
            sourceScript = sourceScript,
            preferBengali = sourceScript.any { it in '\u0980'..'\u09FF' } || title.any { it in '\u0980'..'\u09FF' },
        )
    }

    fun dismissPublishingKit() {
        _publishingKitState.update { it.copy(isVisible = false) }
    }

    fun updatePublishingKitLanguage(preferBengali: Boolean) {
        _publishingKitState.update { it.copy(preferBengali = preferBengali) }
    }

    fun updatePublishingKitAspect(isLandscape: Boolean) {
        _publishingKitState.update { it.copy(isLandscapeThumb = isLandscape) }
    }

    fun generatePublishingKitMetadata() {
        val cur = _publishingKitState.value
        if (cur.isGeneratingMetadata) return
        viewModelScope.launch {
            _publishingKitState.update { it.copy(isGeneratingMetadata = true, errorMessage = null) }
            try {
                val kit = aiService.generatePublishingKit(
                    title = cur.sourceTitle,
                    scriptOrSummary = cur.sourceScript.ifBlank { cur.sourceTitle },
                    preferBengali = cur.preferBengali,
                )
                _publishingKitState.update { it.copy(result = kit) }
                notify("Publishing kit ready (${kit.modelId})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _publishingKitState.update { it.copy(errorMessage = e.localizedMessage ?: "Failed to generate metadata.") }
            } finally {
                _publishingKitState.update { it.copy(isGeneratingMetadata = false) }
            }
        }
    }

    fun generatePublishingKitThumbnail() {
        val cur = _publishingKitState.value
        if (cur.isGeneratingThumbnail) return
        viewModelScope.launch {
            _publishingKitState.update { it.copy(isGeneratingThumbnail = true, errorMessage = null) }
            try {
                val prompt = buildString {
                    append("Cinematic, vibrant, high-contrast YouTube thumbnail artwork with zero text overlays or letters. ")
                    append("Theme: ${cur.sourceTitle}. ")
                    append("Story mood: ${cur.sourceScript.take(260)}. ")
                    append("Warm atmospheric storytelling lighting, rich depth of field, clean composition.")
                }
                val (bmp, modelId) = aiService.generateSceneImage(
                    prompt = prompt,
                    inputBitmap = null,
                    isLandscape = cur.isLandscapeThumb,
                )
                val savedPath = withContext(Dispatchers.IO) {
                    val dir = File(appContext.cacheDir, "shared_media").apply { mkdirs() }
                    val f = File(dir, "pubkit_thumb_${System.currentTimeMillis()}.png")
                    java.io.FileOutputStream(f).use { out ->
                        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 95, out)
                    }
                    f.absolutePath
                }
                _publishingKitState.update {
                    it.copy(thumbnailBitmap = bmp, thumbnailFilePath = savedPath)
                }
                notify("Thumbnail generated ($modelId)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _publishingKitState.update { it.copy(errorMessage = e.localizedMessage ?: "Failed to generate thumbnail.") }
            } finally {
                _publishingKitState.update { it.copy(isGeneratingThumbnail = false) }
            }
        }
    }

    // --------------------------------------------------------- Voice Morph, Script Vault, Splitter & Polisher

    fun updateSingleVoiceMorph(effect: VoiceMorphEffect) {
        _singleState.update { it.copy(voiceMorph = effect) }
    }

    fun polishSinglePacing() {
        val current = _singleState.value.text
        if (current.isBlank()) {
            notify("Enter text to polish punctuation and pacing.")
            return
        }
        val res = BanglaPacingPolisher.polishText(current)
        _singleState.update { it.copy(text = res.polishedText) }
        notify(
            if (res.changesCount > 0) "Polished pacing & punctuation (${res.changesCount} fixes)"
            else "Pacing and punctuation already look crisp!",
        )
    }

    fun polishDialoguePacing() {
        val state = _dialogueState.value
        val defaultVoice = _singleState.value.selectedVoiceId.ifBlank { ttsEngine.resolveVoiceId("bn-BD") }
        val parsed = TextAnalyzer.parseDialogueScript(state.script, defaultVoice, state.speakerVoices)
        if (parsed.isEmpty()) {
            notify("Add dialogue lines to polish pacing.")
            return
        }
        val (polished, changes) = BanglaPacingPolisher.polishDialogueLines(parsed)
        val formatted = TextAnalyzer.formatDialogueScript(polished)
        if (formatted != state.script) {
            pushDialogueUndoSnapshot(state.script)
            _dialogueState.update { it.copy(script = formatted) }
        }
        notify(
            if (changes > 0) "Polished pauses & punctuation ($changes adjustments)"
            else "Dialogue pacing already looks balanced!",
        )
    }

    fun insertSoundboardStingIntoDialogue(sting: DramaSfxSting) {
        val state = _dialogueState.value
        val defaultVoice = _singleState.value.selectedVoiceId.ifBlank { ttsEngine.resolveVoiceId("bn-BD") }
        val parsed = TextAnalyzer.parseDialogueScript(state.script, defaultVoice, state.speakerVoices).toMutableList()
        if (parsed.isEmpty()) {
            _dialogueState.update { it.copy(openingSting = sting, customSfxId = null) }
            notify("Set ${sting.label} as opening SFX")
            return
        }
        val lastIdx = parsed.lastIndex
        parsed[lastIdx] = parsed[lastIdx].copy(sfxStingId = sting.id)
        pushDialogueUndoSnapshot(state.script)
        _dialogueState.update { it.copy(script = TextAnalyzer.formatDialogueScript(parsed)) }
        notify("Attached ${sting.label} cue to line ${lastIdx + 1}")
    }

    fun saveScriptVaultItem(title: String, body: String, category: VaultCategory, isDialogue: Boolean) {
        val item = ScriptVaultItem(title = title.trim(), body = body.trim(), category = category, isDialogue = isDialogue)
        val updated = listOf(item) + _scriptVaultItems.value
        _scriptVaultItems.value = updated
        favoritesPrefs.edit { putString(ScriptVaultStore.PREFS_KEY, ScriptVaultStore.serialize(updated)) }
        notify("Saved \"${item.title}\" to Script Vault")
    }

    fun saveChaptersToVault(chapters: List<SplitChapter>, category: VaultCategory) {
        if (chapters.isEmpty()) return
        val added = chapters.map { ch ->
            ScriptVaultItem(title = ch.title, body = ch.content, category = category, isDialogue = false)
        }
        val updated = added + _scriptVaultItems.value
        _scriptVaultItems.value = updated
        favoritesPrefs.edit { putString(ScriptVaultStore.PREFS_KEY, ScriptVaultStore.serialize(updated)) }
        notify("Saved ${added.size} episode(s) to Script Vault")
    }

    fun deleteScriptVaultItem(id: String) {
        val updated = _scriptVaultItems.value.filterNot { it.id == id }
        _scriptVaultItems.value = updated
        favoritesPrefs.edit { putString(ScriptVaultStore.PREFS_KEY, ScriptVaultStore.serialize(updated)) }
        notify("Removed from Script Vault")
    }

    fun loadVaultItemToStudio(item: ScriptVaultItem) {
        _singleState.update { it.copy(text = item.body) }
        _selectedTab.value = StudioTab.STUDIO
        notify("Opened \"${item.title}\" in Single Studio")
    }

    fun loadVaultItemToDialogue(item: ScriptVaultItem) {
        pushDialogueUndoSnapshot(_dialogueState.value.script)
        val scriptText = if (item.body.contains(':') && item.body.contains('[')) {
            item.body
        } else {
            val lines = item.body.lines().map { it.trim() }.filter { it.isNotEmpty() }
            lines.mapIndexed { idx, line ->
                val spk = if (idx % 2 == 0) "Narrator" else "Speaker 2"
                "[$spk]: $line"
            }.joinToString("\n")
        }
        _dialogueState.update { it.copy(script = scriptText) }
        _selectedTab.value = StudioTab.DIALOGUE
        notify("Opened \"${item.title}\" in Dialogue Lab")
    }

    fun loadSplitChapterToStudio(chapter: SplitChapter) {
        _singleState.update { it.copy(text = chapter.content) }
        _selectedTab.value = StudioTab.STUDIO
        notify("Loaded ${chapter.title} into Single Studio")
    }

    fun loadSplitChapterToDialogue(chapter: SplitChapter) {
        pushDialogueUndoSnapshot(_dialogueState.value.script)
        val formatted = chapter.content.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { idx, line ->
                if (line.startsWith("[") && line.contains("]:")) line
                else "[${if (idx % 2 == 0) "Narrator" else "Character"}]: $line"
            }.joinToString("\n")
        _dialogueState.update { it.copy(script = formatted) }
        _selectedTab.value = StudioTab.DIALOGUE
        notify("Loaded ${chapter.title} into Dialogue Lab")
    }

    // --------------------------------------------------------- Chapter 26 Creator Suite

    fun convertSingleBanglaNumbers() {
        val current = _singleState.value.text
        if (current.isBlank()) {
            notify("Enter text with numbers or abbreviations to convert.")
            return
        }
        val res = BanglaNumberToWords.convertText(current)
        _singleState.update { it.copy(text = res.convertedText) }
        notify(
            if (res.replacementsCount > 0) "Converted ${res.replacementsCount} number(s)/abbr(s) to spoken words"
            else "No convertible numbers or abbreviations found.",
        )
    }

    fun convertDialogueBanglaNumbers() {
        val state = _dialogueState.value
        if (state.script.isBlank()) {
            notify("Add dialogue lines before converting numbers.")
            return
        }
        var totalFixes = 0
        val converted = state.script.lines().joinToString("\n") { line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("[") && trimmed.contains("]:")) {
                val splitIdx = trimmed.indexOf("]:")
                val prefix = trimmed.substring(0, splitIdx + 2)
                val body = trimmed.substring(splitIdx + 2)
                val res = BanglaNumberToWords.convertText(body)
                totalFixes += res.replacementsCount
                "$prefix ${res.convertedText.trim()}"
            } else {
                val res = BanglaNumberToWords.convertText(line)
                totalFixes += res.replacementsCount
                res.convertedText
            }
        }
        if (converted != state.script) {
            pushDialogueUndoSnapshot(state.script)
            _dialogueState.update { it.copy(script = converted) }
        }
        notify(
            if (totalFixes > 0) "Converted $totalFixes number(s)/abbr(s) while preserving tags"
            else "No convertible numbers found in dialogue.",
        )
    }

    fun startBatchRenderChapters(chapters: List<SplitChapter>) {
        if (chapters.isEmpty() || _batchQueueState.value.isRunning) return
        val singleSnap = _singleState.value
        val voiceId = singleSnap.selectedVoiceId.ifBlank { ttsEngine.resolveVoiceId("bn-BD") }
        val rules = _globalPronunciationRules.value
        batchRenderJob?.cancel()
        batchRenderJob = viewModelScope.launch {
            var completed = 0
            try {
                chapters.forEachIndexed { idx, ch ->
                    _batchQueueState.value = BatchQueueUiState(
                        isRunning = true,
                        currentIndex = idx + 1,
                        totalCount = chapters.size,
                        currentTitle = ch.title,
                    )
                    val base = ttsEngine.synthesizeSingle(
                        text = ch.content,
                        voiceId = voiceId,
                        ratePercent = singleSnap.ratePercent,
                        pitchPercent = singleSnap.pitchPercent,
                        volumePercent = singleSnap.volumePercent,
                        rules = rules,
                        filePrefix = "ep_${idx + 1}",
                        emotionConfig = singleSnap.emotionConfig,
                        acousticFilter = singleSnap.acousticFilter,
                        voiceMorph = singleSnap.voiceMorph,
                    )
                    val finalRes = applyMasteringToResult(
                        result = base,
                        preset = singleSnap.masteringPreset,
                        target = singleSnap.loudnessTarget,
                        clipCount = 1,
                    )
                    repository.recordHistory(
                        result = finalRes,
                        textPreview = ch.content,
                        title = ch.title,
                    )
                    completed++
                }
                notify("Batch render complete! Saved $completed episode(s) to History.")
            } catch (e: CancellationException) {
                notify("Batch render cancelled ($completed/${chapters.size} saved).")
                throw e
            } catch (e: Exception) {
                notify("Batch render stopped after $completed/${chapters.size}: ${e.localizedMessage}")
            } finally {
                _batchQueueState.value = BatchQueueUiState()
                batchRenderJob = null
            }
        }
    }

    fun cancelBatchRender() {
        batchRenderJob?.cancel()
        batchRenderJob = null
        _batchQueueState.value = BatchQueueUiState()
    }

    fun auditionVoiceCompare(
        sideLabel: String,
        sampleText: String,
        voiceId: String,
        filter: AcousticFilter,
        morph: VoiceMorphEffect,
    ) {
        if (_voiceCompareBusySide.value != null) return
        val clean = sampleText.trim().ifBlank { "নমস্কার! এটি ভয়েস তুলনার নমুনা।" }.take(200)
        viewModelScope.launch {
            _voiceCompareBusySide.value = sideLabel
            try {
                val res = ttsEngine.synthesizeSingle(
                    text = clean,
                    voiceId = voiceId,
                    ratePercent = _singleState.value.ratePercent,
                    pitchPercent = _singleState.value.pitchPercent,
                    volumePercent = _singleState.value.volumePercent,
                    rules = _globalPronunciationRules.value,
                    outputDir = File(appContext.cacheDir, "compare_tmp").apply { mkdirs() },
                    filePrefix = "cmp_${sideLabel.lowercase()}",
                    acousticFilter = filter,
                    voiceMorph = morph,
                )
                player.playFile(res.audioPath, label = "Compare $sideLabel · ${filter.label} / ${morph.label}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Audition failed: ${e.localizedMessage}")
            } finally {
                _voiceCompareBusySide.value = null
            }
        }
    }

    fun applyVoiceComparePreset(voiceId: String, filter: AcousticFilter, morph: VoiceMorphEffect) {
        _singleState.update {
            it.copy(
                selectedVoiceId = voiceId,
                acousticFilter = filter,
                voiceMorph = morph,
            )
        }
        notify("Applied voice + ${filter.label} + ${morph.label} to Studio")
    }

    fun generateTrailerScript(sourceStory: String, tone: String, preferBengali: Boolean) {
        val clean = sourceStory.trim()
        if (clean.isEmpty() || _trailerBuilderState.value.isGenerating) return
        viewModelScope.launch {
            _trailerBuilderState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val (script, modelId) = aiService.generateTrailerScript(
                    sourceStory = clean,
                    tone = tone,
                    preferBengali = preferBengali,
                )
                _trailerBuilderState.update {
                    it.copy(
                        isGenerating = false,
                        generatedScript = script,
                        usedModel = modelId,
                        errorMessage = null,
                    )
                }
                notify("Trailer ready ($modelId)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _trailerBuilderState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Failed to generate trailer script.",
                    )
                }
            }
        }
    }

    fun loadTrailerToStudio(script: String) {
        _singleState.update { it.copy(text = script.trim()) }
        _selectedTab.value = StudioTab.STUDIO
        notify("Loaded trailer into Single Studio")
    }

    fun loadTrailerToDialogue(script: String) {
        pushDialogueUndoSnapshot(_dialogueState.value.script)
        val formatted = script.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { idx, line ->
                if (line.startsWith("[") && line.contains("]:")) line
                else "[${if (idx % 2 == 0) "Narrator" else "Voice 2"}]: $line"
            }.joinToString("\n")
        _dialogueState.update { it.copy(script = formatted) }
        _selectedTab.value = StudioTab.DIALOGUE
        notify("Loaded trailer into Dialogue Lab")
    }

    fun exportStudioBackupJson(): String {
        return StudioBackupCodec.encode(
            StudioBackupBundle(
                customCharacters = _customCharacters.value,
                seriesTemplates = _mySeriesTemplates.value,
                scriptVaultItems = _scriptVaultItems.value,
                pronunciationRules = _globalPronunciationRules.value,
            ),
        )
    }

    fun importStudioBackupJson(rawJson: String): String {
        return try {
            val bundle = StudioBackupCodec.decode(rawJson)
            val (mergedChars, charAdded, charUpdated) = CustomCharacterStore.mergeImported(
                _customCharacters.value,
                bundle.customCharacters,
            )
            if (bundle.customCharacters.isNotEmpty()) {
                _customCharacters.value = mergedChars
                favoritesPrefs.edit { putString(CustomCharacterStore.PREFS_KEY, CustomCharacterStore.serialize(mergedChars)) }
            }

            val existingSeriesIds = _mySeriesTemplates.value.map { it.id }.toSet()
            val newSeries = bundle.seriesTemplates.filterNot { it.id in existingSeriesIds }
            if (newSeries.isNotEmpty()) {
                val mergedSeries = newSeries + _mySeriesTemplates.value
                _mySeriesTemplates.value = mergedSeries
                favoritesPrefs.edit { putString(MySeriesTemplateStore.PREFS_KEY, MySeriesTemplateStore.serialize(mergedSeries)) }
            }

            val existingVaultIds = _scriptVaultItems.value.map { it.id }.toSet()
            val newVault = bundle.scriptVaultItems.filterNot { it.id in existingVaultIds }
            if (newVault.isNotEmpty()) {
                val mergedVault = newVault + _scriptVaultItems.value
                _scriptVaultItems.value = mergedVault
                favoritesPrefs.edit { putString(ScriptVaultStore.PREFS_KEY, ScriptVaultStore.serialize(mergedVault)) }
            }

            val (mergedRules, ruleAdded, ruleUpdated) = GlobalPronunciationStore.mergeImportedRules(
                _globalPronunciationRules.value,
                bundle.pronunciationRules,
            )
            if (bundle.pronunciationRules.isNotEmpty()) {
                persistGlobalPronunciationRules(mergedRules)
            }

            "Restored backup: +${charAdded + charUpdated} chars, +${newSeries.size} series, +${newVault.size} vault, +${ruleAdded + ruleUpdated} rules"
        } catch (e: Exception) {
            "Invalid backup JSON: ${e.localizedMessage ?: "Parse error"}"
        }
    }

    // --------------------------------------------------------- Chapter 27 Pro Mastering, Script Doctor & Ideas

    fun applySingleProMasteringChain(preset: ProMasteringChainPreset) {
        val currentRes = _singleState.value.lastResult ?: return
        if (_singleState.value.isCleaningAudio) return
        viewModelScope.launch {
            _singleState.update { it.copy(isCleaningAudio = true) }
            try {
                val (updatedPcm, report) = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Audio file missing.")
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val (processed, rep) = ProMasteringChainEngine.process(raw, preset)
                    WavAudioProcessor.writeWav(wavFile, processed)
                    processed to rep
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(updatedPcm, 56) }
                val stats = WavAudioProcessor.computeStats(updatedPcm, clipCount = 1)
                _singleState.update {
                    it.copy(
                        isCleaningAudio = false,
                        lastResult = currentRes.copy(waveformPeaks = peaks, mixStats = stats),
                    )
                }
                player.playFile(currentRes.audioPath, label = "Mastered · ${preset.label}")
                notify("Applied ${preset.label} (De-Ess ${report.deEssEvents}, GR ${"%.1f".format(report.gainReductionDb)} dB)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _singleState.update { it.copy(isCleaningAudio = false) }
                notify("Mastering failed: ${e.localizedMessage}")
            }
        }
    }

    fun applyDialogueProMasteringChain(preset: ProMasteringChainPreset) {
        val currentRes = _dialogueState.value.lastResult ?: return
        if (_dialogueState.value.isApplyingProChain) return
        viewModelScope.launch {
            _dialogueState.update { it.copy(isApplyingProChain = true) }
            try {
                val (updatedPcm, report) = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Audio file missing.")
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val (processed, rep) = ProMasteringChainEngine.process(raw, preset)
                    WavAudioProcessor.writeWav(wavFile, processed)
                    processed to rep
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(updatedPcm, 56) }
                val stats = WavAudioProcessor.computeStats(updatedPcm, clipCount = 1)
                _dialogueState.update {
                    it.copy(
                        isApplyingProChain = false,
                        lastResult = currentRes.copy(waveformPeaks = peaks, mixStats = stats),
                    )
                }
                player.playFile(currentRes.audioPath, label = "Dialogue · ${preset.label}")
                notify("Applied ${preset.label} to dialogue (GR ${"%.1f".format(report.gainReductionDb)} dB)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _dialogueState.update { it.copy(isApplyingProChain = false) }
                notify("Dialogue mastering failed: ${e.localizedMessage}")
            }
        }
    }

    fun runScriptDoctor(script: String, targetDurationLabel: String, isDialogueMode: Boolean) {
        val clean = script.trim()
        if (clean.isEmpty() || _scriptDoctorState.value.isAnalyzing) return
        viewModelScope.launch {
            _scriptDoctorState.value = ScriptDoctorUiState(isAnalyzing = true, isDialogueMode = isDialogueMode)
            try {
                val res = aiService.analyzeScriptDoctor(
                    script = clean,
                    targetDurationLabel = targetDurationLabel,
                    preserveDialogueSyntax = isDialogueMode,
                )
                _scriptDoctorState.value = ScriptDoctorUiState(
                    isAnalyzing = false,
                    isDialogueMode = isDialogueMode,
                    result = res,
                )
                notify("Script Doctor ready · Score ${res.hookScore}/100")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _scriptDoctorState.value = ScriptDoctorUiState(
                    isAnalyzing = false,
                    isDialogueMode = isDialogueMode,
                    errorMessage = e.localizedMessage ?: "Script Doctor failed.",
                )
            }
        }
    }

    fun applyScriptDoctorResult(optimizedScript: String, isDialogueMode: Boolean) {
        if (isDialogueMode) {
            pushDialogueUndoSnapshot(_dialogueState.value.script)
            _dialogueState.update { it.copy(script = optimizedScript.trim()) }
            notify("Applied optimized dialogue script")
        } else {
            _singleState.update { it.copy(text = optimizedScript.trim()) }
            notify("Applied optimized script to Studio")
        }
    }

    fun generateStoryIdeas(genre: String, preferBengali: Boolean) {
        if (_storyIdeasState.value.isGenerating) return
        viewModelScope.launch {
            _storyIdeasState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val (list, modelId) = aiService.generateStoryIdeas(genre, preferBengali)
                _storyIdeasState.value = StoryIdeasUiState(
                    isGenerating = false,
                    ideas = list,
                    usedModel = modelId,
                )
                notify("Generated ${list.size} story hooks ($modelId)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _storyIdeasState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Failed to generate story ideas.",
                    )
                }
            }
        }
    }

    fun loadStoryIdeaToStudio(idea: StoryIdeaItem) {
        _singleState.update {
            it.copy(text = "${idea.hook}\n\n${idea.premise}".trim())
        }
        _selectedTab.value = StudioTab.STUDIO
        notify("Loaded \"${idea.title}\" into Studio")
    }

    fun loadStoryIdeaToDialogue(idea: StoryIdeaItem) {
        pushDialogueUndoSnapshot(_dialogueState.value.script)
        _dialogueState.update {
            it.copy(script = "[Narrator]: ${idea.hook}\n[Character]: ${idea.premise}".trim())
        }
        _selectedTab.value = StudioTab.DIALOGUE
        notify("Loaded \"${idea.title}\" into Dialogue Lab")
    }

    fun extractSeriesContinuityMemory(seriesTitle: String, script: String) {
        val cleanTitle = seriesTitle.trim().ifBlank { "My Audio Series" }
        val cleanScript = script.trim()
        if (cleanScript.isEmpty() || _continuityState.value.isBusy) return
        viewModelScope.launch {
            _continuityState.value = SeriesContinuityUiState(isBusy = true)
            try {
                val (draft, modelId) = aiService.extractSeriesMemory(cleanTitle, cleanScript)
                val existing = _seriesMemories.value.firstOrNull {
                    it.seriesTitle.equals(cleanTitle, ignoreCase = true)
                }
                val entry = if (existing != null) {
                    existing.copy(
                        characters = draft.characters.ifBlank { existing.characters },
                        plotFacts = draft.plotFacts.ifBlank { existing.plotFacts },
                        cliffhangers = draft.cliffhangers.ifBlank { existing.cliffhangers },
                        episodeCount = existing.episodeCount + 1,
                        updatedAtMs = System.currentTimeMillis(),
                    )
                } else {
                    SeriesMemoryEntry(
                        seriesTitle = cleanTitle,
                        characters = draft.characters,
                        plotFacts = draft.plotFacts,
                        cliffhangers = draft.cliffhangers,
                    )
                }
                val updated = listOf(entry) + _seriesMemories.value.filterNot { it.id == entry.id }
                _seriesMemories.value = updated
                favoritesPrefs.edit {
                    putString(SeriesContinuityStore.PREFS_KEY, SeriesContinuityStore.serialize(updated))
                }
                _continuityState.value = SeriesContinuityUiState(isBusy = false)
                notify("Saved continuity memory for \"$cleanTitle\" ($modelId)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _continuityState.value = SeriesContinuityUiState(
                    isBusy = false,
                    errorMessage = e.localizedMessage ?: "Failed to extract continuity memory.",
                )
            }
        }
    }

    fun continueEpisodeWithMemory(memory: SeriesMemoryEntry, hint: String, preferBengali: Boolean) {
        if (_continuityState.value.isBusy) return
        viewModelScope.launch {
            _continuityState.value = SeriesContinuityUiState(isBusy = true)
            try {
                val (nextScript, modelId) = aiService.continueEpisodeFromMemory(memory, hint, preferBengali)
                pushDialogueUndoSnapshot(_dialogueState.value.script)
                _dialogueState.update { it.copy(script = nextScript) }
                _selectedTab.value = StudioTab.DIALOGUE
                val bumped = memory.copy(
                    episodeCount = memory.episodeCount + 1,
                    updatedAtMs = System.currentTimeMillis(),
                )
                val updated = listOf(bumped) + _seriesMemories.value.filterNot { it.id == bumped.id }
                _seriesMemories.value = updated
                favoritesPrefs.edit {
                    putString(SeriesContinuityStore.PREFS_KEY, SeriesContinuityStore.serialize(updated))
                }
                _continuityState.value = SeriesContinuityUiState(isBusy = false)
                notify("Drafted Ep ${bumped.episodeCount} of \"${memory.seriesTitle}\" ($modelId)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _continuityState.value = SeriesContinuityUiState(
                    isBusy = false,
                    errorMessage = e.localizedMessage ?: "Failed to generate next episode.",
                )
            }
        }
    }

    fun deleteSeriesMemory(id: String) {
        val updated = _seriesMemories.value.filterNot { it.id == id }
        _seriesMemories.value = updated
        favoritesPrefs.edit {
            putString(SeriesContinuityStore.PREFS_KEY, SeriesContinuityStore.serialize(updated))
        }
        notify("Removed series memory sheet")
    }

    fun applySingleFadeAndTail(fadeInMs: Int = 1000, fadeOutMs: Int = 1500, tailMs: Int = 400) {
        val currentRes = _singleState.value.lastResult ?: return
        if (_singleState.value.isCleaningAudio) return
        viewModelScope.launch {
            _singleState.update { it.copy(isCleaningAudio = true) }
            try {
                val updatedPcm = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Audio file missing.")
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val polished = AudioFadeAndTrimEngine.applyFadeAndTail(raw, fadeInMs, fadeOutMs, tailMs)
                    WavAudioProcessor.writeWav(wavFile, polished)
                    polished
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(updatedPcm, 56) }
                val stats = WavAudioProcessor.computeStats(updatedPcm, clipCount = 1)
                val newDurMs = if (updatedPcm.sampleRate > 0) {
                    (updatedPcm.samples.size.toLong() * 1000L) / updatedPcm.sampleRate.toLong()
                } else currentRes.durationMs
                _singleState.update {
                    it.copy(
                        isCleaningAudio = false,
                        lastResult = currentRes.copy(
                            durationMs = newDurMs,
                            waveformPeaks = peaks,
                            mixStats = stats,
                        ),
                    )
                }
                player.playFile(currentRes.audioPath, label = "Studio · Smooth Fade")
                notify("Applied Fade-In (${fadeInMs}ms), Fade-Out (${fadeOutMs}ms) & ${tailMs}ms tail")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _singleState.update { it.copy(isCleaningAudio = false) }
                notify("Fade & tail failed: ${e.localizedMessage}")
            }
        }
    }

    fun applyDialogueFadeAndTail(fadeInMs: Int = 1000, fadeOutMs: Int = 1500, tailMs: Int = 400) {
        val currentRes = _dialogueState.value.lastResult ?: return
        if (_dialogueState.value.isApplyingProChain) return
        viewModelScope.launch {
            _dialogueState.update { it.copy(isApplyingProChain = true) }
            try {
                val updatedPcm = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Audio file missing.")
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val polished = AudioFadeAndTrimEngine.applyFadeAndTail(raw, fadeInMs, fadeOutMs, tailMs)
                    WavAudioProcessor.writeWav(wavFile, polished)
                    polished
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(updatedPcm, 56) }
                val stats = WavAudioProcessor.computeStats(updatedPcm, clipCount = 1)
                val newDurMs = if (updatedPcm.sampleRate > 0) {
                    (updatedPcm.samples.size.toLong() * 1000L) / updatedPcm.sampleRate.toLong()
                } else currentRes.durationMs
                _dialogueState.update {
                    it.copy(
                        isApplyingProChain = false,
                        lastResult = currentRes.copy(
                            durationMs = newDurMs,
                            waveformPeaks = peaks,
                            mixStats = stats,
                        ),
                    )
                }
                player.playFile(currentRes.audioPath, label = "Dialogue · Smooth Fade")
                notify("Applied smooth fade & ${tailMs}ms tail to dialogue")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _dialogueState.update { it.copy(isApplyingProChain = false) }
                notify("Fade & tail failed: ${e.localizedMessage}")
            }
        }
    }

    fun generateCommentReply(comment: String, tone: String, preferBengali: Boolean) {
        val clean = comment.trim()
        if (clean.isEmpty() || _commentReplyState.value.isGenerating) return
        viewModelScope.launch {
            _commentReplyState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val (script, modelId) = aiService.generateCommentReplyScript(clean, tone, preferBengali)
                _commentReplyState.value = CommentReplyUiState(
                    isGenerating = false,
                    generatedScript = script,
                    usedModel = modelId,
                )
                notify("Generated reply script ($modelId)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _commentReplyState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Failed to generate reply script.",
                    )
                }
            }
        }
    }

    fun loadCommentReplyToStudio(script: String) {
        _singleState.update { it.copy(text = script.trim()) }
        _selectedTab.value = StudioTab.STUDIO
        notify("Loaded reply script into Single Studio")
    }

    fun speakPronunciationTest(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val s = _singleState.value
        ttsEngine.auditionVoice(
            text = clean,
            voiceId = s.selectedVoiceId,
            ratePercent = s.ratePercent,
            pitchPercent = s.pitchPercent,
        )
        notify("Playing pronunciation preview")
    }

    // --------------------------------------------------------- Chapter 30 Silence Compactor, Bumpers, Title Scorer & Mid-Roll

    fun compactSingleSilenceGaps() {
        val currentRes = _singleState.value.lastResult ?: return
        if (_singleState.value.isCleaningAudio) return
        viewModelScope.launch {
            _singleState.update { it.copy(isCleaningAudio = true) }
            try {
                val report = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Audio file missing.")
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val rep = SilenceCompactorEngine.compact(raw, thresholdDb = -38f, maxGapMs = 900, targetGapMs = 340)
                    if (rep.gapsTightened > 0) WavAudioProcessor.writeWav(wavFile, rep.pcm)
                    rep
                }
                if (report.gapsTightened == 0) {
                    _singleState.update { it.copy(isCleaningAudio = false) }
                    notify("No long dead-air gaps (>0.9s) found")
                    return@launch
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(report.pcm, 56) }
                val stats = WavAudioProcessor.computeStats(report.pcm, clipCount = 1)
                _singleState.update {
                    it.copy(
                        isCleaningAudio = false,
                        lastResult = currentRes.copy(
                            durationMs = report.newDurationMs,
                            waveformPeaks = peaks,
                            mixStats = stats,
                        ),
                    )
                }
                player.playFile(currentRes.audioPath, label = "Studio · Tightened")
                val savedSec = "%.1f".format(report.savedMs / 1000f)
                notify("Compacted ${report.gapsTightened} gap(s) · saved ${savedSec}s")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _singleState.update { it.copy(isCleaningAudio = false) }
                notify("Compaction failed: ${e.localizedMessage}")
            }
        }
    }

    fun compactDialogueSilenceGaps() {
        val currentRes = _dialogueState.value.lastResult ?: return
        if (_dialogueState.value.isApplyingProChain) return
        viewModelScope.launch {
            _dialogueState.update { it.copy(isApplyingProChain = true) }
            try {
                val report = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Audio file missing.")
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val rep = SilenceCompactorEngine.compact(raw, thresholdDb = -38f, maxGapMs = 950, targetGapMs = 360)
                    if (rep.gapsTightened > 0) WavAudioProcessor.writeWav(wavFile, rep.pcm)
                    rep
                }
                if (report.gapsTightened == 0) {
                    _dialogueState.update { it.copy(isApplyingProChain = false) }
                    notify("No long dead-air gaps (>0.95s) found")
                    return@launch
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(report.pcm, 56) }
                val stats = WavAudioProcessor.computeStats(report.pcm, clipCount = 1)
                _dialogueState.update {
                    it.copy(
                        isApplyingProChain = false,
                        lastResult = currentRes.copy(
                            durationMs = report.newDurationMs,
                            waveformPeaks = peaks,
                            mixStats = stats,
                        ),
                    )
                }
                player.playFile(currentRes.audioPath, label = "Dialogue · Tightened")
                val savedSec = "%.1f".format(report.savedMs / 1000f)
                notify("Compacted ${report.gapsTightened} dialogue gap(s) · saved ${savedSec}s")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _dialogueState.update { it.copy(isApplyingProChain = false) }
                notify("Compaction failed: ${e.localizedMessage}")
            }
        }
    }

    fun pickIntroBumper(uri: Uri) = importBumperAudio(uri, isIntro = true)
    fun pickOutroBumper(uri: Uri) = importBumperAudio(uri, isIntro = false)

    private fun importBumperAudio(uri: Uri, isIntro: Boolean) {
        viewModelScope.launch {
            try {
                val (savedFile, label) = withContext(Dispatchers.IO) {
                    val name = queryDisplayName(uri) ?: if (isIntro) "intro_jingle" else "outro_jingle"
                    val pcm = AudioDecoder.decodeUriToPcm(appContext, uri)
                    if (pcm.samples.isEmpty()) error("Could not decode selected audio.")
                    val dir = File(appContext.filesDir, "bumpers").apply { mkdirs() }
                    val outFile = File(dir, if (isIntro) "intro_bumper.wav" else "outro_bumper.wav")
                    WavAudioProcessor.writeWav(outFile, pcm)
                    outFile to name
                }
                if (isIntro) {
                    favoritesPrefs.edit {
                        putString("bumper_intro_path", savedFile.absolutePath)
                        putString("bumper_intro_label", label)
                    }
                    _bumperState.update { it.copy(introPath = savedFile.absolutePath, introLabel = label) }
                    notify("Loaded Intro bumper: $label")
                } else {
                    favoritesPrefs.edit {
                        putString("bumper_outro_path", savedFile.absolutePath)
                        putString("bumper_outro_label", label)
                    }
                    _bumperState.update { it.copy(outroPath = savedFile.absolutePath, outroLabel = label) }
                    notify("Loaded Outro bumper: $label")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Bumper import failed: ${e.localizedMessage}")
            }
        }
    }

    fun clearIntroBumper() {
        favoritesPrefs.edit {
            remove("bumper_intro_path")
            remove("bumper_intro_label")
        }
        _bumperState.update { it.copy(introPath = null, introLabel = null) }
    }

    fun clearOutroBumper() {
        favoritesPrefs.edit {
            remove("bumper_outro_path")
            remove("bumper_outro_label")
        }
        _bumperState.update { it.copy(outroPath = null, outroLabel = null) }
    }

    fun previewIntroBumper() {
        _bumperState.value.introPath?.takeIf { File(it).exists() }?.let {
            player.playFile(it, label = "Intro Bumper")
        }
    }

    fun previewOutroBumper() {
        _bumperState.value.outroPath?.takeIf { File(it).exists() }?.let {
            player.playFile(it, label = "Outro Bumper")
        }
    }

    fun stitchBumpersOntoMaster(isDialogue: Boolean, crossfadeMs: Int) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _bumperState.value.isProcessing) return
        val introPath = _bumperState.value.introPath?.takeIf { File(it).exists() }
        val outroPath = _bumperState.value.outroPath?.takeIf { File(it).exists() }
        if (introPath == null && outroPath == null) {
            notify("Pick an Intro or Outro bumper first.")
            return
        }
        viewModelScope.launch {
            _bumperState.update { it.copy(isProcessing = true) }
            try {
                val stitchedPcm = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    val mainPcm = WavAudioProcessor.readWav(wavFile)
                    val introPcm = introPath?.let { WavAudioProcessor.readWav(File(it)) }
                    val outroPcm = outroPath?.let { WavAudioProcessor.readWav(File(it)) }
                    val out = BumperStitcherEngine.stitch(mainPcm, introPcm, outroPcm, crossfadeMs)
                    WavAudioProcessor.writeWav(wavFile, out)
                    out
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(stitchedPcm, 56) }
                val stats = WavAudioProcessor.computeStats(stitchedPcm, clipCount = 1)
                val updatedRes = currentRes.copy(
                    durationMs = stitchedPcm.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) {
                    _dialogueState.update { it.copy(lastResult = updatedRes) }
                } else {
                    _singleState.update { it.copy(lastResult = updatedRes) }
                }
                _bumperState.update { it.copy(isProcessing = false) }
                player.playFile(currentRes.audioPath, label = "Stitched Master")
                notify("Stitched bumpers (${crossfadeMs}ms crossfade)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bumperState.update { it.copy(isProcessing = false) }
                notify("Stitch failed: ${e.localizedMessage}")
            }
        }
    }

    fun scoreTitlesAndHooks(candidates: List<String>, preferBengali: Boolean) {
        if (candidates.isEmpty() || _titleScorerState.value.isScoring) return
        viewModelScope.launch {
            _titleScorerState.update { it.copy(isScoring = true, errorMessage = null) }
            try {
                val (items, modelId) = aiService.scoreTitlesAndHooks(candidates, preferBengali)
                _titleScorerState.value = TitleHookScorerUiState(
                    isScoring = false,
                    results = items,
                    usedModel = modelId,
                )
                notify("Scored ${items.size} title(s)/hook(s) ($modelId)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _titleScorerState.update {
                    it.copy(
                        isScoring = false,
                        errorMessage = e.localizedMessage ?: "Failed to score titles.",
                    )
                }
            }
        }
    }

    fun insertHookIntoActiveStudio(hook: String, isDialogue: Boolean) {
        val clean = hook.trim()
        if (clean.isEmpty()) return
        if (isDialogue) {
            pushDialogueUndoSnapshot(_dialogueState.value.script)
            val prev = _dialogueState.value.script.trim()
            val updated = if (prev.isEmpty()) "[Narrator]: $clean" else "[Narrator]: $clean\n$prev"
            _dialogueState.update { it.copy(script = updated) }
            notify("Inserted hook at top of Dialogue Lab")
        } else {
            val prev = _singleState.value.text.trim()
            val updated = if (prev.isEmpty()) clean else "$clean\n\n$prev"
            _singleState.update { it.copy(text = updated) }
            notify("Inserted hook at top of Studio script")
        }
    }

    fun insertMidRollPromo(
        promoText: String,
        speaker: String,
        position: PromoSlotPosition,
        withChime: Boolean,
        isDialogue: Boolean,
    ) {
        val clean = promoText.trim()
        if (clean.isEmpty()) return
        if (isDialogue) {
            pushDialogueUndoSnapshot(_dialogueState.value.script)
            val sfxPart = if (withChime) " | sfx=chime" else ""
            val promoLine = "[$speaker$sfxPart | pause=650]: $clean"
            val lines = _dialogueState.value.script.lines().map { it.trimEnd() }.filter { it.isNotBlank() }.toMutableList()
            when (position) {
                PromoSlotPosition.START -> lines.add(0, promoLine)
                PromoSlotPosition.MIDDLE -> lines.add(lines.size / 2, promoLine)
                PromoSlotPosition.END -> lines.add(promoLine)
            }
            _dialogueState.update { it.copy(script = lines.joinToString("\n")) }
            notify("Inserted ${position.label} promo line into Dialogue Lab")
        } else {
            val block = if (withChime) "[pause=500] $clean [pause=500]" else clean
            val paragraphs = _singleState.value.text.split(Regex("\\r?\\n\\s*\\r?\\n")).map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
            when (position) {
                PromoSlotPosition.START -> paragraphs.add(0, block)
                PromoSlotPosition.MIDDLE -> paragraphs.add(paragraphs.size / 2, block)
                PromoSlotPosition.END -> paragraphs.add(block)
            }
            _singleState.update { it.copy(text = paragraphs.joinToString("\n\n")) }
            notify("Inserted ${position.label} promo block into Studio script")
        }
    }

    // --------------------------------------------------------- Chapter 31 Script Quality, Tempo DSP, Polls & Retention AI

    fun applyCleanedScript(cleaned: String, note: String, isDialogue: Boolean) {
        if (isDialogue) {
            pushDialogueUndoSnapshot(_dialogueState.value.script)
            _dialogueState.update { it.copy(script = cleaned) }
        } else {
            _singleState.update { it.copy(text = cleaned) }
        }
        notify(note)
    }

    fun applyTempoToMaster(speedFactor: Float, isDialogue: Boolean) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _isAdjustingTempo.value) return
        viewModelScope.launch {
            _isAdjustingTempo.value = true
            try {
                val stretched = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val out = AudioTempoEngine.adjustTempo(raw, speedFactor)
                    WavAudioProcessor.writeWav(wavFile, out)
                    out
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(stretched, 56) }
                val stats = WavAudioProcessor.computeStats(stretched, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = stretched.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) {
                    _dialogueState.update { it.copy(lastResult = updated) }
                } else {
                    _singleState.update { it.copy(lastResult = updated) }
                }
                _isAdjustingTempo.value = false
                player.playFile(currentRes.audioPath, label = "Tempo ${"%.2f".format(speedFactor)}x")
                notify("Applied ${"%.2f".format(speedFactor)}x pitch-safe tempo")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isAdjustingTempo.value = false
                notify("Tempo adjust failed: ${e.localizedMessage}")
            }
        }
    }

    fun generateCommunityPolls(script: String, preferBengali: Boolean) {
        val clean = script.trim()
        if (clean.isEmpty() || _pollState.value.isGenerating) return
        viewModelScope.launch {
            _pollState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val (items, modelId) = aiService.generateCommunityPolls(clean, preferBengali)
                _pollState.value = CommunityPollUiState(isGenerating = false, polls = items, usedModel = modelId)
                notify("Generated ${items.size} community poll(s) ($modelId)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _pollState.update {
                    it.copy(isGenerating = false, errorMessage = e.localizedMessage ?: "Failed to generate polls.")
                }
            }
        }
    }

    fun analyzeRetentionRisks(script: String, preferBengali: Boolean) {
        val clean = script.trim()
        if (clean.isEmpty() || _retentionState.value.isAnalyzing) return
        viewModelScope.launch {
            _retentionState.update { it.copy(isAnalyzing = true, errorMessage = null) }
            try {
                val rep = aiService.analyzeRetentionRisks(clean, preferBengali)
                _retentionState.value = RetentionRiskUiState(isAnalyzing = false, report = rep)
                notify("Retention check complete · ${rep.retentionScore}/100")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _retentionState.update {
                    it.copy(isAnalyzing = false, errorMessage = e.localizedMessage ?: "Retention analysis failed.")
                }
            }
        }
    }

    // --------------------------------------------------------- Chapter 32 3D Stereo, Plosive DSP, Diff, Release Checklist, Cue AI & Sponsor AI

    fun renderStereoStage(
        speakerPans: Map<String, Float>,
        roomWidth: Float,
        isDialogue: Boolean,
        autoPlay: Boolean = true,
    ) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        val script = if (isDialogue) _dialogueState.value.script else _singleState.value.text
        if (currentRes == null || _isRenderingStereo.value) return
        viewModelScope.launch {
            _isRenderingStereo.value = true
            try {
                val res = withContext(Dispatchers.IO) {
                    val inFile = File(currentRes.audioPath)
                    if (!inFile.exists()) error("Master audio file missing.")
                    val outFile = File(ttsEngine.exportsDir, "${inFile.nameWithoutExtension}_stereo3d.wav")
                    StereoPanEngine.renderStereoPannedWav(inFile, outFile, script, speakerPans, roomWidth)
                }
                _lastStereoPath.value = res.file.absolutePath
                _isRenderingStereo.value = false
                if (autoPlay) {
                    player.playFile(res.file.absolutePath, label = "3D Stereo (${res.speakerCount}ch stage)")
                }
                notify("3D Stereo WAV ready (${res.speakerCount} voice stage)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isRenderingStereo.value = false
                notify("Stereo render failed: ${e.localizedMessage}")
            }
        }
    }

    fun applyPlosiveDeBreath(
        hpfHz: Int,
        plosiveRatio: Float,
        deBreathEnabled: Boolean,
        breathDb: Float,
        isDialogue: Boolean,
    ) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _isCleaningPlosives.value) return
        viewModelScope.launch {
            _isCleaningPlosives.value = true
            try {
                val (cleaned, cleanStats) = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val out = PlosiveDeBreathEngine.process(
                        pcm = raw,
                        hpfCutoffHz = hpfHz,
                        plosiveThresholdRatio = plosiveRatio,
                        deBreathEnabled = deBreathEnabled,
                        breathReductionDb = breathDb,
                    )
                    WavAudioProcessor.writeWav(wavFile, out.pcm)
                    out.pcm to out.stats
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(cleaned, 56) }
                val stats = WavAudioProcessor.computeStats(cleaned, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = cleaned.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) {
                    _dialogueState.update { it.copy(lastResult = updated) }
                } else {
                    _singleState.update { it.copy(lastResult = updated) }
                }
                _lastPlosiveStats.value = cleanStats
                _isCleaningPlosives.value = false
                player.playFile(currentRes.audioPath, label = "De-Pop & De-Breath")
                notify("Tamed ${cleanStats.plosiveBurstsTamed} pop bursts & ${cleanStats.breathFramesSoftened} breath frames")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isCleaningPlosives.value = false
                notify("Plosive clean failed: ${e.localizedMessage}")
            }
        }
    }

    fun pinScriptBaseline(text: String, isDialogue: Boolean) {
        if (isDialogue) _dialogueBaselineScript.value = text else _singleBaselineScript.value = text
        notify("Pinned current script as comparison baseline")
    }

    fun revertScriptToBaseline(baseline: String, isDialogue: Boolean) {
        if (isDialogue) {
            pushDialogueUndoSnapshot(_dialogueState.value.script)
            _dialogueState.update { it.copy(script = baseline) }
        } else {
            _singleState.update { it.copy(text = baseline) }
        }
        notify("Reverted script to baseline")
    }

    fun createReleasePlan(title: String, platform: String, targetDate: String, notes: String) {
        val next = listOf(
            ReleaseEpisodePlan(
                title = title,
                platform = platform,
                targetDate = targetDate,
                notes = notes,
            ),
        ) + _releasePlans.value
        _releasePlans.value = next
        favoritesPrefs.edit { putString(ReleaseChecklistStore.PREFS_KEY, ReleaseChecklistStore.serialize(next)) }
        notify("Added release plan: $title")
    }

    fun toggleReleaseStep(planId: String, stepKey: String) {
        val next = _releasePlans.value.map { plan ->
            if (plan.id == planId) {
                val updatedSteps = if (stepKey in plan.completedSteps) {
                    plan.completedSteps - stepKey
                } else {
                    plan.completedSteps + stepKey
                }
                plan.copy(completedSteps = updatedSteps, updatedAtMs = System.currentTimeMillis())
            } else plan
        }
        _releasePlans.value = next
        favoritesPrefs.edit { putString(ReleaseChecklistStore.PREFS_KEY, ReleaseChecklistStore.serialize(next)) }
    }

    fun deleteReleasePlan(planId: String) {
        val next = _releasePlans.value.filterNot { it.id == planId }
        _releasePlans.value = next
        favoritesPrefs.edit { putString(ReleaseChecklistStore.PREFS_KEY, ReleaseChecklistStore.serialize(next)) }
        notify("Removed release plan")
    }

    fun planSfxMusicCues(script: String, preferBengali: Boolean) {
        val clean = script.trim()
        if (clean.isEmpty() || _sfxCueState.value.isPlanning) return
        viewModelScope.launch {
            _sfxCueState.update { it.copy(isPlanning = true, errorMessage = null) }
            try {
                val report = aiService.planSfxMusicCues(clean, preferBengali)
                _sfxCueState.value = SfxCuePlanUiState(isPlanning = false, report = report)
                notify("Planned ${report.cues.size} sound cues (${report.modelId})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sfxCueState.update {
                    it.copy(isPlanning = false, errorMessage = e.localizedMessage ?: "Cue planning failed.")
                }
            }
        }
    }

    fun insertTagIntoActiveScript(tag: String, isDialogue: Boolean) {
        val safeTag = tag.trim()
        if (safeTag.isEmpty()) return
        if (isDialogue) {
            pushDialogueUndoSnapshot(_dialogueState.value.script)
            val cur = _dialogueState.value.script.trimEnd()
            _dialogueState.update { it.copy(script = if (cur.isEmpty()) safeTag else "$cur $safeTag") }
        } else {
            val cur = _singleState.value.text.trimEnd()
            _singleState.update { it.copy(text = if (cur.isEmpty()) safeTag else "$cur $safeTag") }
        }
        notify("Inserted $safeTag into script")
    }

    fun generateSponsorAdRead(
        brand: String,
        pitch: String,
        durationSec: Int,
        tone: String,
        preferBengali: Boolean,
    ) {
        if (brand.isBlank() || _sponsorWriterState.value.isGenerating) return
        viewModelScope.launch {
            _sponsorWriterState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val res = aiService.generateSponsorAdRead(brand, pitch, durationSec, tone, preferBengali)
                _sponsorWriterState.value = SponsorWriterUiState(isGenerating = false, result = res)
                notify("Generated ${res.durationSec}s sponsor read (${res.modelId})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sponsorWriterState.update {
                    it.copy(isGenerating = false, errorMessage = e.localizedMessage ?: "Sponsor writer failed.")
                }
            }
        }
    }

    // --------------------------------------------------------- Chapter 33 Subtitles, Room Tone DSP, Voice Memos & Promo Post Pack AI

    fun applyEditedSubtitles(cues: List<SubtitleCue>, srt: String, isDialogue: Boolean) {
        val vtt = SubtitleEditorEngine.formatVtt(cues)
        if (isDialogue) {
            _dialogueState.update { st ->
                st.copy(lastResult = st.lastResult?.copy(cues = cues, srtContent = srt, vttContent = vtt))
            }
        } else {
            _singleState.update { st ->
                st.copy(lastResult = st.lastResult?.copy(cues = cues, srtContent = srt, vttContent = vtt))
            }
        }
        notify("Updated ${cues.size} subtitle cue(s)")
    }

    fun applyRoomToneToMaster(
        preset: RoomTonePreset,
        levelDb: Float,
        warmSaturation: Boolean,
        isDialogue: Boolean,
    ) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _isApplyingRoomTone.value) return
        viewModelScope.launch {
            _isApplyingRoomTone.value = true
            try {
                val processed = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    captureAbSnapshot(wavFile, isDialogue)
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val out = RoomToneEngine.applyRoomTone(raw, preset, levelDb, warmSaturation)
                    WavAudioProcessor.writeWav(wavFile, out)
                    out
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(processed, 56) }
                val stats = WavAudioProcessor.computeStats(processed, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = processed.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) {
                    _dialogueState.update { it.copy(lastResult = updated) }
                } else {
                    _singleState.update { it.copy(lastResult = updated) }
                }
                _isApplyingRoomTone.value = false
                player.playFile(currentRes.audioPath, label = preset.label)
                notify("Applied ${preset.label} room tone (${levelDb.toInt()} dB)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isApplyingRoomTone.value = false
                notify("Room tone failed: ${e.localizedMessage}")
            }
        }
    }

    fun saveVoiceMemo(title: String, filePath: String, durationMs: Long) {
        val item = VoiceMemoItem(title = title, filePath = filePath, durationMs = durationMs)
        val next = listOf(item) + _voiceMemos.value
        _voiceMemos.value = next
        favoritesPrefs.edit { putString(VoiceMemoStore.PREFS_KEY, VoiceMemoStore.serialize(next)) }
        notify("Saved voice memo: $title")
    }

    fun deleteVoiceMemo(item: VoiceMemoItem) {
        runCatching { File(item.filePath).delete() }
        val next = _voiceMemos.value.filterNot { it.id == item.id }
        _voiceMemos.value = next
        favoritesPrefs.edit { putString(VoiceMemoStore.PREFS_KEY, VoiceMemoStore.serialize(next)) }
        notify("Deleted voice memo")
    }

    fun playVoiceMemo(item: VoiceMemoItem) {
        player.playFile(item.filePath, label = item.title)
    }

    fun transcribeVoiceMemo(item: VoiceMemoItem) {
        val file = File(item.filePath)
        if (!file.exists()) {
            notify("Voice memo file missing.")
            return
        }
        _selectedTab.value = StudioTab.AI_LAB
        selectAiLabMode(AiLabMode.TRANSCRIBE)
        transcribeUri(Uri.fromFile(file))
    }

    fun generatePromoPostPack(script: String, preferBengali: Boolean) {
        val clean = script.trim()
        if (clean.isEmpty() || _promoPostState.value.isGenerating) return
        viewModelScope.launch {
            _promoPostState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val res = aiService.generatePromoPostPack(clean, preferBengali)
                _promoPostState.value = PromoPostPackUiState(isGenerating = false, pack = res)
                notify("Generated pinned comment & broadcast pack (${res.modelId})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _promoPostState.update {
                    it.copy(isGenerating = false, errorMessage = e.localizedMessage ?: "Failed to generate promo posts.")
                }
            }
        }
    }

    // --------------------------------------------------------- Chapter 34 A/B Compare, Auto-Ducking, Bleep Masks, Watermark & Audience AI

    private fun captureAbSnapshot(wavFile: File, isDialogue: Boolean) {
        val key = if (isDialogue) "dialogue" else "single"
        val snap = AbCompareEngine.saveRawSnapshot(wavFile, appContext.cacheDir, key)
        if (snap != null) {
            if (isDialogue) {
                _dialogueRawSnapshotPath.value = snap.absolutePath
            } else {
                _singleRawSnapshotPath.value = snap.absolutePath
            }
        }
    }

    fun revertMasterToRawSnapshot(isDialogue: Boolean) {
        val snapPath = if (isDialogue) _dialogueRawSnapshotPath.value else _singleRawSnapshotPath.value
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (snapPath.isNullOrBlank() || currentRes == null) {
            notify("No raw A/B snapshot available.")
            return
        }
        viewModelScope.launch {
            try {
                val restored = withContext(Dispatchers.IO) {
                    val snapFile = File(snapPath)
                    val masterFile = File(currentRes.audioPath)
                    if (!snapFile.exists()) error("Raw snapshot file missing.")
                    snapFile.copyTo(masterFile, overwrite = true)
                    WavAudioProcessor.readWav(masterFile)
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(restored, 56) }
                val stats = WavAudioProcessor.computeStats(restored, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = restored.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) {
                    _dialogueState.update { it.copy(lastResult = updated) }
                } else {
                    _singleState.update { it.copy(lastResult = updated) }
                }
                player.playFile(currentRes.audioPath, label = "Restored Raw (A)")
                notify("Reverted master audio back to Raw (A)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("Revert failed: ${e.localizedMessage}")
            }
        }
    }

    fun applyAutoDuckingToMaster(
        builtInBed: BuiltInDuckBed,
        customBgmUri: Uri?,
        config: AutoDuckingConfig,
        isDialogue: Boolean,
    ) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _isApplyingDucking.value) return
        viewModelScope.launch {
            _isApplyingDucking.value = true
            try {
                val result = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    captureAbSnapshot(wavFile, isDialogue)
                    val voicePcm = WavAudioProcessor.readWav(wavFile)
                    val bgmPcm = if (customBgmUri != null) {
                        AudioDecoder.decodeUriToPcm(appContext, customBgmUri)
                    } else null
                    val ducked = AutoDuckingEngine.applyDucking(voicePcm, bgmPcm, builtInBed, config)
                    WavAudioProcessor.writeWav(wavFile, ducked.pcm)
                    ducked
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(result.pcm, 56) }
                val stats = WavAudioProcessor.computeStats(result.pcm, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = result.pcm.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) {
                    _dialogueState.update { it.copy(lastResult = updated) }
                } else {
                    _singleState.update { it.copy(lastResult = updated) }
                }
                _isApplyingDucking.value = false
                player.playFile(currentRes.audioPath, label = "Auto-Ducked Mix")
                notify("Auto-ducked BGM applied (${result.duckedPercentOfTimeline}% ducked, avg -${String.format(java.util.Locale.US, "%.1f", result.avgReductionDb)} dB)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isApplyingDucking.value = false
                notify("Auto-ducking failed: ${e.localizedMessage}")
            }
        }
    }

    fun applyBleepMasksToMaster(
        segments: List<MaskSegment>,
        toneVolume: Float,
        isDialogue: Boolean,
    ) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || segments.isEmpty() || _isApplyingBleepMasks.value) return
        viewModelScope.launch {
            _isApplyingBleepMasks.value = true
            try {
                val processed = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    captureAbSnapshot(wavFile, isDialogue)
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val masked = BleepMaskEngine.applyMasks(raw, segments, toneVolume)
                    WavAudioProcessor.writeWav(wavFile, masked)
                    masked
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(processed, 56) }
                val stats = WavAudioProcessor.computeStats(processed, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = processed.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) {
                    _dialogueState.update { it.copy(lastResult = updated) }
                } else {
                    _singleState.update { it.copy(lastResult = updated) }
                }
                _isApplyingBleepMasks.value = false
                player.playFile(currentRes.audioPath, label = "Masked Audio")
                notify("Applied ${segments.size} censor/mute mask(s) to master")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isApplyingBleepMasks.value = false
                notify("Masking failed: ${e.localizedMessage}")
            }
        }
    }

    fun applyWatermarkToMaster(
        config: WatermarkConfig,
        customStampUri: Uri?,
        isDialogue: Boolean,
    ) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _isApplyingWatermark.value) return
        viewModelScope.launch {
            _isApplyingWatermark.value = true
            try {
                val processed = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    captureAbSnapshot(wavFile, isDialogue)
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val customPcm = if (customStampUri != null) {
                        AudioDecoder.decodeUriToPcm(appContext, customStampUri)
                    } else null
                    val stamped = AudioWatermarkEngine.applyWatermark(raw, config, customPcm)
                    WavAudioProcessor.writeWav(wavFile, stamped)
                    stamped
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(processed, 56) }
                val stats = WavAudioProcessor.computeStats(processed, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = processed.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) {
                    _dialogueState.update { it.copy(lastResult = updated) }
                } else {
                    _singleState.update { it.copy(lastResult = updated) }
                }
                _isApplyingWatermark.value = false
                player.playFile(currentRes.audioPath, label = "Watermarked Preview")
                notify("Embedded ${config.style.label} watermark (${config.placement.label})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isApplyingWatermark.value = false
                notify("Watermark failed: ${e.localizedMessage}")
            }
        }
    }

    fun generateAudienceEngagementPack(script: String, titleHint: String, preferBengali: Boolean) {
        val clean = script.trim()
        if (clean.isEmpty() || _audienceEngagementState.value.isLoading) return
        viewModelScope.launch {
            _audienceEngagementState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val res = aiService.generateAudienceEngagementPack(clean, titleHint, preferBengali)
                _audienceEngagementState.value = AudienceEngagementUiState(isLoading = false, pack = res)
                notify("Generated listener quiz, FAQ & CTA pack (${res.modelId})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _audienceEngagementState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to generate engagement pack.",
                    )
                }
            }
        }
    }

    fun appendCtaToScript(cta: String, isDialogue: Boolean) {
        val clean = cta.trim()
        if (clean.isEmpty()) return
        if (isDialogue) {
            val current = _dialogueState.value.script.trimEnd()
            val addition = if (current.isBlank()) "[Host | bn-BD]: $clean" else "$current\n[Host | bn-BD]: $clean"
            updateDialogueScript(addition)
        } else {
            val current = _singleState.value.text.trimEnd()
            val addition = if (current.isBlank()) clean else "$current\n\n$clean"
            updateSingleText(addition)
        }
        notify("Appended CTA to script")
    }

    // --------------------------------------------------------- Chapter 35 Graphic EQ, Creative FX, Brand Snippets, Beat Sheet & Character Bible AI

    fun applyGraphicEqToMaster(config: EqBandConfig, isDialogue: Boolean) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _isApplyingEq.value) return
        viewModelScope.launch {
            _isApplyingEq.value = true
            try {
                val processed = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    captureAbSnapshot(wavFile, isDialogue)
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val eqOut = GraphicEqEngine.applyEq(raw, config)
                    WavAudioProcessor.writeWav(wavFile, eqOut)
                    eqOut
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(processed, 56) }
                val stats = WavAudioProcessor.computeStats(processed, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = processed.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) {
                    _dialogueState.update { it.copy(lastResult = updated) }
                } else {
                    _singleState.update { it.copy(lastResult = updated) }
                }
                _isApplyingEq.value = false
                player.playFile(currentRes.audioPath, label = "EQ Mastered")
                notify("Applied 5-Band Graphic EQ to master")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isApplyingEq.value = false
                notify("EQ failed: ${e.localizedMessage}")
            }
        }
    }

    fun applyCreativeFxToMaster(mode: CreativeFxMode, intensity: Float, isDialogue: Boolean) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _isApplyingCreativeFx.value) return
        viewModelScope.launch {
            _isApplyingCreativeFx.value = true
            try {
                val processed = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    captureAbSnapshot(wavFile, isDialogue)
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val fxOut = CreativeFxEngine.applyFx(raw, mode, intensity)
                    WavAudioProcessor.writeWav(wavFile, fxOut)
                    fxOut
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(processed, 56) }
                val stats = WavAudioProcessor.computeStats(processed, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = processed.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) {
                    _dialogueState.update { it.copy(lastResult = updated) }
                } else {
                    _singleState.update { it.copy(lastResult = updated) }
                }
                _isApplyingCreativeFx.value = false
                player.playFile(currentRes.audioPath, label = mode.label)
                notify("Applied ${mode.label} FX (Raw A/B snapshot saved)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isApplyingCreativeFx.value = false
                notify("Creative FX failed: ${e.localizedMessage}")
            }
        }
    }

    fun addBrandSnippet(title: String, category: SnippetCategory, body: String) {
        val item = BrandSnippetItem(title = title, category = category, body = body)
        val next = listOf(item) + _brandSnippets.value
        _brandSnippets.value = next
        favoritesPrefs.edit { putString(BrandSnippetStore.PREFS_KEY, BrandSnippetStore.serialize(next)) }
        notify("Saved snippet: $title")
    }

    fun deleteBrandSnippet(item: BrandSnippetItem) {
        val next = _brandSnippets.value.filterNot { it.id == item.id }
        _brandSnippets.value = next
        favoritesPrefs.edit { putString(BrandSnippetStore.PREFS_KEY, BrandSnippetStore.serialize(next)) }
        notify("Deleted snippet")
    }

    fun insertBrandSnippet(text: String, atStart: Boolean, isDialogue: Boolean) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (isDialogue) {
            val current = _dialogueState.value.script.trim()
            val next = if (current.isBlank()) clean else if (atStart) "$clean\n$current" else "$current\n$clean"
            updateDialogueScript(next)
        } else {
            val current = _singleState.value.text.trim()
            val next = if (current.isBlank()) clean else if (atStart) "$clean\n\n$current" else "$current\n\n$clean"
            updateSingleText(next)
        }
        notify(if (atStart) "Inserted snippet at start" else "Appended snippet at end")
    }

    fun addBeatMarker(timestampSec: Int, type: BeatMarkerType, title: String, note: String) {
        val item = SceneBeatMarker(timestampSec = timestampSec, type = type, title = title, note = note)
        val next = (_beatMarkers.value + item).sortedBy { it.timestampSec }
        _beatMarkers.value = next
        favoritesPrefs.edit { putString(SceneBeatSheetStore.PREFS_KEY, SceneBeatSheetStore.serialize(next)) }
        notify("Added beat marker: $title")
    }

    fun deleteBeatMarker(item: SceneBeatMarker) {
        val next = _beatMarkers.value.filterNot { it.id == item.id }
        _beatMarkers.value = next
        favoritesPrefs.edit { putString(SceneBeatSheetStore.PREFS_KEY, SceneBeatSheetStore.serialize(next)) }
        notify("Removed beat marker")
    }

    fun generateCharacterBible(script: String, preferBengali: Boolean) {
        val clean = script.trim()
        if (clean.isEmpty() || _characterBibleState.value.isLoading) return
        viewModelScope.launch {
            _characterBibleState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val res = aiService.generateCharacterBible(clean, preferBengali)
                _characterBibleState.value = CharacterBibleUiState(isLoading = false, report = res)
                notify("Built Character Bible (${res.characters.size} character(s), ${res.modelId})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _characterBibleState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to generate Character Bible.",
                    )
                }
            }
        }
    }

    // --------------------------------------------------------- Chapter 36 Noise Gate, Harmonic Exciter, Teaser Cutter & Cold Open AI

    fun applyNoiseGateToMaster(config: NoiseGateConfig, isDialogue: Boolean) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _isApplyingNoiseGate.value) return
        viewModelScope.launch {
            _isApplyingNoiseGate.value = true
            try {
                val res = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    captureAbSnapshot(wavFile, isDialogue)
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val gated = NoiseGateEngine.applyNoiseGate(raw, config)
                    WavAudioProcessor.writeWav(wavFile, gated.pcm)
                    gated
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(res.pcm, 56) }
                val stats = WavAudioProcessor.computeStats(res.pcm, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = res.pcm.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) _dialogueState.update { it.copy(lastResult = updated) }
                else _singleState.update { it.copy(lastResult = updated) }
                _lastGatedPercent.value = res.gatedPercent
                _isApplyingNoiseGate.value = false
                player.playFile(currentRes.audioPath, label = "Noise Gated")
                notify("Noise Gate applied (${res.gatedPercent}% quiet frames polished)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isApplyingNoiseGate.value = false
                notify("Noise Gate failed: ${e.localizedMessage}")
            }
        }
    }

    fun applyExciterToMaster(config: ExciterConfig, isDialogue: Boolean) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _isApplyingExciter.value) return
        viewModelScope.launch {
            _isApplyingExciter.value = true
            try {
                val processed = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    captureAbSnapshot(wavFile, isDialogue)
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val excited = HarmonicExciterEngine.applyExciter(raw, config)
                    WavAudioProcessor.writeWav(wavFile, excited)
                    excited
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(processed, 56) }
                val stats = WavAudioProcessor.computeStats(processed, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = processed.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) _dialogueState.update { it.copy(lastResult = updated) }
                else _singleState.update { it.copy(lastResult = updated) }
                _isApplyingExciter.value = false
                player.playFile(currentRes.audioPath, label = "Clarity Boosted")
                notify("Applied Harmonic Exciter to master")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isApplyingExciter.value = false
                notify("Exciter failed: ${e.localizedMessage}")
            }
        }
    }

    fun scanTeaserHighlights(clipDurationSec: Int, isDialogue: Boolean) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _teaserCutterState.value.isScanning) return
        viewModelScope.launch {
            _teaserCutterState.update { it.copy(isScanning = true) }
            try {
                val highlights = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    val raw = WavAudioProcessor.readWav(wavFile)
                    TeaserCutterEngine.detectHighlights(raw, clipDurationSec = clipDurationSec, maxCandidates = 3)
                }
                _teaserCutterState.update { it.copy(isScanning = false, highlights = highlights) }
                notify("Found ${highlights.size} peak highlight(s)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _teaserCutterState.update { it.copy(isScanning = false) }
                notify("Highlight scan failed: ${e.localizedMessage}")
            }
        }
    }

    fun exportTeaserHighlight(highlight: TeaserHighlight, isDialogue: Boolean) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _teaserCutterState.value.isScanning) return
        viewModelScope.launch {
            _teaserCutterState.update { it.copy(isScanning = true) }
            try {
                val outFile = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val sliced = TeaserCutterEngine.sliceWithFades(raw, highlight.startMs, highlight.durationMs, fadeMs = 240L)
                    val exportsDir = File(appContext.filesDir, "exports").apply { mkdirs() }
                    val target = File(exportsDir, "teaser_${highlight.index}_${System.currentTimeMillis()}.wav")
                    WavAudioProcessor.writeWav(target, sliced)
                    target
                }
                _teaserCutterState.update { it.copy(isScanning = false, lastExportedPath = outFile.absolutePath) }
                notify("Saved teaser clip: ${outFile.name}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _teaserCutterState.update { it.copy(isScanning = false) }
                notify("Export failed: ${e.localizedMessage}")
            }
        }
    }

    fun generateColdOpenPack(script: String, preferBengali: Boolean) {
        val clean = script.trim()
        if (clean.isEmpty() || _coldOpenState.value.isGenerating) return
        viewModelScope.launch {
            _coldOpenState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val pack = aiService.generateColdOpenAndCliffhanger(clean, preferBengali)
                _coldOpenState.value = ColdOpenUiState(isGenerating = false, pack = pack)
                notify("Generated ${pack.coldOpens.size} cold opens & cliffhanger (${pack.modelId})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _coldOpenState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Failed to generate cold opens.",
                    )
                }
            }
        }
    }

    // --------------------------------------------------------- Chapter 37 BD Cartoon Consistency & Storyboard AI

    fun generateCartoonConsistencyPack(script: String, characterName: String, preferBengali: Boolean) {
        val clean = script.trim()
        if (clean.isEmpty() || _cartoonConsistencyState.value.isGenerating) return
        viewModelScope.launch {
            _cartoonConsistencyState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val pack = aiService.generateBdCartoonConsistencyPack(clean, characterName, preferBengali)
                _cartoonConsistencyState.value = CartoonConsistencyUiState(isGenerating = false, pack = pack)
                notify("Built Consistency Pack (${pack.panels.size} panels, ${pack.modelId})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _cartoonConsistencyState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Failed to build consistency pack.",
                    )
                }
            }
        }
    }

    // --------------------------------------------------------- Chapter 38 Lifelike Bangladeshi Human Suite

    fun applyHumanizerToMaster(config: HumanizerConfig, isDialogue: Boolean) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _isApplyingHumanizer.value) return
        viewModelScope.launch {
            _isApplyingHumanizer.value = true
            try {
                val processed = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    captureAbSnapshot(wavFile, isDialogue)
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val humanized = VoiceHumanizerEngine.applyHumanizer(raw, config)
                    WavAudioProcessor.writeWav(wavFile, humanized)
                    humanized
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(processed, 56) }
                val stats = WavAudioProcessor.computeStats(processed, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = processed.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) _dialogueState.update { it.copy(lastResult = updated) }
                else _singleState.update { it.copy(lastResult = updated) }
                _isApplyingHumanizer.value = false
                player.playFile(currentRes.audioPath, label = "Humanized Voice")
                notify("Applied natural voice humanizer to master")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isApplyingHumanizer.value = false
                notify("Humanizer failed: ${e.localizedMessage}")
            }
        }
    }

    fun mixBdAmbienceToMaster(preset: BdAmbiencePreset, levelDb: Float, isDialogue: Boolean) {
        val currentRes = if (isDialogue) _dialogueState.value.lastResult else _singleState.value.lastResult
        if (currentRes == null || _isMixingBdAmbience.value) return
        viewModelScope.launch {
            _isMixingBdAmbience.value = true
            try {
                val processed = withContext(Dispatchers.IO) {
                    val wavFile = File(currentRes.audioPath)
                    if (!wavFile.exists()) error("Master audio missing.")
                    captureAbSnapshot(wavFile, isDialogue)
                    val raw = WavAudioProcessor.readWav(wavFile)
                    val mixed = BdAmbienceMixerEngine.mixOntoMaster(raw, preset, levelDb)
                    WavAudioProcessor.writeWav(wavFile, mixed)
                    mixed
                }
                val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(processed, 56) }
                val stats = WavAudioProcessor.computeStats(processed, clipCount = 1)
                val updated = currentRes.copy(
                    durationMs = processed.durationMs,
                    waveformPeaks = peaks,
                    mixStats = stats,
                )
                if (isDialogue) _dialogueState.update { it.copy(lastResult = updated) }
                else _singleState.update { it.copy(lastResult = updated) }
                _isMixingBdAmbience.value = false
                player.playFile(currentRes.audioPath, label = "BD Ambience: ${preset.label}")
                notify("Mixed ${preset.label} (${levelDb.toInt()} dB) onto master")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isMixingBdAmbience.value = false
                notify("Ambience mix failed: ${e.localizedMessage}")
            }
        }
    }

    fun generateHumanProsody(script: String, preferBengali: Boolean) {
        val clean = script.trim()
        if (clean.isEmpty() || _humanProsodyState.value.isLoading) return
        viewModelScope.launch {
            _humanProsodyState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val report = aiService.directHumanProsody(clean, preferBengali)
                _humanProsodyState.value = HumanProsodyUiState(isLoading = false, report = report)
                notify("Directed prosody with ${report.highlights.size} pause cues")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _humanProsodyState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to analyze prosody.",
                    )
                }
            }
        }
    }

    fun generatePhotorealBdHumanPack(
        script: String,
        subjectHint: String,
        lensStyle: String,
        preferBengali: Boolean,
    ) {
        val clean = script.trim()
        if (clean.isEmpty() || _photorealHumanState.value.isGenerating) return
        viewModelScope.launch {
            _photorealHumanState.update { it.copy(isGenerating = true, errorMessage = null) }
            try {
                val pack = aiService.generatePhotorealBdHumanPack(clean, subjectHint, lensStyle, preferBengali)
                _photorealHumanState.value = PhotorealHumanUiState(isGenerating = false, pack = pack)
                notify("Built Photoreal BD Human Pack (${pack.shots.size} shots)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _photorealHumanState.update {
                    it.copy(
                        isGenerating = false,
                        errorMessage = e.localizedMessage ?: "Failed to build photoreal prompt pack.",
                    )
                }
            }
        }
    }

    fun deleteHistoryItem(item: HistoryEntity) {
        viewModelScope.launch {
            if (player.state.value.activePath == item.audioPath) player.stop()
            repository.deleteHistoryItem(item)
            _favoriteHistoryIds.update { ids ->
                if (item.id in ids) {
                    val next = ids - item.id
                    favoritesPrefs.edit { putStringSet("favorite_history_ids", next) }
                    next
                } else ids
            }
            notify("Removed from history")
        }
    }

    fun clearAllHistory() {
        val current = historyItems.value
        viewModelScope.launch {
            player.stop()
            repository.clearAllHistory(current)
            _favoriteHistoryIds.value = emptySet()
            favoritesPrefs.edit { putStringSet("favorite_history_ids", emptySet()) }
            notify("Cleared all device history")
        }
    }

    fun reuseHistoryInStudio(item: HistoryEntity) {
        if (item.mode == "dialogue") {
            _dialogueState.update { it.copy(script = item.textPreview) }
            _selectedTab.value = StudioTab.DIALOGUE
            notify("Loaded into Dialogue Lab")
        } else {
            _singleState.update { it.copy(text = item.textPreview) }
            _selectedTab.value = StudioTab.STUDIO
            notify("Loaded into Single Studio")
        }
    }

    fun shareAsM4a(context: Context, wavPath: String, title: String) {
        val wavFile = File(wavPath)
        if (!wavFile.exists()) {
            notify("Audio file no longer exists on device.")
            return
        }
        viewModelScope.launch {
            try {
                notify("Encoding compact M4A…")
                val outFile = File(ttsEngine.exportsDir, "${wavFile.nameWithoutExtension}.m4a")
                val encoded = AudioMastering.encodeWavToM4a(wavFile, outFile)
                ShareUtils.shareAudioFile(context, encoded.absolutePath, title, mimeType = "audio/mp4")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notify("M4A export failed: ${e.localizedMessage}")
            }
        }
    }

    private suspend fun applyMasteringToResult(
        result: SynthesisResult,
        preset: MasteringPreset,
        target: LoudnessTarget,
        clipCount: Int,
    ): SynthesisResult {
        if (preset == MasteringPreset.CLEAN && target == LoudnessTarget.NONE) return result
        val wavFile = File(result.audioPath)
        if (!wavFile.exists()) return result
        val (processed, stats) = AudioMastering.applyMasteringToFile(wavFile, preset, target, clipCount)
        val peaks = withContext(Dispatchers.IO) { WavAudioProcessor.extractWaveformPeaks(processed, 56) }
        return result.copy(mixStats = stats, waveformPeaks = peaks)
    }

    private fun parseSrtToCues(srt: String): List<SubtitleCue> {
        if (srt.isBlank()) return emptyList()
        val timeRegex = Regex("(\\d{2}):(\\d{2}):(\\d{2}),(\\d{3})\\s*-->\\s*(\\d{2}):(\\d{2}):(\\d{2}),(\\d{3})")
        val cues = mutableListOf<SubtitleCue>()
        val blocks = srt.trim().split(Regex("\\r?\\n\\r?\\n"))
        blocks.forEachIndexed { idx, block ->
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val timeLineIdx = lines.indexOfFirst { timeRegex.containsMatchIn(it) }
            if (timeLineIdx >= 0) {
                val m = timeRegex.find(lines[timeLineIdx]) ?: return@forEachIndexed
                val startMs = m.groupValues[1].toLong() * 3_600_000L +
                    m.groupValues[2].toLong() * 60_000L +
                    m.groupValues[3].toLong() * 1_000L +
                    m.groupValues[4].toLong()
                val endMs = m.groupValues[5].toLong() * 3_600_000L +
                    m.groupValues[6].toLong() * 60_000L +
                    m.groupValues[7].toLong() * 1_000L +
                    m.groupValues[8].toLong()
                val text = lines.drop(timeLineIdx + 1).joinToString(" ")
                if (text.isNotEmpty()) {
                    cues += SubtitleCue(startMs = startMs, endMs = endMs, text = text)
                }
            }
        }
        return cues
    }

    suspend fun loadWaveformPeaks(path: String, barCount: Int = 56): List<Float> =
        withContext(Dispatchers.IO) {
            val file = File(path)
            if (!file.exists()) return@withContext emptyList()
            WavAudioProcessor.extractWaveformPeaks(WavAudioProcessor.readWav(file), barCount)
        }

    // --------------------------------------------------------- Utilities

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readAudioDurationMs(uri: Uri): Long {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(appContext, uri)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { mmr.release() }
        }
    }

    private fun readAudioFileDurationMs(file: File): Long {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(file.absolutePath)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { mmr.release() }
        }
    }

    @Suppress("DEPRECATION")
    private fun decodeBitmap(uri: Uri): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val src = ImageDecoder.createSource(appContext.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                val maxDim = 1024
                val w = info.size.width
                val h = info.size.height
                if (w > maxDim || h > maxDim) {
                    val scale = maxDim.toFloat() / maxOf(w, h)
                    decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                }
            }
        } else {
            MediaStore.Images.Media.getBitmap(appContext.contentResolver, uri)
        }
    }

    override fun onCleared() {
        stopLiveConversation()
        micRecorder.release()
        player.stop()
        ttsEngine.shutdown()
        super.onCleared()
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

class StudioViewModelFactory(
    private val appContext: Context,
    private val ttsEngine: AndroidTtsEngine,
    private val repository: StudioRepository,
    private val cloudRepo: CloudStudioRepository,
    private val aiService: GeminiAiService,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        StudioViewModel(appContext, ttsEngine, repository, cloudRepo, aiService) as T
}
