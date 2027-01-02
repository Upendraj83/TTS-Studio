package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.AudioTelemetryFrame
import com.example.engine.TextAnalyzer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanOnPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import kotlin.math.roundToInt

enum class RecorderVisualMode(val label: String) {
    DUAL("Dual"),
    SPECTRUM("FFT"),
    SCOPE("Scope"),
}

/**
 * Studio-grade neural voice cloning sample recorder console with real-time
 * 512-point FFT audio spectrum analyzer, peak-hold caps, oscilloscope trace,
 * broadcast VU/peak dBFS meters, live SNR/pitch telemetry, capture timeline ribbon,
 * and discard/stop/record controls.
 */
@Composable
fun NeuralVoiceRecorderConsole(
    isRecording: Boolean,
    telemetry: AudioTelemetryFrame,
    liveSnrDb: Float,
    timelineHistory: List<Float>,
    elapsedMs: Long,
    isAnalyzing: Boolean,
    recordButtonLabel: String = "Record Sample",
    stopButtonLabel: String = "Stop & Analyze",
    isRetake: Boolean = false,
    targetMinSec: Int = 3,
    targetMaxSec: Int = 10,
    canRecord: Boolean = true,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onDiscardRecord: () -> Unit,
    errorMessage: String? = null,
    recordTestTag: String = "neural_recorder_start_button",
    stopTestTag: String = "neural_recorder_stop_button",
    modifier: Modifier = Modifier,
) {
    var visualMode by remember { mutableStateOf(RecorderVisualMode.DUAL) }
    val peakHold = remember { FloatArray(AudioTelemetryFrame.BAND_COUNT) }
    val smoothedBands = remember { FloatArray(AudioTelemetryFrame.BAND_COUNT) }

    LaunchedEffect(isRecording, telemetry) {
        for (i in peakHold.indices) {
            val target = if (isRecording && i < telemetry.spectrumBands.size) {
                telemetry.spectrumBands[i].coerceIn(0f, 1f)
            } else {
                0f
            }
            // Fast attack, smooth release
            smoothedBands[i] = if (target > smoothedBands[i]) {
                target
            } else {
                (smoothedBands[i] * 0.72f + target * 0.28f).coerceAtLeast(0f)
            }
            // Peak-hold cap decay
            peakHold[i] = if (smoothedBands[i] >= peakHold[i]) {
                smoothedBands[i]
            } else {
                (peakHold[i] - 0.032f).coerceAtLeast(smoothedBands[i])
            }
        }
    }

    val elapsedSec = elapsedMs / 1000f
    val isClipping = isRecording && telemetry.isClipping
    val levelStatus = when {
        !isRecording -> "Ready"
        isClipping -> "Clipping!"
        telemetry.rmsDb >= -26f -> "Optimal level"
        telemetry.rmsDb >= -40f -> "Speak closer"
        else -> "Quiet input"
    }
    val statusColor by animateColorAsState(
        targetValue = when {
            !isRecording -> CyanAccent
            isClipping -> CoralError
            telemetry.rmsDb >= -26f -> MintAccent
            else -> AmberWarning
        },
        label = "recorderStatusColor",
    )
    val snrColor = when {
        !isRecording -> MaterialTheme.colorScheme.onSurfaceVariant
        liveSnrDb >= 20f -> MintAccent
        liveSnrDb >= 11f -> AmberWarning
        else -> CoralError
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isClipping -> CoralError.copy(alpha = 0.85f)
                isRecording -> CyanAccent.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = modifier.fillMaxWidth().testTag("neural_recorder_console"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top console header: status badge + view mode chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) CoralError else statusColor),
                    )
                    Text(
                        text = if (isRecording) "LIVE FFT · $levelStatus" else "SPECTRAL MONITOR",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        ),
                        color = if (isRecording) statusColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isClipping) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CoralError.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, CoralError),
                    ) {
                        Text(
                            text = "CLIP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = CoralError,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // Visualizer mode switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RecorderVisualMode.entries.forEach { mode ->
                    FilterChip(
                        selected = visualMode == mode,
                        onClick = { visualMode = mode },
                        leadingIcon = if (mode == RecorderVisualMode.SPECTRUM) {
                            { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        label = {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        },
                        modifier = Modifier.testTag("recorder_mode_${mode.name.lowercase()}"),
                    )
                }
            }

            // Live 28-Band FFT Audio Spectrum Canvas
            if (visualMode == RecorderVisualMode.DUAL || visualMode == RecorderVisualMode.SPECTRUM) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LiveFftSpectrumCanvas(
                        bands = smoothedBands,
                        peakHold = peakHold,
                        isRecording = isRecording,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (visualMode == RecorderVisualMode.SPECTRUM) 142.dp else 104.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        listOf("65Hz", "250Hz", "1kHz", "4kHz", "8kHz").forEach { tick ->
                            Text(
                                text = tick,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontSize = 10.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            )
                        }
                    }
                }
            }

            // Live Oscilloscope Trace
            if (visualMode == RecorderVisualMode.DUAL || visualMode == RecorderVisualMode.SCOPE) {
                LiveOscilloscopeCanvas(
                    waveform = telemetry.waveform,
                    isRecording = isRecording,
                    isClipping = isClipping,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (visualMode == RecorderVisualMode.SCOPE) 116.dp else 56.dp),
                )
            }

            // Broadcast VU (RMS) & Peak horizontal meters
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MeterBarRow(
                    label = "RMS",
                    normalized = if (isRecording) telemetry.rmsNormalized else 0f,
                    dbText = if (isRecording) "${telemetry.rmsDb.roundToInt()} dB" else "--",
                    barColor = when {
                        telemetry.rmsDb >= -10f -> CoralError
                        telemetry.rmsDb >= -26f -> MintAccent
                        else -> AmberWarning
                    },
                )
                MeterBarRow(
                    label = "PEAK",
                    normalized = if (isRecording) telemetry.peakNormalized else 0f,
                    dbText = if (isRecording) "${telemetry.peakDb.roundToInt()} dB" else "--",
                    barColor = if (isClipping) CoralError else CyanAccent,
                )
            }

            // 4-Metric Telemetry Readout Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TelemetryChip(
                    label = "PITCH",
                    value = if (isRecording && telemetry.dominantHz > 0) "${telemetry.dominantHz}Hz" else "--",
                    valueColor = VioletAccent,
                    modifier = Modifier.weight(1f),
                )
                TelemetryChip(
                    label = "SNR",
                    value = if (isRecording && elapsedMs > 300L) "${liveSnrDb.roundToInt()}dB" else "--",
                    valueColor = snrColor,
                    modifier = Modifier.weight(1f),
                )
                TelemetryChip(
                    label = "TIME",
                    value = TextAnalyzer.formatShortDuration(elapsedMs),
                    valueColor = if (isRecording) statusColor else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }

            // Rolling Capture Timeline Ribbon (only visible while recording or when data exists)
            if (isRecording || timelineHistory.isNotEmpty()) {
                val zoneColor = when {
                    elapsedSec < targetMinSec -> AmberWarning
                    elapsedSec <= targetMaxSec -> MintAccent
                    else -> CyanAccent
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CaptureTimelineRibbon(
                        history = timelineHistory,
                        isRecording = isRecording,
                        modifier = Modifier.fillMaxWidth().height(26.dp),
                    )
                    LinearProgressIndicator(
                        progress = { (elapsedSec / targetMaxSec.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f) },
                        color = zoneColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                    )
                    Text(
                        text = when {
                            !isRecording -> "Capture ready · aim for ${targetMinSec}–${targetMaxSec}s per clip"
                            elapsedSec < targetMinSec -> "Keep speaking… target at least ${targetMinSec}s"
                            elapsedSec <= targetMaxSec -> "Sweet spot (${targetMinSec}–${targetMaxSec}s) — tap Stop anytime"
                            else -> "Full rich sample captured — tap Stop to analyze"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = zoneColor,
                    )
                }
            }

            if (isAnalyzing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 4.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CyanAccent)
                    Text(
                        text = "Extracting vocal embedding, pitch & SNR…",
                        style = MaterialTheme.typography.bodySmall,
                        color = CyanAccent,
                    )
                }
            }

            // Primary Record / Stop / Discard deck
            if (isRecording) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDiscardRecord,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralError),
                        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("neural_recorder_discard_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Discard take", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Discard", maxLines = 1)
                    }
                    Button(
                        onClick = onStopRecord,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralError, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag(stopTestTag),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stopButtonLabel, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                Button(
                    onClick = onStartRecord,
                    enabled = canRecord && !isAnalyzing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRetake) VioletAccent else CyanAccent,
                        contentColor = if (isRetake) Color.White else CyanOnPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag(recordTestTag),
                ) {
                    Icon(if (isRetake) Icons.Rounded.Replay else Icons.Rounded.Mic, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(recordButtonLabel, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            errorMessage?.let { err ->
                Text(text = err, style = MaterialTheme.typography.bodySmall, color = CoralError)
            }
        }
    }
}

