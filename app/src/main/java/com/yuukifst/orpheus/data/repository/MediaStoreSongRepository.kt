package com.yuukifst.orpheus.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.yuukifst.orpheus.data.database.MusicDao
import com.yuukifst.orpheus.data.database.toSong
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.data.preferences.UserPreferencesRepository
import com.yuukifst.orpheus.utils.DirectoryFilterUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaStoreSongRepository @Inject constructor(
    private val musicDao: MusicDao,
    private val userPreferencesRepository: UserPreferencesRepository
) : SongRepository {
    private fun normalizePath(path: String): String = File(path).absolutePath

    private suspend fun computeAllowedDirs(
        allowedDirs: Set<String>,
        blockedDirs: Set<String>
    ): Pair<List<String>, Boolean> {
        return DirectoryFilterUtils.computeAllowedParentDirs(
            allowedDirs = allowedDirs,
            blockedDirs = blockedDirs,
            getAllParentDirs = { musicDao.getDistinctParentDirectories() },
            normalizePath = ::normalizePath
        )
    }

    private val defaultPagingConfig = androidx.paging.PagingConfig(
        pageSize = 50,
        enablePlaceholders = true,
        maxSize = 250
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getPaginatedSongs(sortOption: com.yuukifst.orpheus.data.model.SortOption, storageFilter: com.yuukifst.orpheus.data.model.StorageFilter): Flow<PagingData<Song>> {
        return combine(
            userPreferencesRepository.allowedDirectoriesFlow,
            userPreferencesRepository.blockedDirectoriesFlow
        ) { allowedDirs, blockedDirs ->
            allowedDirs to blockedDirs
        }.flatMapLatest { (allowedDirs, blockedDirs) ->
            val (allowedParentDirs, applyDirectoryFilter) =
                computeAllowedDirs(allowedDirs, blockedDirs)
            androidx.paging.Pager(
                config = defaultPagingConfig,
                pagingSourceFactory = {
                    musicDao.getSongsPaginated(
                        allowedParentDirs = allowedParentDirs,
                        applyDirectoryFilter = applyDirectoryFilter,
                        sortOrder = sortOption.storageKey,
                        filterMode = storageFilter.value
                    )
                }
            ).flow
        }.map { pagingData ->
            pagingData.map { entity -> entity.toSong() }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getPaginatedFavoriteSongs(
        sortOption: com.yuukifst.orpheus.data.model.SortOption,
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter
    ): Flow<PagingData<Song>> {
        return combine(
            userPreferencesRepository.allowedDirectoriesFlow,
            userPreferencesRepository.blockedDirectoriesFlow
        ) { allowedDirs, blockedDirs ->
            allowedDirs to blockedDirs
        }.flatMapLatest { (allowedDirs, blockedDirs) ->
            val (allowedParentDirs, applyDirectoryFilter) =
                computeAllowedDirs(allowedDirs, blockedDirs)
            androidx.paging.Pager(
                config = defaultPagingConfig,
                pagingSourceFactory = {
                    musicDao.getFavoriteSongsPaginated(
                        allowedParentDirs = allowedParentDirs,
                        applyDirectoryFilter = applyDirectoryFilter,
                        sortOrder = sortOption.storageKey,
                        filterMode = storageFilter.value
                    )
                }
            ).flow
        }.map { pagingData ->
            pagingData.map { entity -> entity.toSong().copy(isFavorite = true) }
        }
    }

    override suspend fun getFavoriteSongsOnce(
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter
    ): List<Song> = withContext(Dispatchers.IO) {
        val allowedDirs = userPreferencesRepository.allowedDirectoriesFlow.first()
        val blockedDirs = userPreferencesRepository.blockedDirectoriesFlow.first()
        val (allowedParentDirs, applyDirectoryFilter) =
            computeAllowedDirs(allowedDirs, blockedDirs)
        musicDao.getFavoriteSongsList(
            allowedParentDirs = allowedParentDirs,
            applyDirectoryFilter = applyDirectoryFilter,
            filterMode = storageFilter.value
        )
            .map { entity -> entity.toSong().copy(isFavorite = true) }
    }
}
