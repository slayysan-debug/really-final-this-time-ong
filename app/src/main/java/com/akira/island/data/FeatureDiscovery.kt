package com.akira.island.data

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NewFeature {
    SOFT_EXPANSION,
    HYPEROS_EXPANSION,
    PLAYER_GRADIENT,
    TRACK_RHYTHM,
    FINE_SIZE,
    FINE_POSITION,
    MEDIA_FILTER,
    IDLE_NETWORK_RATE,
    CHARGING_EVENT,
    WIFI_EVENT,
    HEADSET_EVENT,
    USB_EVENT,
    AIRPLANE_EVENT,
    TURKISH;

    companion object {
        val expansion = setOf(SOFT_EXPANSION, HYPEROS_EXPANSION)
        val cards = setOf(MEDIA_FILTER, IDLE_NETWORK_RATE)
        val events = setOf(CHARGING_EVENT, WIFI_EVENT, HEADSET_EVENT, USB_EVENT, AIRPLANE_EVENT)
        val functions = cards + events + TURKISH
        val placement = setOf(FINE_SIZE, FINE_POSITION)
        val appearance = expansion + placement + setOf(PLAYER_GRADIENT, TRACK_RHYTHM)
    }
}

internal class FeatureDiscovery {
    private val seenIds = MutableStateFlow<Set<String>>(emptySet())
    val seen = seenIds.asStateFlow()
    private var preferences: SharedPreferences? = null

    fun load(preferences: SharedPreferences) {
        this.preferences = preferences
        seenIds.value = preferences.getStringSet(KEY, emptySet()).orEmpty().toSet()
    }

    fun acknowledge(feature: NewFeature) {
        // Enum names are persisted so adding a new item cannot shift existing acknowledgements.
        if (feature.name in seenIds.value) return
        val updated = seenIds.value + feature.name
        preferences?.edit()?.putStringSet(KEY, updated)?.apply()
        seenIds.value = updated
    }

    private companion object {
        const val KEY = "seen_new_features"
    }
}
