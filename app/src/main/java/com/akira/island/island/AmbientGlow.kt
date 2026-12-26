package com.akira.island.island

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import kotlin.math.pow
import kotlin.math.roundToInt

/*
 * Свечение Ambient, как режим Ambient в YouTube: вместо одного цвета обложка растягивается вокруг
 * острова и размывается. Левый край обложки красит левую сторону свечения, правый — правую,
 * верхний — верх, нижний — низ.
 *
 * Обложка сжимается в маленькую сетку цветов (AMBIENT_GRID × AMBIENT_GRID) и растягивается с билинейной
 * фильтрацией — так она размыта бесплатно. Затухание наружу такое же, как у одноцветного свечения
 * (сила, дальность и мягкость), так что все настройки продолжают действовать.
 */

internal const val AMBIENT_GRID = 6

/**
 * Цвета обложки в сетке AMBIENT_GRID × AMBIENT_GRID, подготовленные, чтобы светиться на чёрном: чуть
 * насыщеннее и никогда не слишком тёмные (чёрная зона не выглядела бы свечением).
 */
internal fun ambientColors(art: ImageBitmap): IntArray? = runCatching {
    val src = art.asAndroidBitmap().let { if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it }
    val sample = AMBIENT_GRID * 8
    val small = Bitmap.createScaledBitmap(src, sample, sample, true)
    val px = IntArray(sample * sample).also { small.getPixels(it, 0, sample, 0, 0, sample, sample) }
    val out = IntArray(AMBIENT_GRID * AMBIENT_GRID)
    val hsv = FloatArray(3)
    for (gy in 0 until AMBIENT_GRID) for (gx in 0 until AMBIENT_GRID) {
        // Настоящее среднее каждого блока 8×8: цвет этой зоны обложки, а не случайный пиксель
        var r = 0; var g = 0; var b = 0
        for (y in gy * 8 until gy * 8 + 8) for (x in gx * 8 until gx * 8 + 8) {
            val c = px[y * sample + x]
            r += (c shr 16) and 255; g += (c shr 8) and 255; b += c and 255
        }
        android.graphics.Color.RGBToHSV(r / 64, g / 64, b / 64, hsv)
        hsv[1] = (hsv[1] * 1.25f).coerceAtMost(1f)
        hsv[2] = 0.45f + 0.55f * hsv[2]
        out[gy * AMBIENT_GRID + gx] = android.graphics.Color.HSVToColor(hsv)
    }
    out
}.getOrNull()

/**
 * Мягкая сетка AMBIENT_GRID × AMBIENT_GRID вокруг одного базового цвета — для активностей без обложки
 * чтобы свечение работало и без обложки.
 */
internal fun ambientColorsFromTint(argb: Int): IntArray {
    val base = FloatArray(3)
    android.graphics.Color.colorToHSV(argb, base)
    val out = IntArray(AMBIENT_GRID * AMBIENT_GRID)
    val hsv = FloatArray(3)
    val max = (AMBIENT_GRID - 1).toFloat()
    for (gy in 0 until AMBIENT_GRID) for (gx in 0 until AMBIENT_GRID) {
        val nx = gx / max - 0.5f
        val ny = gy / max - 0.5f
        hsv[0] = (base[0] + nx * 24f - ny * 16f + 360f) % 360f
        hsv[1] = (base[1] * (0.88f + 0.24f * (0.5f - ny))).coerceIn(0f, 1f)
        hsv[2] = (0.45f + 0.55f * base[2] * (0.85f + 0.25f * (0.5f - nx))).coerceIn(0.42f, 1f)
        out[gy * AMBIENT_GRID + gx] = android.graphics.Color.HSVToColor(hsv)
    }
    return out
}

/** Цвета, которые видны сейчас, и переход к цветам новой песни ([progress] от 0 до 1). */
@Stable
class AmbientGlow {
    private val count = AMBIENT_GRID * AMBIENT_GRID
    private val bitmap: Bitmap = Bitmap.createBitmap(AMBIENT_GRID, AMBIENT_GRID, Bitmap.Config.ARGB_8888)
    private val shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    private val matrix = android.graphics.Matrix()
    private var from: IntArray? = null
    private var to: IntArray? = null
    private val mixed = IntArray(count)
    private var applied = -1f

