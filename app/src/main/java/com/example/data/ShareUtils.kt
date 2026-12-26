package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Helpers for sharing real WAV audio files and saving/sharing SRT/VTT subtitles. */
object ShareUtils {

    fun shareAudioFile(
        context: Context,
        audioPath: String,
        title: String,
        mimeType: String = "audio/wav",
    ) {
        val file = File(audioPath)
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType.ifBlank { "audio/*" }
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Audio"))
    }

    fun shareSubtitleFile(
        context: Context,
        content: String,
        fileName: String,
        mimeType: String = "text/plain",
    ) {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export Subtitles"))
    }

    fun writeTextToUri(
        context: Context,
        uri: Uri,
        content: String,
    ): Result<Unit> = runCatching {
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IllegalStateException("Could not open destination file for writing.")
        stream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(content)
        }
    }

    fun copyFileToUri(
        context: Context,
        sourceFile: File,
        uri: Uri,
    ): Result<Unit> = runCatching {
        require(sourceFile.exists()) { "Source file not found." }
        val out = context.contentResolver.openOutputStream(uri, "w")
            ?: throw IllegalStateException("Could not open destination file for writing.")
        sourceFile.inputStream().use { input ->
            out.use { output -> input.copyTo(output) }
        }
    }

    fun shareBinaryFile(
        context: Context,
        file: File,
        title: String,
        mimeType: String,
        chooserLabel: String = "Share Export",
    ) {
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserLabel))
    }
}
