package com.example.subtracker.stats

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Covers the one part of MoneyFormat that genuinely differs between the JVM unit-test host and
 * a real Android device: en-IN lakh-style digit grouping. MoneyFormatTest (JVM) found this the
 * hard way - the host JVM's ICU data groups 129533.33 as "129,533.33", while real Android
 * devices (confirmed visually throughout this project, e.g. the Dashboard hero tile) correctly
 * group it as "1,29,533.33". Same code, same locale tag, different ICU data per environment -
 * so this specific assertion has to run on-device to mean anything.
 */
class MoneyFormatInstrumentedTest {

    @Test
    fun formatMoney_inr_usesLakhStyleDigitGroupingOnRealAndroidIcu() {
        assertEquals("₹1,29,533.33", formatMoney(129533.33, "INR"))
    }

    @Test
    fun formatMoney_inr_crorePlusAmount_alsoUsesLakhStyleGrouping() {
        // 1 crore + change - a second, larger data point on the same grouping rule.
        assertEquals("₹1,00,00,000.00", formatMoney(10000000.0, "INR"))
    }
}
