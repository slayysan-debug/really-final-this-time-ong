package com.akira.island.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import androidx.compose.ui.graphics.asAndroidBitmap
import android.graphics.Bitmap
import java.io.File
import com.akira.island.core.IslandBus
import com.akira.island.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsExperienceTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val seed = object : ExternalResource() {
        override fun before() {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.runOnMainSync {
                SettingsRepo.init(instrumentation.targetContext)
                SettingsRepo.update { IslandSettings(language = AppLanguage.RU, reduceEffects = true) }
                SettingsRepo.finishSetup(com.akira.island.update.UpdateChecker.currentVersion(instrumentation.targetContext))
            }
        }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(seed).around(compose)
    private fun screenshot(name: String) {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "settings-previews").apply { mkdirs() }
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Before fun reset() {
        // Activity launch can finish before its first Compose frame on software emulators.
        compose.waitUntil(timeoutMillis = 60_000) {
            compose.onAllNodes(isRoot()).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
        }
        compose.runOnUiThread {
            SettingsRepo.update { IslandSettings(language = AppLanguage.RU, reduceEffects = true, lastSeenVersion = com.akira.island.update.UpdateChecker.currentVersion(InstrumentationRegistry.getInstrumentation().targetContext)) }
            IslandBus.noticeHold.value = false
        }
        compose.waitForIdle()
        if (compose.onAllNodesWithText("Понятно").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText("Понятно").performClick()
            compose.waitForIdle()
        }
    }
    @After fun cleanup() { compose.runOnUiThread { IslandBus.noticeHold.value = false } }

    private fun openColors() {
        compose.onAllNodesWithText("Оформление").onLast().performClick()
        compose.onNodeWithText("Цвет и рамка").performScrollTo().performClick()
    }

    private fun openFeature(label: String) {
        compose.onNodeWithText("Функции").performClick()
        compose.onNodeWithText(label).performScrollTo().performClick()
    }

    private fun toggleSetting(label: String, setting: (IslandSettings) -> Boolean) {
        val before = compose.runOnIdle { setting(SettingsRepo.current) }
        val row = compose.onNode(hasText(label) and hasClickAction()).performScrollTo()
        if (before) row.assertIsOn() else row.assertIsOff()
        row.performClick()
        compose.runOnIdle { assertEquals(label, !before, setting(SettingsRepo.current)) }
    }

    private fun increaseSlider(slider: SemanticsNodeInteraction) {
        val info = slider.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        val increment = (info.range.endInclusive - info.range.start) / (info.steps + 1)
        slider.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(info.current + increment)) }
    }

    @Test fun borderChoicesAreExclusiveAndPreviewStaysVisible() {
        openColors()
        compose.onNodeWithText("Своя рамка").performScrollTo().performClick()
        compose.onNodeWithText("По сторонам").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(BorderWidths.EDGES, SettingsRepo.current.borderWidths(false)) }
        screenshot("capsule-border-edges")
        compose.onNodeWithTag("appearance-preview").assertIsDisplayed()
        compose.onNodeWithText("Одинаковая толщина").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(BorderWidths.UNIFORM, SettingsRepo.current.borderWidths(false)) }
        compose.onNodeWithText("Без рамки").performScrollTo().performClick()
        compose.runOnIdle { assertFalse(SettingsRepo.current.resolveOutline(false).visible) }
    }

    @Test fun previewDoesNotReleaseOrHoldRealNotifications() {
        openColors()
        compose.runOnIdle { IslandBus.noticeHold.value = true }
        compose.onNodeWithText("Карточка").performClick()
        compose.onNodeWithText("Сообщение").performClick()
        compose.onNodeWithTag("appearance-preview").assertIsDisplayed()
        compose.onNodeWithContentDescription("Назад").assertIsDisplayed()
        compose.onNodeWithText("Цвет и рамка").assertIsDisplayed()
        compose.runOnIdle { assertTrue(IslandBus.noticeHold.value) }
        compose.onNodeWithTag("appearance-preview").assertHasNoClickAction()
        compose.onAllNodes(hasAnyAncestor(hasTestTag("appearance-preview")) and hasClickAction()).assertCountEquals(0)
        screenshot("expanded-message")
        compose.onNodeWithText("Тень").performScrollTo()
        compose.onNodeWithTag("appearance-preview").assertIsDisplayed()
        compose.runOnIdle { assertTrue(IslandBus.noticeHold.value) }
    }

    @Test fun systemEventsHaveOneHomeAndHardwareReadings() {
        compose.onNodeWithText("Функции").performClick()
        compose.onNodeWithText("Поведение").performScrollTo().performClick()
        compose.onNodeWithText("VPN").assertDoesNotExist()
        compose.onNodeWithContentDescription("Назад").performClick()
        compose.onNodeWithText("События").performScrollTo().performClick()
        compose.onNode(hasText("VPN") and hasClickAction()).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Подключения").assertExists()
        screenshot("events-connections")
        compose.onNodeWithText("Отладка USB и Wi-Fi").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Для разработчиков").assertExists()
        screenshot("events-debugging")
    }

    @Test fun eventPreviewAndTimingKeepRealEventsSeparate() {
        compose.runOnIdle { SettingsRepo.update { copy(messageSeconds = 7) } }
        openFeature("События")
        compose.onNodeWithContentDescription("VPN, Вкл").assertIsDisplayed()
        screenshot("events")
        val duration = compose.onNodeWithContentDescription("Время на экране").performScrollTo()
        duration.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "2,5 с"))
        increaseSlider(duration)
        compose.runOnIdle { assertEquals(3_000, SettingsRepo.current.noticeDurationMs) }
        duration.performSemanticsAction(SemanticsActions.SetProgress) { it(1.5f) }
        compose.runOnIdle { assertEquals(1_500, SettingsRepo.current.noticeDurationMs) }
        duration.performSemanticsAction(SemanticsActions.SetProgress) { it(10f) }
        val delay = compose.onNodeWithContentDescription("Задержка перед показом").performScrollTo()
        delay.performSemanticsAction(SemanticsActions.SetProgress) { it(2.3f) }
        increaseSlider(delay)
        compose.runOnIdle { assertEquals(2_400, SettingsRepo.current.noticeDelayMs) }
        delay.performSemanticsAction(SemanticsActions.SetProgress) { it(3f) }
        compose.runOnIdle {
            assertEquals(10_000, SettingsRepo.current.noticeDurationMs)
            assertEquals(3_000, SettingsRepo.current.noticeDelayMs)
            assertEquals(7, SettingsRepo.current.messageSeconds)
        }
        val realNotice = compose.runOnIdle { IslandBus.notice.value }
        val replay = compose.onNodeWithText("Повторить")
        if (!replay.isDisplayed()) replay.performScrollTo()
        val replayId = replay.fetchSemanticsNode().id
        replay.performClick()
        assertEquals(replayId, replay.fetchSemanticsNode().id)
        compose.onNodeWithContentDescription("VPN, Вкл").assertIsDisplayed()
        compose.onNodeWithText("75%").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Наушники, Подключено").assertIsDisplayed()
        compose.runOnIdle { assertEquals(realNotice, IslandBus.notice.value) }
        delay.performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        compose.runOnIdle { assertEquals(0, SettingsRepo.current.noticeDelayMs) }
    }

    @Test fun eventRowsEditExistingSettingsOnce() {
        openFeature("События")
        toggleSetting("Зарядка", IslandSettings::evCharging)
        toggleSetting("Низкий заряд", IslandSettings::evLowBattery)
        toggleSetting("Wi-Fi", IslandSettings::evWifi)
        toggleSetting("Наушники Bluetooth", IslandSettings::evHeadset)
        toggleSetting("USB-устройства", IslandSettings::evUsb)
        toggleSetting("VPN", IslandSettings::evVpn)
        toggleSetting("Точка доступа", IslandSettings::evHotspot)
        toggleSetting("Режим полёта", IslandSettings::evAirplane)
        toggleSetting("Не беспокоить", IslandSettings::evDnd)
        toggleSetting("Режим громкости", IslandSettings::evRinger)
        toggleSetting("Режим яркости", IslandSettings::evBrightness)
        toggleSetting("Отладка USB и Wi-Fi", IslandSettings::evDebugging)
        toggleSetting("Приложите к терминалу", IslandSettings::evPayReady)
        toggleSetting("Подсказка при открытии банка", IslandSettings::payHintOnOpen)
        toggleSetting("Оплачено", IslandSettings::evPaySuccess)
        toggleSetting("Будильник поставлен", IslandSettings::evAlarmSet)
        toggleSetting("Замок на экране блокировки", IslandSettings::evLock)
        toggleSetting("Разблокировка устройства", IslandSettings::evUnlock)
        compose.runOnIdle {
            assertTrue(NewFeature.WIFI_EVENT.name in SettingsRepo.featureDiscovery.seen.value)
            assertTrue(NewFeature.HEADSET_EVENT.name in SettingsRepo.featureDiscovery.seen.value)
        }
        val wifi = compose.runOnIdle { SettingsRepo.current.evWifi }
        val back = compose.onNodeWithContentDescription("Назад")
        if (!back.isDisplayed()) back.performScrollTo()
        back.performClick()
        compose.onNodeWithText("События").performScrollTo().performClick()
        val row = compose.onNode(hasText("Wi-Fi") and hasClickAction()).performScrollTo()
        if (wifi) row.assertIsOn() else row.assertIsOff()
    }

    @Test fun cardGroupsKeepTheirControlsAndMediaSelection() {
        val selected = setOf("com.android.settings")
        compose.runOnIdle {
            SettingsRepo.update { copy(cardMedia = true, mediaOnlySelectedApps = false, mediaAllowedApps = selected,
                cardCharging = true, cardProgress = true, cardLive = true) }
        }
        openFeature("Динамические карточки")
        screenshot("cards")
        toggleSetting("Только выбранные плееры", IslandSettings::mediaOnlySelectedApps)
        compose.onNodeWithText("Приложения для плеера").performScrollTo().performClick()
        compose.onNodeWithText("Готово (1)").performClick()
        toggleSetting("Управление плеером", IslandSettings::cardMedia)
        compose.onNodeWithText("Приложения для плеера").assertDoesNotExist()
        toggleSetting("Управление плеером", IslandSettings::cardMedia)
        compose.onNodeWithText("Выбрано: 1").assertExists()
        compose.runOnIdle { assertEquals(selected, SettingsRepo.current.mediaAllowedApps) }
        toggleSetting("Звонки", IslandSettings::cardCall)
        toggleSetting("Таймер и секундомер", IslandSettings::cardTimer)
        toggleSetting("Кнопки для «Часов»", IslandSettings::clockAutoTap)
        toggleSetting("Таймер от помощника", IslandSettings::timerFromAssistant)
        toggleSetting("Будильник", IslandSettings::cardAlarm)
        toggleSetting("Управление вспышкой", IslandSettings::cardTorch)
        toggleSetting("Диктофон и запись экрана", IslandSettings::cardRecording)
        toggleSetting("Только при подключении", IslandSettings::chargingBrief)
        toggleSetting("Индикатор зарядки", IslandSettings::cardCharging)
        toggleSetting("Только процент заряда", IslandSettings::batteryPercentOnly)
        toggleSetting("Общая скорость сети", IslandSettings::showNetworkRate)
        toggleSetting("Индикатор прогресса", IslandSettings::cardProgress)
        toggleSetting("Скорость сети в пустой капсуле", IslandSettings::idleNetworkRate)
        toggleSetting("Показывать плашку новой активности", IslandSettings::liveBanner)
        toggleSetting("Навигация, такси и доставка", IslandSettings::cardLive)
        toggleSetting("Пасхалки", IslandSettings::easterEggs)
        compose.onNodeWithContentDescription("Инструкция").performScrollTo().performClick()
        compose.onNodeWithText("Инструкция").assertIsDisplayed()
    }

    @Test fun playerAppearanceHasOneHomeAndUpdatesExistingSettings() {
        compose.onNodeWithText("Функции").performClick()
        compose.onNodeWithText("Динамические карточки").performScrollTo().performClick()
        compose.onNodeWithText("Управление плеером").assertIsDisplayed()
        compose.onNodeWithText("Стиль плеера").assertDoesNotExist()
        compose.onNodeWithText("Виниловая обложка").assertDoesNotExist()
        screenshot("dynamic-cards")
        compose.onNodeWithContentDescription("Назад").performClick()

        compose.onAllNodesWithText("Оформление").onLast().performClick()
        compose.onNodeWithText("Плеер").performScrollTo().performClick()
        compose.onNodeWithText("Стиль плеера").performScrollTo().performClick()
        compose.onNodeWithText("Волны").performClick()
        compose.onNodeWithText("Обложка").performScrollTo().performClick()
        compose.onNodeWithText("Виниловая пластинка").performClick()
        compose.runOnIdle {
            assertEquals(PlayerStyle.WAVES, SettingsRepo.current.playerStyle)
            assertTrue(SettingsRepo.current.vinylArt)
            assertEquals(VinylStyle.RECORD, SettingsRepo.current.vinylStyle)
        }
        screenshot("player-appearance")
        compose.onNodeWithText("Капсула").performClick()
        compose.onNodeWithText("Песня в капсуле").performScrollTo().performClick()
        compose.onNodeWithText("Название и исполнитель").performClick()
        compose.runOnIdle { assertEquals(CompactTrackInfo.TITLE_ARTIST, SettingsRepo.current.compactTrackInfo) }
    }

    @Test fun searchOpensTheCapsulePlayerSettings() {
        compose.onAllNodesWithText("Оформление").onLast().performClick()
        compose.onNodeWithContentDescription("Поиск по настройкам").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Песня в капсуле")
        compose.onNode(hasText("Песня в капсуле") and hasClickAction() and !hasSetTextAction()).performScrollTo().performClick()
        compose.onNodeWithText("Стиль плеера").assertDoesNotExist()
        compose.onNodeWithText("Песня в капсуле").assertIsDisplayed()
    }

    @Test fun cardPlacementIsInExpansionAndGlowDetailsStartCollapsed() {
        compose.runOnIdle { SettingsRepo.update { copy(fxGlow = true, expandBelowStatusBar = false) } }
        compose.onAllNodesWithText("Оформление").onLast().performClick()
        compose.onNodeWithText("Эффекты", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("Карточки под строкой состояния").assertDoesNotExist()
        compose.onNodeWithText("Мягкость").assertDoesNotExist()
        compose.onNodeWithText("Дополнительные параметры").performScrollTo().performClick()
        compose.onNodeWithText("Мягкость").performScrollTo().assertIsDisplayed()
        screenshot("glow-controls")
        compose.onNodeWithContentDescription("Назад").performClick()

        compose.onNodeWithText("Раскрытие острова").performScrollTo().performClick()
        compose.onNodeWithText("Карточки под строкой состояния").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(SettingsRepo.current.expandBelowStatusBar) }
    }
}
