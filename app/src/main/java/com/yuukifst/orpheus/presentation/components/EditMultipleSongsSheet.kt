package com.yuukifst.orpheus.presentation.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.media.CoverArtUpdate
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import kotlinx.collections.immutable.ImmutableList

private data class MixedValueField<T>(
    val value: T?,
    val isMixed: Boolean
)

private fun <T> List<T?>.toMixedValueField(): MixedValueField<T> {
    val distinct = this.distinct()
    return when {
        distinct.isEmpty() -> MixedValueField(null, false)
        distinct.size == 1 -> MixedValueField(distinct.first(), false)
        else -> MixedValueField(null, true)
    }
}

@Composable
fun EditMultipleSongsSheet(
    visible: Boolean,
    songs: ImmutableList<Song>,
    onDismiss: () -> Unit,
    onSave: (
        selectedSongs: ImmutableList<Song>,
        title: String?,
        artist: String?,
        album: String?,
        albumArtist: String?,
        composer: String?,
        genre: String?,
        lyrics: String?,
        trackNumber: Int?,
        discNumber: Int?,
        replayGainTrackGainDb: String?,
        replayGainAlbumGainDb: String?,
        coverArtUpdate: CoverArtUpdate?
    ) -> Unit
) {
    MetadataEditDialog(visible = visible, onDismiss = onDismiss) {
        EditMultipleSongsContent(
            songs = songs,
            onDismiss = onDismiss,
            onSave = onSave
        )
    }
}

