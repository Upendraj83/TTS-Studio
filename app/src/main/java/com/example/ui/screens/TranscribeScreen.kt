package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.core.content.ContextCompat
import com.example.data.ShareUtils
import com.example.engine.TextAnalyzer
import com.example.firebase.TranscriptRecord
import com.example.ui.TranscribeUiState
import com.example.ui.components.EmptyStudioPlaceholder
import com.example.ui.components.NeuralVoiceRecorderConsole
import com.example.ui.components.StudioCard
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

@Composable
fun TranscribeScreen(
    state: TranscribeUiState,
    savedTranscripts: List<TranscriptRecord>,
    onLanguageHintChange: (String) -> Unit,
    onToggleTimestamps: (Boolean) -> Unit,
    onStartRecording: () -> Unit,
    onStopAndTranscribe: () -> Unit,
    onDiscardRecording: () -> Unit = {},
    onTranscribeUri: (Uri) -> Unit,
    onTranslateTranscript: (String) -> Unit,
    onSendToStudio: (String) -> Unit,
    onSendToDialogue: (String) -> Unit,
    onDeleteTranscript: (String) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val filteredTranscripts = remember(savedTranscripts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) savedTranscripts
        else savedTranscripts.filter {
            it.title.lowercase().contains(q) || it.transcriptText.lowercase().contains(q)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onStartRecording()
        } else {
            onNotify("Microphone permission is required to record audio.")
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onTranscribeUri(uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            StudioCard(highlighted = state.isRecording || state.isTranscribing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (state.isRecording) CoralError else CyanAccent),
                    )
                    Text(
                        text = "Audio Transcription",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Record live microphone audio or import an audio file (up to 18 MB) for verbatim streaming transcription.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = state.languageHint,
                    onValueChange = onLanguageHintChange,
                    label = { Text("Language hint (optional)") },
                    placeholder = { Text("e.g. English, Spanish, Japanese") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedLabelColor = CyanAccent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transcribe_language_input"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Timestamps & speaker labels",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Insert [MM:SS] markers and Speaker 1/2 tags",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.includeTimestamps,
                        onCheckedChange = onToggleTimestamps,
                        colors = SwitchDefaults.colors(checkedTrackColor = CyanAccent),
                        modifier = Modifier.testTag("transcribe_timestamps_switch"),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                NeuralVoiceRecorderConsole(
                    isRecording = state.isRecording,
                    telemetry = state.recordingTelemetry,
                    liveSnrDb = state.recordingSnrDb,
                    timelineHistory = state.recordingTimeline,
                    elapsedMs = state.recordingElapsedMs,
                    isAnalyzing = state.isTranscribing,
                    recordButtonLabel = "Record Mic",
                    stopButtonLabel = "Stop & Transcribe",
                    targetMinSec = 1,
                    targetMaxSec = 60,
                    onStartRecord = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            onStartRecording()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onStopRecord = onStopAndTranscribe,
                    onDiscardRecord = onDiscardRecording,
                    errorMessage = state.errorMessage,
                    recordTestTag = "transcribe_record_button",
                    stopTestTag = "transcribe_stop_button",
                )

                if (!state.isRecording) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        enabled = !state.isTranscribing,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("transcribe_pick_file_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AudioFile,
                            contentDescription = null,
                            tint = CyanAccent,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import Audio", color = CyanAccent, maxLines = 1)
                    }
                }

                if (state.isTranscribing) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = CyanAccent,
                        )
                        Text(
                            text = "Transcribing ${state.selectedFileName ?: "audio"}…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CyanAccent,
                        )
                    }
                }
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoralContainer,
                    border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = CoralError,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        if (state.transcriptText.isNotBlank()) {
            item {
                StudioCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.selectedFileName ?: "Transcript",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (state.activeModelId.isNotBlank()) {
                                Text(
                                    text = "Model: ${state.activeModelId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintAccent,
                                )
                            }
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Transcript", state.transcriptText))
                                    onNotify("Copied transcript")
                                },
                                modifier = Modifier.testTag("transcribe_copy_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy transcript",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    val srt = TextAnalyzer.buildSrtFromTranscript(state.transcriptText)
                                    ShareUtils.shareSubtitleFile(
                                        context = context,
                                        content = srt,
                                        fileName = "transcript_${System.currentTimeMillis()}.srt",
                                        mimeType = "application/x-subrip",
                                    )
                                },
                                modifier = Modifier.testTag("transcribe_export_srt_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Subtitles,
                                    contentDescription = "Export SRT subtitles",
                                    tint = CyanAccent,
                                )
                            }
                            IconButton(
                                onClick = {
                                    ShareUtils.shareSubtitleFile(
                                        context = context,
                                        content = state.transcriptText,
                                        fileName = "transcript_${System.currentTimeMillis()}.txt",
                                        mimeType = "text/plain",
                                    )
                                },
                                modifier = Modifier.testTag("transcribe_export_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Export transcript",
                                    tint = MintAccent,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.transcriptText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Translate transcript chips
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Translate before TTS",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanAccent,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Bengali", "Hindi", "English", "Spanish", "French", "Japanese")) { lang ->
                            FilterChip(
                                selected = false,
                                enabled = !state.isTranscribing,
                                onClick = { onTranslateTranscript(lang) },
                                label = { Text(lang) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                ),
                                modifier = Modifier.testTag("transcribe_translate_${lang.lowercase()}"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onSendToStudio(state.transcriptText) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VioletAccent,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("transcribe_send_to_studio_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("To Studio", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { onSendToDialogue(state.transcriptText) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CyanAccent.copy(alpha = 0.16f),
                                contentColor = CyanAccent,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("transcribe_send_to_dialogue_button"),
                        ) {
                            Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("To Dialogue", maxLines = 1)
                        }
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = MintAccent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Cloud Transcripts (${savedTranscripts.size})",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }

        if (savedTranscripts.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search saved transcripts…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("transcribe_search_input"),
                )
            }
        }

        if (savedTranscripts.isEmpty()) {
            item {
                EmptyStudioPlaceholder(
                    title = "No saved transcripts yet",
                    subtitle = "Finished transcriptions sync automatically to your Google account in Firestore.",
                )
            }
        } else if (filteredTranscripts.isEmpty()) {
            item {
                Text(
                    text = "No transcripts match \"$searchQuery\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(filteredTranscripts, key = { it.id }) { item ->
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title.ifBlank { "Transcription" },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${item.modelId} · ${item.mimeType}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent,
                            )
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    val srt = TextAnalyzer.buildSrtFromTranscript(item.transcriptText)
                                    ShareUtils.shareSubtitleFile(
                                        context = context,
                                        content = srt,
                                        fileName = "transcript_${item.id}.srt",
                                        mimeType = "application/x-subrip",
                                    )
                                },
                                modifier = Modifier.testTag("saved_transcript_srt_${item.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Subtitles,
                                    contentDescription = "Export saved transcript as SRT",
                                    tint = CyanAccent,
                                )
                            }
                            IconButton(
                                onClick = { onSendToStudio(item.transcriptText) },
                                modifier = Modifier.testTag("saved_transcript_use_${item.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send transcript to Studio",
                                    tint = VioletAccent,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteTranscript(item.id) },
                                modifier = Modifier.testTag("saved_transcript_delete_${item.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete transcript",
                                    tint = CoralError,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.transcriptText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
