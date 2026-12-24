package com.akira.island.island

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.R
import com.akira.island.core.IslandBus
import com.akira.island.core.MediaInfo
import com.akira.island.core.Notice
import com.akira.island.core.NoticeStyle
import com.akira.island.core.tr
import com.akira.island.data.IslandSettings
import com.akira.island.data.LandscapeMode
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Winter-themed song easter egg for “Sweater Weather” by The Neighbourhood.
 * The island breathes with the track, glows in icy blue, and releases drifting snowflakes on the beat.
 * Timing is based on the playback position, so audio capture is never needed.
 */
object Egg {
    /** Approximate visual pulse; the animation follows playback position rather than capturing audio. */
    const val BPM = 124f
    const val BEAT_MS = 60_000f / BPM

    /** Удар: 1 в момент сильной доли, быстро гаснет к следующей */
    val pulse = mutableFloatStateOf(0f)

    /** Насколько всё ярко: тише во вступлении, гаснет на паузе и в конце трека */
    val intensity = mutableFloatStateOf(0f)

    /** Вспышка в начале фразы: 0 — только что, 1 — погасла */
    val flash = mutableFloatStateOf(1f)

    /** Время кадра — по нему слои эффектов перерисовываются, пока летят звёзды */
    val frame = mutableLongStateOf(0L)

    /** На сколько остров подпрыгивает на сильную долю; с «Уменьшить эффекты» — не подпрыгивает */
    internal var bounce = 0.03f

    internal val sparks = ArrayList<Spark>()

    private val LINE get() = "A little winter settled in."

    /** Match the track title and either spelling of the band's name. */
    fun matches(m: MediaInfo): Boolean {
        val title = norm(m.title)
        val artist = norm(m.artist)
        return "sweater weather" in title && ("the neighbourhood" in artist || "the neighborhood" in artist)
    }

    private val nonWord = Regex("[^\\p{L}\\p{N}]+")

    private fun norm(s: String?): String = s.orEmpty().lowercase().replace("&", " and ").replace(nonWord, " ").trim()

    /** Масштаб острова сейчас: он подпрыгивает от верхней середины, как и при раскрытии. */
    fun bump(): Float = 1f + bounce * pulse.floatValue * intensity.floatValue

    /** Где остров виден с учётом подпрыгивания — свечение и звёзды держатся его краёв. */
    internal fun scaled(b: Rect): Rect {
        val k = bump()
        val half = b.width / 2f * k
        return Rect(b.center.x - half, b.top, b.center.x + half, b.top + b.height * k)
    }

    /**
     * Следит за плеером: пока играет та самая песня, включает пасхалку ([IslandBus.egg]) и один раз за трек
     * показывает плашку, как окно диалога из игры. Выключается в «Динамических карточках» → «Пасхалки».
     */
    fun watch(context: Context, scope: CoroutineScope) {
        var announced: String? = null
        scope.launch {
            combine(IslandBus.media, SettingsRepo.state, IslandBus.landscape) { m, s, land ->
                m?.takeIf { s.enabled && s.easterEggs && !(s.landscape == LandscapeMode.HIDE && land) && matches(it) }
            }.collect { m ->
                IslandBus.egg.value = m != null
                if (m == null) {
                    announced = null
                    return@collect
                }
                val id = "${m.pkg}|${m.title}"
                if (m.playing && announced != id) {
                    announced = id
                    IslandBus.post(
                        Notice(
                            title = LINE,
                            caption = m.artist.ifBlank { "The Neighbourhood" },
                            state = m.title,
                            icon = Ios.load(context, R.drawable.ic_snowflake),
                            tint = IceBlue,
                            style = NoticeStyle.EGG,
                            // Строка печатается по букве — плашке нужно время, чтобы её успели прочитать
                            extraMs = 2_000,
                            openPkg = m.pkg,
                        ),
                    )
                }
            }
        }
    }

    internal fun reset() {
        pulse.floatValue = 0f
        intensity.floatValue = 0f
        flash.floatValue = 1f
        sparks.clear()
    }
}

/** Snowflake particle state: position, drift speed, lifetime and rotation. */
internal class Spark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val life: Float,
    val size: Float,
    val color: Color,
    var spin: Float,
    var age: Float = 0f,
)

