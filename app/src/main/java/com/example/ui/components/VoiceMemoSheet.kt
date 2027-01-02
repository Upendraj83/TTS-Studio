package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Transcribe
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ShareUtils
import com.example.engine.MicAudioRecorder
import com.example.engine.VoiceMemoItem
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceMemoSheet(
    memos: List<VoiceMemoItem>,
    onSaveMemo: (title: String, filePath: String, durationMs: Long) -> Unit,
    onDeleteMemo: (VoiceMemoItem) -> Unit,
    onPlayMemo: (VoiceMemoItem) -> Unit,
    onTranscribeMemo: (VoiceMemoItem) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val memoDir = remember { File(context.filesDir, "voice_memos").apply { mkdirs() } }
    val recorder = remember { MicAudioRecorder(scope, memoDir) }
    val isRecording by recorder.isRecording.collectAsState()
    val elapsedMs by recorder.elapsedMs.collectAsState()
    var memoTitle by remember { mutableStateOf("") }
    var permError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { recorder.release() }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            permError = null
            if (!recorder.startRecording()) {
                permError = "Unable to initialize microphone."
            }
        } else {
            permError = "Microphone permission is required to record voice memos."
        }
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
                Surface(shape = RoundedCornerShape(12.dp), color = CoralError.copy(alpha = 0.18f)) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Voice Memo Scratchpad Recorder",
                        tint = CoralError,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Voice Memo Scratchpad",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Capture quick dialogue ideas & send straight to AI Transcribe",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = memoTitle,
                onValueChange = { memoTitle = it.take(40) },
                label = { Text("Memo Label (Optional)") },
                placeholder = { Text("e.g., Villain voice idea / Hook line") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("voice_memo_title_input"),
            )

            Button(
                onClick = {
                    if (isRecording) {
                        val capturedMs = elapsedMs
                        scope.launch {
                            val saved = recorder.stopRecording()
                            if (saved != null) {
                                val title = memoTitle.trim().ifBlank {
                                    "Idea ${SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())}"
                                }
                                onSaveMemo(title, saved.absolutePath, capturedMs)
                                memoTitle = ""
                            } else {
                                onNotify("Recording was too short.")
                            }
                        }
                    } else {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            permError = null
                            if (!recorder.startRecording()) {
                                permError = "Unable to initialize microphone."
                            }
                        } else {
                            permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                colors = if (isRecording) {
                    ButtonDefaults.buttonColors(containerColor = CoralError)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("voice_memo_record_button"),
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (isRecording) "Stop & Save (${elapsedMs / 1000}s)" else "Record Quick Voice Memo",
                    fontWeight = FontWeight.SemiBold,
                )
            }

            permError?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = CoralError)
            }

            if (memos.isEmpty()) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Text("No memos saved yet. Record your first vocal idea above!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                memos.forEach { memo ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { onPlayMemo(memo) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play voice memo", tint = MintAccent)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(memo.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${(memo.durationMs / 1000L).coerceAtLeast(1L)}s WAV",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = {
                                onTranscribeMemo(memo)
                                onDismiss()
                            }) {
                                Icon(Icons.Rounded.Transcribe, contentDescription = "Transcribe memo with AI", tint = CyanAccent)
                            }
                            IconButton(onClick = { ShareUtils.shareAudioFile(context, memo.filePath, memo.title) }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share memo", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteMemo(memo) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memo", tint = CoralError)
                            }
                        }
                    }
                }
            }
        }
    }
}
