package com.example.subtracker.data

import com.example.subtracker.model.BillingCycle
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class SubscriptionRepository(private val dao: SubscriptionDao) {

    fun getAll(): Flow<List<Subscription>> = dao.getAll()

    suspend fun save(subscription: Subscription): Long = dao.insert(subscription.withFutureRenewalDate())

    // The one-time roll-forward in save() only protects a subscription at the moment it's
    // entered. A subscription saved with a correct future date still drifts into the past
    // once its real-world renewal day arrives and goes by - nothing else advances it, so the
    // Dashboard's Subscriptions ledger would show a stale date forever and RenewalChecker
    // would stop reminding for it (see docs/DECISIONS.md). Called once per RenewalChecker run
    // (the app's existing daily "tick") rather than on every ledger read, so a stored date is
    // corrected at most once a day, not on every recomposition.
    suspend fun advanceOverdueRenewalDates(today: LocalDate = LocalDate.now()) {
        dao.getOverdue(today).forEach { subscription ->
            dao.update(subscription.withFutureRenewalDate(today))
        }
    }

    suspend fun findExactMatch(
        name: String,
        cost: Double,
        currency: String,
        billingCycle: BillingCycle,
        renewalDate: LocalDate
    ): Subscription? = dao.findExactMatch(name, cost, currency, billingCycle, renewalDate)

    suspend fun getUpcomingRenewals(withinDays: Int): List<Subscription> {
        val today = LocalDate.now()
        return dao.getUpcoming(today, today.plusDays(withinDays.toLong()))
    }

    suspend fun getUpcomingRenewalsOn(date: LocalDate): List<Subscription> =
        dao.getUpcoming(date, date)

    suspend fun delete(subscription: Subscription) = dao.delete(subscription)
}
