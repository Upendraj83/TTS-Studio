package com.example.engine

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/** Studio voice FX & EQ mastering presets applied directly to real 16-bit PCM WAV buffers. */
enum class MasteringPreset(val label: String, val shortHint: String) {
    CLEAN("Clean", "Unprocessed raw TTS"),
    PODCAST("Podcast", "Warm low-end & presence boost"),
    AUDIOBOOK("Audiobook", "Crisp rumble cut & gentle compression"),
    RADIO("Radio", "Vintage band-pass warmth"),
    ROOM("Studio Room", "Subtle damped room reflection"),
}

/** RMS loudness normalization targets for publishing platforms. */
enum class LoudnessTarget(val label: String, val targetDbfs: Double?) {
    NONE("Original", null),
    YOUTUBE("-14 dB", -14.0),
    PODCAST("-16 dB", -16.0),
    VOICEOVER("-18 dB", -18.0),
}

/**
 * Pure Kotlin DSP mastering chain (biquad EQ, soft-knee saturation/compression,
 * subtle studio room delay, RMS loudness normalization) plus real AAC/M4A encoder.
 */
object AudioMastering {

    suspend fun applyMasteringToFile(
        wavFile: File,
        preset: MasteringPreset,
        target: LoudnessTarget,
        clipCount: Int = 1,
    ): Pair<WavPcmData, AudioMixStats> = withContext(Dispatchers.IO) {
        val raw = WavAudioProcessor.readWav(wavFile)
        val (processed, stats) = applyMastering(raw, preset, target, clipCount)
        WavAudioProcessor.writeWav(wavFile, processed)
        processed to stats
    }

