package com.yuukifst.orpheus.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Playlist
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistMultiSelectionBottomSheet(
    selectedPlaylists: ImmutableList<Playlist>,
    onDismiss: () -> Unit,
    onDeleteAll: () -> Unit,
    onExportAll: () -> Unit,
    onMergeAll: () -> Unit,
    onShareAll: () -> Unit
) {
    val sheetState = rememberModalSheetState()
    var deleteArmed by remember { mutableStateOf(false) }
    LaunchedEffect(deleteArmed) {
        if (deleteArmed) {
            delay(3000)
            deleteArmed = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = OrpheusSpacing.lg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.md, bottom = OrpheusSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StackedPlaylistCovers(
                    playlists = remember(selectedPlaylists) { selectedPlaylists.take(3).toImmutableList() }
                )
                Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.multi_selection_playlists_count_upper, selectedPlaylists.size),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.multi_selection_selected),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LibrarySheetOption(
                label = stringResource(R.string.cd_export_all),
                icon = rememberVectorPainter(Icons.Rounded.FileDownload),
                onClick = {
                    onExportAll()
                    onDismiss()
                }
            )
            LibrarySheetOption(
                label = stringResource(R.string.cd_merge_all),
                icon = rememberVectorPainter(Icons.Rounded.Merge),
                onClick = {
                    onMergeAll()
                    onDismiss()
                }
            )
            LibrarySheetOption(
                label = stringResource(R.string.cd_share_all),
                icon = rememberVectorPainter(Icons.Rounded.Share),
                onClick = {
                    onShareAll()
                    onDismiss()
                }
            )
            LibrarySheetOption(
                label = if (deleteArmed) {
                    pluralStringResource(
                        R.plurals.ui_polish_3_delete_playlists_tap_again,
                        selectedPlaylists.size,
                        selectedPlaylists.size
                    )
                } else {
                    stringResource(R.string.delete_action)
                },
                icon = rememberVectorPainter(Icons.Rounded.Delete),
                contentColor = MaterialTheme.colorScheme.error,
                onClick = {
                    if (deleteArmed) {
                        onDeleteAll()
                        onDismiss()
                    } else {
                        deleteArmed = true
                    }
                }
            )
        }
    }
}

@Composable
private fun StackedPlaylistCovers(playlists: ImmutableList<Playlist>) {
    val imageSize = 40.dp
    val step = 16.dp
    val borderColor = MaterialTheme.colorScheme.surfaceContainer

    Box(
        modifier = Modifier
            .width(if (playlists.isEmpty()) 0.dp else imageSize + step * (playlists.size - 1))
            .height(imageSize)
    ) {
        playlists.forEachIndexed { index, playlist ->
            Box(
                modifier = Modifier
                    .offset { IntOffset((step * index).roundToPx(), 0) }
                    .zIndex((playlists.size - index).toFloat())
                    .size(imageSize)
                    .background(borderColor, TerminalCornerShape)
                    .padding(2.dp)
            ) {
                PlaylistCover(
                    playlist = playlist,
                    playlistSongs = persistentListOf(),
                    size = imageSize - 4.dp
                )
            }
        }
    }
}
