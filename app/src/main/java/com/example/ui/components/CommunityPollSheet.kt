package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.firebase.CommunityPollItem
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityPollSheet(
    isGenerating: Boolean,
    polls: List<CommunityPollItem>,
    usedModel: String,
    errorMessage: String?,
    onGenerate: (preferBengali: Boolean) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var preferBengali by remember { mutableStateOf(true) }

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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VioletAccent.copy(alpha = 0.2f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Poll,
                        contentDescription = "Community Poll Generator",
                        tint = VioletAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Community Poll & Quiz AI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Create 3 engaging YouTube / Facebook / Telegram polls from your script",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = preferBengali,
                    onClick = { preferBengali = true },
                    label = { Text("বাংলা") },
                )
                FilterChip(
                    selected = !preferBengali,
                    onClick = { preferBengali = false },
                    label = { Text("English") },
                )
            }

            Button(
                onClick = { onGenerate(preferBengali) },
                enabled = !isGenerating,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("poll_generate_button"),
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generating Polls…")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate 3 Polls", fontWeight = FontWeight.SemiBold)
                }
            }

            errorMessage?.let { Text(it, color = CoralError, style = MaterialTheme.typography.bodySmall) }

            if (polls.isNotEmpty()) {
                Text(
                    "Ready to Post${if (usedModel.isNotBlank()) " · $usedModel" else ""}",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyanAccent,
                )
                polls.forEachIndexed { idx, poll ->
                    val formatted = buildString {
                        appendLine(poll.question)
                        poll.options.forEachIndexed { oIdx, opt -> appendLine("${oIdx + 1}. $opt") }
                        if (poll.engagementTip.isNotBlank()) appendLine("\n${poll.engagementTip}")
                    }.trim()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("Poll #${idx + 1}: ${poll.question}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            poll.options.forEach { opt ->
                                Text("• $opt", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (poll.engagementTip.isNotBlank()) {
                                Text(poll.engagementTip, style = MaterialTheme.typography.labelSmall, color = MintAccent)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Community Poll", formatted))
                                        onNotify("Copied Poll #${idx + 1}")
                                    },
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
