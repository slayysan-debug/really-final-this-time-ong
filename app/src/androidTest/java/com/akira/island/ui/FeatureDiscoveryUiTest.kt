package com.akira.island.ui

import android.content.Context
import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.akira.island.core.tr
import com.akira.island.data.ExpandStyle
import com.akira.island.data.NewFeature
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.screens.AnimScreen
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FeatureDiscoveryUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun softExpansionKeepsItsStatusAfterAcknowledgement() {
        val context = compose.activity.applicationContext
        val preferences = context.getSharedPreferences("expansion_discovery_ui_test", Context.MODE_PRIVATE)
        val discovery = SettingsRepo.featureDiscovery
        val originalStyle = SettingsRepo.current.expandStyle
        preferences.edit().clear().commit()
        try {
            compose.runOnUiThread {
                discovery.load(preferences)
                SettingsRepo.update { copy(expandStyle = ExpandStyle.FRUIT) }
                compose.activity.setContent { IslandTheme { AnimScreen(onBack = {}) } }
            }
            val status = tr("В работе", "Work in progress")
            val styleRow = compose.onNodeWithText(tr("Стиль раскрытия", "Expansion style"))
            val dots = compose.onAllNodesWithContentDescription(tr("Новое", "New"), useUnmergedTree = true)
            dots.assertCountEquals(1)
            styleRow.performClick()
            compose.onNodeWithText(status).assertIsDisplayed()
            compose.onNodeWithText(ExpandStyle.SOFT.title).performClick()
            compose.onNodeWithText(status).assertIsDisplayed()
            dots.assertCountEquals(1)
            assertTrue(NewFeature.SOFT_EXPANSION.name in discovery.seen.value)
            assertFalse(NewFeature.HYPEROS_EXPANSION.name in discovery.seen.value)

            styleRow.performClick()
            compose.onNodeWithText(ExpandStyle.HYPEROS.title).performClick()
            dots.assertCountEquals(0)
        } finally {
            compose.runOnUiThread {
                SettingsRepo.update { copy(expandStyle = originalStyle) }
                discovery.load(context.getSharedPreferences("island", Context.MODE_PRIVATE))
            }
            preferences.edit().clear().commit()
        }
    }

    @Test
    fun turningOffOneSwitchClearsOnlyItsDot() {
        val context = compose.activity.applicationContext
        val preferences = context.getSharedPreferences("feature_discovery_ui_test", Context.MODE_PRIVATE)
        val discovery = SettingsRepo.featureDiscovery
        preferences.edit().clear().commit()
        try {
            compose.runOnUiThread {
                discovery.load(preferences)
                compose.activity.setContent {
                    IslandTheme {
                        var wifi by remember { mutableStateOf(true) }
                        var usb by remember { mutableStateOf(true) }
                        Group {
                            GroupToggle(Pos.First, Icons.Rounded.Wifi, "Wi-Fi", null, wifi, newFeature = NewFeature.WIFI_EVENT) { wifi = it }
                            GroupToggle(Pos.Last, Icons.Rounded.Wifi, "USB", null, usb, newFeature = NewFeature.USB_EVENT) { usb = it }
                        }
                    }
                }
            }

            val dots = compose.onAllNodesWithContentDescription(tr("Новое", "New"), useUnmergedTree = true)
            dots.assertCountEquals(2)
            compose.onNodeWithText("Wi-Fi").performClick()
            dots.assertCountEquals(1)
            compose.runOnUiThread { discovery.load(preferences) }
            dots.assertCountEquals(1)
            compose.onNodeWithText("USB").performClick()
            dots.assertCountEquals(0)
        } finally {
            compose.runOnUiThread { discovery.load(context.getSharedPreferences("island", Context.MODE_PRIVATE)) }
            preferences.edit().clear().commit()
        }
    }
}
