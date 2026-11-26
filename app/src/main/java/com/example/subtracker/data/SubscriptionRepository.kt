package com.example.subtracker.data

import com.example.subtracker.model.BillingCycle
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class SubscriptionRepository(private val dao: SubscriptionDao) {

    fun getAll(): Flow<List<Subscription>> = dao.getAll()

    suspend fun save(subscription: Subscription): Long = dao.insert(subscription)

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
