package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.rounded.Groups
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.CharacterBibleUiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterBibleSheet(
    state: CharacterBibleUiState,
    hasScript: Boolean,
    onGenerate: (preferBengali: Boolean) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var preferBengali by remember { mutableStateOf(true) }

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
                Surface(shape = RoundedCornerShape(12.dp), color = VioletAccent.copy(alpha = 0.18f)) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = "AI Character Bible and Casting Guide",
                        tint = VioletAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text("AI Character Bible & Casting", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Backstories, catchphrases & recommended pitch/speed/pan settings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = preferBengali,
                    onClick = { preferBengali = true },
                    label = { Text("বাংলা (Bengali)") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                )
                FilterChip(
                    selected = !preferBengali,
                    onClick = { preferBengali = false },
                    label = { Text("English") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                )
            }

            Button(
                onClick = { onGenerate(preferBengali) },
                enabled = hasScript && !state.isLoading,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("generate_character_bible_button"),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Analyzing Cast & Voices…")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (hasScript) "Build Character Bible" else "Enter Script First")
                }
            }

            state.errorMessage?.let {
                Text(it, color = CoralError, style = MaterialTheme.typography.bodySmall)
            }

            val report = state.report
            if (report != null) {
                if (report.ensembleNote.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CyanAccent.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(report.ensembleNote, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                    }
                }
                report.characters.forEach { c ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(c.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(c.role, style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                            }
                            if (c.ageAndTone.isNotBlank()) {
                                Text("Tone: ${c.ageAndTone}", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                            }
                            if (c.personality.isNotBlank()) {
                                Text(c.personality, style = MaterialTheme.typography.bodySmall)
                            }
                            if (c.catchphrase.isNotBlank()) {
                                Text("“${c.catchphrase}”", style = MaterialTheme.typography.bodySmall, color = MintAccent, fontWeight = FontWeight.Medium)
                            }
                            Text(
                                text = "Pitch: ${c.recommendedPitch} · Speed: ${c.recommendedSpeed} · Pan: ${c.recommendedPan}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (c.castingNote.isNotBlank()) {
                                Text("Direction: ${c.castingNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        val txt = buildString {
                            appendLine("=== CHARACTER BIBLE & CASTING GUIDE ===")
                            if (report.ensembleNote.isNotBlank()) appendLine(report.ensembleNote).appendLine()
                            report.characters.forEach { c ->
                                appendLine("${c.name} (${c.role}) — ${c.ageAndTone}")
                                if (c.personality.isNotBlank()) appendLine("  Personality: ${c.personality}")
                                if (c.catchphrase.isNotBlank()) appendLine("  Catchphrase: \"${c.catchphrase}\"")
                                appendLine("  Voice: Pitch ${c.recommendedPitch} | Speed ${c.recommendedSpeed} | Pan ${c.recommendedPan}")
                                if (c.castingNote.isNotBlank()) appendLine("  Direction: ${c.castingNote}")
                                appendLine()
                            }
                        }.trim()
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Character Bible", txt))
                        onNotify("Copied Character Bible to clipboard")
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy Full Character Bible")
                }
            }
        }
    }
}
