package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BumperStitcherSheet(
    introLabel: String?,
    outroLabel: String?,
    isProcessing: Boolean,
    hasMasterAudio: Boolean,
    onPickIntro: (Uri) -> Unit,
    onClearIntro: () -> Unit,
    onPreviewIntro: () -> Unit,
    onPickOutro: (Uri) -> Unit,
    onClearOutro: () -> Unit,
    onPreviewOutro: () -> Unit,
    onStitchNow: (crossfadeMs: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var crossfadeMs by remember { mutableFloatStateOf(280f) }

    val introPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onPickIntro(uri) }

    val outroPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onPickOutro(uri) }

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
                    color = VioletAccent.copy(alpha = 0.2f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = "Intro and Outro Bumper Stitcher",
                        tint = VioletAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Intro / Outro Bumper Stitcher",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Join your custom jingles with smooth cosine crossfades",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            BumperSlotRow(
                title = "Intro Jingle (Start)",
                fileLabel = introLabel,
                accent = CyanAccent,
                testTagPrefix = "bumper_intro",
                onPick = { introPicker.launch(arrayOf("audio/*")) },
                onPreview = onPreviewIntro,
                onClear = onClearIntro,
            )

            BumperSlotRow(
                title = "Outro Jingle (End)",
                fileLabel = outroLabel,
                accent = MintAccent,
                testTagPrefix = "bumper_outro",
                onPick = { outroPicker.launch(arrayOf("audio/*")) },
                onPreview = onPreviewOutro,
                onClear = onClearOutro,
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Crossfade Overlap", style = MaterialTheme.typography.labelMedium)
                        Text(
                            "${crossfadeMs.roundToInt()} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanAccent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Slider(
                        value = crossfadeMs,
                        onValueChange = { crossfadeMs = it },
                        valueRange = 0f..900f,
                        steps = 8,
                        modifier = Modifier.fillMaxWidth().testTag("bumper_crossfade_slider"),
                    )
                }
            }

            Button(
                onClick = { onStitchNow(crossfadeMs.roundToInt()) },
                enabled = hasMasterAudio && !isProcessing && (introLabel != null || outroLabel != null),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("bumper_stitch_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Stitching Audio…")
                } else {
                    Text(
                        when {
                            !hasMasterAudio -> "Render Audio First"
                            introLabel == null && outroLabel == null -> "Pick Intro or Outro First"
                            else -> "Stitch Bumpers onto Master WAV"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun BumperSlotRow(
    title: String,
    fileLabel: String?,
    accent: androidx.compose.ui.graphics.Color,
    testTagPrefix: String,
    onPick: () -> Unit,
    onPreview: () -> Unit,
    onClear: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AudioFile,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = fileLabel ?: "Not selected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (fileLabel != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPreview,
                        modifier = Modifier.testTag("${testTagPrefix}_preview"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview $title", tint = accent)
                    }
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("${testTagPrefix}_clear"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove $title")
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onPick,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("${testTagPrefix}_pick"),
                ) {
                    Text("Pick")
                }
            }
        }
    }
}
