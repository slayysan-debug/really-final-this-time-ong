package com.akira.island.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventSettingsMigrationTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; encodeDefaults = true }

    private data class EventPair(val key: String, val on: String, val off: String, val enabled: (IslandSettings) -> Boolean)

    private val pairs = listOf(
        EventPair("evCharging", "evChargeStart", "evChargeStop", IslandSettings::evCharging),
        EventPair("evWifi", "evWifiOn", "evWifiOff", IslandSettings::evWifi),
        EventPair("evHeadset", "evHeadsetOn", "evHeadsetOff", IslandSettings::evHeadset),
        EventPair("evUsb", "evUsbOn", "evUsbOff", IslandSettings::evUsb),
        EventPair("evAirplane", "evAirplaneOn", "evAirplaneOff", IslandSettings::evAirplane),
    )

    @Test fun anyPreviouslyShownTransitionKeepsThePairEnabled() {
        for (pair in pairs) {
            assertTrue(pair.enabled(json.decodeIslandSettings("{}")))
            assertTrue(pair.enabled(json.decodeIslandSettings("""{"${pair.off}":false}""")))
            for (on in listOf(false, true)) for (off in listOf(false, true)) {
                val restored = json.decodeIslandSettings("""{"${pair.on}":$on,"${pair.off}":$off}""")
                assertEquals("${pair.key} migrated from $on / $off", on || off, pair.enabled(restored))
            }
        }
    }

    @Test fun savedSingleToggleTakesPrecedenceAndUnlockSettingsStayIndependent() {
        for (pair in pairs) {
            val restored = json.decodeIslandSettings("""{"${pair.key}":false,"${pair.on}":true,"${pair.off}":true,"evUnlock":true,"evLock":false,"faceUnlockOnly":true}""")
            assertFalse(pair.enabled(restored))
            assertTrue(restored.evUnlock)
            assertFalse(restored.evLock)
            assertTrue(restored.faceUnlockOnly)
            val exported = json.encodeToString(restored)
            assertFalse(exported.contains("\"${pair.on}\""))
            assertFalse(exported.contains("\"${pair.off}\""))
            assertEquals(restored, json.decodeIslandSettings(exported))
        }
    }
}
