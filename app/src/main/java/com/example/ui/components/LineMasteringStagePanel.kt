package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.ImpulseResponsePreset
import com.example.engine.LineMasteringStage
import com.example.engine.MasteringDspStage
import com.example.engine.ParametricEqConfig
import com.example.engine.ParametricEqPreset
import com.example.engine.ReverbIrConfig
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

/**
 * Broadcast-grade Parametric Equalizer and Reverb/Echo Impulse Response panel
 * embedded directly inside each project timeline mixer block.
 */
@Composable
fun LineMasteringStagePanel(
    lineId: String,
    stage: LineMasteringStage,
    onUpdateStage: (LineMasteringStage) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(lineId) { mutableStateOf(stage.isActive) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (stage.isActive) CyanAccent.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact collapsible header with live EQ / IR badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("timeline_eq_ir_toggle_$lineId"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = null,
                        tint = if (stage.eq.hasEffect) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "EQ & REVERB IR",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (stage.isActive) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (stage.eq.hasEffect) {
                        StageMicroBadge(label = "EQ ON", accent = CyanAccent)
                    }
                    if (stage.reverb.hasEffect) {
                        StageMicroBadge(
                            label = "${stage.reverb.preset.shortLabel} ${stage.reverb.clampedMixPercent}%",
                            accent = VioletAccent,
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse EQ and reverb controls" else "Expand EQ and reverb controls",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // ---------------- Parametric EQ ----------------
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Equalizer,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Parametric EQ",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Switch(
                            checked = stage.eq.enabled,
                            onCheckedChange = { on ->
                                onUpdateStage(stage.copy(eq = stage.eq.copy(enabled = on)))
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF06161C),
                                checkedTrackColor = CyanAccent,
                            ),
                            modifier = Modifier.testTag("timeline_eq_switch_$lineId"),
                        )
                    }

                    // Live frequency response curve graph
                    ParametricEqCurveCanvas(
                        eq = stage.eq,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp),
                    )

                    // One-tap broadcast EQ preset chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ParametricEqPreset.entries, key = { it.id }) { preset ->
                            val isMatch = if (preset == ParametricEqPreset.FLAT) {
                                !stage.eq.enabled
                            } else {
                                stage.eq.enabled &&
                                    stage.eq.clampedLowCutHz == preset.lowCutHz &&
                                    stage.eq.clampedMidFreqHz == preset.midFreqHz &&
                                    kotlin.math.abs(stage.eq.clampedMidGainDb - preset.midGainDb) < 0.15f &&
                                    kotlin.math.abs(stage.eq.clampedLowGainDb - preset.lowGainDb) < 0.15f &&
                                    kotlin.math.abs(stage.eq.clampedHighGainDb - preset.highGainDb) < 0.15f
                            }
                            FilterChip(
                                selected = isMatch,
                                onClick = {
                                    onUpdateStage(stage.copy(eq = stage.eq.withPreset(preset)))
                                },
                                label = { Text(preset.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.20f),
                                    selectedLabelColor = CyanAccent,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isMatch,
                                    selectedBorderColor = CyanAccent.copy(alpha = 0.65f),
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.testTag("timeline_eq_preset_${preset.id}_$lineId"),
                            )
                        }
                    }

                    AnimatedVisibility(visible = stage.eq.enabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            StageSlider(
                                label = "Low Cut (HPF)",
                                valueText = "${stage.eq.clampedLowCutHz} Hz",
                                value = stage.eq.clampedLowCutHz.toFloat(),
                                valueRange = 40f..250f,
                                accent = MintAccent,
                                onValueChange = {
                                    onUpdateStage(stage.copy(eq = stage.eq.copy(lowCutHz = it.toInt())))
                                },
                                testTag = "timeline_eq_lowcut_$lineId",
                            )
                            StageSlider(
                                label = "Low Shelf · 180Hz",
                                valueText = formatSignedDb(stage.eq.clampedLowGainDb),
                                value = stage.eq.clampedLowGainDb,
                                valueRange = -12f..12f,
                                accent = CyanAccent,
                                onValueChange = {
                                    onUpdateStage(stage.copy(eq = stage.eq.copy(lowGainDb = it)))
                                },
                                testTag = "timeline_eq_lowgain_$lineId",
                            )
                            StageSlider(
                                label = "Mid Sweep Freq",
                                valueText = if (stage.eq.clampedMidFreqHz >= 1000) {
                                    String.format(Locale.US, "%.2f kHz", stage.eq.clampedMidFreqHz / 1000f)
                                } else {
                                    "${stage.eq.clampedMidFreqHz} Hz"
                                },
                                value = stage.eq.clampedMidFreqHz.toFloat(),
                                valueRange = 300f..4500f,
                                accent = CyanAccent,
                                onValueChange = {
                                    onUpdateStage(stage.copy(eq = stage.eq.copy(midFreqHz = it.toInt())))
                                },
                                testTag = "timeline_eq_midfreq_$lineId",
                            )
                            StageSlider(
                                label = "Mid Peak Gain",
                                valueText = formatSignedDb(stage.eq.clampedMidGainDb),
                                value = stage.eq.clampedMidGainDb,
                                valueRange = -12f..12f,
                                accent = CyanAccent,
                                onValueChange = {
                                    onUpdateStage(stage.copy(eq = stage.eq.copy(midGainDb = it)))
                                },
                                testTag = "timeline_eq_midgain_$lineId",
                            )
                            StageSlider(
                                label = "Mid Bandwidth (Q)",
                                valueText = String.format(Locale.US, "Q %.1f", stage.eq.clampedMidQ),
                                value = stage.eq.clampedMidQ,
                                valueRange = 0.5f..4.0f,
                                accent = VioletAccent,
                                onValueChange = {
                                    onUpdateStage(stage.copy(eq = stage.eq.copy(midQ = it)))
                                },
                                testTag = "timeline_eq_midq_$lineId",
                            )
                            StageSlider(
                                label = "High Shelf · 5.5kHz",
                                valueText = formatSignedDb(stage.eq.clampedHighGainDb),
                                value = stage.eq.clampedHighGainDb,
                                valueRange = -12f..12f,
                                accent = MintAccent,
                                onValueChange = {
                                    onUpdateStage(stage.copy(eq = stage.eq.copy(highGainDb = it)))
                                },
                                testTag = "timeline_eq_highgain_$lineId",
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    // ---------------- Reverb / Echo Impulse Response ----------------
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SurroundSound,
                                contentDescription = null,
                                tint = VioletAccent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Reverb / Echo IR",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = stage.reverb.preset.hint,
                            style = MaterialTheme.typography.labelSmall,
                            color = VioletAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ImpulseResponsePreset.entries, key = { it.id }) { preset ->
                            val selected = stage.reverb.preset == preset
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateStage(stage.copy(reverb = stage.reverb.copy(preset = preset)))
                                },
                                label = { Text(preset.shortLabel, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VioletAccent.copy(alpha = 0.22f),
                                    selectedLabelColor = VioletAccent,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    selectedBorderColor = VioletAccent.copy(alpha = 0.65f),
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.testTag("timeline_ir_${preset.id}_$lineId"),
                            )
                        }
                    }

                    AnimatedVisibility(visible = stage.reverb.preset != ImpulseResponsePreset.DRY) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ImpulseResponseCanvas(
                                reverb = stage.reverb,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                            )
                            StageSlider(
                                label = "Wet / Dry Mix",
                                valueText = "${stage.reverb.clampedMixPercent}%",
                                value = stage.reverb.clampedMixPercent.toFloat(),
                                valueRange = 0f..100f,
                                accent = VioletAccent,
                                onValueChange = {
                                    onUpdateStage(stage.copy(reverb = stage.reverb.copy(mixPercent = it.toInt())))
                                },
                                testTag = "timeline_ir_mix_$lineId",
                            )
                            StageSlider(
                                label = "Pre-Delay",
                                valueText = "${stage.reverb.clampedPreDelayMs} ms",
                                value = stage.reverb.clampedPreDelayMs.toFloat(),
                                valueRange = 0f..80f,
                                accent = CyanAccent,
                                onValueChange = {
                                    onUpdateStage(stage.copy(reverb = stage.reverb.copy(preDelayMs = it.toInt())))
                                },
                                testTag = "timeline_ir_predelay_$lineId",
                            )
                            StageSlider(
                                label = "Decay Length",
                                valueText = String.format(Locale.US, "%.2fx", stage.reverb.clampedDecayScale),
                                value = stage.reverb.clampedDecayScale,
                                valueRange = 0.4f..1.8f,
                                accent = VioletAccent,
                                onValueChange = {
                                    onUpdateStage(stage.copy(reverb = stage.reverb.copy(decayScale = it)))
                                },
                                testTag = "timeline_ir_decay_$lineId",
                            )
                            StageSlider(
                                label = "HF Damping",
                                valueText = "${stage.reverb.clampedDampingPercent}%",
                                value = stage.reverb.clampedDampingPercent.toFloat(),
                                valueRange = 0f..100f,
                                accent = MintAccent,
                                onValueChange = {
                                    onUpdateStage(stage.copy(reverb = stage.reverb.copy(dampingPercent = it.toInt())))
                                },
                                testTag = "timeline_ir_damping_$lineId",
                            )
                        }
                    }

                    if (!stage.isDefault) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdateStage(LineMasteringStage()) }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                                .testTag("timeline_eq_ir_reset_$lineId"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reset EQ & Reverb IR",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StageMicroBadge(label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
            ),
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}

