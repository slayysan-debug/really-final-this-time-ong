package com.akira.island.island

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.collectAsState
import com.akira.island.data.IslandSettings
import com.akira.island.service.TrackRhythm
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.akira.island.core.MediaInfo
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val PlayerBackdropDark = Color(0xFF110E18)

internal data class PlayerGradientColors(val main: Color, val highlight: Color)
internal data class PlayerLightTouch(
    val position: Offset = Offset(0.5f, 0.5f),
    val pressed: Boolean = false,
    val releasedAtMs: Long? = null,
) {
    fun release(nowMs: Long): PlayerLightTouch =
        if (pressed) copy(pressed = false, releasedAtMs = nowMs) else this
}

internal fun playerTouchStrength(touch: PlayerLightTouch, nowMs: Long, fadeMs: Int): Float {
    if (touch.pressed) return 1f
    val release = touch.releasedAtMs ?: return 0f
    val remaining = (1f - (nowMs - release).toFloat() / fadeMs).coerceIn(0f, 1f)
    return remaining * remaining * (3f - 2f * remaining)
}

internal fun playerTouchPosition(position: Offset, bounds: IntSize): Offset = Offset(
    (position.x / bounds.width.coerceAtLeast(1)).coerceIn(0f, 1f),
    (position.y / bounds.height.coerceAtLeast(1)).coerceIn(0f, 1f),
)

internal fun playerAmbientPosition(timeMs: Long): Offset {
    val phase = (timeMs % 8_000L) * (2 * PI / 8_000)
    return Offset(0.60f + 0.23f * cos(phase).toFloat(), 0.78f + 0.17f * sin(phase).toFloat())
}

internal fun playerGradientColors(accent: Color, secondary: Color?): PlayerGradientColors {
    val base = accent.takeUnless { it == Color.Unspecified } ?: Color(0xFFC6C3F7)
    val glow = secondary?.takeUnless { it == Color.Unspecified } ?: lerp(base, Color(0xFFFF7594), 0.44f)
    return PlayerGradientColors(darkenForPlayer(base, 0.60f), darkenForPlayer(glow, 0.62f))
}

private fun darkenForPlayer(color: Color, peakLimit: Float): Color {
    val srgb = color.convert(ColorSpaces.Srgb)
    val peak = maxOf(srgb.red, srgb.green, srgb.blue)
    val scale = peakLimit / peak.coerceAtLeast(0.22f)
    val tint = lerp(PlayerBackdropDark, Color(srgb.red * scale, srgb.green * scale, srgb.blue * scale), 0.90f)
    val luminance = tint.luminance()
    if (luminance <= 0.18f) return tint

    // Scale in linear light so vivid colors keep their hue while white playback controls stay legible.
    val linear = tint.convert(ColorSpaces.LinearSrgb)
    val dim = 0.18f / luminance
    return Color(linear.red * dim, linear.green * dim, linear.blue * dim,
        colorSpace = ColorSpaces.LinearSrgb).convert(ColorSpaces.Srgb)
}

/**
 * Painted inside the island, above its fill and below its content and outline.
 * The glass version stays translucent. The cached brushes change only with color or size.
 */
