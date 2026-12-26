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

/** Records mono 16kHz 16-bit PCM microphone audio directly to a playable WAV file. */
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

        recorder.startRecording()
        recordJob = scope.launch(Dispatchers.IO) {
            val chunk = ByteArray(minBuf)
            while (isActive && _isRecording.value) {
                val read = recorder.read(chunk, 0, chunk.size)
                if (read > 0) {
                    synchronized(bufferStream) {
                        bufferStream.write(chunk, 0, read)
                    }
                    var peak = 0
                    val bb = ByteBuffer.wrap(chunk, 0, read).order(ByteOrder.LITTLE_ENDIAN)
                    while (bb.remaining() >= 2) {
                        val s = abs(bb.short.toInt())
                        if (s > peak) peak = s
                    }
                    _amplitude.value = (peak / 32_768f).coerceIn(0f, 1f)
                    _elapsedMs.value = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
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
}
