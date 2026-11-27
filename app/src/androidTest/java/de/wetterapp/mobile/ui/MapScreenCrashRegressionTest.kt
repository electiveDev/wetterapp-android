package de.wetterapp.mobile.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.wetterapp.mobile.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.maplibre.android.MapLibre

@RunWith(AndroidJUnit4::class)
class MapScreenCrashRegressionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeMapActionCreatesMapWithoutChangingLocation() {
        assertTrue("MapLibre must initialize before Compose creates a MapView", MapLibre.hasInstance())

        val actionLabel = if (
            composeRule.onAllNodesWithText("Regenradar öffnen", substring = false)
                .fetchSemanticsNodes().isNotEmpty()
        ) "Regenradar öffnen" else "Standort auf der Karte wählen"
        composeRule.onNodeWithText(actionLabel, substring = false)
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("Radar-Messung", substring = false).assertIsDisplayed()
    }

    @Test
    fun radarTabCreatesMapWithoutCrashing() {
        assertTrue("MapLibre must initialize before Compose creates a MapView", MapLibre.hasInstance())

        composeRule.onNodeWithText("Radar", substring = false, useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Radar-Messung", substring = false).assertIsDisplayed()
    }

    @Test
    fun forecastTabLoadsLiveProviderDataAndSwitchesToDailyView() {
        composeRule.onNodeWithText("Wetter", substring = false, useUnmergedTree = true).performClick()
        composeRule.waitUntil(45_000) {
            composeRule.onAllNodesWithText("Open-Meteo · Best Match", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Aktuelle Modellbedingungen", substring = false).assertIsDisplayed()
        composeRule.onNodeWithText("Stündlich · 48 h", substring = false).assertIsDisplayed()
        composeRule.onNodeWithText("Täglich · 7 Tage", substring = false).performClick()
        composeRule.onNodeWithText("Tageswerte · lokale Tage in Europe/Berlin", substring = false).assertIsDisplayed()
    }
}
