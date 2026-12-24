package com.akira.island.service

import android.os.SystemClock
import com.akira.island.lyrics.LyricTiming
import com.akira.island.lyrics.lyricsRetryAfterMillis
import com.akira.island.security.readUtf8Bounded
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.math.abs
import kotlin.math.roundToLong

internal data class RhythmQuery(val title: String, val artist: String, val album: String?, val durationMs: Long)

/** Matches the recording in MusicBrainz and reads its precomputed beat times from AcousticBrainz. */
internal object RhythmCatalog {
    private const val SEARCH_LIMIT = 12
    private const val LENGTH_TOLERANCE_MS = 1_500L
    private const val MAX_RESPONSE_BYTES = 1_048_576
    private val uuid = Regex("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")
    private val creditSeparator = Regex("""[,;&]|(?:\s+|\s*[\[(]\s*)(?:feat\.?|ft\.?|featuring)\s+""", RegexOption.IGNORE_CASE)
    private val headers = mapOf("User-Agent" to "DynamicIsland/1.7.3 (https://github.com/Arusaky/Dynamic-Island-)", "Accept" to "application/json")
    private val mutex = Mutex()
    private val recent = LinkedHashMap<RhythmQuery, List<Long>?>(24, 0.75f, true)
    private var nextRequestAt = 0L
    private class ProviderBackoff : IOException()

    suspend fun find(track: RhythmQuery): List<Long>? = withContext(Dispatchers.IO) {
        if (track.title.isBlank() || track.artist.isBlank() || track.title.length > 250 || track.artist.length > 250 ||
            (track.album?.length ?: 0) > 250 ||
            track.durationMs !in 1L..Int.MAX_VALUE.toLong()) return@withContext null
        mutex.withLock {
            if (track in recent) return@withLock recent[track]
            repeat(2) {
                delay((nextRequestAt - SystemClock.elapsedRealtime()).coerceAtLeast(0))
                nextRequestAt = SystemClock.elapsedRealtime() + 1_000
                val positions = try {
                    val recordings = getJson(searchUrl(track))
                    currentCoroutineContext().ensureActive()
                    val id = recordings?.let { recordingId(it, track) }
                    val rhythm = id?.let { getJson("https://acousticbrainz.org/api/v1/$it/low-level") }
                    rhythm?.let { beatPositions(it, track.durationMs) }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: ProviderBackoff) {
                    return@repeat
                } catch (_: Exception) {
                    return@withLock null
                }
                currentCoroutineContext().ensureActive()
                recent[track] = positions
                if (recent.size > 24) recent.remove(recent.keys.first())
                return@withLock positions
            }
            null
        }
    }

