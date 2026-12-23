package com.yuukifst.orpheus.data.repository

import androidx.paging.PagingData
import com.yuukifst.orpheus.data.model.Song
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow

interface SongRepository {
    suspend fun searchSongs(query: String): List<Song>
    fun getSongById(songId: Long): Flow<Song?>
    fun getPaginatedSongs(sortOption: com.yuukifst.orpheus.data.model.SortOption, storageFilter: com.yuukifst.orpheus.data.model.StorageFilter): Flow<PagingData<Song>>
    @OptIn(ExperimentalCoroutinesApi::class)
    fun getPaginatedSongs(): Flow<PagingData<Song>>
    fun getPaginatedFavoriteSongs(
        sortOption: com.yuukifst.orpheus.data.model.SortOption,
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter
    ): Flow<PagingData<Song>>
    suspend fun getFavoriteSongsOnce(
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter
    ): List<Song>
    fun getFavoriteSongCountFlow(
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter
    ): Flow<Int>
}
