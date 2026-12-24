package com.yuukifst.orpheus.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.yuukifst.orpheus.data.model.Playlist
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.utils.resolvePlaylistCoverContentColor
import kotlinx.collections.immutable.ImmutableList

@Composable
fun PlaylistCover(
    playlist: Playlist,
    playlistSongs: ImmutableList<Song>,
    size: Dp = 48.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(TerminalCornerShape)
    ) {
        if (playlist.coverImageUri != null) {
            AsyncImage(
                model = playlist.coverImageUri,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (playlist.coverColorArgb != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(playlist.coverColorArgb)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getIconByName(playlist.coverIconName) ?: Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = resolvePlaylistCoverContentColor(
                        playlist.coverColorArgb,
                        MaterialTheme.colorScheme
                    ),
                    modifier = Modifier.size(size / 2)
                )
            }
        } else {
            PlaylistArtCollage(
                songs = playlistSongs,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun getIconByName(name: String?): ImageVector? {
    return when (name) {
        "MusicNote" -> Icons.Rounded.MusicNote
        "Headphones" -> Icons.Rounded.Headphones
        "Album" -> Icons.Rounded.Album
        "Mic" -> Icons.Rounded.MicExternalOn
        "Speaker" -> Icons.Rounded.Speaker
        "Favorite" -> Icons.Rounded.Favorite
        "Piano" -> Icons.Rounded.Piano
        "Queue" -> Icons.AutoMirrored.Rounded.QueueMusic
        else -> Icons.Rounded.MusicNote
    }
}
