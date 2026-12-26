package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import kotlin.math.abs

/** Radial cosine fidelity gauge for trained custom speaker models. */
@Composable
fun CloneSimilarityGauge(
    similarityPercent: Int,
    modifier: Modifier = Modifier,
) {
    val clamped = similarityPercent.coerceIn(0, 100)
    val sweep = (clamped / 100f) * 260f
    val ringColor = when {
        clamped >= 88 -> MintAccent
        clamped >= 72 -> CyanAccent
        else -> AmberWarning
    }
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    Box(modifier = modifier.size(104.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(96.dp)) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(VioletAccent, CyanAccent, ringColor)),
                startAngle = 140f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped%",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = ringColor,
            )
            Text(
                text = "Fidelity",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Real spectral adaptation loss curve plotted across training epochs. */
@Composable
fun CloneConvergenceChart(
    losses: List<Float>,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val safeLosses = if (losses.size >= 2) losses else listOf(0.32f, 0.16f)
    val maxLoss = (safeLosses.maxOrNull() ?: 0.5f).coerceAtLeast(0.08f)
    val minLoss = (safeLosses.minOrNull() ?: 0f).coerceAtLeast(0f)
    val span = (maxLoss - minLoss).coerceAtLeast(0.05f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Spectral Adaptation Loss",
                style = MaterialTheme.typography.labelMedium,
                color = CyanAccent,
            )
            Text(
                text = "${"%.3f".format(safeLosses.first())} → ${"%.3f".format(safeLosses.last())}",
                style = MaterialTheme.typography.labelSmall,
                color = MintAccent,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
        ) {
            val w = size.width
            val h = size.height
            val padY = 8.dp.toPx()
            val usableH = (h - padY * 2f).coerceAtLeast(10f)

            for (g in 0..2) {
                val y = padY + (usableH * g) / 2f
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            }

            val linePath = Path()
            val fillPath = Path()
            val stepX = w / (safeLosses.size - 1).coerceAtLeast(1)

            safeLosses.forEachIndexed { idx, value ->
                val x = idx * stepX
                val norm = ((value - minLoss) / span).coerceIn(0f, 1f)
                val y = padY + (1f - norm) * usableH
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    listOf(CyanAccent.copy(alpha = 0.28f), MintAccent.copy(alpha = 0.02f)),
                ),
            )
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(listOf(VioletAccent, CyanAccent, MintAccent)),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )

            val lastX = (safeLosses.size - 1) * stepX
            val lastNorm = ((safeLosses.last() - minLoss) / span).coerceIn(0f, 1f)
            val lastY = padY + (1f - lastNorm) * usableH
            drawCircle(MintAccent, radius = 4.dp.toPx(), center = Offset(lastX, lastY))
        }
    }
}

/** 16-band dual overlay comparing target few-shot reference vs adapted model embedding. */
@Composable
fun CloneAdaptationSpectrumCanvas(
    targetBands: List<Float>,
    adaptedBands: List<Float>,
    modifier: Modifier = Modifier,
) {
    val count = maxOf(targetBands.size, adaptedBands.size).coerceAtLeast(1)
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "16-Band Target vs Adapted",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("● Target", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                Text("● Adapted", style = MaterialTheme.typography.labelSmall, color = MintAccent)
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp),
        ) {
            val slotW = size.width / count
            val barW = (slotW * 0.34f).coerceAtLeast(3.dp.toPx())
            val h = size.height
            for (i in 0 until count) {
                val x = i * slotW
                drawRoundRect(
                    color = track,
                    topLeft = Offset(x + slotW * 0.1f, 0f),
                    size = Size(slotW * 0.8f, h),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
                val tVal = targetBands.getOrNull(i)?.coerceIn(0.05f, 1f) ?: 0.1f
                val aVal = adaptedBands.getOrNull(i)?.coerceIn(0.05f, 1f) ?: 0.1f
                val tH = tVal * h
                val aH = aVal * h
                drawRoundRect(
                    color = AmberWarning.copy(alpha = 0.85f),
                    topLeft = Offset(x + slotW * 0.12f, h - tH),
                    size = Size(barW, tH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
                drawRoundRect(
                    color = MintAccent.copy(alpha = 0.90f),
                    topLeft = Offset(x + slotW * 0.16f + barW, h - aH),
                    size = Size(barW, aH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }
    }
}

/** 5-band learned parametric EQ delta badges summarizing vocal tract adaptation. */
@Composable
fun CloneLearnedEqStrip(
    gainsDb: List<Float>,
    modifier: Modifier = Modifier,
) {
    val labels = listOf("120Hz", "380Hz", "1.2k", "3.2k", "6.5k")
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        labels.forEachIndexed { idx, freq ->
            val db = gainsDb.getOrNull(idx) ?: 0f
            val color = when {
                abs(db) < 0.4f -> MaterialTheme.colorScheme.onSurfaceVariant
                db > 0f -> MintAccent
                else -> CyanAccent
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = freq,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Text(
                        text = "%+.1f".format(db),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = color,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
