package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ShareUtils
import com.example.engine.NeuralVoiceProfile
import com.example.engine.PlaybackState
import com.example.engine.TextAnalyzer
import com.example.engine.VoiceEmbeddingProfile
import com.example.engine.VoiceSampleAnalyzer
import com.example.ui.VoiceEmbeddingUiState
import com.example.ui.components.AudioPlayerCard
import com.example.ui.components.EmbeddingRadarCanvas
import com.example.ui.components.EmbeddingSpectrumCanvas
import com.example.ui.components.EmptyStudioPlaceholder
import com.example.ui.components.NeuralVoiceRecorderConsole
import com.example.ui.components.StudioCard
import com.example.ui.components.VoiceBadgePill
import com.example.ui.components.profileAccentColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import kotlin.math.roundToInt

private enum class EmbeddingChartMode(val label: String) {
    SPECTRUM("Spectrum"),
    RADAR("Radar"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceEmbeddingScreen(
    state: VoiceEmbeddingUiState,
    savedEmbeddings: List<VoiceEmbeddingProfile>,
    playback: PlaybackState,
    activeAuditionKey: String?,
    onStartRecording: () -> Unit,
    onStopAndAnalyze: () -> Unit,
    onDiscardRecording: () -> Unit = {},
    onImportSampleUri: (Uri) -> Unit,
    onAnalyzeWithAi: () -> Unit,
    onSaveEmbedding: (String) -> Unit,
    onSelectSavedEmbedding: (VoiceEmbeddingProfile) -> Unit,
    onToggleCompareEmbedding: (String) -> Unit,
    onDeleteSavedEmbedding: (String) -> Unit,
    onRenameSavedEmbedding: (String, String) -> Unit = { _, _ -> },
    onExportAllEmbeddings: (List<VoiceEmbeddingProfile>, String) -> Unit = { _, _ -> },
    onImportEmbeddingsUri: (Uri) -> Unit = {},
    onApplyToStudio: (VoiceEmbeddingProfile, Boolean) -> Unit,
    onPreviewMatchedProfile: (NeuralVoiceProfile) -> Unit,
    onStopAudition: () -> Unit,
    onUseMatchedProfile: (NeuralVoiceProfile) -> Unit,
    onTogglePlay: (String) -> Unit,
    onSeek: (Float, String) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLoop: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    var chartMode by rememberSaveable { mutableStateOf(EmbeddingChartMode.SPECTRUM) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveLabelText by remember { mutableStateOf("") }
    var renamingEmbedding by remember { mutableStateOf<VoiceEmbeddingProfile?>(null) }
    var renameText by remember { mutableStateOf("") }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportEmbeddingsUri(uri)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onStartRecording()
        } else {
            onNotify("Microphone permission is required to record a voice sample.")
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportSampleUri(uri)
    }

    val current = state.currentProfile
    val compareProfile = remember(savedEmbeddings, state.compareEmbeddingId, current?.id) {
        savedEmbeddings.firstOrNull { it.id == state.compareEmbeddingId && it.id != current?.id }
    }
    val matches = remember(current) {
        current?.let { VoiceSampleAnalyzer.matchNeuralProfiles(it, topCount = 3) }.orEmpty()
    }
    val compareSimilarity = remember(current, compareProfile) {
        if (current != null && compareProfile != null) {
            (VoiceSampleAnalyzer.cosineSimilarity(current.embeddingBands, compareProfile.embeddingBands) * 100f).roundToInt()
        } else {
            null
        }
    }

    if (showSaveDialog && current != null) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Voice Embedding") },
            text = {
                OutlinedTextField(
                    value = saveLabelText,
                    onValueChange = { saveLabelText = it },
                    label = { Text("Profile name") },
                    placeholder = { Text("e.g. My Warm Studio Voice") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberWarning,
                        focusedLabelColor = AmberWarning,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("embedding_save_name_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = saveLabelText.trim().ifBlank { current.label }
                        onSaveEmbedding(trimmed)
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberWarning,
                        contentColor = Color(0xFF1A1200),
                    ),
                    modifier = Modifier.testTag("embedding_save_confirm_button"),
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    renamingEmbedding?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingEmbedding = null },
            title = { Text("Rename Voice Embedding") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Profile name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberWarning,
                        focusedLabelColor = AmberWarning,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("embedding_rename_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = renameText.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameSavedEmbedding(target.id, trimmed)
                        }
                        renamingEmbedding = null
                    },
                    enabled = renameText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberWarning,
                        contentColor = Color(0xFF1A1200),
                    ),
                    modifier = Modifier.testTag("embedding_rename_confirm_button"),
                ) {
                    Text("Rename", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingEmbedding = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Capture & Import Studio Card
        item {
            StudioCard(highlighted = state.isRecording || state.isAnalyzing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(AmberWarning.copy(alpha = 0.25f), VioletAccent.copy(alpha = 0.22f)),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = if (state.isRecording) CoralError else AmberWarning,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Custom Voice Embedding Lab",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Record 3–15 seconds of clean speech or import a clip to extract acoustic features and preview its neural voice fingerprint.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                NeuralVoiceRecorderConsole(
                    isRecording = state.isRecording,
                    telemetry = state.recordingTelemetry,
                    liveSnrDb = state.recordingSnrDb,
                    timelineHistory = state.recordingTimeline,
                    elapsedMs = state.recordingElapsedMs,
                    isAnalyzing = state.isAnalyzing,
                    recordButtonLabel = "Record Sample",
                    stopButtonLabel = "Stop & Analyze",
                    targetMinSec = 3,
                    targetMaxSec = 15,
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
                    onStopRecord = onStopAndAnalyze,
                    onDiscardRecord = onDiscardRecording,
                    errorMessage = state.errorMessage,
                    recordTestTag = "embedding_record_button",
                    stopTestTag = "embedding_stop_button",
                )

                if (!state.isRecording) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        enabled = !state.isAnalyzing,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("embedding_import_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AudioFile,
                            contentDescription = null,
                            tint = AmberWarning,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import Audio Clip", color = AmberWarning, maxLines = 1)
                    }
                }

                if (state.isAnalyzing) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = AmberWarning,
                        )
                        Text(
                            text = "Extracting acoustic fingerprint & pitch contour…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberWarning,
                        )
                    }
                }
            }
        }

        // Error Banner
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

        // Empty hint before first capture
        if (current == null && !state.isAnalyzing) {
            item {
                EmptyStudioPlaceholder(
                    title = "No voice sample analyzed yet",
                    subtitle = "Tap Record Sample and read a sentence aloud, or import an audio clip to inspect your 16-band neural voice embedding and closest voice matches.",
                )
            }
        }

        // Playback + Embedding Fingerprint + Metrics + Matches when a sample exists
        if (current != null) {
            item {
                AudioPlayerCard(
                    title = current.label,
                    subtitle = "${TextAnalyzer.formatShortDuration(current.durationMs)} · ${current.sampleRate / 1000} kHz · Quality ${current.qualityScore}/100",
                    audioPath = current.samplePath,
                    durationMs = current.durationMs,
                    peaks = current.waveformPeaks,
                    mixStats = null,
                    playback = playback,
                    onTogglePlay = onTogglePlay,
                    onSeek = onSeek,
                    onShareWav = {
                        ShareUtils.shareAudioFile(context, current.samplePath, current.label)
                    },
                    onCycleSpeed = onCycleSpeed,
                    onToggleLoop = onToggleLoop,
                )
            }

            // 16-Band Embedding Fingerprint Card
            item {
                StudioCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Neural Voice Embedding",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "EMB-${current.embeddingHash}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = AmberWarning,
                            )
                        }
                        VoiceBadgePill(
                            text = when {
                                current.qualityScore >= 80 -> "Studio Ready"
                                current.qualityScore >= 58 -> "Good Sample"
                                else -> "Low SNR"
                            },
                            color = when {
                                current.qualityScore >= 80 -> MintAccent
                                current.qualityScore >= 58 -> AmberWarning
                                else -> CoralError
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Visualizer toggle (Spectrum / Radar)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        EmbeddingChartMode.entries.forEach { tab ->
                            val selected = chartMode == tab
                            val bg by animateColorAsState(
                                targetValue = if (selected) AmberWarning.copy(alpha = 0.18f) else Color.Transparent,
                                label = "chartTabBg",
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .clickable { chartMode = tab }
                                    .testTag("embedding_chart_${tab.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = if (tab == EmbeddingChartMode.SPECTRUM) Icons.Rounded.GraphicEq else Icons.Rounded.Radar,
                                    contentDescription = null,
                                    tint = if (selected) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    when (chartMode) {
                        EmbeddingChartMode.SPECTRUM -> EmbeddingSpectrumCanvas(
                            bands = current.embeddingBands,
                            compareBands = compareProfile?.embeddingBands,
                        )
                        EmbeddingChartMode.RADAR -> EmbeddingRadarCanvas(
                            bands = current.embeddingBands,
                            compareBands = compareProfile?.embeddingBands,
                        )
                    }

                    if (compareProfile != null && compareSimilarity != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MintAccent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MintAccent.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Overlay: ${compareProfile.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "$compareSimilarity% cosine match",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MintAccent,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Acoustic Metrics Grid (2 rows x 3 cols)
                    val pitchLabel = if (current.pitchMeanHz > 0f) "${current.pitchMeanHz.roundToInt()} Hz" else "N/A"
                    val rangeLabel = if (current.pitchMaxHz > 0f) {
                        "${current.pitchMinHz.roundToInt()}–${current.pitchMaxHz.roundToInt()}"
                    } else {
                        "N/A"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetricTile("Avg Pitch", pitchLabel, CyanAccent, Modifier.weight(1f))
                        MetricTile("Range Hz", rangeLabel, VioletAccent, Modifier.weight(1f))
                        MetricTile("Centroid", "${current.spectralCentroidHz.roundToInt()} Hz", AmberWarning, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetricTile("Speech %", "${(current.voicedRatio * 100f).roundToInt()}%", MintAccent, Modifier.weight(1f))
                        MetricTile("RMS Level", "${current.rmsDbfs.roundToInt()} dB", CyanAccent, Modifier.weight(1f))
                        MetricTile("Quality", "${current.qualityScore}/100", AmberWarning, Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                saveLabelText = current.label
                                showSaveDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = AmberWarning.copy(alpha = 0.16f),
                                contentColor = AmberWarning,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("embedding_save_button"),
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Profile", maxLines = 1)
                        }

                        Button(
                            onClick = { onApplyToStudio(current, false) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanAccent,
                                contentColor = Color(0xFF04101A),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("embedding_apply_studio_button"),
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Use Tuning", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val report = buildString {
                                    append("Voice Fingerprint: ").append(current.label).append('\n')
                                    append("Avg Pitch: ").append(pitchLabel).append(" (Range: ").append(rangeLabel).append(" Hz)\n")
                                    append("Spectral Centroid: ").append(current.spectralCentroidHz.roundToInt()).append(" Hz\n")
                                    append("Speech Ratio: ").append((current.voicedRatio * 100f).roundToInt()).append("%\n")
                                    append("RMS Level: ").append(current.rmsDbfs.roundToInt()).append(" dBFS\n")
                                    append("Quality Score: ").append(current.qualityScore).append("/100")
                                    current.aiInsight?.let { ai ->
                                        append("\n\nAI Insight (").append(ai.modelId).append("):\n").append(ai.summary)
                                    }
                                }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Voice Acoustic Report", report))
                                onNotify("Copied acoustic fingerprint report")
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("embedding_copy_report_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Report", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val json = VoiceSampleAnalyzer.serializeProfiles(listOf(current))
                                val slug = current.label.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "voice_fingerprint" }
                                ShareUtils.shareSubtitleFile(
                                    context = context,
                                    content = json,
                                    fileName = "${slug}.json",
                                    mimeType = "application/json",
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("embedding_export_json_button"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON", maxLines = 1)
                        }
                    }
                }
            }

            // AI Voice Character Analysis Card
            item {
                val ai = current.aiInsight
                StudioCard(highlighted = ai != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = VioletAccent,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "AI Vocal Character",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (ai != null) {
                            VoiceBadgePill(ai.modelId, MintAccent)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (ai == null) {
                        Text(
                            text = "Analyze vocal timbre, detected language/accent, speaking style, and recommended TTS rate & pitch directly from this sample.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onAnalyzeWithAi,
                            enabled = !state.isAiAnalyzing,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VioletAccent,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("embedding_ai_analyze_button"),
                        ) {
                            if (state.isAiAnalyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analyzing vocal character…")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Analyze with AI", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Text(
                            text = ai.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            VoiceBadgePill(ai.suggestedTone, AmberWarning)
                            VoiceBadgePill(ai.detectedLanguage, CyanAccent)
                            VoiceBadgePill(ai.speakingStyle, VioletAccent)
                            VoiceBadgePill(
                                "Rate ${signedInt(ai.recommendedRatePercent)}% · Pitch ${signedInt(ai.recommendedPitchPercent)}%",
                                MintAccent,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = { onApplyToStudio(current, true) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = VioletAccent.copy(alpha = 0.2f),
                                contentColor = VioletAccent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("embedding_apply_ai_tuning_button"),
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Apply AI Recommended Tuning", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Closest Neural Voice Matches
            if (matches.isNotEmpty()) {
                item {
                    Text(
                        text = "Closest Neural Voice Matches",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                items(matches, key = { "match_${it.profile.id}" }) { match ->
                    val accent = profileAccentColor(match.profile.colorSlot)
                    val isPlaying = activeAuditionKey == match.profile.id
                    StudioCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = match.profile.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${match.profile.accent.label} · ${match.matchReason}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = "${match.similarityPercent}%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LinearProgressIndicator(
                            progress = { match.similarityPercent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = accent,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    if (isPlaying) onStopAudition() else onPreviewMatchedProfile(match.profile)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (isPlaying) CoralError.copy(alpha = 0.18f) else accent.copy(alpha = 0.14f),
                                    contentColor = if (isPlaying) CoralError else accent,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isPlaying) "Stop" else "Preview", maxLines = 1)
                            }
                            Button(
                                onClick = { onUseMatchedProfile(match.profile) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanAccent,
                                    contentColor = Color(0xFF04101A),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text("Use Voice", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Saved Custom Voice Embeddings Library
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = AmberWarning,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Saved Voice Embeddings (${savedEmbeddings.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { jsonImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("embedding_import_library_json_button"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import JSON", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onExportAllEmbeddings(savedEmbeddings, "voice_embeddings_library") },
                        enabled = savedEmbeddings.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("embedding_export_all_json_button"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export All", maxLines = 1)
                    }
                }
            }
        }

        if (savedEmbeddings.isEmpty()) {
            item {
                Text(
                    text = "Save analyzed samples to compare voice fingerprints over time and reuse custom pitch & rate tuning.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }
        } else {
            items(savedEmbeddings, key = { it.id }) { saved ->
                val isCurrent = current?.id == saved.id
                val isCompared = state.compareEmbeddingId == saved.id
                val simPct = if (current != null && !isCurrent) {
                    (VoiceSampleAnalyzer.cosineSimilarity(current.embeddingBands, saved.embeddingBands) * 100f).roundToInt()
                } else {
                    null
                }
                StudioCard(highlighted = isCurrent || isCompared) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectSavedEmbedding(saved) },
                        ) {
                            Text(
                                text = saved.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "EMB-${saved.embeddingHash.take(8)} · ${saved.pitchMeanHz.roundToInt()} Hz · Q${saved.qualityScore}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = if (isCompared) MintAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (simPct != null) {
                                Text(
                                    text = "$simPct% similar to current",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanAccent,
                                )
                            }
                        }

                        if (!isCurrent) {
                            IconButton(
                                onClick = { onToggleCompareEmbedding(saved.id) },
                                modifier = Modifier.testTag("embedding_compare_${saved.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CompareArrows,
                                    contentDescription = if (isCompared) "Stop comparing" else "Compare embedding",
                                    tint = if (isCompared) MintAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                renameText = saved.label
                                renamingEmbedding = saved
                            },
                            modifier = Modifier.testTag("embedding_rename_${saved.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Rename ${saved.label}",
                                tint = AmberWarning,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = { onApplyToStudio(saved, saved.aiInsight != null) },
                            modifier = Modifier.testTag("embedding_apply_saved_${saved.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Apply tuning to Studio",
                                tint = CyanAccent,
                            )
                        }
                        IconButton(
                            onClick = { onDeleteSavedEmbedding(saved.id) },
                            modifier = Modifier.testTag("embedding_delete_${saved.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete saved embedding",
                                tint = CoralError,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
                maxLines = 1,
            )
        }
    }
}

private fun signedInt(v: Int): String = if (v > 0) "+$v" else "$v"
