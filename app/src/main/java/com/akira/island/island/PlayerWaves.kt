package com.akira.island.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun DrawScope.drawPlayerWave(progress: Float, color: Color, dragging: Boolean, timeMs: Long) {
    val end = size.width * progress
    val centerY = size.height / 2f
    val thickness = (if (dragging) 4.dp else 3.dp).toPx()
    drawLine(Color.White.copy(alpha = 0.24f), Offset(end, centerY), Offset(size.width, centerY), thickness, StrokeCap.Round)
    if (end <= 0f) return
    val amplitude = (if (dragging) 1.5.dp else 3.dp).toPx()
    val period = 16.dp.toPx()
    val segments = (end / 2.dp.toPx()).toInt().coerceIn(2, 160)
    val phase = (timeMs % 2_000L).toFloat() / 2_000f
    val wave = Path().apply {
        moveTo(0f, centerY)
        for (i in 1..segments) {
            val x = i * end / segments
            val taper = (minOf(x, end - x) / (period / 4f)).coerceIn(0f, 1f)
            lineTo(x, centerY + sin((x / period + phase) * (2f * Math.PI.toFloat())) * amplitude * taper)
        }
    }
    drawPath(wave, color, style = Stroke(thickness, cap = StrokeCap.Round))
    drawCircle(color, (if (dragging) 4.dp else 3.dp).toPx(), Offset(end, centerY))
}


/** Dimmed artwork for Waves. The normal player gradient and its touch layer can still draw above it. */
@Composable
internal fun wavesArtworkBackdrop(art: ImageBitmap?, animate: Boolean, rotation: Int): Modifier {
    if (art == null) return Modifier
    val change = remember { Animatable(1f) }
    var shown by remember { mutableStateOf(art) }
    var previous by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(art, animate) {
        if (!animate) {
            change.snapTo(1f)
            shown = art
            previous = null
        } else if (shown !== art || change.value < 1f) {
            if (shown !== art) {
                previous = shown
                change.snapTo(0f)
                shown = art
            }
            change.animateTo(1f, tween(340))
            previous = null
        }
    }
    return Modifier.drawWithCache {
        val shade = screenVerticalGradient(rotation,
            0f to Color.Black.copy(alpha = 0.44f),
            0.45f to Color.Black.copy(alpha = 0.69f),
            1f to Color.Black.copy(alpha = 0.90f),
        )
        onDrawBehind {
            if (size.width < 1f || size.height < 1f) return@onDrawBehind
            previous?.let { drawCroppedCover(it, 1f, rotation) }
            drawCroppedCover(shown, change.value, rotation)
            drawRect(shade)
        }
    }
}

private fun DrawScope.drawCroppedCover(art: ImageBitmap, alpha: Float, rotation: Int) {
    val targetWidth = if (rotation == 0) size.width else size.height
    val targetHeight = if (rotation == 0) size.height else size.width
    val scale = maxOf(targetWidth / art.width, targetHeight / art.height)
    val width = (targetWidth / scale).roundToInt().coerceIn(1, art.width)
    val height = (targetHeight / scale).roundToInt().coerceIn(1, art.height)
    rotate(-rotation.toFloat(), pivot = center) {
        translate((size.width - targetWidth) / 2f, (size.height - targetHeight) / 2f) {
            drawImage(art, srcOffset = IntOffset((art.width - width) / 2, (art.height - height) / 2),
                srcSize = IntSize(width, height), dstSize = IntSize(targetWidth.roundToInt(), targetHeight.roundToInt()),
                alpha = alpha * 0.82f)
        }
    }
}
