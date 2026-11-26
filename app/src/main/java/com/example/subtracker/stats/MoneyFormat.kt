package com.example.subtracker.stats

import java.text.NumberFormat
import java.util.Locale

/**
 * Shared with notifications (see docs/DECISIONS.md, "Notification currency matches the
 * Dashboard") so a renewal reminder shows the exact same localized amount/symbol as the
 * Dashboard hero tile, not just the subscription's original currency code.
 */
fun currencySymbol(code: String): String = when (code) {
    "USD" -> "$"
    "EUR" -> "€"
    "GBP" -> "£"
    "INR" -> "₹"
    "JPY" -> "¥"
    "AUD" -> "A$"
    "CAD" -> "C$"
    else -> "$code "
}

// INR groups digits as ...,XX,XX,XXX (lakh/crore convention), everything else groups as
// ...,XXX,XXX - a plain "%.2f" never added separators at all, which is what made the
// stress-test numbers hard to read once they grew past a few digits.
private val INR_NUMBER_FORMAT = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
}
private val DEFAULT_NUMBER_FORMAT = NumberFormat.getNumberInstance(Locale.US).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
}

fun formatMoney(amount: Double, currency: String): String {
    val formatted = if (currency == "INR") INR_NUMBER_FORMAT.format(amount) else DEFAULT_NUMBER_FORMAT.format(amount)
    return "${currencySymbol(currency)}$formatted"
}
