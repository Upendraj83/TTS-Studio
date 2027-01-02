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
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SpatialAudioOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.StereoPanEngine
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StereoPanSheet(
    script: String,
    hasMasterAudio: Boolean,
    isRendering: Boolean,
    lastStereoPath: String?,
    onRenderStereo: (speakerPans: Map<String, Float>, roomWidth: Float, autoPlay: Boolean) -> Unit,
    onShareStereo: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val speakers = remember(script) { StereoPanEngine.extractSpeakers(script) }
    val panMap = remember(speakers) {
        mutableStateMapOf<String, Float>().apply {
            speakers.forEach { put(it.speaker, it.pan) }
        }
    }
    var roomWidth by remember { mutableFloatStateOf(0.32f) }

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
                    color = CyanAccent.copy(alpha = 0.18f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = "Stereo Pan and 3D Audio Stage",
                        tint = CyanAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Stereo Pan & 3D Audio Stage",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Place voices Left, Center, or Right with equal-power headphone depth",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Visual 3D Headphone Stage Arc
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val dotColors = listOf(CyanAccent, VioletAccent, MintAccent, Color(0xFFFFB74D))
                val arcColor = MaterialTheme.colorScheme.outlineVariant
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("L", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("CENTER STAGE", style = MaterialTheme.typography.labelSmall, color = CyanAccent, fontWeight = FontWeight.SemiBold)
                        Text("R", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                        val center = Offset(size.width / 2f, size.height - 10f)
                        val radius = minOf(size.width * 0.42f, size.height - 16f)
                        drawArc(
                            color = arcColor,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                            style = Stroke(width = 3f),
                        )
                        // Listener head indicator
                        drawCircle(color = arcColor, radius = 8f, center = center)
                        speakers.forEachIndexed { idx, sp ->
                            val pan = (panMap[sp.speaker] ?: sp.pan).coerceIn(-1f, 1f)
                            val x = center.x + pan * radius * 0.92f
                            val y = center.y - kotlin.math.sqrt((1f - (pan * 0.9f) * (pan * 0.9f)).coerceAtLeast(0.05f)) * radius * 0.85f
                            drawCircle(color = dotColors[idx % dotColors.size], radius = 11f, center = Offset(x, y))
                        }
                    }
                }
            }

            // Stage presets
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = false,
                    onClick = {
                        speakers.forEachIndexed { idx, sp ->
                            val v = when {
                                sp.speaker.contains("narrator", true) || sp.speaker.contains("কথক") -> 0f
                                speakers.size == 1 -> 0f
                                else -> if (idx % 2 == 0) -0.45f else 0.45f
                            }
                            panMap[sp.speaker] = v
                        }
                        roomWidth = 0.35f
                    },
                    label = { Text("L/R Drama") },
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        speakers.forEachIndexed { idx, sp ->
                            val v = if (speakers.size <= 1) 0f else if (idx % 2 == 0) -0.22f else 0.22f
                            panMap[sp.speaker] = v
                        }
                        roomWidth = 0.2f
                    },
                    label = { Text("Intimate Pod") },
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        speakers.forEachIndexed { idx, sp ->
                            val v = if (speakers.size <= 1) 0f else {
                                -0.78f + (1.56f * idx / (speakers.size - 1).coerceAtLeast(1))
                            }
                            panMap[sp.speaker] = v.coerceIn(-0.9f, 0.9f)
                        }
                        roomWidth = 0.65f
                    },
                    label = { Text("Wide 3D") },
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        speakers.forEach { panMap[it.speaker] = 0f }
                        roomWidth = 0f
                    },
                    label = { Text("Center Reset") },
                )
            }

            // Per-speaker sliders
            speakers.forEach { sp ->
                val panVal = panMap[sp.speaker] ?: sp.pan
                val panLabel = when {
                    abs(panVal) < 0.05f -> "Center"
                    panVal < 0f -> "Left ${(-panVal * 100).roundToInt()}%"
                    else -> "Right ${(panVal * 100).roundToInt()}%"
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(sp.speaker, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(panLabel, style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                        }
                        Slider(
                            value = panVal,
                            onValueChange = { panMap[sp.speaker] = it },
                            valueRange = -1f..1f,
                        )
                    }
                }
            }

            // Room width / Haas crossfeed slider
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("3D Room Width / Crossfeed", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text("${(roomWidth * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = MintAccent)
                    }
                    Slider(
                        value = roomWidth,
                        onValueChange = { roomWidth = it },
                        valueRange = 0f..1f,
                    )
                }
            }

            if (!hasMasterAudio) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.SpatialAudioOff, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Synthesize audio first to render a real stereo WAV mix.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Button(
                onClick = { onRenderStereo(panMap.toMap(), roomWidth, true) },
                enabled = hasMasterAudio && !isRendering,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("stereo_pan_render_button"),
            ) {
                if (isRendering) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isRendering) "Rendering 3D Stereo…" else "Render & Play Stereo WAV", fontWeight = FontWeight.SemiBold)
            }

            if (!lastStereoPath.isNullOrBlank()) {
                OutlinedButton(
                    onClick = { onShareStereo(lastStereoPath) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("stereo_pan_share_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Stereo 3D WAV")
                }
            }
        }
    }
}
