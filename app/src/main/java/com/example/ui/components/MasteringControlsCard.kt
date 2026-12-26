package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.LoudnessTarget
import com.example.engine.MasteringPreset
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent

/** Compact selector strip for studio voice FX presets and RMS loudness normalization targets. */
@Composable
fun MasteringControlsCard(
    selectedPreset: MasteringPreset,
    selectedLoudness: LoudnessTarget,
    onSelectPreset: (MasteringPreset) -> Unit,
    onSelectLoudness: (LoudnessTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    StudioCard(modifier = modifier) {
        Text(
            text = "Voice Mastering FX",
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = selectedPreset.shortHint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MasteringPreset.entries) { preset ->
                val selected = selectedPreset == preset
                FilterChip(
                    selected = selected,
                    onClick = { onSelectPreset(preset) },
                    label = { Text(preset.label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                        selectedLabelColor = CyanAccent,
                    ),
                    modifier = Modifier.testTag("fx_chip_${preset.name.lowercase()}"),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column {
            Text(
                text = "Loudness Target",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LoudnessTarget.entries) { target ->
                    val selected = selectedLoudness == target
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectLoudness(target) },
                        label = { Text(target.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintAccent.copy(alpha = 0.18f),
                            selectedLabelColor = MintAccent,
                        ),
                        modifier = Modifier.testTag("loudness_chip_${target.name.lowercase()}"),
                    )
                }
            }
        }
    }
}