@Composable
internal fun playerGradient(
    media: MediaInfo?,
    glass: Boolean,
    animated: Boolean,
    rotation: Int = 0,
): Modifier {
    val colors = remember(media?.accent, media?.artworkSecondaryAccent) {
        media?.let { playerGradientColors(it.accent, it.artworkSecondaryAccent) }
    }
    val duration = if (colors == null) 170 else 340
    val spec = if (animated) tween<Color>(duration) else snap<Color>()
    val main = animateColorAsState(
        colors?.main?.copy(alpha = if (glass) 0.52f else 0.87f) ?: Color.Transparent,
        spec,
        label = "player gradient",
    )
    val highlight = animateColorAsState(
        colors?.highlight?.copy(alpha = if (glass) 0.40f else 0.78f) ?: Color.Transparent,
        spec,
        label = "player gradient highlight",
    )
    val visible by remember(main, highlight) {
        derivedStateOf { main.value.alpha > 0.001f || highlight.value.alpha > 0.001f }
    }
    if (!visible && colors == null) return Modifier

    val time = rememberFxClock(animated && media?.playing == true)
    return Modifier.drawWithCache {
        val base = main.value
        val glow = highlight.value
        val vertical = screenVerticalGradient(rotation,
            0f to PlayerBackdropDark.copy(alpha = base.alpha * 0.12f),
            0.24f to PlayerBackdropDark.copy(alpha = base.alpha * 0.18f),
            0.54f to base.copy(alpha = base.alpha * 0.58f),
            0.80f to base,
            1f to lerp(base, glow, 0.55f),
        )
        val radius = maxOf(1f, size.width * 0.67f, size.height * 0.65f)
        val halo = Brush.radialGradient(
            0f to glow.copy(alpha = glow.alpha),
            0.55f to glow.copy(alpha = glow.alpha * 0.42f),
            1f to glow.copy(alpha = 0f),
            center = Offset.Zero,
            radius = radius,
        )
        onDrawBehind {
            drawRect(vertical)
            val center = screenToCameraPosition(playerAmbientPosition(time.value), rotation)
            translate(size.width * center.x, size.height * center.y) {
                drawCircle(halo, center = Offset.Zero, radius = radius, alpha = 0.69f)
            }
        }
    }
}


