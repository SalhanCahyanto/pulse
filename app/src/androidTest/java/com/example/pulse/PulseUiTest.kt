package com.example.pulse

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pulse.ui.theme.PulseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PulseUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun welcomeScreen_displaysBrandingAndWelcomeMessage() {
        composeTestRule.setContent {
            PulseTheme {
                val navController = rememberNavController()
                FitnessWelcomeScreen(navController = navController)
            }
        }

        composeTestRule.onNodeWithText("SORA").assertIsDisplayed()
        composeTestRule.onNodeWithText("Get Started").assertIsDisplayed()
    }

    @Test
    fun signInScreen_displaysHeaderAndFormFields() {
        composeTestRule.setContent {
            PulseTheme {
                val navController = rememberNavController()
                FitnessSignInScreen(navController = navController)
            }
        }

        composeTestRule.onNodeWithText("SORA").assertIsDisplayed()
        composeTestRule.onNodeWithText("EMAIL").assertIsDisplayed()
        composeTestRule.onNodeWithText("PASSWORD").assertIsDisplayed()
        composeTestRule.onNodeWithText("Login").assertIsDisplayed()
    }

    @Test
    fun editMoveGoalsScreen_displaysPresetButtons() {
        composeTestRule.setContent {
            PulseTheme {
                val navController = rememberNavController()
                EditMoveGoalsScreen(navController = navController)
            }
        }

        composeTestRule.onNodeWithText("What is your daily target?").assertIsDisplayed()
        composeTestRule.onNodeWithText("400 Kcal").assertIsDisplayed()
        composeTestRule.onNodeWithText("600 Kcal").assertIsDisplayed()
    }
}
