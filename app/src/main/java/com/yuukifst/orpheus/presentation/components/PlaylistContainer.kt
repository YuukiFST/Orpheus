package com.yuukifst.orpheus.presentation.components
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import com.yuukifst.orpheus.ui.theme.OrpheusSearchBarShape
import com.yuukifst.orpheus.presentation.screens.LibraryMediaRow
import com.yuukifst.orpheus.presentation.screens.ListExtraBottomGap
import com.yuukifst.orpheus.presentation.screens.SelectionBadge

import com.yuukifst.orpheus.presentation.navigation.navigateSafely

import androidx.compose.animation.core.animateFloatAsState
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.yuukifst.orpheus.data.model.StorageFilter
import com.yuukifst.orpheus.presentation.screens.LibraryExpressiveEmptyState
import com.yuukifst.orpheus.data.model.LibraryTabId
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Playlist
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.data.model.SortOption
import com.yuukifst.orpheus.data.model.isSmartPlaylist
import com.yuukifst.orpheus.presentation.utils.LocalAppHapticsConfig
import com.yuukifst.orpheus.presentation.utils.performAppCompatHapticFeedback
import com.yuukifst.orpheus.presentation.navigation.Screen
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.presentation.viewmodel.PlaylistUiState
import com.yuukifst.orpheus.utils.formatSongCount
import kotlinx.coroutines.flow.map
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlaylistContainer(
    playlistUiState: PlaylistUiState,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    bottomBarHeight: Dp,
    currentSong: Song? = null,
    navController: NavController?,
    playerViewModel: PlayerViewModel,
    isAddingToPlaylist: Boolean = false,
    selectedPlaylists: SnapshotStateMap<String, Boolean>? = null,
    filteredPlaylists: ImmutableList<Playlist> = playlistUiState.playlists,
    currentSortOption: SortOption? = null,
    isSelectionMode: Boolean = false,
    selectedPlaylistIds: Set<String> = emptySet(),
    onPlaylistLongPress: (Playlist) -> Unit = {},
    onPlaylistSelectionToggle: (Playlist) -> Unit = {},
    isReorderModeEnabled: Boolean = false,
    onReorderPersist: (List<String>) -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val waitingForPlaylists = playlistUiState.isLoading && filteredPlaylists.isEmpty()
        val showPlaylistSpinner = rememberDelayedLoading(waitingForPlaylists)
        if (waitingForPlaylists) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) { if (showPlaylistSpinner) CircularProgressIndicator(modifier = Modifier.size(40.dp)) }
        }

        if (filteredPlaylists.isEmpty() && !playlistUiState.isLoading) {
            LibraryExpressiveEmptyState(
                tabId = LibraryTabId.PLAYLISTS,
                storageFilter = StorageFilter.ALL,
                bottomBarHeight = bottomBarHeight
            )
        } else {
            if (isAddingToPlaylist) {
                PlaylistItems(
                    currentSong = currentSong,
                    bottomBarHeight = bottomBarHeight,
                    navController = navController,
                    playerViewModel = playerViewModel,
                    isAddingToPlaylist = true,
                    filteredPlaylists = filteredPlaylists,
                    selectedPlaylists = selectedPlaylists,
                    currentSortOption = currentSortOption
                )
            } else {
                val playlistPullToRefreshState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    state = playlistPullToRefreshState,
                    modifier = Modifier.fillMaxSize(),
                    indicator = {
                        PullToRefreshDefaults.Indicator(
                            state = playlistPullToRefreshState,
                            isRefreshing = isRefreshing,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                ) {
                    PlaylistItems(
                        bottomBarHeight = bottomBarHeight,
                        navController = navController,
                        playerViewModel = playerViewModel,
                        filteredPlaylists = filteredPlaylists,
                        currentSortOption = currentSortOption,
                        isSelectionMode = isSelectionMode,
                        selectedPlaylistIds = selectedPlaylistIds,
                        onPlaylistLongPress = onPlaylistLongPress,
                        onPlaylistSelectionToggle = onPlaylistSelectionToggle,
                        isReorderModeEnabled = isReorderModeEnabled,
                        onReorderPersist = onReorderPersist,
                    )
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun PlaylistItems(
    bottomBarHeight: Dp,
    navController: NavController?,
    currentSong: Song? = null,
    playerViewModel: PlayerViewModel,
    isAddingToPlaylist: Boolean = false,
    filteredPlaylists: ImmutableList<Playlist>,
    currentSortOption: SortOption? = null,
    selectedPlaylists: SnapshotStateMap<String, Boolean>? = null,
    isSelectionMode: Boolean = false,
    selectedPlaylistIds: Set<String> = emptySet(),
    onPlaylistLongPress: (Playlist) -> Unit = {},
    onPlaylistSelectionToggle: (Playlist) -> Unit = {},
    isReorderModeEnabled: Boolean = false,
    onReorderPersist: (List<String>) -> Unit = {},
) {
    val stablePlayerState by playerViewModel.stablePlayerState.collectAsStateWithLifecycle()
    val view = LocalView.current
    val appHapticsConfig = LocalAppHapticsConfig.current
    val reorderPlaylistCd = stringResource(R.string.presentation_batch_b_reorder_songs)
    val userPlaylists = remember(filteredPlaylists) {
        filteredPlaylists.filterNot { it.isSmartPlaylist }
    }
    val smartPlaylists = remember(filteredPlaylists) {
        filteredPlaylists.filter { it.isSmartPlaylist }
    }
    val canDrag = isReorderModeEnabled && !isSelectionMode && !isAddingToPlaylist
    var localReorderableUserPlaylists by remember(userPlaylists) {
        mutableStateOf(userPlaylists.toList())
    }
    var lastMovedFrom by remember { mutableStateOf<Int?>(null) }
    var lastMovedTo by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(userPlaylists) {
        localReorderableUserPlaylists = userPlaylists.toList()
    }

    val listState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(
        lazyListState = listState,
        onMove = { from, to ->
            if (to.index >= localReorderableUserPlaylists.size) return@rememberReorderableLazyListState
            localReorderableUserPlaylists = localReorderableUserPlaylists.toMutableList().apply {
                add(to.index, removeAt(from.index))
            }
            if (lastMovedFrom == null) {
                lastMovedFrom = from.index
            }
            lastMovedTo = to.index
        },
    )

    LaunchedEffect(reorderableState.isAnyItemDragging, canDrag) {
        if (canDrag && !reorderableState.isAnyItemDragging && lastMovedFrom != null && lastMovedTo != null) {
            onReorderPersist(localReorderableUserPlaylists.map { it.id })
            lastMovedFrom = null
            lastMovedTo = null
        } else if (!canDrag && !reorderableState.isAnyItemDragging) {
            lastMovedFrom = null
            lastMovedTo = null
        }
    }

    val playlistFastScrollLabelProvider = remember(localReorderableUserPlaylists, smartPlaylists, currentSortOption, canDrag) {
        { index: Int ->
            val playlist = when {
                index < localReorderableUserPlaylists.size -> localReorderableUserPlaylists.getOrNull(index)
                else -> smartPlaylists.getOrNull(index - localReorderableUserPlaylists.size)
            }
            playlistFastScrollLabel(
                playlist = playlist,
                sortOption = currentSortOption
            )
        }
    }
    var lastHandledPlaylistSortKey by remember { mutableStateOf(currentSortOption?.storageKey) }
    var pendingPlaylistSortScrollReset by remember { mutableStateOf(false) }

    LaunchedEffect(currentSortOption) {
        val currentSortKey = currentSortOption?.storageKey ?: return@LaunchedEffect
        if (currentSortKey == lastHandledPlaylistSortKey) return@LaunchedEffect
        lastHandledPlaylistSortKey = currentSortKey
        pendingPlaylistSortScrollReset = true
        listState.scrollToItem(0)
    }

    LaunchedEffect(filteredPlaylists, pendingPlaylistSortScrollReset) {
        if (!pendingPlaylistSortScrollReset) return@LaunchedEffect
        listState.scrollToItem(0)
        pendingPlaylistSortScrollReset = false
    }

    @Composable
    fun PlaylistListRow(
        playlist: Playlist,
        isDragging: Boolean,
        dragHandle: (@Composable () -> Unit)?,
    ) {
        val rememberedOnClick = remember(playlist.id) {
            {
                if (isAddingToPlaylist && currentSong != null && selectedPlaylists != null) {
                    val currentSelection = selectedPlaylists[playlist.id] ?: false
                    selectedPlaylists[playlist.id] = !currentSelection
                } else if (isSelectionMode) {
                    onPlaylistSelectionToggle(playlist)
                } else {
                    navController?.navigateSafely(Screen.PlaylistDetail.createRoute(playlist.id))
                }
            }
        }
        val selectionIndex = remember(playlist.id, selectedPlaylistIds) {
            if (selectedPlaylistIds.contains(playlist.id)) {
                selectedPlaylistIds.toList().indexOf(playlist.id)
            } else {
                -1
            }
        }
        val dragLift by animateFloatAsState(
            targetValue = if (isDragging) 1f else 0f,
            animationSpec = OrpheusMotion.openTween(),
            label = "playlistReorderLift"
        )
        val dragColor = MaterialTheme.colorScheme.surfaceContainerHigh
        PlaylistItem(
            playlist = playlist,
            playerViewModel = playerViewModel,
            onClick = { rememberedOnClick() },
            isAddingToPlaylist = isAddingToPlaylist,
            selectedPlaylists = selectedPlaylists,
            isSelectionMode = isSelectionMode,
            isSelected = selectedPlaylistIds.contains(playlist.id),
            selectionIndex = selectionIndex,
            onLongPress = { onPlaylistLongPress(playlist) },
            onPlaylistSelectionToggle = { onPlaylistSelectionToggle(playlist) },
            modifier = Modifier.drawBehind {
                if (dragLift > 0f) drawRect(dragColor, alpha = dragLift)
            },
            dragHandle = dragHandle,
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = bottomBarHeight + MiniPlayerHeight + ListExtraBottomGap),
            userScrollEnabled = !reorderableState.isAnyItemDragging,
        ) {
            itemsIndexed(
                items = localReorderableUserPlaylists,
                key = { _, playlist -> playlist.id },
                contentType = { _, _ -> "user_playlist" },
            ) { _, playlist ->
                if (canDrag) {
                    ReorderableItem(
                        state = reorderableState,
                        key = playlist.id,
                    ) { isDragging ->
                        PlaylistListRow(
                            playlist = playlist,
                            isDragging = isDragging,
                            dragHandle = {
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier
                                        .draggableHandle(
                                            onDragStarted = {
                                                performAppCompatHapticFeedback(
                                                    view,
                                                    appHapticsConfig,
                                                    HapticFeedbackConstantsCompat.GESTURE_START,
                                                )
                                            },
                                            onDragStopped = {
                                                performAppCompatHapticFeedback(
                                                    view,
                                                    appHapticsConfig,
                                                    HapticFeedbackConstantsCompat.GESTURE_END,
                                                )
                                            },
                                        )
                                        .size(44.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragIndicator,
                                        contentDescription = reorderPlaylistCd,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                        )
                    }
                } else {
                    PlaylistListRow(
                        playlist = playlist,
                        isDragging = false,
                        dragHandle = null,
                    )
                }
            }
            items(
                items = smartPlaylists,
                key = { it.id },
                contentType = { "smart_playlist" },
            ) { playlist ->
                PlaylistListRow(
                    playlist = playlist,
                    isDragging = false,
                    dragHandle = null,
                )
            }
        }

        val bottomPadding = if (stablePlayerState.currentSong != null && stablePlayerState.currentSong != Song.emptySong())
            bottomBarHeight + MiniPlayerHeight + 16.dp
        else
            bottomBarHeight + 16.dp

        ExpressiveScrollBar(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(top = 16.dp, bottom = bottomPadding),
            listState = listState,
            dragLabelProvider = playlistFastScrollLabelProvider
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun PlaylistItem(
    playlist: Playlist,
    playerViewModel: PlayerViewModel,
    onClick: () -> Unit,
    isAddingToPlaylist: Boolean,
    selectedPlaylists: SnapshotStateMap<String, Boolean>? = null,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    selectionIndex: Int = -1,
    onLongPress: () -> Unit = {},
    onPlaylistSelectionToggle: () -> Unit = {},
    modifier: Modifier = Modifier,
    dragHandle: (@Composable () -> Unit)? = null,
) {
    val playlistPreviewSongIds = remember(playlist.songIds) {
        playlist.songIds.take(4)
    }
    val playlistSongsInitialValue = remember(playlistPreviewSongIds) {
        if (playlistPreviewSongIds.isEmpty()) emptyList<Song>() else null
    }
    val playlistSongs by remember(playlistPreviewSongIds, playerViewModel) {
        playerViewModel.observeSongs(playlistPreviewSongIds)
            .map<List<Song>, List<Song>?> { it }
    }.collectAsStateWithLifecycle(initialValue = playlistSongsInitialValue)

    val previewSongs = remember(playlistSongs) { (playlistSongs ?: emptyList()).toImmutableList() }
    val isChecked = isAddingToPlaylist && selectedPlaylists?.get(playlist.id) == true

    LibraryMediaRow(
        title = playlist.name,
        subtitle = formatSongCount(playlist.trackCount),
        isSelected = (isSelected && !isAddingToPlaylist) || isChecked,
        onClick = { if (isSelectionMode) onPlaylistSelectionToggle() else onClick() },
        onLongClick = onLongPress,
        modifier = modifier,
        leading = {
            Box(modifier = Modifier.size(48.dp)) {
                PlaylistCover(
                    playlist = playlist,
                    playlistSongs = previewSongs,
                    size = 48.dp
                )
                if (isSelected && isSelectionMode) {
                    SelectionBadge(
                        selectionIndex = if (selectionIndex >= 0) selectionIndex + 1 else null,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        },
        trailing = {
            if (playlist.source == "NAVIDROME") {
                Icon(
                    painter = painterResource(R.drawable.ic_navidrome),
                    contentDescription = stringResource(R.string.cd_navidrome_logo),
                    tint = Color.Unspecified,
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .size(18.dp)
                )
            }
            if (isAddingToPlaylist && selectedPlaylists != null) {
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = { checked -> selectedPlaylists[playlist.id] = checked }
                )
            }
            dragHandle?.invoke()
            if (playlist.source != "NAVIDROME" && !isAddingToPlaylist && dragHandle == null) {
                Spacer(modifier = Modifier.width(12.dp))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePlaylistDialogRedesigned(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var playlistName by remember { mutableStateOf("") }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            shape = TerminalCornerShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.create_playlist_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                OutlinedTextField(
                    value = playlistName,
                    onValueChange = { playlistName = it },
                    label = { Text(stringResource(R.string.create_playlist_name_label)) },
                    placeholder = { Text(stringResource(R.string.create_playlist_name_placeholder)) },
                    shape = OrpheusSearchBarShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = {
                        if (playlistName.isNotEmpty()) onCreate(playlistName)
                    }),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrpheusTextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OrpheusButton(
                        onClick = { onCreate(playlistName) },
                        modifier = Modifier.weight(1f),
                        enabled = playlistName.isNotEmpty(),
                        elevation = null
                    ) {
                        Text(stringResource(R.string.action_create), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
