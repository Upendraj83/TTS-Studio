package com.example.engine

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Records mono 16kHz 16-bit PCM microphone audio directly to a playable WAV file,
 * streaming real-time 512-point FFT spectrum bands, oscilloscope waveform, VU/peak dBFS,
 * dominant pitch Hz, estimated room SNR, and rolling amplitude timeline.
 */
class MicAudioRecorder(
    private val scope: CoroutineScope,
    private val outputDir: File,
) {
    private val sampleRate = 16_000
    private var audioRecord: AudioRecord? = null
    private var recordJob: Job? = null
    private var bufferStream = ByteArrayOutputStream()
    private var startTimeMs = 0L

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    private val _telemetry = MutableStateFlow(AudioTelemetryFrame.SILENT)
    val telemetry: StateFlow<AudioTelemetryFrame> = _telemetry.asStateFlow()

    private val _liveSnrDb = MutableStateFlow(0f)
    val liveSnrDb: StateFlow<Float> = _liveSnrDb.asStateFlow()

    private val _timelineHistory = MutableStateFlow<List<Float>>(emptyList())
    val timelineHistory: StateFlow<List<Float>> = _timelineHistory.asStateFlow()

    @SuppressLint("MissingPermission")
    fun startRecording(): Boolean {
        if (_isRecording.value) return true
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )
        } catch (_: Exception) {
            return false
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return false
        }

        bufferStream = ByteArrayOutputStream()
        audioRecord = recorder
        startTimeMs = System.currentTimeMillis()
        _isRecording.value = true
        _elapsedMs.value = 0L
        _amplitude.value = 0f
        _telemetry.value = AudioTelemetryFrame.SILENT
        _liveSnrDb.value = 0f
        _timelineHistory.value = emptyList()

        recorder.startRecording()
        recordJob = scope.launch(Dispatchers.IO) {
            val chunk = ByteArray(minBuf)
            val analysisRing = ShortArray(1024)
            var ringFilled = 0
            var noiseFloorDb = -52f
            var speechPeakDb = -52f
            val history = ArrayDeque<Float>(MAX_TIMELINE_BARS)
            var lastTimelineMs = 0L

            while (isActive && _isRecording.value) {
                val read = recorder.read(chunk, 0, chunk.size)
                if (read > 1) {
                    synchronized(bufferStream) {
                        bufferStream.write(chunk, 0, read)
                    }
                    val shortCount = read / 2
                    val bb = ByteBuffer.wrap(chunk, 0, shortCount * 2).order(ByteOrder.LITTLE_ENDIAN)
                    var peak = 0
                    val samples = ShortArray(shortCount) {
                        val s = bb.short
                        val a = abs(s.toInt())
                        if (a > peak) peak = a
                        s
                    }
                    val amp = (peak / 32_768f).coerceIn(0f, 1f)
                    _amplitude.value = amp
                    val nowElapsed = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
                    _elapsedMs.value = nowElapsed

                    // Maintain rolling 1024-sample window for responsive 512-point FFT analysis
                    if (samples.size >= analysisRing.size) {
                        samples.copyInto(
                            destination = analysisRing,
                            destinationOffset = 0,
                            startIndex = samples.size - analysisRing.size,
                            endIndex = samples.size,
                        )
                        ringFilled = analysisRing.size
                    } else {
                        val shift = samples.size
                        analysisRing.copyInto(
                            destination = analysisRing,
                            destinationOffset = 0,
                            startIndex = shift,
                            endIndex = analysisRing.size,
                        )
                        samples.copyInto(
                            destination = analysisRing,
                            destinationOffset = analysisRing.size - shift,
                        )
                        ringFilled = (ringFilled + shift).coerceAtMost(analysisRing.size)
                    }

                    if (ringFilled >= 512) {
                        val frame = RealTimeAudioAnalyzer.analyzeLiveSamples(
                            samples = analysisRing,
                            sampleRate = sampleRate,
                        )
                        _telemetry.value = frame

                        // Track adaptive room noise floor vs. active speech RMS for live SNR estimate
                        val rmsDb = frame.rmsDb
                        if (rmsDb < noiseFloorDb || nowElapsed < 350L) {
                            noiseFloorDb = noiseFloorDb * 0.65f + rmsDb * 0.35f
                        } else if (rmsDb < -36f) {
                            noiseFloorDb = noiseFloorDb * 0.96f + rmsDb * 0.04f
                        }
                        if (rmsDb > speechPeakDb) {
                            speechPeakDb = speechPeakDb * 0.4f + rmsDb * 0.6f
                        } else {
                            speechPeakDb = speechPeakDb * 0.985f + rmsDb * 0.015f
                        }
                        _liveSnrDb.value = (speechPeakDb - noiseFloorDb).coerceIn(0f, 54f)
                    }

                    if (nowElapsed - lastTimelineMs >= 95L) {
                        lastTimelineMs = nowElapsed
                        if (history.size >= MAX_TIMELINE_BARS) history.removeFirst()
                        history.addLast(amp)
                        _timelineHistory.value = history.toList()
                    }
                }
            }
        }
        return true
    }

    suspend fun stopRecording(): File? {
        if (!_isRecording.value) return null
        _isRecording.value = false
        recordJob?.cancel()
        recordJob?.join()
        recordJob = null

        val recorder = audioRecord
        audioRecord = null
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        _amplitude.value = 0f
        _telemetry.value = AudioTelemetryFrame.SILENT

        return withContext(Dispatchers.IO) {
            val pcmBytes = synchronized(bufferStream) { bufferStream.toByteArray() }
            if (pcmBytes.size < 320) return@withContext null
            val sampleCount = pcmBytes.size / 2
            val samples = ShortArray(sampleCount)
            ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples)
            val file = File(outputDir, "mic_${System.currentTimeMillis()}.wav")
            WavAudioProcessor.writeWav(file, WavPcmData(sampleRate, samples))
            file
        }
    }

    /** Stops capture and discards buffered PCM without writing a WAV file. */
    suspend fun discardRecording() {
        if (!_isRecording.value) return
        _isRecording.value = false
        recordJob?.cancel()
        recordJob?.join()
        recordJob = null
        val recorder = audioRecord
        audioRecord = null
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        synchronized(bufferStream) { bufferStream.reset() }
        _amplitude.value = 0f
        _elapsedMs.value = 0L
        _telemetry.value = AudioTelemetryFrame.SILENT
        _liveSnrDb.value = 0f
        _timelineHistory.value = emptyList()
    }

    fun release() {
        _isRecording.value = false
        recordJob?.cancel()
        recordJob = null
        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
    }

    companion object {
        private const val MAX_TIMELINE_BARS = 56
    }
}
