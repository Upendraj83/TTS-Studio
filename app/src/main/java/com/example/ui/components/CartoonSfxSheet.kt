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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.engine.CartoonSfx
import com.example.engine.CartoonSfxEngine
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartoonSfxSheet(
    onPlayFile: (String, String) -> Unit,
    onInsertTag: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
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
                    Icon(Icons.Rounded.MusicNote, contentDescription = "Cartoon SFX Pack", tint = MintAccent, modifier = Modifier.padding(10.dp).size(22.dp))
                }
                Column {
                    Text("Cartoon & BD Drama SFX Pack", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("8 offline synthesized reaction & action cues", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            CartoonSfx.entries.forEach { sfx ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("${sfx.bnLabel} (${sfx.label})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("${sfx.tag} · ${sfx.durationMs}ms", fontFamily = JetBrainsMono, color = CyanAccent, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val file = CartoonSfxEngine.renderToWavFile(context, sfx)
                                    onPlayFile(file.absolutePath, sfx.label)
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("play_sfx_${sfx.id}"),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview ${sfx.label}", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Play")
                            }
                            Button(
                                onClick = { onInsertTag(sfx.tag) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("insert_sfx_${sfx.id}"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Insert tag", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Insert Tag")
                            }
                            OutlinedButton(
                                onClick = {
                                    val file = CartoonSfxEngine.renderToWavFile(context, sfx)
                                    ShareUtils.shareAudioFile(context, file.absolutePath, sfx.label, mimeType = "audio/wav")
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("share_sfx_${sfx.id}"),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share ${sfx.label}", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
