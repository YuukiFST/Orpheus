package com.yuukifst.orpheus.presentation.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import coil.size.Size
import coil.size.pxOrElse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Playlist
import com.yuukifst.orpheus.data.model.PlaylistShapeType
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.data.model.SortOption
import com.yuukifst.orpheus.data.model.isSmartPlaylist
import com.yuukifst.orpheus.presentation.components.DetailHero
import com.yuukifst.orpheus.presentation.components.DetailHeroHeight
import com.yuukifst.orpheus.presentation.components.DetailTopBar
import com.yuukifst.orpheus.presentation.components.ExpressiveScrollBar
import com.yuukifst.orpheus.presentation.components.LibrarySortBottomSheet
import com.yuukifst.orpheus.presentation.components.NavigableSongInfoSheet
import com.yuukifst.orpheus.presentation.components.OrpheusEmptyState
import com.yuukifst.orpheus.presentation.components.OrpheusEmptyStateSize
import com.yuukifst.orpheus.presentation.components.PlaylistBottomSheet
import com.yuukifst.orpheus.presentation.components.SmartImage
import com.yuukifst.orpheus.presentation.components.SongPickerBottomSheet
import com.yuukifst.orpheus.presentation.components.detailListBottomPadding
import com.yuukifst.orpheus.presentation.components.rememberDelayedLoading
import com.yuukifst.orpheus.presentation.components.rememberDetailHeroCollapsed
import com.yuukifst.orpheus.presentation.components.rememberModalSheetState
import com.yuukifst.orpheus.presentation.components.resolveNavBarOccupiedHeight
import com.yuukifst.orpheus.presentation.components.subcomps.EnhancedSongListItem
import com.yuukifst.orpheus.presentation.navigation.Screen
import com.yuukifst.orpheus.presentation.navigation.navigateSafely
import com.yuukifst.orpheus.presentation.utils.LocalAppHapticsConfig
import com.yuukifst.orpheus.presentation.utils.performAppCompatHapticFeedback
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.presentation.viewmodel.PlaylistSongsOrderMode
import com.yuukifst.orpheus.presentation.viewmodel.PlaylistViewModel
import com.yuukifst.orpheus.presentation.viewmodel.PlaylistViewModel.Companion.FOLDER_PLAYLIST_PREFIX
import com.yuukifst.orpheus.ui.theme.OrpheusFilledTonalButton
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.utils.formatSongCount
import com.yuukifst.orpheus.utils.formatTotalDuration
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(
    ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class
)
@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    onBackClick: () -> Unit,
    onDeletePlayListClick: () -> Unit,
    playerViewModel: PlayerViewModel,
    playlistViewModel: PlaylistViewModel = hiltViewModel(),
    navController: NavController
) {
    val uiState by playlistViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val fallbackPlaylistName = stringResource(R.string.shortcut_playlist_short)
    val sortSongsLabel = stringResource(R.string.presentation_batch_b_sort_songs)
    val moreOptionsLabel = stringResource(R.string.presentation_batch_b_more_options)
    val addSongsCd = stringResource(R.string.presentation_batch_b_add_songs)
    val addLabel = stringResource(R.string.presentation_batch_b_add)
    val removeLabel = stringResource(R.string.cd_remove)
    val removeSongsCd = stringResource(R.string.presentation_batch_b_remove_songs)
    val reorderLabel = stringResource(R.string.presentation_batch_b_reorder)
    val reorderSongsCd = stringResource(R.string.presentation_batch_b_reorder_songs)
    val reorderSongCd = stringResource(R.string.presentation_batch_b_reorder_song)
    val playlistEmptyTitle = stringResource(R.string.presentation_batch_b_playlist_empty_title)
    val playlistEmptyFolder = stringResource(R.string.presentation_batch_b_playlist_empty_folder_body)
    val playlistEmptyAddHint = stringResource(R.string.presentation_batch_b_playlist_empty_add_hint)
    val playlistOptionsTitle = stringResource(R.string.presentation_batch_b_playlist_options_title)
    val editPlaylistLabel = stringResource(R.string.presentation_batch_b_edit_playlist)
    val deletePlaylistLabel = stringResource(R.string.presentation_batch_b_delete_playlist)
    val setDefaultTransitionLabel = stringResource(R.string.presentation_batch_b_set_default_transition)
    val exportPlaylistLabel = stringResource(R.string.presentation_batch_b_export_playlist)
    val deletePlaylistConfirmTitle = stringResource(
        R.string.presentation_batch_b_delete_playlist_confirm_title,
        uiState.currentPlaylistDetails?.name.orEmpty()
    )
    val deletePlaylistConfirmBody = stringResource(R.string.presentation_batch_b_delete_playlist_confirm_body)
    val sortSheetTitle = stringResource(R.string.presentation_batch_b_sort_songs)
    val currentPlaylist = uiState.currentPlaylistDetails
    val isFolderPlaylist = currentPlaylist?.id?.startsWith(FOLDER_PLAYLIST_PREFIX) == true
    val isSmartPlaylist = currentPlaylist?.isSmartPlaylist == true
    val isEditablePlaylist = !isFolderPlaylist && !isSmartPlaylist
    val songsInPlaylist = uiState.currentPlaylistSongs
    val hasYouTubeTracks = uiState.currentPlaylistMixedTracks.any { it is com.yuukifst.orpheus.data.model.PlaylistMixedTrack.YouTube }

    LaunchedEffect(playlistId) {
        playlistViewModel.loadPlaylistDetails(playlistId)
    }

    var showAddSongsSheet by remember { mutableStateOf(false) }

    var isReorderModeEnabled by remember { mutableStateOf(false) }
    var isRemoveModeEnabled by remember { mutableStateOf(false) }
    var showSongInfoBottomSheet by remember { mutableStateOf(false) }
    var showPlaylistOptionsSheet by remember { mutableStateOf(false) }
    var showEditPlaylistDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    val m3uExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        uri?.let {
            currentPlaylist?.let { playlist ->
                playlistViewModel.exportM3u(playlist, it, context)
            }
        }
    }

    val selectedSongForInfo by playerViewModel.selectedSongForInfo.collectAsStateWithLifecycle()
    val favoriteIds by playerViewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val stableOnMoreOptionsClick: (Song) -> Unit = remember {
        { song ->
            playerViewModel.selectSongForInfo(song)
            showSongInfoBottomSheet = true
        }
    }
    val systemNavBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
    val bottomBarHeightDp = resolveNavBarOccupiedHeight(systemNavBarInset, navBarCompactMode)
    var showPlaylistBottomSheet by remember { mutableStateOf(false) }
    var localReorderableSongs by remember(songsInPlaylist) { mutableStateOf(songsInPlaylist) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val appHapticsConfig = LocalAppHapticsConfig.current
    var lastMovedFrom by remember { mutableStateOf<Int?>(null) }
    var lastMovedTo by remember { mutableStateOf<Int?>(null) }

    // The hero is the first list item, so moves are matched to songs by key, not by list index.
    val reorderableState = rememberReorderableLazyListState(
        lazyListState = listState,
        onMove = { from, to ->
            val fromIndex = localReorderableSongs.indexOfFirst { it.id == from.key }
            val toIndex = localReorderableSongs.indexOfFirst { it.id == to.key }
            if (fromIndex < 0 || toIndex < 0) return@rememberReorderableLazyListState
            localReorderableSongs = localReorderableSongs.toMutableList().apply {
                add(toIndex, removeAt(fromIndex))
            }
            if (lastMovedFrom == null) {
                lastMovedFrom = fromIndex
            }
            lastMovedTo = toIndex
        }
    )

    LaunchedEffect(reorderableState.isAnyItemDragging, isEditablePlaylist) {
        if (isEditablePlaylist && !reorderableState.isAnyItemDragging && lastMovedFrom != null && lastMovedTo != null) {
            currentPlaylist?.let {
                playlistViewModel.reorderSongsInPlaylist(it.id, lastMovedFrom!!, lastMovedTo!!)
            }
            lastMovedFrom = null
            lastMovedTo = null
        } else if (!isEditablePlaylist && !reorderableState.isAnyItemDragging) {
            lastMovedFrom = null
            lastMovedTo = null
        }
    }

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val heroImageSize = remember(configuration.screenWidthDp, density.density) {
        with(density) { Size(configuration.screenWidthDp.dp.roundToPx(), DetailHeroHeight.roundToPx()) }
    }
    val collageArts = remember(songsInPlaylist) {
        songsInPlaylist.asSequence()
            .mapNotNull { it.albumArtUriString?.takeIf { uri -> uri.isNotBlank() } }
            .distinct()
            .take(4)
            .toList()
    }
    val hasArtwork = currentPlaylist != null &&
        (currentPlaylist.coverImageUri != null || currentPlaylist.coverColorArgb != null || collageArts.isNotEmpty())
    val collapsed by rememberDetailHeroCollapsed(listState, hasArtwork = hasArtwork)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val waitingForPlaylist = currentPlaylist == null && (uiState.isLoading || !uiState.playlistNotFound)
        val showSpinner = rememberDelayedLoading(waitingForPlaylist)
        if (waitingForPlaylist || showSpinner) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { if (showSpinner) ContainedLoadingIndicator() }
        } else if (uiState.playlistNotFound) {
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text(
                    text = stringResource(id = R.string.playlist_not_found),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        } else if (currentPlaylist != null) {
            val playAll = {
                if (songsInPlaylist.isNotEmpty()) {
                    if (hasYouTubeTracks) {
                        playlistViewModel.playCurrentPlaylist(0)
                    } else {
                        playerViewModel.playSongs(
                            localReorderableSongs,
                            localReorderableSongs.first(),
                            currentPlaylist.name
                        )
                        if (playerViewModel.stablePlayerState.value.isShuffleEnabled) playerViewModel.toggleShuffle()
                    }
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = detailListBottomPadding())
            ) {
                item(key = "playlist_hero", contentType = "detail_hero") {
                    DetailHero(
                        title = currentPlaylist.name,
                        onPlay = { playAll() },
                        onShuffle = {
                            if (localReorderableSongs.isNotEmpty()) {
                                playerViewModel.playSongsShuffled(
                                    songsToPlay = localReorderableSongs,
                                    queueName = currentPlaylist.name,
                                    playlistId = currentPlaylist.id,
                                )
                            }
                        },
                        playEnabled = songsInPlaylist.isNotEmpty(),
                        artwork = if (!hasArtwork) null else {
                            { PlaylistHeroArtwork(currentPlaylist, collageArts, heroImageSize) }
                        },
                        details = {
                            Text(
                                text = stringResource(
                                    R.string.presentation_batch_f_status_bullet_step,
                                    formatSongCount(songsInPlaylist.size),
                                    formatTotalDuration(songsInPlaylist)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }

                if (isEditablePlaylist) {
                    item(key = "playlist_edit_row", contentType = "playlist_edit_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.md, bottom = OrpheusSpacing.sm),
                            horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)
                        ) {
                            PlaylistEditToggle(
                                label = addLabel,
                                contentDescription = addSongsCd,
                                selected = false,
                                onClick = { showAddSongsSheet = true }
                            ) { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            PlaylistEditToggle(
                                label = removeLabel,
                                contentDescription = removeSongsCd,
                                selected = isRemoveModeEnabled,
                                onClick = { isRemoveModeEnabled = !isRemoveModeEnabled }
                            ) {
                                Icon(Icons.Default.RemoveCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            PlaylistEditToggle(
                                label = reorderLabel,
                                contentDescription = reorderSongsCd,
                                selected = isReorderModeEnabled,
                                onClick = { isReorderModeEnabled = !isReorderModeEnabled }
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.drag_order_icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (localReorderableSongs.isEmpty()) {
                    item(key = "playlist_empty", contentType = "playlist_empty") {
                        val emptyMessage = when {
                            isFolderPlaylist -> playlistEmptyFolder
                            isSmartPlaylist -> stringResource(R.string.presentation_batch_b_playlist_empty_smart_body)
                            else -> playlistEmptyAddHint
                        }
                        Box(Modifier.padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.lg)) {
                            OrpheusEmptyState(
                                title = playlistEmptyTitle,
                                body = emptyMessage,
                                icon = Icons.Filled.MusicOff,
                                actionLabel = if (isEditablePlaylist) addSongsCd else null,
                                onAction = if (isEditablePlaylist) ({ showAddSongsSheet = true }) else null,
                                size = OrpheusEmptyStateSize.Card
                            )
                        }
                    }
                }

                items(
                    items = localReorderableSongs,
                    key = { item -> item.id },
                    contentType = { "playlist_song" }
                ) { song ->
                    val playbackUiState by rememberSongPlaybackUiState(song.id, playerViewModel)
                    ReorderableItem(
                        state = reorderableState,
                        key = song.id,
                    ) { isDragging ->
                        val scale by animateFloatAsState(if (isDragging) 1.03f else 1f, label = "scale")
                        val showHandle = isReorderModeEnabled && isEditablePlaylist
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .then(
                                    if (isDragging) Modifier.background(MaterialTheme.colorScheme.surfaceContainer)
                                    else Modifier
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedVisibility(visible = showHandle) {
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier
                                        .padding(start = OrpheusSpacing.xxs)
                                        .draggableHandle(
                                            onDragStarted = {
                                                performAppCompatHapticFeedback(
                                                    view,
                                                    appHapticsConfig,
                                                    HapticFeedbackConstantsCompat.GESTURE_START
                                                )
                                            },
                                            onDragStopped = {
                                                performAppCompatHapticFeedback(
                                                    view,
                                                    appHapticsConfig,
                                                    HapticFeedbackConstantsCompat.GESTURE_END
                                                )
                                            }
                                        )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragIndicator,
                                        contentDescription = reorderSongCd,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            EnhancedSongListItem(
                                modifier = Modifier.weight(1f),
                                song = song,
                                isPlaying = playbackUiState.isPlaying,
                                isCurrentSong = playbackUiState.isCurrentSong,
                                onMoreOptionsClick = stableOnMoreOptionsClick,
                                onClick = {
                                    if (hasYouTubeTracks) {
                                        val index = songsInPlaylist.indexOf(song).coerceAtLeast(0)
                                        playlistViewModel.playCurrentPlaylist(index)
                                    } else {
                                        playerViewModel.playSongs(
                                            localReorderableSongs,
                                            song,
                                            currentPlaylist.name,
                                            currentPlaylist.id
                                        )
                                    }
                                }
                            )
                            AnimatedVisibility(visible = isRemoveModeEnabled && isEditablePlaylist) {
                                IconButton(
                                    onClick = { playlistViewModel.removeSongFromPlaylist(currentPlaylist.id, song.id) },
                                    modifier = Modifier.padding(end = OrpheusSpacing.xxs)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RemoveCircleOutline,
                                        contentDescription = removeLabel,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (collapsed && (listState.canScrollForward || listState.canScrollBackward)) {
                ExpressiveScrollBar(
                    listState = listState,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .statusBarsPadding()
                        .padding(top = 72.dp, bottom = detailListBottomPadding())
                )
            }
        }

        DetailTopBar(
            title = currentPlaylist?.name ?: fallbackPlaylistName,
            collapsed = collapsed,
            onBack = onBackClick,
            onPlay = if (songsInPlaylist.isNotEmpty() && currentPlaylist != null) {
                {
                    if (hasYouTubeTracks) {
                        playlistViewModel.playCurrentPlaylist(0)
                    } else {
                        playerViewModel.playSongs(localReorderableSongs, localReorderableSongs.first(), currentPlaylist.name)
                        if (playerViewModel.stablePlayerState.value.isShuffleEnabled) playerViewModel.toggleShuffle()
                    }
                }
            } else null,
            actions = {
                if (currentPlaylist != null) {
                    IconButton(onClick = { playerViewModel.showSortingSheet() }) {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.Sort, contentDescription = sortSongsLabel)
                    }
                }
                if (currentPlaylist != null && !isFolderPlaylist) {
                    IconButton(onClick = { showPlaylistOptionsSheet = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = moreOptionsLabel)
                    }
                }
            }
        )
    }

    if (showAddSongsSheet && currentPlaylist != null && isEditablePlaylist) {
        SongPickerBottomSheet(
            initiallySelectedSongIds = currentPlaylist.songIds.toSet(),
            onDismiss = { showAddSongsSheet = false },
            onConfirm = { selectedIds ->
                playlistViewModel.addSongsToPlaylist(currentPlaylist.id, selectedIds.toList())
                showAddSongsSheet = false
            }
        )
    }
    if (showPlaylistOptionsSheet && !isFolderPlaylist) {
        val sheetState = rememberModalSheetState()

        ModalBottomSheet(
            onDismissRequest = { showPlaylistOptionsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = OrpheusSpacing.sm)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = playlistOptionsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    currentPlaylist?.name?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                PlaylistActionItem(
                    icon = painterResource(R.drawable.rounded_edit_24),
                    label = editPlaylistLabel,
                    onClick = {
                        showPlaylistOptionsSheet = false
                        showEditPlaylistDialog = true
                    }
                )
                PlaylistActionItem(
                    icon = painterResource(R.drawable.rounded_delete_24),
                    label = deletePlaylistLabel,
                    onClick = {
                        showPlaylistOptionsSheet = false
                        showDeleteConfirmation = true
                    }
                )
                PlaylistActionItem(
                    icon = painterResource(R.drawable.outline_graph_1_24),
                    label = setDefaultTransitionLabel,
                    onClick = {
                        showPlaylistOptionsSheet = false
                        navController.navigateSafely(Screen.EditTransition.createRoute(playlistId))
                    }
                )
                PlaylistActionItem(
                    icon = painterResource(R.drawable.rounded_attach_file_24),
                    label = exportPlaylistLabel,
                    onClick = {
                        showPlaylistOptionsSheet = false
                        val sanitizedName = PlaylistViewModel.sanitizeFileName(
                            currentPlaylist?.name ?: fallbackPlaylistName
                        )
                        m3uExportLauncher.launch("$sanitizedName.m3u")
                    }
                )
            }
        }
    }

    if (showEditPlaylistDialog && currentPlaylist != null) {
        val initialShapeType = try {
            currentPlaylist.coverShapeType?.let { PlaylistShapeType.valueOf(it) } ?: PlaylistShapeType.Circle
        } catch (e: Exception) {
            PlaylistShapeType.Circle
        }

        EditPlaylistDialog(
            visible = showEditPlaylistDialog,
            currentName = currentPlaylist.name,
            currentImageUri = currentPlaylist.coverImageUri,
            currentColor = currentPlaylist.coverColorArgb,
            currentIconName = currentPlaylist.coverIconName,
            currentShapeType = initialShapeType,
            currentShapeDetail1 = currentPlaylist.coverShapeDetail1,
            currentShapeDetail2 = currentPlaylist.coverShapeDetail2,
            currentShapeDetail3 = currentPlaylist.coverShapeDetail3,
            currentShapeDetail4 = currentPlaylist.coverShapeDetail4,
            onDismiss = { showEditPlaylistDialog = false },
            onSave = { name, imageUri, color, icon, scale, panX, panY, shapeType, d1, d2, d3, d4 ->
                playlistViewModel.updatePlaylistParameters(
                    playlistId = currentPlaylist.id,
                    name = name,
                    coverImageUri = imageUri,
                    coverColor = color,
                    coverIcon = icon,
                    cropScale = scale,
                    cropPanX = panX,
                    cropPanY = panY,
                    coverShapeType = shapeType,
                    coverShapeDetail1 = d1,
                    coverShapeDetail2 = d2,
                    coverShapeDetail3 = d3,
                    coverShapeDetail4 = d4
                )
                showEditPlaylistDialog = false
            }
        )
    }
    if (showDeleteConfirmation && currentPlaylist != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text(deletePlaylistConfirmTitle) },
            text = {
                val songCount = currentPlaylist.songIds.size
                Text(
                    if (songCount > 0) {
                        pluralStringResource(R.plurals.ui_polish_5_delete_playlist_body, songCount, songCount)
                    } else {
                        deletePlaylistConfirmBody
                    }
                )
            },
            confirmButton = {
                OrpheusTextButton(
                    onClick = {
                        playlistViewModel.deletePlaylist(currentPlaylist.id)
                        onDeletePlayListClick()
                        showDeleteConfirmation = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(deletePlaylistLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            dismissButton = {
                OrpheusTextButton(onClick = { showDeleteConfirmation = false }) {
                    Text(stringResource(R.string.ui_polish_5_keep_playlist), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        )
    }

    if (showSongInfoBottomSheet && selectedSongForInfo != null) {
        val currentSong = selectedSongForInfo
        val isFavorite = remember(currentSong?.id, favoriteIds) {
            derivedStateOf {
                currentSong?.let {
                    favoriteIds.contains(
                        it.id
                    )
                }
            }
        }.value ?: false

        if (currentSong != null) {
            NavigableSongInfoSheet(
                song = currentSong,
                isFavorite = isFavorite,
                navController = navController,
                playerViewModel = playerViewModel,
                onDismiss = { showSongInfoBottomSheet = false },
                onAddToPlaylist = { showPlaylistBottomSheet = true },
                removeFromListTrigger = {
                    playlistViewModel.removeSongFromPlaylist(playlistId, currentSong.id)
                },
                showRemoveFromPlaylist = true
            )
            if (showPlaylistBottomSheet) {
                val playlistUiState by playlistViewModel.uiState.collectAsStateWithLifecycle()

                PlaylistBottomSheet(
                    playlistUiState = playlistUiState,
                    songs = persistentListOf(currentSong),
                    onDismiss = {
                        showPlaylistBottomSheet = false
                    },
                    currentPlaylistId = playlistId,
                    bottomBarHeight = bottomBarHeightDp,
                    playerViewModel = playerViewModel,
                )
            }
        }
    }

    val isSortSheetVisible by playerViewModel.isSortingSheetVisible.collectAsStateWithLifecycle()

    if (isSortSheetVisible) {
        val isManualMode = uiState.playlistSongsOrderMode is PlaylistSongsOrderMode.Manual
        val rawOption = uiState.currentPlaylistSongsSortOption
        val currentSortOption = if (isManualMode) {
            SortOption.SongDefaultOrder
        } else if (currentPlaylist != null) {
            rawOption
        } else {
            SortOption.SongTitleAZ
        }

        val songSortOptions = persistentListOf(
            SortOption.SongDefaultOrder,
            SortOption.SongTitleAZ,
            SortOption.SongTitleZA,
            SortOption.SongArtist,
            SortOption.SongArtistDesc,
            SortOption.SongAlbum,
            SortOption.SongAlbumDesc,
            SortOption.SongDateAdded,
            SortOption.SongDateAddedAsc,
            SortOption.SongDuration,
            SortOption.SongDurationAsc
        )

        LibrarySortBottomSheet(
            title = sortSheetTitle,
            options = songSortOptions,
            selectedOption = currentSortOption,
            onDismiss = { playerViewModel.hideSortingSheet() },
            onOptionSelected = { option ->
                 playlistViewModel.sortPlaylistSongs(option)
                 playerViewModel.hideSortingSheet()
                 scope.launch {
                     kotlinx.coroutines.delay(100)
                     listState.animateScrollToItem(0)
                 }
            },
            onDirectionToggle = { option ->
                playlistViewModel.sortPlaylistSongs(option)
                scope.launch {
                    kotlinx.coroutines.delay(100)
                    listState.animateScrollToItem(0)
                }
            },
            showViewToggle = false
        )
    }
}

@Composable
private fun PlaylistActionItem(
    icon: Painter,
    label: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = if (color == MaterialTheme.colorScheme.onSurface) MaterialTheme.colorScheme.onSurfaceVariant else color
        )
        Spacer(modifier = Modifier.width(OrpheusSpacing.md))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = color
        )
    }
}

/** One of the playlist's edit controls: quiet until [selected], then in the accent. */
@Composable
private fun RowScope.PlaylistEditToggle(
    label: String,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val colors: ButtonColors = if (selected) {
        ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    } else {
        ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    }
    OrpheusFilledTonalButton(
        onClick = onClick,
        colors = colors,
        contentPadding = PaddingValues(horizontal = OrpheusSpacing.xs),
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 44.dp)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                this.selected = selected
            }
    ) {
        icon()
        Spacer(Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The playlist's own cover, its color, or a 2 x 2 collage of its first album covers, bled to the hero's edges. */
@Composable
private fun BoxScope.PlaylistHeroArtwork(playlist: Playlist, collageArts: List<String>, targetSize: Size) {
    val coverUri = playlist.coverImageUri
    val coverColor = playlist.coverColorArgb
    when {
        coverUri != null -> SmartImage(
            model = coverUri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            targetSize = targetSize,
            allowHardware = true,
            modifier = Modifier.matchParentSize()
        )
        coverColor != null -> Box(Modifier.matchParentSize().background(Color(coverColor)))
        collageArts.size >= 4 -> Column(Modifier.matchParentSize()) {
            val half = Size(targetSize.width.pxOrElse { 512 } / 2, targetSize.height.pxOrElse { 512 } / 2)
            collageArts.chunked(2).forEach { pair ->
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    pair.forEach { uri ->
                        SmartImage(
                            model = uri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            targetSize = half,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }
        }
        collageArts.isNotEmpty() -> SmartImage(
            model = collageArts.first(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            targetSize = targetSize,
            allowHardware = true,
            placeholderCacheKey = collageArts.first(),
            modifier = Modifier.matchParentSize()
        )
    }
}
