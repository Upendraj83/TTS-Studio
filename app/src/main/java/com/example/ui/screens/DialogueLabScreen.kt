package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Difference
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.AssignmentInd
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import android.net.Uri
import androidx.compose.foundation.clickable
import com.example.engine.BdStoryVibe
import com.example.engine.BengaliDialect
import com.example.engine.ClonedSpeakerModel
import com.example.engine.CustomCharacter
import com.example.engine.CustomSeriesTemplate
import com.example.engine.CustomSoundItem
import com.example.engine.DeviceVoiceInfo
import com.example.engine.DialogueCastPreset
import com.example.engine.DialogueLine
import com.example.engine.DialogueTemplates
import com.example.engine.DramaAmbienceBed
import com.example.engine.DramaSfxSting
import com.example.engine.LineEmotionConfig
import com.example.engine.LoudnessTarget
import com.example.engine.MasteringPreset
import com.example.engine.NeuralVoiceProfile
import androidx.compose.material.icons.rounded.RecordVoiceOver
import com.example.engine.PlaybackState
import com.example.engine.ProMasteringChainPreset
import com.example.engine.PronunciationRule
import com.example.engine.TextAnalyzer
import com.example.engine.VoiceDirectoryCatalog
import com.example.engine.VoicePreset
import com.example.ui.DialogueLabUiState
import com.example.ui.components.AiScriptAssistantSheet
import com.example.ui.components.AlternatingTurnComposer
import com.example.ui.components.AudioPlayerCard
import com.example.ui.components.BdStoryWizardSheet
import com.example.ui.components.CastPresetPickerSheet
import com.example.ui.components.CustomSoundLibrarySection
import com.example.ui.components.DialectConverterSheet
import com.example.ui.components.DialogueCastCard
import com.example.ui.components.DialogueSpeakerPalette
import com.example.ui.components.DialogueTurnBubble
import com.example.ui.components.GlobalPronunciationSheet
import com.example.ui.components.MasteringControlsCard
import com.example.ui.components.SoundboardSheet
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSlider
import com.example.ui.components.SubtitlePanel
import com.example.ui.components.VoicePickerSheet
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import java.util.Locale
import java.util.UUID

/**
 * Multi-speaker Dialogue Lab combining a visual alternating-turn conversation builder,
 * tabbed custom neural voice preset casting, starter conversation templates, and raw
 * two-way synced script editing.
 */
