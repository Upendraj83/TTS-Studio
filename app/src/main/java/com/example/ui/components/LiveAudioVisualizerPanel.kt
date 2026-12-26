package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.engine.AudioTelemetryFrame
import com.example.engine.RealTimeAudioAnalyzer
import com.example.engine.WavPcmData
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/** Display modes for the live real-time playback analyzer canvas. */
enum class AnalyzerDisplayMode(val label: String) {
    DUAL("Dual"),
    SPECTRUM("FFT"),
    SCOPE("Scope"),
}

/**
 * Hardware-styled real-time frequency spectrum (28-band FFT), oscilloscope waveform,
 * and broadcast VU (RMS) / Peak-hold meter panel driven by the actual playing WAV PCM.
 */
@Composable
fun LiveAudioVisualizerPanel(
    audioPath: String?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float = 1f,
    label: String? = null,
    modifier: Modifier = Modifier,
) {
    var mode by remember { mutableStateOf(AnalyzerDisplayMode.DUAL) }
    var pcmData by remember(audioPath) { mutableStateOf<WavPcmData?>(null) }

    // Preload real WAV PCM once off the main thread when the active clip changes
    LaunchedEffect(audioPath) {
        pcmData = RealTimeAudioAnalyzer.loadAudio(audioPath)
    }

    // Track anchor timestamp whenever MediaPlayer reports a fresh position tick
    var anchorPosMs by remember(audioPath) { mutableLongStateOf(positionMs) }
    var anchorNanos by remember(audioPath) { mutableLongStateOf(0L) }
    LaunchedEffect(positionMs, isPlaying, audioPath) {
        anchorPosMs = positionMs
        anchorNanos = System.nanoTime()
    }

    // Smoothed 60 fps display arrays + peak-hold state
    val bandCount = AudioTelemetryFrame.BAND_COUNT
    val waveCount = AudioTelemetryFrame.WAVE_POINTS
    val smoothedBands = remember { FloatArray(bandCount) }
    val peakHoldBands = remember { FloatArray(bandCount) }
    val peakHoldTimers = remember { FloatArray(bandCount) }
    val smoothedWave = remember { FloatArray(waveCount) }
    val rawBandBuf = remember { FloatArray(bandCount) }
    val rawWaveBuf = remember { FloatArray(waveCount) }

    var smoothedRms by remember { mutableFloatStateOf(0f) }
    var smoothedPeak by remember { mutableFloatStateOf(0f) }
    var holdPeak by remember { mutableFloatStateOf(0f) }
    var holdPeakTimer by remember { mutableFloatStateOf(0f) }
    var rmsDbText by remember { mutableFloatStateOf(AudioTelemetryFrame.MIN_DB) }
    var peakDbText by remember { mutableFloatStateOf(AudioTelemetryFrame.MIN_DB) }
    var dominantHz by remember { mutableIntStateOf(0) }
    var clipLatchTimer by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

    // Drive silky 60 fps canvas animation while playing, and gracefully decay to rest when paused
    LaunchedEffect(isPlaying, pcmData, playbackSpeed) {
        var lastNanos = 0L
        var activeDecay = true
        while (activeDecay) {
            withFrameNanos { nowNanos ->
                val dt = if (lastNanos == 0L) 0.016f
                else ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNanos = nowNanos

                val frame = if (isPlaying && pcmData != null) {
                    val elapsedMs = if (anchorNanos > 0L) {
                        ((nowNanos - anchorNanos) / 1_000_000.0 * playbackSpeed).toLong().coerceIn(0L, 120L)
                    } else {
                        0L
                    }
                    val estPos = (anchorPosMs + elapsedMs).let { p ->
                        if (durationMs > 0L) p.coerceIn(0L, durationMs) else p.coerceAtLeast(0L)
                    }
                    RealTimeAudioAnalyzer.analyzeFrame(
                        pcm = pcmData,
                        positionMs = estPos,
                        bandOut = rawBandBuf,
                        waveOut = rawWaveBuf,
                    )
                } else {
                    AudioTelemetryFrame.SILENT
                }

                // Smooth exponential attack / release ballistics for broadcast polish
                val bandAtk = (1f - exp(-dt / 0.022f))
                val bandRel = (1f - exp(-dt / 0.115f))
                var anyEnergy = false
                for (i in 0 until bandCount) {
                    val target = frame.spectrumBands[i]
                    val cur = smoothedBands[i]
                    val next = if (target > cur) cur + (target - cur) * bandAtk
                    else cur + (target - cur) * bandRel
                    smoothedBands[i] = if (next < 0.004f) 0f else next
                    if (smoothedBands[i] > 0.004f) anyEnergy = true

                    if (smoothedBands[i] >= peakHoldBands[i]) {
                        peakHoldBands[i] = smoothedBands[i]
                        peakHoldTimers[i] = 0.42f
                    } else if (peakHoldTimers[i] > 0f) {
                        peakHoldTimers[i] -= dt
                    } else {
                        peakHoldBands[i] = max(smoothedBands[i], peakHoldBands[i] - dt * 0.55f)
                        if (peakHoldBands[i] > 0.004f) anyEnergy = true
                    }
                }

                val waveAlpha = (1f - exp(-dt / 0.026f))
                for (i in 0 until waveCount) {
                    val wNext = smoothedWave[i] + (frame.waveform[i] - smoothedWave[i]) * waveAlpha
                    smoothedWave[i] = if (abs(wNext) < 0.004f) 0f else wNext
                    if (abs(smoothedWave[i]) > 0.004f) anyEnergy = true
                }

                val rmsAlpha = if (frame.rmsNormalized > smoothedRms) 1f - exp(-dt / 0.045f)
                else 1f - exp(-dt / 0.22f)
                smoothedRms += (frame.rmsNormalized - smoothedRms) * rmsAlpha
                if (smoothedRms < 0.004f) smoothedRms = 0f

                val pkAlpha = if (frame.peakNormalized > smoothedPeak) 1f - exp(-dt / 0.009f)
                else 1f - exp(-dt / 0.16f)
                smoothedPeak += (frame.peakNormalized - smoothedPeak) * pkAlpha
                if (smoothedPeak < 0.004f) smoothedPeak = 0f

                if (smoothedPeak >= holdPeak) {
                    holdPeak = smoothedPeak
                    holdPeakTimer = 0.95f
                } else if (holdPeakTimer > 0f) {
                    holdPeakTimer -= dt
                } else {
                    holdPeak = max(smoothedPeak, holdPeak - dt * 0.42f)
                }

                if (frame.isClipping) {
                    clipLatchTimer = 1.4f
                } else if (clipLatchTimer > 0f) {
                    clipLatchTimer = max(0f, clipLatchTimer - dt)
                }

                rmsDbText = if (isPlaying) frame.rmsDb else max(AudioTelemetryFrame.MIN_DB, rmsDbText - dt * 48f)
                peakDbText = if (isPlaying) frame.peakDb else max(AudioTelemetryFrame.MIN_DB, peakDbText - dt * 48f)
                dominantHz = if (isPlaying) frame.dominantHz else 0

                frameTick = nowNanos
                if (!isPlaying && !anyEnergy && smoothedRms == 0f && holdPeak < 0.004f && clipLatchTimer == 0f) {
                    activeDecay = false
                }
            }
        }
    }

    val pulse = rememberInfiniteTransition(label = "liveLedPulse")
    val ledAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "ledAlpha",
    )

    val borderColor = if (isPlaying) CyanAccent.copy(alpha = 0.45f)
    else MaterialTheme.colorScheme.outlineVariant
    val bgContainer = MaterialTheme.colorScheme.surfaceContainerLowest
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f)
    val labelMuted = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgContainer,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_audio_visualizer_panel"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Console header with LIVE indicator, dominant Hz telemetry, and mode toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(if (isPlaying) ledAlpha else 0.4f)
                            .clip(CircleShape)
                            .background(if (isPlaying) MintAccent else labelMuted),
                    )
                    Text(
                        text = label ?: if (isPlaying) "LIVE FFT · VU" else "SPECTRUM · VU",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (isPlaying) MintAccent else labelMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isPlaying && dominantHz > 0) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = CyanAccent.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "$dominantHz Hz",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = CyanAccent,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }

                // Compact mode switcher (min 48.dp touch target via padding/width)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnalyzerDisplayMode.entries.forEach { option ->
                        val selected = mode == option
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) CyanAccent.copy(alpha = 0.2f) else Color.Transparent,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) CyanAccent.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { mode = option }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("analyzer_mode_${option.name.lowercase()}"),
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) CyanAccent else labelMuted,
                            )
                        }
                    }
                }
            }

            // Primary Frequency Spectrum + Oscilloscope Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (mode == AnalyzerDisplayMode.DUAL) 114.dp else 96.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF060A12),
                                Color(0xFF0B111E),
                            ),
                        ),
                    )
                    .testTag("live_spectrum_canvas"),
            ) {
                // Force redraw on each 60 fps tick
                val tickRead = frameTick
                if (tickRead < 0L) return@Canvas

                val w = size.width
                val h = size.height
                val padX = 8.dp.toPx()
                val padTop = 8.dp.toPx()
                val padBottom = 6.dp.toPx()
                val plotW = (w - padX * 2f).coerceAtLeast(1f)
                val plotH = (h - padTop - padBottom).coerceAtLeast(1f)

                // Horizontal dB reference gridlines
                for (g in 1..3) {
                    val gy = padTop + plotH * (g / 4f)
                    drawLine(
                        color = gridColor,
                        start = Offset(padX, gy),
                        end = Offset(w - padX, gy),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                // FFT Frequency Spectrum Bars + Peak Hold Caps
                if (mode == AnalyzerDisplayMode.SPECTRUM || mode == AnalyzerDisplayMode.DUAL) {
                    val step = plotW / bandCount
                    val barW = (step * 0.66f).coerceAtLeast(2.dp.toPx())
                    val maxBarH = if (mode == AnalyzerDisplayMode.DUAL) plotH * 0.92f else plotH
                    val baselineY = padTop + plotH
                    val barAlpha = if (mode == AnalyzerDisplayMode.DUAL) 0.84f else 0.98f

                    for (i in 0 until bandCount) {
                        val mag = smoothedBands[i].coerceIn(0f, 1f)
                        val peakMag = peakHoldBands[i].coerceIn(0f, 1f)
                        val x = padX + i * step + (step - barW) / 2f
                        val bh = max(2.dp.toPx(), mag * maxBarH)
                        val topY = baselineY - bh

                        val barBrush = Brush.verticalGradient(
                            colors = listOf(
                                when {
                                    mag > 0.86f -> CoralError
                                    mag > 0.68f -> AmberWarning
                                    else -> VioletAccent
                                },
                                CyanAccent,
                                MintAccent,
                            ),
                            startY = baselineY - maxBarH,
                            endY = baselineY,
                        )

                        drawRoundRect(
                            brush = barBrush,
                            topLeft = Offset(x, topY),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(barW / 2.2f, barW / 2.2f),
                            alpha = barAlpha,
                        )

                        // Floating peak-hold LED cap
                        if (peakMag > 0.04f) {
                            val py = baselineY - peakMag * maxBarH
                            val capColor = when {
                                peakMag > 0.86f -> CoralError
                                peakMag > 0.68f -> AmberWarning
                                else -> CyanAccent
                            }
                            drawRoundRect(
                                color = capColor,
                                topLeft = Offset(x, py - 2.dp.toPx()),
                                size = Size(barW, 2.2.dp.toPx()),
                                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                            )
                        }
                    }
                }

                // Live Oscilloscope Waveform Ribbon
                if (mode == AnalyzerDisplayMode.SCOPE || mode == AnalyzerDisplayMode.DUAL) {
                    val centerY = if (mode == AnalyzerDisplayMode.DUAL) padTop + plotH * 0.44f
                    else padTop + plotH * 0.5f
                    val ampY = if (mode == AnalyzerDisplayMode.DUAL) plotH * 0.34f else plotH * 0.45f

                    // Center zero-axis hairline
                    drawLine(
                        color = MintAccent.copy(alpha = 0.25f),
                        start = Offset(padX, centerY),
                        end = Offset(w - padX, centerY),
                        strokeWidth = 1.dp.toPx(),
                    )

                    val wavePath = Path()
                    val fillPath = Path()
                    val stepX = plotW / (waveCount - 1).coerceAtLeast(1)
                    for (i in 0 until waveCount) {
                        val x = padX + i * stepX
                        val y = centerY - smoothedWave[i].coerceIn(-1f, 1f) * ampY
                        if (i == 0) {
                            wavePath.moveTo(x, y)
                            fillPath.moveTo(x, centerY)
                            fillPath.lineTo(x, y)
                        } else {
                            wavePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(padX + plotW, centerY)
                    fillPath.close()

                    if (mode == AnalyzerDisplayMode.SCOPE) {
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                listOf(
                                    CyanAccent.copy(alpha = 0.26f),
                                    VioletAccent.copy(alpha = 0.10f),
                                ),
                            ),
                        )
                    }

                    // Soft glow stroke behind main trace
                    drawPath(
                        path = wavePath,
                        color = CyanAccent.copy(alpha = 0.32f),
                        style = Stroke(
                            width = 5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                    // Crisp core oscilloscope trace
                    drawPath(
                        path = wavePath,
                        color = if (mode == AnalyzerDisplayMode.DUAL) Color(0xFFEAFBFF) else CyanAccent,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }

            // Frequency axis labels when spectrum is visible
            if (mode != AnalyzerDisplayMode.SCOPE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf("65Hz", "250Hz", "1kHz", "3kHz", "10kHz").forEach { freq ->
                        Text(
                            text = freq,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = labelMuted.copy(alpha = 0.72f),
                        )
                    }
                }
            }

            // Dual Broadcast VU (RMS) & Peak-Hold Meter Strip
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BroadcastMeterRow(
                    label = "VU",
                    level = smoothedRms,
                    peakHold = holdPeak * 0.92f,
                    dbValue = rmsDbText,
                    isClipping = false,
                    accent = MintAccent,
                    frameTick = frameTick,
                )
                BroadcastMeterRow(
                    label = "PK",
                    level = smoothedPeak,
                    peakHold = holdPeak,
                    dbValue = peakDbText,
                    isClipping = clipLatchTimer > 0f,
                    accent = CyanAccent,
                    frameTick = frameTick,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 28.dp, end = 52.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf("-48", "-36", "-24", "-12", "-6", "0dB").forEach { mark ->
                        Text(
                            text = mark,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = labelMuted.copy(alpha = 0.62f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BroadcastMeterRow(
    label: String,
    level: Float,
    peakHold: Float,
    dbValue: Float,
    isClipping: Boolean,
    accent: Color,
    frameTick: Long,
) {
    val dbFormatted = if (dbValue <= AudioTelemetryFrame.MIN_DB + 0.5f) {
        "-∞"
    } else {
        String.format(Locale.US, "%+.0f", min(0f, dbValue))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
            ),
            color = if (isClipping) CoralError else accent,
            modifier = Modifier.width(22.dp),
        )

        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF0A0F1A)),
        ) {
            if (frameTick < 0L) return@Canvas
            val w = size.width
            val h = size.height
            val segCount = 28
            val gap = 2.dp.toPx()
            val segW = ((w - gap * (segCount - 1)) / segCount).coerceAtLeast(1.5.dp.toPx())
            val activeSegs = (level.coerceIn(0f, 1f) * segCount).toInt()
            val holdSeg = ((peakHold.coerceIn(0f, 1f) * segCount).toInt() - 1).coerceIn(0, segCount - 1)

            for (i in 0 until segCount) {
                val frac = (i + 1f) / segCount
                val segColor = when {
                    frac > 0.90f -> CoralError
                    frac > 0.72f -> AmberWarning
                    frac > 0.45f -> CyanAccent
                    else -> MintAccent
                }
                val isLit = i < activeSegs
                val isHold = peakHold > 0.04f && i == holdSeg
                val color = when {
                    isLit -> segColor
                    isHold -> segColor.copy(alpha = 0.95f)
                    else -> segColor.copy(alpha = 0.14f)
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(i * (segW + gap), 0f),
                    size = Size(segW, h),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }

        Spacer(modifier = Modifier.width(2.dp))

        if (isClipping) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = CoralError.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, CoralError),
                modifier = Modifier.width(44.dp),
            ) {
                Text(
                    text = "CLIP",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = CoralError,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        } else {
            Text(
                text = "${dbFormatted}dB",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.width(44.dp),
            )
        }
    }
}
