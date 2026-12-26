@file:OptIn(ExperimentalFoundationApi::class)

package com.akira.island.island

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip


import androidx.compose.ui.layout.onSizeChanged
import com.akira.island.data.VinylStyle
import com.akira.island.data.PlayerStyle
import androidx.compose.ui.platform.testTag

import android.content.Context
import android.media.AudioManager
import android.text.format.DateFormat
import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import com.akira.island.service.SPOTIFY_PACKAGE
import com.akira.island.service.NotifListener
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.BatteryInfo
import com.akira.island.core.CallInfo
import com.akira.island.core.ChronoInfo
import com.akira.island.core.RecordingKind
import com.akira.island.core.Controls
import com.akira.island.core.IslandBus
import com.akira.island.core.Lang
import com.akira.island.core.LiveInfo
import com.akira.island.core.Lyrics
import com.akira.island.core.LyricsStatus
import com.akira.island.core.MediaInfo
import com.akira.island.core.PlayerAction
import com.akira.island.core.ProgressInfo
import com.akira.island.core.StopwatchState
import com.akira.island.core.Tints
import com.akira.island.core.TimerState
import com.akira.island.core.TorchState
import com.akira.island.core.formatDuration
import com.akira.island.core.tr
import com.akira.island.core.trf
import com.akira.island.core.InboxItem
import com.akira.island.data.IslandSettings
import com.akira.island.service.Inbox
import com.akira.island.data.QuickAction
import com.akira.island.data.SettingsRepo
import com.akira.island.service.ClockApps
import com.akira.island.service.ClockControl
import com.akira.island.service.ClockScreenReader
import java.text.SimpleDateFormat
import java.util.Date

private val Dim = Color.White.copy(alpha = 0.55f)

@Composable
fun ExpandedContent(act: Act, s: IslandSettings, lyrics: Lyrics?, battery: BatteryInfo, width: Dp, sideCamera: Boolean = false) {
    IslandTextTheme(s) { ExpandedContentBody(act, s, lyrics, battery, width, sideCamera) }
}

@Composable
private fun ExpandedContentBody(act: Act, s: IslandSettings, lyrics: Lyrics?, battery: BatteryInfo, width: Dp, sideCamera: Boolean) {
    // Фонарик, как в iOS 18, — не широкая плашка, а высокая карточка с лучом
    if (act is Act.TorchA) {
        TorchCard(act.t, s, width)
        return
    }
    // Сверху — полоса камеры: содержимое начинается ниже выреза, чтобы он ничего не закрывал.
    // Само содержимое — крупнее или мельче по «Размеру содержимого»
    Box(Modifier.width(width).heightIn(max = s.expandedMaxHeight.dp)
        .padding(start = 22.dp, end = 22.dp, top = if (sideCamera) 16.dp else cameraInset(s), bottom = 20.dp)) {
        Scaled(s.contentScale) {
            when (act) {
                is Act.HotspotA -> HotspotDetails(act.status)
                is Act.MediaA -> MediaExpanded(act.m, s, lyrics, battery)
                is Act.TimerA -> TimerExpanded(act.t, s)
                is Act.StopwatchA -> StopwatchExpanded(act.w)
                is Act.TorchA -> Unit
                is Act.ChronoA -> ChronoExpanded(act.c, s)
                is Act.ProgressA -> ProgressExpanded(act.p, s)
                is Act.LiveA -> LiveExpanded(act.l)
                is Act.CallA -> CallExpanded(act.c)
                is Act.AlarmA -> AlarmExpanded(act.a, s)
                is Act.InboxA -> InboxExpanded(act.items)
                // Зарядка раскрывается как пустой остров: часы, заряд и кнопки — зарядка не закрывает их собой
                else -> IdleExpanded(s, battery)
            }
        }
    }
}

/**
 * «История уведомлений» раскрытой: последние уведомления, новое сверху. Нажатие открывает уведомление,
 * «Очистить» убирает все. На заблокированном телефоне — как в шторке: скрытые без имени и текста.
 */
@Composable
private fun InboxExpanded(items: List<InboxItem>) {
    val context = LocalContext.current
    val locked by IslandBus.locked.collectAsState()
    val now = rememberWallNow(30_000)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Уведомления", "Notifications"), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold.island,
                modifier = Modifier.weight(1f))
            PillButton(Ios.close, tr("Очистить историю", "Clear history")) {
                Inbox.clear()
                Controls.collapse()
            }
        }
        Spacer(Modifier.height(8.dp))
        items.asReversed().take(INBOX_SHOWN).forEach { item ->
            val hidden = locked && item.sensitive
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !locked) {
                        if (Controls.openNotificationTarget(context, item.intent, item.pkg)) {
                            Inbox.remove(item.key)
                            Controls.collapse()
                        }
                    }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val face = if (hidden) item.appIcon else item.avatar ?: item.appIcon
                if (face != null) {
                    Image(face, null, Modifier.size(36.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                } else {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF2C2C2E)), contentAlignment = Alignment.Center) {
                        Icon(Ios.chatbubble, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (hidden) item.appName else item.title, color = Color.White, fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold.island, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(6.dp))
                        Text(ago(now - item.time), color = Dim, fontSize = 12.sp, maxLines = 1)
                    }
                    val text = if (hidden) tr("Содержимое скрыто", "Content hidden") else item.text
                    if (text.isNotEmpty()) {
                        Text(text, color = Dim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (!locked && NotifListener.canDismiss(item.key)) {
                    RoundButton(Ios.close, size = 32.dp, iconScale = 0.45f) { NotifListener.dismiss(item.key) }
                }
            }
        }
        if (items.size > INBOX_SHOWN) {
            Text(trf("И ещё {0}", "And {0} more", items.size - INBOX_SHOWN), color = Dim, fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** Сколько уведомлений истории видно в раскрытом острове: больше в окно не помещается. */
private const val INBOX_SHOWN = 5

/** «сейчас», «5 мин», «2 ч». */
private fun ago(ms: Long): String {
    val min = ms / 60_000
    return when {
        min < 1 -> tr("сейчас", "now")
        min < 60 -> trf("{0} мин", "{0} min", min)
        else -> trf("{0} ч", "{0} h", min / 60)
    }
}

/**
 * Плеер — как в ролике: обложка 60, название 18 и исполнитель, справа волна; строка текста песни
 * заливается белым по мере пения; время по краям тонкой полосы и три кнопки посередине.
 */
@Composable
private fun MediaExpanded(m: MediaInfo, s: IslandSettings, lyrics: Lyrics?, battery: BatteryInfo) {
    val context = LocalContext.current
    var lyricsPreview by remember { mutableStateOf(false) }
    val monochrome = s.playerStyle == PlayerStyle.MONOCHROME
    val minimal = s.playerStyle == PlayerStyle.MINIMAL
    val secondaryText = if (s.playerGradient || monochrome) Color.White.copy(alpha = 0.72f) else Tints.Gray
    Column(
        Modifier.fillMaxWidth()
            .playerAmbientEffects(m, s)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = tr("Открыть плеер", "Open player"),
            ) { Controls.openApp(context, m.pkg) },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val narrow = maxWidth < 260.dp
            Column {
                if (narrow && s.showPlayerBattery && battery.level in 0..100) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.End) {
                        PlayerBattery(battery, percentOnly = false)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayerArt(m, s, Modifier.size(if (narrow || minimal) 42.dp else 60.dp))
                    Spacer(Modifier.width(if (narrow) 8.dp else 14.dp))
                    Column(Modifier.weight(1f)) {
                        val titleFit = rememberMarqueeOverflow(m.title)
                        Text(m.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1,
                            onTextLayout = titleFit.onTextLayout, modifier = Modifier.marqueeFade(titleFit).basicMarquee(iterations = Int.MAX_VALUE))
                        if (m.artist.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(m.artist, color = secondaryText, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.width(if (narrow) 6.dp else 10.dp))
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!narrow && s.showPlayerBattery && battery.level in 0..100) {
                            PlayerBattery(battery, percentOnly = false)
                        }
                        Box(Modifier.size(if (narrow) 24.dp else 32.dp, 28.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() }, indication = null,
                            ) { lyricsPreview = !lyricsPreview },
                            contentAlignment = Alignment.Center) {
                            PlayerIndicator(m, s, Modifier.size(if (narrow) 20.dp else 30.dp, 24.dp),
                                accent = if (monochrome) Color.White else m.accent)
                        }
                    }
                }
            }
        }

        MediaTimeline(m, if (lyricsPreview) s.copy(lyricsEnabled = false) else s, lyrics, secondaryText)
        AnimatedVisibility(visible = lyricsPreview && lyrics?.let { it.key == m.key && it.lines.isNotEmpty() } == true) {
            val lyricClock = rememberNowState(if (s.reduceEffects) 1_000 else 100, active = m.playing)
            Box(Modifier.fillMaxWidth().padding(top = 12.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.075f))
                .padding(horizontal = 14.dp, vertical = 12.dp)) {
                MediaLyrics(m, s.copy(lyricsEnabled = true), lyrics, lyricClock)
            }
        }
        MediaControls(m, s.playerGradient || monochrome || minimal)
    }
}

