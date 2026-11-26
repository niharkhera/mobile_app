package com.example.subtracker.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.subtracker.model.BillingCycle
import java.time.Instant
import java.time.LocalDate

// No DB-level uniqueness constraint (see docs/DECISIONS.md, "Duplicate handling v2") - an
// identical row can be a real accidental duplicate OR a genuinely separate subscription
// (e.g. two family members' identical plans), and the data alone can't tell those apart.
// That decision now lives in application code (SubscriptionRepository.findExactMatch +
// a user confirmation dialog), not a silent DB constraint.
@Entity(tableName = "subscriptions")
data class Subscription(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    // NOCASE so "Netflix"/"netflix"/"NETFLIX" count as the same value when checking for a
    // match, while still storing/displaying whatever casing was actually typed.
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val cost: Double,
    val currency: String = "USD",
    val billingCycle: BillingCycle,
    val renewalDate: LocalDate,
    val sourceImagePath: String? = null,
    val createdAt: String = Instant.now().toString()
)

// A screenshot (OCR'd or typed in manually) can carry a renewalDate that's already in the
// past - e.g. scanning an old confirmation email. Saved as-is, that subscription would never
// trigger a reminder again: RenewalChecker only fires for daysUntil in {1,3,7}, which a
// negative daysUntil never matches. Rolling forward by whole billing-cycle increments finds
// the next real occurrence of the same renewal day instead of guessing a new one.
//
// Exposed as a plain (LocalDate, BillingCycle) function - not just a Subscription extension -
// because SubscriptionViewModel.confirmAndSave must normalize the date *before* calling
// findExactMatch(), not just before the final insert. Normalizing only at insert time would
// leave the duplicate-detection query searching for the original (pre-roll-forward) date,
// so re-scanning the same old screenshot a second time would silently create a duplicate row
// instead of finding the first one.
fun nextFutureRenewalDate(
    renewalDate: LocalDate,
    billingCycle: BillingCycle,
    today: LocalDate = LocalDate.now()
): LocalDate {
    var next = renewalDate
    while (next.isBefore(today)) {
        next = when (billingCycle) {
            BillingCycle.MONTHLY -> next.plusMonths(1)
            BillingCycle.YEARLY -> next.plusYears(1)
        }
    }
    return next
}

fun Subscription.withFutureRenewalDate(today: LocalDate = LocalDate.now()): Subscription {
    val next = nextFutureRenewalDate(renewalDate, billingCycle, today)
    return if (next == renewalDate) this else copy(renewalDate = next)
}
