package com.yuukifst.orpheus.presentation.components.player
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.size.Size
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Artist
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.presentation.components.SmartImage
import kotlinx.collections.immutable.ImmutableList

private data class PlayerArtistShortcutItem(
    val artist: Artist,
    val isPrimary: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerArtistPickerBottomSheet(
    song: Song,
    artists: ImmutableList<Artist>,
    sheetState: SheetState,
    onDismiss: () -> Unit,
    onArtistClick: (Artist) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val shortcutItems = remember(song.id, song.artistId, song.artists, artists) {
        val primaryArtist = song.primaryArtist
        val computedItems = artists.mapIndexed { index, artist ->
            val isPrimary = when {
                primaryArtist.id != 0L && primaryArtist.id != -1L -> artist.id == primaryArtist.id
                primaryArtist.name.isNotBlank() -> artist.name.equals(primaryArtist.name, ignoreCase = true)
                else -> index == 0
            }
            PlayerArtistShortcutItem(
                artist = artist,
                isPrimary = isPrimary
            )
        }

        val hasPrimary = computedItems.any { it.isPrimary }
        val normalizedItems = if (hasPrimary || computedItems.isEmpty()) {
            computedItems
        } else {
            computedItems.mapIndexed { index, item ->
                item.copy(isPrimary = index == 0)
            }
        }
        normalizedItems.sortedByDescending { it.isPrimary }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        },
        containerColor = colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.artist_picker_title),
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
            )
            shortcutItems.forEach { item ->
                PlayerArtistShortcutRow(
                    artist = item.artist,
                    isPrimary = item.isPrimary,
                    onClick = { onArtistClick(item.artist) }
                )
            }
        }
    }
}

@Composable
private fun PlayerArtistShortcutRow(
    artist: Artist,
    isPrimary: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SmartImage(
            model = artist.effectiveImageUrl,
            contentDescription = artist.name,
            modifier = Modifier.size(48.dp),
            placeholderResId = R.drawable.rounded_artist_24,
            errorResId = R.drawable.rounded_artist_24,
            shape = TerminalCornerShape,
            contentScale = ContentScale.Crop,
            targetSize = Size(144, 144),
            placeHolderBackgroundColor = colorScheme.surfaceContainerHighest
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = artist.name,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(
                    if (isPrimary) R.string.artist_picker_primary_label else R.string.artist_picker_shortcut_label
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant
        )
    }
}
