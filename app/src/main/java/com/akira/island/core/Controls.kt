package com.akira.island.core

import com.akira.island.service.CallMonitor
import com.akira.island.service.SPOTIFY_PACKAGE
import com.akira.island.service.spotifySavedState
import com.akira.island.service.trackMetadata
import com.akira.island.data.LauncherVisibility

import android.app.ActivityOptions
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.SystemClock
import android.view.KeyEvent
import android.widget.Toast

/** Retry rejected dispatches only, since a dispatched media command may run asynchronously. */
internal fun dispatchMediaCommand(preferTransport: Boolean, transport: () -> Unit, mediaKey: () -> Boolean) {
    if (preferTransport && runCatching(transport).isSuccess) return
    if (!runCatching(mediaKey).getOrDefault(false) && !preferTransport) runCatching(transport)
}

/** Команды, которые капсула отдаёт системе: плеер, таймер, фонарик, громкость. */
object Controls {
    @Volatile
    var mediaController: MediaController? = null

    // Подставляет IslandService, пока он запущен
    var torchOn: () -> Unit = {}
    var torchOff: () -> Unit = {}
    var torchLevel: (Int) -> Unit = {}

    fun expand(id: String) {
        IslandBus.lyricsPreviewActive.value = false
        IslandBus.focus.value = id
        IslandBus.expanded.value = true
    }

    fun collapse() {
        IslandBus.expanded.value = false
        IslandBus.focus.value = null
    }

    // Плеер

    /** Своя кнопка плеера — «Нравится» или «Не нравится». */
    fun playerAction(context: Context, action: PlayerAction, track: MediaInfo) {
        val current = IslandBus.media.value ?: return
        if (current.key != track.key || action !in listOf(current.like, current.dislike)) return
        val controller = mediaController?.takeIf { it.packageName == track.pkg } ?: return
        if (track.pkg == SPOTIFY_PACKAGE) {
            if (IslandBus.locked.value || track.sessionToken != controller.sessionToken) return
            val liveKey = runCatching { controller.metadata?.trackMetadata()?.key(track.pkg) }.getOrNull()
            if (liveKey != track.key) return

            val intent = action.notificationIntent
            val dispatched = if (intent != null) {
                intent.creatorPackage == SPOTIFY_PACKAGE && send(context, intent)
            } else runCatching {
                val custom = controller.playbackState?.customActions?.firstOrNull {
                    it.action == action.action && spotifySavedState(it.action, it.name) == action.on
                } ?: return@runCatching false
                controller.transportControls.sendCustomAction(custom, custom.extras)
                true
            }.getOrDefault(false)
            if (!dispatched) openSpotifyForSaving(context, track)
            return
        }

        val pendingIntent = action.notificationIntent
        if (pendingIntent != null) {
            send(context, pendingIntent)
        } else runCatching {
            val customAction = controller.playbackState?.customActions?.firstOrNull { it.action == action.action } ?: return
            controller.transportControls.sendCustomAction(customAction, null)
        }
    }

    internal fun openSpotifyForSaving(context: Context, track: MediaInfo) {
        if (track.pkg != SPOTIFY_PACKAGE || IslandBus.media.value?.key != track.key || IslandBus.locked.value) return
        val activity = mediaController?.takeIf { it.packageName == track.pkg && it.sessionToken == track.sessionToken }?.sessionActivity
            ?.takeIf { it.creatorPackage == track.pkg }
        if (send(context, activity)) collapse() else openApp(context, track.pkg)
    }

    fun playPause(pkg: String? = null) {
        val controller = mediaController?.takeIf { pkg == null || it.packageName == pkg } ?: return
        runCatching {
            val playback = controller.playbackState
            val pause = playback?.state == PlaybackState.STATE_PLAYING || isPlaybackLoading(playback?.state)
            val action = if (pause) PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY
            val actions = playback?.actions ?: 0L
            val key = when {
                actions and PlaybackState.ACTION_PLAY_PAUSE != 0L -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                pause -> KeyEvent.KEYCODE_MEDIA_PAUSE
                else -> KeyEvent.KEYCODE_MEDIA_PLAY
            }
            dispatchMediaCommand(actions and action != 0L,
                { if (pause) controller.transportControls.pause() else controller.transportControls.play() },
                { controller.dispatchMediaPress(key) },
            )
        }
    }

