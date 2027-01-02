package com.example.ui.components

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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.PronunciationRule
import com.example.engine.TextAnalyzer
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PronunciationTestBenchSheet(
    rules: List<PronunciationRule>,
    voiceLocale: String,
    onSpeakResolvedText: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sampleInput by remember {
        mutableStateOf("ড. রহমান আজ বুয়েট থেকে কি.মি. ৫ দূরে ৳৫০০ দিয়ে বই কিনলেন। API ও SSC রেজাল্ট কাল বের হবে।")
    }
    val resolvedOutput = remember(sampleInput, rules, voiceLocale) {
        TextAnalyzer.applyPronunciation(sampleInput, rules, voiceLocale)
    }
    val matchedRules = remember(sampleInput, rules) {
        rules.filter { r ->
            r.word.isNotBlank() && sampleInput.contains(r.word.trim(), ignoreCase = true)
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintAccent.copy(alpha = 0.18f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Spellcheck,
                        contentDescription = "Pronunciation Test Bench",
                        tint = MintAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Pronunciation Test Bench",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${rules.size} active rule(s) · Locale: ${voiceLocale.ifBlank { "auto" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = sampleInput,
                onValueChange = { sampleInput = it },
                label = { Text("Test Sentence") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("pron_test_input"),
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth().testTag("pron_test_output_card"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Resolved Spoken Preview", style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                    Text(resolvedOutput, style = MaterialTheme.typography.bodyMedium)
                    if (matchedRules.isNotEmpty()) {
                        Text(
                            text = "Matched (${matchedRules.size}): " + matchedRules.joinToString(" · ") { "${it.word} → ${it.spoken}" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MintAccent,
                        )
                    } else {
                        Text(
                            text = "No dictionary rules matched this sentence yet.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Button(
                onClick = { onSpeakResolvedText(resolvedOutput) },
                enabled = resolvedOutput.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pron_test_speak_btn"),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Speak Test Preview")
            }
        }
    }
}
