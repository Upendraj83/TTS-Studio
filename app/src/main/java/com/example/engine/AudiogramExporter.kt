package com.example.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Android MediaCodec + MediaMuxer MP4 audiogram video exporter.
 * Renders a 720x1280 (9:16) dark obsidian studio video with animated PCM-synced
 * waveform bars, active speaker pill, progress bar, and burned-in SRT/cue captions.
 */
object AudiogramExporter {

    private const val WIDTH = 720
    private const val HEIGHT = 1280
    private const val FPS = 15
    private const val VIDEO_BITRATE = 1_600_000
    private const val MAX_DURATION_MS = 300_000L // Safety cap: 5 minutes

    suspend fun exportAudiogramMp4(
        title: String,
        subtitleLabel: String,
        wavFile: File,
        cues: List<SubtitleCue>,
        outputFile: File,
        onProgress: (Float) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        require(wavFile.exists()) { "Master WAV file not found. Render the project first." }
        val pcm = WavAudioProcessor.readWav(wavFile)
        require(pcm.samples.isNotEmpty()) { "Master audio is empty." }

        val durationMs = ((pcm.samples.size * 1000L) / pcm.sampleRate.coerceAtLeast(8000))
            .coerceIn(500L, MAX_DURATION_MS)
        val totalFrames = ((durationMs * FPS) / 1000L).toInt().coerceAtLeast(15)

        val tempDir = outputFile.parentFile?.apply { mkdirs() } ?: wavFile.parentFile!!
        val tempAudio = File(tempDir, "tmp_audiogram_audio_${System.currentTimeMillis()}.m4a")
        val tempVideo = File(tempDir, "tmp_audiogram_video_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        try {
            onProgress(0.05f)
            AudioMastering.encodeWavToM4a(wavFile, tempAudio)
            onProgress(0.18f)

            // Precompute per-frame bar amplitudes from real PCM samples
            val frameAmps = precomputeFrameAmplitudes(pcm, totalFrames, barCount = 44)
            encodeVideoFrames(
                title = title.ifBlank { "TTS+Voice Studio Pro+AI" },
                subtitleLabel = subtitleLabel.ifBlank { "Master Mix" },
                durationMs = durationMs,
                totalFrames = totalFrames,
                frameAmps = frameAmps,
                cues = cues,
                outputFile = tempVideo,
                onFrameProgress = { frac -> onProgress(0.18f + frac * 0.72f) },
            )
            onProgress(0.92f)

            muxAudioAndVideo(tempVideo, tempAudio, outputFile)
            onProgress(1f)
            outputFile
        } finally {
            runCatching { tempAudio.delete() }
            runCatching { tempVideo.delete() }
        }
    }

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

