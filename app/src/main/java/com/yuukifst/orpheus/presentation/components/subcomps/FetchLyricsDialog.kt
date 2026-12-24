package com.yuukifst.orpheus.presentation.components.subcomps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.data.repository.LyricsSearchResult
import com.yuukifst.orpheus.presentation.viewmodel.LyricsSearchUiState
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusButtonShape
import com.yuukifst.orpheus.ui.theme.OrpheusSearchBarShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusSwitch
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.utils.ProviderText
import kotlinx.collections.immutable.ImmutableList

@Composable
fun FetchLyricsDialog(
    uiState: LyricsSearchUiState,
    currentSong: Song?,
    onConfirm: (Boolean) -> Unit,
    onPickResult: (LyricsSearchResult) -> Unit,
    onManualSearch: (String, String?) -> Unit,
    onDismiss: () -> Unit,
    onImport: () -> Unit
) {
    if (uiState is LyricsSearchUiState.Success) return

    var forcePickResults by rememberSaveable { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(OrpheusSpacing.lg)
                .fillMaxWidth(),
            shape = OrpheusButtonShape,
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(modifier = Modifier.padding(OrpheusSpacing.lg)) {
                when (uiState) {
                    LyricsSearchUiState.Idle -> {
                        IdleContent(
                            currentSong = currentSong,
                            forcePickResults = forcePickResults,
                            onToggleForcePickResults = { forcePickResults = it },
                            onSearch = { onConfirm(forcePickResults) },
                            onImport = onImport,
                            onCancel = onDismiss
                        )
                    }
                    LyricsSearchUiState.Loading -> {
                        LoadingContent()
                    }
                    is LyricsSearchUiState.PickResult -> {
                        PickResultContent(
                            results = uiState.results,
                            onPickResult = onPickResult,
                            onCancel = onDismiss
                        )
                    }
                    is LyricsSearchUiState.NotFound -> {
                        NotFoundContent(
                            initialTitle = currentSong?.title.orEmpty(),
                            initialArtist = currentSong?.displayArtist,
                            onManualSearch = { title, artist ->
                                onManualSearch(title, artist)
                            },
                            onCancel = onDismiss
                        )
                    }
                    is LyricsSearchUiState.Error -> {
                        ErrorContent(
                            message = uiState.message,
                            onRetry = { onConfirm(forcePickResults) },
                            onDismiss = onDismiss
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogTitle(title: String, detail: String?) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
    if (detail != null) {
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = OrpheusSpacing.xxs)
        )
    }
}

/** The closing actions of a dialog, right-aligned: [secondary] as text, [primary] in the accent. */
@Composable
private fun DialogActions(
    secondaryLabel: String,
    onSecondary: () -> Unit,
    primary: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = OrpheusSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OrpheusTextButton(onClick = onSecondary) {
            Text(secondaryLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        primary()
    }
}

@Composable
private fun SearchButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OrpheusButton(onClick = onClick, modifier = modifier, enabled = enabled, elevation = null) {
        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
        Text(stringResource(R.string.search), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun IdleContent(
    currentSong: Song?,
    forcePickResults: Boolean,
    onToggleForcePickResults: (Boolean) -> Unit,
    onSearch: () -> Unit,
    onImport: () -> Unit,
    onCancel: () -> Unit
) {
    if (currentSong != null) {
        DialogTitle(title = currentSong.title, detail = currentSong.displayArtist)
    } else {
        DialogTitle(title = stringResource(R.string.lyrics_not_found), detail = null)
    }

    Text(
        text = stringResource(R.string.search_lyrics_online_prompt),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = OrpheusSpacing.md)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = OrpheusSpacing.sm)
            .clip(OrpheusButtonShape)
            .clickable(role = Role.Switch) { onToggleForcePickResults(!forcePickResults) }
            .padding(vertical = OrpheusSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.fetch_lyrics_show_options_title),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.fetch_lyrics_show_options_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OrpheusSwitch(
            checked = forcePickResults,
            onCheckedChange = onToggleForcePickResults
        )
    }

    Spacer(modifier = Modifier.height(OrpheusSpacing.lg))
    SearchButton(onClick = onSearch, modifier = Modifier.fillMaxWidth())

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = OrpheusSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OrpheusTextButton(onClick = onImport) {
            Text(stringResource(R.string.import_file), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(modifier = Modifier.weight(1f))
        OrpheusTextButton(onClick = onCancel) {
            Text(stringResource(R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LoadingContent() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            strokeWidth = 2.dp
        )
        Text(
            text = stringResource(R.string.searching_lyrics),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ColumnScope.PickResultContent(
    results: ImmutableList<LyricsSearchResult>,
    onPickResult: (LyricsSearchResult) -> Unit,
    onCancel: () -> Unit
) {
    DialogTitle(title = stringResource(R.string.found_n_matches_format).format(results.size), detail = null)

    LazyColumn(
        modifier = Modifier
            .padding(top = OrpheusSpacing.sm)
            .heightIn(max = 350.dp)
    ) {
        items(results, key = { it.record.id }) { result ->
            ResultItemRow(result = result, onClick = { onPickResult(result) })
        }

        item(key = "provider") {
            ProviderText(
                providerText = stringResource(R.string.lyrics_provided_by),
                uri = stringResource(R.string.lrclib_uri),
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth().padding(top = OrpheusSpacing.md)
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = OrpheusSpacing.md),
        horizontalArrangement = Arrangement.End
    ) {
        OrpheusTextButton(onClick = onCancel) {
            Text(stringResource(R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ResultItemRow(
    result: LyricsSearchResult,
    onClick: () -> Unit
) {
    val hasSyncedLyrics = !result.record.syncedLyrics.isNullOrEmpty()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(OrpheusButtonShape)
            .clickable(onClick = onClick)
            .padding(vertical = OrpheusSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = result.record.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(
                    R.string.presentation_batch_g_list_song_artist_album,
                    result.record.artistName,
                    result.record.albumName
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (hasSyncedLyrics) {
            Text(
                text = stringResource(R.string.lyrics_synced_badge),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun NotFoundContent(
    initialTitle: String,
    initialArtist: String?,
    onManualSearch: (String, String?) -> Unit,
    onCancel: () -> Unit
) {
    val normalizedArtist = rememberSaveable(initialArtist) {
        initialArtist
            ?.takeIf { it.isNotBlank() }
            ?.takeUnless { it.equals("<unknown>", ignoreCase = true) }
            .orEmpty()
    }

    var title by rememberSaveable { mutableStateOf(initialTitle) }
    var artist by rememberSaveable { mutableStateOf(normalizedArtist) }

    DialogTitle(
        title = stringResource(R.string.lyrics_not_found),
        detail = stringResource(R.string.lyrics_custom_search_hint)
    )

    Spacer(Modifier.height(OrpheusSpacing.md))

    LyricsSearchField(
        value = title,
        onValueChange = { title = it },
        label = stringResource(R.string.song_field_title)
    )

    Spacer(Modifier.height(OrpheusSpacing.xs))

    LyricsSearchField(
        value = artist,
        onValueChange = { artist = it },
        label = stringResource(R.string.song_field_artist_optional)
    )

    DialogActions(
        secondaryLabel = stringResource(R.string.cancel),
        onSecondary = onCancel
    ) {
        SearchButton(
            onClick = { onManualSearch(title, artist.takeIf { it.isNotBlank() }) },
            enabled = title.isNotBlank()
        )
    }
}

@Composable
private fun LyricsSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = OrpheusSearchBarShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        )
    )
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    DialogTitle(
        title = stringResource(R.string.ui_polish_4_lyrics_fetch_failed_title),
        detail = message.ifBlank { stringResource(R.string.failed_to_fetch_lyrics_from_remote) }
    )

    DialogActions(
        secondaryLabel = stringResource(R.string.ui_polish_4_close),
        onSecondary = onDismiss
    ) {
        OrpheusButton(onClick = onRetry, elevation = null) {
            Text(stringResource(R.string.ui_polish_4_try_again), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
