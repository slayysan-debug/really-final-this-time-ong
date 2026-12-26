package com.akira.island.island

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.akira.island.core.*
import com.akira.island.data.*
import com.akira.island.ui.MainActivity
import com.akira.island.ui.IslandTheme
import com.akira.island.ui.screens.EventsScreen
import com.akira.island.update.UpdateChecker
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class FeedbackRegressionTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val seed = object : ExternalResource() {
        override fun before() {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                SettingsRepo.init(context)
                SettingsRepo.update { IslandSettings(language = AppLanguage.RU, reduceEffects = true) }
                SettingsRepo.finishSetup(UpdateChecker.currentVersion(context))
                IslandBus.locked.value = false; IslandBus.reply.value = null; IslandBus.noticeHold.value = false
            }
        }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(seed).around(compose)
    @After fun cleanup() { compose.runOnUiThread { IslandBus.reply.value = null; IslandBus.locked.value = false; IslandBus.noticeHold.value = false; IslandBus.notice.value = null } }

    private fun content(block: @Composable () -> Unit) {
        compose.runOnUiThread { compose.activity.setContent { IslandTheme { block() } } }
        compose.waitForIdle()
    }
    private fun screenshot(name: String) {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "feedback-previews").apply { mkdirs() }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun failedNotificationLaunchKeepsTheMessageAvailable() {
        val context = compose.activity
        val expired = PendingIntent.getActivity(context, 95, Intent(context, MainActivity::class.java).setAction("expired-message"),
            PendingIntent.FLAG_IMMUTABLE).also { it.cancel() }
        val message = AppMessage("expired", "example.missing.player", "Messages", "Hello", null, null, expired)
        val notice = Notice("Messages", icon = Icons.Rounded.ChatBubble, tint = Tints.Blue,
            style = NoticeStyle.MESSAGE, message = message)
        compose.runOnIdle {
            IslandBus.notice.value = notice
            IslandBus.messageDetail.value = true
            try {
                Controls.openNotice(context, notice)
                assertEquals(notice, IslandBus.notice.value)
                assertTrue(IslandBus.messageDetail.value)
            } finally {
                IslandBus.messageDetail.value = false
                IslandBus.notice.value = null
            }
        }
    }

    @Test fun secondMessageTapDispatchesTheNotificationTarget() {
        val context = compose.activity
        val target = PendingIntent.getBroadcast(context, 96, Intent("message-open-test").setPackage(context.packageName),
            PendingIntent.FLAG_IMMUTABLE)
        val message = AppMessage("open", "example.missing.player", "Messages", "Hello", null, null, target)
        val notice = Notice("Messages", icon = Icons.Rounded.ChatBubble, tint = Tints.Blue,
            style = NoticeStyle.MESSAGE, message = message)
        val bounds = AtomicReference(Rect.Zero)
        val settings = SettingsRepo.current.copy(tapAction = TapAction.EXPAND, messageStyle = MessageStyle.PILL)
        try {
            compose.runOnUiThread { IslandBus.notice.value = notice }
            content { IslandBody(Act.NoticeA(notice), false, settings, null, BatteryInfo(), false, { bounds.set(it) }) }
            fun tapMessage() = compose.onRoot().performTouchInput { click(bounds.get().center) }
            tapMessage()
            compose.runOnIdle {
                assertEquals(notice, IslandBus.notice.value)
                assertTrue(IslandBus.messageDetail.value)
            }
            tapMessage()
            compose.runOnIdle {
                assertNull(IslandBus.notice.value)
                assertFalse(IslandBus.messageDetail.value)
            }
        } finally {
            target.cancel()
            compose.runOnUiThread { IslandBus.messageDetail.value = false }
        }
    }

    @Test fun detailedNotificationKeepsReplyAndReadWithoutThreeUtilityButtons() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val action = PendingIntent.getBroadcast(context, 93, Intent("feedback-test-read").setPackage(context.packageName), PendingIntent.FLAG_IMMUTABLE)
        val message = AppMessage("feedback", "example.chat", "Telegram", "Окей, аккуратнее", null, null, null,
            actions = listOf(MsgAction("Ответить", action, listOf(RemoteInput.Builder("reply").build())), MsgAction("Пометить прочитанным", action, emptyList())),
            // The current text can be a fallback for a textless entry omitted from history.
            history = listOf("Привет", "Я в пути"), sensitive = true)
        val notice = Notice("Анна", icon = Icons.Rounded.ChatBubble, tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = message)
        content {
            Box(Modifier.fillMaxSize().background(Color(0xFF151419)).padding(top = 40.dp), contentAlignment = Alignment.TopCenter) {
                MessageCard(notice, message, SettingsRepo.current, 338.dp, detail = true)
            }
        }
        listOf("Открыть", "Удалить", "Свернуть").forEach { compose.onNodeWithText(it).assertDoesNotExist() }
        compose.onNodeWithText("Ответить").assertIsDisplayed()
        compose.onNodeWithText("Пометить прочитанным").assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { get ->
                val layouts = mutableListOf<TextLayoutResult>(); assertTrue(get(layouts))
                assertFalse("Read action must have a legible label", layouts.single().isLineEllipsized(0))
            }
        screenshot("notification")
        compose.onNodeWithText("Я в пути").assertIsDisplayed()
        compose.onNodeWithText("2").performClick()
        compose.onNodeWithText("Я в пути").assertDoesNotExist()
        compose.onNodeWithText("Окей, аккуратнее").assertIsDisplayed()
        compose.onNodeWithText("Ответить").performClick()
        compose.runOnIdle { assertEquals(notice.id, IslandBus.reply.value?.noticeId) }
        compose.runOnIdle { IslandBus.locked.value = true }
        compose.onNodeWithText("Содержимое скрыто").assertIsDisplayed()
        compose.onNodeWithText("Окей, аккуратнее").assertDoesNotExist()
        compose.onNodeWithText("Пометить прочитанным").assertDoesNotExist()
    }

    @Test fun notificationArrowMovesTheLatestMessageContinuouslyAndCanReverse() {
        val message = AppMessage("grouped", "example.chat", "Telegram", "Второе сообщение", null, null, null,
            history = listOf("Первое сообщение", "Второе сообщение"))
        val notice = Notice("Анна", icon = Icons.Rounded.ChatBubble, tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = message)
        val settings = mutableStateOf(SettingsRepo.current.copy(expandStyle = ExpandStyle.SOFT, reduceEffects = false))
        compose.runOnUiThread { IslandBus.notice.value = notice }
        content {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                MessageCard(notice, message, settings.value, 338.dp)
            }
        }
        val arrow = compose.onNodeWithText("2")
        val first = compose.onNodeWithText("Первое сообщение")
        val latest = compose.onNodeWithText("Второе сообщение")
        fun top() = latest.assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top
        first.assertDoesNotExist()
        val closed = top()
        compose.mainClock.autoAdvance = false
        try {
            arrow.performTouchInput { click() }
            compose.mainClock.advanceTimeBy(90)
            val opening = top()
            assertTrue("The latest message should move while the history unfolds", opening > closed + 1f)
            compose.runOnIdle { assertTrue(IslandBus.noticeHold.value) }

            // Reverse while still moving, then verify a complete reopen from the collapsed height.
            arrow.performTouchInput { click() }
            compose.mainClock.advanceTimeBy(65)
            assertTrue("Reversal should continue from a partially open height", top() > closed + 1f)
            compose.runOnIdle { assertFalse(IslandBus.noticeHold.value) }
            compose.mainClock.advanceTimeBy(400)
            first.assertDoesNotExist()
            assertEquals(closed, top(), 1f)

            arrow.performTouchInput { click() }
            compose.mainClock.advanceTimeBy(400)
            first.assertIsDisplayed()
            assertTrue("The first transition sample should precede full expansion", top() > opening + 1f)

            compose.runOnIdle { settings.value = settings.value.copy(expandStyle = ExpandStyle.INSTANT) }
            compose.mainClock.advanceTimeByFrame()
            arrow.performTouchInput { click() }
            repeat(2) { compose.mainClock.advanceTimeByFrame() }
            first.assertDoesNotExist()
            assertEquals(closed, top(), 1f)
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun expandedHistoryAndNotificationActionsAreReachableInAShortCard() {
        val context = compose.activity
        val action = PendingIntent.getBroadcast(context, 94, Intent("bounded-history").setPackage(context.packageName), PendingIntent.FLAG_IMMUTABLE)
        val latest = "Один\nДва\nТри\nЧетыре\nПять\nШесть"
        val message = AppMessage("bounded-history", "example.chat", "Telegram", latest, null, null, null,
            history = listOf("Предыдущее\nсообщение", latest),
            actions = listOf(MsgAction("Ответить в переписке", action, listOf(RemoteInput.Builder("reply").build())),
                MsgAction("Пометить все сообщения прочитанными", action)))
        val notice = Notice("Анна", icon = Icons.Rounded.ChatBubble, tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = message)
        val settings = SettingsRepo.current.copy(contentScale = 130, msgLines = 8, expandedMaxHeight = 180,
            messageIconPosition = MessageIconPosition.CENTER)
        content { MessageCard(notice, message, settings, 338.dp) }
        compose.onNodeWithText("2").performClick()
        compose.onNodeWithText(latest).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Пометить все сообщения прочитанными").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Ответить в переписке").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(notice.id, IslandBus.reply.value?.noticeId) }
    }

    @Test fun upwardSwipeFromCollapsedConversationStillDismisses() {
        val message = AppMessage("swipe-history", "example.chat", "Telegram", "Последнее сообщение", null, null, null,
            history = listOf("Первое сообщение", "Последнее сообщение"))
        val notice = Notice("Анна", icon = Icons.Rounded.ChatBubble, tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = message)
        compose.runOnUiThread {
            SettingsRepo.update { copy(messageStyle = MessageStyle.CARD, expandStyle = ExpandStyle.INSTANT, hideWhenSourceOpen = false) }
            IslandBus.expanded.value = false
            IslandBus.messageDetail.value = false
            IslandBus.notice.value = notice
        }
        content { Box(Modifier.fillMaxSize().padding(top = 100.dp)) { IslandOverlay() } }
        val latest = compose.onNodeWithText("Последнее сообщение")
        val distance = with(compose.density) { 100.dp.toPx() }
        latest.assertIsDisplayed().performTouchInput {
            swipe(start = center, end = center - Offset(0f, distance), durationMillis = 240)
        }
        compose.runOnIdle { assertNull(IslandBus.notice.value) }
    }

    @Test fun playerTimestampsFitNarrowCardsAndLargeSystemText() {
        val settings = IslandSettings(reduceEffects = true, contentScale = 130)
        val media = MediaInfo("feedback", "example.music", "Трек", "Исполнитель", null, null, Tints.Lavender,
            228_000, 11_000, android.os.SystemClock.elapsedRealtime(), 1f, false, true)
        content {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f)) {
                Box(Modifier.fillMaxSize().background(Color.Black).padding(top = 40.dp), contentAlignment = Alignment.TopCenter) {
                    ExpandedContent(Act.MediaA(media), settings, null, BatteryInfo(60), 216.dp)
                }
            }
        }
        screenshot("narrow-player")
        listOf("0:11", "-3:37").forEach { time ->
            compose.onNodeWithText(time).assertIsDisplayed().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { get ->
                val result = mutableListOf<TextLayoutResult>(); assertTrue(get(result))
                assertEquals(1, result.single().lineCount)
                val layout = result.single()
                assertFalse("Timestamp $time must not be ellipsized", layout.isLineEllipsized(0))
                // With softWrap=false Compose may reserve a paragraph wider than its glyphs.
                // Check the actual text's intrinsic width, not that unused paragraph area.
                assertTrue("Timestamp $time needs ${layout.multiParagraph.maxIntrinsicWidth}px but has ${layout.size.width}px",
                    layout.multiParagraph.maxIntrinsicWidth <= layout.size.width + 1f)
                assertFalse("Timestamp $time must fit vertically", layout.didOverflowHeight)
            }
        }
    }

    @Test fun eventPairsHaveOneSwitchAndDoNotChangeUnlock() {
        compose.runOnUiThread { SettingsRepo.update { copy(evUnlock = true, evLock = false) } }
        content { EventsScreen(onBack = {}) }

        for (title in listOf("Зарядка", "Wi-Fi", "Наушники Bluetooth", "USB-устройства", "Режим полёта", "Разблокировка устройства")) {
            compose.onAllNodes(hasText(title) and hasClickAction()).assertCountEquals(1)
        }
        compose.onNodeWithText("Wi-Fi подключён").assertDoesNotExist()
        compose.onNodeWithText("Wi-Fi отключён").assertDoesNotExist()
        val wifi = compose.onNode(hasText("Wi-Fi") and hasClickAction())
        wifi.performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertFalse(SettingsRepo.current.evWifi)
            assertTrue(SettingsRepo.current.evUnlock)
            assertFalse(SettingsRepo.current.evLock)
        }
        wifi.performClick()
        compose.runOnIdle { assertTrue(SettingsRepo.current.evWifi) }
    }

    @Test fun softExpansionStaysAtTheCameraThroughCardChangesInEveryOrientation() {
        val expanded = mutableStateOf(false)
        val rotation = mutableIntStateOf(0)
        val activity = mutableStateOf<Act>(Act.Idle)
        val bounds = AtomicReference(Rect.Zero)
        val settings = SettingsRepo.current.copy(expandStyle = ExpandStyle.SOFT, reduceEffects = false, offsetX = 32)
        val timer = Act.TimerA(TimerState(120_000, android.os.SystemClock.elapsedRealtime() + 60_000, pausedLeft = 60_000))
        val player = Act.MediaA(MediaInfo("motion", "", "Night Drive", "Alex", null, null, Tints.Lavender,
            180_000, 20_000, android.os.SystemClock.elapsedRealtime(), 1f, false, true))
        content {
            Box(Modifier.fillMaxWidth().height(300.dp)) {
                Rotated(rotation.intValue) {
                    IslandRow(remember { mutableStateOf(0.dp) }, settings, activity.value, expanded.value, null,
                        BatteryInfo(60), false, null, false, { bounds.set(it) }, {}, rotation = rotation.intValue)
                }
            }
        }

        for (side in listOf(0, -90, 90)) {
            compose.runOnUiThread {
                rotation.intValue = side
                activity.value = timer
            }
            val compact = compose.runOnIdle { bounds.get() }
            assertTrue("Compact bounds at $side°", compact.width > 0f && compact.height > 0f)
            assertEquals(side == 0, compact.width > compact.height)
            compose.mainClock.autoAdvance = false
            try {
                compose.runOnUiThread { expanded.value = true }
                compose.mainClock.advanceTimeBy(160)
                val opening = compose.runOnIdle { bounds.get() }
                assertTrue("The surface grows before the transition ends", opening.size != compact.size)
                compose.mainClock.advanceTimeBy(420)
                val timerCard = compose.runOnIdle { bounds.get() }
                assertTrue("Expanded controls are upright at $side°", timerCard.width > timerCard.height)

                fun assertAnchor(card: Rect) {
                    when (side) {
                        -90 -> assertEquals(compact.left, card.left, 1f)
                        90 -> assertEquals(compact.right, card.right, 1f)
                        else -> assertEquals(compact.top, card.top, 1f)
                    }
                    if (side == 0) assertEquals(compact.center.x, card.center.x, 1f)
                    else assertEquals(compact.center.y, card.center.y, 1f)
                }
                assertAnchor(opening)
                assertAnchor(timerCard)
                compose.runOnUiThread { activity.value = player }
                compose.mainClock.advanceTimeBy(96)
                val replacing = compose.runOnIdle { bounds.get() }
                assertAnchor(replacing)
                assertTrue("Replacing a card retains the expanded surface", replacing.width > compact.width)
                compose.mainClock.advanceTimeBy(420)
                val playerCard = compose.runOnIdle { bounds.get() }
                assertAnchor(playerCard)
                assertTrue("Music and timer have different expanded dimensions", playerCard.size != timerCard.size)

                compose.runOnUiThread { activity.value = timer }
                compose.runOnUiThread { expanded.value = false }
                compose.mainClock.advanceTimeBy(500)
                val returned = compose.runOnIdle { bounds.get() }
                assertEquals(compact.left, returned.left, 1f)
                assertEquals(compact.top, returned.top, 1f)
                assertEquals(compact.width, returned.width, 1f)
                assertEquals(compact.height, returned.height, 1f)
            } finally {
                compose.mainClock.autoAdvance = true
            }
        }
    }

    @Test fun changingTheCompactActivityDuringCollapseKeepsTheIslandVisible() {
        val expanded = mutableStateOf(false)
        val activity = mutableStateOf<Act>(Act.Idle)
        val bounds = AtomicReference(Rect.Zero)
        val battery = BatteryInfo(level = 15, charging = true)
        val settings = SettingsRepo.current.copy(
            expandStyle = ExpandStyle.FRUIT, elasticity = Elasticity.HIGH, reduceEffects = false,
        )
        val extras = ExtrasRepo.state.value
        try {
            compose.runOnIdle { ExtrasRepo.state.value = ExtraSettings(briefEnabled = true) }
            content {
                Box(Modifier.fillMaxWidth().height(340.dp)) {
                    IslandRow(remember { mutableStateOf(0.dp) }, settings, activity.value, expanded.value, null,
                        battery, false, null, false, { bounds.set(it) }, {})
                }
            }
            val idle = compose.runOnIdle { bounds.get() }
            assertTrue(idle.height > 0f)
            compose.runOnIdle { expanded.value = true }
            compose.onNodeWithTag("brief-clock").assertIsDisplayed()
            val card = compose.runOnIdle { bounds.get() }
            assertTrue(card.height > idle.height * 2)

            compose.mainClock.autoAdvance = false
            compose.runOnUiThread {
                activity.value = Act.ChargingA(battery)
                expanded.value = false
            }
            compose.mainClock.advanceTimeBy(80)
            compose.runOnUiThread { activity.value = Act.Idle }
            repeat(40) {
                compose.mainClock.advanceTimeByFrame()
                val height = compose.runOnIdle { bounds.get().height }
                assertTrue("Frame $it shrank to $height px below idle height ${idle.height}", height >= idle.height - 1f)
            }
            assertEquals(idle.size, compose.runOnIdle { bounds.get().size })
        } finally {
            compose.mainClock.autoAdvance = true
            compose.runOnUiThread { ExtrasRepo.state.value = extras }
        }
    }

    @Test fun idleTimerPickerDoesNotSqueezeItsCounter() {
        content {
            Box(Modifier.fillMaxSize().background(Color.Black).padding(top = 40.dp), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.width(200.dp)) { IdleTimerPicker(IslandSettings(timerMinutes = 10)) }
            }
        }
        val count = compose.onNodeWithText("10 мин").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val start = compose.onNodeWithText("Таймер").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue("On a narrow card the start button must be below the counter", start.top >= count.bottom)
        compose.onAllNodes(hasClickAction()).assertCountEquals(3)
        screenshot("timer-picker")
    }

    @Test fun settingsSearchOpensASectionAndKeepsTheQueryOnBack() {
        compose.waitUntil(timeoutMillis = 60_000) { compose.onAllNodes(isRoot()).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty() }
        compose.onNodeWithText("Функции").performClick()
        compose.onNodeWithContentDescription("Поиск по настройкам").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("радиус")
        compose.onNodeWithText("Размер и форма").assertIsDisplayed().performClick()
        compose.onNodeWithTag("appearance-preview").assertIsDisplayed()
        compose.onNodeWithContentDescription("Назад").performClick()
        compose.onNode(hasSetTextAction()).assertTextContains("радиус")
        screenshot("settings-search")
    }
}