/** Log-frequency biquad transfer function graph showing live EQ curve and mid-band anchor dot. */
@Composable
private fun ParametricEqCurveCanvas(
    eq: ParametricEqConfig,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val zeroLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)
    val surfaceBg = MaterialTheme.colorScheme.surface
    val activeAccent = if (eq.enabled) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)

    val minFreq = 50.0
    val maxFreq = 11_000.0
    val lnRatio = ln(maxFreq / minFreq)

    val pointsDb = remember(eq) {
        val steps = 64
        FloatArray(steps + 1) { i ->
            val frac = i.toDouble() / steps
            val f = minFreq * (maxFreq / minFreq).pow(frac)
            MasteringDspStage.eqMagnitudeDbAt(eq, f).toFloat()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(surfaceBg),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp),
        ) {
            val w = size.width
            val h = size.height
            val centerY = h * 0.5f
            val maxDbPlot = 14f

            fun dbToY(db: Float): Float = (centerY - (db / maxDbPlot) * (h * 0.44f)).coerceIn(2f, h - 2f)
            fun freqToX(freq: Double): Float = ((ln(freq / minFreq) / lnRatio) * w).toFloat().coerceIn(0f, w)

            // Horizontal dB lines (+6, 0, -6)
            drawLine(gridColor, Offset(0f, dbToY(6f)), Offset(w, dbToY(6f)), strokeWidth = 1f)
            drawLine(zeroLineColor, Offset(0f, centerY), Offset(w, centerY), strokeWidth = 1.5f)
            drawLine(gridColor, Offset(0f, dbToY(-6f)), Offset(w, dbToY(-6f)), strokeWidth = 1f)

            // Vertical log-frequency guide ticks (100, 300, 1k, 3k, 8k)
            listOf(100.0, 300.0, 1000.0, 3000.0, 8000.0).forEach { freq ->
                val x = freqToX(freq)
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            }

            // Build EQ magnitude path and filled area under curve
            val strokePath = Path()
            val fillPath = Path()
            val lastIdx = pointsDb.lastIndex
            for (i in 0..lastIdx) {
                val x = (i.toFloat() / lastIdx) * w
                val y = dbToY(pointsDb[i])
                if (i == 0) {
                    strokePath.moveTo(x, y)
                    fillPath.moveTo(x, centerY)
                    fillPath.lineTo(x, y)
                } else {
                    strokePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, centerY)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(activeAccent.copy(alpha = 0.28f), activeAccent.copy(alpha = 0.04f)),
                ),
            )
            drawPath(
                path = strokePath,
                color = activeAccent,
                style = Stroke(width = 3f, cap = StrokeCap.Round),
            )

            // Highlight sweepable mid band anchor dot when enabled
            if (eq.enabled) {
                val mx = freqToX(eq.clampedMidFreqHz.toDouble())
                val my = dbToY(MasteringDspStage.eqMagnitudeDbAt(eq, eq.clampedMidFreqHz.toDouble()).toFloat())
                drawCircle(color = activeAccent.copy(alpha = 0.25f), radius = 9f, center = Offset(mx, my))
                drawCircle(color = activeAccent, radius = 4.5f, center = Offset(mx, my))
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("50", "250", "1k", "3k", "10k").forEach { tick ->
                Text(
                    text = tick,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                )
            }
        }
    }
}

