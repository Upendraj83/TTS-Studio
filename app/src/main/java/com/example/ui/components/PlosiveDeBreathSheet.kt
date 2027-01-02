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
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.material3.Switch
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
import com.example.engine.PlosiveCleanStats
import com.example.engine.PlosivePreset
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlosiveDeBreathSheet(
    hasMasterAudio: Boolean,
    isProcessing: Boolean,
    lastStats: PlosiveCleanStats?,
    onApply: (hpfHz: Int, plosiveRatio: Float, deBreathEnabled: Boolean, breathDb: Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPreset by remember { mutableStateOf(PlosivePreset.PODCAST) }
    var hpfHz by remember { mutableIntStateOf(selectedPreset.hpfHz) }
    var plosiveRatio by remember { mutableFloatStateOf(selectedPreset.plosiveThresholdRatio) }
    var deBreathEnabled by remember { mutableStateOf(selectedPreset.deBreathEnabled) }
    var breathDb by remember { mutableFloatStateOf(selectedPreset.breathReductionDb) }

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
                    color = MintAccent.copy(alpha = 0.18f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Air,
                        contentDescription = "Plosive and Breath Softener",
                        tint = MintAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Plosive & De-Breath Softener",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Tame P/B/ফ mic pops & soften inter-phrase breath noise offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlosivePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = {
                            selectedPreset = preset
                            hpfHz = preset.hpfHz
                            plosiveRatio = preset.plosiveThresholdRatio
                            deBreathEnabled = preset.deBreathEnabled
                            breathDb = preset.breathReductionDb
                        },
                        label = { Text(preset.label) },
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("High-Pass Pop Cutoff", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text("$hpfHz Hz", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                    }
                    Slider(
                        value = hpfHz.toFloat(),
                        onValueChange = { hpfHz = it.toInt() },
                        valueRange = 65f..190f,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Plosive Sensitivity", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        val sens = ((0.55f - plosiveRatio) / 0.35f * 100f).toInt().coerceIn(0, 100)
                        Text("$sens%", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                    }
                    Slider(
                        value = plosiveRatio,
                        onValueChange = { plosiveRatio = it },
                        valueRange = 0.22f..0.52f,
                    )
                }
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gentle Breath-Tail Gate", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Softens quiet gaps without clipping real syllables",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = deBreathEnabled, onCheckedChange = { deBreathEnabled = it })
                    }
                    if (deBreathEnabled) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Breath Attenuation", style = MaterialTheme.typography.labelMedium)
                            Text("-${breathDb.toInt()} dB", style = MaterialTheme.typography.labelSmall, color = MintAccent)
                        }
                        Slider(
                            value = breathDb,
                            onValueChange = { breathDb = it },
                            valueRange = 4f..16f,
                        )
                    }
                }
            }

            if (lastStats != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintAccent.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintAccent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Last pass: HPF ${lastStats.hpfCutoffHz}Hz · ${lastStats.plosiveBurstsTamed} pop bursts tamed · ${lastStats.breathFramesSoftened} breath frames softened · Δ ${"%.1f".format(lastStats.peakDeltaDb)} dB",
                            style = MaterialTheme.typography.bodySmall,
                            color = MintAccent,
                        )
                    }
                }
            }

            Button(
                onClick = { onApply(hpfHz, plosiveRatio, deBreathEnabled, breathDb) },
                enabled = hasMasterAudio && !isProcessing,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("plosive_debreath_apply_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    when {
                        !hasMasterAudio -> "Render Audio First"
                        isProcessing -> "Cleaning Master WAV…"
                        else -> "Apply Plosive & De-Breath DSP"
                    },
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
