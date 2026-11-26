package com.example.subtracker.data

import com.example.subtracker.model.BillingCycle
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SubscriptionTest {

    private val today = LocalDate.of(2026, 11, 26)

    @Test
    fun monthly_pastDate_rollsForwardToNextFutureMonth() {
        val result = nextFutureRenewalDate(LocalDate.of(2026, 10, 13), BillingCycle.MONTHLY, today)

        assertEquals(LocalDate.of(2026, 12, 13), result)
    }

    @Test
    fun monthly_farInThePast_rollsForwardThroughMultipleMonths() {
        val result = nextFutureRenewalDate(LocalDate.of(2026, 6, 1), BillingCycle.MONTHLY, today)

        assertEquals(LocalDate.of(2026, 12, 1), result)
    }

    @Test
    fun yearly_pastDate_rollsForwardOneYear() {
        val result = nextFutureRenewalDate(LocalDate.of(2026, 10, 13), BillingCycle.YEARLY, today)

        assertEquals(LocalDate.of(2027, 10, 13), result)
    }

    @Test
    fun futureDate_isUnchanged() {
        val result = nextFutureRenewalDate(LocalDate.of(2026, 12, 13), BillingCycle.MONTHLY, today)

        assertEquals(LocalDate.of(2026, 12, 13), result)
    }

    @Test
    fun todayExactly_isUnchanged() {
        val result = nextFutureRenewalDate(today, BillingCycle.MONTHLY, today)

        assertEquals(today, result)
    }

    @Test
    fun subscriptionExtension_copiesOnlyWhenDateChanges() {
        val pastSub = Subscription(
            name = "Netflix",
            cost = 15.99,
            billingCycle = BillingCycle.MONTHLY,
            renewalDate = LocalDate.of(2026, 10, 13)
        )

        val rolled = pastSub.withFutureRenewalDate(today)

        assertEquals(LocalDate.of(2026, 12, 13), rolled.renewalDate)
        assertEquals(pastSub.name, rolled.name)
    }
}
