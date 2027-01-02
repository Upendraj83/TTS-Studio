package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SentimentNeutral
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProjectLineEntity
import com.example.engine.DramaSfxSting
import com.example.engine.EmotionModulation
import com.example.engine.LineEmotion
import com.example.engine.LineEmotionConfig
import com.example.engine.LineMasteringStage
import com.example.engine.TextAnalyzer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

fun lineEmotionColor(emotion: LineEmotion): Color = when (emotion) {
    LineEmotion.NEUTRAL -> MintAccent
    LineEmotion.JOY -> AmberWarning
    LineEmotion.ANGER -> CoralError
    LineEmotion.SADNESS -> CyanAccent
    LineEmotion.WHISPER -> VioletAccent
    LineEmotion.FEAR -> VioletAccent
    LineEmotion.HEARTBREAK -> CoralError
    LineEmotion.SUSPENSE -> CyanAccent
    LineEmotion.HEROIC -> MintAccent
    LineEmotion.SHOUT -> AmberWarning
}

fun lineEmotionIcon(emotion: LineEmotion): ImageVector = when (emotion) {
    LineEmotion.NEUTRAL -> Icons.Rounded.SentimentNeutral
    LineEmotion.JOY -> Icons.Rounded.SentimentSatisfied
    LineEmotion.ANGER -> Icons.Rounded.LocalFireDepartment
    LineEmotion.SADNESS -> Icons.Rounded.WaterDrop
    LineEmotion.WHISPER -> Icons.Rounded.Air
    LineEmotion.FEAR -> Icons.Rounded.Bolt
    LineEmotion.HEARTBREAK -> Icons.Rounded.HeartBroken
    LineEmotion.SUSPENSE -> Icons.Rounded.Visibility
    LineEmotion.HEROIC -> Icons.Rounded.Shield
    LineEmotion.SHOUT -> Icons.Rounded.Campaign
}

/**
 * Interactive timeline mixer block featuring direct emotional modulation chips
 * (Joy, Anger, Sadness, Whisper, Neutral), intensity & pacing sliders, one-tap
 * line preview rendering, and expandable pitch/volume fine tuning.
 */
