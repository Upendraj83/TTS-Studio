package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import java.io.File

/**
 * Publishing & distribution export panel for a project mix:
 *  - 9:16 MP4 Audiogram video with animated PCM waveform & burned-in captions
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
    onExportAudiogram: () -> Unit,
    onExportBundle: () -> Unit,
    onSaveMasterM4aToUri: (android.net.Uri) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val slug = remember(projectName) {
        projectName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "tts_project" }
    }
    var pendingFileToSave by remember { mutableStateOf<File?>(null) }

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
                        text = "Publish & Bundle Export",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "MP4 audiogram video, full stems ZIP & direct Save As",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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

            // Share / Save actions for completed Audiogram MP4
            if (!lastAudiogramPath.isNullOrBlank() && File(lastAudiogramPath).exists()) {
                val mp4File = File(lastAudiogramPath)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            ShareUtils.shareBinaryFile(context, mp4File, "$projectName Audiogram", "video/mp4", "Share Audiogram")
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share MP4", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = {
                            pendingFileToSave = mp4File
                            saveGenericLauncher.launch("${slug}_audiogram.mp4")
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save MP4", maxLines = 1)
                    }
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
