package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.MaskReplacementMode
import com.example.engine.MaskSegment
import com.example.ui.theme.CoralError
import com.example.ui.theme.JetBrainsMono
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BleepMaskSheet(
    hasMasterAudio: Boolean,
    totalDurationMs: Long,
    isProcessing: Boolean,
    onApplyMasks: (segments: List<MaskSegment>, toneVolume: Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val safeTotalMs = totalDurationMs.coerceAtLeast(2000L)
    var selectedMode by remember { mutableStateOf(MaskReplacementMode.BLEEP_1KHZ) }
    var startSec by remember { mutableFloatStateOf(0.5f) }
    var durationSec by remember { mutableFloatStateOf(0.6f) }
    var toneVolume by remember { mutableFloatStateOf(0.35f) }
    var nextId by remember { mutableLongStateOf(1L) }
    var segments by remember { mutableStateOf<List<MaskSegment>>(emptyList()) }

    val maxStartSec = ((safeTotalMs - 200L) / 1000f).coerceAtLeast(0.5f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(shape = RoundedCornerShape(12.dp), color = CoralError.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeOff,
                        contentDescription = "Bleep Censor and Timestamp Muter",
                        tint = CoralError,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Bleep Censor & Timestamp Muter",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Mask sensitive words with 1000 Hz bleep, chime, or smooth mute",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MaskReplacementMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode },
                        label = { Text(mode.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Start Time", style = MaterialTheme.typography.labelLarge)
                        Text(String.format(Locale.US, "%.2fs", startSec), fontFamily = JetBrainsMono, color = CoralError)
                    }
                    Slider(
                        value = startSec.coerceIn(0f, maxStartSec),
                        onValueChange = { startSec = it },
                        valueRange = 0f..maxStartSec,
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Mask Length", style = MaterialTheme.typography.labelLarge)
                        Text(String.format(Locale.US, "%.2fs", durationSec), fontFamily = JetBrainsMono, color = CoralError)
                    }
                    Slider(
                        value = durationSec,
                        onValueChange = { durationSec = it },
                        valueRange = 0.2f..5.0f,
                    )

                    if (selectedMode != MaskReplacementMode.CLEAN_MUTE) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tone Level", style = MaterialTheme.typography.labelLarge)
                            Text("${(toneVolume * 100).roundToInt()}%", fontFamily = JetBrainsMono)
                        }
                        Slider(
                            value = toneVolume,
                            onValueChange = { toneVolume = it },
                            valueRange = 0.1f..0.75f,
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val sMs = (startSec * 1000f).roundToInt().toLong().coerceIn(0L, safeTotalMs)
                            val eMs = (sMs + (durationSec * 1000f).roundToInt()).coerceAtMost(safeTotalMs)
                            segments = segments + MaskSegment(
                                id = nextId++,
                                startMs = sMs,
                                endMs = eMs,
                                mode = selectedMode,
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_bleep_segment_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Mask Segment")
                    }
                }
            }

            if (segments.isEmpty()) {
                Text(
                    text = "No segments queued yet. Pick a start time and length above, then tap Add Mask Segment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    segments.forEach { seg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = "${seg.mode.label}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "%.2fs → %.2fs",
                                            seg.startMs / 1000f,
                                            seg.endMs / 1000f,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMono,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { segments = segments.filterNot { it.id == seg.id } }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove segment", tint = CoralError)
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onApplyMasks(segments, toneVolume) },
                enabled = hasMasterAudio && segments.isNotEmpty() && !isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("apply_bleep_masks_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Applying Masks…")
                } else {
                    Text(
                        if (!hasMasterAudio) "Synthesize Audio First"
                        else "Apply ${segments.size} Mask${if (segments.size == 1) "" else "s"} to Master",
                    )
                }
            }
        }
    }
}
