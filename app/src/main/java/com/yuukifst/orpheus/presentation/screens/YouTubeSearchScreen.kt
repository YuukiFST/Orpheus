package com.yuukifst.orpheus.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Playlist
import com.yuukifst.orpheus.data.model.SearchHistoryItem
import com.yuukifst.orpheus.data.model.isSmartPlaylist
import com.yuukifst.orpheus.data.youtube.model.YouTubeTrack
import com.yuukifst.orpheus.data.youtube.queue.ActiveDownloadProgress
import com.yuukifst.orpheus.presentation.components.CreatePlaylistDialogRedesigned
import com.yuukifst.orpheus.presentation.components.OrpheusEmptyState
import com.yuukifst.orpheus.presentation.components.ShimmerBox
import com.yuukifst.orpheus.presentation.components.SmartImage
import com.yuukifst.orpheus.presentation.components.SmartImageYouTubeListTargetSize
import com.yuukifst.orpheus.presentation.components.resolveNavBarOccupiedHeight
import com.yuukifst.orpheus.presentation.utils.collectSliceAsState
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.presentation.viewmodel.TrackDownloadStatus
import com.yuukifst.orpheus.presentation.viewmodel.YouTubeSearchViewModel
import com.yuukifst.orpheus.presentation.viewmodel.toPlaybackSong
import com.yuukifst.orpheus.ui.theme.OrpheusFilledTonalButton
import com.yuukifst.orpheus.ui.theme.OrpheusSearchBarShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import com.yuukifst.orpheus.ui.theme.rememberReduceMotion
import com.yuukifst.orpheus.utils.formatDuration
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private val ResultRowHeight = 64.dp
private val ResultArtSize = 48.dp
private val PlainRowHeight = 48.dp
private val SearchFieldHeight = 52.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouTubeSearchScreen(
    paddingValues: PaddingValues,
    playerViewModel: PlayerViewModel = hiltViewModel(),
    viewModel: YouTubeSearchViewModel = hiltViewModel(),
    onSearchBarActiveChange: (Boolean) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val downloadStatuses by viewModel.downloadStatuses.collectAsStateWithLifecycle()
    var searchQuery by rememberSaveable { mutableStateOf(uiState.query) }
    var showPlaylistPickerForTrack by remember { mutableStateOf<YouTubeTrack?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val statusBarTopInset = WindowInsets.systemBars.asPaddingValues().calculateTopPadding()
    val systemNavBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
    val favoriteSongIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val currentSongId by playerViewModel.stablePlayerState.collectSliceAsState { it.currentSong?.id }
    val bottomBarHeightDp = resolveNavBarOccupiedHeight(systemNavBarInset, navBarCompactMode)
    val listBottomPadding = bottomBarHeightDp + OrpheusSpacing.md
    val listenLaterPlaylistName = stringResource(R.string.listen_later_playlist_name)
    val undoLabel = stringResource(R.string.action_undo)
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()

    LaunchedEffect(Unit) {
        onSearchBarActiveChange(false)
        viewModel.warmUpConnection()
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbarMessage()
        }
    }

    LaunchedEffect(Unit) {
        playerViewModel.youTubeChannelSearchRequests.collect { channelName ->
            if (channelName.isBlank()) return@collect
            searchQuery = channelName
            viewModel.searchChannel(channelName)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(paddingValues),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            YouTubeSearchField(
                query = searchQuery,
                onQueryChange = {
                    searchQuery = it
                    viewModel.updateQuery(it)
                },
                onSearch = { viewModel.search(searchQuery) },
                modifier = Modifier.padding(
                    start = OrpheusSpacing.md,
                    top = statusBarTopInset + OrpheusSpacing.xs,
                    end = OrpheusSpacing.md,
                    bottom = OrpheusSpacing.xs,
                ),
            )

            when {
                uiState.error != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = OrpheusSpacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.md, Alignment.CenterVertically),
                    ) {
                        Text(
                            text = uiState.error.orEmpty(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                        )
                        OrpheusFilledTonalButton(onClick = { viewModel.search(uiState.query) }) {
                            Text(stringResource(R.string.library_retry))
                        }
                    }
                }
                uiState.results.isNotEmpty() -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (uiState.isLoading && !reduceMotion) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = OrpheusSpacing.md)
                                    .height(2.dp),
                                trackColor = Color.Transparent,
                                gapSize = 0.dp,
                            )
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (uiState.isLoading) {
                                        Modifier
                                            .alpha(0.55f)
                                            .pointerInput(Unit) {
                                                awaitPointerEventScope {
                                                    while (true) {
                                                        awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                                                    }
                                                }
                                            }
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentPadding = PaddingValues(bottom = listBottomPadding),
                        ) {
                            items(
                                uiState.results,
                                key = { it.videoId },
                                contentType = { "youtube_result" },
                            ) { track ->
                                YouTubeSearchResultItem(
                                    track = track,
                                    isCurrent = track.mediaId == currentSongId,
                                    downloadStatus = downloadStatuses[track.videoId],
                                    downloadProgress = viewModel.downloadProgress,
                                    isFavorite = track.mediaId in favoriteSongIds,
                                    onPlay = { viewModel.playOnce(track) },
                                    onToggleFavorite = {
                                        playerViewModel.toggleFavoriteSpecificSong(track.toPlaybackSong())
                                    },
                                    onAddToQueue = { viewModel.addToQueue(track) },
                                    onAddToPlaylist = { showPlaylistPickerForTrack = track },
                                    onSaveToListenLater = {
                                        viewModel.saveToListenLater(track, listenLaterPlaylistName)
                                    },
                                    onDownload = { viewModel.download(track) },
                                    onDownloadNext = { viewModel.download(track, next = true) },
                                    onBlockChannel = { confirmation ->
                                        viewModel.blockChannel(track)
                                        scope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                message = confirmation,
                                                actionLabel = undoLabel,
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                viewModel.unblockChannel(track)
                                            }
                                        }
                                    },
                                    onChannelClick = { channelName ->
                                        searchQuery = channelName
                                        viewModel.searchChannel(channelName)
                                    },
                                )
                            }
                        }
                    }
                }
                uiState.suggestions.isNotEmpty() -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (uiState.isLoading && !reduceMotion) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = OrpheusSpacing.md)
                                    .height(2.dp),
                                trackColor = Color.Transparent,
                                gapSize = 0.dp,
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = listBottomPadding),
                        ) {
                            items(uiState.suggestions, key = { it }, contentType = { "suggestion" }) { suggestion ->
                                PlainSearchRow(
                                    icon = Icons.Rounded.Search,
                                    text = suggestion,
                                    onClick = {
                                        searchQuery = suggestion
                                        viewModel.searchSuggestion(suggestion)
                                    },
                                )
                            }
                        }
                    }
                }
                uiState.isLoading -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        userScrollEnabled = false,
                        contentPadding = PaddingValues(bottom = listBottomPadding),
                    ) {
                        items(8, key = { "youtube_skeleton_$it" }, contentType = { "skeleton" }) {
                            YouTubeSearchResultSkeleton()
                        }
                    }
                }
                uiState.hasSearched -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = OrpheusSpacing.md),
                        contentAlignment = Alignment.Center,
                    ) {
                        OrpheusEmptyState(
                            title = stringResource(R.string.search_no_results_for_query, uiState.query),
                            body = stringResource(R.string.search_try_different_or_filters),
                            icon = Icons.Rounded.Search,
                        )
                    }
                }
                else -> {
                    YouTubeSearchHistorySection(
                        historyItems = uiState.searchHistory,
                        bottomPadding = listBottomPadding,
                        onHistoryClick = { query ->
                            searchQuery = query
                            viewModel.search(query)
                        },
                        onHistoryDelete = viewModel::deleteSearchHistoryItem,
                        onClearAllHistory = viewModel::clearSearchHistory,
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomBarHeightDp),
        )
    }

    showPlaylistPickerForTrack?.let { track ->
        YouTubePlaylistPickerSheet(
            track = track,
            playlists = uiState.playlists.filterNot { it.isSmartPlaylist },
            viewModel = viewModel,
            onDismiss = { showPlaylistPickerForTrack = null },
            onPlaylistSelected = { playlistId ->
                viewModel.addToPlaylist(track, playlistId)
                showPlaylistPickerForTrack = null
            },
        )
    }
}

