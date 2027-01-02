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
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.TeaserCutterEngine
import com.example.engine.TeaserHighlight
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeaserCutterSheet(
    hasMasterAudio: Boolean,
    isScanning: Boolean,
    highlights: List<TeaserHighlight>,
    lastExportedPath: String?,
    onScanHighlights: (clipDurationSec: Int) -> Unit,
    onExportHighlight: (TeaserHighlight) -> Unit,
    onPlayPath: (String) -> Unit,
    onSharePath: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var clipSec by remember { mutableIntStateOf(30) }
    val durations = listOf(15, 30, 60)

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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = MintAccent.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = "Auto Teaser Cutter",
                        tint = MintAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text("Auto High-Energy Teaser Cutter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Find peak moments & export Reels/Shorts or ringtone clips", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text("Target Clip Length", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                durations.forEach { sec ->
                    FilterChip(
                        selected = clipSec == sec,
                        onClick = { clipSec = sec },
                        label = { Text("${sec}s") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("teaser_dur_${sec}s"),
                    )
                }
            }

            Button(
                onClick = { onScanHighlights(clipSec) },
                enabled = hasMasterAudio && !isScanning,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("scan_teaser_button"),
            ) {
                if (isScanning) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Scanning Energy Peaks…")
                } else {
                    Text(if (hasMasterAudio) "Detect Peak ${clipSec}s Hooks" else "Render Audio First")
                }
            }

            highlights.forEach { h ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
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
                            Text("${h.index}. ${h.label}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("Energy ${h.energyScore}%", fontFamily = JetBrainsMono, color = MintAccent, style = MaterialTheme.typography.labelMedium)
                        }
                        Text(
                            "Window: ${TeaserCutterEngine.formatTimestamp(h.startMs)} → ${TeaserCutterEngine.formatTimestamp(h.startMs + h.durationMs)}",
                            fontFamily = JetBrainsMono,
                            color = CyanAccent,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedButton(
                            onClick = { onExportHighlight(h) },
                            enabled = !isScanning,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_teaser_${h.index}"),
                        ) {
                            Text("Cut & Save Clip with Smooth Fades")
                        }
                    }
                }
            }

            if (!lastExportedPath.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CyanAccent.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Teaser Ready", style = MaterialTheme.typography.labelLarge, color = CyanAccent, modifier = Modifier.weight(1f))
                        OutlinedButton(
                            onClick = { onPlayPath(lastExportedPath) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("play_teaser_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play teaser", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Play")
                        }
                        Button(
                            onClick = { onSharePath(lastExportedPath) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("share_teaser_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share teaser", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share")
                        }
                    }
                }
            }
        }
    }
}