/** Only the lyric/timeline subtree ticks; artwork, title and playback controls stay outside it. */
@Composable
private fun MediaTimeline(m: MediaInfo, s: IslandSettings, lyrics: Lyrics?, secondaryText: Color) {
    val clock = rememberNowState(if (s.reduceEffects) 1_000 else 100, active = m.playing)
    MediaLyrics(m, s, lyrics, clock)
    if (m.durationMs > 0) MediaSeek(m, clock, secondaryText, s)
}

@Composable
private fun MediaLyrics(m: MediaInfo, s: IslandSettings, lyrics: Lyrics?, clock: State<Long>) {
    val lines = lyrics?.takeIf { it.key == m.key && s.lyricsEnabled && it.lines.isNotEmpty() }
    val status by IslandBus.lyricsStatus.collectAsState()
    val panel = when {
        lines != null -> 2
        s.lyricsEnabled && status?.first == m.key && status?.second == LyricsStatus.LOADING -> 1
        s.lyricsEnabled && status?.first == m.key -> 3
        else -> 0
    }
    AnimatedContent(
        targetState = panel,
        transitionSpec = {
            val duration = if (s.reduceEffects) 0 else 230
            val content = if (s.reduceEffects) {
                fadeIn(tween(duration)) togetherWith fadeOut(tween(duration))
            } else {
                (slideInVertically(tween(duration, easing = FastOutSlowInEasing)) { it / 7 } +
                    fadeIn(tween(duration, easing = FastOutSlowInEasing))) togetherWith
                    (slideOutVertically(tween(165)) { -it / 7 } + fadeOut(tween(165)))
            }
            content.using(SizeTransform(clip = false) { _, _ ->
                if (s.reduceEffects) tween(0) else spring(dampingRatio = 0.88f, stiffness = 430f)
            })
        },
        label = "lyricsPanel",
    ) { state ->
        when (state) {
            1 -> Column {
                Spacer(Modifier.height(12.dp))
                Text(tr("Ищу текст песни…", "Looking for lyrics…"),
                    color = Color.White.copy(alpha = 0.35f), fontSize = 13.sp)
            }
            2 -> lines?.let { found ->
                Column {
                    Spacer(Modifier.height(14.dp))
                    KaraokeLine(found, m.positionAt(clock.value), s, m.playing, m.durationMs)
                }
            }
            3 -> Column {
                Spacer(Modifier.height(12.dp))
                Text(tr("Текст песни не найден", "No lyrics found"),
                    color = Color.White.copy(alpha = 0.35f), fontSize = 13.sp)
            }
            else -> Spacer(Modifier.height(0.dp))
        }
    }
}

@Composable
private fun MediaSeek(m: MediaInfo, clock: State<Long>, secondaryText: Color, s: IslandSettings) {
    val waves = s.playerStyle == PlayerStyle.WAVES
    val waveTime = rememberFxClock(waves && m.playing && !s.reduceEffects)
    val pos = m.positionAt(rememberNow(1_000, active = m.playing))
    // Время по краям полосы, как на iPhone и в ролике
    Spacer(Modifier.height(14.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(formatDuration(pos), color = secondaryText, fontSize = 11.sp, style = Digits.copy(fontWeight = FontWeight.Normal.island),
            maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = 34.dp))
        SeekBar(
            fraction = { m.positionAt(clock.value).toFloat() / m.durationMs },
            accessibleFraction = (pos.toFloat() / m.durationMs).coerceIn(0f, 1f),
            color = if (waves) androidx.compose.ui.graphics.lerp(m.accent, Color.White, 0.4f) else Color.White,
            enabled = m.canSeek,
            waveTime = if (waves) waveTime else null,
            onSeek = { f -> Controls.seekTo((f * m.durationMs).toLong(), m.pkg) },
            modifier = Modifier.weight(1f),
        )
        Text(
            "−" + formatDuration(m.durationMs - pos),
            color = secondaryText, fontSize = 11.sp, style = Digits.copy(fontWeight = FontWeight.Normal.island), textAlign = TextAlign.End,
            maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = 38.dp),
        )
    }
}

/**
 * Кнопки плеера сразу под полосой. Отдельно от полосы и времени: те обновляются 10 раз в секунду,
 * а кнопки при этом не перерисовываются.
 */
