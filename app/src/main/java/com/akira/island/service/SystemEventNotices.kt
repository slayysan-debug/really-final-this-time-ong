package com.akira.island.service

import android.content.Context
import android.media.AudioManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.akira.island.R
import com.akira.island.core.AlarmInfo
import com.akira.island.core.Notice
import com.akira.island.core.NoticeStyle
import com.akira.island.core.Tints
import com.akira.island.core.tr
import com.akira.island.island.Ios

internal const val LOW_BATTERY_THRESHOLD = 5

/** Shared presentation for received system events and their local examples. */
internal class SystemEventNotices(private val context: Context) {
    private fun icon(id: Int) = Ios.load(context, id)
    private fun onOff(on: Boolean) = if (on) tr("Вкл", "On") else tr("Выкл", "Off")
    private fun connected(on: Boolean) = if (on) tr("Подключено", "Connected") else tr("Отключено", "Disconnected")

    fun wifi(on: Boolean) = Notice(
        "Wi-Fi", if (on) tr("Подключён", "Connected") else tr("Отключён", "Disconnected"),
        icon(R.drawable.ios_wifi), if (on) Tints.Blue else Tints.Gray,
    )

    fun usb(on: Boolean, name: String? = null) = Notice(
        name ?: tr("USB-устройство", "USB device"), connected(on),
        icon(R.drawable.ios_hardware_chip), if (on) Tints.Teal else Tints.Gray,
    )

    fun headset(on: Boolean, name: String? = null, level: Int? = null) = Notice(
        name ?: tr("Наушники", "Headphones"),
        icon = icon(R.drawable.ios_headset),
        tint = if (on) Tints.Green else Tints.Gray,
        ring = HeadsetBatteryTracker.ring(level).takeIf { on },
        caption = connected(on),
    )

    fun unplugged(level: Int) = Notice(
        tr("Отключено", "Unplugged"), if (level >= 0) "$level%" else null,
        icon(R.drawable.ios_battery_full), Tints.Orange, battery = level.takeIf { it >= 0 },
    )

    fun lowBattery(level: Int) = Notice(
        tr("Низкий заряд", "Low Battery"), "$level%", icon(R.drawable.ios_battery_dead), Tints.Red, battery = level,
    )

    fun airplane(on: Boolean) = Notice(
        tr("Режим полёта", "Airplane Mode"), onOff(on), icon(R.drawable.ios_airplane), if (on) Tints.Orange else Tints.Gray,
    )

    fun doNotDisturb(on: Boolean) = Notice(
        tr("Не беспокоить", "Do Not Disturb"), onOff(on), icon(R.drawable.ios_moon), if (on) Tints.Purple else Tints.Gray,
    )

    fun brightness(auto: Boolean) = Notice(
        tr("Яркость", "Brightness"), if (auto) tr("Авто", "Auto") else tr("Вручную", "Manual"),
        icon(if (auto) R.drawable.ios_sunny else R.drawable.ios_contrast), Tints.Yellow,
    )

    fun ringer(mode: Int): Notice? = when (mode) {
        AudioManager.RINGER_MODE_NORMAL -> Notice("", tr("Звонок", "Ring"), icon(R.drawable.ios_notifications),
            Color.White, style = NoticeStyle.PILL)
        AudioManager.RINGER_MODE_VIBRATE -> Notice("", tr("Вибрация", "Vibrate"), icon(R.drawable.ios_phone_portrait),
            Tints.Purple, style = NoticeStyle.PILL)
        AudioManager.RINGER_MODE_SILENT -> Notice("", tr("Без звука", "Silent"), icon(R.drawable.ios_notifications_off),
            Tints.Red, style = NoticeStyle.PILL)
        else -> null
    }

    fun unlocked() = Notice("", null, icon(R.drawable.ios_lock_open), Color.White, style = NoticeStyle.PILL)

    fun alarm(next: AlarmInfo) = Notice(
        title = tr("Будильник", "Alarm"),
        icon = icon(R.drawable.ios_alarm),
        tint = Tints.Orange,
        style = NoticeStyle.ALARM,
        alarm = next,
        extraMs = 2_000,
    )

    fun paid(amount: String, caption: String? = null, appIcon: ImageBitmap? = null) = Notice(
        title = tr("Оплачено", "Paid"),
        state = amount.ifBlank { null },
        icon = icon(R.drawable.ios_checkmark_circle),
        tint = Tints.Green,
        caption = caption,
        style = NoticeStyle.PAY_DONE,
        appIcon = appIcon,
        extraMs = 900,
    )
}
