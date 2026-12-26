package com.akira.island.island
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.zIndex

import com.akira.island.data.CompactTrackInfo
import com.akira.island.data.PlayerStyle
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.snap
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.pow
import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.updateTransition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.akira.island.core.BatteryInfo
import com.akira.island.core.ChronoInfo
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.Lyrics
import com.akira.island.core.NoticeStyle
import com.akira.island.core.RecordingKind
import com.akira.island.core.Tints
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.data.usesCardSurface
import com.akira.island.data.BubbleSide
import com.akira.island.data.Elasticity
import com.akira.island.data.MessageStyle
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import com.akira.island.data.SettingsRepo
import com.akira.island.data.shouldTimeOutIdle
import com.akira.island.data.shouldUpdateDeadlines
import com.akira.island.data.TapAction
import com.akira.island.service.CallMonitor
import com.akira.island.service.NavScreen
import com.akira.island.service.Inbox
import com.akira.island.service.PayMonitor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

/** Пример активности для подбора ширины: стрелка направо и «300 м». */
private val WidthDemo = com.akira.island.core.LiveInfo(
    key = "width-demo", pkg = "", kind = com.akira.island.core.LiveKind.NAV, title = "", text = "", sub = "",
    icon = null, art = null, postTime = 0L, open = null, distance = tr("300 м", "300 m"), turn = com.akira.island.core.Turn.RIGHT,
)

/** Цвет острова на экране «Размер и положение»: его нужно спрятать под вырезом камеры. */
val CalibrationRed = Color(0xFFFF6B6B)

/** Запас вокруг острова в окне: под тень, «желе» и пузырь. */
const val ISLAND_PAD_DP = 12

private data class Frame(
    val activityId: String,
    val expanded: Boolean,
    val packageName: String?,
    val presentation: String?,
)

private fun Act.motionFrame(expanded: Boolean): Frame {
    val presentation = when (this) {
        is Act.NoticeA -> n.style.name
        is Act.LiveA -> l.kind.name
        is Act.ChronoA -> c.recordingKind?.name ?: if (c.countDown) "countdown" else "stopwatch"
        is Act.CallA -> if (c.incoming) "incoming" else "active"
        is Act.TimerA -> if (t.ringing) "ringing" else null
        else -> null
    }
    return Frame(id, expanded, pkg, presentation)
}

@Composable
private fun sceneActivity(frame: Frame, target: Frame, activity: Act): Act {
    val last = remember(frame) { arrayOf(activity) }
    if (frame == target) {
        SideEffect { last[0] = activity }
        return activity
    }
    return last[0]
}

