package com.example.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Export aspect ratio presets for Reels/Shorts (9:16) and YouTube Drama (16:9). */
enum class AudiogramAspectRatio(
    val id: String,
    val label: String,
    val width: Int,
    val height: Int,
) {
    PORTRAIT_9_16("portrait", "9:16 Reels", 720, 1280),
    LANDSCAPE_16_9("landscape", "16:9 YouTube", 1280, 720),
}

/** Animated visualizer style inside exported MP4 audiogram videos. */
enum class AudiogramVisualMode(val id: String, val label: String) {
    FFT_SPECTRUM("fft", "Live FFT"),
    WAVE_BARS("wave", "Wave Bars"),
}

/** Burned-in caption placement inside exported MP4 audiogram videos. */
enum class AudiogramCaptionPosition(val id: String, val label: String) {
    BOTTOM("bottom", "Bottom"),
    CENTER("center", "Center"),
}

data class AudiogramExportConfig(
    val aspectRatio: AudiogramAspectRatio = AudiogramAspectRatio.PORTRAIT_9_16,
    val visualMode: AudiogramVisualMode = AudiogramVisualMode.FFT_SPECTRUM,
    val captionPosition: AudiogramCaptionPosition = AudiogramCaptionPosition.BOTTOM,
    val coverImagePath: String? = null,
    val watermarkText: String = "",
)

/**
 * Pure Android MediaCodec + MediaMuxer MP4 audiogram video exporter.
 * Supports 9:16 (Reels/Shorts) and 16:9 (YouTube Drama), custom cover art,
 * live 24-band FFT spectrum or classic wave bars, Unicode/Bengali captions,
 * and configurable caption placement.
 */
object AudiogramExporter {

    private const val FPS = 15
    private const val VIDEO_BITRATE = 1_800_000
    private const val MAX_DURATION_MS = 300_000L // Safety cap: 5 minutes
    private const val FFT_SIZE = 256
    private const val SPECTRUM_BANDS = 24

    suspend fun exportAudiogramMp4(
        title: String,
        subtitleLabel: String,
        wavFile: File,
        cues: List<SubtitleCue>,
        outputFile: File,
        config: AudiogramExportConfig = AudiogramExportConfig(),
        onProgress: (Float) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        require(wavFile.exists()) { "Master WAV file not found. Render the project first." }
        val pcm = WavAudioProcessor.readWav(wavFile)
        require(pcm.samples.isNotEmpty()) { "Master audio is empty." }

        val durationMs = ((pcm.samples.size * 1000L) / pcm.sampleRate.coerceAtLeast(8000))
            .coerceIn(500L, MAX_DURATION_MS)
        val totalFrames = ((durationMs * FPS) / 1000L).toInt().coerceAtLeast(15)

        val tempDir = outputFile.parentFile?.apply { mkdirs() }
            ?: wavFile.parentFile?.apply { mkdirs() }
            ?: error("Unable to resolve temporary directory for audiogram export.")
        val tempAudio = File(tempDir, "tmp_audiogram_audio_${System.currentTimeMillis()}.m4a")
        val tempVideo = File(tempDir, "tmp_audiogram_video_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val coverBitmap = config.coverImagePath
            ?.takeIf { it.isNotBlank() && File(it).exists() }
            ?.let { loadScaledCoverBitmap(it, config.aspectRatio.width, config.aspectRatio.height) }

        try {
            onProgress(0.05f)
            AudioMastering.encodeWavToM4a(wavFile, tempAudio)
            onProgress(0.18f)

            val frameAmps = if (config.visualMode == AudiogramVisualMode.FFT_SPECTRUM) {
                precomputeFrameSpectrum(pcm, totalFrames, SPECTRUM_BANDS)
            } else {
                precomputeFrameAmplitudes(pcm, totalFrames, barCount = 40)
            }

            encodeVideoFrames(
                title = title.ifBlank { "TTS+Voice Studio Pro+AI" },
                subtitleLabel = subtitleLabel.ifBlank { "Master Mix" },
                durationMs = durationMs,
                totalFrames = totalFrames,
                frameAmps = frameAmps,
                cues = cues,
                config = config,
                coverBitmap = coverBitmap,
                outputFile = tempVideo,
                onFrameProgress = { frac -> onProgress(0.18f + frac * 0.72f) },
            )
            onProgress(0.92f)

            muxAudioAndVideo(tempVideo, tempAudio, outputFile)
            onProgress(1f)
            outputFile
        } finally {
            coverBitmap?.recycle()
            runCatching { tempAudio.delete() }
            runCatching { tempVideo.delete() }
        }
    }

    private fun loadScaledCoverBitmap(path: String, targetW: Int, targetH: Int): Bitmap? =
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > targetW * 2 && bounds.outHeight / sample > targetH * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        }.getOrNull()

