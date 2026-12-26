package com.akira.island.ui.screens

import android.media.AudioManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.akira.island.R
import com.akira.island.core.AlarmInfo
import com.akira.island.core.Notice
import com.akira.island.core.PayReady
import com.akira.island.data.IslandSettings
import com.akira.island.data.NewFeature
import com.akira.island.data.SettingsRepo
import com.akira.island.island.Act
import com.akira.island.island.PreviewScene
import com.akira.island.service.ConnectionEvent
import com.akira.island.service.HotspotMonitor
import com.akira.island.service.HotspotStatus
import com.akira.island.service.LOW_BATTERY_THRESHOLD
import com.akira.island.service.SystemEventNotices
import com.akira.island.service.SystemEventObservation
import com.akira.island.ui.Group
import com.akira.island.ui.GroupSlider
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.HeadsetBatteryExamples
import com.akira.island.ui.Page
import com.akira.island.ui.Pos
import com.akira.island.ui.SectionHeader
import com.akira.island.ui.Tile
import com.akira.island.ui.Ui
import com.akira.island.ui.settingsStrings
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EventsScreen(onBack: () -> Unit) {
    val strings = settingsStrings()
    val context = LocalContext.current
    val notices = remember(context) { SystemEventNotices(context) }
    val s by SettingsRepo.state.collectAsState()
    val readings by SystemEventObservation.state.collectAsState()
    val hotspot by HotspotMonitor.state.collectAsState()
    var example by remember { mutableStateOf(EventExample(ConnectionEvent.VPN.notice(true))) }
    var playback by remember { mutableIntStateOf(0) }
    var pendingExample by remember { mutableStateOf<EventExample?>(null) }
    val previewRequester = remember { BringIntoViewRequester() }

    fun showExample(next: EventExample) {
        example = next
        playback++
    }
    fun set(block: IslandSettings.() -> IslandSettings) {
        val before = SettingsRepo.current
        SettingsRepo.update(block)
        eventExample(before, SettingsRepo.current, notices)?.let(::showExample)
    }
    fun seconds(millis: Int) = strings.getString(R.string.events_seconds, millis / 1000f)
    fun updateTiming(block: IslandSettings.() -> IslandSettings): Boolean {
        val before = SettingsRepo.current
        SettingsRepo.update(block)
        if (before == SettingsRepo.current) return false
        playback++
        return true
    }

    LaunchedEffect(pendingExample) {
        val next = pendingExample ?: return@LaunchedEffect
        previewRequester.bringIntoView()
        showExample(next)
        pendingExample = null
    }
    val selectExample: (Notice) -> Unit = { pendingExample = EventExample(it) }
    Page(strings.getString(R.string.events_title), onBack, preview = {
        Box(Modifier.bringIntoViewRequester(previewRequester)) {
            EventExamplePreview(example, s, playback) { playback++ }
        }
    }) {
        SectionHeader(strings.getString(R.string.events_display))
        Group {
            GroupSlider(Pos.First, null, strings.getString(R.string.events_duration), s.noticeDurationMs / 1000f,
                1.5f..10f, seconds(s.noticeDurationMs), reserveLabel = seconds(10_000), accessibilitySteps = 16,
                onAccessibleChange = { value -> updateTiming { copy(noticeDurationMs = (value * 2).roundToInt() * 500) } },
            ) { value ->
                updateTiming { copy(noticeDurationMs = (value * 2).toInt() * 500) }
            }
            GroupSlider(Pos.Last, null, strings.getString(R.string.events_delay), s.noticeDelayMs / 1000f,
                0f..3f, seconds(s.noticeDelayMs), reserveLabel = seconds(3_000), accessibilitySteps = 29,
                onAccessibleChange = { value -> updateTiming { copy(noticeDelayMs = (value * 10).roundToInt() * 100) } },
            ) { value ->
                updateTiming { copy(noticeDelayMs = (value * 10).toInt() * 100) }
            }
        }
        SettingsHint(strings.getString(R.string.events_timing_hint))
        SectionHeader(strings.getString(R.string.events_battery))
        Group {
            GroupToggle(Pos.First, Icons.Outlined.Bolt, strings.getString(R.string.events_charging),
                strings.getString(R.string.events_charging_hint),
                s.evCharging, color = Tile.Battery, newFeature = NewFeature.CHARGING_EVENT) { set { copy(evCharging = it) } }
            GroupToggle(Pos.Last, Icons.Outlined.BatteryAlert, strings.getString(R.string.events_low_battery),
                strings.getString(R.string.events_low_battery_hint, LOW_BATTERY_THRESHOLD),
                s.evLowBattery, color = Tile.Battery) { set { copy(evLowBattery = it) } }
        }

        SectionHeader(strings.getString(R.string.events_connections))
        Group {
            GroupToggle(Pos.First, Icons.Outlined.Wifi, strings.getString(R.string.events_wifi), strings.getString(R.string.events_connection_hint),
                s.evWifi, color = Tile.Connection, newFeature = NewFeature.WIFI_EVENT,
                newFeatureLabel = strings.getString(R.string.events_new)) { set { copy(evWifi = it) } }
            GroupToggle(Pos.Middle, Icons.Outlined.Headphones, strings.getString(R.string.events_headphones),
                strings.getString(R.string.events_headphones_hint),
                s.evHeadset, color = Tile.Connection, newFeature = NewFeature.HEADSET_EVENT,
                newFeatureLabel = strings.getString(R.string.events_new)) { set { copy(evHeadset = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.Usb, strings.getString(R.string.events_usb), strings.getString(R.string.events_connection_hint),
                s.evUsb, color = Tile.Connection, newFeature = NewFeature.USB_EVENT) { set { copy(evUsb = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.VpnKey, strings.getString(R.string.events_vpn), strings.getString(R.string.events_vpn_hint),
                s.evVpn, color = Tile.Connection) { on -> set { copy(evVpn = on) } }
            GroupToggle(Pos.Last, Icons.Rounded.WifiTethering, strings.getString(R.string.events_hotspot), strings.getString(R.string.events_hotspot_hint),
                s.evHotspot, color = Tile.Connection) { on -> set { copy(evHotspot = on) } }
        }
        HeadsetBatteryExamples(selectExample)
        if (!readings.observing) SettingsHint(strings.getString(R.string.events_inactive))
        EventReading(ConnectionEvent.VPN, readings.vpn, readings.observing, selectExample)
        EventReading(ConnectionEvent.HOTSPOT, readings.hotspot, readings.observing, selectExample)
        if (s.evHotspot && hotspot.enabled == true) SettingsHint(hotspot.clients?.let {
            strings.getString(R.string.events_clients, it)
        } ?: strings.getString(R.string.events_clients_unknown))
        if (readings.observing && readings.hotspot == null) SettingsHint(strings.getString(R.string.events_hotspot_unavailable))

        SectionHeader(strings.getString(R.string.events_modes))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.AirplanemodeActive, strings.getString(R.string.events_airplane),
                strings.getString(R.string.events_on_off_hint),
                s.evAirplane, color = Tile.Orange, newFeature = NewFeature.AIRPLANE_EVENT) { set { copy(evAirplane = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.DoNotDisturbOn, strings.getString(R.string.events_dnd),
                strings.getString(R.string.events_dnd_hint),
                s.evDnd, color = Tile.Indigo) { set { copy(evDnd = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.Vibration, strings.getString(R.string.events_ringer),
                strings.getString(R.string.events_ringer_hint),
                s.evRinger, color = Tile.Pink) { set { copy(evRinger = it) } }
            GroupToggle(Pos.Last, Icons.Rounded.BrightnessAuto, strings.getString(R.string.events_brightness),
                strings.getString(R.string.events_brightness_hint),
                s.evBrightness, color = Tile.Yellow) { set { copy(evBrightness = it) } }
        }

        SectionHeader(strings.getString(R.string.events_developer))
        GroupToggle(Pos.Single, Icons.Rounded.DeveloperMode, strings.getString(R.string.events_adb),
            strings.getString(R.string.events_adb_hint),
            s.evDebugging, color = Tile.Gray) { on -> set { copy(evDebugging = on) } }
        EventReading(ConnectionEvent.USB_DEBUG, readings.usbDebug, readings.observing, selectExample)
        EventReading(ConnectionEvent.WIRELESS_DEBUG, readings.wirelessDebug, readings.observing, selectExample)

        SectionHeader(strings.getString(R.string.events_payments))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.Nfc, strings.getString(R.string.events_pay_ready),
                strings.getString(R.string.events_pay_ready_hint),
                s.evPayReady, color = Tile.Blue) { set { copy(evPayReady = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.AccountBalance, strings.getString(R.string.events_pay_open),
                strings.getString(R.string.events_pay_open_hint),
                s.payHintOnOpen, color = Tile.Gray) { set { copy(payHintOnOpen = it) } }
            GroupToggle(Pos.Last, Icons.Rounded.CheckCircle, strings.getString(R.string.events_paid),
                strings.getString(R.string.events_paid_hint),
                s.evPaySuccess, color = Tile.Green) { set { copy(evPaySuccess = it) } }
        }

        com.akira.island.face.FaceSettings(s.faceUnlockOnly) { set { copy(faceUnlockOnly = it) } }

        SectionHeader(strings.getString(R.string.events_other))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.Alarm, strings.getString(R.string.events_alarm_set),
                strings.getString(R.string.events_alarm_set_hint),
                s.evAlarmSet, color = Tile.Orange) { set { copy(evAlarmSet = it) } }
            GroupToggle(Pos.Middle, Icons.Rounded.Lock, strings.getString(R.string.events_lock),
                strings.getString(R.string.events_lock_hint),
                s.evLock, color = Tile.Indigo) { set { copy(evLock = it) } }
            GroupToggle(Pos.Last, Icons.Rounded.LockOpen, strings.getString(R.string.events_unlock),
                strings.getString(R.string.events_unlock_hint),
                s.evUnlock, color = Tile.Purple) { set { copy(evUnlock = it) } }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventReading(kind: ConnectionEvent, value: Boolean?, observing: Boolean, onExample: (Notice) -> Unit) {
    val strings = settingsStrings()
    val state = when {
        !observing -> R.string.events_reading_inactive
        value == true -> R.string.events_reading_on
        value == false -> R.string.events_reading_off
        else -> R.string.events_reading_unknown
    }
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(kind.title + " · " + strings.getString(state), color = Ui.Sub,
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterVertically))
        TextButton(onClick = { onExample(kind.notice(value != true)) },
            modifier = Modifier.align(Alignment.CenterVertically).heightIn(min = 48.dp)) {
            Text(strings.getString(R.string.events_example))
        }
    }
}

private data class EventExample(
    val activity: Act? = null,
    val scene: PreviewScene = PreviewScene.MUSIC,
    val keyguard: Boolean = false,
) {
    constructor(notice: Notice) : this(activity = Act.NoticeA(notice))
}

private enum class PreviewPhase { WAITING, VISIBLE, FINISHED }

@Composable
private fun EventExamplePreview(example: EventExample, s: IslandSettings, playback: Int, onReplay: () -> Unit) {
    val strings = settingsStrings()
    val waitMs = if (s.reduceEffects) 0L else s.noticeDelayMs.toLong()
    var phase by remember(playback, waitMs) {
        mutableStateOf(if (playback > 0 && waitMs > 0) PreviewPhase.WAITING else PreviewPhase.VISIBLE)
    }
    LaunchedEffect(playback, waitMs, s.noticeDurationMs) {
        if (playback == 0) return@LaunchedEffect
        if (waitMs > 0) delay(waitMs)
        phase = PreviewPhase.VISIBLE
        val extra = (example.activity as? Act.NoticeA)?.n?.extraMs ?: 0L
        delay(s.noticeDurationMs + extra)
        phase = PreviewPhase.FINISHED
    }
    SettingsPreview(
        scene = example.scene,
        event = example.activity,
        eventShown = phase == PreviewPhase.VISIBLE,
        previewKeyguard = example.keyguard,
        replayKey = playback,
        previewTitle = strings.getString(R.string.events_preview),
        hiddenLabel = strings.getString(if (phase == PreviewPhase.WAITING) R.string.events_preview_waiting
            else R.string.events_preview_finished),
        headerAction = {
            TextButton(onClick = onReplay, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Rounded.Replay, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.getString(R.string.events_replay))
            }
        },
        footer = {
            Text(strings.getString(R.string.events_preview_hint), color = Ui.Sub,
                style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        },
    )
}

private fun eventExample(old: IslandSettings, current: IslandSettings, notices: SystemEventNotices): EventExample? = when {
    old.evCharging != current.evCharging ->
        if (current.evCharging) EventExample(scene = PreviewScene.CHARGING) else EventExample(notices.unplugged(75))
    old.evLowBattery != current.evLowBattery -> EventExample(notices.lowBattery(LOW_BATTERY_THRESHOLD))
    old.evWifi != current.evWifi -> EventExample(notices.wifi(current.evWifi))
    old.evHeadset != current.evHeadset -> EventExample(notices.headset(current.evHeadset, level = 75))
    old.evUsb != current.evUsb -> EventExample(notices.usb(current.evUsb))
    old.evVpn != current.evVpn -> EventExample(ConnectionEvent.VPN.notice(current.evVpn))
    old.evHotspot != current.evHotspot ->
        if (current.evHotspot) EventExample(Act.HotspotA(HotspotStatus(enabled = true, clients = 2)))
        else EventExample(ConnectionEvent.HOTSPOT.notice(false))
    old.evAirplane != current.evAirplane -> EventExample(notices.airplane(current.evAirplane))
    old.evDnd != current.evDnd -> EventExample(notices.doNotDisturb(current.evDnd))
    old.evRinger != current.evRinger ->
        notices.ringer(if (current.evRinger) AudioManager.RINGER_MODE_NORMAL else AudioManager.RINGER_MODE_SILENT)
            ?.let(::EventExample)
    old.evBrightness != current.evBrightness -> EventExample(notices.brightness(current.evBrightness))
    old.evDebugging != current.evDebugging -> EventExample(ConnectionEvent.USB_DEBUG.notice(current.evDebugging))
    old.evPayReady != current.evPayReady || old.payHintOnOpen != current.payHintOnOpen ->
        EventExample(Act.PayA(PayReady("preview", null)))
    old.evPaySuccess != current.evPaySuccess -> EventExample(notices.paid("250 ₽"))
    old.evAlarmSet != current.evAlarmSet ->
        EventExample(notices.alarm(AlarmInfo(System.currentTimeMillis() + 6 * 3_600_000L, null, null)))
    old.evLock != current.evLock -> EventExample(activity = Act.Idle, scene = PreviewScene.IDLE, keyguard = true)
    old.evUnlock != current.evUnlock -> EventExample(notices.unlocked())
    else -> null
}