    /** Читается при отрисовке: анимация перерисовывает свечение, не перекомпоновывая остров. */
    var progress by mutableFloatStateOf(1f)

    var ready by mutableStateOf(false)
        private set

    /** Переходит к цветам другой обложки, начиная с того, что видно прямо сейчас. */
    fun retarget(colors: IntArray) {
        val current = to
        from = if (current == null) colors else mix(progress).copyOf()
        to = colors
        progress = 0f
        applied = -1f
        ready = true
    }

    private fun mix(t: Float): IntArray {
        val a = from ?: return to ?: mixed
        val b = to ?: return a
        val k = t.coerceIn(0f, 1f)
        for (i in 0 until count) {
            val ca = a[i]; val cb = b[i]
            fun ch(shift: Int) = (((ca shr shift) and 255) + (((cb shr shift) and 255) - ((ca shr shift) and 255)) * k).roundToInt()
            mixed[i] = (255 shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
        return mixed
    }

    private fun refresh() {
        val t = progress
        if (t != applied) {
            bitmap.setPixels(mix(t), 0, AMBIENT_GRID, 0, 0, AMBIENT_GRID, AMBIENT_GRID)
            applied = t
        }
    }

    // Переиспользуем обёртки кистей, чтобы не создавать их на каждом кадре
    private val glowBrush = object : ShaderBrush() {
        override fun createShader(size: Size): Shader = shader
    }
    internal val scratchPath = Path()

    /** Кисть, растягивающая сетку на область свечения (от -reach до размера + reach). */
    fun brush(size: Size, reach: Float): ShaderBrush {
        refresh()
        matrix.setScale((size.width + 2 * reach) / AMBIENT_GRID, (size.height + 2 * reach) / AMBIENT_GRID)
        matrix.postTranslate(-reach, -reach)
        shader.setLocalMatrix(matrix)
        return glowBrush
    }
}

/**
 * Свечение Ambient: те же кольца, что и у одноцветного (та же сила, дальность и мягкость), но закрашенные
 * растянутой и размытой обложкой вместо одного цвета.
 */
internal fun DrawScope.ambientIslandGlow(
    glow: AmbientGlow,
    alpha: Float,
    corner: Float,
    notch: Boolean,
    strength: Float,
    spread: Dp,
    softness: Int,
) {
    val reach = spread.toPx()
    if (reach <= 0f || alpha <= 0f || strength <= 0f || !glow.ready) return
    val peak = (1f - 0.94f.pow(20f * strength.coerceIn(0f, 1f))) * alpha.coerceIn(0f, 1f)
    val rings = (spread.value / 1.25f).roundToInt().coerceIn(10, 32)
    val falloff = 2f.pow((50 - softness.coerceIn(0, 100)) / 25f)
    fun target(k: Int) = if (k > rings) 0f else peak * (1f - (k - 1f) / rings).pow(falloff)
    val brush = glow.brush(size, reach)
    val path = glow.scratchPath
    for (k in 1..rings) {
        val ring = 1f - (1f - target(k)) / (1f - target(k + 1))
        if (ring <= 0.001f) continue
        val d = reach * k / rings
        val w = size.width + 2 * d
        val h = size.height + 2 * d
        val r = (corner + d).coerceIn(0f, minOf(w, h) * 0.5f)
        if (!notch) {
            drawRoundRect(brush, topLeft = Offset(-d, -d), size = Size(w, h), cornerRadius = CornerRadius(r, r), alpha = ring)
        } else {
            path.rewind()
            path.addRoundRect(RoundRect(-d, -d, -d + w, -d + h, CornerRadius.Zero, CornerRadius.Zero, CornerRadius(r, r), CornerRadius(r, r)))
            drawPath(path, brush, alpha = ring)
        }
    }
}
