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
import com.example.ui.components.PlosiveDeBreathSheet
import com.example.ui.components.PodcastExportSheet
import com.example.ui.components.PronunciationTestBenchSheet
import com.example.ui.components.PublishingKitSheet
import com.example.ui.components.ReleaseChecklistSheet
import com.example.ui.components.RetentionCheckerSheet
import com.example.ui.components.ScriptDiffSheet
import com.example.ui.components.ScriptDoctorSheet
import com.example.ui.components.ScriptQualitySheet
import com.example.ui.components.ScriptVaultSheet
import com.example.ui.components.AbCompareSheet
import com.example.ui.components.ActorCueCardSheet
import com.example.ui.components.AudienceEngagementSheet
import com.example.ui.components.AudioWatermarkSheet
import com.example.ui.components.AutoDuckingSheet
import com.example.ui.components.BleepMaskSheet
import com.example.ui.components.LoudnessAuditSheet
import com.example.ui.components.PromoPostPackSheet
import com.example.ui.components.ReadTimeSheet
import com.example.ui.components.RoomToneSheet
import com.example.ui.components.SfxCuePlannerSheet
import com.example.ui.components.SponsorWriterSheet
import com.example.ui.components.StereoPanSheet
import com.example.ui.components.SubtitleEditorSheet
import com.example.ui.components.VoiceMemoSheet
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
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()
    val activeAuditionKey by viewModel.activeAuditionKey.collectAsStateWithLifecycle()
    val activeProfileId by viewModel.activeProfileId.collectAsStateWithLifecycle()
    val favoriteProfileIds by viewModel.favoriteProfileIds.collectAsStateWithLifecycle()
    val savedSpeakerModels by viewModel.savedSpeakerModels.collectAsStateWithLifecycle()
    val globalPronunciationRules by viewModel.globalPronunciationRules.collectAsStateWithLifecycle()
    val customSounds by viewModel.customSounds.collectAsStateWithLifecycle()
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
    val sfxCueState by viewModel.sfxCueState.collectAsStateWithLifecycle()
    val sponsorWriterState by viewModel.sponsorWriterState.collectAsStateWithLifecycle()
    val isRenderingStereo by viewModel.isRenderingStereo.collectAsStateWithLifecycle()
    val lastStereoPath by viewModel.lastStereoPath.collectAsStateWithLifecycle()
    val isCleaningPlosives by viewModel.isCleaningPlosives.collectAsStateWithLifecycle()
    val lastPlosiveStats by viewModel.lastPlosiveStats.collectAsStateWithLifecycle()
    val releasePlans by viewModel.releasePlans.collectAsStateWithLifecycle()
    val singleBaselineScript by viewModel.singleBaselineScript.collectAsStateWithLifecycle()
    val dialogueBaselineScript by viewModel.dialogueBaselineScript.collectAsStateWithLifecycle()
    val promoPostState by viewModel.promoPostState.collectAsStateWithLifecycle()
    val isApplyingRoomTone by viewModel.isApplyingRoomTone.collectAsStateWithLifecycle()
    val audienceEngagementState by viewModel.audienceEngagementState.collectAsStateWithLifecycle()
    val isApplyingDucking by viewModel.isApplyingDucking.collectAsStateWithLifecycle()
    val isApplyingBleepMasks by viewModel.isApplyingBleepMasks.collectAsStateWithLifecycle()
    val isApplyingWatermark by viewModel.isApplyingWatermark.collectAsStateWithLifecycle()
    val singleRawSnapshotPath by viewModel.singleRawSnapshotPath.collectAsStateWithLifecycle()
    val dialogueRawSnapshotPath by viewModel.dialogueRawSnapshotPath.collectAsStateWithLifecycle()
    val voiceMemos by viewModel.voiceMemos.collectAsStateWithLifecycle()
    val rootSceneVideoState by viewModel.sceneVideoState.collectAsStateWithLifecycle()
    val canUndoDialogue by viewModel.canUndoDialogue.collectAsStateWithLifecycle()
    val canRedoDialogue by viewModel.canRedoDialogue.collectAsStateWithLifecycle()
    val exportedVideos by viewModel.exportedVideos.collectAsStateWithLifecycle()
    val showOnboardingTour by viewModel.showOnboardingTour.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var overflowExpanded by remember { mutableStateOf(false) }
    var showDramaQuickDrawer by remember { mutableStateOf(false) }
    var showScriptVault by remember { mutableStateOf(false) }
    var vaultIsDialogue by remember { mutableStateOf(false) }
    var showChapterSplitter by remember { mutableStateOf(false) }
    var splitterInitialText by remember { mutableStateOf("") }
    var showVoiceCompare by remember { mutableStateOf(false) }
    var compareInitialSample by remember { mutableStateOf("") }
    var showTrailerBuilder by remember { mutableStateOf(false) }
    var trailerInitialStory by remember { mutableStateOf("") }
    var showStudioBackup by remember { mutableStateOf(false) }
    var showScriptDoctor by remember { mutableStateOf(false) }
    var doctorIsDialogue by remember { mutableStateOf(false) }
    var showCastSheet by remember { mutableStateOf(false) }
    var showStoryIdeas by remember { mutableStateOf(false) }
    var showCueTimeline by remember { mutableStateOf(false) }
    var showMicCheck by remember { mutableStateOf(false) }
    var showContinuitySheet by remember { mutableStateOf(false) }
    var showVoiceContrast by remember { mutableStateOf(false) }
    var showCommentReply by remember { mutableStateOf(false) }
    var showPronTest by remember { mutableStateOf(false) }
    var showPaceHeatmap by remember { mutableStateOf(false) }
    var paceIsDialogue by remember { mutableStateOf(false) }
    var showTitleScorer by remember { mutableStateOf(false) }
    var scorerIsDialogue by remember { mutableStateOf(false) }
    var showMidRollPromo by remember { mutableStateOf(false) }
    var midRollIsDialogue by remember { mutableStateOf(false) }
    var showBumperStitcher by remember { mutableStateOf(false) }
    var bumperIsDialogue by remember { mutableStateOf(false) }
    var platformExportPayload by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showScriptQuality by remember { mutableStateOf(false) }
    var qualityIsDialogue by remember { mutableStateOf(false) }
    var showThumbnailStudio by remember { mutableStateOf(false) }
    var showCommunityPolls by remember { mutableStateOf(false) }
    var pollsIsDialogue by remember { mutableStateOf(false) }
    var showRetentionChecker by remember { mutableStateOf(false) }
    var retentionIsDialogue by remember { mutableStateOf(false) }
    var showTempoAdjuster by remember { mutableStateOf(false) }
    var tempoIsDialogue by remember { mutableStateOf(false) }
    var showStereoPan by remember { mutableStateOf(false) }
    var stereoIsDialogue by remember { mutableStateOf(false) }
    var showPlosiveDeBreath by remember { mutableStateOf(false) }
    var plosiveIsDialogue by remember { mutableStateOf(false) }
    var showScriptDiff by remember { mutableStateOf(false) }
    var diffIsDialogue by remember { mutableStateOf(false) }
    var showReleaseChecklist by remember { mutableStateOf(false) }
    var showSfxCuePlanner by remember { mutableStateOf(false) }
    var cuePlannerIsDialogue by remember { mutableStateOf(false) }
    var showSponsorWriter by remember { mutableStateOf(false) }
    var sponsorIsDialogue by remember { mutableStateOf(false) }
    var showSubtitleEditor by remember { mutableStateOf(false) }
    var subtitleIsDialogue by remember { mutableStateOf(false) }
    var showLoudnessAudit by remember { mutableStateOf(false) }
    var loudnessIsDialogue by remember { mutableStateOf(false) }
    var showRoomTone by remember { mutableStateOf(false) }
    var roomToneIsDialogue by remember { mutableStateOf(false) }
    var showVoiceMemos by remember { mutableStateOf(false) }
    var showPromoPostPack by remember { mutableStateOf(false) }
    var promoPackIsDialogue by remember { mutableStateOf(false) }
    var showActorCueCard by remember { mutableStateOf(false) }
    var cueCardIsDialogue by remember { mutableStateOf(false) }
    var showAbCompare by remember { mutableStateOf(false) }
    var abIsDialogue by remember { mutableStateOf(false) }
    var showAutoDucking by remember { mutableStateOf(false) }
    var duckIsDialogue by remember { mutableStateOf(false) }
    var showBleepMask by remember { mutableStateOf(false) }
    var bleepIsDialogue by remember { mutableStateOf(false) }
    var showReadTime by remember { mutableStateOf(false) }
    var readTimeIsDialogue by remember { mutableStateOf(false) }
    var showWatermark by remember { mutableStateOf(false) }
    var watermarkIsDialogue by remember { mutableStateOf(false) }
    var showAudienceQuiz by remember { mutableStateOf(false) }
    var audienceIsDialogue by remember { mutableStateOf(false) }
    var pendingMidRollText by remember { mutableStateOf<String?>(null) }
    var trimmerPayload by remember { mutableStateOf<Triple<String, String, Long>?>(null) }
    var podcastExportPayload by remember {
        mutableStateOf<Triple<String, String, Pair<Long, List<com.example.engine.SubtitleCue>>>?>(null)
    }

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
                                    onUpdatePreset = viewModel::updateCustomPreset,
                                    onDuplicatePreset = viewModel::duplicateCustomPreset,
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
                                    onEmotionConfigChange = viewModel::updateSingleEmotionConfig,
                                    onSendToScenesMp4 = viewModel::sendStudioToScenesMp4,
                                    globalPronunciationRules = globalPronunciationRules,
                                    onAddGlobalRule = viewModel::addGlobalPronunciationRule,
                                    onDeleteGlobalRule = viewModel::deleteGlobalPronunciationRule,
                                    onUpdateGlobalRule = viewModel::updateGlobalPronunciationRule,
                                    onImportGlobalRulesJson = viewModel::importGlobalPronunciationRulesJson,
                                    onAddStarterGlobalRules = viewModel::addStarterGlobalPronunciationRules,
                                    onAddBanglaPack = viewModel::addBanglaPronunciationPack,
                                    onSelectAcousticFilter = viewModel::updateSingleAcousticFilter,
                                    onSelectVoiceMorph = viewModel::updateSingleVoiceMorph,
                                    onPolishPacing = viewModel::polishSinglePacing,
                                    onConvertNumbers = viewModel::convertSingleBanglaNumbers,
                                    onOpenVoiceCompare = {
                                        compareInitialSample = singleState.text
                                        showVoiceCompare = true
                                    },
                                    onOpenTrailerBuilder = {
                                        trailerInitialStory = singleState.text
                                        showTrailerBuilder = true
                                    },
                                    onOpenScriptVault = {
                                        vaultIsDialogue = false
                                        showScriptVault = true
                                    },
                                    onOpenChapterSplitter = {
                                        splitterInitialText = singleState.text
                                        showChapterSplitter = true
                                    },
                                    onOpenScriptDoctor = {
                                        doctorIsDialogue = false
                                        showScriptDoctor = true
                                    },
                                    onOpenStoryIdeas = { showStoryIdeas = true },
                                    onOpenMicCheck = { showMicCheck = true },
                                    onOpenContinuityMemory = { showContinuitySheet = true },
                                    onOpenCommentReply = { showCommentReply = true },
                                    onOpenPronunciationTest = { showPronTest = true },
                                    onApplyFadeAndTail = { viewModel.applySingleFadeAndTail() },
                                    onOpenClipTrimmer = { title, path, dur ->
                                        trimmerPayload = Triple(title, path, dur)
                                    },
                                    onCompactSilenceGaps = { viewModel.compactSingleSilenceGaps() },
                                    onOpenPaceHeatmap = {
                                        paceIsDialogue = false
                                        showPaceHeatmap = true
                                    },
                                    onOpenTitleScorer = {
                                        scorerIsDialogue = false
                                        showTitleScorer = true
                                    },
                                    onOpenMidRollPromo = {
                                        midRollIsDialogue = false
                                        showMidRollPromo = true
                                    },
                                    onOpenBumperStitcher = {
                                        bumperIsDialogue = false
                                        showBumperStitcher = true
                                    },
                                    onOpenPlatformExport = { title, path ->
                                        platformExportPayload = title to path
                                    },
                                    onOpenScriptQuality = {
                                        qualityIsDialogue = false
                                        showScriptQuality = true
                                    },
                                    onOpenThumbnailStudio = { showThumbnailStudio = true },
                                    onOpenCommunityPolls = {
                                        pollsIsDialogue = false
                                        showCommunityPolls = true
                                    },
                                    onOpenRetentionChecker = {
                                        retentionIsDialogue = false
                                        showRetentionChecker = true
                                    },
                                    onOpenTempoAdjuster = {
                                        tempoIsDialogue = false
                                        showTempoAdjuster = true
                                    },
                                    onOpenStereoPan = {
                                        stereoIsDialogue = false
                                        showStereoPan = true
                                    },
                                    onOpenPlosiveDeBreath = {
                                        plosiveIsDialogue = false
                                        showPlosiveDeBreath = true
                                    },
                                    onOpenScriptDiff = {
                                        if (singleBaselineScript.isEmpty()) viewModel.pinScriptBaseline(singleState.text, false)
                                        diffIsDialogue = false
                                        showScriptDiff = true
                                    },
                                    onOpenReleaseChecklist = { showReleaseChecklist = true },
                                    onOpenSfxCuePlanner = {
                                        cuePlannerIsDialogue = false
                                        showSfxCuePlanner = true
                                    },
                                    onOpenSponsorWriter = {
                                        sponsorIsDialogue = false
                                        showSponsorWriter = true
                                    },
                                    onOpenSubtitleEditor = {
                                        subtitleIsDialogue = false
                                        showSubtitleEditor = true
                                    },
                                    onOpenLoudnessAudit = {
                                        loudnessIsDialogue = false
                                        showLoudnessAudit = true
                                    },
                                    onOpenRoomTone = {
                                        roomToneIsDialogue = false
                                        showRoomTone = true
                                    },
                                    onOpenVoiceMemos = { showVoiceMemos = true },
                                    onOpenPromoPostPack = {
                                        promoPackIsDialogue = false
                                        showPromoPostPack = true
                                    },
                                    onOpenActorCueCard = {
                                        cueCardIsDialogue = false
                                        showActorCueCard = true
                                    },
                                    onOpenAbCompare = {
                                        abIsDialogue = false
                                        showAbCompare = true
                                    },
                                    onOpenAutoDucking = {
                                        duckIsDialogue = false
                                        showAutoDucking = true
                                    },
                                    onOpenBleepMask = {
                                        bleepIsDialogue = false
                                        showBleepMask = true
                                    },
                                    onOpenReadTime = {
                                        readTimeIsDialogue = false
                                        showReadTime = true
                                    },
                                    onOpenWatermark = {
                                        watermarkIsDialogue = false
                                        showWatermark = true
                                    },
                                    onOpenAudienceQuiz = {
                                        audienceIsDialogue = false
                                        showAudienceQuiz = true
                                    },
                                    onOpenPodcastExport = { title, path, dur, cues ->
                                        podcastExportPayload = Triple(title, path, dur to cues)
                                    },
                                    onApplyProMasteringChain = viewModel::applySingleProMasteringChain,
                                    onAiConvertDialect = viewModel::aiConvertSingleDialect,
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
                                    onSendToScenesMp4 = viewModel::sendDialogueToScenesMp4,
                                    globalPronunciationRules = globalPronunciationRules,
                                    onAddGlobalRule = viewModel::addGlobalPronunciationRule,
                                    onDeleteGlobalRule = viewModel::deleteGlobalPronunciationRule,
                                    onUpdateGlobalRule = viewModel::updateGlobalPronunciationRule,
                                    onImportGlobalRulesJson = viewModel::importGlobalPronunciationRulesJson,
                                    onAddStarterGlobalRules = viewModel::addStarterGlobalPronunciationRules,
                                    onAddBanglaPack = viewModel::addBanglaPronunciationPack,
                                    onSelectAmbienceBed = viewModel::selectDialogueAmbienceBed,
                                    onSelectOpeningSting = viewModel::selectDialogueOpeningSting,
                                    onUpdateAmbienceGain = viewModel::updateDialogueAmbienceGain,
                                    onPreviewAmbienceBed = viewModel::previewDramaAmbienceBed,
                                    onPreviewSfxSting = viewModel::previewDramaSfxSting,
                                    onAiGenerateBdStory = viewModel::aiGenerateBdStory,
                                    customSounds = customSounds,
                                    onImportCustomSound = { uri, isAmb ->
                                        viewModel.importCustomSound(context, uri, isAmb)
                                    },
                                    onSelectCustomAmbience = viewModel::selectDialogueCustomAmbience,
                                    onSelectCustomSfx = viewModel::selectDialogueCustomSfx,
                                    onPreviewCustomSound = viewModel::previewCustomSound,
                                    onDeleteCustomSound = viewModel::deleteCustomSound,
                                    customCharacters = customCharacters,
                                    canUndo = canUndoDialogue,
                                    canRedo = canRedoDialogue,
                                    onUndo = viewModel::undoDialogueEdit,
                                    onRedo = viewModel::redoDialogueEdit,
                                    onAutoDirect = viewModel::autoDirectDialogue,
                                    onAiConvertDialect = viewModel::aiConvertDialogueDialect,
                                    mySeriesTemplates = mySeriesTemplates,
                                    onSaveSeriesTemplate = viewModel::saveCurrentAsSeriesTemplate,
                                    onLoadSeriesTemplate = viewModel::loadSeriesTemplate,
                                    onDeleteSeriesTemplate = viewModel::deleteSeriesTemplate,
                                    onOpenPublishingKit = viewModel::openPublishingKit,
                                    onPolishPacing = viewModel::polishDialoguePacing,
                                    onConvertNumbers = viewModel::convertDialogueBanglaNumbers,
                                    onOpenVoiceCompare = {
                                        compareInitialSample = singleState.text
                                        showVoiceCompare = true
                                    },
                                    onOpenTrailerBuilder = {
                                        trailerInitialStory = dialogueState.script
                                        showTrailerBuilder = true
                                    },
                                    onOpenScriptVault = {
                                        vaultIsDialogue = true
                                        showScriptVault = true
                                    },
                                    onOpenChapterSplitter = {
                                        splitterInitialText = dialogueState.script
                                        showChapterSplitter = true
                                    },
                                    onOpenScriptDoctor = {
                                        doctorIsDialogue = true
                                        showScriptDoctor = true
                                    },
                                    onOpenCastSheet = { showCastSheet = true },
                                    onOpenStoryIdeas = { showStoryIdeas = true },
                                    onOpenCueTimeline = { showCueTimeline = true },
                                    onOpenMicCheck = { showMicCheck = true },
                                    onOpenContinuityMemory = { showContinuitySheet = true },
                                    onOpenVoiceContrast = { showVoiceContrast = true },
                                    onOpenCommentReply = { showCommentReply = true },
                                    onOpenPronunciationTest = { showPronTest = true },
                                    onApplyFadeAndTail = { viewModel.applyDialogueFadeAndTail() },
                                    onOpenClipTrimmer = { title, path, dur ->
                                        trimmerPayload = Triple(title, path, dur)
                                    },
                                    onCompactSilenceGaps = { viewModel.compactDialogueSilenceGaps() },
                                    onOpenPaceHeatmap = {
                                        paceIsDialogue = true
                                        showPaceHeatmap = true
                                    },
                                    onOpenTitleScorer = {
                                        scorerIsDialogue = true
                                        showTitleScorer = true
                                    },
                                    onOpenMidRollPromo = {
                                        midRollIsDialogue = true
                                        showMidRollPromo = true
                                    },
                                    onOpenBumperStitcher = {
                                        bumperIsDialogue = true
                                        showBumperStitcher = true
                                    },
                                    onOpenPlatformExport = { title, path ->
                                        platformExportPayload = title to path
                                    },
                                    onOpenScriptQuality = {
                                        qualityIsDialogue = true
                                        showScriptQuality = true
                                    },
                                    onOpenThumbnailStudio = { showThumbnailStudio = true },
                                    onOpenCommunityPolls = {
                                        pollsIsDialogue = true
                                        showCommunityPolls = true
                                    },
                                    onOpenRetentionChecker = {
                                        retentionIsDialogue = true
                                        showRetentionChecker = true
                                    },
                                    onOpenTempoAdjuster = {
                                        tempoIsDialogue = true
                                        showTempoAdjuster = true
                                    },
                                    onOpenStereoPan = {
                                        stereoIsDialogue = true
                                        showStereoPan = true
                                    },
                                    onOpenPlosiveDeBreath = {
                                        plosiveIsDialogue = true
                                        showPlosiveDeBreath = true
                                    },
                                    onOpenScriptDiff = {
                                        if (dialogueBaselineScript.isEmpty()) viewModel.pinScriptBaseline(dialogueState.script, true)
                                        diffIsDialogue = true
                                        showScriptDiff = true
                                    },
                                    onOpenReleaseChecklist = { showReleaseChecklist = true },
                                    onOpenSfxCuePlanner = {
                                        cuePlannerIsDialogue = true
                                        showSfxCuePlanner = true
                                    },
                                    onOpenSponsorWriter = {
                                        sponsorIsDialogue = true
                                        showSponsorWriter = true
                                    },
                                    onOpenSubtitleEditor = {
                                        subtitleIsDialogue = true
                                        showSubtitleEditor = true
                                    },
                                    onOpenLoudnessAudit = {
                                        loudnessIsDialogue = true
                                        showLoudnessAudit = true
                                    },
                                    onOpenRoomTone = {
                                        roomToneIsDialogue = true
                                        showRoomTone = true
                                    },
                                    onOpenVoiceMemos = { showVoiceMemos = true },
                                    onOpenPromoPostPack = {
                                        promoPackIsDialogue = true
                                        showPromoPostPack = true
                                    },
                                    onOpenActorCueCard = {
                                        cueCardIsDialogue = true
                                        showActorCueCard = true
                                    },
                                    onOpenAbCompare = {
                                        abIsDialogue = true
                                        showAbCompare = true
                                    },
                                    onOpenAutoDucking = {
                                        duckIsDialogue = true
                                        showAutoDucking = true
                                    },
                                    onOpenBleepMask = {
                                        bleepIsDialogue = true
                                        showBleepMask = true
                                    },
                                    onOpenReadTime = {
                                        readTimeIsDialogue = true
                                        showReadTime = true
                                    },
                                    onOpenWatermark = {
                                        watermarkIsDialogue = true
                                        showWatermark = true
                                    },
                                    onOpenAudienceQuiz = {
                                        audienceIsDialogue = true
                                        showAudienceQuiz = true
                                    },
                                    onOpenPodcastExport = { title, path, dur, cues ->
                                        podcastExportPayload = Triple(title, path, dur to cues)
                                    },
                                    onApplyProMasteringChain = viewModel::applyDialogueProMasteringChain,
                                    onInsertSoundboardSting = viewModel::insertSoundboardStingIntoDialogue,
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

        if (showScriptVault) {
            ScriptVaultSheet(
                items = scriptVaultItems,
                currentDraftText = if (vaultIsDialogue) dialogueState.script else singleState.text,
                isDialogueContext = vaultIsDialogue,
                onSaveItem = viewModel::saveScriptVaultItem,
                onLoadToStudio = viewModel::loadVaultItemToStudio,
                onLoadToDialogue = viewModel::loadVaultItemToDialogue,
                onDeleteItem = viewModel::deleteScriptVaultItem,
                onDismiss = { showScriptVault = false },
            )
        }

        if (showChapterSplitter) {
            ChapterSplitterSheet(
                initialText = splitterInitialText,
                onSendChapterToStudio = viewModel::loadSplitChapterToStudio,
                onSendChapterToDialogue = viewModel::loadSplitChapterToDialogue,
                onSaveAllToVault = viewModel::saveChaptersToVault,
                onBatchRenderAll = viewModel::startBatchRenderChapters,
                onDismiss = { showChapterSplitter = false },
            )
        }

        if (showVoiceCompare) {
            VoiceCompareSheet(
                voices = voices,
                initialSampleText = compareInitialSample,
                initialVoiceId = singleState.selectedVoiceId,
                initialFilter = singleState.acousticFilter,
                initialMorph = singleState.voiceMorph,
                isAuditioningSide = voiceCompareBusySide,
                onAuditionSide = viewModel::auditionVoiceCompare,
                onApplyPreset = viewModel::applyVoiceComparePreset,
                onDismiss = { showVoiceCompare = false },
            )
        }

        if (showTrailerBuilder) {
            TrailerBuilderSheet(
                initialStory = trailerInitialStory,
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
                onDismiss = { showTrailerBuilder = false },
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

        if (showScriptDoctor) {
            val activeSource = if (doctorIsDialogue) dialogueState.script else singleState.text
            ScriptDoctorSheet(
                sourceScript = activeSource,
                isDialogueMode = doctorIsDialogue,
                isAnalyzing = scriptDoctorState.isAnalyzing,
                result = scriptDoctorState.result,
                errorMessage = scriptDoctorState.errorMessage,
                onAnalyze = { targetLabel ->
                    viewModel.runScriptDoctor(activeSource, targetLabel, doctorIsDialogue)
                },
                onApplyScript = { optimized ->
                    viewModel.applyScriptDoctorResult(optimized, doctorIsDialogue)
                },
                onNotify = viewModel::notify,
                onDismiss = { showScriptDoctor = false },
            )
        }

        if (showCastSheet) {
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
                onDismiss = { showCastSheet = false },
            )
        }

        if (showStoryIdeas) {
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
                onDismiss = { showStoryIdeas = false },
            )
        }

        if (showCueTimeline) {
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
                onDismiss = { showCueTimeline = false },
            )
        }

        if (showMicCheck) {
            MicCheckSheet(onDismiss = { showMicCheck = false })
        }

        if (showContinuitySheet) {
            val activeSource = if (selectedTab == StudioTab.DIALOGUE) dialogueState.script else singleState.text
            SeriesContinuitySheet(
                memories = seriesMemories,
                activeScript = activeSource,
                isBusy = continuityState.isBusy,
                errorMessage = continuityState.errorMessage,
                onExtractFromScript = viewModel::extractSeriesContinuityMemory,
                onContinueNextEpisode = viewModel::continueEpisodeWithMemory,
                onDeleteMemory = viewModel::deleteSeriesMemory,
                onDismiss = { showContinuitySheet = false },
            )
        }

        podcastExportPayload?.let { (title, path, durCues) ->
            PodcastExportSheet(
                initialTitle = title,
                audioPath = path,
                durationMs = durCues.first,
                cues = durCues.second,
                onNotify = viewModel::notify,
                onDismiss = { podcastExportPayload = null },
            )
        }

        if (showVoiceContrast) {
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
                    showVoiceContrast = false
                },
                onDismiss = { showVoiceContrast = false },
            )
        }

        if (showCommentReply) {
            CommentReplySheet(
                isGenerating = commentReplyState.isGenerating,
                generatedScript = commentReplyState.generatedScript,
                usedModel = commentReplyState.usedModel,
                errorMessage = commentReplyState.errorMessage,
                onGenerate = viewModel::generateCommentReply,
                onSendToStudio = { script ->
                    viewModel.loadCommentReplyToStudio(script)
                    showCommentReply = false
                },
                onNotify = viewModel::notify,
                onDismiss = { showCommentReply = false },
            )
        }

        if (showPronTest) {
            val activeVoiceLocale = remember(voices, singleState.selectedVoiceId) {
                voices.firstOrNull { it.id == singleState.selectedVoiceId }?.localeTag.orEmpty()
            }
            PronunciationTestBenchSheet(
                rules = globalPronunciationRules,
                voiceLocale = activeVoiceLocale,
                onSpeakResolvedText = viewModel::speakPronunciationTest,
                onDismiss = { showPronTest = false },
            )
        }

        trimmerPayload?.let { (title, path, dur) ->
            AudioClipTrimmerSheet(
                audioPath = path,
                durationMs = dur,
                label = title,
                onNotify = viewModel::notify,
                onDismiss = { trimmerPayload = null },
            )
        }

        if (showPaceHeatmap) {
            val report = remember(paceIsDialogue, singleState.text, singleState.ratePercent, dialogueState.script, singleState.selectedVoiceId, dialogueState.speakerVoices) {
                if (paceIsDialogue) {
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
                title = if (paceIsDialogue) "Dialogue Lab Turns" else "Single Studio Script",
                report = report,
                onDismiss = { showPaceHeatmap = false },
            )
        }

        if (showTitleScorer) {
            TitleHookScorerSheet(
                isScoring = titleScorerState.isScoring,
                results = titleScorerState.results,
                usedModel = titleScorerState.usedModel,
                errorMessage = titleScorerState.errorMessage,
                onScore = viewModel::scoreTitlesAndHooks,
                onUseAsHook = { hook -> viewModel.insertHookIntoActiveStudio(hook, scorerIsDialogue) },
                onNotify = viewModel::notify,
                onDismiss = { showTitleScorer = false },
            )
        }

        if (showMidRollPromo) {
            MidRollPromoSheet(
                isDialogueMode = midRollIsDialogue,
                initialPromoText = pendingMidRollText,
                onInsertPromo = { promo, spk, pos, chime ->
                    viewModel.insertMidRollPromo(promo, spk, pos, chime, midRollIsDialogue)
                    pendingMidRollText = null
                },
                onDismiss = {
                    showMidRollPromo = false
                    pendingMidRollText = null
                },
            )
        }

        if (showBumperStitcher) {
            val hasMaster = if (bumperIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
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
                onStitchNow = { xf -> viewModel.stitchBumpersOntoMaster(bumperIsDialogue, xf) },
                onDismiss = { showBumperStitcher = false },
            )
        }

        platformExportPayload?.let { (title, path) ->
            PlatformExportSheet(
                sourceAudioPath = path,
                baseTitle = title,
                onNotify = viewModel::notify,
                onDismiss = { platformExportPayload = null },
            )
        }

        if (showScriptQuality) {
            val activeRaw = if (qualityIsDialogue) dialogueState.script else singleState.text
            ScriptQualitySheet(
                rawScript = activeRaw,
                onApplyCleanedScript = { cleaned, note ->
                    viewModel.applyCleanedScript(cleaned, note, qualityIsDialogue)
                },
                onDismiss = { showScriptQuality = false },
            )
        }

        if (showThumbnailStudio) {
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
                onDismiss = { showThumbnailStudio = false },
            )
        }

        if (showCommunityPolls) {
            val activeSource = if (pollsIsDialogue) dialogueState.script else singleState.text
            CommunityPollSheet(
                isGenerating = pollState.isGenerating,
                polls = pollState.polls,
                usedModel = pollState.usedModel,
                errorMessage = pollState.errorMessage,
                onGenerate = { preferBn -> viewModel.generateCommunityPolls(activeSource, preferBn) },
                onNotify = viewModel::notify,
                onDismiss = { showCommunityPolls = false },
            )
        }

        if (showRetentionChecker) {
            val activeSource = if (retentionIsDialogue) dialogueState.script else singleState.text
            RetentionCheckerSheet(
                isAnalyzing = retentionState.isAnalyzing,
                report = retentionState.report,
                errorMessage = retentionState.errorMessage,
                onAnalyze = { preferBn -> viewModel.analyzeRetentionRisks(activeSource, preferBn) },
                onDismiss = { showRetentionChecker = false },
            )
        }

        if (showTempoAdjuster) {
            val curDur = if (tempoIsDialogue) {
                dialogueState.lastResult?.durationMs ?: 0L
            } else {
                singleState.lastResult?.durationMs ?: 0L
            }
            TempoAdjusterSheet(
                currentDurationMs = curDur,
                isProcessing = isAdjustingTempo,
                onApplyTempo = { speed ->
                    viewModel.applyTempoToMaster(speed, tempoIsDialogue)
                    showTempoAdjuster = false
                },
                onDismiss = { showTempoAdjuster = false },
            )
        }

        if (showStereoPan) {
            val activeScript = if (stereoIsDialogue) dialogueState.script else singleState.text
            val hasMaster = if (stereoIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
            StereoPanSheet(
                script = activeScript,
                hasMasterAudio = hasMaster,
                isRendering = isRenderingStereo,
                lastStereoPath = lastStereoPath,
                onRenderStereo = { pans, width, autoPlay ->
                    viewModel.renderStereoStage(pans, width, stereoIsDialogue, autoPlay)
                },
                onShareStereo = { path ->
                    ShareUtils.shareAudioFile(context, path, "3D Stereo Master", mimeType = "audio/wav")
                },
                onDismiss = { showStereoPan = false },
            )
        }

        if (showPlosiveDeBreath) {
            val hasMaster = if (plosiveIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
            PlosiveDeBreathSheet(
                hasMasterAudio = hasMaster,
                isProcessing = isCleaningPlosives,
                lastStats = lastPlosiveStats,
                onApply = { hpf, ratio, deBreath, db ->
                    viewModel.applyPlosiveDeBreath(hpf, ratio, deBreath, db, plosiveIsDialogue)
                },
                onDismiss = { showPlosiveDeBreath = false },
            )
        }

        if (showScriptDiff) {
            val curText = if (diffIsDialogue) dialogueState.script else singleState.text
            val baseText = if (diffIsDialogue) dialogueBaselineScript else singleBaselineScript
            ScriptDiffSheet(
                currentScript = curText,
                baselineScript = baseText,
                onPinBaseline = { text -> viewModel.pinScriptBaseline(text, diffIsDialogue) },
                onRevertToBaseline = { baseline -> viewModel.revertScriptToBaseline(baseline, diffIsDialogue) },
                onDismiss = { showScriptDiff = false },
            )
        }

        if (showReleaseChecklist) {
            val defTitle = if (selectedTab == StudioTab.DIALOGUE) {
                dialogueState.script.lineSequence().firstOrNull()?.substringAfter(":")?.trim().orEmpty()
            } else {
                singleState.text.lineSequence().firstOrNull()?.trim().orEmpty()
            }.ifBlank { "New Episode" }
            ReleaseChecklistSheet(
                plans = releasePlans,
                defaultTitle = defTitle,
                onCreatePlan = viewModel::createReleasePlan,
                onToggleStep = viewModel::toggleReleaseStep,
                onDeletePlan = viewModel::deleteReleasePlan,
                onDismiss = { showReleaseChecklist = false },
            )
        }

        if (showSfxCuePlanner) {
            val activeSource = if (cuePlannerIsDialogue) dialogueState.script else singleState.text
            SfxCuePlannerSheet(
                scriptText = activeSource,
                isPlanning = sfxCueState.isPlanning,
                report = sfxCueState.report,
                errorMessage = sfxCueState.errorMessage,
                onPlanCues = { preferBn -> viewModel.planSfxMusicCues(activeSource, preferBn) },
                onInsertTag = { tag -> viewModel.insertTagIntoActiveScript(tag, cuePlannerIsDialogue) },
                onNotify = viewModel::notify,
                onDismiss = { showSfxCuePlanner = false },
            )
        }

        if (showSponsorWriter) {
            SponsorWriterSheet(
                isGenerating = sponsorWriterState.isGenerating,
                result = sponsorWriterState.result,
                errorMessage = sponsorWriterState.errorMessage,
                onGenerate = { brand, pitch, dur, tone, preferBn ->
                    viewModel.generateSponsorAdRead(brand, pitch, dur, tone, preferBn)
                },
                onSendToMidRoll = { copy ->
                    pendingMidRollText = copy
                    midRollIsDialogue = sponsorIsDialogue
                    showMidRollPromo = true
                },
                onNotify = viewModel::notify,
                onDismiss = { showSponsorWriter = false },
            )
        }

        if (showSubtitleEditor) {
            val res = if (subtitleIsDialogue) dialogueState.lastResult else singleState.lastResult
            val raw = if (subtitleIsDialogue) dialogueState.script else singleState.text
            SubtitleEditorSheet(
                title = if (subtitleIsDialogue) "Dialogue Episode" else "Studio Narration",
                initialCues = res?.cues.orEmpty(),
                fallbackScript = raw,
                durationMs = res?.durationMs ?: 0L,
                onApplyCues = { cues, srt -> viewModel.applyEditedSubtitles(cues, srt, subtitleIsDialogue) },
                onNotify = viewModel::notify,
                onDismiss = { showSubtitleEditor = false },
            )
        }

        if (showLoudnessAudit) {
            val res = if (loudnessIsDialogue) dialogueState.lastResult else singleState.lastResult
            val path = res?.audioPath.orEmpty()
            if (path.isNotBlank()) {
                LoudnessAuditSheet(
                    audioPath = path,
                    label = if (loudnessIsDialogue) "Dialogue Master WAV" else "Single Studio Master WAV",
                    onDismiss = { showLoudnessAudit = false },
                )
            } else {
                showLoudnessAudit = false
            }
        }

        if (showRoomTone) {
            val hasMaster = if (roomToneIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
            RoomToneSheet(
                hasMasterAudio = hasMaster,
                isProcessing = isApplyingRoomTone,
                onApplyRoomTone = { preset, levelDb, sat ->
                    viewModel.applyRoomToneToMaster(preset, levelDb, sat, roomToneIsDialogue)
                },
                onDismiss = { showRoomTone = false },
            )
        }

        if (showVoiceMemos) {
            VoiceMemoSheet(
                memos = voiceMemos,
                onSaveMemo = viewModel::saveVoiceMemo,
                onDeleteMemo = viewModel::deleteVoiceMemo,
                onPlayMemo = viewModel::playVoiceMemo,
                onTranscribeMemo = viewModel::transcribeVoiceMemo,
                onNotify = viewModel::notify,
                onDismiss = { showVoiceMemos = false },
            )
        }

        if (showPromoPostPack) {
            val activeSource = if (promoPackIsDialogue) dialogueState.script else singleState.text
            PromoPostPackSheet(
                scriptText = activeSource,
                isGenerating = promoPostState.isGenerating,
                pack = promoPostState.pack,
                errorMessage = promoPostState.errorMessage,
                onGenerate = { preferBn -> viewModel.generatePromoPostPack(activeSource, preferBn) },
                onNotify = viewModel::notify,
                onDismiss = { showPromoPostPack = false },
            )
        }

        if (showActorCueCard) {
            val activeSource = if (cueCardIsDialogue) dialogueState.script else singleState.text
            ActorCueCardSheet(
                scriptText = activeSource,
                onNotify = viewModel::notify,
                onDismiss = { showActorCueCard = false },
            )
        }

        if (showAbCompare) {
            val rawPath = if (abIsDialogue) dialogueRawSnapshotPath else singleRawSnapshotPath
            val masterPath = if (abIsDialogue) dialogueState.lastResult?.audioPath else singleState.lastResult?.audioPath
            AbCompareSheet(
                rawSnapshotFile = rawPath?.let { java.io.File(it) },
                masterAudioFile = masterPath?.let { java.io.File(it) },
                onRevertToRaw = {
                    viewModel.revertMasterToRawSnapshot(abIsDialogue)
                    showAbCompare = false
                },
                onDismiss = { showAbCompare = false },
            )
        }

        if (showAutoDucking) {
            val hasMaster = if (duckIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
            AutoDuckingSheet(
                hasMasterAudio = hasMaster,
                isProcessing = isApplyingDucking,
                onApplyDucking = { bed, uri, config ->
                    viewModel.applyAutoDuckingToMaster(bed, uri, config, duckIsDialogue)
                },
                onDismiss = { showAutoDucking = false },
            )
        }

        if (showBleepMask) {
            val res = if (bleepIsDialogue) dialogueState.lastResult else singleState.lastResult
            BleepMaskSheet(
                hasMasterAudio = res != null,
                totalDurationMs = res?.durationMs ?: 5000L,
                isProcessing = isApplyingBleepMasks,
                onApplyMasks = { segs, vol ->
                    viewModel.applyBleepMasksToMaster(segs, vol, bleepIsDialogue)
                },
                onDismiss = { showBleepMask = false },
            )
        }

        if (showReadTime) {
            val activeSource = if (readTimeIsDialogue) dialogueState.script else singleState.text
            ReadTimeSheet(
                scriptText = activeSource,
                onDismiss = { showReadTime = false },
            )
        }

        if (showWatermark) {
            val hasMaster = if (watermarkIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
            AudioWatermarkSheet(
                hasMasterAudio = hasMaster,
                isProcessing = isApplyingWatermark,
                onApplyWatermark = { config, uri ->
                    viewModel.applyWatermarkToMaster(config, uri, watermarkIsDialogue)
                },
                onDismiss = { showWatermark = false },
            )
        }

        if (showAudienceQuiz) {
            val activeSource = if (audienceIsDialogue) dialogueState.script else singleState.text
            val titleHint = if (audienceIsDialogue) "Dialogue Episode" else singleState.text.take(40)
            AudienceEngagementSheet(
                state = audienceEngagementState,
                hasScript = activeSource.isNotBlank(),
                onGenerate = { preferBn ->
                    viewModel.generateAudienceEngagementPack(activeSource, titleHint, preferBn)
                },
                onInsertCta = { cta ->
                    viewModel.appendCtaToScript(cta, audienceIsDialogue)
                },
                onDismiss = { showAudienceQuiz = false },
            )
        }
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