@Composable
private fun MediaControls(media: MediaInfo, gradient: Boolean) {
    val context = LocalContext.current
    val pause = media.playing || media.loading
    val controlDim = if (gradient) Color.White.copy(alpha = 0.78f) else Dim
    val spotify = media.pkg == SPOTIFY_PACKAGE
    val spotifyLocked = spotify && IslandBus.locked.collectAsState().value
    val ratings: @Composable () -> Unit = {
        media.like?.takeUnless { spotifyLocked }?.let { a ->
            RoundButton(if (a.on) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, size = 30.dp, bg = Color.Transparent,
                fg = if (a.on) Tints.Red else controlDim, iconScale = 0.66f,
                label = if (a.on) tr("Убрать отметку «Нравится»", "Unlike") else tr("Нравится", "Like")) {
                Controls.playerAction(context, a, media)
            }
        }
        if (spotify && !spotifyLocked && media.like == null) {
            RoundButton(Icons.Rounded.FavoriteBorder, size = 30.dp, bg = Color.Transparent, fg = controlDim,
                iconScale = 0.66f, label = tr("Открыть Spotify, чтобы сохранить трек", "Open Spotify to save the track")) {
                Controls.openSpotifyForSaving(context, media)
            }
        }
        media.dislike?.let { a ->
            RoundButton(Icons.Rounded.HeartBroken, size = 30.dp, bg = Color.Transparent, fg = controlDim, iconScale = 0.62f, label = tr("Не нравится", "Dislike")) {
                Controls.playerAction(context, a, media)
            }
        }
    }
    val output: @Composable () -> Unit = {
        RoundButton(Icons.Rounded.SpeakerGroup, size = 36.dp, bg = Color.Transparent, fg = controlDim,
            iconScale = 0.6f, label = tr("Вывод звука", "Audio output")) { Controls.openOutput(context) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val narrow = maxWidth < 260.dp
        val transport: @Composable () -> Unit = {
            Row(horizontalArrangement = Arrangement.spacedBy(if (narrow) 8.dp else 18.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundButton(Icons.Rounded.SkipPrevious, size = if (narrow) 36.dp else 44.dp,
                    bg = Color.Transparent, iconScale = 0.74f, label = tr("Предыдущий трек", "Previous track")) { Controls.prev(media.pkg) }
                RoundButton(if (pause) Ios.pause else Ios.play, size = if (narrow) 44.dp else 48.dp,
                    bg = if (gradient) Color.White.copy(alpha = 0.14f) else Color.Transparent, iconScale = 0.62f,
                    label = if (pause) tr("Приостановить", "Pause") else tr("Воспроизвести", "Play")) { Controls.playPause(media.pkg) }
                RoundButton(Icons.Rounded.SkipNext, size = if (narrow) 36.dp else 44.dp,
                    bg = Color.Transparent, iconScale = 0.74f, label = tr("Следующий трек", "Next track")) { Controls.next(media.pkg) }
            }
        }
        if (narrow) Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { transport() }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ratings(); Spacer(Modifier.weight(1f)); output()
            }
        } else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) { ratings() }
            transport()
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { output() }
        }
    }
}

/** Идущий разговор: аватар, имя, длительность и кнопка «завершить». */
@Composable
private fun CallExpanded(c: CallInfo) {
    val context = LocalContext.current
    val now = rememberWallNow(500)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(50.dp).clip(CircleShape).background(Color(0xFF3A3A3C)), contentAlignment = Alignment.Center) {
            if (c.avatar != null) {
                Image(c.avatar, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Text(c.name.take(1).uppercase(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold.island)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).clickable { Controls.openCall(context, c) }) {
            Text(c.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            Text(formatDuration(now - c.base), color = Tints.Green, fontSize = 15.sp, style = Digits)
        }
        RoundButton(Ios.call, size = 48.dp, bg = Tints.Red, iconScale = 0.46f, iconRotation = 135f) {
            Controls.endCall(context, c)
        }
    }
}

/**
 * Мягкая непрерывная подсветка внутри строки и плавная смена по настоящим LRC-меткам.
 */
@Composable
private fun KaraokeLine(lyrics: Lyrics, pos: Long, s: IslandSettings, playing: Boolean, durationMs: Long) {
    if (!lyrics.synced) {
        Text(tr("Текст без синхронизации", "Unsynced lyrics"), color = Dim, fontSize = 11.sp)
        Text(lyrics.lines.joinToString("\n") { it.text }, color = Color.White.copy(alpha = 0.8f),
            fontSize = 14.sp, lineHeight = 19.sp,
            modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp).verticalScroll(rememberScrollState()))
        return
    }
    val index = lyrics.indexAt(pos)
    val text = lyrics.lines.getOrNull(index)?.text?.ifBlank { null } ?: "• • •"
    AnimatedContent(
        // Snapshot the outgoing text too: a new track can have the same line index.
        targetState = Triple(lyrics.key, index, text),
        transitionSpec = {
            val duration = if (s.reduceEffects) 0 else 260
            val transition = if (s.reduceEffects) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                (slideInVertically(tween(duration)) { it / 4 } + fadeIn(tween(duration))) togetherWith
                    (slideOutVertically(tween(duration)) { -it / 4 } + fadeOut(tween(180)))
            }
            transition.using(SizeTransform { _, _ -> tween(duration) })
        },
        label = "lyrics",
    ) { line ->
        val interval = remember(line) {
            val start = lyrics.lines.getOrNull(line.second)?.timeMs ?: 0L
            val end = if (line.second < 0) start else lyrics.lines.getOrNull(line.second + 1)?.timeMs ?: durationMs
            start to end
        }
        SmoothKaraokeText(line.third, pos, interval.first, interval.second, playing,
            current = line.first == lyrics.key && line.second == index, settings = s)
    }
}

