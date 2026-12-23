package com.yuukifst.orpheus.data.repository

import androidx.paging.PagingData
import com.yuukifst.orpheus.data.model.Song
import kotlinx.coroutines.flow.Flow

interface SongRepository {
    fun getPaginatedSongs(sortOption: com.yuukifst.orpheus.data.model.SortOption, storageFilter: com.yuukifst.orpheus.data.model.StorageFilter): Flow<PagingData<Song>>
    fun getPaginatedFavoriteSongs(
        sortOption: com.yuukifst.orpheus.data.model.SortOption,
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter
    ): Flow<PagingData<Song>>
    suspend fun getFavoriteSongsOnce(
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter
    ): List<Song>
}
