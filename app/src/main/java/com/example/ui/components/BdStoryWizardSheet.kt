package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.BdStoryPresets
import com.example.engine.BdStoryVibe
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

/** 1-tap AI Story Wizard for generating Bangladeshi urban/rural family audio dramas with auto-cast & ambience. */
@Composable
fun BdStoryWizardSheet(
    isBusy: Boolean,
    onGenerate: (vibe: BdStoryVibe, customTopic: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedVibe by remember { mutableStateOf(BdStoryPresets.storyVibes.first()) }
    var customTopic by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletAccent)
                Column {
                    Text(
                        text = "BD Story Wizard (১-ট্যাপ নাটক)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Auto-casts family voices + picks scene ambience & SFX",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "পরিবেশ বেছে নিন (Pick Scene Vibe)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BdStoryPresets.storyVibes, key = { it.id }) { vibe ->
                        FilterChip(
                            selected = selectedVibe.id == vibe.id,
                            onClick = { selectedVibe = vibe },
                            label = { Text(vibe.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletAccent.copy(alpha = 0.2f),
                                selectedLabelColor = VioletAccent,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("bd_wizard_vibe_${vibe.id}"),
                        )
                    }
                }
                Text(
                    text = "Cast: ${selectedVibe.castProfileIds.keys.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent,
                )
                Text(
                    text = "Sound: ${selectedVibe.ambienceBed.label} + ${selectedVibe.openingSting.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintAccent,
                )
                OutlinedTextField(
                    value = customTopic,
                    onValueChange = { customTopic = it },
                    label = { Text("গল্পের বিষয় (Optional custom idea)") },
                    placeholder = { Text(selectedVibe.defaultTopic) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bd_wizard_topic_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onGenerate(selectedVibe, customTopic.trim()) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = VioletAccent, contentColor = Color.White),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("bd_wizard_generate_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("তৈরি হচ্ছে…")
                } else {
                    Text("গল্প তৈরি করুন", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("বন্ধ করুন")
            }
        },
    )
}
