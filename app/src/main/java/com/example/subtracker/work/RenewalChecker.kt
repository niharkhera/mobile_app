package com.example.subtracker.work

import android.content.Context
import com.example.subtracker.data.AppDatabase
import com.example.subtracker.data.SubscriptionRepository
import com.example.subtracker.model.BillingCycle
import com.example.subtracker.widget.updateDeSubWidget
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * The actual check-and-notify logic, shared by the daily background worker
 * (RenewalCheckWorker, via WorkManager) and the "test now" button in the UI
 * (which calls this directly - WorkManager has no easy way to report an
 * immediate result back to a Composable, and doesn't need to for that case).
 *
 * Reminder cascade is billing-cycle-aware (see docs/DECISIONS.md, "Notification timing") -
 * a monthly charge was just paid ~4 weeks ago and is fresh in mind, so a short T-3/T-1
 * cascade is enough; a yearly charge is easy to have genuinely forgotten about after 11
 * months, so it gets an earlier T-7 heads-up too, the same reasoning domain registrars and
 * other annual-renewal services use.
 */
object RenewalChecker {

    private val MONTHLY_REMINDER_DAYS = setOf(3L, 1L)
    private val YEARLY_REMINDER_DAYS = setOf(7L, 3L, 1L)
    private val MAX_LOOKAHEAD_DAYS = maxOf(MONTHLY_REMINDER_DAYS.max(), YEARLY_REMINDER_DAYS.max()).toInt()

    /**
     * Returns how many subscriptions had a reminder due this run. A single due subscription
     * gets its own tiered notification (see NotificationHelper); more than one are bundled into
     * a single grouped notification instead of N separate ones - see docs/DECISIONS.md
     * ("Review both scroll-to-Subscriptions capability" and the notification psychology rounds)
     * - the same fatigue reasoning that already caps each subscription's own cascade at 3 pings.
     */
    suspend fun checkAndNotify(context: Context): Int {
        val repository = SubscriptionRepository(
            AppDatabase.getInstance(context).subscriptionDao()
        )
        val today = LocalDate.now()
        // Self-heal any subscription whose stored renewalDate has drifted into the past since
        // the last run (its real-world renewal day came and went) before computing who's due -
        // otherwise it would silently stop getting reminders forever (see SubscriptionRepository).
        repository.advanceOverdueRenewalDates(today)
        // Keeps the widget's "renews in N days" line correct day-to-day even with no user
        // action - self-healed dates above would otherwise go stale on the home screen too.
        updateDeSubWidget(context)
        val upcoming = repository.getUpcomingRenewals(withinDays = MAX_LOOKAHEAD_DAYS)
        // Fetched once for the notification's large-icon color, so it matches the exact same
        // index-based BadgeHues assignment the Dashboard uses (see docs/DECISIONS.md) - not
        // just the upcoming subset, or a subscription's badge color would shift depending on
        // how many others happen to be renewing soon.
        val allSubscriptions = repository.getAll().first()

        val due = upcoming.filter { subscription ->
            val daysUntil = ChronoUnit.DAYS.between(today, subscription.renewalDate)
            val reminderDays = when (subscription.billingCycle) {
                BillingCycle.MONTHLY -> MONTHLY_REMINDER_DAYS
                BillingCycle.YEARLY -> YEARLY_REMINDER_DAYS
            }
            daysUntil in reminderDays
        }

        when {
            due.isEmpty() -> return 0
            due.size == 1 -> {
                val subscription = due.first()
                val daysUntil = ChronoUnit.DAYS.between(today, subscription.renewalDate)
                notifyRenewal(context, subscription, daysUntil, allSubscriptions)
            }
            else -> notifyGroupedRenewal(context, due, allSubscriptions)
        }
        return due.size
    }
}
