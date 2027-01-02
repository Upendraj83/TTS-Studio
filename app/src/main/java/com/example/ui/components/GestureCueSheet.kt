package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.BdCameraShot
import com.example.engine.BdEmotion
import com.example.engine.BdGesture
import com.example.engine.GestureCueStore
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.VioletAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestureCueSheet(
    scriptText: String,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var entries by remember(scriptText) {
        mutableStateOf(GestureCueStore.buildFromScript(scriptText, GestureCueStore.load(context)))
    }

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
                    Icon(Icons.Rounded.MovieFilter, contentDescription = "Gesture & Camera Cue Builder", tint = VioletAccent, modifier = Modifier.padding(10.dp).size(22.dp))
                }
                Column {
                    Text("Gesture & Camera Direction Sheet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Assign facial emotions, body gestures & shots per line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (entries.isEmpty()) {
                Text("Write a script first to build animation direction cues.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                entries.forEachIndexed { idx, entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("#${idx + 1} · \"${entry.lineSnippet}\"", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BdEmotion.entries.forEach { e ->
                                    FilterChip(
                                        selected = entry.emotion == e,
                                        onClick = {
                                            entries = entries.toMutableList().also { it[idx] = entry.copy(emotion = e) }
                                            GestureCueStore.save(context, entries)
                                        },
                                        label = { Text(e.bnLabel) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BdGesture.entries.forEach { g ->
                                    FilterChip(
                                        selected = entry.gesture == g,
                                        onClick = {
                                            entries = entries.toMutableList().also { it[idx] = entry.copy(gesture = g) }
                                            GestureCueStore.save(context, entries)
                                        },
                                        label = { Text(g.bnLabel) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BdCameraShot.entries.forEach { cam ->
                                    FilterChip(
                                        selected = entry.camera == cam,
                                        onClick = {
                                            entries = entries.toMutableList().also { it[idx] = entry.copy(camera = cam) }
                                            GestureCueStore.save(context, entries)
                                        },
                                        label = { Text(cam.label, color = if (entry.camera == cam) CyanAccent else MaterialTheme.colorScheme.onSurface) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        GestureCueStore.save(context, entries)
                        clipboard.setText(AnnotatedString(GestureCueStore.exportText(entries)))
                        onNotify("Direction sheet copied!")
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("copy_gesture_sheet_button"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy direction sheet", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Full Animation Cue Sheet")
                }
            }
        }
    }
}
