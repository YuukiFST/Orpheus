package com.yuukifst.orpheus.data.service

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.yuukifst.orpheus.data.model.PlaybackQueueSnapshot
import com.yuukifst.orpheus.data.preferences.UserPreferencesRepository
import com.yuukifst.orpheus.di.InstrumentationEntryPoint
import com.yuukifst.orpheus.support.silentWav
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class PlaybackQueueRestoreTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val entryPoint =
        EntryPointAccessors.fromApplication(context, InstrumentationEntryPoint::class.java)
    private val audioFile = File(context.cacheDir, "queue_restore_test.wav")
    private var controller: MediaController? = null

    @Before
    fun setUp() {
        audioFile.writeBytes(silentWav(durationSeconds = 60))
        stopPlayer()
        runBlocking { entryPoint.userPreferencesRepository().setPlaybackQueueSnapshot(null) }
    }

    @After
    fun tearDown() {
        controller?.let { player ->
            onMain {
                player.stop()
                player.clearMediaItems()
            }
        }
        stopPlayer()
        runBlocking { entryPoint.userPreferencesRepository().setPlaybackQueueSnapshot(null) }
        audioFile.delete()
    }

    @Test
    fun reopenedPlayerComesBackAtTheSameSongAndPosition() {
        val first = connect()
        onMain {
            first.setMediaItems(QUEUE.map(::item), 1, SAVED_POSITION_MS)
            first.prepare()
        }
        waitUntil("the queue reaches the disk") {
            readSavedQueue()?.let { it.items.size == QUEUE.size && it.currentPositionMs == SAVED_POSITION_MS } == true
        }

        stopPlayer()
        val reopened = connect()

        waitUntil("the queue comes back") { onMain { reopened.mediaItemCount } == QUEUE.size }
        assertThat(onMain { List(reopened.mediaItemCount) { reopened.getMediaItemAt(it).mediaId } })
            .containsExactlyElementsIn(QUEUE).inOrder()
        assertThat(onMain { reopened.currentMediaItem?.mediaId }).isEqualTo(QUEUE[1])
        assertThat(onMain { reopened.currentPosition }).isEqualTo(SAVED_POSITION_MS)
        assertThat(onMain { reopened.playWhenReady }).isFalse()
    }

    /** A repository of its own reads the files a new process would, not the queue kept in memory. */
    private fun readSavedQueue(): PlaybackQueueSnapshot? = runBlocking {
        UserPreferencesRepository(context, entryPoint.preferencesDataStore(), entryPoint.json())
            .getPlaybackQueueSnapshotOnce()
    }

    private fun item(mediaId: String): MediaItem =
        MediaItem.Builder().setMediaId(mediaId).setUri(Uri.fromFile(audioFile)).build()

    private fun connect(): MediaController =
        MediaController.Builder(context, SessionToken(context, ComponentName(context, MusicService::class.java)))
            .buildAsync()
            .get(15, TimeUnit.SECONDS)
            .also { controller = it }

    private fun stopPlayer() {
        controller?.let { player -> onMain { player.release() } }
        controller = null
        context.stopService(Intent(context, MusicService::class.java))
        waitUntil("the player service stops") { !isServiceRunning() }
    }

    // Deprecated for looking at other apps; it still lists the caller's own services.
    @Suppress("DEPRECATION")
    private fun isServiceRunning(): Boolean =
        context.getSystemService(ActivityManager::class.java)
            .getRunningServices(Int.MAX_VALUE)
            .any { it.service.className == MusicService::class.java.name }

    private fun <T> onMain(block: () -> T): T {
        var result: T? = null
        instrumentation.runOnMainSync { result = block() }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    private fun waitUntil(what: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            Thread.sleep(100)
        }
        throw AssertionError("Timed out waiting for: $what")
    }

    private companion object {
        val QUEUE = listOf("external:restore-a", "external:restore-b", "external:restore-c")
        const val SAVED_POSITION_MS = 20_000L
    }
}