@Composable
fun IslandOverlay(
    onBodyBounds: (Rect) -> Unit = {},
    onBubbleBounds: (Rect) -> Unit = {},
    onBackdropShape: ((BackdropGeometry) -> Unit)? = null,
    onBackdropSampler: (((() -> Unit)?) -> Unit)? = null,
    onIdleNetworkVisible: ((Boolean) -> Unit)? = null,
    rotation: Int = 0,
) {
    val haptic = rememberHaptic()
    val saved by SettingsRepo.state.collectAsState()
    val powerSave by IslandBus.powerSave.collectAsState()
    // Camera auto-detection is intentionally disabled; placement stays under manual user control.
    val s = remember(saved, powerSave) { saved.forPowerSave(powerSave).copy(autoCameraFit = false) }
    val media by IslandBus.media.collectAsState()
    val lyrics by IslandBus.lyrics.collectAsState()
    val lyricsPreviewActive by IslandBus.lyricsPreviewActive.collectAsState()
    val progress by IslandBus.progress.collectAsState()
    val chrono by IslandBus.chrono.collectAsState()
    val calls by IslandBus.calls.collectAsState()
    val live by IslandBus.live.collectAsState()
    val torch by IslandBus.torch.collectAsState()
    val timer by IslandBus.timer.collectAsState()
    val stopwatch by IslandBus.stopwatch.collectAsState()
    val notice by IslandBus.notice.collectAsState()
    val battery by IslandBus.battery.collectAsState()
    val foreground by IslandBus.foregroundPackage.collectAsState()
    val expanded by IslandBus.expanded.collectAsState()
    val focus by IslandBus.focus.collectAsState()
    val pinned by IslandBus.pinnedActivity.collectAsState()
    val calibrating by IslandBus.calibrating.collectAsState()
    val nextAlarm by IslandBus.nextAlarm.collectAsState()
    val egg by IslandBus.egg.collectAsState()
    val payReady by IslandBus.payReady.collectAsState()
    val inbox by IslandBus.inbox.collectAsState()
    val hotspot by com.akira.island.service.HotspotMonitor.state.collectAsState()
    val shadeOpen by IslandBus.shadeOpen.collectAsState()
    LaunchedEffect(media == null, shadeOpen, calibrating) {
        if (lyricsPreviewActive && (media == null || shadeOpen || calibrating)) {
            IslandBus.lyricsPreviewActive.value = false
        }
    }
    // Будильник появляется в острове за 12 часов и уходит, когда прозвенел: просыпаемся ровно в эти два момента,
    // а не каждые полминуты. Пока телефон спит, ожидание стоит — поэтому со включением экрана пересчитываем
    val screenOn by IslandBus.screenOn.collectAsState()
    val displayState by IslandBus.displayState.collectAsState()
    // Off and on can be conflated while the overlay is not drawing. A wake still resets wall-clock delays.
    val wakeRevision by IslandBus.screenWakeRevision.collectAsState()
    val updateDeadlines = shouldUpdateDeadlines(screenOn, displayState, s.hideOnAod)
    var alarmNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(nextAlarm, wakeRevision, updateDeadlines) {
        if (!updateDeadlines) return@LaunchedEffect
        val at = nextAlarm?.triggerAt ?: return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            alarmNow = now
            val next = when {
                now < at - ALARM_LEAD_MS -> at - ALARM_LEAD_MS
                now < at -> at
                else -> break
            }
            delay(next - now + 50)
        }
    }

    // Обратный отсчёт из чужого уведомления, дошедший до нуля, уходит через 3 секунды, а не висит «00:00».
    // Просыпаемся ровно к этому моменту; пока экран погашен, ожидание стоит — со включением пересчитываем
    var chronoNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(chrono, wakeRevision, updateDeadlines) {
        if (!updateDeadlines) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            chronoNow = now
            val next = chrono.values.filter { it.countDown && it.pausedMs == null }
                .map { it.base + ChronoInfo.DONE_MS }.filter { it >= now }.minOrNull() ?: break
            delay(next - now + 50)
        }
    }
    val chronoActive = remember(chrono, chronoNow) { chrono.values.filterNot { it.finished(chronoNow) } }

    // «История уведомлений»: уведомление уходит из острова ровно к своему сроку; пока экран погашен, ожидание
    // стоит — со включением экрана пересчитываем. Выключили историю — список очищается
    LaunchedEffect(inbox, wakeRevision, updateDeadlines, s.historyMinutes) {
        if (s.historyMinutes == 0) {
            Inbox.clear()
            return@LaunchedEffect
        }
        if (!updateDeadlines) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            Inbox.prune(now)
            val next = Inbox.nextExpiry(now) ?: break
            delay(next + 50)
        }
    }

    // Пробная «живая активность» исчезает по времени, даже если таймер удаления не сработал (сон телефона)
    val expirations = remember(live) { live.values.map { it.expiresAt }.filter { it > 0 }.distinct().sorted() }
    var wallNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(expirations, wakeRevision, updateDeadlines) {
        if (!updateDeadlines || expirations.isEmpty()) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            wallNow = now
            val next = expirations.firstOrNull { it > now } ?: break
            delay(next - now)
        }
    }
    // Навигатор, у которого в уведомлении пусто, дополняется тем, что видно на его экране
    val screenNav by NavScreen.data.collectAsState()
    val liveActive = remember(live, wallNow, screenNav) {
        val merged = live.values.filter { it.expiresAt == 0L || wallNow < it.expiresAt }
            .map { NavScreen.merge(it, screenNav[it.pkg]) }
        merged + screenNav.values.filter { sn -> sn.distance != null && merged.none { it.pkg == sn.pkg } }.map(NavScreen::synthetic)
    }

    val call = if (!s.cardCall) null else {
        val tel = calls[CallMonitor.KEY]
        val fromApp = calls.filterKeys { it != CallMonitor.KEY }.values.maxByOrNull { it.postTime }
        when {
            fromApp == null -> tel
            tel == null -> fromApp
            // У звонилки богаче карточка (имя, фото, кнопки), а состояние надёжнее у телефона
            else -> fromApp.copy(
                incoming = tel.incoming,
                base = if (!tel.incoming && fromApp.incoming) tel.base else fromApp.base,
                avatar = fromApp.avatar ?: tel.avatar,
            )
        }
    }
    // Смахнутый входящий не показываем, пока звонит (сбрасывает служба, когда звонить перестали)
    val callHidden by IslandBus.callHidden.collectAsState()
    val pulse by IslandBus.chargingPulse.collectAsState()
    val charging = chargingActivity(
        battery, sticky = s.cardCharging && !s.chargingBrief, expanded = expanded,
        pulse = pulse?.takeIf { screenOn && it.isCurrent(SystemClock.elapsedRealtime()) },
    )
    LaunchedEffect(expanded) {
        if (expanded) IslandBus.chargingPulse.value = null
    }
    val acts = buildList {
        // Входящий звонок важнее всего, как на iPhone
        if (call != null && call.incoming && !callHidden) add(Act.CallA(call))
        notice?.let { n ->
            // Hide only the presentation while its source is in front. Do not cancel the Android
            // notification or remove history; returning before expiry can show the banner again.
            val source = n.message?.pkg ?: n.live?.pkg ?: n.openPkg ?: n.alarm?.pkg
            if (!s.hideWhenSourceOpen || source == null || source != foreground) add(Act.NoticeA(n))
        }

        val persistent = mutableListOf<Act>()
        val t = timer
        if (t != null && t.ringing) persistent += Act.TimerA(t)
        // Оплата телефоном — пока ждём терминал, она главнее остального
        payReady?.let { persistent += Act.PayA(it) }
        if (call != null && !call.incoming) persistent += Act.CallA(call)
        if (torch.on && s.cardTorch) persistent += Act.TorchA(torch)
        if (t != null && !t.ringing) persistent += Act.TimerA(t)
        if (s.cardLive) liveActive.maxByOrNull { it.postTime }?.let { persistent += Act.LiveA(it) }
        stopwatch?.let { persistent += Act.StopwatchA(it) }
        chronoActive.filter { if (it.recording) s.cardRecording else s.cardTimer }
            .maxByOrNull { it.postTime }?.let { persistent += Act.ChronoA(it) }
        val m = media
        if (s.cardMedia && m != null && !(s.hideWhenPlayerOpen && foreground == m.pkg)) {
            val at = if (s.preferMusic && (m.playing || m.loading)) persistent.indexOfFirst {
                it !is Act.PayA && it !is Act.CallA && !(it is Act.TimerA && it.t.ringing)
            }.let { if (it < 0) persistent.size else it } else persistent.size
            persistent.add(at, Act.MediaA(m))
        }
        if (s.cardProgress) groupedProgress(progress.values.toList())?.let { persistent += Act.ProgressA(it) }
        if (s.evHotspot && hotspot.enabled == true) persistent += Act.HotspotA(hotspot)
        // «Только при подключении» — зарядка не занимает остров всё время, пока телефон заряжается
        if (charging != null && !charging.brief) persistent += charging
        if (s.historyMinutes != 0 && inbox.isNotEmpty()) persistent += Act.InboxA(inbox)
        // Ожидающий будильник остаётся доступен в пузырьке, не занимая основную капсулу.
        val alarm = nextAlarm
        if (s.cardAlarm && alarm != null && alarm.triggerAt - alarmNow in 1..ALARM_LEAD_MS) persistent += Act.AlarmA(alarm)

        if (s.hideWhenSourceOpen) persistent.removeAll {
            it.pkg != null && it.pkg == foreground && (it as? Act.ChronoA)?.c?.recordingKind != RecordingKind.VOICE
        }

        // Выбранная активность выходит вперёд, но звонящий таймер всегда главный
        val ringing = (persistent.firstOrNull() as? Act.TimerA)?.t?.ringing == true || call?.incoming == true
        val selected = focus ?: pinned.takeIf { s.bubble }
        val i = persistent.indexOfFirst { it.id == selected }
        if (i > 0 && !ringing) persistent.add(0, persistent.removeAt(i))
        addAll(persistent)
    }

    // Пока двигают ползунок «Ширина с активностью», на острове пример: стрелка и метры
    val previewUntil by IslandBus.widthPreviewUntil.collectAsState()
    var previewNow by remember { mutableLongStateOf(0L) }
    LaunchedEffect(previewUntil) {
        while (true) {
            previewNow = android.os.SystemClock.elapsedRealtime()
            if (previewNow >= previewUntil) break
            delay(250)
        }
    }
    val previewing = previewNow < previewUntil

    // Во время подгонки размера показываем только пустую красную капсулу
    val primary = when {
        calibrating || s.collapseOnShade && shadeOpen -> Act.Idle
        previewing -> Act.LiveA(WidthDemo)
        else -> primaryWithPendingAlarm(acts, expanded, focus).let { main ->
            if (main is Act.Idle && charging?.brief == true) charging else main
        }
    }
    val incoming = (primary as? Act.CallA)?.c?.incoming == true
    // Вторая активность — кружком рядом, если его не выключили в «Поведении»
    val secondary = if (!s.bubble || primary.transient || incoming || calibrating || s.collapseOnShade && shadeOpen) null
    else secondaryWithPendingAlarm(acts, primary)
        ?: charging?.takeIf { it.brief && primary !is Act.ChargingA }
    val showExpanded = expanded && !primary.transient && !incoming && !calibrating && !(s.collapseOnShade && shadeOpen)
    val h = s.heightDp.dp

    // Пузырь уходит с анимацией, поэтому помним последнюю активность в нём
    val lastSecondary = remember { arrayOfNulls<Act>(1) }
    if (secondary != null) lastSecondary[0] = secondary
    val bubbleVisible = secondary != null
    val inactiveCount = if (bubbleVisible) maxOf(1, acts.count { it.id != primary.id && !it.transient }) else 0
    // Место под пузырь читается при измерении: кадр анимации не пересобирает остров
    // Keep inactive activities tucked behind the main capsule; only a slim edge peeks out at rest.
    val slot = animateDpAsState(if (bubbleVisible) compactCapsuleHeight(primary, s) + 6.dp else 0.dp,
        islandSpec(s), label = "slot")

    val pinAvailable = pinned != null && acts.any { it.id == pinned && !it.transient }
    LaunchedEffect(pinned, pinAvailable, s.bubble) {
        if (pinned != null && (!pinAvailable || !s.bubble)) IslandBus.pinnedActivity.value = null
    }

    // Раскрытая активность пропала (музыку закрыли, таймер отменили) — сворачиваемся, а не показываем часы
    val focusGone = expanded && focus != null && focus != Act.Idle.id && acts.none { it.id == focus }
    LaunchedEffect(focusGone) { if (focusGone) Controls.collapse() }

    // «Сворачивать раскрытый остров»: если его столько секунд не трогают, он сворачивается сам
    LaunchedEffect(showExpanded, s.autoCollapseSec) {
        val limit = s.autoCollapseSec * 1000L
        if (!showExpanded || limit <= 0) return@LaunchedEffect
        val opened = SystemClock.elapsedRealtime()
        while (true) {
            val idle = SystemClock.elapsedRealtime() - maxOf(opened, IslandBus.lastTouch)
            if (idle >= limit) break
            delay(limit - idle)
        }
        Controls.collapse()
    }

    val keyguard by IslandBus.keyguard.collectAsState()
    val autoHideEligible = shouldTimeOutIdle(s, primary is Act.Idle && secondary == null, showExpanded, calibrating, screenOn, keyguard, shadeOpen)
    var idleTimedOut by remember { mutableStateOf(false) }
    var idleWakeRevision by remember { mutableLongStateOf(0L) }
    LaunchedEffect(autoHideEligible, s.idleHideSec, idleWakeRevision) {
        idleTimedOut = false
        if (!autoHideEligible) return@LaunchedEffect
        val started = SystemClock.elapsedRealtime()
        val timeout = s.idleHideSec.coerceIn(1, 300) * 1000L
        // Sleep to the deadline; touches extend it without a polling loop.
        while (true) {
            val remaining = timeout - (SystemClock.elapsedRealtime() - maxOf(started, IslandBus.lastTouch))
            if (remaining <= 0) break
            delay(remaining)
        }
        idleTimedOut = true
    }
    val timedHidden = autoHideEligible && idleTimedOut
    val showLyricsPreview = lyricsPreviewActive && media != null && !incoming && !showExpanded && !calibrating && !(s.collapseOnShade && shadeOpen)
    // Explicitly hiding the empty capsule retains its previous non-interactive behavior.
    val hidden = showLyricsPreview || timedHidden || s.hideIdle && primary is Act.Idle && secondary == null && !showExpanded && !calibrating && !(s.evLock && keyguard)
    val idleRateVisible = s.idleNetworkRate && !hidden && !showExpanded && !keyguard && !calibrating &&
        !(s.collapseOnShade && shadeOpen) && primary is Act.Idle
    if (onIdleNetworkVisible != null) {
        DisposableEffect(idleRateVisible) {
            onIdleNetworkVisible(idleRateVisible)
            onDispose { onIdleNetworkVisible(false) }
        }
    }
    val wakeBounds = remember { mutableStateOf(Rect.Zero) }

    // Спрятанный остров не ловит касания, даже пока уходит
    if (hidden) {
        SideEffect {
            onBodyBounds(if (timedHidden) wakeBounds.value else Rect.Zero)
            onBubbleBounds(Rect.Zero)
        }
    }
    val hiddenNow = rememberUpdatedState(hidden)
    val timedHiddenNow = rememberUpdatedState(timedHidden)

    // Где остров в окне — вокруг него рисуются эффекты пасхалки
    val body = remember { mutableStateOf(Rect.Zero) }
    val onBody = remember(onBodyBounds) {
        { r: Rect ->
            body.value = r
            onBodyBounds(if (hiddenNow.value) { if (timedHiddenNow.value) wakeBounds.value else Rect.Zero } else r)
        }
    }
    val onBubble = remember(onBubbleBounds) { { r: Rect -> onBubbleBounds(if (hiddenNow.value) Rect.Zero else r) } }
    val eggOn = egg && !calibrating

    val primaryNow = rememberUpdatedState(primary)
    val showExpandedNow = rememberUpdatedState(showExpanded)
    val settingsNow = rememberUpdatedState(s)

    // Остров меряется по своему размеру, а не по окну, и стоит сверху по центру окна
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            val slop = viewConfiguration.touchSlop
            val expandDistance = 19.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val act = primaryNow.value
                val curSettings = settingsNow.value
                val bounds = body.value
                val startedAbove = !showExpandedNow.value && !act.transient &&
                    (act !is Act.Idle || curSettings.idleExpand) && curSettings.swipeExpand &&
                    !bounds.isEmpty && down.position.y in (bounds.top - 176.dp.toPx())..(bounds.top + 16.dp.toPx()) &&
                    down.position.x in (bounds.left - 24.dp.toPx())..(bounds.right + 24.dp.toPx())
                if (!startedAbove) return@awaitEachGesture
                val inTopStrip = down.position.y <= bounds.top
                if (inTopStrip) down.consume()
                val startX = down.position.x
                val startY = down.position.y
                var lockedDown = inTopStrip
                var expandedBySwipe = false
                while (!expandedBySwipe) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (lockedDown) change.consume()
                        break
                    }
                    val dx = change.position.x - startX
                    val dy = change.position.y - startY
                    if (!lockedDown) {
                        if (abs(dx) > slop && abs(dx) > abs(dy)) {
                            // Horizontal gesture — let the capsule/system handle it
                            break
                        }
                        if (dy > slop * 0.8f && dy > abs(dx) * 1.12f) {
                            lockedDown = true
                        }
                    }
                    if (lockedDown) {
                        change.consume()
                        if (dy > expandDistance) {
                            expandedBySwipe = true
                            haptic()
                            val target = primaryNow.value
                            if (!target.transient && (target !is Act.Idle || settingsNow.value.idleExpand)) {
                                Controls.expand(target.expansionTarget)
                            }
                        }
                    }
                }
            }
        },
        contentAlignment = Alignment.TopCenter,
    ) {
        // Tap or swipe from the strip above the collapsed capsule to expand it.
        // The parent recognizer ignores gestures that begin on the capsule or its controls.
        // Оплата: волны NFC и вспышка успеха вокруг острова, как в ролике
        if (!calibrating) PayEffects(primary, { body.value }, s)
        // Пасхалка: свечение за островом, вспышки и звёзды поверх
        if (eggOn) EggGlow { body.value }
        // «Скрывать пустой остров»: он не пропадает рывком, а уходит в камеру и выходит из неё
        val top = TransformOrigin(0.5f, 0f)
        AnimatedVisibility(
            !hidden,
            enter = if (s.reduceEffects) fadeIn() else scaleIn(islandSpec(s), initialScale = 0.3f, transformOrigin = top) + fadeIn(tween(120)),
            exit = if (s.reduceEffects) fadeOut() else scaleOut(islandSpec(s), targetScale = 0.3f, transformOrigin = top) + fadeOut(tween(160)),
        ) {
            CompositionLocalProvider(LocalActivities provides acts.filterNot { it.transient }) {
                val bubble = lastSecondary[0]?.withoutChargingWave(showExpanded)
                IslandRow(slot, s, primary, showExpanded, lyrics, battery, bubbleVisible, bubble, inactiveCount, calibrating,
                    onBody, onBubble, onBackdropShape, onBackdropSampler, rotation)
            }
        }
        AnimatedVisibility(
            visible = showLyricsPreview && media != null,
            enter = if (s.reduceEffects) fadeIn(tween(120)) else fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                slideInVertically(tween(280, easing = FastOutSlowInEasing)) { -it / 3 } +
                scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.88f, transformOrigin = top),
            exit = if (s.reduceEffects) fadeOut(tween(100)) else fadeOut(tween(200)) +
                scaleOut(tween(200), targetScale = 0.88f, transformOrigin = top),
        ) {
            media?.let { m ->
                FloatingLyricsPreview(
                    media = m,
                    lyrics = lyrics,
                    s = s,
                    onBounds = { r -> onBodyBounds(r) },
                    onDismiss = { IslandBus.lyricsPreviewActive.value = false },
                )
            }
        }
        if (timedHidden) CameraWakeTarget(s, onBounds = { r ->
            wakeBounds.value = r
            onBodyBounds(r)
        }) {
            IslandBus.lastTouch = SystemClock.elapsedRealtime()
            idleTimedOut = false
            idleWakeRevision++
        }
        if (eggOn) EggDriver({ body.value }, s)
        com.akira.island.face.FaceUnlockLayer(s, allowed = !calibrating && !shadeOpen &&
            !showExpanded && !eggOn)
    }
}

