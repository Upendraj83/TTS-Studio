package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ShareUtils
import com.example.ui.components.EngineStatusPill
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.OnboardingTourDialog
import com.example.ui.screens.AiLabScreen
import com.example.ui.screens.DialogueLabScreen
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SingleStudioScreen
import com.example.ui.screens.VoicesScreen
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.VioletAccent

private data class NavItem(
    val tab: StudioTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navItems = listOf(
    NavItem(StudioTab.STUDIO, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    NavItem(StudioTab.DIALOGUE, Icons.Rounded.Forum, Icons.Outlined.Forum),
    NavItem(StudioTab.AI_LAB, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavItem(StudioTab.PROJECTS, Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen),
    NavItem(StudioTab.VOICES, Icons.Rounded.RecordVoiceOver, Icons.Outlined.RecordVoiceOver),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TtsStudioApp(
    viewModel: StudioViewModel,
    onSignOut: () -> Unit,
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val engineStatus by viewModel.engineStatus.collectAsStateWithLifecycle()
    val voices by viewModel.voices.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val singleState by viewModel.singleState.collectAsStateWithLifecycle()
    val dialogueState by viewModel.dialogueState.collectAsStateWithLifecycle()
    val allPresets by viewModel.allPresets.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val activeLines by viewModel.activeProjectLines.collectAsStateWithLifecycle()
    val activeRules by viewModel.activeProjectRules.collectAsStateWithLifecycle()
    val projectEditorState by viewModel.projectEditorState.collectAsStateWithLifecycle()
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()
    val transcribeState by viewModel.transcribeState.collectAsStateWithLifecycle()
    val cloudTranscripts by viewModel.cloudTranscripts.collectAsStateWithLifecycle()
    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val cloudMusicTracks by viewModel.cloudMusicTracks.collectAsStateWithLifecycle()
    val activeAuditionKey by viewModel.activeAuditionKey.collectAsStateWithLifecycle()
    val activeProfileId by viewModel.activeProfileId.collectAsStateWithLifecycle()
    val favoriteProfileIds by viewModel.favoriteProfileIds.collectAsStateWithLifecycle()
    val aiLabMode by viewModel.aiLabMode.collectAsStateWithLifecycle()
    val embeddingState by viewModel.embeddingState.collectAsStateWithLifecycle()
    val savedVoiceEmbeddings by viewModel.savedVoiceEmbeddings.collectAsStateWithLifecycle()
    val cloningState by viewModel.cloningState.collectAsStateWithLifecycle()
    val savedSpeakerModels by viewModel.savedSpeakerModels.collectAsStateWithLifecycle()
    val lineEmotions by viewModel.lineEmotions.collectAsStateWithLifecycle()
    val lineMasteringStages by viewModel.lineMasteringStages.collectAsStateWithLifecycle()
    val lineCloneModels by viewModel.lineCloneModels.collectAsStateWithLifecycle()
    val showOnboardingTour by viewModel.showOnboardingTour.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var overflowExpanded by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = selectedTab == StudioTab.HISTORY || selectedTab == StudioTab.HELP) {
        viewModel.selectTab(StudioTab.STUDIO)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Brush.linearGradient(listOf(CyanAccent, VioletAccent))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = Color(0xFF04101A),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = "TTS+Voice Studio Pro+AI",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        EngineStatusPill(
                            status = engineStatus,
                            onRetry = { viewModel.ttsEngine.retryInitialize() },
                        )
                        Box {
                            IconButton(
                                onClick = { overflowExpanded = true },
                                modifier = Modifier.testTag("topbar_overflow_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "More options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            DropdownMenu(
                                expanded = overflowExpanded,
                                onDismissRequest = { overflowExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("History") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = if (selectedTab == StudioTab.HISTORY) CyanAccent
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        viewModel.selectTab(StudioTab.HISTORY)
                                    },
                                    modifier = Modifier.testTag("topbar_history_button"),
                                )
                                DropdownMenuItem(
                                    text = { Text("Help & User Manual") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                            contentDescription = null,
                                            tint = if (selectedTab == StudioTab.HELP) CyanAccent
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        viewModel.selectTab(StudioTab.HELP)
                                    },
                                    modifier = Modifier.testTag("topbar_help_button"),
                                )
                                DropdownMenuItem(
                                    text = { Text("First-Run Tour") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Explore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        viewModel.openOnboardingTour()
                                    },
                                    modifier = Modifier.testTag("topbar_tour_button"),
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Sign Out") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        onSignOut()
                                    },
                                    modifier = Modifier.testTag("topbar_sign_out_button"),
                                )
                            }
                        }
                    },
                )
            },
            bottomBar = {
                Column {
                    if (playback.activePath != null) {
                        MiniPlayerBar(
                            playback = playback,
                            onTogglePlay = {
                                playback.activePath?.let { path ->
                                    viewModel.player.togglePlay(path, playback.activeLabel)
                                }
                            },
                            onCycleSpeed = viewModel.player::cyclePlaybackSpeed,
                            onToggleLoop = viewModel.player::toggleLoop,
                            onStop = viewModel.player::stop,
                        )
                    }
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 0.dp,
                        ) {
                            navItems.forEach { item ->
                                val selected = selectedTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.tab.label,
                                        )
                                    },
                                    label = { Text(item.tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CyanAccent,
                                        selectedTextColor = CyanAccent,
                                        indicatorColor = CyanAccent.copy(alpha = 0.14f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        navItems.forEach { item ->
                            val selected = selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label,
                                    )
                                },
                                label = { Text(item.tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyanAccent,
                                    selectedTextColor = CyanAccent,
                                    indicatorColor = CyanAccent.copy(alpha = 0.14f),
                                ),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                    ) {
                        Crossfade(targetState = selectedTab, label = "tabTransition") { tab ->
                            when (tab) {
                                StudioTab.STUDIO -> SingleStudioScreen(
                                    state = singleState,
                                    presets = allPresets,
                                    voices = voices,
                                    playback = playback,
                                    onTextChange = viewModel::updateSingleText,
                                    onApplyPreset = viewModel::applyPreset,
                                    onSelectVoice = { viewModel.selectSingleVoice(it) },
                                    onAuditionVoice = { viewModel.auditionVoice(it) },
                                    onRateChange = viewModel::updateSingleRate,
                                    onPitchChange = viewModel::updateSinglePitch,
                                    onVolumeChange = viewModel::updateSingleVolume,
                                    onSynthesize = viewModel::synthesizeSingle,
                                    onSavePreset = viewModel::saveCurrentAsPreset,
                                    onDeletePreset = viewModel::deleteCustomPreset,
                                    onImportPresetCode = viewModel::importPresetFromShareCode,
                                    onSelectMasteringPreset = viewModel::selectSingleMasteringPreset,
                                    onSelectLoudnessTarget = viewModel::selectSingleLoudnessTarget,
                                    onImportScriptUri = viewModel::importSingleScriptUri,
                                    onAiGenerateScript = viewModel::aiGenerateSingleScript,
                                    onAiRewriteScript = viewModel::aiRewriteSingleScript,
                                    onAiTranslateScript = viewModel::aiTranslateSingleScript,
                                    onSendToProject = viewModel::sendSingleScriptToProject,
                                    onShareM4a = { path, title -> viewModel.shareAsM4a(context, path, title) },
                                    onTogglePlay = { viewModel.player.togglePlay(it) },
                                    onSeek = viewModel.player::seekToFraction,
                                    onCycleSpeed = viewModel.player::cyclePlaybackSpeed,
                                    onToggleLoop = viewModel.player::toggleLoop,
                                    onNotify = viewModel::notify,
                                    clonedModels = savedSpeakerModels,
                                    onSelectCloneModel = viewModel::selectSingleCloneModel,
                                    onApplyCleanup = viewModel::applySingleAudioCleanup,
                                    onAutoTrimSilence = viewModel::autoTrimSingleAudioSilence,
                                    onRestoreOriginalAudio = viewModel::restoreOriginalSingleAudio,
                                )

                                StudioTab.DIALOGUE -> DialogueLabScreen(
                                    state = dialogueState,
                                    voices = voices,
                                    presets = allPresets,
                                    defaultVoiceId = singleState.selectedVoiceId,
                                    playback = playback,
                                    onScriptChange = viewModel::updateDialogueScript,
                                    onUpdateTurns = viewModel::updateDialogueTurns,
                                    onLoadTemplate = viewModel::loadDialogueTemplate,
                                    onAssignSpeakerPreset = viewModel::assignSpeakerCastPreset,
                                    onAddSpeaker = viewModel::addDialogueSpeaker,
                                    onAuditionNeuralProfile = { viewModel.previewVoiceProfile(it) },
                                    onAuditionCastPreset = viewModel::auditionCastPreset,
                                    onAuditionVoice = { viewModel.auditionVoice(it) },
                                    onPreviewTurn = viewModel::previewDialogueTurn,
                                    onSynthesizeDialogue = viewModel::synthesizeDialogue,
                                    onSelectMasteringPreset = viewModel::selectDialogueMasteringPreset,
                                    onSelectLoudnessTarget = viewModel::selectDialogueLoudnessTarget,
                                    onAiGenerateDialogue = viewModel::aiGenerateDialogueScript,
                                    onAiRewriteDialogue = viewModel::aiRewriteDialogueScript,
                                    onAiTranslateDialogue = viewModel::aiTranslateDialogueScript,
                                    onSaveAsProject = viewModel::saveDialogueAsProject,
                                    onShareM4a = { path, title -> viewModel.shareAsM4a(context, path, title) },
                                    onTogglePlay = { viewModel.player.togglePlay(it) },
                                    onSeek = viewModel.player::seekToFraction,
                                    onCycleSpeed = viewModel.player::cyclePlaybackSpeed,
                                    onToggleLoop = viewModel.player::toggleLoop,
                                    onNotify = viewModel::notify,
                                    clonedModels = savedSpeakerModels,
                                    onAssignSpeakerCloneModel = viewModel::assignDialogueSpeakerCloneModel,
                                )

                                StudioTab.AI_LAB -> AiLabScreen(
                                    activeMode = aiLabMode,
                                    onSelectMode = viewModel::selectAiLabMode,
                                    transcribeState = transcribeState,
                                    savedTranscripts = cloudTranscripts,
                                    liveState = liveState,
                                    musicState = musicState,
                                    savedMusicTracks = cloudMusicTracks,
                                    embeddingState = embeddingState,
                                    savedEmbeddings = savedVoiceEmbeddings,
                                    cloningState = cloningState,
                                    savedSpeakerModels = savedSpeakerModels,
                                    voices = voices,
                                    activeAuditionKey = activeAuditionKey,
                                    playback = playback,
                                    onLanguageHintChange = viewModel::updateLanguageHint,
                                    onToggleTimestamps = viewModel::toggleTranscribeTimestamps,
                                    onStartRecording = viewModel::startMicRecording,
                                    onStopAndTranscribe = viewModel::stopMicAndTranscribe,
                                    onTranscribeUri = viewModel::transcribeUri,
                                    onTranslateTranscript = viewModel::translateActiveTranscript,
                                    onSendTranscriptToStudio = viewModel::sendTranscriptToStudio,
                                    onSendTranscriptToDialogue = viewModel::sendTranscriptToDialogue,
                                    onDeleteTranscript = viewModel::deleteCloudTranscript,
                                    onSelectLiveVoice = viewModel::selectLiveVoice,
                                    onLivePromptChange = viewModel::updateLiveSystemPrompt,
                                    onStartLiveConversation = viewModel::startLiveConversation,
                                    onStopLiveConversation = viewModel::stopLiveConversation,
                                    onSaveLiveTranscript = viewModel::saveLiveVoiceTranscript,
                                    onSendLiveToDialogue = viewModel::sendLiveVoiceToDialogue,
                                    onSelectMusicModel = viewModel::selectMusicModel,
                                    onMusicPromptChange = viewModel::updateMusicPrompt,
                                    onToggleInstrumental = viewModel::toggleMusicInstrumental,
                                    onSelectMusicImage = viewModel::selectMusicReferenceImage,
                                    onClearMusicImage = viewModel::clearMusicReferenceImage,
                                    onSelectMusicAudio = viewModel::selectMusicReferenceAudio,
                                    onClearMusicAudio = viewModel::clearMusicReferenceAudio,
                                    onGenerateMusic = viewModel::generateMusic,
                                    onStartEmbeddingRecording = viewModel::startEmbeddingRecording,
                                    onStopEmbeddingAndAnalyze = viewModel::stopEmbeddingRecordingAndAnalyze,
                                    onImportEmbeddingUri = viewModel::importEmbeddingSampleUri,
                                    onAnalyzeEmbeddingWithAi = viewModel::analyzeCurrentEmbeddingWithAi,
                                    onSaveEmbedding = viewModel::saveCurrentEmbeddingProfile,
                                    onSelectSavedEmbedding = viewModel::selectSavedEmbedding,
                                    onToggleCompareEmbedding = viewModel::toggleCompareEmbedding,
                                    onDeleteSavedEmbedding = viewModel::deleteSavedEmbedding,
                                    onApplyEmbeddingToStudio = viewModel::applyEmbeddingToStudio,
                                    onPreviewMatchedProfile = { viewModel.previewVoiceProfile(it) },
                                    onStopAudition = viewModel::stopVoiceAudition,
                                    onUseMatchedProfile = viewModel::applyVoiceProfileToStudio,
                                    onCloneModelNameChange = viewModel::updateCloneModelName,
                                    onCloneSelectBaseVoice = viewModel::selectCloneBaseVoice,
                                    onCloneStartRecording = viewModel::startCloneRecording,
                                    onCloneStopAndAddClip = viewModel::stopCloneRecordingAndAddClip,
                                    onCloneImportClipUri = viewModel::importCloneClipUri,
                                    onCloneRemoveClip = viewModel::removeCloneClip,
                                    onCloneUpdateHyperparams = viewModel::updateCloneHyperparams,
                                    onCloneAnalyzeWithAi = viewModel::analyzeCloneWithAi,
                                    onCloneTrainModel = viewModel::trainSpeakerModel,
                                    onCloneTestTextChange = viewModel::updateCloneTestText,
                                    onCloneSynthesizePreview = viewModel::synthesizeClonePreview,
                                    onCloneSaveModel = viewModel::saveTrainedSpeakerModel,
                                    onCloneDeployAsPreset = viewModel::deploySpeakerModelAsPreset,
                                    onCloneLoadSavedModel = viewModel::loadSavedSpeakerModel,
                                    onCloneDeleteSavedModel = viewModel::deleteSavedSpeakerModel,
                                    onCloneResetDraft = viewModel::resetCloneDraft,
                                    onAuditionVoice = { viewModel.auditionVoice(it) },
                                    onShareM4a = { path, title -> viewModel.shareAsM4a(context, path, title) },
                                    onTogglePlay = viewModel.player::togglePlay,
                                    onSeek = viewModel.player::seekToFraction,
                                    onCycleSpeed = viewModel.player::cyclePlaybackSpeed,
                                    onToggleLoop = viewModel.player::toggleLoop,
                                    onDeleteMusicTrack = viewModel::deleteCloudMusicTrack,
                                    onNotify = viewModel::notify,
                                )

                                StudioTab.PROJECTS -> ProjectsScreen(
                                    projects = projects,
                                    activeProject = activeProject,
                                    activeLines = activeLines,
                                    activeRules = activeRules,
                                    editorState = projectEditorState,
                                    cloudSyncState = cloudSyncState,
                                    voices = voices,
                                    playback = playback,
                                    hasLastMusicTrack = musicState.lastGeneratedAsset != null,
                                    lastMusicTrackLabel = musicState.prompt.trim().take(24).ifBlank { null },
                                    onCreateProject = viewModel::createProject,
                                    onOpenProject = viewModel::openProject,
                                    onCloseProject = viewModel::closeProject,
                                    onRenameProject = viewModel::renameOpenProject,
                                    onDeleteProject = viewModel::deleteProject,
                                    onImportScript = viewModel::importScriptToProject,
                                    onAddBlankLine = viewModel::addBlankProjectLine,
                                    onUpdateLine = viewModel::updateProjectLine,
                                    lineEmotions = lineEmotions,
                                    onUpdateLineEmotion = viewModel::updateLineEmotion,
                                    lineMasteringStages = lineMasteringStages,
                                    onUpdateLineMasteringStage = viewModel::updateLineMasteringStage,
                                    onPreviewLine = viewModel::previewProjectLine,
                                    onMoveLine = viewModel::moveProjectLine,
                                    onDuplicateLine = viewModel::duplicateProjectLine,
                                    onDeleteLine = viewModel::deleteProjectLine,
                                    onUpdateSpeakerGain = viewModel::updateSpeakerGain,
                                    onAddRule = viewModel::addPronunciationRule,
                                    onDeleteRule = viewModel::deletePronunciationRule,
                                    onPickBgMusicUri = viewModel::pickBgMusicUri,
                                    onUseLastMusicTrack = viewModel::useLastMusicLabTrack,
                                    onClearBgMusic = viewModel::clearBgMusic,
                                    onUpdateBgMusicGain = viewModel::updateBgMusicGain,
                                    onUpdateBgDuckDepth = viewModel::updateBgDuckDepth,
                                    onSelectMasteringPreset = viewModel::selectProjectMasteringPreset,
                                    onSelectLoudnessTarget = viewModel::selectProjectLoudnessTarget,
                                    onSyncFromCloud = viewModel::syncFromCloud,
                                    onExportBackupJson = {
                                        viewModel.exportBackupJson { json ->
                                            ShareUtils.shareSubtitleFile(
                                                context = context,
                                                content = json,
                                                fileName = "tts_studio_backup.json",
                                                mimeType = "application/json",
                                            )
                                        }
                                    },
                                    onImportBackupUri = viewModel::importBackupUri,
                                    onRenderAndMix = viewModel::renderAndMixProject,
                                    onUndoTimeline = viewModel::undoTimelineEdit,
                                    onRedoTimeline = viewModel::redoTimelineEdit,
                                    onToggleAbMix = viewModel::toggleAbMix,
                                    onAutoDirectTimeline = viewModel::autoDirectActiveProject,
                                    onGenerateShowNotes = viewModel::generateProjectShowNotes,
                                    onExportAudiogram = viewModel::exportProjectAudiogram,
                                    onExportZipBundle = viewModel::exportProjectZipBundle,
                                    onSaveMasterM4aUri = { uri -> viewModel.saveMasterM4aToUri(context, uri) },
                                    onAuditionVoice = { viewModel.auditionVoice(it) },
                                    onShareM4a = { path, title -> viewModel.shareAsM4a(context, path, title) },
                                    onTogglePlay = { viewModel.player.togglePlay(it) },
                                    onSeek = viewModel.player::seekToFraction,
                                    onCycleSpeed = viewModel.player::cyclePlaybackSpeed,
                                    onToggleLoop = viewModel.player::toggleLoop,
                                    onNotify = viewModel::notify,
                                    clonedModels = savedSpeakerModels,
                                    lineCloneModels = lineCloneModels,
                                    onUpdateLineCloneModel = viewModel::updateLineCloneModel,
                                    onLoadSampleProject = viewModel::createSampleProject,
                                )

                                StudioTab.VOICES -> VoicesScreen(
                                    voices = voices,
                                    selectedVoiceId = singleState.selectedVoiceId,
                                    activeProfileId = activeProfileId,
                                    activeAuditionKey = activeAuditionKey,
                                    favoriteProfileIds = favoriteProfileIds,
                                    onToggleFavorite = viewModel::toggleFavoriteProfile,
                                    onPreviewProfile = viewModel::previewVoiceProfile,
                                    onUseProfileInStudio = viewModel::applyVoiceProfileToStudio,
                                    onAuditionVoice = { viewModel.auditionVoice(it.id) },
                                    onStopAudition = viewModel::stopVoiceAudition,
                                    onUseInStudio = { viewModel.selectSingleVoice(it.id, switchToStudio = true) },
                                    onOpenVoiceLab = viewModel::openVoiceLab,
                                )

                                StudioTab.HISTORY -> HistoryScreen(
                                    items = historyItems,
                                    playback = playback,
                                    onTogglePlay = { viewModel.player.togglePlay(it) },
                                    onReuseInStudio = viewModel::reuseHistoryInStudio,
                                    onShareM4a = { path, title -> viewModel.shareAsM4a(context, path, title) },
                                    onDelete = viewModel::deleteHistoryItem,
                                    onClearAll = viewModel::clearAllHistory,
                                )

                                StudioTab.HELP -> HelpScreen(
                                    onNotify = viewModel::notify,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showOnboardingTour) {
            OnboardingTourDialog(
                onDismiss = viewModel::dismissOnboardingTour,
                onLoadSampleProject = viewModel::createSampleProject,
            )
        }
    }
}
