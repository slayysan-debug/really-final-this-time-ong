package com.akira.island.service

import android.view.Display
import com.akira.island.core.IslandBus
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal object TrackRhythm {
    data class Beats(val trackKey: String, val positionsMs: List<Long>)
    private data class PlayingTrack(val key: String, val query: RhythmQuery)

    private val current = MutableStateFlow<Beats?>(null)
    val beats = current.asStateFlow()

    suspend fun monitor() {
        val settings = combine(SettingsRepo.state, IslandBus.powerSave) { settings, saving ->
            (settings.trackRhythmEqualizer && settings.forPowerSave(saving).liveEqualizer) ||
                (settings.playerBeatPulse && settings.enabled && !saving)
        }
        val player = IslandBus.media.map { media ->
            media?.takeIf { it.playing && !it.loading && it.hasPlaybackPosition }?.let {
                PlayingTrack(it.key, RhythmQuery(it.title, it.artist, it.album, it.durationMs))
            }
        }
        val visible = combine(IslandBus.overlayVisible, IslandBus.screenOn, IslandBus.displayState, IslandBus.keyguard, IslandBus.calls) {
            overlay, screen, display, keyguard, calls -> overlay && screen && display != Display.STATE_OFF && !keyguard && calls.isEmpty()
        }
        combine(settings, player, visible, current.subscriptionCount) { enabled, track, shown, listeners ->
            track?.takeIf { enabled && shown && listeners > 0 }
        }.distinctUntilChanged().collectLatest { track ->
            current.value = null
            if (track != null) {
                delay(350) // Briefly wait for player metadata to settle, including during skips.
                current.value = RhythmCatalog.find(track.query)?.let { Beats(track.key, it) }
            }
        }
    }
}
