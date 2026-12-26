@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.akira.island.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.akira.island.core.IslandBus
import com.akira.island.core.tr
import com.akira.island.service.IslandBackdropBlur
import com.akira.island.data.*
import com.akira.island.island.PreviewScene
import com.akira.island.ui.*

private val fillColors = listOf(0xFF000000, 0xFF111114, 0xFF1C1C22, 0xFF26233A, 0xFF1A2238, 0xFF102A2A,
    0xFF2B1730, 0xFF3A1A1A, 0xFF2E2A1A, 0xFF3D3D45, 0xFFF2F2F7, 0xFFC6C3F7)
private val lineColors = listOf(0xFF3A3A40, 0xFF8E8E93, 0xFFFFFFFF, 0xFFC6C3F7, 0xFF0A84FF, 0xFF64D2FF,
    0xFF34C759, 0xFFFFD60A, 0xFFFF9F0A, 0xFFFF453A, 0xFFFF2D92, 0xFFBF5AF2)

@Composable
fun ColorsScreen(onBack: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    var card by rememberSaveable { mutableStateOf(false) }
    var scene by rememberSaveable { mutableStateOf(PreviewScene.MUSIC) }
    Page(tr("Цвет и рамка", "Color and border"), onBack, preview = {
        SettingsPreview(card, scene, onScene = { scene = it }, onCardChange = { card = it })
    }) {
        SurfaceSettings(s, card)
        BorderSettings(s, card)
        SectionHeader(tr("Текст и кнопки", "Text and controls"))
        Group {
            GroupToggle(Pos.First, Icons.Rounded.FormatColorText, tr("Свой цвет текста", "Custom text color"),
                null, s.textColorEnabled, color = Tile.Purple) { value -> SettingsRepo.update { copy(textColorEnabled = value) } }
            if (s.textColorEnabled) TextPalette(s.textColor)
            GroupToggle(Pos.Last, Icons.Rounded.TouchApp, tr("Свой цвет кнопок", "Custom control color"),
                tr("Кнопки таймера и других карточек", "Timer and other card controls"), s.actionColorEnabled, color = Tile.Blue) { enabled ->
                card = true
                scene = PreviewScene.TIMER
                SettingsRepo.update { copy(actionColorEnabled = enabled) }
            }
            if (s.actionColorEnabled) Swatches(lineColors.drop(2), s.actionColor) { color ->
                card = true
                scene = PreviewScene.TIMER
                SettingsRepo.update { copy(actionColor = color) }
            }
        }
    }
}