@Composable
private fun SeekBar(
    fraction: () -> Float,
    accessibleFraction: Float,
    color: Color,
    enabled: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    waveTime: State<Long>? = null,
) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val seek by rememberUpdatedState(onSeek)
    val dragging by remember { derivedStateOf { drag != null } }
    val thick by animateDpAsState(if (dragging) 9.dp else 5.dp, label = "thick")
    Box(
        modifier
            .fillMaxWidth()
            .height(22.dp)
            .semantics {
                contentDescription = tr("Позиция воспроизведения", "Playback position")
                progressBarRangeInfo = ProgressBarRangeInfo(accessibleFraction, 0f..1f)
                if (enabled) setProgress { value ->
                    seek(value.coerceIn(0f, 1f))
                    true
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { o -> drag = (o.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = {
                        drag?.let(seek)
                        drag = null
                    },
                    onDragCancel = { drag = null },
                ) { change, _ ->
                    change.consume()
                    drag = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { o -> seek((o.x / size.width).coerceIn(0f, 1f)) }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(if (waveTime != null) 16.dp else thick).drawBehind {
            val shown = (drag ?: fraction()).coerceIn(0f, 1f)
            if (waveTime != null) {
                drawPlayerWave(shown, if (enabled) color else color.copy(alpha = 0.55f), dragging, waveTime.value)
                return@drawBehind
            }
            val radius = CornerRadius(size.height / 2)
            drawRoundRect(Color.White.copy(alpha = 0.2f), cornerRadius = radius)
            if (shown > 0f) drawRoundRect(if (enabled) color else color.copy(alpha = 0.6f),
                size = Size(size.width * shown, size.height), cornerRadius = radius)
        })
    }
}

/** Таймер как на iPhone: слева оранжевая «пауза» и серый крестик, справа «Таймер» и крупное время. */
@Composable
private fun TimerExpanded(t: TimerState, s: IslandSettings) {
    val now = rememberNow(1_000, active = t.pausedLeft == null && !t.ringing)
    if (t.ringing) {
        val wobble = rememberInfiniteTransition(label = "bell")
        val angle = if (s.reduceEffects || !s.fxShake) null
        else wobble.animateFloat(-16f, 16f, infiniteRepeatable(tween(110), RepeatMode.Reverse), label = "a")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(50.dp).clip(CircleShape).background(Tints.Orange.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                Icon(Ios.bell, null, tint = Tints.Orange,
                    modifier = Modifier.size(28.dp).graphicsLayer { rotationZ = angle?.value ?: 0f })
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Таймер", "Timer"), color = Tints.Orange, fontSize = 15.sp)
                Text(tr("Время вышло", "Time's up"), color = Tints.Orange, fontSize = 24.sp, fontWeight = FontWeight.SemiBold.island)
            }
            PillButton(Ios.stop, tr("Стоп", "Stop"), bg = Tints.Orange, fg = Color.Black) { Controls.cancelTimer() }
        }
        return
    }
    val left = t.left(now)
    val color = if (left <= 10_000 && !t.paused) Tints.Red else Tints.Orange
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val buttons: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundButton(if (t.paused) Ios.play else Ios.pause, size = 50.dp,
                    bg = color.copy(alpha = 0.25f), fg = color, iconScale = 0.5f) {
                    if (t.paused) Controls.resumeTimer() else Controls.pauseTimer()
                }
                Spacer(Modifier.width(12.dp))
                RoundButton(Ios.close, size = 50.dp, bg = Color.White.copy(alpha = 0.2f), iconScale = 0.44f) { Controls.cancelTimer() }
            }
        }
        if (maxWidth < 260.dp) Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (t.paused) tr("Пауза", "Paused") else tr("Таймер", "Timer"), color = color, fontSize = 15.sp)
            FitText(formatDuration(left + 999), color, 40.sp, 24.sp, FontWeight.Normal.island, Modifier.fillMaxWidth())
            buttons()
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            buttons()
            Spacer(Modifier.weight(1f))
            Text(if (t.paused) tr("Пауза", "Paused") else tr("Таймер", "Timer"), color = color, fontSize = 15.sp, modifier = Modifier.padding(top = 14.dp))
            Spacer(Modifier.width(8.dp))
            Text(formatDuration(left + 999), color = color, fontSize = 44.sp, style = Digits.copy(fontWeight = FontWeight.Normal.island), maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun StopwatchExpanded(w: StopwatchState) {
    val now = rememberNow(100, active = w.running)
    val elapsed = w.elapsed(now)
    Row(verticalAlignment = Alignment.CenterVertically) {
        RoundButton(if (w.running) Ios.pause else Ios.play, size = 50.dp,
            bg = Tints.Orange.copy(alpha = 0.25f), fg = Tints.Orange, iconScale = 0.5f) { Controls.toggleStopwatch() }
        Spacer(Modifier.width(12.dp))
        if (w.running) {
            RoundButton(Ios.close, size = 50.dp, bg = Color.White.copy(alpha = 0.2f), iconScale = 0.44f) { Controls.stopStopwatch() }
        } else {
            RoundButton(Ios.refresh, size = 50.dp, bg = Color.White.copy(alpha = 0.2f), iconScale = 0.46f) {
                Controls.startStopwatch()
                Controls.toggleStopwatch()
            }
        }
        Spacer(Modifier.weight(1f))
        Text(formatDuration(elapsed) + ",%d".format((elapsed % 1000) / 100), color = Tints.Orange, fontSize = 40.sp,
            style = Digits.copy(fontWeight = FontWeight.Normal.island), maxLines = 1)
    }
}

/**
 * Horizontal iOS 18 Dynamic Island-style flashlight beam card.
 * Drag horizontally to adjust supported torch brightness. Beam shape stays fixed because
 * most phone flash LEDs do not expose a real focus/beam-width control.
 * Tap to turn off. All pointer events are isolated inside this card so they never conflict
 * with the parent island's swipe-to-switch-cards gesture.
 */
@Composable
private fun TorchCard(t: TorchState, s: IslandSettings, width: Dp) {
    val haptic = rememberHaptic()
    val currentTorch by rememberUpdatedState(t)
    val currentSettings by rememberUpdatedState(s)
    val max = t.maxLevel.coerceAtLeast(1)
    val currentMax by rememberUpdatedState(max)

    var level by remember { mutableFloatStateOf(t.level.toFloat()) }
    LaunchedEffect(t.level) { level = t.level.toFloat() }
    val targetShare = when {
        !t.on -> 0f
        max > 1 -> (level / max).coerceIn(0.08f, 1f)
        else -> 1f
    }
    val intensity by animateFloatAsState(targetShare, spring(dampingRatio = 0.76f, stiffness = 340f), label = "beamIntensity")

    val breath = rememberInfiniteTransition(label = "breath")
    val wave = if (s.reduceEffects || !t.on) null else breath.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1900, easing = LinearEasing)), label = "w",
    )
    val flare = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    val cardWidth = width.coerceIn(248.dp, 320.dp)
    val cardHeight = 114.dp
    val label = if (max > 1 && t.on) {
        trf("{0}%", "{0}%", (targetShare * 100).roundToInt().coerceIn(1, 100))
    } else if (t.on) {
        tr("Вкл", "On")
    } else {
        tr("Выкл", "Off")
    }

    Box(
        Modifier
            .size(cardWidth, cardHeight)
            .pointerInput(Unit) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    IslandBus.lastTouch = SystemClock.elapsedRealtime()
                    var prev = down.position
                    var totalDx = 0f
                    var totalDy = 0f
                    var dragging = false
                    var moved = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            if (!dragging && !moved) {
                                haptic()
                                if (currentTorch.on) Controls.torchOff() else Controls.torchOn()
                            }
                            break
                        }
                        val delta = change.position - prev
                        prev = change.position
                        totalDx += delta.x
                        totalDy += delta.y
                        IslandBus.lastTouch = SystemClock.elapsedRealtime()

                        if (!dragging && abs(totalDy) > slop && abs(totalDy) > abs(totalDx) * 1.15f) {
                            // Vertical gestures belong to the island: let the parent collapse it.
                            moved = true
                            break
                        }
                        if (!dragging && abs(totalDx) > slop && abs(totalDx) > abs(totalDy) * 1.15f) {
                            dragging = true
                            moved = true
                        }
                        if (dragging) {
                            change.consume()
                            val activeMax = currentMax
                            // Horizontal drag adjusts only the hardware-supported torch intensity.
                            if (abs(delta.x) > 0f && activeMax > 1) {
                                val before = level.roundToInt()
                                level = (level + delta.x / (size.width * 0.62f) * activeMax).coerceIn(1f, activeMax.toFloat())
                                val after = level.roundToInt()
                                if (after != before) {
                                    haptic()
                                    Controls.torchLevel(after)
                                    if (!currentSettings.reduceEffects) scope.launch {
                                        flare.snapTo(1f)
                                        flare.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
                                    }
                                }
                            }
                        }
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cy = h * 0.50f
            val pulse = wave?.let { 0.94f + 0.06f * sin(it.value * 2f * PI.toFloat()) } ?: 1f
            val active = (intensity * pulse * (1f + 0.22f * flare.value)).coerceIn(0f, 1.2f)

            val lensX = w * 0.245f
            val maxReach = w * 0.62f
            val reach = maxReach
            val arcX = (lensX + reach).coerceAtMost(w - 22.dp.toPx())
            val halfLens = 6.dp.toPx()
            val halfSpread = h * 0.27f

            if (active > 0.02f) {
                // Soft ambient radial halo right at the lens
                val haloR = (38.dp.toPx() + 26.dp.toPx() * intensity) * (1f + 0.14f * flare.value)
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to Color.White.copy(alpha = (0.52f * active).coerceAtMost(0.85f)),
                        0.45f to Color(0xFFDCEBFF).copy(alpha = (0.20f * active).coerceAtMost(0.45f)),
                        1f to Color.Transparent,
                        center = Offset(lensX + 12.dp.toPx(), cy),
                        radius = haloR,
                    ),
                    radius = haloR,
                    center = Offset(lensX + 12.dp.toPx(), cy),
                )

                // Volumetric main beam cone (horizontal, fading white core)
                val cone = Path().apply {
                    moveTo(lensX, cy - halfLens)
                    lineTo(arcX, cy - halfSpread)
                    quadraticTo(arcX + 14.dp.toPx(), cy, arcX, cy + halfSpread)
                    lineTo(lensX, cy + halfLens)
                    close()
                }
                drawPath(
                    cone,
                    brush = Brush.horizontalGradient(
                        0f to Color.White.copy(alpha = (0.68f * active).coerceAtMost(0.92f)),
                        0.32f to Color(0xFFF3F6FF).copy(alpha = (0.36f * active).coerceAtMost(0.55f)),
                        0.75f to Color(0xFFDCE6F2).copy(alpha = (0.14f * active).coerceAtMost(0.28f)),
                        1f to Color.Transparent,
                        startX = lensX,
                        endX = arcX + 14.dp.toPx(),
                    ),
                )

                // Chromatic prismatic edge glow: cool cyan-blue along top edge (iOS 18 DB3 look)
                val topPrism = Path().apply {
                    moveTo(lensX, cy - halfLens * 0.9f)
                    lineTo(arcX, cy - halfSpread * 1.04f)
                    lineTo(arcX - 8.dp.toPx(), cy - halfSpread * 0.42f)
                    lineTo(lensX, cy - halfLens * 0.25f)
                    close()
                }
                drawPath(
                    topPrism,
                    brush = Brush.horizontalGradient(
                        0f to Color(0xFF7FD4FF).copy(alpha = (0.28f * active).coerceAtMost(0.45f)),
                        0.55f to Color(0xFF66B8FF).copy(alpha = (0.18f * active).coerceAtMost(0.32f)),
                        1f to Color.Transparent,
                        startX = lensX,
                        endX = arcX,
                    ),
                )

                // Chromatic prismatic edge glow: soft warm amber along bottom edge (iOS 18 DB3 look)
                val bottomPrism = Path().apply {
                    moveTo(lensX, cy + halfLens * 0.25f)
                    lineTo(arcX - 8.dp.toPx(), cy + halfSpread * 0.42f)
                    lineTo(arcX, cy + halfSpread * 1.04f)
                    lineTo(lensX, cy + halfLens * 0.9f)
                    close()
                }
                drawPath(
                    bottomPrism,
                    brush = Brush.horizontalGradient(
                        0f to Color(0xFFFFCF75).copy(alpha = (0.26f * active).coerceAtMost(0.42f)),
                        0.55f to Color(0xFFFFB85C).copy(alpha = (0.16f * active).coerceAtMost(0.30f)),
                        1f to Color.Transparent,
                        startX = lensX,
                        endX = arcX,
                    ),
                )

                // Crisp bright white beam front right beside the lens
                drawLine(
                    color = Color.White.copy(alpha = (0.95f * active).coerceAtMost(1f)),
                    start = Offset(lensX + 1.5.dp.toPx(), cy - halfLens * 0.85f),
                    end = Offset(lensX + 1.5.dp.toPx(), cy + halfLens * 0.85f),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Delicate curved beam-guide arc on the right edge (horizontal iOS 18 DB3 style)
            val arcAlpha = if (t.on) 0.58f else 0.22f
            val arcHalfH = (h * 0.30f).coerceAtMost(h * 0.41f)
            val arcPath = Path().apply {
                moveTo(arcX - 2.dp.toPx(), cy - arcHalfH)
                quadraticTo(arcX + 15.dp.toPx(), cy, arcX - 2.dp.toPx(), cy + arcHalfH)
            }
            drawPath(
                arcPath,
                color = Color.White.copy(alpha = arcAlpha),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
            )

            // Tiny sun/brightness icon right above the end of the curved arc
            val sunCenter = Offset(arcX + 6.dp.toPx(), (cy - arcHalfH - 9.dp.toPx()).coerceAtLeast(14.dp.toPx()))
            val sunColor = Color.White.copy(alpha = if (t.on) 0.72f else 0.30f)
            drawCircle(sunColor, radius = 2.6.dp.toPx(), center = sunCenter)
            for (i in 0 until 8) {
                val a = i * (PI.toFloat() / 4f)
                val r1 = 4.2.dp.toPx()
                val r2 = 5.8.dp.toPx()
                drawLine(
                    sunColor,
                    Offset(sunCenter.x + cos(a) * r1, sunCenter.y + sin(a) * r1),
                    Offset(sunCenter.x + cos(a) * r2, sunCenter.y + sin(a) * r2),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Horizontal flashlight silhouette on the left, pointing right
            val bodyColor = if (t.on) Color.White else Color.White.copy(alpha = 0.42f)
            val headLeft = lensX - 13.dp.toPx()
            val handleLeft = headLeft - 24.dp.toPx()
            val headTop = cy - 9.dp.toPx()
            val headBottom = cy + 9.dp.toPx()
            val handleHalf = 5.5.dp.toPx()

            val headPath = Path().apply {
                moveTo(headLeft + 5.dp.toPx(), cy - handleHalf)
                lineTo(headLeft + 10.dp.toPx(), headTop)
                lineTo(lensX - 2.dp.toPx(), headTop)
                lineTo(lensX - 2.dp.toPx(), headBottom)
                lineTo(headLeft + 10.dp.toPx(), headBottom)
                lineTo(headLeft + 5.dp.toPx(), cy + handleHalf)
                close()
            }
            drawPath(headPath, color = bodyColor)
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(handleLeft, cy - handleHalf),
                size = Size(30.dp.toPx(), handleHalf * 2f),
                cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx()),
            )
            // Small power button notch on the handle
            drawRoundRect(
                color = Color(0xFF101216),
                topLeft = Offset(handleLeft + 11.dp.toPx(), cy - 2.dp.toPx()),
                size = Size(7.dp.toPx(), 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
        }

        // Minimal percentage / status label tucked cleanly beneath the flashlight handle
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 22.dp, bottom = 10.dp),
        ) {
            Text(
                label,
                color = Color.White.copy(alpha = if (t.on) 0.62f else 0.36f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium.island,
                maxLines = 1,
            )
        }
    }
}