/** Only the area at the camera remains tappable after a timed hide, not the old wide capsule. */
@Composable
internal fun CameraWakeTarget(s: IslandSettings, onBounds: (Rect) -> Unit, onWake: () -> Unit) {
    val label = tr("Показать остров", "Show the island")
    Box(Modifier.layout { measurable, constraints ->
        val p = measurable.measure(constraints)
        val room = ((constraints.maxWidth - s.widthDp.dp.roundToPx() - 2 * ISLAND_PAD_DP.dp.roundToPx()) / 2).coerceAtLeast(0)
        layout(p.width, p.height) { p.place(s.offsetXDp.dp.roundToPx().coerceIn(-room, room), 0) }
    }.padding(ISLAND_PAD_DP.dp)) {
        Box(Modifier.size(s.widthDp.coerceIn(24f, 48f).dp, s.heightDp.coerceIn(24f, 48f).dp)
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .testTag("idle-island-wake")
            .semantics { contentDescription = label }
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClickLabel = label, onClick = onWake))
    }
}

@Composable
internal fun IslandRow(
    slot: State<Dp>,
    s: IslandSettings,
    primary: Act,
    showExpanded: Boolean,
    lyrics: Lyrics?,
    battery: BatteryInfo,
    bubbleVisible: Boolean,
    bubbleAct: Act?,
    inactiveCount: Int,
    calibrating: Boolean,
    onBodyBounds: (Rect) -> Unit,
    onBubbleBounds: (Rect) -> Unit,
    onBackdropShape: ((BackdropGeometry) -> Unit)? = null,
    onBackdropSampler: (((() -> Unit)?) -> Unit)? = null,
    rotation: Int = 0,
    fixedViewport: Boolean = false,
) {
    val compactWidth = remember { mutableIntStateOf(0) }
    val wrapPreview = LocalIslandPreview.current && !fixedViewport
    val left = s.bubbleSide == BubbleSide.LEFT
    val detail by IslandBus.messageDetail.collectAsState()
    val bubbleDiameter = compactCapsuleHeight(primary, s)
    val landscape = !LocalIslandPreview.current && IslandBus.landscape.collectAsState().value
    val moveBelow = !calibrating && !wrapPreview && !landscape && rotation == 0 &&
        shouldDropBelowStatusBar(primary, showExpanded, s, detail && !LocalIslandPreview.current)
    val below = if (moveBelow) (statusBarHeight() + 4.dp - s.topOffsetDp.dp).coerceAtLeast(0.dp) else 0.dp
    val drop = animateDpAsState(below, if (s.reduceEffects || s.expandStyle == ExpandStyle.INSTANT) snap() else islandSpec(s), label = "belowStatusBar")
    val reportCompactWidth: (Int) -> Unit = remember { { compactWidth.intValue = it } }
    Layout(
        modifier = Modifier.padding(vertical = ISLAND_PAD_DP.dp),
        content = {
            BubbleSlot(bubbleVisible, bubbleAct, inactiveCount, s, bubbleDiameter, onBubbleBounds, left)
            IslandBody(primary, showExpanded, s, lyrics, battery, calibrating, onBodyBounds,
                onBackdropShape, onBackdropSampler, onCompactWidth = reportCompactWidth, rotation = rotation, belowStatusBar = moveBelow)
        },
    ) { children, constraints ->
        val pad = ISLAND_PAD_DP.dp.roundToPx()
        val offset = s.offsetXDp.dp.roundToPx()
        // An expanded card owns the full viewport; the side activity is an overlay, not a width constraint.
        val bubbleSpace = if (bubbleVisible && !showExpanded) (bubbleDiameter + 6.dp).roundToPx() else 0
        val maxBodyWidth = if (wrapPreview || !constraints.hasBoundedWidth) Constraints.Infinity
            else islandBodyWidthLimit(constraints.maxWidth, pad, bubbleSpace)
        val loose = Constraints(maxWidth = maxBodyWidth, maxHeight = constraints.maxHeight)
        val dy = drop.value.roundToPx().coerceAtLeast(0)
        val bodyMaxHeight = if (constraints.hasBoundedHeight) (constraints.maxHeight - dy).coerceAtLeast(0) else Constraints.Infinity
        val body = children[1].measure(loose.copy(maxHeight = bodyMaxHeight))
        val bubble = children[0].measure(loose)
        val width = if (constraints.hasBoundedWidth && !wrapPreview) constraints.maxWidth
            else (body.width + 2 * (bubble.width + pad)).coerceIn(constraints.minWidth, constraints.maxWidth)
        layout(width, maxOf(body.height + dy, bubble.height).coerceIn(constraints.minHeight, constraints.maxHeight)) {
            val placement = islandPlacement(width, body.width, compactWidth.intValue, bubble.width,
                slot.value.roundToPx(), pad, offset, left)
            bubble.place(placement.bubbleX, 0)
            body.place(placement.bodyX, dy)
        }
    }
}

/** Нужно ли опускать остров под строку состояния: всё, что шире/выше компактной капсулы у камеры. */
internal fun shouldDropBelowStatusBar(primary: Act, showExpanded: Boolean, s: IslandSettings, detail: Boolean = false): Boolean {
    if (!s.expandBelowStatusBar) return false
    if (showExpanded) return true
    return when (primary) {
        is Act.CallA -> primary.c.incoming
        is Act.PayA -> true
        is Act.NoticeA -> {
            val n = primary.n
            when {
                n.message != null && detail -> true
                n.style == NoticeStyle.MESSAGE && n.message != null && s.messageStyle == MessageStyle.ICON -> false
                n.style == NoticeStyle.MESSAGE && n.message != null && s.messageStyle == MessageStyle.PILL -> false
                n.style == NoticeStyle.PILL || (n.title.isBlank() && n.state == null) -> false
                else -> true
            }
        }
        else -> false
    }
}

internal fun islandBodyWidthLimit(viewportWidth: Int, padding: Int, bubbleSpace: Int): Int =
    (viewportWidth - 2 * (padding + bubbleSpace)).coerceAtLeast(0)

internal data class IslandPlacement(val bodyX: Int, val bubbleX: Int)

internal fun islandPlacement(
    width: Int,
    body: Int,
    compact: Int,
    bubble: Int,
    slot: Int,
    pad: Int,
    offset: Int,
    left: Boolean,
): IslandPlacement {
    val anchor = if (compact > 0) minOf(body, compact) else body
    val extent = slot.coerceAtLeast(0)
    val half = maxOf((body + 1) / 2, (anchor + 1) / 2 + extent)
    val room = (width / 2 - half - pad).coerceAtLeast(0)
    val center = width / 2 + offset.coerceIn(-room, room)
    val bubbleX = if (left) center - anchor / 2 - extent else center + anchor / 2 + extent - bubble
    return IslandPlacement(center - body / 2, bubbleX)
}

