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
import androidx.compose.material.icons.rounded.Quiz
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
import com.example.ui.AudienceEngagementUiState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudienceEngagementSheet(
    state: AudienceEngagementUiState,
    hasScript: Boolean,
    onGenerate: (preferBengali: Boolean) -> Unit,
    onInsertCta: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var preferBengali by remember { mutableStateOf(true) }
    var copiedMessage by remember { mutableStateOf<String?>(null) }

    fun copyText(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        copiedMessage = "Copied $label"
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
                        imageVector = Icons.Rounded.Quiz,
                        contentDescription = "AI Audience Quiz, FAQ and CTA",
                        tint = VioletAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "AI Listener Quiz, FAQ & CTA",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Generate interactive trivia, listener FAQs & end-of-episode CTAs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = preferBengali,
                    onClick = { preferBengali = true },
                    label = { Text("বাংলা (Bengali)") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                )
                FilterChip(
                    selected = !preferBengali,
                    onClick = { preferBengali = false },
                    label = { Text("English") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                )
            }

            Button(
                onClick = { onGenerate(preferBengali) },
                enabled = hasScript && !state.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("generate_engagement_pack_button"),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Generating Quiz, FAQ & CTAs…")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (hasScript) "Generate Engagement Pack" else "Enter Script First")
                }
            }

            state.errorMessage?.let {
                Text(it, color = CoralError, style = MaterialTheme.typography.bodySmall)
            }
            copiedMessage?.let {
                Text(it, color = MintAccent, style = MaterialTheme.typography.bodySmall)
            }

            val pack = state.pack
            if (pack != null) {
                if (pack.quizzes.isNotEmpty()) {
                    Text("Listener Quiz", style = MaterialTheme.typography.titleSmall, color = CyanAccent, fontWeight = FontWeight.SemiBold)
                    pack.quizzes.forEachIndexed { idx, quiz ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Q${idx + 1}. ${quiz.question}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                quiz.options.forEach { opt ->
                                    Text("• $opt", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("Answer: ${quiz.answer}", style = MaterialTheme.typography.labelMedium, color = MintAccent)
                            }
                        }
                    }
                }

                if (pack.trivia.isNotEmpty()) {
                    Text("Episode Trivia", style = MaterialTheme.typography.titleSmall, color = AmberWarning, fontWeight = FontWeight.SemiBold)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            pack.trivia.forEach { t ->
                                Text("• $t", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                if (pack.faqs.isNotEmpty()) {
                    Text("Listener FAQs", style = MaterialTheme.typography.titleSmall, color = VioletAccent, fontWeight = FontWeight.SemiBold)
                    pack.faqs.forEach { faq ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(faq.question, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(faq.answer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (pack.ctas.isNotEmpty()) {
                    Text("End-of-Episode CTAs", style = MaterialTheme.typography.titleSmall, color = MintAccent, fontWeight = FontWeight.SemiBold)
                    pack.ctas.forEachIndexed { idx, cta ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(cta, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { copyText("CTA #${idx + 1}", cta) }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy")
                                    }
                                    OutlinedButton(onClick = { onInsertCta(cta) }) {
                                        Text("Append to Script")
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        val bundle = buildString {
                            if (pack.quizzes.isNotEmpty()) {
                                appendLine("=== QUIZ ===")
                                pack.quizzes.forEachIndexed { i, q ->
                                    appendLine("${i + 1}. ${q.question}")
                                    q.options.forEach { appendLine("   - $it") }
                                    appendLine("   Answer: ${q.answer}")
                                }
                                appendLine()
                            }
                            if (pack.trivia.isNotEmpty()) {
                                appendLine("=== TRIVIA ===")
                                pack.trivia.forEach { appendLine("• $it") }
                                appendLine()
                            }
                            if (pack.faqs.isNotEmpty()) {
                                appendLine("=== FAQ ===")
                                pack.faqs.forEach { appendLine("Q: ${it.question}\nA: ${it.answer}") }
                                appendLine()
                            }
                            if (pack.ctas.isNotEmpty()) {
                                appendLine("=== CTA ===")
                                pack.ctas.forEach { appendLine("• $it") }
                            }
                        }
                        copyText("Full Engagement Pack", bundle)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Copy Entire Pack")
                }
            }
        }
    }
}
