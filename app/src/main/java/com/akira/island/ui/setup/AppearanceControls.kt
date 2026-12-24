package com.akira.island.ui.setup

import com.akira.island.data.IslandMaterial
import com.akira.island.data.withCalibrationHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.akira.island.core.tr
import com.akira.island.data.IslandSettings
import com.akira.island.data.NewFeature
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.Group
import com.akira.island.ui.GroupStepSlider
import com.akira.island.ui.Pos
import com.akira.island.ui.SectionHeader
import com.akira.island.ui.Tile
import com.akira.island.ui.screens.ChoiceStrip
import com.akira.island.ui.screens.Swatches

@Composable
internal fun MaterialPicker(s: IslandSettings) {
    SectionHeader(tr("Материал острова", "Island material"))
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        IslandMaterial.entries.forEachIndexed { index, material ->
            SegmentedButton(
                selected = s.material == material,
                onClick = { SettingsRepo.update { withMaterial(material) } },
                shape = SegmentedButtonDefaults.itemShape(index, count = IslandMaterial.entries.size),
                label = { Text(when (material) {
                    IslandMaterial.PLAIN -> tr("Обычный", "Solid")
                    IslandMaterial.FROSTED -> tr("Матовое", "Frosted")
                    IslandMaterial.GLASS -> tr("Стекло", "Glass")
                }) },
            )
        }
    }
}

@Composable
internal fun CapsuleSizeControls(s: IslandSettings) {
    Group {
        GroupStepSlider(Pos.First, Icons.Rounded.Straighten, tr("Ширина капсулы", "Capsule width"),
            s.fineWidth ?: s.width * 10, 500..4000, color = Tile.Purple, newFeature = NewFeature.FINE_SIZE) { value ->
            SettingsRepo.update { copy(width = value / 10, fineWidth = value) }
        }
        GroupStepSlider(Pos.Last, Icons.Rounded.Height, tr("Высота капсулы", "Capsule height"),
            s.fineHeight ?: s.height * 10, 180..900, color = Tile.Pink, newFeature = NewFeature.FINE_SIZE) { value ->
            SettingsRepo.update { withCalibrationHeight(value) }
        }
    }
}

@Composable
internal fun SetupStyleDetails(s: IslandSettings) {
    SectionHeader(tr("Форма", "Shape"))
    ChoiceStrip(listOf(true, false), s.cornerRadius < 0, { round ->
        if (round) tr("Капсула", "Capsule") else tr("Скруглённая", "Rounded rectangle")
    }) { round -> SettingsRepo.update { copy(cornerRadius = if (round) -1 else (height / 3).coerceAtLeast(4)) } }
    SectionHeader(tr("Цвет капсулы", "Capsule color"))
    Swatches(listOf(0xFF000000, 0xFF302451, 0xFF163B35, 0xFF4A3020), s.color) { color ->
        SettingsRepo.update { copy(color = color) }
    }
}
