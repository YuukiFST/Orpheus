package com.yuukifst.orpheus.presentation.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.media.AudioMetadataReader
import com.yuukifst.orpheus.data.media.CoverArtUpdate
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusButtonShape
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSearchBarShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import dev.shreyaspatil.capturable.capturable
import dev.shreyaspatil.capturable.controller.rememberCaptureController
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

private fun formatReplayGainForInput(gainDb: Float?): String {
    return gainDb?.let { String.format(Locale.US, "%.2f", it) }.orEmpty()
}

@Composable
fun EditSongSheet(
    visible: Boolean,
    song: Song,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    MetadataEditDialog(visible = visible, onDismiss = onDismiss) {
        EditSongContent(
            song = song,
            onDismiss = onDismiss,
            onSave = onSave
        )
    }
}

/** The full-screen dialog both metadata editors open in, sliding up a little as it fades in. */
@Composable
internal fun MetadataEditDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = visible

    if (transitionState.currentState || transitionState.targetState) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            AnimatedVisibility(
                visibleState = transitionState,
                enter = slideInVertically(initialOffsetY = { it / 12 }) + fadeIn(OrpheusMotion.openTween()),
                exit = slideOutVertically(targetOffsetY = { it / 12 }) + fadeOut(OrpheusMotion.closeTween())
            ) {
                content()
            }
        }
    }
}

/**
 * The page of a metadata editor: close, title and Save share the top bar so Save stays
 * reachable while the keyboard is up; the fields scroll below on the 16 dp edge.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MetadataEditScaffold(
    title: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    extraActions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val raised = MaterialTheme.colorScheme.surfaceContainer
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel))
                    }
                },
                actions = {
                    extraActions()
                    OrpheusButton(
                        onClick = onSave,
                        elevation = null,
                        modifier = Modifier.padding(start = OrpheusSpacing.xxs, end = OrpheusSpacing.md)
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = raised,
                    scrolledContainerColor = raised,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        },
        containerColor = raised,
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.statusBars
    ) { innerPadding ->
        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + OrpheusSpacing.xs,
                bottom = navBarBottom + OrpheusSpacing.lg,
                start = OrpheusSpacing.md,
                end = OrpheusSpacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.md),
            content = content
        )
    }
}

/** A labeled field on `surfaceContainerHigh`; the accent outline shows only while it has focus. */
@Composable
internal fun MetadataField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = label,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.Words,
        imeAction = ImeAction.Next
    ),
    singleLine: Boolean = true,
    fieldModifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            modifier = Modifier.padding(start = OrpheusSpacing.xxs),
            text = label,
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            shape = OrpheusSearchBarShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceContainerHigh,
                unfocusedContainerColor = colors.surfaceContainerHigh,
                disabledContainerColor = colors.surfaceContainerHigh,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                cursorColor = colors.primary,
                unfocusedPlaceholderColor = colors.onSurfaceVariant,
                focusedPlaceholderColor = colors.onSurfaceVariant,
            ),
            placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            textStyle = MaterialTheme.typography.bodyLarge,
            modifier = fieldModifier
                .fillMaxWidth()
                .semantics { contentDescription = label },
            singleLine = singleLine,
            keyboardOptions = keyboardOptions
        )
    }
}

/**
 * Cover art beside its controls: change (opens the cropper), and either reset an edit
 * not yet saved or remove the art.
 */