@Composable
private fun EditMultipleSongsContent(
    songs: ImmutableList<Song>,
    onDismiss: () -> Unit,
    onSave: (
        selectedSongs: ImmutableList<Song>,
        title: String?,
        artist: String?,
        album: String?,
        albumArtist: String?,
        composer: String?,
        genre: String?,
        lyrics: String?,
        trackNumber: Int?,
        discNumber: Int?,
        replayGainTrackGainDb: String?,
        replayGainAlbumGainDb: String?,
        coverArtUpdate: CoverArtUpdate?
    ) -> Unit,
) {
    val artistField = remember(songs) { songs.map { it.displayArtist }.toMixedValueField() }
    val albumField = remember(songs) { songs.map { it.album }.toMixedValueField() }
    val albumArtistField = remember(songs) { songs.map { it.albumArtist }.toMixedValueField() }
    val genreField = remember(songs) { songs.map { it.genre }.toMixedValueField() }

    // Title, lyrics, track and disc number have no batch field; they stay null so every song keeps its own.
    val title: String? = null
    val lyrics: String? = null
    val trackNumber: String? = null
    val discNumber: String? = null
    var artist by remember { mutableStateOf<String?>(null) }
    var album by remember { mutableStateOf<String?>(null) }
    var albumArtist by remember { mutableStateOf<String?>(null) }
    var composer by remember { mutableStateOf<String?>(null) }
    var genre by remember { mutableStateOf<String?>(null) }
    var replayGainTrackGainDb by remember { mutableStateOf<String?>(null) }
    var replayGainAlbumGainDb by remember { mutableStateOf<String?>(null) }
    var coverArtUpdate by remember { mutableStateOf<CoverArtUpdate?>(null) }

    var coverArtPreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var isCoverArtDeleted by remember { mutableStateOf(false) }
    var showCoverArtCropper by remember { mutableStateOf(false) }
    var pendingCoverArtUri by remember { mutableStateOf<Uri?>(null) }

    val pickCoverArtLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingCoverArtUri = uri
            showCoverArtCropper = true
        }
    }

    if (showCoverArtCropper && pendingCoverArtUri != null) {
        CoverArtCropperDialog(
            sourceUri = pendingCoverArtUri!!,
            onDismiss = {
                showCoverArtCropper = false
                pendingCoverArtUri = null
            },
            onConfirm = { result ->
                coverArtPreview = result.preview
                coverArtUpdate = result.update
                isCoverArtDeleted = false
                showCoverArtCropper = false
                pendingCoverArtUri = null
            }
        )
    }

    val mixedValues = stringResource(R.string.batch_edit_mixed_values)
    fun MixedValueField<String>.placeholder(): String = if (isMixed) mixedValues else value.orEmpty()
    val decimalNext = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)

    MetadataEditScaffold(
        title = stringResource(R.string.batch_edit_toolbar_title, songs.size),
        onDismiss = onDismiss,
        onSave = {
            onSave(
                songs,
                title,
                artist,
                album,
                albumArtist,
                composer,
                genre,
                lyrics,
                trackNumber?.toIntOrNull(),
                discNumber?.toIntOrNull(),
                replayGainTrackGainDb,
                replayGainAlbumGainDb,
                coverArtUpdate
            )
        }
    ) {
        item(key = "info") {
            Text(
                text = stringResource(R.string.batch_edit_info_message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = OrpheusSpacing.xxs)
            )
        }

        item(key = "cover") {
            CoverArtEditorRow(
                heading = stringResource(R.string.batch_edit_cover_art_heading),
                changeLabel = stringResource(R.string.batch_edit_set_cover_art),
                removeLabel = stringResource(R.string.batch_edit_remove_all_art),
                canReset = coverArtPreview != null || isCoverArtDeleted,
                onPickNewArt = {
                    pickCoverArtLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onRemove = {
                    coverArtPreview = null
                    isCoverArtDeleted = true
                    coverArtUpdate = CoverArtUpdate(isDeletion = true)
                },
                onReset = {
                    coverArtPreview = null
                    coverArtUpdate = null
                    isCoverArtDeleted = false
                }
            ) {
                val preview = coverArtPreview
                when {
                    isCoverArtDeleted -> CoverArtPlaceholderIcon()
                    preview != null -> Image(
                        bitmap = preview,
                        contentDescription = stringResource(R.string.cd_cover_art_preview),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = stringResource(R.string.batch_edit_multiple_covers),
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "artist") {
            MetadataField(
                value = artist ?: "",
                onValueChange = { artist = it.ifBlank { null } },
                label = stringResource(R.string.song_field_artist),
                placeholder = artistField.placeholder()
            )
        }
        item(key = "album") {
            MetadataField(
                value = album ?: "",
                onValueChange = { album = it.ifBlank { null } },
                label = stringResource(R.string.song_field_album),
                placeholder = albumField.placeholder()
            )
        }
        item(key = "albumArtist") {
            MetadataField(
                value = albumArtist ?: "",
                onValueChange = { albumArtist = it.ifBlank { null } },
                label = stringResource(R.string.song_field_album_artist),
                placeholder = albumArtistField.placeholder()
            )
        }
        item(key = "genre") {
            MetadataField(
                value = genre ?: "",
                onValueChange = { genre = it.ifBlank { null } },
                label = stringResource(R.string.song_field_genre),
                placeholder = genreField.placeholder()
            )
        }
        item(key = "composer") {
            MetadataField(
                value = composer ?: "",
                onValueChange = { composer = it.ifBlank { null } },
                label = stringResource(R.string.song_field_composer),
                placeholder = stringResource(R.string.batch_edit_optional)
            )
        }
        item(key = "replayGain") {
            Row(horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)) {
                MetadataField(
                    value = replayGainTrackGainDb ?: "",
                    onValueChange = { replayGainTrackGainDb = it.ifBlank { null } },
                    label = stringResource(R.string.song_field_replaygain_track_db),
                    placeholder = stringResource(R.string.placeholder_replaygain_track_example),
                    keyboardOptions = decimalNext,
                    modifier = Modifier.weight(1f)
                )
                MetadataField(
                    value = replayGainAlbumGainDb ?: "",
                    onValueChange = { replayGainAlbumGainDb = it.ifBlank { null } },
                    label = stringResource(R.string.song_field_replaygain_album_db),
                    placeholder = stringResource(R.string.placeholder_replaygain_album_example),
                    keyboardOptions = decimalNext,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
