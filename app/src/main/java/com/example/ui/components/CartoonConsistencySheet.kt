package com.example.ui.components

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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.firebase.CartoonConsistencyPack
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

data class CartoonConsistencyUiState(
    val isGenerating: Boolean = false,
    val pack: CartoonConsistencyPack? = null,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartoonConsistencySheet(
    state: CartoonConsistencyUiState,
    hasScript: Boolean,
    onGenerate: (characterName: String, preferBengali: Boolean) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var charName by remember { mutableStateOf("আরিয়ান") }
    var preferBn by remember { mutableStateOf(true) }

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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = VioletAccent.copy(alpha = 0.16f)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Consistency Prompt AI", tint = VioletAccent, modifier = Modifier.padding(10.dp).size(22.dp))
                }
                Column {
                    Text("AI Consistency & Storyboard Pack", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Keep BD human cartoon faces & outfits identical across scenes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            OutlinedTextField(
                value = charName,
                onValueChange = { charName = it },
                label = { Text("Main Character Focus") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("consistency_char_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = preferBn, onClick = { preferBn = true }, label = { Text("বাংলা Notes") }, modifier = Modifier.heightIn(min = 48.dp))
                FilterChip(selected = !preferBn, onClick = { preferBn = false }, label = { Text("English Notes") }, modifier = Modifier.heightIn(min = 48.dp))
            }

            Button(
                onClick = { onGenerate(charName, preferBn) },
                enabled = hasScript && !state.isGenerating,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("generate_consistency_button"),
            ) {
                if (state.isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Building Prompt Pack…")
                } else {
                    Text(if (hasScript) "Generate Consistency & Storyboard" else "Write a Script First")
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Text(state.errorMessage, color = CoralError, style = MaterialTheme.typography.bodySmall)
            }

            state.pack?.let { pack ->
                PromptCopyBlock("Character Lock Prompt (English)", pack.characterLockPrompt, CyanAccent, onNotify) {
                    clipboard.setText(AnnotatedString(pack.characterLockPrompt))
                }
                PromptCopyBlock("Negative Prompt", pack.negativePrompt, CoralError, onNotify) {
                    clipboard.setText(AnnotatedString(pack.negativePrompt))
                }
                if (pack.expressionSheetPrompt.isNotBlank()) {
                    PromptCopyBlock("Expression Sheet Prompt", pack.expressionSheetPrompt, VioletAccent, onNotify) {
                        clipboard.setText(AnnotatedString(pack.expressionSheetPrompt))
                    }
                }
                if (pack.styleLock.isNotBlank() || pack.colorPalette.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (pack.styleLock.isNotBlank()) Text("Style: ${pack.styleLock}", style = MaterialTheme.typography.bodySmall)
                            if (pack.colorPalette.isNotBlank()) Text("Palette: ${pack.colorPalette}", style = MaterialTheme.typography.bodySmall, color = MintAccent)
                        }
                    }
                }

                pack.panels.forEach { panel ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Panel ${panel.panelNumber}: ${panel.sceneTitle} (${panel.cameraShot})", style = MaterialTheme.typography.labelLarge, color = MintAccent, fontWeight = FontWeight.SemiBold)
                            if (panel.actionNote.isNotBlank()) Text(panel.actionNote, style = MaterialTheme.typography.bodySmall)
                            Text(panel.imagePrompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString("${pack.characterLockPrompt}, ${panel.imagePrompt}"))
                                    onNotify("Copied Panel ${panel.panelNumber} + Lock Prompt")
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("copy_panel_${panel.panelNumber}"),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy panel prompt", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy Panel + Lock Prompt")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PromptCopyBlock(
    title: String,
    body: String,
    accent: androidx.compose.ui.graphics.Color,
    onNotify: (String) -> Unit,
    onCopy: () -> Unit,
) {
    Surface(shape = RoundedCornerShape(12.dp), color = accent.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(
                onClick = {
                    onCopy()
                    onNotify("Copied $title")
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $title", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copy")
            }
        }
    }
}
