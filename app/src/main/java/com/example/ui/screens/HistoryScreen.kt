package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HistoryEntity
import com.example.data.ShareUtils
import com.example.engine.PlaybackState
import com.example.engine.TextAnalyzer
import com.example.ui.components.EmptyStudioPlaceholder
import com.example.ui.components.MonoCodeBlock
import com.example.ui.components.StudioCard
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private val HISTORY_MODES = listOf("all" to "All", "single" to "Single", "dialogue" to "Dialogue", "project" to "Project")

@Composable
fun HistoryScreen(
    items: List<HistoryEntity>,
    playback: PlaybackState,
    onTogglePlay: (String) -> Unit,
    onReuseInStudio: (HistoryEntity) -> Unit,
    onShareM4a: (String, String) -> Unit,
    onDelete: (HistoryEntity) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var inspectSubtitles by remember { mutableStateOf<HistoryEntity?>(null) }
    var showVtt by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("all") }
    var confirmClearAll by remember { mutableStateOf(false) }

    val filtered = remember(items, query, selectedMode) {
        val q = query.trim().lowercase(Locale.US)
        items.filter { item ->
            val modeOk = selectedMode == "all" || item.mode.equals(selectedMode, ignoreCase = true)
            val queryOk = q.isEmpty() ||
                item.title.lowercase(Locale.US).contains(q) ||
                item.textPreview.lowercase(Locale.US).contains(q) ||
                item.voiceLabel.lowercase(Locale.US).contains(q)
            modeOk && queryOk
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Exports & History", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${filtered.size} of ${items.size} saved renders on device",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (items.isNotEmpty()) {
                    IconButton(
                        onClick = { confirmClearAll = true },
                        modifier = Modifier.testTag("history_clear_all_button"),
                    ) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear all history",
                            tint = CoralError,
                        )
                    }
                }
            }
        }

        if (items.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search title, script, or voice…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HISTORY_MODES) { (id, label) ->
                        val selected = selectedMode == id
                        FilterChip(
                            selected = selected,
                            onClick = { selectedMode = id },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                                selectedLabelColor = CyanAccent,
                            ),
                            modifier = Modifier.testTag("history_filter_$id"),
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStudioPlaceholder(
                    title = if (items.isEmpty()) "No renders yet" else "No matching renders",
                    subtitle = if (items.isEmpty()) {
                        "Synthesize a clip in Single Studio, Dialogue Lab, or Projects to see playable history and subtitle exports here."
                    } else {
                        "Try clearing your search or switching mode filters."
                    },
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val isPlaying = playback.activePath == item.audioPath && playback.isPlaying
                val modeColor = when (item.mode) {
                    "dialogue" -> VioletAccent
                    "project" -> MintAccent
                    else -> CyanAccent
                }
                val dateLabel = remember(item.createdAtMs) {
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                        .format(Date(item.createdAtMs))
                }

                StudioCard(highlighted = isPlaying) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = { onTogglePlay(item.audioPath) },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (isPlaying) modeColor else modeColor.copy(alpha = 0.16f),
                                contentColor = if (isPlaying) MaterialTheme.colorScheme.onPrimary else modeColor,
                            ),
                            modifier = Modifier.testTag("history_play_${item.id}"),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = modeColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, modeColor.copy(alpha = 0.4f)),
                                ) {
                                    Text(
                                        text = item.mode.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = modeColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                                Text(
                                    text = TextAnalyzer.formatShortDuration(item.durationMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.textPreview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${item.voiceLabel} · $dateLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onReuseInStudio(item) },
                                modifier = Modifier.testTag("history_reuse_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.EditNote,
                                    contentDescription = "Reuse script in Studio",
                                    tint = VioletAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    showVtt = false
                                    inspectSubtitles = item
                                },
                                modifier = Modifier.testTag("history_subtitles_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.Subtitles,
                                    contentDescription = "View subtitles",
                                    tint = MintAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onShareM4a(item.audioPath, item.title) },
                                modifier = Modifier.testTag("history_m4a_button"),
                            ) {
                                Text(
                                    text = "M4A",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MintAccent,
                                )
                            }
                            IconButton(
                                onClick = { ShareUtils.shareAudioFile(context, item.audioPath, item.title) },
                                modifier = Modifier.testTag("history_share_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = "Share WAV",
                                    tint = CyanAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onDelete(item) },
                                modifier = Modifier.testTag("history_delete_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete render",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    inspectSubtitles?.let { item ->
        val content = if (showVtt) item.vttContent else item.srtContent
        val ext = if (showVtt) "vtt" else "srt"
        AlertDialog(
            onDismissRequest = { inspectSubtitles = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (showVtt) "VTT Subtitles" else "SRT Subtitles")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !showVtt,
                            onClick = { showVtt = false },
                            label = { Text("SRT") },
                        )
                        FilterChip(
                            selected = showVtt,
                            onClick = { showVtt = true },
                            label = { Text("VTT") },
                        )
                    }
                }
            },
            text = {
                MonoCodeBlock(text = content.ifBlank { "No subtitle cues stored." })
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        ShareUtils.shareSubtitleFile(context, content, "${item.id}.$ext")
                    },
                ) {
                    Text("Export .${ext.uppercase(Locale.US)}")
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectSubtitles = null }) { Text("Close") }
            },
        )
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Clear all history?") },
            text = { Text("This removes all ${items.size} saved WAV renders from this device. Your projects and cloud history are unaffected.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAll()
                        confirmClearAll = false
                    },
                ) {
                    Text("Clear All", color = CoralError)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) { Text("Cancel") }
            },
        )
    }
}
