package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream

enum class ThumbnailAspect(val id: String, val label: String, val width: Int, val height: Int) {
    LANDSCAPE("16_9", "16:9 YT", 1280, 720),
    PORTRAIT("9_16", "9:16 Reel", 1080, 1920),
    SQUARE("1_1", "1:1 Post", 1080, 1080),
}

enum class ThumbnailAccent(val id: String, val label: String, val colorInt: Int) {
    CYAN("cyan", "Cyan", Color.parseColor("#00D2FF")),
    GOLD("gold", "Gold", Color.parseColor("#FFB703")),
    CRIMSON("crimson", "Horror Red", Color.parseColor("#FF4D6D")),
    VIOLET("violet", "Violet", Color.parseColor("#9D4EDD")),
}

/**
 * Renders branded Episode Cover Art / Thumbnail PNG bitmaps with Bengali & English
 * headline typography, episode badge pill, dark gradient scrim, and watermark.
 */
object ThumbnailTextRenderer {

    fun render(
        background: Bitmap?,
        headline: String,
        subtitle: String,
        episodeBadge: String,
        watermark: String,
        aspect: ThumbnailAspect,
        accent: ThumbnailAccent,
    ): Bitmap {
        val w = aspect.width
        val h = aspect.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Base background (center-cropped image or obsidian gradient)
        if (background != null) {
            drawCenterCrop(canvas, background, w, h)
        } else {
            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(Color.parseColor("#0B0F17"), Color.parseColor("#182038"), Color.parseColor("#090D14")),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        }

        // Cinematic dark gradient scrim for crisp text readability
        val scrimPaint = Paint().apply {
            shader = LinearGradient(
                0f, h * 0.25f, 0f, h.toFloat(),
                intArrayOf(
                    Color.argb(30, 8, 12, 20),
                    Color.argb(185, 8, 12, 20),
                    Color.argb(242, 6, 9, 16),
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), scrimPaint)

        // Accent top border stripe
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent.colorInt }
        canvas.drawRect(0f, 0f, w.toFloat(), (h * 0.014f).coerceAtLeast(8f), accentPaint)

        val padX = w * 0.065f
        val contentW = (w - padX * 2f).toInt().coerceAtLeast(100)

        // Watermark top-right
        if (watermark.isNotBlank()) {
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = w * 0.028f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
                setShadowLayer(8f, 0f, 2f, Color.BLACK)
            }
            canvas.drawText(watermark.trim(), w - padX, h * 0.085f, wmPaint)
        }

        // Subtitle bottom area
        val subText = subtitle.trim()
        val subSize = when (aspect) {
            ThumbnailAspect.LANDSCAPE -> w * 0.033f
            ThumbnailAspect.PORTRAIT -> w * 0.044f
            ThumbnailAspect.SQUARE -> w * 0.038f
        }
        var bottomCursor = h * 0.90f
        if (subText.isNotBlank()) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E6ECF5")
                textSize = subSize
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                setShadowLayer(10f, 0f, 3f, Color.BLACK)
            }
            val subLayout = StaticLayout.Builder
                .obtain(subText, 0, subText.length, subPaint, contentW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(2)
                .build()
            bottomCursor -= subLayout.height
            canvas.save()
            canvas.translate(padX, bottomCursor)
            subLayout.draw(canvas)
            canvas.restore()
            bottomCursor -= h * 0.028f
        }

        // Main Headline (with dark stroke & bright fill for strong thumbnail pop)
        val mainText = headline.trim().ifBlank { "New Audio Episode" }
        val headSize = when (aspect) {
            ThumbnailAspect.LANDSCAPE -> w * 0.072f
            ThumbnailAspect.PORTRAIT -> w * 0.088f
            ThumbnailAspect.SQUARE -> w * 0.078f
        }
        val headFill = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = headSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(16f, 0f, 6f, Color.argb(230, 0, 0, 0))
        }
        val headLayout = StaticLayout.Builder
            .obtain(mainText, 0, mainText.length, headFill, contentW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.04f)
            .setMaxLines(4)
            .build()
        bottomCursor -= headLayout.height
        canvas.save()
        canvas.translate(padX, bottomCursor)
        headLayout.draw(canvas)
        canvas.restore()

        // Episode badge pill right above headline
        val badgeText = episodeBadge.trim()
        if (badgeText.isNotBlank()) {
            val badgeSize = headSize * 0.36f
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#081018")
                textSize = badgeSize
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val textW = badgeTextPaint.measureText(badgeText)
            val badgePadX = badgeSize * 0.9f
            val badgeH = badgeSize * 1.9f
            val badgeTop = bottomCursor - badgeH - (h * 0.025f)
            val rect = RectF(padX, badgeTop, padX + textW + badgePadX * 2f, badgeTop + badgeH)
            canvas.drawRoundRect(rect, badgeH / 2f, badgeH / 2f, accentPaint)
            val textY = badgeTop + badgeH * 0.68f
            canvas.drawText(badgeText, padX + badgePadX, textY, badgeTextPaint)
        }

        // Accent bar under left edge of headline
        val barTop = (bottomCursor - (h * 0.014f)).coerceAtLeast(10f)
        if (badgeText.isBlank()) {
            canvas.drawRoundRect(RectF(padX, barTop, padX + w * 0.14f, barTop + 8f), 4f, 4f, accentPaint)
        }

        return out
    }

    fun savePng(bitmap: Bitmap, outFile: File): File {
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        return outFile
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dstW: Int, dstH: Int) {
        val srcRatio = src.width.toFloat() / src.height.coerceAtLeast(1).toFloat()
        val dstRatio = dstW.toFloat() / dstH.coerceAtLeast(1).toFloat()
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (src.height * dstRatio).toInt().coerceIn(1, src.width)
            val left = (src.width - cropW) / 2
            android.graphics.Rect(left, 0, left + cropW, src.height)
        } else {
            val cropH = (src.width / dstRatio).toInt().coerceIn(1, src.height)
            val top = (src.height - cropH) / 2
            android.graphics.Rect(0, top, src.width, top + cropH)
        }
        val dstRect = android.graphics.Rect(0, 0, dstW, dstH)
        canvas.drawBitmap(src, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
    }
}
