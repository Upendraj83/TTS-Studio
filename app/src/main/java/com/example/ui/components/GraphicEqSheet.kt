package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.EqBandConfig
import com.example.engine.EqPreset
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraphicEqSheet(
    hasMasterAudio: Boolean,
    isProcessing: Boolean,
    onApplyEq: (EqBandConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPreset by remember { mutableStateOf(EqPreset.PODCAST_WARM) }
    var b80 by remember { mutableFloatStateOf(selectedPreset.config.bass80HzDb) }
    var b250 by remember { mutableFloatStateOf(selectedPreset.config.warmth250HzDb) }
    var b1k by remember { mutableFloatStateOf(selectedPreset.config.mid1kHzDb) }
    var b3k5 by remember { mutableFloatStateOf(selectedPreset.config.presence3k5HzDb) }
    var b9k by remember { mutableFloatStateOf(selectedPreset.config.air9kHzDb) }

    val lineColor = CyanAccent
    val zeroLineColor = MaterialTheme.colorScheme.outlineVariant
    val dotColor = MintAccent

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
                Surface(shape = RoundedCornerShape(12.dp), color = CyanAccent.copy(alpha = 0.16f)) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = "5-Band Graphic EQ",
                        tint = CyanAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text("5-Band Graphic EQ & Tone Shaper", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Shape bass warmth, clarity, presence & air (RBJ biquad DSP)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EqPreset.entries.forEach { p ->
                    FilterChip(
                        selected = selectedPreset == p,
                        onClick = {
                            selectedPreset = p
                            b80 = p.config.bass80HzDb
                            b250 = p.config.warmth250HzDb
                            b1k = p.config.mid1kHzDb
                            b3k5 = p.config.presence3k5HzDb
                            b9k = p.config.air9kHzDb
                        },
                        label = { Text(p.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    val midY = size.height / 2f
                    drawLine(
                        color = zeroLineColor,
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 2f,
                    )
                    val gains = listOf(b80, b250, b1k, b3k5, b9k)
                    val stepX = size.width / (gains.size - 1)
                    val pts = gains.mapIndexed { i, db ->
                        val norm = (db / 12f).coerceIn(-1f, 1f)
                        Offset(x = i * stepX, y = midY - norm * (size.height * 0.44f))
                    }
                    val path = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 1 until pts.size) {
                            val prev = pts[i - 1]
                            val cur = pts[i]
                            val cx = (prev.x + cur.x) / 2f
                            cubicTo(cx, prev.y, cx, cur.y, cur.x, cur.y)
                        }
                    }
                    drawPath(path, color = lineColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
                    pts.forEach { drawCircle(color = dotColor, radius = 7f, center = it) }
                }
            }

            EqBandSlider("Sub / Bass (80 Hz)", b80) { b80 = it }
            EqBandSlider("Warmth (250 Hz)", b250) { b250 = it }
            EqBandSlider("Midrange (1 kHz)", b1k) { b1k = it }
            EqBandSlider("Presence (3.5 kHz)", b3k5) { b3k5 = it }
            EqBandSlider("Air / Sparkle (9 kHz)", b9k) { b9k = it }

            Button(
                onClick = { onApplyEq(EqBandConfig(b80, b250, b1k, b3k5, b9k)) },
                enabled = hasMasterAudio && !isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("apply_graphic_eq_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Shaping Tone…")
                } else {
                    Text(if (hasMasterAudio) "Apply 5-Band EQ to Master" else "Synthesize Audio First")
                }
            }
        }
    }
}

@Composable
private fun EqBandSlider(label: String, gainDb: Float, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(String.format(Locale.US, "%+.1f dB", gainDb), fontFamily = JetBrainsMono, color = CyanAccent)
        }
        Slider(value = gainDb, onValueChange = onChange, valueRange = -12f..12f)
    }
}