@Composable
private fun SurfaceSettings(s: IslandSettings, card: Boolean) {
    var pickMaterial by rememberSaveable { mutableStateOf(false) }
    val materialTitle = tr("Материал острова", "Island material")
    SectionHeader(tr("Поверхность", "Surface"))
    Group {
        GroupItem(Pos.First, Icons.Rounded.Layers, materialTitle, s.material.title,
            color = Tile.Purple, onClick = { pickMaterial = true }) { Arrow() }
        if (card) GroupToggle(Pos.Middle, Icons.Rounded.FormatColorFill, tr("Своя заливка карточки", "Custom card fill"),
            null, s.expandedColorEnabled, color = Tile.Blue) { value ->
            SettingsRepo.update { copy(expandedColorEnabled = value) }
        }
        if (!card || s.expandedColorEnabled) Swatches(fillColors, if (card) s.expandedColor else s.color) { color ->
            SettingsRepo.update { if (card) copy(expandedColor = color) else copy(color = color) }
        }
        val frostedCard = card && s.material == IslandMaterial.FROSTED
        val opacity = when {
            frostedCard -> s.frostedExpandedOpacity
            s.usesBackdropBlur -> s.glassOpacity
            else -> s.islandOpacity
        }
        GroupSlider(Pos.Middle, Icons.Rounded.Opacity,
            when {
                frostedCard -> tr("Плотность раскрытого стекла", "Expanded frosted opacity")
                s.usesBackdropBlur -> tr("Плотность стекла", "Glass density")
                else -> tr("Непрозрачность заливки", "Fill opacity")
            },
            opacity.toFloat(), if (s.usesBackdropBlur) 40f..100f else 20f..100f, "$opacity%", color = Tile.Teal) { value ->
            SettingsRepo.update {
                when {
                    frostedCard -> copy(frostedExpandedOpacity = value.toInt())
                    usesBackdropBlur -> copy(glassOpacity = value.toInt())
                    else -> copy(islandOpacity = value.toInt())
                }
            }
        }
        if (s.usesBackdropBlur) GlassBlurSettings(s)
        GroupSlider(Pos.Middle, Icons.Rounded.Gradient, tr("Затемнение снизу", "Bottom shading"),
            s.bottomGradient.toFloat(), 0f..80f, "${s.bottomGradient}%", color = Tile.Indigo) { value ->
            SettingsRepo.update { copy(bottomGradient = value.toInt()) }
        }
        GroupToggle(Pos.Last, Icons.Rounded.Tonality, tr("Тень", "Shadow"), null, s.shadow, color = Tile.Gray) { value ->
            SettingsRepo.update { copy(shadow = value) }
        }
    }
    if (pickMaterial) ChoiceDialog(materialTitle, IslandMaterial.entries, s.material, { it.title },
        { value -> SettingsRepo.update { withMaterial(value) } }) { pickMaterial = false }
}

@Composable
private fun GlassBlurSettings(s: IslandSettings) {
    val blurAvailable = rememberBackdropAvailability()
    val blurRejected by IslandBackdropBlur.windowRejected.collectAsState()
    val islandRunning by IslandBus.serviceRunning.collectAsState()
    val strength = s.glassBlurStrength.coerceIn(0, 100)
    Box(Modifier.testTag("glass-blur-strength")) {
        GroupSlider(Pos.Single, Icons.Rounded.BlurOn, tr("Сила размытия", "Blur strength"),
            strength.toFloat(), 0f..100f, "$strength%", color = Tile.Teal) { value ->
            SettingsRepo.update { copy(glassBlurStrength = value.toInt().coerceIn(0, 100)) }
        }
    }
    BlurStrengthPreview(strength, blurAvailable && !s.reduceEffects)
    when {
        s.reduceEffects -> SettingsHint(tr("Размытие отключено режимом уменьшения эффектов.", "Reduce effects turns off blur."))
        blurRejected || !blurAvailable -> SettingsHint(tr("Системное размытие сейчас недоступно.", "System blur is currently unavailable."))
        !islandRunning -> SettingsHint(tr("Размытие на экране появится после включения острова.", "Backdrop blur appears when the island is running."))
    }
}

