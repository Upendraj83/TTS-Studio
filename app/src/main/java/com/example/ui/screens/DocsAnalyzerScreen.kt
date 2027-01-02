package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.engine.DocumentHistoryItem
import com.example.ui.DocsAnalyzerUiState
import com.example.ui.components.EmptyStudioPlaceholder
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanOnPrimary
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

private val SUPPORTED_DOC_MIMES = arrayOf(
    "application/pdf",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "text/plain",
    "text/csv",
    "text/markdown",
)

@Composable
fun DocsAnalyzerScreen(
    state: DocsAnalyzerUiState,
    history: List<DocumentHistoryItem> = emptyList(),
    onPickDocument: (Uri) -> Unit,
    onQuestionChange: (String) -> Unit,
    onAskQuestion: () -> Unit,
    onConvertToPodcast: (language: String) -> Unit = {},
    onLoadHistoryItem: (DocumentHistoryItem) -> Unit = {},
    onDeleteHistoryItem: (String) -> Unit = {},
    onSendToStudio: (String) -> Unit,
    onSendToDialogue: (String) -> Unit,
    onSendToScenesMp4: (title: String, summary: String) -> Unit = { _, _ -> },
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    var podcastLanguage by remember { mutableStateOf("English") }
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onPickDocument(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            StudioCard(highlighted = state.isAnalyzing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Analyze Docs & Files",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Upload PDF, Word (.docx), Excel (.xlsx), PowerPoint (.pptx), CSV, or text files (up to 18 MB) for structured summaries, extracted facts, Q&A, and one-tap TTS narration scripts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { docPicker.launch(SUPPORTED_DOC_MIMES) },
                    enabled = !state.isAnalyzing,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = CyanOnPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("docs_upload_button"),
                ) {
                    if (state.isAnalyzing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CyanOnPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyzing document…", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.fileName != null) "Replace File" else "Choose PDF / Office File",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                state.fileName?.let { name ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Active: $name (${state.sourceKindLabel} · ${(state.fileSizeBytes / 1024L).coerceAtLeast(1L)} KB)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        state.errorMessage?.let { err ->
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
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralError)
                        Text(text = err, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        val analysis = state.analysis
        if (analysis == null && !state.isAnalyzing) {
            item {
                EmptyStudioPlaceholder(
                    title = "No document analyzed yet",
                    subtitle = "Pick a PDF, Word, Excel, PowerPoint, or text file above to extract insights and generate voiceover scripts.",
                )
            }
        } else if (analysis != null) {
            item {
                StudioCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = analysis.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Analyzed by ${analysis.modelId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintAccent,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val md = buildString {
                                        append("# ").append(analysis.title).append("\n\n")
                                        append("## Executive Summary\n").append(analysis.executiveSummary).append("\n\n")
                                        if (analysis.keyPoints.isNotEmpty()) {
                                            append("## Key Takeaways\n")
                                            analysis.keyPoints.forEach { append("- ").append(it).append('\n') }
                                            append('\n')
                                        }
                                        if (analysis.extractedData.isNotEmpty()) {
                                            append("## Extracted Figures & Facts\n")
                                            analysis.extractedData.forEach { append("- ").append(it).append('\n') }
                                        }
                                    }
                                    val slug = analysis.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "doc_report" }
                                    ShareUtils.shareSubtitleFile(
                                        context = context,
                                        content = md,
                                        fileName = "${slug}.md",
                                        mimeType = "text/markdown",
                                    )
                                },
                                modifier = Modifier.testTag("docs_export_md_button"),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = "Export Markdown report", tint = MintAccent)
                            }
                            IconButton(
                                onClick = {
                                    val text = buildString {
                                        append(analysis.title).append("\n\n")
                                        append(analysis.executiveSummary).append("\n\n")
                                        analysis.keyPoints.forEach { append("• ").append(it).append('\n') }
                                    }
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Document Summary", text))
                                    onNotify("Copied document summary")
                                },
                                modifier = Modifier.testTag("docs_copy_summary_button"),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy summary")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(analysis.executiveSummary, style = MaterialTheme.typography.bodyMedium)

                    if (analysis.keyPoints.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Key Takeaways", style = MaterialTheme.typography.labelLarge, color = CyanAccent)
                        analysis.keyPoints.forEach { pt ->
                            Text("• $pt", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    if (analysis.extractedData.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Extracted Figures & Facts", style = MaterialTheme.typography.labelLarge, color = AmberWarning)
                        analysis.extractedData.forEach { fact ->
                            Text("• $fact", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    if (analysis.suggestedNarrationScript.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onSendToStudio(analysis.suggestedNarrationScript) },
                                colors = ButtonDefaults.buttonColors(containerColor = VioletAccent, contentColor = Color.White),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("docs_send_studio_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Narrate Script", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = { onSendToDialogue(analysis.suggestedNarrationScript) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = CyanAccent.copy(alpha = 0.16f),
                                    contentColor = CyanAccent,
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("docs_send_dialogue_button"),
                            ) {
                                Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("To Dialogue", maxLines = 1)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = { onSendToScenesMp4(analysis.title, analysis.executiveSummary) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("docs_send_scenes_button"),
                        ) {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("To Scenes MP4", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (state.canConvertPodcast) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("English", "Bengali (BD)").forEach { lang ->
                                FilterChip(
                                    selected = podcastLanguage == lang,
                                    onClick = { podcastLanguage = lang },
                                    label = { Text(lang) },
                                    enabled = !state.isConvertingPodcast,
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { onConvertToPodcast(podcastLanguage) },
                            enabled = !state.isConvertingPodcast,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("docs_convert_podcast_button"),
                        ) {
                            if (state.isConvertingPodcast) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MintAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Writing 2-speaker podcast…")
                            } else {
                                Icon(Icons.Rounded.Podcasts, contentDescription = null, tint = MintAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Convert File to 2-Speaker Podcast", color = MintAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Grounded Follow-Up Q&A
            item {
                StudioCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(18.dp))
                        Text("Ask Grounded Questions", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.questionInput,
                        onValueChange = onQuestionChange,
                        label = { Text("Ask about this file…") },
                        placeholder = { Text("e.g. What are the main dates or budget totals?") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("docs_qa_input"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onAskQuestion,
                        enabled = state.questionInput.isNotBlank() && !state.isAsking,
                        colors = ButtonDefaults.buttonColors(containerColor = MintAccent, contentColor = Color(0xFF062118)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("docs_ask_button"),
                    ) {
                        if (state.isAsking) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF062118))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Thinking…", fontWeight = FontWeight.Bold)
                        } else {
                            Text("Ask Document", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            items(state.qaMessages, key = { it.id }) { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (msg.isUser) CyanAccent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (msg.isUser) CyanAccent.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (msg.isUser) "You" else "Gemini · Grounded Answer",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (msg.isUser) CyanAccent else MintAccent,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(text = msg.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (history.isNotEmpty()) {
            item {
                Text(
                    text = "Saved Document Analyses (${history.size})",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            items(history, key = { it.id }) { item ->
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.analysis.title.ifBlank { item.fileName },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${item.sourceKindLabel} · ${item.analysis.modelId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent,
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onLoadHistoryItem(item) },
                                modifier = Modifier.testTag("docs_history_open_${item.id}"),
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = "Open ${item.fileName}", tint = MintAccent)
                            }
                            IconButton(
                                onClick = { onDeleteHistoryItem(item.id) },
                                modifier = Modifier.testTag("docs_history_delete_${item.id}"),
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete ${item.fileName}", tint = CoralError)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.analysis.executiveSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