    private fun precomputeFrameAmplitudes(
        pcm: WavPcmData,
        totalFrames: Int,
        barCount: Int,
    ): Array<FloatArray> {
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val samplesPerFrame = (sr / FPS).coerceAtLeast(1)
        val result = Array(totalFrames) { FloatArray(barCount) }
        val peakSample = pcm.samples.maxOfOrNull { abs(it.toInt()) }?.coerceAtLeast(1)?.toFloat() ?: 1f

        for (f in 0 until totalFrames) {
            val start = (f * samplesPerFrame).coerceAtMost(pcm.samples.lastIndex)
            val end = (start + samplesPerFrame).coerceAtMost(pcm.samples.size)
            val span = (end - start).coerceAtLeast(1)
            val bucketSize = (span / barCount).coerceAtLeast(1)
            for (b in 0 until barCount) {
                val bStart = (start + b * bucketSize).coerceAtMost(end - 1)
                val bEnd = (bStart + bucketSize).coerceAtMost(end)
                var sumSq = 0.0
                var count = 0
                var i = bStart
                while (i < bEnd) {
                    val v = pcm.samples[i].toFloat() / peakSample
                    sumSq += v * v
                    count++
                    i++
                }
                val rms = if (count > 0) sqrt(sumSq / count).toFloat() else 0f
                val shapeBoost = 0.55f + 0.45f * sin((b.toFloat() / barCount) * PI).toFloat()
                result[f][b] = (rms * 1.65f * shapeBoost).coerceIn(0.06f, 1.0f)
            }
        }
        return result
    }

