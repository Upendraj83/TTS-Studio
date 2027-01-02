package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Instantaneous real-audio frequency spectrum, waveform, and broadcast meter telemetry. */
data class AudioTelemetryFrame(
    val spectrumBands: FloatArray,
    val waveform: FloatArray,
    val rmsDb: Float,
    val peakDb: Float,
    val rmsNormalized: Float,
    val peakNormalized: Float,
    val isClipping: Boolean,
    val dominantHz: Int,
) {
    companion object {
        const val BAND_COUNT = 28
        const val WAVE_POINTS = 64
        const val MIN_DB = -54f

        val SILENT = AudioTelemetryFrame(
            spectrumBands = FloatArray(BAND_COUNT),
            waveform = FloatArray(WAVE_POINTS),
            rmsDb = MIN_DB,
            peakDb = MIN_DB,
            rmsNormalized = 0f,
            peakNormalized = 0f,
            isClipping = false,
            dominantHz = 0,
        )
    }
}

/**
 * Pure-Kotlin, zero-permission real-time audio analyzer for local WAV playback:
 *  - Caches decoded PCM buffers (LRU cap of 4 files) keyed by path + lastModified
 *  - Computes 512-point Hann-windowed radix-2 Cooley-Tukey FFT at the exact playback position
 *  - Outputs 28 logarithmically spaced frequency bands (65 Hz .. 10 kHz)
 *  - Outputs 64-point live oscilloscope waveform centered on the active audio frame
 *  - Outputs authentic 40 ms RMS (VU) and sample peak levels in dBFS
 */
object RealTimeAudioAnalyzer {

    private const val FFT_SIZE = 512
    private const val MAX_CACHE_ENTRIES = 4
    private const val MIN_FREQ_HZ = 65.0
    private const val MAX_FREQ_HZ = 10_000.0
    private const val DB_FLOOR = -54.0
    private const val DB_CEIL = -2.0

    private val hannWindow = DoubleArray(FFT_SIZE) { i ->
        0.5 * (1.0 - cos((2.0 * PI * i) / (FFT_SIZE - 1)))
    }

