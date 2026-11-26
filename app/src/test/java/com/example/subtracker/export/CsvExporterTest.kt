package com.example.subtracker.export

import com.example.subtracker.data.Subscription
import com.example.subtracker.model.BillingCycle
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CsvExporterTest {

    @Test
    fun emptyList_producesHeaderOnly() {
        val csv = CsvExporter.toCsv(emptyList())

        assertEquals("Name,Cost,Currency,Billing Cycle,Next Renewal Date\n", csv)
    }

    @Test
    fun singleSubscription_matchesSampleFormat() {
        val sub = Subscription(
            name = "Netflix",
            cost = 15.99,
            currency = "USD",
            billingCycle = BillingCycle.MONTHLY,
            renewalDate = LocalDate.of(2026, 12, 13)
        )

        val csv = CsvExporter.toCsv(listOf(sub))

        val expected = "Name,Cost,Currency,Billing Cycle,Next Renewal Date\n" +
            "Netflix,15.99,USD,Monthly,2026-12-13\n"
        assertEquals(expected, csv)
    }

    @Test
    fun yearlySubscription_labelIsCapitalized() {
        val sub = Subscription(
            name = "Amazon Prime",
            cost = 139.0,
            currency = "USD",
            billingCycle = BillingCycle.YEARLY,
            renewalDate = LocalDate.of(2027, 1, 5)
        )

        val csv = CsvExporter.toCsv(listOf(sub))

        assertEquals(
            "Name,Cost,Currency,Billing Cycle,Next Renewal Date\n" +
                "Amazon Prime,139.00,USD,Yearly,2027-01-05\n",
            csv
        )
    }

    @Test
    fun nameContainingComma_isQuoted() {
        val sub = Subscription(
            name = "Disney+, Premium",
            cost = 12.99,
            currency = "EUR",
            billingCycle = BillingCycle.MONTHLY,
            renewalDate = LocalDate.of(2026, 12, 10)
        )

        val csv = CsvExporter.toCsv(listOf(sub))

        assertEquals(
            "Name,Cost,Currency,Billing Cycle,Next Renewal Date\n" +
                "\"Disney+, Premium\",12.99,EUR,Monthly,2026-12-10\n",
            csv
        )
    }

    @Test
    fun nameContainingQuote_isEscapedByDoubling() {
        val sub = Subscription(
            name = "Bob\"s Plan",
            cost = 9.99,
            currency = "USD",
            billingCycle = BillingCycle.MONTHLY,
            renewalDate = LocalDate.of(2026, 12, 1)
        )

        val csv = CsvExporter.toCsv(listOf(sub))

        assertEquals(
            "Name,Cost,Currency,Billing Cycle,Next Renewal Date\n" +
                "\"Bob\"\"s Plan\",9.99,USD,Monthly,2026-12-01\n",
            csv
        )
    }

    @Test
    fun multipleSubscriptions_oneRowEach() {
        val subs = listOf(
            Subscription(name = "Netflix", cost = 15.99, currency = "USD", billingCycle = BillingCycle.MONTHLY, renewalDate = LocalDate.of(2026, 12, 13)),
            Subscription(name = "Spotify", cost = 11.99, currency = "USD", billingCycle = BillingCycle.MONTHLY, renewalDate = LocalDate.of(2026, 12, 1))
        )

        val csv = CsvExporter.toCsv(subs)

        assertEquals(
            "Name,Cost,Currency,Billing Cycle,Next Renewal Date\n" +
                "Netflix,15.99,USD,Monthly,2026-12-13\n" +
                "Spotify,11.99,USD,Monthly,2026-12-01\n",
            csv
        )
    }
}
