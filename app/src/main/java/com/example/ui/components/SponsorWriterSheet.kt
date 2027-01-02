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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.firebase.SponsorAdReadResult
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.MintAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SponsorWriterSheet(
    isGenerating: Boolean,
    result: SponsorAdReadResult?,
    errorMessage: String?,
    onGenerate: (brand: String, pitch: String, durationSec: Int, tone: String, preferBengali: Boolean) -> Unit,
    onSendToMidRoll: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var brandName by remember { mutableStateOf("") }
    var productPitch by remember { mutableStateOf("") }
    var durationSec by remember { mutableIntStateOf(30) }
    var tone by remember { mutableStateOf("Natural Host") }
    var preferBengali by remember { mutableStateOf(true) }

    val durations = listOf(15, 30, 60)
    val tones = listOf("Natural Host", "Story-Woven", "Energetic", "Trustworthy")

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
                    color = AmberWarning.copy(alpha = 0.18f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = "AI Sponsor and Ad-Read Writer",
                        tint = AmberWarning,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "AI Sponsor & Ad-Read Writer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Natural 15s / 30s / 60s host-read spots sent straight to Mid-Roll",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = brandName,
                onValueChange = { brandName = it },
                label = { Text("Sponsor / Brand Name") },
                placeholder = { Text("e.g., Rokomari / My Course / Store") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("sponsor_brand_input"),
            )

            OutlinedTextField(
                value = productPitch,
                onValueChange = { productPitch = it },
                label = { Text("Offer, Discount Code or Key Benefit") },
                placeholder = { Text("e.g., 20% off with code STORY20, link in description") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("sponsor_pitch_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                durations.forEach { d ->
                    FilterChip(
                        selected = durationSec == d,
                        onClick = { durationSec = d },
                        label = { Text("${d}s") },
                    )
                }
                FilterChip(selected = preferBengali, onClick = { preferBengali = true }, label = { Text("বাংলা") })
                FilterChip(selected = !preferBengali, onClick = { preferBengali = false }, label = { Text("EN") })
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tones.forEach { t ->
                    FilterChip(selected = tone == t, onClick = { tone = t }, label = { Text(t) })
                }
            }

            Button(
                onClick = { onGenerate(brandName, productPitch, durationSec, tone, preferBengali) },
                enabled = brandName.isNotBlank() && !isGenerating,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sponsor_generate_button"),
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isGenerating) "Writing Ad-Read…" else "Generate ${durationSec}s Ad-Read (AI)", fontWeight = FontWeight.SemiBold)
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(10.dp), color = CoralError.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Text(errorMessage, color = CoralError, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }

            if (result != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintAccent.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "${result.durationSec}s Host-Read Draft · ${result.modelId}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MintAccent,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(result.fullScript, style = MaterialTheme.typography.bodyMedium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Sponsor Read", result.fullScript))
                                    onNotify("Sponsor script copied!")
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy")
                            }
                            Button(
                                onClick = {
                                    onSendToMidRoll(result.fullScript)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("sponsor_send_midroll_button"),
                            ) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Send to Mid-Roll")
                            }
                        }
                    }
                }
            }
        }
    }
}
