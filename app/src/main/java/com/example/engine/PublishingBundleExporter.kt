package com.example.engine

import com.example.data.ProjectLineEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Packages a project's master audio, optional M4A, SRT/VTT subtitles, script,
 * chapter markers, show notes, and per-line rendered WAV stems into a single ZIP bundle.
 */
object PublishingBundleExporter {

    suspend fun createProjectBundleZip(
        projectName: String,
        lines: List<ProjectLineEntity>,
        lineEmotions: Map<String, LineEmotionConfig>,
        masterWavFile: File?,
        showNotes: ProjectShowNotes?,
        outputZip: File,
    ): File = withContext(Dispatchers.IO) {
        outputZip.parentFile?.mkdirs()
        if (outputZip.exists()) outputZip.delete()

        val subtitleResult = TimelineSubtitleBuilder.buildFromProjectTimeline(lines, lineEmotions)
        val scriptText = buildString {
            lines.forEachIndexed { idx, line ->
                val emo = lineEmotions[line.id]?.emotion ?: LineEmotion.NEUTRAL
                val tag = if (emo != LineEmotion.NEUTRAL) " (${emo.label})" else ""
                append(line.speaker.ifBlank { "Speaker ${idx + 1}" })
                append(tag)
                append(": ")
                append(line.text.trim())
                append('\n')
            }
        }

        val chapters = showNotes?.chapters?.takeIf { it.isNotEmpty() }
            ?: subtitleResult.cues.mapIndexed { idx, cue ->
                ChapterMarker(
                    timestampMs = cue.startMs,
                    title = "${cue.speaker?.takeIf { it.isNotBlank() } ?: "Segment ${idx + 1}"}: ${cue.text.take(40)}",
                )
            }

        ZipOutputStream(BufferedOutputStream(FileOutputStream(outputZip))).use { zip ->
            fun addText(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            fun addFile(name: String, file: File) {
                if (!file.exists()) return
                zip.putNextEntry(ZipEntry(name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }

            addText("script.txt", scriptText)
            addText("subtitles.srt", subtitleResult.srt)
            addText("subtitles.vtt", subtitleResult.vtt)
            addText(
                "chapters.txt",
                chapters.joinToString("\n") { "${it.formatTimestamp()} ${it.title.trim()}" },
            )
            val md = showNotes?.toMarkdown(projectName)
                ?: buildString {
                    append("# ").append(projectName).append("\n\n")
                    append("## Chapters\n")
                    chapters.forEach { append(it.formatTimestamp()).append(' ').append(it.title).append('\n') }
                }
            addText("show_notes.md", md)

            if (masterWavFile != null && masterWavFile.exists()) {
                addFile("master.wav", masterWavFile)
                val tempM4a = File(outputZip.parentFile, "tmp_bundle_m4a_${System.currentTimeMillis()}.m4a")
                try {
                    AudioMastering.encodeWavToM4a(masterWavFile, tempM4a)
                    addFile("master.m4a", tempM4a)
                } finally {
                    runCatching { tempM4a.delete() }
                }
            }

            lines.forEachIndexed { idx, line ->
                val path = line.renderedTakePath ?: return@forEachIndexed
                val stem = File(path)
                if (!stem.exists()) return@forEachIndexed
                val slug = line.speaker.lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .ifBlank { "speaker" }
                addFile("stems/%02d_%s.wav".format(idx + 1, slug), stem)
            }
        }
        outputZip
    }
}
