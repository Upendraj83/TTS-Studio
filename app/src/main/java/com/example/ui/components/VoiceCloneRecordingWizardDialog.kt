package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.ModelTraining
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.ShareUtils
import com.example.engine.AudioTelemetryFrame
import com.example.engine.CloneSampleClip
import com.example.engine.CloneTrainingHyperparams
import com.example.engine.ClonedSpeakerModel
import com.example.engine.DeviceVoiceInfo
import com.example.engine.PlaybackState
import com.example.engine.TextAnalyzer
import com.example.engine.VoiceCloningEngine
import com.example.ui.VoiceCloningUiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanOnPrimary
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import kotlin.math.roundToInt

/**
 * Guided 4-step Voice Cloning Sample Recording Wizard:
 *  0. Setup (model name, English / Bengali BD phrase pack, base neural voice)
 *  1. Record Phrases (real mic capture with live meter, duration zone, quality & SNR check, retake)
 *  2. Fine-Tune & Train (tuning presets, hyperparameters, AI persona analysis, live epoch convergence)
 *  3. Audition & Save (synthesize preview, compare fidelity, save & deploy as Studio preset)
 */
@Composable
fun VoiceCloneRecordingWizardDialog(
    state: VoiceCloningUiState,
    voices: List<DeviceVoiceInfo>,
    playback: PlaybackState,
    onModelNameChange: (String) -> Unit,
    onSelectBaseVoice: (String) -> Unit,
    onStartRecording: () -> Unit,
    onStopAndAddLabeledClip: (label: String?, replaceClipId: String?) -> Unit,
    onDiscardRecording: () -> Unit = {},
    onUpdateHyperparams: (CloneTrainingHyperparams) -> Unit,
    onAnalyzeWithAi: () -> Unit,
    onTrainModel: () -> Unit,
    onTestTextChange: (String) -> Unit,
    onSynthesizePreview: () -> Unit,
    onSaveModel: () -> Unit,
    onDeployAsPreset: (ClonedSpeakerModel) -> Unit,
    onAuditionVoice: (String) -> Unit,
    onTogglePlay: (String) -> Unit,
    onSeek: (Float, String) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLoop: () -> Unit,
    onShareM4a: (String, String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var promptPack by remember { mutableStateOf(VoiceClonePromptPack.ENGLISH) }
    var phraseIndex by remember { mutableIntStateOf(0) }
    var showVoicePicker by remember { mutableStateOf(false) }
    var pendingCapturePhraseId by remember { mutableStateOf<String?>(null) }
    var pendingReplaceClipId by remember { mutableStateOf<String?>(null) }
    var previewEditedManually by remember { mutableStateOf(false) }
    val phraseClipIds = remember { mutableStateMapOf<String, String>() }

    val phrases = remember(promptPack) { VoiceClonePromptCatalog.phrasesFor(promptPack) }
    val currentPhrase = phrases.getOrElse(phraseIndex) { phrases.first() }
    val recordedClipForCurrent: CloneSampleClip? = phraseClipIds[currentPhrase.id]?.let { cid ->
        state.clips.firstOrNull { it.id == cid }
    }
    val completedInPack = remember(phrases, phraseClipIds.toMap(), state.clips) {
        phrases.count { phrase ->
            val cid = phraseClipIds[phrase.id]
            cid != null && state.clips.any { it.id == cid }
        }
    }

    // Bind newly analyzed clip ID to the phrase currently being recorded.
    LaunchedEffect(state.lastAddedClipId) {
        val newId = state.lastAddedClipId ?: return@LaunchedEffect
        val targetPhraseId = pendingCapturePhraseId ?: return@LaunchedEffect
        phraseClipIds[targetPhraseId] = newId
        pendingCapturePhraseId = null
        pendingReplaceClipId = null
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onStartRecording()
        else onNotify("Microphone permission is required to record training phrases.")
    }

    val startPhraseCapture: (replaceId: String?) -> Unit = { replaceId ->
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        pendingCapturePhraseId = currentPhrase.id
        pendingReplaceClipId = replaceId
        if (hasPerm) {
            onStartRecording()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val activeVoiceLabel = remember(voices, state.baseVoiceId) {
        voices.firstOrNull { it.id == state.baseVoiceId }?.displayName
            ?: state.baseVoiceId.ifBlank { "Auto-match best voice" }
    }

    BackHandler(enabled = true) {
        when {
            state.isRecording -> onStopAndAddLabeledClip(currentPhrase.clipLabel(promptPack), pendingReplaceClipId)
            step > 0 -> step--
            else -> onDismiss()
        }
    }

    Dialog(
        onDismissRequest = { if (!state.isRecording && !state.isTraining) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
                        Text(
                            text = "Voice Cloning Wizard",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = when (step) {
                                0 -> "Step 1 of 4 · Setup & Language Pack"
                                1 -> "Step 2 of 4 · Record Guided Phrases ($completedInPack/${phrases.size})"
                                2 -> "Step 3 of 4 · Fine-Tune & Train Model"
                                else -> "Step 4 of 4 · Audition, Save & Deploy"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent,
                        )
                    }
                    IconButton(
                        onClick = { if (!state.isRecording && !state.isTraining) onDismiss() },
                        modifier = Modifier.testTag("wizard_close_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close wizard")
                    }
                }

                // Step indicator strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("Setup", "Record", "Train", "Audition").forEachIndexed { idx, label ->
                        val active = idx == step
                        val done = idx < step
                        val tint = when {
                            active -> CyanAccent
                            done -> MintAccent
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(tint),
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (active || done) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    AnimatedContent(targetState = step, label = "cloneWizardStep") { activeStep ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            when (activeStep) {
                                0 -> WizardSetupStep(
                                    modelName = state.modelName,
                                    promptPack = promptPack,
                                    activeVoiceLabel = activeVoiceLabel,
                                    existingClipCount = state.clips.size,
                                    onModelNameChange = onModelNameChange,
                                    onSelectPack = { pack ->
                                        promptPack = pack
                                        phraseIndex = 0
                                        if (!previewEditedManually) {
                                            onTestTextChange(pack.defaultPreviewText)
                                        }
                                        val autoMatch = voices.firstOrNull {
                                            it.localeTag.startsWith(pack.localePrefix, ignoreCase = true)
                                        }
                                        if (autoMatch != null && state.baseVoiceId.isBlank()) {
                                            onSelectBaseVoice(autoMatch.id)
                                        }
                                    },
                                    onOpenVoicePicker = { showVoicePicker = true },
                                    onAutoMatchVoice = {
                                        val match = voices.firstOrNull {
                                            it.localeTag.startsWith(promptPack.localePrefix, ignoreCase = true)
                                        }
                                        if (match != null) {
                                            onSelectBaseVoice(match.id)
                                            onNotify("Matched base voice: ${match.displayName}")
                                        } else {
                                            onNotify("No installed ${promptPack.label} voice found; pick one manually.")
                                        }
                                    },
                                )

                                1 -> WizardRecordStep(
                                    pack = promptPack,
                                    phrases = phrases,
                                    phraseIndex = phraseIndex,
                                    phraseClipIds = phraseClipIds,
                                    clips = state.clips,
                                    currentClip = recordedClipForCurrent,
                                    isRecording = state.isRecording,
                                    recordingTelemetry = state.recordingTelemetry,
                                    recordingSnrDb = state.recordingSnrDb,
                                    recordingTimeline = state.recordingTimeline,
                                    recordingElapsedMs = state.recordingElapsedMs,
                                    isAnalyzingClip = state.isAnalyzingClip,
                                    errorMessage = state.errorMessage,
                                    onSelectPhrase = { idx -> if (!state.isRecording) phraseIndex = idx },
                                    onStartRecord = { startPhraseCapture(null) },
                                    onRetake = { existingId -> startPhraseCapture(existingId) },
                                    onStopRecord = {
                                        onStopAndAddLabeledClip(
                                            currentPhrase.clipLabel(promptPack),
                                            pendingReplaceClipId,
                                        )
                                    },
                                    onDiscardRecord = {
                                        pendingCapturePhraseId = null
                                        pendingReplaceClipId = null
                                        onDiscardRecording()
                                    },
                                    onPlayClip = onTogglePlay,
                                    onNextPhrase = {
                                        if (phraseIndex < phrases.lastIndex) phraseIndex++
                                        else if (state.clips.isNotEmpty()) step = 2
                                    },
                                )

                                2 -> WizardFineTuneStep(
                                    state = state,
                                    onUpdateHyperparams = onUpdateHyperparams,
                                    onAnalyzeWithAi = onAnalyzeWithAi,
                                    onTrainModel = onTrainModel,
                                )

                                else -> WizardAuditionStep(
                                    state = state,
                                    playback = playback,
                                    onTestTextChange = {
                                        previewEditedManually = true
                                        onTestTextChange(it)
                                    },
                                    onSynthesizePreview = onSynthesizePreview,
                                    onSaveModel = onSaveModel,
                                    onDeployAsPreset = onDeployAsPreset,
                                    onTogglePlay = onTogglePlay,
                                    onSeek = onSeek,
                                    onCycleSpeed = onCycleSpeed,
                                    onToggleLoop = onToggleLoop,
                                    onShareWav = { path, title ->
                                        ShareUtils.shareAudioFile(context, path, title)
                                    },
                                    onShareM4a = onShareM4a,
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }

                // Bottom navigation bar
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (step > 0) {
                            OutlinedButton(
                                onClick = { if (!state.isRecording && !state.isTraining) step-- },
                                enabled = !state.isRecording && !state.isTraining,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("wizard_back_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Back")
                            }
                        } else {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Cancel")
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        when (step) {
                            0 -> Button(
                                onClick = { step = 1 },
                                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = CyanOnPrimary),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("wizard_to_record_button"),
                            ) {
                                Text("Start Recording", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }

                            1 -> Button(
                                onClick = { step = 2 },
                                enabled = state.clips.isNotEmpty() && !state.isRecording && !state.isAnalyzingClip,
                                colors = ButtonDefaults.buttonColors(containerColor = MintAccent, contentColor = Color(0xFF062118)),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("wizard_to_train_button"),
                            ) {
                                Text("Fine-Tune (${state.clips.size})", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }

                            2 -> Button(
                                onClick = { step = 3 },
                                enabled = state.trainedModel != null && !state.isTraining,
                                colors = ButtonDefaults.buttonColors(containerColor = VioletAccent, contentColor = Color.White),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("wizard_to_audition_button"),
                            ) {
                                Text("Audition Voice", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }

                            else -> Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(containerColor = MintAccent, contentColor = Color(0xFF062118)),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("wizard_done_button"),
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Done", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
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
}

@Composable
private fun WizardSetupStep(
    modelName: String,
    promptPack: VoiceClonePromptPack,
    activeVoiceLabel: String,
    existingClipCount: Int,
    onModelNameChange: (String) -> Unit,
    onSelectPack: (VoiceClonePromptPack) -> Unit,
    onOpenVoicePicker: () -> Unit,
    onAutoMatchVoice: () -> Unit,
) {
    StudioCard(highlighted = true) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Create your custom speaker dataset",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = "Read 5 short, phonetically balanced phrases into your microphone. Each take is analyzed in real time for SNR, pitch contour, and spectral timbre.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = modelName,
                onValueChange = onModelNameChange,
                label = { Text("Custom model name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("wizard_model_name_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Prompt script language",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VoiceClonePromptPack.entries.forEach { pack ->
                        FilterChip(
                            selected = promptPack == pack,
                            onClick = { onSelectPack(pack) },
                            label = { Text(pack.label) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("wizard_pack_${pack.name.lowercase()}"),
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    TextButton(
                        onClick = onAutoMatchVoice,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Auto") }
                    OutlinedButton(
                        onClick = onOpenVoicePicker,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("wizard_pick_voice_button"),
                    ) { Text("Pick") }
                }
            }
        }
    }

    StudioCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Quick Studio Mic Tips", style = MaterialTheme.typography.labelLarge, color = MintAccent)
            Text("• Record in a quiet room with fans or AC muted.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("• Hold your phone 15–20 cm from your mouth to prevent plosive popping.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("• Aim for 3 to 10 seconds per phrase with natural expression.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (existingClipCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "You already have $existingClipCount clip(s) in your dataset — new phrases will be added alongside them.",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent,
                )
            }
        }
    }
}

@Composable
private fun WizardRecordStep(
    pack: VoiceClonePromptPack,
    phrases: List<VoiceClonePromptPhrase>,
    phraseIndex: Int,
    phraseClipIds: Map<String, String>,
    clips: List<CloneSampleClip>,
    currentClip: CloneSampleClip?,
    isRecording: Boolean,
    recordingTelemetry: AudioTelemetryFrame,
    recordingSnrDb: Float,
    recordingTimeline: List<Float>,
    recordingElapsedMs: Long,
    isAnalyzingClip: Boolean,
    errorMessage: String?,
    onSelectPhrase: (Int) -> Unit,
    onStartRecord: () -> Unit,
    onRetake: (String) -> Unit,
    onStopRecord: () -> Unit,
    onDiscardRecord: () -> Unit,
    onPlayClip: (String) -> Unit,
    onNextPhrase: () -> Unit,
) {
    val phrase = phrases.getOrElse(phraseIndex) { phrases.first() }

    // Phrase progress pills
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        phrases.forEachIndexed { idx, p ->
            val recorded = phraseClipIds[p.id]?.let { cid -> clips.any { it.id == cid } } == true
            val selected = idx == phraseIndex
            val bg = when {
                selected -> CyanAccent.copy(alpha = 0.22f)
                recorded -> MintAccent.copy(alpha = 0.16f)
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            }
            val border = when {
                selected -> CyanAccent
                recorded -> MintAccent.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Surface(
                onClick = { onSelectPhrase(idx) },
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(1.dp, border),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wizard_phrase_pill_${idx + 1}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (recorded) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Recorded", tint = MintAccent, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                    }
                    Text(
                        text = p.indexLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) CyanAccent else if (recorded) MintAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    // Teleprompter Script Card
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isRecording) CoralError.copy(alpha = 0.65f) else VioletAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("wizard_prompt_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            VioletAccent.copy(alpha = 0.12f),
                            CyanAccent.copy(alpha = 0.05f),
                            Color.Transparent,
                        ),
                    ),
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${phrase.indexLabel} · ${phrase.title}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = VioletAccent.copy(alpha = 0.18f),
                ) {
                    Text(
                        text = "${phrase.moodTag} · ${phrase.targetMinSec}–${phrase.targetMaxSec}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = VioletAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = "“${phrase.scriptText}”",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (pack == VoiceClonePromptPack.BENGALI_BD) 19.sp else 18.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = phrase.tip,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    // Live Neural FFT Spectrum Recording Console
    NeuralVoiceRecorderConsole(
        isRecording = isRecording,
        telemetry = recordingTelemetry,
        liveSnrDb = recordingSnrDb,
        timelineHistory = recordingTimeline,
        elapsedMs = recordingElapsedMs,
        isAnalyzing = isAnalyzingClip,
        recordButtonLabel = if (currentClip != null) "Retake ${phrase.indexLabel}" else "Record ${phrase.indexLabel}",
        stopButtonLabel = "Stop & Analyze Phrase",
        isRetake = currentClip != null,
        targetMinSec = phrase.targetMinSec,
        targetMaxSec = phrase.targetMaxSec,
        onStartRecord = {
            if (currentClip != null) onRetake(currentClip.id) else onStartRecord()
        },
        onStopRecord = onStopRecord,
        onDiscardRecord = onDiscardRecord,
        errorMessage = errorMessage,
        recordTestTag = "wizard_record_phrase_button",
        stopTestTag = "wizard_stop_record_button",
    )

    // Quality verification card after recording this phrase
    if (currentClip != null && !isRecording) {
        val warnings = remember(currentClip) {
            buildList {
                if (currentClip.durationMs < 2400L) add("Short take (<2.4s) — consider retaking for fuller timbre.")
                if (currentClip.rmsDbfs < -38f) add("Low mic level — move slightly closer and speak normally.")
                if (currentClip.peakDbfs > -0.6f) add("Possible clipping — step back slightly from the mic.")
                if (currentClip.qualityScore < 65) add("Moderate noise detected — a quieter spot will boost fidelity.")
            }
        }
        StudioCard(highlighted = warnings.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (warnings.isEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (warnings.isEmpty()) MintAccent else AmberWarning,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Take Captured · Q${currentClip.qualityScore}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (warnings.isEmpty()) MintAccent else AmberWarning,
                        )
                    }
                    Text(
                        text = TextAnalyzer.formatShortDuration(currentClip.durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "SNR ${currentClip.snrEstimateDb.roundToInt()} dB · Pitch ${currentClip.pitchMeanHz.roundToInt()} Hz · RMS ${currentClip.rmsDbfs.roundToInt()} dBFS",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                warnings.forEach { w ->
                    Text(text = "• $w", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = { onPlayClip(currentClip.samplePath) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wizard_play_take_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play Take")
                    }
                    FilledTonalButton(
                        onClick = onNextPhrase,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MintAccent.copy(alpha = 0.16f),
                            contentColor = MintAccent,
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wizard_next_phrase_button"),
                    ) {
                        Text(if (phraseIndex < phrases.lastIndex) "Accept & Next" else "Continue")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardFineTuneStep(
    state: VoiceCloningUiState,
    onUpdateHyperparams: (CloneTrainingHyperparams) -> Unit,
    onAnalyzeWithAi: () -> Unit,
    onTrainModel: () -> Unit,
) {
    val consistency = remember(state.clips) { VoiceCloningEngine.computeDatasetConsistency(state.clips) }
    val avgSnr = remember(state.clips) {
        if (state.clips.isEmpty()) 0 else state.clips.map { it.snrEstimateDb }.average().roundToInt()
    }
    val totalMs = remember(state.clips) { state.clips.sumOf { it.durationMs } }

    StudioCard(highlighted = true) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Dataset Readiness", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricPill("Clips", "${state.clips.size}", CyanAccent, Modifier.weight(1f))
                MetricPill("Duration", TextAnalyzer.formatShortDuration(totalMs), MintAccent, Modifier.weight(1f))
                MetricPill("Match", "$consistency%", VioletAccent, Modifier.weight(1f))
                MetricPill("Avg SNR", "${avgSnr}dB", AmberWarning, Modifier.weight(1f))
            }
            FilledTonalButton(
                onClick = onAnalyzeWithAi,
                enabled = state.clips.isNotEmpty() && !state.isAiAnalyzing && !state.isTraining,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = VioletAccent.copy(alpha = 0.20f),
                    contentColor = VioletAccent,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("wizard_ai_analyze_button"),
            ) {
                if (state.isAiAnalyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = VioletAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analyzing vocal persona with AI…")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Analyze & Auto-Tune Warmth")
                }
            }
            state.aiAnalysis?.let { ai ->
                Text(ai.voicePersona, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                Text("Coaching: ${ai.coachingNotes}", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
            }
        }
    }

    StudioCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Fine-Tuning Presets", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CloneTuningPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = state.hyperparams.adaptationSteps == preset.hyperparams.adaptationSteps &&
                            state.hyperparams.adaptationStrength == preset.hyperparams.adaptationStrength,
                        onClick = { onUpdateHyperparams(preset.hyperparams) },
                        label = { Text(preset.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("wizard_preset_${preset.name.lowercase()}"),
                    )
                }
            }

            val hp = state.hyperparams
            StudioSlider(
                label = "Training Epochs",
                valueText = "${hp.clampedSteps}",
                value = hp.clampedSteps.toFloat(),
                valueRange = 4f..24f,
                onValueChange = { onUpdateHyperparams(hp.copy(adaptationSteps = it.roundToInt())) },
                accentColor = CyanAccent,
            )
            StudioSlider(
                label = "Adaptation Strength",
                valueText = "${hp.clampedStrength}%",
                value = hp.clampedStrength.toFloat(),
                valueRange = 0f..100f,
                onValueChange = { onUpdateHyperparams(hp.copy(adaptationStrength = it.roundToInt())) },
                accentColor = MintAccent,
            )
            StudioSlider(
                label = "Prosody Match",
                valueText = "${hp.clampedProsody}%",
                value = hp.clampedProsody.toFloat(),
                valueRange = 0f..100f,
                onValueChange = { onUpdateHyperparams(hp.copy(prosodyMatchWeight = it.roundToInt())) },
                accentColor = VioletAccent,
            )
            StudioSlider(
                label = "Chest Warmth",
                valueText = "%+d%%".format(hp.clampedWarmth),
                value = hp.clampedWarmth.toFloat(),
                valueRange = -100f..100f,
                onValueChange = { onUpdateHyperparams(hp.copy(warmthPercent = it.roundToInt())) },
                accentColor = AmberWarning,
            )

            Button(
                onClick = onTrainModel,
                enabled = state.clips.isNotEmpty() && !state.isTraining,
                colors = ButtonDefaults.buttonColors(containerColor = MintAccent, contentColor = Color(0xFF062118)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("wizard_train_model_button"),
            ) {
                if (state.isTraining) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF062118))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Training Epoch ${state.currentEpoch}/${state.totalEpochs}…", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.ModelTraining, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (state.trainedModel != null) "Re-Train Custom Model" else "Fine-Tune & Train Model", fontWeight = FontWeight.Bold)
                }
            }

            if (state.isTraining) {
                LinearProgressIndicator(
                    progress = {
                        if (state.totalEpochs > 0) state.currentEpoch.toFloat() / state.totalEpochs else 0f
                    },
                    color = MintAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                )
                Text(state.trainingStatus, style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                if (state.liveEpochLosses.size >= 2) {
                    CloneConvergenceChart(losses = state.liveEpochLosses)
                }
            }
        }
    }

    val trained = state.trainedModel
    if (trained != null && !state.isTraining) {
        StudioCard(highlighted = true) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CloneSimilarityGauge(similarityPercent = trained.similarityScore)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${trained.name} · v${trained.version}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("${trained.sampleCount} clips · ${trained.consistencyScore}% consistency", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Rate %+d%% · Pitch %+d%%".format(trained.matchedRatePercent, trained.matchedPitchPercent),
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
                CloneLearnedEqStrip(gainsDb = trained.learnedBandGainsDb)
            }
        }
    }
}

@Composable
private fun WizardAuditionStep(
    state: VoiceCloningUiState,
    playback: PlaybackState,
    onTestTextChange: (String) -> Unit,
    onSynthesizePreview: () -> Unit,
    onSaveModel: () -> Unit,
    onDeployAsPreset: (ClonedSpeakerModel) -> Unit,
    onTogglePlay: (String) -> Unit,
    onSeek: (Float, String) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleLoop: () -> Unit,
    onShareWav: (String, String) -> Unit,
    onShareM4a: (String, String) -> Unit,
) {
    val trained = state.trainedModel
    if (trained != null) {
        StudioCard(highlighted = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(MintAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${trained.similarityScore}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MintAccent,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${trained.name} · Ready", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = "v${trained.version} · ${trained.sampleCount} samples · ${trained.consistencyScore}% consistency",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    StudioCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Test Your Cloned Voice", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = state.testText,
                onValueChange = onTestTextChange,
                label = { Text("Preview sentence (English or বাংলা)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("wizard_preview_text_input"),
            )
            Button(
                onClick = onSynthesizePreview,
                enabled = trained != null && state.testText.isNotBlank() && !state.isSynthesizingPreview,
                colors = ButtonDefaults.buttonColors(containerColor = VioletAccent, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("wizard_synthesize_preview_button"),
            ) {
                if (state.isSynthesizingPreview) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Synthesizing preview…")
                } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Synthesize & Listen", fontWeight = FontWeight.Bold)
                }
            }
            state.previewResult?.let { preview ->
                AudioPlayerCard(
                    title = "${trained?.name ?: "Custom Voice"} · Preview",
                    subtitle = "v${trained?.version ?: 1} · ${trained?.similarityScore ?: 0}% match",
                    audioPath = preview.audioPath,
                    durationMs = preview.durationMs,
                    peaks = preview.waveformPeaks,
                    mixStats = preview.mixStats,
                    playback = playback,
                    onTogglePlay = onTogglePlay,
                    onSeek = onSeek,
                    onShareWav = { onShareWav(preview.audioPath, "${trained?.name ?: "Clone"} Preview") },
                    onShareM4a = { onShareM4a(preview.audioPath, "${trained?.name ?: "Clone"} Preview") },
                    onCycleSpeed = onCycleSpeed,
                    onToggleLoop = onToggleLoop,
                )
            }
        }
    }

    if (trained != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onSaveModel,
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = CyanOnPrimary),
                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("wizard_save_model_button"),
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Model", fontWeight = FontWeight.Bold)
            }
            FilledTonalButton(
                onClick = { onDeployAsPreset(trained) },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MintAccent.copy(alpha = 0.16f),
                    contentColor = MintAccent,
                ),
                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("wizard_deploy_preset_button"),
            ) {
                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Preset")
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = color, maxLines = 1)
        }
    }
}
