package com.example.engine

import java.io.File
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

/** Acoustic metrics for one side (Raw A or Processed B) of an A/B master comparison. */
data class AudioSideMetrics(
    val label: String,
    val durationMs: Long,
    val peakDbfs: Float,
    val rmsDbfs: Float,
    val crestFactorDb: Float,
    val sampleRate: Int,
)

/** Side-by-side comparison metrics comparing Dry/Raw (A) against Processed/Master (B). */
data class AbCompareReport(
    val rawA: AudioSideMetrics,
    val processedB: AudioSideMetrics,
) {
    val rmsDeltaDb: Float get() = processedB.rmsDbfs - rawA.rmsDbfs
    val peakDeltaDb: Float get() = processedB.peakDbfs - rawA.peakDbfs
    val crestDeltaDb: Float get() = processedB.crestFactorDb - rawA.crestFactorDb
    val durationDeltaMs: Long get() = processedB.durationMs - rawA.durationMs
}

/**
 * Pure-Kotlin A/B comparator computing matched RMS, peak, crest factor,
 * and duration deltas between the saved dry/raw snapshot and the active master WAV.
 */
object AbCompareEngine {

    fun measure(file: File, label: String): AudioSideMetrics? {
        if (!file.exists() || file.length() <= 44L) return null
        val pcm = WavAudioProcessor.readWav(file)
        if (pcm.samples.isEmpty()) return null
        return measurePcm(pcm, label)
    }

    fun measurePcm(pcm: WavPcmData, label: String): AudioSideMetrics {
        val samples = pcm.samples
        if (samples.isEmpty()) {
            return AudioSideMetrics(label, 0L, -96f, -96f, 0f, pcm.sampleRate)
        }
        var peakAbs = 0f
        var sumSq = 0.0
        for (s in samples) {
            val v = s / 32768f
            val a = abs(v)
            if (a > peakAbs) peakAbs = a
            sumSq += (v * v).toDouble()
        }
        val rms = sqrt(sumSq / samples.size).toFloat()
        val peakDb = if (peakAbs > 1e-5f) 20f * log10(peakAbs) else -96f
        val rmsDb = if (rms > 1e-5f) 20f * log10(rms) else -96f
        val crest = (peakDb - rmsDb).coerceAtLeast(0f)
        return AudioSideMetrics(
            label = label,
            durationMs = pcm.durationMs,
            peakDbfs = peakDb,
            rmsDbfs = rmsDb,
            crestFactorDb = crest,
            sampleRate = pcm.sampleRate,
        )
    }

    fun compare(rawFile: File, processedFile: File): AbCompareReport? {
        val raw = measure(rawFile, "A · Raw") ?: return null
        val processed = measure(processedFile, "B · Master") ?: return null
        return AbCompareReport(rawA = raw, processedB = processed)
    }

    /** Create or overwrite a temporary raw snapshot before a destructive DSP pass. */
    fun saveRawSnapshot(sourceWav: File, cacheDir: File, key: String): File? {
        if (!sourceWav.exists() || sourceWav.length() <= 44L) return null
        return runCatching {
            val dir = File(cacheDir, "ab_snapshots").apply { mkdirs() }
            val dest = File(dir, "${key}_raw.wav")
            sourceWav.copyTo(dest, overwrite = true)
            dest
        }.getOrNull()
    }
}
