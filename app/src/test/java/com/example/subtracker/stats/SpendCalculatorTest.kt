package com.example.subtracker.stats

import com.example.subtracker.data.Subscription
import com.example.subtracker.model.BillingCycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SpendCalculatorTest {

    private fun sub(cost: Double, cycle: BillingCycle, currency: String = "USD") = Subscription(
        name = "Test",
        cost = cost,
        currency = currency,
        billingCycle = cycle,
        renewalDate = LocalDate.now()
    )

    @Test
    fun monthlyTotal_sumsMonthlySubscriptionsDirectly() {
        val subs = listOf(sub(9.99, BillingCycle.MONTHLY), sub(15.99, BillingCycle.MONTHLY))

        assertEquals(25.98, SpendCalculator.monthlyTotal(subs)["USD"]!!, 0.001)
    }

    @Test
    fun monthlyTotal_dividesYearlySubscriptionsByTwelve() {
        val subs = listOf(sub(120.0, BillingCycle.YEARLY))

        assertEquals(10.0, SpendCalculator.monthlyTotal(subs)["USD"]!!, 0.001)
    }

    @Test
    fun monthlyTotal_mixesMonthlyAndYearlyCorrectly() {
        val subs = listOf(sub(10.0, BillingCycle.MONTHLY), sub(120.0, BillingCycle.YEARLY))

        assertEquals(20.0, SpendCalculator.monthlyTotal(subs)["USD"]!!, 0.001)
    }

    @Test
    fun yearlyTotal_multipliesMonthlySubscriptionsByTwelve() {
        val subs = listOf(sub(10.0, BillingCycle.MONTHLY))

        assertEquals(120.0, SpendCalculator.yearlyTotal(subs)["USD"]!!, 0.001)
    }

    @Test
    fun yearlyTotal_sumsYearlySubscriptionsDirectly() {
        val subs = listOf(sub(99.0, BillingCycle.YEARLY))

        assertEquals(99.0, SpendCalculator.yearlyTotal(subs)["USD"]!!, 0.001)
    }

    @Test
    fun totals_areEmptyForEmptyList() {
        assertTrue(SpendCalculator.monthlyTotal(emptyList()).isEmpty())
        assertTrue(SpendCalculator.yearlyTotal(emptyList()).isEmpty())
    }

    @Test
    fun totals_areKeptSeparatePerCurrency_neverSummedTogether() {
        val subs = listOf(
            sub(10.0, BillingCycle.MONTHLY, currency = "USD"),
            sub(20.0, BillingCycle.MONTHLY, currency = "EUR")
        )

        val monthly = SpendCalculator.monthlyTotal(subs)

        assertEquals(2, monthly.size)
        assertEquals(10.0, monthly["USD"]!!, 0.001)
        assertEquals(20.0, monthly["EUR"]!!, 0.001)
    }

    @Test
    fun monthlyTotalConverted_sumsAllCurrenciesIntoOneNumber() {
        val subs = listOf(
            sub(10.0, BillingCycle.MONTHLY, currency = "USD"),
            sub(10.0, BillingCycle.MONTHLY, currency = "USD")
        )

        assertEquals(20.0, SpendCalculator.monthlyTotalConverted(subs, "USD"), 0.001)
    }

    @Test
    fun monthlyTotalConverted_convertsForeignCurrencyBeforeSumming() {
        val subs = listOf(sub(10.0, BillingCycle.MONTHLY, currency = "EUR"))

        // 10 EUR -> USD using the fixed 1 EUR = 1.09 USD snapshot rate
        assertEquals(10.9, SpendCalculator.monthlyTotalConverted(subs, "USD"), 0.001)
    }

    @Test
    fun yearlyTotalConverted_matchesTwelveTimesMonthlyForAMonthlySub() {
        val subs = listOf(sub(10.0, BillingCycle.MONTHLY, currency = "USD"))

        assertEquals(120.0, SpendCalculator.yearlyTotalConverted(subs, "USD"), 0.001)
    }
}
