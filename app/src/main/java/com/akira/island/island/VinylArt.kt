package com.akira.island.island

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.akira.island.core.IslandBus
import com.akira.island.core.MediaInfo
import com.akira.island.data.IslandSettings
import kotlin.math.min
import kotlin.math.sin

/*
 * Обложка-пластинка.
 *
 *  - «Вращающаяся обложка»: привычная круглая обложка, которая крутится, с отверстием посередине.
 *  - «Виниловая пластинка»: настоящая пластинка — дорожки, обложка как наклейка, отверстие и объёмный
 *    торец. Блик не вращается вместе с диском (как на настоящем проигрывателе: свет неподвижен, а
 *    пластинка идёт под ним) — этот контраст и даёт глубину. С жидким стеклом блик и тень
 *    смещаются при наклоне телефона.
 *
 * В обоих на паузе диск плавно тормозит, а при воспроизведении разгоняется, как проигрыватель.
 */

/**
 * Угол диска. При воспроизведении разгоняется до своей скорости за ~1 с, на паузе тормозит за ~1,6 с.
 * Угол читается только при отрисовке, поэтому вращение не перекомпоновывает плеер.
 */
@Composable
private fun rememberSpin(playing: Boolean, animate: Boolean, periodMs: Float): State<Float> {
    val spinning = playing && animate
    val speed = animateFloatAsState(if (spinning) 1f else 0f,
        tween(if (spinning) 1_000 else 1_600, easing = FastOutSlowInEasing), label = "vinylSpeed")
    val clock = rememberFxClock(animate && (spinning || speed.value > 0.002f))
    val angle = remember { mutableFloatStateOf(0f) }
    val currentSpeed by rememberUpdatedState(speed)
    LaunchedEffect(periodMs) {
        var last = 0L
        snapshotFlow { clock.value }.collect { t ->
            // После паузы часы возвращаются скачком — за раз никогда не продвигаемся больше чем на мгновение
            val dt = if (last == 0L || t <= last) 0L else min(t - last, 100L)
            last = t
            if (dt > 0) angle.floatValue = (angle.floatValue + dt * 360f / periodMs * currentSpeed.value) % 360f
        }
    }
    return angle
}

/** Виниловая пластинка с дорожками, наклейкой, торцом и неподвижным бликом. */
@Composable
internal fun VinylRecord(m: MediaInfo, s: IslandSettings, size: Dp) {
    val angle = rememberSpin(m.playing, !s.reduceEffects, RECORD_PERIOD_MS)
    val tilt = IslandBus.glassTilt.collectAsState()
    val art = m.art
    val labelTint = m.accent
    // Наклейка сменяется на новую обложку плавно, не сбрасывая вращение
    val labelAlpha = remember { Animatable(1f) }
    var previousLabel by remember { mutableStateOf(art) }
    var currentLabel by remember { mutableStateOf(art) }
    LaunchedEffect(art, s.reduceEffects) {
        if (s.reduceEffects) {
            labelAlpha.snapTo(1f)
            currentLabel = art
            previousLabel = art
        } else if (art !== currentLabel || labelAlpha.value < 1f) {
            if (art !== currentLabel) {
                previousLabel = currentLabel
                labelAlpha.snapTo(0f)
                currentLabel = art
            }
            labelAlpha.animateTo(1f, tween(350))
            previousLabel = currentLabel
        }
    }
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2
        val c = center
        val t = if (s.reduceEffects) com.akira.island.core.GlassTilt.Zero else tilt.value
        val label = r * 0.43f

        // Тень под диском: заметна на обложке-фоне в стиле One UI и на стекле
        drawCircle(
            Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent),
                center = c + Offset(t.x * r * 0.10f, r * 0.07f + t.y * r * 0.06f), radius = r * 1.12f),
            radius = r * 1.12f, center = c + Offset(t.x * r * 0.10f, r * 0.07f + t.y * r * 0.06f),
        )

        rotate(angle.value, c) {
            // Винил: почти чёрный, к центру чуть светлее
            drawCircle(Brush.radialGradient(listOf(Color(0xFF232326), Color(0xFF0B0B0C)), c, r), r, c)
            drawGrooves(c, r, label)
            if (labelAlpha.value < 1f) drawLabel(previousLabel, labelTint, c, label)
            drawLabel(currentLabel, labelTint, c, label, alpha = labelAlpha.value)
        }

        // Неподвижный свет над вращающимся диском
        drawSheen(c, r, label, t.x)
        // Торец: темнее к краю (выпуклая форма) и светлая кромка слева вверху
        drawCircle(Brush.radialGradient(0.82f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f), center = c, radius = r), r, c)
        drawArc(Color.White.copy(alpha = 0.22f), startAngle = 195f + t.x * 25f, sweepAngle = 95f, useCenter = false,
            topLeft = c - Offset(r - 0.6.dp.toPx(), r - 0.6.dp.toPx()), size = Size((r - 0.6.dp.toPx()) * 2, (r - 0.6.dp.toPx()) * 2),
            style = Stroke(0.8.dp.toPx()))
        // Центральное отверстие с металлическим ободком
        drawCircle(Color(0xFF050505), r * 0.065f, c)
        drawCircle(Color.White.copy(alpha = 0.28f), r * 0.065f, c, style = Stroke(0.6.dp.toPx()))
    }
}

