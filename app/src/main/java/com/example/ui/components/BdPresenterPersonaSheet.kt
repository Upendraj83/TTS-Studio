package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.BdPresenterPersonas
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BdPresenterPersonaSheet(
    onInsertStart: (String) -> Unit,
    onAppendEnd: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                Surface(shape = RoundedCornerShape(12.dp), color = MintAccent.copy(alpha = 0.16f)) {
                    Icon(Icons.Rounded.Badge, contentDescription = "Presenter Personas", tint = MintAccent, modifier = Modifier.padding(10.dp).size(22.dp))
                }
                Column {
                    Text("Bangladeshi Presenter Personas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Voice tone guides & natural openings for real-life roles", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            BdPresenterPersonas.all.forEach { p ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${p.bnTitle} (${p.title})", style = MaterialTheme.typography.titleSmall, color = MintAccent, fontWeight = FontWeight.SemiBold)
                        Text(p.toneGuide, style = MaterialTheme.typography.bodySmall)
                        Text(p.recommendedSettings, style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                        Text("শুরু: \"${p.openingTemplate}\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("শেষ: \"${p.closingTemplate}\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onInsertStart(p.openingTemplate) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("persona_open_${p.id}"),
                            ) {
                                Text("Insert Opening")
                            }
                            OutlinedButton(
                                onClick = { onAppendEnd(p.closingTemplate) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("persona_close_${p.id}"),
                            ) {
                                Text("Append Outro")
                            }
                        }
                    }
                }
            }
        }
    }
}
