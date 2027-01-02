package com.example.engine

import java.util.Locale
import kotlin.math.roundToInt

enum class QuoteCurrency(val symbol: String, val label: String) {
    BDT("৳", "BDT (৳)"),
    USD("$", "USD ($)"),
}

enum class QuoteRateMode(val label: String) {
    PER_WORD("Per Word"),
    PER_MINUTE("Per Minute"),
    FLAT("Flat Fee"),
}

enum class UsageRightsTier(val label: String, val multiplier: Float) {
    PERSONAL("Personal / Demo", 1.0f),
    SOCIAL("Social / Reels", 1.25f),
    YOUTUBE("YouTube Monetized", 1.4f),
    WEB_AD("Paid Web Ad", 1.75f),
    BROADCAST("TV / Radio Broadcast", 2.4f),
    FULL_BUYOUT("Full Commercial Buyout", 3.0f),
}

data class VoiceQuoteResult(
    val wordCount: Int,
    val estimatedMinutes: Float,
    val baseAmount: Float,
    val usageFee: Float,
    val rushFee: Float,
    val totalAmount: Float,
    val currency: QuoteCurrency,
    val formattedSummary: String,
)

/**
 * Pure-Kotlin freelance voice-over quotation & rate-card calculator.
 */
object VoiceQuoteCalculator {

    fun calculate(
        scriptText: String,
        rateAmount: Float,
        rateMode: QuoteRateMode,
        usageTier: UsageRightsTier,
        currency: QuoteCurrency,
        rushDelivery: Boolean,
        projectName: String = "Voice-Over Project",
        clientName: String = "",
    ): VoiceQuoteResult {
        val read = ReadTimeCalculator.analyze(scriptText, ReadTimeCalculator.WPM_NORMAL, 60)
        val minutes = (read.normalSeconds / 60f).coerceAtLeast(0.25f)
        val safeRate = rateAmount.coerceAtLeast(0f)

        val base = when (rateMode) {
            QuoteRateMode.PER_WORD -> read.wordCount * safeRate
            QuoteRateMode.PER_MINUTE -> minutes * safeRate
            QuoteRateMode.FLAT -> safeRate
        }
        val usageFee = base * (usageTier.multiplier - 1f)
        val rushFee = if (rushDelivery) (base + usageFee) * 0.30f else 0f
        val total = (base + usageFee + rushFee).roundToInt().toFloat()

        val summary = buildString {
            appendLine("=== VOICE-OVER QUOTATION ===")
            appendLine("Project: ${projectName.ifBlank { "Voice-Over Project" }}")
            if (clientName.isNotBlank()) appendLine("Client: $clientName")
            appendLine("Words: ${read.wordCount}  |  Est. Length: ${ReadTimeCalculator.formatDuration(read.normalSeconds)}")
            appendLine("Rate Basis: ${rateMode.label} (${currency.symbol}${fmt(safeRate)})")
            appendLine("Usage Rights: ${usageTier.label} (${usageTier.multiplier}x)")
            appendLine("------------------------------")
            appendLine("Base Fee: ${currency.symbol}${fmt(base)}")
            if (usageFee > 0f) appendLine("Usage Licensing: +${currency.symbol}${fmt(usageFee)}")
            if (rushFee > 0f) appendLine("Rush Delivery (+30%): +${currency.symbol}${fmt(rushFee)}")
            appendLine("TOTAL ESTIMATE: ${currency.symbol}${fmt(total)}")
            appendLine("Format: Mastered WAV (24kHz/16-bit) + Optional SRT/VTT")
        }.trim()

        return VoiceQuoteResult(
            wordCount = read.wordCount,
            estimatedMinutes = minutes,
            baseAmount = base,
            usageFee = usageFee,
            rushFee = rushFee,
            totalAmount = total,
            currency = currency,
            formattedSummary = summary,
        )
    }

    private fun fmt(v: Float): String = String.format(Locale.US, "%,.0f", v)
}
