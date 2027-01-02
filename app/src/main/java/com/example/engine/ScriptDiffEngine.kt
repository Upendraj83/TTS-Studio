package com.example.engine

enum class DiffLineType {
    UNCHANGED,
    ADDED,
    REMOVED,
}

data class DiffLineItem(
    val type: DiffLineType,
    val lineNumber: Int,
    val text: String,
)

data class ScriptDiffReport(
    val lines: List<DiffLineItem>,
    val addedLines: Int,
    val removedLines: Int,
    val unchangedLines: Int,
    val wordDelta: Int,
    val similarityPercent: Int,
)

/**
 * Pure-Kotlin line-level LCS diff engine for comparing original vs polished/edited scripts.
 */
object ScriptDiffEngine {

    fun compare(original: String, revised: String): ScriptDiffReport {
        val oldLines = normalizeLines(original)
        val newLines = normalizeLines(revised)

        val n = oldLines.size
        val m = newLines.size
        val dp = Array(n + 1) { IntArray(m + 1) }

        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (oldLines[i] == newLines[j]) {
                    dp[i + 1][j + 1] + 1
                } else {
                    maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }

        val items = mutableListOf<DiffLineItem>()
        var i = 0
        var j = 0
        var added = 0
        var removed = 0
        var unchanged = 0

        while (i < n && j < m) {
            when {
                oldLines[i] == newLines[j] -> {
                    items += DiffLineItem(DiffLineType.UNCHANGED, j + 1, newLines[j])
                    unchanged++
                    i++
                    j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    items += DiffLineItem(DiffLineType.REMOVED, i + 1, oldLines[i])
                    removed++
                    i++
                }
                else -> {
                    items += DiffLineItem(DiffLineType.ADDED, j + 1, newLines[j])
                    added++
                    j++
                }
            }
        }
        while (i < n) {
            items += DiffLineItem(DiffLineType.REMOVED, i + 1, oldLines[i])
            removed++
            i++
        }
        while (j < m) {
            items += DiffLineItem(DiffLineType.ADDED, j + 1, newLines[j])
            added++
            j++
        }

        val oldWords = original.split(Regex("\\s+")).count { it.isNotBlank() }
        val newWords = revised.split(Regex("\\s+")).count { it.isNotBlank() }
        val maxLines = maxOf(n, m).coerceAtLeast(1)
        val sim = ((unchanged.toFloat() / maxLines) * 100f).toInt().coerceIn(0, 100)

        return ScriptDiffReport(
            lines = items,
            addedLines = added,
            removedLines = removed,
            unchangedLines = unchanged,
            wordDelta = newWords - oldWords,
            similarityPercent = if (oldLines.isEmpty() && newLines.isEmpty()) 100 else sim,
        )
    }

    private fun normalizeLines(text: String): List<String> =
        if (text.isBlank()) emptyList() else text.replace("\r\n", "\n").split("\n")
}
