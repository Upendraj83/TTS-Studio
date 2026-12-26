package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.engine.ProjectShowNotes
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

/**
 * One-tap AI Auto-Director (emotion, pacing, pause, EQ & IR per line)
 * plus AI Show Notes, Episode Title & Chapter Markers card.
 */
@Composable
fun AiDirectorCard(
    projectName: String,
    hasLines: Boolean,
    isDirecting: Boolean,
    lastDirectionSummary: String?,
    isGeneratingNotes: Boolean,
    showNotes: ProjectShowNotes?,
    onAutoDirect: () -> Unit,
    onGenerateShowNotes: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    StudioCard(modifier = modifier.testTag("ai_director_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = VioletAccent,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = "AI Director & Show Notes",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Auto-tag emotion, pacing, EQ & reverb, or draft chapters",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onAutoDirect,
                    enabled = hasLines && !isDirecting,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = VioletAccent.copy(alpha = 0.20f),
                        contentColor = VioletAccent,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_direct_timeline_button"),
                ) {
                    if (isDirecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = VioletAccent,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Directing…", maxLines = 1)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Direct", maxLines = 1)
                    }
                }

                FilledTonalButton(
                    onClick = onGenerateShowNotes,
                    enabled = hasLines && !isGeneratingNotes,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CyanAccent.copy(alpha = 0.16f),
                        contentColor = CyanAccent,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("generate_show_notes_button"),
                ) {
                    if (isGeneratingNotes) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = CyanAccent,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Drafting…", maxLines = 1)
                    } else {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Show Notes", maxLines = 1)
                    }
                }
            }

            AnimatedVisibility(visible = !lastDirectionSummary.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = VioletAccent.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, VioletAccent.copy(alpha = 0.30f)),
                ) {
                    Text(
                        text = lastDirectionSummary.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                    )
                }
            }

            AnimatedVisibility(visible = showNotes != null) {
                showNotes?.let { notes ->
                    val markdown = notes.toMarkdown(projectName)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.28f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = notes.episodeTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MintAccent,
                            )
                            if (notes.summary.isNotBlank()) {
                                Text(
                                    text = notes.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (notes.chapters.isNotEmpty()) {
                                Text(
                                    text = "Chapters",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanAccent,
                                )
                                notes.chapters.forEach { ch ->
                                    Text(
                                        text = "${ch.formatTimestamp()}  ${ch.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Show Notes", markdown))
                                        onNotify("Show notes copied")
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy")
                                }
                                TextButton(
                                    onClick = {
                                        val slug = projectName.lowercase().replace(Regex("[^a-z0-9]+"), "_").ifBlank { "episode" }
                                        ShareUtils.shareSubtitleFile(context, markdown, "${slug}_show_notes.md", "text/markdown")
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Share")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
