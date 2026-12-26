package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.CloneTrainingHyperparams
import com.example.engine.ClonedSpeakerModel
import com.example.engine.DeviceVoiceInfo
import com.example.engine.NeuralVoiceProfile
import com.example.engine.PlaybackState
import com.example.engine.VoiceEmbeddingProfile
import com.example.firebase.MusicTrackRecord
import com.example.firebase.TranscriptRecord
import com.example.ui.LiveVoiceUiState
import com.example.ui.MusicLabUiState
import com.example.ui.TranscribeUiState
import com.example.ui.VoiceCloningUiState
import com.example.ui.VoiceEmbeddingUiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

enum class AiLabMode(val label: String, val icon: ImageVector, val accent: Color) {
    TRANSCRIBE("Transcribe", Icons.Rounded.Mic, CyanAccent),
    LIVE("Live", Icons.Rounded.GraphicEq, MintAccent),
    MUSIC("Music", Icons.Rounded.MusicNote, VioletAccent),
    VOICE_LAB("Voice Lab", Icons.Rounded.Fingerprint, AmberWarning),
    CLONING("Cloning", Icons.Rounded.Psychology, MintAccent),
}

@Composable
fun AiLabScreen(
    activeMode: AiLabMode,
    onSelectMode: (AiLabMode) -> Unit,
    transcribeState: TranscribeUiState,
    savedTranscripts: List<TranscriptRecord>,
    liveState: LiveVoiceUiState,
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
    onTranscribeUri: (Uri) -> Unit,
    onTranslateTranscript: (String) -> Unit,
    onSendTranscriptToStudio: (String) -> Unit,
    onSendTranscriptToDialogue: (String) -> Unit,
    onDeleteTranscript: (String) -> Unit,
    onSelectLiveVoice: (String) -> Unit,
    onLivePromptChange: (String) -> Unit,
    onStartLiveConversation: () -> Unit,
    onStopLiveConversation: () -> Unit,
    onSaveLiveTranscript: () -> Unit,
    onSendLiveToDialogue: () -> Unit,
    onSelectMusicModel: (String) -> Unit,
    onMusicPromptChange: (String) -> Unit,
    onToggleInstrumental: (Boolean) -> Unit,
    onSelectMusicImage: (Uri) -> Unit,
    onClearMusicImage: () -> Unit,
    onSelectMusicAudio: (Uri) -> Unit,
    onClearMusicAudio: () -> Unit,
    onGenerateMusic: () -> Unit,
    onStartEmbeddingRecording: () -> Unit,
    onStopEmbeddingAndAnalyze: () -> Unit,
    onImportEmbeddingUri: (Uri) -> Unit,
    onAnalyzeEmbeddingWithAi: () -> Unit,
    onSaveEmbedding: (String) -> Unit,
    onSelectSavedEmbedding: (VoiceEmbeddingProfile) -> Unit,
    onToggleCompareEmbedding: (String) -> Unit,
    onDeleteSavedEmbedding: (String) -> Unit,
    onApplyEmbeddingToStudio: (VoiceEmbeddingProfile, Boolean) -> Unit,
    onPreviewMatchedProfile: (NeuralVoiceProfile) -> Unit,
    onStopAudition: () -> Unit,
    onUseMatchedProfile: (NeuralVoiceProfile) -> Unit,
    onCloneModelNameChange: (String) -> Unit,
    onCloneSelectBaseVoice: (String) -> Unit,
    onCloneStartRecording: () -> Unit,
    onCloneStopAndAddClip: () -> Unit,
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
    onTogglePlay: (String) -> Unit,
    onSeek: (Float, String) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLoop: () -> Unit,
    onDeleteMusicTrack: (String) -> Unit,
    onNotify: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .horizontalScroll(rememberScrollState())
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AiLabMode.entries.forEach { item ->
                val selected = activeMode == item
                val bg by animateColorAsState(
                    targetValue = if (selected) item.accent.copy(alpha = 0.16f) else Color.Transparent,
                    label = "aiLabTabBg",
                )
                Row(
                    modifier = Modifier
                        .widthIn(min = 82.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .clickable { onSelectMode(item) }
                        .padding(horizontal = 12.dp)
                        .testTag("ai_lab_tab_${item.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (selected) item.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) item.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Crossfade(
            targetState = activeMode,
            modifier = Modifier.weight(1f),
            label = "aiLabMode",
        ) { active ->
            when (active) {
                AiLabMode.TRANSCRIBE -> TranscribeScreen(
                    state = transcribeState,
                    savedTranscripts = savedTranscripts,
                    onLanguageHintChange = onLanguageHintChange,
                    onToggleTimestamps = onToggleTimestamps,
                    onStartRecording = onStartRecording,
                    onStopAndTranscribe = onStopAndTranscribe,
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
                    onStartConversation = onStartLiveConversation,
                    onStopConversation = onStopLiveConversation,
                    onSaveTranscript = onSaveLiveTranscript,
                    onSendToDialogue = onSendLiveToDialogue,
                    onNotify = onNotify,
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
                    onImportSampleUri = onImportEmbeddingUri,
                    onAnalyzeWithAi = onAnalyzeEmbeddingWithAi,
                    onSaveEmbedding = onSaveEmbedding,
                    onSelectSavedEmbedding = onSelectSavedEmbedding,
                    onToggleCompareEmbedding = onToggleCompareEmbedding,
                    onDeleteSavedEmbedding = onDeleteSavedEmbedding,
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
                    onNotify = onNotify,
                )
            }
        }
    }
}
