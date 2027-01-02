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
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.engine.CastSheetExporter
import com.example.engine.SpeakingPaceAnalyzer
import com.example.engine.TextAnalyzer
import com.example.ui.components.AudioClipTrimmerSheet
import com.example.ui.components.BumperStitcherSheet
import com.example.ui.components.CastSheetDialog
import com.example.ui.components.CommentReplySheet
import com.example.ui.components.CommunityPollSheet
import com.example.ui.components.CueTimelineEditorSheet
import com.example.ui.components.DramaQuickToolsSheet
import com.example.ui.components.EngineStatusPill
import com.example.ui.components.ChapterSplitterSheet
import com.example.ui.components.MicCheckSheet
import com.example.ui.components.MidRollPromoSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.OnboardingTourDialog
import com.example.ui.components.PlatformExportSheet
import com.example.ui.components.PodcastExportSheet
import com.example.ui.components.PronunciationTestBenchSheet
import com.example.ui.components.PublishingKitSheet
import com.example.ui.components.RetentionCheckerSheet
import com.example.ui.components.ScriptDoctorSheet
import com.example.ui.components.ScriptQualitySheet
import com.example.ui.components.ScriptVaultSheet
import com.example.ui.components.SeriesContinuitySheet
import com.example.ui.components.SpeakingPaceHeatmapSheet
import com.example.ui.components.StoryIdeaSheet
import com.example.ui.components.StudioBackupSheet
import com.example.ui.components.TempoAdjusterSheet
import com.example.ui.components.ThumbnailTextStudioSheet
import com.example.ui.components.TitleHookScorerSheet
import com.example.ui.components.TrailerBuilderSheet
import com.example.ui.components.VoiceCompareSheet
import com.example.ui.components.VoiceContrastSheet
import com.example.ui.screens.AiLabMode
import com.example.ui.screens.AiLabScreen
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ProjectsScreen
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
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()
    val activeAuditionKey by viewModel.activeAuditionKey.collectAsStateWithLifecycle()
    val activeProfileId by viewModel.activeProfileId.collectAsStateWithLifecycle()
    val favoriteProfileIds by viewModel.favoriteProfileIds.collectAsStateWithLifecycle()
    val savedSpeakerModels by viewModel.savedSpeakerModels.collectAsStateWithLifecycle()
    val globalPronunciationRules by viewModel.globalPronunciationRules.collectAsStateWithLifecycle()
    val customCharacters by viewModel.customCharacters.collectAsStateWithLifecycle()
    val favoriteHistoryIds by viewModel.favoriteHistoryIds.collectAsStateWithLifecycle()
    val mySeriesTemplates by viewModel.mySeriesTemplates.collectAsStateWithLifecycle()
    val lastMergeChapters by viewModel.lastMergeChapters.collectAsStateWithLifecycle()
    val publishingKitState by viewModel.publishingKitState.collectAsStateWithLifecycle()
    val scriptVaultItems by viewModel.scriptVaultItems.collectAsStateWithLifecycle()
    val batchQueueState by viewModel.batchQueueState.collectAsStateWithLifecycle()
    val voiceCompareBusySide by viewModel.voiceCompareBusySide.collectAsStateWithLifecycle()
    val trailerBuilderState by viewModel.trailerBuilderState.collectAsStateWithLifecycle()
    val scriptDoctorState by viewModel.scriptDoctorState.collectAsStateWithLifecycle()
    val storyIdeasState by viewModel.storyIdeasState.collectAsStateWithLifecycle()
    val seriesMemories by viewModel.seriesMemories.collectAsStateWithLifecycle()
    val continuityState by viewModel.continuityState.collectAsStateWithLifecycle()
    val commentReplyState by viewModel.commentReplyState.collectAsStateWithLifecycle()
    val titleScorerState by viewModel.titleScorerState.collectAsStateWithLifecycle()
    val bumperState by viewModel.bumperState.collectAsStateWithLifecycle()
    val pollState by viewModel.pollState.collectAsStateWithLifecycle()
    val retentionState by viewModel.retentionState.collectAsStateWithLifecycle()
    val isAdjustingTempo by viewModel.isAdjustingTempo.collectAsStateWithLifecycle()
    val legacySheets = rememberLegacySheetState()
    val extSheets = rememberExtendedSheetState()
    val rootSceneVideoState by viewModel.sceneVideoState.collectAsStateWithLifecycle()
    val exportedVideos by viewModel.exportedVideos.collectAsStateWithLifecycle()
    val showOnboardingTour by viewModel.showOnboardingTour.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var overflowExpanded by remember { mutableStateOf(false) }
    var showDramaQuickDrawer by remember { mutableStateOf(false) }
    var showStudioBackup by remember { mutableStateOf(false) }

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
                        IconButton(
                            onClick = { showDramaQuickDrawer = true },
                            modifier = Modifier.testTag("topbar_drama_drawer_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TheaterComedy,
                                contentDescription = "AI Drama Quick Drawer",
                                tint = CyanAccent,
                            )
                        }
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
                                DropdownMenuItem(
                                    text = { Text("Studio Backup & Restore") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDownload,
                                            contentDescription = null,
                                            tint = CyanAccent,
                                        )
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        showStudioBackup = true
                                    },
                                    modifier = Modifier.testTag("topbar_backup_button"),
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
                            onSkipBackward = { viewModel.player.skipByMs(-10_000L) },
                            onSkipForward = { viewModel.player.skipByMs(10_000L) },
                            onCycleSleepTimer = viewModel.player::cycleSleepTimer,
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
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                    ) {
                        if (batchQueueState.isRunning) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("batch_render_progress_banner"),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Rendering ${batchQueueState.currentIndex}/${batchQueueState.totalCount}: ${batchQueueState.currentTitle}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(
                                            onClick = viewModel::cancelBatchRender,
                                            modifier = Modifier.testTag("batch_render_cancel_btn"),
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Cancel")
                                        }
                                    }
                                    val frac = if (batchQueueState.totalCount > 0) {
                                        (batchQueueState.currentIndex - 1).toFloat() / batchQueueState.totalCount.toFloat()
                                    } else 0f
                                    LinearProgressIndicator(
                                        progress = { frac.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Crossfade(targetState = selectedTab, label = "tabTransition") { tab ->
                            when (tab) {
                                StudioTab.STUDIO -> SingleStudioTabRoute(
                                    viewModel = viewModel,
                                    legacySheets = legacySheets,
                                    extSheets = extSheets,
                                )

                                StudioTab.DIALOGUE -> DialogueLabTabRoute(
                                    viewModel = viewModel,
                                    legacySheets = legacySheets,
                                    extSheets = extSheets,
                                )

                                StudioTab.AI_LAB -> AiLabTabContent(viewModel = viewModel)

                                StudioTab.PROJECTS -> ProjectsTabContent(viewModel = viewModel)

                                StudioTab.VOICES -> VoicesScreen(
                                    voices = voices,
                                    selectedVoiceId = singleState.selectedVoiceId,
                                    activeProfileId = activeProfileId,
                                    activeAuditionKey = activeAuditionKey,
                                    favoriteProfileIds = favoriteProfileIds,
                                    onToggleFavorite = viewModel::toggleFavoriteProfile,
                                    onPreviewProfile = viewModel::previewVoiceProfile,
                                    onUseProfileInStudio = viewModel::applyVoiceProfileToStudio,
                                    onSendProfileToDialogue = viewModel::sendVoiceProfileToDialogue,
                                    onAuditionVoice = { viewModel.auditionVoice(it.id) },
                                    onStopAudition = viewModel::stopVoiceAudition,
                                    onUseInStudio = { viewModel.selectSingleVoice(it.id, switchToStudio = true) },
                                    onSendDeviceVoiceToDialogue = viewModel::sendDeviceVoiceToDialogue,
                                    onOpenVoiceLab = viewModel::openVoiceLab,
                                    customCharacters = customCharacters,
                                    onSaveCustomCharacter = viewModel::saveCustomCharacter,
                                    onDeleteCustomCharacter = viewModel::deleteCustomCharacter,
                                    onSendCustomCharacterToDialogue = viewModel::sendCustomCharacterToDialogue,
                                    onImportCustomCharactersJson = viewModel::importCustomCharactersJson,
                                    onNotify = viewModel::notify,
                                )

                                StudioTab.HISTORY -> HistoryScreen(
                                    items = historyItems,
                                    exportedVideos = exportedVideos,
                                    playback = playback,
                                    onTogglePlay = { viewModel.togglePlayWithResume(it) },
                                    onReuseInStudio = viewModel::reuseHistoryInStudio,
                                    onSendToScenesMp4 = viewModel::sendHistoryToScenesMp4,
                                    onShareM4a = { path, title -> viewModel.shareAsM4a(context, path, title) },
                                    onDelete = viewModel::deleteHistoryItem,
                                    onDeleteVideo = viewModel::deleteExportedVideo,
                                    onRefreshVideos = viewModel::refreshExportedVideos,
                                    onClearAll = viewModel::clearAllHistory,
                                    onClearAllVideos = viewModel::clearAllExportedVideos,
                                    favoriteIds = favoriteHistoryIds,
                                    onToggleFavorite = viewModel::toggleFavoriteHistory,
                                    onMergeEpisodes = viewModel::mergeHistoryEpisodes,
                                    lastMergeChapters = lastMergeChapters,
                                    onDismissMergeChapters = viewModel::clearLastMergeChapters,
                                    onOpenPublishingKit = viewModel::openPublishingKit,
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
        }

        if (showOnboardingTour) {
            OnboardingTourDialog(
                onDismiss = viewModel::dismissOnboardingTour,
                onLoadSampleProject = viewModel::createSampleProject,
            )
        }

        if (showDramaQuickDrawer) {
            DramaQuickToolsSheet(
                onLaunchBdDrama = { viewModel.launchDramaTemplate("bd_ai_drama") },
                onLaunchEnThriller = { viewModel.launchDramaTemplate("en_ai_thriller") },
                onOpenVoices = { viewModel.selectTab(StudioTab.VOICES) },
                onOpenProjects = { viewModel.selectTab(StudioTab.PROJECTS) },
                onOpenMusicLab = {
                    viewModel.selectTab(StudioTab.AI_LAB)
                    viewModel.selectAiLabMode(AiLabMode.MUSIC)
                },
                onOpenVoiceCloning = viewModel::openVoiceLab,
                onOpenScriptTab = { viewModel.selectTab(StudioTab.STUDIO) },
                onDismiss = { showDramaQuickDrawer = false },
            )
        }

        PublishingKitSheet(
            state = publishingKitState,
            onDismiss = viewModel::dismissPublishingKit,
            onToggleLanguage = viewModel::updatePublishingKitLanguage,
            onToggleAspect = viewModel::updatePublishingKitAspect,
            onGenerateMetadata = viewModel::generatePublishingKitMetadata,
            onGenerateThumbnail = viewModel::generatePublishingKitThumbnail,
            onNotify = viewModel::notify,
        )

        if (legacySheets.showScriptVault) {
            ScriptVaultSheet(
                items = scriptVaultItems,
                currentDraftText = if (legacySheets.vaultIsDialogue) dialogueState.script else singleState.text,
                isDialogueContext = legacySheets.vaultIsDialogue,
                onSaveItem = viewModel::saveScriptVaultItem,
                onLoadToStudio = viewModel::loadVaultItemToStudio,
                onLoadToDialogue = viewModel::loadVaultItemToDialogue,
                onDeleteItem = viewModel::deleteScriptVaultItem,
                onDismiss = { legacySheets.showScriptVault = false },
            )
        }

        if (legacySheets.showChapterSplitter) {
            ChapterSplitterSheet(
                initialText = legacySheets.splitterInitialText,
                onSendChapterToStudio = viewModel::loadSplitChapterToStudio,
                onSendChapterToDialogue = viewModel::loadSplitChapterToDialogue,
                onSaveAllToVault = viewModel::saveChaptersToVault,
                onBatchRenderAll = viewModel::startBatchRenderChapters,
                onDismiss = { legacySheets.showChapterSplitter = false },
            )
        }

        if (legacySheets.showVoiceCompare) {
            VoiceCompareSheet(
                voices = voices,
                initialSampleText = legacySheets.compareInitialSample,
                initialVoiceId = singleState.selectedVoiceId,
                initialFilter = singleState.acousticFilter,
                initialMorph = singleState.voiceMorph,
                isAuditioningSide = voiceCompareBusySide,
                onAuditionSide = viewModel::auditionVoiceCompare,
                onApplyPreset = viewModel::applyVoiceComparePreset,
                onDismiss = { legacySheets.showVoiceCompare = false },
            )
        }

        if (legacySheets.showTrailerBuilder) {
            TrailerBuilderSheet(
                initialStory = legacySheets.trailerInitialStory,
                isGenerating = trailerBuilderState.isGenerating,
                generatedScript = trailerBuilderState.generatedScript,
                usedModel = trailerBuilderState.usedModel,
                errorMessage = trailerBuilderState.errorMessage,
                onGenerate = viewModel::generateTrailerScript,
                onSendToStudio = viewModel::loadTrailerToStudio,
                onSendToDialogue = viewModel::loadTrailerToDialogue,
                onSaveToVault = { title, body, category ->
                    viewModel.saveScriptVaultItem(title, body, category, isDialogue = false)
                },
                onNotify = viewModel::notify,
                onDismiss = { legacySheets.showTrailerBuilder = false },
            )
        }

        if (showStudioBackup) {
            StudioBackupSheet(
                characterCount = customCharacters.size,
                seriesCount = mySeriesTemplates.size,
                vaultCount = scriptVaultItems.size,
                ruleCount = globalPronunciationRules.size,
                onExportJson = viewModel::exportStudioBackupJson,
                onImportJson = viewModel::importStudioBackupJson,
                onNotify = viewModel::notify,
                onDismiss = { showStudioBackup = false },
            )
        }

        if (legacySheets.showScriptDoctor) {
            val activeSource = if (legacySheets.doctorIsDialogue) dialogueState.script else singleState.text
            ScriptDoctorSheet(
                sourceScript = activeSource,
                isDialogueMode = legacySheets.doctorIsDialogue,
                isAnalyzing = scriptDoctorState.isAnalyzing,
                result = scriptDoctorState.result,
                errorMessage = scriptDoctorState.errorMessage,
                onAnalyze = { targetLabel ->
                    viewModel.runScriptDoctor(activeSource, targetLabel, legacySheets.doctorIsDialogue)
                },
                onApplyScript = { optimized ->
                    viewModel.applyScriptDoctorResult(optimized, legacySheets.doctorIsDialogue)
                },
                onNotify = viewModel::notify,
                onDismiss = { legacySheets.showScriptDoctor = false },
            )
        }

        if (legacySheets.showCastSheet) {
            val parsedLines = remember(dialogueState.script, singleState.selectedVoiceId, dialogueState.speakerVoices) {
                TextAnalyzer.parseDialogueScript(
                    scriptText = dialogueState.script,
                    defaultVoiceId = singleState.selectedVoiceId,
                    speakerVoiceMap = dialogueState.speakerVoices,
                )
            }
            val entries = remember(parsedLines, voices, dialogueState.speakerCloneModelIds, savedSpeakerModels) {
                CastSheetExporter.buildEntries(
                    lines = parsedLines,
                    voices = voices,
                    speakerCloneModels = dialogueState.speakerCloneModelIds,
                    clonedModels = savedSpeakerModels,
                )
            }
            val titleHint = parsedLines.firstOrNull()?.speaker?.let { "$it Audio Drama" } ?: "Audio Drama"
            CastSheetDialog(
                seriesTitle = titleHint,
                entries = entries,
                ambienceBed = dialogueState.ambienceBed,
                openingSting = dialogueState.openingSting,
                onNotify = viewModel::notify,
                onDismiss = { legacySheets.showCastSheet = false },
            )
        }

        if (legacySheets.showStoryIdeas) {
            StoryIdeaSheet(
                isGenerating = storyIdeasState.isGenerating,
                ideas = storyIdeasState.ideas,
                usedModel = storyIdeasState.usedModel,
                errorMessage = storyIdeasState.errorMessage,
                onGenerate = viewModel::generateStoryIdeas,
                onSendToStudio = viewModel::loadStoryIdeaToStudio,
                onSendToDialogue = viewModel::loadStoryIdeaToDialogue,
                onSaveToVault = { idea, category ->
                    viewModel.saveScriptVaultItem(
                        title = idea.title,
                        body = "${idea.hook}\n\n${idea.premise}".trim(),
                        category = category,
                        isDialogue = false,
                    )
                },
                onDismiss = { legacySheets.showStoryIdeas = false },
            )
        }

        if (legacySheets.showCueTimeline) {
            val parsedLines = remember(dialogueState.script, singleState.selectedVoiceId, dialogueState.speakerVoices) {
                TextAnalyzer.parseDialogueScript(
                    scriptText = dialogueState.script,
                    defaultVoiceId = singleState.selectedVoiceId,
                    speakerVoiceMap = dialogueState.speakerVoices,
                )
            }
            CueTimelineEditorSheet(
                initialLines = parsedLines,
                onPreviewSfx = viewModel::previewDramaSfxSting,
                onApplyTurns = viewModel::updateDialogueTurns,
                onDismiss = { legacySheets.showCueTimeline = false },
            )
        }

        if (legacySheets.showMicCheck) {
            MicCheckSheet(onDismiss = { legacySheets.showMicCheck = false })
        }

        if (legacySheets.showContinuitySheet) {
            val activeSource = if (selectedTab == StudioTab.DIALOGUE) dialogueState.script else singleState.text
            SeriesContinuitySheet(
                memories = seriesMemories,
                activeScript = activeSource,
                isBusy = continuityState.isBusy,
                errorMessage = continuityState.errorMessage,
                onExtractFromScript = viewModel::extractSeriesContinuityMemory,
                onContinueNextEpisode = viewModel::continueEpisodeWithMemory,
                onDeleteMemory = viewModel::deleteSeriesMemory,
                onDismiss = { legacySheets.showContinuitySheet = false },
            )
        }

        legacySheets.podcastExportPayload?.let { (title, path, durCues) ->
            PodcastExportSheet(
                initialTitle = title,
                audioPath = path,
                durationMs = durCues.first,
                cues = durCues.second,
                onNotify = viewModel::notify,
                onDismiss = { legacySheets.podcastExportPayload = null },
            )
        }

        if (legacySheets.showVoiceContrast) {
            val parsedLines = remember(dialogueState.script, singleState.selectedVoiceId, dialogueState.speakerVoices) {
                TextAnalyzer.parseDialogueScript(
                    scriptText = dialogueState.script,
                    defaultVoiceId = singleState.selectedVoiceId,
                    speakerVoiceMap = dialogueState.speakerVoices,
                )
            }
            VoiceContrastSheet(
                lines = parsedLines,
                voices = voices,
                onAutoSeparate = { updated ->
                    viewModel.updateDialogueTurns(updated)
                    viewModel.notify("Auto-separated speaker pitch & rate")
                    legacySheets.showVoiceContrast = false
                },
                onDismiss = { legacySheets.showVoiceContrast = false },
            )
        }

        if (legacySheets.showCommentReply) {
            CommentReplySheet(
                isGenerating = commentReplyState.isGenerating,
                generatedScript = commentReplyState.generatedScript,
                usedModel = commentReplyState.usedModel,
                errorMessage = commentReplyState.errorMessage,
                onGenerate = viewModel::generateCommentReply,
                onSendToStudio = { script ->
                    viewModel.loadCommentReplyToStudio(script)
                    legacySheets.showCommentReply = false
                },
                onNotify = viewModel::notify,
                onDismiss = { legacySheets.showCommentReply = false },
            )
        }

        if (legacySheets.showPronTest) {
            val activeVoiceLocale = remember(voices, singleState.selectedVoiceId) {
                voices.firstOrNull { it.id == singleState.selectedVoiceId }?.localeTag.orEmpty()
            }
            PronunciationTestBenchSheet(
                rules = globalPronunciationRules,
                voiceLocale = activeVoiceLocale,
                onSpeakResolvedText = viewModel::speakPronunciationTest,
                onDismiss = { legacySheets.showPronTest = false },
            )
        }

        legacySheets.trimmerPayload?.let { (title, path, dur) ->
            AudioClipTrimmerSheet(
                audioPath = path,
                durationMs = dur,
                label = title,
                onNotify = viewModel::notify,
                onDismiss = { legacySheets.trimmerPayload = null },
            )
        }

        if (legacySheets.showPaceHeatmap) {
            val report = remember(legacySheets.paceIsDialogue, singleState.text, singleState.ratePercent, dialogueState.script, singleState.selectedVoiceId, dialogueState.speakerVoices) {
                if (legacySheets.paceIsDialogue) {
                    val lines = TextAnalyzer.parseDialogueScript(
                        scriptText = dialogueState.script,
                        defaultVoiceId = singleState.selectedVoiceId,
                        speakerVoiceMap = dialogueState.speakerVoices,
                    )
                    SpeakingPaceAnalyzer.analyzeDialogue(lines)
                } else {
                    SpeakingPaceAnalyzer.analyzeSingle(singleState.text, singleState.ratePercent)
                }
            }
            SpeakingPaceHeatmapSheet(
                title = if (legacySheets.paceIsDialogue) "Dialogue Lab Turns" else "Single Studio Script",
                report = report,
                onDismiss = { legacySheets.showPaceHeatmap = false },
            )
        }

        if (legacySheets.showTitleScorer) {
            TitleHookScorerSheet(
                isScoring = titleScorerState.isScoring,
                results = titleScorerState.results,
                usedModel = titleScorerState.usedModel,
                errorMessage = titleScorerState.errorMessage,
                onScore = viewModel::scoreTitlesAndHooks,
                onUseAsHook = { hook -> viewModel.insertHookIntoActiveStudio(hook, legacySheets.scorerIsDialogue) },
                onNotify = viewModel::notify,
                onDismiss = { legacySheets.showTitleScorer = false },
            )
        }

        if (legacySheets.showMidRollPromo) {
            MidRollPromoSheet(
                isDialogueMode = legacySheets.midRollIsDialogue,
                initialPromoText = legacySheets.pendingMidRollText,
                onInsertPromo = { promo, spk, pos, chime ->
                    viewModel.insertMidRollPromo(promo, spk, pos, chime, legacySheets.midRollIsDialogue)
                    legacySheets.pendingMidRollText = null
                },
                onDismiss = {
                    legacySheets.showMidRollPromo = false
                    legacySheets.pendingMidRollText = null
                },
            )
        }

        if (legacySheets.showBumperStitcher) {
            val hasMaster = if (legacySheets.bumperIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
            BumperStitcherSheet(
                introLabel = bumperState.introLabel,
                outroLabel = bumperState.outroLabel,
                isProcessing = bumperState.isProcessing,
                hasMasterAudio = hasMaster,
                onPickIntro = viewModel::pickIntroBumper,
                onClearIntro = viewModel::clearIntroBumper,
                onPreviewIntro = viewModel::previewIntroBumper,
                onPickOutro = viewModel::pickOutroBumper,
                onClearOutro = viewModel::clearOutroBumper,
                onPreviewOutro = viewModel::previewOutroBumper,
                onStitchNow = { xf -> viewModel.stitchBumpersOntoMaster(legacySheets.bumperIsDialogue, xf) },
                onDismiss = { legacySheets.showBumperStitcher = false },
            )
        }

        legacySheets.platformExportPayload?.let { (title, path) ->
            PlatformExportSheet(
                sourceAudioPath = path,
                baseTitle = title,
                onNotify = viewModel::notify,
                onDismiss = { legacySheets.platformExportPayload = null },
            )
        }

        if (legacySheets.showScriptQuality) {
            val activeRaw = if (legacySheets.qualityIsDialogue) dialogueState.script else singleState.text
            ScriptQualitySheet(
                rawScript = activeRaw,
                onApplyCleanedScript = { cleaned, note ->
                    viewModel.applyCleanedScript(cleaned, note, legacySheets.qualityIsDialogue)
                },
                onDismiss = { legacySheets.showScriptQuality = false },
            )
        }

        if (legacySheets.showThumbnailStudio) {
            val initialHead = if (selectedTab == StudioTab.DIALOGUE) {
                dialogueState.script.lines().firstOrNull()?.substringAfter(":")?.trim()?.take(48).orEmpty()
            } else {
                singleState.text.lines().firstOrNull()?.trim()?.take(48).orEmpty()
            }
            ThumbnailTextStudioSheet(
                initialBackground = rootSceneVideoState.activeBitmap,
                initialHeadline = initialHead,
                initialWatermark = rootSceneVideoState.watermarkText,
                onNotify = viewModel::notify,
                onDismiss = { legacySheets.showThumbnailStudio = false },
            )
        }

        if (legacySheets.showCommunityPolls) {
            val activeSource = if (legacySheets.pollsIsDialogue) dialogueState.script else singleState.text
            CommunityPollSheet(
                isGenerating = pollState.isGenerating,
                polls = pollState.polls,
                usedModel = pollState.usedModel,
                errorMessage = pollState.errorMessage,
                onGenerate = { preferBn -> viewModel.generateCommunityPolls(activeSource, preferBn) },
                onNotify = viewModel::notify,
                onDismiss = { legacySheets.showCommunityPolls = false },
            )
        }

        if (legacySheets.showRetentionChecker) {
            val activeSource = if (legacySheets.retentionIsDialogue) dialogueState.script else singleState.text
            RetentionCheckerSheet(
                isAnalyzing = retentionState.isAnalyzing,
                report = retentionState.report,
                errorMessage = retentionState.errorMessage,
                onAnalyze = { preferBn -> viewModel.analyzeRetentionRisks(activeSource, preferBn) },
                onDismiss = { legacySheets.showRetentionChecker = false },
            )
        }

        if (legacySheets.showTempoAdjuster) {
            val curDur = if (legacySheets.tempoIsDialogue) {
                dialogueState.lastResult?.durationMs ?: 0L
            } else {
                singleState.lastResult?.durationMs ?: 0L
            }
            TempoAdjusterSheet(
                currentDurationMs = curDur,
                isProcessing = isAdjustingTempo,
                onApplyTempo = { speed ->
                    viewModel.applyTempoToMaster(speed, legacySheets.tempoIsDialogue)
                    legacySheets.showTempoAdjuster = false
                },
                onDismiss = { legacySheets.showTempoAdjuster = false },
            )
        }

        StudioExtendedSheetsHost(
            context = context,
            viewModel = viewModel,
            sheetState = extSheets,
            selectedTab = selectedTab,
            singleState = singleState,
            dialogueState = dialogueState,
            onSendSponsorToMidRoll = { copy, isDialogue ->
                legacySheets.pendingMidRollText = copy
                legacySheets.midRollIsDialogue = isDialogue
                legacySheets.showMidRollPromo = true
            },
        )
    }
}

@Composable
private fun AiLabTabContent(viewModel: StudioViewModel) {
    val context = LocalContext.current
    val aiLabMode by viewModel.aiLabMode.collectAsStateWithLifecycle()
    val aiLabShowingHub by viewModel.aiLabShowingHub.collectAsStateWithLifecycle()
    val transcribeState by viewModel.transcribeState.collectAsStateWithLifecycle()
    val cloudTranscripts by viewModel.cloudTranscripts.collectAsStateWithLifecycle()
    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val livePhrasebook by viewModel.livePhrasebook.collectAsStateWithLifecycle()
    val docsState by viewModel.docsState.collectAsStateWithLifecycle()
    val docsHistory by viewModel.docsHistory.collectAsStateWithLifecycle()
    val sceneVideoState by viewModel.sceneVideoState.collectAsStateWithLifecycle()
    val singleState by viewModel.singleState.collectAsStateWithLifecycle()
    val dialogueState by viewModel.dialogueState.collectAsStateWithLifecycle()
    val projectEditorState by viewModel.projectEditorState.collectAsStateWithLifecycle()
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val cloudMusicTracks by viewModel.cloudMusicTracks.collectAsStateWithLifecycle()
    val embeddingState by viewModel.embeddingState.collectAsStateWithLifecycle()
    val savedVoiceEmbeddings by viewModel.savedVoiceEmbeddings.collectAsStateWithLifecycle()
    val cloningState by viewModel.cloningState.collectAsStateWithLifecycle()
    val savedSpeakerModels by viewModel.savedSpeakerModels.collectAsStateWithLifecycle()
    val voices by viewModel.voices.collectAsStateWithLifecycle()
    val activeAuditionKey by viewModel.activeAuditionKey.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()

    AiLabScreen(
        activeMode = aiLabMode,
        showingHub = aiLabShowingHub,
        onOpenHub = viewModel::openAiLabHub,
        onSelectMode = viewModel::selectAiLabMode,
        transcribeState = transcribeState,
        savedTranscripts = cloudTranscripts,
        liveState = liveState,
        livePhrasebook = livePhrasebook,
        docsState = docsState,
        docsHistory = docsHistory,
        sceneVideoState = sceneVideoState,
        hasSceneStudioAudio = singleState.lastResult != null,
        hasSceneDialogueAudio = dialogueState.lastResult != null,
        hasSceneProjectAudio = projectEditorState.activeMixResult != null,
        hasSceneMusicAudio = musicState.lastGeneratedAsset != null,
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
        onDiscardTranscribeRecording = viewModel::discardTranscribeRecording,
        onTranscribeUri = viewModel::transcribeUri,
        onTranslateTranscript = viewModel::translateActiveTranscript,
        onSendTranscriptToStudio = viewModel::sendTranscriptToStudio,
        onSendTranscriptToDialogue = viewModel::sendTranscriptToDialogue,
        onDeleteTranscript = viewModel::deleteCloudTranscript,
        onSelectLiveVoice = viewModel::selectLiveVoice,
        onLivePromptChange = viewModel::updateLiveSystemPrompt,
        onToggleLiveTranslateMode = viewModel::toggleLiveTranslateMode,
        onSelectLiveSourceLanguage = viewModel::selectLiveSourceLanguage,
        onSelectLiveTargetLanguage = viewModel::selectLiveTargetLanguage,
        onSwapLiveLanguages = viewModel::swapLiveLanguages,
        onStartLiveConversation = viewModel::startLiveConversation,
        onStopLiveConversation = viewModel::stopLiveConversation,
        onSaveLiveTranscript = viewModel::saveLiveVoiceTranscript,
        onSendLiveToDialogue = viewModel::sendLiveVoiceToDialogue,
        onSpeakLiveTranslation = viewModel::speakLiveTranslation,
        onSaveLiveTurnToPhrasebook = viewModel::saveLiveTurnToPhrasebook,
        onToggleLivePhraseFavorite = viewModel::toggleLivePhraseFavorite,
        onDeleteLivePhrase = viewModel::deleteLivePhrase,
        onSendLivePhraseToStudio = viewModel::sendTranscriptToStudio,
        onPickDocumentUri = viewModel::analyzeDocumentUri,
        onDocsQuestionChange = viewModel::updateDocsQuestionInput,
        onAskDocQuestion = viewModel::askDocumentQuestion,
        onConvertDocToPodcast = viewModel::convertDocumentToPodcast,
        onSendDocToScenesMp4 = viewModel::sendDocSummaryToScenesMp4,
        onLoadDocHistoryItem = viewModel::loadDocsHistoryItem,
        onDeleteDocHistoryItem = viewModel::deleteDocsHistoryItem,
        onScenePromptChange = viewModel::updateScenePrompt,
        onSceneCaptionChange = viewModel::updateSceneCaption,
        onSelectSceneAspectRatio = viewModel::selectSceneAspectRatio,
        onSelectSceneMotionStyle = viewModel::selectSceneMotionStyle,
        onSelectSceneAudioSource = viewModel::selectSceneAudioSource,
        onToggleSceneSyncedSubtitles = viewModel::toggleSceneSyncedSubtitles,
        onToggleSceneWaveformOverlay = viewModel::toggleSceneWaveformOverlay,
        onToggleSceneKaraokeHighlight = viewModel::toggleSceneKaraokeHighlight,
        onSelectSceneColorFilter = viewModel::selectSceneColorFilter,
        onSelectSceneVisualizerStyle = viewModel::selectSceneVisualizerStyle,
        onToggleSceneSafeZoneGuide = viewModel::toggleSceneSafeZoneGuide,
        onSelectSceneSubtitleStyle = viewModel::selectSceneSubtitleStyle,
        onSelectSceneSubtitlePosition = viewModel::selectSceneSubtitlePosition,
        onSelectSceneSubtitleSize = viewModel::selectSceneSubtitleSize,
        onSceneWatermarkChange = viewModel::updateSceneWatermarkText,
        onSceneIntroTitleChange = viewModel::updateSceneIntroTitleCardText,
        onSceneOutroCtaChange = viewModel::updateSceneOutroCtaText,
        onAttachSceneAiMusicBed = viewModel::attachAiMusicBedToScene,
        onImportSceneBgMusicUri = viewModel::importSceneBgMusicUri,
        onClearSceneBgMusicBed = viewModel::clearSceneBgMusicBed,
        onSceneBgMusicGainChange = viewModel::updateSceneBgMusicGain,
        onSceneBgMusicDuckDepthChange = viewModel::updateSceneBgMusicDuckDepth,
        onImportSceneAudioUri = viewModel::importSceneAudioUri,
        onSceneDurationChange = viewModel::updateSceneDuration,
        onPickScenePhoto = viewModel::pickScenePhoto,
        onClearScenePhoto = viewModel::clearScenePhoto,
        onAddCurrentSceneToStoryboard = viewModel::addCurrentSceneToStoryboard,
        onPickSceneStoryboardPhotos = viewModel::pickSceneStoryboardPhotos,
        onRemoveSceneSlide = viewModel::removeSceneSlide,
        onMoveSceneSlide = viewModel::moveSceneSlide,
        onUpdateSceneSlideCaption = viewModel::updateSceneSlideCaption,
        onClearSceneStoryboard = viewModel::clearSceneStoryboard,
        onGenerateSceneArt = viewModel::generateSceneArt,
        onExportSceneVideo = viewModel::exportSceneAnimatedMp4,
        onSelectMusicModel = viewModel::selectMusicModel,
        onMusicPromptChange = viewModel::updateMusicPrompt,
        onToggleInstrumental = viewModel::toggleMusicInstrumental,
        onSelectMusicImage = viewModel::selectMusicReferenceImage,
        onClearMusicImage = viewModel::clearMusicReferenceImage,
        onSelectMusicAudio = viewModel::selectMusicReferenceAudio,
        onClearMusicAudio = viewModel::clearMusicReferenceAudio,
        onGenerateMusic = viewModel::generateMusic,
        onSendMusicToScenesMp4 = viewModel::sendMusicToScenesMp4,
        onLoadSavedMusicPrompt = viewModel::loadSavedMusicPrompt,
        onStartEmbeddingRecording = viewModel::startEmbeddingRecording,
        onStopEmbeddingAndAnalyze = viewModel::stopEmbeddingRecordingAndAnalyze,
        onDiscardEmbeddingRecording = viewModel::discardEmbeddingRecording,
        onImportEmbeddingUri = viewModel::importEmbeddingSampleUri,
        onAnalyzeEmbeddingWithAi = viewModel::analyzeCurrentEmbeddingWithAi,
        onSaveEmbedding = viewModel::saveCurrentEmbeddingProfile,
        onSelectSavedEmbedding = viewModel::selectSavedEmbedding,
        onToggleCompareEmbedding = viewModel::toggleCompareEmbedding,
        onDeleteSavedEmbedding = viewModel::deleteSavedEmbedding,
        onRenameSavedEmbedding = viewModel::renameSavedEmbedding,
        onExportAllEmbeddings = { list, label ->
            viewModel.exportSavedEmbeddingsJson(list, context, label)
        },
        onImportEmbeddingsUri = viewModel::importSavedEmbeddingsFromUri,
        onApplyEmbeddingToStudio = viewModel::applyEmbeddingToStudio,
        onPreviewMatchedProfile = { viewModel.previewVoiceProfile(it) },
        onStopAudition = viewModel::stopVoiceAudition,
        onUseMatchedProfile = viewModel::applyVoiceProfileToStudio,
        onCloneModelNameChange = viewModel::updateCloneModelName,
        onCloneSelectBaseVoice = viewModel::selectCloneBaseVoice,
        onCloneStartRecording = viewModel::startCloneRecording,
        onCloneStopAndAddClip = viewModel::stopCloneRecordingAndAddClip,
        onCloneStopAndAddLabeledClip = viewModel::stopCloneRecordingAndAddWizardClip,
        onCloneDiscardRecording = viewModel::discardCloneRecording,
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
        onCloneExportModelsJson = { models, label ->
            viewModel.exportClonedModelsJson(models, context, label)
        },
        onCloneImportModelsJsonUri = viewModel::importClonedModelsFromUri,
        onTogglePlay = viewModel.player::togglePlay,
        onSeek = viewModel.player::seekToFraction,
        onCycleSpeed = viewModel.player::cyclePlaybackSpeed,
        onToggleLoop = viewModel.player::toggleLoop,
        onDeleteMusicTrack = viewModel::deleteCloudMusicTrack,
        onNotify = viewModel::notify,
    )
}

@Composable
private fun ProjectsTabContent(viewModel: StudioViewModel) {
    val context = LocalContext.current
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val activeLines by viewModel.activeProjectLines.collectAsStateWithLifecycle()
    val activeRules by viewModel.activeProjectRules.collectAsStateWithLifecycle()
    val projectEditorState by viewModel.projectEditorState.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()
    val voices by viewModel.voices.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val lineEmotions by viewModel.lineEmotions.collectAsStateWithLifecycle()
    val lineMasteringStages by viewModel.lineMasteringStages.collectAsStateWithLifecycle()
    val lineCloneModels by viewModel.lineCloneModels.collectAsStateWithLifecycle()
    val savedSpeakerModels by viewModel.savedSpeakerModels.collectAsStateWithLifecycle()
    val globalPronunciationRules by viewModel.globalPronunciationRules.collectAsStateWithLifecycle()
    val customSounds by viewModel.customSounds.collectAsStateWithLifecycle()

    ProjectsScreen(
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
        globalPronunciationRules = globalPronunciationRules,
        onAddGlobalRule = viewModel::addGlobalPronunciationRule,
        onDeleteGlobalRule = viewModel::deleteGlobalPronunciationRule,
        onUpdateGlobalRule = viewModel::updateGlobalPronunciationRule,
        onImportGlobalRulesJson = viewModel::importGlobalPronunciationRulesJson,
        onAddStarterGlobalRules = viewModel::addStarterGlobalPronunciationRules,
        onAddBanglaPack = viewModel::addBanglaPronunciationPack,
        onPickBgMusicUri = viewModel::pickBgMusicUri,
        onUseLastMusicTrack = viewModel::useLastMusicLabTrack,
        onClearBgMusic = viewModel::clearBgMusic,
        onUpdateBgMusicGain = viewModel::updateBgMusicGain,
        onUpdateBgDuckDepth = viewModel::updateBgDuckDepth,
        onSelectAmbienceBed = viewModel::selectDramaAmbienceBed,
        onSelectOpeningSting = viewModel::selectOpeningSfxSting,
        onUpdateLineSfxSting = viewModel::updateLineSfxSting,
        onPreviewSfxSting = viewModel::previewDramaSfxSting,
        onPreviewAmbienceBed = viewModel::previewDramaAmbienceBed,
        onSelectVideoRatio = viewModel::updateAudiogramAspectRatio,
        onSelectVideoMode = viewModel::updateAudiogramVisualMode,
        onSelectCaptionPos = viewModel::updateAudiogramCaptionPosition,
        onVideoWatermarkChange = viewModel::updateAudiogramWatermark,
        onPickVideoCoverUri = viewModel::pickAudiogramCoverUri,
        onClearVideoCover = viewModel::clearAudiogramCover,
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
        customSounds = customSounds,
        onImportCustomSound = { uri, isAmb ->
            viewModel.importCustomSound(context, uri, isAmb)
        },
        onSelectCustomAmbience = viewModel::selectProjectCustomAmbience,
        onPreviewCustomSound = viewModel::previewCustomSound,
        onDeleteCustomSound = viewModel::deleteCustomSound,
        onLoadSampleProject = viewModel::createSampleProject,
    )
}