@Composable
private fun BubbleSlot(visible: Boolean, act: Act?, inactiveCount: Int, s: IslandSettings, diameter: Dp, onBounds: (Rect) -> Unit, left: Boolean) {
    LaunchedEffect(visible) { if (!visible) onBounds(Rect.Zero) }
    Box {
        val drop = TransformOrigin(if (left) 1f else 0f, 0.5f)
        val enter = fadeIn(tween(135, easing = FastOutSlowInEasing))
        val exit = fadeOut(tween(120))
        AnimatedVisibility(
            visible && act != null,
            enter = when {
                s.expandStyle == ExpandStyle.INSTANT -> EnterTransition.None
                s.reduceEffects -> enter
                else -> scaleIn(islandSpec(s), initialScale = 0.62f, transformOrigin = drop) + enter
            },
            exit = when {
                s.expandStyle == ExpandStyle.INSTANT -> ExitTransition.None
                s.reduceEffects -> exit
                else -> scaleOut(islandSpec(s), targetScale = 0.72f, transformOrigin = drop) + exit
            },
        ) {
            if (act != null) Box(Modifier.onGloballyPositioned {
                onBounds(if (visible) it.boundsInWindow() else Rect.Zero)
            }) {
                IslandTextTheme(s) {
                    BubbleContent(act, s, diameter)
                    if (inactiveCount > 1) {
                        Text(
                            text = "${inactiveCount - 1}",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-1).dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun IslandBody(
    primary: Act,
    expanded: Boolean,
    s: IslandSettings,
    lyrics: Lyrics?,
    battery: BatteryInfo,
    calibrating: Boolean,
    onBounds: (Rect) -> Unit,
    onBackdropShape: ((BackdropGeometry) -> Unit)? = null,
    onBackdropSampler: (((() -> Unit)?) -> Unit)? = null,
    onCompactWidth: ((Int) -> Unit)? = null,
    rotation: Int = 0,
    belowStatusBar: Boolean = false,
) {
    val preview = LocalIslandPreview.current
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val activities by rememberUpdatedState(LocalActivities.current)
    val scope = rememberCoroutineScope()
    val conf = LocalConfiguration.current
    // Раскрытый остров iPhone — 371 pt при ширине экрана 393 pt, то есть по 11 с каждой стороны;
    // «Ширина раскрытого острова» в «Оформлении» делает его уже
    val expandedWidth = expandedWidth(conf.screenWidthDp.dp, s)
    val h = s.heightDp.dp

    // Скругления — как в ролике: плеер и фонарик 46, навигатор 42, обновление 36, уведомление 32
    val cornerDefault = when {
        expanded && (primary is Act.MediaA || primary is Act.TorchA) -> 46.dp
        expanded && primary is Act.LiveA -> 42.dp
        expanded -> 44.dp
        primary is Act.NoticeA && primary.n.style == NoticeStyle.MESSAGE && s.messageStyle == MessageStyle.PILL -> 40.dp
        primary is Act.NoticeA && (primary.n.style == NoticeStyle.MESSAGE || primary.n.style == NoticeStyle.EGG) -> 32.dp
        primary is Act.NoticeA && primary.n.style == NoticeStyle.UPDATE -> 36.dp
        primary is Act.NoticeA && primary.n.style == NoticeStyle.WIDE && primary.n.title.isNotBlank() -> noticeHeight(s) / 2
        primary is Act.NoticeA && (primary.n.style == NoticeStyle.PAY_DONE ||
            primary.n.style == NoticeStyle.LIVE || primary.n.style == NoticeStyle.ALARM || primary.n.style == NoticeStyle.SENT) -> noticeHeight(s) / 2
        primary is Act.PayA -> noticeHeight(s) / 2
        primary is Act.CallA && primary.c.incoming -> callHeight(s) / 2
        primary is Act.Idle -> h / 2
        else -> activeHeight(s) / 2
    }
    val realDetail by IslandBus.messageDetail.collectAsState()
    val detail = realDetail && !preview
    val multiExpanded = expanded && !calibrating && activities.count { !it.transient } > 1
    val large = s.usesCardSurface(expanded, (primary as? Act.NoticeA)?.n?.style, detail)
    val radius = if (large) s.expandedCornerRadius else s.cornerRadius
    val cornerTarget = if (radius >= 0) radius.dp else cornerDefault
    // Скругление читается при рисовании: кадр раскрытия перерисовывает рамку и стекло, а не пересобирает остров
    val corner = animateDpAsState(cornerTarget, islandSpec(s, settle = !expanded), label = "corner")
    val shape = remember(corner, s.notch, s.notchTopRadius) { AnimatedIslandShape(corner, s.notch, s.notchTopRadius) }
    val accent = primary.surfaceAccent()
    val scene = primary.motionFrame(expanded)
    val frames = updateTransition(scene, label = "island")
    val gradientMedia = (primary as? Act.MediaA)?.m?.takeIf { expanded && s.playerGradient && !calibrating }
    val expandedMedia = (primary as? Act.MediaA)?.m?.takeIf { expanded && !calibrating }
    val playerLightActive = expandedMedia != null && s.playerTouchGlow
    val playerTouch = remember(playerLightActive) { mutableStateOf(PlayerLightTouch()) }
    val cardRotation = if (frames.currentState.expanded || frames.targetState.expanded) rotation else 0
    val waveArtwork = (primary as? Act.MediaA)?.m?.art?.takeIf {
        expanded && !calibrating && s.playerStyle == PlayerStyle.WAVES
    }
    val playerBackdrop = wavesArtworkBackdrop(waveArtwork, animate = !s.reduceEffects, rotation = cardRotation)
        .then(playerGradient(gradientMedia, s.usesBackdropBlur, animated = !s.reduceEffects, rotation = cardRotation))
    val playerHighlight = if (expandedMedia != null && s.playerTouchGlow)
        Modifier.playerTouchHighlight(expandedMedia, playerTouch, s.reduceEffects) else Modifier

    // Свечение цвета обложки, пока играет музыка («Эффекты»): с треком цвет плавно меняется, с паузой гаснет
    val playingMedia = (primary as? Act.MediaA)?.m?.takeIf { it.playing }
    val lastArt = remember { arrayOf(Color.White) }
    if (playingMedia != null) lastArt[0] = playingMedia.accent
    val glowOn = s.fxGlow && !s.reduceEffects && !calibrating && playingMedia != null
    val glowAlpha = animateFloatAsState(if (glowOn) 1f else 0f, tween(500), label = "glowAlpha")
    val glowTint = animateColorAsState(if (s.glowCustomColor) Color(s.glowColor) else lastArt[0], tween(500), label = "glowTint")
    val glowClock = rememberFxClock(glowOn && s.glowPulse)
    val ambientOn = glowOn && s.glowAmbient && !s.glowCustomColor
    val ambient = if (ambientOn) remember { AmbientGlow() } else null
    val ambientBitmap = playingMedia?.art
    val ambientFallback = playingMedia?.accent
    LaunchedEffect(ambient, ambientBitmap, ambientFallback) {
        if (ambient == null || ambientFallback == null) return@LaunchedEffect
        val colors = ambientBitmap?.let { withContext(Dispatchers.Default) { ambientColors(it) } }
        val first = !ambient.ready
        ambient.retarget(colors ?: ambientColorsFromTint(ambientFallback.toArgb()))
        if (first) ambient.progress = 1f
        else animate(0f, 1f, animationSpec = tween(500, easing = FastOutSlowInEasing)) { value, _ -> ambient.progress = value }
    }

    // «Как фрукт»: при раскрытии остров сплющивается и отпружинивает
    val jellyX = remember { Animatable(1f) }
    val jellyY = remember { Animatable(1f) }
    var firstRun by remember { mutableStateOf(true) }
    val elastic = !s.notch && (s.expandStyle == ExpandStyle.FRUIT || s.expandStyle == ExpandStyle.CIRCLE_EXPAND) && !s.reduceEffects && s.elasticity != Elasticity.NONE
    LaunchedEffect(expanded, elastic) {
        if (firstRun || !elastic) {
            firstRun = false
            jellyX.snapTo(1f)
            jellyY.snapTo(1f)
            return@LaunchedEffect
        }
        val amp = 0.045f * (1.25f - s.elasticity.damping)
        val rebound = spring<Float>(dampingRatio = (s.elasticity.damping + 0.12f).coerceAtMost(1f), stiffness = 340f)
        val dir = if (expanded) 1f else -1f
        launch {
            jellyX.animateTo(1f - amp * dir, tween(82))
            jellyX.animateTo(1f, rebound)
        }
        launch {
            jellyY.animateTo(1f + amp * dir, tween(82))
            jellyY.animateTo(1f, rebound)
        }
    }
    // A soft, damped tether lets the expanded card follow the finger before springing home.
    // Compact horizontal drags use the same motion for swipe feedback.
    val pull = remember { Animatable(0f) }
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var activitySwipeDirection by remember { mutableIntStateOf(0) }
    LaunchedEffect(primary.id, activitySwipeDirection) {
        val direction = activitySwipeDirection
        if (direction == 0) return@LaunchedEffect
        delay(if (s.reduceEffects) 150 else 300)
        if (activitySwipeDirection == direction) activitySwipeDirection = 0
    }

    // Liquid Glass: при смене содержимого по стеклу пробегает блик, при наклоне телефона блики сдвигаются
    val tilt = IslandBus.glassTilt.collectAsState()
    val previewTilt = LocalGlassTilt.current
    val sheen = remember { Animatable(-1f) }
    LaunchedEffect(primary.id, expanded, s.liquidGlass, s.reduceEffects) {
        sheen.snapTo(-1f)
        if (!s.liquidGlass || s.reduceEffects) return@LaunchedEffect
        sheen.snapTo(0f)
        sheen.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
        sheen.snapTo(-1f)
    }

    // Короткая пилюля (режим звука) вздрагивает вбок, как остров на iPhone при переключении «Звонок/Бесшумно»
    val shake = remember { Animatable(0f) }
    val pillId = (primary as? Act.NoticeA)?.n?.takeIf { it.style == NoticeStyle.PILL }?.id
    var capsulePressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        if (capsulePressed && !s.reduceEffects && !calibrating) 0.955f else 1f,
        spring(dampingRatio = 0.56f, stiffness = 520f),
        label = "capsulePress",
    )
    val shakeEnabled = s.fxShake && !s.reduceEffects && s.expandStyle != ExpandStyle.INSTANT
    LaunchedEffect(pillId, shakeEnabled) {
        if (pillId != null && shakeEnabled) {
            shake.animateTo(-4.5f, tween(65, easing = FastOutSlowInEasing))
            shake.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 440f))
        } else shake.snapTo(0f)
    }
    var lastPrimaryId by remember { mutableStateOf(primary.id) }
    LaunchedEffect(primary.id) {
        val prev = lastPrimaryId
        lastPrimaryId = primary.id
        if (prev != primary.id && !s.reduceEffects && !expanded && s.expandStyle != ExpandStyle.INSTANT) {
            val dir = if (activitySwipeDirection != 0) activitySwipeDirection.toFloat() else 1f
            shake.animateTo(dir * 6.5f, tween(60, easing = FastOutSlowInEasing))
            shake.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 500f))
        }
    }

    val current by rememberUpdatedState(primary)
    val isExpanded by rememberUpdatedState(expanded)
    val settings by rememberUpdatedState(s)
    val realEgg by IslandBus.egg.collectAsState()
    val egg = realEgg && !preview
    // Native material follows the drawn contour, including spring/drag transforms.
    // Touch bounds retain their existing behavior.
    val reportedBackdrop = remember { arrayOfNulls<BackdropGeometry>(1) }
    val backdropCoordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val backdropDensity = LocalDensity.current
    fun reportBackdrop() {
        if (s.usesBackdropBlur && !preview && onBackdropShape != null) {
            val c = backdropCoordinates[0]?.takeIf { it.isAttached && it.size.width > 0 && it.size.height > 0 } ?: return
            val origin = c.localToWindow(Offset.Zero)
            val x = c.localToWindow(Offset(c.size.width.toFloat(), 0f))
            val y = c.localToWindow(Offset(0f, c.size.height.toFloat()))
            val scale = maxOf((x-origin).getDistance()/c.size.width, (y-origin).getDistance()/c.size.height)
            val geometry = BackdropGeometry(c.boundsInWindow(),
                with(backdropDensity) { corner.value.coerceAtLeast(0.dp).toPx() }*scale,
                with(backdropDensity) { (if (s.notch) s.notchTopRadius.coerceAtLeast(0).dp else corner.value.coerceAtLeast(0.dp)).toPx() }*scale,
                !calibrating && !egg && !multiExpanded && scale.isFinite(), large)
            if (reportedBackdrop[0] != geometry) {
                reportedBackdrop[0] = geometry
                onBackdropShape(geometry)
            }
        }
    }
    DisposableEffect(onBackdropSampler, s.usesBackdropBlur, s.notch, s.notchTopRadius, large, calibrating, egg, preview, backdropDensity) {
        onBackdropSampler?.invoke { reportBackdrop() }
        onDispose { onBackdropSampler?.invoke(null) }
    }
    Box(
        Modifier
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .graphicsLayer {
                // Пасхалка: остров подпрыгивает в такт песни; оплата прошла — на миг подрастает
                val bump = if (preview) 1f else Egg.bump() * PayFx.pop.floatValue
                scaleX = if (s.notch) pressScale else jellyX.value * (1f + 0.03f * pull.value) * bump * pressScale
                scaleY = if (s.notch) pressScale else jellyY.value * (1f + 0.08f * pull.value) * bump * pressScale
                translationX = shake.value.dp.toPx() + if (isDragging) dragOffsetX else dragX.value
                translationY = if (isDragging) dragOffsetY else dragY.value
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
            .onGloballyPositioned { backdropCoordinates[0] = it; reportBackdrop() }
            .then(if (s.usesBackdropBlur && !preview && onBackdropShape != null) Modifier.drawWithContent {
                reportBackdrop()
                drawContent()
            } else Modifier)
            .then(if (s.fxGlow && !s.reduceEffects && !calibrating && !multiExpanded) Modifier.drawBehind {
                val opacity = glowAlpha.value
                if (opacity <= 0f) return@drawBehind
                val radiusPx = corner.value.coerceAtLeast(0.dp).toPx()
                val breath = if (s.glowPulse) glowBreath(glowClock.value) else 1f
                val balance = if (s.glowBalance) glowBalance(glowTint.value, compact = !large) else 1f
                val alpha = (opacity * breath * balance).coerceAtMost(1f)
                if (ambientOn && ambient?.ready == true) {
                    ambientIslandGlow(ambient, alpha, radiusPx, s.notch, s.glowStrength / 100f, s.glowSpread.dp, s.glowSoftness)
                } else {
                    islandGlow(glowTint.value, alpha, radiusPx, s.notch, s.glowStrength, s.glowSpread, s.glowSoftness)
                }
            } else Modifier)
            .then(
                if (multiExpanded) Modifier
                else if (calibrating) Modifier.clip(shape).background(CalibrationRed).border(2.dp, Color.White, shape)
                else Modifier.islandSurface(s, large, shape, accent,
                    tilt = { previewTilt ?: tilt.value }, sheen = { sheen.value },
                    artworkBackdrop = playerBackdrop, touchHighlight = playerHighlight, rotation = cardRotation),
            )
            .then(
                if (egg && !calibrating && !multiExpanded) {
                    Modifier.drawWithContent {
                        drawContent()
                        eggRim(corner.value.coerceAtLeast(0.dp).toPx(), s.notch)
                    }
                } else {
                    Modifier
                },
            )
            .then(if (playerLightActive) Modifier.trackPlayerLight(playerTouch) else Modifier)
            .then(if (preview) Modifier else Modifier
            // Любое касание — раскрытый остров не свернётся сам из-под пальца
            .pointerInput(rotation) {
                val slop = viewConfiguration.touchSlop
                val collapseDist = 30.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    IslandBus.lastTouch = SystemClock.elapsedRealtime()
                    capsulePressed = true
                    try {
                    if (!isExpanded || multiExpanded) {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            IslandBus.lastTouch = SystemClock.elapsedRealtime()
                        }
                        return@awaitEachGesture
                    }
                    val startX = down.position.x
                    val startY = down.position.y
                    val rot = 0
                    var locked = false
                    var collapsed = false
                    while (!collapsed) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        IslandBus.lastTouch = SystemClock.elapsedRealtime()
                        val dx = change.position.x - startX
                        val dy = change.position.y - startY
                        if (!locked) {
                            val isHorizontal = abs(dx) > slop * 1.4f && abs(dx) > abs(dy) * 1.25f
                            val isUpward = when (rot) {
                                -90 -> dx > slop * 1.4f && abs(dx) > abs(dy) * 1.2f
                                90 -> dx < -slop * 1.4f && abs(dx) > abs(dy) * 1.2f
                                else -> dy < -slop * 1.4f && abs(dy) > abs(dx) * 1.2f
                            }
                            if (isUpward) {
                                locked = true
                            } else if (isHorizontal || dy > slop * 1.4f) {
                                break
                            }
                        }
                        if (locked && collapseSwipe(dx, dy, collapseDist, rot)) {
                            change.consume()
                            collapsed = true
                            haptic()
                            Controls.collapse()
                        }
                    }
                    } finally {
                        capsulePressed = false
                    }
                }
            }
            .pointerInput(s.doubleTapAction != TapAction.NOTHING, s.longPressAction != TapAction.NOTHING) {
                val doubleOn = settings.doubleTapAction != TapAction.NOTHING
                val longOn = settings.longPressAction != TapAction.NOTHING
                val onDouble: ((Offset) -> Unit)? = if (!doubleOn) null else {
                    { _: Offset ->
                        haptic()
                        perform(context, settings.doubleTapAction, current)
                    }
                }
                val onLong: ((Offset) -> Unit)? = if (!longOn) null else {
                    { _: Offset ->
                        haptic()
                        perform(context, settings.longPressAction, current)
                    }
                }
                detectTapGestures(
                    onPress = { haptic() },
                    onTap = { onTap(context, current, isExpanded, settings) },
                    onDoubleTap = onDouble,
                    onLongPress = onLong,
                )
            }
            .pointerInput(rotation) {
                val threshold = 28.dp.toPx()
                val expandThreshold = 16.dp.toPx()
                val side = 56.dp.toPx()
                var dx = 0f
                var dy = 0f
                var horizontalLocked = false
                var dragExpanded = false
                detectDragGestures(
                    onDragStart = {
                        dx = 0f
                        dy = 0f
                        horizontalLocked = false
                        dragExpanded = false
                        isDragging = true
                        dragOffsetX = 0f
                        dragOffsetY = 0f
                    },
                    onDragEnd = {
                        val endX = dragOffsetX
                        val endY = dragOffsetY
                        isDragging = false
                        scope.launch {
                            val rebound = spring<Float>(dampingRatio = 0.76f, stiffness = 380f)
                            launch {
                                dragX.snapTo(endX)
                                dragX.animateTo(0f, rebound)
                            }
                            launch {
                                dragY.snapTo(endY)
                                dragY.animateTo(0f, rebound)
                            }
                            pull.animateTo(0f, spring(dampingRatio = 0.45f))
                        }
                        if (dragExpanded) return@detectDragGestures
                        val vertical = !horizontalLocked && abs(dy) > abs(dx)
                        val act = current
                        when {
                            !isExpanded && vertical && dy > threshold && settings.swipeExpand && !act.transient &&
                                (act !is Act.Idle || settings.idleExpand) -> {
                                haptic()
                                Controls.expand(act.expansionTarget)
                            }
                            isExpanded && !horizontalLocked && collapseSwipe(dx, dy, threshold,
                                0) -> {
                                haptic()
                                Controls.collapse()
                            }
                            // Смахнуть уведомление вверх, как баннер на iPhone. Порог полный, чтобы палец,
                            // чуть съехавший при нажатии «Ответить», не убирал плашку.
                            // Сообщение приложения при этом отменяется и в самой шторке уведомлений.
                            !isExpanded && vertical && dy < -threshold && act is Act.NoticeA -> {
                                val key = act.n.message?.key
                                if (key != null && com.akira.island.service.NotifListener.canDismiss(key)) {
                                    haptic()
                                    com.akira.island.service.NotifListener.dismiss(key)
                                } else {
                                    IslandBus.notice.value = null
                                }
                            }
                            // Подсказку оплаты тоже можно смахнуть
                            !isExpanded && vertical && dy < -threshold && act is Act.PayA -> PayMonitor.clearReady()
                            // И входящий звонок, если не хочется отвечать: звонок идёт дальше, но остров свободен
                            !isExpanded && vertical && dy < -threshold && act is Act.CallA && act.c.incoming -> {
                                haptic()
                                Controls.hideIncomingCall()
                            }
                            !isExpanded && horizontalLocked && abs(dx) > side && settings.swipeActivities && activities.size > 1 -> {
                                haptic()
                                activitySwipeDirection = if (dx < 0f) -1 else 1
                                val i = activities.indexOfFirst { it.id == act.id }.coerceAtLeast(0)
                                val next = Math.floorMod(i + if (dx < 0) 1 else -1, activities.size)
                                IslandBus.focus.value = activities[next].id
                            }
                            !isExpanded && horizontalLocked && abs(dx) > side && act is Act.MediaA && settings.swipeTracks -> {
                                haptic()
                                // Как в ПК-версии: толкнуть влево — следующий трек
                                if (dx < 0) Controls.next(act.m.pkg) else Controls.prev(act.m.pkg)
                            }
                        }
                    },
                    onDragCancel = {
                        val endX = dragOffsetX
                        val endY = dragOffsetY
                        isDragging = false
                        scope.launch {
                            val rebound = spring<Float>(dampingRatio = 0.76f, stiffness = 380f)
                            launch {
                                dragX.snapTo(endX)
                                dragX.animateTo(0f, rebound)
                            }
                            launch {
                                dragY.snapTo(endY)
                                dragY.animateTo(0f, rebound)
                            }
                            pull.animateTo(0f, spring(dampingRatio = 0.45f))
                        }
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dx += amount.x
                        dy += amount.y
                        val dragLimit = 54.dp.toPx()
                        if (!horizontalLocked && abs(dx) > 10.dp.toPx() && abs(dx) > abs(dy) * 1.25f) {
                            horizontalLocked = true
                        }
                        val act = current
                        if (!isExpanded && !horizontalLocked && !dragExpanded && settings.swipeExpand &&
                            !act.transient && (act !is Act.Idle || settings.idleExpand) &&
                            dy > expandThreshold && dy > abs(dx) * 1.08f) {
                            dragExpanded = true
                            haptic()
                            Controls.expand(act.expansionTarget)
                            scope.launch { pull.animateTo(0f, spring(dampingRatio = 0.45f)) }
                        }
                        if (isExpanded) {
                            dragOffsetX = rubberBand(dx * 0.56f, dragLimit)
                            dragOffsetY = rubberBand(dy * if (horizontalLocked) 0.12f else 0.56f,
                                dragLimit * if (horizontalLocked) 0.35f else 1f)
                        } else if (horizontalLocked) {
                            dragOffsetX = rubberBand(dx * 0.56f, dragLimit)
                            dragOffsetY = rubberBand(dy * 0.10f, dragLimit * 0.30f)
                        } else {
                            dragOffsetX = 0f
                            dragOffsetY = 0f
                        }
                        if (!isExpanded && !dragExpanded && settings.swipeExpand && !horizontalLocked) {
                            scope.launch { pull.snapTo((dy / (threshold * 2.4f)).coerceIn(0f, 1f)) }
                        }
                    },
                )
            }),
    ) {
        // Keep live updates such as track position in the same scene.
        val widths = remember { HashMap<Frame, Int>() }
        frames.AnimatedContent(
            contentAlignment = Alignment.TopCenter,
            transitionSpec = {
                val resizing = initialState.expanded != targetState.expanded
                val change = when {
                    s.expandStyle == ExpandStyle.INSTANT -> EnterTransition.None togetherWith ExitTransition.None
                    s.expandStyle == ExpandStyle.CIRCLE_EXPAND && resizing -> {
                        val origin = TransformOrigin(0.5f, 0.5f)
                        val shrinkMs = (175 * motionScale(s)).toInt().coerceIn(110, 240)
                        val fadeMs = (110 * motionScale(s)).toInt().coerceIn(70, 150)
                        if (targetState.expanded) {
                            // Wide pill shrinks horizontally from both sides to a 1:1 circle, then fades out as expanded pops in
                            (fadeIn(tween(210, delayMillis = shrinkMs, easing = FastOutSlowInEasing)) +
                                scaleIn(islandSpec(s), initialScale = 0.76f, transformOrigin = TransformOrigin(0.5f, 0f))) togetherWith
                                (shrinkHorizontally(
                                    animationSpec = tween(shrinkMs, easing = FastOutSlowInEasing),
                                    shrinkTowards = Alignment.CenterHorizontally,
                                ) { fullW -> (fullW / 4).coerceAtLeast(36) } +
                                    fadeOut(tween(fadeMs, delayMillis = shrinkMs, easing = FastOutSlowInEasing)))
                        } else {
                            // Closing reverses back to a circle and expands horizontally into the pill
                            (expandHorizontally(
                                animationSpec = tween(shrinkMs, delayMillis = fadeMs / 2, easing = FastOutSlowInEasing),
                                expandFrom = Alignment.CenterHorizontally,
                            ) { fullW -> (fullW / 4).coerceAtLeast(36) } +
                                fadeIn(tween(fadeMs, easing = FastOutSlowInEasing))) togetherWith
                                (scaleOut(tween(shrinkMs, easing = FastOutSlowInEasing), targetScale = 0.72f, transformOrigin = origin) +
                                    fadeOut(tween(fadeMs, easing = FastOutSlowInEasing)))
                        }
                    }
                    s.expandStyle == ExpandStyle.SOFT_MORPH && resizing -> {
                        val duration = (260 * motionScale(s)).toInt().coerceIn(150, 340)
                        (fadeIn(tween(duration, easing = FastOutSlowInEasing)) +
                            scaleIn(tween(duration, easing = FastOutSlowInEasing), initialScale = 0.88f, transformOrigin = TransformOrigin(0.5f, 0f))) togetherWith
                            (fadeOut(tween(duration / 2)) +
                                scaleOut(tween(duration), targetScale = 0.94f, transformOrigin = TransformOrigin(0.5f, 0f)))
                    }
                    initialState.expanded && targetState.expanded -> switchExpandedActivity(s)
                    !initialState.expanded && !targetState.expanded && activitySwipeDirection != 0 &&
                        initialState != targetState -> compactSwipeChange(s, activitySwipeDirection)
                    s.notch -> fadeIn(tween(150)) togetherWith fadeOut(tween(100))
                    s.liquidExpand -> EnterTransition.None togetherWith ExitTransition.None
                    else -> classicChange(s)
                }
                change.using(SizeTransform(clip = true) { _, _ ->
                    islandSpec(s, settle = !targetState.expanded)
                })
            },
        ) { frame ->
            val act = sceneActivity(frame, scene, primary).withoutChargingWave(expanded)
            val reportWidth = if (frame == scene && !frame.expanded && onCompactWidth != null)
                Modifier.onSizeChanged { onCompactWidth(it.width) } else Modifier
            val contentMotion = when {
                s.expandStyle == ExpandStyle.INSTANT -> Modifier
                frames.currentState.expanded && frames.targetState.expanded -> Modifier
                !frames.currentState.expanded && !frames.targetState.expanded && activitySwipeDirection != 0 -> Modifier
                s.notch -> Modifier
                s.expandStyle == ExpandStyle.CIRCLE_EXPAND -> Modifier
                s.liquidExpand -> liquidFlow(frame, frames, widths, s)
                else -> classicFlow(s)
            }
            Box(reportWidth.then(contentMotion)) {
                if (frame.expanded && rotation != 0) {
                    val scroll = rememberScrollState()
                    val inset = cameraInset(s)
                    Box(Modifier.uprightSideCard(rotation).absolutePadding(
                        left = if (rotation < 0) inset else 0.dp,
                        right = if (rotation > 0) inset else 0.dp,
                    ).verticalScroll(scroll, enabled = scroll.maxValue > 0)) {
                        ExpandedActivityStack(
                            primary = act, activities = LocalActivities.current, s = s, lyrics = lyrics,
                            battery = battery, width = expandedWidth, sideCamera = true,
                            rotation = cardRotation,
                        )
                    }
                } else if (frame.expanded) ExpandedActivityStack(
                    primary = act,
                    activities = LocalActivities.current,
                    s = s,
                    lyrics = lyrics,
                    battery = battery,
                    width = expandedWidth,
                    sideCamera = belowStatusBar,
                    rotation = cardRotation,
                ) else CompactContent(act, s, expandedWidth, belowStatusBar)
            }
        }
    }
}