@Composable
private fun LiveFftSpectrumCanvas(
    bands: FloatArray,
    peakHold: FloatArray,
    isRecording: Boolean,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val idleBarColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(surfaceColor)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        val h = size.height
        val w = size.width

        // Subtle horizontal dB grid lines
        listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
            drawLine(
                color = gridColor,
                start = Offset(0f, h * frac),
                end = Offset(w, h * frac),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val count = bands.size.coerceAtLeast(1)
        val step = w / count
        val barW = (step * 0.68f).coerceAtLeast(2.dp.toPx())
        val barBrush = Brush.verticalGradient(
            colors = listOf(CoralError, VioletAccent, CyanAccent),
            startY = 0f,
            endY = h,
        )

        for (i in 0 until count) {
            val mag = if (isRecording) bands[i].coerceIn(0f, 1f) else 0.04f
            val peak = if (isRecording) peakHold[i].coerceIn(0f, 1f) else 0f
            val x = i * step + (step - barW) / 2f
            val barH = (mag * h).coerceAtLeast(2.dp.toPx())
            val y = h - barH

            drawRoundRect(
                brush = if (isRecording) barBrush else Brush.verticalGradient(listOf(idleBarColor, idleBarColor)),
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2.5f, barW / 2.5f),
            )

            // Peak-hold cap indicator
            if (isRecording && peak > 0.08f) {
                val capY = (h - peak * h).coerceIn(0f, h - 2.dp.toPx())
                drawRoundRect(
                    color = if (peak > 0.85f) CoralError else MintAccent,
                    topLeft = Offset(x, capY),
                    size = Size(barW, 2.5.dp.toPx()),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                )
            }
        }
    }
}