/** Normalized impulse response energy bar envelope previewing room reflections and echo decay. */
@Composable
private fun ImpulseResponseCanvas(
    reverb: ReverbIrConfig,
    modifier: Modifier = Modifier,
) {
    val bars = remember(reverb) {
        MasteringDspStage.sampleIrEnvelope(reverb, bars = 40)
    }
    val surfaceBg = MaterialTheme.colorScheme.surface
    val zeroLine = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(surfaceBg)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(40.dp)) {
            val w = size.width
            val h = size.height
            val slotW = w / bars.size.coerceAtLeast(1)
            val barW = (slotW * 0.62f).coerceAtLeast(2f)
            drawLine(zeroLine, Offset(0f, h - 1f), Offset(w, h - 1f), strokeWidth = 1f)
            bars.forEachIndexed { idx, amp ->
                val x = idx * slotW + (slotW - barW) * 0.5f
                val barH = (amp * (h - 4f)).coerceAtLeast(2f)
                val t = idx.toFloat() / bars.size.coerceAtLeast(1)
                val barColor = if (t < 0.22f) CyanAccent else VioletAccent.copy(alpha = 0.95f - t * 0.45f)
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, h - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            }
        }
        Text(
            text = "${String.format(Locale.US, "%.2f", reverb.preset.baseDurationSec * reverb.clampedDecayScale)}s IR",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
            color = VioletAccent,
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

@Composable
private fun StageSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
    }
}

private fun formatSignedDb(db: Float): String {
    val sign = if (db >= 0.05f) "+" else ""
    return String.format(Locale.US, "%s%.1f dB", sign, db)
}