/** Optional animated layers behind the expanded player controls. Beat pulses use catalogued track timing when available. */
@Composable
internal fun Modifier.playerAmbientEffects(media: MediaInfo, settings: IslandSettings): Modifier {
    val active = media.playing && !settings.reduceEffects &&
        (settings.playerBeatPulse || settings.playerSnowfall || settings.playerWaveBackground)
    val time = rememberFxClock(active)
    val rhythmState by TrackRhythm.beats.collectAsState()
    val beats = rhythmState?.takeIf { it.trackKey == media.key }?.positionsMs.orEmpty()
    if (!active) return this
    return drawWithCache {
        val accent = media.artworkSecondaryAccent?.takeUnless { it == Color.Unspecified }
            ?: media.accent.takeUnless { it == Color.Unspecified } ?: Color(0xFF9CCBFF)
        val waveA = Path()
        val waveB = Path()
        onDrawBehind {
            val now = time.value.takeIf { it > 0L } ?: SystemClock.elapsedRealtime()
            val position = media.positionAt(now)
            var pulse = 0f
            if (settings.playerBeatPulse && beats.isNotEmpty()) {
                val previous = beats.lastOrNull { it <= position }
                val next = beats.firstOrNull { it > position }
                if (previous != null) {
                    val interval = ((next ?: previous + 500L) - previous).coerceAtLeast(1L).toFloat()
                    pulse = kotlin.math.exp(-((position - previous) / interval) * 5.2f).coerceIn(0f, 1f)
                }
            }
            if (settings.playerBeatPulse && pulse > 0f) {
                drawRoundRect(accent.copy(alpha = 0.13f + pulse * 0.12f), style = Stroke(width = 1.5.dp.toPx()))
                val radius = size.minDimension * (0.18f + pulse * 0.16f)
                drawCircle(accent.copy(alpha = pulse * 0.055f), radius = radius, center = Offset(size.width * 0.78f, size.height * 0.35f))
            }
            if (settings.playerWaveBackground) {
                val phase = now / 1500f
                val w = size.width
                val h = size.height
                fun flowingWave(path: Path, base: Float, amplitude: Float, speed: Float, offset: Float) {
                    path.reset()
                    val segments = 5
                    val segment = w / segments
                    fun y(x: Float): Float = h * (base + amplitude * sin((x / w * PI * 2.15) + phase * speed + offset).toFloat())
                    path.moveTo(0f, y(0f))
                    for (i in 0 until segments) {
                        val x0 = i * segment
                        val x1 = (i + 1) * segment
                        val dx = segment / 3f
                        path.cubicTo(x0 + dx, y(x0 + dx), x1 - dx, y(x1 - dx), x1, y(x1))
                    }
                }
                flowingWave(waveA, 0.75f, 0.055f, 1f, 0f)
                flowingWave(waveB, 0.82f, 0.045f, -0.72f, 1.25f)
                val waveGlow = Brush.horizontalGradient(
                    listOf(Color.Transparent, accent.copy(alpha = 0.50f), Color.White.copy(alpha = 0.28f), accent.copy(alpha = 0.42f), Color.Transparent)
                )
                drawPath(waveA, waveGlow, style = Stroke(width = 3.8.dp.toPx()))
                drawPath(waveA, accent.copy(alpha = 0.52f), style = Stroke(width = 1.35.dp.toPx()))
                drawPath(waveB, Color.White.copy(alpha = 0.24f), style = Stroke(width = 1.15.dp.toPx()))
                // A soft undercurrent gives the waves depth without obscuring player controls.
                val under = Path().apply {
                    addPath(waveB)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(under, Brush.verticalGradient(listOf(accent.copy(alpha = 0.075f), Color.Transparent), startY = h * 0.78f, endY = h))
            }
            if (settings.playerSnowfall) {
                val phase = now / 1000f
                repeat(22) { index ->
                    val seed = (index * 0.6180339f) % 1f
                    val x = size.width * ((seed + (phase * (0.025f + (index % 4) * 0.004f))) % 1f)
                    val y = size.height * ((seed * 1.7f + phase * (0.12f + (index % 5) * 0.018f)) % 1f)
                    val r = (1.0f + (index % 3) * 0.45f) * density
                    drawCircle(Color(0xFFDCEEFF).copy(alpha = 0.35f + (index % 3) * 0.12f), r, Offset(x, y))
                }
            }
        }
    }
}

/** Draws the local response over the shaded background and underneath playback controls. */
@Composable
internal fun Modifier.playerTouchHighlight(
    media: MediaInfo,
    touch: State<PlayerLightTouch>,
    reduceEffects: Boolean,
): Modifier {
    val accent = media.artworkSecondaryAccent?.takeUnless { it == Color.Unspecified }
        ?: media.accent.takeUnless { it == Color.Unspecified } ?: Color(0xFFC6C3F7)
    return cardTouchHighlight(accent, touch, reduceEffects)
}

@Composable
internal fun Modifier.cardTouchHighlight(
    accent: Color,
    touch: State<PlayerLightTouch>,
    reduceEffects: Boolean,
): Modifier {
    val glow = remember(accent) { darkenForPlayer(lerp(accent, Color(0xFFADA5EE), 0.52f), 0.68f) }
    val fadeMs = if (reduceEffects) 200 else 560
    val releasedAt by remember(touch) { derivedStateOf { touch.value.releasedAtMs } }
    var fading by remember { mutableStateOf(false) }
    LaunchedEffect(releasedAt, fadeMs) {
        fading = releasedAt != null
        if (fading) {
            delay(fadeMs.toLong())
            fading = false
        }
    }
    val frame = rememberFxClock(fading)
    return drawWithCache {
        val radius = maxOf(1f, size.width * 0.56f, size.height * 0.76f)
        val brush = Brush.radialGradient(
            0f to glow.copy(alpha = 0.92f),
            0.42f to glow.copy(alpha = 0.52f),
            1f to glow.copy(alpha = 0f),
            center = Offset.Zero,
            radius = radius,
        )
        onDrawBehind {
            val point = touch.value
            // Use a draw-phase frame read so even a tap completed before recomposition still lights up.
            val now = frame.value.let { SystemClock.uptimeMillis() }
            val strength = playerTouchStrength(point, now, fadeMs)
            if (strength > 0f) {
                translate(size.width * point.position.x, size.height * point.position.y) {
                    drawCircle(brush, center = Offset.Zero, radius = radius, alpha = strength)
                }
            }
        }
    }
}

/** Observe the touch before child recognizers handle it. Buttons, seeking and island swipes retain ownership. */
internal fun Modifier.trackPlayerLight(touch: MutableState<PlayerLightTouch>) = pointerInput(touch) {
    awaitPointerEventScope {
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val finger = event.changes.firstOrNull { it.pressed }
                touch.value = if (finger != null) {
                    PlayerLightTouch(playerTouchPosition(finger.position, size), pressed = true)
                } else {
                    touch.value.release(SystemClock.uptimeMillis())
                }
            }
        } finally {
            touch.value = touch.value.release(SystemClock.uptimeMillis())
        }
    }
}
