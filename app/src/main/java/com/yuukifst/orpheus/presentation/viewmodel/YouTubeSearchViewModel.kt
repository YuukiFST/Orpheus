package com.yuukifst.orpheus.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.database.SearchHistoryDao
import com.yuukifst.orpheus.data.database.SearchHistoryEntity
import com.yuukifst.orpheus.data.database.YouTubeDownloadDao
import com.yuukifst.orpheus.data.database.toSearchHistoryItem
import com.yuukifst.orpheus.data.model.Playlist
import com.yuukifst.orpheus.data.model.SearchHistoryItem
import com.yuukifst.orpheus.data.playlist.PlaylistYouTubeMembership
import com.yuukifst.orpheus.data.preferences.PlaylistPreferencesRepository
import com.yuukifst.orpheus.data.preferences.UserPreferencesRepository
import com.yuukifst.orpheus.data.preferences.DEFAULT_YOUTUBE_SEARCH_DEBOUNCE_MS
import com.yuukifst.orpheus.data.preferences.YouTubeResultLanguage
import com.yuukifst.orpheus.data.preferences.YouTubeSearchFilterPreferences
import com.yuukifst.orpheus.data.youtube.BlockedYouTubeChannel
import com.yuukifst.orpheus.data.youtube.YouTubeSearchRepository
import com.yuukifst.orpheus.data.youtube.YouTubeStreamExtractor
import com.yuukifst.orpheus.data.youtube.YouTubeSuggestionRepository
import com.yuukifst.orpheus.data.youtube.filterBlockedChannels
import com.yuukifst.orpheus.data.youtube.filterByResultLanguage
import com.yuukifst.orpheus.data.youtube.model.YouTubeTrack
import com.yuukifst.orpheus.data.youtube.queue.ActiveDownloadProgress
import com.yuukifst.orpheus.data.youtube.queue.EnqueueResult
import com.yuukifst.orpheus.data.youtube.queue.YouTubeDownloadQueue
import com.yuukifst.orpheus.data.youtube.toBlockedChannelOrNull
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import timber.log.Timber

/** Reserved id of the "Listen later" playlist, so renaming it keeps it the save target. */
internal const val LISTEN_LATER_PLAYLIST_ID = "listen_later"

enum class TrackDownloadStatus { QUEUED, DOWNLOADING, DOWNLOADED }

data class YouTubeSearchUiState(
    val query: String = "",
    val results: List<YouTubeTrack> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val searchHistory: List<SearchHistoryItem> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false,
    val error: String? = null,
    val snackbarMessage: String? = null,
)

