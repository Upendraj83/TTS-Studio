package com.example.engine

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class MicCheckSample(
    val elapsedSec: Float,
    val rmsDb: Float,
    val peakDb: Float,
    val isClipping: Boolean,
)

data class MicCheckReport(
    val qualityScore: Int,
    val gradeLabel: String,
    val noiseFloorDb: Float,
    val avgRmsDb: Float,
    val maxPeakDb: Float,
    val clippingEvents: Int,
    val dynamicRangeDb: Float,
    val advice: List<String>,
)

/**
 * Pure-Kotlin live microphone check & room noise/quality analyzer using Android AudioRecord.
 * Requires runtime RECORD_AUDIO permission before calling [runFiveSecondCheck].
 */
object MicCheckAnalyzer {

    private const val SAMPLE_RATE = 16_000
    private const val MIN_DB = -65f

    @SuppressLint("MissingPermission")
    suspend fun runFiveSecondCheck(
        durationMs: Long = 5_000L,
        onSample: (MicCheckSample) -> Unit,
    ): MicCheckReport = withContext(Dispatchers.IO) {
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(2048)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 2,
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            throw IllegalStateException("Microphone could not initialize. Check permission or close other recorders.")
        }

        val buffer = ShortArray(1024)
        val rmsHistory = mutableListOf<Float>()
        var maxPeakDb = MIN_DB
        var clipEvents = 0
        val startMs = System.currentTimeMillis()

        try {
            recorder.startRecording()
            while (currentCoroutineContext().isActive) {
                val elapsedMs = System.currentTimeMillis() - startMs
                if (elapsedMs >= durationMs) break
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    var sumSq = 0.0
                    var peak = 0
                    for (i in 0 until read) {
                        val s = buffer[i].toInt()
                        val a = abs(s)
                        if (a > peak) peak = a
                        sumSq += s.toDouble() * s.toDouble()
                    }
                    val rms = sqrt(sumSq / read.toDouble()).toFloat() / 32768f
                    val peakNorm = peak.toFloat() / 32768f
                    val rmsDb = if (rms > 1e-5f) (20f * log10(rms)).coerceIn(MIN_DB, 0f) else MIN_DB
                    val peakDb = if (peakNorm > 1e-5f) (20f * log10(peakNorm)).coerceIn(MIN_DB, 0f) else MIN_DB
                    val clipping = peak >= 32_100
                    if (clipping) clipEvents++
                    if (peakDb > maxPeakDb) maxPeakDb = peakDb
                    rmsHistory += rmsDb
                    onSample(
                        MicCheckSample(
                            elapsedSec = (elapsedMs / 1000f).coerceAtMost(durationMs / 1000f),
                            rmsDb = rmsDb,
                            peakDb = peakDb,
                            isClipping = clipping,
                        ),
                    )
                }
            }
        } finally {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }

        val sorted = rmsHistory.sorted()
        val noiseFloorDb = if (sorted.isNotEmpty()) {
            val pctIdx = (sorted.size * 0.2f).toInt().coerceIn(0, sorted.lastIndex)
            sorted[pctIdx]
        } else MIN_DB
        val avgRmsDb = if (rmsHistory.isNotEmpty()) rmsHistory.average().toFloat() else MIN_DB
        val dynamicRange = max(0f, maxPeakDb - noiseFloorDb)

        var score = 100
        val tips = mutableListOf<String>()
        when {
            noiseFloorDb > -32f -> {
                score -= 34
                tips += "Room noise is loud (${noiseFloorDb.roundToInt()} dB). Turn off fans/AC or move closer to the mic."
            }
            noiseFloorDb > -42f -> {
                score -= 16
                tips += "Moderate background hum (${noiseFloorDb.roundToInt()} dB). Run Pro Mastering Clean Voice after rendering."
            }
            else -> tips += "Quiet room noise floor (${noiseFloorDb.roundToInt()} dB) — great for voice cloning!"
        }
        if (clipEvents > 0 || maxPeakDb > -1.0f) {
            score -= (clipEvents * 8).coerceIn(12, 32)
            tips += "Audio clipped $clipEvents time(s) (Peak ${"%.1f".format(maxPeakDb)} dB). Step back 4–6 inches or speak softer."
        } else if (maxPeakDb < -28f) {
            score -= 12
            tips += "Mic input is very quiet (Peak ${"%.1f".format(maxPeakDb)} dB). Hold phone closer during recording."
        } else {
            tips += "Healthy vocal peak headroom (${"%.1f".format(maxPeakDb)} dB) with zero clipping."
        }
        if (dynamicRange < 14f && maxPeakDb > -30f) {
            score -= 10
            tips += "Narrow dynamic range (${dynamicRange.roundToInt()} dB) — reduce ambient echo with curtains or soft surfaces."
        }

        val clamped = score.coerceIn(15, 100)
        val grade = when {
            clamped >= 85 -> "Studio Ready"
            clamped >= 68 -> "Good"
            clamped >= 48 -> "Usable (Noisy)"
            else -> "Poor Room"
        }

        MicCheckReport(
            qualityScore = clamped,
            gradeLabel = grade,
            noiseFloorDb = noiseFloorDb,
            avgRmsDb = avgRmsDb,
            maxPeakDb = maxPeakDb,
            clippingEvents = clipEvents,
            dynamicRangeDb = dynamicRange,
            advice = tips,
        )
    }
}