private val IceBlue = Color(0xFF9CDFFF)
private val SnowWhite = Color(0xFFEAF7FF)
private val DeepIce = Color(0xFF5EB8F2)

/** Скругление острова: капсула — половина высоты, раскрытый — не больше 44 dp. */
private fun DrawScope.cornerOf(b: Rect) = min(b.height / 2f, 44.dp.toPx())

/**
 * Drives the winter scene from playback position. Paused tracks fade out and stop consuming frames.
 */
@Composable
fun EggDriver(body: () -> Rect, s: IslandSettings) {
    val density = LocalDensity.current.density
    val settings by rememberUpdatedState(s)
    LaunchedEffect(Unit) {
        var lastBeat = Long.MIN_VALUE
        var last = 0L
        try {
            while (isActive) {
                if (IslandBus.media.value?.playing != true && Egg.intensity.floatValue < 0.01f && Egg.sparks.isEmpty()) {
                    Egg.reset()
                    IslandBus.media.first { it?.playing == true }
                    last = 0L
                    continue
                }
                withFrameMillis { }
                val now = SystemClock.elapsedRealtime()
                val dt = if (last == 0L) 16f else (now - last).coerceIn(1L, 100L).toFloat()
                last = now
                val reduce = settings.reduceEffects
                Egg.bounce = if (reduce) 0f else 0.03f

                val m = IslandBus.media.value
                val playing = m?.playing == true
                val pos = m?.positionAt(now) ?: 0L
                val beatF = pos / Egg.BEAT_MS
                val beat = floor(beatF).toLong()
                val phase = beatF - beat
                val left = if (m != null && m.durationMs > 0) m.durationMs - pos else Long.MAX_VALUE
                val target = when {
                    !playing -> 0f
                    left < 5_000 -> left / 5_000f
                    else -> 1f
                }
                Egg.intensity.floatValue += (target - Egg.intensity.floatValue) * min(1f, dt / 250f)
                Egg.pulse.floatValue = if (playing) {
                    exp(-phase * 5f) * (if (beat % 4 == 0L) 1f else 0.55f)
                } else {
                    Egg.pulse.floatValue * exp(-dt / 120f)
                }
                Egg.flash.floatValue = min(1f, Egg.flash.floatValue + dt / 700f)

                if (playing && beat != lastBeat && beat >= 0) {
                    val strong = beat % 4 == 0L
                    if (!reduce) {
                        val b = Egg.scaled(body())
                        spawn(b, density, if (strong) 10 else 4)
                        if (beat % 16L == 0L) Egg.flash.floatValue = 0f
                    }
                }
                lastBeat = beat
                step(dt, density)
                Egg.frame.longValue = now
            }
        } finally {
            Egg.reset()
        }
    }
}

/** Snowflakes drift down from the top and sides of the island. */
private fun spawn(b: Rect, px: Float, n: Int) {
    if (b.isEmpty) return
    repeat(n) {
        val x = b.left - 10f.toDpPx(px) + Random.nextFloat() * (b.width + 20f.toDpPx(px))
        val y = b.top - Random.nextFloat() * 12f.toDpPx(px)
        val drift = (Random.nextFloat() - 0.5f) * 0.045f * px
        Egg.sparks += Spark(
            x, y,
            vx = drift,
            vy = (0.025f + Random.nextFloat() * 0.055f) * px,
            life = 1_800f + Random.nextFloat() * 1_400f,
            size = (2f + Random.nextFloat() * 3f) * px,
            color = if (Random.nextFloat() < 0.35f) IceBlue else SnowWhite,
            spin = Random.nextFloat() * 6.28f,
        )
    }
    while (Egg.sparks.size > 120) Egg.sparks.removeAt(0)
}

private fun Float.toDpPx(density: Float) = this * density

/** Звёзды летят, тормозят и чуть падают — одинаково при любой частоте кадров. */
private fun step(dt: Float, px: Float) {
    val drag = exp(-dt / 900f)
    val it = Egg.sparks.iterator()
    while (it.hasNext()) {
        val p = it.next()
        p.age += dt
        if (p.age >= p.life) {
            it.remove()
            continue
        }
        p.x += p.vx * dt
        p.y += p.vy * dt
        p.vx *= drag
        p.vy = p.vy * drag + 0.00008f * px * dt
        p.spin += dt * 0.004f
    }
}

