package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AutoDuckingConfig
import com.example.engine.BuiltInDuckBed
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.VioletAccent
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoDuckingSheet(
    hasMasterAudio: Boolean,
    isProcessing: Boolean,
    onApplyDucking: (builtInBed: BuiltInDuckBed, customBgmUri: Uri?, config: AutoDuckingConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedBed by remember { mutableStateOf(BuiltInDuckBed.WARM_LOFI_PAD) }
    var customUri by remember { mutableStateOf<Uri?>(null) }
    var baseLevel by remember { mutableIntStateOf(28) }
    var duckDepthDb by remember { mutableFloatStateOf(12f) }
    var thresholdDb by remember { mutableFloatStateOf(-34f) }
    var attackMs by remember { mutableIntStateOf(60) }
    var releaseMs by remember { mutableIntStateOf(380) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) customUri = uri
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
                Surface(shape = RoundedCornerShape(12.dp), color = VioletAccent.copy(alpha = 0.18f)) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = "Auto-Ducking BGM Sidechain",
                        tint = VioletAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Auto-Ducking & BGM Sidechain",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Music smoothly dips beneath speech and swells in pauses",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BuiltInDuckBed.entries.forEach { bed ->
                    FilterChip(
                        selected = customUri == null && selectedBed == bed,
                        onClick = {
                            customUri = null
                            selectedBed = bed
                        },
                        label = { Text(bed.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (customUri != null) "Custom BGM Track Selected" else selectedBed.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = customUri?.lastPathSegment ?: selectedBed.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    if (customUri != null) {
                        IconButton(onClick = { customUri = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear custom BGM")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { picker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("duck_pick_audio_button"),
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import")
                        }
                    }
                }
            }

            DuckSlider("Base BGM Level", "$baseLevel%", baseLevel.toFloat(), 5f..80f) { baseLevel = it.roundToInt() }
            DuckSlider("Duck Depth", "-${duckDepthDb.roundToInt()} dB", duckDepthDb, 3f..24f) { duckDepthDb = it }
            DuckSlider("Speech Threshold", "${thresholdDb.roundToInt()} dB", thresholdDb, -50f..-18f) { thresholdDb = it }
            DuckSlider("Attack Time", "${attackMs} ms", attackMs.toFloat(), 15f..350f) { attackMs = it.roundToInt() }
            DuckSlider("Release Time", "${releaseMs} ms", releaseMs.toFloat(), 100f..1500f) { releaseMs = it.roundToInt() }

            Button(
                onClick = {
                    onApplyDucking(
                        selectedBed,
                        customUri,
                        AutoDuckingConfig(
                            baseBgmLevelPercent = baseLevel,
                            duckDepthDb = duckDepthDb,
                            thresholdDb = thresholdDb,
                            attackMs = attackMs,
                            releaseMs = releaseMs,
                        ),
                    )
                },
                enabled = hasMasterAudio && !isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("apply_auto_ducking_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Mixing Sidechain BGM…")
                } else {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (hasMasterAudio) "Apply Auto-Ducking to Master" else "Synthesize Audio First")
                }
            }
        }
    }
}

@Composable
private fun DuckSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = CyanAccent)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}
