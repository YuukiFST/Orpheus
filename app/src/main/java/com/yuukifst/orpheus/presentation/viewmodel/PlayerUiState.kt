package com.yuukifst.orpheus.presentation.viewmodel

import androidx.compose.runtime.Immutable
import com.yuukifst.orpheus.data.model.FolderSource
import com.yuukifst.orpheus.data.model.MusicFolder
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.data.model.SortOption
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class PlayerUiState(
    val currentPlaybackQueue: ImmutableList<Song> = persistentListOf(),
    val currentQueueSourceName: String = "All Songs",
    val musicFolders: ImmutableList<MusicFolder> = persistentListOf(),
    val isLoadingInitialSongs: Boolean = true,
    val currentFolder: MusicFolder? = null,
    val currentFolderPath: String? = null,
    val folderSource: FolderSource = FolderSource.INTERNAL,
    val folderSourceRootPath: String = "",
    val isSdCardAvailable: Boolean = false,
    val isFoldersPlaylistView: Boolean = false,
    val preparingSongId: String? = null,
    val isLoadingLibraryCategories: Boolean = true,
    val isAlbumsListView: Boolean = false,
    val currentFavoriteSortOption: SortOption = SortOption.LikedSongDateLiked,
    val currentAlbumSortOption: SortOption = SortOption.AlbumTitleAZ,
    val currentArtistSortOption: SortOption = SortOption.ArtistNameAZ,
    val currentFolderSortOption: SortOption = SortOption.FolderNameAZ,
    val folderBackGestureNavigationEnabled: Boolean = true,
    val currentSongSortOption: SortOption = SortOption.SongTitleAZ,
    val isSyncingLibrary: Boolean = false,
    val currentStorageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL,
    val hideLocalMedia: Boolean = false,
    val showQueueItemUndoBar: Boolean = false,
    val lastRemovedQueueSong: Song? = null,
    val lastRemovedQueueIndex: Int = -1
)
