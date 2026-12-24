package com.akira.island.island

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.unit.IntSize
import com.akira.island.data.Elasticity
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandMotionTest {
    private val expanded = IntSize(371, 270)
    private val compact = IntSize(112, 29)

    @Test
    fun collapseNeverShrinksPastTheCompactCapsule() {
        for (style in listOf(ExpandStyle.FRUIT, ExpandStyle.SPRING)) {
            for (speed in listOf(0, 35, 100)) {
                val settings = IslandSettings(expandStyle = style, elasticity = Elasticity.HIGH, durationPercent = speed)
                val close = TargetBasedAnimation(islandSpec(settings, settle = true), IntSize.VectorConverter, expanded, compact)
                for (time in 0L..close.durationNanos step 8_333_333L) {
                    val size = close.getValueFromNanos(time)
                    assertTrue("$style at $speed%: $size at ${time / 1_000_000} ms", size.width >= compact.width && size.height >= compact.height)
                }
                assertEquals(compact, close.getValueFromNanos(close.durationNanos))
            }
        }
    }

    @Test
    fun reversingAnOpeningAnimationKeepsTheCompactCapsuleVisible() {
        val settings = IslandSettings(expandStyle = ExpandStyle.FRUIT, elasticity = Elasticity.HIGH, durationPercent = 35)
        val open = TargetBasedAnimation(islandSpec(settings), IntSize.VectorConverter, compact, expanded)
        for (ms in 16L..open.durationNanos / 1_000_000L step 16L) {
            val reversal = ms * 1_000_000L
            val close = TargetBasedAnimation(
                islandSpec(settings, settle = true), IntSize.VectorConverter,
                open.getValueFromNanos(reversal), compact, open.getVelocityVectorFromNanos(reversal),
            )
            for (time in 0L..close.durationNanos step 8_333_333L) {
                val size = close.getValueFromNanos(time)
                assertTrue("Reversed at ${ms} ms: $size", size.width >= compact.width && size.height >= compact.height)
            }
        }
    }

    @Test
    fun removingTheChargingActivityMidCollapsePreservesTheIdleCapsule() {
        val settings = IslandSettings(expandStyle = ExpandStyle.FRUIT, elasticity = Elasticity.HIGH)
        val settle = islandSpec<IntSize>(settings, settle = true)
        val charging = IntSize(125, 37)
        val close = TargetBasedAnimation(settle, IntSize.VectorConverter, expanded, charging)
        for (ms in 16L..close.durationNanos / 1_000_000L step 16L) {
            val interruption = ms * 1_000_000L
            val idle = TargetBasedAnimation(
                settle, IntSize.VectorConverter, close.getValueFromNanos(interruption),
                compact, close.getVelocityVectorFromNanos(interruption),
            )
            for (time in 0L..idle.durationNanos step 8_333_333L) {
                val size = idle.getValueFromNanos(time)
                assertTrue("Charging ended at ${ms} ms: $size", size.width >= compact.width && size.height >= compact.height)
            }
        }
    }
}
