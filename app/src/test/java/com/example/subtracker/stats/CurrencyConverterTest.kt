package com.example.subtracker.stats

import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyConverterTest {

    @Test
    fun convert_sameCurrency_returnsAmountUnchanged() {
        assertEquals(50.0, CurrencyConverter.convert(50.0, "USD", "USD"), 0.001)
    }

    @Test
    fun convert_eurToUsd_usesTheFixedRate() {
        assertEquals(10.9, CurrencyConverter.convert(10.0, "EUR", "USD"), 0.001)
    }

    @Test
    fun convert_usdToEur_isTheInverseOfEurToUsd() {
        val eur = CurrencyConverter.convert(10.9, "USD", "EUR")
        assertEquals(10.0, eur, 0.001)
    }

    @Test
    fun convert_betweenTwoNonUsdCurrencies_pivotsThroughUsdCorrectly() {
        // 10 GBP -> USD -> EUR, using GBP=1.27 and EUR=1.09 fixed rates
        val expected = 10.0 * 1.27 / 1.09
        assertEquals(expected, CurrencyConverter.convert(10.0, "GBP", "EUR"), 0.001)
    }

    @Test
    fun convert_unknownCurrency_fallsBackToTreatingItAsUsd() {
        // Not a crash, not a silent zero - falls back to a 1:1 rate same as USD.
        assertEquals(10.0, CurrencyConverter.convert(10.0, "XYZ", "USD"), 0.001)
    }
}
