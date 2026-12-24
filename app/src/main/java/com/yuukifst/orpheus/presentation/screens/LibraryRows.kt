package com.yuukifst.orpheus.presentation.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Album
import com.yuukifst.orpheus.data.model.Artist
import com.yuukifst.orpheus.data.model.MusicFolder
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.presentation.components.PlaylistArtCollage
import com.yuukifst.orpheus.presentation.components.ShimmerBox
import com.yuukifst.orpheus.presentation.components.SmartImage
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import com.yuukifst.orpheus.utils.formatSongCount
import kotlinx.collections.immutable.toImmutableList

private val MediaRowHeight = 64.dp
private val MediaArtSize = 48.dp

/** A library row on the page: 48 dp artwork, a title and one quiet line, no card around it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibraryMediaRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    isSelected: Boolean = false,
    leading: @Composable () -> Unit,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val selectedTint = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MediaRowHeight)
            .then(if (isSelected) Modifier.background(selectedTint) else Modifier)
            .semantics(mergeDescendants = true) { selected = isSelected }
            .combinedClickable(role = Role.Button, onClick = onClick, onLongClick = onLongClick)
            .padding(
                start = OrpheusSpacing.md,
                end = if (trailing != null) OrpheusSpacing.xxs else OrpheusSpacing.md,
                top = OrpheusSpacing.xs,
                bottom = OrpheusSpacing.xs
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke(this)
    }
}

@Composable
internal fun LibraryMediaRowSkeleton(artShape: Shape = TerminalCornerShape) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MediaRowHeight)
            .padding(horizontal = OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShimmerBox(
            modifier = Modifier
                .size(MediaArtSize)
                .clip(artShape)
        )
        Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(14.dp)
                    .clip(TerminalCornerShape)
            )
            Spacer(modifier = Modifier.height(6.dp))
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.3f)
                    .height(11.dp)
                    .clip(TerminalCornerShape)
            )
        }
    }
}

/** The accent mark a selected cover wears: its place in the selection, or a check. */
@Composable
internal fun SelectionBadge(selectionIndex: Int?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(TerminalCornerShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        if (selectionIndex != null && selectionIndex > 0) {
            Text(
                text = selectionIndex.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = stringResource(R.string.presentation_batch_g_cd_selected),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun AlbumCover(album: Album, modifier: Modifier) {
    SmartImage(
        model = album.albumArtUriString,
        contentDescription = stringResource(R.string.cd_album_art_for_title, album.title),
        contentScale = ContentScale.Crop,
        targetSize = Size(256, 256),
        shape = TerminalCornerShape,
        modifier = modifier
    )
}

/** An album in the grid: the cover is the tile, its name and artist sit under it on the page. */
@OptIn(ExperimentalFoundationApi::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun AlbumGridItemRedesigned(
    album: Album,
    onClick: () -> Unit,
    isLoading: Boolean = false,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    selectionIndex: Int? = null,
    onLongPress: () -> Unit = {},
    onSelectionToggle: () -> Unit = {}
) {
    if (isLoading) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(TerminalCornerShape)
            )
            Spacer(modifier = Modifier.height(OrpheusSpacing.xs))
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(14.dp)
                    .clip(TerminalCornerShape)
            )
            Spacer(modifier = Modifier.height(6.dp))
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(11.dp)
                    .clip(TerminalCornerShape)
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(TerminalCornerShape)
            .semantics(mergeDescendants = true) { selected = isSelected }
            .combinedClickable(
                role = Role.Button,
                onClick = { if (isSelectionMode) onSelectionToggle() else onClick() },
                onLongClick = onLongPress
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(TerminalCornerShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            AlbumCover(album = album, modifier = Modifier.fillMaxSize())
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                )
                SelectionBadge(
                    selectionIndex = selectionIndex,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(OrpheusSpacing.xs)
                )
            }
        }
        Spacer(modifier = Modifier.height(OrpheusSpacing.xs))
        Text(
            text = album.title,
            style = MaterialTheme.typography.titleSmall,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = album.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun AlbumListItem(
    album: Album,
    onClick: () -> Unit,
    isLoading: Boolean = false,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    selectionIndex: Int? = null,
    onLongPress: () -> Unit = {},
    onSelectionToggle: () -> Unit = {}
) {
    if (isLoading) {
        LibraryMediaRowSkeleton()
        return
    }
    LibraryMediaRow(
        title = album.title,
        subtitle = listOf(album.artist, formatSongCount(album.songCount))
            .filter { it.isNotBlank() }
            .joinToString(", "),
        isSelected = isSelected,
        onClick = { if (isSelectionMode) onSelectionToggle() else onClick() },
        onLongClick = onLongPress,
        leading = {
            Box(
                modifier = Modifier
                    .size(MediaArtSize)
                    .clip(TerminalCornerShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                AlbumCover(album = album, modifier = Modifier.fillMaxSize())
                if (isSelected) {
                    SelectionBadge(selectionIndex = selectionIndex, modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    )
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun ArtistListItem(artist: Artist, onClick: () -> Unit, isLoading: Boolean = false) {
    if (isLoading) {
        LibraryMediaRowSkeleton(artShape = CircleShape)
        return
    }
    LibraryMediaRow(
        title = artist.name,
        subtitle = formatSongCount(artist.songCount),
        onClick = onClick,
        leading = {
            Box(
                modifier = Modifier
                    .size(MediaArtSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (!artist.effectiveImageUrl.isNullOrEmpty()) {
                    val context = LocalContext.current
                    val request = remember(artist.effectiveImageUrl) {
                        ImageRequest.Builder(context)
                            .data(artist.effectiveImageUrl)
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.rounded_artist_24),
                        contentDescription = stringResource(R.string.presentation_batch_d_cd_artist),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    )
}

@Composable
fun FolderListItem(folder: MusicFolder, onClick: () -> Unit) {
    LibraryMediaRow(
        title = folder.name,
        subtitle = formatSongCount(folder.totalSongCount),
        onClick = onClick,
        leading = {
            Box(
                modifier = Modifier
                    .size(MediaArtSize)
                    .clip(TerminalCornerShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_folder),
                    contentDescription = stringResource(R.string.presentation_batch_d_cd_folder),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    )
}

@Composable
fun FolderPlaylistItem(folder: MusicFolder, onClick: () -> Unit) {
    val previewSongs = remember(folder) { folder.collectAllSongs().take(4).toImmutableList() }
    LibraryMediaRow(
        title = folder.name,
        subtitle = formatSongCount(folder.totalSongCount),
        onClick = onClick,
        leading = {
            PlaylistArtCollage(
                songs = previewSongs,
                modifier = Modifier.size(MediaArtSize)
            )
        }
    )
}

private fun MusicFolder.collectAllSongs(): List<Song> {
    return songs + subFolders.flatMap { it.collectAllSongs() }
}