    /** Compute 24 log-spaced FFT magnitude bands per frame with smooth attack/decay. */
    private fun precomputeFrameSpectrum(
        pcm: WavPcmData,
        totalFrames: Int,
        bandCount: Int,
    ): Array<FloatArray> {
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val samplesPerFrame = (sr / FPS).coerceAtLeast(1)
        val result = Array(totalFrames) { FloatArray(bandCount) }
        val window = FloatArray(FFT_SIZE) { i ->
            (0.5f * (1f - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
        }
        val real = DoubleArray(FFT_SIZE)
        val imag = DoubleArray(FFT_SIZE)
        val prev = FloatArray(bandCount)
        val minFreq = 80.0
        val maxFreq = (sr * 0.45).coerceAtMost(9000.0)
        val edges = IntArray(bandCount + 1) { b ->
            val f = minFreq * (maxFreq / minFreq).pow(b.toDouble() / bandCount)
            ((f * FFT_SIZE) / sr).toInt().coerceIn(1, FFT_SIZE / 2 - 1)
        }

        for (frame in 0 until totalFrames) {
            val center = (frame * samplesPerFrame).coerceIn(0, pcm.samples.lastIndex)
            val start = (center - FFT_SIZE / 2).coerceAtLeast(0)
            for (i in 0 until FFT_SIZE) {
                val idx = start + i
                val s = if (idx < pcm.samples.size) pcm.samples[idx] / 32_768.0 else 0.0
                real[i] = s * window[i]
                imag[i] = 0.0
            }
            fftInPlace(real, imag)

            for (b in 0 until bandCount) {
                val lo = edges[b]
                val hi = max(lo + 1, edges[b + 1])
                var magSum = 0.0
                for (k in lo until hi) {
                    magSum += sqrt(real[k] * real[k] + imag[k] * imag[k])
                }
                val avgMag = magSum / (hi - lo)
                val db = 20.0 * ln((avgMag / 6.0) + 1e-6) / ln(10.0)
                val norm = ((db + 42.0) / 38.0).toFloat().coerceIn(0.05f, 1.0f)
                val smoothed = if (norm > prev[b]) norm else prev[b] * 0.68f + norm * 0.32f
                prev[b] = smoothed
                result[frame][b] = smoothed
            }
        }
        return result
    }

    private fun fftInPlace(real: DoubleArray, imag: DoubleArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val angle = -2.0 * PI / len
            val wLenR = cos(angle)
            val wLenI = sin(angle)
            var i = 0
            while (i < n) {
                var wR = 1.0
                var wI = 0.0
                for (k in 0 until len / 2) {
                    val uR = real[i + k]
                    val uI = imag[i + k]
                    val vR = real[i + k + len / 2] * wR - imag[i + k + len / 2] * wI
                    val vI = real[i + k + len / 2] * wI + imag[i + k + len / 2] * wR
                    real[i + k] = uR + vR
                    imag[i + k] = uI + vI
                    real[i + k + len / 2] = uR - vR
                    imag[i + k + len / 2] = uI - vI
                    val nextWR = wR * wLenR - wI * wLenI
                    wI = wR * wLenI + wI * wLenR
                    wR = nextWR
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun encodeVideoFrames(
        title: String,
        subtitleLabel: String,
        durationMs: Long,
        totalFrames: Int,
        frameAmps: Array<FloatArray>,
        cues: List<SubtitleCue>,
        config: AudiogramExportConfig,
        coverBitmap: Bitmap?,
        outputFile: File,
        onFrameProgress: (Float) -> Unit,
    ) {
        val width = config.aspectRatio.width
        val height = config.aspectRatio.height
        val isLandscape = width > height

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BITRATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
        }

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.rgb(11, 15, 23), Color.rgb(20, 26, 41), Color.rgb(15, 19, 34)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 8, 11, 18)
        }
        val glowCyan = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 0, 210, 255) }
        val glowViolet = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(38, 157, 78, 221) }
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = Color.argb(190, 0, 210, 255)
        }
        val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(150, 0, 245, 155)
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(52, 0, 210, 255) }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(145, 0, 210, 255)
        }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val defaultBold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val defaultNormal = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(240, 246, 252)
            textSize = if (isLandscape) 40f else 44f
            textAlign = Paint.Align.CENTER
            typeface = defaultBold
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(162, 174, 188)
            textSize = if (isLandscape) 22f else 24f
            textAlign = Paint.Align.CENTER
            typeface = defaultNormal
        }
        val speakerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 210, 255)
            textSize = 22f
            textAlign = Paint.Align.CENTER
            typeface = defaultBold
        }
        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(240, 246, 252)
            textSize = if (isLandscape) 32f else 36f
            textAlign = Paint.Align.CENTER
            typeface = defaultBold
        }
        val captionBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(175, 11, 16, 26) }
        val trackBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 99, 110, 123) }
        val trackPad = if (isLandscape) 96f else 80f
        val trackFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                trackPad, 0f, width - trackPad, 0f,
                Color.rgb(0, 210, 255),
                Color.rgb(0, 245, 155),
                Shader.TileMode.CLAMP,
            )
        }
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(162, 174, 188)
            textSize = 21f
            typeface = Typeface.MONOSPACE
        }

        val srcRect = coverBitmap?.let { bmp ->
            val targetRatio = width.toFloat() / height.toFloat()
            val bmpRatio = bmp.width.toFloat() / bmp.height.toFloat()
            if (bmpRatio > targetRatio) {
                val newW = (bmp.height * targetRatio).toInt()
                val left = ((bmp.width - newW) / 2).coerceAtLeast(0)
                Rect(left, 0, left + newW, bmp.height)
            } else {
                val newH = (bmp.width / targetRatio).toInt()
                val top = ((bmp.height - newH) / 2).coerceAtLeast(0)
                Rect(0, top, bmp.width, top + newH)
            }
        }
        val dstRect = RectF(0f, 0f, width.toFloat(), height.toFloat())

        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = codec.createInputSurface()
            codec.start()
            val bufferInfo = MediaCodec.BufferInfo()

            fun drain(endOfStream: Boolean) {
                if (endOfStream) codec.signalEndOfInputStream()
                while (true) {
                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) break
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer.addTrack(codec.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && bufferInfo.size > 0 && muxerStarted &&
                                (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                            ) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            for (frameIdx in 0 until totalFrames) {
                val timeMs = (frameIdx * 1000L) / FPS
                val progress = (timeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val activeCue = cues.firstOrNull { timeMs in it.startMs..it.endMs }
                val amps = frameAmps[frameIdx]
                val avgEnergy = amps.average().toFloat()

                val canvas = inputSurface.lockCanvas(null)
                try {
                    if (coverBitmap != null && srcRect != null) {
                        canvas.drawBitmap(coverBitmap, srcRect, dstRect, null)
                        canvas.drawRect(dstRect, scrimPaint)
                    } else {
                        canvas.drawRect(dstRect, bgPaint)
                    }

                    val cx = width / 2f
                    canvas.drawCircle(cx - width * 0.24f, height * 0.30f, 200f + avgEnergy * 70f, glowCyan)
                    canvas.drawCircle(cx + width * 0.25f, height * 0.56f, 190f + avgEnergy * 60f, glowViolet)

                    // Header badge & title
                    val badgeY = if (isLandscape) 66f else 118f
                    val badgeLabel = config.watermarkText.trim().take(32).uppercase().ifBlank { "TTS+VOICE STUDIO PRO+AI" }
                    canvas.drawText(badgeLabel, cx, badgeY, speakerPaint)
                    val wrappedTitle = wrapText(title, titlePaint, width - 110f).take(2)
                    var ty = if (isLandscape) 118f else 184f
                    wrappedTitle.forEach { line ->
                        canvas.drawText(line, cx, ty, titlePaint)
                        ty += if (isLandscape) 46f else 52f
                    }
                    canvas.drawText(subtitleLabel, cx, ty + 4f, subPaint)

                    // Position key elements dynamically for 9:16 vs 16:9 and Bottom vs Center captions
                    val orbCy = when {
                        isLandscape && config.captionPosition == AudiogramCaptionPosition.CENTER -> 240f
                        isLandscape -> 290f
                        config.captionPosition == AudiogramCaptionPosition.CENTER -> 395f
                        else -> 445f
                    }
                    val baseR = (if (isLandscape) 72f else 108f) + avgEnergy * (if (isLandscape) 18f else 24f)
                    if (!isLandscape || config.captionPosition != AudiogramCaptionPosition.CENTER) {
                        canvas.drawCircle(cx, orbCy, baseR + 18f, innerRingPaint)
                        canvas.drawCircle(cx, orbCy, baseR, ringPaint)
                        val spokeCount = 28
                        for (i in 0 until spokeCount) {
                            val angle = (i.toFloat() / spokeCount) * 2.0 * PI
                            val amp = amps[i % amps.size]
                            val r0 = baseR - (if (isLandscape) 26f else 44f)
                            val r1 = r0 + (if (isLandscape) 12f else 18f) + amp * (if (isLandscape) 26f else 40f)
                            barPaint.color = when {
                                i % 3 == 0 -> Color.rgb(0, 245, 155)
                                i % 2 == 0 -> Color.rgb(0, 210, 255)
                                else -> Color.rgb(157, 78, 221)
                            }
                            barPaint.strokeWidth = 5f
                            barPaint.strokeCap = Paint.Cap.ROUND
                            canvas.drawLine(
                                cx + (cos(angle) * r0).toFloat(),
                                orbCy + (sin(angle) * r0).toFloat(),
                                cx + (cos(angle) * r1).toFloat(),
                                orbCy + (sin(angle) * r1).toFloat(),
                                barPaint,
                            )
                        }
                    }

                    val cardH = if (isLandscape) 152f else 200f
                    val cardTop = when {
                        config.captionPosition == AudiogramCaptionPosition.CENTER -> (height - cardH) / 2f + 16f
                        isLandscape -> height - 290f
                        else -> 736f
                    }
                    val cardRect = RectF(if (isLandscape) 96f else 52f, cardTop, width - (if (isLandscape) 96f else 52f), cardTop + cardH)

                    // Active speaker pill above caption card
                    val speakerText = activeCue?.speaker?.takeIf { it.isNotBlank() }?.uppercase() ?: "AUDIO"
                    val pillW = (speakerPaint.measureText(speakerText) + 54f).coerceIn(136f, 440f)
                    val pillTop = cardRect.top - 64f
                    val pillRect = RectF(cx - pillW / 2f, pillTop, cx + pillW / 2f, pillTop + 46f)
                    canvas.drawRoundRect(pillRect, 23f, 23f, pillPaint)
                    canvas.drawRoundRect(pillRect, 23f, 23f, pillBorder)
                    canvas.drawText(speakerText, cx, pillTop + 31f, speakerPaint)

                    // Burned-in caption card (Unicode / Bengali compatible)
                    canvas.drawRoundRect(cardRect, 24f, 24f, captionBgPaint)
                    val captionText = activeCue?.text?.trim().orEmpty()
                    if (captionText.isNotEmpty()) {
                        val lines = wrapText(captionText, captionPaint, cardRect.width() - 72f).take(3)
                        val lineH = if (isLandscape) 42f else 48f
                        val startY = cardRect.centerY() - ((lines.size - 1) * lineH) / 2f + 12f
                        lines.forEachIndexed { idx, ln ->
                            canvas.drawText(ln, cx, startY + idx * lineH, captionPaint)
                        }
                    } else {
                        canvas.drawText("♪  Listening…", cx, cardRect.centerY() + 10f, subPaint)
                    }

                    // Bottom visualizer strip: Live FFT Spectrum or Classic Wave Bars
                    val specBottom = height - (if (isLandscape) 92f else 156f)
                    val maxBarH = if (isLandscape) 70f else 108f
                    val leftPad = if (isLandscape) 104f else 68f
                    val usableW = width - leftPad * 2f
                    val step = usableW / amps.size
                    val barW = (step * (if (config.visualMode == AudiogramVisualMode.FFT_SPECTRUM) 0.66f else 0.56f)).coerceAtLeast(4f)

                    if (config.visualMode == AudiogramVisualMode.FFT_SPECTRUM) {
                        for (i in amps.indices) {
                            val x = leftPad + i * step + (step - barW) / 2f
                            val h = (amps[i] * maxBarH).coerceAtLeast(6f)
                            val frac = i.toFloat() / amps.size.coerceAtLeast(1)
                            barPaint.color = when {
                                frac < 0.34f -> Color.rgb(0, 210, 255)
                                frac < 0.70f -> Color.rgb(157, 78, 221)
                                else -> Color.rgb(0, 245, 155)
                            }
                            canvas.drawRoundRect(RectF(x, specBottom - h, x + barW, specBottom), 5f, 5f, barPaint)
                            // Peak cap
                            barPaint.color = Color.argb(230, 240, 246, 252)
                            canvas.drawRoundRect(RectF(x, specBottom - h - 7f, x + barW, specBottom - h - 3f), 2f, 2f, barPaint)
                        }
                    } else {
                        val centerY = specBottom - maxBarH * 0.45f
                        for (i in amps.indices) {
                            val x = leftPad + i * step + (step - barW) / 2f
                            val halfH = (amps[i] * maxBarH * 0.48f).coerceAtLeast(5f)
                            val played = (i.toFloat() / amps.size) <= progress
                            barPaint.color = when {
                                played && i % 2 == 0 -> Color.rgb(0, 210, 255)
                                played -> Color.rgb(0, 245, 155)
                                else -> Color.argb(95, 99, 110, 123)
                            }
                            canvas.drawRoundRect(RectF(x, centerY - halfH, x + barW, centerY + halfH), barW / 2f, barW / 2f, barPaint)
                        }
                    }

                    // Progress bar & elapsed time
                    val barY = height - (if (isLandscape) 66f else 118f)
                    canvas.drawRoundRect(RectF(trackPad, barY, width - trackPad, barY + 10f), 5f, 5f, trackBgPaint)
                    val fillRight = trackPad + (width - trackPad * 2f) * progress
                    if (fillRight > trackPad + 4f) {
                        canvas.drawRoundRect(RectF(trackPad, barY, fillRight, barY + 10f), 5f, 5f, trackFillPaint)
                    }
                    timePaint.textAlign = Paint.Align.LEFT
                    canvas.drawText(formatShortTime(timeMs), trackPad, barY + 38f, timePaint)
                    timePaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText(formatShortTime(durationMs), width - trackPad, barY + 38f, timePaint)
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

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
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

    private fun formatShortTime(ms: Long): String {
        val sec = (ms / 1000L).coerceAtLeast(0L)
        return "%02d:%02d".format(sec / 60L, sec % 60L)
    }

    private fun muxAudioAndVideo(videoFile: File, audioFile: File, outputFile: File) {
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

            fun copyTrack(extractor: MediaExtractor, outTrackIndex: Int) {
                while (true) {
                    val sampleSize = extractor.readSampleData(buf, 0)
                    if (sampleSize < 0) break
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                    val sampleFlags = extractor.sampleFlags
                    var bufferFlags = 0
                    if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        bufferFlags = bufferFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
                    }
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
                        (sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0
                    ) {
                        bufferFlags = bufferFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
                    }
                    info.flags = bufferFlags
                    muxer.writeSampleData(outTrackIndex, buf, info)
                    extractor.advance()
                }
            }

            copyTrack(vExtractor, outVTrack)
            copyTrack(aExtractor, outATrack)
        } finally {
            runCatching { vExtractor.release() }
            runCatching { aExtractor.release() }
            if (started) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }
}
