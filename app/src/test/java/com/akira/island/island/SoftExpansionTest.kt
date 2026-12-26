package com.akira.island.island

import androidx.compose.ui.geometry.Offset
import com.akira.island.data.ExpandStyle
import com.akira.island.data.IslandSettings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoftExpansionTest {
    @Test fun previousSmoothSettingRestoresTheReworkedStyle() {
        val settings = Json.decodeFromString<IslandSettings>("""{"expandStyle":"SMOOTH"}""")
        assertEquals(ExpandStyle.SOFT, settings.expandStyle)
        assertTrue(settings.softExpansion)
        assertFalse(settings.copy(reduceEffects = true).softExpansion)
        assertFalse(settings.copy(expandStyle = ExpandStyle.FRUIT).softExpansion)
        assertFalse(settings.copy(expandStyle = ExpandStyle.HYPEROS).softExpansion)
    }

    @Test fun theCurveSlowsNearTheEndWithoutOvershooting() {
        val samples = (0..20).map { SoftExpansionEasing.transform(it / 20f) }
        assertEquals(0f, samples.first(), 0f)
        assertEquals(1f, samples.last(), 0f)
        assertTrue(samples.zipWithNext().all { (a, b) -> b >= a })
        assertTrue(samples[10] > 0.65f)
        assertTrue(samples[20] - samples[19] < samples[10] - samples[9])
    }

    @Test fun cardReplacementIsShorterAndDurationSettingStillApplies() {
        val settings = IslandSettings(durationPercent = 35)
        assertTrue(softExpansionDurationMs(settings, resizing = false) < softExpansionDurationMs(settings, resizing = true))
        assertTrue(softExpansionDurationMs(settings.copy(durationPercent = 75), resizing = true) >
            softExpansionDurationMs(settings, resizing = true))
    }

    @Test fun cameraOffsetReservesSpaceUntilAnEdgeRequiresAsymmetricGrowth() {
        assertEquals(305, softExpansionWidth(369, 32, 240))
        assertEquals(305, softExpansionWidth(369, -32, 240))
        assertEquals(240, softExpansionWidth(369, 150, 240))
        assertEquals(160, softExpansionWidth(160, 30, 240))
    }

    @Test fun collapseSwipeStaysScreenUpWithEitherSideCamera() {
        assertTrue(collapseSwipe(0f, -70f, 36f, 0))
        assertTrue(collapseSwipe(70f, 4f, 36f, -90))
        assertTrue(collapseSwipe(-70f, 4f, 36f, 90))
        assertFalse(collapseSwipe(5f, -70f, 36f, -90))
        assertFalse(collapseSwipe(5f, -70f, 36f, 90))
    }

    @Test fun lowerEdgeOfTheScreenMapsToTheCorrectSurfaceSide() {
        val bottom = Offset(0.5f, 1f)
        assertEquals(Offset(0f, 0.5f), screenToCameraPosition(bottom, -90))
        assertEquals(Offset(1f, 0.5f), screenToCameraPosition(bottom, 90))
        assertEquals(bottom, screenToCameraPosition(bottom, 0))
    }
}
