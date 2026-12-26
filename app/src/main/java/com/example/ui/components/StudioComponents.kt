package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AudioMixStats
import com.example.engine.PlaybackState
import com.example.engine.SubtitleCue
import com.example.engine.TextAnalyzer
import com.example.engine.TtsEngineStatus
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintContainer
import com.example.ui.theme.VioletAccent
import java.util.Locale

/** Elevated dark studio card with crisp border matching web_studio.py aesthetic. */
@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    contentPadding: androidx.compose.foundation.layout.PaddingValues =
        androidx.compose.foundation.layout.PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) {
                CyanAccent.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

/** Compact engine status badge for the top app bar. */
@Composable
fun EngineStatusPill(
    status: TtsEngineStatus,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val (label, dotColor, bgColor) = when (status) {
        TtsEngineStatus.READY -> Triple("Ready", MintAccent, MintContainer)
        TtsEngineStatus.SYNTHESIZING -> Triple("Rendering", CyanAccent, MaterialTheme.colorScheme.primaryContainer)
        TtsEngineStatus.INITIALIZING -> Triple("Loading", AmberWarning, AmberWarning.copy(alpha = 0.14f))
        TtsEngineStatus.UNAVAILABLE -> Triple("Retry TTS", CoralError, MaterialTheme.colorScheme.errorContainer)
    }

    val clickableModifier = if (status == TtsEngineStatus.UNAVAILABLE && onRetry != null) {
        Modifier.clickable { onRetry() }
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(1.dp, dotColor.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .then(clickableModifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = dotColor,
            maxLines = 1,
        )
    }
}

/** Sleek studio parameter slider with monospace live badge. */
@Composable
fun StudioSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = CyanAccent,
    testTag: String = "studio_slider",
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
            ),
        )
    }
}

