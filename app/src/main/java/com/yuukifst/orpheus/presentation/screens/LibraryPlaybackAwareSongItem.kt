package com.yuukifst.orpheus.presentation.screens

import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.presentation.components.subcomps.EnhancedSongListItem
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.presentation.viewmodel.StablePlayerState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Immutable
internal data class LibrarySongPlaybackUiState(
    val isCurrentSong: Boolean = false,
    val isPlaying: Boolean = false
)

private fun StablePlayerState.playbackUiStateFor(songId: String): LibrarySongPlaybackUiState {
    val isCurrentSong = currentSong?.id == songId
    return LibrarySongPlaybackUiState(isCurrentSong = isCurrentSong, isPlaying = isCurrentSong && isPlaying)
}

// Starts from the player's current value, so the playing row is highlighted on the first frame
// of a screen or tab instead of fading in one frame later.
@OptIn(UnstableApi::class)
@Composable
internal fun rememberSongPlaybackUiState(songId: String, playerViewModel: PlayerViewModel): State<LibrarySongPlaybackUiState> =
    remember(songId, playerViewModel) {
        playerViewModel.stablePlayerState
            .map { it.playbackUiStateFor(songId) }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = playerViewModel.stablePlayerState.value.playbackUiStateFor(songId))

@OptIn(UnstableApi::class)
@Composable
internal fun LibraryPlaybackAwareSongItem(
    song: Song,
    playerViewModel: PlayerViewModel,
    showAlbumArt: Boolean = true,
    isSelected: Boolean = false,
    selectionIndex: Int? = null,
    isSelectionMode: Boolean = false,
    enterIndex: Int? = null,
    onLongPress: () -> Unit = {},
    onMoreOptionsClick: (Song) -> Unit,
    onClick: () -> Unit
) {
    val playbackUiState by rememberSongPlaybackUiState(song.id, playerViewModel)

    EnhancedSongListItem(
        enterIndex = enterIndex,
        song = song,
        isPlaying = playbackUiState.isPlaying,
        isCurrentSong = playbackUiState.isCurrentSong,
        isLoading = false,
        showAlbumArt = showAlbumArt,
        isSelected = isSelected,
        selectionIndex = selectionIndex,
        isSelectionMode = isSelectionMode,
        customShape = null,
        onLongPress = onLongPress,
        onMoreOptionsClick = onMoreOptionsClick,
        onClick = onClick
    )
}