    private val cacheLock = Any()
    private val pcmCache = object : LinkedHashMap<String, WavPcmData>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, WavPcmData>?): Boolean =
            size > MAX_CACHE_ENTRIES
    }

    /** Load and cache WAV PCM off the main thread for zero-jank 60 fps frame queries. */
    suspend fun loadAudio(path: String?): WavPcmData? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val file = File(path)
        if (!file.exists() || file.length() < 44L) return@withContext null
        val key = "${file.absolutePath}|${file.lastModified()}|${file.length()}"
        synchronized(cacheLock) {
            pcmCache[key]?.let { return@withContext it }
        }
        val decoded = runCatching { WavAudioProcessor.readWav(file) }.getOrNull()
            ?.takeIf { it.samples.isNotEmpty() }
            ?: return@withContext null
        synchronized(cacheLock) {
            pcmCache[key] = decoded
        }
        decoded
    }

    /** Analyze a live microphone PCM chunk directly into FFT spectrum bands, oscilloscope, and VU/peak levels. */
    fun analyzeLiveSamples(
        samples: ShortArray,
        sampleRate: Int,
        bandOut: FloatArray = FloatArray(AudioTelemetryFrame.BAND_COUNT),
        waveOut: FloatArray = FloatArray(AudioTelemetryFrame.WAVE_POINTS),
    ): AudioTelemetryFrame {
        if (samples.isEmpty()) return AudioTelemetryFrame.SILENT
        val pcm = WavPcmData(sampleRate.coerceAtLeast(8000), samples)
        val centerIdx = samples.size / 2
        val posMs = (centerIdx.toLong() * 1000L) / pcm.sampleRate.toLong()
        return analyzeFrame(pcm, posMs, bandOut, waveOut)
    }

    /** Analyze one real-time frame centered at [positionMs] into FFT bands, scope, and VU/peak levels. */
    fun analyzeFrame(
        pcm: WavPcmData?,
        positionMs: Long,
        bandOut: FloatArray = FloatArray(AudioTelemetryFrame.BAND_COUNT),
        waveOut: FloatArray = FloatArray(AudioTelemetryFrame.WAVE_POINTS),
    ): AudioTelemetryFrame {
        if (pcm == null || pcm.samples.isEmpty()) return AudioTelemetryFrame.SILENT

        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val total = pcm.samples.size
        val centerIdx = (((positionMs.coerceAtLeast(0L) * sr) / 1000L).toInt()).coerceIn(0, total - 1)

        // 1. Copy 512-sample frame centered on current playback position & apply Hann window
        val real = DoubleArray(FFT_SIZE)
        val imag = DoubleArray(FFT_SIZE)
        val start = centerIdx - FFT_SIZE / 2
        for (i in 0 until FFT_SIZE) {
            val sIdx = start + i
            val sample = if (sIdx in 0 until total) pcm.samples[sIdx] / 32_768.0 else 0.0
            real[i] = sample * hannWindow[i]
        }

        // 2. Compute RMS (VU) and peak over a ~42 ms window for realistic broadcast meter ballistics
        val vuWindow = (sr * 0.042).toInt().coerceIn(256, 2048)
        val vuStart = max(0, centerIdx - vuWindow / 2)
        val vuEnd = min(total, vuStart + vuWindow)
        var sumSq = 0.0
        var peakMag = 0.0
        val count = max(1, vuEnd - vuStart)
        for (i in vuStart until vuEnd) {
            val v = pcm.samples[i] / 32_768.0
            val a = abs(v)
            if (a > peakMag) peakMag = a
            sumSq += v * v
        }
        val rms = sqrt(sumSq / count)
        val rmsDb = ampToDb(rms)
        val peakDb = ampToDb(peakMag)
        val rmsNorm = dbToMeterNorm(rmsDb)
        val peakNorm = dbToMeterNorm(peakDb)

        // 3. Extract 64-point oscilloscope trace spanning ~28 ms around playback cursor
        val scopeSpan = (sr * 0.028).toInt().coerceIn(AudioTelemetryFrame.WAVE_POINTS, 1024)
        val scopeStart = centerIdx - scopeSpan / 2
        for (i in waveOut.indices) {
            val p0 = scopeStart + (i * scopeSpan) / waveOut.size
            val p1 = max(p0 + 1, scopeStart + ((i + 1) * scopeSpan) / waveOut.size)
            var best = 0.0
            var bestAbs = -1.0
            for (j in p0 until p1) {
                val s = if (j in 0 until total) pcm.samples[j] / 32_768.0 else 0.0
                val a = abs(s)
                if (a > bestAbs) {
                    bestAbs = a
                    best = s
                }
            }
            waveOut[i] = (best * 1.45).toFloat().coerceIn(-1f, 1f)
        }

        // 4. In-place radix-2 Cooley-Tukey FFT
        fftInPlace(real, imag)

        // 5. Bin magnitudes -> 28 logarithmic frequency bands + dominant pitch/formant frequency
        val half = FFT_SIZE / 2
        val binHz = sr.toDouble() / FFT_SIZE.toDouble()
        val magnitudes = DoubleArray(half) { k ->
            sqrt(real[k] * real[k] + imag[k] * imag[k]) / (FFT_SIZE * 0.25)
        }

        var dominantBin = 0
        var dominantMag = 0.0
        val minDomBin = max(1, (80.0 / binHz).toInt())
        val maxDomBin = min(half - 1, (4800.0 / binHz).toInt())
        for (k in minDomBin..maxDomBin) {
            if (magnitudes[k] > dominantMag) {
                dominantMag = magnitudes[k]
                dominantBin = k
            }
        }
        val dominantHz = if (dominantMag > 0.008) (dominantBin * binHz).roundToInt() else 0

        val minLog = ln(MIN_FREQ_HZ)
        val maxFreq = min(MAX_FREQ_HZ, sr * 0.46)
        val maxLog = ln(max(MIN_FREQ_HZ + 100.0, maxFreq))
        val bandCount = bandOut.size
        for (b in 0 until bandCount) {
            val f0 = kotlin.math.exp(minLog + (maxLog - minLog) * (b.toDouble() / bandCount))
            val f1 = kotlin.math.exp(minLog + (maxLog - minLog) * ((b + 1).toDouble() / bandCount))
            val k0 = (f0 / binHz).toInt().coerceIn(1, half - 1)
            val k1 = (f1 / binHz).toInt().coerceIn(k0, half - 1)
            var energy = 0.0
            if (k1 == k0) {
                // Linear interpolation for low-frequency narrow bins
                val fracBin = (0.5 * (f0 + f1) / binHz).coerceIn(1.0, (half - 2).toDouble())
                val lo = fracBin.toInt()
                val t = fracBin - lo
                energy = magnitudes[lo] * (1.0 - t) + magnitudes[lo + 1] * t
            } else {
                var peak = 0.0
                var sum = 0.0
                for (k in k0..k1) {
                    val m = magnitudes[k]
                    if (m > peak) peak = m
                    sum += m
                }
                energy = 0.65 * peak + 0.35 * (sum / (k1 - k0 + 1))
            }
            // Subtle high-frequency tilt compensation so vocal presence & air look vivid
            val tiltGain = (b.toDouble() / bandCount).pow(0.75) * 1.45 + 1.0
            val db = ampToDb(energy * tiltGain)
            bandOut[b] = ((db - DB_FLOOR) / (DB_CEIL - DB_FLOOR)).toFloat().coerceIn(0f, 1f)
        }

        return AudioTelemetryFrame(
            spectrumBands = bandOut,
            waveform = waveOut,
            rmsDb = rmsDb.toFloat(),
            peakDb = peakDb.toFloat(),
            rmsNormalized = rmsNorm,
            peakNormalized = peakNorm,
            isClipping = peakDb >= -0.5,
            dominantHz = dominantHz,
        )
    }

    private fun ampToDb(amp: Double): Double {
        if (amp <= 0.00001) return DB_FLOOR
        return (20.0 * log10(amp)).coerceIn(DB_FLOOR, 0.0)
    }

    private fun dbToMeterNorm(db: Double): Float {
        // Non-linear studio meter curve giving crisp detail in -36..0 dB
        val clamped = db.coerceIn(-48.0, 0.0)
        return ((clamped + 48.0) / 48.0).toFloat().pow(1.25f).coerceIn(0f, 1f)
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
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imag[i]
                imag[i] = imag[j]
                imag[j] = ti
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
}
