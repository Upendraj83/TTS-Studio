package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val lineCount: Long = 0L,
    val durationMs: Long = 0L,
    val speakerGainsJson: String = "{}",
    val linesJson: String = "[]",
    val rulesJson: String = "[]",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudPreset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val voiceId: String = "",
    val preferredLocale: String = "en-US",
    val ratePercent: Long = 0L,
    val pitchPercent: Long = 0L,
    val volumePercent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TranscriptRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mimeType: String = "audio/wav",
    val transcriptText: String = "",
    val durationMs: Long = 0L,
    val modelId: String = "gemini-4-hydrogen",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MusicTrackRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val prompt: String = "",
    val modelId: String = "lyria-4",
    val mimeType: String = "audio/wav",
    val durationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SynthesisHistoryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val textPreview: String = "",
    val voiceLabel: String = "",
    val mode: String = "single",
    val durationMs: Long = 0L,
    val wordCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudVoiceEmbedding(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val embeddingHash: String = "",
    val qualityScore: Long = 0L,
    val profileJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudSpeakerModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val similarityScore: Long = 0L,
    val sampleCount: Long = 0L,
    val version: Long = 1L,
    val modelJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)


