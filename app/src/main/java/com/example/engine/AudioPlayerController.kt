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
    val sleepRemainingSec: Int = 0,
) {
    val progress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/** Real MediaPlayer controller emitting live playback position, speed, loop, skip, sleep timer & resume callbacks. */
class AudioPlayerController(private val scope: CoroutineScope) {

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var sleepJob: Job? = null
    private var lastSavedAtMs: Long = 0L

    /** Optional hook invoked periodically & on pause/stop so ViewModel persists resume position. */
    var onPositionSaved: ((filePath: String, positionMs: Long) -> Unit)? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun togglePlay(filePath: String, label: String = "", startPositionMs: Long = 0L) {
        val current = _state.value
        if (current.activePath == filePath && mediaPlayer != null) {
            if (current.isPlaying) {
                pause()
            } else {
                resume()
            }
            return
        }
        playFile(filePath, label, startPositionMs)
    }

    fun playFile(filePath: String, label: String = "", startPositionMs: Long = 0L) {
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) return

        val prevSpeed = _state.value.playbackSpeed
        val prevLoop = _state.value.isLooping
        val prevSleep = _state.value.sleepRemainingSec
        stop(preserveControls = true)
        try {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                isLooping = prevLoop
                if (prevSpeed != 1f) {
                    runCatching { playbackParams = playbackParams.setSpeed(prevSpeed) }
                }
                val safeStart = startPositionMs.coerceIn(0L, (duration - 1500).coerceAtLeast(0).toLong())
                if (safeStart > 1000L) {
                    runCatching { seekTo(safeStart.toInt()) }
                }
                setOnCompletionListener {
                    if (!isLooping) {
                        progressJob?.cancel()
                        onPositionSaved?.invoke(filePath, 0L)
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
                positionMs = mp.currentPosition.toLong(),
                durationMs = mp.duration.toLong().coerceAtLeast(1L),
                playbackSpeed = prevSpeed,
                isLooping = prevLoop,
                sleepRemainingSec = prevSleep,
            )
            startProgressTicker()
            if (prevSleep > 0 && sleepJob?.isActive != true) {
                startSleepTicker()
            }
        } catch (_: Exception) {
            stop()
        }
    }

    fun skipByMs(deltaMs: Long) {
        val mp = mediaPlayer ?: return
        val duration = mp.duration.coerceAtLeast(1)
        val target = (mp.currentPosition + deltaMs.toInt()).coerceIn(0, duration)
        try {
            mp.seekTo(target)
            _state.value = _state.value.copy(positionMs = target.toLong())
            _state.value.activePath?.let { path ->
                onPositionSaved?.invoke(path, target.toLong())
            }
        } catch (_: Exception) {
        }
    }

    fun cycleSleepTimer() {
        val cur = _state.value.sleepRemainingSec
        val nextSec = when {
            cur <= 0 -> 5 * 60
            cur <= 5 * 60 -> 15 * 60
            cur <= 15 * 60 -> 30 * 60
            else -> 0
        }
        sleepJob?.cancel()
        sleepJob = null
        _state.value = _state.value.copy(sleepRemainingSec = nextSec)
        if (nextSec > 0) {
            startSleepTicker()
        }
    }

    private fun startSleepTicker() {
        sleepJob?.cancel()
        sleepJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val cur = _state.value.sleepRemainingSec
                if (cur <= 0) break
                val next = cur - 1
                _state.value = _state.value.copy(sleepRemainingSec = next)
                if (next <= 0) {
                    if (_state.value.isPlaying) pause()
                    break
                }
            }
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
            val activePath = _state.value.activePath
            val pos = mediaPlayer?.currentPosition?.toLong() ?: _state.value.positionMs
            mediaPlayer?.pause()
            progressJob?.cancel()
            _state.value = _state.value.copy(isPlaying = false, positionMs = pos)
            if (activePath != null) onPositionSaved?.invoke(activePath, pos)
        } catch (_: Exception) {
        }
    }

    fun resume() {
        try {
            mediaPlayer?.start()
            _state.value = _state.value.copy(isPlaying = true)
            startProgressTicker()
            if (_state.value.sleepRemainingSec > 0 && sleepJob?.isActive != true) {
                startSleepTicker()
            }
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
            onPositionSaved?.invoke(filePath, target.toLong())
        } catch (_: Exception) {
        }
    }

    fun stop(preserveControls: Boolean = false) {
        val activePath = _state.value.activePath
        val pos = _state.value.positionMs
        val dur = _state.value.durationMs
        if (activePath != null && pos > 1000L && pos < dur - 1500L) {
            onPositionSaved?.invoke(activePath, pos)
        }
        progressJob?.cancel()
        progressJob = null
        if (!preserveControls) {
            sleepJob?.cancel()
            sleepJob = null
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _state.value = if (preserveControls) {
            PlaybackState(
                playbackSpeed = _state.value.playbackSpeed,
                isLooping = _state.value.isLooping,
                sleepRemainingSec = _state.value.sleepRemainingSec,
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
                    val pos = mp.currentPosition.toLong()
                    val dur = mp.duration.toLong().coerceAtLeast(1L)
                    _state.value = _state.value.copy(
                        positionMs = pos,
                        durationMs = dur,
                    )
                    val now = System.currentTimeMillis()
                    val path = _state.value.activePath
                    if (path != null && now - lastSavedAtMs > 2500L) {
                        lastSavedAtMs = now
                        onPositionSaved?.invoke(path, pos)
                    }
                }
                delay(25L)
            }
        }
    }
}