@Composable
internal fun CoverArtEditorRow(
    heading: String,
    changeLabel: String,
    removeLabel: String?,
    canReset: Boolean,
    onPickNewArt: () -> Unit,
    onRemove: () -> Unit,
    onReset: () -> Unit,
    artwork: @Composable BoxScope.() -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(CoverArtEditorSize)
                .clip(TerminalCornerShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
            content = artwork
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = OrpheusSpacing.xs)
            )
            OrpheusTextButton(onClick = onPickNewArt) {
                Text(changeLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            when {
                canReset -> OrpheusTextButton(
                    onClick = onReset,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                ) {
                    Text(stringResource(R.string.action_reset), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                removeLabel != null -> OrpheusTextButton(
                    onClick = onRemove,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(removeLabel, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private val CoverArtEditorSize: Dp = 112.dp

@Composable
internal fun CoverArtPlaceholderIcon() {
    Icon(
        painter = painterResource(id = R.drawable.rounded_music_note_24),
        contentDescription = null,
        modifier = Modifier.size(40.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun EditSongContent(
    song: Song,
    onDismiss: () -> Unit,
    onSave: (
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
) {
    var title by remember { mutableStateOf(song.title) }
    var artist by remember { mutableStateOf(song.displayArtist) }
    var album by remember { mutableStateOf(song.album) }
    var albumArtist by remember { mutableStateOf(song.albumArtist ?: "") }
    var composer by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf(song.genre ?: "") }
    var lyrics by remember { mutableStateOf(song.lyrics ?: "") }
    var trackNumber by remember { mutableStateOf(song.trackNumber.toString()) }
    var discNumber by remember { mutableStateOf(song.discNumber?.toString() ?: "") }
    var replayGainTrackGainDb by remember { mutableStateOf("") }
    var replayGainAlbumGainDb by remember { mutableStateOf("") }
    var coverArtPreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var editedCoverArt by remember { mutableStateOf<CoverArtUpdate?>(null) }
    var isCoverArtDeleted by remember { mutableStateOf(false) }
    var showCoverArtCropper by remember { mutableStateOf(false) }
    var pendingCoverArtUri by remember { mutableStateOf<Uri?>(null) }

    var showInfoDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val pickCoverArtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pendingCoverArtUri = uri
            showCoverArtCropper = true
        }
    }

    LaunchedEffect(song) {
        title = song.title
        artist = song.displayArtist
        album = song.album
        albumArtist = song.albumArtist ?: ""
        composer = ""
        genre = song.genre ?: ""
        lyrics = song.lyrics ?: ""
        trackNumber = song.trackNumber.toString()
        discNumber = song.discNumber?.toString() ?: ""
        replayGainTrackGainDb = ""
        replayGainAlbumGainDb = ""
        coverArtPreview = null
        editedCoverArt = null
        isCoverArtDeleted = false

        if (song.path.isNotBlank()) {
            val embeddedMetadata = withContext(Dispatchers.IO) {
                try {
                    val file = java.io.File(song.path)
                    if (file.exists()) {
                        AudioMetadataReader.read(file, readArtwork = false)
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Failed to read embedded metadata for EditSongSheet")
                    null
                }
            }

            if (lyrics.isBlank()) {
                embeddedMetadata?.lyrics?.takeIf { it.isNotBlank() }?.let { embeddedLyrics ->
                    lyrics = embeddedLyrics
                }
            }

            embeddedMetadata?.composer?.takeIf { it.isNotBlank() }?.let { composer = it }
            replayGainTrackGainDb = formatReplayGainForInput(embeddedMetadata?.replayGainTrackGainDb)
            replayGainAlbumGainDb = formatReplayGainForInput(embeddedMetadata?.replayGainAlbumGainDb)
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
                editedCoverArt = result.update
                isCoverArtDeleted = false
                showCoverArtCropper = false
                pendingCoverArtUri = null
            }
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = OrpheusButtonShape,
            title = { Text(stringResource(R.string.edit_song_info_dialog_title), style = MaterialTheme.typography.titleLarge) },
            text = { Text(stringResource(R.string.edit_song_info_dialog_body), color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                OrpheusTextButton(onClick = { showInfoDialog = false }) {
                    Text(stringResource(R.string.edit_song_got_it), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        )
    }

    val numberNext = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
    val decimalNext = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)

    MetadataEditScaffold(
        title = stringResource(R.string.edit_song_toolbar_title),
        onDismiss = onDismiss,
        onSave = {
            val resolvedTrackNumber = trackNumber.toIntOrNull() ?: song.trackNumber
            val resolvedDiscNumber = discNumber.toIntOrNull()
            onSave(
                title.trim(),
                artist.trim(),
                album.trim(),
                albumArtist.trim(),
                composer.trim(),
                genre.trim(),
                lyrics,
                resolvedTrackNumber,
                resolvedDiscNumber,
                replayGainTrackGainDb.trim(),
                replayGainAlbumGainDb.trim(),
                editedCoverArt
            )
        },
        extraActions = {
            IconButton(onClick = { showInfoDialog = true }) {
                Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.cd_show_metadata_info))
            }
        }
    ) {
        item(key = "cover") {
            CoverArtEditorRow(
                heading = stringResource(R.string.edit_song_cover_art_heading),
                changeLabel = stringResource(R.string.edit_song_change_cover_art),
                removeLabel = song.albumArtUriString?.let { stringResource(R.string.edit_song_delete_cover_art) },
                canReset = coverArtPreview != null || isCoverArtDeleted,
                onPickNewArt = {
                    pickCoverArtLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onRemove = {
                    coverArtPreview = null
                    isCoverArtDeleted = true
                    editedCoverArt = CoverArtUpdate(isDeletion = true)
                },
                onReset = {
                    coverArtPreview = null
                    editedCoverArt = null
                    isCoverArtDeleted = false
                }
            ) {
                val preview = coverArtPreview
                val albumArtUri = song.albumArtUriString
                when {
                    isCoverArtDeleted -> CoverArtPlaceholderIcon()
                    preview != null -> Image(
                        bitmap = preview,
                        contentDescription = stringResource(R.string.cd_cover_art_preview),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    albumArtUri != null -> SmartImage(
                        model = albumArtUri,
                        contentDescription = stringResource(R.string.cd_current_song_cover_art),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        placeholderResId = R.drawable.rounded_music_note_24,
                        errorResId = R.drawable.rounded_broken_image_24
                    )
                    else -> CoverArtPlaceholderIcon()
                }
            }
        }

        item(key = "title") {
            MetadataField(value = title, onValueChange = { title = it }, label = stringResource(R.string.song_field_title))
        }
        item(key = "artist") {
            MetadataField(value = artist, onValueChange = { artist = it }, label = stringResource(R.string.song_field_artist))
        }
        item(key = "album") {
            MetadataField(value = album, onValueChange = { album = it }, label = stringResource(R.string.song_field_album))
        }
        item(key = "albumArtist") {
            MetadataField(value = albumArtist, onValueChange = { albumArtist = it }, label = stringResource(R.string.song_field_album_artist))
        }
        item(key = "genre") {
            MetadataField(value = genre, onValueChange = { genre = it }, label = stringResource(R.string.song_field_genre))
        }
        item(key = "composer") {
            MetadataField(value = composer, onValueChange = { composer = it }, label = stringResource(R.string.song_field_composer))
        }
        item(key = "numbers") {
            Row(horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)) {
                MetadataField(
                    value = trackNumber,
                    onValueChange = { trackNumber = it },
                    label = stringResource(R.string.song_field_track_number),
                    keyboardOptions = numberNext,
                    modifier = Modifier.weight(1f)
                )
                MetadataField(
                    value = discNumber,
                    onValueChange = { discNumber = it },
                    label = stringResource(R.string.song_field_disc_number),
                    keyboardOptions = numberNext,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item(key = "replayGain") {
            Row(horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)) {
                MetadataField(
                    value = replayGainTrackGainDb,
                    onValueChange = { replayGainTrackGainDb = it },
                    label = stringResource(R.string.song_field_replaygain_track_db),
                    placeholder = stringResource(R.string.placeholder_replaygain_track_example),
                    keyboardOptions = decimalNext,
                    modifier = Modifier.weight(1f)
                )
                MetadataField(
                    value = replayGainAlbumGainDb,
                    onValueChange = { replayGainAlbumGainDb = it },
                    label = stringResource(R.string.song_field_replaygain_album_db),
                    placeholder = stringResource(R.string.placeholder_replaygain_album_example),
                    keyboardOptions = decimalNext,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item(key = "lyrics") {
            Row(verticalAlignment = Alignment.Top) {
                MetadataField(
                    value = lyrics,
                    onValueChange = { lyrics = it },
                    label = stringResource(R.string.lyrics),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = false,
                    fieldModifier = Modifier.heightIn(min = 150.dp, max = 320.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    modifier = Modifier.padding(top = 22.dp),
                    onClick = {
                        val encodedTitle = URLEncoder.encode(title, "UTF-8")
                        val encodedArtist = URLEncoder.encode(artist, "UTF-8")
                        val url = "https://lrclib.net/search/$encodedTitle%20$encodedArtist"
                        val intent = Intent(Intent.ACTION_VIEW).setData(Uri.parse(url))
                        context.startActivity(intent)
                    },
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_search_24),
                        contentDescription = stringResource(R.string.cd_search_lyrics_lrclib),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

data class CoverArtCropResult(
    val preview: ImageBitmap,
    val update: CoverArtUpdate,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CoverArtCropperDialog(
    sourceUri: Uri,
    onDismiss: () -> Unit,
    onConfirm: (CoverArtCropResult) -> Unit,
) {
    val context = LocalContext.current
    val dialogScope = rememberCoroutineScope()
    val captureController = rememberCaptureController()
    var loadedBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(0f) }

    LaunchedEffect(sourceUri) {
        isLoading = true
        loadError = null
        val bitmap = withContext(Dispatchers.IO) { decodeBitmapFromUri(context, sourceUri) }
        if (bitmap != null) {
            loadedBitmap = bitmap.asImageBitmap()
        } else {
            loadError = context.getString(R.string.edit_song_unable_to_load_image)
        }
        isLoading = false
        scale = 1f
        offset = Offset.Zero
    }

    LaunchedEffect(containerSize, scale, loadedBitmap) {
        loadedBitmap?.let { bitmap ->
            offset = clampOffset(offset, scale, containerSize, bitmap.width, bitmap.height)
        }
    }

    val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
        val newScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = newScale
        loadedBitmap?.let { bitmap ->
            offset = clampOffset(offset + panChange, newScale, containerSize, bitmap.width, bitmap.height)
        }
    }

    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)

    BasicAlertDialog(
        onDismissRequest = {
            if (!isSaving) onDismiss()
        }
    ) {
        Surface(
            shape = OrpheusButtonShape,
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .padding(OrpheusSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.md)
            ) {
                Text(
                    text = stringResource(R.string.edit_song_crop_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val cropSide = minOf(maxWidth, 320.dp)
                    val density = LocalDensity.current
                    val cropSidePx = remember(cropSide) { with(density) { cropSide.toPx() } }

                    LaunchedEffect(cropSidePx) {
                        containerSize = cropSidePx
                    }

                    Box(
                        modifier = Modifier
                            .size(cropSide)
                            .align(Alignment.Center)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(TerminalCornerShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clipToBounds()
                        ) {
                            when {
                                isLoading -> {
                                    LoadingIndicator(modifier = Modifier.align(Alignment.Center))
                                }

                                loadError != null -> {
                                    Text(
                                        text = loadError!!,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(16.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }

                                 loadedBitmap != null -> {
                                    val bitmap = loadedBitmap!!
                                    val baseScale = maxOf(containerSize / bitmap.width, containerSize / bitmap.height)
                                    val displayWidth = with(LocalDensity.current) { (bitmap.width * baseScale).toDp() }
                                    val displayHeight = with(LocalDensity.current) { (bitmap.height * baseScale).toDp() }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(TerminalCornerShape)
                                            .background(MaterialTheme.colorScheme.surface)
                                            .clipToBounds()
                                            .capturable(controller = captureController)
                                            .transformable(transformableState)
                                    ) {
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .requiredSize(displayWidth, displayHeight)
                                                .graphicsLayer {
                                                    scaleX = scale
                                                    scaleY = scale
                                                    translationX = offset.x
                                                    translationY = offset.y
                                                }
                                        )
                                    }

                                    Canvas(modifier = Modifier.matchParentSize()) {
                                        val step = size.width / 3f
                                        for (index in 1 until 3) {
                                            val lineOffset = step * index
                                            drawLine(
                                                color = gridColor,
                                                start = Offset(lineOffset, 0f),
                                                end = Offset(lineOffset, size.height),
                                                strokeWidth = 2f
                                            )
                                            drawLine(
                                                color = gridColor,
                                                start = Offset(0f, lineOffset),
                                                end = Offset(size.width, lineOffset),
                                                strokeWidth = 2f
                                            )
                                        }
                                        drawRect(color = gridColor, style = Stroke(width = 3f))
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.edit_song_crop_dialog_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs, Alignment.End)
                ) {
                    OrpheusTextButton(
                        enabled = !isSaving,
                        onClick = onDismiss
                    ) {
                        Text(stringResource(R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    val canConfirm = !isLoading && loadError == null && loadedBitmap != null
                    OrpheusButton(
                        enabled = canConfirm && !isSaving,
                        onClick = {
                            if (!canConfirm) return@OrpheusButton
                            dialogScope.launch {
                                isSaving = true
                                val captured = captureController.captureAsync().await()
                                val bytes = withContext(Dispatchers.IO) {
                                    imageBitmapToJpeg(captured)
                                }
                                if (bytes != null) {
                                    onConfirm(
                                        CoverArtCropResult(
                                            preview = captured,
                                            update = CoverArtUpdate(bytes, COVER_ART_MIME_TYPE)
                                        )
                                    )
                                } else {
                                    Timber.w("Failed to convert captured cover art to JPEG")
                                }
                                isSaving = false
                            }
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                stringResource(R.string.edit_song_apply_cover_art),
                                modifier = Modifier.alpha(if (isSaving) 0f else 1f)
                            )
                            if (isSaving) {
                                LoadingIndicator(modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val COVER_ART_MIME_TYPE = "image/jpeg"

private fun clampOffset(
    offset: Offset,
    scale: Float,
    containerSize: Float,
    bitmapWidth: Int,
    bitmapHeight: Int
): Offset {
    if (containerSize <= 0f || bitmapWidth <= 0 || bitmapHeight <= 0) return Offset.Zero

    val baseScale = maxOf(containerSize / bitmapWidth, containerSize / bitmapHeight)
    val totalScale = baseScale * scale

    val scaledWidth = bitmapWidth * totalScale
    val scaledHeight = bitmapHeight * totalScale

    val maxX = maxOf(0f, (scaledWidth - containerSize) / 2f)
    val maxY = maxOf(0f, (scaledHeight - containerSize) / 2f)

    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY)
    )
}

private fun imageBitmapToJpeg(imageBitmap: ImageBitmap): ByteArray? {
    return try {
        val bitmap = imageBitmap.asAndroidBitmap()
        ByteArrayOutputStream().use { outputStream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
            outputStream.toByteArray()
        }
    } catch (error: Exception) {
        Timber.e(error, "Unable to compress image bitmap to JPEG")
        null
    }
}

private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val maxDimension = 2048
            val width = info.size.width
            val height = info.size.height
            val largerSide = maxOf(width, height)
            if (largerSide > maxDimension) {
                val scale = largerSide.toFloat() / maxDimension
                decoder.setTargetSize(
                    (width / scale).roundToInt(),
                    (height / scale).roundToInt()
                )
            }
            decoder.isMutableRequired = false
        }
    } catch (error: Exception) {
        Timber.e(error, "Failed to decode bitmap from $uri")
        null
    }
}
