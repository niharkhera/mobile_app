package com.example.subtracker.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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
 * Instrumented (not plain JVM) because Room needs an on-device SQLite driver.
 * Runs on a connected device/emulator via ./gradlew connectedDebugAndroidTest.
 */
@RunWith(AndroidJUnit4::class)
class SubscriptionDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: SubscriptionDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.subscriptionDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertAndGetAll_returnsInsertedSubscription() = runBlocking {
        val sub = Subscription(
            name = "Netflix",
            cost = 15.99,
            billingCycle = BillingCycle.MONTHLY,
            renewalDate = LocalDate.of(2026, 10, 13)
        )

        dao.insert(sub)
        val all = dao.getAll().first()

        assertEquals(1, all.size)
        assertEquals("Netflix", all[0].name)
        assertEquals(15.99, all[0].cost, 0.001)
        assertEquals(BillingCycle.MONTHLY, all[0].billingCycle)
        assertEquals(LocalDate.of(2026, 10, 13), all[0].renewalDate)
    }

    @Test
    fun getUpcoming_onlyReturnsSubscriptionsWithinRange() = runBlocking {
        val today = LocalDate.now()
        dao.insert(Subscription(name = "InRange", cost = 5.0, billingCycle = BillingCycle.MONTHLY, renewalDate = today.plusDays(2)))
        dao.insert(Subscription(name = "OutOfRange", cost = 5.0, billingCycle = BillingCycle.MONTHLY, renewalDate = today.plusDays(30)))

        val upcoming = dao.getUpcoming(today, today.plusDays(3))

        assertEquals(1, upcoming.size)
        assertEquals("InRange", upcoming[0].name)
    }

    @Test
    fun delete_removesSubscription() = runBlocking {
        val sub = Subscription(name = "Spotify", cost = 11.99, billingCycle = BillingCycle.MONTHLY, renewalDate = LocalDate.now())
        val id = dao.insert(sub)
        val inserted = dao.getAll().first().first { it.id == id }

        dao.delete(inserted)

        assertTrue(dao.getAll().first().isEmpty())
    }

    @Test
    fun insert_allowsTwoSubscriptionsToSameServiceWithDifferentCost() = runBlocking {
        // Scenario 3 from docs/DECISIONS.md: same service, different cost/date must NOT collide
        val date = LocalDate.of(2026, 11, 1)
        dao.insert(Subscription(name = "Netflix", cost = 9.99, billingCycle = BillingCycle.MONTHLY, renewalDate = date))
        dao.insert(Subscription(name = "Netflix", cost = 15.99, billingCycle = BillingCycle.MONTHLY, renewalDate = date))

        val all = dao.getAll().first()

        assertEquals(2, all.size)
    }

    @Test
    fun insert_allowsTwoGenuinelyIdenticalSubscriptions() = runBlocking {
        // Scenario 4: no DB-level block anymore - the app layer (confirmation dialog)
        // is what decides, not a silent constraint. Both inserts must succeed here.
        val sub = Subscription(name = "Netflix", cost = 15.99, billingCycle = BillingCycle.MONTHLY, renewalDate = LocalDate.of(2026, 11, 1))
        dao.insert(sub)
        dao.insert(sub)

        assertEquals(2, dao.getAll().first().size)
    }

    @Test
    fun findExactMatch_isCaseInsensitiveOnName() = runBlocking {
        val date = LocalDate.of(2026, 11, 1)
        dao.insert(Subscription(name = "Netflix", cost = 9.99, currency = "USD", billingCycle = BillingCycle.MONTHLY, renewalDate = date))

        val match = dao.findExactMatch("NETFLIX", 9.99, "USD", BillingCycle.MONTHLY, date)

        assertTrue("Expected a case-insensitive match", match != null)
    }

    @Test
    fun findExactMatch_returnsNullWhenNothingMatches() = runBlocking {
        dao.insert(Subscription(name = "Netflix", cost = 9.99, currency = "USD", billingCycle = BillingCycle.MONTHLY, renewalDate = LocalDate.of(2026, 11, 1)))

        val match = dao.findExactMatch("Netflix", 19.99, "USD", BillingCycle.MONTHLY, LocalDate.of(2026, 11, 1))

        assertTrue("Different cost should not match", match == null)
    }

    @Test
    fun findExactMatch_treatsDifferentCurrencyAsNotMatching() = runBlocking {
        // $15.99 and 15.99 (a different currency) are not the same amount of money.
        val date = LocalDate.of(2026, 11, 1)
        dao.insert(Subscription(name = "Netflix", cost = 15.99, currency = "USD", billingCycle = BillingCycle.MONTHLY, renewalDate = date))

        val match = dao.findExactMatch("Netflix", 15.99, "EUR", BillingCycle.MONTHLY, date)

        assertTrue("Same numeric cost but different currency must not match", match == null)
    }

    @Test
    fun getOverdue_onlyReturnsSubscriptionsWithPastRenewalDate() = runBlocking {
        val today = LocalDate.of(2026, 11, 26)
        dao.insert(Subscription(name = "Stale", cost = 9.99, billingCycle = BillingCycle.MONTHLY, renewalDate = today.minusDays(5)))
        dao.insert(Subscription(name = "Fresh", cost = 9.99, billingCycle = BillingCycle.MONTHLY, renewalDate = today.plusDays(5)))

        val overdue = dao.getOverdue(today)

        assertEquals(1, overdue.size)
        assertEquals("Stale", overdue[0].name)
    }

    @Test
    fun update_persistsTheNewRenewalDateOnTheSameRow() = runBlocking {
        val id = dao.insert(Subscription(name = "Netflix", cost = 15.99, billingCycle = BillingCycle.MONTHLY, renewalDate = LocalDate.of(2026, 10, 13)))
        val stored = dao.getAll().first().first { it.id == id }

        dao.update(stored.copy(renewalDate = LocalDate.of(2026, 12, 13)))

        val all = dao.getAll().first()
        assertEquals(1, all.size)
        assertEquals(LocalDate.of(2026, 12, 13), all[0].renewalDate)
    }
}