/** Таймеры Часов и подтверждённая запись: звуковая волна только у диктофона. */
@Composable
private fun ChronoExpanded(c: ChronoInfo, s: IslandSettings) {
    val context = LocalContext.current
    if (c.isRecording) {
        val now = rememberWallNow(1_000, active = c.pausedMs == null)
        val kind = c.recordingKind!!
        fun openRecording() { if (!Controls.send(context, c.open)) Controls.openApp(context, c.pkg) }
        Column {
            Text(if (c.pausedMs != null) "${kind.title} · ${tr("Пауза", "Paused")}" else kind.title,
                color = Tints.Gray, fontSize = 14.sp, modifier = Modifier.clickable { openRecording() })
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (kind == RecordingKind.VOICE) {
                    RecordingWave(Modifier.weight(1f).height(22.dp).semantics { contentDescription = kind.title }, !s.reduceEffects && c.pausedMs == null)
                } else {
                    Icon(kind.icon, kind.title, tint = Tints.Red, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.width(12.dp))
                Text(formatDuration(c.elapsed(now)), color = Tints.Red, fontSize = 22.sp, style = Digits,
                    maxLines = 1, softWrap = false)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically) {
                val action = if (c.pausedMs == null) c.pause else c.resume
                if (action != null) {
                    val label = if (c.pausedMs == null) tr("Приостановить запись", "Pause recording") else tr("Продолжить запись", "Resume recording")
                    RoundButton(if (c.pausedMs == null) Ios.pause else Ios.play,
                        modifier = Modifier.semantics { contentDescription = label }) {
                        if (!Controls.send(context, action)) android.widget.Toast.makeText(context,
                            if (c.pausedMs == null) tr("Не удалось приостановить запись", "Couldn't pause recording")
                            else tr("Не удалось продолжить запись", "Couldn't resume recording"), android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
                if (c.stop != null) {
                    val label = tr("Остановить запись", "Stop recording")
                    Box(Modifier.size(44.dp).clip(CircleShape).border(3.dp, Color.White, CircleShape)
                        .semantics { contentDescription = label }
                        .clickable {
                            if (!Controls.send(context, c.stop)) android.widget.Toast.makeText(context,
                                tr("Не удалось остановить запись", "Couldn't stop recording"), android.widget.Toast.LENGTH_SHORT).show()
                        }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(18.dp).clip(RoundedCornerShape(4.dp)).background(Tints.Red))
                    }
                } else {
                    val label = tr("Открыть приложение", "Open app")
                    RoundButton(Icons.Rounded.OpenInNew, modifier = Modifier.semantics { contentDescription = label }) {
                        openRecording()
                    }
                }
            }
        }
        return
    }
    // «Часы» — с кнопками, как свой таймер; другие приложения с отсчётом — просто время, нажатие открывает их
    if (c.key.startsWith(ClockScreenReader.KEY_PREFIX) || c.pause != null || c.resume != null || ClockApps.isClock(context, c.pkg)) {
        ClockChrono(c)
        return
    }
    val now = rememberWallNow(1_000, active = c.pausedMs == null)
    Row(Modifier.clickable { Controls.openApp(context, c.pkg) }, verticalAlignment = Alignment.CenterVertically) {
        AppIcon(c.icon, 46.dp, Ios.timer, Tints.Orange)
        Spacer(Modifier.width(14.dp))
        Text(c.title, color = Tints.Orange, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(top = 12.dp))
        Spacer(Modifier.width(8.dp))
        Text(formatDuration(c.elapsed(now)), color = Tints.Orange, fontSize = 40.sp,
            style = Digits.copy(fontWeight = FontWeight.Normal.island), maxLines = 1)
    }
}

/**
 * Таймер и секундомер «Часов» — с теми же кнопками, что свои: пауза или продолжить и сброс.
 * Кнопки нажимают кнопки «Часов» (см. ClockControl); нажатие на время открывает приложение.
 */
@Composable
private fun ClockChrono(c: ChronoInfo) {
    val context = LocalContext.current
    val paused = c.pausedMs != null
    val now = rememberWallNow(if (c.countDown) 250 else 100, active = !paused)
    val value = c.elapsed(now)
    val color = if (c.countDown && !paused && value <= 10_000) Tints.Red else Tints.Orange
    Row(verticalAlignment = Alignment.CenterVertically) {
        RoundButton(if (paused) Ios.play else Ios.pause, size = 50.dp, bg = color.copy(alpha = 0.25f), fg = color, iconScale = 0.5f) {
            ClockControl.toggle(context, c)
        }
        Spacer(Modifier.width(12.dp))
        RoundButton(if (c.countDown) Ios.close else Ios.refresh, size = 50.dp, bg = Color.White.copy(alpha = 0.2f),
            iconScale = if (c.countDown) 0.44f else 0.46f) {
            ClockControl.reset(context, c)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).clickable { Controls.openApp(context, c.pkg) }, horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(c.icon, 16.dp, Ios.timer, color)
                Spacer(Modifier.width(5.dp))
                Text(if (paused) tr("Пауза", "Paused") else if (c.countDown) tr("Таймер", "Timer") else tr("Секундомер", "Stopwatch"),
                    color = color, fontSize = 14.sp, maxLines = 1)
            }
            val text = if (c.countDown) formatDuration(value + 999) else formatDuration(value) + ",%d".format((value % 1000) / 100)
            Text(text, color = color, fontSize = 40.sp, style = Digits.copy(fontWeight = FontWeight.Normal.island), maxLines = 1, softWrap = false)
        }
    }
}

