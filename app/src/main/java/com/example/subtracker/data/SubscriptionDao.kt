package com.example.subtracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.subtracker.model.BillingCycle
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface SubscriptionDao {
    @Insert
    suspend fun insert(subscription: Subscription): Long

    // Used to self-heal a subscription whose renewalDate has fallen into the past because
    // its real-world renewal date came and went while the app wasn't watching (see
    // SubscriptionRepository.advanceOverdueRenewalDates) - id is already set, so this is a
    // genuine update, never a new row.
    @Update
    suspend fun update(subscription: Subscription)

    @Query("SELECT * FROM subscriptions ORDER BY renewalDate ASC")
    fun getAll(): Flow<List<Subscription>>

    @Query("SELECT * FROM subscriptions WHERE renewalDate < :today")
    suspend fun getOverdue(today: LocalDate): List<Subscription>

    @Query("SELECT * FROM subscriptions WHERE renewalDate BETWEEN :from AND :to ORDER BY renewalDate ASC")
    suspend fun getUpcoming(from: LocalDate, to: LocalDate): List<Subscription>

    // name comparison respects the column's NOCASE collation automatically. Currency is part
    // of the match - $15.99 and 15.99 (a different currency) are not the same amount of money.
    @Query(
        "SELECT * FROM subscriptions WHERE name = :name AND cost = :cost AND currency = :currency " +
            "AND billingCycle = :billingCycle AND renewalDate = :renewalDate LIMIT 1"
    )
    suspend fun findExactMatch(
        name: String,
        cost: Double,
        currency: String,
        billingCycle: BillingCycle,
        renewalDate: LocalDate
    ): Subscription?

    @Delete
    suspend fun delete(subscription: Subscription)
}