@Composable
private fun ExpandedActivityStack(
    primary: Act,
    activities: List<Act>,
    s: IslandSettings,
    lyrics: Lyrics?,
    battery: BatteryInfo,
    width: Dp,
    sideCamera: Boolean,
    rotation: Int = 0,
) {
    val available = remember(activities, primary.id) {
        val visible = activities.filterNot { it.transient }
        listOfNotNull(visible.firstOrNull { it.id == primary.id }) + visible.filterNot { it.id == primary.id }
    }
    if (available.size <= 1) {
        ExpandedContent(primary, s, lyrics, battery, width, sideCamera)
        return
    }
    val haptic = rememberHaptic()
    val density = LocalDensity.current
    val tilt = IslandBus.glassTilt.collectAsState()
    val previewTilt = LocalGlassTilt.current
    val gapDp = 8.dp
    val gapPx = with(density) { gapDp.toPx() }
    val order = remember(available.map { it.id }) {
        mutableStateListOf<String>().apply { addAll(available.map { it.id }) }
    }
    val itemHeights = remember { mutableStateMapOf<String, Int>() }

    // Deterministic slot layout: every card rests at an exact non-overlapping topY
    val slotTops = HashMap<String, Float>(order.size)
    var runningY = 0f
    for (cardId in order) {
        slotTops[cardId] = runningY
        val h = itemHeights[cardId] ?: 0
        if (h > 0) runningY += h.toFloat() + gapPx
    }
    val totalHeightPx = if (runningY > 0f) (runningY - gapPx).coerceAtLeast(0f) else 0f
    val totalHeightDp = with(density) { totalHeightPx.toDp() }

    // Drag state lives in the fixed outer Box coordinate space (never shifts on reorder!)
    val slotAnims = remember { mutableStateMapOf<String, Animatable<Float, *>>() }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var heldId by remember { mutableStateOf<String?>(null) }
    var dragCurrentY by remember { mutableFloatStateOf(0f) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    val cardRadius = if (s.expandedCornerRadius >= 0) s.expandedCornerRadius.dp else 30.dp
    val cardShape = remember(cardRadius) { RoundedCornerShape(cardRadius) }
    val glassFrost = remember {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.14f),
            0.35f to Color(0xFF1A1C24).copy(alpha = 0.72f),
            1f to Color(0xFF0E1016).copy(alpha = 0.86f),
        )
    }
    val glassRim = remember {
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.24f),
            0.4f to Color.White.copy(alpha = 0.08f),
            1f to Color.White.copy(alpha = 0.04f),
        )
    }

    // Helper so pointerInput always reads up-to-date slot positions
    val latestOrder by rememberUpdatedState(order.toList())
    val latestGapPx by rememberUpdatedState(gapPx)
    fun currentSlotTops(ids: List<String>): Map<String, Float> {
        val map = HashMap<String, Float>(ids.size)
        var y = 0f
        for (cid in ids) {
            map[cid] = y
            val h = itemHeights[cid] ?: 0
            if (h > 0) y += h.toFloat() + latestGapPx
        }
        return map
    }

    Column(
        modifier = Modifier
            .width(width)
            .heightIn(max = maxOf(s.expandedMaxHeight.dp, 680.dp))
            .verticalScroll(scroll, enabled = scroll.maxValue > 0),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (totalHeightDp > 0.dp) Modifier.height(totalHeightDp) else Modifier)
                .pointerInput(Unit) {
                    val slop = viewConfiguration.touchSlop
                    val directFlickDist = 72.dp.toPx()
                    val rubberLimitX = 28.dp.toPx()
                    val rubberLimitY = 120.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downSlots = currentSlotTops(latestOrder)
                        val hitId = latestOrder.firstOrNull { cid ->
                            val top = downSlots[cid] ?: return@firstOrNull false
                            val h = (itemHeights[cid] ?: 0).toFloat()
                            down.position.y >= top && down.position.y <= top + h
                        } ?: return@awaitEachGesture

                        val startSlotTop = downSlots[hitId] ?: 0f
                        val startPointerY = down.position.y
                        val startPointerX = down.position.x
                        var startTime = down.uptimeMillis
                        var lastY = startPointerY
                        var lastTime = startTime
                        var velY = 0f
                        var locked = false
                        var swapped = false

                        // Hold feedback: after 170ms press, card pops slightly bigger like it's picked up
                        val holdJob = scope.launch {
                            delay(170L)
                            if (!locked) {
                                heldId = hitId
                                haptic()
                            }
                        }

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    holdJob.cancel()
                                    if (heldId == hitId) heldId = null
                                    if (locked) {
                                        val curIndex = order.indexOf(hitId)
                                        val totalDy = change.position.y - startPointerY
                                        val totalDx = change.position.x - startPointerX
                                        val elapsed = (change.uptimeMillis - startTime).coerceAtLeast(1L)
                                        val isDirectQuickFlick = totalDy < -directFlickDist &&
                                            abs(totalDy) > abs(totalDx) * 1.45f &&
                                            (velY < -0.55f || (elapsed < 340L && totalDy < -directFlickDist * 0.9f))
                                        val shouldCollapse = curIndex == 0 && !swapped && isDirectQuickFlick
                                        val finalY = dragCurrentY
                                        val releaseTarget = currentSlotTops(order.toList())[hitId] ?: 0f
                                        draggingId = null
                                        dragOffsetX = 0f
                                        if (shouldCollapse) {
                                            haptic()
                                            Controls.collapse()
                                        } else {
                                            val anim = slotAnims.getOrPut(hitId) { Animatable(finalY) }
                                            scope.launch {
                                                anim.snapTo(finalY)
                                                anim.animateTo(releaseTarget, spring(dampingRatio = 0.72f, stiffness = 340f))
                                            }
                                        }
                                    }
                                    break
                                }
                                if (change.isConsumed) {
                                    holdJob.cancel()
                                    if (heldId == hitId) heldId = null
                                    if (locked) {
                                        draggingId = null
                                        dragOffsetX = 0f
                                    }
                                    break
                                }

                                val dt = (change.uptimeMillis - lastTime).coerceAtLeast(1L)
                                velY = (change.position.y - lastY) / dt.toFloat()
                                lastY = change.position.y
                                lastTime = change.uptimeMillis

                                val dx = change.position.x - startPointerX
                                val dy = change.position.y - startPointerY

                                if (!locked) {
                                    // Horizontal drag belongs to child sliders (e.g. flashlight / media seek)
                                    if (abs(dx) > slop * 1.2f && abs(dx) > abs(dy) * 1.15f) {
                                        holdJob.cancel()
                                        if (heldId == hitId) heldId = null
                                        break
                                    }
                                    if (abs(dy) > slop * 1.15f && abs(dy) > abs(dx) * 1.05f) {
                                        locked = true
                                        draggingId = hitId
                                        heldId = hitId
                                        dragCurrentY = startSlotTop + dy
                                        dragOffsetX = 0f
                                        startTime = change.uptimeMillis
                                        haptic()
                                    }
                                }

                                if (locked) {
                                    change.consume()
                                    val idsNow = order.toList()
                                    val slotsNow = currentSlotTops(idsNow)
                                    val myH = (itemHeights[hitId] ?: 140).toFloat()
                                    val rawY = startSlotTop + dy
                                    val maxTop = ((slotsNow[idsNow.last()] ?: 0f) + (itemHeights[idsNow.last()] ?: 0).toFloat() - myH).coerceAtLeast(0f)

                                    dragOffsetX = rubberBand(dx * 0.35f, rubberLimitX)
                                    dragCurrentY = when {
                                        rawY < 0f -> -rubberBand(-rawY * 0.65f, rubberLimitY * 0.5f)
                                        rawY > maxTop -> maxTop + rubberBand((rawY - maxTop) * 0.65f, rubberLimitY * 0.5f)
                                        else -> rawY
                                    }

                                    // Asymmetric crossover with built-in hysteresis (zero flicker, works for any card heights!)
                                    val from = order.indexOf(hitId)
                                    if (from >= 0) {
                                        if (from < order.lastIndex) {
                                            val nextId = order[from + 1]
                                            val nextTop = slotsNow[nextId] ?: 0f
                                            val nextH = (itemHeights[nextId] ?: 140).toFloat()
                                            if (dragCurrentY + myH > nextTop + nextH * 0.55f) {
                                                order.removeAt(from)
                                                order.add(from + 1, hitId)
                                                swapped = true
                                                haptic()
                                            }
                                        }
                                        val afterIdx = order.indexOf(hitId)
                                        if (afterIdx == from && from > 0) {
                                            val prevId = order[from - 1]
                                            val prevTop = slotsNow[prevId] ?: 0f
                                            val prevH = (itemHeights[prevId] ?: 140).toFloat()
                                            if (dragCurrentY < prevTop + prevH * 0.45f) {
                                                order.removeAt(from)
                                                order.add(from - 1, hitId)
                                                swapped = true
                                                haptic()
                                            }
                                        }
                                    }
                                }
                            }
                        } finally {
                            holdJob.cancel()
                            if (heldId == hitId) heldId = null
                            if (draggingId == hitId) {
                                draggingId = null
                                dragOffsetX = 0f
                            }
                        }
                    }
                },
        ) {
            available.forEachIndexed { initialIndex, item ->
                val id = item.id
                val isDragged = draggingId == id
                val isHeld = heldId == id
                val targetY = slotTops[id] ?: 0f
                val yAnim = slotAnims.getOrPut(id) { Animatable(targetY) }
                LaunchedEffect(targetY, isDragged) {
                    if (!isDragged) {
                        yAnim.animateTo(targetY, spring(dampingRatio = 0.72f, stiffness = 340f))
                    }
                }
                val animatedY = yAnim.value
                val animatedX by animateFloatAsState(
                    targetValue = if (isDragged) dragOffsetX else 0f,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f),
                    label = "slotX-$id",
                )
                val appearance = remember { Animatable(if (s.reduceEffects) 1f else 0f) }
                LaunchedEffect(Unit) {
                    if (s.reduceEffects) {
                        appearance.snapTo(1f)
                    } else {
                        delay(initialIndex * 55L)
                        appearance.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 380f))
                    }
                }
                val scale by animateFloatAsState(
                    when {
                        s.reduceEffects -> 1f
                        isDragged -> 1.042f
                        isHeld -> 1.028f
                        else -> 1f
                    },
                    spring(dampingRatio = 0.58f, stiffness = 440f),
                    label = "stackScale-$id",
                )
                val cardGradient = (item as? Act.MediaA)?.m?.takeIf { s.playerGradient }
                val cardBackdrop = if (cardGradient != null) {
                    playerGradient(cardGradient, s.usesBackdropBlur, animated = !s.reduceEffects, rotation = rotation)
                } else {
                    Modifier.background(glassFrost, cardShape)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragged) 10f else if (isHeld) 6f else 0f)
                        .onSizeChanged { itemHeights[id] = it.height }
                        .graphicsLayer {
                            val p = appearance.value
                            alpha = p.coerceIn(0f, 1f)
                            val slideIn = (1f - p) * 16.dp.toPx()
                            translationX = if (isDragged) dragOffsetX else animatedX
                            translationY = slideIn + (if (isDragged) dragCurrentY else animatedY)
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(cardShape)
                        .islandSurface(
                            s = s,
                            card = true,
                            shape = cardShape,
                            accent = item.surfaceAccent(),
                            tilt = { previewTilt ?: tilt.value },
                            sheen = { -1f },
                            artworkBackdrop = cardBackdrop,
                            rotation = rotation,
                        )
                        .border(
                            width = if (isDragged || isHeld) 1.25.dp else 1.dp,
                            brush = glassRim,
                            shape = cardShape,
                        ),
                ) {
                    ExpandedContent(item, s, lyrics, battery, width, sideCamera = true)
                }
            }
        }
    }
}

