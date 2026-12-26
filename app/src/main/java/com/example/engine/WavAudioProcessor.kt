package com.example.engine

import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Parsed mono 16-bit PCM WAV payload. */
data class WavPcmData(
    val sampleRate: Int,
    val samples: ShortArray,
) {
    val durationMs: Long
        get() = if (sampleRate > 0) (samples.size * 1000L) / sampleRate else 0L
}

/** A clip positioned for master timeline mixing. */
data class MixClip(
    val speaker: String,
    val pcm: WavPcmData,
    val gainDb: Float = 0f,
    val pauseAfterMs: Int = 350,
    val cues: List<SubtitleCue> = emptyList(),
)

/**
 * Pure Kotlin 16-bit PCM WAV reader, writer, resampler, gain/limiter mixer,
 * peak/RMS dBFS meter, and waveform amplitude extractor.
 */
object WavAudioProcessor {

    const val TARGET_SAMPLE_RATE = 24_000

    fun readWav(file: File): WavPcmData {
        val bytes = file.readBytes()
        if (bytes.size < 44) return WavPcmData(TARGET_SAMPLE_RATE, ShortArray(0))

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") {
            return WavPcmData(TARGET_SAMPLE_RATE, ShortArray(0))
        }

        var sampleRate = TARGET_SAMPLE_RATE
        var channels = 1
        var bitsPerSample = 16
        var audioFormat = 1
        var dataOffset = -1
        var dataSize = 0

