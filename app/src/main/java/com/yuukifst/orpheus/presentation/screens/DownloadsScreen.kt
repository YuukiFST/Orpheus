package com.yuukifst.orpheus.presentation.screens
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape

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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.youtube.model.YouTubeTrack
import kotlinx.collections.immutable.toImmutableList
import sh.calvin.reorderable.rememberReorderableLazyListState
import com.yuukifst.orpheus.presentation.components.SmartImage
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.MenuDefaults
import androidx.compose.material.icons.rounded.Download
import com.yuukifst.orpheus.presentation.components.OrpheusEmptyState
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import kotlinx.coroutines.delay
import com.yuukifst.orpheus.presentation.components.SmartImageYouTubeListTargetSize
import com.yuukifst.orpheus.presentation.components.resolveNavBarOccupiedHeight
import com.yuukifst.orpheus.presentation.viewmodel.DownloadsViewModel
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.utils.formatDuration

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DownloadsScreen(
    paddingValues: PaddingValues,
    playerViewModel: PlayerViewModel = hiltViewModel(),
    viewModel: DownloadsViewModel = hiltViewModel(),
) {
    val loadedDownloads by viewModel.downloads.collectAsStateWithLifecycle()
    val downloads = loadedDownloads.orEmpty()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val statusBarTopInset = WindowInsets.systemBars.asPaddingValues().calculateTopPadding()
    val systemNavBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val navBarCompactMode by playerViewModel.navBarCompactMode.collectAsStateWithLifecycle()
    val bottomBarHeightDp = resolveNavBarOccupiedHeight(systemNavBarInset, navBarCompactMode)
    var trackToRename by remember { mutableStateOf<YouTubeTrack?>(null) }
    val queueState by viewModel.queueState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    // Drag preview of "Up next"; committed to the queue once the drag ends.
    var localPending by remember(queueState.pending) { mutableStateOf(queueState.pending) }
    var draggedVideoId by remember { mutableStateOf<String?>(null) }
    val reorderableState = rememberReorderableLazyListState(
        lazyListState = listState,
        onMove = { from, to ->
            val fromIndex = localPending.indexOfFirst { pendingDownloadKey(it.videoId) == from.key }
            val toIndex = localPending.indexOfFirst { pendingDownloadKey(it.videoId) == to.key }
            if (fromIndex < 0 || toIndex < 0) return@rememberReorderableLazyListState
            if (draggedVideoId == null) draggedVideoId = localPending[fromIndex].videoId
            localPending = localPending.toMutableList()
                .apply { add(toIndex, removeAt(fromIndex)) }
                .toImmutableList()
        },
    )
    LaunchedEffect(reorderableState.isAnyItemDragging) {
        if (reorderableState.isAnyItemDragging) return@LaunchedEffect
        val videoId = draggedVideoId ?: return@LaunchedEffect
        draggedVideoId = null
        val droppedAt = localPending.indexOfFirst { it.videoId == videoId }
        if (droppedAt < 0) return@LaunchedEffect
        viewModel.movePending(videoId, beforeVideoId = localPending.getOrNull(droppedAt + 1)?.videoId)
    }
    val queueActions = remember(viewModel) {
        DownloadQueueActions(
            onCancelCurrent = viewModel::removeFromQueue,
            onDownloadNext = viewModel::downloadNext,
            onMoveToBottom = viewModel::moveToBottom,
            onRemove = viewModel::removeFromQueue,
            onRetry = viewModel::retry,
            onRetryAll = viewModel::retryAllFailed,
        )
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbarMessage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(paddingValues),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.downloads_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = statusBarTopInset + 16.dp,
                    bottom = 12.dp,
                ),
            )

            if (loadedDownloads == null) {
                // Waiting for the first database answer: show nothing rather than a false empty state.
            } else if (downloads.isEmpty() && queueState.isEmpty) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = OrpheusSpacing.lg),
                    contentAlignment = Alignment.Center,
                ) {
                    OrpheusEmptyState(
                        title = stringResource(R.string.downloads_empty),
                        body = stringResource(R.string.ui_polish_3_downloads_empty_body),
                        icon = Icons.Rounded.Download,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    userScrollEnabled = !reorderableState.isAnyItemDragging,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = bottomBarHeightDp + 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    downloadQueueSections(
                        current = queueState.current,
                        pending = localPending,
                        failed = queueState.failed,
                        downloadProgress = viewModel.downloadProgress,
                        reorderableState = reorderableState,
                        actions = queueActions,
                    )
                    if (downloads.isNotEmpty() && !queueState.isEmpty) {
                        item(key = "header_downloaded") {
                            DownloadSectionHeader(stringResource(R.string.downloads_section_downloaded))
                        }
                    }
                    items(downloads, key = { it.videoId }) { track ->
                        DownloadedTrackItem(
                            track = track,
                            modifier = downloadRowAnimation(),
                            onPlay = { viewModel.play(track) },
                            onRename = { trackToRename = track },
                            onDelete = { viewModel.delete(track.videoId) },
                        )
                    }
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

    trackToRename?.let { track ->
        RenameDownloadDialog(
            initialTitle = track.effectiveTitle,
            onDismiss = { trackToRename = null },
            onConfirm = { newTitle ->
                viewModel.rename(track.videoId, newTitle)
                trackToRename = null
            },
        )
    }
}

@Composable
private fun DownloadedTrackItem(
    track: YouTubeTrack,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    // Delete removes the file for good, so the first tap only arms it; it disarms after 3 s or when the menu closes.
    var confirmDelete by remember { mutableStateOf(false) }
    LaunchedEffect(confirmDelete) {
        if (confirmDelete) {
            delay(3000)
            confirmDelete = false
        }
    }
    val closeMenu = {
        showMenu = false
        confirmDelete = false
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(TerminalCornerShape)
            .clickable(onClick = onPlay)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SmartImage(
            model = track.thumbnailUrl,
            contentDescription = track.effectiveTitle,
            modifier = Modifier
                .size(72.dp)
                .clip(TerminalCornerShape),
            targetSize = SmartImageYouTubeListTargetSize,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.effectiveTitle,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (track.durationMs > 0L) {
                    "${track.channelName} · ${formatDuration(track.durationMs)}"
                } else {
                    track.channelName
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.downloads_cd_more_actions))
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = closeMenu) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.downloads_action_play)) },
                    onClick = {
                        closeMenu()
                        onPlay()
                    },
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.downloads_action_rename)) },
                    onClick = {
                        closeMenu()
                        onRename()
                    },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (confirmDelete) R.string.ui_polish_3_downloads_delete_confirm else R.string.downloads_action_delete
                            )
                        )
                    },
                    onClick = {
                        if (confirmDelete) {
                            closeMenu()
                            onDelete()
                        } else {
                            confirmDelete = true
                        }
                    },
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                    colors = MenuDefaults.itemColors(
                        textColor = MaterialTheme.colorScheme.error,
                        leadingIconColor = MaterialTheme.colorScheme.error,
                    ),
                )
            }
        }
    }
}

@Composable
private fun RenameDownloadDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.downloads_rename_title)) },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.downloads_rename_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = {
                    if (title.isNotBlank()) onConfirm(title)
                }),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            OrpheusTextButton(
                onClick = { onConfirm(title) },
                enabled = title.isNotBlank(),
            ) {
                Text(stringResource(R.string.downloads_rename_save))
            }
        },
        dismissButton = {
            OrpheusTextButton(onClick = onDismiss) {
                Text(stringResource(R.string.downloads_rename_cancel))
            }
        },
    )
}