private fun softContentChange(s: IslandSettings, resizing: Boolean, opening: Boolean): ContentTransform {
    val duration = softExpansionDurationMs(s, resizing)
    val delay = if (resizing && opening) duration / 6 else 0
    val enter = fadeIn(tween(duration * 2 / 3, delayMillis = delay, easing = SoftExpansionEasing))
    val exit = fadeOut(tween(duration * 2 / 3))
    if (!resizing || !opening) return enter togetherWith exit
    return (enter + slideInVertically(tween(duration, easing = SoftExpansionEasing)) { it / 18 }) togetherWith exit
}

private fun compactSwipeChange(s: IslandSettings, direction: Int): ContentTransform {
    val travel = if (s.reduceEffects) 0.12f else 0.34f
    val sign = if (direction < 0) -1 else 1
    val enter = if (s.reduceEffects) fadeIn(tween(110)) else
        (slideInHorizontally(spring(dampingRatio = 0.68f, stiffness = 340f)) { -sign * (it * travel).toInt() } +
            fadeIn(tween(170, easing = FastOutSlowInEasing)) +
            scaleIn(spring(dampingRatio = 0.72f, stiffness = 380f), initialScale = 0.90f))
    val exit = if (s.reduceEffects) fadeOut(tween(90)) else
        (slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { sign * (it * travel).toInt() } +
            fadeOut(tween(120)))
    return enter togetherWith exit
}

