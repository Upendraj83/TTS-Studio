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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.engine.AudioCleanupConfig
import com.example.engine.ClonedSpeakerModel
import com.example.engine.DeviceVoiceInfo
import com.example.engine.LoudnessTarget
import com.example.engine.MasteringPreset
import com.example.engine.PlaybackState
import com.example.engine.PresetShareCodec
import com.example.engine.TextAnalyzer
import com.example.engine.VoicePreset
import com.example.ui.SingleStudioUiState
import com.example.ui.components.AiScriptAssistantSheet
import com.example.ui.components.AudioCleanupCard
import com.example.ui.components.AudioPlayerCard
import com.example.ui.components.MasteringControlsCard
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSlider
import com.example.ui.components.SubtitlePanel
import com.example.ui.components.VoicePickerSheet
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showVoicePicker by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var showImportPresetDialog by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }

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

                // Offline shareable preset code strip (TTSP1:...)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                        onClick = { showImportPresetDialog = true },
                        modifier = Modifier.testTag("import_preset_code_button"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Import Code", style = MaterialTheme.typography.labelMedium)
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

                Spacer(modifier = Modifier.height(10.dp))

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
                Text(
                    text = "Readability: ${metrics.readingGradeLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
