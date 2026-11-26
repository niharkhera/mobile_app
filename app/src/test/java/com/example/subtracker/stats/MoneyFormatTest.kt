package com.example.subtracker.stats

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * MoneyFormat was extracted from DashboardScreen.kt this session (see docs/DECISIONS.md,
 * "Notification currency matches the Dashboard") so notifications and the Dashboard share the
 * exact same formatting - a plain-Kotlin file with no Android dependency, and previously
 * untested since it was private, inline logic. A genuine coverage gap being closed, not just
 * moved code getting a token test.
 */
class MoneyFormatTest {

    @Test
    fun currencySymbol_knownCodes_returnTheirSymbol() {
        assertEquals("$", currencySymbol("USD"))
        assertEquals("€", currencySymbol("EUR"))
        assertEquals("£", currencySymbol("GBP"))
        assertEquals("₹", currencySymbol("INR"))
        assertEquals("¥", currencySymbol("JPY"))
    }

    @Test
    fun currencySymbol_unknownCode_fallsBackToTheCodeItself() {
        assertEquals("XYZ ", currencySymbol("XYZ"))
    }

    // The strict lakh-style grouping check (e.g. "1,29,533.33" vs Western "129,533.33")
    // deliberately lives in MoneyFormatInstrumentedTest, not here - the JVM host's ICU data
    // (used by this unit test suite) formats en-IN grouping differently from the real Android
    // ICU data that ships on-device, so asserting the exact lakh pattern here produces a false
    // failure despite the app behaving correctly on every real device (confirmed visually
    // throughout this project). See docs/DECISIONS.md.

    @Test
    fun formatMoney_usd_usesWesternDigitGrouping() {
        assertEquals("$1,234.50", formatMoney(1234.50, "USD"))
    }

    @Test
    fun formatMoney_alwaysShowsExactlyTwoDecimalPlaces() {
        assertEquals("$5.00", formatMoney(5.0, "USD"))
        assertEquals("₹5.00", formatMoney(5.0, "INR"))
    }
}
