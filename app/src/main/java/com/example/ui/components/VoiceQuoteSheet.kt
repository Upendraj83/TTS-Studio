package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.engine.QuoteCurrency
import com.example.engine.QuoteRateMode
import com.example.engine.UsageRightsTier
import com.example.engine.VoiceQuoteCalculator
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceQuoteSheet(
    scriptText: String,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var projectName by remember { mutableStateOf("Voice-Over Episode") }
    var clientName by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(QuoteCurrency.BDT) }
    var rateMode by remember { mutableStateOf(QuoteRateMode.PER_MINUTE) }
    var rateInput by remember { mutableStateOf("1500") }
    var usageTier by remember { mutableStateOf(UsageRightsTier.YOUTUBE) }
    var rush by remember { mutableStateOf(false) }

    val rateVal = rateInput.toFloatOrNull() ?: 0f
    val quote = remember(scriptText, rateVal, rateMode, usageTier, currency, rush, projectName, clientName) {
        VoiceQuoteCalculator.calculate(
            scriptText = scriptText,
            rateAmount = rateVal,
            rateMode = rateMode,
            usageTier = usageTier,
            currency = currency,
            rushDelivery = rush,
            projectName = projectName,
            clientName = clientName,
        )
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
                Surface(shape = RoundedCornerShape(12.dp), color = MintAccent.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = "Voice-Over Client Quote Calculator",
                        tint = MintAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text("Client Quote & Rate Card", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Estimate freelance BDT/USD voice-over fees & usage rights", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    label = { Text("Project") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Client") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuoteCurrency.entries.forEach { c ->
                    FilterChip(
                        selected = currency == c,
                        onClick = {
                            currency = c
                            rateInput = if (c == QuoteCurrency.BDT) {
                                when (rateMode) {
                                    QuoteRateMode.PER_WORD -> "3"
                                    QuoteRateMode.PER_MINUTE -> "1500"
                                    QuoteRateMode.FLAT -> "3500"
                                }
                            } else {
                                when (rateMode) {
                                    QuoteRateMode.PER_WORD -> "0.10"
                                    QuoteRateMode.PER_MINUTE -> "45"
                                    QuoteRateMode.FLAT -> "120"
                                }
                            }
                        },
                        label = { Text(c.label) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    )
                }
            }

            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuoteRateMode.entries.forEach { m ->
                    FilterChip(
                        selected = rateMode == m,
                        onClick = { rateMode = m },
                        label = { Text(m.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            OutlinedTextField(
                value = rateInput,
                onValueChange = { rateInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Rate (${currency.symbol} ${rateMode.label})") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Usage Rights License", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UsageRightsTier.entries.forEach { tier ->
                    FilterChip(
                        selected = usageTier == tier,
                        onClick = { usageTier = tier },
                        label = { Text("${tier.label} (${tier.multiplier}x)") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Rush Delivery (+30%)", style = MaterialTheme.typography.labelLarge)
                    Text("Same-day or 24-hour turnaround", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = rush, onCheckedChange = { rush = it })
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Total Estimate", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${quote.currency.symbol}${String.format(Locale.US, "%,.0f", quote.totalAmount)}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = MintAccent,
                    )
                    Text(
                        text = "${quote.wordCount} words · ~${String.format(Locale.US, "%.1f", quote.estimatedMinutes)} min · ${usageTier.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Button(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("Voice-Over Quote", quote.formattedSummary))
                    onNotify("Copied quotation sheet to clipboard")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("copy_voice_quote_button"),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Copy Client Quote Sheet")
            }
        }
    }
}
