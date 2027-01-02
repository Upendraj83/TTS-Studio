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
import androidx.compose.material.icons.rounded.GraphicEq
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
import com.example.engine.NoiseGateConfig
import com.example.engine.NoiseGatePreset
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoiseGateSheet(
    hasMasterAudio: Boolean,
    isProcessing: Boolean,
    lastGatedPercent: Int?,
    onApplyGate: (NoiseGateConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPreset by remember { mutableStateOf(NoiseGatePreset.PODCAST) }
    var thresholdDb by remember { mutableFloatStateOf(selectedPreset.config.thresholdDb) }
    var attackMs by remember { mutableFloatStateOf(selectedPreset.config.attackMs) }
    var holdMs by remember { mutableFloatStateOf(selectedPreset.config.holdMs) }
    var releaseMs by remember { mutableFloatStateOf(selectedPreset.config.releaseMs) }
    var reductionDb by remember { mutableFloatStateOf(selectedPreset.config.reductionDb) }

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
                Surface(shape = RoundedCornerShape(12.dp), color = CyanAccent.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Noise Gate",
                        tint = CyanAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text("Smart Noise Gate & Silence Polisher", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Attenuate room hiss & breaths between spoken phrases", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NoiseGatePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = {
                            selectedPreset = preset
                            thresholdDb = preset.config.thresholdDb
                            attackMs = preset.config.attackMs
                            holdMs = preset.config.holdMs
                            releaseMs = preset.config.releaseMs
                            reductionDb = preset.config.reductionDb
                        },
                        label = { Text(preset.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("gate_preset_${preset.name.lowercase(Locale.US)}"),
                    )
                }
            }

            if (lastGatedPercent != null) {
                Surface(shape = RoundedCornerShape(10.dp), color = MintAccent.copy(alpha = 0.14f)) {
                    Text(
                        text = "Last pass polished $lastGatedPercent% quiet frames cleanly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintAccent,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            GateSliderRow("Threshold", "${thresholdDb.toInt()} dB", thresholdDb, -56f..-16f) { thresholdDb = it }
            GateSliderRow("Reduction Depth", "${reductionDb.toInt()} dB", reductionDb, -50f..-6f) { reductionDb = it }
            GateSliderRow("Attack", "${attackMs.toInt()} ms", attackMs, 1f..50f) { attackMs = it }
            GateSliderRow("Hold", "${holdMs.toInt()} ms", holdMs, 0f..400f) { holdMs = it }
            GateSliderRow("Release", "${releaseMs.toInt()} ms", releaseMs, 20f..600f) { releaseMs = it }

            Button(
                onClick = {
                    onApplyGate(
                        NoiseGateConfig(
                            thresholdDb = thresholdDb,
                            attackMs = attackMs,
                            holdMs = holdMs,
                            releaseMs = releaseMs,
                            reductionDb = reductionDb,
                        ),
                    )
                },
                enabled = hasMasterAudio && !isProcessing,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("apply_noise_gate_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Polishing Silence…")
                } else {
                    Text(if (hasMasterAudio) "Apply Noise Gate to Master" else "Render Audio First")
                }
            }
        }
    }
}

@Composable
private fun GateSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(valueText, fontFamily = JetBrainsMono, color = CyanAccent, style = MaterialTheme.typography.labelMedium)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}
