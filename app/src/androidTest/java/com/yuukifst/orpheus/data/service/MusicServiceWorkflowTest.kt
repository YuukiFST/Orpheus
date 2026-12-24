package com.yuukifst.orpheus.data.service

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionToken
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import com.yuukifst.orpheus.data.database.AlbumEntity
import com.yuukifst.orpheus.data.database.ArtistEntity
import com.yuukifst.orpheus.data.database.MusicDao
import com.yuukifst.orpheus.data.database.SongEntity
import com.yuukifst.orpheus.di.InstrumentationEntryPoint
import com.yuukifst.orpheus.support.AppOnScreen
import com.yuukifst.orpheus.support.silentWav
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class MusicServiceWorkflowTest {
    @get:Rule
    val appOnScreen = AppOnScreen()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var musicDao: MusicDao
    private lateinit var controller: MediaController

    // A controller shows its own commands before the service answers; this one only sees what the service did.
    private lateinit var observer: MediaController

    private val testSongIds = listOf(TEST_SONG_ID_1, TEST_SONG_ID_2, TEST_SONG_ID_3)

    @Before
    fun setUp() {
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(
                context.packageName,
                android.Manifest.permission.POST_NOTIFICATIONS
            )
        }
        musicDao = EntryPointAccessors
            .fromApplication(context, InstrumentationEntryPoint::class.java)
            .musicDao()

        val wavFile = File(context.cacheDir, "workflow_test_tone.wav").apply {
            writeBytes(silentWav(durationSeconds = SONG_SECONDS))
        }
        runBlocking { seedLibrary(wavFile) }

        controller = connect()
        observer = connect()
    }

    private fun connect(): MediaController {
        val token = SessionToken(context, ComponentName(context, MusicService::class.java))
        return MediaController.Builder(context, token)
            .buildAsync()
            .get(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    }

    @After
    fun tearDown() {
        if (this::observer.isInitialized) onMain { observer.release() }
        if (this::controller.isInitialized) {
            onMain {
                controller.stop()
                controller.clearMediaItems()
                controller.release()
            }
        }
        runBlocking {
            if (::musicDao.isInitialized) {
                musicDao.deleteSongsAndRelatedData(testSongIds)
            }
        }
    }

    @Test
    fun controllerFromOwnAppReceivesCustomSessionCommands() {
        val expectedCommands = listOf(
            MusicNotificationProvider.CUSTOM_COMMAND_SET_SHUFFLE_STATE,
            MusicNotificationProvider.CUSTOM_COMMAND_TOGGLE_SHUFFLE,
            MusicNotificationProvider.CUSTOM_COMMAND_SET_SLEEP_TIMER_DURATION,
            MusicNotificationProvider.CUSTOM_COMMAND_SET_SLEEP_TIMER_END_OF_TRACK,
            MusicNotificationProvider.CUSTOM_COMMAND_CANCEL_SLEEP_TIMER,
            MusicNotificationProvider.CUSTOM_COMMAND_COUNTED_PLAY,
            MusicNotificationProvider.CUSTOM_COMMAND_CANCEL_COUNTED_PLAY,
            MusicNotificationProvider.CUSTOM_COMMAND_LIKE,
            MusicNotificationProvider.CUSTOM_COMMAND_SET_FAVORITE_STATE,
            MusicNotificationProvider.CUSTOM_COMMAND_CLOSE_PLAYER,
        )

        val available = onMain {
            expectedCommands.associateWith { action ->
                controller.isSessionCommandAvailable(SessionCommand(action, Bundle.EMPTY))
            }
        }

        available.forEach { (action, isAvailable) ->
            assertWithMessage("command %s should be available", action).that(isAvailable).isTrue()
        }
    }

    @Test
    fun queueEditsPropagateThroughSession() {
        setSeededQueue()

        onMain { controller.removeMediaItem(0) }
        waitForQueue(TEST_SONG_ID_2, TEST_SONG_ID_3)

        onMain { controller.moveMediaItem(0, 1) }
        waitForQueue(TEST_SONG_ID_3, TEST_SONG_ID_2)
    }

    @Test
    fun playbackStartsAndPausesThroughService() {
        setSeededQueue()
        onMain {
            controller.prepare()
            controller.play()
        }
        waitUntil("the song plays") { observer.isPlaying && observer.currentPosition >= 500 }

        onMain { controller.pause() }
        waitUntil("the song pauses") { !observer.isPlaying }

        val pausedAt = onMain { observer.currentPosition }
        Thread.sleep(700)
        assertThat(onMain { observer.currentPosition }).isEqualTo(pausedAt)
        assertThat(pausedAt).isGreaterThan(0L)
    }

    @Test
    fun sleepTimerIsScheduledAndCancelled() {
        setSeededQueue()
        startSleepTimer()
        assertThat(isSleepTimerScheduled()).isTrue()

        sendCustomCommand(MusicNotificationProvider.CUSTOM_COMMAND_CANCEL_SLEEP_TIMER, Bundle.EMPTY)

        assertThat(isSleepTimerScheduled()).isFalse()
    }

    @Test
    fun endOfTrackTimerReplacesTheClockAndPausesAfterTheSong() {
        setSeededQueue()
        startSleepTimer()
        sendCustomCommand(
            MusicNotificationProvider.CUSTOM_COMMAND_SET_SLEEP_TIMER_END_OF_TRACK,
            Bundle().apply { putBoolean(MusicNotificationProvider.EXTRA_END_OF_TRACK_ENABLED, true) }
        )
        assertThat(isSleepTimerScheduled()).isFalse()

        onMain {
            controller.seekTo(0, SONG_SECONDS * 1_000L - 2_000L)
            controller.prepare()
            controller.play()
        }
        waitUntil("the song plays") { observer.isPlaying }

        waitUntil("the next song waits, paused") {
            observer.currentMediaItem?.mediaId == TEST_SONG_ID_2.toString() && !observer.playWhenReady
        }
    }

    @Test
    fun shuffleStateCommandRoundTrips() {
        setSeededQueue()

        setShuffle(true)
        waitUntil("shuffle turns on") { observer.shuffleModeEnabled }

        setShuffle(false)
        waitUntil("shuffle turns off") { !observer.shuffleModeEnabled }
    }

    private fun setShuffle(enabled: Boolean) = sendCustomCommand(
        MusicNotificationProvider.CUSTOM_COMMAND_SET_SHUFFLE_STATE,
        Bundle().apply { putBoolean(MusicNotificationProvider.EXTRA_SHUFFLE_ENABLED, enabled) }
    )

    private fun startSleepTimer() = sendCustomCommand(
        MusicNotificationProvider.CUSTOM_COMMAND_SET_SLEEP_TIMER_DURATION,
        Bundle().apply { putInt(MusicNotificationProvider.EXTRA_SLEEP_TIMER_MINUTES, 30) }
    )

    /** Asks the system for the app's pending alarms; "Alarm{" keeps its list of removed ones out. */
    private fun isSleepTimerScheduled(): Boolean {
        val dump = ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand("dumpsys alarm")
        ).bufferedReader().use { it.readText() }
        val pending = Regex(
            """Alarm\{[^}]*\b${Regex.escape(context.packageName)}\}\s+tag=\S*${Regex.escape(MusicService.ACTION_SLEEP_TIMER_EXPIRED)}"""
        )
        return pending.containsMatchIn(dump)
    }

    private fun waitForQueue(vararg songIds: Long) {
        val expected = songIds.map(Long::toString)
        waitUntil("the service queue is $expected") {
            List(observer.mediaItemCount) { observer.getMediaItemAt(it).mediaId } == expected
        }
    }

    private suspend fun seedLibrary(mediaFile: File) {
        val artist = ArtistEntity(id = TEST_ARTIST_ID, name = "Workflow Test Artist", trackCount = 3)
        val album = AlbumEntity(
            id = TEST_ALBUM_ID,
            title = "Workflow Test Album",
            artistName = artist.name,
            artistId = artist.id,
            albumArtUriString = null,
            songCount = 3,
            dateAdded = 0L,
            year = 2024,
        )
        val songs = testSongIds.mapIndexed { index, id ->
            SongEntity(
                id = id,
                title = "Workflow Test Song ${index + 1}",
                artistName = artist.name,
                artistId = artist.id,
                albumName = album.title,
                albumId = album.id,
                contentUriString = android.net.Uri.fromFile(mediaFile).toString(),
                albumArtUriString = null,
                duration = SONG_SECONDS * 1_000L,
                genre = null,
                filePath = mediaFile.absolutePath,
                parentDirectoryPath = mediaFile.parent.orEmpty(),
                mimeType = "audio/wav",
            )
        }
        musicDao.insertMusicData(songs, listOf(album), listOf(artist))
    }

    private fun setSeededQueue() {
        val items = testSongIds.map { id ->
            MediaItem.Builder().setMediaId(id.toString()).build()
        }
        onMain { controller.setMediaItems(items) }
        waitForQueue(*testSongIds.toLongArray())
    }

    private fun sendCustomCommand(action: String, args: Bundle): SessionResult =
        onMain { controller.sendCustomCommand(SessionCommand(action, Bundle.EMPTY), args) }
            .get(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .also { assertThat(it.resultCode).isEqualTo(SessionResult.RESULT_SUCCESS) }

    private fun <T> onMain(block: () -> T): T {
        var result: T? = null
        instrumentation.runOnMainSync { result = block() }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    private fun waitUntil(what: String, timeoutMs: Long = 10_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (onMain(condition)) return
            Thread.sleep(50)
        }
        throw AssertionError("Timed out waiting for: $what")
    }

    private companion object {
        const val CONNECT_TIMEOUT_SECONDS = 15L
        const val COMMAND_TIMEOUT_SECONDS = 10L
        const val SONG_SECONDS = 30
        const val TEST_ARTIST_ID = 990_001L
        const val TEST_ALBUM_ID = 990_001L
        const val TEST_SONG_ID_1 = 990_101L
        const val TEST_SONG_ID_2 = 990_102L
        const val TEST_SONG_ID_3 = 990_103L
    }
}
