package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AudioCleanupConfig
import com.example.engine.TextAnalyzer
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import kotlin.math.roundToInt

/**
 * Interactive noise reduction & audio trimming stage for the latest synthesized clip,
 * supporting adaptive noise gate, 80 Hz rumble cut, auto-silence trim, manual start/end trim,
 * and one-tap restore to the original render.
 */
@Composable
fun AudioCleanupCard(
    audioPath: String,
    durationMs: Long,
    isProcessing: Boolean,
    hasOriginalBackup: Boolean,
    onApplyCleanup: (AudioCleanupConfig) -> Unit,
    onAutoTrimSilence: (AudioCleanupConfig) -> Unit,
    onRestoreOriginal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var noisePercent by remember(audioPath) { mutableIntStateOf(30) }
    var highPassEnabled by remember(audioPath) { mutableStateOf(true) }
    var startTrimMs by remember(audioPath) { mutableLongStateOf(0L) }
    var endTrimMs by remember(audioPath, durationMs) { mutableLongStateOf(durationMs.coerceAtLeast(100L)) }

    LaunchedEffect(durationMs) {
        if (endTrimMs > durationMs || endTrimMs <= 0L) {
            endTrimMs = durationMs.coerceAtLeast(100L)
        }
    }

    val safeDuration = durationMs.coerceAtLeast(100L)
    val clampedEnd = endTrimMs.coerceIn((startTrimMs + 100L).coerceAtMost(safeDuration), safeDuration)
    val trimmedSpanMs = (clampedEnd - startTrimMs).coerceAtLeast(0L)

    StudioCard(modifier = modifier.testTag("audio_cleanup_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = null,
                        tint = MintAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Noise Reduction & Trimmer",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = TextAnalyzer.formatShortDuration(trimmedSpanMs),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                    color = MintAccent,
                )
            }

            StudioSlider(
                label = "Noise Reduction",
                valueText = "$noisePercent%",
                value = noisePercent.toFloat(),
                onValueChange = { noisePercent = it.roundToInt() },
                valueRange = 0f..100f,
                accentColor = MintAccent,
            )

            StudioSlider(
                label = "Trim Start",
                valueText = TextAnalyzer.formatShortDuration(startTrimMs),
                value = startTrimMs.toFloat(),
                onValueChange = {
                    val v = it.toLong().coerceIn(0L, (clampedEnd - 150L).coerceAtLeast(0L))
                    startTrimMs = v
                },
                valueRange = 0f..safeDuration.toFloat(),
                accentColor = CyanAccent,
            )

            StudioSlider(
                label = "Trim End",
                valueText = TextAnalyzer.formatShortDuration(clampedEnd),
                value = clampedEnd.toFloat(),
                onValueChange = {
                    val v = it.toLong().coerceIn((startTrimMs + 150L).coerceAtMost(safeDuration), safeDuration)
                    endTrimMs = v
                },
                valueRange = 0f..safeDuration.toFloat(),
                accentColor = CyanAccent,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = highPassEnabled,
                    onClick = { highPassEnabled = !highPassEnabled },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text("80 Hz Rumble Cut", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MintAccent.copy(alpha = 0.16f),
                        selectedLabelColor = MintAccent,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cleanup_highpass_chip"),
                )

                OutlinedButton(
                    onClick = {
                        onAutoTrimSilence(
                            AudioCleanupConfig(
                                highPassEnabled = highPassEnabled,
                                noiseReductionPercent = noisePercent,
                                startTrimMs = 0L,
                                endTrimMs = 0L,
                            ),
                        )
                    },
                    enabled = !isProcessing,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cleanup_auto_trim_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Auto-Trim", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        onApplyCleanup(
                            AudioCleanupConfig(
                                highPassEnabled = highPassEnabled,
                                noiseReductionPercent = noisePercent,
                                startTrimMs = startTrimMs,
                                endTrimMs = clampedEnd,
                            ),
                        )
                    },
                    enabled = !isProcessing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MintAccent,
                        contentColor = MaterialTheme.colorScheme.background,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cleanup_apply_button"),
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.background,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ContentCut,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isProcessing) "Processing…" else "Apply Cleanup", maxLines = 1)
                }

                if (hasOriginalBackup) {
                    OutlinedButton(
                        onClick = onRestoreOriginal,
                        enabled = !isProcessing,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("cleanup_restore_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = "Restore original audio",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
