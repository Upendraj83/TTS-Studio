package com.example.ui.components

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
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.firebase.PhotorealHumanPack
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

data class PhotorealHumanUiState(
    val isGenerating: Boolean = false,
    val pack: PhotorealHumanPack? = null,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotorealHumanSheet(
    state: PhotorealHumanUiState,
    hasScript: Boolean,
    onGenerate: (subjectHint: String, lensStyle: String, preferBengali: Boolean) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var subject by remember { mutableStateOf("৩০ বছর বয়সী বাংলাদেশি উপস্থাপক, স্বাভাবিক সুতির পাঞ্জাবি") }
    val lenses = listOf("35mm Cinematic", "85mm Portrait", "Handheld Doc", "Golden Hour")
    var selectedLens by remember { mutableStateOf(lenses.first()) }
    var preferBn by remember { mutableStateOf(true) }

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
                    Icon(Icons.Rounded.MovieCreation, contentDescription = "Photoreal Human AI", tint = CyanAccent, modifier = Modifier.padding(10.dp).size(22.dp))
                }
                Column {
                    Text("AI Photoreal BD Human & Video Prompts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Realistic skin, eyes, local settings & cinema lenses", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject Description (বয়স, পোশাক, লোকেশন)") },
                modifier = Modifier.fillMaxWidth().testTag("photoreal_subject_input"),
            )

            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                lenses.forEach { lens ->
                    FilterChip(
                        selected = selectedLens == lens,
                        onClick = { selectedLens = lens },
                        label = { Text(lens) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = preferBn, onClick = { preferBn = true }, label = { Text("বাংলা Notes") }, modifier = Modifier.heightIn(min = 48.dp))
                FilterChip(selected = !preferBn, onClick = { preferBn = false }, label = { Text("English Notes") }, modifier = Modifier.heightIn(min = 48.dp))
            }

            Button(
                onClick = { onGenerate(subject, selectedLens, preferBn) },
                enabled = hasScript && !state.isGenerating,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("generate_photoreal_button"),
            ) {
                if (state.isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Building Cinema Prompts…")
                } else {
                    Text(if (hasScript) "Generate Photoreal Video Prompts" else "Write a Script First")
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Text(state.errorMessage, color = CoralError, style = MaterialTheme.typography.bodySmall)
            }

            state.pack?.let { pack ->
                if (pack.subjectProfile.isNotBlank() || pack.lightingAndLensNotes.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (pack.subjectProfile.isNotBlank()) Text(pack.subjectProfile, style = MaterialTheme.typography.bodySmall, color = MintAccent)
                            if (pack.lightingAndLensNotes.isNotBlank()) Text(pack.lightingAndLensNotes, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (pack.heroImagePrompt.isNotBlank()) {
                    PhotorealCopyCard("Hero Image Prompt (English)", pack.heroImagePrompt, CyanAccent, onNotify) {
                        clipboard.setText(AnnotatedString(pack.heroImagePrompt))
                    }
                }
                if (pack.videoMotionPrompt.isNotBlank()) {
                    PhotorealCopyCard("Video Motion Prompt (Veo/Runway)", pack.videoMotionPrompt, VioletAccent, onNotify) {
                        clipboard.setText(AnnotatedString(pack.videoMotionPrompt))
                    }
                }
                if (pack.negativePrompt.isNotBlank()) {
                    PhotorealCopyCard("Negative Prompt", pack.negativePrompt, CoralError, onNotify) {
                        clipboard.setText(AnnotatedString(pack.negativePrompt))
                    }
                }
                pack.shots.forEachIndexed { idx, s ->
                    PhotorealCopyCard("Shot ${idx + 1}: ${s.title} (${s.camera})", s.prompt, MintAccent, onNotify) {
                        clipboard.setText(AnnotatedString(s.prompt))
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotorealCopyCard(
    title: String,
    body: String,
    accent: androidx.compose.ui.graphics.Color,
    onNotify: (String) -> Unit,
    onCopy: () -> Unit,
) {
    Surface(shape = RoundedCornerShape(12.dp), color = accent.copy(alpha = 0.1f), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(
                onClick = {
                    onCopy()
                    onNotify("Copied $title")
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $title", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Copy")
            }
        }
    }
}
