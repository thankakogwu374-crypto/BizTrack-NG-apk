package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object CurrencyFormatter {

    private val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    private val decimalFormat = DecimalFormat("#,##0.00", symbols)
    private val wholeFormat = DecimalFormat("#,##0", symbols)

    fun formatKobo(
        kobo: Long,
        currencySymbol: String = "₦",
        showDecimals: Boolean = true
    ): String {
        val isNegative = kobo < 0
        val absKobo = kotlin.math.abs(kobo)
        val naira = BigDecimal(absKobo).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        val formatted = if (showDecimals) {
            decimalFormat.format(naira)
        } else {
            wholeFormat.format(naira.setScale(0, RoundingMode.HALF_UP))
        }
        return if (isNegative) "-$currencySymbol$formatted" else "$currencySymbol$formatted"
    }

    fun formatKoboCompact(kobo: Long, currencySymbol: String = "₦"): String {
        val absKobo = kotlin.math.abs(kobo)
        val prefix = if (kobo < 0) "-" else ""
        val naira = absKobo / 100.0
        return when {
            naira >= 1_000_000_000 -> String.format(Locale.US, "%s%s%.2fB", prefix, currencySymbol, naira / 1_000_000_000.0)
            naira >= 1_000_000 -> String.format(Locale.US, "%s%s%.2fM", prefix, currencySymbol, naira / 1_000_000.0)
            else -> formatKobo(kobo, currencySymbol, showDecimals = absKobo % 100L != 0L)
        }
    }

    /**
     * Parses a user-entered Naira string (e.g. "1500", "1,500.50") into exact integer kobo.
     * Returns null if invalid or negative.
     */
    fun parseNairaToKobo(input: String): Long? {
        val cleaned = input.trim().replace(",", "").replace("₦", "").trim()
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            if (bd < BigDecimal.ZERO) return null
            val koboBd = bd.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP)
            koboBd.longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun koboToEditableString(kobo: Long): String {
        val bd = BigDecimal(kobo).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        return if (kobo % 100L == 0L) {
            bd.toBigInteger().toString()
        } else {
            bd.toPlainString()
        }
    }
}
