package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProjectLineEntity
import com.example.engine.LineEmotion
import com.example.engine.LineEmotionConfig
import com.example.engine.PlaybackState
import com.example.engine.TextAnalyzer
import com.example.engine.TimelineSubtitleBuilder
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import kotlin.math.roundToInt

/**
 * Interactive multi-track timeline scrubber with:
 *  - Duration-proportional emotion-coded line blocks
 *  - Tap-to-jump playback + draggable scrubber playhead
 *  - Inline pause-gap chips between lines (tap to adjust gap 0–2500ms)
 *  - Undo / Redo timeline history buttons
 *  - Optional A/B Raw vs Mastered mix toggle
 */
@Composable
fun TimelineOverviewScrubber(
    lines: List<ProjectLineEntity>,
    lineEmotions: Map<String, LineEmotionConfig>,
    activeMixPath: String?,
    hasRawMix: Boolean,
    abModeRaw: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    playback: PlaybackState,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleAbMix: (Boolean) -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onJumpToLine: (ProjectLineEntity) -> Unit,
    onUpdatePauseGap: (ProjectLineEntity, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeLines = remember(lines) { lines.sortedBy { it.orderIndex } }
    val timelineCues = remember(activeLines, lineEmotions) {
        TimelineSubtitleBuilder.buildFromProjectTimeline(activeLines, lineEmotions)
    }
    val totalMs = timelineCues.totalDurationMs.coerceAtLeast(1000L)
    val isPlayingMix = activeMixPath != null && playback.activePath == activeMixPath
    val playFraction = if (isPlayingMix && playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    var gapEditLine by remember { mutableStateOf<ProjectLineEntity?>(null) }
    val matchingLineTakePath = remember(activeLines, playback.activePath) {
        val active = playback.activePath ?: return@remember null
        activeLines.firstOrNull { it.renderedTakePath == active }?.renderedTakePath
    }
    val timelineAudioPath = when {
        isPlayingMix -> activeMixPath
        matchingLineTakePath != null -> matchingLineTakePath
        else -> activeMixPath
    }
    val isTimelineAudioActive = timelineAudioPath != null && playback.activePath == timelineAudioPath
    val isTimelinePlaying = isTimelineAudioActive && playback.isPlaying
    val isTimelineWav = timelineAudioPath?.endsWith(".wav", ignoreCase = true) == true
    var showAnalyzer by remember { mutableStateOf(true) }

    StudioCard(
        contentPadding = PaddingValues(12.dp),
        modifier = modifier.testTag("timeline_scrubber_card"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header row with title, total duration, Undo/Redo
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MintAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Timeline · ${TextAnalyzer.formatShortDuration(totalMs)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MintAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier.testTag("timeline_undo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Undo timeline edit",
                            tint = if (canUndo) CyanAccent else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        modifier = Modifier.testTag("timeline_redo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = "Redo timeline edit",
                            tint = if (canRedo) CyanAccent else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Horizontally scrollable multi-track block strip with pause-gap pills
            val scrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .height(54.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                activeLines.forEachIndexed { idx, line ->
                    val emo = lineEmotions[line.id]?.emotion ?: LineEmotion.NEUTRAL
                    val barColor = lineEmotionColor(emo)
                    val hasTake = !line.renderedTakePath.isNullOrBlank()
                    val widthDp = ((line.text.length.coerceIn(10, 120) * 1.45f) + 56f).dp.coerceIn(72.dp, 188.dp)

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (hasTake || emo != LineEmotion.NEUTRAL) barColor.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (hasTake || emo != LineEmotion.NEUTRAL) barColor.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .width(widthDp)
                            .heightIn(min = 48.dp)
                            .clickable { onJumpToLine(line) }
                            .testTag("timeline_block_$idx"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "${idx + 1}. ${line.speaker.ifBlank { "Voice" }}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = barColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (emo != LineEmotion.NEUTRAL) "${emo.label} · ${line.ratePercent}%"
                                else line.text.ifBlank { "(empty)" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Clickable pause-gap pill between lines
                    if (idx < activeLines.lastIndex) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AmberWarning.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.38f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .clickable { gapEditLine = line }
                                .testTag("timeline_gap_$idx"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            ) {
                                Text(
                                    text = "${line.pauseAfterMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberWarning,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Draggable scrubber playhead when a mix is available
            if (activeMixPath != null) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Slider(
                        value = playFraction,
                        onValueChange = { onSeekToFraction(it) },
                        colors = SliderDefaults.colors(
                            thumbColor = CyanAccent,
                            activeTrackColor = MintAccent,
                            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("timeline_playhead_slider"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (isPlayingMix) TextAnalyzer.formatShortDuration(playback.positionMs) else "0:00",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (hasRawMix) "Tap blocks to preview · Scrub master"
                            else "Tap any block to preview its take",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = TextAnalyzer.formatShortDuration(
                                if (isPlayingMix && playback.durationMs > 0L) playback.durationMs else totalMs,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Real-time Frequency Spectrum, Oscilloscope & VU Meter Canvas during timeline playback
            if (isTimelineWav) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (matchingLineTakePath != null && isTimelinePlaying) "Line Take Analyzer"
                        else "Timeline Spectrum & VU",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isTimelinePlaying) MintAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilterChip(
                        selected = showAnalyzer,
                        onClick = { showAnalyzer = !showAnalyzer },
                        label = { Text(if (showAnalyzer) "Hide FFT/VU" else "Show FFT/VU", maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanAccent.copy(alpha = 0.16f),
                            selectedLabelColor = CyanAccent,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("timeline_toggle_analyzer_chip"),
                    )
                }
                AnimatedVisibility(visible = showAnalyzer) {
                    LiveAudioVisualizerPanel(
                        audioPath = timelineAudioPath,
                        isPlaying = isTimelinePlaying,
                        positionMs = if (isTimelineAudioActive) playback.positionMs else 0L,
                        durationMs = if (isTimelineAudioActive && playback.durationMs > 0L) playback.durationMs else totalMs,
                        playbackSpeed = playback.playbackSpeed,
                        label = when {
                            isTimelinePlaying && matchingLineTakePath != null -> "LIVE TAKE FFT · VU"
                            isTimelinePlaying -> "LIVE TIMELINE FFT · VU"
                            else -> "SPECTRUM · VU READY"
                        },
                    )
                }
            }

            // A/B Raw vs Mastered toggle when both takes exist
            if (hasRawMix) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "A/B Mix",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilterChip(
                        selected = abModeRaw,
                        onClick = { onToggleAbMix(true) },
                        label = { Text("A · Raw") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberWarning.copy(alpha = 0.22f),
                            selectedLabelColor = AmberWarning,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ab_raw_chip"),
                    )
                    FilterChip(
                        selected = !abModeRaw,
                        onClick = { onToggleAbMix(false) },
                        label = { Text("B · Mastered") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintAccent.copy(alpha = 0.22f),
                            selectedLabelColor = MintAccent,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ab_mastered_chip"),
                    )
                }
            }
        }
    }

    gapEditLine?.let { targetLine ->
        var gapDraft by remember(targetLine.id) { mutableFloatStateOf(targetLine.pauseAfterMs.toFloat()) }
        AlertDialog(
            onDismissRequest = { gapEditLine = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Pause after ${targetLine.speaker}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Adjust the silence gap before the next line (${gapDraft.roundToInt()} ms).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Slider(
                        value = gapDraft,
                        onValueChange = { gapDraft = it },
                        valueRange = 0f..2500f,
                        colors = SliderDefaults.colors(
                            thumbColor = AmberWarning,
                            activeTrackColor = AmberWarning,
                        ),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdatePauseGap(targetLine, gapDraft.roundToInt())
                        gapEditLine = null
                    },
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { gapEditLine = null }) { Text("Cancel") }
            },
        )
    }
}