/** Дорожки: тонкие кольца неровной яркости и два заметных промежутка между песнями. */
private fun DrawScope.drawGrooves(c: Offset, r: Float, label: Float) {
    val inner = label + 1.2.dp.toPx()
    val outer = r - 1.4.dp.toPx()
    val step = 1.1.dp.toPx()
    var radius = inner
    var i = 0
    val hair = 0.5.dp.toPx()
    while (radius < outer) {
        val alpha = 0.03f + 0.045f * (0.5f + 0.5f * sin(i * 2.399f))
        drawCircle(Color.White.copy(alpha = alpha), radius, c, style = Stroke(hair))
        radius += step
        i++
    }
    for (f in listOf(0.38f, 0.7f)) {
        val gap = inner + (outer - inner) * f
        drawCircle(Color.Black.copy(alpha = 0.7f), gap, c, style = Stroke(1.3.dp.toPx()))
        drawCircle(Color.White.copy(alpha = 0.10f), gap + 0.9.dp.toPx(), c, style = Stroke(hair))
    }
    // Гладкая полоса у внешнего края, как «lead-in» у пластинки
    drawCircle(Color(0xFF151517), r - 0.7.dp.toPx(), c, style = Stroke(1.4.dp.toPx()))
}

/** Наклейка: обложка, вырезанная кругом; без обложки — цвет песни. */
private fun DrawScope.drawLabel(art: ImageBitmap?, tint: Color, c: Offset, label: Float, alpha: Float = 1f) {
    val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, label)) }
    clipPath(circle) {
        if (art != null) {
            val side = min(art.width, art.height)
            drawImage(
                art,
                srcOffset = IntOffset((art.width - side) / 2, (art.height - side) / 2),
                srcSize = IntSize(side, side),
                dstOffset = IntOffset((c.x - label).toInt(), (c.y - label).toInt()),
                dstSize = IntSize((label * 2).toInt() + 1, (label * 2).toInt() + 1),
                alpha = alpha,
            )
        } else {
            drawCircle(Brush.radialGradient(listOf(tint, tint.copy(alpha = 0.6f)), c, label), label, c, alpha = alpha)
        }
        // Наклейка — глянцевая бумага: немного блика и утопленный край
        drawCircle(Brush.radialGradient(0.75f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.35f), center = c, radius = label), label, c)
    }
    drawCircle(Color.Black.copy(alpha = 0.6f), label, c, style = Stroke(0.9.dp.toPx()))
}

/**
 * Блик «бабочкой», как у винила: два встречных луча на дорожках и один совсем мягкий на наклейке.
 * Наклоняется вместе с телефоном ([tiltX]).
 */
private fun DrawScope.drawSheen(c: Offset, r: Float, label: Float, tiltX: Float) {
    val a = tiltX * 40f
    val sweep = Brush.sweepGradient(
        0.00f to Color.Transparent,
        0.07f to Color.White.copy(alpha = 0.28f),
        0.14f to Color.Transparent,
        0.50f to Color.Transparent,
        0.57f to Color.White.copy(alpha = 0.22f),
        0.64f to Color.Transparent,
        1.00f to Color.Transparent,
        center = c,
    )
    rotate(30f + a, c) {
        val ring = (r - label) / 2
        drawCircle(sweep, label + ring, c, style = Stroke(r - label))
        drawCircle(sweep, label, c, alpha = 0.35f)
    }
}

/** Один оборот: классическая обложка — медленно, пластинка — быстрее, чтобы было видно, что крутится. */
private const val RECORD_PERIOD_MS = 7_000f
