package com.example.subtracker.work

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.subtracker.data.AppDatabase
import com.example.subtracker.data.Subscription
import com.example.subtracker.data.SubscriptionRepository
import com.example.subtracker.model.BillingCycle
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
 * Uses WorkManager's official TestListenableWorkerBuilder instead of waiting for the
 * real daily schedule - runs the worker's doWork() directly against the app's real
 * database (this project has no separate test database for the worker, see
 * docs/DECISIONS.md), so the test cleans up its own row afterward.
 *
 * POST_NOTIFICATIONS is granted programmatically in setUp() via UiAutomation - every
 * `connectedDebugAndroidTest` run reinstalls the app fresh, which resets any manually
 * granted permission, so relying on a one-time manual grant was a recurring source of
 * false failures. Granting it in-test makes this reliable across every run.
 */
@RunWith(AndroidJUnit4::class)
class RenewalCheckWorkerTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val repository = SubscriptionRepository(AppDatabase.getInstance(context).subscriptionDao())
    private var insertedId: Long = -1

    @Before
    fun setUp() = runBlocking {
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)

        insertedId = repository.save(
            Subscription(
                name = "TestWorkerSub",
                cost = 9.99,
                billingCycle = BillingCycle.MONTHLY,
                renewalDate = LocalDate.now().plusDays(3)
            )
        )
    }

    @After
    fun tearDown() = runBlocking {
        val inserted = repository.getAll().first().firstOrNull { it.id == insertedId }
        if (inserted != null) {
            repository.delete(inserted)
        }
    }

    @Test
    fun doWork_succeedsAndNotifiesForSubscriptionRenewingIn3Days() = runBlocking {
        val worker = TestListenableWorkerBuilder<RenewalCheckWorker>(context).build()

        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.success(), result)

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val expectedId = (insertedId * 10 + 3).toInt()
        val hasNotification = notificationManager.activeNotifications.any { it.id == expectedId }
        assertTrue("Expected a notification for the 3-day reminder (check POST_NOTIFICATIONS is granted)", hasNotification)
    }
}
