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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.example.engine.EpisodeMetadata
import com.example.engine.EpisodeMetadataPackager
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodeMetadataSheet(
    scriptText: String,
    durationMs: Long,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialDraft = remember { EpisodeMetadataPackager.loadDraft(context) }

    var title by remember { mutableStateOf(initialDraft?.title ?: "Episode 1") }
    var showName by remember { mutableStateOf(initialDraft?.showName ?: "My Audio Studio") }
    var artist by remember { mutableStateOf(initialDraft?.artist.orEmpty()) }
    var season by remember { mutableStateOf(initialDraft?.season ?: "1") }
    var episodeNo by remember { mutableStateOf(initialDraft?.episodeNumber ?: "1") }
    var genre by remember { mutableStateOf(initialDraft?.genre ?: "Audio Drama") }
    var description by remember { mutableStateOf(initialDraft?.description.orEmpty()) }
    var copyright by remember { mutableStateOf(initialDraft?.copyright.orEmpty()) }
    var chapters by remember {
        mutableStateOf(EpisodeMetadataPackager.parseChaptersFromScript(scriptText, durationMs))
    }

    fun currentMeta() = EpisodeMetadata(
        title = title,
        showName = showName,
        artist = artist,
        season = season,
        episodeNumber = episodeNo,
        genre = genre,
        description = description,
        copyright = copyright,
        chapters = chapters,
    )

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
                    Icon(
                        imageVector = Icons.Rounded.LibraryBooks,
                        contentDescription = "Episode Metadata Packager",
                        tint = CyanAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text("Episode Metadata & Chapter Pack", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("ID3 info, show-notes & timestamped chapters ready to paste", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Episode Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("meta_title_input"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = showName, onValueChange = { showName = it }, label = { Text("Show / Channel") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Host / Voice") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = season, onValueChange = { season = it }, label = { Text("Season") }, singleLine = true, modifier = Modifier.weight(0.6f))
                OutlinedTextField(value = episodeNo, onValueChange = { episodeNo = it }, label = { Text("Ep #") }, singleLine = true, modifier = Modifier.weight(0.6f))
                OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Episode Description / Summary") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = copyright, onValueChange = { copyright = it }, label = { Text("Copyright / Credit Line") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto-Parsed Chapters (${chapters.size})", style = MaterialTheme.typography.labelLarge)
                        OutlinedButton(
                            onClick = {
                                chapters = EpisodeMetadataPackager.parseChaptersFromScript(scriptText, durationMs)
                                onNotify("Chapters refreshed from script")
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("refresh_chapters_button"),
                        ) {
                            Text("Refresh")
                        }
                    }
                    chapters.forEach { ch ->
                        Text("${ch.timestamp}  ${ch.title}", fontFamily = JetBrainsMono, style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val meta = currentMeta()
                        EpisodeMetadataPackager.saveDraft(context, meta)
                        clipboard.setText(AnnotatedString(EpisodeMetadataPackager.buildJsonManifest(meta)))
                        onNotify("Metadata JSON copied & draft saved")
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_meta_json_button"),
                ) {
                    Text("Copy JSON")
                }
                Button(
                    onClick = {
                        val meta = currentMeta()
                        EpisodeMetadataPackager.saveDraft(context, meta)
                        clipboard.setText(AnnotatedString(EpisodeMetadataPackager.buildShowNotesText(meta)))
                        onNotify("Show-notes & chapters copied!")
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_show_notes_button"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy show notes", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Notes")
                }
            }
        }
    }
}
