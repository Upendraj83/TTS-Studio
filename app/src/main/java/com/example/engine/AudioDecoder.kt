package com.example.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Decodes local WAV files or compressed audio URIs/files (MP3, M4A, OGG, AAC)
 * into mono 16-bit PCM [WavPcmData] for background music ducking in Project Studio.
 */
object AudioDecoder {

    suspend fun decodeFileToPcm(file: File): WavPcmData = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext WavPcmData(WavAudioProcessor.TARGET_SAMPLE_RATE, ShortArray(0))
        if (file.extension.equals("wav", ignoreCase = true)) {
            val wav = WavAudioProcessor.readWav(file)
            if (wav.samples.isNotEmpty()) return@withContext wav
        }
        decodeWithMediaCodec(
            configure = { extractor -> extractor.setDataSource(file.absolutePath) },
        )
    }

    suspend fun decodeUriToPcm(context: Context, uri: Uri): WavPcmData = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri).orEmpty()
        if (mime.contains("wav", ignoreCase = true)) {
            val tmp = File.createTempFile("bg_wav_", ".wav", context.cacheDir)
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                }
                val wav = WavAudioProcessor.readWav(tmp)
                if (wav.samples.isNotEmpty()) return@withContext wav
            } finally {
                runCatching { tmp.delete() }
            }
        }
        decodeWithMediaCodec(
            configure = { extractor -> extractor.setDataSource(context, uri, null) },
        )
    }

    private fun decodeWithMediaCodec(
        configure: (MediaExtractor) -> Unit,
    ): WavPcmData {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            configure(extractor)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) {
                return WavPcmData(WavAudioProcessor.TARGET_SAMPLE_RATE, ShortArray(0))
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return WavPcmData(WavAudioProcessor.TARGET_SAMPLE_RATE, ShortArray(0))
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                1
            }

            val decoder = MediaCodec.createDecoderByType(mime)
            codec = decoder
            decoder.configure(format, null, null, 0)
            decoder.start()

            val bufferInfo = MediaCodec.BufferInfo()
            val pcmOut = ByteArrayOutputStream()
            val maxBytes = sampleRate * channels * 2 * 180 // Cap at ~3 minutes mono/stereo
            var isInputEos = false
            var isOutputEos = false

            while (!isOutputEos && pcmOut.size() < maxBytes) {
                if (!isInputEos) {
                    val inIdx = decoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx) ?: continue
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            isInputEos = true
                        } else {
                            decoder.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = decoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                if (outIdx >= 0) {
                    val outBuf = decoder.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        val chunk = ByteArray(bufferInfo.size)
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        outBuf.get(chunk)
                        pcmOut.write(chunk)
                    }
                    decoder.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        isOutputEos = true
                    }
                }
            }

            val rawBytes = pcmOut.toByteArray()
            if (rawBytes.size < 2 * channels) {
                return WavPcmData(sampleRate, ShortArray(0))
            }
            val frameCount = rawBytes.size / (2 * channels)
            val bb = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN)
            val mono = ShortArray(frameCount) {
                var acc = 0
                for (ch in 0 until channels) {
                    acc += bb.short.toInt()
                }
                (acc / channels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            return WavPcmData(sampleRate, mono)
        } catch (_: Exception) {
            return WavPcmData(WavAudioProcessor.TARGET_SAMPLE_RATE, ShortArray(0))
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
