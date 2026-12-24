package com.akira.island.island

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.Shader
import android.os.SystemClock
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import com.akira.island.core.*
import com.akira.island.data.IslandSettings
import com.akira.island.data.MessageStyle
import androidx.compose.runtime.rememberUpdatedState

internal val LocalIslandPreview = staticCompositionLocalOf { false }
internal val LocalPreviewKeyguard = staticCompositionLocalOf<Boolean?> { null }
enum class PreviewScene { IDLE, MUSIC, MESSAGE, TIMER, CHARGING }

/** The actual island renderer and animations, with isolated sample data and disabled phone actions. */
@Composable
fun AppearancePreview(s: IslandSettings, card: Boolean, scene: PreviewScene, event: Act? = null, notificationStyle: Boolean = false, twoActivities: Boolean = false,
    light: GlassTilt = GlassTilt.Zero, onLight: ((GlassTilt) -> Unit)? = null, fixedViewport: Boolean = false,
    previewKeyguard: Boolean = false) {
    val sampleMedia = remember { MediaInfo("preview", "", "Night Drive", "Alex · Demo", null, previewTrackArtwork, Tints.Lavender,
        180_000, 72_000, SystemClock.elapsedRealtime(), 1f, true, true,
        artworkSecondaryAccent = Color(0xFFF18A9B)) }
    val media = sampleMedia.copy(playing = !s.reduceEffects)
    val timer = remember { TimerState(300_000, SystemClock.elapsedRealtime() + 192_000, pausedLeft = 192_000) }
    val message = remember { AppMessage("preview", "", "Messages", tr("Привет! Во сколько встречаемся?", "Hi! What time are we meeting?"), null, null, null) }
    val icon = Ios.chatbubble
    val notice = remember(message, icon) { Notice(tr("Анна", "Anna"), icon = icon, tint = Tints.Blue, style = NoticeStyle.MESSAGE, message = message) }
    val chargingStartedAt = remember(scene) { SystemClock.elapsedRealtime() }
    val act = when {
        event != null -> event
        scene == PreviewScene.MESSAGE -> Act.NoticeA(notice)
        scene == PreviewScene.TIMER -> Act.TimerA(timer)
        scene == PreviewScene.CHARGING -> Act.ChargingA(BatteryInfo(75, charging = true), chargingStartedAt,
            brief = !s.cardCharging || s.chargingBrief)
        scene == PreviewScene.IDLE -> Act.Idle
        else -> Act.MediaA(media)
    }
    val settings = if (scene == PreviewScene.MESSAGE && !notificationStyle)
        s.copy(messageStyle = if (card) MessageStyle.CARD else MessageStyle.PILL) else s
    val canExpand = event == null && scene != PreviewScene.MESSAGE && scene != PreviewScene.CHARGING
    val positioned = canExpand && (settings.softExpansion || fixedViewport)
    val previewLabel = (event as? Act.NoticeA)?.n?.let { sample ->
        listOfNotNull(sample.title.takeIf(String::isNotBlank), sample.caption, sample.state).joinToString(", ").ifBlank { null }
    } ?: tr("Живой пример — действия телефона отключены", "Live preview — phone actions are disabled")
    val lightCallback by rememberUpdatedState(onLight)
    Box(Modifier.clearAndSetSemantics {
        contentDescription = previewLabel
        testTag = "appearance-preview"
    }.pointerInput(Unit) {
        awaitPointerEventScope {
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val finger = event.changes.firstOrNull { it.pressed }
                    lightCallback?.invoke(if (finger == null) GlassTilt.Zero else GlassTilt(
                        (finger.position.x / size.width.coerceAtLeast(1) * 2f - 1f).coerceIn(-1f, 1f),
                        (finger.position.y / size.height.coerceAtLeast(1) * 2f - 1f).coerceIn(-1f, 1f),
                    ))
                    event.changes.forEach { it.consume() }
                }
            } finally { lightCallback?.invoke(GlassTilt.Zero) }
        }
    }, contentAlignment = if (positioned) Alignment.TopCenter else Alignment.TopStart) {
        CompositionLocalProvider(LocalIslandPreview provides true, LocalGlassTilt provides light,
            LocalPreviewKeyguard provides previewKeyguard) {
            IslandTheme {
                val pair = twoActivities && !card && (scene == PreviewScene.MUSIC || scene == PreviewScene.TIMER)
                val slot = animateDpAsState(if (pair && settings.bubble) activeHeight(settings) + 6.dp else 0.dp, islandSpec(settings), label = "previewBubble")
                if (pair) {
                    IslandRow(slot, settings, if (settings.preferMusic) Act.MediaA(media) else Act.TimerA(timer), false, null,
                        BatteryInfo(72), settings.bubble, if (settings.preferMusic) Act.TimerA(timer) else Act.MediaA(media), 1, false, {}, {})
                } else if (positioned) {
                    IslandRow(slot, settings, act, card, null, BatteryInfo(72), false, null, 0, false, {}, {},
                        fixedViewport = fixedViewport)
                } else IslandBody(act, card && canExpand, settings, null, BatteryInfo(72, false), false, {})
            }
        }
    }
}

/** A small local cover so the Waves backdrop and record label can be previewed offline. */
private val previewTrackArtwork by lazy {
    val bitmap = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(0f, 0f, 144f, 112f,
        intArrayOf(0xFF131A3A.toInt(), 0xFF6D4076.toInt(), 0xFFE18C98.toInt()), null, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, 144f, 144f, paint)
    paint.shader = null
    paint.color = 0xFFFFC5AC.toInt()
    canvas.drawCircle(104f, 52f, 16f, paint)
    paint.color = 0xFF313351.toInt()
    canvas.drawPath(AndroidPath().apply {
        moveTo(0f, 94f)
        lineTo(31f, 61f)
        lineTo(67f, 85f)
        lineTo(111f, 70f)
        lineTo(144f, 86f)
        lineTo(144f, 144f)
        lineTo(0f, 144f)
        close()
    }, paint)
    paint.color = 0xFF171A30.toInt()
    canvas.drawPath(AndroidPath().apply {
        moveTo(91f, 82f)
        lineTo(99f, 82f)
        lineTo(120f, 144f)
        lineTo(22f, 144f)
        close()
    }, paint)
    paint.color = 0xFFD58DAB.toInt()
    paint.strokeWidth = 2f
    canvas.drawLine(87f, 106f, 80f, 118f, paint)
    canvas.drawLine(75f, 125f, 63f, 144f, paint)
    bitmap.asImageBitmap()
}
