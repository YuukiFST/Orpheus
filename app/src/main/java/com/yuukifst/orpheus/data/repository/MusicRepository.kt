package com.yuukifst.orpheus.data.repository

import androidx.paging.PagingData
import com.yuukifst.orpheus.data.model.Album
import com.yuukifst.orpheus.data.model.Artist
import com.yuukifst.orpheus.data.model.Lyrics
import com.yuukifst.orpheus.data.model.LyricsSourcePreference
import com.yuukifst.orpheus.data.model.Playlist
import com.yuukifst.orpheus.data.model.SearchFilterType
import com.yuukifst.orpheus.data.model.SearchHistoryItem
import com.yuukifst.orpheus.data.model.SearchResultItem
import com.yuukifst.orpheus.data.model.Song
import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    fun getAudioFiles(): Flow<List<Song>>

    fun getPaginatedSongs(sortOption: com.yuukifst.orpheus.data.model.SortOption, storageFilter: com.yuukifst.orpheus.data.model.StorageFilter): Flow<PagingData<Song>>

    fun getPaginatedAlbums(
        sortOption: com.yuukifst.orpheus.data.model.SortOption,
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL,
        minTracks: Int = 1
    ): Flow<PagingData<Album>>

    fun getPaginatedArtists(
        sortOption: com.yuukifst.orpheus.data.model.SortOption,
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL
    ): Flow<PagingData<Artist>>

    fun getPaginatedFavoriteSongs(
        sortOption: com.yuukifst.orpheus.data.model.SortOption,
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL
    ): Flow<PagingData<Song>>

    fun getYouTubeFavoriteSongs(sortOption: com.yuukifst.orpheus.data.model.SortOption): Flow<List<Song>>

    suspend fun getFavoriteSongsOnce(
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL
    ): List<Song>

    suspend fun getFavoriteSongsPage(
        limit: Int,
        offset: Int,
        sortOption: com.yuukifst.orpheus.data.model.SortOption = com.yuukifst.orpheus.data.model.SortOption.LikedSongTitleAZ,
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL
    ): List<Song>

    fun getFavoriteSongCountFlow(
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL
    ): Flow<Int>

    fun getSongCountFlow(): Flow<Int>

    fun getCloudSongCountFlow(): Flow<Int>

    suspend fun getRandomSongs(limit: Int): List<Song>

    suspend fun getSongsPage(
        limit: Int,
        offset: Int,
        sortOption: com.yuukifst.orpheus.data.model.SortOption = com.yuukifst.orpheus.data.model.SortOption.SongDefaultOrder,
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL
    ): List<Song>

    suspend fun getAlbumsPage(
        limit: Int,
        offset: Int,
        sortOption: com.yuukifst.orpheus.data.model.SortOption = com.yuukifst.orpheus.data.model.SortOption.AlbumTitleAZ,
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL,
        minTracks: Int = 1
    ): List<Album>

    suspend fun getArtistsPage(
        limit: Int,
        offset: Int,
        sortOption: com.yuukifst.orpheus.data.model.SortOption = com.yuukifst.orpheus.data.model.SortOption.ArtistNameAZ,
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL
    ): List<Artist>

    suspend fun getFirstPlayableSong(): Song?

    fun getAlbums(
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL,
        minTracks: Int = 1
    ): Flow<List<Album>>

    fun getArtists(
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL
    ): Flow<List<Artist>>

    suspend fun getAllSongsOnce(): List<Song>

    fun getDistinctAlbumArtSongs(): Flow<List<Song>>

    fun getHomeMixPreviewSongs(limit: Int): Flow<List<Song>>

    fun getAlbumById(id: Long): Flow<Album?>

    fun getSongsForAlbum(albumId: Long): Flow<List<Song>>

    fun getSongsForArtist(artistId: Long): Flow<List<Song>>

    fun getSongsByIds(songIds: List<String>): Flow<List<Song>>

    suspend fun getSongByPath(path: String): Song?

    suspend fun invalidateCachesDependentOnAllowedDirectories()

    fun searchSongs(query: String, titleOnly: Boolean = false): Flow<List<Song>>
    fun searchAlbums(query: String, minTracks: Int = 1): Flow<List<Album>>
    fun searchArtists(query: String): Flow<List<Artist>>
    suspend fun searchPlaylists(query: String): List<Playlist>
    fun searchAll(query: String, filterType: SearchFilterType): Flow<List<SearchResultItem>>

    suspend fun getRecentSearchHistory(limit: Int): List<SearchHistoryItem>
    suspend fun deleteSearchHistoryItemByQuery(query: String)
    suspend fun clearSearchHistory()

    fun getMusicByGenre(genreId: String): Flow<List<Song>>

    suspend fun toggleFavoriteStatus(songId: String): Boolean

    suspend fun setFavoriteStatus(songId: String, isFavorite: Boolean)

    suspend fun setYouTubeFavorite(song: Song, isFavorite: Boolean)

    suspend fun reorderLikedSongs(orderedMediaIds: List<String>)

    suspend fun getLikedSongsInManualOrder(
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL,
    ): List<Song>

    suspend fun getFavoriteSongIdsOnce(): Set<String>

    fun getFavoriteSongIdsFlow(): Flow<Set<String>>

    fun getSong(songId: String): Flow<Song?>
    fun getArtistById(artistId: Long): Flow<Artist?>
    suspend fun getArtistIdByName(name: String): Long?
    fun getArtistsForSong(songId: Long): Flow<List<Artist>>

    fun getGenres(): Flow<List<com.yuukifst.orpheus.data.model.Genre>>

    suspend fun getLyrics(
        song: Song,
        sourcePreference: LyricsSourcePreference = LyricsSourcePreference.EMBEDDED_FIRST,
        forceRefresh: Boolean = false
    ): Lyrics?

    suspend fun getStoredLyrics(song: Song): Pair<Lyrics, String>?

    suspend fun getLyricsFromRemote(song: Song): Result<Pair<Lyrics, String>>

    suspend fun searchRemoteLyrics(song: Song): Result<Pair<String, List<LyricsSearchResult>>>

    suspend fun searchRemoteLyricsByQuery(title: String, artist: String? = null): Result<Pair<String, List<LyricsSearchResult>>>

    suspend fun updateLyrics(songId: Long, lyrics: String)

    suspend fun resetLyrics(songId: Long)

    suspend fun resetAllLyrics()

    fun getMusicFolders(
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter = com.yuukifst.orpheus.data.model.StorageFilter.ALL
    ): Flow<List<com.yuukifst.orpheus.data.model.MusicFolder>>

    suspend fun deleteById(id: Long)

    suspend fun getSongIdsSorted(
        sortOption: com.yuukifst.orpheus.data.model.SortOption,
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter
    ): List<Long>

    suspend fun getFavoriteSongIdsSorted(
        sortOption: com.yuukifst.orpheus.data.model.SortOption,
        storageFilter: com.yuukifst.orpheus.data.model.StorageFilter
    ): List<Long>

    suspend fun getSongIdByContentUri(contentUri: String): Long?
}