/** Волна записи: слева идут красные столбики, справа ждёт пунктир — как у диктофона в острове. */
@Composable
private fun RecordingWave(modifier: Modifier, animate: Boolean) {
    val clock = rememberFxClock(animate)
    Canvas(modifier) {
        val step = 4.dp.toPx()
        val n = (size.width / step).toInt()
        val active = (n * 0.55f).toInt()
        for (i in 0 until n) {
            val x = i * step + step / 2
            if (i < active) {
                val k = 0.25f + 0.75f * abs(sin((i * 0.7f + (if (animate) clock.value % 900 / 900f else 0f) * 6.28f).toDouble())).toFloat()
                val h = size.height * k
                drawLine(Tints.Red, Offset(x, (size.height - h) / 2), Offset(x, (size.height + h) / 2),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            } else {
                drawCircle(Tints.Red.copy(alpha = 0.45f), radius = 1.dp.toPx(), center = Offset(x, size.height / 2))
            }
        }
    }
}

@Composable
private fun ProgressExpanded(p: ProgressInfo, s: IslandSettings) {
    val context = LocalContext.current
    Column(Modifier.clickable { Controls.openApp(context, p.pkg) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(p.icon, 44.dp, p.transferIcon, Tints.Blue)
            Spacer(Modifier.width(14.dp))
            Text(p.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold.island, maxLines = 2,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (!p.indeterminate) {
                Spacer(Modifier.width(8.dp))
                Text("${(p.fraction * 100).toInt()}%", color = Tints.Blue, fontSize = 18.sp, style = Digits)
            }
        }
        Spacer(Modifier.height(14.dp))
        val time = if (p.indeterminate && !s.reduceEffects) rememberFxClock(true) else null
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).drawBehind {
            val radius = CornerRadius(size.height / 2)
            drawRoundRect(Color.White.copy(alpha = 0.15f), cornerRadius = radius)
            val width = size.width * if (p.indeterminate) 0.32f else p.fraction
            val offset = if (time != null) (size.width - width) * pingPong(time.value, 1_000) else 0f
            if (width > 0f) drawRoundRect(Tints.Blue, topLeft = Offset(offset, 0f),
                size = Size(width, size.height), cornerRadius = radius)
        })
        TransferRateDetails(p.transferDetails, s.showNetworkRate)
    }
}

