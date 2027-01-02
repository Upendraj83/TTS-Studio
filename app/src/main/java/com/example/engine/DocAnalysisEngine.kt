package com.example.engine

import android.content.Context
import android.net.Uri
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

/** Extracted payload ready for Firebase AI Logic Gemini multimodal document analysis. */
data class PreparedDocument(
    val fileName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val pdfOrRawBytes: ByteArray? = null,
    val extractedText: String? = null,
    val sourceKindLabel: String,
)

/** Structured insights returned by Gemini document analysis. */
data class DocumentAnalysisResult(
    val title: String,
    val executiveSummary: String,
    val keyPoints: List<String>,
    val extractedData: List<String>,
    val suggestedNarrationScript: String,
    val modelId: String,
)

data class DocQaMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
)

/** Lightweight persisted history entry for previously analyzed documents. */
data class DocumentHistoryItem(
    val id: String,
    val fileName: String,
    val sourceKindLabel: String,
    val fileSizeBytes: Long,
    val analysis: DocumentAnalysisResult,
    val createdAtMs: Long = System.currentTimeMillis(),
)

/**
 * Zero-dependency Android document extractor:
 *  - PDF (.pdf): passed directly as inlineData ("application/pdf") up to 18 MB
 *  - Plain text / Markdown / CSV: decoded as UTF-8 text
 *  - Office OpenXML (.docx, .xlsx, .pptx): parsed natively from ZIP XML parts
 */
object DocAnalysisEngine {

