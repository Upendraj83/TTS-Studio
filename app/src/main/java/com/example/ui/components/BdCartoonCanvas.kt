package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.engine.BdCartoonConfig
import com.example.engine.BdEmotion
import com.example.engine.BdHairStyle
import com.example.engine.BdOutfit
import com.example.engine.BdSceneBackdrop
import com.example.engine.BdTimeLighting
import java.io.File
import java.io.FileOutputStream
import kotlin.math.sin

/**
 * Interactive 2D vector Bangladeshi human-like cartoon character + scene backdrop
 * with real-time lip-sync mouth opening, blinking, head bob, and weather/lighting.
 */
@Composable
fun BdCartoonCanvas(
    config: BdCartoonConfig,
    mouthOpen: Float,
    isBlinking: Boolean,
    animPhase: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        drawBdBackdrop(config.backdrop, config.lighting, animPhase)
        drawBdCharacter(config, mouthOpen.coerceIn(0f, 1f), isBlinking, animPhase)
        drawLightingOverlay(config.lighting, animPhase)
    }
}

private fun DrawScope.drawBdBackdrop(
    backdrop: BdSceneBackdrop,
    lighting: BdTimeLighting,
    animPhase: Float,
) {
    val w = size.width
    val h = size.height
    val skyColors = when (lighting) {
        BdTimeLighting.MORNING_MIST -> listOf(Color(0xFF9AC8EB), Color(0xFFE7EFF6))
        BdTimeLighting.SUNNY_NOON -> listOf(Color(0xFF38BDF8), Color(0xFFBAE6FD))
        BdTimeLighting.MONSOON_RAIN -> listOf(Color(0xFF334155), Color(0xFF64748B))
        BdTimeLighting.GOLDEN_DUSK -> listOf(Color(0xFF4C1D95), Color(0xFFF59E0B))
        BdTimeLighting.WARM_NIGHT -> listOf(Color(0xFF0F172A), Color(0xFF1E293B))
    }
    drawRect(Brush.verticalGradient(skyColors, startY = 0f, endY = h * 0.72f))

    // Sun / moon glow
    val orbCenter = Offset(w * 0.78f, h * 0.22f)
    val orbColor = when (lighting) {
        BdTimeLighting.WARM_NIGHT -> Color(0xFFFEF3C7)
        BdTimeLighting.GOLDEN_DUSK -> Color(0xFFFDE047)
        BdTimeLighting.MONSOON_RAIN -> Color(0xFFCBD5E1).copy(alpha = 0.45f)
        else -> Color(0xFFFEF08A)
    }
    drawCircle(orbColor.copy(alpha = 0.26f), radius = h * 0.14f, center = orbCenter)
    drawCircle(orbColor, radius = h * 0.068f, center = orbCenter)

    when (backdrop) {
        BdSceneBackdrop.VILLAGE_TIN_HOUSE -> {
            // Distant green trees
            drawOval(Color(0xFF166534), Offset(-w * 0.05f, h * 0.44f), Size(w * 0.34f, h * 0.32f))
            drawOval(Color(0xFF15803D), Offset(w * 0.68f, h * 0.42f), Size(w * 0.38f, h * 0.34f))
            // Tin roof house
            val roof = Path().apply {
                moveTo(w * 0.06f, h * 0.56f)
                lineTo(w * 0.22f, h * 0.38f)
                lineTo(w * 0.38f, h * 0.56f)
                close()
            }
            drawRect(Color(0xFFD6C3A5), Offset(w * 0.09f, h * 0.56f), Size(w * 0.26f, h * 0.2f))
            drawPath(roof, Color(0xFF475569))
            drawRect(Color(0xFF78350F), Offset(w * 0.18f, h * 0.64f), Size(w * 0.06f, h * 0.12f))
            // Ground & pond
            drawRect(Color(0xFF22C55E).copy(alpha = 0.8f), Offset(0f, h * 0.72f), Size(w, h * 0.28f))
            drawOval(Color(0xFF0284C7).copy(alpha = 0.72f), Offset(w * 0.62f, h * 0.78f), Size(w * 0.44f, h * 0.18f))
        }
        BdSceneBackdrop.TEA_STALL_TONG -> {
            // Street & warm stall awning
            drawRect(Color(0xFF475569), Offset(0f, h * 0.74f), Size(w, h * 0.26f))
            drawRect(Color(0xFF78350F), Offset(w * 0.08f, h * 0.34f), Size(w * 0.28f, h * 0.42f))
            drawRect(Color(0xFFB45309), Offset(w * 0.05f, h * 0.30f), Size(w * 0.34f, h * 0.08f))
            // Warm hanging bulb
            val sway = sin(animPhase * 1.4f) * 3f
            drawLine(Color.Black, Offset(w * 0.24f, h * 0.38f), Offset(w * 0.24f + sway, h * 0.47f), strokeWidth = 2f)
            drawCircle(Color(0xFFFDE047).copy(alpha = 0.35f), 20f, Offset(w * 0.24f + sway, h * 0.48f))
            drawCircle(Color(0xFFFEF08A), 6f, Offset(w * 0.24f + sway, h * 0.48f))
            // Kettle & cup on counter
            drawRect(Color(0xFF92400E), Offset(w * 0.08f, h * 0.56f), Size(w * 0.28f, h * 0.04f))
            drawCircle(Color(0xFFCBD5E1), 9f, Offset(w * 0.16f, h * 0.525f))
            drawRoundRect(Color(0xFFFAFAFA), Offset(w * 0.26f, h * 0.515f), Size(10f, 12f), CornerRadius(3f))
            // Right bench
            drawRect(Color(0xFF7C2D12), Offset(w * 0.68f, h * 0.68f), Size(w * 0.28f, h * 0.06f))
        }
        BdSceneBackdrop.RIVER_GHAT -> {
            drawRect(Color(0xFF16A34A), Offset(0f, h * 0.58f), Size(w, h * 0.08f))
            drawRect(Color(0xFF0369A1), Offset(0f, h * 0.64f), Size(w, h * 0.36f))
            // Wooden boat drifting gently
            val bx = w * 0.14f + sin(animPhase * 0.9f) * 8f
            val boat = Path().apply {
                moveTo(bx, h * 0.72f)
                lineTo(bx + w * 0.24f, h * 0.72f)
                lineTo(bx + w * 0.20f, h * 0.78f)
                lineTo(bx + w * 0.04f, h * 0.78f)
                close()
            }
            drawPath(boat, Color(0xFF451A03))
            drawArc(Color(0xFFD97706), 180f, 180f, false, Offset(bx + w * 0.06f, h * 0.66f), Size(w * 0.12f, h * 0.11f), style = Stroke(8f))
            // Ripples
            drawLine(Color.White.copy(alpha = 0.28f), Offset(w * 0.62f, h * 0.76f), Offset(w * 0.88f, h * 0.76f), strokeWidth = 2f)
            drawLine(Color.White.copy(alpha = 0.22f), Offset(w * 0.08f, h * 0.88f), Offset(w * 0.34f, h * 0.88f), strokeWidth = 2f)
        }
        BdSceneBackdrop.OLD_DHAKA_LANE -> {
            // Historic arched buildings
            drawRect(Color(0xFF9A3412), Offset(0f, h * 0.20f), Size(w * 0.28f, h * 0.62f))
            drawRect(Color(0xFFB45309), Offset(w * 0.72f, h * 0.16f), Size(w * 0.28f, h * 0.66f))
            drawArc(Color(0xFF451A03), 180f, 180f, true, Offset(w * 0.06f, h * 0.42f), Size(w * 0.14f, h * 0.22f))
            drawArc(Color(0xFF451A03), 180f, 180f, true, Offset(w * 0.78f, h * 0.38f), Size(w * 0.14f, h * 0.22f))
            // Iconic overhead cables
            drawLine(Color(0xFF1E293B), Offset(w * 0.28f, h * 0.28f), Offset(w * 0.72f, h * 0.32f), strokeWidth = 2f)
            drawLine(Color(0xFF1E293B), Offset(w * 0.28f, h * 0.35f), Offset(w * 0.72f, h * 0.30f), strokeWidth = 1.6f)
            drawRect(Color(0xFF334155), Offset(0f, h * 0.76f), Size(w, h * 0.24f))
        }
        BdSceneBackdrop.PADDY_FIELD -> {
            drawRect(Color(0xFF65A30D), Offset(0f, h * 0.60f), Size(w, h * 0.18f))
            drawRect(Color(0xFF4D7C0F), Offset(0f, h * 0.76f), Size(w, h * 0.24f))
            for (k in 0..8) {
                val x = w * (0.05f + k * 0.11f)
                val sway = sin(animPhase * 1.5f + k) * 4f
                drawLine(Color(0xFFBEF264).copy(alpha = 0.6f), Offset(x, h * 0.78f), Offset(x + sway, h * 0.64f), strokeWidth = 2.5f)
            }
            // Palm tree silhouette
            drawLine(Color(0xFF3F2E21), Offset(w * 0.15f, h * 0.65f), Offset(w * 0.13f, h * 0.26f), strokeWidth = 8f)
            drawCircle(Color(0xFF166534), 24f, Offset(w * 0.13f, h * 0.25f))
        }
        BdSceneBackdrop.CITY_RICKSHAW_ROAD -> {
            // Buildings
            val bCols = listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF273549))
            drawRect(bCols[0], Offset(w * 0.02f, h * 0.24f), Size(w * 0.20f, h * 0.54f))
            drawRect(bCols[1], Offset(w * 0.20f, h * 0.34f), Size(w * 0.16f, h * 0.44f))
            drawRect(bCols[2], Offset(w * 0.68f, h * 0.22f), Size(w * 0.24f, h * 0.56f))
            // Lit windows
            for (row in 0..3) {
                drawRect(Color(0xFFFDE68A).copy(alpha = 0.65f), Offset(w * 0.06f, h * (0.30f + row * 0.09f)), Size(10f, 12f))
                drawRect(Color(0xFFFDE68A).copy(alpha = 0.55f), Offset(w * 0.13f, h * (0.30f + row * 0.09f)), Size(10f, 12f))
                drawRect(Color(0xFFFDE68A).copy(alpha = 0.60f), Offset(w * 0.74f, h * (0.28f + row * 0.09f)), Size(10f, 12f))
            }
            // Road with dashed divider
            drawRect(Color(0xFF1F2937), Offset(0f, h * 0.74f), Size(w, h * 0.26f))
            for (k in 0..5) {
                drawRect(Color(0xFFFACC15), Offset(w * (0.04f + k * 0.18f), h * 0.86f), Size(w * 0.09f, 5f))
            }
        }
    }
}