@Composable
private fun LiveOscilloscopeCanvas(
    waveform: FloatArray,
    isRecording: Boolean,
    isClipping: Boolean,
    modifier: Modifier = Modifier,
) {
    val axisColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    val traceColor = when {
        !isRecording -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        isClipping -> CoralError
        else -> CyanAccent
    }
    val glowColor = traceColor.copy(alpha = if (isRecording) 0.28f else 0f)

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(surfaceColor)
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        val midY = size.height / 2f
        val ampPx = size.height * 0.44f
        drawLine(
            color = axisColor,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx(),
        )

        if (waveform.size < 2) return@Canvas
        val path = Path()
        val dx = size.width / (waveform.size - 1).coerceAtLeast(1)
        for (i in waveform.indices) {
            val v = if (isRecording) waveform[i].coerceIn(-1f, 1f) else 0f
            val x = i * dx
            val y = midY - v * ampPx
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        if (isRecording) {
            drawPath(
                path = path,
                color = glowColor,
                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        drawPath(
            path = path,
            color = traceColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun CaptureTimelineRibbon(
    history: List<Float>,
    isRecording: Boolean,
    modifier: Modifier = Modifier,
) {
    val bgColor = MaterialTheme.colorScheme.surfaceContainerLow
    val idleBar = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        val totalSlots = 56
        val step = size.width / totalSlots
        val barW = (step * 0.6f).coerceAtLeast(1.5.dp.toPx())
        val midY = size.height / 2f
        val startSlot = (totalSlots - history.size).coerceAtLeast(0)
        for (i in 0 until totalSlots) {
            val x = i * step + (step - barW) / 2f
            val histIdx = i - startSlot
            val amp = if (histIdx in history.indices) history[histIdx].coerceIn(0.05f, 1f) else 0f
            val barH = if (amp > 0f) (amp * size.height).coerceAtLeast(3.dp.toPx()) else 2.dp.toPx()
            val color = when {
                amp <= 0f -> idleBar
                amp > 0.85f -> CoralError
                isRecording -> MintAccent
                else -> CyanAccent
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, midY - barH / 2f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

@Composable
private fun MeterBarRow(
    label: String,
    normalized: Float,
    dbText: String,
    barColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(34.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(normalized.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor),
            )
        }
        Text(
            text = dbText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(42.dp),
        )
    }
}

@Composable
private fun TelemetryChip(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontSize = 9.sp,
                    letterSpacing = 0.6.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                ),
                color = valueColor,
                maxLines = 1,
            )
        }
    }
}
