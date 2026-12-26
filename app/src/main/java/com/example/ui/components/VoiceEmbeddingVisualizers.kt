package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Live animated bar meter displayed while recording microphone audio for voice embedding. */
@Composable
fun LiveRecordingMeterCanvas(
    amplitude: Float,
    isRecording: Boolean,
    modifier: Modifier = Modifier,
) {
    val phase by if (isRecording) {
        val transition = rememberInfiniteTransition(label = "micPulse")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "micPhase",
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    val idleColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        val barCount = 32
        val step = size.width / barCount
        val barW = (step * 0.56f).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f
        val boosted = (amplitude * 1.45f).coerceIn(0.08f, 1f)

        for (i in 0 until barCount) {
            val edgeFade = 1f - kotlin.math.abs((i - (barCount - 1) / 2f) / (barCount / 2f)) * 0.55f
            val hFrac = if (isRecording) {
                val wave = 0.45f + 0.55f * kotlin.math.abs(sin(phase + i * 0.48f))
                (boosted * wave * edgeFade).coerceIn(0.10f, 1f)
            } else {
                (0.12f + 0.08f * kotlin.math.abs(sin(i * 0.6f))) * edgeFade
            }
            val barH = (hFrac * size.height).coerceAtLeast(3.dp.toPx())
            val x = i * step + (step - barW) / 2f
            val y = centerY - barH / 2f
            val color = if (isRecording) {
                if (hFrac > 0.72f) CoralError else AmberWarning
            } else {
                idleColor
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

/** 16-band log-energy spectral fingerprint chart with optional saved-embedding overlay. */
@Composable
fun EmbeddingSpectrumCanvas(
    bands: List<Float>,
    compareBands: List<Float>? = null,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            val count = bands.size.coerceAtLeast(1)
            // Subtle horizontal reference grid
            for (g in 1..3) {
                val gy = size.height * (g / 4f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            val step = size.width / count
            val barW = (step * 0.62f).coerceAtLeast(3.dp.toPx())
            val activeBrush = Brush.verticalGradient(
                colors = listOf(AmberWarning, CyanAccent, VioletAccent),
            )

            bands.forEachIndexed { idx, value ->
                val clamped = value.coerceIn(0.04f, 1f)
                val barH = clamped * size.height
                val x = idx * step + (step - barW) / 2f
                val y = size.height - barH
                drawRoundRect(
                    brush = activeBrush,
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                )
            }

            // Optional comparison embedding polyline overlay
            if (!compareBands.isNullOrEmpty()) {
                val path = Path()
                compareBands.forEachIndexed { idx, value ->
                    val clamped = value.coerceIn(0.04f, 1f)
                    val x = idx * step + step / 2f
                    val y = size.height - clamped * size.height
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = MintAccent,
                    style = Stroke(width = 2.dp.toPx()),
                )
                compareBands.forEachIndexed { idx, value ->
                    val clamped = value.coerceIn(0.04f, 1f)
                    val x = idx * step + step / 2f
                    val y = size.height - clamped * size.height
                    drawCircle(
                        color = MintAccent,
                        radius = 3.dp.toPx(),
                        center = Offset(x, y),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("85 Hz", "300 Hz", "1 kHz", "3 kHz", "6.8 kHz").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Polar radar visualization projecting the 16-band voice embedding onto a circular acoustic signature. */
@Composable
fun EmbeddingRadarCanvas(
    bands: List<Float>,
    compareBands: List<Float>? = null,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(10.dp),
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(size.width, size.height) * 0.44f
        val count = bands.size.coerceAtLeast(3)

        // Concentric rings
        for (ring in 1..3) {
            drawCircle(
                color = gridColor,
                radius = maxR * (ring / 3f),
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        // Radial spokes
        for (i in 0 until count) {
            val angle = (2.0 * PI * i / count) - PI / 2.0
            val ex = cx + (cos(angle) * maxR).toFloat()
            val ey = cy + (sin(angle) * maxR).toFloat()
            drawLine(
                color = gridColor.copy(alpha = 0.22f),
                start = Offset(cx, cy),
                end = Offset(ex, ey),
                strokeWidth = 1.dp.toPx(),
            )
        }

        fun buildPolygon(values: List<Float>): Path {
            val p = Path()
            for (i in 0 until count) {
                val v = values.getOrElse(i) { 0.1f }.coerceIn(0.08f, 1f)
                val angle = (2.0 * PI * i / count) - PI / 2.0
                val r = maxR * v
                val px = cx + (cos(angle) * r).toFloat()
                val py = cy + (sin(angle) * r).toFloat()
                if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
            }
            p.close()
            return p
        }

        // Comparison overlay polygon first
        if (!compareBands.isNullOrEmpty()) {
            val comparePath = buildPolygon(compareBands)
            drawPath(path = comparePath, color = MintAccent.copy(alpha = 0.16f))
            drawPath(path = comparePath, color = MintAccent, style = Stroke(width = 2.dp.toPx()))
        }

        // Primary sample polygon
        val primaryPath = buildPolygon(bands)
        drawPath(
            path = primaryPath,
            brush = Brush.radialGradient(
                colors = listOf(CyanAccent.copy(alpha = 0.42f), VioletAccent.copy(alpha = 0.18f)),
                center = Offset(cx, cy),
                radius = maxR,
            ),
        )
        drawPath(
            path = primaryPath,
            color = AmberWarning,
            style = Stroke(width = 2.2.dp.toPx()),
        )

        // Vertex dots
        for (i in 0 until count) {
            val v = bands.getOrElse(i) { 0.1f }.coerceIn(0.08f, 1f)
            val angle = (2.0 * PI * i / count) - PI / 2.0
            val r = maxR * v
            drawCircle(
                color = if (i % 2 == 0) CyanAccent else AmberWarning,
                radius = 3.dp.toPx(),
                center = Offset(cx + (cos(angle) * r).toFloat(), cy + (sin(angle) * r).toFloat()),
            )
        }
    }
}