        var offset = 12
        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = buf.getInt(offset + 4)
            val chunkDataStart = offset + 8
            if (chunkId == "fmt " && chunkDataStart + 16 <= bytes.size) {
                audioFormat = buf.getShort(chunkDataStart).toInt() and 0xFFFF
                channels = (buf.getShort(chunkDataStart + 2).toInt() and 0xFFFF).coerceAtLeast(1)
                sampleRate = buf.getInt(chunkDataStart + 4).coerceAtLeast(8000)
                bitsPerSample = (buf.getShort(chunkDataStart + 14).toInt() and 0xFFFF).coerceAtLeast(8)
            } else if (chunkId == "data") {
                dataOffset = chunkDataStart
                dataSize = chunkSize.coerceIn(0, (bytes.size - chunkDataStart).coerceAtLeast(0))
                break
            }
            val padded = if (chunkSize % 2 == 1) chunkSize + 1 else chunkSize
            if (padded < 0) break
            offset = chunkDataStart + padded
        }

        if (dataOffset < 0 || dataSize <= 0) {
            return WavPcmData(sampleRate, ShortArray(0))
        }

        val samples = when {
            audioFormat == 1 && bitsPerSample == 16 -> {
                val frameCount = dataSize / (2 * channels)
                ShortArray(frameCount) { i ->
                    var acc = 0
                    val framePos = dataOffset + i * 2 * channels
                    for (ch in 0 until channels) {
                        acc += buf.getShort(framePos + ch * 2).toInt()
                    }
                    (acc / channels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            audioFormat == 1 && bitsPerSample == 8 -> {
                val frameCount = dataSize / channels
                ShortArray(frameCount) { i ->
                    var acc = 0
                    val framePos = dataOffset + i * channels
                    for (ch in 0 until channels) {
                        val u = bytes[framePos + ch].toInt() and 0xFF
                        acc += (u - 128) * 256
                    }
                    (acc / channels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            else -> ShortArray(0)
        }

        return WavPcmData(sampleRate = sampleRate, samples = samples)
    }

    fun writeWav(file: File, pcm: WavPcmData) {
        file.parentFile?.mkdirs()
        val dataSize = pcm.samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // Mono
            putInt(pcm.sampleRate)
            putInt(pcm.sampleRate * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcmBuffer = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in pcm.samples) pcmBuffer.putShort(s)

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBuffer.array())
        }
    }

    /** Resample mono PCM using linear interpolation so multi-voice tracks align cleanly. */
    fun resample(pcm: WavPcmData, targetRate: Int): WavPcmData {
        if (pcm.sampleRate == targetRate || pcm.samples.isEmpty()) {
            return if (pcm.sampleRate == targetRate) pcm else WavPcmData(targetRate, pcm.samples)
        }
        val ratio = pcm.sampleRate.toDouble() / targetRate.toDouble()
        val outLen = max(1, (pcm.samples.size / ratio).roundToInt())
        val out = ShortArray(outLen)
        val lastIdx = pcm.samples.lastIndex
        for (i in 0 until outLen) {
            val srcPos = i * ratio
            val i0 = srcPos.toInt().coerceIn(0, lastIdx)
            val i1 = min(i0 + 1, lastIdx)
            val frac = srcPos - i0
            val v = pcm.samples[i0] * (1.0 - frac) + pcm.samples[i1] * frac
            out[i] = v.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return WavPcmData(targetRate, out)
    }

    /** Apply percent volume adjustment (-50% to +50%) with soft clipping protection. */
    fun applyVolumePercent(pcm: WavPcmData, volumePercent: Int): WavPcmData {
        if (volumePercent == 0 || pcm.samples.isEmpty()) return pcm
        val gain = (1.0 + volumePercent / 100.0).coerceIn(0.1, 2.0)
        val scaled = DoubleArray(pcm.samples.size) { pcm.samples[it] * gain }
        val maxAbs = scaled.maxOfOrNull { abs(it) } ?: 0.0
        val envelope = if (maxAbs > 30_000.0) 30_000.0 / maxAbs else 1.0
        val out = ShortArray(scaled.size) {
            (scaled[it] * envelope).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return WavPcmData(pcm.sampleRate, out)
    }

    /**
     * Mix sequential dialogue/project clips with per-speaker gain (dB),
     * configurable pauses, and studio soft limiting (ported from studio_project.mix).
     */
    fun mixClips(
        clips: List<MixClip>,
        outputFile: File,
        targetSampleRate: Int = TARGET_SAMPLE_RATE,
    ): Pair<WavPcmData, Pair<List<SubtitleCue>, AudioMixStats>> {
        if (clips.isEmpty()) {
            val empty = WavPcmData(targetSampleRate, ShortArray(0))
            writeWav(outputFile, empty)
            return empty to (emptyList<SubtitleCue>() to AudioMixStats(0.0, targetSampleRate, null, null, 0))
        }

        val normalized = clips.map { clip ->
            val resampled = resample(clip.pcm, targetSampleRate)
            val linearGain = 10.0.pow((clip.gainDb.coerceIn(-36f, 36f)) / 20.0)
            Triple(clip, resampled, linearGain)
        }

        val totalSamples = normalized.sumOfIndexed { idx, triple ->
            val pauseSamples = if (idx < normalized.lastIndex) {
                (triple.first.pauseAfterMs.coerceAtLeast(0) * targetSampleRate) / 1000
            } else {
                0
            }
            triple.second.samples.size + pauseSamples
        }

        val master = DoubleArray(totalSamples.coerceAtLeast(1))
        val mergedCues = mutableListOf<SubtitleCue>()
        var cursor = 0

        normalized.forEachIndexed { idx, (clip, pcm, gain) ->
            val clipStartMs = (cursor * 1000L) / targetSampleRate
            for (i in pcm.samples.indices) {
                master[cursor + i] += pcm.samples[i] * gain
            }
            if (clip.cues.isNotEmpty()) {
                clip.cues.forEach { cue ->
                    mergedCues += cue.copy(
                        startMs = clipStartMs + cue.startMs,
                        endMs = clipStartMs + cue.endMs,
                        speaker = cue.speaker ?: clip.speaker,
                    )
                }
            }
            cursor += pcm.samples.size
            if (idx < normalized.lastIndex) {
                cursor += (clip.pauseAfterMs.coerceAtLeast(0) * targetSampleRate) / 1000
            }
        }

        // Peak envelope limiting at 30000 / 32768 (~-0.76 dBFS)
        var maxMag = 0.0
        for (v in master) {
            val m = abs(v)
            if (m > maxMag) maxMag = m
        }
        val limiter = if (maxMag > 30_000.0) 30_000.0 / maxMag else 1.0

        val outSamples = ShortArray(master.size)
        var peak = 0.0
        var sumSq = 0.0
        for (i in master.indices) {
            val limited = master[i] * limiter
            val s = limited.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            outSamples[i] = s
            val a = abs(s.toDouble())
            if (a > peak) peak = a
            sumSq += s.toDouble() * s.toDouble()
        }

        val finalPcm = WavPcmData(targetSampleRate, outSamples)
        writeWav(outputFile, finalPcm)

        val rms = if (outSamples.isNotEmpty()) sqrt(sumSq / outSamples.size) else 0.0
        val stats = AudioMixStats(
            durationSec = outSamples.size.toDouble() / targetSampleRate,
            sampleRate = targetSampleRate,
            peakDbfs = toDbfs(peak),
            rmsDbfs = toDbfs(rms),
            clipCount = clips.size,
        )
        return finalPcm to (mergedCues to stats)
    }

    /**
     * Blend background music underneath a voice master track with smooth sidechain
     * auto-ducking (lowers music during active speech, swells gently during pauses).
     */
    fun mixBackgroundMusicWithDucking(
        voicePcm: WavPcmData,
        musicPcm: WavPcmData,
        outputFile: File,
        musicGainDb: Float = -10f,
        duckDepthDb: Float = -12f,
        clipCount: Int = 1,
    ): Pair<WavPcmData, AudioMixStats> {
        if (voicePcm.samples.isEmpty() || musicPcm.samples.isEmpty()) {
            writeWav(outputFile, voicePcm)
            return voicePcm to computeStats(voicePcm, clipCount)
        }

        val sampleRate = voicePcm.sampleRate
        val musicAligned = resample(musicPcm, sampleRate)
        if (musicAligned.samples.isEmpty()) {
            writeWav(outputFile, voicePcm)
            return voicePcm to computeStats(voicePcm, clipCount)
        }

        val baseGain = 10.0.pow((musicGainDb.coerceIn(-36f, 6f)) / 20.0)
        val duckFactor = 10.0.pow((duckDepthDb.coerceIn(-30f, 0f)) / 20.0)

        // Envelope follower coefficients for speech detection (fast attack ~25ms, smooth release ~320ms)
        val attackCoeff = kotlin.math.exp(-1.0 / (0.025 * sampleRate))
        val releaseCoeff = kotlin.math.exp(-1.0 / (0.320 * sampleRate))
        val voiceThreshold = 900.0 // ~-31 dBFS speech activity threshold
        val fadeOutSamples = min(voicePcm.samples.size / 4, (sampleRate * 1.2).roundToInt()).coerceAtLeast(1)

        var voiceEnv = 0.0
        var duckSmooth = 1.0
        val mixed = DoubleArray(voicePcm.samples.size)
        val musicLen = musicAligned.samples.size
        val totalLen = voicePcm.samples.size

        for (i in 0 until totalLen) {
            val v = voicePcm.samples[i].toDouble()
            val vAbs = abs(v)
            voiceEnv = if (vAbs > voiceEnv) {
                attackCoeff * voiceEnv + (1.0 - attackCoeff) * vAbs
            } else {
                releaseCoeff * voiceEnv + (1.0 - releaseCoeff) * vAbs
            }
            val speechRatio = ((voiceEnv - voiceThreshold * 0.4) / (voiceThreshold * 1.4)).coerceIn(0.0, 1.0)
            val targetDuck = 1.0 - speechRatio * (1.0 - duckFactor)
            duckSmooth = if (targetDuck < duckSmooth) {
                attackCoeff * duckSmooth + (1.0 - attackCoeff) * targetDuck
            } else {
                releaseCoeff * duckSmooth + (1.0 - releaseCoeff) * targetDuck
            }

            // Tail fade-out so looped/trimmed music resolves cleanly
            val remaining = totalLen - 1 - i
            val tailFade = if (remaining < fadeOutSamples) remaining.toDouble() / fadeOutSamples else 1.0

            val m = musicAligned.samples[i % musicLen].toDouble()
            mixed[i] = v + m * baseGain * duckSmooth * tailFade
        }

        var maxMag = 0.0
        for (valSample in mixed) {
            val a = abs(valSample)
            if (a > maxMag) maxMag = a
        }
        val limiter = if (maxMag > 30_000.0) 30_000.0 / maxMag else 1.0

        val outSamples = ShortArray(totalLen)
        var peak = 0.0
        var sumSq = 0.0
        for (i in 0 until totalLen) {
            val s = (mixed[i] * limiter).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            outSamples[i] = s
            val a = abs(s.toDouble())
            if (a > peak) peak = a
            sumSq += s.toDouble() * s.toDouble()
        }

        val finalPcm = WavPcmData(sampleRate, outSamples)
        writeWav(outputFile, finalPcm)

        val rms = sqrt(sumSq / outSamples.size)
        val stats = AudioMixStats(
            durationSec = outSamples.size.toDouble() / sampleRate,
            sampleRate = sampleRate,
            peakDbfs = toDbfs(peak),
            rmsDbfs = toDbfs(rms),
            clipCount = clipCount,
        )
        return finalPcm to stats
    }

    /** Compute peak & RMS dBFS stats for a single WAV file. */
    fun computeStats(pcm: WavPcmData, clipCount: Int = 1): AudioMixStats {
        if (pcm.samples.isEmpty()) {
            return AudioMixStats(0.0, pcm.sampleRate, null, null, clipCount)
        }
        var peak = 0.0
        var sumSq = 0.0
        for (s in pcm.samples) {
            val a = abs(s.toDouble())
            if (a > peak) peak = a
            sumSq += s.toDouble() * s.toDouble()
        }
        val rms = sqrt(sumSq / pcm.samples.size)
        return AudioMixStats(
            durationSec = pcm.samples.size.toDouble() / pcm.sampleRate,
            sampleRate = pcm.sampleRate,
            peakDbfs = toDbfs(peak),
            rmsDbfs = toDbfs(rms),
            clipCount = clipCount,
        )
    }

    /** Downsample real WAV PCM amplitudes into normalized bars [0.06f..1.0f] for Canvas waveform UI. */
    fun extractWaveformPeaks(pcm: WavPcmData, barCount: Int = 64): List<Float> {
        if (pcm.samples.isEmpty() || barCount <= 0) return List(barCount.coerceAtLeast(1)) { 0.08f }
        val bucketSize = max(1, pcm.samples.size / barCount)
        val raw = FloatArray(barCount)
        var maxPeak = 1f
        for (i in 0 until barCount) {
            val start = i * bucketSize
            if (start >= pcm.samples.size) break
            val end = min(start + bucketSize, pcm.samples.size)
            var peak = 0f
            for (j in start until end) {
                val a = abs(pcm.samples[j].toFloat())
                if (a > peak) peak = a
            }
            raw[i] = peak
            if (peak > maxPeak) maxPeak = peak
        }
        return raw.map { (it / maxPeak).coerceIn(0.06f, 1.0f) }
    }

    private fun toDbfs(amplitude: Double): Double? {
        if (amplitude <= 0.0) return null
        return ((20.0 * log10(amplitude / 32_768.0)) * 10.0).roundToInt() / 10.0
    }

    private inline fun <T> List<T>.sumOfIndexed(selector: (Int, T) -> Int): Int {
        var total = 0
        for (i in indices) total += selector(i, this[i])
        return total
    }
}
