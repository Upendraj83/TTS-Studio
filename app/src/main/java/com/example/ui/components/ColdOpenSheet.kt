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
import com.example.firebase.ColdOpenPack
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

data class ColdOpenUiState(
    val isGenerating: Boolean = false,
    val pack: ColdOpenPack? = null,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColdOpenSheet(
    state: ColdOpenUiState,
    hasScript: Boolean,
    onGenerate: (preferBengali: Boolean) -> Unit,
    onInsertOpening: (String) -> Unit,
    onAppendCliffhanger: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = VioletAccent.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Cold Open AI",
                        tint = VioletAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text("AI Cold Open & Cliffhanger Writer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("3 dramatic hook openings + end-of-episode cliffhanger", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = preferBn,
                    onClick = { preferBn = true },
                    label = { Text("বাংলা") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("cold_open_lang_bn"),
                )
                FilterChip(
                    selected = !preferBn,
                    onClick = { preferBn = false },
                    label = { Text("English") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("cold_open_lang_en"),
                )
            }

            Button(
                onClick = { onGenerate(preferBn) },
                enabled = hasScript && !state.isGenerating,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("generate_cold_open_button"),
            ) {
                if (state.isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Crafting Hooks…")
                } else {
                    Text(if (hasScript) "Generate Cold Opens & Cliffhanger" else "Write a Script First")
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Text(state.errorMessage, color = CoralError, style = MaterialTheme.typography.bodySmall)
            }

            state.pack?.let { pack ->
                if (pack.dramaticBeatNote.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = CyanAccent.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Peak Beat: ${pack.dramaticBeatNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanAccent,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                pack.coldOpens.forEachIndexed { idx, opt ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(opt.style, style = MaterialTheme.typography.labelLarge, color = VioletAccent, fontWeight = FontWeight.SemiBold)
                            Text(opt.script, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(opt.script))
                                        onNotify("Opening copied")
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("copy_cold_open_$idx"),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy hook", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                                Button(
                                    onClick = { onInsertOpening(opt.script) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("insert_cold_open_$idx"),
                                ) {
                                    Text("Prepend to Script")
                                }
                            }
                        }
                    }
                }

                if (pack.cliffhangerClosing.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MintAccent.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Cliffhanger Closing", style = MaterialTheme.typography.labelLarge, color = MintAccent, fontWeight = FontWeight.SemiBold)
                            Text(pack.cliffhangerClosing, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(pack.cliffhangerClosing))
                                        onNotify("Cliffhanger copied")
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("copy_cliffhanger_button"),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy cliffhanger", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                                Button(
                                    onClick = { onAppendCliffhanger(pack.cliffhangerClosing) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("append_cliffhanger_button"),
                                ) {
                                    Text("Append Closing")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
