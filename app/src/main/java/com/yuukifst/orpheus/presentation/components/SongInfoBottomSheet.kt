package com.yuukifst.orpheus.presentation.components

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.media.CoverArtUpdate
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.presentation.viewmodel.SongInfoBottomSheetViewModel
import com.yuukifst.orpheus.presentation.viewmodel.SongInfoBottomSheetViewModel.ToneTarget
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusButtonShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import com.yuukifst.orpheus.utils.AudioMetaUtils
import com.yuukifst.orpheus.utils.formatDuration
import com.yuukifst.orpheus.utils.isYouTubeMediaId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("UNUSED_PARAMETER")
fun SongInfoBottomSheet(
    song: Song,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onPlaySong: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddNextToQueue: () -> Unit,
    onAddToPlayList: () -> Unit,
    onDeleteFromDevice: (activity: Activity, song: Song, onResult: (Boolean) -> Unit) -> Unit,
    onNavigateToAlbum: () -> Unit,
    onNavigateToArtist: () -> Unit,
    onNavigateToArtistById: (Long) -> Unit = { onNavigateToArtist() },
    onNavigateToGenre: () -> Unit,
    onEditSong: (
        title: String,
        artist: String,
        album: String,
        albumArtist: String,
        composer: String,
        genre: String,
        lyrics: String,
        trackNumber: Int,
        discNumber: Int?,
        replayGainTrackGainDb: String,
        replayGainAlbumGainDb: String,
        coverArtUpdate: CoverArtUpdate?
    ) -> Unit,
    removeFromListTrigger: () -> Unit,
    showRemoveFromPlaylist: Boolean = false,
    songInfoViewModel: SongInfoBottomSheetViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val isYouTube = song.id.isYouTubeMediaId()
    var showEditSheet by remember { mutableStateOf(false) }
    var showArtistPicker by remember { mutableStateOf(false) }
    var showTonePickerDialog by remember { mutableStateOf(false) }
    var toneConfirmationTarget by remember { mutableStateOf<ToneTarget?>(null) }
    var pendingTonePermissionSong by remember { mutableStateOf<Song?>(null) }
    var pendingTonePermissionTarget by remember { mutableStateOf<ToneTarget?>(null) }
    val audioMeta by songInfoViewModel.audioMeta.collectAsStateWithLifecycle()
    val resolvedArtists by songInfoViewModel.resolvedArtists.collectAsStateWithLifecycle()
    val ringtonePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val pendingSong = pendingTonePermissionSong
        val pendingTarget = pendingTonePermissionTarget
        pendingTonePermissionSong = null
        pendingTonePermissionTarget = null
        if (pendingSong == null || pendingTarget == null) {
            return@rememberLauncherForActivityResult
        }
        if (songInfoViewModel.hasSystemWritePermission()) {
            if (isYouTube) showYouTubeTonePreparingToast(context)
            songInfoViewModel.setSongAsTone(pendingSong, pendingTarget) { result ->
                val message = when (result) {
                    is SongInfoBottomSheetViewModel.ToneActionResult.Success -> result.message
                    is SongInfoBottomSheetViewModel.ToneActionResult.Error -> result.message
                    is SongInfoBottomSheetViewModel.ToneActionResult.NeedsSystemWritePermission -> result.message
                }
                OrpheusToast.show(context, message, long = true)
            }
        } else {
            OrpheusToast.show(context, context.getString(R.string.song_info_ringtone_permission_missing), long = true)
        }
    }

    fun requestToneSystemWritePermission(songToSet: Song, target: ToneTarget, message: String) {
        pendingTonePermissionSong = songToSet
        pendingTonePermissionTarget = target
        OrpheusToast.show(context, message, long = true)
        try {
            ringtonePermissionLauncher.launch(songInfoViewModel.createSystemWriteSettingsIntent())
        } catch (_: ActivityNotFoundException) {
            try {
                ringtonePermissionLauncher.launch(Intent(Settings.ACTION_SETTINGS))
            } catch (e: Exception) {
                pendingTonePermissionSong = null
                pendingTonePermissionTarget = null
                OrpheusToast.show(context, context.getString(
                        R.string.song_info_ringtone_failed,
                        e.localizedMessage ?: ""
                    ), long = true)
            }
        }
    }

    fun handleToneResult(
        songToSet: Song,
        target: ToneTarget,
        result: SongInfoBottomSheetViewModel.ToneActionResult
    ) {
        when (result) {
            is SongInfoBottomSheetViewModel.ToneActionResult.Success -> {
                OrpheusToast.show(context, result.message, long = true)
            }
            is SongInfoBottomSheetViewModel.ToneActionResult.Error -> {
                OrpheusToast.show(context, result.message, long = true)
            }
            is SongInfoBottomSheetViewModel.ToneActionResult.NeedsSystemWritePermission -> {
                requestToneSystemWritePermission(songToSet, target, result.message)
            }
        }
    }

    fun setCurrentSongAsTone(target: ToneTarget) {
        if (isYouTube && songInfoViewModel.hasSystemWritePermission()) {
            showYouTubeTonePreparingToast(context)
        }
        songInfoViewModel.setSongAsTone(song, target) { result ->
            handleToneResult(song, target, result)
        }
    }

    val sheetState = rememberModalSheetState(
        confirmValueChange = { true }
    )

    val audioMetaLabel = remember(audioMeta) {
        val meta = audioMeta ?: return@remember null
        val formatLabel = AudioMetaUtils.mimeTypeToFormat(meta.mimeType)
            .takeIf { it != "-" }
            ?.uppercase(java.util.Locale.getDefault())
        val parts = buildList {
            meta.sampleRate?.takeIf { it > 0 }
                ?.let { add(String.format(java.util.Locale.US, "%.1f kHz", it / 1000.0)) }
            meta.bitrate?.takeIf { it > 0 }
                ?.let { add("${it / 1000} kbps") }
            formatLabel?.let { add(it) }
        }
        parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
    }
    val songLocationInfo = remember(song.path, song.contentUriString) {
        songInfoViewModel.getSongLocationInfo(song)
    }
    val isEditable = remember(song) { songInfoViewModel.isSongEditable(song) }

    LaunchedEffect(song.id) {
        songInfoViewModel.loadAudioMeta(song)
        songInfoViewModel.loadArtistsForSong(song)
    }

    fun shareSong() {
        try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/*"
                putExtra(Intent.EXTRA_STREAM, song.contentUriString.toUri())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(shareIntent, context.getString(R.string.song_info_share_chooser_title))
            )
        } catch (e: Exception) {
            OrpheusToast.show(context, context.getString(R.string.error_share_song_format, e.localizedMessage ?: ""), long = true)
        }
    }

    fun removeOrDelete() {
        if (isYouTube) {
            removeFromListTrigger()
            onDismiss()
        } else {
            (context as? Activity)?.let { activity ->
                onDeleteFromDevice(activity, song) { result ->
                    if (result) {
                        removeFromListTrigger()
                        onDismiss()
                    }
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!showEditSheet) {
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = OrpheusSpacing.md),
        ) {
            item(key = "header", contentType = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.xxs),
                    horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmartImage(
                        model = song.albumArtUriString,
                        contentDescription = stringResource(R.string.widget_album_art),
                        shape = TerminalCornerShape,
                        modifier = Modifier.size(64.dp),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = song.displayArtist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isEditable) {
                        IconButton(onClick = { showEditSheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_edit_song_metadata),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item(key = "play", contentType = "play") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OrpheusSpacing.md)
                        .padding(top = OrpheusSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrpheusButton(
                        onClick = onPlaySong,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        elevation = null
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(OrpheusSpacing.xs))
                        Text(stringResource(R.string.play_playback))
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(
                                if (isFavorite) R.string.cd_remove_from_favorites else R.string.cd_add_to_favorites
                            ),
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "actions", contentType = "actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OrpheusSpacing.xs, vertical = OrpheusSpacing.xs)
                ) {
                    QuickAction(
                        icon = rememberVectorPainter(Icons.AutoMirrored.Rounded.QueueMusic),
                        label = stringResource(R.string.action_add_to_queue),
                        onClick = onAddToQueue
                    )
                    QuickAction(
                        icon = rememberVectorPainter(Icons.AutoMirrored.Filled.QueueMusic),
                        label = stringResource(R.string.action_queue_next),
                        onClick = onAddNextToQueue
                    )
                    QuickAction(
                        icon = rememberVectorPainter(Icons.AutoMirrored.Rounded.PlaylistAdd),
                        label = stringResource(R.string.shortcut_playlist_short),
                        onClick = onAddToPlayList
                    )
                    QuickAction(
                        icon = rememberVectorPainter(Icons.Rounded.Share),
                        label = stringResource(R.string.action_share),
                        onClick = ::shareSong
                    )
                    QuickAction(
                        icon = painterResource(R.drawable.rounded_notifications_active_24),
                        label = stringResource(R.string.song_info_choose_tone),
                        onClick = { showTonePickerDialog = true }
                    )
                }
            }

            item(key = "details", contentType = "details") {
                Column(modifier = Modifier.padding(top = OrpheusSpacing.xs)) {
                    SongInfoDetailRow(
                        headline = stringResource(R.string.song_info_label_duration),
                        supporting = formatDuration(song.duration),
                        icon = Icons.Rounded.Schedule,
                    )
                    if (!song.genre.isNullOrEmpty()) {
                        SongInfoDetailRow(
                            headline = stringResource(R.string.song_field_genre),
                            supporting = song.genre,
                            icon = Icons.Rounded.MusicNote,
                            onClick = onNavigateToGenre,
                        )
                    }
                    SongInfoDetailRow(
                        headline = stringResource(R.string.song_field_album),
                        supporting = song.album,
                        icon = Icons.Rounded.Album,
                        onClick = onNavigateToAlbum,
                    )
                    SongInfoDetailRow(
                        headline = stringResource(R.string.song_field_artist),
                        supporting = song.displayArtist,
                        icon = Icons.Rounded.Person,
                        onClick = {
                            if (song.artists.size > 1) {
                                showArtistPicker = true
                            } else {
                                onNavigateToArtist()
                            }
                        },
                    )
                    if (!audioMetaLabel.isNullOrEmpty()) {
                        SongInfoDetailRow(
                            headline = stringResource(R.string.song_info_label_song_metadata),
                            supporting = audioMetaLabel,
                            icon = Icons.Rounded.Info,
                        )
                    }
                    SongInfoDetailRow(
                        headline = songLocationInfo.label,
                        supporting = songLocationInfo.value,
                        icon = if (songLocationInfo.isCloud) Icons.Rounded.Cloud else Icons.Rounded.AudioFile,
                    )
                }
            }

            if (!isYouTube || showRemoveFromPlaylist) {
                item(key = "remove", contentType = "remove") {
                    val removeLabel = stringResource(
                        if (isYouTube) R.string.presentation_batch_e_cd_remove_from_playlist else R.string.delete_action
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable(role = Role.Button, onClick = ::removeOrDelete)
                            .padding(horizontal = OrpheusSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isYouTube) Icons.Default.RemoveCircleOutline else Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = removeLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    EditSongSheet(
        visible = showEditSheet,
        song = song,
        onDismiss = { showEditSheet = false },
        onSave = { title, artist, album, albumArtist, composer, genre, lyrics, trackNumber, discNumber, replayGainTrackGainDb, replayGainAlbumGainDb, coverArt ->
            onEditSong(
                title,
                artist,
                album,
                albumArtist,
                composer,
                genre,
                lyrics,
                trackNumber,
                discNumber,
                replayGainTrackGainDb,
                replayGainAlbumGainDb,
                coverArt
            )
            showEditSheet = false
        },
    )

    val artistPickerSheetState = rememberModalSheetState()
    if (showArtistPicker && resolvedArtists.isNotEmpty()) {
        com.yuukifst.orpheus.presentation.components.player.PlayerArtistPickerBottomSheet(
            song = song,
            artists = resolvedArtists,
            sheetState = artistPickerSheetState,
            onDismiss = { showArtistPicker = false },
            onArtistClick = { artist ->
                showArtistPicker = false
                onNavigateToArtistById(artist.id)
            }
        )
    }

    if (showTonePickerDialog) {
        ToneTargetPickerDialog(
            onDismiss = { showTonePickerDialog = false },
            onTargetSelected = { target ->
                showTonePickerDialog = false
                toneConfirmationTarget = target
            }
        )
    }

    toneConfirmationTarget?.let { target ->
        ToneConfirmationDialog(
            song = song,
            target = target,
            onDismiss = { toneConfirmationTarget = null },
            onConfirm = {
                toneConfirmationTarget = null
                setCurrentSongAsTone(target)
            }
        )
    }
}

/** One of the even row of quick actions: an icon over its label, no box. */
@Composable
private fun RowScope.QuickAction(
    icon: Painter,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 64.dp)
            .clip(OrpheusButtonShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = OrpheusSpacing.xs, horizontal = OrpheusSpacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xxs, Alignment.CenterVertically)
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ToneTargetPickerDialog(
    onDismiss: () -> Unit,
    onTargetSelected: (ToneTarget) -> Unit,
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = OrpheusButtonShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(modifier = Modifier.padding(vertical = OrpheusSpacing.lg)) {
                Text(
                    text = stringResource(R.string.song_info_tone_picker_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = OrpheusSpacing.lg)
                )
                Spacer(Modifier.height(OrpheusSpacing.xs))
                Text(
                    text = stringResource(R.string.song_info_tone_picker_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = OrpheusSpacing.lg)
                )
                Spacer(Modifier.height(OrpheusSpacing.sm))
                ToneTarget.values().forEach { target ->
                    ToneTargetOption(
                        target = target,
                        onClick = { onTargetSelected(target) },
                    )
                }
                Spacer(Modifier.height(OrpheusSpacing.xs))
                OrpheusTextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(end = OrpheusSpacing.md)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    }
}

@Composable
private fun ToneTargetOption(
    target: ToneTarget,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = OrpheusSpacing.lg, vertical = OrpheusSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = target.iconPainter(),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(target.titleResId),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(target.subtitleResId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ToneConfirmationDialog(
    song: Song,
    target: ToneTarget,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = OrpheusButtonShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier.padding(OrpheusSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.song_info_tone_confirm_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(
                        R.string.song_info_tone_confirm_body,
                        song.title,
                        stringResource(target.confirmLabelResId),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = OrpheusSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OrpheusTextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }
                    OrpheusButton(onClick = onConfirm, elevation = null) {
                        Text(stringResource(R.string.song_info_tone_confirm_action))
                    }
                }
            }
        }
    }
}

