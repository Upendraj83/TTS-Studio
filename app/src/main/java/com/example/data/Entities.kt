package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Saved synthesis clip history item (single, dialogue, or project mix). */
@Entity(tableName = "history_items")
data class HistoryEntity(
    @PrimaryKey val id: String,
    val createdAtMs: Long,
    val title: String,
    val textPreview: String,
    val voiceLabel: String,
    val audioPath: String,
    val durationMs: Long,
    val charCount: Int,
    val wordCount: Int,
    val srtContent: String,
    val vttContent: String,
    val mode: String, // "single", "dialogue", "project"
    val peakDbfs: Double? = null,
    val rmsDbfs: Double? = null,
)

/** User-created custom preset for Single Studio. */
@Entity(tableName = "custom_presets")
data class CustomPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val voiceId: String,
    val preferredLocale: String,
    val ratePercent: Int,
    val pitchPercent: Int,
    val volumePercent: Int,
)

/** Multi-line Project Studio session (ported from studio_project.py). */
@Entity(tableName = "studio_projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val updatedAtMs: Long,
    val speakerGainsJson: String = "{}", // Map<Speaker, Float dB>
    val lastMixPath: String? = null,
    val lastMixSrt: String? = null,
    val lastMixVtt: String? = null,
    val lastMixDurationMs: Long = 0L,
    val lastPeakDbfs: Double? = null,
    val lastRmsDbfs: Double? = null,
)

/** Timeline line belonging to a studio project. */
@Entity(
    tableName = "project_lines",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("projectId")],
)
data class ProjectLineEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val orderIndex: Int,
    val speaker: String,
    val text: String,
    val voiceId: String,
    val ratePercent: Int = 0,
    val pitchPercent: Int = 0,
    val volumePercent: Int = 0,
    val pauseAfterMs: Int = 350,
    val renderedTakePath: String? = null,
    val renderedDurationMs: Long = 0L,
    val renderedSignature: String? = null,
)

/** Pronunciation override rule scoped to a project. */
@Entity(
    tableName = "pronunciation_rules",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("projectId")],
)
data class PronunciationRuleEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val word: String,
    val spoken: String,
    val locale: String = "",
)
