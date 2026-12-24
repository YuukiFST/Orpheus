package com.yuukifst.orpheus.presentation.components

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import coil.size.Size
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.LibraryTabId
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.data.model.StorageFilter
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusButtonShape
import com.yuukifst.orpheus.ui.theme.OrpheusFilledIconButton
import com.yuukifst.orpheus.ui.theme.OrpheusSearchBarShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.map

@OptIn(UnstableApi::class)
@ExperimentalMaterial3Api
@Composable
fun SongPickerBottomSheet(
    initiallySelectedSongIds: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit,
    playerViewModel: PlayerViewModel = hiltViewModel()
) {
    val sheetState = rememberModalSheetState()
    val selectedSongIds = remember {
        mutableStateMapOf<String, Boolean>().apply {
            initiallySelectedSongIds.forEach { put(it, true) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxSize()
    ) {
        SongPickerContent(
            selectedSongIds = selectedSongIds,
            onConfirm = onConfirm,
            playerViewModel = playerViewModel
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun SongPickerContent(
    selectedSongIds: MutableMap<String, Boolean>,
    onConfirm: (Set<String>) -> Unit,
    playerViewModel: PlayerViewModel = hiltViewModel()
) {
    val storageFilter by playerViewModel.playlistPickerStorageFilter.collectAsStateWithLifecycle()
    val hasCloudSongs by playerViewModel.hasCloudSongsFlow.collectAsStateWithLifecycle()
    val showCloudFilter = hasCloudSongs != false

    LaunchedEffect(hasCloudSongs, storageFilter) {
        if (hasCloudSongs == false && storageFilter != StorageFilter.OFFLINE) {
            playerViewModel.setPlaylistPickerStorageFilter(StorageFilter.OFFLINE)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Text(
                stringResource(R.string.song_picker_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs)
            )
        },
        bottomBar = {
            if (showCloudFilter) {
                StorageFilterConfirmBar(
                    storageFilter = storageFilter,
                    onFilterChange = playerViewModel::setPlaylistPickerStorageFilter,
                    onConfirm = { onConfirm(selectedSongIds.filterValues { it }.keys) },
                    confirmDescription = stringResource(R.string.cd_confirm_add_songs)
                )
            } else {
                OrpheusButton(
                    onClick = { onConfirm(selectedSongIds.filterValues { it }.keys) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.sm)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(OrpheusSpacing.xs))
                    Text(
                        text = stringResource(R.string.song_picker_action_add),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    ) { innerPadding ->
        SongPickerSelectionPane(
            selectedSongIds = selectedSongIds,
            modifier = Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding()),
            contentPadding = PaddingValues(
                bottom = 88.dp,
                top = OrpheusSpacing.xxs
            ),
            playerViewModel = playerViewModel
        )
    }
}
@OptIn(UnstableApi::class)
@Composable
fun SongPickerSelectionPane(
    selectedSongIds: MutableMap<String, Boolean>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 100.dp, top = 20.dp),
    playerViewModel: PlayerViewModel = hiltViewModel()
) {
    var searchQuery by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }
    val storageFilter by playerViewModel.playlistPickerStorageFilter.collectAsStateWithLifecycle()

    val pagedSongs = playerViewModel.playlistPickerSongs.collectAsLazyPagingItems()
    val pagedFavoriteSongs = playerViewModel.playlistPickerFavoriteSongs.collectAsLazyPagingItems()

    val favoriteIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val searchResultsInitialValue: List<Song>? = remember(searchQuery) {
        if (searchQuery.isBlank()) emptyList() else null
    }
    val searchResults by remember(searchQuery, playerViewModel, storageFilter) {
        playerViewModel.searchSongs(searchQuery)
            .map { songs ->
                when (storageFilter) {
                    StorageFilter.OFFLINE -> songs.filter { s ->
                        !s.contentUriString.startsWith("navidrome://") &&
                            !s.contentUriString.startsWith("jellyfin://")
                    }

                    StorageFilter.ONLINE -> songs.filter { s ->
                        s.contentUriString.startsWith("navidrome://") ||
                            s.contentUriString.startsWith("jellyfin://")
                    }

                    else -> songs
                }
            }
            .map<List<Song>, List<Song>?> { it }
    }.collectAsStateWithLifecycle(initialValue = searchResultsInitialValue)

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        SongPickerSearchField(
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it }
        )

        FilterChip(
            selected = favoritesOnly,
            onClick = { favoritesOnly = !favoritesOnly },
            modifier = Modifier.padding(horizontal = OrpheusSpacing.md),
            label = {
                Text(
                    text = stringResource(R.string.song_picker_filter_favorites),
                    style = MaterialTheme.typography.labelMedium
                )
            },
            shape = OrpheusButtonShape,
            border = null,
            colors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                labelColor = MaterialTheme.colorScheme.onSurface,
                iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
            ),
            leadingIcon = {
                Icon(
                    painter = painterResource(
                        if (favoritesOnly) R.drawable.round_favorite_24
                        else R.drawable.round_favorite_border_24
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                )
            }
        )

        when {
            searchQuery.isNotBlank() -> {
                val displayed = remember(searchResults, favoritesOnly, favoriteIds) {
                    val results = searchResults ?: emptyList()
                    (if (favoritesOnly) results.filter { it.id in favoriteIds } else results).toImmutableList()
                }
                SongPickerList(
                    filteredSongs = displayed,
                    isLoading = searchResults == null,
                    selectedSongIds = selectedSongIds,
                    searchQuery = searchQuery,
                    modifier = Modifier.weight(1f),
                    contentPadding = contentPadding
                )
            }
            favoritesOnly -> {
                SongPickerPagingList(
                    pagedSongs = pagedFavoriteSongs,
                    selectedSongIds = selectedSongIds,
                    tabId = LibraryTabId.LIKED,
                    storageFilter = storageFilter,
                    modifier = Modifier.weight(1f),
                    contentPadding = contentPadding
                )
            }
            else -> {
                SongPickerPagingList(
                    pagedSongs = pagedSongs,
                    selectedSongIds = selectedSongIds,
                    tabId = LibraryTabId.SONGS,
                    storageFilter = storageFilter,
                    modifier = Modifier.weight(1f),
                    contentPadding = contentPadding
                )
            }
        }
    }
}

@Composable
private fun SongPickerSearchField(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    TextField(
        value = searchQuery,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ),
        onValueChange = onSearchQueryChange,
        placeholder = { Text(stringResource(R.string.song_picker_search_label)) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs),
        shape = OrpheusSearchBarShape,
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
        leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null)
        },
        trailingIcon = {
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.cd_clear_search))
                }
            }
        }
    )
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SongPickerPagingList(
    pagedSongs: LazyPagingItems<Song>,
    selectedSongIds: MutableMap<String, Boolean>,
    tabId: LibraryTabId,
    storageFilter: StorageFilter,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 100.dp, top = 20.dp)
) {
    when {
        pagedSongs.loadState.refresh is LoadState.Loading && pagedSongs.itemCount == 0 -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                ContainedLoadingIndicator()
            }
        }

        pagedSongs.loadState.refresh is LoadState.Error && pagedSongs.itemCount == 0 -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.song_picker_error_load_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OrpheusButton(onClick = { pagedSongs.retry() }) {
                        Text(stringResource(R.string.library_retry), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        pagedSongs.itemCount == 0 && pagedSongs.loadState.refresh is LoadState.NotLoading && pagedSongs.loadState.append.endOfPaginationReached -> {
            SongPickerEmptyState(
                tabId = tabId,
                storageFilter = storageFilter,
                modifier = modifier.padding(bottom = contentPadding.calculateBottomPadding())
            )
        }

        else -> {
            val listState = rememberLazyListState()
            Box(modifier = modifier) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding
                ) {
                    items(
                        count = pagedSongs.itemCount,
                        key = { index -> pagedSongs.peek(index)?.id ?: "song_picker_paged_$index" },
                        contentType = pagedSongs.itemContentType { "song_picker_song" }
                    ) { index ->
                        val song = pagedSongs[index]
                        if (song != null) {
                            SongPickerRow(
                                song = song,
                                selectedSongIds = selectedSongIds
                            )
                        } else {
                            SongPickerPlaceholderRow()
                        }
                    }

                    if (pagedSongs.loadState.append is LoadState.Loading) {
                        item(key = "song_picker_append_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LoadingIndicator()
                            }
                        }
                    }

                    if (pagedSongs.loadState.append is LoadState.Error) {
                        item(key = "song_picker_append_error") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OrpheusButton(onClick = { pagedSongs.retry() }) {
                                    Text(stringResource(R.string.song_picker_load_more), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                ExpressiveScrollBar(
                    listState = listState,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(
                            bottom = contentPadding.calculateBottomPadding(),
                            top = contentPadding.calculateTopPadding() + 10.dp
                        )
                )
            }
        }
    }
}

@Composable
internal fun SongPickerRow(
    song: Song,
    selectedSongIds: MutableMap<String, Boolean>
) {
    val checked = selectedSongIds[song.id] ?: false
    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { selectedSongIds[song.id] = it }
            )
            .padding(start = OrpheusSpacing.xxs, end = OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.size(48.dp))
        SmartImage(
            model = song.albumArtUriString,
            contentDescription = song.title,
            shape = TerminalCornerShape,
            targetSize = Size(168, 168),
            modifier = Modifier
                .size(48.dp)
                .clip(TerminalCornerShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        )
        Spacer(Modifier.width(OrpheusSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                song.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                song.displayArtist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SongPickerPlaceholderRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShimmerBox(modifier = Modifier.size(20.dp).clip(TerminalCornerShape))
        Spacer(Modifier.width(OrpheusSpacing.md))
        ShimmerBox(modifier = Modifier.size(48.dp).clip(TerminalCornerShape))
        Spacer(Modifier.width(OrpheusSpacing.sm))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ShimmerBox(modifier = Modifier.width(132.dp).height(14.dp).clip(TerminalCornerShape))
            ShimmerBox(modifier = Modifier.width(96.dp).height(12.dp).clip(TerminalCornerShape))
        }
    }
}

@Composable
fun SongPickerEmptyState(
    tabId: LibraryTabId,
    storageFilter: StorageFilter,
    modifier: Modifier = Modifier
) {
    val spec = when (tabId) {
        LibraryTabId.LIKED -> when (storageFilter) {
            StorageFilter.ALL -> R.string.lib_empty_liked_all_title to R.string.lib_empty_liked_all_subtitle
            StorageFilter.OFFLINE -> R.string.lib_empty_liked_offline_title to R.string.lib_empty_liked_offline_subtitle
            StorageFilter.ONLINE -> R.string.lib_empty_liked_online_title to R.string.lib_empty_liked_online_subtitle
        }
        else -> when (storageFilter) {
            StorageFilter.ALL -> R.string.lib_empty_songs_all_title to R.string.lib_empty_songs_all_subtitle
            StorageFilter.OFFLINE -> R.string.lib_empty_songs_offline_title to R.string.lib_empty_songs_offline_subtitle
            StorageFilter.ONLINE -> R.string.lib_empty_songs_online_title to R.string.lib_empty_songs_online_subtitle
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = OrpheusSpacing.md),
        contentAlignment = Alignment.Center
    ) {
        OrpheusEmptyState(
            title = stringResource(spec.first),
            body = stringResource(spec.second),
            icon = if (tabId == LibraryTabId.LIKED) Icons.Rounded.Favorite else Icons.Rounded.MusicOff,
            size = OrpheusEmptyStateSize.Page
        )
    }
}

@kotlin.OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SongPickerList(
    filteredSongs: ImmutableList<Song>,
    isLoading: Boolean,
    selectedSongIds: MutableMap<String, Boolean>,
    searchQuery: String = "",
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(bottom = 100.dp, top = 20.dp)
) {
    if (isLoading) {
        Box(
            modifier
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            ContainedLoadingIndicator()
        }
    } else if (filteredSongs.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = OrpheusSpacing.md)
                .padding(bottom = contentPadding.calculateBottomPadding()),
            contentAlignment = Alignment.Center
        ) {
            OrpheusEmptyState(
                title = if (searchQuery.isNotBlank())
                    stringResource(R.string.search_no_results_for_query, searchQuery)
                else
                    stringResource(R.string.search_no_results_found),
                icon = Icons.Rounded.Search,
                size = OrpheusEmptyStateSize.Page
            )
        }
    } else {
        val listState = rememberLazyListState()
        Box(modifier = modifier) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding
            ) {
                items(filteredSongs, key = { it.id }) { song ->
                    SongPickerRow(
                        song = song,
                        selectedSongIds = selectedSongIds
                    )
                }
            }

            ExpressiveScrollBar(
                listState = listState,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(
                        bottom = contentPadding.calculateBottomPadding(),
                        top = contentPadding.calculateTopPadding() + 10.dp
                    )
            )
        }
    }
}

@Composable
internal fun StorageFilterConfirmBar(
    storageFilter: StorageFilter,
    onFilterChange: (StorageFilter) -> Unit,
    onConfirm: () -> Unit,
    confirmDescription: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
    ) {
        val segments = listOf(
            StorageFilter.OFFLINE to R.string.library_storage_filter_offline,
            StorageFilter.ONLINE to R.string.library_storage_filter_online
        )
        val selected = segments.firstOrNull { it.first == storageFilter }?.first ?: StorageFilter.OFFLINE

        Row(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(OrpheusButtonShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(OrpheusSpacing.xxs)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xxs)
        ) {
            segments.forEach { (filter, labelRes) ->
                val isSelected = filter == selected
                val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(OrpheusButtonShape)
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onFilterChange(filter) }),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (filter == StorageFilter.OFFLINE) {
                        Icon(
                            painter = painterResource(R.drawable.ic_phonef),
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Cloud,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(OrpheusSpacing.xs))
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }

        OrpheusFilledIconButton(
            onClick = onConfirm,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = confirmDescription
            )
        }
    }
}
