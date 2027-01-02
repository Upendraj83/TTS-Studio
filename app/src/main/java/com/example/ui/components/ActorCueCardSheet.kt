package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AssignmentInd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.engine.ActorCueCardBuilder
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActorCueCardSheet(
    scriptText: String,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val card = remember(scriptText) { ActorCueCardBuilder.build(scriptText) }
    var selectedSpeaker by remember { mutableStateOf<String?>(null) }
    val visibleLines = remember(card, selectedSpeaker) {
        if (selectedSpeaker == null) card.lines else card.lines.filter { it.speaker == selectedSpeaker }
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
                Surface(shape = RoundedCornerShape(12.dp), color = AmberWarning.copy(alpha = 0.18f)) {
                    Icon(
                        imageVector = Icons.Rounded.AssignmentInd,
                        contentDescription = "Director Delivery Cue Card",
                        tint = AmberWarning,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Director's Delivery Cue Card",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${card.speakers.size} voice(s) · ~${"%.1f".format(card.estimatedMinutes)} min read",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (card.speakers.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedSpeaker == null,
                        onClick = { selectedSpeaker = null },
                        label = { Text("All Cast") },
                    )
                    card.speakers.forEach { sp ->
                        FilterChip(
                            selected = selectedSpeaker == sp,
                            onClick = { selectedSpeaker = sp },
                            label = { Text(sp) },
                        )
                    }
                }
            }

            visibleLines.forEach { ln ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("#${ln.index} · ${ln.speaker}", style = MaterialTheme.typography.labelLarge, color = CyanAccent, fontWeight = FontWeight.SemiBold)
                            Text(ln.paceHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ln.emotionBadge?.let {
                                CueBadge(it, VioletAccent)
                            }
                            ln.pauseNote?.let {
                                CueBadge(it, MintAccent)
                            }
                            ln.fxNote?.let {
                                CueBadge(it, AmberWarning)
                            }
                        }
                        Text(ln.spokenText, style = MaterialTheme.typography.bodyMedium)
                        if (ln.trickyWords.isNotEmpty()) {
                            Text(
                                "Watch pronunciation: ${ln.trickyWords.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberWarning,
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val txt = ActorCueCardBuilder.formatPlainText(card, selectedSpeaker)
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Voice Cue Card", txt))
                        onNotify("Cue card copied!")
                    },
                    enabled = visibleLines.isNotEmpty(),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("actor_cue_copy_button"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Card")
                }
                OutlinedButton(
                    onClick = {
                        val txt = ActorCueCardBuilder.formatPlainText(card, selectedSpeaker)
                        ShareUtils.shareSubtitleFile(
                            context = context,
                            content = txt,
                            fileName = "voice_actor_cue_card.txt",
                            mimeType = "text/plain",
                        )
                    },
                    enabled = visibleLines.isNotEmpty(),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("actor_cue_share_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share .TXT")
                }
            }
        }
    }
}

@Composable
private fun CueBadge(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(shape = RoundedCornerShape(6.dp), color = color.copy(alpha = 0.16f)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
