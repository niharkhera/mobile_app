package com.example.subtracker.stats

import com.example.subtracker.data.Subscription
import com.example.subtracker.model.BillingCycle

/**
 * Pure logic, no Android dependency - normalizes monthly/yearly subscriptions onto a common
 * basis, grouped by currency. Grouping (rather than one grand total) is deliberate: summing
 * a USD subscription and a EUR subscription together would produce a meaningless number.
 */
object SpendCalculator {

    fun monthlyTotal(subscriptions: List<Subscription>): Map<String, Double> =
        subscriptions.groupBy { it.currency }.mapValues { (_, subs) ->
            subs.sumOf {
                when (it.billingCycle) {
                    BillingCycle.MONTHLY -> it.cost
                    BillingCycle.YEARLY -> it.cost / 12.0
                }
            }
        }

    fun yearlyTotal(subscriptions: List<Subscription>): Map<String, Double> =
        subscriptions.groupBy { it.currency }.mapValues { (_, subs) ->
            subs.sumOf {
                when (it.billingCycle) {
                    BillingCycle.MONTHLY -> it.cost * 12.0
                    BillingCycle.YEARLY -> it.cost
                }
            }
        }

    /**
     * Same idea as [monthlyTotal], but converts every subscription into [homeCurrency] first
     * and returns a single Double instead of a per-currency map. Used by the Dashboard's
     * single-number hero (see docs/DECISIONS.md, "Multi-currency Dashboard v3") - deliberately
     * a separate function from [monthlyTotal] rather than replacing it, since the per-currency
     * version stays correct/useful on its own (no fixed-rate approximation involved).
     */
    fun monthlyTotalConverted(subscriptions: List<Subscription>, homeCurrency: String): Double =
        subscriptions.sumOf { sub ->
            val converted = CurrencyConverter.convert(sub.cost, sub.currency, homeCurrency)
            when (sub.billingCycle) {
                BillingCycle.MONTHLY -> converted
                BillingCycle.YEARLY -> converted / 12.0
            }
        }

    fun yearlyTotalConverted(subscriptions: List<Subscription>, homeCurrency: String): Double =
        subscriptions.sumOf { sub ->
            val converted = CurrencyConverter.convert(sub.cost, sub.currency, homeCurrency)
            when (sub.billingCycle) {
                BillingCycle.MONTHLY -> converted * 12.0
                BillingCycle.YEARLY -> converted
            }
        }
}
