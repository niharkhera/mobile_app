package com.example.subtracker.ui.upload

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.subtracker.model.BillingCycle
import com.example.subtracker.parser.ParsedSubscription
import com.example.subtracker.ui.theme.SubTrackerTheme
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/**
 * Real Compose UI test for the Tiles layout (see docs/DECISIONS.md, "Tiles layout
 * implemented for real") - renders the actual on-device composable with known data rather
 * than driving OCR through the system photo picker, which would mean interacting with the
 * user's real gallery for no benefit (a real photo won't contain parseable subscription text).
 */
class ParsedResultCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sample = ParsedSubscription(
        name = "Netflix",
        cost = 15.99,
        currency = "USD",
        billingCycle = BillingCycle.MONTHLY,
        renewalDate = LocalDate.of(2026, 10, 13)
    )

    @Test
    fun allFieldsDetected_showsEveryValueAndTheSuccessNote() {
        composeTestRule.setContent {
            SubTrackerTheme {
                ParsedResultCard(sample)
            }
        }

        composeTestRule.onNodeWithText("Netflix").assertIsDisplayed()
        composeTestRule.onNodeWithText("15.99").assertIsDisplayed()
        composeTestRule.onNodeWithText("USD").assertIsDisplayed()
        composeTestRule.onNodeWithText("Monthly").assertIsDisplayed()
        composeTestRule.onNodeWithText("Yearly").assertIsDisplayed()
        composeTestRule.onNodeWithText("Oct 13, 2026").assertIsDisplayed()
        composeTestRule.onNodeWithText("All fields recognized - review on the next screen before saving").assertIsDisplayed()
    }

    @Test
    fun aMissingField_showsTheNeedsReviewNoteInstead() {
        composeTestRule.setContent {
            SubTrackerTheme {
                ParsedResultCard(sample.copy(cost = null))
            }
        }

        composeTestRule.onNodeWithText("Some fields need your input - review on the next screen").assertIsDisplayed()
    }

    @Test
    fun unknownServiceName_showsUnknownPlaceholder() {
        composeTestRule.setContent {
            SubTrackerTheme {
                ParsedResultCard(sample.copy(name = null))
            }
        }

        composeTestRule.onNodeWithText("Unknown").assertIsDisplayed()
    }
}