@Composable
private fun ToneTarget.iconPainter(): Painter = when (this) {
    ToneTarget.Ringtone -> rememberVectorPainter(Icons.Rounded.MusicNote)
    ToneTarget.Notification -> painterResource(R.drawable.rounded_notifications_active_24)
    ToneTarget.Alarm -> painterResource(R.drawable.rounded_alarm_24)
}

private fun showYouTubeTonePreparingToast(context: Context) {
    OrpheusToast.show(context, context.getString(R.string.song_info_ringtone_downloading))
}

private val ToneTarget.titleResId: Int
    get() = when (this) {
        ToneTarget.Ringtone -> R.string.song_info_tone_ringtone_title
        ToneTarget.Notification -> R.string.song_info_tone_notification_title
        ToneTarget.Alarm -> R.string.song_info_tone_alarm_title
    }

private val ToneTarget.subtitleResId: Int
    get() = when (this) {
        ToneTarget.Ringtone -> R.string.song_info_tone_ringtone_subtitle
        ToneTarget.Notification -> R.string.song_info_tone_notification_subtitle
        ToneTarget.Alarm -> R.string.song_info_tone_alarm_subtitle
    }

private val ToneTarget.confirmLabelResId: Int
    get() = when (this) {
        ToneTarget.Ringtone -> R.string.song_info_tone_ringtone_label
        ToneTarget.Notification -> R.string.song_info_tone_notification_label
        ToneTarget.Alarm -> R.string.song_info_tone_alarm_label
    }

/** A plain detail row: icon, quiet label over the value; tappable when it leads somewhere. */
@Composable
private fun SongInfoDetailRow(
    headline: String,
    supporting: String,
    icon: ImageVector,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .let { base ->
                if (onClick != null) {
                    base.clickable(onClickLabel = headline, role = Role.Button, onClick = onClick)
                } else {
                    base
                }
            }
            .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = headline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (onClick == null) {
                SelectionContainer {
                    Text(supporting, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                }
            } else {
                Text(supporting, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
