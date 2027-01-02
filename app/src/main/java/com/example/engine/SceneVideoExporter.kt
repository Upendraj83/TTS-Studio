package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt

enum class SceneMotionStyle(val id: String, val label: String) {
    ZOOM_IN("zoom_in", "Zoom In"),
    ZOOM_OUT("zoom_out", "Zoom Out"),
    PAN_RIGHT("pan_right", "Pan →"),
    PAN_LEFT("pan_left", "Pan ←"),
}

enum class SceneAudioSource(val id: String, val label: String) {
    NONE("none", "Silent"),
    STUDIO("studio", "Studio Voice"),
    DIALOGUE("dialogue", "Dialogue Mix"),
    PROJECT("project", "Project Mix"),
    MUSIC("music", "AI Music"),
    IMPORTED("imported", "Imported File"),
}

enum class SceneSubtitleStyle(val id: String, val label: String) {
    CLASSIC_PILL("classic_pill", "Classic Pill"),
    CINEMA_OUTLINE("cinema_outline", "Cinema Outline"),
    NEON_CYAN("neon_cyan", "Neon Cyan"),
    NEON_VIOLET("neon_violet", "Neon Violet"),
    MINIMAL_CLEAN("minimal_clean", "Minimal"),
}

enum class SceneSubtitlePosition(val id: String, val label: String) {
    BOTTOM("bottom", "Bottom"),
    CENTER("center", "Center"),
    TOP("top", "Top"),
}

enum class SceneSubtitleSize(val id: String, val label: String, val scale: Float) {
    COMPACT("compact", "Compact", 0.85f),
    NORMAL("normal", "Normal", 1.0f),
    LARGE("large", "Large", 1.2f),
}

enum class SceneColorFilter(val id: String, val label: String) {
    NONE("none", "Natural"),
    WARM_GOLDEN("warm_golden", "Warm Golden"),
    MIDNIGHT_BLUE("midnight_blue", "Midnight"),
    NOIR_BW("noir_bw", "Noir B&W"),
    HORROR_GREEN("horror_green", "Horror Tint"),
    VINTAGE_SEPIA("vintage_sepia", "Vintage");

    fun toColorMatrixArray(): FloatArray? = when (this) {
        NONE -> null
        WARM_GOLDEN -> floatArrayOf(
            1.12f, 0f, 0f, 0f, 12f,
            0f, 1.02f, 0f, 0f, 4f,
            0f, 0f, 0.84f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f,
        )
        MIDNIGHT_BLUE -> floatArrayOf(
            0.78f, 0f, 0f, 0f, -8f,
            0f, 0.88f, 0f, 0f, 0f,
            0f, 0f, 1.18f, 0f, 18f,
            0f, 0f, 0f, 1f, 0f,
        )
        NOIR_BW -> ColorMatrix().apply { setSaturation(0f) }.array
        HORROR_GREEN -> floatArrayOf(
            0.76f, 0f, 0f, 0f, -10f,
            0f, 1.08f, 0f, 0f, 8f,
            0f, 0f, 0.82f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f,
        )
        VINTAGE_SEPIA -> floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }
}

enum class SceneVisualizerStyle(val id: String, val label: String) {
    CLASSIC_BARS("classic_bars", "Classic Bars"),
    CIRCULAR_PULSE("circular_pulse", "Pulse Ring"),
    MIRROR_STEREO("mirror_stereo", "Mirror Bars"),
    AMBIENT_PARTICLES("ambient_particles", "Particles"),
}

/** Single visual slide inside a multi-scene Scenes MP4 storyboard slideshow. */
data class SceneSlide(
    val id: String,
    val bitmap: Bitmap,
    val label: String,
    val caption: String = "",
    val motionStyle: SceneMotionStyle? = null,
)

/**
 * Hardware MediaCodec H.264/AAC MP4 video animator for AI-generated scene art or uploaded photos.
 * Renders smooth Ken Burns cinematic motion (zoom/pan), subtle vignette, optional
 * Unicode/Bengali caption overlays, and optional synced audio soundtrack muxing
 * in 9:16 portrait or 16:9 landscape aspect ratios.
 */
object SceneVideoExporter {

    private const val FPS = 20
    private const val VIDEO_BITRATE = 2_400_000
    private const val MAX_AUDIO_SYNC_SEC = 60

