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
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.firebase.PromoPostPack
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromoPostPackSheet(
    scriptText: String,
    isGenerating: Boolean,
    pack: PromoPostPack?,
    errorMessage: String?,
    onGenerate: (preferBengali: Boolean) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var preferBengali by remember { mutableStateOf(true) }

    fun copyText(label: String, body: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, body))
        onNotify("$label copied!")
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
                Surface(shape = RoundedCornerShape(12.dp), color = VioletAccent.copy(alpha = 0.18f)) {
                    Icon(
                        imageVector = Icons.Rounded.MarkChatUnread,
                        contentDescription = "AI Pinned Comment and Broadcast Pack",
                        tint = VioletAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Pinned Comment & Broadcast AI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "YouTube pinned comment, FB caption & Telegram/WhatsApp alert",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = preferBengali, onClick = { preferBengali = true }, label = { Text("বাংলা") })
                FilterChip(selected = !preferBengali, onClick = { preferBengali = false }, label = { Text("English") })
            }

            Button(
                onClick = { onGenerate(preferBengali) },
                enabled = scriptText.isNotBlank() && !isGenerating,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("promo_pack_generate_button"),
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isGenerating) "Writing Promo Posts…" else "Generate Promo Post Pack (AI)", fontWeight = FontWeight.SemiBold)
            }

            errorMessage?.takeIf { it.isNotBlank() }?.let { err ->
                Surface(shape = RoundedCornerShape(10.dp), color = CoralError.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Text(err, color = CoralError, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }

            pack?.let { p ->
                PromoCopyCard("YouTube Pinned Comment", p.pinnedComment, CyanAccent) {
                    copyText("Pinned Comment", p.pinnedComment)
                }
                PromoCopyCard("Facebook Post Caption", p.facebookCaption, VioletAccent) {
                    copyText("Facebook Caption", p.facebookCaption)
                }
                PromoCopyCard("Telegram / WhatsApp Broadcast", p.broadcastMessage, MintAccent) {
                    copyText("Broadcast Post", p.broadcastMessage)
                }
                OutlinedButton(
                    onClick = {
                        val all = buildString {
                            appendLine("=== YOUTUBE PINNED COMMENT ===")
                            appendLine(p.pinnedComment)
                            appendLine()
                            appendLine("=== FACEBOOK CAPTION ===")
                            appendLine(p.facebookCaption)
                            appendLine()
                            appendLine("=== TELEGRAM / WHATSAPP ===")
                            appendLine(p.broadcastMessage)
                        }
                        copyText("Full Promo Pack", all)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("promo_pack_copy_all_button"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy All 3 Posts (${p.modelId})")
                }
            }
        }
    }
}

@Composable
private fun PromoCopyCard(
    title: String,
    body: String,
    accent: androidx.compose.ui.graphics.Color,
    onCopy: () -> Unit,
) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onCopy, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy")
            }
        }
    }
}