    internal fun searchUrl(track: RhythmQuery): String {
        fun phrase(text: String) = "\"${text.trim().replace("\\", "\\\\").replace("\"", "\\\"")}\""
        val min = (track.durationMs - LENGTH_TOLERANCE_MS).coerceAtLeast(1L)
        val max = track.durationMs + LENGTH_TOLERANCE_MS
        val release = track.album?.takeIf { it.isNotBlank() }?.let { " AND release:${phrase(it)}" }.orEmpty()
        val artists = track.artist.split(creditSeparator).map { it.trim().trimEnd(')', ']') }
            .filter { it.isNotBlank() }.ifEmpty { listOf(track.artist) }
            .joinToString(" AND ") { "artist:${phrase(it)}" }
        val query = "recording:${phrase(track.title)} AND $artists AND dur:[$min TO $max]$release"
        return "https://musicbrainz.org/ws/2/recording?fmt=json&limit=$SEARCH_LIMIT&query=" + URLEncoder.encode(query, "UTF-8")
    }

    internal fun recordingId(response: JSONObject, track: RhythmQuery): String? {
        val recordings = response.optJSONArray("recordings") ?: return null
        if (response.optInt("count") > recordings.length()) return null // An omitted version could also match.
        val album = LyricTiming.normalized(track.album.orEmpty())
        val matches = buildSet {
            for (i in 0 until recordings.length()) {
                val recording = recordings.optJSONObject(i) ?: continue
                val id = recording.optString("id")
                val length = recording.optLong("length")
                if (!uuid.matches(id) || length <= 0 || length !in (track.durationMs - LENGTH_TOLERANCE_MS)..(track.durationMs + LENGTH_TOLERANCE_MS) ||
                    recording.optBoolean("video") || !LyricTiming.matchesTitle(track.title, recording.optString("title"))) continue
                val credit = recording.optJSONArray("artist-credit") ?: continue
                val artists = (0 until credit.length()).mapNotNull { credit.optJSONObject(it) }
                if (!matchesCredit(track.artist, artists)) continue
                if (album.isNotEmpty()) {
                    val releases = recording.optJSONArray("releases") ?: continue
                    if ((0 until releases.length()).none { r ->
                        LyricTiming.normalized(releases.optJSONObject(r)?.optString("title").orEmpty()) == album
                    }) continue
                }
                add(id)
            }
        }
        return matches.singleOrNull()
    }

    private fun matchesCredit(artistName: String, credit: List<JSONObject>): Boolean {
        val artist = LyricTiming.normalized(artistName)
        if (artist.isEmpty() || credit.isEmpty()) return false
        val withJoin = credit.joinToString("") { it.optString("name") + it.optString("joinphrase") }
        val names = credit.joinToString("") { it.optString("name") }
        val namesWithoutJoins = LyricTiming.normalized(artistName.replace(creditSeparator, ""))
        if (artist == LyricTiming.normalized(withJoin) || namesWithoutJoins == LyricTiming.normalized(names)) return true
        val details = credit.singleOrNull()?.optJSONObject("artist") ?: return false
        if (artist == LyricTiming.normalized(details.optString("name"))) return true
        val aliases = details.optJSONArray("aliases") ?: return false
        return (0 until aliases.length()).any {
            artist == LyricTiming.normalized(aliases.optJSONObject(it)?.optString("name").orEmpty())
        }
    }

    internal fun beatPositions(response: JSONObject, durationMs: Long): List<Long>? {
        val length = response.optJSONObject("metadata")?.optJSONObject("audio_properties")?.optDouble("length") ?: return null
        if (!length.isFinite() || length <= 0 || abs(length * 1_000 - durationMs) > LENGTH_TOLERANCE_MS) return null
        val beats = response.optJSONObject("rhythm")?.optJSONArray("beats_position") ?: return null
        if (beats.length() !in 2..8_192) return null
        var previous = -1L
        val positions = ArrayList<Long>(beats.length())
        for (i in 0 until beats.length()) {
            val seconds = beats.optDouble(i)
            if (!seconds.isFinite() || seconds < 0 || seconds > length + 0.1) return null
            val ms = (seconds * 1_000).roundToLong()
            if (ms <= previous) return null
            if (ms < durationMs) positions.add(ms)
            previous = ms
        }
        return positions.takeIf { it.size >= 2 }
    }

    private suspend fun getJson(url: String): JSONObject? {
        // Both URLs use fixed HTTPS hosts and an encoded search or a validated recording ID.
        val connection = (URL(url).openConnection() as HttpsURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 5_000
            readTimeout = 8_000
            headers.forEach { (name, value) -> setRequestProperty(name, value) }
        }
        val response = request(connection)
        return when (response.status) {
            200 -> response.body
            404 -> null
            else -> {
                if (response.status == 429 || response.status == 503) {
                    val now = SystemClock.elapsedRealtime()
                    nextRequestAt = now + lyricsRetryAfterMillis(response.retryAfter).coerceAtMost(Long.MAX_VALUE - now)
                    throw ProviderBackoff()
                }
                throw IOException("Rhythm catalog returned HTTP ${response.status}")
            }
        }
    }

    internal data class Response(val status: Int, val retryAfter: String?, val body: JSONObject?)

    internal suspend fun request(connection: HttpsURLConnection): Response = suspendCancellableCoroutine { continuation ->
        // Cancelling a track lookup must not wait for a socket timeout or delay the next track.
        continuation.invokeOnCancellation {
            Dispatchers.IO.dispatch(EmptyCoroutineContext) { runCatching { connection.disconnect() } }
        }
        Dispatchers.IO.dispatch(EmptyCoroutineContext) {
            if (!continuation.isActive) return@dispatch
            val result = runCatching {
                connection.connect()
                // Disconnect can run before Android has initialized its HTTP engine.
                if (!continuation.isActive) throw CancellationException("Track changed during connection setup")
                val status = connection.responseCode
                val body = if (status == 200) connection.inputStream.use { JSONObject(it.readUtf8Bounded(MAX_RESPONSE_BYTES)) } else null
                Response(status, connection.getHeaderField("Retry-After"), body)
            }
            runCatching { connection.disconnect() }
            continuation.resumeWith(result)
        }
    }
}