@Composable
private fun BorderSettings(s: IslandSettings, card: Boolean) {
    val mode = s.borderMode(card)
    SectionHeader(tr("Рамка", "Border"))
    SettingsTabs(if (card) BorderMode.entries else listOf(BorderMode.NONE, BorderMode.CUSTOM), mode, { value ->
        when (value) {
            BorderMode.INHERIT -> tr("Как у капсулы", "Same as capsule")
            BorderMode.NONE -> tr("Без рамки", "No border")
            BorderMode.CUSTOM -> tr("Своя рамка", "Custom border")
        }
    }) { value -> SettingsRepo.update { withBorderMode(card, value) } }
    if (mode != BorderMode.CUSTOM) return

    if (!card) GroupToggle(Pos.Single, Icons.Rounded.Palette, tr("Цвет активности", "Activity color"),
        null, s.outlineFromArt, color = Tile.Purple) { value -> SettingsRepo.update { copy(outlineFromArt = value) } }
    if (card || !s.outlineFromArt) Swatches(lineColors, if (card) s.expandedOutlineColor else s.outlineColor) { color ->
        SettingsRepo.update { if (card) copy(expandedOutlineColor = color) else copy(outlineColor = color) }
    }

    val widths = s.borderWidths(card)
    SettingsTabs(BorderWidths.entries, widths, {
        if (it == BorderWidths.UNIFORM) tr("Одинаковая толщина", "Uniform width") else tr("По сторонам", "Per edge")
    }) { value -> SettingsRepo.update { withBorderWidths(card, value) } }
    Group {
        if (widths == BorderWidths.UNIFORM) {
            val value = (if (card) s.expandedOutlineWidth else s.outlineWidth).coerceIn(0.5f, 6f)
            GroupSlider(Pos.First, Icons.Rounded.LineWeight, tr("Толщина рамки", "Border width"),
                value, 0.5f..6f, formatDp(value) + " dp", color = Tile.Blue) { width ->
                SettingsRepo.update { if (card) copy(expandedOutlineWidth = half(width)) else copy(outlineWidth = half(width)) }
            }
        } else {
            val labels = listOf(tr("Сверху", "Top"), tr("Справа", "Right"), tr("Снизу", "Bottom"), tr("Слева", "Left"))
            val icons = listOf(Icons.Rounded.BorderTop, Icons.Rounded.BorderRight, Icons.Rounded.BorderBottom, Icons.Rounded.BorderLeft)
            s.resolveOutline(card).edges.forEachIndexed { index, value ->
                GroupSlider(if (index == 0) Pos.First else Pos.Middle, icons[index], labels[index], value,
                    0f..6f, formatDp(value) + " dp", color = Tile.Blue) { width ->
                    SettingsRepo.update { edge(card, index, half(width)) }
                }
            }
        }
        val opacity = if (card) s.expandedOutlineOpacity else s.outlineOpacity
        GroupSlider(Pos.Last, Icons.Rounded.Opacity, tr("Непрозрачность рамки", "Border opacity"),
            opacity.toFloat(), 0f..100f, "$opacity%", color = Tile.Gray) { value ->
            SettingsRepo.update { if (card) copy(expandedOutlineOpacity = value.toInt()) else copy(outlineOpacity = value.toInt()) }
        }
    }
}

@Composable
private fun TextPalette(selected: Long) {
    Swatches(lineColors, selected, modifier = Modifier.testTag("text-color-swatches")) { value ->
        SettingsRepo.update { copy(textColor = value) }
    }
    var hex by rememberSaveable(selected) { mutableStateOf("#%06X".format(selected and 0xFFFFFF)) }
    val valid = hex.removePrefix("#").let { it.length == 6 && it.all { digit -> digit in '0'..'9' || digit.lowercaseChar() in 'a'..'f' } }
    OutlinedTextField(hex, { value ->
        hex = value.take(7)
        val raw = hex.removePrefix("#")
        if (raw.length == 6) raw.toLongOrNull(16)?.let { rgb ->
            if (rgb in 0..0xFFFFFF) SettingsRepo.update { copy(textColor = 0xFF000000 or rgb) }
        }
    }, label = { Text("HEX · #RRGGBB") }, isError = hex.isNotEmpty() && !valid,
        singleLine = true, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth())
}

@Composable
private fun rememberBackdropAvailability(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    val manager = remember(context) { context.getSystemService(android.view.WindowManager::class.java) }
    var available by remember(context) { mutableStateOf(android.os.Build.VERSION.SDK_INT >= 31 &&
        runCatching { manager.isCrossWindowBlurEnabled }.getOrDefault(false)) }
    DisposableEffect(manager) {
        val listener = java.util.function.Consumer<Boolean> { available = it }
        var registered = false
        if (android.os.Build.VERSION.SDK_INT >= 31) runCatching {
            manager.addCrossWindowBlurEnabledListener(context.mainExecutor, listener); registered = true
        }
        onDispose {
            if (android.os.Build.VERSION.SDK_INT >= 31 && registered) runCatching { manager.removeCrossWindowBlurEnabledListener(listener) }
        }
    }
    return available
}