@Composable
fun TimelineMixerBlock(
    line: ProjectLineEntity,
    lineIndex: Int,
    totalLines: Int,
    voiceLabel: String,
    emotionConfig: LineEmotionConfig,
    masteringStage: LineMasteringStage = LineMasteringStage(),
    sfxSting: DramaSfxSting = DramaSfxSting.NONE,
    isPreviewing: Boolean,
    onUpdateLine: (ProjectLineEntity) -> Unit,
    onUpdateEmotion: (LineEmotionConfig) -> Unit,
    onUpdateMasteringStage: (LineMasteringStage) -> Unit = {},
    onUpdateSfxSting: (DramaSfxSting) -> Unit = {},
    onPreviewSfxSting: (DramaSfxSting) -> Unit = {},
    onPreviewLine: () -> Unit,
    onTogglePlayTake: (String) -> Unit,
    onPickVoice: () -> Unit,
    onMoveLine: (Int) -> Unit,
    onDuplicateLine: () -> Unit,
    onDeleteLine: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var speakerDraft by remember(line.id, line.speaker) { mutableStateOf(line.speaker) }
    var textDraft by remember(line.id, line.text) { mutableStateOf(line.text) }
    var showFineTuning by remember(line.id) { mutableStateOf(false) }

    val emotionAccent by animateColorAsState(
        targetValue = lineEmotionColor(emotionConfig.emotion),
        label = "lineEmotionAccent",
    )

    val effRate = EmotionModulation.effectiveRatePercent(line.ratePercent, emotionConfig)
    val effPitch = EmotionModulation.effectivePitchPercent(line.pitchPercent, emotionConfig)
    val effVol = EmotionModulation.effectiveVolumePercent(line.volumePercent, emotionConfig)

    val hasCustomPacingOrEmotion = emotionConfig.emotion != LineEmotion.NEUTRAL ||
        line.ratePercent != 0 ||
        line.pitchPercent != 0 ||
        line.volumePercent != 0 ||
        line.pauseAfterMs != 350 ||
        masteringStage.isActive

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("timeline_block_${line.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (emotionConfig.emotion != LineEmotion.NEUTRAL) {
                emotionAccent.copy(alpha = 0.50f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Accent bar + line index + emotion pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(emotionAccent),
                    )
                    Text(
                        text = "BLOCK #${lineIndex + 1}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = emotionAccent,
                    )
                    if (line.renderedDurationMs > 0L) {
                        Text(
                            text = TextAnalyzer.formatShortDuration(line.renderedDurationMs),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (hasCustomPacingOrEmotion) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = emotionAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, emotionAccent.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = "${emotionConfig.emotion.label} · ${if (emotionConfig.emotion == LineEmotion.NEUTRAL) "Flat" else "${emotionConfig.clampedIntensity}%"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = emotionAccent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Speaker + Preview / Play / Delete Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = speakerDraft,
                    onValueChange = {
                        speakerDraft = it
                        onUpdateLine(line.copy(speaker = it))
                    },
                    label = { Text("Speaker") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        if (!line.renderedTakePath.isNullOrBlank() && line.text.isNotBlank() && !isPreviewing) {
                            onPreviewLine()
                        } else if (line.text.isNotBlank() && !isPreviewing) {
                            onPreviewLine()
                        }
                    },
                    enabled = line.text.isNotBlank() && !isPreviewing,
                    modifier = Modifier.testTag("timeline_preview_${line.id}"),
                ) {
                    if (isPreviewing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = emotionAccent,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Render & preview line with emotion",
                            tint = emotionAccent,
                        )
                    }
                }
                if (!line.renderedTakePath.isNullOrBlank()) {
                    IconButton(
                        onClick = { onTogglePlayTake(line.renderedTakePath) },
                        modifier = Modifier.testTag("timeline_play_take_${line.id}"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play saved take", tint = MintAccent)
                    }
                }
                IconButton(
                    onClick = onDeleteLine,
                    modifier = Modifier.testTag("timeline_delete_${line.id}"),
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete line",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Line text input
            OutlinedTextField(
                value = textDraft,
                onValueChange = {
                    textDraft = it
                    onUpdateLine(line.copy(text = it))
                },
                placeholder = { Text("Line text…") },
                minLines = 2,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedBorderColor = emotionAccent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Direct Emotional Modulation Selector Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "EMOTION MODULATION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = emotionConfig.emotion.shortHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = emotionAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(LineEmotion.entries, key = { it.id }) { emotion ->
                    val selected = emotionConfig.emotion == emotion
                    val chipColor = lineEmotionColor(emotion)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onUpdateEmotion(emotionConfig.copy(emotion = emotion))
                        },
                        label = { Text(emotion.label, maxLines = 1) },
                        leadingIcon = {
                            Icon(
                                imageVector = lineEmotionIcon(emotion),
                                contentDescription = null,
                                tint = if (selected) chipColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = chipColor.copy(alpha = 0.20f),
                            selectedLabelColor = chipColor,
                            selectedLeadingIconColor = chipColor,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = chipColor.copy(alpha = 0.65f),
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier.testTag("timeline_emotion_${emotion.id}_${line.id}"),
                    )
                }
            }

            // Intensity slider directly visible when a non-neutral emotion is active
            AnimatedVisibility(visible = emotionConfig.emotion != LineEmotion.NEUTRAL) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                ) {
                    CompactMixerSlider(
                        label = "${emotionConfig.emotion.label} Intensity",
                        valueText = "${emotionConfig.clampedIntensity}%",
                        value = emotionConfig.clampedIntensity.toFloat(),
                        valueRange = 0f..100f,
                        accent = emotionAccent,
                        onValueChange = {
                            onUpdateEmotion(emotionConfig.copy(intensityPercent = it.toInt()))
                        },
                        testTag = "timeline_intensity_${line.id}",
                    )
                    Text(
                        text = "Effective: Rate ${TextAnalyzer.formatSignedPercent(effRate)} · Pitch ${TextAnalyzer.formatSignedHz(effPitch)} · Vol ${TextAnalyzer.formatSignedPercent(effVol)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Direct Pacing Sliders inside every timeline mixer block
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "PACING & TIMING",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = CyanAccent,
                        )
                    }
                    CompactMixerSlider(
                        label = "Speech Pace",
                        valueText = TextAnalyzer.formatSignedPercent(line.ratePercent),
                        value = line.ratePercent.toFloat(),
                        valueRange = -50f..100f,
                        accent = CyanAccent,
                        onValueChange = { onUpdateLine(line.copy(ratePercent = it.toInt())) },
                        testTag = "timeline_pace_${line.id}",
                    )
                    CompactMixerSlider(
                        label = "Pause After",
                        valueText = "${line.pauseAfterMs}ms",
                        value = line.pauseAfterMs.toFloat(),
                        valueRange = 0f..2000f,
                        accent = MintAccent,
                        onValueChange = { onUpdateLine(line.copy(pauseAfterMs = it.toInt())) },
                        testTag = "timeline_pause_${line.id}",
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Broadcast Parametric EQ & Reverb / Echo Impulse Response Stage
            LineMasteringStagePanel(
                lineId = line.id,
                stage = masteringStage,
                onUpdateStage = onUpdateMasteringStage,
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Per-line Drama SFX Sting Cue (triggers right before this line)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "LINE SFX CUE${if (sfxSting != DramaSfxSting.NONE) " · ${sfxSting.label.uppercase()}" else ""}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (sfxSting != DramaSfxSting.NONE) CoralError else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DramaSfxSting.entries) { sting ->
                        val selected = sfxSting == sting
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdateSfxSting(sting)
                                if (sting != DramaSfxSting.NONE) onPreviewSfxSting(sting)
                            },
                            label = { Text(sting.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CoralError.copy(alpha = 0.20f),
                                selectedLabelColor = CoralError,
                            ),
                            modifier = Modifier.testTag("timeline_sfx_${line.id}_${sting.id}"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Voice Picker + Order / Duplicate / Fine Pitch & Volume Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .minimumInteractiveComponentSize()
                        .clickable { onPickVoice() },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = voiceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onMoveLine(-1) },
                        enabled = lineIndex > 0,
                    ) {
                        Icon(
                            Icons.Rounded.ArrowUpward,
                            contentDescription = "Move line up",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = { onMoveLine(1) },
                        enabled = lineIndex in 0 until (totalLines - 1),
                    ) {
                        Icon(
                            Icons.Rounded.ArrowDownward,
                            contentDescription = "Move line down",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(onClick = onDuplicateLine) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Duplicate line",
                            tint = CyanAccent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(onClick = { showFineTuning = !showFineTuning }) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Toggle pitch and volume tuning",
                            tint = if (showFineTuning) VioletAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showFineTuning) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    CompactMixerSlider(
                        label = "Base Pitch",
                        valueText = TextAnalyzer.formatSignedHz(line.pitchPercent),
                        value = line.pitchPercent.toFloat(),
                        valueRange = -50f..50f,
                        accent = VioletAccent,
                        onValueChange = { onUpdateLine(line.copy(pitchPercent = it.toInt())) },
                        testTag = "timeline_pitch_${line.id}",
                    )
                    CompactMixerSlider(
                        label = "Line Gain",
                        valueText = TextAnalyzer.formatSignedPercent(line.volumePercent),
                        value = line.volumePercent.toFloat(),
                        valueRange = -50f..50f,
                        accent = AmberWarning,
                        onValueChange = { onUpdateLine(line.copy(volumePercent = it.toInt())) },
                        testTag = "timeline_volume_${line.id}",
                    )
                    if (hasCustomPacingOrEmotion) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onUpdateEmotion(LineEmotionConfig(LineEmotion.NEUTRAL, 70))
                                    onUpdateLine(
                                        line.copy(
                                            ratePercent = 0,
                                            pitchPercent = 0,
                                            volumePercent = 0,
                                            pauseAfterMs = 350,
                                        ),
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reset Emotion & Pacing",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMixerSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
    }
}
