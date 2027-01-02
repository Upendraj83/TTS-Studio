package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AudiogramAspectRatio
import com.example.engine.CloneTrainingHyperparams
import com.example.engine.ClonedSpeakerModel
import com.example.engine.DeviceVoiceInfo
import com.example.engine.DocumentHistoryItem
import com.example.engine.LivePhraseEntry
import com.example.engine.NeuralVoiceProfile
import com.example.engine.PlaybackState
import com.example.engine.SceneAudioSource
import com.example.engine.SceneColorFilter
import com.example.engine.SceneMotionStyle
import com.example.engine.SceneSubtitlePosition
import com.example.engine.SceneSubtitleSize
import com.example.engine.SceneSubtitleStyle
import com.example.engine.SceneVisualizerStyle
import com.example.engine.VoiceEmbeddingProfile
import com.example.firebase.MusicTrackRecord
import com.example.firebase.TranscriptRecord
import com.example.ui.DocsAnalyzerUiState
import com.example.ui.LiveTurn
import com.example.ui.LiveVoiceUiState
import com.example.ui.MusicLabUiState
import com.example.ui.SceneVideoUiState
import com.example.ui.TranscribeUiState
import com.example.ui.VoiceCloningUiState
import com.example.ui.VoiceEmbeddingUiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

enum class AiLabMode(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
) {
    TRANSCRIBE(
        label = "Transcribe",
        subtitle = "Record or import audio into timestamped transcripts",
        icon = Icons.Rounded.Mic,
        accent = CyanAccent,
    ),
    LIVE(
        label = "Live / Translate",
        subtitle = "Real-time Gemini voice chat & speech translation",
        icon = Icons.Rounded.GraphicEq,
        accent = MintAccent,
    ),
    DOCS(
        label = "Docs",
        subtitle = "Analyze PDF/Office files, Q&A & 2-speaker podcast",
        icon = Icons.Rounded.Description,
        accent = CyanAccent,
    ),
    SCENES(
        label = "Scenes MP4",
        subtitle = "AI artwork animated into H.264 MP4 with synced audio",
        icon = Icons.Rounded.MovieCreation,
        accent = VioletAccent,
    ),
    MUSIC(
        label = "Music",
        subtitle = "Generate instrumental scores & background beds",
        icon = Icons.Rounded.MusicNote,
        accent = VioletAccent,
    ),
    VOICE_LAB(
        label = "Voice Lab",
        subtitle = "Analyze vocal embeddings & match neural profiles",
        icon = Icons.Rounded.Fingerprint,
        accent = AmberWarning,
    ),
    CLONING(
        label = "Cloning",
        subtitle = "Guided sample recording wizard & custom models",
        icon = Icons.Rounded.Psychology,
        accent = MintAccent,
    ),
}

private data class AiLabCategory(
    val title: String,
    val description: String,
    val accent: Color,
    val modes: List<AiLabMode>,
)

private val aiLabCategories = listOf(
    AiLabCategory(
        title = "Voice & Translation",
        description = "Capture speech, translate live, and speak in your studio voice",
        accent = CyanAccent,
        modes = listOf(AiLabMode.TRANSCRIBE, AiLabMode.LIVE),
    ),
    AiLabCategory(
        title = "Content & Video",
        description = "Turn documents into podcasts, score audio, and export MP4 reels",
        accent = VioletAccent,
        modes = listOf(AiLabMode.DOCS, AiLabMode.SCENES, AiLabMode.MUSIC),
    ),
    AiLabCategory(
        title = "Voice Engineering",
        description = "Extract vocal DNA and train custom speaker models",
        accent = MintAccent,
        modes = listOf(AiLabMode.VOICE_LAB, AiLabMode.CLONING),
    ),
)

