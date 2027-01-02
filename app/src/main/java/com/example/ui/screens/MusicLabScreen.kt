package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.engine.PlaybackState
import com.example.firebase.MusicTrackRecord
import com.example.ui.MusicLabUiState
import com.example.ui.MusicModelOption
import com.example.ui.components.AudioPlayerCard
import com.example.ui.components.EmptyStudioPlaceholder
import com.example.ui.components.StudioCard
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

@Composable
fun MusicLabScreen(
    state: MusicLabUiState,
    savedTracks: List<MusicTrackRecord>,
    playback: PlaybackState,
    onSelectModel: (String) -> Unit,
    onPromptChange: (String) -> Unit,
    onToggleInstrumental: (Boolean) -> Unit,
    onSelectReferenceImage: (Uri) -> Unit,
    onClearReferenceImage: () -> Unit,
    onSelectReferenceAudio: (Uri) -> Unit,
    onClearReferenceAudio: () -> Unit,
    onGenerateMusic: () -> Unit,
    onSendToScenesMp4: () -> Unit = {},
    onLoadSavedPrompt: (MusicTrackRecord) -> Unit = {},
    onTogglePlay: (String) -> Unit,
    onSeek: (Float, String) -> Unit,
    onDeleteTrack: (String) -> Unit,
) {
    val context = LocalContext.current

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onSelectReferenceImage(uri)
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onSelectReferenceAudio(uri)
    }

    val activeModelOption = MusicModelOption.entries.firstOrNull { it.id == state.selectedModelId }
        ?: MusicModelOption.LYRIA_4

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            StudioCard(highlighted = state.isGenerating) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = VioletAccent,
                    )
                    Text(
                        text = "Music Lab (Lyria)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = activeModelOption.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MusicModelOption.entries.forEach { option ->
                        val selected = state.selectedModelId == option.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectModel(option.id) },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VioletAccent.copy(alpha = 0.22f),
                                selectedLabelColor = VioletAccent,
                            ),
                            modifier = Modifier.testTag("music_model_${option.name.lowercase()}"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = state.prompt,
                    onValueChange = onPromptChange,
                    label = { Text("Describe style, mood, tempo, instruments") },
                    minLines = 3,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VioletAccent,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedLabelColor = VioletAccent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("music_prompt_input"),
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val moodPresets = listOf(
                        "Lo-Fi Chill" to "Relaxed lo-fi hip-hop beat with soft Rhodes piano, warm tape hiss, and gentle rain",
                        "Cinematic" to "Emotional cinematic orchestral underscore with swelling strings, subtle piano, and wide reverb",
                        "Podcast Bed" to "Clean upbeat modern acoustic podcast intro loop with soft marimba and light percussion",
                        "Thriller" to "Tense atmospheric dark thriller drone with pulsing sub bass and metallic shimmer",
                        "Bengali Folk" to "Warm acoustic Bengali folk fusion with bamboo flute, gentle dotara melody, and soft tabla groove",
                    )
                    moodPresets.forEach { (label, presetPrompt) ->
                        AssistChip(
                            onClick = { onPromptChange(presetPrompt) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("music_mood_${label.lowercase().replace(" ", "_").replace("-", "_")}"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Instrumental only",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = "Generate underscore without lead vocals",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.instrumentalOnly,
                        onCheckedChange = onToggleInstrumental,
                        colors = SwitchDefaults.colors(checkedTrackColor = VioletAccent),
                        modifier = Modifier.testTag("music_instrumental_switch"),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (activeModelOption == MusicModelOption.LYRIA_3_5) {
                        OutlinedButton(
                            onClick = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("music_pick_image_button"),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = CyanAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = state.referenceImageLabel ?: "Add Image",
                                color = CyanAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (state.referenceImageLabel != null) {
                            IconButton(onClick = onClearReferenceImage) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove reference image")
                            }
                        }
                    }

                    if (activeModelOption == MusicModelOption.LYRIA_4) {
                        OutlinedButton(
                            onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("music_pick_audio_button"),
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = CyanAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = state.referenceAudioLabel ?: "Audio Reference",
                                color = CyanAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (state.referenceAudioLabel != null) {
                            IconButton(onClick = onClearReferenceAudio) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove reference audio")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onGenerateMusic,
                    enabled = !state.isGenerating && state.prompt.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletAccent,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("music_generate_button"),
                ) {
                    if (state.isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generating with ${activeModelOption.label}…")
                    } else {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate with ${activeModelOption.label}", fontWeight = FontWeight.Bold)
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
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Music generation error",
                                style = MaterialTheme.typography.titleSmall,
                                color = CoralError,
                            )
                            Text(
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }

        state.lastGeneratedAsset?.let { asset ->
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioPlayerCard(
                        title = "Generated · ${asset.modelId}",
                        subtitle = asset.textNotes.ifBlank { asset.mimeType },
                        audioPath = asset.file.absolutePath,
                        durationMs = state.lastGeneratedDurationMs,
                        peaks = state.lastGeneratedPeaks,
                        mixStats = null,
                        playback = playback,
                        onTogglePlay = onTogglePlay,
                        onSeek = onSeek,
                        onShareWav = {
                            ShareUtils.shareAudioFile(
                                context = context,
                                audioPath = asset.file.absolutePath,
                                title = "Music Track (${asset.modelId})",
                                mimeType = asset.mimeType,
                            )
                        },
                    )
                    FilledTonalButton(
                        onClick = onSendToScenesMp4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("music_send_to_scenes_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MovieCreation,
                            contentDescription = "Use music in Scenes MP4",
                            tint = CyanAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Use Track in Scenes MP4", fontWeight = FontWeight.SemiBold)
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
                    text = "Saved Music Tracks (${savedTracks.size})",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }

        if (savedTracks.isEmpty()) {
            item {
                EmptyStudioPlaceholder(
                    title = "No saved tracks yet",
                    subtitle = "Generated Lyria track prompts and metadata sync automatically to Firestore.",
                )
            }
        } else {
            items(savedTracks, key = { it.id }) { track ->
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title.ifBlank { "Generated Track" },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${track.modelId} · ${track.mimeType}",
                                style = MaterialTheme.typography.labelSmall,
                                color = VioletAccent,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onLoadSavedPrompt(track) },
                                modifier = Modifier.testTag("saved_music_reload_${track.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = "Reload prompt into editor",
                                    tint = CyanAccent,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteTrack(track.id) },
                                modifier = Modifier.testTag("saved_music_delete_${track.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete music track",
                                    tint = CoralError,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = track.prompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
