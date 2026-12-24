package com.akira.island.island

import android.os.SystemClock
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import com.akira.island.core.BatteryInfo
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.MediaInfo
import com.akira.island.core.Tints
import com.akira.island.data.AppLanguage
import com.akira.island.data.ExtraSettings
import com.akira.island.data.ExtrasRepo
import com.akira.island.data.IslandSettings
import com.akira.island.data.SettingsRepo
import com.akira.island.service.WeatherInfo
import com.akira.island.service.WeatherRepo
import com.akira.island.ui.MainActivity
import com.akira.island.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain

class ChargingAndWeatherDeviceTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val seed = object : ExternalResource() {
        private lateinit var settings: IslandSettings
        private lateinit var extras: ExtraSettings

        override fun before() {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            val context = instrumentation.targetContext
            instrumentation.runOnMainSync {
                SettingsRepo.init(context)
                ExtrasRepo.init(context)
                settings = SettingsRepo.current
                extras = ExtrasRepo.state.value
                SettingsRepo.update {
                    IslandSettings(
                        language = AppLanguage.EN,
                        lastSeenVersion = UpdateChecker.currentVersion(context),
                        noticeDurationMs = 10_000,
                        autoUpdateCheck = false,
                        fxGlow = false,
                    )
                }
                ExtrasRepo.update { ExtraSettings() }
            }
        }

        override fun after() {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                SettingsRepo.update { settings }
                ExtrasRepo.update { extras }
            }
        }
    }

    @get:Rule val rules: RuleChain = RuleChain.outerRule(seed).around(compose)

    private var body = Rect.Zero
    private var bubble = Rect.Zero

    private fun withOverlay(block: () -> Unit) {
        val battery = IslandBus.battery.value
        val pulse = IslandBus.chargingPulse.value
        val notice = IslandBus.notice.value
        val stopwatch = IslandBus.stopwatch.value
        val media = IslandBus.media.value
        val expanded = IslandBus.expanded.value
        val focus = IslandBus.focus.value
        val locked = IslandBus.locked.value
        val screenOn = IslandBus.screenOn.value
        val weather = WeatherRepo.state.value
        try {
            compose.runOnUiThread {
                Controls.collapse()
                IslandBus.battery.value = BatteryInfo(50)
                IslandBus.chargingPulse.value = null
                IslandBus.notice.value = null
                IslandBus.stopwatch.value = null
                IslandBus.media.value = null
                IslandBus.locked.value = false
                IslandBus.screenOn.value = true
                compose.activity.setContent {
                    Box(Modifier.fillMaxSize().testTag("island-host")) {
                        IslandOverlay(onBodyBounds = { body = it }, onBubbleBounds = { bubble = it })
                    }
                }
            }
            block()
        } finally {
            compose.mainClock.autoAdvance = true
            compose.runOnUiThread {
                IslandBus.battery.value = battery
                IslandBus.chargingPulse.value = pulse
                IslandBus.notice.value = notice
                IslandBus.stopwatch.value = stopwatch
                IslandBus.media.value = media
                IslandBus.expanded.value = expanded
                IslandBus.focus.value = focus
                IslandBus.locked.value = locked
                IslandBus.screenOn.value = screenOn
                WeatherRepo.state.value = weather
            }
        }
    }

    @Test fun powerConnectionStaysCompactAndOpeningConsumesItsPulse() = withOverlay {
        compose.runOnIdle {
            SettingsRepo.update { copy(chargingBrief = true) }
            IslandBus.battery.value = BatteryInfo(75, charging = true)
            IslandBus.showChargingPulse(IslandBus.battery.value)
        }

        val charge = compose.onNodeWithTag("compact-charging", useUnmergedTree = true)
        charge.assertIsDisplayed()
        charge.assert(hasAnyDescendant(hasText("75%")))
        val screen = compose.onNodeWithTag("island-host").fetchSemanticsNode().boundsInRoot
        compose.runOnIdle {
            assertFalse(IslandBus.expanded.value)
            assertNull(IslandBus.notice.value)
            assertTrue("Charging should stay in the compact capsule", body.width in 1f..(screen.width * 0.60f))
        }

        charge.performTouchInput { click(center) }
        compose.onNodeWithTag("expanded-idle-menu").assertIsDisplayed()
        compose.onNodeWithTag("expanded-idle-battery-icon").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(Act.Idle.id, IslandBus.focus.value)
            assertNull(IslandBus.chargingPulse.value)
            Controls.collapse()
        }
        charge.assertDoesNotExist()
    }

    @Test fun weatherSharesTheMenuAndLeavesItsQuickActionsUsable() = withOverlay {
        val city = "Kyiv"
        compose.runOnIdle {
            ExtrasRepo.update { copy(weatherEnabled = true, weatherCity = city) }
            WeatherRepo.state.value = WeatherInfo(city, 16.0, 0, System.currentTimeMillis(), isDay = true)
        }
        val forecast = compose.onNodeWithTag("panel-weather")
        forecast.assertDoesNotExist()
        compose.runOnIdle { Controls.expand(Act.Idle.id) }
        compose.onNodeWithTag("expanded-idle-menu").assertIsDisplayed()
        forecast.assertIsDisplayed()
        compose.onNodeWithText(city, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("16°", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Timer").assertIsDisplayed()

        compose.runOnIdle { IslandBus.battery.value = BatteryInfo(76, charging = true) }
        forecast.assertIsDisplayed()
        compose.onNodeWithText("Stopwatch").performClick()
        forecast.assertDoesNotExist()
        compose.runOnIdle {
            assertTrue(IslandBus.expanded.value)
            assertEquals("stopwatch", IslandBus.focus.value)
            assertTrue(IslandBus.stopwatch.value?.running == true)
        }
    }

    @Test fun chargingBubbleRemainsTappableAfterAnInterruptedExpansion() = withOverlay {
        compose.runOnIdle {
            SettingsRepo.update { copy(chargingBrief = false, bubble = true, preferMusic = true) }
            IslandBus.media.value = MediaInfo(
                "test-track", "com.example.music", "Night Drive", "Demo", null, null, Tints.Green,
                100_000, 2_000, SystemClock.elapsedRealtime(), 1f, true, true,
            )
            IslandBus.battery.value = BatteryInfo(72, charging = true)
        }

        val charge = compose.onNodeWithContentDescription("Charging")
        charge.assertIsDisplayed()
        compose.mainClock.autoAdvance = false
        charge.performClick()
        compose.mainClock.advanceTimeBy(80)
        compose.runOnUiThread {
            assertEquals(Act.Idle.id, IslandBus.focus.value)
            IslandBus.battery.value = BatteryInfo(73, charging = true)
            Controls.collapse()
        }
        compose.mainClock.advanceTimeBy(1_100)
        charge.assertIsDisplayed()
        compose.runOnIdle { assertTrue(bubble.width > 0f) }
        charge.performClick()
        compose.mainClock.advanceTimeBy(1_100)
        compose.onNodeWithTag("expanded-idle-menu").assertIsDisplayed()
        compose.runOnIdle {
            assertTrue(IslandBus.expanded.value)
            assertEquals(Rect.Zero, bubble)
        }
    }
}
