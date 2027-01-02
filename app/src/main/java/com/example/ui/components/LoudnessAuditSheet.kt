package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.BroadcastLoudnessAnalyzer
import com.example.engine.BroadcastLoudnessReport
import com.example.engine.ComplianceStatus
import com.example.engine.WavAudioProcessor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoudnessAuditSheet(
    audioPath: String,
    label: String,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var report by remember(audioPath) { mutableStateOf<BroadcastLoudnessReport?>(null) }
    var isScanning by remember(audioPath) { mutableStateOf(true) }
    var errorMsg by remember(audioPath) { mutableStateOf<String?>(null) }

    LaunchedEffect(audioPath) {
        isScanning = true
        errorMsg = null
        try {
            val res = withContext(Dispatchers.IO) {
                val f = File(audioPath)
                if (!f.exists()) error("Audio file not found.")
                val pcm = WavAudioProcessor.readWav(f)
                BroadcastLoudnessAnalyzer.analyze(pcm)
            }
            report = res
        } catch (e: Exception) {
            errorMsg = e.localizedMessage ?: "Audit failed."
        } finally {
            isScanning = false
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
                Surface(shape = RoundedCornerShape(12.dp), color = CyanAccent.copy(alpha = 0.18f)) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = "Broadcast Loudness LUFS Audit",
                        tint = CyanAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Loudness (LUFS) & ACX Audit",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isScanning) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text("  Measuring loudness & dynamic range…", style = MaterialTheme.typography.bodySmall)
                }
            }

            errorMsg?.let { msg ->
                Surface(shape = RoundedCornerShape(10.dp), color = CoralError.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Text(msg, color = CoralError, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }

            report?.let { rep ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuditKpiTile("Integrated", "${"%.1f".format(rep.integratedLufs)} LUFS", CyanAccent, Modifier.weight(1f))
                    AuditKpiTile("Peak Level", "${"%.1f".format(rep.peakDbfs)} dB", if (rep.peakDbfs > -1f) AmberWarning else MintAccent, Modifier.weight(1f))
                    AuditKpiTile("RMS Level", "${"%.1f".format(rep.rmsDbfs)} dB", MintAccent, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuditKpiTile("Crest Factor", "${"%.1f".format(rep.crestFactorDb)} dB", CyanAccent, Modifier.weight(1f))
                    AuditKpiTile("DC Offset", "${"%.2f".format(rep.dcOffsetPercent)}%", MintAccent, Modifier.weight(1f))
                    AuditKpiTile("Clipped", "${rep.clippedSamples}", if (rep.clippedSamples > 0) CoralError else MintAccent, Modifier.weight(1f))
                }

                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Platform Standards", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        rep.checks.forEach { chk ->
                            val (icon, color) = when (chk.status) {
                                ComplianceStatus.PASS -> Icons.Rounded.CheckCircle to MintAccent
                                ComplianceStatus.WARN -> Icons.Rounded.WarningAmber to AmberWarning
                                ComplianceStatus.FAIL -> Icons.Rounded.ErrorOutline to CoralError
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(icon, contentDescription = chk.status.name, tint = color, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${chk.platform} (${chk.targetLabel})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text(chk.note, style = MaterialTheme.typography.bodySmall, color = color)
                                }
                            }
                        }
                    }
                }

                Surface(shape = RoundedCornerShape(12.dp), color = MintAccent.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                    Text(rep.advice, style = MaterialTheme.typography.bodySmall, color = MintAccent, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}

@Composable
private fun AuditKpiTile(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.SemiBold)
        }
    }
}