@Composable
fun <T> ChoiceStrip(values: List<T>, selected: T, title: (T) -> String, onSelect: (T) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Ui.Card).selectableGroup()) {
        values.forEachIndexed { index, value ->
            val checked = selected == value
            Row(Modifier.fillMaxWidth().background(if (checked) Ui.Primary.copy(alpha = 0.08f) else Color.Transparent)
                .selectable(selected = checked, role = Role.RadioButton, onClick = { onSelect(value) })
                .heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                RadioButton(checked, onClick = null, modifier = Modifier.size(24.dp),
                    colors = RadioButtonDefaults.colors(selectedColor = Ui.Primary, unselectedColor = Ui.Sub))
                Spacer(Modifier.width(12.dp))
                Text(title(value), color = Ui.Text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
            if (index != values.lastIndex) HorizontalDivider(Modifier.padding(start = 52.dp, end = 16.dp), color = Ui.Divider)
        }
    }
}

@Composable
fun SettingsHint(text: String) {
    Text(text, color = Ui.Sub, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 6.dp))
}

private fun half(value: Float) = kotlin.math.round(value * 2) / 2f
private fun IslandSettings.edge(card: Boolean, index: Int, value: Float): IslandSettings = if (card) when (index) {
    0 -> copy(expandedOutlineTopWidth = value); 1 -> copy(expandedOutlineRightWidth = value)
    2 -> copy(expandedOutlineBottomWidth = value); else -> copy(expandedOutlineLeftWidth = value)
} else when (index) {
    0 -> copy(outlineTopWidth = value); 1 -> copy(outlineRightWidth = value)
    2 -> copy(outlineBottomWidth = value); else -> copy(outlineLeftWidth = value)
}
/** Preset swatches share one flat palette and reserve a full touch target for each color. */
@Composable
fun Swatches(colors: List<Long>, selected: Long, modifier: Modifier = Modifier, onPick: (Long) -> Unit) {
    val compact = LocalCompactSettings.current
    val enabled = LocalDisclosureActionsEnabled.current
    var picker by rememberSaveable { mutableStateOf(false) }
    if (picker && enabled) HsvColorPickerDialog(selected, { picker = false }) { color ->
        onPick(color)
        picker = false
    }
    FlowRow(
        modifier.fillMaxWidth()
            .then(if (compact) Modifier else Modifier.clip(RoundedCornerShape(16.dp)).background(Ui.Card).padding(10.dp))
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (c in colors) {
            val color = Color(c)
            val chosen = c == selected
            Box(Modifier.size(48.dp)
                .selectable(chosen, enabled = enabled, role = Role.RadioButton, onClick = { onPick(c) })
                .semantics { contentDescription = "#%06X".format(c and 0xFFFFFF) },
                contentAlignment = Alignment.Center) {
                Box(Modifier.size(if (compact) 32.dp else 38.dp).background(color, CircleShape)
                    .border(if (chosen) 2.dp else 1.dp, if (chosen) Ui.Primary else Ui.Divider, CircleShape),
                    contentAlignment = Alignment.Center) {
                    if (chosen) Icon(Icons.Rounded.Check, null, tint = if (color.luminance() > 0.5f) Color.Black else Color.White,
                        modifier = Modifier.size(19.dp))
                }
            }
        }
        Box(Modifier.size(48.dp).clickable(enabled = enabled, role = Role.Button) { picker = true }.testTag("open-hsv-picker"),
            contentAlignment = Alignment.Center) {
            Box(Modifier.size(if (compact) 32.dp else 38.dp).border(1.dp, Ui.Outline, CircleShape),
                contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Colorize, tr("Выбрать свой цвет", "Choose a custom color"),
                    tint = Ui.Primary, modifier = Modifier.size(19.dp))
            }
        }
    }
}