/** Interactive Canvas waveform visualizer driven by real WAV PCM amplitudes. */
@Composable
fun WaveformVisualizer(
    peaks: List<Float>,
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeBrush = remember {
        Brush.verticalGradient(listOf(CyanAccent, VioletAccent))
    }
    val inactiveColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val playheadColor = MintAccent

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .pointerInput(peaks) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        onSeek((offset.x / size.width).coerceIn(0f, 1f))
                    }
                }
            }
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        val bars = if (peaks.isEmpty()) List(48) { 0.14f } else peaks
        val count = bars.size
        val step = size.width / count
        val barWidth = (step * 0.58f).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f

        bars.forEachIndexed { idx, amp ->
            val fraction = idx.toFloat() / count.coerceAtLeast(1)
            val barH = (amp.coerceIn(0.08f, 1f) * size.height * 0.92f).coerceAtLeast(4.dp.toPx())
            val x = idx * step + (step - barWidth) / 2f
            val y = centerY - barH / 2f
            if (fraction <= progress) {
                drawRoundRect(
                    brush = activeBrush,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            } else {
                drawRoundRect(
                    color = inactiveColor,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
        }

        if (progress > 0f && progress < 1f) {
            val px = progress * size.width
            drawLine(
                color = playheadColor,
                start = Offset(px, 0f),
                end = Offset(px, size.height),
                strokeWidth = 2.dp.toPx(),
            )
        }
    }
}

/** Playable master audio output card with real waveform, metering, and WAV share. */
@Composable
fun AudioPlayerCard(
    title: String,
    subtitle: String,
    audioPath: String,
    durationMs: Long,
    peaks: List<Float>,
    mixStats: AudioMixStats?,
    playback: PlaybackState,
    onTogglePlay: (String) -> Unit,
    onSeek: (Float, String) -> Unit,
    onShareWav: () -> Unit,
    modifier: Modifier = Modifier,
    onShareM4a: (() -> Unit)? = null,
    onCycleSpeed: (() -> Unit)? = null,
    onToggleLoop: (() -> Unit)? = null,
    showLiveAnalyzer: Boolean = true,
) {
    val isActive = playback.activePath == audioPath
    val isPlaying = isActive && playback.isPlaying
    val progress = if (isActive) playback.progress else 0f
    val displayPos = if (isActive) playback.positionMs else 0L
    val displayDur = if (isActive && playback.durationMs > 0L) playback.durationMs else durationMs
    val isWav = audioPath.endsWith(".wav", ignoreCase = true)

    StudioCard(
        modifier = modifier,
        highlighted = isPlaying,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilledTonalIconButton(
                onClick = { onTogglePlay(audioPath) },
                modifier = Modifier.testTag("audio_play_toggle"),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = CyanAccent,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause audio" else "Play audio",
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (onShareM4a != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MintAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MintAccent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .clickable { onShareM4a() }
                        .testTag("share_m4a_button"),
                ) {
                    Text(
                        text = "M4A",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MintAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }

            IconButton(
                onClick = onShareWav,
                modifier = Modifier.testTag("share_wav_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Share WAV audio",
                    tint = CyanAccent,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        WaveformVisualizer(
            peaks = peaks,
            progress = progress,
            onSeek = { frac -> onSeek(frac, audioPath) },
        )

        if (showLiveAnalyzer && isWav && isActive) {
            Spacer(modifier = Modifier.height(10.dp))
            LiveAudioVisualizerPanel(
                audioPath = audioPath,
                isPlaying = isPlaying,
                positionMs = displayPos,
                durationMs = displayDur,
                playbackSpeed = playback.playbackSpeed,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${TextAnalyzer.formatShortDuration(displayPos)} / ${TextAnalyzer.formatShortDuration(displayDur)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent,
                )
                if (onCycleSpeed != null) {
                    val spdLabel = if (playback.playbackSpeed % 1f == 0f) {
                        "${playback.playbackSpeed.toInt()}x"
                    } else {
                        String.format(Locale.US, "%.2gx", playback.playbackSpeed)
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MintAccent.copy(alpha = 0.35f)),
                        modifier = Modifier.clickable { onCycleSpeed() },
                    ) {
                        Text(
                            text = spdLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MintAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                if (onToggleLoop != null) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = "Toggle loop",
                        tint = if (playback.isLooping) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onToggleLoop() },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                mixStats?.peakDbfs?.let { peak ->
                    MeterChip(text = "PK ${String.format(Locale.US, "%.1f", peak)}dB")
                }
                mixStats?.rmsDbfs?.let { rms ->
                    MeterChip(text = "RMS ${String.format(Locale.US, "%.1f", rms)}dB")
                }
            }
        }
    }
}

@Composable
private fun MeterChip(text: String) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/** Synchronized caption viewer with Live Cues / SRT / VTT tabs, Copy, and Export actions. */
@Composable
fun SubtitlePanel(
    cues: List<SubtitleCue>,
    srtContent: String,
    vttContent: String,
    activePositionMs: Long?,
    onExportSrt: () -> Unit,
    onExportVtt: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Synced", "SRT", "VTT")

    StudioCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Subtitles,
                    contentDescription = null,
                    tint = MintAccent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Subtitles",
                    style = MaterialTheme.typography.titleSmall,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = {
                        val content = if (selectedTab == 2) vttContent else srtContent
                        copyToClipboard(context, "Subtitles", content)
                        onNotify(if (selectedTab == 2) "Copied VTT subtitles" else "Copied SRT subtitles")
                    },
                    modifier = Modifier.testTag("copy_subtitles_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy subtitles",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = { if (selectedTab == 2) onExportVtt() else onExportSrt() },
                    modifier = Modifier.testTag("export_subtitles_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Export subtitle file",
                        tint = MintAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEachIndexed { idx, title ->
                val selected = selectedTab == idx
                val bg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                    label = "subTabBg",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(bg)
                        .clickable { selectedTab = idx }
                        .testTag("subtitle_tab_${title.lowercase(Locale.US)}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (selectedTab) {
            0 -> {
                if (cues.isEmpty()) {
                    Text(
                        text = "No subtitle cues generated.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        cues.forEach { cue ->
                            val isCurrent = activePositionMs != null &&
                                activePositionMs in cue.startMs..cue.endMs
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isCurrent) CyanAccent.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isCurrent) CyanAccent.copy(alpha = 0.55f)
                                        else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = TextAnalyzer.formatShortDuration(cue.startMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isCurrent) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    if (!cue.speaker.isNullOrBlank()) {
                                        Text(
                                            text = cue.speaker,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MintAccent,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    Text(
                                        text = cue.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            1 -> MonoCodeBlock(text = srtContent.ifBlank { "No SRT content." })
            2 -> MonoCodeBlock(text = vttContent.ifBlank { "No VTT content." })
        }
    }
}

@Composable
fun MonoCodeBlock(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMono,
            ),
            color = MintAccent.copy(alpha = 0.9f),
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
fun EmptyStudioPlaceholder(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    StudioCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CyanAccent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