private fun switchExpandedActivity(s: IslandSettings): ContentTransform {
    val enter = fadeIn(tween(180, easing = FastOutSlowInEasing))
    val exit = fadeOut(tween(120))
    if (s.reduceEffects || s.notch) return enter togetherWith exit
    return (enter + slideInHorizontally(spring(dampingRatio = 0.72f, stiffness = 360f)) { it / 9 } +
        scaleIn(spring(dampingRatio = 0.74f, stiffness = 380f), initialScale = 0.94f)) togetherWith
        (exit + slideOutHorizontally(tween(150)) { -it / 9 })
}

private fun classicChange(s: IslandSettings): ContentTransform {
    val m = motionScale(s)
    val origin = TransformOrigin(0.5f, 0.3f)
    val inSpec = tween<Float>((225 * m).toInt(), easing = ExpoOut)
    val outSpec = tween<Float>((150 * m).toInt(), easing = LinearEasing)
    val enter = if (s.reduceEffects) {
        fadeIn(tween(150))
    } else {
        fadeIn(inSpec) + scaleIn(inSpec, initialScale = 0.95f, transformOrigin = origin)
    }
    val exit = if (s.reduceEffects) {
        fadeOut(tween(90))
    } else {
        fadeOut(outSpec) + scaleOut(outSpec, targetScale = 0.97f, transformOrigin = origin)
    }
    return enter togetherWith exit
}

/** Размытие к прежнему перетеканию (Android 12+): новое проявляется из 7 dp, уходящее размывается до 5 dp. */
@Composable
private fun AnimatedVisibilityScope.classicFlow(s: IslandSettings): Modifier {
    val m = motionScale(s)
    val blurCache = remember { BlurEffectCache() }
    val blur = transition.animateFloat(
        transitionSpec = {
            if (targetState == EnterExitState.Visible) tween((225 * m).toInt(), easing = ExpoOut)
            else tween((150 * m).toInt())
        },
        label = "blur",
    ) { state ->
        when {
            s.reduceEffects || !s.fxBlur -> 0f
            state == EnterExitState.PreEnter -> 7f
            state == EnterExitState.PostExit -> 5f
            else -> 0f
        }
    }
    return Modifier.graphicsLayer { blurLayer(blur.value, blurCache) }
}

/**
 * «Жидкое раскрытие», как в образце: новое содержимое вырастает из прежнего вместе с формой острова и проявляется
 * из размытия, прежнее растягивается или сжимается к размеру нового и тает. Ход — та же пружина, что у формы,
 * поэтому содержимое не обгоняет форму и не отстаёт. [widths] — ширина каждого содержимого, запомненная при измерении.
 */
@Composable
private fun AnimatedVisibilityScope.liquidFlow(key: Frame, frames: Transition<Frame>, widths: HashMap<Frame, Int>, s: IslandSettings): Modifier {
    val blurCache = remember { BlurEffectCache() }
    // «Другое» содержимое: для нового — прежнее, для уходящего — новое. Если на полпути направление
    // сменилось (раскрыли и тут же свернули), «другое» остаётся прежним — масштаб идёт дальше без скачка
    val target = frames.targetState
    val other = if (key == target) frames.currentState else target
    val from = remember { arrayOfNulls<Frame>(1) }
    if (other != key) from[0] = other
    // 0 — содержимого ещё (или уже) нет, 1 — оно на месте; читается только при рисовании
    val presence = transition.animateFloat({ islandSpec(s) }, label = "presence") { if (it == EnterExitState.Visible) 1f else 0f }
    // Проявление и таяние — своя пружина, быстрее и без отскока: новое видно уже в начале хода
    val fade = transition.animateFloat({ fadeSpec(s) }, label = "fade") { if (it == EnterExitState.Visible) 1f else 0f }
    DisposableEffect(key) { onDispose { widths.remove(key) } }
    val zoom = !s.reduceEffects
    val blurDp = if (s.reduceEffects || !s.fxBlur) 0f else 8f
    return Modifier.layout { measurable, constraints ->
        val content = measurable.measure(constraints)
        widths[key] = content.width
        layout(content.width, content.height) {
            content.placeWithLayer(0, 0) {
                val p = presence.value.coerceIn(0f, 1f)
                alpha = fade.value.coerceIn(0f, 1f)
                val ow = from[0]?.let { widths[it] }
                if (zoom && ow != null && content.width > 0) {
                    val k = (ow.toFloat() / content.width).coerceIn(0.82f, 1.14f)
                    scaleX = k + (1f - k) * p
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
                // Размытие сильное в начале и сходит к концу хода, а не тянется до последнего кадра
                val rest = (1f - p).coerceAtLeast(0f)
                blurLayer(blurDp * rest * sqrt(rest), blurCache)
            }
        }
    }
}

/** Размытие слоя на [dp] — на Android 12+, где оно есть, и только когда заметно. */
private class BlurEffectCache {
    private val effects = object : LinkedHashMap<Int, BlurEffect>(48, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, BlurEffect>?) = size > 48
    }
    fun effect(px: Float): BlurEffect {
        val key = (px * 2f).toInt().coerceAtLeast(1)
        return effects.getOrPut(key) { BlurEffect(key / 2f, key / 2f, TileMode.Decal) }
    }
}

private fun GraphicsLayerScope.blurLayer(dp: Float, cache: BlurEffectCache) {
    // Graphics layers retain their properties: explicitly clear a previous effect on the final frame.
    renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dp > 0.3f) cache.effect(dp.dp.toPx()) else null
}

private fun Act.withoutChargingWave(opening: Boolean): Act =
    if (opening && this is Act.ChargingA && waveStartedAt != null) copy(waveStartedAt = null) else this

private val Act.expansionTarget: String get() = if (this is Act.ChargingA) Act.Idle.id else id

private fun onTap(context: Context, act: Act, expanded: Boolean, s: IslandSettings) {
    if (expanded) {
        if (act is Act.MediaA && s.playerGradient) return

        Controls.collapse()
        return
    }
    if (s.tapAction == TapAction.SCROLL_TOP) {
        perform(context, s.tapAction, act)
        return
    }
    when (act) {
        is Act.NoticeA -> {
            // Пока вводят ответ, нажатие по карточке не должно открывать приложение
            if (IslandBus.reply.value != null) return
            if (act.n.message != null) {
                when (s.tapAction) {
                    TapAction.OPEN_APP, TapAction.DISMISS_NOTIFICATION -> perform(context, s.tapAction, act)
                    TapAction.NOTHING -> Unit
                    else -> {
                        if (IslandBus.notice.value?.id != act.n.id) return
                        if (IslandBus.messageDetail.value) Controls.openNotice(context, act.n)
                        else IslandBus.messageDetail.value = true
                    }
                }
                return
            }
            act.n.openPkg?.let { Controls.openApp(context, it) }
            act.n.alarm?.let { openAlarm(context, it) }
            IslandBus.notice.value = null
        }
        // Пустой остров раскрывается, если это не выключили в «Поведении»
        is Act.Idle -> if (s.idleExpand) Controls.expand(act.expansionTarget)
        // Оплата: нажатие открывает приложение оплаты (окно Google открывать нечего)
        is Act.PayA -> if (act.pkg != PayMonitor.GMS) Controls.openApp(context, act.pkg)
        is Act.TimerA -> if (act.t.ringing) Controls.cancelTimer() else perform(context, s.tapAction, act)
        is Act.CallA -> if (act.c.incoming) {
            Controls.openCall(context, act.c)
        } else {
            perform(context, s.tapAction, act)
        }
        else -> perform(context, s.tapAction, act)
    }
}

private fun perform(context: Context, action: TapAction, act: Act) {
    if (action == TapAction.SCROLL_TOP) {
        Controls.scrollToTop()
        return
    }
    if (act is Act.NoticeA && act.n.message != null) {
        if (IslandBus.locked.value) return
        val message = act.n.message
        when (action) {
            TapAction.OPEN_APP -> Controls.openNotice(context, act.n)
            TapAction.DISMISS_NOTIFICATION -> {
                if (!com.akira.island.service.NotifListener.dismiss(message.key)) android.widget.Toast.makeText(context,
                    tr("Не удалось удалить уведомление", "Couldn't dismiss notification"), android.widget.Toast.LENGTH_SHORT).show()
            }
            else -> Unit
        }
        return
    }
    if (act.transient) return
    val hasMedia = IslandBus.media.value != null
    when (action) {
        TapAction.EXPAND -> Controls.expand(act.expansionTarget)
        TapAction.OPEN_APP -> act.pkg?.let { Controls.openApp(context, it) } ?: Controls.expand(act.expansionTarget)
        TapAction.PLAY_PAUSE -> if (hasMedia) Controls.playPause() else Controls.expand(act.expansionTarget)
        TapAction.NEXT_TRACK -> if (hasMedia) Controls.next() else Controls.expand(act.expansionTarget)
        TapAction.SCREENSHOT -> Controls.screenshot()
        TapAction.SCROLL_TOP -> Unit // Handled above, including the idle island and transient cards.
        TapAction.NOTHING -> Unit
        TapAction.DISMISS_NOTIFICATION -> Unit
    }
}

