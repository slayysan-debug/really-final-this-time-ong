package com.akira.island.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.Group
import com.akira.island.ui.GroupSlider
import com.akira.island.ui.GroupToggle
import com.akira.island.ui.Page
import com.akira.island.ui.Pos
import com.akira.island.ui.Tile

@Composable
fun LyricsScreen(onBack: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    Page("Lyrics", onBack) {
        Group {
            GroupToggle(
                if (s.lyricsEnabled) Pos.First else Pos.Single,
                Icons.Rounded.LibraryMusic,
                "Lyrics",
                "Show synced lyrics in the player and floating live view",
                s.lyricsEnabled,
                color = Tile.Pink,
            ) { v -> SettingsRepo.update { copy(lyricsEnabled = v) } }
            if (s.lyricsEnabled) {
                GroupToggle(
                    Pos.Middle,
                    Icons.Rounded.LibraryMusic,
                    "Scroll long lines",
                    "Keep long karaoke lyrics on one scrolling line",
                    s.lyricsScroll,
                    color = Tile.Pink,
                ) { value -> SettingsRepo.update { copy(lyricsScroll = value) } }
                GroupToggle(
                    Pos.Middle,
                    Icons.Rounded.LibraryMusic,
                    "Fade animation",
                    "Softly fade lines in and out during live lyrics",
                    s.lyricsFadeEnabled,
                    color = Tile.Pink,
                ) { value -> SettingsRepo.update { copy(lyricsFadeEnabled = value) } }
                GroupSlider(
                    Pos.Last,
                    Icons.Rounded.Speed,
                    "Sync offset",
                    s.lyricsOffsetMs.toFloat(),
                    -1500f..1500f,
                    "${if (s.lyricsOffsetMs > 0) "+" else ""}${s.lyricsOffsetMs} ms",
                    color = Tile.Pink,
                    onChange = { v -> SettingsRepo.update { copy(lyricsOffsetMs = (v / 25f).toInt() * 25) } },
                )
            }
        }
        SettingsHint(
            "Use sync offset if lyrics appear early (slide left) or late (slide right). Karaoke uses real Enhanced LRC word timestamps when available.",
        )
    }
}