/**
 * Навигатор, такси, доставка — как в ролике: слева круг со стрелкой, справа расстояние крупно, подсказка,
 * время прибытия цветом и маленькая кнопка «Открыть».
 */
@Composable
private fun LiveExpanded(l: LiveInfo) {
    val context = LocalContext.current
    val tint = liveTint(l.kind)
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.padding(top = 4.dp).size(62.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            LiveGlyph(l, 34.dp, tint)
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f).padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (l.distance != null) {
                Text(l.distance, color = Color.White, fontSize = 27.sp, style = Digits.copy(fontWeight = FontWeight.Bold.island), maxLines = 1)
            } else {
                Text(l.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold.island, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (l.text.isNotEmpty()) {
                Text(l.text, color = Tints.Gray, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            val line = l.eta ?: l.sub.takeIf { it.isNotEmpty() }
            if (line != null) {
                Text(line, color = tint, fontSize = 14.sp, style = Digits, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(
                Modifier
                    .padding(top = 6.dp)
                    .clip(CircleShape)
                    .background(tint)
                    .clickable {
                        if (!Controls.send(context, l.open)) Controls.openApp(context, l.pkg)
                        Controls.collapse()
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Ios.navigate, null, tint = Color.Black, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Открыть", "Open"), color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.SemiBold.island)
            }
        }
    }
}

/**
 * Раскрытый пустой остров: часы, заряд и кнопки, которые выбрали в «Поведении» (по умолчанию таймер,
 * секундомер и фонарик). Кнопок нет — только часы и заряд, остров компактный.
 */
@Composable
private fun IdleExpanded(s: IslandSettings, battery: BatteryInfo) {
    val context = LocalContext.current
    val extras by com.akira.island.data.ExtrasRepo.state.collectAsState()
    val locked by IslandBus.locked.collectAsState()
    val now = rememberWallNow(1000)
    val time = DateFormat.getTimeFormat(context).format(Date(now))
    // «Пятница, 24 октября» или «Friday, October 24» — на языке острова
    val pattern = when (Lang.code) {
        "en" -> "EEEE, MMMM d"
        "pt" -> "EEEE, d 'de' MMMM"
        else -> "EEEE, d MMMM"
    }
    val date = SimpleDateFormat(pattern, Lang.locale).format(Date(now))
        .replaceFirstChar { it.titlecase(Lang.locale) }
    val alarm by IslandBus.nextAlarm.collectAsState()
    val weatherInMenu = !extras.briefEnabled && extras.weatherEnabled && extras.weatherCity.isNotBlank() && !locked
    val scroll = rememberScrollState()
    Column(Modifier.verticalScroll(scroll, enabled = scroll.maxValue > 0).testTag("expanded-idle-menu")) {
        if (extras.briefEnabled) {
            BriefPanel(s, extras, battery, now, time, date, alarm)
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(clockText(time, 36.sp), color = Color.White, fontSize = 36.sp, style = Digits)
                Text(date, color = Dim, fontSize = 14.sp)
                // Ближайший будильник в пределах суток — под датой, как на экране блокировки iPhone
                alarm?.takeIf { it.triggerAt - now in 1..86_400_000L }?.let { a ->
                    Row(
                        Modifier.padding(top = 3.dp).clickable { openAlarm(context, a) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Ios.alarm, null, tint = AlarmTint, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(trf("{0} · через {1}", "{0} · in {1}", wakeTime(context, a.triggerAt), durationWords(a.triggerAt - now)),
                            color = AlarmTint, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
            if (battery.level >= 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BatteryGlyph(battery.level, when {
                        battery.charging -> Tints.Green
                        battery.level <= 15 -> Tints.Red
                        else -> Color.White
                    }, Modifier.size(26.dp, 13.dp).testTag("expanded-idle-battery-icon"))
                    Spacer(Modifier.width(4.dp))
                    Text("${battery.level}%", color = Color.White, fontSize = 16.sp, style = Digits)
                }
            }
        }
        if (!extras.briefEnabled) PinnedShortcutRow()
        if (battery.charging) {
            val measurements = listOfNotNull(
                battery.powerWatts?.let { trf("{0} Вт на батарее", "{0} W at battery", String.format(java.util.Locale.ROOT, "%.1f", it)) },
                battery.currentMa?.let { trf("{0} мА", "{0} mA", it.toInt()) },
                battery.remainingMs?.takeIf { it > 0 && (!battery.remainingApproximate || s.adaptiveChargeEta) }?.let {
                    if (battery.remainingApproximate) trf("Примерно до полного заряда: {0}", "Approximately until full: {0}", formatDuration(it))
                    else trf("До полного заряда: {0}", "Until full: {0}", formatDuration(it))
                },
            )
            if (measurements.isNotEmpty()) Text(measurements.joinToString(" · "), color = Dim, fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp))
        }
        if (weatherInMenu) PanelWeather(s, extras, now)
        IdleExtras(s)
        val actions = if (extras.briefEnabled && locked) emptyList() else s.quickActions
        val alarmCreator = s.showAlarmCreator && !locked
        if (actions.isEmpty() && !alarmCreator) return@Column
        Spacer(Modifier.height(if (weatherInMenu) 8.dp else 16.dp))
        val spacing = if (weatherInMenu) 6.dp else 10.dp
        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            if (alarmCreator) PillButton(Ios.alarm, tr("Новый будильник", "New alarm"),
                bg = Tints.Orange.copy(alpha = 0.2f), fg = Tints.Orange, modifier = Modifier.fillMaxWidth(), compact = weatherInMenu) {
                val intent = android.content.Intent(context, com.akira.island.ui.SystemAlarmActivity::class.java)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(intent) }.isSuccess) Controls.collapse()
                else android.widget.Toast.makeText(context, tr("Не удалось открыть редактор будильника", "Could not open the alarm editor"), android.widget.Toast.LENGTH_SHORT).show()
            }
            // Таймер от 1 до 99 минут
            if (QuickAction.TIMER in actions) IdleTimerPicker(s, compact = weatherInMenu)
            // Остальные кнопки — по две в ряд, в порядке из настроек
            actions.filter { it != QuickAction.TIMER }.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                    row.forEach { QuickButton(it, context, Modifier.weight(1f), compact = weatherInMenu) }
                }
            }
        }
    }
}

/** Narrow cards put the start button below the stepper instead of squeezing its text away. */
@Composable
internal fun IdleTimerPicker(s: IslandSettings, compact: Boolean = false) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth < (if (compact) 246.dp else 280.dp) * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val buttonSize = if (compact) 34.dp else 38.dp
        val stepper: @Composable (Modifier) -> Unit = { modifier ->
            Row(modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.08f)).padding(if (compact) 4.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                RoundButton(Ios.remove, size = buttonSize, iconScale = 0.44f) {
                    SettingsRepo.update { copy(timerMinutes = (timerMinutes - 1).coerceAtLeast(1)) }
                }
                Text(trf("{0} мин", "{0} min", s.timerMinutes), color = Color.White, fontSize = 16.sp, style = Digits,
                    maxLines = 1, softWrap = false, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                RoundButton(Ios.add, size = buttonSize, iconScale = 0.44f) {
                    SettingsRepo.update { copy(timerMinutes = (timerMinutes + 1).coerceAtMost(99)) }
                }
            }
        }
        val start: @Composable (Modifier) -> Unit = { modifier ->
            PillButton(Ios.play, tr("Таймер", "Timer"), modifier = modifier, bg = Tints.Orange, fg = Color.Black, compact = compact) {
                Controls.startTimer(s.timerMinutes)
                Controls.expand("timer")
            }
        }
        if (stacked) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            stepper(Modifier.fillMaxWidth())
            start(Modifier.fillMaxWidth())
        } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            stepper(Modifier.weight(1.4f))
            start(Modifier.weight(1f))
        }
    }
}