    suspend fun exportAnimatedSceneMp4(
        sourceBitmap: Bitmap,
        outputFile: File,
        aspectRatio: AudiogramAspectRatio,
        motionStyle: SceneMotionStyle,
        durationSeconds: Int = 5,
        captionText: String = "",
        audioWavFile: File? = null,
        audioDurationMs: Long? = null,
        subtitleCues: List<SubtitleCue> = emptyList(),
        showSyncedSubtitles: Boolean = true,
        showWaveformOverlay: Boolean = true,
        waveformPeaks: List<Float> = emptyList(),
        slides: List<SceneSlide> = emptyList(),
        subtitleStyle: SceneSubtitleStyle = SceneSubtitleStyle.CLASSIC_PILL,
        subtitlePosition: SceneSubtitlePosition = SceneSubtitlePosition.BOTTOM,
        subtitleSize: SceneSubtitleSize = SceneSubtitleSize.NORMAL,
        watermarkText: String = "",
        introTitleCardText: String = "",
        karaokeHighlight: Boolean = false,
        colorFilter: SceneColorFilter = SceneColorFilter.NONE,
        visualizerStyle: SceneVisualizerStyle = SceneVisualizerStyle.CLASSIC_BARS,
        outroCtaText: String = "",
        onProgress: (Float) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        val width = aspectRatio.width
        val height = aspectRatio.height
        val validWav = audioWavFile?.takeIf { it.exists() && it.length() > 44L }
        val resolvedSlides = slides.takeIf { it.isNotEmpty() }?.take(6)
            ?: listOf(SceneSlide(id = "single", bitmap = sourceBitmap, label = "Scene 1", caption = captionText, motionStyle = motionStyle))

        val effectiveDurationSec = if (validWav != null && audioDurationMs != null && audioDurationMs > 500L) {
            (audioDurationMs / 1000.0).roundToInt().coerceIn(3, MAX_AUDIO_SYNC_SEC)
        } else {
            val defaultMax = if (resolvedSlides.size > 1) 24 else 12
            durationSeconds.coerceIn(3, defaultMax)
        }
        val totalFrames = effectiveDurationSec * FPS
        val effectiveDurationMs = effectiveDurationSec * 1000L

        val resolvedPeaks = if (validWav != null && showWaveformOverlay) {
            if (waveformPeaks.isNotEmpty()) {
                waveformPeaks
            } else {
                runCatching {
                    val pcm = WavAudioProcessor.readWav(validWav)
                    WavAudioProcessor.extractWaveformPeaks(pcm, 72)
                }.getOrDefault(emptyList())
            }
        } else {
            emptyList()
        }

        outputFile.parentFile?.mkdirs()
        if (outputFile.exists()) outputFile.delete()

        val tempVideo = if (validWav != null) {
            File(outputFile.parentFile, "tmp_scene_v_${System.currentTimeMillis()}.mp4")
        } else {
            outputFile
        }
        val tempAudio = if (validWav != null) {
            File(outputFile.parentFile, "tmp_scene_a_${System.currentTimeMillis()}.m4a")
        } else {
            null
        }

        try {
            if (validWav != null && tempAudio != null) {
                onProgress(0.04f)
                AudioMastering.encodeWavToM4a(validWav, tempAudio)
                onProgress(0.14f)
            }

            val videoStart = if (validWav != null) 0.14f else 0f
            val videoSpan = if (validWav != null) 0.78f else 1f
            renderVideoOnly(
                slides = resolvedSlides,
                outputFile = tempVideo,
                width = width,
                height = height,
                aspectRatio = aspectRatio,
                defaultMotionStyle = motionStyle,
                totalFrames = totalFrames,
                totalDurationMs = effectiveDurationMs,
                fallbackCaption = captionText,
                subtitleCues = if (validWav != null && showSyncedSubtitles) subtitleCues else emptyList(),
                waveformPeaks = resolvedPeaks,
                subtitleStyle = subtitleStyle,
                subtitlePosition = subtitlePosition,
                subtitleSize = subtitleSize,
                watermarkText = watermarkText.trim(),
                introTitleCardText = introTitleCardText.trim(),
                karaokeHighlight = karaokeHighlight,
                colorFilter = colorFilter,
                visualizerStyle = visualizerStyle,
                outroCtaText = outroCtaText.trim(),
                onFrameProgress = { frac -> onProgress(videoStart + frac * videoSpan) },
            )

            if (validWav != null && tempAudio != null && tempAudio.exists()) {
                onProgress(0.94f)
                muxAudioAndVideo(
                    videoFile = tempVideo,
                    audioFile = tempAudio,
                    outputFile = outputFile,
                    maxDurationUs = effectiveDurationSec * 1_000_000L,
                )
            }
            onProgress(1f)
            outputFile
        } finally {
            if (validWav != null) runCatching { tempVideo.delete() }
            if (tempAudio != null) runCatching { tempAudio.delete() }
        }
    }

