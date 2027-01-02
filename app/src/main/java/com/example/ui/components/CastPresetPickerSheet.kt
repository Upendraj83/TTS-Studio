package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AccentTag
import com.example.engine.CustomCharacter
import com.example.engine.DeviceVoiceInfo
import com.example.engine.DialogueCastPreset
import com.example.engine.NeuralVoiceProfile
import com.example.engine.TextAnalyzer
import com.example.engine.VoiceDirectoryCatalog
import com.example.engine.VoicePreset
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

private fun neuralColor(slot: Int): Color = when (slot % 5) {
    0 -> CyanAccent
    1 -> VioletAccent
    2 -> MintAccent
    3 -> AmberWarning
    else -> CoralError
}

/**
 * Tabbed modal bottom sheet letting users cast any dialogue speaker to a
 * curated Neural Voice Profile, Custom/Built-in Voice Preset, or raw Device Voice.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CastPresetPickerSheet(
    speakerName: String,
    currentPresetId: String?,
    presets: List<VoicePreset>,
    deviceVoices: List<DeviceVoiceInfo>,
    onSelect: (DialogueCastPreset) -> Unit,
    onAuditionNeural: (NeuralVoiceProfile) -> Unit,
    onAuditionPreset: (DialogueCastPreset) -> Unit,
    onDismiss: () -> Unit,
    customCharacters: List<CustomCharacter> = emptyList(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIndex by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var accentFilter by remember { mutableStateOf(AccentTag.ALL) }

    val neuralProfiles = remember(search, accentFilter, customCharacters) {
        val q = search.trim().lowercase()
        val combined = customCharacters.map { it.toNeuralVoiceProfile() } + VoiceDirectoryCatalog.profiles
        combined.filter { p ->
            (accentFilter == AccentTag.ALL || p.accent == accentFilter) &&
                (q.isEmpty() ||
                    p.name.lowercase().contains(q) ||
                    p.roleTitle.lowercase().contains(q) ||
                    p.accent.label.lowercase().contains(q) ||
                    p.localeTag.lowercase().contains(q) ||
                    p.bestFor.any { it.lowercase().contains(q) })
        }
    }

    val castVoicePresets = remember(presets, search) {
        val q = search.trim().lowercase()
        presets
            .sortedByDescending { it.isCustom }
            .map { DialogueCastPreset.fromVoicePreset(it) }
            .filter { p ->
                q.isEmpty() ||
                    p.displayName.lowercase().contains(q) ||
                    p.subtitle.lowercase().contains(q) ||
                    p.localeTag.lowercase().contains(q)
            }
    }

    val castDeviceVoices = remember(deviceVoices, search) {
        val q = search.trim().lowercase()
        deviceVoices
            .map { DialogueCastPreset.fromDeviceVoice(it) }
            .filter { v ->
                q.isEmpty() ||
                    v.displayName.lowercase().contains(q) ||
                    v.subtitle.lowercase().contains(q) ||
                    v.localeTag.lowercase().contains(q)
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cast Voice · $speakerName",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Choose a neural voice profile, custom preset, or device voice",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close voice picker")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            PrimaryTabRow(
                selectedTabIndex = tabIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = VioletAccent,
            ) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text("Neural (${VoiceDirectoryCatalog.profiles.size})", maxLines = 1) },
                    modifier = Modifier.testTag("cast_tab_neural"),
                )
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text("Presets (${presets.size})", maxLines = 1) },
                    modifier = Modifier.testTag("cast_tab_presets"),
                )
                Tab(
                    selected = tabIndex == 2,
                    onClick = { tabIndex = 2 },
                    text = { Text("Device (${deviceVoices.size})", maxLines = 1) },
                    modifier = Modifier.testTag("cast_tab_device"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search voices, accents, or roles…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cast_picker_search"),
            )

            if (tabIndex == 0) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AccentTag.entries, key = { it.name }) { accent ->
                        val selected = accentFilter == accent
                        FilterChip(
                            selected = selected,
                            onClick = { accentFilter = accent },
                            label = { Text(if (accent == AccentTag.ALL) "All" else accent.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletAccent.copy(alpha = 0.22f),
                                selectedLabelColor = VioletAccent,
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                when (tabIndex) {
                    0 -> {
                        items(neuralProfiles, key = { it.id }) { profile ->
                            val candidateId = "neural_${profile.id}"
                            val isSelected = currentPresetId == candidateId
                            val accent = neuralColor(profile.colorSlot)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelect(DialogueCastPreset.fromNeuralProfile(profile))
                                        onDismiss()
                                    }
                                    .testTag("cast_neural_${profile.id}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) accent.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) accent.copy(alpha = 0.7f)
                                    else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = profile.initials,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JetBrainsMono,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = accent,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = profile.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = accent.copy(alpha = 0.16f),
                                            ) {
                                                Text(
                                                    text = profile.accent.flagCode,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                                    color = accent,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${profile.roleTitle} · ${profile.localeTag}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Rate ${TextAnalyzer.formatSignedPercent(profile.ratePercent)} · Pitch ${TextAnalyzer.formatSignedHz(profile.pitchPercent)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            color = accent.copy(alpha = 0.9f),
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(onClick = { onAuditionNeural(profile) }) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = "Preview ${profile.name}",
                                            tint = accent,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        items(castVoicePresets, key = { it.id }) { preset ->
                            val isSelected = currentPresetId == preset.id
                            val badgeColor = if (preset.sourceTag == "Custom") MintAccent else CyanAccent
                            CastSimpleRow(
                                preset = preset,
                                icon = if (preset.sourceTag == "Custom") Icons.Rounded.AutoAwesome else Icons.Rounded.Tune,
                                accent = badgeColor,
                                isSelected = isSelected,
                                onSelect = {
                                    onSelect(preset)
                                    onDismiss()
                                },
                                onAudition = { onAuditionPreset(preset) },
                            )
                        }
                    }

                    2 -> {
                        items(castDeviceVoices, key = { it.id }) { voice ->
                            val isSelected = currentPresetId == voice.id
                            CastSimpleRow(
                                preset = voice,
                                icon = Icons.Rounded.RecordVoiceOver,
                                accent = CyanAccent,
                                isSelected = isSelected,
                                onSelect = {
                                    onSelect(voice)
                                    onDismiss()
                                },
                                onAudition = { onAuditionPreset(voice) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CastSimpleRow(
    preset: DialogueCastPreset,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onAudition: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) accent.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (isSelected) accent.copy(alpha = 0.7f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = preset.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = accent.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = preset.sourceTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isSelected) {
                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = accent, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onAudition) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = "Preview ${preset.displayName}",
                    tint = accent,
                )
            }
        }
    }
}