    fun next(pkg: String? = null) = track(pkg, PlaybackState.ACTION_SKIP_TO_NEXT, KeyEvent.KEYCODE_MEDIA_NEXT) { skipToNext() }

    fun prev(pkg: String? = null) = track(pkg, PlaybackState.ACTION_SKIP_TO_PREVIOUS, KeyEvent.KEYCODE_MEDIA_PREVIOUS) { skipToPrevious() }

    private fun track(pkg: String?, action: Long, key: Int, command: MediaController.TransportControls.() -> Unit) {
        val controller = mediaController?.takeIf { pkg == null || it.packageName == pkg } ?: return
        runCatching { controller.transportOrKey(action, key, command) }
    }

    private fun MediaController.transportOrKey(action: Long, key: Int, command: MediaController.TransportControls.() -> Unit) {
        val actions = playbackState?.actions ?: 0L
        dispatchMediaCommand(actions and action != 0L, { transportControls.command() }, { dispatchMediaPress(key) })
    }

    private fun MediaController.dispatchMediaPress(key: Int): Boolean {
        val now = SystemClock.uptimeMillis()
        val handled = dispatchMediaButtonEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, key, 0))
        val releaseHandled = runCatching {
            dispatchMediaButtonEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, key, 0))
        }.getOrDefault(false)
        return handled || releaseHandled
    }

    fun seekTo(ms: Long, pkg: String? = null) {
        val controller = mediaController?.takeIf { pkg == null || it.packageName == pkg } ?: return
        runCatching { controller.transportControls.seekTo(ms) }
    }

    // Таймер

    fun startTimer(minutes: Int) {
        val total = minutes.coerceIn(1, 99) * 60_000L
        IslandBus.timer.value = TimerState(total, SystemClock.elapsedRealtime() + total)
    }

    fun startTimerSeconds(seconds: Int) {
        val total = seconds * 1000L
        IslandBus.timer.value = TimerState(total, SystemClock.elapsedRealtime() + total)
    }

    fun pauseTimer() {
        val t = IslandBus.timer.value ?: return
        if (t.pausedLeft == null && !t.ringing) {
            IslandBus.timer.value = t.copy(pausedLeft = t.left(SystemClock.elapsedRealtime()))
        }
    }

    fun resumeTimer() {
        val t = IslandBus.timer.value ?: return
        val left = t.pausedLeft ?: return
        if (!t.ringing) IslandBus.timer.value = t.copy(endAt = SystemClock.elapsedRealtime() + left, pausedLeft = null)
    }

    fun cancelTimer() {
        IslandBus.timer.value = null
        if (IslandBus.focus.value == "timer") collapse()
    }

    // Секундомер

    fun startStopwatch() {
        IslandBus.stopwatch.value = StopwatchState(SystemClock.elapsedRealtime(), 0)
    }

    fun toggleStopwatch() {
        val w = IslandBus.stopwatch.value ?: return
        val now = SystemClock.elapsedRealtime()
        IslandBus.stopwatch.value =
            if (w.running) StopwatchState(null, w.elapsed(now)) else StopwatchState(now, w.accumulated)
    }

    fun stopStopwatch() {
        IslandBus.stopwatch.value = null
        if (IslandBus.focus.value == "stopwatch") collapse()
    }

    // Прочее

    fun openApp(context: Context, pkg: String) {
        if (launchApp(context, pkg)) collapse()
    }

    private fun launchApp(context: Context, pkg: String): Boolean {
        val opened = runCatching {
            val intent = if (pkg == context.packageName) LauncherVisibility.settingsIntent(context)
                else context.packageManager.getLaunchIntentForPackage(pkg)
            if (intent == null) return@runCatching false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (opened || pkg == context.packageName || Build.VERSION.SDK_INT < 33) return opened
        // The launcher sender can resolve installed apps that are not visible to PackageManager queries.
        return runCatching {
            val sender = context.packageManager.getLaunchIntentSenderForPackage(pkg)
            context.startIntentSender(sender, null, Intent.FLAG_ACTIVITY_NEW_TASK, Intent.FLAG_ACTIVITY_NEW_TASK, 0)
        }.isSuccess
    }

    /** Нажать кнопку из уведомления (ответить, отклонить, открыть). */
    fun send(context: Context, intent: PendingIntent?): Boolean {
        intent ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                intent.send(context, 0, null, null, null, null, options.toBundle())
            } else {
                intent.send()
            }
        }.isSuccess
    }

    internal fun openNotice(context: Context, notice: Notice) {
        val message = notice.message ?: return
        if (IslandBus.notice.value?.id != notice.id || !openNotificationTarget(context, message.intent, message.pkg)) return
        if (IslandBus.notice.value?.id == notice.id) {
            IslandBus.messageDetail.value = false
            IslandBus.noticeHold.value = false
            IslandBus.notice.value = null
            collapse()
        }
    }

    internal fun openNotificationTarget(context: Context, intent: PendingIntent?, pkg: String): Boolean {
        if (IslandBus.locked.value || IslandBus.reply.value != null) return false
        if (send(context, intent) || launchApp(context, pkg)) return true
        Toast.makeText(context, tr("Не удалось открыть приложение", "Couldn't open the app"), Toast.LENGTH_SHORT).show()
        return false
    }

    /** Отправить ответ через кнопку «Ответить» из уведомления — так же, как это делает шторка. */
    fun sendReply(context: Context, action: MsgAction, text: String): Boolean {
        val clean = text.trim()
        if (clean.isEmpty() || action.inputs.isEmpty()) return false
        return runCatching {
            val inputs = action.inputs.toTypedArray()
            val results = android.os.Bundle()
            inputs.forEach { results.putCharSequence(it.resultKey, clean) }
            val fill = Intent()
            android.app.RemoteInput.addResultsToIntent(inputs, fill, results)
            action.intent.send(context, 0, fill)
        }.isSuccess
    }

    // Звонки: сначала кнопка из уведомления звонилки, иначе системный сервис звонков

    @Suppress("DEPRECATION", "MissingPermission")
    fun answerCall(context: Context, call: CallInfo) {
        if (call.key == TEST_CALL) {
            IslandBus.calls.value = IslandBus.calls.value + (TEST_CALL to call.copy(incoming = false, base = System.currentTimeMillis()))
            return
        }
        if (send(context, call.answer)) return
        // A VoIP notification must never answer an unrelated cellular call.
        if (call.key != CallMonitor.KEY && call.pkg != runCatching { context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull()) {
            if (!send(context, call.open)) openApp(context, call.pkg)
            return
        }
        val ok = runCatching { context.getSystemService(TelecomManager::class.java)!!.acceptRingingCall() }.isSuccess
        if (!ok) showCallScreen(context, call)
    }

    @Suppress("DEPRECATION", "MissingPermission")
    fun endCall(context: Context, call: CallInfo) {
        if (call.key == TEST_CALL) {
            IslandBus.calls.value = IslandBus.calls.value - TEST_CALL
            collapse()
            return
        }
        if (send(context, if (call.incoming) call.decline else call.hangUp)) return
        if (call.key != CallMonitor.KEY && call.pkg != runCatching { context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage }.getOrNull()) {
            if (!send(context, call.open)) openApp(context, call.pkg)
            return
        }
        val ok = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            runCatching { context.getSystemService(TelecomManager::class.java)!!.endCall() }.getOrDefault(false)
        if (!ok) showCallScreen(context, call)
    }

    /**
     * Ответить или сбросить из острова не вышло — скорее всего, не дали разрешение «Звонки». Тогда открываем
     * экран звонка телефона: там кнопки работают всегда. Нет и его — звонилку.
     */
    @Suppress("MissingPermission")
    private fun showCallScreen(context: Context, call: CallInfo) {
        val telecom = context.getSystemService(TelecomManager::class.java)
        if (telecom != null && runCatching { telecom.showInCallScreen(false) }.isSuccess) return
        if (send(context, call.open)) return
        val dialer = runCatching { telecom?.defaultDialerPackage }.getOrNull()?.takeIf { it.isNotEmpty() } ?: call.pkg
        if (dialer.isNotEmpty()) openApp(context, dialer)
    }

    /** Смахнули входящий звонок вверх — он уходит из острова (звонок продолжается, ответить можно в звонилке). */
    fun hideIncomingCall() {
        IslandBus.callHidden.value = true
    }

    /** Скриншот без острова — остров на миг прячется, снимок делает Android (9+) */
    fun screenshot() {
        IslandBus.commands.tryEmit(ServiceCommand.SCREENSHOT)
    }

    /** Only a configured, explicit island gesture requests scrolling in the current app. */
    fun scrollToTop() {
        IslandBus.commands.tryEmit(ServiceCommand.SCROLL_TOP)
    }

    fun lockScreen() {
        IslandBus.commands.tryEmit(ServiceCommand.LOCK)
    }

    /** Выключить службу острова, например на время банковского приложения. Включить её снова можно только в настройках */
    fun turnOffIsland() {
        IslandBus.commands.tryEmit(ServiceCommand.TURN_OFF)
    }

    /**
     * Кнопка «Режим звука»: звонок → вибрация → без звука → звонок. «Без звука» Android разрешает только
     * с доступом к «Не беспокоить» — без него кнопка переключает звонок и вибрацию и открывает этот доступ.
     */
    fun cycleRinger(context: Context) {
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        val next = when (audio.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        val ok = runCatching { audio.ringerMode = next }.isSuccess
        if (!ok) {
            runCatching { audio.ringerMode = AudioManager.RINGER_MODE_NORMAL }
            openPolicyAccess(context)
        }
        IslandBus.ringer.value = audio.ringerMode
    }

    /** Кнопка «Не беспокоить»: включить или выключить. Без доступа открывает экран, где его дают. */
    fun toggleDnd(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (!nm.isNotificationPolicyAccessGranted) {
            openPolicyAccess(context)
            return
        }
        val on = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        runCatching {
            nm.setInterruptionFilter(if (on) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        }
        IslandBus.dnd.value = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    }

    private fun openPolicyAccess(context: Context) {
        collapse()
        runCatching {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun openCamera(context: Context) {
        runCatching {
            context.startActivity(Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    @Suppress("MissingPermission")
    fun openCall(context: Context, call: CallInfo) {
        if (call.key == TEST_CALL) return
        if (send(context, call.open)) return
        val telecom = context.getSystemService(TelecomManager::class.java)
        if (call.key != CallMonitor.KEY && call.pkg != runCatching { telecom?.defaultDialerPackage }.getOrNull()) {
            if (call.pkg.isNotEmpty()) openApp(context, call.pkg)
            return
        }
        if (runCatching { telecom?.showInCallScreen(false) }.isSuccess && telecom != null) return
        if (call.pkg.isNotEmpty()) openApp(context, call.pkg)
    }

    /** Пробный входящий звонок из приложения: кнопки работают, через 20 секунд он пропадает сам. */
    fun showTestCall() {
        val now = System.currentTimeMillis()
        IslandBus.calls.value = IslandBus.calls.value +
            (TEST_CALL to CallInfo(TEST_CALL, "", tr("Анна", "Anna"), null, true, now, now, null, null, null, null))
        IslandBus.scope.launch {
            delay(20_000)
            IslandBus.calls.value = IslandBus.calls.value - TEST_CALL
        }
    }

    const val TEST_CALL = "test-call"

    /** Пробная навигация: широкая плашка, потом капсула; через 10 секунд пропадает сама, даже если выйти из приложения. */
    fun showTestLive(context: Context) {
        val live = LiveInfo(
            key = TEST_LIVE, pkg = context.packageName, kind = LiveKind.NAV,
            title = tr("300 м", "300 m"), text = tr("Поверните направо на Тверскую улицу", "Turn right onto Main Street"), sub = "",
            icon = com.akira.island.service.NotificationParser.icon(context, context.packageName), art = null,
            postTime = System.currentTimeMillis(), open = null,
            distance = tr("300 м", "300 m"), eta = tr("Прибытие в 18:42 · 12 мин · 4,2 км", "Arrive 18:42 · 12 min · 4.2 km"), turn = Turn.RIGHT,
            expiresAt = System.currentTimeMillis() + TEST_LIVE_MS,
        )
        IslandBus.live.value = IslandBus.live.value + (TEST_LIVE to live)
        IslandBus.post(com.akira.island.service.LiveParser.banner(context, live))
        IslandBus.scope.launch {
            delay(TEST_LIVE_MS)
            IslandBus.live.value = IslandBus.live.value - TEST_LIVE
        }
    }

    private const val TEST_LIVE_MS = 10_000L
    const val TEST_LIVE = "test-live"

    /** Куда выводится звук: системная панель громкости с выбором устройства. */
    fun openOutput(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_VOLUME)
        } else {
            Intent(Settings.ACTION_SOUND_SETTINGS)
        }
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        collapse()
    }

}
