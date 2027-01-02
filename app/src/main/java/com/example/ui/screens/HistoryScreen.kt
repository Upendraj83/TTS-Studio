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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallMerge
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import com.example.data.HistoryEntity
import com.example.data.ShareUtils
import com.example.engine.DramaSfxSting
import com.example.engine.PlaybackState
import com.example.engine.TextAnalyzer
import com.example.engine.VideoExportItem
import com.example.engine.VideoExportScanner
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.example.ui.components.EmptyStudioPlaceholder
import com.example.ui.components.MonoCodeBlock
import com.example.ui.components.Mp4PreviewDialog
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private val HISTORY_MODES = listOf(
    "all" to "All",
    "favorites" to "Favorites",
    "single" to "Single",
    "dialogue" to "Dialogue",
    "project" to "Project",
    "videos" to "Videos",
)

private val HISTORY_SORTS = listOf(
    "newest" to "Newest",
    "oldest" to "Oldest",
    "longest_or_largest" to "Longest / Largest",
    "title" to "A–Z",
)

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    return String.format(Locale.US, "%.1f MB", kb / 1024.0)
}

@Composable
fun HistoryScreen(
    items: List<HistoryEntity>,
    exportedVideos: List<VideoExportItem> = emptyList(),
    playback: PlaybackState,
    onTogglePlay: (String) -> Unit,
    onReuseInStudio: (HistoryEntity) -> Unit,
    onSendToScenesMp4: (HistoryEntity) -> Unit = {},
    onShareM4a: (String, String) -> Unit,
    onDelete: (HistoryEntity) -> Unit,
    onDeleteVideo: (VideoExportItem) -> Unit = {},
    onRefreshVideos: () -> Unit = {},
    onClearAll: () -> Unit,
    onClearAllVideos: () -> Unit = {},
    favoriteIds: Set<String> = emptySet(),
    onToggleFavorite: (String) -> Unit = {},
    onMergeEpisodes: (List<HistoryEntity>, DramaSfxSting, Boolean) -> Unit = { _, _, _ -> },
    lastMergeChapters: String? = null,
    onDismissMergeChapters: () -> Unit = {},
    onOpenPublishingKit: (title: String, sourceScript: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var inspectSubtitles by remember { mutableStateOf<HistoryEntity?>(null) }
    var previewVideo by remember { mutableStateOf<VideoExportItem?>(null) }
    var showVtt by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("all") }
    var selectedSort by remember { mutableStateOf("newest") }
    var confirmClearAll by remember { mutableStateOf(false) }
    var confirmClearVideos by remember { mutableStateOf(false) }
    var mergeMode by remember { mutableStateOf(false) }
    var selectedForMerge by remember { mutableStateOf(setOf<String>()) }
    var mergeTransitionSting by remember { mutableStateOf(DramaSfxSting.DHOL_BEAT) }
    var mergeIncludeIntroOutro by remember { mutableStateOf(true) }
    val isVideosMode = selectedMode == "videos"

    val totalVideoBytes = remember(exportedVideos) { exportedVideos.sumOf { it.sizeBytes } }

    val filtered = remember(items, query, selectedMode, selectedSort, favoriteIds) {
        val q = query.trim().lowercase(Locale.US)
        val matched = items.filter { item ->
            val modeOk = when (selectedMode) {
                "all" -> true
                "favorites" -> item.id in favoriteIds
                else -> item.mode.equals(selectedMode, ignoreCase = true)
            }
            val queryOk = q.isEmpty() ||
                item.title.lowercase(Locale.US).contains(q) ||
                item.textPreview.lowercase(Locale.US).contains(q) ||
                item.voiceLabel.lowercase(Locale.US).contains(q)
            modeOk && queryOk
        }
        when (selectedSort) {
            "oldest" -> matched.sortedBy { it.createdAtMs }
            "longest_or_largest" -> matched.sortedByDescending { it.durationMs }
            "title" -> matched.sortedBy { it.title.lowercase(Locale.US) }
            else -> matched.sortedByDescending { it.createdAtMs }
        }
    }

    val filteredVideos = remember(exportedVideos, query, selectedSort) {
        val q = query.trim().lowercase(Locale.US)
        val matched = if (q.isEmpty()) exportedVideos
        else exportedVideos.filter {
            it.name.lowercase(Locale.US).contains(q) ||
                it.kindLabel.lowercase(Locale.US).contains(q)
        }
        when (selectedSort) {
            "oldest" -> matched.sortedBy { it.modifiedAtMs }
            "longest_or_largest" -> matched.sortedByDescending { it.sizeBytes }
            "title" -> matched.sortedBy { it.name.lowercase(Locale.US) }
            else -> matched.sortedByDescending { it.modifiedAtMs }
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
                        text = if (isVideosMode) {
                            "${filteredVideos.size} MP4 video(s) · ${formatBytes(totalVideoBytes)} on device"
                        } else {
                            "${filtered.size} of ${items.size} audio renders · ${exportedVideos.size} video(s)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isVideosMode) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRefreshVideos,
                            modifier = Modifier.testTag("history_refresh_videos_button"),
                        ) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "Refresh exported videos",
                                tint = CyanAccent,
                            )
                        }
                        if (exportedVideos.isNotEmpty()) {
                            IconButton(
                                onClick = { confirmClearVideos = true },
                                modifier = Modifier.testTag("history_clear_videos_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteSweep,
                                    contentDescription = "Delete all exported videos",
                                    tint = CoralError,
                                )
                            }
                        }
                    }
                } else if (items.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (items.size >= 2) {
                            FilledTonalIconButton(
                                onClick = {
                                    mergeMode = !mergeMode
                                    if (!mergeMode) selectedForMerge = emptySet()
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (mergeMode) MintAccent else MintAccent.copy(alpha = 0.16f),
                                    contentColor = if (mergeMode) MaterialTheme.colorScheme.onPrimary else MintAccent,
                                ),
                                modifier = Modifier.testTag("history_merge_mode_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.CallMerge,
                                    contentDescription = if (mergeMode) "Exit merge mode" else "Merge episodes",
                                )
                            }
                        }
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
        }

        if (mergeMode && !isVideosMode) {
            item {
                val chosen = items.filter { it.id in selectedForMerge }
                StudioCard(highlighted = chosen.size >= 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Merge Mode (${chosen.size} selected)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MintAccent,
                            )
                            Text(
                                text = "Select 2+ clips to stitch into one Full Episode WAV + SRT.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = {
                                mergeMode = false
                                selectedForMerge = emptySet()
                            },
                        ) {
                            Text("Cancel")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Transition SFX between parts",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(
                            listOf(
                                DramaSfxSting.NONE,
                                DramaSfxSting.DHOL_BEAT,
                                DramaSfxSting.BIRD_CHIRP,
                                DramaSfxSting.EERIE_CHIME,
                                DramaSfxSting.OWL_HOOT,
                                DramaSfxSting.THUNDER,
                            ),
                        ) { sting ->
                            FilterChip(
                                selected = mergeTransitionSting == sting,
                                onClick = { mergeTransitionSting = sting },
                                label = { Text(sting.label, maxLines = 1) },
                                modifier = Modifier.testTag("history_merge_sting_${sting.id}"),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = mergeIncludeIntroOutro,
                            onCheckedChange = { mergeIncludeIntroOutro = it },
                            modifier = Modifier.testTag("history_merge_intro_checkbox"),
                        )
                        Text(
                            text = "Auto Intro & Outro Chime + YouTube Chapters",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            onMergeEpisodes(chosen, mergeTransitionSting, mergeIncludeIntroOutro)
                            mergeMode = false
                            selectedForMerge = emptySet()
                        },
                        enabled = chosen.size >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("history_confirm_merge_button"),
                    ) {
                        Icon(Icons.Rounded.CallMerge, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Merge Episodes (${chosen.size})")
                    }
                }
            }
        }

        if (!lastMergeChapters.isNullOrBlank() && !isVideosMode) {
            item {
                StudioCard(highlighted = true, modifier = Modifier.testTag("history_youtube_chapters_card")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "YouTube Chapters Ready",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = CyanAccent,
                        )
                        Row {
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(lastMergeChapters)) },
                                modifier = Modifier.testTag("history_copy_chapters_button"),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy chapters", tint = MintAccent)
                            }
                            IconButton(
                                onClick = onDismissMergeChapters,
                                modifier = Modifier.testTag("history_dismiss_chapters_button"),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss chapters")
                            }
                        }
                    }
                    Text(
                        text = lastMergeChapters,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (items.isNotEmpty() || exportedVideos.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(if (isVideosMode) "Search video exports…" else "Search title, script, or voice…")
                    },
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
                        val displayLabel = when {
                            id == "videos" && exportedVideos.isNotEmpty() -> "$label (${exportedVideos.size})"
                            id == "favorites" && favoriteIds.isNotEmpty() -> "$label (${favoriteIds.size})"
                            else -> label
                        }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedMode = id
                                if (id == "videos") onRefreshVideos()
                            },
                            label = { Text(displayLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                                selectedLabelColor = CyanAccent,
                            ),
                            modifier = Modifier.testTag("history_filter_$id"),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HISTORY_SORTS) { (id, label) ->
                        val selected = selectedSort == id
                        val display = when (id) {
                            "longest_or_largest" -> if (isVideosMode) "Largest" else "Longest"
                            else -> label
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { selectedSort = id },
                            label = { Text(display) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletAccent.copy(alpha = 0.2f),
                                selectedLabelColor = VioletAccent,
                            ),
                            modifier = Modifier.testTag("history_sort_$id"),
                        )
                    }
                }
            }
        }

        if (isVideosMode) {
            if (filteredVideos.isEmpty()) {
                item {
                    EmptyStudioPlaceholder(
                        title = if (exportedVideos.isEmpty()) "No exported videos yet" else "No matching videos",
                        subtitle = if (exportedVideos.isEmpty()) {
                            "Render an animated reel in AI Lab > Scenes MP4 or export a project audiogram to browse, preview, and share MP4 videos here."
                        } else {
                            "Try clearing your search filter."
                        },
                    )
                }
            } else {
                items(filteredVideos, key = { it.file.absolutePath }) { video ->
                    val badgeColor = if (video.kindLabel == "Scene MP4") VioletAccent else AmberWarning
                    val dateLabel = remember(video.modifiedAtMs) {
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                            .format(Date(video.modifiedAtMs))
                    }
                    StudioCard(modifier = Modifier.testTag("history_video_card_${video.file.name}")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FilledTonalIconButton(
                                onClick = { previewVideo = video },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = badgeColor.copy(alpha = 0.16f),
                                    contentColor = badgeColor,
                                ),
                                modifier = Modifier.testTag("history_video_play_${video.file.name}"),
                            ) {
                                Icon(Icons.Rounded.Movie, contentDescription = "Preview video")
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = badgeColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f)),
                                    ) {
                                        Text(
                                            text = video.kindLabel.uppercase(Locale.US),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        )
                                    }
                                    Text(
                                        text = if (video.isLandscape) "16:9" else "9:16",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = video.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${TextAnalyzer.formatShortDuration(video.durationMs)} · ${VideoExportScanner.formatFileSize(video.sizeBytes)} · $dateLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilledTonalButton(
                                onClick = { previewVideo = video },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = badgeColor.copy(alpha = 0.16f),
                                    contentColor = badgeColor,
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Preview", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    ShareUtils.shareBinaryFile(
                                        context = context,
                                        file = video.file,
                                        title = video.name,
                                        mimeType = "video/mp4",
                                        chooserLabel = "Share MP4 Video",
                                    )
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = CyanAccent.copy(alpha = 0.16f),
                                    contentColor = CyanAccent,
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share", maxLines = 1)
                            }
                            IconButton(
                                onClick = { onDeleteVideo(video) },
                                modifier = Modifier.testTag("history_video_delete_${video.file.name}"),
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete video ${video.name}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        } else if (filtered.isEmpty()) {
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

                val isFav = item.id in favoriteIds
                val isSelected = item.id in selectedForMerge
                StudioCard(highlighted = isPlaying || isSelected) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (mergeMode) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    selectedForMerge = if (checked) {
                                        selectedForMerge + item.id
                                    } else {
                                        selectedForMerge - item.id
                                    }
                                },
                                modifier = Modifier.testTag("history_select_${item.id}"),
                            )
                        }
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
                                onClick = { onToggleFavorite(item.id) },
                                modifier = Modifier.testTag("history_favorite_${item.id}"),
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = if (isFav) "Remove from favorites" else "Add to favorites",
                                    tint = if (isFav) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            IconButton(
                                onClick = { onOpenPublishingKit(item.title, item.textPreview) },
                                modifier = Modifier.testTag("history_pubkit_${item.id}"),
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = "YouTube & Reels Publishing Kit",
                                    tint = CyanAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onSendToScenesMp4(item) },
                                modifier = Modifier.testTag("history_send_to_scenes_${item.id}"),
                            ) {
                                Icon(
                                    Icons.Rounded.MovieCreation,
                                    contentDescription = "Send audio to Scenes MP4",
                                    tint = AmberWarning,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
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

    if (confirmClearVideos) {
        AlertDialog(
            onDismissRequest = { confirmClearVideos = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete all exported videos?") },
            text = { Text("This deletes all ${exportedVideos.size} rendered MP4 video(s) (${formatBytes(totalVideoBytes)}) from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllVideos()
                        confirmClearVideos = false
                    },
                ) {
                    Text("Delete Videos", color = CoralError)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearVideos = false }) { Text("Cancel") }
            },
        )
    }

    previewVideo?.let { video ->
        Mp4PreviewDialog(
            videoFile = video.file,
            title = video.name,
            isLandscape = video.isLandscape,
            onDismiss = { previewVideo = null },
        )
    }
}
