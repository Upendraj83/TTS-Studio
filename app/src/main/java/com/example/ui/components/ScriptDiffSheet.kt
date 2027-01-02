package com.example.ui.components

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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Difference
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.DiffLineType
import com.example.engine.ScriptDiffEngine
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScriptDiffSheet(
    currentScript: String,
    baselineScript: String,
    onPinBaseline: (String) -> Unit,
    onRevertToBaseline: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customCompareMode by remember { mutableStateOf(false) }
    var customOriginal by remember(baselineScript) { mutableStateOf(baselineScript) }

    val activeOriginal = if (customCompareMode) customOriginal else baselineScript
    val report = remember(activeOriginal, currentScript) {
        ScriptDiffEngine.compare(activeOriginal, currentScript)
    }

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
                    color = CyanAccent.copy(alpha = 0.18f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Difference,
                        contentDescription = "Script Diff Comparator",
                        tint = CyanAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Script Diff & Version Comparator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Compare original draft vs AI-edited or cleaned version",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !customCompareMode,
                    onClick = { customCompareMode = false },
                    label = { Text("Saved Baseline") },
                )
                FilterChip(
                    selected = customCompareMode,
                    onClick = { customCompareMode = true },
                    label = { Text("Paste Old Draft") },
                )
            }

            if (customCompareMode) {
                OutlinedTextField(
                    value = customOriginal,
                    onValueChange = { customOriginal = it },
                    label = { Text("Paste Original Draft to Compare") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("diff_custom_original_input"),
                )
            }

            // Stats bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = MintAccent.copy(alpha = 0.16f), modifier = Modifier.weight(1f)) {
                    Text(
                        "+${report.addedLines} Added",
                        style = MaterialTheme.typography.labelMedium,
                        color = MintAccent,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = CoralError.copy(alpha = 0.16f), modifier = Modifier.weight(1f)) {
                    Text(
                        "-${report.removedLines} Removed",
                        style = MaterialTheme.typography.labelMedium,
                        color = CoralError,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = CyanAccent.copy(alpha = 0.16f), modifier = Modifier.weight(1f)) {
                    Text(
                        "${report.similarityPercent}% Match",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                    )
                }
            }

            // Diff lines box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (report.lines.isEmpty()) {
                        Text(
                            "Both versions are empty.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val deltaSign = if (report.wordDelta >= 0) "+${report.wordDelta}" else "${report.wordDelta}"
                        Text(
                            "Word Δ: $deltaSign  ·  Unchanged lines: ${report.unchangedLines}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                        report.lines.take(80).forEach { item ->
                            val bg = when (item.type) {
                                DiffLineType.ADDED -> MintAccent.copy(alpha = 0.16f)
                                DiffLineType.REMOVED -> CoralError.copy(alpha = 0.16f)
                                DiffLineType.UNCHANGED -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f)
                            }
                            val fg = when (item.type) {
                                DiffLineType.ADDED -> MintAccent
                                DiffLineType.REMOVED -> CoralError
                                DiffLineType.UNCHANGED -> MaterialTheme.colorScheme.onSurface
                            }
                            val prefix = when (item.type) {
                                DiffLineType.ADDED -> "+ "
                                DiffLineType.REMOVED -> "- "
                                DiffLineType.UNCHANGED -> "  "
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = bg,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "$prefix${item.text.ifEmpty { "(blank)" }}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = fg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onPinBaseline(currentScript) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("diff_pin_baseline_button"),
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pin Baseline")
                }
                Button(
                    onClick = {
                        onRevertToBaseline(activeOriginal)
                        onDismiss()
                    },
                    enabled = activeOriginal != currentScript && activeOriginal.isNotBlank(),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("diff_revert_button"),
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Revert Draft")
                }
            }
        }
    }
}
