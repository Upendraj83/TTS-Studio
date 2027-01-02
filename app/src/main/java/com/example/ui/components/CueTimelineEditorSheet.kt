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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.DialogueLine
import com.example.engine.DramaAmbienceBed
import com.example.engine.DramaSfxSting
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CueTimelineEditorSheet(
    initialLines: List<DialogueLine>,
    onPreviewSfx: (DramaSfxSting) -> Unit,
    onApplyTurns: (List<DialogueLine>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val editableLines = remember(initialLines) {
        mutableStateListOf<DialogueLine>().apply { addAll(initialLines) }
    }
    val totalPauseSec = editableLines.sumOf { it.pauseAfterMs } / 1000f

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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VioletAccent.copy(alpha = 0.18f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timeline,
                        contentDescription = "Visual Cue Timeline",
                        tint = VioletAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Visual Cue & Pause Timeline",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${editableLines.size} turn(s) · Total dramatic pauses: ${"%.1f".format(totalPauseSec)}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (editableLines.isEmpty()) {
                Text(
                    text = "Add dialogue lines first to sculpt pauses, SFX stings, and scene switches.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                editableLines.forEachIndexed { idx, line ->
                    val currentSting = DramaSfxSting.fromId(line.sfxStingId)
                    val currentScene = DramaAmbienceBed.fromId(line.sceneAmbienceId)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth().testTag("cue_timeline_row_$idx"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${idx + 1}. ${line.speaker}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanAccent,
                                )
                                Text(
                                    text = "Pause ${line.pauseAfterMs} ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintAccent,
                                )
                            }
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Slider(
                                value = line.pauseAfterMs.toFloat(),
                                onValueChange = { newVal ->
                                    val snapped = ((newVal / 50f).roundToInt() * 50).coerceIn(0, 3000)
                                    editableLines[idx] = line.copy(pauseAfterMs = snapped)
                                },
                                valueRange = 0f..3000f,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("SFX:", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                                DramaSfxSting.entries.take(7).forEach { sting ->
                                    FilterChip(
                                        selected = currentSting == sting,
                                        onClick = {
                                            editableLines[idx] = line.copy(
                                                sfxStingId = if (sting == DramaSfxSting.NONE) null else sting.id,
                                            )
                                            if (sting != DramaSfxSting.NONE) onPreviewSfx(sting)
                                        },
                                        label = { Text(sting.label, maxLines = 1) },
                                    )
                                }
                                if (currentSting != DramaSfxSting.NONE) {
                                    IconButton(onClick = { onPreviewSfx(currentSting) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = "Preview SFX",
                                            tint = AmberWarning,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Scene:", style = MaterialTheme.typography.labelSmall, color = VioletAccent)
                                DramaAmbienceBed.entries.take(6).forEach { bed ->
                                    FilterChip(
                                        selected = currentScene == bed,
                                        onClick = {
                                            editableLines[idx] = line.copy(
                                                sceneAmbienceId = if (bed == DramaAmbienceBed.NONE) null else bed.id,
                                            )
                                        },
                                        label = { Text(bed.label, maxLines = 1) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onApplyTurns(editableLines.toList())
                    onDismiss()
                },
                enabled = editableLines.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cue_timeline_apply_btn"),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Apply Cue Timeline to Script")
            }
        }
    }
}
