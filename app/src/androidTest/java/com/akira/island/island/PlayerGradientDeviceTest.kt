package com.akira.island.island

import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.akira.island.core.BatteryInfo
import com.akira.island.core.MediaInfo
import com.akira.island.core.Tints
import com.akira.island.data.AppLanguage
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.MainActivity
import com.akira.island.update.UpdateChecker
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain

class PlayerGradientDeviceTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val seed = object : ExternalResource() {
        override fun before() {
            val runtime = InstrumentationRegistry.getInstrumentation()
            val context = runtime.targetContext
            runtime.runOnMainSync {
                SettingsRepo.init(context)
                SettingsRepo.update {
                    IslandSettings(language = AppLanguage.EN, lastSeenVersion = UpdateChecker.currentVersion(context))
                }
            }
        }
    }

    @get:Rule val rules: RuleChain = RuleChain.outerRule(seed).around(compose)

    private fun player(block: @Composable () -> Unit) {
        compose.runOnUiThread {
            compose.activity.setContent {
                Box(Modifier.fillMaxSize().background(Color(0xFF1D2236)), contentAlignment = Alignment.Center) { block() }
            }
        }
    }

    @Test fun touchingAndDraggingRelightsThePlayerInBothMaterials() {
        val glass = mutableStateOf(false)
        player {
            key(glass.value) {
                AppearancePreview(
                    IslandSettings(liquidGlass = glass.value, reduceEffects = true, expandStyle = ExpandStyle.INSTANT),
                    card = true,
                    scene = PreviewScene.MUSIC,
                )
            }
        }
        for (material in listOf(false, true)) {
            compose.runOnIdle { glass.value = material }
            val preview = compose.onNodeWithTag("appearance-preview")
            val alone = preview.captureToImage().toPixelMap()
            val left = Offset(alone.width * 0.25f, alone.height * 0.11f)
            val right = Offset(alone.width * 0.75f, alone.height * 0.11f)
            preview.performTouchInput { down(left) }
            val pressed = preview.captureToImage().toPixelMap()
            preview.performTouchInput { moveTo(right) }
            val dragged = preview.captureToImage().toPixelMap()
            preview.performTouchInput { up() }

            assertTrue("The player should light up at the first touch, glass=$material",
                pressed.lightAt(left) > alone.lightAt(left) + 0.12f)
            assertTrue("The glow must move with the finger, glass=$material",
                dragged.lightAt(right) > pressed.lightAt(right) + 0.10f &&
                    dragged.lightAt(left) < pressed.lightAt(left) - 0.10f)
        }
    }

    @Test fun bufferingOffersPauseAndUnknownDurationHasNoSeekBar() {
        val info = mutableStateOf(
            MediaInfo("test", "com.example.music", "Track", "Band", null, null, Tints.Lavender,
                durationMs = 0, positionMs = 0, positionTime = 0, speed = 1f, playing = false, canSeek = false,
                loading = true),
        )
        player {
            ExpandedContent(Act.MediaA(info.value), IslandSettings(reduceEffects = true), null, BatteryInfo(60), 320.dp)
        }

        compose.onNodeWithContentDescription("Buffering").assertIsDisplayed()
        compose.onNodeWithContentDescription("Pause").assertIsDisplayed()
        compose.onNodeWithContentDescription("Audio output").assertIsDisplayed()
        compose.onNodeWithContentDescription("Playback position").assertDoesNotExist()

        compose.runOnIdle { info.value = info.value.copy(loading = false, durationMs = 90_000, canSeek = true) }

        compose.onNodeWithContentDescription("Paused").assertIsDisplayed()
        compose.onNodeWithContentDescription("Play").assertIsDisplayed()
        compose.onNodeWithContentDescription("Playback position").assertIsDisplayed()
    }

    private fun PixelMap.lightAt(point: Offset): Float =
        this[point.x.toInt(), point.y.toInt()].let { it.red + it.green + it.blue }
}
