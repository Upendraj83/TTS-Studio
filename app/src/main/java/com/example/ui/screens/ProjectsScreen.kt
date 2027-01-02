package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProjectEntity
import com.example.data.ProjectLineEntity
import com.example.data.ShareUtils
import com.example.data.StudioRepository
import com.example.engine.AudiogramAspectRatio
import com.example.engine.AudiogramCaptionPosition
import com.example.engine.AudiogramVisualMode
import com.example.engine.ClonedSpeakerModel
import com.example.engine.CustomSoundItem
import com.example.engine.DeviceVoiceInfo
import com.example.engine.DramaAmbienceBed
import com.example.engine.DramaSfxSting
import com.example.engine.LineEmotionConfig
import com.example.engine.LineMasteringStage
import com.example.engine.LoudnessTarget
import com.example.engine.MasteringPreset
import com.example.engine.PlaybackState
import com.example.engine.PronunciationRule
import com.example.engine.TextAnalyzer
import com.example.ui.CloudSyncPhase
import com.example.ui.CloudSyncState
import com.example.ui.ProjectEditorUiState
import com.example.ui.components.AiDirectorCard
import com.example.ui.components.AudioPlayerCard
import com.example.ui.components.CustomSoundLibrarySection
import com.example.ui.components.EmptyStudioPlaceholder
import com.example.ui.components.MasteringControlsCard
import com.example.ui.components.PublishingExportCard
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSlider
import com.example.ui.components.SubtitlePanel
import com.example.ui.components.TimelineMixerBlock
import com.example.ui.components.TimelineOverviewScrubber
import com.example.ui.components.TimelineSubtitleExportCard
import com.example.ui.components.VoicePickerSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.rounded.RecordVoiceOver
import com.example.ui.components.GlobalPronunciationSheet
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import java.util.Locale
import java.text.DateFormat
import java.util.Date

