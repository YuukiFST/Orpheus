@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.yuukifst.orpheus.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import coil.compose.AsyncImagePainter
import coil.size.Size
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.presentation.components.DetailHero
import com.yuukifst.orpheus.presentation.components.DetailHeroHeight
import com.yuukifst.orpheus.presentation.components.DetailTopBar
import com.yuukifst.orpheus.presentation.components.DetailTrackRow
import com.yuukifst.orpheus.presentation.components.ExpressiveScrollBar
import com.yuukifst.orpheus.presentation.components.NavigableSongInfoSheet
import com.yuukifst.orpheus.presentation.components.PlaylistBottomSheet
import com.yuukifst.orpheus.presentation.components.SmartImage
import com.yuukifst.orpheus.presentation.components.detailListBottomPadding
import com.yuukifst.orpheus.presentation.components.rememberDelayedLoading
import com.yuukifst.orpheus.presentation.components.rememberDetailHeroCollapsed
import com.yuukifst.orpheus.presentation.components.resolveNavBarOccupiedHeight
import com.yuukifst.orpheus.presentation.navigation.Screen
import com.yuukifst.orpheus.presentation.navigation.navigateSafely
import com.yuukifst.orpheus.presentation.viewmodel.AlbumDetailViewModel
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.presentation.viewmodel.PlaylistViewModel
import com.yuukifst.orpheus.ui.theme.LocalOrpheusDarkTheme
import com.yuukifst.orpheus.ui.theme.OrpheusFilledTonalButton
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.asCoverColors
import com.yuukifst.orpheus.utils.formatSongCount
import kotlinx.collections.immutable.persistentListOf
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AlbumDetailScreen(
    navController: NavController,
    playerViewModel: PlayerViewModel,
    viewModel: AlbumDetailViewModel = hiltViewModel(),
    playlistViewModel: PlaylistViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val favoriteIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()

    var showSongInfoBottomSheet by remember { mutableStateOf(false) }
    val selectedSongForInfo by playerViewModel.selectedSongForInfo.collectAsStateWithLifecycle()
    val systemNavBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomBarHeightDp = resolveNavBarOccupiedHeight(systemNavBarInset, navBarCompactMode)
    var showPlaylistBottomSheet by remember { mutableStateOf(false) }
    val isDarkTheme = LocalOrpheusDarkTheme.current
    val baseColorScheme = MaterialTheme.colorScheme
    val albumArtUri = uiState.album?.albumArtUriString?.takeIf { it.isNotBlank() }
    val albumColorSchemeFlow = remember(albumArtUri) {
        albumArtUri?.let { playerViewModel.themeStateHolder.getAlbumColorSchemeFlow(it, eager = false) }
    }
    val albumColorSchemePair = albumColorSchemeFlow?.collectAsStateWithLifecycle()?.value
    val albumColorScheme = remember(albumColorSchemePair, isDarkTheme, baseColorScheme) {
        albumColorSchemePair?.let { pair -> if (isDarkTheme) pair.dark.asCoverColors() else pair.light }
            ?: baseColorScheme
    }
    var headerArtworkLoaded by remember(albumArtUri) { mutableStateOf(albumArtUri == null) }
    var themeRequestIssued by remember(albumArtUri) { mutableStateOf(albumArtUri == null) }
    LaunchedEffect(albumArtUri, headerArtworkLoaded, themeRequestIssued) {
        if (!themeRequestIssued && headerArtworkLoaded && albumArtUri != null) {
            themeRequestIssued = true
            playerViewModel.themeStateHolder.ensureAlbumColorScheme(albumArtUri)
        }
    }
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    MaterialTheme(
        colorScheme = albumColorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
        val waitingForAlbum = uiState.isLoading && uiState.album == null
        val showSpinner = rememberDelayedLoading(waitingForAlbum)
        when {
            waitingForAlbum || showSpinner -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (showSpinner) ContainedLoadingIndicator()
                }
            }

            uiState.error != null && uiState.album == null -> {
                DetailErrorState(
                    message = uiState.error!!,
                    isNotFound = uiState.isNotFound,
                    onBack = { navController.popBackStack() },
                    onRetry = { viewModel.retry() }
                )
            }

            uiState.album != null -> {
                val album = uiState.album!!
                val songs = uiState.songs
                val songsByDisc = remember(songs) { songs.groupBy { it.discNumber ?: 1 } }
                val lazyListState = rememberLazyListState()
                val collapsed by rememberDetailHeroCollapsed(lazyListState, hasArtwork = albumArtUri != null)
                val headerImageRequestSize = remember(configuration.screenWidthDp, density.density) {
                    with(density) { Size(configuration.screenWidthDp.dp.roundToPx(), DetailHeroHeight.roundToPx()) }
                }
                val artistId = remember(songs) { songs.firstOrNull { it.artistId > 0 }?.artistId }
                val details = remember(album.year, songs.size) {
                    buildList {
                        album.year.takeIf { it > 0 }?.let { add(it.toString()) }
                        add(formatSongCount(songs.size))
                    }.joinToString(", ")
                }
                val play = { songs.firstOrNull()?.let { playerViewModel.showAndPlaySong(it, songs, album.title) } }
                val shuffle = { if (songs.isNotEmpty()) playerViewModel.playSongsShuffled(songs, album.title) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = detailListBottomPadding())
                    ) {
                        item(key = "album_hero", contentType = "detail_hero") {
                            DetailHero(
                                title = album.title,
                                onPlay = { play() },
                                onShuffle = shuffle,
                                playEnabled = songs.isNotEmpty(),
                                artwork = if (albumArtUri == null) null else {
                                    {
                                        SmartImage(
                                            model = albumArtUri,
                                            contentDescription = stringResource(R.string.album_cover_for, album.title),
                                            contentScale = ContentScale.Crop,
                                            targetSize = headerImageRequestSize,
                                            allowHardware = true,
                                            crossfadeDurationMillis = 0,
                                            placeholderCacheKey = albumArtUri,
                                            onState = { state ->
                                                if (state is AsyncImagePainter.State.Success) headerArtworkLoaded = true
                                            },
                                            modifier = Modifier.matchParentSize()
                                        )
                                    }
                                },
                                details = {
                                    ArtistDetailsLine(
                                        artist = album.artist,
                                        rest = details,
                                        onArtistClick = if (artistId == null) null else {
                                            { navController.navigateSafely(Screen.ArtistDetail.createRoute(artistId)) }
                                        }
                                    )
                                }
                            )
                        }
                        songsByDisc.forEach { (discNumber, discSongs) ->
                            if (songsByDisc.size > 1) {
                                item(key = "disc_header_$discNumber", contentType = "disc_header") {
                                    Text(
                                        text = stringResource(R.string.disc_number_header, discNumber),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(
                                            start = OrpheusSpacing.md,
                                            end = OrpheusSpacing.md,
                                            top = OrpheusSpacing.md,
                                            bottom = OrpheusSpacing.xxs
                                        )
                                    )
                                }
                            }
                            itemsIndexed(
                                items = discSongs,
                                key = { _, song -> "album_song_${song.id}" },
                                contentType = { _, _ -> "album_song" }
                            ) { index, song ->
                                PlaybackAwareTrackRow(
                                    song = song,
                                    number = song.trackNumber.rem(1000).takeIf { it > 0 } ?: (index + 1),
                                    playerViewModel = playerViewModel,
                                    onClick = { playerViewModel.showAndPlaySong(song, songs, album.title) },
                                    onMoreClick = {
                                        playerViewModel.selectSongForInfo(song)
                                        showSongInfoBottomSheet = true
                                    }
                                )
                            }
                        }
                    }

                    if (collapsed && (lazyListState.canScrollForward || lazyListState.canScrollBackward)) {
                        ExpressiveScrollBar(
                            listState = lazyListState,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .statusBarsPadding()
                                .padding(top = 72.dp, bottom = detailListBottomPadding())
                        )
                    }

                    DetailTopBar(
                        title = album.title,
                        collapsed = collapsed,
                        onBack = { navController.popBackStack() },
                        onPlay = { play() }
                    )
                }
            }
        }
        if (showSongInfoBottomSheet && selectedSongForInfo != null) {
            val currentSong = selectedSongForInfo
            val isFavorite = remember(currentSong?.id, favoriteIds) {
                derivedStateOf { currentSong?.let { favoriteIds.contains(it.id) } }
            }.value ?: false

            if (currentSong != null) {
                val removeFromListTrigger = remember(uiState.songs) {
                    {
                        viewModel.update(uiState.songs.filterNot { it.id == currentSong.id })
                    }
                }
                NavigableSongInfoSheet(
                    song = currentSong,
                    isFavorite = isFavorite,
                    navController = navController,
                    playerViewModel = playerViewModel,
                    onDismiss = { showSongInfoBottomSheet = false },
                    onAddToPlaylist = { showPlaylistBottomSheet = true },
                    showQueueToasts = false,
                    removeFromListTrigger = removeFromListTrigger
                )
                if (showPlaylistBottomSheet) {
                    val playlistUiState by playlistViewModel.uiState.collectAsStateWithLifecycle()

                    PlaylistBottomSheet(
                        playlistUiState = playlistUiState,
                        songs = persistentListOf(currentSong),
                        onDismiss = { showPlaylistBottomSheet = false },
                        bottomBarHeight = bottomBarHeightDp,
                        playerViewModel = playerViewModel
                    )
                }
            }
        }
    }
}

