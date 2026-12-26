package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.engine.ClonedSpeakerModel
import com.example.engine.DeviceVoiceInfo
import com.example.engine.DialogueCastPreset
import com.example.engine.DialogueLine
import com.example.engine.DialogueTemplates
import com.example.engine.LineEmotionConfig
import com.example.engine.LoudnessTarget
import com.example.engine.MasteringPreset
import com.example.engine.NeuralVoiceProfile
import com.example.engine.PlaybackState
import com.example.engine.TextAnalyzer
import com.example.engine.VoiceDirectoryCatalog
import com.example.engine.VoicePreset
import com.example.ui.DialogueLabUiState
import com.example.ui.components.AiScriptAssistantSheet
import com.example.ui.components.AlternatingTurnComposer
import com.example.ui.components.AudioPlayerCard
import com.example.ui.components.CastPresetPickerSheet
import com.example.ui.components.DialogueCastCard
import com.example.ui.components.DialogueSpeakerPalette
import com.example.ui.components.DialogueTurnBubble
import com.example.ui.components.MasteringControlsCard
import com.example.ui.components.StudioCard
import com.example.ui.components.SubtitlePanel
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var editorMode by remember { mutableIntStateOf(0) } // 0 = Conversation Turns, 1 = Raw Script
    var pickerSpeaker by remember { mutableStateOf<String?>(null) }
    var showAddSpeakerDialog by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }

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
            // Visual Alternating Turn Bubbles
            itemsIndexed(parsedLines, key = { idx, _ -> "dialogue_turn_key_$idx" }) { idx, line ->
                val speakerIdx = speakers.indexOf(line.speaker).coerceAtLeast(0)
                val presetLabel = state.speakerPresets[line.speaker]?.displayName
                    ?: voices.firstOrNull { it.id == (state.speakerVoices[line.speaker] ?: defaultVoiceId) }?.displayName
                    ?: "System Default"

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
                            voiceId = state.speakerPresets[nextName]?.voiceId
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
                    onAddTurn = { speaker, text, emotion ->
                        val newLine = DialogueLine(
                            id = UUID.randomUUID().toString(),
                            speaker = speaker,
                            text = text,
                            voiceId = state.speakerPresets[speaker]?.voiceId
                                ?: state.speakerVoices[speaker]
                                ?: defaultVoiceId,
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
                                    voiceId = state.speakerPresets[targetSpeaker]?.voiceId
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
        )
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
}
