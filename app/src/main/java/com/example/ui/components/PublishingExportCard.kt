package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.engine.AudiogramAspectRatio
import com.example.engine.AudiogramCaptionPosition
import com.example.engine.AudiogramExportConfig
import com.example.engine.AudiogramVisualMode
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import java.io.File

/**
 * Publishing & distribution export panel for a project mix:
 *  - 9:16 Reels or 16:9 YouTube MP4 Audiogram with live FFT spectrum / wave bars,
 *    optional cover image, caption placement & Unicode/Bengali caption rendering
 *  - ZIP Publishing Bundle (WAV + M4A + SRT + VTT + Script + Chapters + Show Notes + Stems)
 *  - Direct Save-As WAV / M4A pickers via Android SAF CreateDocument
 */
@Composable
fun PublishingExportCard(
    projectName: String,
    masterWavPath: String?,
    isExportingVideo: Boolean,
    videoProgress: Float,
    lastAudiogramPath: String?,
    isExportingBundle: Boolean,
    lastBundlePath: String?,
    audiogramConfig: AudiogramExportConfig = AudiogramExportConfig(),
    audiogramCoverLabel: String? = null,
    onSelectAspectRatio: (AudiogramAspectRatio) -> Unit = {},
    onSelectVisualMode: (AudiogramVisualMode) -> Unit = {},
    onSelectCaptionPosition: (AudiogramCaptionPosition) -> Unit = {},
    onWatermarkChange: (String) -> Unit = {},
    onPickCoverUri: (Uri) -> Unit = {},
    onClearCover: () -> Unit = {},
    onExportAudiogram: () -> Unit,
    onExportBundle: () -> Unit,
    onSaveMasterM4aToUri: (Uri) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val slug = remember(projectName) {
        projectName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "tts_project" }
    }
    var pendingFileToSave by remember { mutableStateOf<File?>(null) }
    var showVideoPreview by remember { mutableStateOf(false) }

    val saveGenericLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { uri ->
        val file = pendingFileToSave
        pendingFileToSave = null
        if (uri != null && file != null) {
            ShareUtils.copyFileToUri(context, file, uri)
                .onSuccess { onNotify("Saved ${file.name}") }
                .onFailure { onNotify("Save failed: ${it.localizedMessage}") }
        }
    }

    val saveM4aLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/mp4"),
    ) { uri ->
        if (uri != null) onSaveMasterM4aToUri(uri)
    }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onPickCoverUri(uri)
    }

    StudioCard(modifier = modifier.testTag("publishing_export_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MovieCreation,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = "Publish & Video Export",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "9:16 Reels or 16:9 YouTube MP4 with FFT, cover art & stems ZIP",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Video format, visualizer style & caption position chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AudiogramAspectRatio.entries) { ratio ->
                    FilterChip(
                        selected = audiogramConfig.aspectRatio == ratio,
                        onClick = { onSelectAspectRatio(ratio) },
                        label = { Text(ratio.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                            selectedLabelColor = CyanAccent,
                        ),
                        modifier = Modifier.testTag("video_ratio_${ratio.id}"),
                    )
                }
                items(AudiogramVisualMode.entries) { mode ->
                    FilterChip(
                        selected = audiogramConfig.visualMode == mode,
                        onClick = { onSelectVisualMode(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletAccent.copy(alpha = 0.18f),
                            selectedLabelColor = VioletAccent,
                        ),
                        modifier = Modifier.testTag("video_mode_${mode.id}"),
                    )
                }
                items(AudiogramCaptionPosition.entries) { pos ->
                    FilterChip(
                        selected = audiogramConfig.captionPosition == pos,
                        onClick = { onSelectCaptionPosition(pos) },
                        label = { Text("Sub: ${pos.label}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintAccent.copy(alpha = 0.16f),
                            selectedLabelColor = MintAccent,
                        ),
                        modifier = Modifier.testTag("video_sub_pos_${pos.id}"),
                    )
                }
            }

            OutlinedTextField(
                value = audiogramConfig.watermarkText,
                onValueChange = { onWatermarkChange(it.take(32)) },
                label = { Text("Channel Watermark (Optional)") },
                placeholder = { Text("e.g. Dhaka Drama Studio") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("video_watermark_input"),
            )

            // Optional cover image picker (zero-permission Photo Picker)
            if (audiogramCoverLabel.isNullOrBlank()) {
                FilledTonalButton(
                    onClick = {
                        coverPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pick_video_cover_button"),
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Cover Image (Optional)", maxLines = 1)
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyanAccent.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cover: $audiogramCoverLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onClearCover,
                            modifier = Modifier.testTag("clear_video_cover_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove cover image",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Primary Export Actions: Audiogram MP4 + ZIP Bundle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onExportAudiogram,
                    enabled = !masterWavPath.isNullOrBlank() && !isExportingVideo,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CyanAccent.copy(alpha = 0.18f),
                        contentColor = CyanAccent,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_audiogram_button"),
                ) {
                    if (isExportingVideo) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = CyanAccent,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${(videoProgress * 100).toInt()}%", maxLines = 1)
                    } else {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("MP4 Video", maxLines = 1)
                    }
                }

                FilledTonalButton(
                    onClick = onExportBundle,
                    enabled = !isExportingBundle,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = VioletAccent.copy(alpha = 0.18f),
                        contentColor = VioletAccent,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_zip_bundle_button"),
                ) {
                    if (isExportingBundle) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = VioletAccent,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Packing…", maxLines = 1)
                    } else {
                        Icon(Icons.Rounded.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ZIP Bundle", maxLines = 1)
                    }
                }
            }

            if (isExportingVideo) {
                LinearProgressIndicator(
                    progress = { videoProgress.coerceIn(0f, 1f) },
                    color = CyanAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                )
            }

            // Preview / Share / Save actions for completed Audiogram MP4
            if (!lastAudiogramPath.isNullOrBlank() && File(lastAudiogramPath).exists()) {
                val mp4File = File(lastAudiogramPath)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = { showVideoPreview = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CyanAccent.copy(alpha = 0.16f),
                            contentColor = CyanAccent,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("preview_audiogram_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Preview", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = {
                            ShareUtils.shareBinaryFile(context, mp4File, "$projectName Audiogram", "video/mp4", "Share Audiogram")
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = {
                            pendingFileToSave = mp4File
                            saveGenericLauncher.launch("${slug}_${audiogramConfig.aspectRatio.id}.mp4")
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save", maxLines = 1)
                    }
                }
                if (showVideoPreview) {
                    Mp4PreviewDialog(
                        videoFile = mp4File,
                        title = "$projectName (${audiogramConfig.aspectRatio.label})",
                        isLandscape = audiogramConfig.aspectRatio.width > audiogramConfig.aspectRatio.height,
                        onDismiss = { showVideoPreview = false },
                    )
                }
            }

            // Share / Save actions for completed ZIP Bundle
            if (!lastBundlePath.isNullOrBlank() && File(lastBundlePath).exists()) {
                val zipFile = File(lastBundlePath)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            ShareUtils.shareBinaryFile(context, zipFile, "$projectName Bundle", "application/zip", "Share ZIP Bundle")
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share ZIP", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = {
                            pendingFileToSave = zipFile
                            saveGenericLauncher.launch("${slug}_bundle.zip")
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save ZIP", maxLines = 1)
                    }
                }
            }

            // Direct Save-As WAV / M4A audio files
            if (!masterWavPath.isNullOrBlank() && File(masterWavPath).exists()) {
                val wavFile = File(masterWavPath)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            pendingFileToSave = wavFile
                            saveGenericLauncher.launch("${slug}_master.wav")
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MintAccent.copy(alpha = 0.14f),
                            contentColor = MintAccent,
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_wav_button"),
                    ) {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save WAV", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { saveM4aLauncher.launch("${slug}_master.m4a") },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MintAccent.copy(alpha = 0.14f),
                            contentColor = MintAccent,
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_m4a_button"),
                    ) {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save M4A", maxLines = 1)
                    }
                }
            }
        }
    }
}
