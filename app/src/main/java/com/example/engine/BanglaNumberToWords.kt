package com.example.engine

data class NumberConvertResult(
    val convertedText: String,
    val replacementsCount: Int,
)

/**
 * Pure-Kotlin converter transforming Bengali/ASCII numbers, currency (৳),
 * percentages (%), decimals, and common Bengali abbreviations into natural spoken words.
 */
object BanglaNumberToWords {

    private val BN_TO_ASCII = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9',
    )

    private val SMALL_WORDS = arrayOf(
        "শূন্য", "এক", "দুই", "তিন", "চার", "পাঁচ", "ছয়", "সাত", "আট", "নয়",
        "দশ", "এগারো", "বারো", "তেরো", "চৌদ্দ", "পনেরো", "ষোলো", "সতেরো", "আঠারো", "উনিশ",
        "বিশ", "একুশ", "বাইশ", "তেইশ", "চব্বিশ", "পঁচিশ", "ছাব্বিশ", "সাতাশ", "আটাশ", "উনত্রিশ",
        "ত্রিশ", "একত্রিশ", "বত্রিশ", "তেত্রিশ", "চৌত্রিশ", "পঁয়ত্রিশ", "ছত্রিশ", "সাঁইত্রিশ", "আটত্রিশ", "উনচল্লিশ",
        "চল্লিশ", "একচল্লিশ", "বিয়াল্লিশ", "তেতাল্লিশ", "চুয়াল্লিশ", "পঁয়তাল্লিশ", "ছেচল্লিশ", "সাতচল্লিশ", "আটচল্লিশ", "উনপঞ্চাশ",
        "পঞ্চাশ", "একান্ন", "বায়ান্ন", "তিপ্পান্ন", "চুয়ান্ন", "পঞ্চান্ন", "ছাপ্পান্ন", "সাতান্ন", "আটান্ন", "উনষাট",
        "ষাট", "একষট্টি", "বাষট্টি", "তেষট্টি", "চৌষট্টি", "পঁয়ষট্টি", "ছেষট্টি", "সাতষট্টি", "আটষট্টি", "উনসত্তর",
        "সত্তর", "একাত্তর", "বাহাত্তর", "তিয়াত্তর", "চুয়াত্তর", "পঁচাত্তর", "ছিয়াত্তর", "সাতাত্তর", "আটাত্তর", "উনাশি",
        "আশি", "একাশি", "বিরাশি", "তিরাশি", "চুরাশি", "পঁচাশি", "ছিয়াশি", "সাতাশি", "আটাশি", "উননব্বই",
        "নব্বই", "একানব্বই", "বিরানব্বই", "তিরানব্বই", "চুরানব্বই", "পঁচানব্বই", "ছিয়ানব্বই", "সাতানব্বই", "আটানব্বই", "নিরানব্বই",
    )

    private val ABBREVIATIONS = listOf(
        "কি.মি." to "কিলোমিটার",
        "ই.টি.সি." to "ইত্যাদি",
        "ড." to "ডক্টর ",
        "মো." to "মোহাম্মদ ",
        "মি." to "মিস্টার ",
        "খ্রি." to "খ্রিস্টাব্দ",
        "নং" to "নম্বর",
    )

    fun convertText(raw: String): NumberConvertResult {
        if (raw.isBlank()) return NumberConvertResult(raw, 0)
        var text = raw
        var count = 0

        // 1. Expand common abbreviations
        for ((abbr, full) in ABBREVIATIONS) {
            if (text.contains(abbr)) {
                text = text.replace(abbr, full)
                count++
            }
        }

        // 2. Currency: ৳৫০০ or ৳500 or Tk. 500
        val currencyRegex = Regex("(৳|টাকা\\s*)([০-৯0-9]+(?:[.,][০-৯0-9]+)?)")
        text = currencyRegex.replace(text) { m ->
            count++
            val words = convertNumberToken(m.groupValues[2].replace(",", ""))
            if (m.groupValues[1].contains("৳")) "$words টাকা" else "টাকা $words"
        }

        // 3. Percentages: ৫০% or 50%
        val percentRegex = Regex("([০-৯0-9]+(?:\\.[০-৯0-9]+)?)\\s*%")
        text = percentRegex.replace(text) { m ->
            count++
            "${convertNumberToken(m.groupValues[1])} শতাংশ"
        }

        // 4. Standalone Bengali or ASCII numbers (avoid altering script metadata tags inside [...])
        val lines = text.lines().map { line ->
            if (line.trimStart().startsWith("[") && line.contains("]:")) {
                val head = line.substringBefore("]:")
                val body = line.substringAfter("]:")
                val numRegex = Regex("[০-৯0-9]+(?:\\.[০-৯0-9]+)?")
                val convertedBody = numRegex.replace(body) { m ->
                    count++
                    convertNumberToken(m.value)
                }
                "$head]:$convertedBody"
            } else {
                val numRegex = Regex("[০-৯0-9]+(?:\\.[০-৯0-9]+)?")
                numRegex.replace(line) { m ->
                    count++
                    convertNumberToken(m.value)
                }
            }
        }

        return NumberConvertResult(lines.joinToString("\n"), count)
    }

    fun convertNumberToken(token: String): String {
        val ascii = token.map { BN_TO_ASCII[it] ?: it }.joinToString("")
        if (ascii.contains('.')) {
            val parts = ascii.split('.')
            val intPart = parts.getOrNull(0)?.toLongOrNull() ?: 0L
            val fracDigits = parts.getOrNull(1).orEmpty()
                .mapNotNull { it.digitToIntOrNull()?.let { d -> SMALL_WORDS[d] } }
                .joinToString(" ")
            return if (fracDigits.isNotEmpty()) "${longToBangla(intPart)} দশমিক $fracDigits"
            else longToBangla(intPart)
        }
        val num = ascii.toLongOrNull() ?: return token
        return longToBangla(num)
    }

    private fun longToBangla(value: Long): String {
        if (value == 0L) return SMALL_WORDS[0]
        if (value < 0L) return "মাইনাস ${longToBangla(-value)}"
        if (value < 100L) return SMALL_WORDS[value.toInt()]
        if (value > 9_999_999_99L) return value.toString()

        var n = value
        val sb = StringBuilder()

        fun appendChunk(unitValue: Long, unitWord: String) {
            if (n >= unitValue) {
                val q = n / unitValue
                n %= unitValue
                if (sb.isNotEmpty()) sb.append(' ')
                sb.append(longToBangla(q)).append(' ').append(unitWord)
            }
        }

        appendChunk(10_000_000L, "কোটি")
        appendChunk(100_000L, "লক্ষ")
        appendChunk(1_000L, "হাজার")
        appendChunk(100L, "শত")

        if (n > 0L) {
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(SMALL_WORDS[n.toInt()])
        }
        return sb.toString()
    }
}
