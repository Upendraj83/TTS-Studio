package com.example.ui.components

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.BdAmbienceMixerEngine
import com.example.engine.BdAmbiencePreset
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BdAmbienceMixerSheet(
    hasMasterAudio: Boolean,
    isProcessing: Boolean,
    onPreviewFile: (String, String) -> Unit,
    onApplyAmbience: (BdAmbiencePreset, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selected by remember { mutableStateOf(BdAmbiencePreset.MONSOON_TIN_ROOF) }
    var levelDb by remember { mutableFloatStateOf(-18f) }
    var previewingId by remember { mutableStateOf<String?>(null) }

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
                Surface(shape = RoundedCornerShape(12.dp), color = CyanAccent.copy(alpha = 0.16f)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = "BD Ambience Mixer", tint = CyanAccent, modifier = Modifier.padding(10.dp).size(22.dp))
                }
                Column {
                    Text("Bangladeshi Real-Life Ambience Mixer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Mix offline local soundscapes gently beneath your voice", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            BdAmbiencePreset.entries.forEach { preset ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected == preset) CyanAccent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = preset }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == preset, onClick = { selected = preset })
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${preset.bnLabel} (${preset.label})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(preset.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(
                            enabled = previewingId == null,
                            onClick = {
                                previewingId = preset.id
                                scope.launch {
                                    try {
                                        val file = withContext(Dispatchers.IO) {
                                            BdAmbienceMixerEngine.renderPreviewWav(context, preset)
                                        }
                                        onPreviewFile(file.absolutePath, preset.label)
                                    } finally {
                                        previewingId = null
                                    }
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("preview_amb_${preset.id}"),
                        ) {
                            if (previewingId == preset.id) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview ${preset.label}", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Ambience Level", style = MaterialTheme.typography.labelLarge)
                Text("${levelDb.toInt()} dB", fontFamily = JetBrainsMono, color = CyanAccent, style = MaterialTheme.typography.labelMedium)
            }
            Slider(value = levelDb, onValueChange = { levelDb = it }, valueRange = -32f..-8f)

            Button(
                onClick = { onApplyAmbience(selected, levelDb) },
                enabled = hasMasterAudio && !isProcessing,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("apply_bd_ambience_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Mixing Ambience…")
                } else {
                    Text(if (hasMasterAudio) "Mix ${selected.bnLabel} onto Master" else "Render Audio First")
                }
            }
        }
    }
}
