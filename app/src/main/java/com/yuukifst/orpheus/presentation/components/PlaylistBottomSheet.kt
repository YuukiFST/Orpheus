package com.yuukifst.orpheus.presentation.components
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import com.yuukifst.orpheus.ui.theme.OrpheusSearchBarShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.data.model.isSmartPlaylist
import com.yuukifst.orpheus.presentation.components.subcomps.LibraryActionRow
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.presentation.viewmodel.PlaylistUiState
import com.yuukifst.orpheus.presentation.viewmodel.PlaylistViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistBottomSheet(
    playlistUiState: PlaylistUiState,
    songs: ImmutableList<Song>,
    onDismiss: () -> Unit,
    bottomBarHeight: Dp,
    playerViewModel: PlayerViewModel,
    playlistViewModel: PlaylistViewModel = hiltViewModel(),
    currentPlaylistId: String? = null
) {
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    val sheetState = rememberModalSheetState(
        confirmValueChange = { true }
    )

    var searchQuery by remember { mutableStateOf("") }
    val editablePlaylists = remember(playlistUiState.playlists) {
        playlistUiState.playlists.filterNot { it.isSmartPlaylist }.toImmutableList()
    }
    val filteredPlaylists = remember(searchQuery, editablePlaylists) {
        if (searchQuery.isBlank()) editablePlaylists
        else editablePlaylists.filter { it.name.contains(searchQuery, true) }.toImmutableList()
    }
    val singleSongId = songs.singleOrNull()?.id
    var youtubeMemberPlaylistIds by remember(singleSongId) { mutableStateOf<Set<String>?>(null) }
    LaunchedEffect(singleSongId) {
        youtubeMemberPlaylistIds = singleSongId?.let { playlistViewModel.playlistIdsContainingSong(it) }
    }
    val selectedPlaylists = remember(singleSongId) {
        mutableStateMapOf<String, Boolean>()
    }
    LaunchedEffect(singleSongId, youtubeMemberPlaylistIds, editablePlaylists) {
        if (singleSongId != null && youtubeMemberPlaylistIds == null) return@LaunchedEffect
        editablePlaylists.forEach { playlist ->
            if (!selectedPlaylists.containsKey(playlist.id)) {
                selectedPlaylists[playlist.id] = if (singleSongId != null) {
                    val youtubeIds = youtubeMemberPlaylistIds.orEmpty()
                    playlist.songIds.contains(singleSongId) || playlist.id in youtubeIds
                } else {
                    false
                }
            }
        }
    }

    val isAnyPlaylistSelected = selectedPlaylists.values.any { it }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentWindowInsets = { BottomSheetDefaults.modalWindowInsets }
    ) {
        val playlistCreatedToast = stringResource(R.string.playlist_created_songs_added_toast)
        val songsAddedToast = stringResource(R.string.playlist_songs_added_toast)
        val savedToast = stringResource(R.string.playlist_saved_toast)

        Column(modifier = Modifier.fillMaxSize()) {
            LibrarySheetTitle(
                text = if (songs.size > 1) {
                    stringResource(R.string.playlist_picker_add_songs_title, songs.size)
                } else {
                    stringResource(R.string.playlist_picker_select_playlists)
                }
            )
            val keyboardController = LocalSoftwareKeyboardController.current
            OutlinedTextField(
                value = searchQuery,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.search_playlists_hint)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs),
                shape = OrpheusSearchBarShape,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) IconButton(onClick = {
                        searchQuery = ""
                    }) { Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.cd_clear_search)) }
                }
            )

            LibraryActionRow(
                onMainActionClick = {
                    showCreatePlaylistDialog = true
                },
                showSortButton = false,
                showImportButton = false,
                onSortClick = { },
                isPlaylistTab = true,
                isFoldersTab = false,
                currentFolder = null,
                folderRootPath = "",
                folderRootLabel = "Internal Storage",
                onFolderClick = { },
                onNavigateBack = { }
            )

            Box(modifier = Modifier.weight(1f)) {
                PlaylistContainer(
                    playlistUiState = playlistUiState,
                    isRefreshing = false,
                    onRefresh = { },
                    bottomBarHeight = 0.dp,
                    navController = null,
                    playerViewModel = playerViewModel,
                    isAddingToPlaylist = true,
                    currentSong = songs.firstOrNull() ?: Song.emptySong(),
                    filteredPlaylists = filteredPlaylists,
                    selectedPlaylists = selectedPlaylists
                )
            }

            LibrarySheetPrimaryButton(
                text = stringResource(if (songs.size > 1) R.string.song_picker_action_add else R.string.action_save),
                icon = Icons.Rounded.Save,
                enabled = isAnyPlaylistSelected,
                onClick = {
                    if (songs.size == 1) {
                        playlistViewModel.addOrRemoveSongFromPlaylists(
                            songs.first().id,
                            selectedPlaylists.filter { it.value }.keys.toList(),
                            currentPlaylistId
                        )
                    } else {
                        val selectedPlaylistIds = selectedPlaylists.filter { it.value }.keys.toList()
                        if (selectedPlaylistIds.isNotEmpty()) {
                            playlistViewModel.addSongsToPlaylists(
                                songs.map { it.id },
                                selectedPlaylistIds
                            )
                        }
                    }
                    onDismiss()
                    playerViewModel.sendToast(if (songs.size > 1) songsAddedToast else savedToast)
                    playerViewModel.multiSelectionStateHolder.clearSelection()
                }
            )
        }

        if (showCreatePlaylistDialog) {
            CreatePlaylistDialogRedesigned(
                onDismiss = { showCreatePlaylistDialog = false },
                onCreate = { name ->
                    playlistViewModel.createPlaylist(name, songIds = songs.map { it.id })
                    showCreatePlaylistDialog = false
                    onDismiss()
                    playerViewModel.sendToast(playlistCreatedToast)
                }
            )
        }
    }
}
