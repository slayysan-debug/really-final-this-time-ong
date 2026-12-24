@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.akira.island.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.akira.island.core.GlassTilt
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import com.akira.island.core.tr
import com.akira.island.data.SettingsRepo
import com.akira.island.island.Act
import com.akira.island.island.AppearancePreview
import com.akira.island.island.ISLAND_PAD_DP
import com.akira.island.island.softExpansion
import com.akira.island.island.statusBarHeight
import com.akira.island.island.expandedWidth
import com.akira.island.island.IslandType
import com.akira.island.island.PreviewScene
import com.akira.island.ui.LocalCompactSettings
import com.akira.island.ui.SettingsTabs
import com.akira.island.ui.Ui

/** Pinned local examples do not post events or change any live playback/notification state. */
@Composable
fun SettingsPreview(
    card: Boolean = false,
    scene: PreviewScene = PreviewScene.MUSIC,
    onScene: ((PreviewScene) -> Unit)? = null,
    event: Act? = null,
    onExpand: (() -> Unit)? = null,
    eventShown: Boolean = true,
    notificationStyle: Boolean = false,
    twoActivities: Boolean = false,
    respectVisibility: Boolean = false,
    onCardChange: ((Boolean) -> Unit)? = null,
    previewPlacement: Boolean = false,
    previewTitle: String = tr("Живой пример", "Live preview"),
    headerAction: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    hiddenLabel: String = tr("Пример скрыт", "Preview hidden"),
    previewKeyguard: Boolean = false,
    replayKey: Int = 0,
) {
    val s by SettingsRepo.state.collectAsState()
    val compact = LocalCompactSettings.current
    val palette = Ui
    val context = LocalContext.current
    val softPreview = onExpand != null && s.softExpansion
    val fixedViewport = previewPlacement || softPreview
    val dropRoom = if (previewPlacement) (statusBarHeight() + 4.dp - s.topOffsetDp.dp).coerceAtLeast(0.dp) else 0.dp
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    var light by remember { mutableStateOf(GlassTilt.Zero) }
    val lightX by animateFloatAsState(light.x, spring(dampingRatio = 1f, stiffness = 250f), label = "glassLightX")
    val lightY by animateFloatAsState(light.y, spring(dampingRatio = 1f, stiffness = 250f), label = "glassLightY")
    LaunchedEffect(s.liquidGlass, s.reduceEffects) { light = GlassTilt.Zero }
    LaunchedEffect(s) { IslandType.apply(context, s) }
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth().clip(shape)
        .background(Brush.linearGradient(listOf(Ui.PreviewStart, Ui.PreviewEnd)))
        .drawBehind {
            drawRect(Brush.radialGradient(listOf(palette.PreviewLight, Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.05f), radius = size.width * 0.63f))
        }
        .border(1.dp, Ui.PreviewBorder, shape).padding(16.dp)) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(previewTitle, color = Ui.Text, style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterVertically).padding(end = 8.dp))
            if (headerAction != null) {
                Box(Modifier.align(Alignment.CenterVertically)) { headerAction() }
            } else if (onExpand != null) {
                TextButton(onClick = onExpand, modifier = Modifier.align(Alignment.CenterVertically),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                    Text(if (card) tr("Свернуть", "Collapse") else tr("Раскрыть", "Expand"), color = Ui.Primary)
                }
            } else if (onCardChange == null) {
                val label = when {
                    event != null -> tr("Пример события", "Sample event")
                    twoActivities && scene != PreviewScene.IDLE && scene != PreviewScene.MESSAGE -> tr("Музыка + таймер", "Music + timer")
                    card -> tr("Раскрытая карточка", "Expanded card")
                    else -> tr("Капсула", "Capsule")
                }
                Text(label, color = Ui.Sub, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.CenterVertically))
            }
        }
        val previewHeight = when {
            previewPlacement -> 148.dp
            card || softPreview -> if (compact) 128.dp else 155.dp
            else -> if (compact) 62.dp else 85.dp
        }
        Box(Modifier.fillMaxWidth().height(previewHeight), contentAlignment = Alignment.Center) {
            // Preview the real dimensions, then scale down only to fit the sample board.
            if (!eventShown || respectVisibility && scene == PreviewScene.IDLE && s.hideIdle) Text(hiddenLabel, color = Ui.Sub, style = MaterialTheme.typography.bodySmall)
            else Layout(content = {
                key(replayKey) {
                    AppearancePreview(s, card, scene, event, notificationStyle, twoActivities,
                        light = GlassTilt(lightX, lightY),
                        onLight = if (s.liquidGlass && !s.reduceEffects) ({ light = it }) else null,
                        fixedViewport = fixedViewport, previewKeyguard = previewKeyguard)
                }
            }) { measurables, constraints ->
                val max = 600.dp.roundToPx()
                // Keep the camera in the same place and at the same scale throughout the expansion preview.
                val viewport = if (fixedViewport) Constraints.fixed(
                    (expandedWidth(screenWidth, s) + (2 * ISLAND_PAD_DP).dp).roundToPx().coerceIn(1, max),
                    (210.dp * (s.contentScale / 100f) + (s.heightDp + 2 * ISLAND_PAD_DP).dp + dropRoom)
                        .roundToPx().coerceIn(1, max),
                ) else Constraints(maxWidth = max, maxHeight = max)
                val p = measurables.single().measure(viewport)
                val k = minOf(1f, constraints.maxWidth.toFloat() / p.width.coerceAtLeast(1), constraints.maxHeight.toFloat() / p.height.coerceAtLeast(1))
                val w = (p.width * k).toInt().coerceAtLeast(1)
                val h = (p.height * k).toInt().coerceAtLeast(1)
                layout(w, h) { p.placeWithLayer(0, 0) { scaleX = k; scaleY = k; transformOrigin = TransformOrigin(0f, 0f) } }
            }
        }
        if (onScene != null) FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(PreviewScene.IDLE, PreviewScene.MUSIC, PreviewScene.MESSAGE, PreviewScene.TIMER).forEach { candidate ->
                TextButton(onClick = { onScene(candidate) }, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                    Text(when (candidate) {
                        PreviewScene.IDLE -> tr("Часы", "Clock")
                        PreviewScene.MUSIC -> tr("Музыка", "Music")
                        PreviewScene.MESSAGE -> tr("Сообщение", "Message")
                        PreviewScene.TIMER -> tr("Таймер", "Timer")
                        PreviewScene.CHARGING -> tr("Зарядка", "Charging")
                    }, color = if (scene == candidate) Ui.Primary else Ui.Sub,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (scene == candidate) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
        val playerLight = card && scene == PreviewScene.MUSIC && event == null && eventShown && s.playerTouchGlow
        if (footer != null) footer()
        else if (playerLight || s.liquidGlass) Text(
            if (playerLight) tr("Коснитесь плеера или проведите по нему, чтобы сдвинуть свет", "Tap or drag on the player to move the light")
            else if (s.reduceEffects) tr("Статичное стекло: включено «Уменьшить эффекты»", "Static glass: Reduce effects is on")
            else tr("Проведите по стеклу — блики следуют за пальцем", "Drag across the glass to move the reflections"),
            color = Ui.Sub, style = MaterialTheme.typography.bodySmall,
        )
    }
    if (onCardChange != null) SettingsTabs(listOf(false, true), card,
        { if (it) tr("Карточка", "Card") else tr("Капсула", "Capsule") }, onCardChange)
}
