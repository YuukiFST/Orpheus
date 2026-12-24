@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.yuukifst.orpheus.presentation.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import coil.size.Size
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.presentation.components.DetailHero
import com.yuukifst.orpheus.presentation.components.DetailHeroHeight
import com.yuukifst.orpheus.presentation.components.DetailTopBar
import com.yuukifst.orpheus.presentation.components.ExpressiveScrollBar
import com.yuukifst.orpheus.presentation.components.NavigableSongInfoSheet
import com.yuukifst.orpheus.presentation.components.PlaylistBottomSheet
import com.yuukifst.orpheus.presentation.components.SmartImage
import com.yuukifst.orpheus.presentation.components.SmartImageCompactListTargetSize
import com.yuukifst.orpheus.presentation.components.detailListBottomPadding
import com.yuukifst.orpheus.presentation.components.rememberDelayedLoading
import com.yuukifst.orpheus.presentation.components.rememberDetailHeroCollapsed
import com.yuukifst.orpheus.presentation.components.resolveNavBarOccupiedHeight
import com.yuukifst.orpheus.presentation.navigation.Screen
import com.yuukifst.orpheus.presentation.navigation.navigateToTopLevelSafely
import com.yuukifst.orpheus.presentation.viewmodel.ArtistAlbumSection
import com.yuukifst.orpheus.presentation.viewmodel.ArtistDetailViewModel
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.presentation.viewmodel.PlaylistViewModel
import com.yuukifst.orpheus.ui.theme.LocalOrpheusDarkTheme
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import com.yuukifst.orpheus.ui.theme.asCoverColors
import com.yuukifst.orpheus.utils.formatSongCount
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArtistDetailScreen(
    navController: NavController,
    playerViewModel: PlayerViewModel,
    viewModel: ArtistDetailViewModel = hiltViewModel(),
    playlistViewModel: PlaylistViewModel = hiltViewModel()
) {
    val navigateBackFromArtistDetail: () -> Unit = {
        if (!navController.popBackStack()) {
            navController.navigateToTopLevelSafely(Screen.Library.route)
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var isTransitionFinished by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(300)
        isTransitionFinished = true
    }

    val lazyListState = rememberLazyListState()
    val favoriteIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
    var showSongInfoBottomSheet by remember { mutableStateOf(false) }
    val selectedSongForInfo by playerViewModel.selectedSongForInfo.collectAsStateWithLifecycle()
    val systemNavBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomBarHeightDp = resolveNavBarOccupiedHeight(systemNavBarInset, navBarCompactMode)
    var showPlaylistBottomSheet by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val isDarkTheme = LocalOrpheusDarkTheme.current
    val baseColorScheme = MaterialTheme.colorScheme

    val artistColorSchemePair by viewModel.artistColorScheme.collectAsStateWithLifecycle()
    val artistColorScheme = remember(artistColorSchemePair, isDarkTheme, baseColorScheme) {
        artistColorSchemePair?.let { pair -> if (isDarkTheme) pair.dark.asCoverColors() else pair.light }
            ?: baseColorScheme
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { viewModel.setCustomImage(it) }
    }

    LaunchedEffect(Unit) {
        playerViewModel.collapsePlayerSheet()
    }

    val headerImageRequestSize = remember(configuration.screenWidthDp, density.density) {
        with(density) { Size(configuration.screenWidthDp.dp.roundToPx(), DetailHeroHeight.roundToPx()) }
    }

    MaterialTheme(
        colorScheme = artistColorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            val waitingForArtist = uiState.isLoading && uiState.artist == null
            val showSpinner = rememberDelayedLoading(waitingForArtist)
            when {
                waitingForArtist || showSpinner -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (showSpinner) ContainedLoadingIndicator()
                    }
                }
                uiState.error != null && uiState.artist == null -> {
                    DetailErrorState(
                        message = uiState.error!!,
                        isNotFound = uiState.isNotFound,
                        onBack = navigateBackFromArtistDetail,
                        onRetry = { viewModel.retry() }
                    )
                }
                uiState.artist != null -> {
                    val artist = uiState.artist!!
                    val songs = uiState.songs
                    val displayUrl = uiState.effectiveImageUrl?.takeIf { it.isNotBlank() }
                    val collapsed by rememberDetailHeroCollapsed(lazyListState, hasArtwork = displayUrl != null)

                    val albumSections = uiState.albumSections
                    val playOrder = remember(albumSections, songs) {
                        albumSections.flatMap { it.songs }.ifEmpty { songs }
                    }
                    val expandedSections = remember { mutableStateMapOf<String, Boolean>() }
                    LaunchedEffect(albumSections) {
                        val currentKeys = albumSections.map { it.collapseKey() }.toSet()
                        currentKeys.forEach { key ->
                            if (expandedSections[key] == null) {
                                expandedSections[key] = true
                            }
                        }
                        expandedSections.keys
                            .filterNot { it in currentKeys }
                            .forEach { staleKey -> expandedSections.remove(staleKey) }
                    }
                    val play = { playOrder.firstOrNull()?.let { playerViewModel.showAndPlaySong(it, playOrder, artist.name) } }
                    val shuffle = { if (songs.isNotEmpty()) playerViewModel.playSongsShuffled(songs, artist.name) }

                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = detailListBottomPadding())
                    ) {
                        item(key = "artist_hero", contentType = "detail_hero") {
                            DetailHero(
                                title = artist.name,
                                onPlay = { play() },
                                onShuffle = shuffle,
                                playEnabled = songs.isNotEmpty(),
                                artwork = if (displayUrl == null) null else {
                                    {
                                        SmartImage(
                                            model = displayUrl,
                                            contentDescription = artist.name,
                                            contentScale = ContentScale.Crop,
                                            targetSize = headerImageRequestSize,
                                            allowHardware = true,
                                            crossfadeDurationMillis = 0,
                                            placeholderCacheKey = displayUrl,
                                            modifier = Modifier.matchParentSize()
                                        )
                                    }
                                },
                                details = { Text(formatSongCount(songs.size)) }
                            )
                        }

                        albumSections.forEach { section ->
                            if (section.songs.isEmpty()) return@forEach

                            val sectionKey = section.collapseKey()
                            val isExpanded = expandedSections[sectionKey] ?: true
                            val sectionSongs = if (isTransitionFinished) section.songs else section.songs.take(5)

                            item(
                                key = "${sectionKey}_header",
                                contentType = "artist_section_header"
                            ) {
                                ArtistAlbumSectionHeader(
                                    section = section,
                                    isExpanded = isExpanded,
                                    onToggleExpanded = {
                                        expandedSections[sectionKey] = !isExpanded
                                    },
                                    onPlayAlbum = {
                                        section.songs.firstOrNull()?.let { firstSong ->
                                            playerViewModel.showAndPlaySong(firstSong, section.songs)
                                        }
                                    }
                                )
                            }

                            if (isExpanded) {
                                itemsIndexed(
                                    items = sectionSongs,
                                    key = { songIndex, song -> "${sectionKey}_song_${song.id}_$songIndex" },
                                    contentType = { _, _ -> "artist_section_song" }
                                ) { songIndex, song ->
                                    PlaybackAwareTrackRow(
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = OrpheusMotion.openTween(),
                                            fadeOutSpec = OrpheusMotion.closeTween(),
                                            placementSpec = OrpheusMotion.openOffsetTween()
                                        ),
                                        song = song,
                                        number = song.trackNumber.rem(1000).takeIf { it > 0 } ?: (songIndex + 1),
                                        playerViewModel = playerViewModel,
                                        onClick = { playerViewModel.showAndPlaySong(song, section.songs) },
                                        onMoreClick = {
                                            playerViewModel.selectSongForInfo(song)
                                            showSongInfoBottomSheet = true
                                        }
                                    )
                                }
                            }

                            item(
                                key = "${sectionKey}_footer",
                                contentType = "artist_section_footer"
                            ) {
                                Spacer(modifier = Modifier.height(OrpheusSpacing.xs))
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
                        title = artist.name,
                        collapsed = collapsed,
                        onBack = navigateBackFromArtistDetail,
                        onPlay = { play() },
                        actions = {
                            ArtistImageMenu(
                                hasCustomImage = !artist.customImageUri.isNullOrBlank(),
                                onChangeImage = { imagePickerLauncher.launch("image/*") },
                                onClearCustomImage = { viewModel.clearCustomImage() }
                            )
                        }
                    )
                }
            }
        }

        if (showSongInfoBottomSheet && selectedSongForInfo != null) {
            val currentSong = selectedSongForInfo
            val isFavorite = remember(currentSong?.id, favoriteIds) {
                currentSong?.let { favoriteIds.contains(it.id) } ?: false
            }

            if (currentSong != null) {
                val removeFromListTrigger = remember(uiState.songs) {
                    {
                        viewModel.removeSongFromAlbumSection(currentSong.id)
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
                        playerViewModel = playerViewModel,
                    )
                }
            }
        }
    }
}

