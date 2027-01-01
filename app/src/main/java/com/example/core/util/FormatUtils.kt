package com.example.core.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object FormatUtils {

    const val DEFAULT_CURRENCY = "USD"
    const val DEFAULT_SYMBOL = "$"

    private val usSymbols = DecimalFormatSymbols(Locale.US)

    /**
     * Parses a user-entered decimal USD string into exact integer cents (Long).
     * Returns null if input is invalid or malformed, or empty returns 0L when allowEmpty = true.
     * Rejects negative values when allowNegative = false.
     */
    fun parseUsdToCents(raw: String, allowEmpty: Boolean = true, allowNegative: Boolean = false): Long? {
        val cleaned = raw.trim().replace(",", "").replace("$", "")
        if (cleaned.isEmpty()) return if (allowEmpty) 0L else null
        return try {
            val bd = BigDecimal(cleaned)
            if (!allowNegative && bd < BigDecimal.ZERO) return null
            // Reject more than 2 decimal places only? Actually round half-up safely OR reject > 2 decimals.
            // Let's check scale: if user types "12.345", reject or round cleanly. Rounding check ensures precision.
            val scaled = bd.setScale(2, RoundingMode.HALF_UP)
            if (scaled.compareTo(bd) != 0 && bd.scale() > 2) return null
            scaled.movePointRight(2).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    /** Formats integer cents as editable plain decimal string (e.g. 12550 -> "125.50", 0 -> "") */
    fun centsToInputString(cents: Long): String {
        if (cents == 0L) return ""
        return BigDecimal.valueOf(cents).movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY).toPlainString()
    }

    /** Formats exact integer cents as USD string using en-US locale: e.g. "$1,250.00", "+$150.00", "-$45.00" */
    fun formatUsd(cents: Long, showSign: Boolean = false): String {
        val absBd = BigDecimal.valueOf(abs(cents)).movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY)
        val df = DecimalFormat("#,##0.00", usSymbols)
        val formatted = df.format(absBd)
        return when {
            cents < 0L -> "-$DEFAULT_SYMBOL$formatted"
            showSign && cents > 0L -> "+$DEFAULT_SYMBOL$formatted"
            else -> "$DEFAULT_SYMBOL$formatted"
        }
    }

    /** Formats exact integer cents for chart labels (compact when very large, full USD otherwise) */
    fun formatChartUsd(cents: Long, showSign: Boolean = true): String {
        val absCents = abs(cents)
        val sign = when {
            cents < 0L -> "-"
            showSign && cents > 0L -> "+"
            else -> ""
        }
        return if (absCents >= 100_000_000L) { // >= $1,000,000
            val m = absCents / 100_000_000.0
            String.format(Locale.US, "%s$%.2fM", sign, m)
        } else if (absCents >= 1_000_000L) { // >= $10,000
            val k = absCents / 100_000.0
            String.format(Locale.US, "%s$%.1fk", sign, k)
        } else {
            formatUsd(cents, showSign = showSign)
        }
    }

    /** Converts a Double (e.g. from legacy backup JSON) accurately to integer cents */
    fun doubleToCents(amount: Double): Long {
        if (!amount.isFinite()) return 0L
        return BigDecimal.valueOf(amount)
            .setScale(2, RoundingMode.HALF_UP)
            .movePointRight(2)
            .longValueExact()
    }

    fun formatPercent(value: Double, decimals: Int = 1): String {
        return String.format(Locale.US, "%.${decimals}f%%", value)
    }

    fun formatPrice(price: Double?): String {
        if (price == null) return "—"
        val df = DecimalFormat("#,##0.#####", usSymbols)
        return df.format(price)
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
    }
}
