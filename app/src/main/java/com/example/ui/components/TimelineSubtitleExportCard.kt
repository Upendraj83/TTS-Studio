package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProjectLineEntity
import com.example.data.ShareUtils
import com.example.engine.CueSplitMode
import com.example.engine.LineEmotionConfig
import com.example.engine.TextAnalyzer
import com.example.engine.TimelineSubtitleBuilder
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

/**
 * Generates, previews, downloads (SAF CreateDocument), copies, and shares synchronized
 * SRT and VTT subtitle files directly from project timeline blocks and voice pacing.
 */
@Composable
fun TimelineSubtitleExportCard(
    projectName: String,
    lines: List<ProjectLineEntity>,
    lineEmotions: Map<String, LineEmotionConfig>,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var includeSpeakers by remember { mutableStateOf(true) }
    var splitMode by remember { mutableStateOf(CueSplitMode.AUTO) }
    var previewTab by remember { mutableIntStateOf(0) } // 0 = Cues, 1 = SRT, 2 = VTT

    val subtitleResult = remember(lines, lineEmotions, splitMode, includeSpeakers) {
        TimelineSubtitleBuilder.buildFromProjectTimeline(
            lines = lines,
            emotions = lineEmotions,
            splitMode = splitMode,
            includeSpeakers = includeSpeakers,
        )
    }

    val slug = remember(projectName) { TimelineSubtitleBuilder.safeFileSlug(projectName) }

    val saveSrtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-subrip"),
    ) { uri ->
        if (uri != null) {
            ShareUtils.writeTextToUri(context, uri, subtitleResult.srt)
                .onSuccess { onNotify("Downloaded $slug.srt (${subtitleResult.cues.size} cues)") }
                .onFailure { onNotify("SRT export failed: ${it.localizedMessage}") }
        }
    }

    val saveVttLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/vtt"),
    ) { uri ->
        if (uri != null) {
            ShareUtils.writeTextToUri(context, uri, subtitleResult.vtt)
                .onSuccess { onNotify("Downloaded $slug.vtt (${subtitleResult.cues.size} cues)") }
                .onFailure { onNotify("VTT export failed: ${it.localizedMessage}") }
        }
    }

    val hasExactTakes = subtitleResult.exactTakeCount > 0
    val allExact = subtitleResult.totalLineCount > 0 &&
        subtitleResult.exactTakeCount == subtitleResult.totalLineCount

    StudioCard(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
    ) {
        // Always-visible header + quick sync badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable { expanded = !expanded }
                .testTag("timeline_subtitles_toggle"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Subtitles,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = "Export SRT / VTT Subtitles",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${subtitleResult.cues.size} cues · ${TextAnalyzer.formatShortDuration(subtitleResult.totalDurationMs)} · " +
                            when {
                                allExact -> "Exact take sync (${subtitleResult.exactTakeCount}/${subtitleResult.totalLineCount})"
                                hasExactTakes -> "Hybrid sync (${subtitleResult.exactTakeCount}/${subtitleResult.totalLineCount} rendered)"
                                else -> "Synced to voice pacing"
                            },
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = if (allExact) MintAccent else CyanAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse subtitle export" else "Expand subtitle export",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Direct one-tap Download .SRT and .VTT actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = { saveSrtLauncher.launch("$slug.srt") },
                enabled = subtitleResult.cues.isNotEmpty(),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = CyanAccent.copy(alpha = 0.16f),
                    contentColor = CyanAccent,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("download_timeline_srt_button"),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Download .SRT", maxLines = 1)
            }
            FilledTonalButton(
                onClick = { saveVttLauncher.launch("$slug.vtt") },
                enabled = subtitleResult.cues.isNotEmpty(),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = VioletAccent.copy(alpha = 0.18f),
                    contentColor = VioletAccent,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("download_timeline_vtt_button"),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Download .VTT", maxLines = 1)
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Speaker label toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Include speaker labels",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Switch(
                        checked = includeSpeakers,
                        onCheckedChange = { includeSpeakers = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF041218),
                            checkedTrackColor = MintAccent,
                        ),
                        modifier = Modifier.testTag("timeline_subtitles_speakers_switch"),
                    )
                }

                // Segmentation mode chips
                Text(
                    text = "CUE SEGMENTATION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CueSplitMode.entries, key = { it.name }) { mode ->
                        val selected = splitMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { splitMode = mode },
                            label = { Text(mode.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.20f),
                                selectedLabelColor = CyanAccent,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                selectedBorderColor = CyanAccent.copy(alpha = 0.65f),
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.testTag("subtitle_split_${mode.name.lowercase()}"),
                        )
                    }
                }

                // Preview switcher + Share / Copy bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf("Cues", "SRT", "VTT").forEachIndexed { idx, title ->
                            val selected = previewTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                                    )
                                    .clickable { previewTab = idx }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            val payload = if (previewTab == 2) subtitleResult.vtt else subtitleResult.srt
                            copySubtitlesToClipboard(context, "Timeline Subtitles", payload)
                            onNotify(if (previewTab == 2) "Copied VTT subtitles" else "Copied SRT subtitles")
                        },
                        enabled = subtitleResult.cues.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Copy subtitles",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            if (previewTab == 2) {
                                ShareUtils.shareSubtitleFile(context, subtitleResult.vtt, "$slug.vtt", "text/vtt")
                            } else {
                                ShareUtils.shareSubtitleFile(context, subtitleResult.srt, "$slug.srt", "application/x-subrip")
                            }
                        },
                        enabled = subtitleResult.cues.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "Share subtitle file",
                            tint = MintAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Preview body
                when (previewTab) {
                    0 -> {
                        val previewCues = subtitleResult.cues.take(8)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            previewCues.forEach { cue ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "${TextAnalyzer.formatShortDuration(cue.startMs)}–${TextAnalyzer.formatShortDuration(cue.endMs)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                            color = CyanAccent,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            cue.speaker?.let { sp ->
                                                Text(
                                                    text = sp,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MintAccent,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                            Text(
                                                text = cue.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                            if (subtitleResult.cues.size > previewCues.size) {
                                Text(
                                    text = "+${subtitleResult.cues.size - previewCues.size} more cues included in export",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    1 -> MonoCodeBlock(text = subtitleResult.srt.ifBlank { "Add non-empty timeline blocks to generate SRT." })
                    2 -> MonoCodeBlock(text = subtitleResult.vtt.ifBlank { "WEBVTT" })
                }
            }
        }
    }
}

private fun copySubtitlesToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}
