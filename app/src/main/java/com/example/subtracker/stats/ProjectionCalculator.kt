package com.example.subtracker.stats

import com.example.subtracker.model.BillingCycle
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pure logic, no Android dependency (same pattern as SpendCalculator). Powers the "Money
 * Leak" chart: the *actual* amount charged in each of the next few months, not an amortized
 * monthly average - a yearly subscription should show up as a spike in its renewal month,
 * not be smoothed away.
 *
 * Deliberately takes [ChargeSource] rather than a full Subscription: the caller is
 * responsible for converting each subscription's cost into one common currency first (see
 * CurrencyConverter) - mixing currencies here would silently produce a meaningless total,
 * the same trap SpendCalculator was designed to avoid.
 */
object ProjectionCalculator {

    data class ChargeSource(
        val cost: Double,
        val billingCycle: BillingCycle,
        val renewalDate: LocalDate
    )

    data class MonthCharge(val month: YearMonth, val amount: Double)

    fun projectMonthlyCharges(
        sources: List<ChargeSource>,
        monthsAhead: Int = 6,
        startMonth: YearMonth = YearMonth.now()
    ): List<MonthCharge> = (0 until monthsAhead).map { offset ->
        val month = startMonth.plusMonths(offset.toLong())
        MonthCharge(month, sources.sumOf { chargeInMonth(it, month) })
    }

    private fun chargeInMonth(source: ChargeSource, month: YearMonth): Double = when (source.billingCycle) {
        BillingCycle.MONTHLY -> source.cost
        BillingCycle.YEARLY -> if (YearMonth.from(source.renewalDate) == month) source.cost else 0.0
    }
}