@Composable
fun ProjectsScreen(
    projects: List<ProjectEntity>,
    activeProject: ProjectEntity?,
    activeLines: List<ProjectLineEntity>,
    activeRules: List<PronunciationRule>,
    editorState: ProjectEditorUiState,
    cloudSyncState: CloudSyncState = CloudSyncState(),
    voices: List<DeviceVoiceInfo>,
    playback: PlaybackState,
    hasLastMusicTrack: Boolean,
    lastMusicTrackLabel: String?,
    onCreateProject: (String) -> Unit,
    onOpenProject: (String) -> Unit,
    onCloseProject: () -> Unit,
    onRenameProject: (String) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
    onImportScript: (String) -> Unit,
    onAddBlankLine: () -> Unit,
    onUpdateLine: (ProjectLineEntity) -> Unit,
    lineEmotions: Map<String, LineEmotionConfig> = emptyMap(),
    onUpdateLineEmotion: (ProjectLineEntity, LineEmotionConfig) -> Unit = { _, _ -> },
    lineMasteringStages: Map<String, LineMasteringStage> = emptyMap(),
    onUpdateLineMasteringStage: (ProjectLineEntity, LineMasteringStage) -> Unit = { _, _ -> },
    onPreviewLine: (ProjectLineEntity) -> Unit = {},
    onMoveLine: (ProjectLineEntity, Int) -> Unit,
    onDuplicateLine: (ProjectLineEntity) -> Unit,
    onDeleteLine: (ProjectLineEntity) -> Unit,
    onUpdateSpeakerGain: (speaker: String, gainDb: Float) -> Unit,
    onAddRule: (word: String, spoken: String, locale: String) -> Unit,
    onDeleteRule: (String) -> Unit,
    globalPronunciationRules: List<PronunciationRule> = emptyList(),
    onAddGlobalRule: (word: String, spoken: String, locale: String) -> Unit = { _, _, _ -> },
    onDeleteGlobalRule: (String) -> Unit = {},
    onUpdateGlobalRule: (ruleId: String, word: String, spoken: String, locale: String) -> Unit = { _, _, _, _ -> },
    onImportGlobalRulesJson: (String) -> Unit = {},
    onAddStarterGlobalRules: () -> Unit = {},
    onAddBanglaPack: () -> Unit = {},
    onPickBgMusicUri: (Uri) -> Unit,
    onUseLastMusicTrack: () -> Unit,
    onClearBgMusic: () -> Unit,
    onUpdateBgMusicGain: (Float) -> Unit,
    onUpdateBgDuckDepth: (Float) -> Unit,
    onSelectAmbienceBed: (DramaAmbienceBed) -> Unit = {},
    onSelectOpeningSting: (DramaSfxSting) -> Unit = {},
    onUpdateLineSfxSting: (String, DramaSfxSting) -> Unit = { _, _ -> },
    onPreviewSfxSting: (DramaSfxSting) -> Unit = {},
    onPreviewAmbienceBed: (DramaAmbienceBed) -> Unit = {},
    onSelectVideoRatio: (AudiogramAspectRatio) -> Unit = {},
    onSelectVideoMode: (AudiogramVisualMode) -> Unit = {},
    onSelectCaptionPos: (AudiogramCaptionPosition) -> Unit = {},
    onVideoWatermarkChange: (String) -> Unit = {},
    onPickVideoCoverUri: (Uri) -> Unit = {},
    onClearVideoCover: () -> Unit = {},
    onSelectMasteringPreset: (MasteringPreset) -> Unit,
    onSelectLoudnessTarget: (LoudnessTarget) -> Unit,
    onSyncFromCloud: () -> Unit,
    onExportBackupJson: () -> Unit,
    onImportBackupUri: (Uri) -> Unit,
    onRenderAndMix: () -> Unit,
    onUndoTimeline: () -> Unit = {},
    onRedoTimeline: () -> Unit = {},
    onToggleAbMix: (Boolean) -> Unit = {},
    onAutoDirectTimeline: () -> Unit = {},
    onGenerateShowNotes: () -> Unit = {},
    onExportAudiogram: () -> Unit = {},
    onExportZipBundle: () -> Unit = {},
    onSaveMasterM4aUri: (Uri) -> Unit = {},
    onAuditionVoice: (String) -> Unit,
    onShareM4a: (String, String) -> Unit,
    onTogglePlay: (String) -> Unit,
    onSeek: (Float, String) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLoop: () -> Unit,
    onNotify: (String) -> Unit,
    clonedModels: List<ClonedSpeakerModel> = emptyList(),
    lineCloneModels: Map<String, String> = emptyMap(),
    onUpdateLineCloneModel: (ProjectLineEntity, String?) -> Unit = { _, _ -> },
    customSounds: List<CustomSoundItem> = emptyList(),
    onImportCustomSound: (Uri, Boolean) -> Unit = { _, _ -> },
    onSelectCustomAmbience: (CustomSoundItem?) -> Unit = {},
    onPreviewCustomSound: (CustomSoundItem) -> Unit = {},
    onDeleteCustomSound: (String) -> Unit = {},
    onLoadSampleProject: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (activeProject != null) {
        BackHandler { onCloseProject() }
        ProjectEditorView(
            project = activeProject,
            lines = activeLines,
            rules = activeRules,
            editorState = editorState,
            cloudSyncState = cloudSyncState,
            voices = voices,
            playback = playback,
            hasLastMusicTrack = hasLastMusicTrack,
            lastMusicTrackLabel = lastMusicTrackLabel,
            onBack = onCloseProject,
            onRename = onRenameProject,
            onImportScript = onImportScript,
            onAddBlankLine = onAddBlankLine,
            onUpdateLine = onUpdateLine,
            lineEmotions = lineEmotions,
            onUpdateLineEmotion = onUpdateLineEmotion,
            lineMasteringStages = lineMasteringStages,
            onUpdateLineMasteringStage = onUpdateLineMasteringStage,
            onPreviewLine = onPreviewLine,
            onMoveLine = onMoveLine,
            onDuplicateLine = onDuplicateLine,
            onDeleteLine = onDeleteLine,
            onUpdateSpeakerGain = onUpdateSpeakerGain,
            onAddRule = onAddRule,
            onDeleteRule = onDeleteRule,
            globalPronunciationRules = globalPronunciationRules,
            onAddGlobalRule = onAddGlobalRule,
            onDeleteGlobalRule = onDeleteGlobalRule,
            onUpdateGlobalRule = onUpdateGlobalRule,
            onImportGlobalRulesJson = onImportGlobalRulesJson,
            onAddStarterGlobalRules = onAddStarterGlobalRules,
            onAddBanglaPack = onAddBanglaPack,
            onPickBgMusicUri = onPickBgMusicUri,
            onUseLastMusicTrack = onUseLastMusicTrack,
            onClearBgMusic = onClearBgMusic,
            onUpdateBgMusicGain = onUpdateBgMusicGain,
            onUpdateBgDuckDepth = onUpdateBgDuckDepth,
            onSelectAmbienceBed = onSelectAmbienceBed,
            onSelectOpeningSting = onSelectOpeningSting,
            onUpdateLineSfxSting = onUpdateLineSfxSting,
            onPreviewSfxSting = onPreviewSfxSting,
            onPreviewAmbienceBed = onPreviewAmbienceBed,
            onSelectVideoRatio = onSelectVideoRatio,
            onSelectVideoMode = onSelectVideoMode,
            onSelectCaptionPos = onSelectCaptionPos,
            onVideoWatermarkChange = onVideoWatermarkChange,
            onPickVideoCoverUri = onPickVideoCoverUri,
            onClearVideoCover = onClearVideoCover,
            onSelectMasteringPreset = onSelectMasteringPreset,
            onSelectLoudnessTarget = onSelectLoudnessTarget,
            onRenderAndMix = onRenderAndMix,
            onUndoTimeline = onUndoTimeline,
            onRedoTimeline = onRedoTimeline,
            onToggleAbMix = onToggleAbMix,
            onAutoDirectTimeline = onAutoDirectTimeline,
            onGenerateShowNotes = onGenerateShowNotes,
            onExportAudiogram = onExportAudiogram,
            onExportZipBundle = onExportZipBundle,
            onSaveMasterM4aUri = onSaveMasterM4aUri,
            onAuditionVoice = onAuditionVoice,
            onShareM4a = onShareM4a,
            onTogglePlay = onTogglePlay,
            onSeek = onSeek,
            onCycleSpeed = onCycleSpeed,
            onToggleLoop = onToggleLoop,
            onNotify = onNotify,
            clonedModels = clonedModels,
            lineCloneModels = lineCloneModels,
            onUpdateLineCloneModel = onUpdateLineCloneModel,
            customSounds = customSounds,
            onImportCustomSound = onImportCustomSound,
            onSelectCustomAmbience = onSelectCustomAmbience,
            onPreviewCustomSound = onPreviewCustomSound,
            onDeleteCustomSound = onDeleteCustomSound,
            modifier = modifier,
        )
    } else {
        ProjectsListView(
            projects = projects,
            cloudSyncState = cloudSyncState,
            onCreateProject = onCreateProject,
            onOpenProject = onOpenProject,
            onDeleteProject = onDeleteProject,
            onSyncFromCloud = onSyncFromCloud,
            onExportBackupJson = onExportBackupJson,
            onImportBackupUri = onImportBackupUri,
            onLoadSampleProject = onLoadSampleProject,
            modifier = modifier,
        )
    }
}

