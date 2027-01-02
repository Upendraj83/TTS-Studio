package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.firebase.SfxCuePlanReport
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SfxCuePlannerSheet(
    scriptText: String,
    isPlanning: Boolean,
    report: SfxCuePlanReport?,
    errorMessage: String?,
    onPlanCues: (preferBengali: Boolean) -> Unit,
    onInsertTag: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var preferBengali by remember { mutableStateOf(true) }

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
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = "AI SFX and Music Cue Planner",
                        tint = VioletAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "AI SFX & Music Cue Planner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Beat-by-beat ambience, SFX stings, ducking notes & insertable tags",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = preferBengali, onClick = { preferBengali = true }, label = { Text("বাংলা") })
                FilterChip(selected = !preferBengali, onClick = { preferBengali = false }, label = { Text("English") })
            }

            Button(
                onClick = { onPlanCues(preferBengali) },
                enabled = scriptText.isNotBlank() && !isPlanning,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sfx_cue_plan_button"),
            ) {
                if (isPlanning) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isPlanning) "Designing Sound Cues…" else "Plan SFX & Music Cues (AI)", fontWeight = FontWeight.SemiBold)
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(10.dp), color = CoralError.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Text(errorMessage, color = CoralError, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }

            if (report != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CyanAccent.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Mood: ${report.overallMood}", style = MaterialTheme.typography.labelLarge, color = CyanAccent, fontWeight = FontWeight.SemiBold)
                        if (report.musicBedSuggestion.isNotBlank()) {
                            Text(report.musicBedSuggestion, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Model: ${report.modelId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                report.cues.forEach { cue ->
                    val badgeColor = when (cue.cueType) {
                        "BGM", "MUSIC" -> VioletAccent
                        "SILENCE", "PAUSE" -> AmberWarning
                        "DUCK" -> MintAccent
                        else -> CyanAccent
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(cue.cueName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Surface(shape = RoundedCornerShape(6.dp), color = badgeColor.copy(alpha = 0.18f)) {
                                    Text(
                                        cue.cueType,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text("Moment: ${cue.lineHint}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (cue.note.isNotBlank()) {
                                Text(cue.note, style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(
                                onClick = { onInsertTag(cue.suggestedTag) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Insert ${cue.suggestedTag}")
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        val sheetText = buildString {
                            appendLine("MOOD: ${report.overallMood}")
                            appendLine("BED: ${report.musicBedSuggestion}")
                            appendLine()
                            report.cues.forEachIndexed { idx, c ->
                                appendLine("${idx + 1}. [${c.cueType}] ${c.cueName} — ${c.lineHint}")
                                appendLine("   Note: ${c.note}  Tag: ${c.suggestedTag}")
                            }
                        }
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("SFX Cue Sheet", sheetText))
                        onNotify("Cue sheet copied!")
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sfx_cue_copy_all_button"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Full Cue Sheet")
                }
            }
        }
    }
}
