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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.engine.SubtitleCue
import com.example.engine.SubtitleEditorEngine
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleEditorSheet(
    title: String,
    initialCues: List<SubtitleCue>,
    fallbackScript: String,
    durationMs: Long,
    onApplyCues: (List<SubtitleCue>, String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val baseCues = remember(initialCues, fallbackScript, durationMs) {
        if (initialCues.isNotEmpty()) initialCues
        else SubtitleEditorEngine.fallbackCuesFromScript(fallbackScript, durationMs)
    }
    val editableTexts = remember(baseCues) {
        mutableStateListOf<String>().apply { addAll(baseCues.map { it.text }) }
    }
    var shiftMs by remember { mutableLongStateOf(0L) }

    val previewCues = remember(baseCues, editableTexts.toList(), shiftMs) {
        val edited = baseCues.mapIndexed { idx, cue ->
            cue.copy(text = editableTexts.getOrElse(idx) { cue.text })
        }
        SubtitleEditorEngine.shiftCues(edited, shiftMs)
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CyanAccent.copy(alpha = 0.18f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ClosedCaption,
                        contentDescription = "Subtitle Editor and Time Shifter",
                        tint = CyanAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Subtitle Editor & Time-Shifter",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${previewCues.size} cues · Fix captions or shift timing after trims/bumpers",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Global Time Shift", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        val sign = if (shiftMs > 0) "+" else ""
                        Text("$sign${shiftMs} ms", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                    }
                    Slider(
                        value = shiftMs.toFloat(),
                        onValueChange = { shiftMs = ((it / 50f).roundToLong() * 50L).coerceIn(-2500L, 2500L) },
                        valueRange = -2500f..2500f,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(-500L to "-0.5s", -100L to "-0.1s", 0L to "Reset", 100L to "+0.1s", 500L to "+0.5s").forEach { (delta, lbl) ->
                            FilterChip(
                                selected = delta == 0L && shiftMs == 0L,
                                onClick = { shiftMs = if (delta == 0L) 0L else (shiftMs + delta).coerceIn(-2500L, 2500L) },
                                label = { Text(lbl) },
                            )
                        }
                    }
                }
            }

            if (previewCues.isEmpty()) {
                Text(
                    "Add script text or synthesize audio first to edit subtitles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                previewCues.forEachIndexed { idx, cue ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "#${idx + 1} · ${SubtitleEditorEngine.formatTime(cue.startMs, ",")} → ${SubtitleEditorEngine.formatTime(cue.endMs, ",")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintAccent,
                            )
                            OutlinedTextField(
                                value = editableTexts.getOrElse(idx) { cue.text },
                                onValueChange = { next ->
                                    if (idx in editableTexts.indices) editableTexts[idx] = next
                                },
                                minLines = 1,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val srt = SubtitleEditorEngine.formatSrt(previewCues)
                    onApplyCues(previewCues, srt)
                    onDismiss()
                },
                enabled = previewCues.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("subtitle_editor_apply_button"),
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Apply Updated Subtitles", fontWeight = FontWeight.SemiBold)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val safeName = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "captions" }
                        ShareUtils.shareSubtitleFile(
                            context = context,
                            content = SubtitleEditorEngine.formatSrt(previewCues),
                            fileName = "${safeName}.srt",
                            mimeType = "application/x-subrip",
                        )
                        onNotify("Exported edited .SRT")
                    },
                    enabled = previewCues.isNotEmpty(),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("subtitle_editor_export_srt_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share .SRT")
                }
                OutlinedButton(
                    onClick = {
                        val safeName = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "captions" }
                        ShareUtils.shareSubtitleFile(
                            context = context,
                            content = SubtitleEditorEngine.formatVtt(previewCues),
                            fileName = "${safeName}.vtt",
                            mimeType = "text/vtt",
                        )
                        onNotify("Exported edited .VTT")
                    },
                    enabled = previewCues.isNotEmpty(),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("subtitle_editor_export_vtt_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share .VTT")
                }
            }
        }
    }
}
