package com.example.ui.screens

import android.Manifest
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.ModelTraining
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ShareUtils
import com.example.engine.CloneSampleClip
import com.example.engine.CloneTrainingHyperparams
import com.example.engine.ClonedSpeakerModel
import com.example.engine.DeviceVoiceInfo
import com.example.engine.PlaybackState
import com.example.engine.TextAnalyzer
import com.example.engine.VoiceCloningEngine
import com.example.ui.VoiceCloningUiState
import com.example.ui.components.AudioPlayerCard
import com.example.ui.components.CloneAdaptationSpectrumCanvas
import com.example.ui.components.CloneConvergenceChart
import com.example.ui.components.CloneLearnedEqStrip
import com.example.ui.components.CloneSimilarityGauge
import com.example.ui.components.EmptyStudioPlaceholder
import com.example.ui.components.NeuralVoiceRecorderConsole
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSlider
import com.example.ui.components.VoiceCloneRecordingWizardDialog
import com.example.ui.components.VoicePickerSheet
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import kotlin.math.roundToInt

/**
 * Voice Cloning Studio screen enabling users to build multi-sample few-shot datasets,
 * analyze speaker traits with Gemini multimodal AI, run iterative spectral adaptation
 * training with live loss visualization, audition synthesized speech, and save/sync
 * custom speaker models across devices.
 */
