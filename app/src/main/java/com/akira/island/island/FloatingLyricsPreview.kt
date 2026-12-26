package com.akira.island.island

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.core.IslandBus
import com.akira.island.core.LyricWord
import com.akira.island.core.Lyrics
import com.akira.island.core.LyricsStatus
import com.akira.island.core.MediaInfo
import com.akira.island.data.IslandSettings
import kotlin.math.abs

@Composable
internal fun FloatingLyricsPreview(
    media: MediaInfo,
    lyrics: Lyrics?,
    s: IslandSettings,
    onBounds: (Rect) -> Unit,
    onDismiss: () -> Unit,
) {
    // 40ms (25Hz) keeps CPU/GPU cool while gradient fill looks smooth at 60/120Hz
    val clock = rememberNowState(if (s.reduceEffects) 120 else 40, active = media.playing)
    val status by IslandBus.lyricsStatus.collectAsState()
    val latestDismiss by rememberUpdatedState(onDismiss)
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val matched = lyrics?.takeIf { it.key == media.key && it.lines.isNotEmpty() }
    val pos = media.positionAt(clock.value) + s.lyricsOffsetMs.toLong()
    val lineIndex = if (matched != null && matched.synced) matched.indexAt(pos) else 0
    val line = matched?.lines?.getOrNull(lineIndex)
    val lineText = line?.text?.trim().orEmpty()
    val lineStart = line?.timeMs ?: 0L
    val lineEnd = if (matched != null && matched.synced && lineIndex >= 0) {
        matched.lines.getOrNull(lineIndex + 1)?.timeMs
            ?: (lineStart + 4_000L).coerceAtMost(media.durationMs.takeIf { it > lineStart } ?: (lineStart + 4_000L))
    } else lineStart + 4_000L

    val topInset = if (isLandscape) 10.dp else (statusBarHeight() + 8.dp).coerceAtLeast(cameraInset(s) + 4.dp)
    val sidePad = if (isLandscape) 64.dp else 20.dp
    val accent = media.accent.takeUnless { it == Color.Unspecified } ?: Color(0xFFA8C5FF)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (isLandscape) 44.dp else 64.dp)
            .padding(top = topInset, start = sidePad, end = sidePad, bottom = 14.dp)
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .pointerInput(Unit) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var dismissed = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (!dismissed) {
                                change.consume()
                                latestDismiss()
                            }
                            break
                        }
                        val dy = change.position.y - down.position.y
                        val dx = change.position.x - down.position.x
                        if (abs(dy) > 18.dp.toPx() || (abs(dx) > 52.dp.toPx() && abs(dy) > slop)) {
                            dismissed = true
                            change.consume()
                            latestDismiss()
                            break
                        }
                    }
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        when {
            matched == null -> {
                val waiting = status?.first == media.key && status?.second == LyricsStatus.LOADING
                Text(
                    text = if (waiting) "Looking for lyrics…" else "No lyrics found",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = if (isLandscape) 13.5.sp else 15.sp,
                    fontWeight = FontWeight.Medium.island,
                    textAlign = TextAlign.Center,
                    style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.65f), Offset(0f, 1.5f), 8f)),
                )
            }
            !matched.synced -> {
                Text(
                    text = matched.lines.firstOrNull { it.text.isNotBlank() }?.text ?: media.title,
                    color = Color.White,
                    fontSize = if (isLandscape) 14.sp else 16.sp,
                    fontWeight = FontWeight.SemiBold.island,
                    textAlign = TextAlign.Center,
                    maxLines = if (isLandscape) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.72f), Offset(0f, 2f), 10f)),
                )
            }
            else -> {
                AnimatedContent(
                    targetState = Triple(matched.key, lineIndex, lineText.ifBlank { "• • •" }),
                    transitionSpec = {
                        if (!s.lyricsFadeEnabled || s.reduceEffects) {
                            fadeIn(tween(60)) togetherWith fadeOut(tween(50))
                        } else {
                            (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 3 }) togetherWith
                                (fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                    slideOutVertically(tween(150, easing = FastOutSlowInEasing)) { -it / 3 })
                        }
                    },
                    label = "floatingLyricLine",
                ) { (_, _, text) ->
                    ProgressiveKaraokeLine(
                        text = text,
                        timedWords = line?.words.orEmpty(),
                        positionMs = pos,
                        startMs = lineStart,
                        endMs = lineEnd,
                        accent = accent,
                        fontSizeSp = if (isLandscape) 15.5f else 18f,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressiveKaraokeLine(
    text: String,
    timedWords: List<LyricWord>,
    positionMs: Long,
    startMs: Long,
    endMs: Long,
    accent: Color,
    fontSizeSp: Float,
) {
    val useTimed = timedWords.isNotEmpty()
    val words = remember(text, timedWords) {
        if (useTimed) timedWords.map { it.text }
        else text.split(Regex("\\s+")).filter { it.isNotEmpty() }
    }
    if (words.isEmpty()) return

    val rawSpan = (endMs - startMs).coerceAtLeast(360L)
    val totalChars = remember(words) { words.sumOf { it.length } }
    val naturalCap = (totalChars * 155L + words.size * 120L).coerceIn(1_200L, 6_000L)
    val effectiveSpan = if (useTimed) rawSpan else rawSpan.coerceAtMost(naturalCap)
    val effectiveEnd = startMs + effectiveSpan
    val elapsed = (positionMs - startMs).coerceIn(0L, effectiveSpan).toFloat()
    val progress = (elapsed / effectiveSpan.toFloat()).coerceIn(0f, 1f)

    val wordRanges = remember(words, timedWords, startMs, effectiveEnd) {
        if (useTimed) {
            val total = (effectiveEnd - startMs).coerceAtLeast(1L).toFloat()
            timedWords.indices.map { i ->
                val ws = timedWords[i].timeMs
                val we = timedWords.getOrNull(i + 1)?.timeMs ?: effectiveEnd
                ((ws - startMs) / total).coerceIn(0f, 1f) to ((we - startMs) / total).coerceIn(0.01f, 1f)
            }
        } else {
            val weights = words.map { w ->
                val punctBonus = if (w.endsWith(',') || w.endsWith(';') || w.endsWith('.')) 1.4f else 0f
                w.length.coerceAtLeast(2).toFloat() + 1.0f + punctBonus
            }
            val totalWeight = weights.sum().coerceAtLeast(1f)
            var acc = 0f
            weights.map { w ->
                val a = acc / totalWeight
                acc += w
                val b = acc / totalWeight
                a to b
            }
        }
    }

    val visibleCount = remember(words, wordRanges, progress) {
        var count = 1
        for (i in wordRanges.indices) {
            if (progress >= wordRanges[i].first) count = i + 1
        }
        count.coerceIn(1, words.size)
    }

    val calmShadow = remember { Shadow(Color.Black.copy(alpha = 0.65f), Offset(0f, 1.5f), 8f) }
    val activeShadow = remember(accent) { Shadow(accent.copy(alpha = 0.65f), Offset(0f, 0f), 10f) }
    val softPast = Color.White.copy(alpha = 0.62f)
    val dimUnfilled = Color.White.copy(alpha = 0.28f)

    CenteredWordFlow(horizontalGapDp = 5, verticalGapDp = 2) {
        for (i in 0 until visibleCount) {
            val word = words[i]
            val (wStart, wEnd) = wordRanges[i]
            val isActive = i == visibleCount - 1 && progress < 1f
            val wordSpan = (wEnd - wStart).coerceAtLeast(0.0001f)
            val wordFill = ((progress - wStart) / wordSpan).coerceIn(0f, 1f)

            if (isActive) {
                val lead = (wordFill - 0.05f).coerceIn(0f, 1f)
                val edge = (wordFill + 0.07f).coerceIn(0.01f, 1f)
                val brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0f to Color.White,
                        lead to Color.White,
                        wordFill.coerceIn(lead, edge) to lerp(Color.White, accent, 0.35f),
                        edge to dimUnfilled,
                        1f to dimUnfilled,
                    ),
                )
                Text(
                    text = word,
                    fontSize = (fontSizeSp + 0.6f).sp,
                    fontWeight = FontWeight.Bold.island,
                    letterSpacing = (-0.2).sp,
                    style = TextStyle(brush = brush, shadow = activeShadow),
                )
            } else {
                Text(
                    text = word,
                    color = softPast,
                    fontSize = fontSizeSp.sp,
                    fontWeight = FontWeight.SemiBold.island,
                    letterSpacing = (-0.2).sp,
                    style = TextStyle(shadow = calmShadow),
                )
            }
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