/** Радужное свечение за островом: ореол вспыхивает и расходится на каждую долю. */
@Composable
fun EggGlow(body: () -> Rect) {
    Canvas(Modifier.fillMaxSize()) {
        Egg.frame.longValue
        val raw = body()
        val i = Egg.intensity.floatValue
        if (raw.isEmpty || i < 0.01f) return@Canvas
        val b = Egg.scaled(raw)
        val e = Egg.pulse.floatValue
        val corner = cornerOf(b)
        // Кольца вдвое шире шага и перекрывают друг друга — свечение ровное, без полос
        val gap = 2.2.dp.toPx() * (1f + 0.8f * e)
        val width = gap * 2f
        for (k in 1..10) {
            val grow = k * gap
            val fade = 1f - k / 11f
            drawIslandRect(
                lerp(SnowWhite, DeepIce, k / 10f).copy(alpha = (i * (0.08f + 0.3f * e) * fade * fade).coerceIn(0f, 1f)),
                topLeft = Offset(b.left - grow, b.top - grow),
                size = Size(b.width + grow * 2, b.height + grow * 2),
                corner = corner + grow,
                notch = SettingsRepo.current.notch,
                style = Stroke(width),
            )
        }
    }
}

/** Поверх острова: вспышка новой фразы и разлетающиеся звёзды. */
@Composable
fun EggSparks(body: () -> Rect) {
    Canvas(Modifier.fillMaxSize()) {
        Egg.frame.longValue
        val raw = body()
        val i = Egg.intensity.floatValue
        if (raw.isEmpty || i < 0.01f) return@Canvas
        val f = Egg.flash.floatValue
        if (f < 1f) {
            // Icy blue-white wave rings.
            val b = Egg.scaled(raw)
            val corner = cornerOf(b)
            val width = 4.dp.toPx() * (1f - f) + 1.5f
            val wave = Brush.linearGradient(listOf(SnowWhite, IceBlue, DeepIce, SnowWhite),
                start = Offset(b.left, b.top), end = Offset(b.right, b.bottom))
            for (k in 0..2) {
                val grow = f * 46.dp.toPx() + k * width
                drawIslandRect(
                    wave,
                    topLeft = Offset(b.left - grow, b.top - grow),
                    size = Size(b.width + grow * 2, b.height + grow * 2),
                    corner = corner + grow,
                    notch = SettingsRepo.current.notch,
                    style = Stroke(width),
                    alpha = ((1f - f) * 0.9f * i / (k + 1)).coerceIn(0f, 1f),
                )
            }
        }
        for (p in Egg.sparks) {
            val t = p.age / p.life
            snowflake(Offset(p.x, p.y), p.size * (1f - 0.4f * t), p.spin, p.color.copy(alpha = ((1f - t) * i).coerceIn(0f, 1f)))
        }
    }
}

/** Icy white-blue rim that follows the island contour. */
fun DrawScope.eggRim(corner: Float, notch: Boolean) {
    val i = Egg.intensity.floatValue
    if (i < 0.01f) return
    val e = Egg.pulse.floatValue
    val w = (1.5f + 1.5f * e).dp.toPx()
    drawIslandRect(
        Brush.linearGradient(listOf(SnowWhite, IceBlue, DeepIce, SnowWhite),
            start = Offset.Zero, end = Offset(size.width, size.height)),
        topLeft = Offset(w / 2, w / 2),
        size = Size(size.width - w, size.height - w),
        corner = corner - w / 2,
        notch = notch,
        style = Stroke(w),
        alpha = (i * (0.55f + 0.45f * e)).coerceIn(0f, 1f),
    )
}

/** Six-armed snowflake with tiny branches. */
private fun DrawScope.snowflake(c: Offset, r: Float, rotation: Float, color: Color) {
    for (arm in 0 until 6) {
        val angle = rotation + arm * (PI.toFloat() / 3f)
        val end = Offset(c.x + cos(angle) * r, c.y + sin(angle) * r)
        drawLine(color, c, end, strokeWidth = (r * 0.16f).coerceAtLeast(1f))
        val branch = Offset(c.x + cos(angle) * r * 0.58f, c.y + sin(angle) * r * 0.58f)
        for (side in listOf(-1f, 1f)) {
            val a = angle + side * 0.72f
            val tip = Offset(branch.x - cos(a) * r * 0.28f, branch.y - sin(a) * r * 0.28f)
            drawLine(color, branch, tip, strokeWidth = (r * 0.12f).coerceAtLeast(1f))
        }
    }
}

