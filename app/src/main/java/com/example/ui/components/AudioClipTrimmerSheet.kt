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
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.engine.AudioFadeAndTrimEngine
import com.example.engine.WavAudioProcessor
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioClipTrimmerSheet(
    audioPath: String,
    durationMs: Long,
    label: String,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val totalSec = (durationMs / 1000f).coerceAtLeast(1f)
    var range by remember(durationMs) { mutableStateOf(0f..totalSec.coerceAtMost(15f)) }
    var isTrimming by remember { mutableStateOf(false) }
    var errText by remember { mutableStateOf<String?>(null) }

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
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = "Audio Hook & Clip Trimmer",
                        tint = CyanAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Hook & Status Clip Trimmer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "$label · Total ${"%.1f".format(totalSec)}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = false,
                    onClick = { range = 0f..totalSec.coerceAtMost(15f) },
                    label = { Text("First 15s") },
                )
                FilterChip(
                    selected = false,
                    onClick = { range = 0f..totalSec.coerceAtMost(30f) },
                    label = { Text("First 30s") },
                )
                FilterChip(
                    selected = false,
                    onClick = { range = (totalSec - 15f).coerceAtLeast(0f)..totalSec },
                    label = { Text("Last 15s") },
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Start: ${"%.1f".format(range.start)}s", style = MaterialTheme.typography.labelLarge, color = CyanAccent)
                        Text("Clip: ${"%.1f".format((range.endInclusive - range.start).coerceAtLeast(0.2f))}s", style = MaterialTheme.typography.labelLarge, color = MintAccent)
                        Text("End: ${"%.1f".format(range.endInclusive)}s", style = MaterialTheme.typography.labelLarge, color = CyanAccent)
                    }
                    RangeSlider(
                        value = range,
                        onValueChange = { next ->
                            if (next.endInclusive - next.start >= 0.5f) {
                                range = next
                            }
                        },
                        valueRange = 0f..totalSec,
                        modifier = Modifier.testTag("clip_trimmer_slider"),
                    )
                }
            }

            errText?.takeIf { it.isNotBlank() }?.let { msg ->
                Text(msg, style = MaterialTheme.typography.bodySmall, color = CoralError)
            }

            Button(
                onClick = {
                    if (isTrimming) return@Button
                    isTrimming = true
                    errText = null
                    scope.launch {
                        try {
                            val outFile = withContext(Dispatchers.IO) {
                                val src = File(audioPath)
                                if (!src.exists()) error("Source audio file not found.")
                                val raw = WavAudioProcessor.readWav(src)
                                val trimmed = AudioFadeAndTrimEngine.trimWav(
                                    pcm = raw,
                                    startMs = (range.start * 1000L).toLong(),
                                    endMs = (range.endInclusive * 1000L).toLong(),
                                )
                                val outDir = File(context.filesDir, "exports").apply { mkdirs() }
                                val dest = File(outDir, "clip_${System.currentTimeMillis()}.wav")
                                WavAudioProcessor.writeWav(dest, trimmed)
                                dest
                            }
                            onNotify("Trimmed clip saved (${"%.1f".format(range.endInclusive - range.start)}s)")
                            ShareUtils.shareAudioFile(context, outFile.absolutePath, "Hook Clip — $label")
                        } catch (e: Exception) {
                            errText = e.localizedMessage ?: "Trim failed."
                        } finally {
                            isTrimming = false
                        }
                    }
                },
                enabled = !isTrimming && totalSec >= 0.6f,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("clip_trimmer_share_btn"),
            ) {
                if (isTrimming) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isTrimming) "Trimming Clip…" else "Trim & Share WAV Clip")
            }
        }
    }
}
