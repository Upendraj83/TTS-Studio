package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AcousticFilter
import com.example.engine.DeviceVoiceInfo
import com.example.engine.VoiceMorphEffect
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.VioletAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceCompareSheet(
    voices: List<DeviceVoiceInfo>,
    initialSampleText: String,
    initialVoiceId: String,
    initialFilter: AcousticFilter = AcousticFilter.NONE,
    initialMorph: VoiceMorphEffect = VoiceMorphEffect.NONE,
    isAuditioningSide: String? = null,
    onAuditionSide: (sideLabel: String, sampleText: String, voiceId: String, filter: AcousticFilter, morph: VoiceMorphEffect) -> Unit,
    onApplyPreset: (voiceId: String, filter: AcousticFilter, morph: VoiceMorphEffect) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sampleText by remember {
        mutableStateOf(
            initialSampleText.trim().take(160).ifBlank {
                "নমস্কার! আজ রাতের গল্পটি শুনলে আপনার গায়ে কাঁটা দেবে।"
            },
        )
    }

    val fallbackVoiceId = voices.firstOrNull()?.id ?: "default"
    val secondDefaultVoiceId = voices.firstOrNull { it.id != initialVoiceId }?.id ?: initialVoiceId.ifBlank { fallbackVoiceId }

    var voiceA by remember { mutableStateOf(initialVoiceId.ifBlank { fallbackVoiceId }) }
    var filterA by remember { mutableStateOf(initialFilter) }
    var morphA by remember { mutableStateOf(initialMorph) }

    var voiceB by remember { mutableStateOf(secondDefaultVoiceId) }
    var filterB by remember {
        mutableStateOf(if (initialFilter == AcousticFilter.NONE) AcousticFilter.HALL_REVERB else AcousticFilter.NONE)
    }
    var morphB by remember {
        mutableStateOf(if (initialMorph == VoiceMorphEffect.NONE) VoiceMorphEffect.DEEP_GHOST else VoiceMorphEffect.NONE)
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
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = "A/B Voice Compare",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "A/B Voice Compare",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Audition two voice + FX + morph combos side by side",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = sampleText,
                onValueChange = { sampleText = it },
                label = { Text("Sample line to compare") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("voice_compare_sample_input"),
            )

            CompareSideCard(
                label = "Voice A",
                accentIsPrimary = true,
                voices = voices,
                selectedVoiceId = voiceA,
                selectedFilter = filterA,
                selectedMorph = morphA,
                isBusy = isAuditioningSide == "A",
                anyBusy = isAuditioningSide != null,
                onSelectVoice = { voiceA = it },
                onSelectFilter = { filterA = it },
                onSelectMorph = { morphA = it },
                onListen = { onAuditionSide("A", sampleText, voiceA, filterA, morphA) },
                onApply = {
                    onApplyPreset(voiceA, filterA, morphA)
                    onDismiss()
                },
                testTagPrefix = "compare_a",
            )

            HorizontalDivider()

            CompareSideCard(
                label = "Voice B",
                accentIsPrimary = false,
                voices = voices,
                selectedVoiceId = voiceB,
                selectedFilter = filterB,
                selectedMorph = morphB,
                isBusy = isAuditioningSide == "B",
                anyBusy = isAuditioningSide != null,
                onSelectVoice = { voiceB = it },
                onSelectFilter = { filterB = it },
                onSelectMorph = { morphB = it },
                onListen = { onAuditionSide("B", sampleText, voiceB, filterB, morphB) },
                onApply = {
                    onApplyPreset(voiceB, filterB, morphB)
                    onDismiss()
                },
                testTagPrefix = "compare_b",
            )
        }
    }
}

@Composable
private fun CompareSideCard(
    label: String,
    accentIsPrimary: Boolean,
    voices: List<DeviceVoiceInfo>,
    selectedVoiceId: String,
    selectedFilter: AcousticFilter,
    selectedMorph: VoiceMorphEffect,
    isBusy: Boolean,
    anyBusy: Boolean,
    onSelectVoice: (String) -> Unit,
    onSelectFilter: (AcousticFilter) -> Unit,
    onSelectMorph: (VoiceMorphEffect) -> Unit,
    onListen: () -> Unit,
    onApply: () -> Unit,
    testTagPrefix: String,
) {
    val accent = if (accentIsPrimary) CyanAccent else VioletAccent
    val displayVoices = remember(voices, selectedVoiceId) {
        val bn = voices.filter { it.localeTag.startsWith("bn", ignoreCase = true) }
        val en = voices.filter { it.localeTag.startsWith("en", ignoreCase = true) }
        val selected = voices.firstOrNull { it.id == selectedVoiceId }
        (listOfNotNull(selected) + bn + en + voices).distinctBy { it.id }.take(12)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
            )

            Text(
                text = "Voice",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                displayVoices.forEach { v ->
                    FilterChip(
                        selected = v.id == selectedVoiceId,
                        onClick = { onSelectVoice(v.id) },
                        label = {
                            Text(
                                text = "${v.displayName} (${v.localeTag})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("${testTagPrefix}_voice_${v.id}"),
                    )
                }
            }

            Text(
                text = "Acoustic FX",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AcousticFilter.entries.forEach { fx ->
                    FilterChip(
                        selected = fx == selectedFilter,
                        onClick = { onSelectFilter(fx) },
                        label = { Text(fx.label, maxLines = 1) },
                        modifier = Modifier.testTag("${testTagPrefix}_fx_${fx.id}"),
                    )
                }
            }

            Text(
                text = "Voice Morph",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VoiceMorphEffect.entries.forEach { morph ->
                    FilterChip(
                        selected = morph == selectedMorph,
                        onClick = { onSelectMorph(morph) },
                        label = { Text(morph.label, maxLines = 1) },
                        modifier = Modifier.testTag("${testTagPrefix}_morph_${morph.id}"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onListen,
                    enabled = !anyBusy,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("${testTagPrefix}_listen_btn"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBusy) "Rendering…" else "Listen $label", maxLines = 1)
                }
                Button(
                    onClick = onApply,
                    enabled = !anyBusy,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("${testTagPrefix}_apply_btn"),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Apply $label", maxLines = 1)
                }
            }
        }
    }
}
