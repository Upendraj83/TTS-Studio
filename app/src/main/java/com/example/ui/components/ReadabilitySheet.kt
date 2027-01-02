package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ReadabilityAnalyzer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadabilitySheet(
    scriptText: String,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val report = remember(scriptText) { ReadabilityAnalyzer.analyze(scriptText) }
    val scoreColor = when {
        report.listenScore >= 80 -> MintAccent
        report.listenScore >= 60 -> CyanAccent
        else -> AmberWarning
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = scoreColor.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = "Readability Analyzer",
                        tint = scoreColor,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text("Readability & Listening Grade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Check breath load & ear comfort for Bengali & English", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(report.gradeLabel, style = MaterialTheme.typography.titleMedium, color = scoreColor, fontWeight = FontWeight.Bold)
                        Text("${report.listenScore}/100", fontFamily = JetBrainsMono, style = MaterialTheme.typography.titleLarge, color = scoreColor)
                    }
                    LinearProgressIndicator(
                        progress = { (report.listenScore / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = scoreColor,
                    )
                    Text(report.breathLoadNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricMiniCard("Words", "${report.totalWords}", Modifier.weight(1f))
                MetricMiniCard("Sentences", "${report.sentenceCount}", Modifier.weight(1f))
                MetricMiniCard("Avg/Line", String.format(Locale.US, "%.1f", report.avgWordsPerSentence), Modifier.weight(1f))
                MetricMiniCard("Dense", "${report.complexWordPercent}%", Modifier.weight(1f))
            }

            if (report.flaggedSentences.isNotEmpty()) {
                Text("Lines to Simplify (${report.flaggedSentences.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                report.flaggedSentences.forEach { flag ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AmberWarning.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("\"${flag.sentencePreview}\"", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text("${flag.wordCount} words · ${flag.reason}", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                        }
                    }
                }
            } else if (report.totalWords > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MintAccent.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Great flow! No overly long or dense lines detected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintAccent,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("close_readability_button"),
            ) {
                Text("Done")
            }
        }
    }
}

@Composable
private fun MetricMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontFamily = JetBrainsMono, style = MaterialTheme.typography.titleSmall, color = CyanAccent, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
