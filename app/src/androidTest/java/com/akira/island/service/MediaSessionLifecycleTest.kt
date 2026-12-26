package com.akira.island.service

import android.app.Notification
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.akira.island.core.Controls
import com.akira.island.core.ChronoInfo
import com.akira.island.core.IslandBus
import com.akira.island.core.RecordingKind
import com.akira.island.data.SettingsRepo
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class MediaSessionLifecycleTest {
    @Test fun confirmedCaptureDoesNotDuplicateMusicAndSavedPlaybackReturnsAfterCapture() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        SettingsRepo.init(context)
        val savedSettings = SettingsRepo.current
        val savedChrono = IslandBus.chrono.value
        val session = MediaSession(context, "recorder-media-session-regression")
        val monitor = MediaMonitor(context)
        val recordingKey = "recorder-media-session-test"
        val externalKey = "other-recorder-media-session-test"
        fun await(message: String, condition: () -> Boolean) {
            val end = SystemClock.elapsedRealtime() + 20_000
            while (!condition() && SystemClock.elapsedRealtime() < end) SystemClock.sleep(50)
            assertTrue(message, condition())
        }
        fun metadata(title: String) = MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, 60_000).build()
        fun recording(pkg: String, key: String) = ChronoInfo(key, pkg, "Recording", null,
            System.currentTimeMillis() - 12_000, false, System.currentTimeMillis(), recordingKind = RecordingKind.VOICE)
        try {
            instrumentation.runOnMainSync {
                SettingsRepo.update { copy(lyricsEnabled = false) }
                // A different app recording must not silence this player's unrelated session.
                IslandBus.chrono.value = mapOf(externalKey to recording("example.other.recorder", externalKey))
                session.setMetadata(metadata("Live session"))
                session.setPlaybackState(PlaybackState.Builder().setActions(PlaybackState.ACTION_PAUSE)
                    .setState(PlaybackState.STATE_PLAYING, 1_000, 1f).build())
                session.isActive = true
                monitor.start()
                val n = Notification.Builder(context, "test").setSmallIcon(android.R.drawable.ic_media_play)
                    .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken)).build()
                monitor.onNotificationPosted(StatusBarNotification(context.packageName, context.packageName, 405, "test",
                    Process.myUid(), 0, 0, n, Process.myUserHandle(), System.currentTimeMillis()))
            }
            await("Unrelated recording must preserve normal music playback") { IslandBus.media.value?.title == "Live session" }
            instrumentation.runOnMainSync {
                IslandBus.chrono.value = IslandBus.chrono.value + (recordingKey to recording(context.packageName, recordingKey))
            }
            await("Confirmed live capture must not also appear as music") { IslandBus.media.value == null && Controls.mediaController == null }
            instrumentation.runOnMainSync {
                session.setMetadata(metadata("Saved recording"))
                IslandBus.chrono.value = IslandBus.chrono.value - recordingKey
            }
            await("The same package must return to normal playback after capture ends") {
                IslandBus.media.value?.title == "Saved recording" && Controls.mediaController?.sessionToken == session.sessionToken
            }
        } finally {
            instrumentation.runOnMainSync {
                monitor.stop(); session.release(); IslandBus.chrono.value = savedChrono; SettingsRepo.update { savedSettings }
            }
        }
    }

    @Test fun progressNotificationsPreserveCallbacksAndTheLatestArtwork() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        SettingsRepo.init(context)
        val saved = SettingsRepo.current
        val session = MediaSession(context, "maintenance-session")
        val monitor = MediaMonitor(context)
        val updates = Handler(Looper.getMainLooper())
        val refreshCount = AtomicInteger()
        var refreshCover: Runnable? = null
        val n = Notification.Builder(context, "test").setSmallIcon(android.R.drawable.ic_media_play)
            .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken)).build()
        val sbn = StatusBarNotification(context.packageName, context.packageName, 404, "test", Process.myUid(), 0, 0,
            n, Process.myUserHandle(), System.currentTimeMillis())
        fun await(message: String, condition: () -> Boolean) {
            val end = SystemClock.elapsedRealtime() + 20_000
            while (!condition() && SystemClock.elapsedRealtime() < end) SystemClock.sleep(50)
            assertTrue(message, condition())
        }
        fun metadata(title: String, color: Int? = null) = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, 60_000)
            .apply {
                if (color != null) {
                    val cover = Bitmap.createBitmap(420, 360, Bitmap.Config.ARGB_8888)
                    cover.eraseColor(color)
                    putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, cover)
                }
            }.build()
        try {
            instrumentation.runOnMainSync {
                SettingsRepo.update { copy(lyricsEnabled = false, mediaOnlySelectedApps = false) }
                session.setMetadata(metadata("Track A", Color.RED))
                session.setPlaybackState(PlaybackState.Builder().setActions(PlaybackState.ACTION_PAUSE)
                    .setState(PlaybackState.STATE_PLAYING, 1_000, 1f).build())
                session.isActive = true
                monitor.start()
                monitor.onNotificationPosted(sbn)
                val controller = Controls.mediaController
                assertNotNull(controller)
                repeat(6) { monitor.onNotificationPosted(sbn) }
                assertSame("Repeated progress notifications should retain the existing controller", controller, Controls.mediaController)
            }
            await("Initial playback must show the decoded cover") {
                val media = IslandBus.media.value
                media?.title == "Track A" && media.art?.asAndroidBitmap()?.getPixel(0, 0) == Color.RED
            }
            instrumentation.runOnMainSync {
                session.setMetadata(metadata("Track B", Color.GREEN))
                monitor.onNotificationPosted(sbn)
                session.setMetadata(metadata("Track B"))
                monitor.onNotificationPosted(sbn)
                assertEquals("Track B", IslandBus.media.value?.title)
                assertNull("A pending decode must not leave another track's cover on B", IslandBus.media.value?.art)
            }
            instrumentation.runOnMainSync {
                session.setMetadata(metadata("Track A", Color.BLUE))
                val green = metadata("Track B", Color.GREEN)
                refreshCover = object : Runnable {
                    override fun run() {
                        session.setMetadata(green)
                        refreshCount.incrementAndGet()
                        updates.postDelayed(this, 25L)
                    }
                }.also { updates.post(it) }
            }
            await("The current cover must appear during repeated metadata delivery") {
                val media = IslandBus.media.value
                refreshCount.get() > 2 && media?.title == "Track B" && media.art?.asAndroidBitmap()?.getPixel(0, 0) == Color.GREEN
            }
            instrumentation.runOnMainSync {
                refreshCover?.let(updates::removeCallbacks)
                session.setMetadata(metadata("Track C"))
            }
            await("A track without artwork must not inherit the previous track's cover") {
                val media = IslandBus.media.value
                media?.title == "Track C" && media.art == null
            }
            val capture = StatusBarNotification(context.packageName, context.packageName, 406, "capture", Process.myUid(), 0, 0,
                Notification.Builder(context, "test").setSmallIcon(android.R.drawable.ic_menu_camera).build(),
                Process.myUserHandle(), System.currentTimeMillis())
            instrumentation.runOnMainSync { monitor.onNotificationPosted(capture, excludedCapture = true) }
            await("An excluded capture must hide a session already registered under another notification") {
                IslandBus.media.value == null && Controls.mediaController == null
            }
            instrumentation.runOnMainSync { monitor.onNotificationRemoved(capture.key) }
            await("Normal playback must return after capture ends") { IslandBus.media.value?.title == "Track C" }
            instrumentation.runOnMainSync { session.release() }
            await("A destroyed session must be removed") { IslandBus.media.value == null && Controls.mediaController == null }
        } finally {
            instrumentation.runOnMainSync {
                refreshCover?.let(updates::removeCallbacks)
                monitor.stop()
                session.release()
                SettingsRepo.update { saved }
            }
        }
    }
}
