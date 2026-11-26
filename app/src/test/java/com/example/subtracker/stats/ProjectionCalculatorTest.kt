package com.example.subtracker.stats

import com.example.subtracker.model.BillingCycle
import com.example.subtracker.stats.ProjectionCalculator.ChargeSource
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ProjectionCalculatorTest {

    private val start = YearMonth.of(2026, 9)

    @Test
    fun monthlySubscription_chargesEveryProjectedMonth() {
        val sources = listOf(ChargeSource(10.0, BillingCycle.MONTHLY, LocalDate.of(2026, 9, 20)))

        val result = ProjectionCalculator.projectMonthlyCharges(sources, monthsAhead = 3, startMonth = start)

        assertEquals(listOf(10.0, 10.0, 10.0), result.map { it.amount })
    }

    @Test
    fun yearlySubscription_onlyChargesInItsRenewalMonth() {
        // Renews in January - the 5th month of a Sep-start 6-month window
        val sources = listOf(ChargeSource(120.0, BillingCycle.YEARLY, LocalDate.of(2027, 1, 5)))

        val result = ProjectionCalculator.projectMonthlyCharges(sources, monthsAhead = 6, startMonth = start)

        assertEquals(listOf(0.0, 0.0, 0.0, 0.0, 120.0, 0.0), result.map { it.amount })
    }

    @Test
    fun yearlySubscription_outsideTheWindow_neverCharges() {
        val sources = listOf(ChargeSource(120.0, BillingCycle.YEARLY, LocalDate.of(2027, 6, 1)))

        val result = ProjectionCalculator.projectMonthlyCharges(sources, monthsAhead = 6, startMonth = start)

        assertEquals(listOf(0.0, 0.0, 0.0, 0.0, 0.0, 0.0), result.map { it.amount })
    }

    @Test
    fun monthlyAndYearly_combineInTheSpikeMonth() {
        val sources = listOf(
            ChargeSource(10.0, BillingCycle.MONTHLY, LocalDate.of(2026, 10, 1)),
            ChargeSource(120.0, BillingCycle.YEARLY, LocalDate.of(2026, 10, 1))
        )

        val result = ProjectionCalculator.projectMonthlyCharges(sources, monthsAhead = 2, startMonth = start)

        assertEquals(10.0, result[0].amount, 0.001)  // Sep: monthly only
        assertEquals(130.0, result[1].amount, 0.001) // Oct: monthly + yearly spike
    }

    @Test
    fun excludingASubscription_simulatesCancellation() {
        val all = listOf(
            ChargeSource(10.0, BillingCycle.MONTHLY, LocalDate.of(2026, 9, 20)),
            ChargeSource(5.0, BillingCycle.MONTHLY, LocalDate.of(2026, 9, 20))
        )
        val withoutSecond = all.take(1)

        val fullResult = ProjectionCalculator.projectMonthlyCharges(all, monthsAhead = 1, startMonth = start)
        val simulatedResult = ProjectionCalculator.projectMonthlyCharges(withoutSecond, monthsAhead = 1, startMonth = start)

        assertEquals(15.0, fullResult[0].amount, 0.001)
        assertEquals(10.0, simulatedResult[0].amount, 0.001)
    }

    @Test
    fun emptyList_producesAllZeroMonths() {
        val result = ProjectionCalculator.projectMonthlyCharges(emptyList(), monthsAhead = 3, startMonth = start)
        assertEquals(listOf(0.0, 0.0, 0.0), result.map { it.amount })
    }
}
