package com.example.subtracker.parser

import com.example.subtracker.model.BillingCycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Only the keyword-matching part of SubscriptionParser is covered here (extractName,
 * extractBillingCycle) - both are plain deterministic string logic with no Android
 * dependency, so they run fast in a JVM unit test.
 *
 * The ML Kit Entity Extraction part (date/money, inside parse()) needs Google Play
 * Services and an on-device model download - it cannot run in a plain JVM test.
 * That path is instead covered by manual on-device testing (see Planning step 15:
 * hand-labeled precision/recall check on real screenshots).
 */
class SubscriptionParserTest {

    private val parser = SubscriptionParser()

    @Test
    fun `extractName finds a known service inside a labeled card style text`() {
        val text = "NETFLIX\nSubscription confirmed\nPlan\nPremium (4K)\nPrice\n\$15.99"

        assertEquals("Netflix", parser.extractName(text))
    }

    @Test
    fun `extractName finds a known service inside a natural sentence`() {
        val text = "Your Spotify Premium plan renews on Oct 20, 2026."

        assertEquals("Spotify", parser.extractName(text))
    }

    @Test
    fun `extractName returns null for an unknown or fictional service`() {
        val text = "Your BloBlo Premium plan renews on Oct 20, 2026."

        assertNull(parser.extractName(text))
    }

    @Test
    fun `extractBillingCycle detects monthly`() {
        assertEquals(BillingCycle.MONTHLY, parser.extractBillingCycle("Billed monthly."))
    }

    @Test
    fun `extractBillingCycle detects yearly and annual`() {
        assertEquals(BillingCycle.YEARLY, parser.extractBillingCycle("Renews yearly."))
        assertEquals(BillingCycle.YEARLY, parser.extractBillingCycle("Billed on an annual basis."))
    }

    @Test
    fun `extractBillingCycle returns null when no cycle keyword is present`() {
        assertNull(parser.extractBillingCycle("Random unrelated text."))
    }

    @Test
    fun `normalizeCurrency maps common symbols to ISO codes`() {
        assertEquals("USD", parser.normalizeCurrency("$"))
        assertEquals("EUR", parser.normalizeCurrency("€"))
        assertEquals("GBP", parser.normalizeCurrency("£"))
        assertEquals("INR", parser.normalizeCurrency("₹"))
    }

    @Test
    fun `normalizeCurrency passes through an already-valid code`() {
        assertEquals("EUR", parser.normalizeCurrency("EUR"))
    }

    @Test
    fun `normalizeCurrency defaults to USD when nothing was found`() {
        assertEquals("USD", parser.normalizeCurrency(null))
        assertEquals("USD", parser.normalizeCurrency(""))
    }

    @Test
    fun `extractRupeeAmount finds a rupee-symbol amount with thousands separator`() {
        assertEquals(15000.00, parser.extractRupeeAmount("Price\n₹15,000.00"))
    }

    @Test
    fun `extractRupeeAmount finds an Rs- prefixed amount`() {
        assertEquals(3200.0, parser.extractRupeeAmount("Price\nRs. 3200"))
    }

    @Test
    fun `extractRupeeAmount returns null when no rupee marker is present`() {
        assertNull(parser.extractRupeeAmount("Price\n\$11.99"))
    }

    @Test
    fun `extractRupeeAmount catches ML Kit OCR misreading the rupee glyph as a line-start R`() {
        assertEquals(45000.0, parser.extractRupeeAmount("Price\nR45,000.00"))
    }
}
