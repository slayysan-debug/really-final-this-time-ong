package com.akira.island.island

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.IslandBus
import com.akira.island.core.Lyrics
import com.akira.island.core.LyricsStatus
import com.akira.island.core.MediaInfo
import com.akira.island.core.tr
import com.akira.island.data.IslandSettings
import kotlin.math.abs

/**
 * Transparent top-of-screen live lyrics preview.
 * Hides the capsule and renders synced lyrics word by word directly over the screen
 * with zero background card, smooth blur/scale effects, and a soft text shadow for legibility.
 * Tap or swipe up to dismiss and restore the capsule.
 */
@Composable
internal fun FloatingLyricsPreview(
    media: MediaInfo,
    lyrics: Lyrics?,
    s: IslandSettings,
    onBounds: (Rect) -> Unit,
    onDismiss: () -> Unit,
) {
    val clock = rememberNowState(if (s.reduceEffects) 160 else 32, active = media.playing)
    val status by IslandBus.lyricsStatus.collectAsState()
    val matched = lyrics?.takeIf { it.key == media.key && it.lines.isNotEmpty() }
    val pos = media.positionAt(clock.value) + 120L
    val lineIndex = if (matched != null && matched.synced) matched.indexAt(pos) else 0
    val lineText = matched?.lines?.getOrNull(lineIndex)?.text?.trim().orEmpty()
    val lineStart = matched?.lines?.getOrNull(lineIndex)?.timeMs ?: 0L
    val lineEnd = if (matched != null && matched.synced && lineIndex >= 0) {
        matched.lines.getOrNull(lineIndex + 1)?.timeMs ?: (lineStart + 4_000L).coerceAtMost(media.durationMs.takeIf { it > lineStart } ?: (lineStart + 4_000L))
    } else lineStart + 4_000L
    val nextText = if (matched != null && matched.synced && lineIndex >= 0) {
        matched.lines.getOrNull(lineIndex + 1)?.text?.trim()?.takeIf { it.isNotBlank() }
    } else null

    val topInset = (statusBarHeight() + 8.dp).coerceAtLeast(cameraInset(s) + 4.dp)
    val accent = media.accent.takeUnless { it == Color.Unspecified } ?: Color(0xFFB5CCFF)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topInset, start = 24.dp, end = 24.dp, bottom = 12.dp)
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .pointerInput(Unit) {
                var dy = 0f
                detectVerticalDragGestures(
                    onDragStart = { dy = 0f },
                    onDragEnd = {
                        if (dy < -24.dp.toPx() || abs(dy) > 56.dp.toPx()) onDismiss()
                    },
                    onVerticalDrag = { change, amount ->
                        change.consume()
                        dy += amount
                    },
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = tr("Скрыть текст песни", "Hide lyrics preview"),
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when {
                matched == null -> {
                    val waiting = status?.first == media.key && status?.second == LyricsStatus.LOADING
                    Text(
                        text = if (waiting) tr("Ищу текст песни…", "Looking for lyrics…")
                        else tr("Текст песни не найден", "No lyrics found"),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium.island,
                        textAlign = TextAlign.Center,
                        style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.72f), Offset(0f, 2f), 10f)),
                    )
                }
                !matched.synced -> {
                    Text(
                        text = matched.lines.firstOrNull { it.text.isNotBlank() }?.text ?: media.title,
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold.island,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.75f), Offset(0f, 2f), 12f)),
                    )
                }
                else -> {
                    AnimatedContent(
                        targetState = Triple(matched.key, lineIndex, lineText.ifBlank { "• • •" }),
                        transitionSpec = {
                            if (s.reduceEffects) {
                                fadeIn(tween(100)) togetherWith fadeOut(tween(100))
                            } else {
                                (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                                    slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 2 } +
                                    scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.90f)) togetherWith
                                    (fadeOut(tween(190)) +
                                        slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { -it / 2 } +
                                        scaleOut(tween(200), targetScale = 0.92f))
                            }
                        },
                        label = "floatingLyricLine",
                    ) { (_, _, text) ->
                        WordByWordLyricLine(
                            text = text,
                            positionMs = pos,
                            startMs = lineStart,
                            endMs = lineEnd,
                            accent = accent,
                            reduceEffects = s.reduceEffects,
                            useBlur = s.fxBlur && !s.reduceEffects && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                        )
                    }
                    if (nextText != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = nextText,
                            color = Color.White.copy(alpha = 0.42f),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium.island,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.65f), Offset(0f, 1.5f), 8f)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WordByWordLyricLine(
    text: String,
    positionMs: Long,
    startMs: Long,
    endMs: Long,
    accent: Color,
    reduceEffects: Boolean,
    useBlur: Boolean,
) {
    val words = remember(text) { text.split(Regex("\\s+")).filter { it.isNotEmpty() } }
    if (words.isEmpty()) return

    val rawDuration = (endMs - startMs).coerceAtLeast(260L)
    val duration = (rawDuration * 0.82f).toLong().coerceAtLeast(220L)
    val elapsed = (positionMs - startMs).coerceIn(0L, duration).toFloat()
    val weights = remember(words) {
        words.map { (it.length.coerceAtLeast(2) + 1.5f) }
    }
    val totalWeight = remember(weights) { weights.sum().coerceAtLeast(1f) }
    val progress = (elapsed / duration.toFloat()).coerceIn(0f, 1f)

    var cumulative = 0f
    val wordRanges = remember(weights, totalWeight) {
        weights.map { w ->
            val start = cumulative / totalWeight
            cumulative += w
            val end = cumulative / totalWeight
            start to end
        }
    }

    CenteredWordFlow(horizontalGapDp = 6, verticalGapDp = 3) {
        words.forEachIndexed { i, word ->
            val (wStart, wEnd) = wordRanges[i]
            val state = when {
                progress >= wEnd -> 2 // sung
                progress >= wStart -> 1 // active now
                else -> 0 // upcoming
            }
            val targetAlpha = when (state) {
                1 -> 1f
                2 -> 0.78f
                else -> 0.36f
            }
            val targetScale = if (reduceEffects) 1f else when (state) {
                1 -> 1.09f
                2 -> 1.0f
                else -> 0.94f
            }
            val targetLift = if (reduceEffects) 0f else when (state) {
                1 -> -2.5f
                else -> 0f
            }
            val targetBlurPx = if (!useBlur) 0f else when (state) {
                0 -> 2.8f
                else -> 0f
            }

            val alpha by animateFloatAsState(
                targetAlpha,
                if (reduceEffects) tween(40) else tween(85, easing = FastOutSlowInEasing),
                label = "wAlpha-$i",
            )
            val scale by animateFloatAsState(
                targetScale,
                if (reduceEffects) tween(0) else spring(dampingRatio = 0.65f, stiffness = 620f),
                label = "wScale-$i",
            )
            val lift by animateFloatAsState(
                targetLift,
                if (reduceEffects) tween(0) else spring(dampingRatio = 0.70f, stiffness = 560f),
                label = "wLift-$i",
            )
            val blur by animateFloatAsState(
                targetBlurPx,
                if (reduceEffects) tween(0) else tween(95),
                label = "wBlur-$i",
            )

            val color = when (state) {
                1 -> Color.White
                2 -> Color.White.copy(alpha = 0.92f)
                else -> Color.White.copy(alpha = 0.85f)
            }
            val shadow = when (state) {
                1 -> Shadow(accent.copy(alpha = 0.85f), Offset(0f, 0f), 16f)
                else -> Shadow(Color.Black.copy(alpha = 0.72f), Offset(0f, 2f), 10f)
            }

            Text(
                text = word,
                color = color,
                fontSize = 21.sp,
                fontWeight = if (state == 1) FontWeight.Bold.island else FontWeight.SemiBold.island,
                style = TextStyle(shadow = shadow),
                modifier = Modifier.graphicsLayer {
                    this.alpha = alpha
                    this.scaleX = scale
                    this.scaleY = scale
                    this.translationY = lift.dp.toPx()
                    this.renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blur > 0.35f) {
                        BlurEffect(blur, blur, TileMode.Decal)
                    } else null
                },
            )
        }
    }
}