/** Small snowflake badge that pulses with the track. */
@Composable
fun SnowflakePulse(modifier: Modifier = Modifier) {
    Icon(
        ImageVector.vectorResource(R.drawable.ic_snowflake), null, tint = SnowWhite,
        modifier = modifier.graphicsLayer {
            val k = 1f + 0.16f * Egg.pulse.floatValue
            scaleX = k
            scaleY = k
        },
    )
}

/**
 * Minimalist monochrome upside-down house emblem inspired by The Neighbourhood.
 */
@Composable
private fun NbhdHouseMark(modifier: Modifier = Modifier, tint: Color = Color.White) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = (min(w, h) * 0.11f).coerceAtLeast(1.2f)
        val house = Path().apply {
            // Flat base along the top (upside-down house)
            moveTo(w * 0.22f, h * 0.16f)
            lineTo(w * 0.78f, h * 0.16f)
            lineTo(w * 0.78f, h * 0.56f)
            lineTo(w * 0.50f, h * 0.88f)
            lineTo(w * 0.22f, h * 0.56f)
            close()
        }
        drawPath(house, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Minimal roof-eave wings
        drawLine(tint, Offset(w * 0.10f, h * 0.54f), Offset(w * 0.50f, h * 0.88f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.90f, h * 0.54f), Offset(w * 0.50f, h * 0.88f), strokeWidth = stroke, cap = StrokeCap.Round)
        // Small inverted doorway line
        drawLine(tint.copy(alpha = 0.72f), Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.36f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

/**
 * Monochrome alt-noir banner styled after The Neighbourhood when "Sweater Weather" plays.
 * Tapping opens the player.
 */
@Composable
fun EggBanner(n: Notice, s: IslandSettings) {
    val haptic = rememberHaptic()
    LaunchedEffect(n.id) { haptic() }
    val dim = Color.White.copy(alpha = 0.62f)
    val line = n.title
    var typed by remember(n.id) { mutableIntStateOf(if (s.reduceEffects) line.length else 0) }
    LaunchedEffect(n.id) {
        while (typed < line.length) {
            delay(if (line[typed] in ".,!?") 140L else 30L)
            typed++
        }
    }
    val cardShape = RoundedCornerShape(18.dp)
    Column(Modifier.width(messageWidth(s)).padding(bottom = 14.dp)) {
        Row(
            Modifier.fillMaxWidth().height(s.heightDp.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                NbhdHouseMark(Modifier.size(15.dp), tint = Color.White.copy(alpha = 0.92f))
                Spacer(Modifier.width(6.dp))
                Text(
                    n.caption.orEmpty().uppercase(),
                    color = dim,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(compactGap(s)))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    n.state.orEmpty(),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height((messageTop(s) - s.heightDp.dp).coerceAtLeast(4.dp)))
        Box(
            Modifier
                .padding(horizontal = 14.dp)
                .fillMaxWidth()
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1A1C20), Color(0xFF0A0B0E)),
                    ),
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f)),
                    ),
                    shape = cardShape,
                ),
        ) {
            // Subtle monochrome horizon waves reminiscent of The NBHD's Wiped Out! aesthetic
            Canvas(Modifier.matchParentSize()) {
                val waveColor = Color.White.copy(alpha = 0.06f)
                for (row in 0..2) {
                    val baseY = size.height * (0.68f + row * 0.13f)
                    val path = Path()
                    val steps = 28
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps
                        val x = size.width * t
                        val y = baseY + sin(t * PI.toFloat() * 4f + row * 1.1f) * 3.dp.toPx()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color = waveColor, style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NbhdHouseMark(Modifier.size(20.dp), tint = Color.White.copy(alpha = 0.85f))
                Spacer(Modifier.width(12.dp))
                Text(
                    buildAnnotatedString {
                        append(line.take(typed))
                        withStyle(SpanStyle(color = Color.Transparent)) { append(line.drop(typed)) }
                    },
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
