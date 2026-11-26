package com.example.subtracker.ui.confirm

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import com.example.subtracker.model.BillingCycle
import com.example.subtracker.ui.theme.SubTrackerTheme
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/**
 * A real Compose UI test (not just unit logic) - verifies the actual rendered Save button
 * respects the "no name = can't save" rule directly through the UI tree, the same way a
 * user would experience it.
 */
class ConfirmEditScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun saveButton_isDisabled_whenNameIsBlank() {
        composeTestRule.setContent {
            SubTrackerTheme {
                ConfirmEditScreen(parsed = null, isSaving = false, onSave = { _, _, _, _, _ -> })
            }
        }

        composeTestRule.onNodeWithText("Save", substring = true).assertIsNotEnabled()
    }

    @Test
    fun saveButton_becomesEnabled_afterTypingAName() {
        composeTestRule.setContent {
            SubTrackerTheme {
                ConfirmEditScreen(parsed = null, isSaving = false, onSave = { _, _, _, _, _ -> })
            }
        }

        composeTestRule.onNodeWithTag("service_name_field").performTextInput("Netflix")

        composeTestRule.onNodeWithText("Save", substring = true).assertIsEnabled()
    }

    @Test
    fun saveButton_isDisabled_whileIsSavingIsTrue_evenWithAName() {
        composeTestRule.setContent {
            SubTrackerTheme {
                ConfirmEditScreen(
                    parsed = com.example.subtracker.parser.ParsedSubscription(
                        name = "Netflix",
                        cost = 15.99,
                        currency = "USD",
                        billingCycle = BillingCycle.MONTHLY,
                        renewalDate = LocalDate.now()
                    ),
                    isSaving = true,
                    onSave = { _, _, _, _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithText("Save", substring = true).assertIsNotEnabled()
    }
}
