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
import com.example.engine.AudioDecoder
import com.example.engine.AudioMastering
import com.example.engine.AudioMixStats
import com.example.engine.AudioPlayerController
import com.example.engine.AudiogramExporter
import com.example.engine.BuiltInPresets
import com.example.engine.CloneAiAnalysis
import com.example.engine.CloneSampleClip
import com.example.engine.CloneTrainingHyperparams
import com.example.engine.ClonedSpeakerModel
import com.example.engine.DeviceVoiceInfo
import com.example.engine.DialogueCastPreset
import com.example.engine.DialogueLine
import com.example.engine.DialogueTemplates
import com.example.engine.EmotionModulation
import com.example.engine.ImpulseResponsePreset
import com.example.engine.LineEmotion
import com.example.engine.LineEmotionConfig
import com.example.engine.LineMasteringStage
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
    val isAiBusy: Boolean = false,
    val isSynthesizing: Boolean = false,
    val progressLabel: String = "",
    val lastResult: SynthesisResult? = null,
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
    val isExportingBundle: Boolean = false,
    val lastBundlePath: String? = null,
)

data class TranscribeUiState(
    val isRecording: Boolean = false,
    val recordingAmplitude: Float = 0f,
    val recordingElapsedMs: Long = 0L,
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
    val selectedVoice: String = "PUCK",
    val systemPrompt: String = "You are a warm, concise voice partner inside TTS Studio. Reply naturally in short conversational turns.",
    val turns: List<LiveTurn> = emptyList(),
    val goAwayNotice: String? = null,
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
    val isAnalyzingClip: Boolean = false,
    val isAiAnalyzing: Boolean = false,
    val isTraining: Boolean = false,
    val currentEpoch: Int = 0,
    val totalEpochs: Int = 0,
    val trainingStatus: String = "",
    val hyperparams: CloneTrainingHyperparams = CloneTrainingHyperparams(),
    val aiAnalysis: CloneAiAnalysis? = null,
    val trainedModel: ClonedSpeakerModel? = null,
    val editingModelId: String? = null,
    val editingVersion: Int = 1,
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

    private val _musicState = MutableStateFlow(MusicLabUiState())
    val musicState: StateFlow<MusicLabUiState> = _musicState.asStateFlow()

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
                            _transcribeState.update { it.copy(isRecording = false, recordingAmplitude = 0f) }
                            _embeddingState.update { it.copy(isRecording = false, recordingAmplitude = 0f) }
                            _cloningState.update { it.copy(isRecording = false, recordingAmplitude = 0f) }
                        }
                    }
                }
        }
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
    }

    fun selectAiLabMode(mode: AiLabMode) {
        _aiLabMode.value = mode
    }

    fun openVoiceLab() {
        _aiLabMode.value = AiLabMode.VOICE_LAB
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
            notify("Deleted preset")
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

    fun updateDialogueScript(script: String) {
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
        _dialogueState.update { it.copy(script = formatted) }
    }

    fun loadDialogueTemplate(templateId: String) {
        val template = DialogueTemplates.all.firstOrNull { it.id == templateId } ?: return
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
        val resolvedVoice = preset?.voiceId?.takeIf { it.isNotBlank() }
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
                )
                player.playFile(
                    res.audioPath,
                    label = "${line.speaker} · ${preset?.displayName ?: line.emotionConfig.emotion.label}",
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
            val resolvedVoice = cloneModel?.baseVoiceId?.takeIf { it.isNotBlank() }?.let { ttsEngine.resolveVoiceId(it) }
                ?: preset?.voiceId?.takeIf { it.isNotBlank() }
                ?: state.speakerVoices[line.speaker]
                ?: ttsEngine.resolveVoiceId(line.voiceId.ifBlank { defaultVoice })
            val baseRate = cloneModel?.matchedRatePercent ?: preset?.ratePercent ?: 0
            val basePitch = cloneModel?.matchedPitchPercent ?: preset?.pitchPercent ?: 0
            val stage = if (cloneModel != null) {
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
            val entities = parsed.mapIndexed { idx, line ->
                val entityId = UUID.randomUUID().toString()
                if (line.emotionConfig.emotion != LineEmotion.NEUTRAL) {
                    newEmotions[entityId] = line.emotionConfig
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
            bgMusicPcm = null
            _openProjectId.value = project.id
            _projectEditorState.value = ProjectEditorUiState(
                masteringPreset = state.masteringPreset,
                loudnessTarget = state.loudnessTarget,
            )
            _selectedTab.value = StudioTab.PROJECTS
            launch { syncProjectToCloud(project.id) }
            notify("Saved dialogue to project \"$title\"")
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
                    mode = "dialogue",
                    onProgress = { cur, total, speaker ->
                        _dialogueState.update {
                            it.copy(progressLabel = "Rendering $cur/$total · $speaker")
                        }
                    },
                )
                val result = applyMasteringToResult(baseResult, state.masteringPreset, state.loudnessTarget, clipCount = parsed.size)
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
                _dialogueState.update { it.copy(lastResult = result, progressLabel = "") }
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

    fun stopMicAndTranscribe() {
        viewModelScope.launch {
            val durationMs = _transcribeState.value.recordingElapsedMs
            val wavFile = micRecorder.stopRecording()
            micOwner = MicOwner.NONE
            _transcribeState.update { it.copy(isRecording = false, recordingAmplitude = 0f) }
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
                it.copy(errorMessage = null, recordingElapsedMs = 0L, recordingAmplitude = 0f)
            }
        }
    }

    fun stopEmbeddingRecordingAndAnalyze() {
        viewModelScope.launch {
            val elapsedMs = _embeddingState.value.recordingElapsedMs
            val wavFile = micRecorder.stopRecording()
            micOwner = MicOwner.NONE
            _embeddingState.update { it.copy(isRecording = false, recordingAmplitude = 0f) }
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
                it.copy(errorMessage = null, recordingElapsedMs = 0L, recordingAmplitude = 0f)
            }
        }
    }

    fun stopCloneRecordingAndAddClip() {
        viewModelScope.launch {
            val elapsedMs = _cloningState.value.recordingElapsedMs
            val wavFile = micRecorder.stopRecording()
            micOwner = MicOwner.NONE
            _cloningState.update { it.copy(isRecording = false, recordingAmplitude = 0f) }
            if (wavFile == null || !wavFile.exists()) {
                _cloningState.update {
                    it.copy(errorMessage = "Recording was too short. Speak for at least 2 seconds.")
                }
                return@launch
            }
            val clipNum = _cloningState.value.clips.size + 1
            analyzeAndAddCloneClip(
                file = wavFile,
                label = "Take $clipNum (${TextAnalyzer.formatShortDuration(elapsedMs)})",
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

    private suspend fun analyzeAndAddCloneClip(file: File, label: String) {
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
            _cloningState.update {
                it.copy(
                    isAnalyzingClip = false,
                    clips = (it.clips + clip).take(8),
                    errorMessage = null,
                )
            }
            notify("Added \"$label\" (quality ${clip.qualityScore}%)")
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

    // --------------------------------------------------------- AI Live Voice

    fun selectLiveVoice(voiceName: String) {
        _liveState.update { it.copy(selectedVoice = voiceName) }
    }

    fun updateLiveSystemPrompt(prompt: String) {
        _liveState.update { it.copy(systemPrompt = prompt) }
    }

    fun startLiveConversation() {
        val state = _liveState.value
        if (state.isConnecting || state.isActive) return
        player.stop()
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
                    systemInstructionText = state.systemPrompt,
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
        _liveState.update { it.copy(isConnecting = false, isActive = false, goAwayNotice = null) }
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
        _projectEditorState.value = ProjectEditorUiState(rawMixPath = rawPath)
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
                AudiogramExporter.exportAudiogramMp4(
                    title = project.name,
                    subtitleLabel = mix?.voiceLabel ?: "Multi-Speaker Mix",
                    wavFile = File(wavPath),
                    cues = cues,
                    outputFile = outFile,
                    onProgress = { p -> _projectEditorState.update { it.copy(videoProgress = p) } },
                )
                _projectEditorState.update { it.copy(lastAudiogramPath = outFile.absolutePath) }
                notify("MP4 audiogram ready to share or save!")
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
                _projectEditorState.update { it.copy(bgMusicLabel = label) }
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
                _projectEditorState.update { it.copy(bgMusicLabel = label) }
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
        _projectEditorState.update { it.copy(bgMusicLabel = null) }
    }

    fun updateBgMusicGain(gainDb: Float) {
        _projectEditorState.update { it.copy(bgMusicGainDb = gainDb.coerceIn(-30f, 0f)) }
    }

    fun updateBgDuckDepth(depthDb: Float) {
        _projectEditorState.update { it.copy(bgDuckDepthDb = depthDb.coerceIn(-24f, 0f)) }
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
                notify("Imported ${backup.projects.size} projects & ${backup.presets.size} presets")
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
        val rules = activeProjectRules.value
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
                val mixResult = if (musicPcm != null && musicPcm.samples.isNotEmpty()) {
                    _projectEditorState.update { it.copy(statusText = "Ducking background music…") }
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

    fun deleteHistoryItem(item: HistoryEntity) {
        viewModelScope.launch {
            if (player.state.value.activePath == item.audioPath) player.stop()
            repository.deleteHistoryItem(item)
            notify("Removed from history")
        }
    }

    fun clearAllHistory() {
        val current = historyItems.value
        viewModelScope.launch {
            player.stop()
            repository.clearAllHistory(current)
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
