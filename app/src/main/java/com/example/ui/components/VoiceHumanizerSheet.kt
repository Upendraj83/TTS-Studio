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
import androidx.compose.material.icons.rounded.RecordVoiceOver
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
import com.example.engine.HumanizerConfig
import com.example.engine.HumanizerPreset
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceHumanizerSheet(
    hasMasterAudio: Boolean,
    isProcessing: Boolean,
    onApplyHumanizer: (HumanizerConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPreset by remember { mutableStateOf(HumanizerPreset.NATURAL_HUMAN) }
    var pitchDrift by remember { mutableFloatStateOf(selectedPreset.config.microPitchDepth) }
    var warmthDb by remember { mutableFloatStateOf(selectedPreset.config.proximityWarmthDb) }
    var breathAmt by remember { mutableFloatStateOf(selectedPreset.config.breathAmount) }
    var driftRate by remember { mutableFloatStateOf(selectedPreset.config.softDriftRateHz) }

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
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Voice Humanizer", tint = MintAccent, modifier = Modifier.padding(10.dp).size(22.dp))
                }
                Column {
                    Text("Voice Humanizer & Breath Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Organic micro-drift, close-mic warmth & natural inhale air", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HumanizerPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = {
                            selectedPreset = preset
                            pitchDrift = preset.config.microPitchDepth
                            warmthDb = preset.config.proximityWarmthDb
                            breathAmt = preset.config.breathAmount
                            driftRate = preset.config.softDriftRateHz
                        },
                        label = { Text(preset.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            HumanizerSlider("Organic Micro-Drift", "${(pitchDrift * 100).toInt()}%", pitchDrift, 0f..1f) { pitchDrift = it }
            HumanizerSlider("Close-Mic Warmth", "+${String.format(Locale.US, "%.1f", warmthDb)} dB", warmthDb, 0f..6f) { warmthDb = it }
            HumanizerSlider("Natural Breath Air", "${(breathAmt * 100).toInt()}%", breathAmt, 0f..1f) { breathAmt = it }
            HumanizerSlider("Drift Rate", "${String.format(Locale.US, "%.2f", driftRate)} Hz", driftRate, 0.1f..1.0f) { driftRate = it }

            Button(
                onClick = {
                    onApplyHumanizer(
                        HumanizerConfig(
                            microPitchDepth = pitchDrift,
                            proximityWarmthDb = warmthDb,
                            breathAmount = breathAmt,
                            softDriftRateHz = driftRate,
                        ),
                    )
                },
                enabled = hasMasterAudio && !isProcessing,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("apply_humanizer_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Humanizing Master…")
                } else {
                    Text(if (hasMasterAudio) "Apply Voice Humanizer" else "Render Audio First")
                }
            }
        }
    }
}

@Composable
private fun HumanizerSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(valueText, fontFamily = JetBrainsMono, color = MintAccent, style = MaterialTheme.typography.labelMedium)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}
