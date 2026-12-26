package com.example.engine

import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackState(
    val activePath: String? = null,
    val activeLabel: String = "",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val isLooping: Boolean = false,
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/** Real MediaPlayer controller emitting live playback position, speed & loop state. */
class AudioPlayerController(private val scope: CoroutineScope) {

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun togglePlay(filePath: String, label: String = "") {
        val current = _state.value
        if (current.activePath == filePath && mediaPlayer != null) {
            if (current.isPlaying) {
                pause()
            } else {
                resume()
            }
            return
        }
        playFile(filePath, label)
    }

    fun playFile(filePath: String, label: String = "") {
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) return

        val prevSpeed = _state.value.playbackSpeed
        val prevLoop = _state.value.isLooping
        stop(preserveControls = true)
        try {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                isLooping = prevLoop
                if (prevSpeed != 1f) {
                    runCatching { playbackParams = playbackParams.setSpeed(prevSpeed) }
                }
                setOnCompletionListener {
                    if (!isLooping) {
                        progressJob?.cancel()
                        _state.value = _state.value.copy(
                            isPlaying = false,
                            positionMs = 0L,
                        )
                    }
                }
                start()
            }
            mediaPlayer = mp
            _state.value = PlaybackState(
                activePath = filePath,
                activeLabel = label.ifBlank { file.nameWithoutExtension.replace('_', ' ').take(36) },
                isPlaying = true,
                positionMs = 0L,
                durationMs = mp.duration.toLong().coerceAtLeast(1L),
                playbackSpeed = prevSpeed,
                isLooping = prevLoop,
            )
            startProgressTicker()
        } catch (_: Exception) {
            stop()
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _state.value = _state.value.copy(playbackSpeed = clamped)
        val mp = mediaPlayer ?: return
        runCatching {
            val wasPlaying = mp.isPlaying
            mp.playbackParams = mp.playbackParams.setSpeed(clamped)
            if (!wasPlaying && mp.isPlaying) mp.pause()
        }
    }

    fun cyclePlaybackSpeed() {
        val options = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
        val cur = _state.value.playbackSpeed
        val next = options.firstOrNull { it > cur + 0.05f } ?: options.first()
        setPlaybackSpeed(next)
    }

    fun toggleLoop() {
        val next = !_state.value.isLooping
        _state.value = _state.value.copy(isLooping = next)
        runCatching { mediaPlayer?.isLooping = next }
    }

    fun pause() {
        try {
            mediaPlayer?.pause()
            progressJob?.cancel()
            _state.value = _state.value.copy(isPlaying = false)
        } catch (_: Exception) {
        }
    }

    fun resume() {
        try {
            mediaPlayer?.start()
            _state.value = _state.value.copy(isPlaying = true)
            startProgressTicker()
        } catch (_: Exception) {
        }
    }

    fun seekToFraction(fraction: Float, filePath: String) {
        if (_state.value.activePath != filePath || mediaPlayer == null) return
        val mp = mediaPlayer ?: return
        val target = (fraction.coerceIn(0f, 1f) * mp.duration).toInt()
        try {
            mp.seekTo(target)
            _state.value = _state.value.copy(positionMs = target.toLong())
        } catch (_: Exception) {
        }
    }

    fun stop(preserveControls: Boolean = false) {
        progressJob?.cancel()
        progressJob = null
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _state.value = if (preserveControls) {
            PlaybackState(
                playbackSpeed = _state.value.playbackSpeed,
                isLooping = _state.value.isLooping,
            )
        } else {
            PlaybackState()
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer ?: break
                if (mp.isPlaying) {
                    _state.value = _state.value.copy(
                        positionMs = mp.currentPosition.toLong(),
                        durationMs = mp.duration.toLong().coerceAtLeast(1L),
                    )
                }
                delay(25L)
            }
        }
    }
}