@Composable
fun DialogueLabScreen(
    state: DialogueLabUiState,
    voices: List<DeviceVoiceInfo>,
    presets: List<VoicePreset> = emptyList(),
    defaultVoiceId: String,
    playback: PlaybackState,
    onScriptChange: (String) -> Unit,
    onUpdateTurns: (List<DialogueLine>) -> Unit = {},
    onLoadTemplate: (String) -> Unit = {},
    onAssignSpeakerPreset: (speaker: String, preset: DialogueCastPreset) -> Unit = { _, _ -> },
    onAddSpeaker: (name: String, preset: DialogueCastPreset) -> Unit = { _, _ -> },
    onAuditionNeuralProfile: (NeuralVoiceProfile) -> Unit = {},
    onAuditionCastPreset: (DialogueCastPreset) -> Unit = {},
    onAuditionVoice: (String) -> Unit,
    onPreviewTurn: (Int, DialogueLine) -> Unit = { _, _ -> },
    onSynthesizeDialogue: () -> Unit,
    onSelectMasteringPreset: (MasteringPreset) -> Unit,
    onSelectLoudnessTarget: (LoudnessTarget) -> Unit,
    onAiGenerateDialogue: (topic: String, tone: String, language: String, speakerCount: Int, onDone: () -> Unit) -> Unit,
    onAiRewriteDialogue: (instruction: String, onDone: () -> Unit) -> Unit,
    onAiTranslateDialogue: (language: String, onDone: () -> Unit) -> Unit,
    onSaveAsProject: () -> Unit,
    onShareM4a: (String, String) -> Unit,
    onTogglePlay: (String) -> Unit,
    onSeek: (Float, String) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLoop: () -> Unit,
    onNotify: (String) -> Unit,
    clonedModels: List<ClonedSpeakerModel> = emptyList(),
    onAssignSpeakerCloneModel: (speaker: String, modelId: String?) -> Unit = { _, _ -> },
    onSendToScenesMp4: () -> Unit = {},
    globalPronunciationRules: List<PronunciationRule> = emptyList(),
    onAddGlobalRule: (word: String, spoken: String, locale: String) -> Unit = { _, _, _ -> },
    onDeleteGlobalRule: (String) -> Unit = {},
    onUpdateGlobalRule: (ruleId: String, word: String, spoken: String, locale: String) -> Unit = { _, _, _, _ -> },
    onImportGlobalRulesJson: (String) -> Unit = {},
    onAddStarterGlobalRules: () -> Unit = {},
    onAddBanglaPack: () -> Unit = {},
    onSelectAmbienceBed: (DramaAmbienceBed) -> Unit = {},
    onSelectOpeningSting: (DramaSfxSting) -> Unit = {},
    onUpdateAmbienceGain: (Float) -> Unit = {},
    onPreviewAmbienceBed: (DramaAmbienceBed) -> Unit = {},
    onPreviewSfxSting: (DramaSfxSting) -> Unit = {},
    onAiGenerateBdStory: (BdStoryVibe, String, () -> Unit) -> Unit = { _, _, _ -> },
    customSounds: List<CustomSoundItem> = emptyList(),
    onImportCustomSound: (Uri, Boolean) -> Unit = { _, _ -> },
    onSelectCustomAmbience: (CustomSoundItem?) -> Unit = {},
    onSelectCustomSfx: (CustomSoundItem?) -> Unit = {},
    onPreviewCustomSound: (CustomSoundItem) -> Unit = {},
    onDeleteCustomSound: (String) -> Unit = {},
    customCharacters: List<CustomCharacter> = emptyList(),
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onAutoDirect: () -> Unit = {},
    onAiConvertDialect: (BengaliDialect, () -> Unit) -> Unit = { _, _ -> },
    mySeriesTemplates: List<CustomSeriesTemplate> = emptyList(),
    onSaveSeriesTemplate: (String) -> Unit = {},
    onLoadSeriesTemplate: (CustomSeriesTemplate) -> Unit = {},
    onDeleteSeriesTemplate: (String) -> Unit = {},
    onOpenPublishingKit: (title: String, sourceScript: String) -> Unit = { _, _ -> },
    onPolishPacing: () -> Unit = {},
    onConvertNumbers: () -> Unit = {},
    onOpenVoiceCompare: () -> Unit = {},
    onOpenTrailerBuilder: () -> Unit = {},
    onOpenScriptVault: () -> Unit = {},
    onOpenChapterSplitter: () -> Unit = {},
    onOpenScriptDoctor: () -> Unit = {},
    onOpenCastSheet: () -> Unit = {},
    onOpenStoryIdeas: () -> Unit = {},
    onOpenCueTimeline: () -> Unit = {},
    onOpenMicCheck: () -> Unit = {},
    onOpenContinuityMemory: () -> Unit = {},
    onOpenVoiceContrast: () -> Unit = {},
    onOpenCommentReply: () -> Unit = {},
    onOpenPronunciationTest: () -> Unit = {},
    onApplyFadeAndTail: () -> Unit = {},
    onOpenClipTrimmer: (title: String, audioPath: String, durationMs: Long) -> Unit = { _, _, _ -> },
    onCompactSilenceGaps: () -> Unit = {},
    onOpenPaceHeatmap: () -> Unit = {},
    onOpenTitleScorer: () -> Unit = {},
    onOpenMidRollPromo: () -> Unit = {},
    onOpenBumperStitcher: () -> Unit = {},
    onOpenPlatformExport: (title: String, audioPath: String) -> Unit = { _, _ -> },
    onOpenScriptQuality: () -> Unit = {},
    onOpenThumbnailStudio: () -> Unit = {},
    onOpenCommunityPolls: () -> Unit = {},
    onOpenRetentionChecker: () -> Unit = {},
    onOpenTempoAdjuster: () -> Unit = {},
    onOpenStereoPan: () -> Unit = {},
    onOpenPlosiveDeBreath: () -> Unit = {},
    onOpenScriptDiff: () -> Unit = {},
    onOpenReleaseChecklist: () -> Unit = {},
    onOpenSfxCuePlanner: () -> Unit = {},
    onOpenSponsorWriter: () -> Unit = {},
    onOpenSubtitleEditor: () -> Unit = {},
    onOpenLoudnessAudit: () -> Unit = {},
    onOpenRoomTone: () -> Unit = {},
    onOpenVoiceMemos: () -> Unit = {},
    onOpenPromoPostPack: () -> Unit = {},
    onOpenActorCueCard: () -> Unit = {},
    onOpenAbCompare: () -> Unit = {},
    onOpenAutoDucking: () -> Unit = {},
    onOpenBleepMask: () -> Unit = {},
    onOpenReadTime: () -> Unit = {},
    onOpenWatermark: () -> Unit = {},
    onOpenAudienceQuiz: () -> Unit = {},
    onOpenGraphicEq: () -> Unit = {},
    onOpenVoiceQuote: () -> Unit = {},
    onOpenBrandSnippets: () -> Unit = {},
    onOpenBeatSheet: () -> Unit = {},
    onOpenCreativeFx: () -> Unit = {},
    onOpenCharacterBible: () -> Unit = {},
    onOpenNoiseGate: () -> Unit = {},
    onOpenExciter: () -> Unit = {},
    onOpenTeaserCutter: () -> Unit = {},
    onOpenReadability: () -> Unit = {},
    onOpenEpisodeMetadata: () -> Unit = {},
    onOpenColdOpen: () -> Unit = {},
    onOpenBdCartoonAvatar: () -> Unit = {},
    onOpenCartoonSfx: () -> Unit = {},
    onOpenGestureCues: () -> Unit = {},
    onOpenBdPhraseVault: () -> Unit = {},
    onOpenCartoonConsistency: () -> Unit = {},
    onOpenTeleprompter: () -> Unit = {},
    onOpenVoiceHumanizer: () -> Unit = {},
    onOpenBdAmbience: () -> Unit = {},
    onOpenPresenterPersonas: () -> Unit = {},
    onOpenHumanProsody: () -> Unit = {},
    onOpenPhotorealHuman: () -> Unit = {},
    onOpenPodcastExport: (title: String, audioPath: String, durationMs: Long, cues: List<com.example.engine.SubtitleCue>) -> Unit = { _, _, _, _ -> },
    onApplyProMasteringChain: (ProMasteringChainPreset) -> Unit = {},
    onInsertSoundboardSting: (DramaSfxSting) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var editorMode by remember { mutableIntStateOf(0) } // 0 = Conversation Turns, 1 = Raw Script
    var pickerSpeaker by remember { mutableStateOf<String?>(null) }
    var turnVoicePickerIndex by remember { mutableStateOf<Int?>(null) }
    var showAddSpeakerDialog by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }
    var showDialectSheet by remember { mutableStateOf(false) }
    var showSoundboard by remember { mutableStateOf(false) }
    var showSaveSeriesDialog by remember { mutableStateOf(false) }
    var seriesNameDraft by remember { mutableStateOf("") }
    var showBdWizard by remember { mutableStateOf(false) }
    var showGlobalDict by remember { mutableStateOf(false) }
    var sceneCategory by remember { mutableStateOf("All") }

    val importScriptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val imported = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (imported.isNotBlank()) {
                onScriptChange(imported.trim())
                onNotify("Imported dialogue script")
            } else {
                onNotify("Selected file is empty.")
            }
        }.onFailure {
            onNotify("Could not read script file.")
        }
    }

    val parsedLines = remember(state.script, state.speakerVoices, defaultVoiceId) {
        TextAnalyzer.parseDialogueScript(
            scriptText = state.script,
            defaultVoiceId = defaultVoiceId,
            speakerVoiceMap = state.speakerVoices,
        )
    }

    val speakers = remember(parsedLines, state.extraSpeakers) {
        (parsedLines.map { it.speaker } + state.extraSpeakers)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .ifEmpty { listOf("Host", "Guest") }
    }

    // Track the next alternating speaker automatically based on the last spoken turn
    val autoNextSpeaker = remember(parsedLines, speakers) {
        val last = parsedLines.lastOrNull()?.speaker
        if (last == null || speakers.size < 2) {
            speakers.first()
        } else {
            val idx = speakers.indexOf(last)
            speakers[(idx + 1) % speakers.size]
        }
    }
    var selectedComposerSpeaker by remember { mutableStateOf(autoNextSpeaker) }
    LaunchedEffect(autoNextSpeaker, speakers) {
        selectedComposerSpeaker = autoNextSpeaker
    }

    val nextSpeakerColor = DialogueSpeakerPalette[
        speakers.indexOf(selectedComposerSpeaker).coerceAtLeast(0) % DialogueSpeakerPalette.size
    ]
    val nextSpeakerPresetLabel = state.speakerPresets[selectedComposerSpeaker]?.displayName
        ?: voices.firstOrNull { it.id == (state.speakerVoices[selectedComposerSpeaker] ?: defaultVoiceId) }?.displayName
        ?: "System Default"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header + Mode Switcher + Neural Starter Templates
        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = VioletAccent,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "Dialogue Lab",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Alternating turns between neural voice presets",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onUndo,
                            enabled = canUndo,
                            modifier = Modifier.testTag("dialogue_undo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo dialogue edit",
                                tint = if (canUndo) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = onRedo,
                            enabled = canRedo,
                            modifier = Modifier.testTag("dialogue_redo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Redo dialogue edit",
                                tint = if (canRedo) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        TextButton(
                            onClick = { showGlobalDict = true },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("dialogue_global_dict_button"),
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Rounded.RecordVoiceOver,
                                contentDescription = "Global pronunciation dictionary",
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Dict (${globalPronunciationRules.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanAccent,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = editorMode == 0,
                        onClick = { editorMode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {
                            Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Conversation (${parsedLines.size})") },
                        modifier = Modifier.testTag("dialogue_mode_conversation"),
                    )
                    SegmentedButton(
                        selected = editorMode == 1,
                        onClick = { editorMode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Raw Script") },
                        modifier = Modifier.testTag("dialogue_mode_script"),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DialogueTemplates.all, key = { it.id }) { tpl ->
                        AssistChip(
                            onClick = { onLoadTemplate(tpl.id) },
                            label = { Text(tpl.label, maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_template_${tpl.id}"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onAutoDirect,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Auto-Direct") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_auto_direct_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { showBdWizard = true },
                            label = { Text("BD Story Wizard") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MintAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_bd_wizard_chip"),
                        )
                    }
                    items(mySeriesTemplates, key = { "my_series_${it.id}" }) { series ->
                        AssistChip(
                            onClick = { onLoadSeriesTemplate(series) },
                            label = { Text(series.name, maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.BookmarkAdd,
                                    contentDescription = null,
                                    tint = MintAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Delete series ${series.name}",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onDeleteSeriesTemplate(series.id) },
                                )
                            },
                            modifier = Modifier.testTag("dialogue_my_series_${series.id}"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = {
                                seriesNameDraft = ""
                                showSaveSeriesDialog = true
                            },
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Save Series") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.BookmarkAdd,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_save_series_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { showDialectSheet = true },
                            enabled = parsedLines.isNotEmpty() && !state.isAiBusy,
                            label = { Text("Dialect") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = MintAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_dialect_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { showSoundboard = true },
                            label = { Text("Soundboard") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_soundboard_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onPolishPacing,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Polish") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_polish_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenScriptVault,
                            label = { Text("Vault") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.FolderSpecial,
                                    contentDescription = null,
                                    tint = MintAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_vault_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onConvertNumbers,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("১২→কথা") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Pin,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_convert_numbers_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenVoiceCompare,
                            label = { Text("A/B") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.CompareArrows,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_voice_compare_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenTrailerBuilder,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Trailer") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.MovieFilter,
                                    contentDescription = null,
                                    tint = VioletAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_trailer_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenChapterSplitter,
                            label = { Text("Split") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = VioletAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_splitter_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenScriptDoctor,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Doctor") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.MedicalServices,
                                    contentDescription = null,
                                    tint = MintAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_doctor_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenCastSheet,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Cast Card") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Badge,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_cast_card_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenStoryIdeas,
                            label = { Text("Ideas") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_story_ideas_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenCueTimeline,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Cue Line") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Timeline,
                                    contentDescription = null,
                                    tint = VioletAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_cue_timeline_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenMicCheck,
                            label = { Text("Mic Check") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = MintAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_mic_check_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenContinuityMemory,
                            label = { Text("Memory") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_continuity_memory_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenVoiceContrast,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Contrast") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_voice_contrast_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenCommentReply,
                            label = { Text("Reply") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Reply,
                                    contentDescription = null,
                                    tint = VioletAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_comment_reply_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenPronunciationTest,
                            label = { Text("Test Dict") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Spellcheck,
                                    contentDescription = null,
                                    tint = MintAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_pron_test_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenPaceHeatmap,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Pace") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_pace_heatmap_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenTitleScorer,
                            label = { Text("Titles AI") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Leaderboard,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_title_scorer_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenMidRollPromo,
                            label = { Text("Mid-Roll") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = MintAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_midroll_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenScriptQuality,
                            label = { Text("Clean & Dup") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.CleaningServices,
                                    contentDescription = null,
                                    tint = MintAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_script_quality_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenCommunityPolls,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Polls AI") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Poll,
                                    contentDescription = null,
                                    tint = VioletAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_polls_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenRetentionChecker,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Retention") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.TrendingDown,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_retention_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenScriptDiff,
                            label = { Text("Diff") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Difference,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_script_diff_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenSfxCuePlanner,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Cue Sheet AI") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.QueueMusic,
                                    contentDescription = null,
                                    tint = VioletAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_sfx_cue_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenSponsorWriter,
                            label = { Text("Sponsor AI") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.MonetizationOn,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_sponsor_writer_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenReleaseChecklist,
                            label = { Text("Checklist") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MintAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_release_checklist_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenVoiceMemos,
                            label = { Text("Memos") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = CoralError,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_voice_memos_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenPromoPostPack,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Promo AI") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.MarkChatUnread,
                                    contentDescription = null,
                                    tint = VioletAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_promo_pack_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenActorCueCard,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Cue Card") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AssignmentInd,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_actor_cue_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenReadTime,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Read Time") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = AmberWarning,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_read_time_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenAudienceQuiz,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Quiz AI") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Quiz,
                                    contentDescription = null,
                                    tint = VioletAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_audience_quiz_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenBrandSnippets,
                            label = { Text("Snippets") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Bookmarks, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_brand_snippets_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenVoiceQuote,
                            label = { Text("Quote") },
                            leadingIcon = {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_voice_quote_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenBeatSheet,
                            label = { Text("Beat Sheet") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Flag, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_beat_sheet_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenCharacterBible,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Cast AI") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_character_bible_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenReadability,
                            label = { Text("Readability") },
                            leadingIcon = {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_readability_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenEpisodeMetadata,
                            label = { Text("Metadata") },
                            leadingIcon = {
                                Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_metadata_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenColdOpen,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Cold Open") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_cold_open_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenBdCartoonAvatar,
                            label = { Text("BD Avatar") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Face, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_bd_cartoon_avatar_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenCartoonSfx,
                            label = { Text("Cartoon SFX") },
                            leadingIcon = {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_cartoon_sfx_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenGestureCues,
                            label = { Text("Gestures") },
                            leadingIcon = {
                                Icon(Icons.Rounded.MovieFilter, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_gesture_cues_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenBdPhraseVault,
                            label = { Text("BD Phrases") },
                            leadingIcon = {
                                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_bd_phrase_vault_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenCartoonConsistency,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Lock AI") },
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_cartoon_consistency_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenTeleprompter,
                            label = { Text("Teleprompter") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_teleprompter_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenPresenterPersonas,
                            label = { Text("Personas") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Badge, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_presenter_personas_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenHumanProsody,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Prosody AI") },
                            leadingIcon = {
                                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_human_prosody_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenPhotorealHuman,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Photoreal AI") },
                            leadingIcon = {
                                Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("dialogue_photoreal_human_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenThumbnailStudio,
                            label = { Text("Cover Art") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Brush,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_thumbnail_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = { showAiSheet = true },
                            label = { Text("AI Write") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = VioletAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_ai_write_chip"),
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onSaveAsProject,
                            enabled = parsedLines.isNotEmpty(),
                            label = { Text("Save as Project") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.CreateNewFolder,
                                    contentDescription = null,
                                    tint = MintAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            modifier = Modifier.testTag("dialogue_save_project_chip"),
                        )
                    }
                }
            }
        }

        // Speaker Casting Deck (Neural Voices + Custom Presets + Device Voices)
        item {
            DialogueCastCard(
                speakers = speakers,
                speakerPresets = state.speakerPresets,
                fallbackLabelFor = { speaker ->
                    val assignedId = state.speakerVoices[speaker] ?: defaultVoiceId
                    voices.firstOrNull { it.id == assignedId }?.displayName
                        ?: assignedId.ifBlank { "System Default" }
                },
                onPickSpeakerPreset = { pickerSpeaker = it },
                onAuditionSpeaker = { speaker ->
                    val preset = state.speakerPresets[speaker]
                    if (preset != null) {
                        onAuditionCastPreset(preset)
                    } else {
                        onAuditionVoice(state.speakerVoices[speaker] ?: defaultVoiceId)
                    }
                },
                onAddSpeaker = { showAddSpeakerDialog = true },
            )
        }

        if (clonedModels.isNotEmpty() && speakers.isNotEmpty()) {
            item {
                StudioCard(modifier = Modifier.testTag("dialogue_clone_dsp_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MintAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Cloned Speaker DSP",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        speakers.forEach { speaker ->
                            val activeModelId = state.speakerCloneModelIds[speaker]
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = speaker,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = activeModelId == null,
                                            onClick = { onAssignSpeakerCloneModel(speaker, null) },
                                            label = { Text("Cast Voice", maxLines = 1) },
                                            modifier = Modifier.height(48.dp),
                                        )
                                    }
                                    items(clonedModels, key = { "${speaker}_${it.id}" }) { model ->
                                        val selected = activeModelId == model.id
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                onAssignSpeakerCloneModel(speaker, if (selected) null else model.id)
                                            },
                                            label = { Text(model.name, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MintAccent.copy(alpha = 0.18f),
                                                selectedLabelColor = MintAccent,
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("dialogue_clone_${speaker}_${model.id}"),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (editorMode == 0) {
            if (parsedLines.isNotEmpty()) {
                item {
                    val totalWords = remember(parsedLines) {
                        parsedLines.sumOf { line ->
                            line.text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                        }
                    }
                    val estSeconds = remember(parsedLines, state.speakerPresets) {
                        parsedLines.sumOf { line ->
                            val words = line.text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                            val baseWps = 2.5
                            val speakerRate = state.speakerPresets[line.speaker]?.ratePercent ?: 0
                            val effRate = (speakerRate + line.ratePercent).coerceIn(-50, 100)
                            val rateMult = (1.0 + effRate / 100.0).coerceIn(0.5, 2.0)
                            val speechSec = if (words > 0) words / (baseWps * rateMult) else 0.0
                            speechSec + (line.pauseAfterMs / 1000.0)
                        }
                    }
                    val customCount = remember(parsedLines) {
                        parsedLines.count {
                            !it.customVoiceOverrideId.isNullOrBlank() ||
                                it.ratePercent != 0 ||
                                it.pitchPercent != 0 ||
                                it.pauseAfterMs != 350
                        }
                    }
                    StudioCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "DIALOGUE RHYTHM",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MintAccent,
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%d turns · %d words · ~%.1fs total",
                                        parsedLines.size,
                                        totalWords,
                                        estSeconds,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (customCount > 0) {
                                    Text(
                                        text = "$customCount line(s) with custom voice or pacing",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberWarning,
                                    )
                                }
                            }
                            if (customCount > 0) {
                                TextButton(
                                    onClick = {
                                        val reset = parsedLines.map { line ->
                                            line.copy(
                                                ratePercent = 0,
                                                pitchPercent = 0,
                                                pauseAfterMs = 350,
                                                customVoiceOverrideId = null,
                                                voiceId = state.speakerPresets[line.speaker]?.voiceId
                                                    ?: state.speakerVoices[line.speaker]
                                                    ?: defaultVoiceId,
                                            )
                                        }
                                        onUpdateTurns(reset)
                                        onNotify("Reset custom voice and pacing on all lines")
                                    },
                                    modifier = Modifier.testTag("dialogue_reset_all_pacing_button"),
                                ) {
                                    Text("Reset All", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                                }
                            }
                        }
                    }
                }
            }

            // Visual Alternating Turn Bubbles
            itemsIndexed(parsedLines, key = { idx, _ -> "dialogue_turn_key_$idx" }) { idx, line ->
                val speakerIdx = speakers.indexOf(line.speaker).coerceAtLeast(0)
                val presetLabel = state.speakerPresets[line.speaker]?.displayName
                    ?: voices.firstOrNull { it.id == (state.speakerVoices[line.speaker] ?: defaultVoiceId) }?.displayName
                    ?: "System Default"
                val overrideLabel = line.customVoiceOverrideId?.let { vid ->
                    voices.firstOrNull { it.id == vid }?.displayName ?: vid
                }

                DialogueTurnBubble(
                    line = line,
                    turnIndex = idx,
                    totalTurns = parsedLines.size,
                    speakerIndex = speakerIdx,
                    speakers = speakers,
                    presetLabel = presetLabel,
                    isPreviewing = state.previewingTurnIndex == idx,
                    onTextChange = { newText ->
                        val updated = parsedLines.toMutableList()
                        updated[idx] = line.copy(text = newText)
                        onUpdateTurns(updated)
                    },
                    onCycleSpeaker = {
                        val nextIdx = (speakerIdx + 1) % speakers.size
                        val nextName = speakers[nextIdx]
                        val updated = parsedLines.toMutableList()
                        updated[idx] = line.copy(
                            speaker = nextName,
                            voiceId = line.customVoiceOverrideId
                                ?: state.speakerPresets[nextName]?.voiceId
                                ?: state.speakerVoices[nextName]
                                ?: defaultVoiceId,
                        )
                        onUpdateTurns(updated)
                    },
                    onSelectEmotion = { emo ->
                        val updated = parsedLines.toMutableList()
                        updated[idx] = line.copy(emotionConfig = LineEmotionConfig(emotion = emo))
                        onUpdateTurns(updated)
                    },
                    onUpdatePacing = { rate, pitch, pauseMs ->
                        val updated = parsedLines.toMutableList()
                        updated[idx] = line.copy(
                            ratePercent = rate.coerceIn(-50, 100),
                            pitchPercent = pitch.coerceIn(-50, 50),
                            pauseAfterMs = pauseMs.coerceIn(0, 5000),
                        )
                        onUpdateTurns(updated)
                    },
                    onPickTurnVoice = { turnVoicePickerIndex = idx },
                    onClearTurnVoiceOverride = {
                        val updated = parsedLines.toMutableList()
                        updated[idx] = line.copy(
                            customVoiceOverrideId = null,
                            voiceId = state.speakerPresets[line.speaker]?.voiceId
                                ?: state.speakerVoices[line.speaker]
                                ?: defaultVoiceId,
                        )
                        onUpdateTurns(updated)
                        onNotify("Reverted line ${idx + 1} to ${line.speaker}'s default voice")
                    },
                    voiceOverrideLabel = overrideLabel,
                    onSelectLineSfx = { sting ->
                        val updated = parsedLines.toMutableList()
                        updated[idx] = line.copy(sfxStingId = if (sting == DramaSfxSting.NONE) null else sting.id)
                        onUpdateTurns(updated)
                    },
                    onSelectLineScene = { bed ->
                        val updated = parsedLines.toMutableList()
                        updated[idx] = line.copy(sceneAmbienceId = if (bed == DramaAmbienceBed.NONE) null else bed.id)
                        onUpdateTurns(updated)
                    },
                    onPreviewLineSfx = onPreviewSfxSting,
                    onPreviewLineScene = onPreviewAmbienceBed,
                    onSelectAcousticFilter = { fx ->
                        val updated = parsedLines.toMutableList()
                        updated[idx] = line.copy(acousticFilter = fx)
                        onUpdateTurns(updated)
                    },
                    onSelectVoiceMorph = { morph ->
                        val updated = parsedLines.toMutableList()
                        updated[idx] = line.copy(voiceMorph = morph)
                        onUpdateTurns(updated)
                    },
                    onPreviewTurn = { onPreviewTurn(idx, line) },
                    onMoveTurn = { delta ->
                        val target = (idx + delta).coerceIn(0, parsedLines.lastIndex)
                        if (target != idx) {
                            val updated = parsedLines.toMutableList()
                            val item = updated.removeAt(idx)
                            updated.add(target, item)
                            onUpdateTurns(updated)
                        }
                    },
                    onDeleteTurn = {
                        val updated = parsedLines.toMutableList()
                        updated.removeAt(idx)
                        onUpdateTurns(updated)
                    },
                )
            }

            // Alternating Turn Composer
            item {
                AlternatingTurnComposer(
                    speakers = speakers,
                    nextSpeaker = selectedComposerSpeaker,
                    nextSpeakerPresetLabel = nextSpeakerPresetLabel,
                    nextSpeakerColor = nextSpeakerColor,
                    onSelectNextSpeaker = { selectedComposerSpeaker = it },
                    onAddTurn = { speaker, text, emotion, ratePct, pauseMs ->
                        val newLine = DialogueLine(
                            id = UUID.randomUUID().toString(),
                            speaker = speaker,
                            text = text,
                            voiceId = state.speakerPresets[speaker]?.voiceId
                                ?: state.speakerVoices[speaker]
                                ?: defaultVoiceId,
                            ratePercent = ratePct,
                            pauseAfterMs = pauseMs,
                            emotionConfig = LineEmotionConfig(emotion = emotion),
                        )
                        onUpdateTurns(parsedLines + newLine)
                    },
                    onAutoAlternateAll = {
                        if (speakers.size >= 2) {
                            val alternated = parsedLines.mapIndexed { idx, line ->
                                val targetSpeaker = speakers[idx % speakers.size]
                                line.copy(
                                    speaker = targetSpeaker,
                                    voiceId = line.customVoiceOverrideId
                                        ?: state.speakerPresets[targetSpeaker]?.voiceId
                                        ?: state.speakerVoices[targetSpeaker]
                                        ?: defaultVoiceId,
                                )
                            }
                            onUpdateTurns(alternated)
                            onNotify("Alternated turns across ${speakers.size} speakers")
                        }
                    },
                )
            }
        } else {
            // Raw Script Editor (two-way synced with Conversation builder)
            item {
                StudioCard {
                    Text(
                        text = "Raw Script Syntax",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "[Speaker | en-US | rate=+5% | pitch=-8Hz | emotion=joy]: Line text",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.script,
                        onValueChange = onScriptChange,
                        minLines = 8,
                        maxLines = 16,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            focusedBorderColor = VioletAccent,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialogue_script_input"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { importScriptLauncher.launch(arrayOf("text/plain", "text/*")) },
                            modifier = Modifier.testTag("dialogue_import_txt_button"),
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import")
                        }
                        TextButton(
                            onClick = {
                                ShareUtils.shareSubtitleFile(
                                    context = context,
                                    content = state.script,
                                    fileName = "dialogue_script.txt",
                                    mimeType = "text/plain",
                                )
                            },
                            enabled = state.script.isNotBlank(),
                            modifier = Modifier.testTag("dialogue_export_txt_button"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export")
                        }
                        TextButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Dialogue Script", state.script))
                                onNotify("Copied dialogue script")
                            },
                            enabled = state.script.isNotBlank(),
                            modifier = Modifier.testTag("dialogue_copy_script_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy")
                        }
                    }
                    TextButton(
                        onClick = {
                            val sep = if (state.script.isBlank()) "" else "\n"
                            onScriptChange("${state.script}$sep[$autoNextSpeaker | en-US]: ")
                        },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Append alternating line ($autoNextSpeaker)")
                    }
                }
            }
        }

        // Background Scene Soundscape & SFX (প্রকৃতি, বাড়িঘর, রাস্তাঘাট, স্কুল-কলেজ)
        item {
            val categories = listOf(
                "All" to "সব (All)",
                "Nature" to "প্রকৃতি (Nature)",
                "Home" to "বাড়িঘর (Home)",
                "Street" to "রাস্তাঘাট (Street)",
                "School" to "স্কুল-কলেজ (School)",
                "Festival" to "উৎসব (Festival)",
                "Drama" to "ড্রামা (Drama)",
            )
            val filteredBeds = remember(sceneCategory) {
                DramaAmbienceBed.entries.filter {
                    it == DramaAmbienceBed.NONE || sceneCategory == "All" || it.category == sceneCategory
                }
            }
            val filteredStings = remember(sceneCategory) {
                DramaSfxSting.entries.filter {
                    it == DramaSfxSting.NONE || sceneCategory == "All" || it.category == sceneCategory
                }
            }
            StudioCard(modifier = Modifier.testTag("dialogue_soundscape_card")) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Landscape,
                                contentDescription = null,
                                tint = MintAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text = "Scene Soundscape (পরিবেশ ও শব্দ)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Offline ambience beds with auto-ducking & SFX",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (state.ambienceBed != DramaAmbienceBed.NONE) {
                            TextButton(
                                onClick = { onPreviewAmbienceBed(state.ambienceBed) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("dialogue_preview_ambience_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Preview ambience bed",
                                    tint = MintAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Preview", style = MaterialTheme.typography.labelSmall, color = MintAccent)
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories, key = { it.first }) { (key, label) ->
                            val selected = sceneCategory == key
                            FilterChip(
                                selected = selected,
                                onClick = { sceneCategory = key },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                                    selectedLabelColor = CyanAccent,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dialogue_scene_cat_$key"),
                            )
                        }
                    }

                    Text(
                        text = "Background Ambience Bed",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredBeds, key = { it.id }) { bed ->
                            FilterChip(
                                selected = state.ambienceBed == bed,
                                onClick = { onSelectAmbienceBed(bed) },
                                label = { Text(bed.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MintAccent.copy(alpha = 0.18f),
                                    selectedLabelColor = MintAccent,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dialogue_ambience_${bed.id}"),
                            )
                        }
                    }

                    if (state.ambienceBed != DramaAmbienceBed.NONE) {
                        Text(
                            text = state.ambienceBed.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MintAccent,
                        )
                        StudioSlider(
                            label = "Ambience Level (auto-ducks under speech)",
                            valueText = TextAnalyzer.formatSignedDb(state.ambienceGainDb),
                            value = state.ambienceGainDb,
                            valueRange = -30f..-2f,
                            onValueChange = onUpdateAmbienceGain,
                            accentColor = MintAccent,
                        )
                    }

                    Text(
                        text = "Opening Scene SFX (tap to set & preview)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredStings, key = { it.id }) { sting ->
                            FilterChip(
                                selected = state.openingSting == sting,
                                onClick = { onSelectOpeningSting(sting) },
                                label = { Text(sting.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VioletAccent.copy(alpha = 0.20f),
                                    selectedLabelColor = VioletAccent,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dialogue_sfx_${sting.id}"),
                            )
                        }
                    }

                    CustomSoundLibrarySection(
                        items = customSounds,
                        selectedAmbienceId = state.customAmbienceId,
                        selectedSfxId = state.customSfxId,
                        onImportSound = onImportCustomSound,
                        onSelectAmbience = onSelectCustomAmbience,
                        onSelectSfx = onSelectCustomSfx,
                        onPreviewSound = onPreviewCustomSound,
                        onDeleteSound = onDeleteCustomSound,
                    )
                }
            }
        }

        // Mastering Controls
        item {
            MasteringControlsCard(
                selectedPreset = state.masteringPreset,
                selectedLoudness = state.loudnessTarget,
                onSelectPreset = onSelectMasteringPreset,
                onSelectLoudness = onSelectLoudnessTarget,
            )
        }

        // Synthesize Dialogue Button
        item {
            Button(
                onClick = onSynthesizeDialogue,
                enabled = !state.isSynthesizing && parsedLines.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VioletAccent,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("generate_dialogue_button"),
            ) {
                if (state.isSynthesizing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = state.progressLabel.ifBlank { "Mixing Dialogue…" },
                        style = MaterialTheme.typography.titleSmall,
                    )
                } else {
                    Text(
                        text = "Render Master Dialogue (${parsedLines.size} turns)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Master output player + subtitles
        state.lastResult?.let { result ->
            item {
                AudioPlayerCard(
                    title = "Dialogue Master Track",
                    subtitle = "${result.voiceLabel} · ${result.wordCount} words",
                    audioPath = result.audioPath,
                    durationMs = result.durationMs,
                    peaks = result.waveformPeaks,
                    mixStats = result.mixStats,
                    playback = playback,
                    onTogglePlay = onTogglePlay,
                    onSeek = onSeek,
                    onShareWav = {
                        ShareUtils.shareAudioFile(context, result.audioPath, "Dialogue Master")
                    },
                    onShareM4a = { onShareM4a(result.audioPath, "Dialogue Master") },
                    onCycleSpeed = onCycleSpeed,
                    onToggleLoop = onToggleLoop,
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = onSendToScenesMp4,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = VioletAccent.copy(alpha = 0.16f),
                            contentColor = VioletAccent,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dialogue_send_to_scenes_mp4_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MovieCreation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Scenes MP4",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            val titleHint = parsedLines.firstOrNull()?.speaker?.let { "$it Dialogue" } ?: "Audio Drama"
                            onOpenPublishingKit(titleHint, state.script)
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CyanAccent.copy(alpha = 0.16f),
                            contentColor = CyanAccent,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dialogue_publishing_kit_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Publish Kit",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(ProMasteringChainPreset.entries) { preset ->
                            AssistChip(
                                onClick = { onApplyProMasteringChain(preset) },
                                enabled = !state.isApplyingProChain,
                                label = { Text(preset.label, maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_pro_chain_${preset.id}"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = {
                                    val titleHint = parsedLines.firstOrNull()?.speaker?.let { "$it Dialogue" } ?: "Audio Drama"
                                    onOpenPodcastExport(titleHint, result.audioPath, result.durationMs, result.cues)
                                },
                                label = { Text("RSS & Chapters", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.RssFeed,
                                        contentDescription = null,
                                        tint = AmberWarning,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_podcast_rss_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onApplyFadeAndTail,
                                enabled = !state.isApplyingProChain,
                                label = { Text("Smooth Fade", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
                                        contentDescription = null,
                                        tint = MintAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_smooth_fade_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = {
                                    val titleHint = parsedLines.firstOrNull()?.speaker?.let { "$it Dialogue" } ?: "Audio Drama"
                                    onOpenClipTrimmer(titleHint, result.audioPath, result.durationMs)
                                },
                                label = { Text("Trim Clip", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCut,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_trim_clip_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onCompactSilenceGaps,
                                enabled = !state.isApplyingProChain,
                                label = { Text("Compact Gaps", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Compress,
                                        contentDescription = null,
                                        tint = AmberWarning,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_compact_gaps_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenBumperStitcher,
                                label = { Text("Bumpers", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.LibraryMusic,
                                        contentDescription = null,
                                        tint = VioletAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_bumpers_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = {
                                    val titleHint = parsedLines.firstOrNull()?.speaker?.let { "$it Dialogue" } ?: "Audio Drama"
                                    onOpenPlatformExport(titleHint, result.audioPath)
                                },
                                label = { Text("Export Pack", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Publish,
                                        contentDescription = null,
                                        tint = MintAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_platform_export_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenTempoAdjuster,
                                label = { Text("Tempo DSP", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.SlowMotionVideo,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_tempo_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenStereoPan,
                                label = { Text("3D Stereo", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Headphones,
                                        contentDescription = null,
                                        tint = VioletAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_stereo_pan_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenPlosiveDeBreath,
                                label = { Text("De-Pop/Breath", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Air,
                                        contentDescription = null,
                                        tint = MintAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_plosive_debreath_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenRoomTone,
                                label = { Text("Room Tone", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Waves,
                                        contentDescription = null,
                                        tint = MintAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_room_tone_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenLoudnessAudit,
                                label = { Text("LUFS Audit", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Speed,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_loudness_audit_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenSubtitleEditor,
                                label = { Text("Edit SRT", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.ClosedCaption,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_subtitle_editor_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenAbCompare,
                                label = { Text("A/B Compare", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CompareArrows,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_ab_compare_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenAutoDucking,
                                label = { Text("Auto-Duck", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = VioletAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_auto_ducking_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenBleepMask,
                                label = { Text("Bleep/Mute", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.VolumeOff,
                                        contentDescription = null,
                                        tint = CoralError,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_bleep_mask_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenWatermark,
                                label = { Text("Watermark", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = MintAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                modifier = Modifier.testTag("dialogue_watermark_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenGraphicEq,
                                label = { Text("5-Band EQ", maxLines = 1) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("dialogue_graphic_eq_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenCreativeFx,
                                label = { Text("Creative FX", maxLines = 1) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("dialogue_creative_fx_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenNoiseGate,
                                label = { Text("Noise Gate", maxLines = 1) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("dialogue_noise_gate_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenExciter,
                                label = { Text("Exciter", maxLines = 1) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("dialogue_exciter_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenTeaserCutter,
                                label = { Text("Teaser Cut", maxLines = 1) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("dialogue_teaser_cutter_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenVoiceHumanizer,
                                label = { Text("Humanizer", maxLines = 1) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("dialogue_voice_humanizer_chip"),
                            )
                        }
                        item {
                            AssistChip(
                                onClick = onOpenBdAmbience,
                                label = { Text("BD Ambience", maxLines = 1) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Waves, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("dialogue_bd_ambience_chip"),
                            )
                        }
                    }

                    val voiceStemPath = state.lastVoiceStemPath?.takeIf { java.io.File(it).exists() }
                    val bedStemPath = state.lastBedStemPath?.takeIf { java.io.File(it).exists() }
                    if (voiceStemPath != null || bedStemPath != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (voiceStemPath != null) {
                                OutlinedButton(
                                    onClick = {
                                        ShareUtils.shareAudioFile(context, voiceStemPath, "Voice-Only Dry Stem")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dialogue_export_voice_stem_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Voice Stem", maxLines = 1)
                                }
                            }
                            if (bedStemPath != null) {
                                OutlinedButton(
                                    onClick = {
                                        ShareUtils.shareAudioFile(context, bedStemPath, "Ambience Bed Stem")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dialogue_export_bed_stem_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Bed Stem", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            item {
                val activePos = if (playback.activePath == result.audioPath) playback.positionMs else null
                SubtitlePanel(
                    cues = result.cues,
                    srtContent = result.srtContent,
                    vttContent = result.vttContent,
                    activePositionMs = activePos,
                    onExportSrt = {
                        ShareUtils.shareSubtitleFile(context, result.srtContent, "${result.id}.srt")
                    },
                    onExportVtt = {
                        ShareUtils.shareSubtitleFile(context, result.vttContent, "${result.id}.vtt")
                    },
                    onNotify = onNotify,
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    pickerSpeaker?.let { speaker ->
        CastPresetPickerSheet(
            speakerName = speaker,
            currentPresetId = state.speakerPresets[speaker]?.id ?: state.speakerVoices[speaker],
            presets = presets,
            deviceVoices = voices,
            onSelect = { onAssignSpeakerPreset(speaker, it) },
            onAuditionNeural = onAuditionNeuralProfile,
            onAuditionPreset = onAuditionCastPreset,
            onDismiss = { pickerSpeaker = null },
            customCharacters = customCharacters,
        )
    }

    turnVoicePickerIndex?.let { turnIdx ->
        val targetLine = parsedLines.getOrNull(turnIdx)
        if (targetLine != null) {
            VoicePickerSheet(
                voices = voices,
                selectedVoiceId = targetLine.customVoiceOverrideId ?: targetLine.voiceId,
                onSelect = { chosen ->
                    val updated = parsedLines.toMutableList()
                    updated[turnIdx] = targetLine.copy(
                        voiceId = chosen.id,
                        customVoiceOverrideId = chosen.id,
                    )
                    onUpdateTurns(updated)
                    onNotify("Line ${turnIdx + 1} voice set to ${chosen.displayName}")
                    turnVoicePickerIndex = null
                },
                onAudition = { onAuditionVoice(it.id) },
                onDismiss = { turnVoicePickerIndex = null },
            )
        } else {
            turnVoicePickerIndex = null
        }
    }

    if (showAddSpeakerDialog) {
        var newSpeakerName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSpeakerDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add Cast Speaker") },
            text = {
                OutlinedTextField(
                    value = newSpeakerName,
                    onValueChange = { newSpeakerName = it },
                    label = { Text("Speaker name") },
                    placeholder = { Text("Guest / Narrator / Co-Host") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_speaker_name_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newSpeakerName.trim().ifBlank { "Speaker ${speakers.size + 1}" }
                        val defaultProfile = VoiceDirectoryCatalog.profiles[
                            speakers.size % VoiceDirectoryCatalog.profiles.size
                        ]
                        onAddSpeaker(clean, DialogueCastPreset.fromNeuralProfile(defaultProfile))
                        showAddSpeakerDialog = false
                        pickerSpeaker = clean
                    },
                    modifier = Modifier.testTag("confirm_add_speaker"),
                ) {
                    Text("Add & Cast")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSpeakerDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showAiSheet) {
        AiScriptAssistantSheet(
            isDialogue = true,
            hasExistingScript = state.script.isNotBlank(),
            isBusy = state.isAiBusy,
            onGenerate = { topic, tone, lang, count ->
                onAiGenerateDialogue(topic, tone, lang, count) { showAiSheet = false }
            },
            onRewrite = { instr ->
                onAiRewriteDialogue(instr) { showAiSheet = false }
            },
            onTranslate = { lang ->
                onAiTranslateDialogue(lang) { showAiSheet = false }
            },
            onDismiss = { showAiSheet = false },
        )
    }

    if (showBdWizard) {
        BdStoryWizardSheet(
            isBusy = state.isAiBusy,
            onGenerate = { vibe, topic ->
                onAiGenerateBdStory(vibe, topic) { showBdWizard = false }
            },
            onDismiss = { showBdWizard = false },
        )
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

    if (showDialectSheet) {
        DialectConverterSheet(
            title = "Dialogue Dialect Converter",
            subtitle = "Convert lines into a Bengali regional dialect while preserving speaker tags.",
            isBusy = state.isAiBusy,
            onDismiss = { showDialectSheet = false },
            onConvert = { dialect ->
                onAiConvertDialect(dialect) { showDialectSheet = false }
            },
        )
    }

    if (showSaveSeriesDialog) {
        AlertDialog(
            onDismissRequest = { showSaveSeriesDialog = false },
            title = { Text("Save Series Template") },
            text = {
                OutlinedTextField(
                    value = seriesNameDraft,
                    onValueChange = { seriesNameDraft = it },
                    label = { Text("Series Name (e.g. গ্রামের সকাল পর্ব)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialogue_series_name_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveSeriesTemplate(seriesNameDraft)
                        showSaveSeriesDialog = false
                    },
                    enabled = seriesNameDraft.isNotBlank(),
                    modifier = Modifier.testTag("dialogue_series_save_confirm"),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveSeriesDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showSoundboard) {
        SoundboardSheet(
            customSfxItems = customSounds.filter { !it.isAmbience },
            onPreviewSting = onPreviewSfxSting,
            onInsertStingCue = onInsertSoundboardSting,
            onPreviewCustomSound = onPreviewCustomSound,
            onSelectCustomSfx = { item ->
                onSelectCustomSfx(item)
                showSoundboard = false
            },
            onDismiss = { showSoundboard = false },
        )
    }
}
