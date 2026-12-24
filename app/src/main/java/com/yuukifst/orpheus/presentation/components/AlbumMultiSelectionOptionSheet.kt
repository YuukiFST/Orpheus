package com.yuukifst.orpheus.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.size.Size
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Album
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumMultiSelectionOptionSheet(
    selectedAlbums: ImmutableList<Album>,
    maxSelection: Int,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit
) {
    val sheetState = rememberModalSheetState()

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
                StackedAlbumCovers(
                    albums = remember(selectedAlbums) { selectedAlbums.take(3).toImmutableList() }
                )
                Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.presentation_batch_g_album_sel_count, selectedAlbums.size),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.presentation_batch_g_album_sel_selected),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = stringResource(R.string.presentation_batch_g_album_sel_queue_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = OrpheusSpacing.md)
            )
            Text(
                text = stringResource(R.string.presentation_batch_g_album_sel_limit, maxSelection),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = OrpheusSpacing.md)
            )

            Spacer(modifier = Modifier.height(OrpheusSpacing.md))

            LibrarySheetPrimaryButton(
                text = stringResource(R.string.play_playback),
                icon = Icons.Rounded.PlayArrow,
                onClick = {
                    onPlay()
                    onDismiss()
                }
            )
            Spacer(modifier = Modifier.height(OrpheusSpacing.xs))
            LibrarySheetOption(
                label = stringResource(R.string.cd_play_selected_albums_next),
                icon = rememberVectorPainter(Icons.AutoMirrored.Filled.QueueMusic),
                onClick = {
                    onPlayNext()
                    onDismiss()
                }
            )
            LibrarySheetOption(
                label = stringResource(R.string.cd_add_selected_albums_to_queue),
                icon = rememberVectorPainter(Icons.AutoMirrored.Rounded.QueueMusic),
                onClick = {
                    onAddToQueue()
                    onDismiss()
                }
            )
        }
    }
}

@Composable
private fun StackedAlbumCovers(
    albums: ImmutableList<Album>
) {
    val imageSize = 40.dp
    val step = 16.dp
    val borderColor = MaterialTheme.colorScheme.surfaceContainer

    Box(
        modifier = Modifier
            .width(if (albums.isEmpty()) 0.dp else imageSize + step * (albums.size - 1))
            .height(imageSize)
    ) {
        albums.forEachIndexed { index, album ->
            Box(
                modifier = Modifier
                    .offset { IntOffset((step * index).roundToPx(), 0) }
                    .zIndex((albums.size - index).toFloat())
                    .size(imageSize)
                    .background(borderColor, TerminalCornerShape)
                    .padding(2.dp)
                    .clip(TerminalCornerShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                SmartImage(
                    model = album.albumArtUriString,
                    contentDescription = null,
                    shape = TerminalCornerShape,
                    targetSize = Size(128, 128),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