private fun ArtistAlbumSection.collapseKey(): String = "artist_album_${albumId}_${title}"

@Composable
private fun ArtistImageMenu(
    hasCustomImage: Boolean,
    onChangeImage: () -> Unit,
    onClearCustomImage: () -> Unit,
) {
    var showImageMenu by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { if (hasCustomImage) showImageMenu = true else onChangeImage() }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.presentation_batch_d_edit_artist_image_cd)
            )
        }
        DropdownMenu(
            expanded = showImageMenu,
            onDismissRequest = { showImageMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.presentation_batch_d_change_photo)) },
                leadingIcon = { Icon(Icons.Rounded.AddAPhoto, contentDescription = null) },
                onClick = {
                    showImageMenu = false
                    onChangeImage()
                }
            )
            if (hasCustomImage) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.presentation_batch_d_reset_to_default)) },
                    colors = MenuDefaults.itemColors(
                        textColor = MaterialTheme.colorScheme.error,
                        leadingIconColor = MaterialTheme.colorScheme.error
                    ),
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                    onClick = {
                        showImageMenu = false
                        onClearCustomImage()
                    }
                )
            }
        }
    }
}

/** An album of the artist as a plain row: artwork, name and detail; tapping it folds its tracks. */
@Composable
private fun ArtistAlbumSectionHeader(
    section: ArtistAlbumSection,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onPlayAlbum: () -> Unit
) {
    val expandIconRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = OrpheusMotion.openTween(),
        label = "ArtistAlbumExpandRotation"
    )
    val subtitle = remember(section.year, section.songs.size) {
        buildList {
            section.year?.takeIf { it > 0 }?.let { add(it.toString()) }
            add(formatSongCount(section.songs.size))
        }.joinToString(", ")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onToggleExpanded)
            .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SmartImage(
            model = section.albumArtUriString,
            contentDescription = section.title,
            targetSize = SmartImageCompactListTargetSize,
            modifier = Modifier
                .size(48.dp)
                .clip(TerminalCornerShape)
        )
        Spacer(Modifier.width(OrpheusSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onPlayAlbum) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.presentation_batch_d_cd_play_title, section.title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = if (isExpanded) {
                stringResource(R.string.presentation_batch_d_cd_collapse_title, section.title)
            } else {
                stringResource(R.string.presentation_batch_d_cd_expand_title, section.title)
            },
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(horizontal = OrpheusSpacing.sm)
                .graphicsLayer { rotationZ = expandIconRotation }
        )
    }
}