private fun DrawScope.drawBdCharacter(
    config: BdCartoonConfig,
    mouthOpen: Float,
    isBlinking: Boolean,
    animPhase: Float,
) {
    val cx = size.width * 0.5f
    val bob = sin(animPhase * 4.5f) * (2.5f + mouthOpen * 3.5f)
    val headRadius = size.minDimension * 0.21f
    val headCy = size.height * 0.44f + bob

    val bodyTop = headCy + headRadius * 0.82f
    val shoulderW = headRadius * 2.75f

    // Hair / Hijab back layer
    if (config.hairStyle == BdHairStyle.WAVY_LONG || config.hairStyle == BdHairStyle.HIJAB_SCARF) {
        drawRoundRect(
            color = config.hairColor(),
            topLeft = Offset(cx - headRadius * 1.18f, headCy - headRadius * 1.02f),
            size = Size(headRadius * 2.36f, headRadius * 2.5f),
            cornerRadius = CornerRadius(headRadius * 0.9f),
        )
    } else if (config.hairStyle == BdHairStyle.BRAID_KHOPA) {
        drawCircle(config.hairColor(), radius = headRadius * 0.42f, center = Offset(cx + headRadius * 0.88f, headCy + headRadius * 0.12f))
    }

    // Shoulders & traditional Bangladeshi outfit
    val torso = Path().apply {
        moveTo(cx - shoulderW * 0.5f, size.height + 10f)
        quadraticTo(cx - shoulderW * 0.48f, bodyTop + 10f, cx - headRadius * 0.42f, bodyTop)
        lineTo(cx + headRadius * 0.42f, bodyTop)
        quadraticTo(cx + shoulderW * 0.48f, bodyTop + 10f, cx + shoulderW * 0.5f, size.height + 10f)
        close()
    }
    drawPath(torso, config.outfitColor())

    // Outfit signature details
    when (config.outfit) {
        BdOutfit.PANJABI -> {
            drawRect(config.outfitAccent(), Offset(cx - 5f, bodyTop + 6f), Size(10f, headRadius * 0.95f))
            drawCircle(Color.White, 2.8f, Offset(cx, bodyTop + 18f))
            drawCircle(Color.White, 2.8f, Offset(cx, bodyTop + 34f))
        }
        BdOutfit.SAREE -> {
            val pallu = Path().apply {
                moveTo(cx - shoulderW * 0.36f, bodyTop + 16f)
                lineTo(cx + shoulderW * 0.25f, size.height)
                lineTo(cx - shoulderW * 0.12f, size.height)
                lineTo(cx - shoulderW * 0.52f, bodyTop + 36f)
                close()
            }
            drawPath(pallu, config.outfitAccent().copy(alpha = 0.92f))
        }
        BdOutfit.SHIRT_TIE -> {
            val tie = Path().apply {
                moveTo(cx - 6f, bodyTop + 8f)
                lineTo(cx + 6f, bodyTop + 8f)
                lineTo(cx + 10f, size.height)
                lineTo(cx - 10f, size.height)
                close()
            }
            drawPath(tie, config.outfitAccent())
        }
        BdOutfit.LUNGI_FOTUA, BdOutfit.SALWAR_KAMEEZ, BdOutfit.RICKSHAW_GAMCHA -> {
            drawLine(config.outfitAccent(), Offset(cx - headRadius * 0.4f, bodyTop + 8f), Offset(cx, bodyTop + 32f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(config.outfitAccent(), Offset(cx + headRadius * 0.4f, bodyTop + 8f), Offset(cx, bodyTop + 32f), strokeWidth = 6f, cap = StrokeCap.Round)
        }
    }

    // Optional red-green Bangladeshi Gamcha draped on neck
    if (config.hasGamcha) {
        drawRoundRect(
            color = Color(0xFFDC2626),
            topLeft = Offset(cx - headRadius * 0.72f, bodyTop + 2f),
            size = Size(headRadius * 1.44f, 16f),
            cornerRadius = CornerRadius(8f),
        )
        drawRect(Color(0xFF16A34A), Offset(cx - headRadius * 0.70f, bodyTop + 7f), Size(headRadius * 1.40f, 5f))
        drawRoundRect(
            color = Color(0xFFDC2626),
            topLeft = Offset(cx + headRadius * 0.36f, bodyTop + 8f),
            size = Size(16f, headRadius * 0.9f),
            cornerRadius = CornerRadius(5f),
        )
    }

    // Neck
    drawRoundRect(
        color = config.skinShade(),
        topLeft = Offset(cx - headRadius * 0.25f, headCy + headRadius * 0.62f),
        size = Size(headRadius * 0.50f, headRadius * 0.42f),
        cornerRadius = CornerRadius(10f),
    )

    // Ears
    drawCircle(config.skinTone.let { Color(it.fillHex) }, headRadius * 0.22f, Offset(cx - headRadius * 0.94f, headCy + headRadius * 0.04f))
    drawCircle(config.skinTone.let { Color(it.fillHex) }, headRadius * 0.22f, Offset(cx + headRadius * 0.94f, headCy + headRadius * 0.04f))

    // Head shape (oval human cartoon)
    drawOval(
        color = config.skinColor(),
        topLeft = Offset(cx - headRadius * 0.94f, headCy - headRadius * 1.04f),
        size = Size(headRadius * 1.88f, headRadius * 2.02f),
    )

    // Warm cheek blush
    drawOval(Color(0xFFFB7185).copy(alpha = 0.22f), Offset(cx - headRadius * 0.66f, headCy + headRadius * 0.14f), Size(headRadius * 0.34f, headRadius * 0.18f))
    drawOval(Color(0xFFFB7185).copy(alpha = 0.22f), Offset(cx + headRadius * 0.32f, headCy + headRadius * 0.14f), Size(headRadius * 0.34f, headRadius * 0.18f))

    // Hair top / Cap Topi / Hijab rim
    when (config.hairStyle) {
        BdHairStyle.CAP_TOPI -> {
            drawArc(
                color = Color(0xFFF4F4F5),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - headRadius * 0.92f, headCy - headRadius * 1.16f),
                size = Size(headRadius * 1.84f, headRadius * 1.12f),
            )
            drawLine(Color(0xFFCBD5E1), Offset(cx - headRadius * 0.88f, headCy - headRadius * 0.60f), Offset(cx + headRadius * 0.88f, headCy - headRadius * 0.60f), strokeWidth = 3f)
        }
        BdHairStyle.HIJAB_SCARF -> {
            drawArc(
                color = config.hairColor(),
                startAngle = 175f,
                sweepAngle = 190f,
                useCenter = true,
                topLeft = Offset(cx - headRadius * 1.02f, headCy - headRadius * 1.14f),
                size = Size(headRadius * 2.04f, headRadius * 1.2f),
            )
        }
        else -> {
            drawArc(
                color = config.hairColor(),
                startAngle = 178f,
                sweepAngle = 184f,
                useCenter = true,
                topLeft = Offset(cx - headRadius * 0.96f, headCy - headRadius * 1.12f),
                size = Size(headRadius * 1.92f, headRadius * 1.06f),
            )
        }
    }

    // Optional Teep (red bindi)
    if (config.hasTeep) {
        drawCircle(Color(0xFFDC2626), radius = headRadius * 0.085f, center = Offset(cx, headCy - headRadius * 0.34f))
    }

    // Eyebrows based on emotion
    val browY = headCy - headRadius * 0.25f
    val browTilt = when (config.emotion) {
        BdEmotion.ANGRY -> 7f
        BdEmotion.SAD -> -6f
        BdEmotion.SURPRISED -> -4f
        else -> 0f
    }
    val browLift = if (config.emotion == BdEmotion.SURPRISED) -5f else 0f
    drawLine(
        Color(0xFF1F1A17),
        Offset(cx - headRadius * 0.56f, browY - browTilt * 0.5f + browLift),
        Offset(cx - headRadius * 0.18f, browY + browTilt + browLift),
        strokeWidth = 4.5f,
        cap = StrokeCap.Round,
    )
    drawLine(
        Color(0xFF1F1A17),
        Offset(cx + headRadius * 0.18f, browY + browTilt + browLift),
        Offset(cx + headRadius * 0.56f, browY - browTilt * 0.5f + browLift),
        strokeWidth = 4.5f,
        cap = StrokeCap.Round,
    )

    // Eyes with blinking
    val eyeY = headCy - headRadius * 0.04f
    val eyeSpacing = headRadius * 0.38f
    if (isBlinking) {
        drawLine(Color(0xFF1F1A17), Offset(cx - eyeSpacing - 10f, eyeY), Offset(cx - eyeSpacing + 10f, eyeY), strokeWidth = 3.8f, cap = StrokeCap.Round)
        drawLine(Color(0xFF1F1A17), Offset(cx + eyeSpacing - 10f, eyeY), Offset(cx + eyeSpacing + 10f, eyeY), strokeWidth = 3.8f, cap = StrokeCap.Round)
    } else {
        val eyeR = if (config.emotion == BdEmotion.SURPRISED) headRadius * 0.16f else headRadius * 0.135f
        for (dir in listOf(-1f, 1f)) {
            val ex = cx + dir * eyeSpacing
            drawCircle(Color.White, eyeR, Offset(ex, eyeY))
            drawCircle(Color(0xFF1F1A17), eyeR * 0.58f, Offset(ex, eyeY))
            drawCircle(Color.White, eyeR * 0.22f, Offset(ex - eyeR * 0.22f, eyeY - eyeR * 0.22f))
        }
    }

    // Optional Glasses
    if (config.hasGlasses) {
        val frameR = headRadius * 0.24f
        drawCircle(Color(0xFF0F172A), frameR, Offset(cx - eyeSpacing, eyeY), style = Stroke(3.6f))
        drawCircle(Color(0xFF0F172A), frameR, Offset(cx + eyeSpacing, eyeY), style = Stroke(3.6f))
        drawLine(Color(0xFF0F172A), Offset(cx - eyeSpacing + frameR, eyeY), Offset(cx + eyeSpacing - frameR, eyeY), strokeWidth = 3f)
    }

    // Nose
    val nosePath = Path().apply {
        moveTo(cx, headCy - headRadius * 0.02f)
        quadraticTo(cx + headRadius * 0.10f, headCy + headRadius * 0.18f, cx - headRadius * 0.04f, headCy + headRadius * 0.22f)
    }
    drawPath(nosePath, config.skinShade(), style = Stroke(3.2f, cap = StrokeCap.Round))

    // Beard
    if (config.hasBeard) {
        val beardColor = if (config.hairStyle == BdHairStyle.ELDER_SILVER || config.hairStyle == BdHairStyle.CAP_TOPI) Color(0xFFD1D5DB) else Color(0xFF27272A)
        drawArc(
            color = beardColor,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - headRadius * 0.72f, headCy + headRadius * 0.16f),
            size = Size(headRadius * 1.44f, headRadius * 0.96f),
        )
    }

    // Mustache
    if (config.hasMustache) {
        val mColor = if (config.hairStyle == BdHairStyle.ELDER_SILVER || config.hairStyle == BdHairStyle.CAP_TOPI) Color(0xFFD1D5DB) else Color(0xFF27272A)
        drawLine(mColor, Offset(cx - headRadius * 0.34f, headCy + headRadius * 0.36f), Offset(cx, headCy + headRadius * 0.29f), strokeWidth = 6f, cap = StrokeCap.Round)
        drawLine(mColor, Offset(cx, headCy + headRadius * 0.29f), Offset(cx + headRadius * 0.34f, headCy + headRadius * 0.36f), strokeWidth = 6f, cap = StrokeCap.Round)
    }

    // Lip-sync mouth driven by audio envelope + emotion
    val mouthY = headCy + headRadius * 0.48f
    if (mouthOpen > 0.14f || config.emotion == BdEmotion.LAUGHING) {
        val openH = (headRadius * (0.12f + mouthOpen * 0.32f)).coerceIn(8f, headRadius * 0.46f)
        val openW = headRadius * if (config.emotion == BdEmotion.SURPRISED) 0.34f else 0.56f
        drawOval(
            color = Color(0xFF7F1D1D),
            topLeft = Offset(cx - openW * 0.5f, mouthY - openH * 0.42f),
            size = Size(openW, openH),
        )
        // Teeth strip
        drawRect(
            color = Color.White,
            topLeft = Offset(cx - openW * 0.30f, mouthY - openH * 0.35f),
            size = Size(openW * 0.60f, (openH * 0.22f).coerceAtLeast(3f)),
        )
    } else {
        val smileCurve = when (config.emotion) {
            BdEmotion.HAPPY, BdEmotion.LAUGHING -> headRadius * 0.24f
            BdEmotion.SAD, BdEmotion.ANGRY -> -headRadius * 0.16f
            else -> headRadius * 0.04f
        }
        val mouthPath = Path().apply {
            moveTo(cx - headRadius * 0.28f, mouthY)
            quadraticTo(cx, mouthY + smileCurve, cx + headRadius * 0.28f, mouthY)
        }
        drawPath(mouthPath, Color(0xFF7F1D1D), style = Stroke(4.2f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawLightingOverlay(lighting: BdTimeLighting, animPhase: Float) {
    when (lighting) {
        BdTimeLighting.MONSOON_RAIN -> {
            val dropColor = Color.White.copy(alpha = 0.26f)
            for (i in 0..16) {
                val x = ((i * 53f + animPhase * 85f) % size.width)
                val y = ((i * 37f + animPhase * 220f) % size.height)
                drawLine(dropColor, Offset(x, y), Offset(x - 6f, y + 18f), strokeWidth = 1.6f)
            }
        }
        BdTimeLighting.WARM_NIGHT -> {
            drawRect(Color(0xFF020617).copy(alpha = 0.22f))
            for (i in 0..4) {
                val fx = size.width * (0.14f + i * 0.18f) + sin(animPhase * 2f + i) * 8f
                val fy = size.height * (0.35f + (i % 3) * 0.16f)
                drawCircle(Color(0xFFBEF264).copy(alpha = 0.55f), 4f, Offset(fx, fy))
            }
        }
        BdTimeLighting.GOLDEN_DUSK -> {
            drawRect(Color(0xFFF59E0B).copy(alpha = 0.08f))
        }
        else -> Unit
    }
}

/**
 * Exports a crisp 1080x640 PNG poster frame of the selected Bangladeshi cartoon character & scene.
 */
fun exportBdScenePosterPng(context: Context, config: BdCartoonConfig): File {
    val w = 1080
    val h = 640
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)

    val topCol = when (config.lighting) {
        BdTimeLighting.MORNING_MIST -> android.graphics.Color.parseColor("#9AC8EB")
        BdTimeLighting.SUNNY_NOON -> android.graphics.Color.parseColor("#38BDF8")
        BdTimeLighting.MONSOON_RAIN -> android.graphics.Color.parseColor("#334155")
        BdTimeLighting.GOLDEN_DUSK -> android.graphics.Color.parseColor("#4C1D95")
        BdTimeLighting.WARM_NIGHT -> android.graphics.Color.parseColor("#0F172A")
    }
    val botCol = when (config.lighting) {
        BdTimeLighting.GOLDEN_DUSK -> android.graphics.Color.parseColor("#F59E0B")
        BdTimeLighting.WARM_NIGHT -> android.graphics.Color.parseColor("#1E293B")
        else -> android.graphics.Color.parseColor("#BAE6FD")
    }
    p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), topCol, botCol, Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
    p.shader = null

    // Ground band
    p.color = android.graphics.Color.parseColor("#1E293B")
    c.drawRect(0f, h * 0.74f, w.toFloat(), h.toFloat(), p)

    // Stylized portrait
    val cx = w * 0.5f
    val r = 128f
    val cy = h * 0.43f
    p.color = config.outfit.primaryColor.toInt()
    val body = AndroidPath().apply {
        moveTo(cx - r * 1.4f, h.toFloat())
        lineTo(cx - r * 0.9f, cy + r * 0.9f)
        lineTo(cx + r * 0.9f, cy + r * 0.9f)
        lineTo(cx + r * 1.4f, h.toFloat())
        close()
    }
    c.drawPath(body, p)

    p.color = config.skinTone.fillHex.toInt()
    c.drawOval(RectF(cx - r * 0.92f, cy - r, cx + r * 0.92f, cy + r), p)

    p.color = config.hairStyle.colorHex.toInt()
    c.drawArc(RectF(cx - r * 0.95f, cy - r * 1.08f, cx + r * 0.95f, cy - r * 0.05f), 180f, 180f, true, p)

    // Eyes & smile
    p.color = android.graphics.Color.WHITE
    c.drawCircle(cx - 42f, cy - 8f, 18f, p)
    c.drawCircle(cx + 42f, cy - 8f, 18f, p)
    p.color = android.graphics.Color.BLACK
    c.drawCircle(cx - 42f, cy - 8f, 10f, p)
    c.drawCircle(cx + 42f, cy - 8f, 10f, p)

    // Caption bar
    p.color = android.graphics.Color.argb(190, 11, 15, 23)
    c.drawRoundRect(RectF(40f, h - 108f, w - 40f, h - 28f), 20f, 20f, p)
    p.color = android.graphics.Color.WHITE
    p.textSize = 34f
    p.isFakeBoldText = true
    c.drawText("${config.name} · ${config.outfit.bnLabel}", 70f, h - 62f, p)
    p.textSize = 22f
    p.isFakeBoldText = false
    p.color = android.graphics.Color.parseColor("#00D2FF")
    c.drawText("${config.backdrop.bnLabel} • ${config.lighting.bnLabel} • ${config.emotion.bnLabel}", 70f, h - 38f, p)

    val dir = File(context.filesDir, "exports").apply { mkdirs() }
    val outFile = File(dir, "bd_cartoon_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
    bmp.recycle()
    return outFile
}
