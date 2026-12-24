package com.akira.island.ui.screens

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.akira.island.data.withCalibrationHeight
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.akira.island.core.IslandBus
import com.akira.island.core.tr
import com.akira.island.data.IslandSettings
import com.akira.island.data.NewFeature
import com.akira.island.data.SettingsRepo
import com.akira.island.island.rememberHaptic
import com.akira.island.ui.Group
import com.akira.island.ui.GroupStepSlider
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.IconAction
import com.akira.island.ui.Page
import com.akira.island.ui.Pos
import com.akira.island.ui.SectionHeader
import com.akira.island.ui.Tile
import com.akira.island.ui.Ui

/**
 * Положение и размер острова: сдвиг по горизонтали, отступ сверху, ширина и высота пустой капсулы.
 * Пока экран открыт, остров на телефоне красный с белым ободком — так видно, где он стоит
 * относительно камеры. «Сохранить» оставляет новые значения, «назад» возвращает прежние.
 */
@Composable
fun SizeScreen(onBack: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    val original = remember { SettingsRepo.current }
    val haptic = rememberHaptic()

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        IslandBus.calibrating.value = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> IslandBus.calibrating.value = true
                Lifecycle.Event.ON_STOP -> IslandBus.calibrating.value = false
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            IslandBus.calibrating.value = false
        }
    }

    val cancel = {
        SettingsRepo.update {
            withPlacement(original)
        }
        onBack()
    }
    BackHandler(onBack = cancel)

    fun set(block: IslandSettings.() -> IslandSettings) = SettingsRepo.update(block)

    Box(Modifier.fillMaxSize()) {
        Page(
            tr("Положение и размер", "Position and size"),
            onBack = cancel,
            action = {
                IconAction(Icons.Rounded.Restore, tr("Сбросить", "Reset")) { set { withPlacement(IslandSettings()) } }
            },
            bottomSpace = 84.dp,
        ) {
            SectionHeader(tr("Положение", "Position"))
            Group {
                // Камера слева или справа — сдвиньте капсулу к ней; широкие плашки всё равно остаются на экране
                GroupStepSlider(
                    Pos.First, Icons.Rounded.SwapHoriz, tr("По горизонтали", "Horizontal"), s.fineOffsetX ?: s.offsetX * 10, -2000..2000,
                    action = tr("Центр", "Center") to { set { copy(offsetX = 0, fineOffsetX = null) } },
                    color = Tile.Blue, newFeature = NewFeature.FINE_POSITION,
                ) { v -> set { copy(offsetX = v / 10, fineOffsetX = v) } }
                GroupStepSlider(Pos.Middle, Icons.Rounded.SwapVert, tr("Отступ сверху", "Top offset"),
                    if (s.notch) s.fineNotchOffsetY ?: s.notchOffsetY * 10 else s.fineOffsetY ?: s.offsetY * 10,
                    if (s.notch) -100..300 else -100..1200, color = Tile.Indigo, newFeature = NewFeature.FINE_POSITION) { v ->
                    set { if (notch) copy(notchOffsetY = v / 10, fineNotchOffsetY = v) else copy(offsetY = v / 10, fineOffsetY = v, sizeCenterRemainder = 0) }
                }
                GroupToggle(
                    Pos.Last, Icons.Rounded.WaterDrop, tr("Как вырез", "Like a notch"),
                    tr("Для камеры-капли: остров прилегает к верху экрана и закрывает вырез",
                        "For a waterdrop camera: the island sits against the top of the screen and covers the notch"),
                    s.notch, color = Tile.Teal,
                ) { v -> set { copy(notch = v) } }
            }
            SectionHeader(tr("Размер", "Size"))
            Group {
                GroupStepSlider(Pos.First, Icons.Rounded.Straighten, tr("Ширина", "Width"), s.fineWidth ?: s.width * 10, 500..4000,
                    color = Tile.Purple, newFeature = NewFeature.FINE_SIZE) { v ->
                    set { copy(width = v / 10, fineWidth = v) }
                }
                GroupStepSlider(Pos.Last, Icons.Rounded.Height, tr("Высота", "Height"), s.fineHeight ?: s.height * 10, 180..900, color = Tile.Pink, newFeature = NewFeature.FINE_SIZE) { v ->
                    set { withCalibrationHeight(v) }
                }
            }
        }

        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
                .shadow(6.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(Ui.Primary)
                .clickable { haptic(); onBack() }
                .padding(horizontal = 24.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Check, null, tint = Ui.OnPrimary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Сохранить", "Save"), color = Ui.OnPrimary, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Всё, что настраивается на этом экране, — из [from]: для «назад» и «Сбросить». */
private fun IslandSettings.withPlacement(from: IslandSettings) =
    copy(offsetX = from.offsetX, offsetY = from.offsetY, notchOffsetY = from.notchOffsetY,
        width = from.width, height = from.height, notch = from.notch,
        sizeCenterRemainder = from.sizeCenterRemainder,
        fineWidth = from.fineWidth, fineHeight = from.fineHeight, fineOffsetX = from.fineOffsetX,
        fineOffsetY = from.fineOffsetY, fineNotchOffsetY = from.fineNotchOffsetY,
        autoCameraFit = from.autoCameraFit)
