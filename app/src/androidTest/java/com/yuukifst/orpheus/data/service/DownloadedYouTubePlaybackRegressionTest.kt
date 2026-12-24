package com.yuukifst.orpheus.data.service

import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuukifst.orpheus.data.database.YouTubeDownloadDao
import com.yuukifst.orpheus.data.database.toCachedTrackEntity
import com.yuukifst.orpheus.data.database.toDownloadEntity
import com.yuukifst.orpheus.data.youtube.model.YouTubeTrack
import com.yuukifst.orpheus.data.youtube.youtubePlaybackUri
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
class DownloadedYouTubePlaybackRegressionTest {
    @get:Rule
    val appOnScreen = AppOnScreen()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val entryPoint =
        EntryPointAccessors.fromApplication(context, InstrumentationEntryPoint::class.java)
    private val downloadDao: YouTubeDownloadDao = entryPoint.youTubeDownloadDao()
    private val audioFile = File(context.cacheDir, "regression_downloaded_documentary.wav")
    private lateinit var controller: MediaController

    @Before
    fun setUp() {
        if (Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(
                context.packageName,
                android.Manifest.permission.POST_NOTIFICATIONS,
            )
        }
        audioFile.writeBytes(silentWav(durationSeconds = 60))
        val token = SessionToken(context, ComponentName(context, MusicService::class.java))
        controller = MediaController.Builder(context, token)
            .buildAsync()
            .get(15, TimeUnit.SECONDS)
    }

    @After
    fun tearDown() {
        if (this::controller.isInitialized) {
            instrumentation.runOnMainSync {
                controller.stop()
                controller.clearMediaItems()
                controller.release()
            }
        }
        runBlocking {
            downloadDao.delete(STREAMED_THEN_DOWNLOADED.videoId)
            downloadDao.delete(QUEUED_FROM_LIBRARY.videoId)
        }
        entryPoint.database().openHelper.writableDatabase.execSQL(
            "DELETE FROM youtube_cached_tracks WHERE video_id = ?",
            arrayOf(QUEUED_FROM_LIBRARY.videoId),
        )
        audioFile.delete()
    }

    @Test
    fun trackQueuedAsStreamPlaysFromItsDownloadedFile() {
        markDownloaded(STREAMED_THEN_DOWNLOADED)

        play(
            MediaItem.Builder()
                .setMediaId(STREAMED_THEN_DOWNLOADED.mediaId)
                .setUri(youtubePlaybackUri(STREAMED_THEN_DOWNLOADED.videoId))
                .build(),
        )

        assertPlays()
    }

    @Test
    fun trackQueuedFromLibraryPlaysFromItsDownloadedFile() {
        markDownloaded(QUEUED_FROM_LIBRARY)
        runBlocking {
            entryPoint.youTubeCachedTrackDao().upsert(QUEUED_FROM_LIBRARY.toCachedTrackEntity())
        }

        play(MediaItem.Builder().setMediaId(QUEUED_FROM_LIBRARY.mediaId).build())

        assertPlays()
    }

    private fun markDownloaded(track: YouTubeTrack) = runBlocking {
        downloadDao.upsert(track.toDownloadEntity(audioFile.absolutePath))
    }

    private fun play(item: MediaItem) = instrumentation.runOnMainSync {
        controller.setMediaItem(item)
        controller.prepare()
        controller.play()
    }

    private fun assertPlays() {
        val deadline = System.currentTimeMillis() + 30_000
        var positionMs = 0L
        var error: Throwable? = null
        while (System.currentTimeMillis() < deadline) {
            instrumentation.runOnMainSync {
                positionMs = controller.currentPosition
                error = controller.playerError
            }
            error?.let { throw AssertionError("Downloaded track failed to play: ${it.message}", it) }
            if (positionMs >= 500) return
            Thread.sleep(100)
        }
        throw AssertionError("Downloaded track did not start: position=$positionMs ms")
    }

    private companion object {
        val STREAMED_THEN_DOWNLOADED = documentary("regression-a")
        val QUEUED_FROM_LIBRARY = documentary("regression-b")

        fun documentary(videoId: String) = YouTubeTrack(
            videoId = videoId,
            title = "Downloaded documentary",
            channelName = "Regression channel",
            thumbnailUrl = "",
            durationMs = 60_000L,
        )
    }
}
