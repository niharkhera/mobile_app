package com.example.subtracker.stats

import java.util.Currency
import java.util.Locale

/**
 * Fixed, bundled exchange-rate snapshot - no network call, ever (see docs/DECISIONS.md,
 * "Multi-currency Dashboard v3"). Rates drift from real-world values over time; this table
 * is meant to be manually refreshed every 3-6 months, not treated as write-once.
 *
 * Each value is "how many USD is 1 unit of this currency worth" - using USD as a pivot lets
 * us convert between any two of these currencies without hardcoding every pair.
 *
 * Last updated: 2026-09 (approximate, illustrative rates for a student project - not a
 * source of financial truth).
 */
object CurrencyConverter {

    private val RATE_TO_USD = mapOf(
        "USD" to 1.0,
        "EUR" to 1.09,
        "GBP" to 1.27,
        "INR" to 0.012,
        "JPY" to 0.0067,
        "AUD" to 0.66,
        "CAD" to 0.74
    )

    /** Converts [amount] from one currency code to another using the fixed snapshot table. */
    fun convert(amount: Double, from: String, to: String): Double {
        if (from == to) return amount
        val fromRate = RATE_TO_USD[from] ?: 1.0
        val toRate = RATE_TO_USD[to] ?: 1.0
        return amount * fromRate / toRate
    }

    /**
     * The currency this device's locale uses, falling back to USD if the locale's currency
     * isn't one we have a rate for (or can't be determined at all).
     */
    fun homeCurrency(): String = try {
        val code = Currency.getInstance(Locale.getDefault()).currencyCode
        if (RATE_TO_USD.containsKey(code)) code else "USD"
    } catch (e: IllegalArgumentException) {
        "USD"
    }
}