@Composable
fun VoiceCloningStudioScreen(
    state: VoiceCloningUiState,
    savedModels: List<ClonedSpeakerModel>,
    voices: List<DeviceVoiceInfo>,
    playback: PlaybackState,
    onModelNameChange: (String) -> Unit,
    onSelectBaseVoice: (String) -> Unit,
    onStartRecording: () -> Unit,
    onStopAndAddClip: () -> Unit,
    onStopAndAddLabeledClip: (String?, String?) -> Unit = { _, _ -> onStopAndAddClip() },
    onDiscardRecording: () -> Unit = {},
    onImportClipUri: (Uri) -> Unit,
    onRemoveClip: (String) -> Unit,
    onUpdateHyperparams: (CloneTrainingHyperparams) -> Unit,
    onAnalyzeWithAi: () -> Unit,
    onTrainModel: () -> Unit,
    onTestTextChange: (String) -> Unit,
    onSynthesizePreview: () -> Unit,
    onSaveModel: () -> Unit,
    onDeployAsPreset: (ClonedSpeakerModel) -> Unit,
    onLoadSavedModel: (ClonedSpeakerModel) -> Unit,
    onDeleteSavedModel: (String) -> Unit,
    onResetDraft: () -> Unit,
    onAuditionVoice: (String) -> Unit,
    onTogglePlay: (String) -> Unit,
    onSeek: (Float, String) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLoop: () -> Unit,
    onShareM4a: (String, String) -> Unit,
    onExportModelsJson: (List<ClonedSpeakerModel>, String) -> Unit = { _, _ -> },
    onImportModelsJsonUri: (Uri) -> Unit = {},
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showVoicePicker by remember { mutableStateOf(false) }
    var showRecordingWizard by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onStartRecording()
        else onNotify("Microphone permission is needed to record reference voice clips.")
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportClipUri(uri)
    }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportModelsJsonUri(uri)
    }

    val consistency = remember(state.clips) {
        VoiceCloningEngine.computeDatasetConsistency(state.clips)
    }
    val totalClipMs = remember(state.clips) { state.clips.sumOf { it.durationMs } }
    val activeVoiceLabel = remember(voices, state.baseVoiceId) {
        voices.firstOrNull { it.id == state.baseVoiceId }?.displayName
            ?: state.baseVoiceId.ifBlank { "Auto-match best voice" }
    }
    val readinessLabel = when {
        state.clips.isEmpty() -> "No clips"
        state.clips.size == 1 -> "1-shot · add more for stability"
        state.clips.size in 2..3 -> "Few-shot ready"
        else -> "Studio dataset"
    }
    val readinessColor = when {
        state.clips.isEmpty() -> CoralError
        state.clips.size == 1 -> AmberWarning
        else -> MintAccent
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Header Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, VioletAccent.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    VioletAccent.copy(alpha = 0.16f),
                                    CyanAccent.copy(alpha = 0.08f),
                                    Color.Transparent,
                                ),
                            ),
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(VioletAccent, CyanAccent))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Psychology,
                                    contentDescription = null,
                                    tint = Color(0xFF06101B),
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "Voice Cloning Studio",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "Few-shot spectral adaptation & speaker fine-tuning",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = onResetDraft,
                            modifier = Modifier.testTag("clone_reset_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Start new speaker model",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.modelName,
                        onValueChange = onModelNameChange,
                        label = { Text("Speaker model name") },
                        placeholder = { Text("e.g. Host Studio Voice") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clone_model_name_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = readinessColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, readinessColor.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = readinessLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = readinessColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = "${state.clips.size} clips · ${TextAnalyzer.formatShortDuration(totalClipMs)}" +
                                if (state.clips.size > 1) " · $consistency% match" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Button(
                        onClick = { showRecordingWizard = true },
                        enabled = !state.isRecording && !state.isTraining,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanAccent,
                            contentColor = Color(0xFF04141D),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("clone_launch_wizard_button"),
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Guided Recording Wizard (EN / বাংলা)",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // 1. Few-Shot Dataset Card
        item {
            StudioCard(modifier = Modifier.testTag("clone_dataset_card")) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                            Text("1. Reference Voice Dataset", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = "${state.clips.size}/8",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanAccent,
                        )
                    }

                    NeuralVoiceRecorderConsole(
                        isRecording = state.isRecording,
                        telemetry = state.recordingTelemetry,
                        liveSnrDb = state.recordingSnrDb,
                        timelineHistory = state.recordingTimeline,
                        elapsedMs = state.recordingElapsedMs,
                        isAnalyzing = state.isAnalyzingClip,
                        recordButtonLabel = "Record Sample",
                        stopButtonLabel = "Stop & Add Clip",
                        canRecord = state.clips.size < 8,
                        onStartRecord = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) onStartRecording()
                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onStopRecord = onStopAndAddClip,
                        onDiscardRecord = onDiscardRecording,
                        errorMessage = state.errorMessage,
                        recordTestTag = "clone_record_button",
                        stopTestTag = "clone_stop_record_button",
                    )

                    FilledTonalButton(
                        onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                        enabled = !state.isRecording && !state.isAnalyzingClip && state.clips.size < 8,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = VioletAccent.copy(alpha = 0.16f),
                            contentColor = VioletAccent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("clone_import_button"),
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import Audio Sample", maxLines = 1)
                    }

                    if (state.clips.isEmpty()) {
                        Text(
                            text = "Add 2 to 5 clean speech clips (3–15s each) from the same speaker for optimal few-shot adaptation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        state.clips.forEach { clip ->
                            CloneClipRow(
                                clip = clip,
                                onPlay = { onTogglePlay(clip.samplePath) },
                                onRemove = { onRemoveClip(clip.id) },
                            )
                        }
                    }
                }
            }
        }

        // 2. Neural Adaptation Hyperparameters & Base Voice
        item {
            StudioCard(modifier = Modifier.testTag("clone_hyperparams_card")) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MintAccent, modifier = Modifier.size(18.dp))
                        Text("2. Few-Shot Adaptation Controls", style = MaterialTheme.typography.titleSmall)
                    }

                    // Base Voice Selector
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Base Neural Voice", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = activeVoiceLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = { showVoicePicker = true },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("clone_pick_base_voice"),
                            ) {
                                Text("Change")
                            }
                        }
                    }

                    val hp = state.hyperparams
                    StudioSlider(
                        label = "Adaptation Steps (Epochs)",
                        valueText = "${hp.clampedSteps}",
                        value = hp.clampedSteps.toFloat(),
                        valueRange = 4f..24f,
                        onValueChange = { onUpdateHyperparams(hp.copy(adaptationSteps = it.roundToInt())) },
                        accentColor = CyanAccent,
                    )
                    StudioSlider(
                        label = "Spectral Adaptation Strength",
                        valueText = "${hp.clampedStrength}%",
                        value = hp.clampedStrength.toFloat(),
                        valueRange = 0f..100f,
                        onValueChange = { onUpdateHyperparams(hp.copy(adaptationStrength = it.roundToInt())) },
                        accentColor = MintAccent,
                    )
                    StudioSlider(
                        label = "Prosody Match Weight",
                        valueText = "${hp.clampedProsody}%",
                        value = hp.clampedProsody.toFloat(),
                        valueRange = 0f..100f,
                        onValueChange = { onUpdateHyperparams(hp.copy(prosodyMatchWeight = it.roundToInt())) },
                        accentColor = VioletAccent,
                    )
                    StudioSlider(
                        label = "Chest Warmth Shift",
                        valueText = "%+d%%".format(hp.clampedWarmth),
                        value = hp.clampedWarmth.toFloat(),
                        valueRange = -100f..100f,
                        onValueChange = { onUpdateHyperparams(hp.copy(warmthPercent = it.roundToInt())) },
                        accentColor = AmberWarning,
                    )
                    StudioSlider(
                        label = "Air / Breathiness Blend",
                        valueText = "${hp.clampedBreathiness}%",
                        value = hp.clampedBreathiness.toFloat(),
                        valueRange = 0f..100f,
                        onValueChange = { onUpdateHyperparams(hp.copy(breathinessPercent = it.roundToInt())) },
                        accentColor = CyanAccent,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onAnalyzeWithAi,
                            enabled = state.clips.isNotEmpty() && !state.isAiAnalyzing,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = VioletAccent.copy(alpha = 0.20f),
                                contentColor = VioletAccent,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("clone_ai_analyze_button"),
                        ) {
                            if (state.isAiAnalyzing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = VioletAccent)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Analyzing…", maxLines = 1)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI Analyze", maxLines = 1)
                            }
                        }

                        Button(
                            onClick = onTrainModel,
                            enabled = state.clips.isNotEmpty() && !state.isTraining,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintAccent,
                                contentColor = Color(0xFF062118),
                            ),
                            modifier = Modifier
                                .weight(1.25f)
                                .heightIn(min = 48.dp)
                                .testTag("clone_train_button"),
                        ) {
                            if (state.isTraining) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF062118),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Epoch ${state.currentEpoch}/${state.totalEpochs}", maxLines = 1)
                            } else {
                                Icon(Icons.Rounded.ModelTraining, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Train Model", maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (state.isTraining) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = {
                                    if (state.totalEpochs > 0) state.currentEpoch.toFloat() / state.totalEpochs
                                    else 0f
                                },
                                color = MintAccent,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                            )
                            Text(
                                text = state.trainingStatus.ifBlank { "Running few-shot adaptation…" },
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent,
                            )
                        }
                    }

                    state.errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CoralError.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CoralError.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralError,
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                            )
                        }
                    }
                }
            }
        }

        // AI Vocal Persona & Coaching Card
        state.aiAnalysis?.let { ai ->
            item {
                StudioCard(modifier = Modifier.testTag("clone_ai_insight_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(18.dp))
                            Text("AI Vocal Persona · ${ai.modelId}", style = MaterialTheme.typography.titleSmall, color = VioletAccent)
                        }
                        Text(ai.voicePersona, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Cadence: ${ai.accentAndCadence}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanAccent,
                        )
                        Text(
                            text = "Coaching: ${ai.coachingNotes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // 3. Convergence & Spectral Fidelity Metrics
        val trained = state.trainedModel
        if (trained != null) {
            item {
                StudioCard(modifier = Modifier.testTag("clone_metrics_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CloneSimilarityGauge(similarityPercent = trained.similarityScore)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${trained.name} · v${trained.version}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${trained.sampleCount} clips · ${trained.consistencyScore}% consistency",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "Prosody: Rate %+d%% · Pitch %+d%%".format(
                                        trained.matchedRatePercent,
                                        trained.matchedPitchPercent,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintAccent,
                                )
                            }
                        }

                        CloneConvergenceChart(losses = trained.convergenceLosses)
                        CloneAdaptationSpectrumCanvas(
                            targetBands = trained.targetEmbedding,
                            adaptedBands = trained.adaptedEmbedding,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Learned 5-Band Vocal Tract EQ (dB)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            CloneLearnedEqStrip(gainsDb = trained.learnedBandGainsDb)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onSaveModel,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanAccent,
                                    contentColor = Color(0xFF04141D),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("clone_save_model_button"),
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Model", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = { onDeployAsPreset(trained) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MintAccent.copy(alpha = 0.16f),
                                    contentColor = MintAccent,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("clone_deploy_preset_button"),
                            ) {
                                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Preset", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 4. Interactive Preview Synthesis Card
            item {
                StudioCard(modifier = Modifier.testTag("clone_preview_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                            Text("3. Audition Cloned Voice", style = MaterialTheme.typography.titleSmall)
                        }
                        OutlinedTextField(
                            value = state.testText,
                            onValueChange = onTestTextChange,
                            label = { Text("Test sentence") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("clone_test_text_input"),
                        )
                        Button(
                            onClick = onSynthesizePreview,
                            enabled = state.testText.isNotBlank() && !state.isSynthesizingPreview,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VioletAccent,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("clone_synthesize_preview_button"),
                        ) {
                            if (state.isSynthesizingPreview) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Synthesizing adapted preview…")
                            } else {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Synthesize Cloned Preview")
                            }
                        }

                        state.previewResult?.let { preview ->
                            AudioPlayerCard(
                                title = "${trained.name} · Preview",
                                subtitle = "v${trained.version} · ${trained.similarityScore}% match",
                                audioPath = preview.audioPath,
                                durationMs = preview.durationMs,
                                peaks = preview.waveformPeaks,
                                mixStats = preview.mixStats,
                                playback = playback,
                                onTogglePlay = onTogglePlay,
                                onSeek = onSeek,
                                onShareWav = {
                                    ShareUtils.shareAudioFile(context, preview.audioPath, "${trained.name} Clone")
                                },
                                onShareM4a = { onShareM4a(preview.audioPath, "${trained.name} Clone") },
                                onCycleSpeed = onCycleSpeed,
                                onToggleLoop = onToggleLoop,
                            )
                        }
                    }
                }
            }
        }

        // 5. Saved Custom Speaker Models Library
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Saved Custom Speaker Models (${savedModels.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { jsonImportLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("clone_import_json_button"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import JSON", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onExportModelsJson(savedModels, "cloned_voice_models") },
                        enabled = savedModels.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("clone_export_all_json_button"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export All", maxLines = 1)
                    }
                }
            }
        }

        if (savedModels.isEmpty()) {
            item {
                EmptyStudioPlaceholder(
                    title = "No trained speaker models yet",
                    subtitle = "Record or import voice clips above, fine-tune the adaptation controls, and save your custom model to sync across devices.",
                )
            }
        } else {
            items(savedModels, key = { it.id }) { model ->
                StudioCard(modifier = Modifier.testTag("saved_clone_model_${model.id}")) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MintAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${model.similarityScore}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MintAccent,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${model.name} (v${model.version})",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${model.sampleCount} clips · Rate %+d%% · Pitch %+d%%".format(
                                        model.matchedRatePercent,
                                        model.matchedPitchPercent,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { onExportModelsJson(listOf(model), "clone_${model.name}") },
                                modifier = Modifier.testTag("export_clone_model_${model.id}"),
                            ) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = "Export ${model.name} JSON",
                                    tint = CyanAccent,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteSavedModel(model.id) },
                                modifier = Modifier.testTag("delete_clone_model_${model.id}"),
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete ${model.name}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = { onLoadSavedModel(model) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Text("Fine-Tune", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = { onDeployAsPreset(model) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MintAccent.copy(alpha = 0.16f),
                                    contentColor = MintAccent,
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Text("Use Preset", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showVoicePicker) {
        VoicePickerSheet(
            voices = voices,
            selectedVoiceId = state.baseVoiceId,
            onSelect = {
                onSelectBaseVoice(it.id)
                showVoicePicker = false
            },
            onAudition = { onAuditionVoice(it.id) },
            onDismiss = { showVoicePicker = false },
        )
    }

    if (showRecordingWizard) {
        VoiceCloneRecordingWizardDialog(
            state = state,
            voices = voices,
            playback = playback,
            onModelNameChange = onModelNameChange,
            onSelectBaseVoice = onSelectBaseVoice,
            onStartRecording = onStartRecording,
            onStopAndAddLabeledClip = onStopAndAddLabeledClip,
            onDiscardRecording = onDiscardRecording,
            onUpdateHyperparams = onUpdateHyperparams,
            onAnalyzeWithAi = onAnalyzeWithAi,
            onTrainModel = onTrainModel,
            onTestTextChange = onTestTextChange,
            onSynthesizePreview = onSynthesizePreview,
            onSaveModel = onSaveModel,
            onDeployAsPreset = onDeployAsPreset,
            onAuditionVoice = onAuditionVoice,
            onTogglePlay = onTogglePlay,
            onSeek = onSeek,
            onCycleSpeed = onCycleSpeed,
            onToggleLoop = onToggleLoop,
            onShareM4a = onShareM4a,
            onNotify = onNotify,
            onDismiss = { showRecordingWizard = false },
        )
    }
}

@Composable
private fun CloneClipRow(
    clip: CloneSampleClip,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(onClick = onPlay) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play ${clip.label}",
                    tint = CyanAccent,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = clip.label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${TextAnalyzer.formatShortDuration(clip.durationMs)} · Q${clip.qualityScore} · SNR ${clip.snrEstimateDb.roundToInt()}dB · ${clip.pitchMeanHz.roundToInt()}Hz",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove ${clip.label}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
