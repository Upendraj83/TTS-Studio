package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Spellcheck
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
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomPresetEntity
import com.example.data.ShareUtils
import com.example.engine.AcousticFilter
import com.example.engine.AudioCleanupConfig
import com.example.engine.BengaliDialect
import com.example.engine.ClonedSpeakerModel
import com.example.engine.VoiceMorphEffect
import com.example.engine.DeviceVoiceInfo
import com.example.engine.InlineScriptTags
import com.example.engine.LineEmotion
import com.example.engine.LineEmotionConfig
import com.example.engine.LoudnessTarget
import com.example.engine.MasteringPreset
import com.example.engine.PlaybackState
import com.example.engine.PresetShareCodec
import com.example.engine.ProMasteringChainPreset
import com.example.engine.TextAnalyzer
import com.example.engine.VoicePreset
import com.example.ui.SingleStudioUiState
import com.example.ui.components.AiScriptAssistantSheet
import com.example.ui.components.AudioCleanupCard
import com.example.ui.components.AudioPlayerCard
import com.example.ui.components.DialectConverterSheet
import com.example.ui.components.MasteringControlsCard
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSlider
import com.example.ui.components.SubtitlePanel
import com.example.ui.components.VoicePickerSheet
import com.example.ui.components.lineEmotionColor
import com.example.ui.components.lineEmotionIcon
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import com.example.engine.PronunciationRule
import com.example.ui.components.GlobalPronunciationSheet
import androidx.compose.runtime.mutableIntStateOf
import java.util.Locale

