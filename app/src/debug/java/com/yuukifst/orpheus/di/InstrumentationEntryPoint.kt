package com.yuukifst.orpheus.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.yuukifst.orpheus.data.database.MusicDao
import com.yuukifst.orpheus.data.database.OrpheusDatabase
import com.yuukifst.orpheus.data.database.YouTubeCachedTrackDao
import com.yuukifst.orpheus.data.database.YouTubeDownloadDao
import com.yuukifst.orpheus.data.preferences.UserPreferencesRepository
import com.yuukifst.orpheus.data.worker.SyncManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json

@EntryPoint
@InstallIn(SingletonComponent::class)
interface InstrumentationEntryPoint {
    fun database(): OrpheusDatabase
    fun musicDao(): MusicDao
    fun youTubeDownloadDao(): YouTubeDownloadDao
    fun youTubeCachedTrackDao(): YouTubeCachedTrackDao
    fun userPreferencesRepository(): UserPreferencesRepository
    fun preferencesDataStore(): DataStore<Preferences>
    fun json(): Json
    fun syncManager(): SyncManager
}