@Composable
private fun QuickButton(a: QuickAction, context: Context, modifier: Modifier, compact: Boolean) {
    val ringer by IslandBus.ringer.collectAsState()
    val dnd by IslandBus.dnd.collectAsState()
    val icon = when (a) {
        QuickAction.STOPWATCH -> Ios.stopwatch
        QuickAction.FLASHLIGHT -> Ios.flashlight
        QuickAction.SCREENSHOT -> Icons.Rounded.Screenshot
        QuickAction.CAMERA -> Icons.Rounded.PhotoCamera
        QuickAction.LOCK -> Ios.lock
        QuickAction.TIMER -> Ios.timer
        QuickAction.RINGER -> when (ringer) {
            AudioManager.RINGER_MODE_SILENT -> Ios.bellOff
            AudioManager.RINGER_MODE_VIBRATE -> Ios.vibrate
            else -> Ios.bell
        }
        QuickAction.DND -> Ios.moon
    }
    // У «Режима звука» подпись — сам режим; «Не беспокоить» горит, пока включено
    val label = when (a) {
        QuickAction.RINGER -> when (ringer) {
            AudioManager.RINGER_MODE_SILENT -> tr("Без звука", "Silent")
            AudioManager.RINGER_MODE_VIBRATE -> tr("Вибрация", "Vibrate")
            else -> tr("Звонок", "Ring")
        }
        else -> a.short
    }
    val on = a == QuickAction.DND && dnd
    PillButton(icon, label, modifier, bg = if (on) Tints.Purple else Color.White.copy(alpha = 0.14f), compact = compact) {
        when (a) {
            QuickAction.STOPWATCH -> {
                Controls.startStopwatch()
                Controls.expand("stopwatch")
            }
            QuickAction.FLASHLIGHT -> {
                Controls.torchOn()
                Controls.collapse()
            }
            QuickAction.SCREENSHOT -> Controls.screenshot()
            QuickAction.CAMERA -> {
                Controls.collapse()
                Controls.openCamera(context)
            }
            QuickAction.LOCK -> {
                Controls.collapse()
                Controls.lockScreen()
            }
            QuickAction.TIMER -> Controls.startTimer(SettingsRepo.current.timerMinutes)
            QuickAction.RINGER -> Controls.cycleRinger(context)
            QuickAction.DND -> Controls.toggleDnd(context)
        }
    }
}


/** Disc rotation uses the shared screen-aware effects clock and stops on pause/reduced effects. */
@Composable
private fun PlayerArt(m: MediaInfo, s: IslandSettings, modifier: Modifier = Modifier) {
    if (s.vinylArt && s.vinylStyle == VinylStyle.RECORD) {
        BoxWithConstraints(modifier.size(60.dp), contentAlignment = Alignment.Center) {
            VinylRecord(m, s, minOf(maxWidth, maxHeight))
        }
        return
    }
    val rotating = s.vinylArt && m.playing && !s.reduceEffects
    val clock = rememberFxClock(rotating)
    Box(modifier.size(60.dp), contentAlignment = Alignment.Center) {
        Art(m.art, 60.dp, if (s.vinylArt) 30.dp else 14.4.dp,
            Modifier.graphicsLayer { if (s.vinylArt) rotationZ = clock.value % 20_000L / 20_000f * 360f })
        if (s.vinylArt) Box(Modifier.size(8.dp).clip(CircleShape).background(Color.Black))
    }
}

/**
 * Помещается ли текст с basicMarquee: [full] — его полная ширина (basicMarquee меряет без ограничения),
 * [box] — видимая ширина. Читается только при отрисовке, поэтому не вызывает рекомпозиции.
 */
@androidx.compose.runtime.Stable
internal class MarqueeOverflow {
    var full by androidx.compose.runtime.mutableIntStateOf(0)
    var box by androidx.compose.runtime.mutableIntStateOf(0)
    val overflowing: Boolean get() = box > 0 && full > box + 1
    val onTextLayout: (androidx.compose.ui.text.TextLayoutResult) -> Unit = { full = it.size.width }
}

/** Один на текст; сбрасывается при смене текста. */
@Composable
internal fun rememberMarqueeOverflow(text: String): MarqueeOverflow = remember(text) { MarqueeOverflow() }

/**
 * Растворяющиеся края — только когда текст не помещается и бежит строкой: название, которое помещается
 * целиком, видно чётко от края до края. Стоит перед basicMarquee, чтобы мерить видимую ширину.
 */
internal fun Modifier.marqueeFade(overflow: MarqueeOverflow): Modifier = this
    .onSizeChanged { overflow.box = it.width }
    .graphicsLayer { compositingStrategy = if (overflow.overflowing) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
    .drawWithContent {
        drawContent()
        if (overflow.overflowing) {
            drawRect(Brush.horizontalGradient(0f to Color.Transparent, 0.04f to Color.White,
                0.96f to Color.White, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
        }
    }
