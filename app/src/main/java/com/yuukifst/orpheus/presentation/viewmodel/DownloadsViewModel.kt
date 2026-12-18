package com.yuukifst.orpheus.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.database.YouTubeDownloadDao
import com.yuukifst.orpheus.data.database.toYouTubeTrack
import com.yuukifst.orpheus.data.youtube.YouTubeDownloadRepository
import com.yuukifst.orpheus.data.youtube.model.YouTubeTrack
import com.yuukifst.orpheus.data.youtube.queue.ActiveDownloadProgress
import com.yuukifst.orpheus.data.youtube.queue.DownloadQueueState
import com.yuukifst.orpheus.data.youtube.queue.YouTubeDownloadQueue
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DownloadsUiState(
    val downloads: List<YouTubeTrack> = emptyList(),
    val snackbarMessage: String? = null,
)

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    downloadDao: YouTubeDownloadDao,
    private val downloadRepository: YouTubeDownloadRepository,
    private val downloadQueue: YouTubeDownloadQueue,
    private val playbackController: YouTubePlaybackController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DownloadsUiState())
    val uiState: StateFlow<DownloadsUiState> = _uiState.asStateFlow()

    /** Null until the database answers, so the screen never shows "No downloads yet" before it knows. */
    val downloads: StateFlow<List<YouTubeTrack>?> = downloadDao.observeAll()
        .map { entities -> entities.map { it.toYouTubeTrack() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val queueState: StateFlow<DownloadQueueState> = downloadQueue.state

    val downloadProgress: StateFlow<ActiveDownloadProgress?> = downloadQueue.progress

    init {
        viewModelScope.launch {
            downloads.collect { tracks ->
                _uiState.update { it.copy(downloads = tracks.orEmpty()) }
            }
        }
    }

    fun play(track: YouTubeTrack) {
        viewModelScope.launch {
            playbackController.playOnce(track)
        }
    }

    fun delete(videoId: String) {
        viewModelScope.launch {
            downloadRepository.delete(videoId)
            _uiState.update { it.copy(snackbarMessage = context.getString(R.string.downloads_snackbar_deleted)) }
        }
    }

    fun rename(videoId: String, displayTitle: String?) {
        viewModelScope.launch {
            downloadRepository.rename(videoId, displayTitle?.trim()?.takeIf { it.isNotBlank() })
            _uiState.update { it.copy(snackbarMessage = context.getString(R.string.downloads_snackbar_renamed)) }
        }
    }

    fun downloadNext(videoId: String) = downloadQueue.downloadNext(videoId)

    fun movePending(videoId: String, beforeVideoId: String?) = downloadQueue.move(videoId, beforeVideoId)

    fun moveToBottom(videoId: String) = downloadQueue.move(videoId, beforeVideoId = null)

    /** Removes [videoId] from the queue, cancelling it when it is the one downloading. */
    fun removeFromQueue(videoId: String) = downloadQueue.remove(videoId)

    fun retry(videoId: String) = downloadQueue.retry(videoId)

    fun retryAllFailed() = downloadQueue.retryAllFailed()

    fun clearSnackbarMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