@Composable
fun SingleStudioScreen(
    state: SingleStudioUiState,
    presets: List<VoicePreset>,
    voices: List<DeviceVoiceInfo>,
    playback: PlaybackState,
    onTextChange: (String) -> Unit,
    onApplyPreset: (VoicePreset) -> Unit,
    onSelectVoice: (String) -> Unit,
    onAuditionVoice: (String) -> Unit,
    onRateChange: (Int) -> Unit,
    onPitchChange: (Int) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onSynthesize: () -> Unit,
    onSavePreset: (name: String, description: String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onUpdatePreset: (id: String, name: String, description: String, overwriteTuning: Boolean) -> Unit = { _, _, _, _ -> },
    onDuplicatePreset: (String) -> Unit = {},
    onImportPresetCode: (String) -> Unit = {},
    onSelectMasteringPreset: (MasteringPreset) -> Unit,
    onSelectLoudnessTarget: (LoudnessTarget) -> Unit,
    onImportScriptUri: (Uri) -> Unit,
    onAiGenerateScript: (topic: String, tone: String, language: String, onDone: () -> Unit) -> Unit,
    onAiRewriteScript: (instruction: String, onDone: () -> Unit) -> Unit,
    onAiTranslateScript: (language: String, onDone: () -> Unit) -> Unit,
    onSendToProject: () -> Unit,
    onShareM4a: (String, String) -> Unit,
    onTogglePlay: (String) -> Unit,
    onSeek: (Float, String) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLoop: () -> Unit,
    onNotify: (String) -> Unit,
    clonedModels: List<ClonedSpeakerModel> = emptyList(),
    onSelectCloneModel: (String?) -> Unit = {},
    onApplyCleanup: (AudioCleanupConfig) -> Unit = {},
    onAutoTrimSilence: (AudioCleanupConfig) -> Unit = {},
    onRestoreOriginalAudio: () -> Unit = {},
    onEmotionConfigChange: (LineEmotionConfig) -> Unit = {},
    onSendToScenesMp4: () -> Unit = {},
    globalPronunciationRules: List<PronunciationRule> = emptyList(),
    onAddGlobalRule: (word: String, spoken: String, locale: String) -> Unit = { _, _, _ -> },
    onDeleteGlobalRule: (String) -> Unit = {},
    onUpdateGlobalRule: (ruleId: String, word: String, spoken: String, locale: String) -> Unit = { _, _, _, _ -> },
    onImportGlobalRulesJson: (String) -> Unit = {},
    onAddStarterGlobalRules: () -> Unit = {},
    onAddBanglaPack: () -> Unit = {},
    onSelectAcousticFilter: (AcousticFilter) -> Unit = {},
    onSelectVoiceMorph: (VoiceMorphEffect) -> Unit = {},
    onPolishPacing: () -> Unit = {},
    onConvertNumbers: () -> Unit = {},
    onOpenVoiceCompare: () -> Unit = {},
    onOpenTrailerBuilder: () -> Unit = {},
    onOpenScriptVault: () -> Unit = {},
    onOpenChapterSplitter: () -> Unit = {},
    onOpenScriptDoctor: () -> Unit = {},
    onOpenStoryIdeas: () -> Unit = {},
    onOpenMicCheck: () -> Unit = {},
    onOpenContinuityMemory: () -> Unit = {},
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
    onAiConvertDialect: (BengaliDialect, () -> Unit) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showVoicePicker by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var editingPreset by remember { mutableStateOf<VoicePreset?>(null) }
    var showImportPresetDialog by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }
    var showDialectSheet by remember { mutableStateOf(false) }
    var showGlobalDict by remember { mutableStateOf(false) }
    var targetDurationSeconds by remember { mutableIntStateOf(0) }

    val scriptImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportScriptUri(uri)
    }

    val selectedVoice = remember(voices, state.selectedVoiceId) {
        voices.firstOrNull { it.id == state.selectedVoiceId } ?: voices.firstOrNull()
    }
    val metrics = state.metrics

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Curated Studio Presets strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Studio Presets",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                    TextButton(
                        onClick = { showSavePresetDialog = true },
                        modifier = Modifier.testTag("save_preset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save Preset")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets, key = { it.id }) { preset ->
                        val isSelected = state.activePresetId == preset.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { onApplyPreset(preset) },
                            label = {
                                Text(
                                    text = preset.name,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            trailingIcon = if (preset.isCustom) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Delete preset ${preset.name}",
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onDeletePreset(preset.id) },
                                    )
                                }
                            } else {
                                null
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                                selectedLabelColor = CyanAccent,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = CyanAccent,
                            ),
                            modifier = Modifier.testTag("preset_chip_${preset.id}"),
                        )
                    }
                }

                // Offline shareable preset code strip (TTSP1:...) + quick creator tools
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(
                        onClick = {
                            val activePreset = presets.firstOrNull { it.id == state.activePresetId }
                            val entity = CustomPresetEntity(
                                id = activePreset?.id ?: "share",
                                name = activePreset?.name ?: "Studio Tuning",
                                description = activePreset?.description ?: "Shared from TTS Studio",
                                voiceId = state.selectedVoiceId,
                                preferredLocale = selectedVoice?.localeTag ?: "en-US",
                                ratePercent = state.ratePercent,
                                pitchPercent = state.pitchPercent,
                                volumePercent = state.volumePercent,
                            )
                            val code = PresetShareCodec.encode(entity)
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("TTS Preset Code", code))
                            onNotify("Copied share code for \"${entity.name}\"")
                        },
                        modifier = Modifier.testTag("copy_preset_code_button"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy Code", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onPolishPacing,
                        modifier = Modifier.testTag("studio_polish_pacing_button"),
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Polish", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenScriptVault,
                        modifier = Modifier.testTag("studio_open_vault_button"),
                    ) {
                        Icon(Icons.Rounded.FolderSpecial, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Vault", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onConvertNumbers,
                        modifier = Modifier.testTag("studio_convert_numbers_button"),
                    ) {
                        Icon(Icons.Rounded.Pin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("১২→কথা", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenVoiceCompare,
                        modifier = Modifier.testTag("studio_voice_compare_button"),
                    ) {
                        Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("A/B", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenTrailerBuilder,
                        modifier = Modifier.testTag("studio_trailer_builder_button"),
                    ) {
                        Icon(Icons.Rounded.MovieFilter, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Trailer", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenChapterSplitter,
                        modifier = Modifier.testTag("studio_open_splitter_button"),
                    ) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Split", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenScriptDoctor,
                        modifier = Modifier.testTag("studio_script_doctor_button"),
                    ) {
                        Icon(Icons.Rounded.MedicalServices, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Doctor", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenStoryIdeas,
                        modifier = Modifier.testTag("studio_story_ideas_button"),
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ideas", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenMicCheck,
                        modifier = Modifier.testTag("studio_mic_check_button"),
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mic Check", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenContinuityMemory,
                        modifier = Modifier.testTag("studio_continuity_memory_button"),
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Memory", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenCommentReply,
                        modifier = Modifier.testTag("studio_comment_reply_button"),
                    ) {
                        Icon(Icons.Rounded.Reply, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reply", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenPronunciationTest,
                        modifier = Modifier.testTag("studio_pron_test_button"),
                    ) {
                        Icon(Icons.Rounded.Spellcheck, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Test Dict", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenPaceHeatmap,
                        modifier = Modifier.testTag("studio_pace_heatmap_button"),
                    ) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pace", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenTitleScorer,
                        modifier = Modifier.testTag("studio_title_scorer_button"),
                    ) {
                        Icon(Icons.Rounded.Leaderboard, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Titles AI", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenMidRollPromo,
                        modifier = Modifier.testTag("studio_midroll_button"),
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mid-Roll", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenScriptQuality,
                        modifier = Modifier.testTag("studio_script_quality_button"),
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clean & Dup", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenCommunityPolls,
                        modifier = Modifier.testTag("studio_polls_button"),
                    ) {
                        Icon(Icons.Rounded.Poll, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Polls AI", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenRetentionChecker,
                        modifier = Modifier.testTag("studio_retention_button"),
                    ) {
                        Icon(Icons.Rounded.TrendingDown, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Retention", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenThumbnailStudio,
                        modifier = Modifier.testTag("studio_thumbnail_studio_button"),
                    ) {
                        Icon(Icons.Rounded.Brush, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cover Art", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenScriptDiff,
                        modifier = Modifier.testTag("studio_script_diff_button"),
                    ) {
                        Icon(Icons.Rounded.Difference, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Diff", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenSfxCuePlanner,
                        modifier = Modifier.testTag("studio_sfx_cue_button"),
                    ) {
                        Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cue Sheet AI", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenSponsorWriter,
                        modifier = Modifier.testTag("studio_sponsor_writer_button"),
                    ) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sponsor AI", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenReleaseChecklist,
                        modifier = Modifier.testTag("studio_release_checklist_button"),
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Checklist", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenVoiceMemos,
                        modifier = Modifier.testTag("studio_voice_memos_button"),
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = CoralError, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Memos", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenPromoPostPack,
                        modifier = Modifier.testTag("studio_promo_pack_button"),
                    ) {
                        Icon(Icons.Rounded.MarkChatUnread, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Promo AI", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenActorCueCard,
                        modifier = Modifier.testTag("studio_actor_cue_button"),
                    ) {
                        Icon(Icons.Rounded.AssignmentInd, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cue Card", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenReadTime,
                        modifier = Modifier.testTag("studio_read_time_button"),
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Read Time", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenAudienceQuiz,
                        modifier = Modifier.testTag("studio_audience_quiz_button"),
                    ) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Quiz AI", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenBrandSnippets,
                        modifier = Modifier.testTag("studio_brand_snippets_button"),
                    ) {
                        Icon(Icons.Rounded.Bookmarks, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Snippets", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenVoiceQuote,
                        modifier = Modifier.testTag("studio_voice_quote_button"),
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Quote", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenBeatSheet,
                        modifier = Modifier.testTag("studio_beat_sheet_button"),
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Beat Sheet", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenCharacterBible,
                        modifier = Modifier.testTag("studio_character_bible_button"),
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cast AI", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenReadability,
                        modifier = Modifier.testTag("studio_readability_button"),
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Readability", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenEpisodeMetadata,
                        modifier = Modifier.testTag("studio_metadata_button"),
                    ) {
                        Icon(Icons.Rounded.LibraryBooks, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Metadata", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenColdOpen,
                        modifier = Modifier.testTag("studio_cold_open_button"),
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cold Open", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenBdCartoonAvatar,
                        modifier = Modifier.testTag("studio_bd_cartoon_avatar_button"),
                    ) {
                        Icon(Icons.Rounded.Face, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("BD Avatar", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenCartoonSfx,
                        modifier = Modifier.testTag("studio_cartoon_sfx_button"),
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cartoon SFX", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenGestureCues,
                        modifier = Modifier.testTag("studio_gesture_cues_button"),
                    ) {
                        Icon(Icons.Rounded.MovieFilter, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Gestures", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenBdPhraseVault,
                        modifier = Modifier.testTag("studio_bd_phrase_vault_button"),
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("BD Phrases", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenCartoonConsistency,
                        modifier = Modifier.testTag("studio_cartoon_consistency_button"),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Lock AI", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenTeleprompter,
                        modifier = Modifier.testTag("studio_teleprompter_button"),
                    ) {
                        Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Teleprompter", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenPresenterPersonas,
                        modifier = Modifier.testTag("studio_presenter_personas_button"),
                    ) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Personas", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenHumanProsody,
                        modifier = Modifier.testTag("studio_human_prosody_button"),
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Prosody AI", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = onOpenPhotorealHuman,
                        modifier = Modifier.testTag("studio_photoreal_human_button"),
                    ) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Photoreal AI", style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = { showImportPresetDialog = true },
                        modifier = Modifier.testTag("import_preset_code_button"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Import Code", style = MaterialTheme.typography.labelMedium)
                    }
                    val activeCustomPreset = presets.firstOrNull { it.id == state.activePresetId && it.isCustom }
                    if (activeCustomPreset != null) {
                        TextButton(
                            onClick = { editingPreset = activeCustomPreset },
                            modifier = Modifier.testTag("edit_custom_preset_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit Preset", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Script Composer Card
        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Script Composer",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { showGlobalDict = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("studio_global_dict_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = "Global pronunciation dictionary",
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Dict (${globalPronunciationRules.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanAccent,
                                maxLines = 1,
                            )
                        }
                        IconButton(
                            onClick = { showDialectSheet = true },
                            enabled = state.text.isNotBlank() && !state.isAiBusy,
                            modifier = Modifier.testTag("studio_dialect_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = "Bengali Dialect Converter",
                                tint = MintAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = { showAiSheet = true },
                            modifier = Modifier.testTag("studio_ai_write_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "AI Script Assistant",
                                tint = VioletAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = { scriptImportLauncher.launch(arrayOf("text/*", "application/x-subrip")) },
                            modifier = Modifier.testTag("studio_import_file_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.UploadFile,
                                contentDescription = "Import TXT or SRT script",
                                tint = MintAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = onSendToProject,
                            enabled = state.text.isNotBlank(),
                            modifier = Modifier.testTag("studio_send_to_project_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreateNewFolder,
                                contentDescription = "Create project from script",
                                tint = CyanAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (state.text.isNotEmpty()) {
                            IconButton(
                                onClick = { onTextChange("") },
                                modifier = Modifier.testTag("clear_script_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "Clear text",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = state.text,
                    onValueChange = onTextChange,
                    placeholder = { Text("Type or paste your narration script here…") },
                    minLines = 5,
                    maxLines = 10,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_text_input"),
                )

                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(InlineScriptTags.quickChips, key = { it.second }) { (label, tag) ->
                        AssistChip(
                            onClick = {
                                val current = state.text.trimEnd()
                                val updated = if (current.isEmpty()) "$tag " else "$current $tag "
                                onTextChange(updated)
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            },
                            modifier = Modifier.testTag("studio_tag_${label.lowercase().replace(" ", "_")}"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Real-time text metrics strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricBadge("CHARS", "${metrics.charCount}", Modifier.weight(1f))
                    MetricBadge("WORDS", "${metrics.wordCount}", Modifier.weight(1f))
                    MetricBadge(
                        "EST",
                        String.format(Locale.US, "%.1fs", metrics.estimatedDurationSeconds),
                        Modifier.weight(1f),
                        accent = MintAccent,
                    )
                    MetricBadge("SENTS", "${metrics.sentenceCount}", Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Readability: ${metrics.readingGradeLevel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("TTS Studio Script", state.text))
                                onNotify("Copied script to clipboard")
                            },
                            enabled = state.text.isNotBlank(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("studio_copy_script_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy", style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(
                            onClick = {
                                ShareUtils.shareSubtitleFile(
                                    context = context,
                                    content = state.text,
                                    fileName = "studio_script.txt",
                                    mimeType = "text/plain",
                                )
                            },
                            enabled = state.text.isNotBlank(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("studio_export_script_txt_button"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = MintAccent, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export TXT", style = MaterialTheme.typography.labelSmall, color = MintAccent)
                        }
                    }
                }

                // Pacing target chips (30s Reel, 60s Short, 3m Pod, 10m Ep)
                val pacingTargets = remember {
                    listOf(
                        30 to "30s Reel",
                        60 to "60s Short",
                        180 to "3m Pod",
                        600 to "10m Ep",
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(pacingTargets, key = { it.first }) { (sec, label) ->
                        val selected = targetDurationSeconds == sec
                        FilterChip(
                            selected = selected,
                            onClick = { targetDurationSeconds = if (selected) 0 else sec },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberWarning.copy(alpha = 0.18f),
                                selectedLabelColor = AmberWarning,
                            ),
                            modifier = Modifier.testTag("studio_pacing_target_$sec"),
                        )
                    }
                }
                if (targetDurationSeconds > 0) {
                    val est = metrics.estimatedDurationSeconds.toFloat()
                    val ratio = (est / targetDurationSeconds.toFloat()).coerceAtLeast(0f)
                    val pct = (ratio * 100f).toInt()
                    val barColor = when {
                        ratio > 1.10f -> CoralError
                        ratio >= 0.85f -> MintAccent
                        else -> CyanAccent
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = String.format(Locale.US, "Pacing: %.1fs / %ds (%d%%)", est, targetDurationSeconds, pct),
                            style = MaterialTheme.typography.labelSmall,
                            color = barColor,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = when {
                                ratio > 1.10f -> "Over target"
                                ratio >= 0.85f -> "On target"
                                else -> "Under target"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = barColor,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { ratio.coerceIn(0f, 1f) },
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                }
            }
        }

        // Voice Selection + Tuning Card
        item {
            StudioCard {
                Text(
                    text = "Voice & Expression",
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showVoicePicker = true }
                        .testTag("studio_voice_selector"),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = CyanAccent,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedVoice?.displayName ?: "System Default Voice",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = selectedVoice?.localeTag ?: "en-US",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanAccent,
                            )
                        }
                        IconButton(
                            onClick = { onAuditionVoice(selectedVoice?.id ?: "default") },
                            modifier = Modifier.testTag("studio_audition_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = "Audition selected voice",
                                tint = MintAccent,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Choose voice",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (clonedModels.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Cloned Speaker DSP",
                        style = MaterialTheme.typography.labelMedium,
                        color = MintAccent,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.activeClonedModelId == null,
                                onClick = { onSelectCloneModel(null) },
                                label = { Text("None", maxLines = 1) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("studio_clone_none_chip"),
                            )
                        }
                        items(clonedModels, key = { it.id }) { model ->
                            val selected = state.activeClonedModelId == model.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectCloneModel(if (selected) null else model.id) },
                                label = { Text(model.name, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MintAccent.copy(alpha = 0.18f),
                                    selectedLabelColor = MintAccent,
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("studio_clone_chip_${model.id}"),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                StudioSlider(
                    label = "Speaking Rate",
                    valueText = TextAnalyzer.formatSignedPercent(state.ratePercent),
                    value = state.ratePercent.toFloat(),
                    valueRange = -50f..100f,
                    onValueChange = { onRateChange(it.toInt()) },
                    accentColor = CyanAccent,
                    testTag = "rate_slider",
                )
                StudioSlider(
                    label = "Pitch Shift",
                    valueText = TextAnalyzer.formatSignedHz(state.pitchPercent),
                    value = state.pitchPercent.toFloat(),
                    valueRange = -50f..50f,
                    onValueChange = { onPitchChange(it.toInt()) },
                    accentColor = VioletAccent,
                    testTag = "pitch_slider",
                )
                StudioSlider(
                    label = "Output Gain",
                    valueText = TextAnalyzer.formatSignedPercent(state.volumePercent),
                    value = state.volumePercent.toFloat(),
                    valueRange = -50f..50f,
                    onValueChange = { onVolumeChange(it.toInt()) },
                    accentColor = MintAccent,
                    testTag = "volume_slider",
                )
            }
        }

        // Expressive Emotion DSP (10 AI Drama Modes)
        item {
            val activeEmotion = state.emotionConfig.emotion
            val emoAccent = lineEmotionColor(activeEmotion)
            StudioCard(modifier = Modifier.testTag("single_emotion_card")) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Emotion DSP",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = activeEmotion.shortHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = emoAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LineEmotion.entries) { emo ->
                            val selected = activeEmotion == emo
                            val chipColor = lineEmotionColor(emo)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onEmotionConfigChange(state.emotionConfig.copy(emotion = emo))
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = lineEmotionIcon(emo),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text(emo.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = chipColor.copy(alpha = 0.20f),
                                    selectedLabelColor = chipColor,
                                    selectedLeadingIconColor = chipColor,
                                ),
                                modifier = Modifier.testTag("single_emotion_${emo.id}"),
                            )
                        }
                    }
                    if (activeEmotion != LineEmotion.NEUTRAL) {
                        StudioSlider(
                            label = "Emotion Intensity",
                            valueText = "${state.emotionConfig.clampedIntensity}%",
                            value = state.emotionConfig.clampedIntensity.toFloat(),
                            valueRange = 10f..100f,
                            onValueChange = {
                                onEmotionConfigChange(state.emotionConfig.copy(intensityPercent = it.toInt()))
                            },
                            accentColor = emoAccent,
                            testTag = "single_emotion_intensity_slider",
                        )
                    }
                }
            }
        }

        // Acoustic Voice Filters DSP
        item {
            StudioCard(modifier = Modifier.testTag("single_acoustic_filter_card")) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Acoustic Filter (DSP)",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = state.acousticFilter.shortHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.acousticFilter != AcousticFilter.NONE) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AcousticFilter.entries) { filter ->
                            val selected = state.acousticFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectAcousticFilter(filter) },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.20f),
                                    selectedLabelColor = CyanAccent,
                                ),
                                modifier = Modifier.testTag("single_fx_${filter.id}"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Voice Changer (Morph)",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = state.voiceMorph.bnLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.voiceMorph != VoiceMorphEffect.NONE) VioletAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VoiceMorphEffect.entries) { morph ->
                            val selected = state.voiceMorph == morph
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectVoiceMorph(morph) },
                                label = { Text("${morph.label}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VioletAccent.copy(alpha = 0.20f),
                                    selectedLabelColor = VioletAccent,
                                ),
                                modifier = Modifier.testTag("single_morph_${morph.id}"),
                            )
                        }
                    }
                }
            }
        }

        // Voice Mastering FX & Loudness Normalization
        item {
            MasteringControlsCard(
                selectedPreset = state.masteringPreset,
                selectedLoudness = state.loudnessTarget,
                onSelectPreset = onSelectMasteringPreset,
                onSelectLoudness = onSelectLoudnessTarget,
            )
        }

        // Primary Synthesize CTA
        item {
            val ctaBrush = Brush.horizontalGradient(listOf(CyanAccent, VioletAccent))
            Button(
                onClick = onSynthesize,
                enabled = !state.isSynthesizing && state.text.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = Color(0xFF04101A),
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (!state.isSynthesizing && state.text.isNotBlank()) ctaBrush
                        else Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant,
                                MaterialTheme.colorScheme.surfaceVariant,
                            ),
                        ),
                    )
                    .testTag("synthesize_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.isSynthesizing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Synthesizing Audio…",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = Color(0xFF04101A),
                        )
                        Text(
                            text = "Generate Speech & Subtitles",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF04101A),
                        )
                    }
                }
            }
        }

        // Generated Audio Player + Synced Subtitles
        state.lastResult?.let { result ->
            item {
                AudioPlayerCard(
                    title = "Rendered WAV Master",
                    subtitle = "${result.voiceLabel} · ${result.wordCount} words",
                    audioPath = result.audioPath,
                    durationMs = result.durationMs,
                    peaks = result.waveformPeaks,
                    mixStats = result.mixStats,
                    playback = playback,
                    onTogglePlay = onTogglePlay,
                    onSeek = onSeek,
                    onShareWav = {
                        ShareUtils.shareAudioFile(context, result.audioPath, "TTS Studio Clip")
                    },
                    onShareM4a = { onShareM4a(result.audioPath, "TTS Studio Clip") },
                    onCycleSpeed = onCycleSpeed,
                    onToggleLoop = onToggleLoop,
                )
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Pro Mastering Chain",
                            tint = CyanAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Pro Mastering Chain (DSP)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProMasteringChainPreset.entries.forEach { preset ->
                            OutlinedButton(
                                onClick = { onApplyProMasteringChain(preset) },
                                enabled = !state.isCleaningAudio,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("studio_pro_chain_${preset.id}"),
                            ) {
                                Text(preset.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val title = state.text.trim().lineSequence().firstOrNull()?.take(36).orEmpty().ifBlank { "Studio Episode" }
                                onOpenPodcastExport(title, result.audioPath, result.durationMs, result.cues)
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_podcast_rss_button"),
                        ) {
                            Icon(Icons.Rounded.RssFeed, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("RSS & Chapters", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onApplyFadeAndTail,
                            enabled = !state.isCleaningAudio,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_smooth_fade_button"),
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Smooth Fade", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val title = state.text.trim().lineSequence().firstOrNull()?.take(36).orEmpty().ifBlank { "Studio Clip" }
                                onOpenClipTrimmer(title, result.audioPath, result.durationMs)
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_trim_clip_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Trim Clip", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onCompactSilenceGaps,
                            enabled = !state.isCleaningAudio,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_compact_gaps_button"),
                        ) {
                            Icon(Icons.Rounded.Compress, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compact Gaps", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenBumperStitcher,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_bumpers_button"),
                        ) {
                            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bumpers", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val title = state.text.trim().lineSequence().firstOrNull()?.take(36).orEmpty().ifBlank { "Studio Master" }
                                onOpenPlatformExport(title, result.audioPath)
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_platform_export_button"),
                        ) {
                            Icon(Icons.Rounded.Publish, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export Pack", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenTempoAdjuster,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_tempo_adjuster_button"),
                        ) {
                            Icon(Icons.Rounded.SlowMotionVideo, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tempo DSP", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenStereoPan,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_stereo_pan_button"),
                        ) {
                            Icon(Icons.Rounded.Headphones, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("3D Stereo", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenPlosiveDeBreath,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_plosive_debreath_button"),
                        ) {
                            Icon(Icons.Rounded.Air, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("De-Pop/Breath", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenRoomTone,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_room_tone_button"),
                        ) {
                            Icon(Icons.Rounded.Waves, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Room Tone", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenLoudnessAudit,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_loudness_audit_button"),
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("LUFS Audit", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenSubtitleEditor,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_subtitle_editor_button"),
                        ) {
                            Icon(Icons.Rounded.ClosedCaption, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit SRT", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenAbCompare,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_ab_compare_button"),
                        ) {
                            Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("A/B Compare", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenAutoDucking,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_auto_ducking_button"),
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Auto-Duck", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenBleepMask,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_bleep_mask_button"),
                        ) {
                            Icon(Icons.Rounded.VolumeOff, contentDescription = null, tint = CoralError, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bleep/Mute", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenWatermark,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_watermark_button"),
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Watermark", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenGraphicEq,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_graphic_eq_button"),
                        ) {
                            Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("5-Band EQ", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenCreativeFx,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_creative_fx_button"),
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Creative FX", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenNoiseGate,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_noise_gate_button"),
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Noise Gate", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenExciter,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_exciter_button"),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exciter", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenTeaserCutter,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_teaser_cutter_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Teaser Cut", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenVoiceHumanizer,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_voice_humanizer_button"),
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Humanizer", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenBdAmbience,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("studio_bd_ambience_button"),
                        ) {
                            Icon(Icons.Rounded.Waves, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("BD Ambience", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }

            item {
                FilledTonalButton(
                    onClick = onSendToScenesMp4,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = VioletAccent.copy(alpha = 0.16f),
                        contentColor = VioletAccent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("studio_send_to_scenes_mp4_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MovieCreation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Send to Scenes MP4 (Synced Video)",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            item {
                AudioCleanupCard(
                    audioPath = result.audioPath,
                    durationMs = result.durationMs,
                    isProcessing = state.isCleaningAudio,
                    hasOriginalBackup = state.originalAudioPath != null,
                    onApplyCleanup = onApplyCleanup,
                    onAutoTrimSilence = onAutoTrimSilence,
                    onRestoreOriginal = onRestoreOriginalAudio,
                )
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

    if (showVoicePicker) {
        VoicePickerSheet(
            voices = voices,
            selectedVoiceId = state.selectedVoiceId,
            onSelect = { onSelectVoice(it.id) },
            onAudition = { onAuditionVoice(it.id) },
            onDismiss = { showVoicePicker = false },
        )
    }

    if (showSavePresetDialog) {
        SavePresetDialog(
            onSave = { name, desc ->
                onSavePreset(name, desc)
                showSavePresetDialog = false
            },
            onDismiss = { showSavePresetDialog = false },
        )
    }

    editingPreset?.let { preset ->
        var editName by remember(preset.id) { mutableStateOf(preset.name) }
        var editDesc by remember(preset.id) { mutableStateOf(preset.description) }
        var overwriteTuning by remember(preset.id) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { editingPreset = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Manage Custom Preset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Preset name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_preset_name_input"),
                    )
                    OutlinedTextField(
                        value = editDesc,
                        onValueChange = { editDesc = it },
                        label = { Text("Description") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("edit_preset_desc_input"),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { overwriteTuning = !overwriteTuning },
                    ) {
                        Checkbox(
                            checked = overwriteTuning,
                            onCheckedChange = { overwriteTuning = it },
                            modifier = Modifier.testTag("edit_preset_overwrite_checkbox"),
                        )
                        Text(
                            text = "Overwrite with current voice & sliders",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(
                            onClick = {
                                onDuplicatePreset(preset.id)
                                editingPreset = null
                            },
                            modifier = Modifier.testTag("duplicate_preset_button"),
                        ) {
                            Text("Duplicate")
                        }
                        TextButton(
                            onClick = {
                                onDeletePreset(preset.id)
                                editingPreset = null
                            },
                            modifier = Modifier.testTag("dialog_delete_preset_button"),
                        ) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdatePreset(preset.id, editName, editDesc, overwriteTuning)
                        editingPreset = null
                    },
                    enabled = editName.isNotBlank(),
                    modifier = Modifier.testTag("save_edited_preset_button"),
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPreset = null }) { Text("Cancel") }
            },
        )
    }

    if (showImportPresetDialog) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportPresetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Import Preset Share Code") },
            text = {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it },
                    label = { Text("Paste TTSP1:... code") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("import_preset_code_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportPresetCode(codeInput)
                        showImportPresetDialog = false
                    },
                    enabled = codeInput.isNotBlank(),
                    modifier = Modifier.testTag("confirm_import_preset_code"),
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportPresetDialog = false }) { Text("Cancel") }
            },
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

    if (showAiSheet) {
        AiScriptAssistantSheet(
            isDialogue = false,
            hasExistingScript = state.text.isNotBlank(),
            isBusy = state.isAiBusy,
            onGenerate = { topic, tone, lang, _ ->
                onAiGenerateScript(topic, tone, lang) { showAiSheet = false }
            },
            onRewrite = { instr ->
                onAiRewriteScript(instr) { showAiSheet = false }
            },
            onTranslate = { lang ->
                onAiTranslateScript(lang) { showAiSheet = false }
            },
            onDismiss = { showAiSheet = false },
        )
    }

    if (showDialectSheet) {
        DialectConverterSheet(
            isBusy = state.isAiBusy,
            onDismiss = { showDialectSheet = false },
            onConvert = { dialect ->
                onAiConvertDialect(dialect) { showDialectSheet = false }
            },
        )
    }
}

@Composable
private fun MetricBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = CyanAccent,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SavePresetDialog(
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Save Custom Preset") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Preset name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("preset_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name, description) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_save_preset"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
