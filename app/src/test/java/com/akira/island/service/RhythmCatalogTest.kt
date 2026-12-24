package com.akira.island.service

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.security.cert.Certificate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection

class RhythmCatalogTest {
    private val id = "76e7d7a9-2fb9-4ccb-8e0a-9b7529a243ce"
    private val otherId = "e0c1a45e-27ec-4832-8ddd-c7e44ab43a78"
    private val track = RhythmQuery("Loch Tay Boat Song", "The Cottars", "On Fire!", 307_800)

    @Test fun selectsExactAlbumWhenOtherVersionsHaveSimilarLength() {
        val edition = recording(otherId, album = "Live")
        val performer = recording(otherId, artist = "Different Artist")
        val matching = recording(id)
        assertEquals(id, RhythmCatalog.recordingId(search(edition, performer, matching), track))
        assertNull(RhythmCatalog.recordingId(search(edition, matching), track.copy(album = null)))
        assertNull(RhythmCatalog.recordingId(search(matching, recording(otherId)), track))
    }

    @Test fun rejectsOtherLengthsRemixesAndIncompleteSearchesWithoutAlbum() {
        assertNull(RhythmCatalog.recordingId(search(recording(id, length = 303_000)), track))
        assertNull(RhythmCatalog.recordingId(search(recording(id, title = "Loch Tay Boat Song (Remix)")), track))
        assertNull(RhythmCatalog.recordingId(search(recording(id, album = "Different Album")), track))
        val partial = search(recording(id)).put("count", 20)
        assertNull(RhythmCatalog.recordingId(partial, track))
    }

    @Test fun officialCreditAliasesAndFeaturingNamesCanMatch() {
        val aliased = recording(id).put("artist-credit", JSONArray().put(JSONObject()
            .put("name", "The Cottars").put("artist", JSONObject().put("aliases", JSONArray().put(JSONObject().put("name", "Cottars"))))))
        assertEquals(id, RhythmCatalog.recordingId(search(aliased), track.copy(artist = "Cottars", album = "On Fire")))
        val featuring = recording(id).put("artist-credit", JSONArray()
            .put(JSONObject().put("name", "Singer").put("joinphrase", " feat. ")).put(JSONObject().put("name", "Guest")))
        for (artist in listOf("Singer feat. Guest", "Singer ft. Guest", "Singer featuring Guest", "Singer (ft. Guest)", "Singer, Guest")) {
            assertEquals(artist, id, RhythmCatalog.recordingId(search(featuring), track.copy(artist = artist)))
        }
    }

    @Test fun searchAllowsDifferencesInHowPerformersAreJoined() {
        for (artist in listOf("Singer, Guest", "Singer feat. Guest", "Singer & Guest", "Singer (ft. Guest)")) {
            val query = URI(RhythmCatalog.searchUrl(track.copy(artist = artist))).query
            assertTrue(query, query.contains("artist:\"Singer\"+AND+artist:\"Guest\""))
        }
    }

    @Test fun readsBeatPositionsInMillisecondsForTheMatchingTrack() {
        val response = acousticResponse(307.853, 0.476009, 0.986848, 1.497687, 2.008526)
        assertEquals(listOf(476L, 987L, 1_498L, 2_009L), RhythmCatalog.beatPositions(response, track.durationMs))
        assertNull(RhythmCatalog.beatPositions(response, 300_000))
        assertNull(RhythmCatalog.beatPositions(acousticResponse(307.853, 0.8, 0.7), track.durationMs))
        assertNull(RhythmCatalog.beatPositions(acousticResponse(307.853, 0.8, 309.0), track.durationMs))
    }

    @Test fun cancellingAStalledLookupDisconnectsAndLetsTheNextLookupFinish() = runBlocking {
        val stalled = TestConnection(stall = true)
        val lookup = launch(start = CoroutineStart.UNDISPATCHED) { RhythmCatalog.request(stalled) }
        try {
            assertTrue("The request must reach the stalled response", stalled.started.await(3, TimeUnit.SECONDS))
            withTimeout(2_000) { lookup.cancelAndJoin() }
            assertTrue("Cancelling must disconnect the old request", stalled.closed.await(3, TimeUnit.SECONDS))
            val replacement = withTimeout(2_000) { RhythmCatalog.request(TestConnection(stall = false)) }
            assertEquals(404, replacement.status)
        } finally {
            stalled.disconnect()
            lookup.cancelAndJoin()
        }
    }

    private class TestConnection(private val stall: Boolean) : HttpsURLConnection(URL("https://acousticbrainz.org")) {
        val started = CountDownLatch(1)
        val closed = CountDownLatch(1)

        override fun connect() = Unit
        override fun disconnect() = closed.countDown()
        override fun usingProxy() = false
        override fun getCipherSuite() = "test"
        override fun getLocalCertificates(): Array<Certificate>? = null
        override fun getServerCertificates(): Array<Certificate>? = null

        override fun getResponseCode(): Int {
            started.countDown()
            if (stall && !closed.await(10, TimeUnit.SECONDS)) throw SocketTimeoutException()
            return 404
        }
    }

    private fun search(vararg records: JSONObject) = JSONObject()
        .put("count", records.size)
        .put("recordings", JSONArray(records.toList()))

    private fun recording(id: String, title: String = track.title, artist: String = track.artist,
        album: String = track.album.orEmpty(), length: Long = track.durationMs) = JSONObject()
        .put("id", id).put("title", title).put("length", length)
        .put("artist-credit", JSONArray().put(JSONObject().put("name", artist)))
        .put("releases", JSONArray().put(JSONObject().put("title", album)))

    private fun acousticResponse(length: Double, vararg beats: Double) = JSONObject()
        .put("metadata", JSONObject().put("audio_properties", JSONObject().put("length", length)))
        .put("rhythm", JSONObject().put("beats_position", JSONArray(beats.toList())))
}
