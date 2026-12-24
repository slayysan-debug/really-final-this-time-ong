package com.akira.island.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FeatureDiscoveryDeviceTest {
    @Test
    fun acknowledgementsPersistIndependentlyAndDoNotHideOtherFeatures() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = context.getSharedPreferences("feature_discovery_test", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        try {
            val discovery = FeatureDiscovery().apply { load(preferences) }
            assertTrue(discovery.seen.value.isEmpty())

            discovery.acknowledge(NewFeature.SOFT_EXPANSION)
            assertFalse(NewFeature.HYPEROS_EXPANSION.name in discovery.seen.value)
            discovery.acknowledge(NewFeature.WIFI_EVENT)
            discovery.acknowledge(NewFeature.SOFT_EXPANSION)

            val reopened = FeatureDiscovery().apply { load(preferences) }
            assertEquals(
                setOf(NewFeature.SOFT_EXPANSION.name, NewFeature.WIFI_EVENT.name),
                reopened.seen.value,
            )
        } finally {
            preferences.edit().clear().commit()
        }
    }
}
