package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class PlatformExportProfile(
    val id: String,
    val label: String,
    val specs: String,
    val description: String,
    val masteringPreset: MasteringPreset,
    val loudnessTarget: LoudnessTarget,
    val compactSilence: Boolean,
    val exportAsM4a: Boolean,
    val mimeType: String,
    val fileExt: String,
) {
    YOUTUBE_LONG(
        id = "youtube_long",
        label = "YouTube Long",
        specs = "-14 dB · WAV · Warm EQ",
        description = "Balanced studio warmth normalized for YouTube long-form narration.",
        masteringPreset = MasteringPreset.PODCAST,
        loudnessTarget = LoudnessTarget.YOUTUBE,
        compactSilence = false,
        exportAsM4a = false,
        mimeType = "audio/wav",
        fileExt = "wav",
    ),
    REELS_SHORTS(
        id = "reels_shorts",
        label = "Reels / Shorts",
        specs = "-14 dB · Tight Gaps · WAV",
        description = "Punchy pacing with automatic dead-air gap compaction for short vertical video.",
        masteringPreset = MasteringPreset.PODCAST,
        loudnessTarget = LoudnessTarget.YOUTUBE,
        compactSilence = true,
        exportAsM4a = false,
        mimeType = "audio/wav",
        fileExt = "wav",
    ),
    WHATSAPP_MONO(
        id = "whatsapp_mono",
        label = "WhatsApp Voice M4A",
        specs = "-16 dB · Compact AAC M4A",
        description = "Tiny mono M4A optimized for instant WhatsApp/Messenger sharing.",
        masteringPreset = MasteringPreset.PODCAST,
        loudnessTarget = LoudnessTarget.PODCAST,
        compactSilence = true,
        exportAsM4a = true,
        mimeType = "audio/mp4",
        fileExt = "m4a",
    ),
    AUDIOBOOK_ACX(
        id = "audiobook_acx",
        label = "Audiobook (-18 dB)",
        specs = "-18 dB · Narration EQ · WAV",
        description = "Dynamic, gentle narration target suited for audiobooks & long listening.",
        masteringPreset = MasteringPreset.AUDIOBOOK,
        loudnessTarget = LoudnessTarget.VOICEOVER,
        compactSilence = false,
        exportAsM4a = false,
        mimeType = "audio/wav",
        fileExt = "wav",
    ),
}

object PlatformExportEngine {

    suspend fun export(
        sourceWav: File,
        exportsDir: File,
        baseName: String,
        profile: PlatformExportProfile,
    ): File = withContext(Dispatchers.IO) {
        require(sourceWav.exists()) { "Source audio file not found." }
        val safeBase = baseName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(28).ifBlank { "studio_export" }
        val stamp = System.currentTimeMillis()
        val tempWav = File(exportsDir, "${safeBase}_${profile.id}_$stamp.wav")

        val rawPcm = WavAudioProcessor.readWav(sourceWav)
        require(rawPcm.samples.isNotEmpty()) { "Audio buffer is empty." }
        val compacted = if (profile.compactSilence) {
            SilenceCompactorEngine.compact(rawPcm, thresholdDb = -38f, maxGapMs = 820, targetGapMs = 280).pcm
        } else {
            rawPcm
        }
        val (mastered, _) = AudioMastering.applyMastering(
            pcm = compacted,
            preset = profile.masteringPreset,
            target = profile.loudnessTarget,
            clipCount = 1,
        )
        val polished = AudioFadeAndTrimEngine.applyFadeAndTail(mastered, fadeInMs = 150, fadeOutMs = 300, tailSilenceMs = 200)
        WavAudioProcessor.writeWav(tempWav, polished)

        if (profile.exportAsM4a) {
            val outM4a = File(exportsDir, "${safeBase}_${profile.id}_$stamp.m4a")
            AudioMastering.encodeWavToM4a(tempWav, outM4a)
            runCatching { tempWav.delete() }
            outM4a
        } else {
            tempWav
        }
    }
}
