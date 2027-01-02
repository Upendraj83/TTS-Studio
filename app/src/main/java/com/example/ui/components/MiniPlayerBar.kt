package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.PlaybackState
import com.example.engine.TextAnalyzer
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import java.util.Locale

/** Persistent compact audiobook-ready audio player docked above the navigation bar. */
@Composable
fun MiniPlayerBar(
    playback: PlaybackState,
    onTogglePlay: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLoop: () -> Unit,
    onStop: () -> Unit,
    onSkipBackward: () -> Unit = {},
    onSkipForward: () -> Unit = {},
    onCycleSleepTimer: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val activePath = playback.activePath ?: return
    val speedText = if (playback.playbackSpeed % 1f == 0f) {
        "${playback.playbackSpeed.toInt()}x"
    } else {
        String.format(Locale.US, "%.2gx", playback.playbackSpeed)
    }
    val sleepLabel = if (playback.sleepRemainingSec > 0) {
        val m = playback.sleepRemainingSec / 60
        val s = playback.sleepRemainingSec % 60
        if (m > 0) "${m}m" else "${s}s"
    } else {
        ""
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f)),
        tonalElevation = 4.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { playback.progress },
                color = CyanAccent,
                trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CyanAccent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (playback.isPlaying) MintAccent else CyanAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playback.activeLabel.ifBlank { activePath.substringAfterLast('/') },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${TextAnalyzer.formatShortDuration(playback.positionMs)} / ${TextAnalyzer.formatShortDuration(playback.durationMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent,
                        maxLines = 1,
                    )
                }

                IconButton(
                    onClick = onSkipBackward,
                    modifier = Modifier.testTag("mini_player_skip_back"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay10,
                        contentDescription = "Back 10 seconds",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("mini_player_play_pause"),
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        tint = CyanAccent,
                    )
                }

                IconButton(
                    onClick = onSkipForward,
                    modifier = Modifier.testTag("mini_player_skip_forward"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forward10,
                        contentDescription = "Forward 10 seconds",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = onStop,
                    modifier = Modifier.testTag("mini_player_close"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Stop playback",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = onCycleSpeed,
                    modifier = Modifier.testTag("mini_player_speed"),
                ) {
                    Text(
                        text = speedText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MintAccent,
                    )
                }

                TextButton(
                    onClick = onCycleSleepTimer,
                    modifier = Modifier.testTag("mini_player_sleep_timer"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = "Sleep timer",
                        tint = if (playback.sleepRemainingSec > 0) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (sleepLabel.isNotEmpty()) " $sleepLabel" else " Sleep",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (playback.sleepRemainingSec > 0) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onToggleLoop,
                    modifier = Modifier.testTag("mini_player_loop"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = if (playback.isLooping) "Disable loop" else "Enable loop",
                        tint = if (playback.isLooping) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
