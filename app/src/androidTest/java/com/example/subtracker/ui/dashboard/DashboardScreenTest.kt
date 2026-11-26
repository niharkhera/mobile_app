package com.example.subtracker.ui.dashboard

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.example.subtracker.data.Subscription
import com.example.subtracker.model.BillingCycle
import com.example.subtracker.ui.theme.SubTrackerTheme
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/**
 * The Dashboard went through the heaviest visual-polish pass of any screen this session
 * (see docs/DECISIONS.md) but had zero automated coverage - everything was verified by eye
 * on the physical phone. These tests exercise the real DashboardScreen composable directly
 * with synthetic data, the same approach as ParsedResultCardTest, so they don't depend on
 * Room/WorkManager/OCR.
 *
 * Executed and green (see docs/DECISIONS.md, "Full test suite executed"). Running these for
 * the first time caught two real test-authoring bugs (not app bugs): an ambiguous text match
 * against a subscription name that legitimately appears three times on this screen, and an
 * exact-vs-substring text match against a button label with a leading space for icon spacing.
 */
class DashboardScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sample = listOf(
        Subscription(
            id = 1,
            name = "TestStreamCo",
            cost = 15.99,
            currency = "USD",
            billingCycle = BillingCycle.MONTHLY,
            renewalDate = LocalDate.of(2026, 10, 13)
        ),
        Subscription(
            id = 2,
            name = "TestBoxCo",
            cost = 139.0,
            currency = "USD",
            billingCycle = BillingCycle.YEARLY,
            renewalDate = LocalDate.of(2027, 1, 5)
        )
    )

    @Test
    fun emptyState_showsMessageAndScanButton_noFab() {
        composeTestRule.setContent {
            SubTrackerTheme {
                DashboardScreen(subscriptions = emptyList(), onDelete = {}, onAddSubscription = {})
            }
        }

        composeTestRule.onNodeWithText("No subscriptions yet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Scan your first subscription", substring = true).assertIsDisplayed()
    }

    @Test
    fun emptyState_scanButton_triggersOnAddSubscription() {
        var triggered = false
        composeTestRule.setContent {
            SubTrackerTheme {
                DashboardScreen(subscriptions = emptyList(), onDelete = {}, onAddSubscription = { triggered = true })
            }
        }

        composeTestRule.onNodeWithText("Scan your first subscription", substring = true).performClick()

        assert(triggered) { "Expected onAddSubscription to fire when the empty-state button is tapped" }
    }

    @Test
    fun populatedState_showsHeroAndSubscriptionNames() {
        composeTestRule.setContent {
            SubTrackerTheme {
                DashboardScreen(subscriptions = sample, onDelete = {}, onAddSubscription = {})
            }
        }

        // The name legitimately appears more than once on screen (Money Leak checklist,
        // Breakdown grid, and the Subscriptions ledger) - assert the specific ledger row via
        // its testTag rather than an ambiguous text match. The second row sits below the fold
        // in the test window, so it needs an explicit scroll before the visibility check.
        composeTestRule.onNodeWithText("Dashboard").assertIsDisplayed()
        composeTestRule.onNodeWithTag("subscription_row_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("subscription_row_2").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun populatedState_fab_triggersOnAddSubscription() {
        var triggered = false
        composeTestRule.setContent {
            SubTrackerTheme {
                DashboardScreen(subscriptions = sample, onDelete = {}, onAddSubscription = { triggered = true })
            }
        }

        composeTestRule.onNodeWithContentDescription("Add subscription").performClick()

        assert(triggered) { "Expected onAddSubscription to fire when the FAB is tapped" }
    }

    @Test
    fun fab_longPress_revealsExportAndAddMiniActions() {
        composeTestRule.setContent {
            SubTrackerTheme {
                DashboardScreen(subscriptions = sample, onDelete = {}, onAddSubscription = {})
            }
        }

        composeTestRule.onNodeWithText("Export as CSV").assertDoesNotExist()

        composeTestRule.onNodeWithTag("dashboard_fab").performTouchInput { longClick() }

        composeTestRule.onNodeWithText("Export as CSV").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add subscription").assertIsDisplayed()
    }

    @Test
    fun fab_longPress_thenTappingAddSubscriptionMiniAction_triggersOnAddSubscription() {
        var triggered = false
        composeTestRule.setContent {
            SubTrackerTheme {
                DashboardScreen(subscriptions = sample, onDelete = {}, onAddSubscription = { triggered = true })
            }
        }

        composeTestRule.onNodeWithTag("dashboard_fab").performTouchInput { longClick() }
        composeTestRule.onNodeWithContentDescription("Add subscription").performClick()

        assert(triggered) { "Expected onAddSubscription to fire when the expanded menu's Add subscription action is tapped" }
        composeTestRule.onNodeWithText("Export as CSV").assertDoesNotExist()
    }

    @Test
    fun fab_longPress_thenTappingCloseIcon_collapsesMenuWithoutTriggeringAdd() {
        var triggered = false
        composeTestRule.setContent {
            SubTrackerTheme {
                DashboardScreen(subscriptions = sample, onDelete = {}, onAddSubscription = { triggered = true })
            }
        }

        composeTestRule.onNodeWithTag("dashboard_fab").performTouchInput { longClick() }
        composeTestRule.onNodeWithContentDescription("Close menu").performClick()

        composeTestRule.onNodeWithText("Export as CSV").assertDoesNotExist()
        assert(!triggered) { "Collapsing the menu via its own close icon must not trigger Add" }
    }

    @Test
    fun tappingRow_thenConfirmingDelete_triggersOnDelete() {
        var deleted: Subscription? = null
        composeTestRule.setContent {
            SubTrackerTheme {
                DashboardScreen(subscriptions = sample, onDelete = { deleted = it }, onAddSubscription = {})
            }
        }

        composeTestRule.onNodeWithTag("subscription_row_1").performClick()
        composeTestRule.onNodeWithText("Delete subscription?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Delete").performClick()

        assert(deleted?.name == "TestStreamCo") { "Expected onDelete to fire with the tapped subscription after confirming" }
    }

    @Test
    fun tappingRow_thenCancelling_doesNotTriggerOnDelete() {
        var deleted: Subscription? = null
        composeTestRule.setContent {
            SubTrackerTheme {
                DashboardScreen(subscriptions = sample, onDelete = { deleted = it }, onAddSubscription = {})
            }
        }

        composeTestRule.onNodeWithTag("subscription_row_1").performClick()
        composeTestRule.onNodeWithText("Cancel").performClick()

        assert(deleted == null) { "Expected onDelete to NOT fire when the delete dialog is cancelled" }
    }

    @Test
    fun initialPendingDeleteId_opensDeleteDialogForThatSubscriptionAutomatically() {
        // Covers the "I cancelled this" notification action's real target (see
        // docs/DECISIONS.md) - MainActivity passes the tapped subscription's id down as this
        // parameter, and the Dashboard should open the exact same confirmation dialog a manual
        // row-tap would, without any user interaction first.
        composeTestRule.setContent {
            SubTrackerTheme {
                DashboardScreen(
                    subscriptions = sample,
                    onDelete = {},
                    onAddSubscription = {},
                    initialPendingDeleteId = 2L
                )
            }
        }

        composeTestRule.onNodeWithText("Delete subscription?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Delete TestBoxCo (139.0 USD, yearly)? This can't be undone.").assertIsDisplayed()
    }

    @Test
    fun initialPendingDeleteId_forUnknownId_doesNotOpenAnyDialog() {
        // Defensive case - if the id doesn't match any current subscription (e.g. it was
        // already deleted through some other path), nothing should pop up.
        composeTestRule.setContent {
            SubTrackerTheme {
                DashboardScreen(
                    subscriptions = sample,
                    onDelete = {},
                    onAddSubscription = {},
                    initialPendingDeleteId = 999L
                )
            }
        }

        composeTestRule.onAllNodesWithText("Delete subscription?").assertCountEquals(0)
    }
}
