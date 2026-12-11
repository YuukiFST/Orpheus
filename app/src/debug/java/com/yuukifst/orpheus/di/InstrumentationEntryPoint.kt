package com.yuukifst.orpheus.di

import com.yuukifst.orpheus.data.database.MusicDao
import com.yuukifst.orpheus.data.database.YouTubeCachedTrackDao
import com.yuukifst.orpheus.data.database.YouTubeDownloadDao
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface InstrumentationEntryPoint {
    fun musicDao(): MusicDao
    fun youTubeDownloadDao(): YouTubeDownloadDao
    fun youTubeCachedTrackDao(): YouTubeCachedTrackDao
}
