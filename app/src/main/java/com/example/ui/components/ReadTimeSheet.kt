package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ReadTimeCalculator
import com.example.engine.SlotFitStatus
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadTimeSheet(
    scriptText: String,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customWpm by remember { mutableIntStateOf(ReadTimeCalculator.WPM_NORMAL) }
    var targetSeconds by remember { mutableIntStateOf(60) }

    val report = remember(scriptText, customWpm, targetSeconds) {
        ReadTimeCalculator.analyze(scriptText, customWpm, targetSeconds)
    }

    val fitColor = when (report.fitStatus) {
        SlotFitStatus.PERFECT -> MintAccent
        SlotFitStatus.TOO_SHORT -> CyanAccent
        SlotFitStatus.SLIGHTLY_LONG -> AmberWarning
        SlotFitStatus.TOO_LONG -> CoralError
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
                Surface(shape = RoundedCornerShape(12.dp), color = AmberWarning.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Voice-Over Read-Time Calculator",
                        tint = AmberWarning,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Read-Time & Slot Fit Calculator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Estimate exact duration before synthesis & match broadcast slots",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReadTimeCalculator.STANDARD_SLOTS.forEach { slot ->
                    FilterChip(
                        selected = targetSeconds == slot.targetSeconds,
                        onClick = { targetSeconds = slot.targetSeconds },
                        label = { Text(slot.label) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("slot_${slot.id}_chip"),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Estimated Read Time", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = ReadTimeCalculator.formatDuration(report.customSeconds),
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = fitColor,
                            )
                        }
                        Surface(shape = RoundedCornerShape(10.dp), color = fitColor.copy(alpha = 0.16f)) {
                            Text(
                                text = report.fitStatus.label,
                                color = fitColor,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }

                    val fillRatio = (report.customSeconds.toFloat() / report.targetSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { fillRatio },
                        color = fitColor,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    val guidance = when {
                        report.fitStatus == SlotFitStatus.PERFECT -> "Right on target for ${ReadTimeCalculator.formatDuration(report.targetSeconds)}."
                        report.wordsDelta > 0 -> "Trim about ${report.wordsDelta} words (${ReadTimeCalculator.formatDuration(abs(report.deltaSeconds))} over)."
                        else -> "Add about ${abs(report.wordsDelta)} words to fill (${ReadTimeCalculator.formatDuration(abs(report.deltaSeconds))} spare)."
                    }
                    Text(guidance, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Custom Speaking Rate", style = MaterialTheme.typography.labelLarge)
                    Text("$customWpm WPM", fontFamily = JetBrainsMono, color = CyanAccent)
                }
                Slider(
                    value = customWpm.toFloat(),
                    onValueChange = { customWpm = it.roundToInt() },
                    valueRange = 85f..220f,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PaceMiniCard("Slow", "110 WPM", ReadTimeCalculator.formatDuration(report.slowSeconds), Modifier.weight(1f))
                PaceMiniCard("Normal", "140 WPM", ReadTimeCalculator.formatDuration(report.normalSeconds), Modifier.weight(1f))
                PaceMiniCard("Fast", "175 WPM", ReadTimeCalculator.formatDuration(report.fastSeconds), Modifier.weight(1f))
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Readability Breakdown", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    StatRow("Readability", report.readabilityLabel)
                    StatRow("Words / Characters", "${report.wordCount} words · ${report.charCount} chars")
                    StatRow("Sentences", "${report.sentenceCount} (${String.format(Locale.US, "%.1f", report.avgWordsPerSentence)} words/avg)")
                    StatRow("Est. Syllables", "${report.estimatedSyllables} (${report.longWordCount} complex words)")
                }
            }
        }
    }
}

@Composable
private fun PaceMiniCard(title: String, wpm: String, time: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            Text(time, style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMono, color = CyanAccent)
            Text(wpm, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}
