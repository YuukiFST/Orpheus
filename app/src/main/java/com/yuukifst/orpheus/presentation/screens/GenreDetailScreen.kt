package com.yuukifst.orpheus.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavHostController
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.data.preferences.AlbumArtPaletteStyle
import com.yuukifst.orpheus.presentation.components.DetailHero
import com.yuukifst.orpheus.presentation.components.DetailTopBar
import com.yuukifst.orpheus.presentation.components.ExpressiveScrollBar
import com.yuukifst.orpheus.presentation.components.GenreSortBottomSheet
import com.yuukifst.orpheus.presentation.components.NavigableSongInfoSheet
import com.yuukifst.orpheus.presentation.components.SmartImage
import com.yuukifst.orpheus.presentation.components.SmartImageCompactListTargetSize
import com.yuukifst.orpheus.presentation.components.detailListBottomPadding
import com.yuukifst.orpheus.presentation.components.extractFastScrollGlyph
import com.yuukifst.orpheus.presentation.components.rememberDelayedLoading
import com.yuukifst.orpheus.presentation.components.rememberDetailHeroCollapsed
import com.yuukifst.orpheus.presentation.viewmodel.AlbumData
import com.yuukifst.orpheus.presentation.viewmodel.GenreDetailListItem
import com.yuukifst.orpheus.presentation.viewmodel.GenreDetailViewModel
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.presentation.viewmodel.SortOption
import com.yuukifst.orpheus.ui.theme.GenreThemeUtils
import com.yuukifst.orpheus.ui.theme.LocalOrpheusDarkTheme
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import com.yuukifst.orpheus.ui.theme.asCoverColors
import com.yuukifst.orpheus.utils.formatSongCount
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GenreDetailScreen(
    navController: NavHostController,
    genreId: String,
    decodedGenreId: String = java.net.URLDecoder.decode(genreId, "UTF-8"),
    playerViewModel: PlayerViewModel,
    viewModel: GenreDetailViewModel = hiltViewModel(),
    playlistViewModel: com.yuukifst.orpheus.presentation.viewmodel.PlaylistViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val favoriteSongIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val playlistUiState by playlistViewModel.uiState.collectAsStateWithLifecycle()

    var isTransitionFinished by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(300)
        isTransitionFinished = true
    }

    val darkMode = LocalOrpheusDarkTheme.current
    val lazyListState = rememberLazyListState()
    val collapsed by rememberDetailHeroCollapsed(lazyListState, hasArtwork = false)

    val themeGenre = uiState.genre
    val initialDisplayName = remember(decodedGenreId) {
        decodedGenreId
            .replace("_", " ")
            .split(" ")
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
    }
    val genreDisplayName = themeGenre?.name ?: initialDisplayName
    val genreShuffleLabel = stringResource(R.string.presentation_batch_b_genre_shuffle_label, genreDisplayName)
    val genreFastScrollLabelProvider = remember(uiState.flattenedItems, uiState.sortOption) {
        { index: Int ->
            // Index 0 of the list is the hero.
            genreFastScrollLabel(
                items = uiState.flattenedItems,
                index = index - 1,
                sortOption = uiState.sortOption
            )
        }
    }

    var showSortSheet by remember { mutableStateOf(false) }
    var showSongOptionsSheet by remember { mutableStateOf<Song?>(null) }
    var showPlaylistBottomSheet by remember { mutableStateOf(false) }
    var showQuickFillDialog by remember { mutableStateOf(false) }

    val isUnknownGenre = remember(decodedGenreId) {
        decodedGenreId.equals("unknown", ignoreCase = true) || decodedGenreId.equals("unknown genre", ignoreCase = true)
    }

    val customGenres by playerViewModel.customGenres.collectAsStateWithLifecycle()
    val customGenreIcons by playerViewModel.customGenreIcons.collectAsStateWithLifecycle()
    val genrePaletteStyle by playerViewModel.albumArtPaletteStyle.collectAsStateWithLifecycle(
        initialValue = AlbumArtPaletteStyle.default
    )

    val baseColorScheme = MaterialTheme.colorScheme

    val genreColorScheme = remember(themeGenre, decodedGenreId, darkMode, genrePaletteStyle) {
        GenreThemeUtils.getGenreDetailColorScheme(
            genre = themeGenre,
            fallbackGenreId = decodedGenreId,
            isDark = darkMode,
            paletteStyle = genrePaletteStyle
        ).let { if (darkMode) it.asCoverColors() else it }
    }

    val sortedSongs = uiState.sortedSongs
    val play = { sortedSongs.firstOrNull()?.let { playerViewModel.showAndPlaySong(it, sortedSongs, genreDisplayName) } }
    val shuffle = { if (sortedSongs.isNotEmpty()) playerViewModel.playSongsShuffled(sortedSongs, genreShuffleLabel) }
    val showAlbumArtInRows = uiState.sortOption == SortOption.TITLE

    MaterialTheme(colorScheme = genreColorScheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(bottom = detailListBottomPadding()),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "genre_hero", contentType = "detail_hero") {
                    DetailHero(
                        title = genreDisplayName,
                        onPlay = { play() },
                        onShuffle = shuffle,
                        playEnabled = sortedSongs.isNotEmpty(),
                        details = { Text(formatSongCount(uiState.songs.size)) }
                    )
                }

                val displayItems = if (isTransitionFinished || uiState.flattenedItems.size < 20) {
                    uiState.flattenedItems
                } else {
                    uiState.flattenedItems.take(20)
                }

                itemsIndexed(
                    items = displayItems,
                    key = { _, item -> item.key },
                    contentType = { _, item -> item::class }
                ) { index, item ->
                    when (item) {
                        is GenreDetailListItem.ArtistHeader -> {
                            GenreArtistHeader(item.artistName, item.artistImageUrl)
                        }
                        is GenreDetailListItem.AlbumHeader -> {
                            GenreAlbumHeader(
                                album = item.album,
                                onPlayAlbum = {
                                    item.album.songs.firstOrNull()?.let { song ->
                                        playerViewModel.showAndPlaySong(song, sortedSongs, genreDisplayName)
                                    }
                                }
                            )
                        }
                        is GenreDetailListItem.SongItem -> {
                            LibraryPlaybackAwareSongItem(
                                enterIndex = index,
                                song = item.song,
                                playerViewModel = playerViewModel,
                                showAlbumArt = showAlbumArtInRows,
                                onMoreOptionsClick = { song -> showSongOptionsSheet = song },
                                onClick = {
                                    playerViewModel.showAndPlaySong(item.song, sortedSongs, genreDisplayName)
                                }
                            )
                        }
                        is GenreDetailListItem.Spacer -> {
                            // The short spacers only padded the old album cards; sections keep their gap.
                            Spacer(Modifier.height(if (item.useSurfaceBackground) 0.dp else OrpheusSpacing.xs))
                        }
                        is GenreDetailListItem.Divider -> {
                            Spacer(Modifier.height(OrpheusSpacing.xs))
                        }
                    }
                }
            }

            if (collapsed && (lazyListState.canScrollForward || lazyListState.canScrollBackward)) {
                ExpressiveScrollBar(
                    listState = lazyListState,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .statusBarsPadding()
                        .padding(top = 72.dp, bottom = detailListBottomPadding()),
                    dragLabelProvider = genreFastScrollLabelProvider
                )
            }

            DetailTopBar(
                title = genreDisplayName,
                collapsed = collapsed,
                onBack = { navController.popBackStack() },
                onPlay = { play() },
                actions = {
                    IconButton(onClick = { showSortSheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.cd_options)
                        )
                    }
                }
            )

            if (showSortSheet) {
                GenreSortBottomSheet(
                    onDismiss = { showSortSheet = false },
                    currentSort = uiState.sortOption,
                    onSortSelected = {
                        viewModel.updateSortOption(it)
                        showSortSheet = false
                    },
                    onShuffle = {
                        if (uiState.songs.isNotEmpty()) {
                            playerViewModel.showAndPlaySong(sortedSongs.random(), sortedSongs, genreShuffleLabel)
                            showSortSheet = false
                        }
                    },
                    headerContent = if (isUnknownGenre) {
                        {
                            OrpheusButton(
                                onClick = {
                                    showSortSheet = false
                                    showQuickFillDialog = true
                                },
                                elevation = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
                                Text(
                                    text = stringResource(R.string.genre_quick_fill),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    } else null
                )
            }

            MaterialTheme(colorScheme = baseColorScheme) {
                QuickFillDialog(
                    visible = showQuickFillDialog,
                    songs = remember(uiState.songs) { uiState.songs.toImmutableList() },
                    customGenres = customGenres,
                    customGenreIcons = customGenreIcons,
                    onDismiss = { showQuickFillDialog = false },
                    onApply = { songs, genre ->
                        playerViewModel.batchEditGenre(songs, genre)
                        showQuickFillDialog = false
                    },
                    onAddCustomGenre = { genre, iconRes ->
                        playerViewModel.addCustomGenre(genre, iconRes)
                    }
                )
            }

            showSongOptionsSheet?.let { song ->
                val isFavorite = favoriteSongIds.contains(song.id)

                NavigableSongInfoSheet(
                    song = song,
                    isFavorite = isFavorite,
                    navController = navController,
                    playerViewModel = playerViewModel,
                    onDismiss = { showSongOptionsSheet = null },
                    onAddToPlaylist = { showPlaylistBottomSheet = true },
                    onPlaySong = {
                        playerViewModel.showAndPlaySong(song, sortedSongs, genreDisplayName)
                    }
                )

                if (showPlaylistBottomSheet) {
                    com.yuukifst.orpheus.presentation.components.PlaylistBottomSheet(
                        playlistUiState = playlistUiState,
                        songs = persistentListOf(song),
                        onDismiss = { showPlaylistBottomSheet = false },
                        bottomBarHeight = 0.dp,
                        playerViewModel = playerViewModel
                    )
                }
            }

            val showSpinner = rememberDelayedLoading(uiState.isLoadingSongs && uiState.songs.isEmpty())
            if (showSpinner) {
                ContainedLoadingIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

private fun genreFastScrollLabel(
    items: List<GenreDetailListItem>,
    index: Int,
    sortOption: SortOption
): String? {
    if (items.isEmpty()) return null

    val clampedIndex = index.coerceIn(0, items.lastIndex)
    for (candidateIndex in clampedIndex downTo 0) {
        val label = items[candidateIndex].fastScrollLabel(sortOption)
        if (!label.isNullOrBlank()) {
            return label
        }
    }

    return null
}

private fun GenreDetailListItem.fastScrollLabel(sortOption: SortOption): String? =
    when (sortOption) {
        SortOption.ARTIST -> when (this) {
            is GenreDetailListItem.ArtistHeader -> extractFastScrollGlyph(artistName)
            is GenreDetailListItem.AlbumHeader -> extractFastScrollGlyph(album.songs.firstOrNull()?.artist)
            is GenreDetailListItem.SongItem -> extractFastScrollGlyph(song.artist)
            is GenreDetailListItem.Spacer,
            is GenreDetailListItem.Divider -> null
        }

        SortOption.ALBUM -> when (this) {
            is GenreDetailListItem.ArtistHeader -> null
            is GenreDetailListItem.AlbumHeader -> extractFastScrollGlyph(album.name)
            is GenreDetailListItem.SongItem -> extractFastScrollGlyph(song.album)
            is GenreDetailListItem.Spacer,
            is GenreDetailListItem.Divider -> null
        }

        SortOption.TITLE -> when (this) {
            is GenreDetailListItem.ArtistHeader -> null
            is GenreDetailListItem.AlbumHeader -> null
            is GenreDetailListItem.SongItem -> extractFastScrollGlyph(song.title)
            is GenreDetailListItem.Spacer,
            is GenreDetailListItem.Divider -> null
        }
    }

/** An artist heading inside a genre: their picture as an avatar when there is one, and the name. */
@Composable
private fun GenreArtistHeader(
    artistName: String,
    artistImageUrl: String?
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.md, top = OrpheusSpacing.md)
    ) {
        if (!artistImageUrl.isNullOrEmpty()) {
            SmartImage(
                model = artistImageUrl,
                contentDescription = artistName,
                targetSize = SmartImageCompactListTargetSize,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
            )
            Spacer(Modifier.width(OrpheusSpacing.sm))
        }
        Text(
            text = artistName,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** An album inside a genre as a plain row: artwork, name, count and a play button. */
@Composable
private fun GenreAlbumHeader(
    album: AlbumData,
    onPlayAlbum: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SmartImage(
            model = album.artUri,
            contentDescription = null,
            targetSize = SmartImageCompactListTargetSize,
            modifier = Modifier
                .size(48.dp)
                .clip(TerminalCornerShape)
        )
        Spacer(Modifier.width(OrpheusSpacing.sm))
        Column(Modifier.weight(1f)) {
            Text(
                text = album.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatSongCount(album.songs.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onPlayAlbum, enabled = album.songs.isNotEmpty()) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.cd_play_album),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