@Composable
private fun ProjectsListView(
    projects: List<ProjectEntity>,
    cloudSyncState: CloudSyncState = CloudSyncState(),
    onCreateProject: (String) -> Unit,
    onOpenProject: (String) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit,
    onSyncFromCloud: () -> Unit,
    onExportBackupJson: () -> Unit,
    onImportBackupUri: (Uri) -> Unit,
    onLoadSampleProject: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportBackupUri(uri)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Project Studio",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Multi-line timelines, speaker gains & ducked music",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintAccent,
                            contentColor = Color(0xFF062118),
                        ),
                        modifier = Modifier.testTag("create_project_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }

                // Cloud Sync & JSON Backup Utility Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        onClick = onSyncFromCloud,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("sync_cloud_projects_button"),
                    ) {
                        Icon(
                            Icons.Rounded.CloudSync,
                            contentDescription = "Sync projects and presets from cloud",
                            tint = CyanAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cloud Sync", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onExportBackupJson,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("export_backup_button"),
                    ) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = "Export JSON backup",
                            tint = MintAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("import_backup_button"),
                    ) {
                        Icon(
                            Icons.Rounded.UploadFile,
                            contentDescription = "Import JSON backup",
                            tint = VioletAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }

                Text(
                    text = "Backup covers projects, presets, global dict, phrasebook & cloned models (v1 compatible).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                CloudSyncStatusBanner(
                    cloudSyncState = cloudSyncState,
                    onSyncClick = onSyncFromCloud,
                )
            }
        }

        if (projects.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    EmptyStudioPlaceholder(
                        title = "No saved projects yet",
                        subtitle = "Create a project to build multi-speaker timelines, set speaker gains, and mix master WAV tracks.",
                    )
                    Button(
                        onClick = onLoadSampleProject,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintAccent,
                            contentColor = MaterialTheme.colorScheme.background,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("projects_load_sample_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Load Sample Podcast Project")
                    }
                }
            }
        } else {
            items(projects, key = { it.id }) { project ->
                val dateLabel = remember(project.updatedAtMs) {
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                        .format(Date(project.updatedAtMs))
                }
                StudioCard(
                    modifier = Modifier
                        .clickable { onOpenProject(project.id) }
                        .testTag("project_card_${project.id}"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MintAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = MintAccent,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append("Updated $dateLabel")
                                    if (project.lastMixDurationMs > 0L) {
                                        append(" · ${TextAnalyzer.formatShortDuration(project.lastMixDurationMs)}")
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onDeleteProject(project) },
                            modifier = Modifier.testTag("delete_project_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete ${project.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("New Studio Project") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project name") },
                    placeholder = { Text("Podcast Episode 01") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_project_name_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateProject(name.ifBlank { "Untitled session" })
                        showCreateDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_project"),
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ProjectEditorView(
    project: ProjectEntity,
    lines: List<ProjectLineEntity>,
    rules: List<PronunciationRule>,
    editorState: ProjectEditorUiState,
    cloudSyncState: CloudSyncState = CloudSyncState(),
    voices: List<DeviceVoiceInfo>,
    playback: PlaybackState,
    hasLastMusicTrack: Boolean,
    lastMusicTrackLabel: String?,
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    onImportScript: (String) -> Unit,
    onAddBlankLine: () -> Unit,
    onUpdateLine: (ProjectLineEntity) -> Unit,
    lineEmotions: Map<String, LineEmotionConfig>,
    onUpdateLineEmotion: (ProjectLineEntity, LineEmotionConfig) -> Unit,
    lineMasteringStages: Map<String, LineMasteringStage>,
    onUpdateLineMasteringStage: (ProjectLineEntity, LineMasteringStage) -> Unit,
    onPreviewLine: (ProjectLineEntity) -> Unit,
    onMoveLine: (ProjectLineEntity, Int) -> Unit,
    onDuplicateLine: (ProjectLineEntity) -> Unit,
    onDeleteLine: (ProjectLineEntity) -> Unit,
    onUpdateSpeakerGain: (String, Float) -> Unit,
    onAddRule: (String, String, String) -> Unit,
    onDeleteRule: (String) -> Unit,
    globalPronunciationRules: List<PronunciationRule> = emptyList(),
    onAddGlobalRule: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteGlobalRule: (String) -> Unit = {},
    onUpdateGlobalRule: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onImportGlobalRulesJson: (String) -> Unit = {},
    onAddStarterGlobalRules: () -> Unit = {},
    onAddBanglaPack: () -> Unit = {},
    onPickBgMusicUri: (Uri) -> Unit,
    onUseLastMusicTrack: () -> Unit,
    onClearBgMusic: () -> Unit,
    onUpdateBgMusicGain: (Float) -> Unit,
    onUpdateBgDuckDepth: (Float) -> Unit,
    onSelectAmbienceBed: (DramaAmbienceBed) -> Unit = {},
    onSelectOpeningSting: (DramaSfxSting) -> Unit = {},
    onUpdateLineSfxSting: (String, DramaSfxSting) -> Unit = { _, _ -> },
    onPreviewSfxSting: (DramaSfxSting) -> Unit = {},
    onPreviewAmbienceBed: (DramaAmbienceBed) -> Unit = {},
    onSelectVideoRatio: (AudiogramAspectRatio) -> Unit = {},
    onSelectVideoMode: (AudiogramVisualMode) -> Unit = {},
    onSelectCaptionPos: (AudiogramCaptionPosition) -> Unit = {},
    onVideoWatermarkChange: (String) -> Unit = {},
    onPickVideoCoverUri: (Uri) -> Unit = {},
    onClearVideoCover: () -> Unit = {},
    onSelectMasteringPreset: (MasteringPreset) -> Unit,
    onSelectLoudnessTarget: (LoudnessTarget) -> Unit,
    onRenderAndMix: () -> Unit,
    onUndoTimeline: () -> Unit,
    onRedoTimeline: () -> Unit,
    onToggleAbMix: (Boolean) -> Unit,
    onAutoDirectTimeline: () -> Unit,
    onGenerateShowNotes: () -> Unit,
    onExportAudiogram: () -> Unit,
    onExportZipBundle: () -> Unit,
    onSaveMasterM4aUri: (Uri) -> Unit,
    onAuditionVoice: (String) -> Unit,
    onShareM4a: (String, String) -> Unit,
    onTogglePlay: (String) -> Unit,
    onSeek: (Float, String) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLoop: () -> Unit,
    onNotify: (String) -> Unit,
    clonedModels: List<ClonedSpeakerModel> = emptyList(),
    lineCloneModels: Map<String, String> = emptyMap(),
    onUpdateLineCloneModel: (ProjectLineEntity, String?) -> Unit = { _, _ -> },
    customSounds: List<CustomSoundItem> = emptyList(),
    onImportCustomSound: (Uri, Boolean) -> Unit = { _, _ -> },
    onSelectCustomAmbience: (CustomSoundItem?) -> Unit = {},
    onPreviewCustomSound: (CustomSoundItem) -> Unit = {},
    onDeleteCustomSound: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showRules by remember { mutableStateOf(false) }
    var showGlobalDict by remember { mutableStateOf(false) }
    var showMixer by remember { mutableStateOf(false) }
    var showBgMusic by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var ruleWord by remember { mutableStateOf("") }
    var ruleSpoken by remember { mutableStateOf("") }
    var ruleLocale by remember { mutableStateOf("") }
    var pickerLine by remember { mutableStateOf<ProjectLineEntity?>(null) }

    val bgAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onPickBgMusicUri(uri)
    }

    val speakers = remember(lines) { lines.map { it.speaker.trim() }.filter { it.isNotEmpty() }.distinct() }
    val speakerGains = remember(project.speakerGainsJson) {
        StudioRepository.parseSpeakerGains(project.speakerGainsJson)
    }
    var nameDraft by remember(project.id) { mutableStateOf(project.name) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header bar with Back, Rename & Live Cloud Sync Pill
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("project_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to projects")
                    }
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        singleLine = true,
                        label = { Text("Project name") },
                        trailingIcon = {
                            if (nameDraft != project.name && nameDraft.isNotBlank()) {
                                TextButton(onClick = { onRename(nameDraft) }) { Text("Save") }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CloudSyncStatusPill(cloudSyncState = cloudSyncState)
                }
            }
        }

        // Script Import
        item {
            StudioCard {
                Text("Import Script Lines", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    placeholder = { Text("Alice: Welcome to the show.\nBob: Glad to be here!") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("project_import_input"),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            if (importText.isNotBlank()) {
                                onImportScript(importText)
                                importText = ""
                            }
                        },
                        enabled = importText.isNotBlank(),
                        modifier = Modifier.testTag("project_import_button"),
                    ) {
                        Text("Add Script")
                    }
                    FilledTonalButton(
                        onClick = onAddBlankLine,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                        modifier = Modifier.testTag("project_add_blank_line"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Blank Line")
                    }
                }
            }
        }

        // Pronunciation Dictionary Accordion
        item {
            StudioCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showRules = !showRules }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Spellcheck, contentDescription = null, tint = CyanAccent)
                        Column {
                            Text(
                                text = "Pronunciation (Project: ${rules.size} · Global: ${globalPronunciationRules.size})",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                            )
                            val overrideCount = remember(rules, globalPronunciationRules) {
                                val gKeys = globalPronunciationRules.map {
                                    "${it.word.trim().lowercase(Locale.US)}|${it.locale.trim().lowercase(Locale.US)}"
                                }.toSet()
                                rules.count {
                                    "${it.word.trim().lowercase(Locale.US)}|${it.locale.trim().lowercase(Locale.US)}" in gKeys
                                }
                            }
                            if (overrideCount > 0) {
                                Text(
                                    text = "$overrideCount project override(s) active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberWarning,
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = if (showRules) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                    )
                }

                AnimatedVisibility(visible = showRules) {
                    val globalKeys = remember(globalPronunciationRules) {
                        globalPronunciationRules.map {
                            "${it.word.trim().lowercase(Locale.US)}|${it.locale.trim().lowercase(Locale.US)}"
                        }.toSet()
                    }
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showGlobalDict = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("project_edit_global_dict_button"),
                        ) {
                            Icon(
                                Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Edit Global Dict (${globalPronunciationRules.size})",
                                color = CyanAccent,
                            )
                        }
                        rules.forEach { rule ->
                            val isOverride = "${rule.word.trim().lowercase(Locale.US)}|${rule.locale.trim().lowercase(Locale.US)}" in globalKeys
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    1.dp,
                                    if (isOverride) AmberWarning.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${rule.word} → ${rule.spoken}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MintAccent,
                                        )
                                        if (isOverride) {
                                            Text(
                                                text = "Overrides global",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberWarning,
                                            )
                                        }
                                    }
                                    if (rule.locale.isNotBlank()) {
                                        Text(
                                            text = rule.locale,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(end = 4.dp),
                                        )
                                    }
                                    IconButton(onClick = { onDeleteRule(rule.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete rule",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = ruleWord,
                                onValueChange = { ruleWord = it },
                                label = { Text("Word") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = ruleSpoken,
                                onValueChange = { ruleSpoken = it },
                                label = { Text("Spoken") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = ruleLocale,
                                onValueChange = { ruleLocale = it },
                                label = { Text("Locale (optional)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    onAddRule(ruleWord, ruleSpoken, ruleLocale)
                                    ruleWord = ""
                                    ruleSpoken = ""
                                    ruleLocale = ""
                                },
                                enabled = ruleWord.isNotBlank() && ruleSpoken.isNotBlank(),
                            ) {
                                Text("Add")
                            }
                        }
                    }
                }
            }
        }

        // Speaker Gain Mixer Accordion
        if (speakers.isNotEmpty()) {
            item {
                StudioCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showMixer = !showMixer }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = VioletAccent)
                            Text("Speaker Gains (${speakers.size})", style = MaterialTheme.typography.titleSmall)
                        }
                        Icon(
                            imageVector = if (showMixer) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                        )
                    }

                    AnimatedVisibility(visible = showMixer) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            speakers.forEach { speaker ->
                                val gain = speakerGains[speaker] ?: 0f
                                StudioSlider(
                                    label = speaker,
                                    valueText = TextAnalyzer.formatSignedDb(gain),
                                    value = gain,
                                    valueRange = -24f..12f,
                                    onValueChange = { onUpdateSpeakerGain(speaker, it) },
                                    accentColor = VioletAccent,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Background Music & Auto-Ducking Accordion
        item {
            StudioCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showBgMusic = !showBgMusic }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MintAccent)
                        Column {
                            Text("Background Music & Ducking", style = MaterialTheme.typography.titleSmall)
                            if (!editorState.bgMusicLabel.isNullOrBlank()) {
                                Text(
                                    text = "${editorState.bgMusicLabel} · ${TextAnalyzer.formatSignedDb(editorState.bgMusicGainDb)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = if (showBgMusic) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                    )
                }

                AnimatedVisibility(visible = showBgMusic) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Pick any audio file or reuse your latest Music Lab track. Music auto-ducks smoothly underneath active speech during mixing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = { bgAudioPicker.launch(arrayOf("audio/*")) },
                                modifier = Modifier.weight(1f).testTag("pick_bg_music_button"),
                            ) {
                                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Audio File", maxLines = 1)
                            }
                            if (hasLastMusicTrack) {
                                FilledTonalButton(
                                    onClick = onUseLastMusicTrack,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = VioletAccent.copy(alpha = 0.16f),
                                        contentColor = VioletAccent,
                                    ),
                                    modifier = Modifier.weight(1f).testTag("use_music_lab_track_button"),
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = lastMusicTrackLabel?.take(14) ?: "Music Lab",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        if (!editorState.bgMusicLabel.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MintAccent.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, MintAccent.copy(alpha = 0.35f)),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = MintAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = editorState.bgMusicLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MintAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = onClearBgMusic,
                                        modifier = Modifier.testTag("clear_bg_music_button"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove background music",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        StudioSlider(
                            label = "Music Level",
                            valueText = TextAnalyzer.formatSignedDb(editorState.bgMusicGainDb),
                            value = editorState.bgMusicGainDb,
                            valueRange = -30f..0f,
                            onValueChange = onUpdateBgMusicGain,
                            accentColor = MintAccent,
                        )
                        StudioSlider(
                            label = "Auto-Duck Depth",
                            valueText = TextAnalyzer.formatSignedDb(editorState.bgDuckDepthDb),
                            value = editorState.bgDuckDepthDb,
                            valueRange = -24f..0f,
                            onValueChange = onUpdateBgDuckDepth,
                            accentColor = CyanAccent,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Scene Ambient Beds (প্রকৃতি, বাড়ি, রাস্তা, স্কুল)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (editorState.ambienceBed != DramaAmbienceBed.NONE) {
                                TextButton(
                                    onClick = { onPreviewAmbienceBed(editorState.ambienceBed) },
                                    modifier = Modifier.testTag("projects_preview_ambience_button"),
                                ) {
                                    Text("Preview", style = MaterialTheme.typography.labelSmall, color = MintAccent)
                                }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DramaAmbienceBed.entries) { bed ->
                                FilterChip(
                                    selected = editorState.ambienceBed == bed,
                                    onClick = { onSelectAmbienceBed(bed) },
                                    label = { Text(bed.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VioletAccent.copy(alpha = 0.20f),
                                        selectedLabelColor = VioletAccent,
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("drama_bed_${bed.id}"),
                                )
                            }
                        }

                        Text(
                            text = "Opening Drama SFX Sting (tap to set & preview)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DramaSfxSting.entries) { sting ->
                                FilterChip(
                                    selected = editorState.openingSting == sting,
                                    onClick = {
                                        onSelectOpeningSting(sting)
                                        if (sting != DramaSfxSting.NONE) onPreviewSfxSting(sting)
                                    },
                                    label = { Text(sting.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CoralError.copy(alpha = 0.18f),
                                        selectedLabelColor = CoralError,
                                    ),
                                    modifier = Modifier.testTag("drama_sting_${sting.id}"),
                                )
                            }
                        }

                        CustomSoundLibrarySection(
                            items = customSounds,
                            selectedAmbienceId = editorState.customAmbienceId,
                            selectedSfxId = null,
                            onImportSound = onImportCustomSound,
                            onSelectAmbience = onSelectCustomAmbience,
                            onSelectSfx = { item ->
                                if (item != null) onPreviewCustomSound(item)
                            },
                            onPreviewSound = onPreviewCustomSound,
                            onDeleteSound = onDeleteCustomSound,
                        )
                    }
                }
            }
        }

        // Interactive Visual Timeline Scrubber + Undo/Redo + A/B Mix Toggle
        if (lines.isNotEmpty()) {
            item {
                val activeMixPath = if (editorState.abModeRaw && !editorState.rawMixPath.isNullOrBlank()) {
                    editorState.rawMixPath
                } else {
                    editorState.activeMixResult?.audioPath
                }
                TimelineOverviewScrubber(
                    lines = lines,
                    lineEmotions = lineEmotions,
                    activeMixPath = activeMixPath,
                    hasRawMix = !editorState.rawMixPath.isNullOrBlank(),
                    abModeRaw = editorState.abModeRaw,
                    canUndo = editorState.canUndo,
                    canRedo = editorState.canRedo,
                    playback = playback,
                    onUndo = onUndoTimeline,
                    onRedo = onRedoTimeline,
                    onToggleAbMix = onToggleAbMix,
                    onSeekToFraction = { frac ->
                        if (activeMixPath != null) onSeek(frac, activeMixPath)
                    },
                    onJumpToLine = { line ->
                        if (!line.renderedTakePath.isNullOrBlank()) {
                            onTogglePlay(line.renderedTakePath)
                        } else {
                            onPreviewLine(line)
                        }
                    },
                    onUpdatePauseGap = { line, gapMs ->
                        onUpdateLine(line.copy(pauseAfterMs = gapMs))
                    },
                )
            }

            item {
                AiDirectorCard(
                    projectName = project.name,
                    hasLines = lines.any { it.text.isNotBlank() },
                    isDirecting = editorState.isDirecting,
                    lastDirectionSummary = editorState.lastDirectionSummary,
                    isGeneratingNotes = editorState.isGeneratingNotes,
                    showNotes = editorState.showNotes,
                    onAutoDirect = onAutoDirectTimeline,
                    onGenerateShowNotes = onGenerateShowNotes,
                    onNotify = onNotify,
                )
            }

            item {
                TimelineSubtitleExportCard(
                    projectName = project.name,
                    lines = lines,
                    lineEmotions = lineEmotions,
                    onNotify = onNotify,
                )
            }

            item {
                PublishingExportCard(
                    projectName = project.name,
                    masterWavPath = editorState.activeMixResult?.audioPath ?: project.lastMixPath,
                    isExportingVideo = editorState.isExportingVideo,
                    videoProgress = editorState.videoProgress,
                    lastAudiogramPath = editorState.lastAudiogramPath,
                    isExportingBundle = editorState.isExportingBundle,
                    lastBundlePath = editorState.lastBundlePath,
                    audiogramConfig = editorState.audiogramConfig,
                    audiogramCoverLabel = editorState.audiogramCoverLabel,
                    onSelectAspectRatio = onSelectVideoRatio,
                    onSelectVisualMode = onSelectVideoMode,
                    onSelectCaptionPosition = onSelectCaptionPos,
                    onWatermarkChange = onVideoWatermarkChange,
                    onPickCoverUri = onPickVideoCoverUri,
                    onClearCover = onClearVideoCover,
                    onExportAudiogram = onExportAudiogram,
                    onExportBundle = onExportZipBundle,
                    onSaveMasterM4aToUri = onSaveMasterM4aUri,
                    onNotify = onNotify,
                )
            }
        }

        // Mastering FX & Loudness Normalization
        item {
            MasteringControlsCard(
                selectedPreset = editorState.masteringPreset,
                selectedLoudness = editorState.loudnessTarget,
                onSelectPreset = onSelectMasteringPreset,
                onSelectLoudness = onSelectLoudnessTarget,
            )
        }

        // Render & Mix Master Button
        item {
            Button(
                onClick = onRenderAndMix,
                enabled = !editorState.isRendering && lines.any { it.text.isNotBlank() },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintAccent,
                    contentColor = Color(0xFF062118),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("project_render_mix_button"),
            ) {
                if (editorState.isRendering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF062118),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = editorState.statusText.ifBlank { "Mixing…" },
                        style = MaterialTheme.typography.titleSmall,
                    )
                } else {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Render Takes & Mix Master WAV",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Active Mix Player + Subtitles
        editorState.activeMixResult?.let { mix ->
            item {
                AudioPlayerCard(
                    title = "${project.name} · Master Mix",
                    subtitle = "${mix.voiceLabel} · ${mix.wordCount} words",
                    audioPath = mix.audioPath,
                    durationMs = mix.durationMs,
                    peaks = mix.waveformPeaks,
                    mixStats = mix.mixStats,
                    playback = playback,
                    onTogglePlay = onTogglePlay,
                    onSeek = onSeek,
                    onShareWav = {
                        ShareUtils.shareAudioFile(context, mix.audioPath, "${project.name} Master")
                    },
                    onShareM4a = { onShareM4a(mix.audioPath, "${project.name} Master") },
                    onCycleSpeed = onCycleSpeed,
                    onToggleLoop = onToggleLoop,
                    showLiveAnalyzer = false,
                )
            }
            item {
                val activePos = if (playback.activePath == mix.audioPath) playback.positionMs else null
                SubtitlePanel(
                    cues = mix.cues,
                    srtContent = mix.srtContent,
                    vttContent = mix.vttContent,
                    activePositionMs = activePos,
                    onExportSrt = { ShareUtils.shareSubtitleFile(context, mix.srtContent, "${mix.id}.srt") },
                    onExportVtt = { ShareUtils.shareSubtitleFile(context, mix.vttContent, "${mix.id}.vtt") },
                    onNotify = onNotify,
                )
            }
        }

        // Individual Timeline Mixer Blocks
        items(lines, key = { it.id }) { line ->
            val lineIndex = lines.indexOf(line)
            val voiceLabel = voices.firstOrNull { it.id == line.voiceId }?.displayName ?: line.voiceId
            val emotionConfig = lineEmotions[line.id] ?: LineEmotionConfig()
            val masteringStage = lineMasteringStages[line.id] ?: LineMasteringStage()

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TimelineMixerBlock(
                    line = line,
                    lineIndex = lineIndex,
                    totalLines = lines.size,
                    voiceLabel = voiceLabel,
                    emotionConfig = emotionConfig,
                    masteringStage = masteringStage,
                    sfxSting = editorState.lineSfxStings[line.id] ?: DramaSfxSting.NONE,
                    isPreviewing = editorState.previewingLineId == line.id,
                    onUpdateLine = onUpdateLine,
                    onUpdateEmotion = { onUpdateLineEmotion(line, it) },
                    onUpdateMasteringStage = { onUpdateLineMasteringStage(line, it) },
                    onUpdateSfxSting = { onUpdateLineSfxSting(line.id, it) },
                    onPreviewSfxSting = onPreviewSfxSting,
                    onPreviewLine = { onPreviewLine(line) },
                    onTogglePlayTake = onTogglePlay,
                    onPickVoice = { pickerLine = line },
                    onMoveLine = { delta -> onMoveLine(line, delta) },
                    onDuplicateLine = { onDuplicateLine(line) },
                    onDeleteLine = { onDeleteLine(line) },
                )
                if (clonedModels.isNotEmpty()) {
                    val boundCloneId = lineCloneModels[line.id]
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = boundCloneId == null,
                                onClick = { onUpdateLineCloneModel(line, null) },
                                label = { Text("No Clone", maxLines = 1) },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                        items(clonedModels, key = { "${line.id}_${it.id}" }) { model ->
                            val selected = boundCloneId == model.id
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateLineCloneModel(line, if (selected) null else model.id)
                                },
                                label = { Text("Clone: ${model.name}", maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MintAccent.copy(alpha = 0.18f),
                                    selectedLabelColor = MintAccent,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("project_line_clone_${line.id}_${model.id}"),
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showGlobalDict) {
        GlobalPronunciationSheet(
            rules = globalPronunciationRules,
            onAddRule = onAddGlobalRule,
            onDeleteRule = onDeleteGlobalRule,
            onAddStarterPresets = onAddStarterGlobalRules,
            onAddBanglaPack = onAddBanglaPack,
            onUpdateRule = onUpdateGlobalRule,
            onImportRulesJson = onImportGlobalRulesJson,
            onDismiss = { showGlobalDict = false },
        )
    }

    pickerLine?.let { line ->
        VoicePickerSheet(
            voices = voices,
            selectedVoiceId = line.voiceId,
            onSelect = { onUpdateLine(line.copy(voiceId = it.id)) },
            onAudition = { onAuditionVoice(it.id) },
            onDismiss = { pickerLine = null },
        )
    }
}

@Composable
private fun CloudSyncStatusBanner(
    cloudSyncState: CloudSyncState,
    onSyncClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor = when (cloudSyncState.phase) {
        CloudSyncPhase.SYNCED -> MintAccent
        CloudSyncPhase.SYNCING -> CyanAccent
        CloudSyncPhase.ERROR -> CoralError
        CloudSyncPhase.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val formattedTime = remember(cloudSyncState.lastSyncedAtMs) {
        if (cloudSyncState.lastSyncedAtMs > 0L) {
            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(cloudSyncState.lastSyncedAtMs))
        } else {
            ""
        }
    }
    val statusText = when (cloudSyncState.phase) {
        CloudSyncPhase.SYNCING -> "Syncing projects & presets…"
        CloudSyncPhase.ERROR -> cloudSyncState.errorMessage?.takeIf { it.isNotBlank() }
            ?: "Sync paused · tap Sync to retry"
        CloudSyncPhase.SYNCED -> buildString {
            append("Live sync · ${cloudSyncState.cloudProjectCount} proj · ${cloudSyncState.cloudPresetCount} presets · ${cloudSyncState.cloudEmbeddingCount} emb")
            if (formattedTime.isNotBlank()) {
                append(" · $formattedTime")
            }
        }
        CloudSyncPhase.IDLE -> "Cloud sync ready · tap Sync to reconcile"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cloud_sync_status_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (cloudSyncState.phase == CloudSyncPhase.SYNCING) {
                CircularProgressIndicator(
                    color = CyanAccent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(12.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = if (cloudSyncState.phase == CloudSyncPhase.ERROR) CoralError
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onSyncClick,
                enabled = cloudSyncState.phase != CloudSyncPhase.SYNCING,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cloud_sync_banner_button"),
            ) {
                Text(
                    text = "Sync",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (cloudSyncState.phase == CloudSyncPhase.SYNCING) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        CyanAccent
                    },
                )
            }
        }
    }
}

@Composable
private fun CloudSyncStatusPill(
    cloudSyncState: CloudSyncState,
    modifier: Modifier = Modifier,
) {
    val accentColor = when (cloudSyncState.phase) {
        CloudSyncPhase.SYNCED -> MintAccent
        CloudSyncPhase.SYNCING -> CyanAccent
        CloudSyncPhase.ERROR -> CoralError
        CloudSyncPhase.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val formattedTime = remember(cloudSyncState.lastSyncedAtMs) {
        if (cloudSyncState.lastSyncedAtMs > 0L) {
            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(cloudSyncState.lastSyncedAtMs))
        } else {
            ""
        }
    }
    val label = when (cloudSyncState.phase) {
        CloudSyncPhase.SYNCING -> "Syncing…"
        CloudSyncPhase.ERROR -> "Sync error"
        CloudSyncPhase.SYNCED -> if (formattedTime.isNotBlank()) "Synced $formattedTime" else "Synced"
        CloudSyncPhase.IDLE -> "Cloud ready"
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accentColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = modifier.testTag("project_editor_sync_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (cloudSyncState.phase == CloudSyncPhase.SYNCING) {
                CircularProgressIndicator(
                    color = CyanAccent,
                    strokeWidth = 1.5.dp,
                    modifier = Modifier.size(10.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                maxLines = 1,
            )
        }
    }
}

