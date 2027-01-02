package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.CharacterAgeGroup
import com.example.engine.CustomCharacter
import com.example.engine.TextAnalyzer
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import java.util.UUID

/** Modal builder for saving custom Bangladeshi / family character voice profiles. */
@Composable
fun CustomCharacterBuilderDialog(
    onSave: (CustomCharacter) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var ageGroup by remember { mutableStateOf(CharacterAgeGroup.ADULT) }
    var gender by remember { mutableStateOf("Male") }
    var localeTag by remember { mutableStateOf("bn-BD") }
    var ratePercent by remember { mutableIntStateOf(CharacterAgeGroup.ADULT.defaultRateOffset) }
    var pitchPercent by remember { mutableIntStateOf(CharacterAgeGroup.ADULT.defaultPitchOffset) }
    var sampleText by remember { mutableStateOf("নমস্কার! আমি আজকের গল্পের একটি নতুন চরিত্র।") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text(
                    text = "নতুন চরিত্র তৈরি করুন",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Create & save a reusable family or story character",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("চরিত্রের নাম (e.g. চাচা — করিম)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_char_name_input"),
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("ভূমিকা (e.g. দোকানদার, ফুপু, বন্ধু)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("custom_char_role_input"),
                )
                Text(
                    text = "বয়স (Age Preset)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CharacterAgeGroup.entries, key = { it.id }) { group ->
                        FilterChip(
                            selected = ageGroup == group,
                            onClick = {
                                ageGroup = group
                                ratePercent = group.defaultRateOffset
                                pitchPercent = group.defaultPitchOffset
                            },
                            label = { Text(group.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletAccent.copy(alpha = 0.2f),
                                selectedLabelColor = VioletAccent,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Male" to "পুরুষ", "Female" to "মহিলা").forEach { (key, label) ->
                        FilterChip(
                            selected = gender == key,
                            onClick = { gender = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                                selectedLabelColor = CyanAccent,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                    listOf("bn-BD" to "বাংলা (BD)", "en-US" to "EN").forEach { (tag, label) ->
                        FilterChip(
                            selected = localeTag == tag,
                            onClick = { localeTag = tag },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintAccent.copy(alpha = 0.18f),
                                selectedLabelColor = MintAccent,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                StudioSlider(
                    label = "Voice Pitch",
                    valueText = TextAnalyzer.formatSignedHz(pitchPercent),
                    value = pitchPercent.toFloat(),
                    valueRange = -45f..45f,
                    onValueChange = { pitchPercent = it.toInt() },
                    accentColor = VioletAccent,
                )
                StudioSlider(
                    label = "Speaking Rate",
                    valueText = TextAnalyzer.formatSignedPercent(ratePercent),
                    value = ratePercent.toFloat(),
                    valueRange = -45f..45f,
                    onValueChange = { ratePercent = it.toInt() },
                    accentColor = CyanAccent,
                )
                OutlinedTextField(
                    value = sampleText,
                    onValueChange = { sampleText = it },
                    label = { Text("Sample line") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isNotEmpty()) {
                        onSave(
                            CustomCharacter(
                                id = UUID.randomUUID().toString().take(8),
                                name = cleanName,
                                role = role.trim().ifBlank { "পরিবারের সদস্য" },
                                ageGroup = ageGroup,
                                gender = gender,
                                localeTag = localeTag,
                                ratePercent = ratePercent,
                                pitchPercent = pitchPercent,
                                sampleText = sampleText.trim().ifBlank { "নমস্কার! আমি আজকের গল্পের একটি নতুন চরিত্র।" },
                            ),
                        )
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MintAccent, contentColor = MaterialTheme.colorScheme.onPrimary),
                modifier = Modifier.heightIn(min = 48.dp).testTag("custom_char_save_button"),
            ) {
                Text("সেভ করুন", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("বাতিল")
            }
        },
    )
}
