package com.akira.island.island

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import kotlin.math.abs

internal val IslandSettings.softExpansion: Boolean
    get() = expandStyle == ExpandStyle.SOFT && !reduceEffects

internal val SoftExpansionEasing = CubicBezierEasing(0.18f, 0f, 0.22f, 1f)

internal fun softExpansionDurationMs(s: IslandSettings, resizing: Boolean): Int =
    if (resizing) animDurationMs(s) else animDurationMs(s) * 3 / 4

internal fun <T> softExpansionSpec(s: IslandSettings, resizing: Boolean = true): FiniteAnimationSpec<T> =
    tween(softExpansionDurationMs(s, resizing), easing = SoftExpansionEasing)

/** Leave room around the calibrated camera. Near an edge, allow the card to grow away from it. */
internal fun softExpansionWidth(available: Int, offset: Int, minimum: Int): Int {
    val symmetric = available - 2 * abs(offset.coerceIn(-available, available))
    return maxOf(symmetric, minOf(available, minimum))
}

/** Nonlinear elastic resistance: small movement tracks the finger, large pulls approach a soft limit. */
internal fun rubberBand(value: Float, limit: Float): Float {
    val bound = limit.coerceAtLeast(1f)
    val distance = abs(value)
    val resisted = bound * (1f - 1f / (1f + distance / bound))
    return kotlin.math.sign(value) * resisted
}

internal fun collapseSwipe(dx: Float, dy: Float, threshold: Float, rotation: Int): Boolean {
    return when (rotation) {
        -90 -> dx > threshold && abs(dx) > abs(dy)
        90 -> dx < -threshold && abs(dx) > abs(dy)
        else -> dy < -threshold && abs(dy) > abs(dx)
    }
}

internal fun screenVerticalGradient(rotation: Int, vararg stops: Pair<Float, Color>): Brush = when (rotation) {
    -90 -> Brush.linearGradient(*stops, start = Offset(Float.POSITIVE_INFINITY, 0f), end = Offset.Zero)
    90 -> Brush.horizontalGradient(*stops)
    else -> Brush.verticalGradient(*stops)
}

internal fun screenToCameraPosition(position: Offset, rotation: Int): Offset = when (rotation) {
    -90 -> Offset(1f - position.y, position.x)
    90 -> Offset(position.y, 1f - position.x)
    else -> position
}

/** Lay out controls in screen axes while the outer surface grows in camera-relative axes. */
internal fun Modifier.uprightSideCard(rotation: Int): Modifier = layout { measurable, constraints ->
    val card = measurable.measure(Constraints(
        minWidth = constraints.minHeight,
        maxWidth = constraints.maxHeight,
        minHeight = constraints.minWidth,
        maxHeight = constraints.maxWidth,
    ))
    layout(card.height, card.width) {
        card.placeWithLayer(
            x = if (rotation < 0) card.height else 0,
            y = if (rotation > 0) card.width else 0,
        ) {
            rotationZ = -rotation.toFloat()
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}
