package com.akira.island.island

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * «Выравнивать яркие цвета»: насколько приглушить свечение и рамку цвета песни.
 *
 * При той же силе неоновый жёлтый, зелёный или синий светит в разы ярче приглушённого серого:
 * на чёрном острове это выглядит чрезмерно, особенно в маленькой капсуле. Здесь оценивается,
 * насколько «ярким» кажется цвет (светлота и насыщенность), и сила ярких снижается до уровня
 * приглушённого. Приглушённый цвет остаётся как есть (1).
 */
fun glowBalance(color: Color, compact: Boolean): Float {
    val l = color.luminance().coerceIn(0f, 1f)
    val hi = max(color.red, max(color.green, color.blue))
    val lo = min(color.red, min(color.green, color.blue))
    val saturation = if (hi <= 0f) 0f else (hi - lo) / hi
    val vivid = sqrt(l) * (0.6f + 0.4f * saturation)
    val k = (REFERENCE_VIVIDNESS / max(vivid, 0.01f)).coerceIn(MIN_BALANCE, 1f)
    // В капсуле цвет занимает почти всё — яркие цвета приглушаются чуть сильнее
    return if (compact) k.pow(1.25f) else k
}

/** Яркость приглушённого цвета (светлый серо-голубой): ниже этого ничего не трогаем. */
private const val REFERENCE_VIVIDNESS = 0.32f
private const val MIN_BALANCE = 0.4f
