package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AcousticFilter
import com.example.engine.DialogueCastPreset
import com.example.engine.VoiceMorphEffect
import com.example.engine.DialogueLine
import com.example.engine.DramaAmbienceBed
import com.example.engine.DramaSfxSting
import com.example.engine.LineEmotion
import com.example.engine.TextAnalyzer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

val DialogueSpeakerPalette = listOf(CyanAccent, MintAccent, VioletAccent, AmberWarning)

/**
 * Character Cast deck showing each speaker's assigned neural/custom voice preset,
 * prosody signature, one-tap audition, and quick "+ Add Speaker" control.
 */
@Composable
fun DialogueCastCard(
    speakers: List<String>,
    speakerPresets: Map<String, DialogueCastPreset>,
    fallbackLabelFor: (String) -> String,
    onPickSpeakerPreset: (String) -> Unit,
    onAuditionSpeaker: (String) -> Unit,
    onAddSpeaker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StudioCard(modifier = modifier) {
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
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Voice Cast (${speakers.size})",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            TextButton(
                onClick = onAddSpeaker,
                modifier = Modifier.testTag("dialogue_add_speaker_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Speaker")
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            speakers.forEachIndexed { idx, speaker ->
                val color = DialogueSpeakerPalette[idx % DialogueSpeakerPalette.size]
                val preset = speakerPresets[speaker]
                val initials = speaker.trim().take(2).uppercase().ifBlank { "SP" }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPickSpeakerPreset(speaker) }
                        .testTag("speaker_cast_$speaker"),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, color.copy(alpha = 0.42f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = color,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = speaker,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = color,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = color.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = preset?.sourceTag ?: "Device",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                        color = color,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            Text(
                                text = preset?.let { "${it.displayName} · ${it.localeTag}" } ?: fallbackLabelFor(speaker),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (preset != null && (preset.ratePercent != 0 || preset.pitchPercent != 0)) {
                                Text(
                                    text = "Rate ${TextAnalyzer.formatSignedPercent(preset.ratePercent)} · Pitch ${TextAnalyzer.formatSignedHz(preset.pitchPercent)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = { onAuditionSpeaker(speaker) },
                            modifier = Modifier.testTag("speaker_audition_$speaker"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Audition $speaker voice",
                                tint = color,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Alternating conversation turn bubble representing one spoken line in the dialogue lab,
 * indented left/right by speaker slot with inline emotion chip, editable text, and live preview.
 */
@Composable
fun DialogueTurnBubble(
    line: DialogueLine,
    turnIndex: Int,
    totalTurns: Int,
    speakerIndex: Int,
    speakers: List<String>,
    presetLabel: String,
    isPreviewing: Boolean,
    onTextChange: (String) -> Unit,
    onCycleSpeaker: () -> Unit,
    onSelectEmotion: (LineEmotion) -> Unit,
    onUpdatePacing: (ratePercent: Int, pitchPercent: Int, pauseAfterMs: Int) -> Unit = { _, _, _ -> },
    onPickTurnVoice: (() -> Unit)? = null,
    onClearTurnVoiceOverride: () -> Unit = {},
    voiceOverrideLabel: String? = null,
    onSelectLineSfx: (DramaSfxSting) -> Unit = {},
    onSelectLineScene: (DramaAmbienceBed) -> Unit = {},
    onPreviewLineSfx: (DramaSfxSting) -> Unit = {},
    onPreviewLineScene: (DramaAmbienceBed) -> Unit = {},
    onSelectAcousticFilter: (AcousticFilter) -> Unit = {},
    onSelectVoiceMorph: (VoiceMorphEffect) -> Unit = {},
    onPreviewTurn: () -> Unit,
    onMoveTurn: (Int) -> Unit,
    onDeleteTurn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = DialogueSpeakerPalette[speakerIndex % DialogueSpeakerPalette.size]
    val alignEnd = speakerIndex % 2 == 1
    var textDraft by remember(turnIndex, line.text) { mutableStateOf(line.text) }
    var showPacingDrawer by remember(turnIndex) { mutableStateOf(false) }
    val activeLineSfx = remember(line.sfxStingId) { DramaSfxSting.fromId(line.sfxStingId) }
    val activeLineScene = remember(line.sceneAmbienceId) { DramaAmbienceBed.fromId(line.sceneAmbienceId) }
    val hasPacingOverride = line.ratePercent != 0 || line.pitchPercent != 0 || line.pauseAfterMs != 350 ||
        activeLineSfx != DramaSfxSting.NONE || activeLineScene != DramaAmbienceBed.NONE ||
        line.acousticFilter != AcousticFilter.NONE || line.voiceMorph != VoiceMorphEffect.NONE
    val hasVoiceOverride = !line.customVoiceOverrideId.isNullOrBlank()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = if (alignEnd) 26.dp else 0.dp,
                end = if (alignEnd) 0.dp else 26.dp,
            ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dialogue_turn_${turnIndex}"),
            shape = RoundedCornerShape(
                topStart = if (alignEnd) 16.dp else 6.dp,
                topEnd = if (alignEnd) 6.dp else 16.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp,
            ),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            tonalElevation = 1.dp,
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                // Header: Turn number, speaker cycle chip, preview / move / delete
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = speakers.size > 1, onClick = onCycleSpeaker)
                            .padding(end = 6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${turnIndex + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = accent,
                            )
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = line.speaker,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (speakers.size > 1) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapHoriz,
                                        contentDescription = "Switch speaker",
                                        tint = accent.copy(alpha = 0.7f),
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            Text(
                                text = presetLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPreviewTurn,
                            enabled = line.text.isNotBlank() && !isPreviewing,
                            modifier = Modifier.testTag("dialogue_preview_turn_$turnIndex"),
                        ) {
                            if (isPreviewing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = accent,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = "Preview turn",
                                    tint = accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { onMoveTurn(-1) },
                            enabled = turnIndex > 0,
                        ) {
                            Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = "Move turn up",
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        IconButton(
                            onClick = { onMoveTurn(1) },
                            enabled = turnIndex < totalTurns - 1,
                        ) {
                            Icon(
                                Icons.Rounded.ArrowDownward,
                                contentDescription = "Move turn down",
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        IconButton(onClick = onDeleteTurn) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete turn",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = textDraft,
                    onValueChange = {
                        textDraft = it
                        onTextChange(it)
                    },
                    placeholder = { Text("Enter dialogue line…") },
                    minLines = 1,
                    maxLines = 4,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Compact inline emotion selector chips for each spoken turn
                LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(LineEmotion.entries, key = { it.id }) { emo ->
                        val selected = line.emotionConfig.emotion == emo
                        val emoColor = lineEmotionColor(emo)
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectEmotion(emo) },
                            label = { Text(emo.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    imageVector = lineEmotionIcon(emo),
                                    contentDescription = null,
                                    tint = if (selected) emoColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = emoColor.copy(alpha = 0.20f),
                                selectedLabelColor = emoColor,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                selectedBorderColor = emoColor.copy(alpha = 0.65f),
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Compact Voice & Pacing summary strip + expand toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val summaryParts = buildList {
                        if (hasVoiceOverride) add("Custom Voice")
                        if (activeLineScene != DramaAmbienceBed.NONE) add("Scene: ${activeLineScene.label.substringBefore(" ·")}")
                        if (activeLineSfx != DramaSfxSting.NONE) add("SFX: ${activeLineSfx.label.substringBefore(" ·")}")
                        if (line.ratePercent != 0) add("Rate ${TextAnalyzer.formatSignedPercent(line.ratePercent)}")
                        if (line.pitchPercent != 0) add("Pitch ${TextAnalyzer.formatSignedHz(line.pitchPercent)}")
                        add("Pause ${line.pauseAfterMs}ms")
                    }
                    Text(
                        text = summaryParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = if (hasVoiceOverride || hasPacingOverride) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { showPacingDrawer = !showPacingDrawer },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dialogue_tune_turn_$turnIndex"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = if (showPacingDrawer || hasPacingOverride || hasVoiceOverride) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showPacingDrawer) "Hide" else "Voice & Pace",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showPacingDrawer || hasPacingOverride || hasVoiceOverride) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                AnimatedVisibility(visible = showPacingDrawer) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Per-line voice override control
                        if (onPickTurnVoice != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Line Voice Override",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = voiceOverrideLabel ?: "Speaker Default ($presetLabel)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (hasVoiceOverride) AmberWarning else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (hasVoiceOverride) {
                                        TextButton(
                                            onClick = onClearTurnVoiceOverride,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("dialogue_reset_voice_turn_$turnIndex"),
                                        ) {
                                            Text("Reset", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = onPickTurnVoice,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("dialogue_pick_voice_turn_$turnIndex"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RecordVoiceOver,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Change", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        // Quick pause cadence chips
                        val pausePresets = remember {
                            listOf(
                                150 to "Tight 150ms",
                                350 to "Natural 350ms",
                                700 to "Beat 700ms",
                                1200 to "Dramatic 1.2s",
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(pausePresets, key = { it.first }) { (ms, label) ->
                                val selected = line.pauseAfterMs == ms
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdatePacing(line.ratePercent, line.pitchPercent, ms) },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MintAccent.copy(alpha = 0.18f),
                                        selectedLabelColor = MintAccent,
                                    ),
                                    modifier = Modifier.testTag("dialogue_pause_${turnIndex}_$ms"),
                                )
                            }
                        }

                        StudioSlider(
                            label = "Line Rate Offset",
                            valueText = TextAnalyzer.formatSignedPercent(line.ratePercent),
                            value = line.ratePercent.toFloat(),
                            valueRange = -50f..100f,
                            onValueChange = { onUpdatePacing(it.toInt(), line.pitchPercent, line.pauseAfterMs) },
                            accentColor = CyanAccent,
                            testTag = "dialogue_rate_slider_$turnIndex",
                        )
                        StudioSlider(
                            label = "Line Pitch Offset",
                            valueText = TextAnalyzer.formatSignedHz(line.pitchPercent),
                            value = line.pitchPercent.toFloat(),
                            valueRange = -50f..50f,
                            onValueChange = { onUpdatePacing(line.ratePercent, it.toInt(), line.pauseAfterMs) },
                            accentColor = VioletAccent,
                            testTag = "dialogue_pitch_slider_$turnIndex",
                        )
                        StudioSlider(
                            label = "Pause After Line",
                            valueText = "${line.pauseAfterMs} ms",
                            value = line.pauseAfterMs.toFloat(),
                            valueRange = 0f..2500f,
                            onValueChange = { onUpdatePacing(line.ratePercent, line.pitchPercent, (it / 50f).toInt() * 50) },
                            accentColor = MintAccent,
                            testTag = "dialogue_pause_slider_$turnIndex",
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Switch Scene Ambience (এই লাইনের দৃশ্য পরিবর্তন)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(DramaAmbienceBed.entries, key = { "scene_${turnIndex}_${it.id}" }) { bed ->
                                val selected = activeLineScene == bed
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onSelectLineScene(bed)
                                        if (bed != DramaAmbienceBed.NONE) onPreviewLineScene(bed)
                                    },
                                    label = { Text(bed.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MintAccent.copy(alpha = 0.2f),
                                        selectedLabelColor = MintAccent,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }

                        Text(
                            text = "Line SFX Cue (এই লাইনের শুরুতে SFX)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(DramaSfxSting.entries, key = { "sfx_${turnIndex}_${it.id}" }) { sting ->
                                val selected = activeLineSfx == sting
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onSelectLineSfx(sting)
                                        if (sting != DramaSfxSting.NONE) onPreviewLineSfx(sting)
                                    },
                                    label = { Text(sting.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VioletAccent.copy(alpha = 0.2f),
                                        selectedLabelColor = VioletAccent,
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }

                        Text(
                            text = "Acoustic Voice Filter (ফোন / রেডিও / ইকো)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(AcousticFilter.entries, key = { "fx_${turnIndex}_${it.id}" }) { filter ->
                                val selected = line.acousticFilter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectAcousticFilter(filter) },
                                    label = { Text(filter.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                        selectedLabelColor = CyanAccent,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dialogue_fx_${turnIndex}_${filter.id}"),
                                )
                            }
                        }

                        Text(
                            text = "Voice Changer (ভূত / রোবট / শিশু / ফিসফিসানি)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(VoiceMorphEffect.entries, key = { "morph_${turnIndex}_${it.id}" }) { morph ->
                                val selected = line.voiceMorph == morph
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectVoiceMorph(morph) },
                                    label = { Text(morph.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VioletAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = VioletAccent,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dialogue_morph_${turnIndex}_${morph.id}"),
                                )
                            }
                        }

                        if (hasPacingOverride) {
                            TextButton(
                                onClick = { onUpdatePacing(0, 0, 350) },
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("dialogue_reset_pacing_turn_$turnIndex"),
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset Pacing", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive composer for appending new turns while automatically alternating
 * between cast speakers so users can script conversations rapidly.
 */
@Composable
fun AlternatingTurnComposer(
    speakers: List<String>,
    nextSpeaker: String,
    nextSpeakerPresetLabel: String,
    nextSpeakerColor: Color,
    onSelectNextSpeaker: (String) -> Unit,
    onAddTurn: (speaker: String, text: String, emotion: LineEmotion, ratePercent: Int, pauseAfterMs: Int) -> Unit,
    onAutoAlternateAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember { mutableStateOf("") }
    var selectedEmotion by remember { mutableStateOf(LineEmotion.NEUTRAL) }
    var selectedRate by remember { mutableIntStateOf(0) }
    var selectedPauseMs by remember { mutableIntStateOf(350) }

    StudioCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "NEXT ALTERNATING TURN",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = nextSpeakerColor,
                )
                Text(
                    text = "$nextSpeaker · $nextSpeakerPresetLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (speakers.size >= 2) {
                TextButton(
                    onClick = onAutoAlternateAll,
                    modifier = Modifier.testTag("dialogue_auto_alternate_button"),
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Alternate All")
                }
            }
        }

        if (speakers.size >= 2) {
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(speakers.size) { idx ->
                    val name = speakers[idx]
                    val col = DialogueSpeakerPalette[idx % DialogueSpeakerPalette.size]
                    val selected = name == nextSpeaker
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectNextSpeaker(name) },
                        label = { Text(name, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = col.copy(alpha = 0.22f),
                            selectedLabelColor = col,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = col.copy(alpha = 0.7f),
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(LineEmotion.entries, key = { it.id }) { emo ->
                val selected = selectedEmotion == emo
                val emoColor = lineEmotionColor(emo)
                FilterChip(
                    selected = selected,
                    onClick = { selectedEmotion = emo },
                    label = { Text(emo.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    leadingIcon = {
                        Icon(
                            imageVector = lineEmotionIcon(emo),
                            contentDescription = null,
                            tint = if (selected) emoColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = emoColor.copy(alpha = 0.20f),
                        selectedLabelColor = emoColor,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Quick pacing selector for newly appended alternating turns
        val rateChips = remember { listOf(-15 to "Slow -15%", 0 to "Normal", 15 to "Brisk +15%") }
        val pauseChips = remember { listOf(150 to "150ms", 350 to "350ms", 700 to "700ms", 1200 to "1.2s") }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(rateChips, key = { "r_${it.first}" }) { (r, label) ->
                FilterChip(
                    selected = selectedRate == r,
                    onClick = { selectedRate = r },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                        selectedLabelColor = CyanAccent,
                    ),
                )
            }
            items(pauseChips, key = { "p_${it.first}" }) { (ms, label) ->
                FilterChip(
                    selected = selectedPauseMs == ms,
                    onClick = { selectedPauseMs = ms },
                    label = { Text("Gap $label", style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MintAccent.copy(alpha = 0.18f),
                        selectedLabelColor = MintAccent,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Type ${nextSpeaker}'s next line…") },
                minLines = 1,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = nextSpeakerColor,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("dialogue_composer_input"),
            )
            Button(
                onClick = {
                    val cleaned = draft.trim()
                    if (cleaned.isNotEmpty()) {
                        onAddTurn(nextSpeaker, cleaned, selectedEmotion, selectedRate, selectedPauseMs)
                        draft = ""
                        selectedEmotion = LineEmotion.NEUTRAL
                    }
                },
                enabled = draft.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = nextSpeakerColor,
                    contentColor = Color(0xFF06151C),
                ),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("dialogue_add_turn_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Add turn", modifier = Modifier.size(18.dp))
            }
        }
    }
}