/** Вторая активность — круглый пузырь справа от острова. */
private fun Act.surfaceAccent(): Color? = when (this) {
    is Act.MediaA -> m.accent
    is Act.NoticeA -> n.message?.accent ?: n.tint
    is Act.ChargingA, is Act.CallA -> Tints.Green
    is Act.TimerA, is Act.StopwatchA, is Act.ChronoA -> Tints.Orange
    is Act.TorchA -> Tints.Yellow
    is Act.ProgressA, is Act.HotspotA -> Tints.Blue
    is Act.LiveA -> liveTint(l.kind)
    else -> null
}

private fun glowBreath(timeMs: Long): Float =
    0.85f + 0.15f * kotlin.math.sin(2 * Math.PI * (timeMs % 3_200L) / 3_200.0).toFloat()

@Composable
private fun BubbleContent(act: Act, s: IslandSettings, h: Dp) {
    val haptic = rememberHaptic()
    val tilt = IslandBus.glassTilt.collectAsState()
    val previewTilt = LocalGlassTilt.current
    val now = rememberNow(500, active = act is Act.TimerA && !act.t.paused && !act.t.ringing)
    val currentAct by rememberUpdatedState(act)
    val isLeft by rememberUpdatedState(s.bubbleSide == BubbleSide.LEFT)
    val gestures = s.bubbleGestures && !LocalIslandPreview.current
    var bubblePressed by remember { mutableStateOf(false) }
    val bubbleScale by animateFloatAsState(
        if (bubblePressed && !s.reduceEffects) 0.88f else 1f,
        spring(dampingRatio = 0.52f, stiffness = 560f),
        label = "bubblePress",
    )
    val wave = (act as? Act.ChargingA)?.waveStartedAt?.let { chargingWave(s, it) } ?: Modifier
    Box(
        Modifier
            .size(h)
            .graphicsLayer {
                scaleX = bubbleScale
                scaleY = bubbleScale
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    bubblePressed = true
                    try {
                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                        }
                    } finally {
                        bubblePressed = false
                    }
                }
            }
            .islandSurface(s, false, CircleShape, act.surfaceAccent(), tilt = { previewTilt ?: tilt.value })
            .then(wave)
            .then(if (gestures) Modifier.pointerInput(Unit) {
                val down = 36.dp.toPx()
                val inward = 18.dp.toPx()
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = { dx = 0f; dy = 0f },
                    onDragEnd = {
                        val target = currentAct
                        val towardCenter = if (isLeft) dx else -dx
                        when {
                            abs(dx) >= abs(dy) && towardCenter > inward &&
                                !target.transient && target !is Act.AlarmA && target.expansionTarget == target.id -> {
                                haptic()
                                IslandBus.pinnedActivity.value = target.id
                                if (!IslandBus.expanded.value) IslandBus.focus.value = null
                            }
                            dy > down && dy > abs(dx) -> {
                                haptic()
                                Controls.expand(target.expansionTarget)
                            }
                        }
                    },
                ) { change, amount ->
                    change.consume()
                    dx += amount.x
                    dy += amount.y
                }
            } else Modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                haptic()
                // Clicking the secondary indicator smoothly swaps positions with the main island!
                if (!act.transient) {
                    IslandBus.pinnedActivity.value = act.id
                    IslandBus.focus.value = null
                } else {
                    Controls.expand(act.expansionTarget)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val inner: Dp = h * 0.62f
        when (act) {
            is Act.MediaA -> {
                if (act.m.loading) PlayerIndicator(act.m, s, Modifier.size(inner))
                else Art(act.m.art, h * 0.72f, h / 2)
            }
            is Act.TimerA -> {
                ProgressRing(
                    progress = if (act.t.totalMs > 0) act.t.left(now).toFloat() / act.t.totalMs else 0f,
                    color = Tints.Orange,
                    modifier = Modifier.size(inner),
                    stroke = 2.5.dp,
                )
                Icon(act.t.statusIcon, if (act.t.paused) tr("Пауза", "Paused") else tr("Таймер", "Timer"),
                    tint = Tints.Orange, modifier = Modifier.size(inner * 0.55f))
            }
            is Act.StopwatchA -> Icon(act.w.statusIcon, if (act.w.running) tr("Секундомер", "Stopwatch") else tr("Пауза", "Paused"),
                tint = Tints.Orange, modifier = Modifier.size(inner * 0.8f))
            is Act.AlarmA -> Icon(Ios.alarm, tr("Будильник", "Alarm"), tint = AlarmTint, modifier = Modifier.size(inner * 0.8f))
            is Act.TorchA -> Icon(Ios.flashlight, null, tint = Tints.Yellow, modifier = Modifier.size(inner * 0.75f))
            is Act.ChronoA -> {
                val kind = act.c.recordingKind
                val tint = if (kind != null) Tints.Red else Tints.Orange
                when {
                    act.c.pausedMs != null -> Icon(Ios.pause, tr("Пауза", "Paused"), tint = tint, modifier = Modifier.size(inner))
                    kind != null -> Icon(kind.icon, kind.title, tint = tint, modifier = Modifier.size(inner))
                    else -> AppIcon(act.c.icon, inner, Ios.timer, tint)
                }
            }
            is Act.ProgressA -> {
                ProgressRing(act.p.fraction.takeUnless { act.p.indeterminate }, Tints.Blue,
                    Modifier.size(inner), stroke = 2.5.dp, animate = !s.reduceEffects)
                Icon(act.p.transferIcon, null, tint = Tints.Blue, modifier = Modifier.size(inner * 0.5f))
            }
            is Act.CallA -> Icon(Ios.call, null, tint = Tints.Green, modifier = Modifier.size(inner * 0.7f))
            is Act.LiveA -> LiveGlyph(act.l, inner, liveTint(act.l.kind))
            is Act.ChargingA -> Icon(Ios.flash, tr("Зарядка", "Charging"), tint = Tints.Green, modifier = Modifier.size(inner * 0.7f))
            is Act.HotspotA -> Icon(androidx.compose.material.icons.Icons.Rounded.WifiTethering,
                tr("Точка доступа", "Hotspot"), tint = Tints.Blue, modifier = Modifier.size(inner))
            is Act.InboxA -> AppIcon(act.items.last().appIcon, inner, Ios.chatbubble, Tints.Blue)
            else -> Unit
        }
    }
}

/**
 * Свечение вокруг острова: десять колец, всё прозрачнее наружу, — мягкий ореол без размытия, в запасе окна.
 * У «Как вырез» верх прямой, как у самого острова.
 */
fun DrawScope.islandGlow(color: Color, alpha: Float, corner: Float, notch: Boolean = false,
    strength: Int = 50, spreadDp: Int = 10, softness: Int = 50,
) {
    if (strength <= 0 || spreadDp <= 0) return
    val spread = spreadDp.dp.toPx()
    for (i in 1..10) {
        val d = spread * i / 10f
        val falloff = if (softness == 50) 1f else (1f - (i - 1) / 10f).pow((50 - softness) / 50f)
        val opacity = (0.06f * alpha * strength / 50f * falloff).coerceAtMost(0.35f)
        drawIslandRect(color, Offset(-d, -d), Size(size.width + 2 * d, size.height + 2 * d), corner + d, notch, alpha = opacity)
    }
}

/** Контур формы острова со скруглением [corner] в [topLeft] — для свечения, волн и кромки вокруг него. */
private fun DrawScope.islandOutline(topLeft: Offset, size: Size, corner: Float, notch: Boolean, draw: DrawScope.(Outline) -> Unit) {
    val outline = islandShape(corner.coerceAtLeast(0f).toDp(), notch).createOutline(size, layoutDirection, this)
    translate(topLeft.x, topLeft.y) { draw(outline) }
}

/** Прямоугольник той же формы, что остров: у «Как вырез» верхние углы прямые. */
fun DrawScope.drawIslandRect(
    color: Color,
    topLeft: Offset,
    size: Size,
    corner: Float,
    notch: Boolean,
    style: DrawStyle = Fill,
    alpha: Float = 1f,
) = islandOutline(topLeft, size, corner, notch) { drawOutline(it, color, alpha, style) }

fun DrawScope.drawIslandRect(
    brush: Brush,
    topLeft: Offset,
    size: Size,
    corner: Float,
    notch: Boolean,
    style: DrawStyle = Fill,
    alpha: Float = 1f,
) = islandOutline(topLeft, size, corner, notch) { drawOutline(it, brush, alpha, style) }

/** Форма острова: капсула со скруглениями или, у «Как вырез», прямой верх у края экрана. */
fun islandShape(corner: Dp, s: IslandSettings): RoundedCornerShape =
    if (s.notch) RoundedCornerShape(s.notchTopRadius.dp, s.notchTopRadius.dp, corner, corner) else RoundedCornerShape(corner)

fun islandShape(corner: Dp, notch: Boolean): RoundedCornerShape =
    if (notch) RoundedCornerShape(0.dp, 0.dp, corner, corner) else RoundedCornerShape(corner)

/** Форма острова со скруглением из анимации: рамка и стекло читают его при рисовании и обновляются без пересборки. */
internal class AnimatedIslandShape(private val corner: State<Dp>, private val notch: Boolean, private val topRadius: Int) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val bottom = corner.value.coerceAtLeast(0.dp)
        val top = if (notch) topRadius.coerceAtLeast(0).dp else bottom
        return RoundedCornerShape(top, top, bottom, bottom).createOutline(size, layoutDirection, density)
    }
}

/** Заливка острова: цвет из «Цвета капсулы» с непрозрачностью из «Оформления». */
fun islandFill(s: IslandSettings): Color = Color(s.color).let { it.copy(alpha = it.alpha * s.islandOpacity.coerceIn(10, 100) / 100f) }

/**
 * Ширина раскрытого острова и широких плашек: почти во всю ширину экрана, уже — по «Ширине раскрытого острова»,
 * но не уже капсулы и не шире экрана.
 */
fun expandedWidth(screen: Dp, s: IslandSettings): Dp {
    val full = (screen - 16.dp).coerceAtMost(460.dp)
    return (full * (s.expandedWidthPercent.coerceIn(60, 100) / 100f)).coerceAtLeast((s.widthDp.dp + 60.dp).coerceAtMost(full))
}


private val LocalActivities = staticCompositionLocalOf<List<Act>> { emptyList() }

/** Stable aggregate: notification update times must not switch between downloads every second. */
internal fun groupedProgress(items: List<com.akira.island.core.ProgressInfo>): com.akira.island.core.ProgressInfo? {
    if (items.isEmpty()) return null
    val first = items.minWithOrNull(compareBy<com.akira.island.core.ProgressInfo> { it.postTime }.thenBy { it.key })!!
    if (items.size == 1) return first
    val unknown = items.any { it.indeterminate || it.max <= 0 }
    return first.copy(key = "downloads", title = trf("Загрузок: {0}", "Downloads: {0}", items.size),
        progress = (items.sumOf { it.fraction.toDouble() } / items.size * 1000).toInt(), max = 1000,
        indeterminate = unknown, transferDetails = null)
}
