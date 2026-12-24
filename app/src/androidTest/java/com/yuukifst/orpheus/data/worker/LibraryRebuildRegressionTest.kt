package com.yuukifst.orpheus.data.worker

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.google.common.truth.Truth.assertThat
import com.yuukifst.orpheus.data.database.FavoritesEntity
import com.yuukifst.orpheus.data.database.LyricsEntity
import com.yuukifst.orpheus.di.InstrumentationEntryPoint
import com.yuukifst.orpheus.support.silentWav
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Settings > Rebuild database used to delete every like and every saved lyric. */
@RunWith(AndroidJUnit4::class)
class LibraryRebuildRegressionTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val entryPoint =
        EntryPointAccessors.fromApplication(context, InstrumentationEntryPoint::class.java)
    private val database = entryPoint.database()
    private lateinit var song: Uri

    @Before
    fun setUp() {
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
            context.packageName,
            if (Build.VERSION.SDK_INT >= 33) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            },
        )
        song = addSongToPhone()
    }

    @After
    fun tearDown() {
        if (!this::song.isInitialized) return
        context.contentResolver.delete(song, null, null)
        runBlocking { database.musicDao().deleteSongsAndRelatedData(listOf(ContentUris.parseId(song))) }
    }

    @Test
    fun rebuildKeepsLikesAndSavedLyrics() = runBlocking {
        val songId = ContentUris.parseId(song)
        val lyrics = LyricsEntity(songId, "[00:01.00]A line the user saved", isSynced = true, source = "manual")
        rebuildLibrary()
        assertThat(database.musicDao().getAllMediaStoreSongIds()).contains(songId)
        database.favoritesDao().setFavorite(FavoritesEntity(songId))
        database.lyricsDao().insert(lyrics)

        rebuildLibrary()

        assertThat(database.musicDao().getAllMediaStoreSongIds()).contains(songId)
        assertThat(database.favoritesDao().getFavoriteSongIdsOnce()).contains(songId)
        assertThat(database.lyricsDao().getLyrics(songId)).isEqualTo(lyrics)
    }

    private suspend fun rebuildLibrary() {
        val workManager = WorkManager.getInstance(context)
        val before = workManager.getWorkInfosForUniqueWorkFlow(SyncWorker.WORK_NAME).first().map { it.id }
        entryPoint.syncManager().rebuildDatabase()
        val finished = withTimeout(REBUILD_TIMEOUT_MS) {
            workManager.getWorkInfosForUniqueWorkFlow(SyncWorker.WORK_NAME)
                .first { works -> works.any { it.id !in before && it.state.isFinished } }
                .first { it.id !in before }
        }
        assertThat(finished.state).isEqualTo(WorkInfo.State.SUCCEEDED)
    }

    private fun addSongToPhone(): Uri {
        val resolver = context.contentResolver
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val pending = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, "orpheus-rebuild-test.wav")
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/x-wav")
            put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/")
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val uri = checkNotNull(resolver.insert(collection, pending))
        checkNotNull(resolver.openOutputStream(uri)).use { it.write(silentWav(durationSeconds = 15)) }
        resolver.update(uri, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
        return uri
    }

    private companion object {
        const val REBUILD_TIMEOUT_MS = 90_000L
    }
}
