package com.akira.island.island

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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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
 * Refined, iOS-inspired transparent floating lyrics preview.
 * Zero background box behind the lyrics text, GPU-only word-by-word illumination (no per-word blur stutter),
 * crisp typography below the camera cutout, and an effortless close chip + tap/swipe-anywhere to return.
 */
@Composable
internal fun FloatingLyricsPreview(
    media: MediaInfo,
    lyrics: Lyrics?,
    s: IslandSettings,
    onBounds: (Rect) -> Unit,
    onDismiss: () -> Unit,
) {
    val clock = rememberNowState(if (s.reduceEffects) 140 else 32, active = media.playing)
    val status by IslandBus.lyricsStatus.collectAsState()
    val matched = lyrics?.takeIf { it.key == media.key && it.lines.isNotEmpty() }
    val pos = media.positionAt(clock.value) + 120L
    val lineIndex = if (matched != null && matched.synced) matched.indexAt(pos) else 0
    val lineText = matched?.lines?.getOrNull(lineIndex)?.text?.trim().orEmpty()
    val lineStart = matched?.lines?.getOrNull(lineIndex)?.timeMs ?: 0L
    val lineEnd = if (matched != null && matched.synced && lineIndex >= 0) {
        matched.lines.getOrNull(lineIndex + 1)?.timeMs
            ?: (lineStart + 4_000L).coerceAtMost(media.durationMs.takeIf { it > lineStart } ?: (lineStart + 4_000L))
    } else lineStart + 4_000L
    val nextText = if (matched != null && matched.synced && lineIndex >= 0) {
        matched.lines.getOrNull(lineIndex + 1)?.text?.trim()?.takeIf { it.isNotBlank() }
    } else null

    val topInset = (statusBarHeight() + 8.dp).coerceAtLeast(cameraInset(s) + 4.dp)
    val accent = media.accent.takeUnless { it == Color.Unspecified } ?: Color(0xFFA8C5FF)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topInset, start = 20.dp, end = 20.dp, bottom = 10.dp)
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .pointerInput(Unit) {
                var dy = 0f
                detectVerticalDragGestures(
                    onDragStart = { dy = 0f },
                    onDragEnd = {
                        if (abs(dy) > 22.dp.toPx()) onDismiss()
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
                onClickLabel = tr("Вернуться к острову", "Back to island"),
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
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium.island,
                        textAlign = TextAlign.Center,
                        style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.65f), Offset(0f, 1.5f), 8f)),
                    )
                }
                !matched.synced -> {
                    Text(
                        text = matched.lines.firstOrNull { it.text.isNotBlank() }?.text ?: media.title,
                        color = Color.White,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.SemiBold.island,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.72f), Offset(0f, 2f), 10f)),
                    )
                }
                else -> {
                    AnimatedContent(
                        targetState = Triple(matched.key, lineIndex, lineText.ifBlank { "• • •" }),
                        transitionSpec = {
                            if (s.reduceEffects) {
                                fadeIn(tween(90)) togetherWith fadeOut(tween(90))
                            } else {
                                (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                                    slideInVertically(spring(dampingRatio = 0.80f, stiffness = 420f)) { it / 2 } +
                                    scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.94f)) togetherWith
                                    (fadeOut(tween(150)) +
                                        slideOutVertically(tween(170, easing = FastOutSlowInEasing)) { -it / 2 } +
                                        scaleOut(tween(150), targetScale = 0.95f))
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
                        )
                    }
                    if (nextText != null) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = nextText,
                            color = Color.White.copy(alpha = 0.44f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Normal.island,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1f), 6f)),
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            // Subtle, effortless one-tap return chip so exiting lyrics mode is obvious and instant
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    Ios.close,
                    contentDescription = tr("Закрыть", "Close"),
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(11.dp),
                )
                Text(
                    text = tr("Скрыть", "Hide"),
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium.island,
                    letterSpacing = 0.1.sp,
                )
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
) {
    val words = remember(text) { text.split(Regex("\\s+")).filter { it.isNotEmpty() } }
    if (words.isEmpty()) return

    val rawDuration = (endMs - startMs).coerceAtLeast(260L)
    val duration = (rawDuration * 0.82f).toLong().coerceAtLeast(220L)
    val elapsed = (positionMs - startMs).coerceIn(0L, duration).toFloat()
    val weights = remember(words) { words.map { (it.length.coerceAtLeast(2) + 1.5f) } }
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

    CenteredWordFlow(horizontalGapDp = 5, verticalGapDp = 2) {
        words.forEachIndexed { i, word ->
            val (wStart, wEnd) = wordRanges[i]
            val state = when {
                progress >= wEnd -> 2 // sung
                progress >= wStart -> 1 // active
                else -> 0 // upcoming
            }
            val targetAlpha = when (state) {
                1 -> 1f
                2 -> 0.84f
                else -> 0.38f
            }
            val targetScale = if (reduceEffects) 1f else when (state) {
                1 -> 1.07f
                2 -> 1f
                else -> 0.96f
            }
            val targetLift = if (reduceEffects) 0f else when (state) {
                1 -> -1.8f
                else -> 0f
            }

            val alpha by animateFloatAsState(
                targetAlpha,
                if (reduceEffects) tween(40) else tween(80, easing = FastOutSlowInEasing),
                label = "wAlpha-$i",
            )
            val scale by animateFloatAsState(
                targetScale,
                if (reduceEffects) tween(0) else spring(dampingRatio = 0.62f, stiffness = 620f),
                label = "wScale-$i",
            )
            val lift by animateFloatAsState(
                targetLift,
                if (reduceEffects) tween(0) else spring(dampingRatio = 0.68f, stiffness = 560f),
                label = "wLift-$i",
            )

            val shadow = when (state) {
                1 -> Shadow(accent.copy(alpha = 0.78f), Offset(0f, 0f), 14f)
                else -> Shadow(Color.Black.copy(alpha = 0.68f), Offset(0f, 1.5f), 8f)
            }

            Text(
                text = word,
                color = Color.White,
                fontSize = 17.5.sp,
                fontWeight = if (state == 1) FontWeight.Bold.island else FontWeight.SemiBold.island,
                letterSpacing = (-0.2).sp,
                style = TextStyle(shadow = shadow),
                modifier = Modifier.graphicsLayer {
                    this.alpha = alpha
                    this.scaleX = scale
                    this.scaleY = scale
                    this.translationY = lift.dp.toPx()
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