@Composable
private fun CenteredWordFlow(
    horizontalGapDp: Int,
    verticalGapDp: Int,
    content: @Composable () -> Unit,
) {
    Layout(content = content) { measurables, constraints ->
        val hGap = horizontalGapDp.dp.roundToPx()
        val vGap = verticalGapDp.dp.roundToPx()
        val maxW = constraints.maxWidth
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val lines = mutableListOf<MutableList<androidx.compose.ui.layout.Placeable>>()
        var currentLine = mutableListOf<androidx.compose.ui.layout.Placeable>()
        var currentWidth = 0

        for (p in placeables) {
            val nextW = if (currentLine.isEmpty()) p.width else currentWidth + hGap + p.width
            if (currentLine.isNotEmpty() && nextW > maxW) {
                lines += currentLine
                currentLine = mutableListOf(p)
                currentWidth = p.width
            } else {
                currentLine += p
                currentWidth = nextW
            }
        }
        if (currentLine.isNotEmpty()) lines += currentLine

        val lineHeights = lines.map { line -> line.maxOfOrNull { it.height } ?: 0 }
        val totalHeight = lineHeights.sum() + (lines.size - 1).coerceAtLeast(0) * vGap
        layout(maxW.coerceAtLeast(0), totalHeight.coerceAtLeast(0)) {
            var y = 0
            lines.forEachIndexed { idx, line ->
                val lw = line.sumOf { it.width } + (line.size - 1).coerceAtLeast(0) * hGap
                val lh = lineHeights[idx]
                var x = ((maxW - lw) / 2).coerceAtLeast(0)
                for (p in line) {
                    p.placeRelative(x, y + (lh - p.height) / 2)
                    x += p.width + hGap
                }
                y += lh + vGap
            }
        }
    }
}