@HiltViewModel
class YouTubeSearchViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val searchRepository: YouTubeSearchRepository,
    private val suggestionRepository: YouTubeSuggestionRepository,
    private val searchHistoryDao: SearchHistoryDao,
    private val downloadQueue: YouTubeDownloadQueue,
    downloadDao: YouTubeDownloadDao,
    private val playlistPreferencesRepository: PlaylistPreferencesRepository,
    private val playlistYouTubeMembership: PlaylistYouTubeMembership,
    private val playbackController: YouTubePlaybackController,
    private val streamExtractor: YouTubeStreamExtractor,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val searchFilterPreferences: YouTubeSearchFilterPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(YouTubeSearchUiState())
    val uiState: StateFlow<YouTubeSearchUiState> = _uiState.asStateFlow()

    /** Download status per videoId; tracks absent from the map are not downloaded or queued. */
    val downloadStatuses: StateFlow<Map<String, TrackDownloadStatus>> = combine(
        downloadQueue.state,
        downloadDao.observeAll(),
    ) { queue, downloaded ->
        buildMap {
            downloaded.forEach { put(it.videoId, TrackDownloadStatus.DOWNLOADED) }
            queue.pending.forEach { put(it.videoId, TrackDownloadStatus.QUEUED) }
            queue.current?.let { put(it.videoId, TrackDownloadStatus.DOWNLOADING) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val downloadProgress: StateFlow<ActiveDownloadProgress?> = downloadQueue.progress

    private var debouncedSearchJob: Job? = null
    private var debouncedSuggestionJob: Job? = null
    private var prefetchJob: Job? = null
    private val latestSearchRequestId = AtomicLong(0L)
    private var activeNetworkQuery: String? = null
    @Volatile private var searchAsYouTypeEnabled = true
    @Volatile private var searchDebounceMs = DEFAULT_YOUTUBE_SEARCH_DEBOUNCE_MS.toLong()
    @Volatile private var resultLanguage = YouTubeResultLanguage.ANY
    @Volatile private var blockedChannels: List<BlockedYouTubeChannel> = emptyList()
    // Unfiltered list behind `results`, so changing a filter re-filters what is on screen.
    private var lastRawResults: List<YouTubeTrack> = emptyList()

    private companion object {
        const val SEARCH_DEBOUNCE_CACHED_MS = 0L
        const val SUGGESTION_DEBOUNCE_MS = 150L
        const val MIN_QUERY_LENGTH = 2
    }

    init {
        refreshSearchHistory()
        viewModelScope.launch {
            playlistPreferencesRepository.userPlaylistsFlow.collect { playlists ->
                _uiState.update { it.copy(playlists = playlists) }
            }
        }
        viewModelScope.launch {
            playbackController.playbackErrors.collect { message ->
                if (message.isNotBlank()) {
                    _uiState.update { it.copy(snackbarMessage = message) }
                }
            }
        }
        viewModelScope.launch {
            userPreferencesRepository.youtubeSearchAsYouTypeFlow.collect { enabled ->
                searchAsYouTypeEnabled = enabled
            }
        }
        viewModelScope.launch {
            userPreferencesRepository.youtubeSearchDebounceMsFlow.collect { debounceMs ->
                searchDebounceMs = debounceMs.toLong()
            }
        }
        viewModelScope.launch {
            searchFilterPreferences.searchRegionFlow.collect { code ->
                searchRepository.setContentCountry(code)
            }
        }
        viewModelScope.launch {
            searchFilterPreferences.resultLanguageFlow.collect { language ->
                resultLanguage = language
                refilterShownResults()
            }
        }
        viewModelScope.launch {
            searchFilterPreferences.blockedChannelsFlow.collect { channels ->
                blockedChannels = channels
                refilterShownResults()
            }
        }
    }

    private fun refilterShownResults() {
        // A cleared query shows no results even though the last search is still remembered.
        if (lastRawResults.isEmpty() || _uiState.value.query.isBlank()) return
        _uiState.update { it.copy(results = visibleResults(lastRawResults)) }
    }

    private fun visibleResults(results: List<YouTubeTrack>): List<YouTubeTrack> {
        lastRawResults = results
        return filterByResultLanguage(filterBlockedChannels(results, blockedChannels), resultLanguage)
    }

    fun updateQuery(query: String) {
        _uiState.update { it.copy(query = query, error = null) }
        debouncedSearchJob?.cancel()
        debouncedSuggestionJob?.cancel()

        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            _uiState.update {
                it.copy(
                    results = emptyList(),
                    suggestions = emptyList(),
                    isLoading = false,
                    hasSearched = false,
                )
            }
            return
        }

        if (!searchAsYouTypeEnabled) {
            return
        }

        if (trimmed.length >= MIN_QUERY_LENGTH) {
            searchRepository.searchCachedOnly(trimmed)?.let(::visibleResults)?.let { cached ->
                _uiState.update {
                    it.copy(
                        results = cached,
                        isLoading = false,
                        error = null,
                        hasSearched = true,
                        suggestions = emptyList(),
                    )
                }
            }
        }

        debouncedSuggestionJob = viewModelScope.launch {
            delay(SUGGESTION_DEBOUNCE_MS)
            if (trimmed.length < MIN_QUERY_LENGTH) {
                _uiState.update { it.copy(suggestions = emptyList()) }
                return@launch
            }
            val suggestions = suggestionRepository.suggestions(trimmed)
            _uiState.update { state ->
                if (state.query.trim() != trimmed) state else state.copy(suggestions = suggestions)
            }
        }

        debouncedSearchJob = viewModelScope.launch {
            val cachedAlready = searchRepository.searchCachedOnly(trimmed) != null
            delay(if (cachedAlready) SEARCH_DEBOUNCE_CACHED_MS else searchDebounceMs)
            if (trimmed.length < MIN_QUERY_LENGTH) {
                _uiState.update { it.copy(results = emptyList(), isLoading = false, hasSearched = false) }
                return@launch
            }
            executeSearch(trimmed, saveHistory = false)
        }
    }

    fun search(query: String) {
        debouncedSearchJob?.cancel()
        debouncedSuggestionJob?.cancel()
        val trimmed = query.trim()
        _uiState.update { it.copy(query = trimmed, error = null) }
        if (trimmed.isBlank()) {
            _uiState.update {
                it.copy(
                    results = emptyList(),
                    suggestions = emptyList(),
                    isLoading = false,
                    hasSearched = false,
                )
            }
            return
        }
        viewModelScope.launch {
            executeSearch(trimmed, saveHistory = true)
        }
    }

    fun searchSuggestion(text: String) {
        debouncedSearchJob?.cancel()
        debouncedSuggestionJob?.cancel()
        val trimmed = text.trim()
        _uiState.update { it.copy(query = trimmed, error = null) }
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            executeSearch(trimmed, saveHistory = true)
        }
    }

    fun warmUpConnection() {
        viewModelScope.launch(Dispatchers.IO) {
            searchRepository.warmUpConnection()
        }
    }

    private suspend fun executeSearch(trimmed: String, saveHistory: Boolean) {
        val requestId = latestSearchRequestId.incrementAndGet()

        searchRepository.searchCachedOnly(trimmed)?.let(::visibleResults)?.let { cached ->
            if (requestId != latestSearchRequestId.get()) return
            _uiState.update {
                it.copy(
                    results = cached,
                    isLoading = false,
                    error = null,
                    hasSearched = true,
                    suggestions = emptyList(),
                )
            }
            prefetchTopResult(cached)
            if (saveHistory) {
                persistSearchHistory(trimmed)
            }
            return
        }

        if (activeNetworkQuery != null && activeNetworkQuery != trimmed) {
            searchRepository.cancelActiveRequest()
        }
        activeNetworkQuery = trimmed
        _uiState.update { it.copy(isLoading = true, error = null, hasSearched = true) }
        try {
            var prefetchedVideoId: String? = null
            searchRepository.searchProgressive(trimmed).collect { rawResults ->
                if (requestId != latestSearchRequestId.get()) return@collect
                val results = visibleResults(rawResults)
                _uiState.update {
                    it.copy(results = results, isLoading = false, suggestions = emptyList())
                }
                val firstId = results.firstOrNull()?.videoId
                if (firstId != null && firstId != prefetchedVideoId) {
                    prefetchedVideoId = firstId
                    prefetchTopResult(results)
                }
            }
            if (requestId != latestSearchRequestId.get()) return
            if (saveHistory) {
                persistSearchHistory(trimmed)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (error: Exception) {
            if (requestId != latestSearchRequestId.get()) return
            val message = error.message.orEmpty()
            if (message.contains("cancel", ignoreCase = true)) {
                _uiState.update { it.copy(isLoading = false) }
                return
            }
            Timber.w(error, "YouTube search failed: %s", message)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = context.getString(R.string.ui_polish_3_youtube_search_failed),
                )
            }
        } finally {
            if (activeNetworkQuery == trimmed) {
                activeNetworkQuery = null
            }
        }
    }

    private fun prefetchTopResult(results: List<YouTubeTrack>) {
        val videoId = results.firstOrNull()?.videoId ?: return
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch(Dispatchers.IO) {
            streamExtractor.prefetchBestAudio(videoId)
        }
    }

    private fun persistSearchHistory(trimmed: String) {
        viewModelScope.launch(Dispatchers.IO) {
            searchHistoryDao.deleteByQuery(trimmed)
            searchHistoryDao.insert(
                SearchHistoryEntity(query = trimmed, timestamp = System.currentTimeMillis()),
            )
            refreshSearchHistory()
        }
    }

    fun searchChannel(channelName: String) {
        search(channelName)
    }

    fun playOnce(track: YouTubeTrack) {
        val query = _uiState.value.query.trim()
        if (query.length >= MIN_QUERY_LENGTH) {
            persistSearchHistory(query)
        }
        viewModelScope.launch {
            playbackController.playOnce(track)
        }
    }

    /** Hides every result from the channel that published [track], now and in later searches. */
    fun blockChannel(track: YouTubeTrack) {
        val channel = track.toBlockedChannelOrNull() ?: return
        viewModelScope.launch {
            searchFilterPreferences.blockChannel(channel)
        }
    }

    fun unblockChannel(track: YouTubeTrack) {
        val channel = track.toBlockedChannelOrNull() ?: return
        viewModelScope.launch {
            searchFilterPreferences.unblockChannel(channel)
        }
    }

    fun addToQueue(track: YouTubeTrack) {
        viewModelScope.launch {
            playbackController.addToQueue(track)
        }
    }

    fun addToPlaylist(track: YouTubeTrack, playlistId: String) {
        viewModelScope.launch {
            addToPlaylistInternal(track, playlistId)
        }
    }

    fun createPlaylistAndAdd(track: YouTubeTrack, name: String) {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@launch
            val playlist = playlistPreferencesRepository.createPlaylist(trimmed, emptyList())
            addToPlaylistInternal(track, playlist.id, playlist.name)
        }
    }

    /** Saves [track] to the "Listen later" playlist, creating it as [defaultPlaylistName] on first use. */
    fun saveToListenLater(track: YouTubeTrack, defaultPlaylistName: String) {
        viewModelScope.launch {
            val playlist = playlistPreferencesRepository.getPlaylistsOnce()
                .find { it.id == LISTEN_LATER_PLAYLIST_ID }
                ?: playlistPreferencesRepository.createPlaylist(
                    name = defaultPlaylistName,
                    customId = LISTEN_LATER_PLAYLIST_ID,
                )
            addToPlaylistInternal(track, playlist.id, playlist.name)
        }
    }

    private suspend fun addToPlaylistInternal(
        track: YouTubeTrack,
        playlistId: String,
        playlistName: String? = null,
    ) {
        if (playlistId in playlistYouTubeMembership.playlistIdsContainingVideo(track.videoId)) {
            _uiState.update { it.copy(snackbarMessage = "Already in playlist") }
            return
        }
        playlistYouTubeMembership.addYouTubeTrackToPlaylist(playlistId, track)
        val resolvedName = playlistName
            ?: _uiState.value.playlists.find { it.id == playlistId }?.name
            ?: "playlist"
        _uiState.update { it.copy(snackbarMessage = "Added to $resolvedName") }
    }

    /** Adds [track] to the download queue; with [next], it starts right after the current download. */
    fun download(track: YouTubeTrack, next: Boolean = false) {
        viewModelScope.launch {
            val result = downloadQueue.enqueue(track)
            val movesUp = next && (result == EnqueueResult.ADDED || result == EnqueueResult.ALREADY_QUEUED)
            if (movesUp) downloadQueue.downloadNext(track.videoId)
            val messageRes = when {
                movesUp -> R.string.downloads_snackbar_added_next
                result == EnqueueResult.ADDED -> R.string.downloads_snackbar_added
                result == EnqueueResult.ALREADY_DOWNLOADED -> R.string.downloads_snackbar_already_downloaded
                else -> R.string.downloads_snackbar_already_queued
            }
            _uiState.update { it.copy(snackbarMessage = context.getString(messageRes)) }
        }
    }

    fun deleteSearchHistoryItem(query: String) {
        viewModelScope.launch {
            searchHistoryDao.deleteByQuery(query)
            refreshSearchHistory()
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            searchHistoryDao.clearAll()
            refreshSearchHistory()
        }
    }

    fun clearSnackbarMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun refreshSearchHistory() {
        viewModelScope.launch {
            val history = searchHistoryDao.getRecentSearches(20).map { it.toSearchHistoryItem() }
            _uiState.update { it.copy(searchHistory = history) }
        }
    }
}
