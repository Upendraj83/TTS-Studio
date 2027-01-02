package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.engine.PodcastExportEngine
import com.example.engine.SubtitleCue
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PodcastExportSheet(
    initialTitle: String,
    audioPath: String,
    durationMs: Long,
    cues: List<SubtitleCue>,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var episodeTitle by remember { mutableStateOf(initialTitle.ifBlank { "Episode 1" }) }
    var showTitle by remember { mutableStateOf("TTS+Voice Studio Show") }
    var authorName by remember { mutableStateOf("Creator") }
    var activeTab by remember { mutableIntStateOf(0) } // 0=YT, 1=JSON, 2=RSS

    val fileName = remember(audioPath) { File(audioPath).name.ifBlank { "episode.wav" } }
    val bundle = remember(episodeTitle, showTitle, authorName, fileName, durationMs, cues) {
        PodcastExportEngine.buildExport(
            episodeTitle = episodeTitle,
            showTitle = showTitle,
            authorName = authorName,
            summary = "Audio episode generated with TTS+Voice Studio Pro+AI.",
            audioFileName = fileName,
            durationMs = durationMs,
            cues = cues,
        )
    }

    val (activeContent, activeFileExt, activeMime) = when (activeTab) {
        1 -> Triple(bundle.podcastChaptersJson, "chapters.json", "application/json")
        2 -> Triple(bundle.rssItemXml, "episode_rss.xml", "application/xml")
        else -> Triple(bundle.youtubeTimestamps, "chapters.txt", "text/plain")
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
                    color = AmberWarning.copy(alpha = 0.2f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RssFeed,
                        contentDescription = "Podcast RSS & Chapters",
                        tint = AmberWarning,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Podcast RSS & Chapter Exporter",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${bundle.chapterCount} chapter marker(s) built from synced cues",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = episodeTitle,
                onValueChange = { episodeTitle = it },
                label = { Text("Episode Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("podcast_episode_title_input"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = showTitle,
                    onValueChange = { showTitle = it },
                    label = { Text("Show Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = authorName,
                    onValueChange = { authorName = it },
                    label = { Text("Author") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text("YouTube Timestamps") },
                    modifier = Modifier.testTag("podcast_tab_yt"),
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text("Chapters JSON") },
                    modifier = Modifier.testTag("podcast_tab_json"),
                )
                FilterChip(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    label = { Text("RSS XML") },
                    modifier = Modifier.testTag("podcast_tab_rss"),
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = activeContent,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = CyanAccent,
                    modifier = Modifier.padding(12.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Podcast Export", activeContent))
                        onNotify("Copied to clipboard!")
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("podcast_copy_btn"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy")
                }
                Button(
                    onClick = {
                        val safeName = episodeTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "episode" }
                        ShareUtils.shareSubtitleFile(
                            context = context,
                            content = activeContent,
                            fileName = "${safeName}_$activeFileExt",
                            mimeType = activeMime,
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("podcast_share_btn"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share File")
                }
            }
        }
    }
}
