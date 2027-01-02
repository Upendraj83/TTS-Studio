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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.unit.dp
import com.example.firebase.HumanProsodyReport
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

data class HumanProsodyUiState(
    val isLoading: Boolean = false,
    val report: HumanProsodyReport? = null,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HumanProsodySheet(
    state: HumanProsodyUiState,
    hasScript: Boolean,
    onAnalyze: (preferBengali: Boolean) -> Unit,
    onApplyScript: (String) -> Unit,
    onDismiss: () -> Unit,
) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = VioletAccent.copy(alpha = 0.16f)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Prosody Director", tint = VioletAccent, modifier = Modifier.padding(10.dp).size(22.dp))
                }
                Column {
                    Text("AI Human Prosody & Emotion Director", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Add lifelike pauses, breaths & emphasis cues to your script", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = preferBn, onClick = { preferBn = true }, label = { Text("বাংলা") }, modifier = Modifier.heightIn(min = 48.dp))
                FilterChip(selected = !preferBn, onClick = { preferBn = false }, label = { Text("English") }, modifier = Modifier.heightIn(min = 48.dp))
            }

            Button(
                onClick = { onAnalyze(preferBn) },
                enabled = hasScript && !state.isLoading,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("run_prosody_director_button"),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Directing Emotion & Pauses…")
                } else {
                    Text(if (hasScript) "Direct Script Like a Real Actor" else "Write a Script First")
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Text(state.errorMessage, color = CoralError, style = MaterialTheme.typography.bodySmall)
            }

            state.report?.let { rep ->
                if (rep.deliverySummary.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = CyanAccent.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                        Text(rep.deliverySummary, style = MaterialTheme.typography.bodySmall, color = CyanAccent, modifier = Modifier.padding(10.dp))
                    }
                }
                rep.highlights.forEach { h ->
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (h.phrase.isNotBlank()) Text("\"${h.phrase}\"", style = MaterialTheme.typography.labelLarge, color = MintAccent)
                            Text(h.cueNote, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (rep.directedScript.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Directed Script Preview", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(rep.directedScript, style = MaterialTheme.typography.bodySmall)
                            Button(
                                onClick = { onApplyScript(rep.directedScript) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("apply_prosody_script_button"),
                            ) {
                                Text("Apply Directed Script")
                            }
                        }
                    }
                }
            }
        }
    }
}