    fun serializeHistory(items: List<DocumentHistoryItem>): String {
        val arr = JSONArray()
        items.take(12).forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("fileName", item.fileName)
            obj.put("sourceKindLabel", item.sourceKindLabel)
            obj.put("fileSizeBytes", item.fileSizeBytes)
            obj.put("createdAtMs", item.createdAtMs)
            obj.put("title", item.analysis.title)
            obj.put("executiveSummary", item.analysis.executiveSummary)
            obj.put("suggestedNarrationScript", item.analysis.suggestedNarrationScript)
            obj.put("modelId", item.analysis.modelId)
            obj.put("keyPoints", JSONArray(item.analysis.keyPoints))
            obj.put("extractedData", JSONArray(item.analysis.extractedData))
            arr.put(obj)
        }
        return arr.toString()
    }

    fun deserializeHistory(json: String?): List<DocumentHistoryItem> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    fun readArr(k: String): List<String> = buildList {
                        val a = o.optJSONArray(k) ?: return@buildList
                        for (j in 0 until a.length()) {
                            val s = a.optString(j).trim()
                            if (s.isNotEmpty()) add(s)
                        }
                    }
                    add(
                        DocumentHistoryItem(
                            id = o.optString("id"),
                            fileName = o.optString("fileName"),
                            sourceKindLabel = o.optString("sourceKindLabel"),
                            fileSizeBytes = o.optLong("fileSizeBytes"),
                            createdAtMs = o.optLong("createdAtMs"),
                            analysis = DocumentAnalysisResult(
                                title = o.optString("title"),
                                executiveSummary = o.optString("executiveSummary"),
                                keyPoints = readArr("keyPoints"),
                                extractedData = readArr("extractedData"),
                                suggestedNarrationScript = o.optString("suggestedNarrationScript"),
                                modelId = o.optString("modelId"),
                            ),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    const val MAX_FILE_BYTES = 18 * 1024 * 1024L
    private const val MAX_EXTRACTED_CHARS = 85_000

    suspend fun prepareDocument(
        context: Context,
        uri: Uri,
        displayName: String,
        detectedMime: String?,
    ): PreparedDocument = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { readBounded(it, MAX_FILE_BYTES + 1) }
            ?: throw IllegalStateException("Could not open the selected document.")
        require(rawBytes.isNotEmpty()) { "Selected document is empty." }
        require(rawBytes.size <= MAX_FILE_BYTES) {
            "File exceeds the 18 MB inline analysis limit. Pick a smaller file."
        }

        val lowerName = displayName.lowercase()
        val mime = detectedMime.orEmpty().lowercase()

        when {
            mime == "application/pdf" || lowerName.endsWith(".pdf") -> {
                PreparedDocument(
                    fileName = displayName,
                    mimeType = "application/pdf",
                    fileSizeBytes = rawBytes.size.toLong(),
                    pdfOrRawBytes = rawBytes,
                    sourceKindLabel = "PDF Document",
                )
            }

            mime.contains("wordprocessingml") || lowerName.endsWith(".docx") -> {
                val text = extractZipXmlText(rawBytes, entryPredicate = { it == "word/document.xml" }, separator = "\n")
                require(text.isNotBlank()) { "No readable text found in Word document." }
                PreparedDocument(
                    fileName = displayName,
                    mimeType = "text/plain",
                    fileSizeBytes = rawBytes.size.toLong(),
                    extractedText = text.take(MAX_EXTRACTED_CHARS),
                    sourceKindLabel = "Word (.docx)",
                )
            }

            mime.contains("spreadsheetml") || lowerName.endsWith(".xlsx") -> {
                val text = extractXlsxText(rawBytes)
                require(text.isNotBlank()) { "No readable cell data found in Excel workbook." }
                PreparedDocument(
                    fileName = displayName,
                    mimeType = "text/plain",
                    fileSizeBytes = rawBytes.size.toLong(),
                    extractedText = text.take(MAX_EXTRACTED_CHARS),
                    sourceKindLabel = "Excel (.xlsx)",
                )
            }

            mime.contains("presentationml") || lowerName.endsWith(".pptx") -> {
                val text = extractPptxText(rawBytes)
                require(text.isNotBlank()) { "No readable slide text found in PowerPoint deck." }
                PreparedDocument(
                    fileName = displayName,
                    mimeType = "text/plain",
                    fileSizeBytes = rawBytes.size.toLong(),
                    extractedText = text.take(MAX_EXTRACTED_CHARS),
                    sourceKindLabel = "PowerPoint (.pptx)",
                )
            }

            else -> {
                val text = rawBytes.toString(Charsets.UTF_8).trim()
                require(text.isNotBlank()) { "Document contains no readable text." }
                PreparedDocument(
                    fileName = displayName,
                    mimeType = if (lowerName.endsWith(".csv")) "text/csv" else "text/plain",
                    fileSizeBytes = rawBytes.size.toLong(),
                    extractedText = text.take(MAX_EXTRACTED_CHARS),
                    sourceKindLabel = when {
                        lowerName.endsWith(".csv") -> "CSV Table"
                        lowerName.endsWith(".md") -> "Markdown"
                        else -> "Text File"
                    },
                )
            }
        }
    }

    private fun readBounded(input: InputStream, limit: Long): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0L
        while (total < limit) {
            val read = input.read(buf)
            if (read < 0) break
            out.write(buf, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    private fun extractZipXmlText(
        bytes: ByteArray,
        entryPredicate: (String) -> Boolean,
        separator: String,
    ): String {
        val sb = StringBuilder()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entryPredicate(entry.name)) {
                    val xmlBytes = zis.readBytes()
                    val parsed = parseAllXmlTextNodes(xmlBytes)
                    if (parsed.isNotBlank()) {
                        if (sb.isNotEmpty()) sb.append(separator)
                        sb.append(parsed)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return sb.toString().trim()
    }

    private fun extractPptxText(bytes: ByteArray): String {
        val slides = mutableListOf<Pair<Int, String>>()
        val slideRegex = Regex("ppt/slides/slide(\\d+)\\.xml")
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val match = slideRegex.matchEntire(entry.name)
                if (!entry.isDirectory && match != null) {
                    val num = match.groupValues[1].toIntOrNull() ?: 0
                    val text = parseAllXmlTextNodes(zis.readBytes())
                    if (text.isNotBlank()) slides.add(num to text)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return slides.sortedBy { it.first }
            .joinToString("\n\n") { (num, text) -> "--- Slide $num ---\n$text" }
            .trim()
    }

    private fun extractXlsxText(bytes: ByteArray): String {
        val sharedStrings = mutableListOf<String>()
        val sheets = mutableListOf<Pair<String, ByteArray>>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    when {
                        entry.name == "xl/sharedStrings.xml" -> {
                            sharedStrings.addAll(parseSharedStrings(zis.readBytes()))
                        }
                        entry.name.startsWith("xl/worksheets/sheet") && entry.name.endsWith(".xml") -> {
                            sheets.add(entry.name.substringAfterLast('/').removeSuffix(".xml") to zis.readBytes())
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val sb = StringBuilder()
        sheets.sortedBy { it.first }.forEach { (sheetName, xmlBytes) ->
            sb.append("--- ").append(sheetName.uppercase()).append(" ---\n")
            sb.append(parseWorksheetRows(xmlBytes, sharedStrings)).append("\n\n")
            if (sb.length >= MAX_EXTRACTED_CHARS) return sb.toString().take(MAX_EXTRACTED_CHARS)
        }
        return sb.toString().trim()
    }

    private fun parseAllXmlTextNodes(xmlBytes: ByteArray): String {
        val out = StringBuilder()
        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
            var event = parser.eventType
            var lastTag = ""
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        lastTag = parser.name.orEmpty()
                        if (lastTag.endsWith(":p") || lastTag == "p" || lastTag == "br") {
                            if (out.isNotEmpty() && !out.endsWith("\n")) out.append('\n')
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (lastTag == "t" || lastTag.endsWith(":t")) {
                            val txt = parser.text
                            if (!txt.isNullOrEmpty()) out.append(txt)
                        }
                    }
                }
                event = parser.next()
            }
        }
        return out.toString()
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
            var event = parser.eventType
            var current: StringBuilder? = null
            var inText = false
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "si" -> current = StringBuilder()
                        "t" -> inText = true
                    }
                    XmlPullParser.TEXT -> {
                        if (inText && current != null) current.append(parser.text.orEmpty())
                    }
                    XmlPullParser.END_TAG -> when (parser.name) {
                        "t" -> inText = false
                        "si" -> {
                            list.add(current?.toString().orEmpty())
                            current = null
                        }
                    }
                }
                event = parser.next()
            }
        }
        return list
    }

    private fun parseWorksheetRows(xmlBytes: ByteArray, sharedStrings: List<String>): String {
        val out = StringBuilder()
        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
            var event = parser.eventType
            var cellType = ""
            var inValue = false
            var inInlineText = false
            val rowCells = mutableListOf<String>()
            var cellBuf = StringBuilder()

            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "row" -> rowCells.clear()
                        "c" -> {
                            cellType = parser.getAttributeValue(null, "t").orEmpty()
                            cellBuf = StringBuilder()
                        }
                        "v" -> inValue = true
                        "t" -> inInlineText = true
                    }
                    XmlPullParser.TEXT -> {
                        if (inValue || inInlineText) cellBuf.append(parser.text.orEmpty())
                    }
                    XmlPullParser.END_TAG -> when (parser.name) {
                        "v" -> inValue = false
                        "t" -> inInlineText = false
                        "c" -> {
                            val raw = cellBuf.toString().trim()
                            val value = if (cellType == "s") {
                                raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                            } else raw
                            if (value.isNotEmpty()) rowCells.add(value)
                        }
                        "row" -> {
                            if (rowCells.isNotEmpty()) {
                                out.append(rowCells.joinToString(" | ")).append('\n')
                            }
                        }
                    }
                }
                event = parser.next()
                if (out.length >= MAX_EXTRACTED_CHARS) break
            }
        }
        return out.toString().trim()
    }
}
