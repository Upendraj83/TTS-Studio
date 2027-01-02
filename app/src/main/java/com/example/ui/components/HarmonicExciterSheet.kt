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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ExciterConfig
import com.example.engine.ExciterPreset
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.VioletAccent
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HarmonicExciterSheet(
    hasMasterAudio: Boolean,
    isProcessing: Boolean,
    onApplyExciter: (ExciterConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPreset by remember { mutableStateOf(ExciterPreset.PODCAST_CLARITY) }
    var drive by remember { mutableFloatStateOf(selectedPreset.config.harmonicDrive) }
    var airDb by remember { mutableFloatStateOf(selectedPreset.config.airShelfDb) }
    var presenceDb by remember { mutableFloatStateOf(selectedPreset.config.presenceBoostDb) }
    var wetMix by remember { mutableFloatStateOf(selectedPreset.config.wetMix) }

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
                Surface(shape = RoundedCornerShape(12.dp), color = VioletAccent.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Harmonic Exciter",
                        tint = VioletAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text("Harmonic Exciter & Clarity Booster", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Add crisp air sheen & harmonics for phone speakers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExciterPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = {
                            selectedPreset = preset
                            drive = preset.config.harmonicDrive
                            airDb = preset.config.airShelfDb
                            presenceDb = preset.config.presenceBoostDb
                            wetMix = preset.config.wetMix
                        },
                        label = { Text(preset.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("exciter_preset_${preset.name.lowercase(Locale.US)}"),
                    )
                }
            }

            ExciterSliderRow("Harmonic Drive", "${(drive * 100).toInt()}%", drive, 0f..1f) { drive = it }
            ExciterSliderRow("Presence (3.8 kHz)", "${if (presenceDb >= 0) "+" else ""}${String.format(Locale.US, "%.1f", presenceDb)} dB", presenceDb, -2f..6f) { presenceDb = it }
            ExciterSliderRow("Air Sheen (7.6 kHz)", "${if (airDb >= 0) "+" else ""}${String.format(Locale.US, "%.1f", airDb)} dB", airDb, -2f..7f) { airDb = it }
            ExciterSliderRow("Wet / Dry Blend", "${(wetMix * 100).toInt()}%", wetMix, 0f..1f) { wetMix = it }

            Button(
                onClick = {
                    onApplyExciter(
                        ExciterConfig(
                            harmonicDrive = drive,
                            airShelfDb = airDb,
                            presenceBoostDb = presenceDb,
                            wetMix = wetMix,
                        ),
                    )
                },
                enabled = hasMasterAudio && !isProcessing,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("apply_exciter_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Boosting Clarity…")
                } else {
                    Text(if (hasMasterAudio) "Apply Clarity Exciter to Master" else "Render Audio First")
                }
            }
        }
    }
}

@Composable
private fun ExciterSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(valueText, fontFamily = JetBrainsMono, color = VioletAccent, style = MaterialTheme.typography.labelMedium)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}