    fun applyMastering(
        pcm: WavPcmData,
        preset: MasteringPreset,
        target: LoudnessTarget,
        clipCount: Int = 1,
    ): Pair<WavPcmData, AudioMixStats> {
        if (pcm.samples.isEmpty()) {
            return pcm to WavAudioProcessor.computeStats(pcm, clipCount)
        }
        if (preset == MasteringPreset.CLEAN && target == LoudnessTarget.NONE) {
            return pcm to WavAudioProcessor.computeStats(pcm, clipCount)
        }

        val sr = pcm.sampleRate.toDouble().coerceAtLeast(8000.0)
        val buf = DoubleArray(pcm.samples.size) { pcm.samples[it].toDouble() / 32768.0 }

        when (preset) {
            MasteringPreset.CLEAN -> Unit
            MasteringPreset.PODCAST -> {
                // High-pass rumble cut, warm low shelf, gentle clarity peak, soft broadcast compression
                applyBiquad(buf, Biquad.highPass(sr, 75.0, 0.707))
                applyBiquad(buf, Biquad.lowShelf(sr, 180.0, 3.0))
                applyBiquad(buf, Biquad.peaking(sr, 3200.0, 1.1, 2.5))
                applySoftCompressor(buf, threshold = 0.28, ratio = 2.6, makeupGain = 1.25)
            }
            MasteringPreset.AUDIOBOOK -> {
                // Clean narration: tighten mud, add subtle air, smooth dynamics
                applyBiquad(buf, Biquad.highPass(sr, 95.0, 0.707))
                applyBiquad(buf, Biquad.peaking(sr, 280.0, 1.4, -1.8))
                applyBiquad(buf, Biquad.highShelf(sr, 5200.0, 2.2))
                applySoftCompressor(buf, threshold = 0.32, ratio = 2.0, makeupGain = 1.15)
            }
            MasteringPreset.RADIO -> {
                // Warm vintage broadcast band-pass + subtle analog saturation
                applyBiquad(buf, Biquad.highPass(sr, 300.0, 0.85))
                applyBiquad(buf, Biquad.lowPass(sr, 3600.0, 0.85))
                applyBiquad(buf, Biquad.peaking(sr, 1400.0, 1.0, 3.2))
                for (i in buf.indices) {
                    buf[i] = tanh(buf[i] * 1.9) * 0.85
                }
            }
            MasteringPreset.ROOM -> {
                // Subtle early reflection studio room ambience
                applyBiquad(buf, Biquad.highPass(sr, 80.0, 0.707))
                val delay1 = (sr * 0.022).roundToInt().coerceAtLeast(1)
                val delay2 = (sr * 0.047).roundToInt().coerceAtLeast(1)
                val delay3 = (sr * 0.089).roundToInt().coerceAtLeast(1)
                val wet = DoubleArray(buf.size)
                for (i in buf.indices) {
                    var refl = 0.0
                    if (i >= delay1) refl += buf[i - delay1] * 0.22
                    if (i >= delay2) refl += buf[i - delay2] * 0.14
                    if (i >= delay3) refl += buf[i - delay3] * 0.08
                    wet[i] = refl
                }
                applyBiquad(wet, Biquad.lowPass(sr, 4200.0, 0.7))
                for (i in buf.indices) {
                    buf[i] = buf[i] * 0.92 + wet[i] * 0.55
                }
            }
        }

        // Optional RMS-weighted loudness normalization
        target.targetDbfs?.let { desiredDbfs ->
            var sumSq = 0.0
            for (v in buf) sumSq += v * v
            val currentRms = sqrt(sumSq / buf.size)
            if (currentRms > 1e-5) {
                val targetRms = 10.0.pow(desiredDbfs / 20.0)
                val gain = (targetRms / currentRms).coerceIn(0.25, 4.5)
                for (i in buf.indices) {
                    buf[i] *= gain
                }
            }
        }

        // Transparent peak ceiling limiter at -0.8 dBFS (0.912)
        var maxAbs = 0.0
        for (v in buf) {
            val a = abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val ceiling = 0.912
        val limiter = if (maxAbs > ceiling) ceiling / maxAbs else 1.0

        val outSamples = ShortArray(buf.size) { idx ->
            val v = (buf[idx] * limiter).coerceIn(-1.0, 1.0)
            (v * 32767.0).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        val finalPcm = WavPcmData(pcm.sampleRate, outSamples)
        return finalPcm to WavAudioProcessor.computeStats(finalPcm, clipCount)
    }

    /** Encode a mono 16-bit PCM WAV file into a compact AAC-LC (.m4a) file using MediaCodec + MediaMuxer. */
    suspend fun encodeWavToM4a(wavFile: File, outputFile: File): File = withContext(Dispatchers.IO) {
        val pcm = WavAudioProcessor.readWav(wavFile)
        require(pcm.samples.isNotEmpty()) { "Audio file is empty or unreadable." }

        val sampleRate = pcm.sampleRate.coerceIn(8000, 48000)
        val channelCount = 1
        val mime = MediaFormat.MIMETYPE_AUDIO_AAC
        val format = MediaFormat.createAudioFormat(mime, sampleRate, channelCount).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
        }

        if (outputFile.exists()) outputFile.delete()
        val codec = MediaCodec.createEncoderByType(mime)
        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false

        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var sampleOffset = 0
            val totalSamples = pcm.samples.size
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx) ?: continue
                        inBuf.clear()
                        val remaining = totalSamples - sampleOffset
                        if (remaining <= 0) {
                            val ptsUs = (sampleOffset * 1_000_000L) / sampleRate
                            codec.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val maxSamples = (inBuf.capacity() / 2).coerceAtMost(remaining)
                            val chunkBytes = ByteArray(maxSamples * 2)
                            val bb = ByteBuffer.wrap(chunkBytes).order(ByteOrder.LITTLE_ENDIAN)
                            for (i in 0 until maxSamples) {
                                bb.putShort(pcm.samples[sampleOffset + i])
                            }
                            inBuf.put(chunkBytes)
                            val ptsUs = (sampleOffset * 1_000_000L) / sampleRate
                            codec.queueInputBuffer(inIdx, 0, chunkBytes.size, ptsUs, 0)
                            sampleOffset += maxSamples
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (muxerStarted) throw IllegalStateException("Encoder format changed twice.")
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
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
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }
            outputFile
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun applySoftCompressor(
        buf: DoubleArray,
        threshold: Double,
        ratio: Double,
        makeupGain: Double,
    ) {
        val slope = 1.0 - (1.0 / ratio)
        for (i in buf.indices) {
            val x = buf[i]
            val a = abs(x)
            val compressed = if (a > threshold) {
                val excess = a - threshold
                val outMag = threshold + excess * (1.0 - slope)
                if (x >= 0.0) outMag else -outMag
            } else {
                x
            }
            buf[i] = compressed * makeupGain
        }
    }

    private fun applyBiquad(buf: DoubleArray, c: Biquad) {
        var x1 = 0.0
        var x2 = 0.0
        var y1 = 0.0
        var y2 = 0.0
        for (i in buf.indices) {
            val x0 = buf[i]
            val y0 = c.b0 * x0 + c.b1 * x1 + c.b2 * x2 - c.a1 * y1 - c.a2 * y2
            x2 = x1
            x1 = x0
            y2 = y1
            y1 = y0
            buf[i] = y0
        }
    }

    private class Biquad(
        val b0: Double,
        val b1: Double,
        val b2: Double,
        val a1: Double,
        val a2: Double,
    ) {
        companion object {
            fun highPass(sr: Double, freq: Double, q: Double): Biquad {
                val w0 = 2.0 * PI * (freq.coerceIn(20.0, sr * 0.45)) / sr
                val alpha = sin(w0) / (2.0 * q)
                val cw = cos(w0)
                val a0 = 1.0 + alpha
                return Biquad(
                    b0 = ((1.0 + cw) / 2.0) / a0,
                    b1 = (-(1.0 + cw)) / a0,
                    b2 = ((1.0 + cw) / 2.0) / a0,
                    a1 = (-2.0 * cw) / a0,
                    a2 = (1.0 - alpha) / a0,
                )
            }

            fun lowPass(sr: Double, freq: Double, q: Double): Biquad {
                val w0 = 2.0 * PI * (freq.coerceIn(40.0, sr * 0.45)) / sr
                val alpha = sin(w0) / (2.0 * q)
                val cw = cos(w0)
                val a0 = 1.0 + alpha
                return Biquad(
                    b0 = ((1.0 - cw) / 2.0) / a0,
                    b1 = (1.0 - cw) / a0,
                    b2 = ((1.0 - cw) / 2.0) / a0,
                    a1 = (-2.0 * cw) / a0,
                    a2 = (1.0 - alpha) / a0,
                )
            }

            fun peaking(sr: Double, freq: Double, q: Double, gainDb: Double): Biquad {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * (freq.coerceIn(40.0, sr * 0.45)) / sr
                val alpha = sin(w0) / (2.0 * q)
                val cw = cos(w0)
                val a0 = 1.0 + alpha / a
                return Biquad(
                    b0 = (1.0 + alpha * a) / a0,
                    b1 = (-2.0 * cw) / a0,
                    b2 = (1.0 - alpha * a) / a0,
                    a1 = (-2.0 * cw) / a0,
                    a2 = (1.0 - alpha / a) / a0,
                )
            }

            fun lowShelf(sr: Double, freq: Double, gainDb: Double): Biquad {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * (freq.coerceIn(30.0, sr * 0.4)) / sr
                val cw = cos(w0)
                val alpha = sin(w0) / 2.0 * sqrt(2.0)
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                val a0 = (a + 1.0) + (a - 1.0) * cw + twoSqrtAAlpha
                return Biquad(
                    b0 = (a * ((a + 1.0) - (a - 1.0) * cw + twoSqrtAAlpha)) / a0,
                    b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cw)) / a0,
                    b2 = (a * ((a + 1.0) - (a - 1.0) * cw - twoSqrtAAlpha)) / a0,
                    a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cw)) / a0,
                    a2 = ((a + 1.0) + (a - 1.0) * cw - twoSqrtAAlpha) / a0,
                )
            }

            fun highShelf(sr: Double, freq: Double, gainDb: Double): Biquad {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * (freq.coerceIn(100.0, sr * 0.45)) / sr
                val cw = cos(w0)
                val alpha = sin(w0) / 2.0 * sqrt(2.0)
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                val a0 = (a + 1.0) - (a - 1.0) * cw + twoSqrtAAlpha
                return Biquad(
                    b0 = (a * ((a + 1.0) + (a - 1.0) * cw + twoSqrtAAlpha)) / a0,
                    b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cw)) / a0,
                    b2 = (a * ((a + 1.0) + (a - 1.0) * cw - twoSqrtAAlpha)) / a0,
                    a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cw)) / a0,
                    a2 = ((a + 1.0) - (a - 1.0) * cw - twoSqrtAAlpha) / a0,
                )
            }
        }
    }
}
