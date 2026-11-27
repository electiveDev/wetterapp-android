package de.wetterapp.mobile.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.wetterapp.mobile.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppNavigationRegressionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun primaryScreensAndNowcastAnimationAreReachable() {
        composeRule.onNodeWithText("Dein Regenfenster", substring = false).assertIsDisplayed()

        composeRule.onNodeWithText("Radar", substring = false, useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Radar-Messung", substring = false).assertIsDisplayed()
        composeRule.onNodeWithText("DWD RADOLAN", substring = false).assertIsDisplayed()
        composeRule.waitUntil(45_000) {
            runCatching {
                composeRule.onNodeWithContentDescription("Animation starten").assertIsEnabled()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithContentDescription("Animation starten").performClick()
        composeRule.waitUntil(5_000) {
            runCatching {
                composeRule.onNodeWithContentDescription("Animation pausieren").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithContentDescription("Animation pausieren").performClick()

        composeRule.onNodeWithText("Vorhersage", substring = false).performClick()
        composeRule.onNodeWithText("0–120 min", substring = false).assertIsDisplayed()
        composeRule.waitUntil(45_000) {
            runCatching {
                composeRule.onNodeWithContentDescription("Animation starten").assertIsEnabled()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithContentDescription("Animation starten").performClick()
        composeRule.waitUntil(5_000) {
            runCatching {
                composeRule.onNodeWithText("Prognose · +5 min", substring = false).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithContentDescription("Animation pausieren").performClick()

        composeRule.onNodeWithText("Wetter", substring = false, useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Wetterapp · Vorhersage", substring = false).assertIsDisplayed()
        composeRule.onNodeWithText("Mehr", substring = false, useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Wetterapp · Einstellungen", substring = false).assertIsDisplayed()
        composeRule.onNodeWithText("Backend", substring = false).assertIsDisplayed()
        composeRule.onNodeWithText("Standort", substring = false).assertExists()

        composeRule.onNodeWithText("Heute", substring = false, useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Dein Regenfenster", substring = false).assertIsDisplayed()
    }
}