    private fun renderVideoOnly(
        slides: List<SceneSlide>,
        outputFile: File,
        width: Int,
        height: Int,
        aspectRatio: AudiogramAspectRatio,
        defaultMotionStyle: SceneMotionStyle,
        totalFrames: Int,
        totalDurationMs: Long,
        fallbackCaption: String,
        subtitleCues: List<SubtitleCue>,
        waveformPeaks: List<Float>,
        subtitleStyle: SceneSubtitleStyle,
        subtitlePosition: SceneSubtitlePosition,
        subtitleSize: SceneSubtitleSize,
        watermarkText: String,
        introTitleCardText: String,
        karaokeHighlight: Boolean,
        colorFilter: SceneColorFilter,
        visualizerStyle: SceneVisualizerStyle,
        outroCtaText: String,
        onFrameProgress: (Float) -> Unit,
    ) {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BITRATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false

        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = codec.createInputSurface()
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            fun drain(endOfStream: Boolean) {
                if (endOfStream) codec.signalEndOfInputStream()
                var done = false
                while (!done) {
                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 15_000L else 5_000L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) done = true
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) error("Muxer already started")
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val encoded = codec.getOutputBuffer(outIdx)
                            if (encoded != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0) {
                                if (muxerStarted) {
                                    encoded.position(bufferInfo.offset)
                                    encoded.limit(bufferInfo.offset + bufferInfo.size)
                                    muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                                }
                            }
                            val eos = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            codec.releaseOutputBuffer(outIdx, false)
                            if (eos) done = true
                        }
                    }
                }
            }

            val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter.toColorMatrixArray()?.let { arr ->
                    this.colorFilter = ColorMatrixColorFilter(arr)
                }
            }
            val vignettePaint = Paint().apply {
                shader = LinearGradient(
                    0f, height * 0.55f, 0f, height.toFloat(),
                    intArrayOf(Color.TRANSPARENT, Color.argb(175, 6, 10, 18)),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            val baseTextSize = (if (aspectRatio == AudiogramAspectRatio.LANDSCAPE_16_9) 34f else 36f) * subtitleSize.scale
            val captionBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when (subtitleStyle) {
                    SceneSubtitleStyle.CLASSIC_PILL -> Color.argb(165, 11, 15, 23)
                    SceneSubtitleStyle.NEON_CYAN -> Color.argb(190, 9, 17, 28)
                    SceneSubtitleStyle.NEON_VIOLET -> Color.argb(190, 22, 13, 36)
                    SceneSubtitleStyle.CINEMA_OUTLINE, SceneSubtitleStyle.MINIMAL_CLEAN -> Color.TRANSPARENT
                }
            }
            val captionBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = when (subtitleStyle) {
                    SceneSubtitleStyle.NEON_CYAN -> Color.argb(220, 34, 211, 238)
                    SceneSubtitleStyle.NEON_VIOLET -> Color.argb(220, 168, 85, 247)
                    else -> Color.TRANSPARENT
                }
            }
            val captionStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (baseTextSize * 0.16f).coerceIn(4f, 8f)
                strokeJoin = Paint.Join.ROUND
                color = Color.argb(235, 6, 9, 15)
                textSize = baseTextSize
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when (subtitleStyle) {
                    SceneSubtitleStyle.NEON_CYAN -> Color.rgb(224, 247, 255)
                    SceneSubtitleStyle.NEON_VIOLET -> Color.rgb(245, 235, 255)
                    else -> Color.rgb(245, 248, 252)
                }
                textSize = baseTextSize
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                if (subtitleStyle == SceneSubtitleStyle.MINIMAL_CLEAN) {
                    setShadowLayer(8f, 0f, 3f, Color.argb(220, 0, 0, 0))
                }
            }
            val matrix = Matrix()
            val cleanFallbackCaption = fallbackCaption.trim()
            val slideCount = slides.size.coerceAtLeast(1)
            val framesPerSlide = totalFrames.toFloat() / slideCount.toFloat()
            val crossfadeFrames = if (slideCount > 1) {
                (FPS * 0.65f).coerceAtMost(framesPerSlide * 0.35f)
            } else {
                0f
            }

            fun drawSlideFrame(canvas: Canvas, slide: SceneSlide, localRawT: Float, alpha: Int) {
                val bmp = slide.bitmap
                val baseCoverScale = max(
                    width.toFloat() / bmp.width.coerceAtLeast(1),
                    height.toFloat() / bmp.height.coerceAtLeast(1),
                )
                val eased = 0.5f - 0.5f * cos(localRawT.coerceIn(0f, 1f) * Math.PI).toFloat()
                val motion = slide.motionStyle ?: defaultMotionStyle
                val zoom = when (motion) {
                    SceneMotionStyle.ZOOM_IN -> 1.02f + 0.16f * eased
                    SceneMotionStyle.ZOOM_OUT -> 1.18f - 0.16f * eased
                    SceneMotionStyle.PAN_RIGHT, SceneMotionStyle.PAN_LEFT -> 1.14f
                }
                val scale = baseCoverScale * zoom
                val scaledW = bmp.width * scale
                val scaledH = bmp.height * scale
                val excessX = (scaledW - width).coerceAtLeast(0f)
                val excessY = (scaledH - height).coerceAtLeast(0f)
                val tx = when (motion) {
                    SceneMotionStyle.PAN_RIGHT -> -excessX * eased
                    SceneMotionStyle.PAN_LEFT -> -excessX * (1f - eased)
                    else -> -excessX / 2f
                }
                val ty = -excessY / 2f
                imgPaint.alpha = alpha.coerceIn(0, 255)
                matrix.reset()
                matrix.postScale(scale, scale)
                matrix.postTranslate(tx, ty)
                canvas.drawBitmap(bmp, matrix, imgPaint)
            }

            for (frameIdx in 0 until totalFrames) {
                val rawT = if (totalFrames <= 1) 0f else frameIdx.toFloat() / (totalFrames - 1).toFloat()
                val slidePos = (frameIdx.toFloat() / framesPerSlide.coerceAtLeast(1f))
                val slideIdx = slidePos.toInt().coerceIn(0, slideCount - 1)
                val slideFrameOffset = frameIdx - (slideIdx * framesPerSlide)
                val localRawT = (slideFrameOffset / framesPerSlide.coerceAtLeast(1f)).coerceIn(0f, 1f)
                val activeSlide = slides[slideIdx]

                val canvas: Canvas = inputSurface.lockCanvas(null)
                try {
                    canvas.drawColor(Color.rgb(11, 15, 23))
                    drawSlideFrame(canvas, activeSlide, localRawT, alpha = 255)
                    if (crossfadeFrames > 1f && slideIdx < slideCount - 1) {
                        val remaining = framesPerSlide - slideFrameOffset
                        if (remaining < crossfadeFrames) {
                            val blend = ((crossfadeFrames - remaining) / crossfadeFrames).coerceIn(0f, 1f)
                            val nextAlpha = (blend * 255f).roundToInt()
                            drawSlideFrame(canvas, slides[slideIdx + 1], localRawT = blend * 0.08f, alpha = nextAlpha)
                        }
                    }
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vignettePaint)

                    val frameTimeMs = ((frameIdx.toLong() * 1000L) / FPS.toLong()).coerceAtMost(totalDurationMs)
                    val waveHeight = if (waveformPeaks.isNotEmpty() &&
                        (visualizerStyle == SceneVisualizerStyle.CLASSIC_BARS || visualizerStyle == SceneVisualizerStyle.MIRROR_STEREO)
                    ) 88f else 0f

                    if (waveformPeaks.isNotEmpty()) {
                        val activeBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.rgb(34, 211, 238)
                        }
                        val accentVioletPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(210, 168, 85, 247)
                        }
                        val idleBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(115, 148, 163, 184)
                        }
                        when (visualizerStyle) {
                            SceneVisualizerStyle.CLASSIC_BARS -> {
                                val barCount = 44
                                val barAreaW = width - 112f
                                val startX = 56f
                                val step = barAreaW / barCount
                                val barW = (step * 0.56f).coerceAtLeast(4f)
                                val baselineY = height - 46f
                                val maxBarH = 56f
                                for (i in 0 until barCount) {
                                    val frac = i.toFloat() / (barCount - 1).coerceAtLeast(1)
                                    val peakIdx = (frac * (waveformPeaks.size - 1)).roundToInt()
                                        .coerceIn(0, waveformPeaks.lastIndex)
                                    val baseAmp = waveformPeaks[peakIdx].coerceIn(0.08f, 1f)
                                    val isPlayed = frac <= rawT
                                    val pulse = if (isPlayed) {
                                        0.78f + 0.22f * cos((rawT * 18f + i * 0.55f).toDouble()).toFloat()
                                    } else 0.55f
                                    val h = (baseAmp * pulse * maxBarH).coerceAtLeast(6f)
                                    val x = startX + i * step
                                    canvas.drawRoundRect(
                                        RectF(x, baselineY - h, x + barW, baselineY),
                                        barW / 2f,
                                        barW / 2f,
                                        if (isPlayed) activeBarPaint else idleBarPaint,
                                    )
                                }
                            }
                            SceneVisualizerStyle.MIRROR_STEREO -> {
                                val barCount = 40
                                val barAreaW = width - 112f
                                val startX = 56f
                                val step = barAreaW / barCount
                                val barW = (step * 0.54f).coerceAtLeast(4f)
                                val centerY = height - 86f
                                val maxHalfH = 38f
                                for (i in 0 until barCount) {
                                    val frac = i.toFloat() / (barCount - 1).coerceAtLeast(1)
                                    val peakIdx = (frac * (waveformPeaks.size - 1)).roundToInt()
                                        .coerceIn(0, waveformPeaks.lastIndex)
                                    val baseAmp = waveformPeaks[peakIdx].coerceIn(0.10f, 1f)
                                    val isPlayed = frac <= rawT
                                    val pulse = 0.72f + 0.28f * cos((rawT * 24f + i * 0.48f).toDouble()).toFloat()
                                    val halfH = (baseAmp * pulse * maxHalfH).coerceAtLeast(4f)
                                    val x = startX + i * step
                                    canvas.drawRoundRect(
                                        RectF(x, centerY - halfH, x + barW, centerY),
                                        barW / 2f,
                                        barW / 2f,
                                        if (isPlayed) activeBarPaint else idleBarPaint,
                                    )
                                    canvas.drawRoundRect(
                                        RectF(x, centerY + 3f, x + barW, centerY + 3f + halfH * 0.78f),
                                        barW / 2f,
                                        barW / 2f,
                                        if (isPlayed) accentVioletPaint else idleBarPaint,
                                    )
                                }
                            }
                            SceneVisualizerStyle.CIRCULAR_PULSE -> {
                                val cx = width / 2f
                                val cy = height * 0.42f
                                val baseRadius = minOf(width, height) * 0.20f
                                val peakIdx = (rawT * (waveformPeaks.size - 1)).roundToInt()
                                    .coerceIn(0, waveformPeaks.lastIndex)
                                val energy = waveformPeaks[peakIdx].coerceIn(0.08f, 1f)
                                val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    style = Paint.Style.STROKE
                                    strokeWidth = 5f
                                    color = Color.argb(190, 34, 211, 238)
                                }
                                val glowRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    style = Paint.Style.STROKE
                                    strokeWidth = 10f
                                    color = Color.argb(65, 168, 85, 247)
                                }
                                canvas.drawCircle(cx, cy, baseRadius + energy * 24f, glowRingPaint)
                                canvas.drawCircle(cx, cy, baseRadius + energy * 14f, ringPaint)
                                val spokes = 48
                                val spokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = Color.argb(220, 34, 211, 238)
                                    strokeWidth = 4.5f
                                    strokeCap = Paint.Cap.ROUND
                                }
                                for (i in 0 until spokes) {
                                    val angle = (i.toDouble() / spokes) * Math.PI * 2.0
                                    val sIdx = ((i.toFloat() / spokes) * waveformPeaks.size).toInt()
                                        .coerceIn(0, waveformPeaks.lastIndex)
                                    val sAmp = waveformPeaks[sIdx].coerceIn(0.08f, 1f)
                                    val pulse = 0.65f + 0.35f * cos((rawT * 26f + i * 0.65f).toDouble()).toFloat()
                                    val r0 = baseRadius + energy * 14f + 6f
                                    val r1 = r0 + sAmp * pulse * 44f
                                    val cosA = cos(angle).toFloat()
                                    val sinA = kotlin.math.sin(angle).toFloat()
                                    canvas.drawLine(cx + cosA * r0, cy + sinA * r0, cx + cosA * r1, cy + sinA * r1, spokePaint)
                                }
                            }
                            SceneVisualizerStyle.AMBIENT_PARTICLES -> {
                                val peakIdx = (rawT * (waveformPeaks.size - 1)).roundToInt()
                                    .coerceIn(0, waveformPeaks.lastIndex)
                                val energy = waveformPeaks[peakIdx].coerceIn(0.10f, 1f)
                                val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
                                val count = 28
                                for (i in 0 until count) {
                                    val seed = i * 1.6180339f
                                    val px = (((seed * 73.1f) % 1f) * width + cos((rawT * 6f + seed * 4f).toDouble()).toFloat() * 18f)
                                        .coerceIn(12f, width - 12f)
                                    val rise = ((rawT * (0.45f + (i % 5) * 0.14f) + (seed % 1f)) % 1f)
                                    val py = height * (1f - rise)
                                    val rad = (3.5f + (i % 4) * 2.2f) * (0.8f + energy * 0.9f)
                                    val alpha = ((1f - rise) * 185f * (0.65f + energy * 0.35f)).roundToInt().coerceIn(25, 220)
                                    particlePaint.color = if (i % 3 == 0) {
                                        Color.argb(alpha, 168, 85, 247)
                                    } else {
                                        Color.argb(alpha, 34, 211, 238)
                                    }
                                    canvas.drawCircle(px, py, rad, particlePaint)
                                }
                            }
                        }
                    }

                    val activeCue = if (subtitleCues.isNotEmpty()) {
                        subtitleCues.firstOrNull { frameTimeMs in it.startMs..it.endMs }
                    } else {
                        null
                    }
                    val captionToDraw = when {
                        activeCue != null -> {
                            val spk = activeCue.speaker?.takeIf { it.isNotBlank() }
                            if (spk != null) "$spk: ${activeCue.text}" else activeCue.text
                        }
                        subtitleCues.isEmpty() && activeSlide.caption.isNotBlank() -> activeSlide.caption.trim()
                        subtitleCues.isEmpty() -> cleanFallbackCaption
                        else -> ""
                    }

                    if (captionToDraw.isNotEmpty()) {
                        val maxW = width - 96f
                        val lines = wrapCaption(captionToDraw, captionPaint, maxW).take(2)
                        val lineH = baseTextSize * 1.24f
                        val padV = 18f * subtitleSize.scale
                        val boxH = lines.size * lineH + padV * 2f
                        val boxTop = when (subtitlePosition) {
                            SceneSubtitlePosition.TOP -> 72f
                            SceneSubtitlePosition.CENTER -> (height - boxH) / 2f
                            SceneSubtitlePosition.BOTTOM -> height - 62f - waveHeight - boxH
                        }
                        val boxBottom = boxTop + boxH
                        if (subtitleStyle != SceneSubtitleStyle.CINEMA_OUTLINE && subtitleStyle != SceneSubtitleStyle.MINIMAL_CLEAN) {
                            val rect = RectF(48f, boxTop, width - 48f, boxBottom)
                            canvas.drawRoundRect(rect, 22f, 22f, captionBgPaint)
                            if (subtitleStyle == SceneSubtitleStyle.NEON_CYAN || subtitleStyle == SceneSubtitleStyle.NEON_VIOLET) {
                                canvas.drawRoundRect(rect, 22f, 22f, captionBorderPaint)
                            }
                        }
                        val firstBaselineY = boxTop + padV + baseTextSize * 0.92f
                        if (karaokeHighlight && activeCue != null) {
                            val lineWords = lines.map { line -> line.split(Regex("\\s+")).filter { it.isNotBlank() } }
                            val totalWords = lineWords.sumOf { it.size }.coerceAtLeast(1)
                            val cueDur = (activeCue.endMs - activeCue.startMs).coerceAtLeast(1L).toFloat()
                            val progress = ((frameTimeMs - activeCue.startMs).toFloat() / cueDur).coerceIn(0f, 0.999f)
                            val activeGlobalWord = (progress * totalWords).toInt().coerceIn(0, totalWords - 1)
                            val highlightColor = if (subtitleStyle == SceneSubtitleStyle.NEON_VIOLET) {
                                Color.rgb(250, 204, 21) // Glowing Gold
                            } else {
                                Color.rgb(34, 211, 238) // Glowing Cyan
                            }
                            val wordPaint = Paint(captionPaint).apply { textAlign = Paint.Align.LEFT }
                            val wordStrokePaint = Paint(captionStrokePaint).apply { textAlign = Paint.Align.LEFT }
                            val activeWordPaint = Paint(captionPaint).apply {
                                textAlign = Paint.Align.LEFT
                                color = highlightColor
                                setShadowLayer(12f, 0f, 0f, highlightColor)
                            }
                            val spaceW = wordPaint.measureText(" ")
                            var globalWordIdx = 0
                            lineWords.forEachIndexed { idx, words ->
                                val y = firstBaselineY + idx * lineH
                                val totalLineW = words.sumOf { wordPaint.measureText(it).toDouble() }.toFloat() +
                                    spaceW * (words.size - 1).coerceAtLeast(0)
                                var cursorX = (width - totalLineW) / 2f
                                words.forEach { w ->
                                    val isCurrent = globalWordIdx == activeGlobalWord
                                    if (subtitleStyle == SceneSubtitleStyle.CINEMA_OUTLINE) {
                                        canvas.drawText(w, cursorX, y, wordStrokePaint)
                                    }
                                    canvas.drawText(w, cursorX, y, if (isCurrent) activeWordPaint else wordPaint)
                                    cursorX += wordPaint.measureText(w) + spaceW
                                    globalWordIdx++
                                }
                            }
                        } else {
                            lines.forEachIndexed { idx, line ->
                                val y = firstBaselineY + idx * lineH
                                if (subtitleStyle == SceneSubtitleStyle.CINEMA_OUTLINE) {
                                    canvas.drawText(line, width / 2f, y, captionStrokePaint)
                                }
                                canvas.drawText(line, width / 2f, y, captionPaint)
                            }
                        }
                    }

                    // Channel watermark pill (top-right, visible across the entire clip)
                    if (watermarkText.isNotEmpty()) {
                        val wmSize = if (aspectRatio == AudiogramAspectRatio.LANDSCAPE_16_9) 24f else 22f
                        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(215, 240, 247, 255)
                            textSize = wmSize
                            textAlign = Paint.Align.RIGHT
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }
                        val wmBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(120, 8, 13, 22)
                        }
                        val wmW = wmPaint.measureText(watermarkText)
                        val rightX = width - 34f
                        val topY = 34f
                        val pillRect = RectF(rightX - wmW - 28f, topY, rightX, topY + wmSize + 20f)
                        canvas.drawRoundRect(pillRect, 14f, 14f, wmBgPaint)
                        canvas.drawText(watermarkText, rightX - 14f, topY + wmSize + 5f, wmPaint)
                    }

                    // Cinematic fading Intro Title Card (first 2.6 seconds)
                    if (introTitleCardText.isNotEmpty() && frameTimeMs < 2600L) {
                        val alphaFrac = when {
                            frameTimeMs < 350L -> frameTimeMs / 350f
                            frameTimeMs > 1950L -> ((2600L - frameTimeMs) / 650f).coerceIn(0f, 1f)
                            else -> 1f
                        }
                        val overlayAlpha = (alphaFrac * 185).roundToInt().coerceIn(0, 220)
                        val textAlpha = (alphaFrac * 255).roundToInt().coerceIn(0, 255)
                        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(overlayAlpha, 6, 10, 18)
                        }
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), cardPaint)

                        val titleSize = if (aspectRatio == AudiogramAspectRatio.LANDSCAPE_16_9) 52f else 54f
                        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(textAlpha, 248, 250, 252)
                            textSize = titleSize
                            textAlign = Paint.Align.CENTER
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }
                        val accentLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb(textAlpha, 34, 211, 238)
                            strokeWidth = 6f
                        }
                        val wrappedTitle = wrapCaption(introTitleCardText, titlePaint, width - 120f).take(3)
                        val lineH = titleSize * 1.24f
                        val blockH = wrappedTitle.size * lineH
                        val startY = (height - blockH) / 2f + titleSize * 0.85f
                        wrappedTitle.forEachIndexed { idx, line ->
                            canvas.drawText(line, width / 2f, startY + idx * lineH, titlePaint)
                        }
                        val lineY = startY + (wrappedTitle.lastIndex * lineH) + 28f
                        canvas.drawLine(width / 2f - 70f, lineY, width / 2f + 70f, lineY, accentLinePaint)
                    }

                    // Animated Outro CTA End-Card (final 3.0 seconds, only when clip is >= 5s)
                    val outroDurationMs = 3000L
                    if (outroCtaText.isNotEmpty() && totalDurationMs >= 5000L && frameTimeMs >= totalDurationMs - outroDurationMs) {
                        val elapsedOutro = (frameTimeMs - (totalDurationMs - outroDurationMs)).coerceAtLeast(0L)
                        val alphaFrac = (elapsedOutro / 550f).coerceIn(0f, 1f)
                        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb((alphaFrac * 215).roundToInt().coerceIn(0, 225), 7, 11, 20)
                        }
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

                        val ctaSize = if (aspectRatio == AudiogramAspectRatio.LANDSCAPE_16_9) 46f else 48f
                        val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb((alphaFrac * 255).roundToInt(), 248, 250, 252)
                            textSize = ctaSize
                            textAlign = Paint.Align.CENTER
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }
                        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.argb((alphaFrac * 255).roundToInt(), 34, 211, 238)
                            strokeWidth = 6f
                        }
                        val wrapped = wrapCaption(outroCtaText, ctaPaint, width - 120f).take(3)
                        val lineH = ctaSize * 1.24f
                        val startY = (height - wrapped.size * lineH) / 2f + ctaSize * 0.8f
                        wrapped.forEachIndexed { idx, line ->
                            canvas.drawText(line, width / 2f, startY + idx * lineH, ctaPaint)
                        }
                        val barY = startY + wrapped.lastIndex * lineH + 26f
                        canvas.drawLine(width / 2f - 80f, barY, width / 2f + 80f, barY, accentPaint)
                        if (watermarkText.isNotEmpty()) {
                            val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.argb((alphaFrac * 220).roundToInt(), 0, 245, 155)
                                textSize = 28f
                                textAlign = Paint.Align.CENTER
                                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            }
                            canvas.drawText(watermarkText, width / 2f, barY + 46f, handlePaint)
                        }
                    }
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drain(endOfStream = false)
                if (frameIdx % 4 == 0) {
                    onFrameProgress(frameIdx.toFloat() / totalFrames.toFloat())
                }
            }

            drain(endOfStream = true)
            inputSurface.release()
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun muxAudioAndVideo(
        videoFile: File,
        audioFile: File,
        outputFile: File,
        maxDurationUs: Long,
    ) {
        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val vExtractor = MediaExtractor()
        val aExtractor = MediaExtractor()
        var started = false
        try {
            vExtractor.setDataSource(videoFile.absolutePath)
            val vTrack = (0 until vExtractor.trackCount).firstOrNull {
                vExtractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true
            } ?: throw IllegalStateException("Encoded video track missing.")
            vExtractor.selectTrack(vTrack)
            val outVTrack = muxer.addTrack(vExtractor.getTrackFormat(vTrack))

            aExtractor.setDataSource(audioFile.absolutePath)
            val aTrack = (0 until aExtractor.trackCount).firstOrNull {
                aExtractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: throw IllegalStateException("Encoded audio track missing.")
            aExtractor.selectTrack(aTrack)
            val outATrack = muxer.addTrack(aExtractor.getTrackFormat(aTrack))

            muxer.start()
            started = true

            val buf = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()

            fun copyTrack(extractor: MediaExtractor, outTrackIndex: Int, limitUs: Long?) {
                while (true) {
                    val sampleSize = extractor.readSampleData(buf, 0)
                    if (sampleSize < 0) break
                    val pts = extractor.sampleTime.coerceAtLeast(0L)
                    if (limitUs != null && pts > limitUs) break
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = pts
                    val sampleFlags = extractor.sampleFlags
                    var flags = 0
                    if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        flags = flags or MediaCodec.BUFFER_FLAG_KEY_FRAME
                    }
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                        (sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0
                    ) {
                        flags = flags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
                    }
                    info.flags = flags
                    muxer.writeSampleData(outTrackIndex, buf, info)
                    extractor.advance()
                }
            }

            copyTrack(vExtractor, outVTrack, null)
            copyTrack(aExtractor, outATrack, maxDurationUs)
        } finally {
            runCatching { vExtractor.release() }
            runCatching { aExtractor.release() }
            if (started) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun wrapCaption(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        words.forEach { w ->
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= maxWidth || current.isEmpty()) {
                current = StringBuilder(candidate)
            } else {
                lines.add(current.toString())
                current = StringBuilder(w)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
