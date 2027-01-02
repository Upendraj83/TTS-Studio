package com.example.engine

import android.media.MediaMetadataRetriever
import java.io.File

/** Metadata descriptor for a rendered MP4 video inside the app exports folder. */
data class VideoExportItem(
    val file: File,
    val name: String,
    val kindLabel: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val modifiedAtMs: Long,
    val isLandscape: Boolean,
)

/** Scans the local exports directory for playable MP4 renders (excluding temp mux files). */
object VideoExportScanner {

    fun scanExports(exportsDir: File): List<VideoExportItem> {
        if (!exportsDir.exists() || !exportsDir.isDirectory) return emptyList()
        val mp4Files = exportsDir.listFiles { file ->
            file.isFile &&
                file.extension.equals("mp4", ignoreCase = true) &&
                !file.name.startsWith("tmp_", ignoreCase = true) &&
                file.length() > 0L
        } ?: return emptyList()

        return mp4Files
            .sortedByDescending { it.lastModified() }
            .map { file -> readMetadata(file) }
    }

    private fun readMetadata(file: File): VideoExportItem {
        var durationMs = 0L
        var width = 0
        var height = 0
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            width = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            height = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
        } catch (_: Exception) {
            // Keep safe defaults if container metadata is incomplete.
        } finally {
            runCatching { retriever.release() }
        }

        val kindLabel = when {
            file.name.startsWith("scene_", ignoreCase = true) -> "Scene MP4"
            file.name.contains("audiogram", ignoreCase = true) -> "Audiogram"
            else -> "Video MP4"
        }
        val cleanName = file.nameWithoutExtension
            .replace('_', ' ')
            .replaceFirstChar { it.uppercaseChar() }

        return VideoExportItem(
            file = file,
            name = cleanName,
            kindLabel = kindLabel,
            durationMs = durationMs,
            sizeBytes = file.length(),
            modifiedAtMs = file.lastModified(),
            isLandscape = width > height && height > 0,
        )
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(java.util.Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        return String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}
