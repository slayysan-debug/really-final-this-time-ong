package com.akira.island.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerFeedbackTest {
    @Test fun spotifyLibraryActionsRecognizeBothSaveStates() {
        assertEquals(false, spotifySavedState("com.spotify.music.ADD_TO_COLLECTION", ""))
        assertEquals(true, spotifySavedState("com.spotify.music.REMOVE_FROM_COLLECTION", ""))
        assertEquals(false, spotifySavedState("", "Add to Liked Songs"))
        assertEquals(true, spotifySavedState("", "Видалити з медіатеки"))
        assertEquals(true, spotifySavedState("", "Remove from collection"))
    }

    @Test fun spotifySaveLabelAndIdTakeTheCorrectDirection() {
        assertEquals(false, spotifySavedState("", "Save"))
        assertEquals(false, spotifySavedState("", "Сохранить"))
        assertEquals(true, spotifySavedState("com.spotify.music.extra.action.UNSAVE", "Save"))
        assertEquals(false, spotifySavedState("com.spotify.music.extra.action.SAVE", "Remove from collection"))
    }

    @Test fun spotifyNotificationMayAppendTheAlbumButMustMatchTheCurrentTrack() {
        assertTrue(spotifyNotificationMatches("Track", "Artist", "Track", "Artist", "Album"))
        assertTrue(spotifyNotificationMatches("Track", "Artist • Album", "Track", "Artist", "Album"))
        assertFalse(spotifyNotificationMatches("Other track", "Artist • Album", "Track", "Artist", "Album"))
        assertFalse(spotifyNotificationMatches("Track", "Artist • Other album", "Track", "Artist", "Album"))
        assertFalse(spotifyNotificationMatches("Track", "Other Artist", "Track", "Artist", "Album"))
    }

    @Test fun spotifyQueuePlaylistAndMenuAreNotLikes() {
        assertNull(spotifySavedState("com.spotify.music.ADD_TO_PLAYLIST", "Add to playlist"))
        assertNull(spotifySavedState("", "Go to Liked Songs"))
        assertNull(spotifySavedState("", "More options"))
        assertNull(spotifySavedState("", "Added to your library"))
    }
}
