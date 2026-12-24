package com.yuukifst.orpheus.presentation.components

import android.app.Activity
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.size.Size
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiSelectionBottomSheet(
    selectedSongs: ImmutableList<Song>,
    favoriteSongIds: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onPlayAll: () -> Unit,
    onAddToQueue: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleLikeAll: (shouldLike: Boolean) -> Unit,
    onShareAll: () -> Unit,
    onDeleteAll: (activity: Activity, onResult: (Boolean) -> Unit) -> Unit,
    onBatchEdit: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalSheetState()

    val allAreLiked by remember(selectedSongs, favoriteSongIds) {
        derivedStateOf {
            selectedSongs.isNotEmpty() && selectedSongs.all { favoriteSongIds.contains(it.id) }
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
                .verticalScroll(rememberScrollState())
                .padding(bottom = OrpheusSpacing.lg)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.xxs, bottom = OrpheusSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StackedAlbumArts(songs = remember(selectedSongs) { selectedSongs.take(3).toImmutableList() })
                Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
                Box(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.presentation_batch_e_n_songs_selected,
                            selectedSongs.size,
                            selectedSongs.size
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onBatchEdit,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.cd_edit_song_metadata),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LibrarySheetPrimaryButton(
                text = stringResource(R.string.action_play_all),
                icon = Icons.Rounded.PlayArrow,
                onClick = {
                    onPlayAll()
                    onDismiss()
                }
            )
            Spacer(modifier = Modifier.height(OrpheusSpacing.xs))

            LibrarySheetOption(
                label = stringResource(if (allAreLiked) R.string.cd_unlike_all else R.string.cd_like_all),
                icon = rememberVectorPainter(if (allAreLiked) Icons.Rounded.HeartBroken else Icons.Rounded.FavoriteBorder),
                onClick = {
                    onToggleLikeAll(!allAreLiked)
                    onDismiss()
                }
            )
            LibrarySheetOption(
                label = stringResource(R.string.cd_play_next_in_queue),
                icon = rememberVectorPainter(Icons.AutoMirrored.Filled.QueueMusic),
                onClick = {
                    onPlayNext()
                    onDismiss()
                }
            )
            LibrarySheetOption(
                label = stringResource(R.string.action_add_to_queue),
                icon = rememberVectorPainter(Icons.AutoMirrored.Rounded.QueueMusic),
                onClick = {
                    onAddToQueue()
                    onDismiss()
                }
            )
            LibrarySheetOption(
                label = stringResource(R.string.cd_add_to_playlist),
                icon = rememberVectorPainter(Icons.AutoMirrored.Rounded.PlaylistAdd),
                onClick = {
                    onAddToPlaylist()
                    onDismiss()
                }
            )
            LibrarySheetOption(
                label = stringResource(R.string.cd_share_all_as_zip),
                icon = rememberVectorPainter(Icons.Rounded.Share),
                onClick = {
                    onShareAll()
                    onDismiss()
                }
            )
            LibrarySheetOption(
                label = stringResource(R.string.action_delete_all),
                icon = rememberVectorPainter(Icons.Rounded.Delete),
                contentColor = MaterialTheme.colorScheme.error,
                onClick = {
                    val activity = (context as? Activity)
                    if (activity != null) {
                        onDeleteAll(activity) { success ->
                            if (success) onDismiss()
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun StackedAlbumArts(
    songs: ImmutableList<Song>,
    modifier: Modifier = Modifier
) {
    val imageSize = 40.dp
    val step = 16.dp
    val borderColor = MaterialTheme.colorScheme.surfaceContainer

    Box(
        modifier = modifier
            .width(if (songs.isEmpty()) 0.dp else imageSize + step * (songs.size - 1))
            .height(imageSize)
    ) {
        songs.forEachIndexed { index, song ->
            Box(
                modifier = Modifier
                    .offset { IntOffset((step * index).roundToPx(), 0) }
                    .zIndex((songs.size - index).toFloat())
                    .size(imageSize)
                    .background(borderColor, TerminalCornerShape)
                    .padding(2.dp)
                    .clip(TerminalCornerShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                SmartImage(
                    model = song.albumArtUriString,
                    contentDescription = null,
                    shape = TerminalCornerShape,
                    targetSize = Size(128, 128),
                    modifier = Modifier.matchParentSize()
                )
            }
        }
    }
}
