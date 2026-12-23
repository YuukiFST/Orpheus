package com.yuukifst.orpheus.data.repository

import com.yuukifst.orpheus.data.model.Lyrics
import com.yuukifst.orpheus.data.model.LyricsSourcePreference
import com.yuukifst.orpheus.data.model.Song

interface LyricsRepository {
    suspend fun getStoredLyrics(song: Song): Pair<Lyrics, String>?

    suspend fun getLyrics(
        song: Song,
        sourcePreference: LyricsSourcePreference = LyricsSourcePreference.EMBEDDED_FIRST,
        forceRefresh: Boolean = false
    ): Lyrics?
    
    suspend fun fetchFromRemote(song: Song): Result<Pair<Lyrics, String>>
    
    suspend fun searchRemote(song: Song): Result<Pair<String, List<LyricsSearchResult>>>
  
    suspend fun searchRemoteByQuery(title: String, artist: String? = null): Result<Pair<String, List<LyricsSearchResult>>>
    
    suspend fun updateLyrics(songId: Long, lyricsContent: String)
    
    suspend fun resetLyrics(songId: Long)
    
    suspend fun resetAllLyrics()
    
    fun clearCache()

    suspend fun scanAndAssignLocalLrcFiles(
        songs: List<Song>,
        onProgress: suspend (current: Int, total: Int) -> Unit
    ): Int
}
