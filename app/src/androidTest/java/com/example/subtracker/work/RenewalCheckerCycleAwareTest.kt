package com.example.subtracker.work

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.subtracker.data.AppDatabase
import com.example.subtracker.data.Subscription
import com.example.subtracker.data.SubscriptionRepository
import com.example.subtracker.model.BillingCycle
import com.example.subtracker.stats.CurrencyConverter
import com.example.subtracker.stats.formatMoney
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Covers the gaps left by RenewalCheckWorkerTest, which only ever exercised a single
 * monthly subscription at its T-3 milestone. RenewalChecker.checkAndNotify() is called
 * directly (not via the worker) since these tests are about the cycle-aware reminder
 * logic itself, not WorkManager plumbing - see docs/DECISIONS.md, "Notification timing
 * made billing-cycle-aware".
 *
 * Not yet executed - prepared per the user's "prepare the tests, run only when I prompt"
 * request. Run with the standard connectedDebugAndroidTest task, followed by a separate
 * installDebug (see feedback_gradle_task_order memory - never combine the two).
 */
@RunWith(AndroidJUnit4::class)
class RenewalCheckerCycleAwareTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dao = AppDatabase.getInstance(context).subscriptionDao()
    private val repository = SubscriptionRepository(dao)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val insertedIds = mutableListOf<Long>()

    @Before
    fun setUp() {
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        clearAnyGroupedNotifications()
    }

    @After
    fun tearDown() = runBlocking {
        val all = repository.getAll().first()
        insertedIds.forEach { id ->
            all.firstOrNull { it.id == id }?.let { repository.delete(it) }
        }
        insertedIds.forEach { id ->
            (1L..7L).forEach { days -> notificationManager.cancel((id * 10 + days).toInt()) }
        }
        insertedIds.clear()
        clearAnyGroupedNotifications()
    }

    // Grouped notification IDs (-1000 - count) aren't tied to any single subscription's id, so
    // the per-subscription cancel loop above never touches them - a grouped notification from
    // one test (e.g. the 2-subscription "review both" case) could otherwise leak into the next
    // test that happens to post to the same id, before this class's tests set clean data. Covers
    // group sizes up to 10, far more than any test here actually uses.
    private fun clearAnyGroupedNotifications() {
        (1..10).forEach { count -> notificationManager.cancel(-1000 - count) }
    }

    private suspend fun insert(sub: Subscription): Long {
        val id = repository.save(sub)
        insertedIds.add(id)
        return id
    }

    @Test
    fun yearlySubscription_notifiesAtSevenDayMark() = runBlocking {
        val id = insert(
            Subscription(
                name = "YearlyTestSub",
                cost = 99.0,
                billingCycle = BillingCycle.YEARLY,
                renewalDate = LocalDate.now().plusDays(7)
            )
        )

        RenewalChecker.checkAndNotify(context)

        val expectedId = (id * 10 + 7).toInt()
        val hasNotification = notificationManager.activeNotifications.any { it.id == expectedId }
        assertTrue("Expected a T-7 reminder for a yearly subscription renewing in 7 days", hasNotification)
    }

    @Test
    fun yearlySubscription_doesNotNotifyAtFourDayMark() = runBlocking {
        // 4 days isn't in the yearly cascade (7, 3, 1) - regression guard against
        // accidentally reusing the monthly cascade for yearly subscriptions.
        val id = insert(
            Subscription(
                name = "YearlyTestSubOffCascade",
                cost = 99.0,
                billingCycle = BillingCycle.YEARLY,
                renewalDate = LocalDate.now().plusDays(4)
            )
        )

        RenewalChecker.checkAndNotify(context)

        val notifiedForThisSub = notificationManager.activeNotifications.any { it.id / 10 == id.toInt() }
        assertTrue("A yearly subscription renewing in 4 days should not be notified (not in the 7/3/1 cascade)", !notifiedForThisSub)
    }

    @Test
    fun multipleSubscriptionsRenewingSimultaneously_bundleIntoOneGroupedNotification() = runBlocking {
        // Locked-in design (see docs/DECISIONS.md, "Review both scroll-to-Subscriptions
        // capability"): multiple subscriptions due in the same run get ONE combined
        // notification, not one each - the same fatigue reasoning as capping each
        // subscription's own reminder cascade, applied across subscriptions instead of time.
        val monthlyId = insert(
            Subscription(
                name = "MultiMonthly",
                cost = 12.0,
                billingCycle = BillingCycle.MONTHLY,
                renewalDate = LocalDate.now().plusDays(3)
            )
        )
        val yearlyId = insert(
            Subscription(
                name = "MultiYearly",
                cost = 200.0,
                billingCycle = BillingCycle.YEARLY,
                renewalDate = LocalDate.now().plusDays(3)
            )
        )

        val dueCount = RenewalChecker.checkAndNotify(context)

        assertTrue("Expected 2 subscriptions to be due this run", dueCount == 2)
        val individualMonthlyNotified = notificationManager.activeNotifications.any { it.id == (monthlyId * 10 + 3).toInt() }
        val individualYearlyNotified = notificationManager.activeNotifications.any { it.id == (yearlyId * 10 + 3).toInt() }
        assertTrue("Should NOT fire a separate notification for the monthly subscription", !individualMonthlyNotified)
        assertTrue("Should NOT fire a separate notification for the yearly subscription", !individualYearlyNotified)

        // Grouped notification ID is derived from the group size (-1000 - count) so a
        // "review both" (2) and a "review all" (3+) can coexist without one overwriting the
        // other - see NotificationHelper.groupedNotificationId.
        val grouped = notificationManager.activeNotifications.firstOrNull { it.id == -1002 }
        assertTrue("Expected one grouped notification", grouped != null)
        val extras = grouped!!.notification.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()
        assertTrue("Grouped title should lead with the cancel action", title.contains("Cancel"))
        assertTrue("Grouped body should mention both subscriptions", text.contains("MultiMonthly") && text.contains("MultiYearly"))
    }

    @Test
    fun notificationContent_lastReminder_leadsWithCancelActionAndAnnualSaving() = runBlocking {
        val id = insert(
            Subscription(
                name = "ContentCheckSub",
                cost = 15.99,
                currency = "USD",
                billingCycle = BillingCycle.MONTHLY,
                renewalDate = LocalDate.now().plusDays(1)
            )
        )

        RenewalChecker.checkAndNotify(context)

        val expectedId = (id * 10 + 1).toInt()
        val posted = notificationManager.activeNotifications.firstOrNull { it.id == expectedId }
        assertTrue("Expected a notification for the 1-day reminder", posted != null)

        val extras = posted!!.notification.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()

        // Locked-in T-1 copy (see docs/DECISIONS.md): "Cancel X, save $Y/yr" + "Charges tomorrow".
        // The amount is converted to the device's home currency (see "Notification currency
        // matches the Dashboard"), not left in the subscription's original USD - computed here
        // via CurrencyConverter/formatMoney directly rather than hardcoded, so the test doesn't
        // silently assume a specific device locale.
        val homeCurrency = CurrencyConverter.homeCurrency()
        val expectedAnnual = formatMoney(CurrencyConverter.convert(15.99 * 12, "USD", homeCurrency), homeCurrency)
        assertTrue("Title should mention the subscription name", title.contains("ContentCheckSub"))
        assertTrue("Title should lead with the cancel action", title.contains("Cancel"))
        assertTrue("Title should show the annualized saving converted to $homeCurrency ($expectedAnnual)", title.contains(expectedAnnual))
        assertTrue("Body should say the charge is tomorrow", text.contains("tomorrow"))
    }

    @Test
    fun groupedNotification_convertsMixedCurrenciesToOneHomeCurrencyTotal() = runBlocking {
        // Two subscriptions in different original currencies - the grouped total has to be a
        // single meaningful number, which only works if both are converted to the same home
        // currency first (see docs/DECISIONS.md, "Notification currency matches the Dashboard").
        val usdId = insert(
            Subscription(
                name = "MixedCurrencyUSD",
                cost = 10.0,
                currency = "USD",
                billingCycle = BillingCycle.MONTHLY,
                renewalDate = LocalDate.now().plusDays(3)
            )
        )
        val eurId = insert(
            Subscription(
                name = "MixedCurrencyEUR",
                cost = 10.0,
                currency = "EUR",
                billingCycle = BillingCycle.MONTHLY,
                renewalDate = LocalDate.now().plusDays(3)
            )
        )

        RenewalChecker.checkAndNotify(context)

        val homeCurrency = CurrencyConverter.homeCurrency()
        val expectedTotal = CurrencyConverter.convert(10.0, "USD", homeCurrency) +
            CurrencyConverter.convert(10.0, "EUR", homeCurrency)
        val expectedTotalFormatted = formatMoney(expectedTotal, homeCurrency)

        val grouped = notificationManager.activeNotifications.firstOrNull { it.id == -1002 }
        assertTrue("Expected one grouped notification for the 2 mixed-currency subscriptions", grouped != null)
        val title = grouped!!.notification.extras.getCharSequence("android.title")?.toString().orEmpty()
        assertTrue(
            "Grouped title should show the two currencies summed into one $homeCurrency total ($expectedTotalFormatted), not just one of the original currencies",
            title.contains(expectedTotalFormatted)
        )

        // Subscription rows are cleaned up by tearDown() via insertedIds as usual; the grouped
        // notification uses a different ID scheme than the per-subscription cancel loop there,
        // so it needs its own explicit cleanup.
        notificationManager.cancel(-1002)
    }

    @Test
    fun staleRenewalDate_isRolledForwardAndStillRemindsCorrectly() = runBlocking {
        // Simulates a subscription whose stored renewalDate drifted into the past because its
        // real-world renewal day came and went while the app wasn't watching - inserted via the
        // raw dao, bypassing SubscriptionRepository.save()'s entry-time roll-forward, since that
        // fix only protects a *newly saved* past date, not one that drifts after the fact (see
        // docs/DECISIONS.md). Picks a past date that, after one monthly roll-forward, lands
        // exactly on the T-3 reminder mark.
        val today = LocalDate.now()
        val staleDate = today.plusDays(3).minusMonths(1)
        val id = dao.insert(
            Subscription(name = "DriftedSub", cost = 9.99, billingCycle = BillingCycle.MONTHLY, renewalDate = staleDate)
        )
        insertedIds.add(id)

        RenewalChecker.checkAndNotify(context)

        val stored = repository.getAll().first().first { it.id == id }
        assertEquals("Expected the stale date to be rolled forward to today + 3 days", today.plusDays(3), stored.renewalDate)

        val expectedId = (id * 10 + 3).toInt()
        val hasNotification = notificationManager.activeNotifications.any { it.id == expectedId }
        assertTrue("Expected a T-3 reminder once the stale date was corrected", hasNotification)
    }
}