@Composable
fun AiLabScreen(
    activeMode: AiLabMode,
    showingHub: Boolean,
    onOpenHub: () -> Unit,
    onSelectMode: (AiLabMode) -> Unit,
    transcribeState: TranscribeUiState,
    savedTranscripts: List<TranscriptRecord>,
    liveState: LiveVoiceUiState,
    livePhrasebook: List<LivePhraseEntry> = emptyList(),
    docsState: DocsAnalyzerUiState,
    docsHistory: List<DocumentHistoryItem>,
    sceneVideoState: SceneVideoUiState,
    hasSceneStudioAudio: Boolean,
    hasSceneDialogueAudio: Boolean = false,
    hasSceneProjectAudio: Boolean,
    hasSceneMusicAudio: Boolean,
    musicState: MusicLabUiState,
    savedMusicTracks: List<MusicTrackRecord>,
    embeddingState: VoiceEmbeddingUiState,
    savedEmbeddings: List<VoiceEmbeddingProfile>,
    cloningState: VoiceCloningUiState,
    savedSpeakerModels: List<ClonedSpeakerModel>,
    voices: List<DeviceVoiceInfo>,
    activeAuditionKey: String?,
    playback: PlaybackState,
    onLanguageHintChange: (String) -> Unit,
    onToggleTimestamps: (Boolean) -> Unit,
    onStartRecording: () -> Unit,
    onStopAndTranscribe: () -> Unit,
    onDiscardTranscribeRecording: () -> Unit = {},
    onTranscribeUri: (Uri) -> Unit,
    onTranslateTranscript: (String) -> Unit,
    onSendTranscriptToStudio: (String) -> Unit,
    onSendTranscriptToDialogue: (String) -> Unit,
    onDeleteTranscript: (String) -> Unit,
    onSelectLiveVoice: (String) -> Unit,
    onLivePromptChange: (String) -> Unit,
    onToggleLiveTranslateMode: (Boolean) -> Unit,
    onSelectLiveSourceLanguage: (String) -> Unit,
    onSelectLiveTargetLanguage: (String) -> Unit,
    onSwapLiveLanguages: () -> Unit,
    onStartLiveConversation: () -> Unit,
    onStopLiveConversation: () -> Unit,
    onSaveLiveTranscript: () -> Unit,
    onSendLiveToDialogue: () -> Unit,
    onSpeakLiveTranslation: (String) -> Unit,
    onSaveLiveTurnToPhrasebook: (LiveTurn) -> Unit = {},
    onToggleLivePhraseFavorite: (String) -> Unit = {},
    onDeleteLivePhrase: (String) -> Unit = {},
    onSendLivePhraseToStudio: (String) -> Unit = {},
    onPickDocumentUri: (Uri) -> Unit,
    onDocsQuestionChange: (String) -> Unit,
    onAskDocQuestion: () -> Unit,
    onConvertDocToPodcast: (String) -> Unit,
    onSendDocToScenesMp4: (String, String) -> Unit = { _, _ -> },
    onLoadDocHistoryItem: (DocumentHistoryItem) -> Unit,
    onDeleteDocHistoryItem: (String) -> Unit,
    onScenePromptChange: (String) -> Unit,
    onSceneCaptionChange: (String) -> Unit,
    onSelectSceneAspectRatio: (AudiogramAspectRatio) -> Unit,
    onSelectSceneMotionStyle: (SceneMotionStyle) -> Unit,
    onSelectSceneAudioSource: (SceneAudioSource) -> Unit,
    onToggleSceneSyncedSubtitles: (Boolean) -> Unit = {},
    onToggleSceneWaveformOverlay: (Boolean) -> Unit = {},
    onToggleSceneKaraokeHighlight: (Boolean) -> Unit = {},
    onSelectSceneColorFilter: (SceneColorFilter) -> Unit = {},
    onSelectSceneVisualizerStyle: (SceneVisualizerStyle) -> Unit = {},
    onToggleSceneSafeZoneGuide: (Boolean) -> Unit = {},
    onSelectSceneSubtitleStyle: (SceneSubtitleStyle) -> Unit = {},
    onSelectSceneSubtitlePosition: (SceneSubtitlePosition) -> Unit = {},
    onSelectSceneSubtitleSize: (SceneSubtitleSize) -> Unit = {},
    onSceneWatermarkChange: (String) -> Unit = {},
    onSceneIntroTitleChange: (String) -> Unit = {},
    onSceneOutroCtaChange: (String) -> Unit = {},
    onAttachSceneAiMusicBed: () -> Unit = {},
    onImportSceneBgMusicUri: (Uri) -> Unit = {},
    onClearSceneBgMusicBed: () -> Unit = {},
    onSceneBgMusicGainChange: (Float) -> Unit = {},
    onSceneBgMusicDuckDepthChange: (Float) -> Unit = {},
    onImportSceneAudioUri: (Uri) -> Unit,
    onSceneDurationChange: (Int) -> Unit,
    onPickScenePhoto: (Uri) -> Unit,
    onClearScenePhoto: () -> Unit,
    onAddCurrentSceneToStoryboard: () -> Unit = {},
    onPickSceneStoryboardPhotos: (List<Uri>) -> Unit = {},
    onRemoveSceneSlide: (String) -> Unit = {},
    onMoveSceneSlide: (String, Int) -> Unit = { _, _ -> },
    onUpdateSceneSlideCaption: (String, String) -> Unit = { _, _ -> },
    onClearSceneStoryboard: () -> Unit = {},
    onGenerateSceneArt: () -> Unit,
    onExportSceneVideo: () -> Unit,
    onSelectMusicModel: (String) -> Unit,
    onMusicPromptChange: (String) -> Unit,
    onToggleInstrumental: (Boolean) -> Unit,
    onSelectMusicImage: (Uri) -> Unit,
    onClearMusicImage: () -> Unit,
    onSelectMusicAudio: (Uri) -> Unit,
    onClearMusicAudio: () -> Unit,
    onGenerateMusic: () -> Unit,
    onSendMusicToScenesMp4: () -> Unit = {},
    onLoadSavedMusicPrompt: (MusicTrackRecord) -> Unit = {},
    onStartEmbeddingRecording: () -> Unit,
    onStopEmbeddingAndAnalyze: () -> Unit,
    onDiscardEmbeddingRecording: () -> Unit = {},
    onImportEmbeddingUri: (Uri) -> Unit,
    onAnalyzeEmbeddingWithAi: () -> Unit,
    onSaveEmbedding: (String) -> Unit,
    onSelectSavedEmbedding: (VoiceEmbeddingProfile) -> Unit,
    onToggleCompareEmbedding: (String) -> Unit,
    onDeleteSavedEmbedding: (String) -> Unit,
    onRenameSavedEmbedding: (String, String) -> Unit = { _, _ -> },
    onExportAllEmbeddings: (List<VoiceEmbeddingProfile>, String) -> Unit = { _, _ -> },
    onImportEmbeddingsUri: (Uri) -> Unit = {},
    onApplyEmbeddingToStudio: (VoiceEmbeddingProfile, Boolean) -> Unit,
    onPreviewMatchedProfile: (NeuralVoiceProfile) -> Unit,
    onStopAudition: () -> Unit,
    onUseMatchedProfile: (NeuralVoiceProfile) -> Unit,
    onCloneModelNameChange: (String) -> Unit,
    onCloneSelectBaseVoice: (String) -> Unit,
    onCloneStartRecording: () -> Unit,
    onCloneStopAndAddClip: () -> Unit,
    onCloneStopAndAddLabeledClip: (String?, String?) -> Unit,
    onCloneDiscardRecording: () -> Unit = {},
    onCloneImportClipUri: (Uri) -> Unit,
    onCloneRemoveClip: (String) -> Unit,
    onCloneUpdateHyperparams: (CloneTrainingHyperparams) -> Unit,
    onCloneAnalyzeWithAi: () -> Unit,
    onCloneTrainModel: () -> Unit,
    onCloneTestTextChange: (String) -> Unit,
    onCloneSynthesizePreview: () -> Unit,
    onCloneSaveModel: () -> Unit,
    onCloneDeployAsPreset: (ClonedSpeakerModel) -> Unit,
    onCloneLoadSavedModel: (ClonedSpeakerModel) -> Unit,
    onCloneDeleteSavedModel: (String) -> Unit,
    onCloneResetDraft: () -> Unit,
    onAuditionVoice: (String) -> Unit,
    onShareM4a: (String, String) -> Unit,
    onCloneExportModelsJson: (List<ClonedSpeakerModel>, String) -> Unit = { _, _ -> },
    onCloneImportModelsJsonUri: (Uri) -> Unit = {},
    onTogglePlay: (String) -> Unit,
    onSeek: (Float, String) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLoop: () -> Unit,
    onDeleteMusicTrack: (String) -> Unit,
    onNotify: (String) -> Unit,
) {
    BackHandler(enabled = !showingHub) {
        onOpenHub()
    }

    Crossfade(
        targetState = if (showingHub) null else activeMode,
        modifier = Modifier.fillMaxSize(),
        label = "aiLabHubOrTool",
    ) { selected ->
        if (selected == null) {
            AiLabCategoryHub(
                transcriptCount = savedTranscripts.size,
                docsHistoryCount = docsHistory.size,
                musicCount = savedMusicTracks.size,
                embeddingCount = savedEmbeddings.size,
                cloneCount = savedSpeakerModels.size,
                onSelectMode = onSelectMode,
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onOpenHub,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("ai_lab_all_tools_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = "All AI Lab tools",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "All Tools",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(selected.accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = selected.icon,
                                    contentDescription = null,
                                    tint = selected.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selected.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = selected.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (selected) {
                        AiLabMode.TRANSCRIBE -> TranscribeScreen(
                            state = transcribeState,
                            savedTranscripts = savedTranscripts,
                            onLanguageHintChange = onLanguageHintChange,
                            onToggleTimestamps = onToggleTimestamps,
                            onStartRecording = onStartRecording,
                            onStopAndTranscribe = onStopAndTranscribe,
                            onDiscardRecording = onDiscardTranscribeRecording,
                            onTranscribeUri = onTranscribeUri,
                            onTranslateTranscript = onTranslateTranscript,
                            onSendToStudio = onSendTranscriptToStudio,
                            onSendToDialogue = onSendTranscriptToDialogue,
                            onDeleteTranscript = onDeleteTranscript,
                            onNotify = onNotify,
                        )

                        AiLabMode.LIVE -> LiveVoiceScreen(
                            state = liveState,
                            onSelectVoice = onSelectLiveVoice,
                            onSystemPromptChange = onLivePromptChange,
                            onToggleTranslateMode = onToggleLiveTranslateMode,
                            onSelectSourceLanguage = onSelectLiveSourceLanguage,
                            onSelectTargetLanguage = onSelectLiveTargetLanguage,
                            onSwapLanguages = onSwapLiveLanguages,
                            onStartConversation = onStartLiveConversation,
                            onStopConversation = onStopLiveConversation,
                            onSaveTranscript = onSaveLiveTranscript,
                            onSendToDialogue = onSendLiveToDialogue,
                            onSpeakTranslation = onSpeakLiveTranslation,
                            phrasebook = livePhrasebook,
                            onSaveTurnToPhrasebook = onSaveLiveTurnToPhrasebook,
                            onTogglePhraseFavorite = onToggleLivePhraseFavorite,
                            onDeletePhrase = onDeleteLivePhrase,
                            onSendPhraseToStudio = onSendLivePhraseToStudio,
                            onNotify = onNotify,
                        )

                        AiLabMode.DOCS -> DocsAnalyzerScreen(
                            state = docsState,
                            history = docsHistory,
                            onPickDocument = onPickDocumentUri,
                            onQuestionChange = onDocsQuestionChange,
                            onAskQuestion = onAskDocQuestion,
                            onConvertToPodcast = onConvertDocToPodcast,
                            onLoadHistoryItem = onLoadDocHistoryItem,
                            onDeleteHistoryItem = onDeleteDocHistoryItem,
                            onSendToStudio = onSendTranscriptToStudio,
                            onSendToDialogue = onSendTranscriptToDialogue,
                            onSendToScenesMp4 = onSendDocToScenesMp4,
                            onNotify = onNotify,
                        )

                        AiLabMode.SCENES -> SceneVideoScreen(
                            state = sceneVideoState,
                            hasStudioAudio = hasSceneStudioAudio,
                            hasDialogueAudio = hasSceneDialogueAudio,
                            hasProjectAudio = hasSceneProjectAudio,
                            hasMusicAudio = hasSceneMusicAudio,
                            onPromptChange = onScenePromptChange,
                            onCaptionChange = onSceneCaptionChange,
                            onSelectAspectRatio = onSelectSceneAspectRatio,
                            onSelectMotionStyle = onSelectSceneMotionStyle,
                            onSelectAudioSource = onSelectSceneAudioSource,
                            onToggleSyncedSubtitles = onToggleSceneSyncedSubtitles,
                            onToggleWaveformOverlay = onToggleSceneWaveformOverlay,
                            onToggleKaraokeHighlight = onToggleSceneKaraokeHighlight,
                            onSelectColorFilter = onSelectSceneColorFilter,
                            onSelectVisualizerStyle = onSelectSceneVisualizerStyle,
                            onToggleSafeZoneGuide = onToggleSceneSafeZoneGuide,
                            onSelectSubtitleStyle = onSelectSceneSubtitleStyle,
                            onSelectSubtitlePosition = onSelectSceneSubtitlePosition,
                            onSelectSubtitleSize = onSelectSceneSubtitleSize,
                            onWatermarkTextChange = onSceneWatermarkChange,
                            onIntroTitleCardChange = onSceneIntroTitleChange,
                            onOutroCtaChange = onSceneOutroCtaChange,
                            onAttachAiMusicBed = onAttachSceneAiMusicBed,
                            onImportBgMusicUri = onImportSceneBgMusicUri,
                            onClearBgMusicBed = onClearSceneBgMusicBed,
                            onBgMusicGainChange = onSceneBgMusicGainChange,
                            onBgMusicDuckDepthChange = onSceneBgMusicDuckDepthChange,
                            onImportAudioUri = onImportSceneAudioUri,
                            onDurationChange = onSceneDurationChange,
                            onPickPhoto = onPickScenePhoto,
                            onClearPhoto = onClearScenePhoto,
                            onAddCurrentToStoryboard = onAddCurrentSceneToStoryboard,
                            onPickStoryboardPhotos = onPickSceneStoryboardPhotos,
                            onRemoveSlide = onRemoveSceneSlide,
                            onMoveSlide = onMoveSceneSlide,
                            onUpdateSlideCaption = onUpdateSceneSlideCaption,
                            onClearStoryboard = onClearSceneStoryboard,
                            onGenerateSceneImage = onGenerateSceneArt,
                            onExportVideo = onExportSceneVideo,
                        )

                        AiLabMode.MUSIC -> MusicLabScreen(
                            state = musicState,
                            savedTracks = savedMusicTracks,
                            playback = playback,
                            onSelectModel = onSelectMusicModel,
                            onPromptChange = onMusicPromptChange,
                            onToggleInstrumental = onToggleInstrumental,
                            onSelectReferenceImage = onSelectMusicImage,
                            onClearReferenceImage = onClearMusicImage,
                            onSelectReferenceAudio = onSelectMusicAudio,
                            onClearReferenceAudio = onClearMusicAudio,
                            onGenerateMusic = onGenerateMusic,
                            onSendToScenesMp4 = onSendMusicToScenesMp4,
                            onLoadSavedPrompt = onLoadSavedMusicPrompt,
                            onTogglePlay = onTogglePlay,
                            onSeek = onSeek,
                            onDeleteTrack = onDeleteMusicTrack,
                        )

                        AiLabMode.VOICE_LAB -> VoiceEmbeddingScreen(
                            state = embeddingState,
                            savedEmbeddings = savedEmbeddings,
                            playback = playback,
                            activeAuditionKey = activeAuditionKey,
                            onStartRecording = onStartEmbeddingRecording,
                            onStopAndAnalyze = onStopEmbeddingAndAnalyze,
                            onDiscardRecording = onDiscardEmbeddingRecording,
                            onImportSampleUri = onImportEmbeddingUri,
                            onAnalyzeWithAi = onAnalyzeEmbeddingWithAi,
                            onSaveEmbedding = onSaveEmbedding,
                            onSelectSavedEmbedding = onSelectSavedEmbedding,
                            onToggleCompareEmbedding = onToggleCompareEmbedding,
                            onDeleteSavedEmbedding = onDeleteSavedEmbedding,
                            onRenameSavedEmbedding = onRenameSavedEmbedding,
                            onExportAllEmbeddings = onExportAllEmbeddings,
                            onImportEmbeddingsUri = onImportEmbeddingsUri,
                            onApplyToStudio = onApplyEmbeddingToStudio,
                            onPreviewMatchedProfile = onPreviewMatchedProfile,
                            onStopAudition = onStopAudition,
                            onUseMatchedProfile = onUseMatchedProfile,
                            onTogglePlay = onTogglePlay,
                            onSeek = onSeek,
                            onCycleSpeed = onCycleSpeed,
                            onToggleLoop = onToggleLoop,
                            onNotify = onNotify,
                        )

                        AiLabMode.CLONING -> VoiceCloningStudioScreen(
                            state = cloningState,
                            savedModels = savedSpeakerModels,
                            voices = voices,
                            playback = playback,
                            onModelNameChange = onCloneModelNameChange,
                            onSelectBaseVoice = onCloneSelectBaseVoice,
                            onStartRecording = onCloneStartRecording,
                            onStopAndAddClip = onCloneStopAndAddClip,
                            onStopAndAddLabeledClip = onCloneStopAndAddLabeledClip,
                            onDiscardRecording = onCloneDiscardRecording,
                            onImportClipUri = onCloneImportClipUri,
                            onRemoveClip = onCloneRemoveClip,
                            onUpdateHyperparams = onCloneUpdateHyperparams,
                            onAnalyzeWithAi = onCloneAnalyzeWithAi,
                            onTrainModel = onCloneTrainModel,
                            onTestTextChange = onCloneTestTextChange,
                            onSynthesizePreview = onCloneSynthesizePreview,
                            onSaveModel = onCloneSaveModel,
                            onDeployAsPreset = onCloneDeployAsPreset,
                            onLoadSavedModel = onCloneLoadSavedModel,
                            onDeleteSavedModel = onCloneDeleteSavedModel,
                            onResetDraft = onCloneResetDraft,
                            onAuditionVoice = onAuditionVoice,
                            onTogglePlay = onTogglePlay,
                            onSeek = onSeek,
                            onCycleSpeed = onCycleSpeed,
                            onToggleLoop = onToggleLoop,
                            onShareM4a = onShareM4a,
                            onExportModelsJson = onCloneExportModelsJson,
                            onImportModelsJsonUri = onCloneImportModelsJsonUri,
                            onNotify = onNotify,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiLabCategoryHub(
    transcriptCount: Int,
    docsHistoryCount: Int,
    musicCount: Int,
    embeddingCount: Int,
    cloneCount: Int,
    onSelectMode: (AiLabMode) -> Unit,
) {
    val badges = mapOf(
        AiLabMode.TRANSCRIBE to transcriptCount,
        AiLabMode.DOCS to docsHistoryCount,
        AiLabMode.MUSIC to musicCount,
        AiLabMode.VOICE_LAB to embeddingCount,
        AiLabMode.CLONING to cloneCount,
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ai_lab_category_hub"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "AI Lab Studio",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "Pick a focused workspace below. Tap All Tools or Back anytime to switch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        aiLabCategories.forEach { category ->
            item(key = category.title) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, category.accent.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = category.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = category.accent,
                            )
                            Text(
                                text = category.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        category.modes.forEach { mode ->
                            val count = badges[mode] ?: 0
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectMode(mode) }
                                    .testTag("ai_lab_tab_${mode.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(mode.accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = mode.icon,
                                            contentDescription = mode.label,
                                            tint = mode.accent,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (count > 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = mode.accent.copy(alpha = 0.16f),
                                                ) {
                                                    Text(
                                                        text = count.toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = mode.accent,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = mode.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
