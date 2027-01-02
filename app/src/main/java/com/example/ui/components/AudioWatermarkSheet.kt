package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.WatermarkConfig
import com.example.engine.WatermarkPlacement
import com.example.engine.WatermarkStyle
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioWatermarkSheet(
    hasMasterAudio: Boolean,
    isProcessing: Boolean,
    onApplyWatermark: (config: WatermarkConfig, customStampUri: Uri?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var style by remember { mutableStateOf(WatermarkStyle.SONIC_CHIME) }
    var placement by remember { mutableStateOf(WatermarkPlacement.PERIODIC) }
    var intervalSec by remember { mutableIntStateOf(15) }
    var offsetSec by remember { mutableIntStateOf(2) }
    var volumePercent by remember { mutableIntStateOf(18) }
    var customUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            customUri = uri
            style = WatermarkStyle.CUSTOM_AUDIO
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
                Surface(shape = RoundedCornerShape(12.dp), color = MintAccent.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = "Audio Watermark and Sonic Logo",
                        tint = MintAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Audio Watermark & Sonic Logo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Protect unreleased previews with a subtle repeating sonic stamp",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WatermarkStyle.entries.forEach { s ->
                    FilterChip(
                        selected = style == s,
                        onClick = { style = s },
                        label = { Text(s.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            if (style == WatermarkStyle.CUSTOM_AUDIO) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = customUri?.lastPathSegment ?: "Pick a short sonic logo (MP3/WAV/M4A)",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        if (customUri != null) {
                            IconButton(onClick = { customUri = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear sonic logo")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { picker.launch(arrayOf("audio/*")) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("watermark_pick_file_button"),
                            ) {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Choose")
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WatermarkPlacement.entries.forEach { p ->
                    FilterChip(
                        selected = placement == p,
                        onClick = { placement = p },
                        label = { Text(p.label) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    )
                }
            }

            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Watermark Volume", style = MaterialTheme.typography.labelLarge)
                    Text("$volumePercent%", color = CyanAccent)
                }
                Slider(value = volumePercent.toFloat(), onValueChange = { volumePercent = it.roundToInt() }, valueRange = 5f..45f)
            }

            if (placement == WatermarkPlacement.PERIODIC) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Repeat Interval", style = MaterialTheme.typography.labelLarge)
                        Text("Every ${intervalSec}s", color = CyanAccent)
                    }
                    Slider(value = intervalSec.toFloat(), onValueChange = { intervalSec = it.roundToInt() }, valueRange = 5f..60f)
                }
            }

            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Initial Offset", style = MaterialTheme.typography.labelLarge)
                    Text("${offsetSec}s", color = CyanAccent)
                }
                Slider(value = offsetSec.toFloat(), onValueChange = { offsetSec = it.roundToInt() }, valueRange = 0f..15f)
            }

            Button(
                onClick = {
                    onApplyWatermark(
                        WatermarkConfig(
                            style = style,
                            placement = placement,
                            intervalSec = intervalSec,
                            initialOffsetSec = offsetSec,
                            volumePercent = volumePercent,
                        ),
                        customUri,
                    )
                },
                enabled = hasMasterAudio && !isProcessing && (style != WatermarkStyle.CUSTOM_AUDIO || customUri != null),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("apply_watermark_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Embedding Watermark…")
                } else {
                    Text(if (hasMasterAudio) "Embed Watermark on Master" else "Synthesize Audio First")
                }
            }
        }
    }
}