/** The quiet line under a detail title: the artist, tappable when it has a page, then [rest]. */
@Composable
internal fun ArtistDetailsLine(
    artist: String,
    rest: String,
    onArtistClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = artist,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .then(
                    if (onArtistClick != null) {
                        Modifier.clickable(role = Role.Button, onClick = onArtistClick)
                    } else Modifier
                )
        )
        Text(text = ", $rest", maxLines = 1)
    }
}

/** A compact track row that follows the player on its own, so a song change redraws two rows, not the list. */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun PlaybackAwareTrackRow(
    song: Song,
    number: Int,
    playerViewModel: PlayerViewModel,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playback by rememberSongPlaybackUiState(song.id, playerViewModel)
    DetailTrackRow(
        number = number,
        title = song.title,
        durationMs = song.duration,
        isCurrent = playback.isCurrentSong,
        onClick = onClick,
        onMoreClick = onMoreClick,
        modifier = modifier
    )
}

/** What a detail page shows when it failed to load: the reason and one way forward. */
@Composable
internal fun DetailErrorState(
    message: String,
    isNotFound: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(OrpheusSpacing.md),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
        ) {
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge
            )
            OrpheusFilledTonalButton(onClick = if (isNotFound) onBack else onRetry) {
                Text(stringResource(if (isNotFound) R.string.ui_polish_5_back else R.string.library_retry))
            }
        }
    }
}
