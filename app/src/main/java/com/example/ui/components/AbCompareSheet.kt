package com.example.ui.components

import android.media.MediaPlayer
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
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AbCompareEngine
import com.example.engine.AbCompareReport
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AbCompareSheet(
    rawSnapshotFile: File?,
    masterAudioFile: File?,
    onRevertToRaw: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var report by remember { mutableStateOf<AbCompareReport?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var activeSide by remember { mutableStateOf("B") } // "A" = Raw, "B" = Master
    var isPlaying by remember { mutableStateOf(false) }

    val playerA = remember { MediaPlayer() }
    val playerB = remember { MediaPlayer() }
    var prepared by remember { mutableStateOf(false) }

    val hasBoth = rawSnapshotFile != null && rawSnapshotFile.exists() &&
        masterAudioFile != null && masterAudioFile.exists()

    LaunchedEffect(rawSnapshotFile, masterAudioFile) {
        isLoading = true
        prepared = false
        report = withContext(Dispatchers.IO) {
            if (rawSnapshotFile != null && masterAudioFile != null &&
                rawSnapshotFile.exists() && masterAudioFile.exists()
            ) {
                AbCompareEngine.compare(rawSnapshotFile, masterAudioFile)
            } else {
                null
            }
        }
        if (hasBoth && rawSnapshotFile != null && masterAudioFile != null) {
            runCatching {
                playerA.reset()
                playerA.setDataSource(rawSnapshotFile.absolutePath)
                playerA.prepare()
                playerB.reset()
                playerB.setDataSource(masterAudioFile.absolutePath)
                playerB.prepare()
                playerA.setOnCompletionListener { isPlaying = false }
                playerB.setOnCompletionListener { isPlaying = false }
                prepared = true
            }
        }
        isLoading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { playerA.stop() }
            runCatching { playerB.stop() }
            runCatching { playerA.release() }
            runCatching { playerB.release() }
        }
    }

    fun switchSide(target: String) {
        if (target == activeSide) return
        val wasPlaying = isPlaying
        val currentPos = if (activeSide == "A") {
            runCatching { playerA.currentPosition }.getOrDefault(0)
        } else {
            runCatching { playerB.currentPosition }.getOrDefault(0)
        }
        activeSide = target
        if (prepared) {
            runCatching {
                if (target == "A") {
                    if (playerB.isPlaying) playerB.pause()
                    playerA.seekTo(currentPos.coerceAtMost(playerA.duration.coerceAtLeast(0)))
                    if (wasPlaying) playerA.start()
                } else {
                    if (playerA.isPlaying) playerA.pause()
                    playerB.seekTo(currentPos.coerceAtMost(playerB.duration.coerceAtLeast(0)))
                    if (wasPlaying) playerB.start()
                }
            }
        }
    }

    fun togglePlayback() {
        if (!prepared) return
        runCatching {
            if (isPlaying) {
                if (playerA.isPlaying) playerA.pause()
                if (playerB.isPlaying) playerB.pause()
                isPlaying = false
            } else {
                if (activeSide == "A") {
                    if (playerB.isPlaying) playerB.pause()
                    playerA.start()
                } else {
                    if (playerA.isPlaying) playerA.pause()
                    playerB.start()
                }
                isPlaying = true
            }
        }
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
                Surface(shape = RoundedCornerShape(12.dp), color = CyanAccent.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = "Master A/B Comparator",
                        tint = CyanAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Master A/B Comparator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Instant matched-position switch between Raw (A) and Processed (B)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!hasBoth) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No A/B snapshot available yet. Run any DSP tool (Room Tone, Auto-Ducking, Bleep Mask, Watermark, Tempo, Plosive or Stereo Pan) on a synthesized master track to automatically capture Raw (A) for side-by-side comparison.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilterChip(
                        selected = activeSide == "A",
                        onClick = { switchSide("A") },
                        label = { Text("A · Raw (Dry)") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("ab_select_raw_button"),
                    )
                    FilterChip(
                        selected = activeSide == "B",
                        onClick = { switchSide("B") },
                        label = { Text("B · Master (Wet)") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("ab_select_master_button"),
                    )
                }

                Button(
                    onClick = ::togglePlayback,
                    enabled = prepared,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activeSide == "A") AmberWarning else MintAccent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ab_play_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isPlaying) "Pause ${if (activeSide == "A") "Raw (A)" else "Master (B)"}"
                        else "Play ${if (activeSide == "A") "Raw (A)" else "Master (B)"}",
                    )
                }

                val currentReport = report
                if (isLoading) {
                    Text(
                        text = "Measuring RMS, peak & crest factor…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (currentReport != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Acoustic Delta (B vs A)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            AbMetricRow(
                                label = "RMS Loudness",
                                aVal = fmtDb(currentReport.rawA.rmsDbfs),
                                bVal = fmtDb(currentReport.processedB.rmsDbfs),
                                delta = fmtDeltaDb(currentReport.rmsDeltaDb),
                            )
                            AbMetricRow(
                                label = "Peak Level",
                                aVal = fmtDb(currentReport.rawA.peakDbfs),
                                bVal = fmtDb(currentReport.processedB.peakDbfs),
                                delta = fmtDeltaDb(currentReport.peakDeltaDb),
                            )
                            AbMetricRow(
                                label = "Crest Factor",
                                aVal = fmtDb(currentReport.rawA.crestFactorDb),
                                bVal = fmtDb(currentReport.processedB.crestFactorDb),
                                delta = fmtDeltaDb(currentReport.crestDeltaDb),
                            )
                            AbMetricRow(
                                label = "Duration",
                                aVal = String.format(Locale.US, "%.2fs", currentReport.rawA.durationMs / 1000f),
                                bVal = String.format(Locale.US, "%.2fs", currentReport.processedB.durationMs / 1000f),
                                delta = String.format(Locale.US, "%+.2fs", currentReport.durationDeltaMs / 1000f),
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        runCatching { if (playerA.isPlaying) playerA.stop() }
                        runCatching { if (playerB.isPlaying) playerB.stop() }
                        isPlaying = false
                        onRevertToRaw()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ab_revert_raw_button"),
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Revert Master Back to Raw (A)")
                }
            }
        }
    }
}

@Composable
private fun AbMetricRow(label: String, aVal: String, bVal: String, delta: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.2f))
        Text(aVal, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono, color = AmberWarning, modifier = Modifier.weight(0.9f))
        Text(bVal, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono, color = MintAccent, modifier = Modifier.weight(0.9f))
        Text(delta, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMono, color = CyanAccent)
    }
}

private fun fmtDb(v: Float): String = String.format(Locale.US, "%.1f dB", v)
private fun fmtDeltaDb(v: Float): String = String.format(Locale.US, "%+.1f", v)
