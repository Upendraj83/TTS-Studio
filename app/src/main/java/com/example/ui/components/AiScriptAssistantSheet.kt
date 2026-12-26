package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

private val SCRIPT_TONES = listOf("Conversational", "Warm Storyteller", "Energetic Hook", "News Broadcast", "Dramatic")
private val SCRIPT_LANGUAGES = listOf("English", "Bengali", "Hindi", "Spanish", "French", "Japanese")
private val REWRITE_GOALS = listOf(
    "Polish pacing" to "polish grammar, flow, and natural speaking pauses for text-to-speech",
    "Punchy hook" to "tighten into a punchy, energetic opening hook with vivid phrasing",
    "Warm & calm" to "rewrite in a warm, calm storytelling voice with smoother rhythm",
    "Shorten 30%" to "condense to roughly 70% of the length while preserving all key points",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiScriptAssistantSheet(
    isDialogue: Boolean,
    hasExistingScript: Boolean,
    isBusy: Boolean,
    onGenerate: (topic: String, tone: String, language: String, speakerCount: Int) -> Unit,
    onRewrite: (instruction: String) -> Unit,
    onTranslate: (language: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var topic by remember { mutableStateOf("") }
    var selectedTone by remember { mutableStateOf(SCRIPT_TONES.first()) }
    var selectedLanguage by remember { mutableStateOf(SCRIPT_LANGUAGES.first()) }
    var speakerCount by remember { mutableIntStateOf(2) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (isDialogue) VioletAccent else CyanAccent,
                )
                Text(
                    text = if (isDialogue) "AI Dialogue Writer" else "AI Script Assistant",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text(if (isDialogue) "Dialogue topic or scene" else "Script topic or idea") },
                placeholder = {
                    Text(
                        if (isDialogue) "Two friends debating coffee vs tea in Kolkata"
                        else "60-second intro for a late-night tech podcast",
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("ai_script_topic_input"),
            )

            Text("Tone", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SCRIPT_TONES) { tone ->
                    FilterChip(
                        selected = selectedTone == tone,
                        onClick = { selectedTone = tone },
                        label = { Text(tone) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                            selectedLabelColor = CyanAccent,
                        ),
                    )
                }
            }

            Text("Language", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SCRIPT_LANGUAGES) { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { selectedLanguage = lang },
                        label = { Text(lang) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintAccent.copy(alpha = 0.18f),
                            selectedLabelColor = MintAccent,
                        ),
                    )
                }
            }

            if (isDialogue) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Speakers:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(2, 3, 4).forEach { count ->
                        FilterChip(
                            selected = speakerCount == count,
                            onClick = { speakerCount = count },
                            label = { Text("$count") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletAccent.copy(alpha = 0.2f),
                                selectedLabelColor = VioletAccent,
                            ),
                        )
                    }
                }
            }

            Button(
                onClick = { onGenerate(topic.trim(), selectedTone, selectedLanguage, speakerCount) },
                enabled = !isBusy && topic.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDialogue) VioletAccent else CyanAccent,
                    contentColor = if (isDialogue) Color.White else Color(0xFF04101A),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_generate_script_confirm"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Writing…")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isDialogue) "Generate Dialogue Script" else "Generate Script")
                }
            }

            if (hasExistingScript) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Rewrite Current Script",
                    style = MaterialTheme.typography.titleSmall,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(REWRITE_GOALS) { (label, instruction) ->
                        FilledTonalButton(
                            onClick = { onRewrite(instruction) },
                            enabled = !isBusy,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = MintAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Translate Current Script",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SCRIPT_LANGUAGES) { lang ->
                        FilledTonalButton(
                            onClick = { onTranslate(lang) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MintAccent.copy(alpha = 0.14f),
                                contentColor = MintAccent,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(lang, maxLines = 1)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
