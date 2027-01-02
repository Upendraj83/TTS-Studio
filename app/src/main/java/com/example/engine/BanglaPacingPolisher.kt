package com.example.engine

data class PolishResult(
    val polishedText: String,
    val changesCount: Int,
)

/**
 * 100% offline Bengali & English punctuation and natural breathing-pause polisher
 * for smoother, more expressive Text-to-Speech delivery.
 */
object BanglaPacingPolisher {

    private val BN_CONJUNCTIONS = listOf(
        "কিন্তু", "তবে", "কারণ", "তাই", "তখন", "এবং", "অথবা", "যখন", "তারপর", "হঠাৎ",
    )

    fun polishText(raw: String): PolishResult {
        if (raw.isBlank()) return PolishResult(raw, 0)
        var changes = 0
        var text = raw.replace("\r\n", "\n")

        // Normalize repeated dots into clean ellipsis for natural suspense pauses
        val beforeDots = text
        text = text.replace(Regex("\\.{2,}"), "…")
        if (text != beforeDots) changes++

        // Normalize spacing around Bengali dari, commas, question/exclamation marks
        val beforePunct = text
        text = text.replace(Regex("\\s+([।,!?;:])"), "$1")
        text = text.replace(Regex("([।,!?])([^\\s\\n।”\"'’])"), "$1 $2")
        text = text.replace(Regex("[ \\t]{2,}"), " ")
        if (text != beforePunct) changes++

        // Process each paragraph/line to insert gentle breath commas on very long clauses
        val polishedLines = text.lines().map { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@map ""
            var result = trimmed
            val words = result.split(Regex("\\s+"))
            if (words.size >= 16 && !result.contains(',')) {
                for (conj in BN_CONJUNCTIONS) {
                    val pat = Regex("(\\S{2,})\\s+($conj)\\s+")
                    val match = pat.find(result)
                    if (match != null && match.range.first > 18 && match.range.last < result.length - 12) {
                        result = result.replaceFirst(pat, "$1, $2 ")
                        changes++
                        break
                    }
                }
            }
            // Ensure final punctuation on longer spoken sentences
            val lastChar = result.lastOrNull()
            if (words.size >= 5 && lastChar != null && lastChar !in listOf('।', '.', '!', '?', '…', ':', '”', '"')) {
                val hasBn = result.any { it in '\u0980'..'\u09FF' }
                result += if (hasBn) "।" else "."
                changes++
            }
            result
        }

        val finalStr = polishedLines.joinToString("\n").trim()
        return PolishResult(finalStr, changes)
    }

    fun polishDialogueLines(lines: List<DialogueLine>): Pair<List<DialogueLine>, Int> {
        var totalChanges = 0
        val polished = lines.map { line ->
            val res = polishText(line.text)
            totalChanges += res.changesCount
            val t = res.polishedText
            val smartPause = when {
                t.endsWith("…") -> 750
                t.endsWith("?") -> 520
                t.endsWith("!") -> 430
                t.split(Regex("\\s+")).size >= 16 -> 540
                t.split(Regex("\\s+")).size <= 4 -> 260
                else -> 360
            }
            if (smartPause != line.pauseAfterMs) totalChanges++
            line.copy(text = t, pauseAfterMs = smartPause)
        }
        return polished to totalChanges
    }
}