/** The screen's header: the field itself, with no page title above it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YouTubeSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    SearchBarDefaults.InputField(
        query = query,
        onQueryChange = onQueryChange,
        onSearch = { onSearch() },
        expanded = false,
        onExpandedChange = {},
        placeholder = {
            Text(
                text = "Search YouTube",
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
            )
        },
        trailingIcon = {
            if (query.isNotBlank()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_clear_search_query),
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
        },
        colors = SearchBarDefaults.inputFieldColors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedPlaceholderColor = colors.onSurfaceVariant,
            unfocusedPlaceholderColor = colors.onSurfaceVariant,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SearchFieldHeight)
            .clip(OrpheusSearchBarShape)
            .background(colors.surfaceContainerHigh),
    )
}

/** A recent search or a suggestion: icon, text and an optional trailing control on the page itself. */
@Composable
private fun PlainSearchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PlainRowHeight)
            .clickable(onClick = onClick)
            .padding(start = OrpheusSpacing.md, end = if (trailing == null) OrpheusSpacing.md else OrpheusSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(OrpheusSpacing.md))
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailing?.invoke()
    }
}

@Composable
private fun YouTubeSearchHistorySection(
    historyItems: List<SearchHistoryItem>,
    bottomPadding: Dp,
    onHistoryClick: (String) -> Unit,
    onHistoryDelete: (String) -> Unit,
    onClearAllHistory: () -> Unit,
) {
    if (historyItems.isEmpty()) return
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding),
    ) {
        item(key = "history_header", contentType = "history_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = PlainRowHeight)
                    .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.xxs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Recent searches",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OrpheusTextButton(onClick = onClearAllHistory) {
                    Text(stringResource(R.string.clear_all))
                }
            }
        }
        items(
            historyItems,
            key = { "history_${it.id ?: it.query}" },
            contentType = { "history" },
        ) { item ->
            PlainSearchRow(
                icon = Icons.Rounded.History,
                text = item.query,
                onClick = { onHistoryClick(item.query) },
                trailing = {
                    IconButton(onClick = { onHistoryDelete(item.query) }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_delete_search_history_item),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun YouTubeSearchResultItem(
    track: YouTubeTrack,
    isCurrent: Boolean,
    downloadStatus: TrackDownloadStatus?,
    downloadProgress: StateFlow<ActiveDownloadProgress?>,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onSaveToListenLater: () -> Unit,
    onDownload: () -> Unit,
    onDownloadNext: () -> Unit,
    onBlockChannel: (confirmation: String) -> Unit,
    onChannelClick: (String) -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val tint = colors.primary.copy(alpha = 0.12f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ResultRowHeight)
            .then(
                if (isCurrent) {
                    Modifier.drawBehind {
                        drawRect(Brush.horizontalGradient(listOf(tint, Color.Transparent)))
                    }
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onPlay)
            .padding(start = OrpheusSpacing.md, top = OrpheusSpacing.xxs, bottom = OrpheusSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SmartImage(
            model = track.thumbnailUrl,
            contentDescription = track.effectiveTitle,
            modifier = Modifier.size(ResultArtSize),
            shape = TerminalCornerShape,
            targetSize = SmartImageYouTubeListTargetSize,
        )
        Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.effectiveTitle,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) colors.primary else colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (track.channelName.isNotBlank()) {
                Text(
                    text = track.channelName,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { onChannelClick(track.channelName) },
                )
            }
        }
        Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
        // Fixed lanes, so duration, download state and the menu line up on every row.
        Text(
            text = if (track.durationMs > 0L) formatDuration(track.durationMs) else "",
            modifier = Modifier.width(44.dp),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
        )
        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            if (downloadStatus != null) {
                YouTubeDownloadStatusIndicator(
                    videoId = track.videoId,
                    status = downloadStatus,
                    downloadProgress = downloadProgress,
                )
            }
        }
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.downloads_cd_more_actions),
                    modifier = Modifier.size(20.dp),
                    tint = colors.onSurfaceVariant,
                )
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (isFavorite) R.string.cd_remove_from_favorites else R.string.cd_add_to_favorites,
                            ),
                        )
                    },
                    onClick = {
                        showMenu = false
                        onToggleFavorite()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                        )
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_add_to_queue)) },
                    onClick = {
                        showMenu = false
                        onAddToQueue()
                    },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null) },
                )
                DropdownMenuItem(
                    text = { Text("Add to playlist") },
                    onClick = {
                        showMenu = false
                        onAddToPlaylist()
                    },
                    leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, contentDescription = null) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_save_to_listen_later)) },
                    onClick = {
                        showMenu = false
                        onSaveToListenLater()
                    },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.downloads_action_download)) },
                    onClick = {
                        showMenu = false
                        onDownload()
                    },
                    leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.downloads_action_download_next)) },
                    onClick = {
                        showMenu = false
                        onDownloadNext()
                    },
                    leadingIcon = { Icon(Icons.Rounded.Downloading, contentDescription = null) },
                )
                if (track.channelName.isNotBlank()) {
                    val blockedMessage = stringResource(R.string.youtube_channel_blocked, track.channelName)
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_block_channel)) },
                        onClick = {
                            showMenu = false
                            onBlockChannel(blockedMessage)
                        },
                        leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                        colors = MenuDefaults.itemColors(
                            textColor = MaterialTheme.colorScheme.error,
                            leadingIconColor = MaterialTheme.colorScheme.error,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun YouTubeSearchResultSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ResultRowHeight)
            .padding(horizontal = OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShimmerBox(Modifier.size(ResultArtSize).clip(TerminalCornerShape))
        Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            ShimmerBox(Modifier.fillMaxWidth(0.75f).height(14.dp).clip(TerminalCornerShape))
            Spacer(modifier = Modifier.height(OrpheusSpacing.xs))
            ShimmerBox(Modifier.fillMaxWidth(0.45f).height(11.dp).clip(TerminalCornerShape))
        }
        Spacer(modifier = Modifier.width(OrpheusSpacing.md))
        ShimmerBox(Modifier.width(32.dp).height(11.dp).clip(TerminalCornerShape))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YouTubePlaylistPickerSheet(
    track: YouTubeTrack,
    playlists: List<Playlist>,
    viewModel: YouTubeSearchViewModel,
    onDismiss: () -> Unit,
    onPlaylistSelected: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCreate by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = OrpheusSpacing.lg),
        ) {
            Text(
                text = "Add to playlist",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs),
            )
            playlists.forEach { playlist ->
                Text(
                    text = playlist.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = PlainRowHeight)
                        .clickable { onPlaylistSelected(playlist.id) }
                        .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.sm),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OrpheusTextButton(
                onClick = { showCreate = true },
                modifier = Modifier.padding(horizontal = OrpheusSpacing.xs),
            ) {
                Text(stringResource(R.string.presentation_batch_e_create_playlist_title))
            }
        }
    }

    if (showCreate) {
        CreatePlaylistDialogRedesigned(
            onDismiss = { showCreate = false },
            onCreate = { name ->
                viewModel.createPlaylistAndAdd(track, name)
                showCreate = false
                onDismiss()
            },
        )
    }
}