    private fun encodeVideoFrames(
        title: String,
        subtitleLabel: String,
        durationMs: Long,
        totalFrames: Int,
        frameAmps: Array<FloatArray>,
        cues: List<SubtitleCue>,
        outputFile: File,
        onFrameProgress: (Float) -> Unit,
    ) {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, WIDTH, HEIGHT).apply {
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
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(
                    Color.rgb(11, 15, 23),
                    Color.rgb(20, 26, 41),
                    Color.rgb(15, 19, 34),
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        val glowCyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 0, 210, 255)
        }
        val glowViolet = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 157, 78, 221)
        }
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
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 0, 210, 255)
        }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(130, 0, 210, 255)
        }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(240, 246, 252)
            textSize = 44f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(139, 148, 158)
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val speakerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 210, 255)
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(240, 246, 252)
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val captionBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(155, 13, 18, 28)
        }
        val trackBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, 99, 110, 123)
        }
        val trackFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                80f, 0f, WIDTH - 80f, 0f,
                Color.rgb(0, 210, 255),
                Color.rgb(0, 245, 155),
                Shader.TileMode.CLAMP,
            )
        }
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(139, 148, 158)
            textSize = 22f
            typeface = Typeface.MONOSPACE
        }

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
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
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
                    drawAudiogramFrame(
                        canvas = canvas,
                        title = title,
                        subtitleLabel = subtitleLabel,
                        activeCue = activeCue,
                        amps = amps,
                        avgEnergy = avgEnergy,
                        progress = progress,
                        timeMs = timeMs,
                        durationMs = durationMs,
                        bgPaint = bgPaint,
                        glowCyan = glowCyan,
                        glowViolet = glowViolet,
                        ringPaint = ringPaint,
                        innerRingPaint = innerRingPaint,
                        pillPaint = pillPaint,
                        pillBorder = pillBorder,
                        barPaint = barPaint,
                        titlePaint = titlePaint,
                        subPaint = subPaint,
                        speakerPaint = speakerPaint,
                        captionPaint = captionPaint,
                        captionBgPaint = captionBgPaint,
                        trackBgPaint = trackBgPaint,
                        trackFillPaint = trackFillPaint,
                        timePaint = timePaint,
                    )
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

    @Suppress("LongParameterList")
    private fun drawAudiogramFrame(
        canvas: Canvas,
        title: String,
        subtitleLabel: String,
        activeCue: SubtitleCue?,
        amps: FloatArray,
        avgEnergy: Float,
        progress: Float,
        timeMs: Long,
        durationMs: Long,
        bgPaint: Paint,
        glowCyan: Paint,
        glowViolet: Paint,
        ringPaint: Paint,
        innerRingPaint: Paint,
        pillPaint: Paint,
        pillBorder: Paint,
        barPaint: Paint,
        titlePaint: Paint,
        subPaint: Paint,
        speakerPaint: Paint,
        captionPaint: Paint,
        captionBgPaint: Paint,
        trackBgPaint: Paint,
        trackFillPaint: Paint,
        timePaint: Paint,
    ) {
        val cx = WIDTH / 2f
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Subtle atmospheric glows pulsing with audio energy
        canvas.drawCircle(cx - 170f, 380f, 220f + avgEnergy * 70f, glowCyan)
        canvas.drawCircle(cx + 180f, 660f, 200f + avgEnergy * 60f, glowViolet)

        // Header badge & title
        canvas.drawText("TTS STUDIO", cx, 128f, speakerPaint)
        val wrappedTitle = wrapText(title, titlePaint, WIDTH - 96f).take(2)
        var ty = 196f
        wrappedTitle.forEach { line ->
            canvas.drawText(line, cx, ty, titlePaint)
            ty += 54f
        }
        canvas.drawText(subtitleLabel, cx, ty + 6f, subPaint)

        // Animated circular pulse emblem
        val orbCy = 460f
        val baseR = 112f + avgEnergy * 26f
        canvas.drawCircle(cx, orbCy, baseR + 22f, innerRingPaint)
        canvas.drawCircle(cx, orbCy, baseR, ringPaint)
        val spokeCount = 28
        for (i in 0 until spokeCount) {
            val angle = (i.toFloat() / spokeCount) * 2.0 * PI
            val amp = amps[i % amps.size]
            val r0 = baseR - 46f
            val r1 = r0 + 18f + amp * 42f
            barPaint.color = if (i % 3 == 0) Color.rgb(0, 245, 155)
            else if (i % 2 == 0) Color.rgb(0, 210, 255)
            else Color.rgb(157, 78, 221)
            barPaint.strokeWidth = 6f
            barPaint.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(
                cx + (cos(angle) * r0).toFloat(),
                orbCy + (sin(angle) * r0).toFloat(),
                cx + (cos(angle) * r1).toFloat(),
                orbCy + (sin(angle) * r1).toFloat(),
                barPaint,
            )
        }

        // Active speaker pill
        val speakerText = activeCue?.speaker?.takeIf { it.isNotBlank() }?.uppercase() ?: "AUDIO"
        val pillWidth = (speakerPaint.measureText(speakerText) + 56f).coerceIn(140f, 440f)
        val pillRect = RectF(cx - pillWidth / 2f, 646f, cx + pillWidth / 2f, 698f)
        canvas.drawRoundRect(pillRect, 26f, 26f, pillPaint)
        canvas.drawRoundRect(pillRect, 26f, 26f, pillBorder)
        canvas.drawText(speakerText, cx, 681f, speakerPaint)

        // Burned-in caption card
        val captionText = activeCue?.text?.trim().orEmpty()
        val cardRect = RectF(52f, 738f, WIDTH - 52f, 946f)
        canvas.drawRoundRect(cardRect, 24f, 24f, captionBgPaint)
        if (captionText.isNotEmpty()) {
            val lines = wrapText(captionText, captionPaint, WIDTH - 156f).take(3)
            val lineH = 48f
            val startY = cardRect.centerY() - ((lines.size - 1) * lineH) / 2f + 12f
            lines.forEachIndexed { idx, ln ->
                canvas.drawText(ln, cx, startY + idx * lineH, captionPaint)
            }
        } else {
            canvas.drawText("♪  Listening…", cx, cardRect.centerY() + 10f, subPaint)
        }

        // Linear PCM waveform bar strip
        val barTopCenter = 1046f
        val leftPad = 68f
        val usableW = WIDTH - leftPad * 2f
        val step = usableW / amps.size
        val barW = (step * 0.56f).coerceAtLeast(4f)
        for (i in amps.indices) {
            val x = leftPad + i * step + (step - barW) / 2f
            val halfH = (amps[i] * 56f).coerceAtLeast(5f)
            val played = (i.toFloat() / amps.size) <= progress
            barPaint.color = when {
                played && i % 2 == 0 -> Color.rgb(0, 210, 255)
                played -> Color.rgb(0, 245, 155)
                else -> Color.argb(95, 99, 110, 123)
            }
            val r = RectF(x, barTopCenter - halfH, x + barW, barTopCenter + halfH)
            canvas.drawRoundRect(r, barW / 2f, barW / 2f, barPaint)
        }

        // Progress bar & elapsed time
        val barY = 1152f
        val bgTrack = RectF(80f, barY, WIDTH - 80f, barY + 10f)
        canvas.drawRoundRect(bgTrack, 5f, 5f, trackBgPaint)
        val fillRight = 80f + (WIDTH - 160f) * progress
        if (fillRight > 84f) {
            canvas.drawRoundRect(RectF(80f, barY, fillRight, barY + 10f), 5f, 5f, trackFillPaint)
        }
        timePaint.textAlign = Paint.Align.LEFT
        canvas.drawText(formatShortTime(timeMs), 80f, 1196f, timePaint)
        timePaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(formatShortTime(durationMs), WIDTH - 80f, 1196f, timePaint)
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
                    if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0) {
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
