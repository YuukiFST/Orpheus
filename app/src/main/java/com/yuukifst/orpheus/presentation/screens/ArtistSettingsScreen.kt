package com.yuukifst.orpheus.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.presentation.components.CollapsibleCommonTopBar
import com.yuukifst.orpheus.presentation.components.MiniPlayerHeight
import com.yuukifst.orpheus.presentation.components.rememberCollapsingHeaderState
import com.yuukifst.orpheus.presentation.navigation.navigateSafely
import com.yuukifst.orpheus.presentation.viewmodel.ArtistSettingsViewModel
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing

@Composable
fun ArtistSettingsScreen(
    navController: NavController,
    viewModel: ArtistSettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lazyListState = rememberLazyListState()

    val header = rememberCollapsingHeaderState(lazyListState, maxHeight = 180.dp)
    val collapseFraction by header::collapseFraction

    Box(
        modifier = Modifier
            .nestedScroll(header.nestedScrollConnection)
            .fillMaxSize()
    ) {
        val currentTopBarHeightDp = header.height

        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = currentTopBarHeightDp,
                start = OrpheusSpacing.md,
                end = OrpheusSpacing.md,
                bottom = MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + OrpheusSpacing.md
            )
        ) {
            item(key = "rescan") {
                AnimatedVisibility(
                    visible = uiState.rescanRequired,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    RescanRequiredNotice(
                        isResyncing = uiState.isResyncing,
                        onRescanClick = { viewModel.rescanLibrary() }
                    )
                }
            }

            item(key = "multi_parsing") {
                Column {
                    SettingsGroupHeading(stringResource(R.string.presentation_batch_g_artist_section_multi_parsing))
                    SettingsItem(
                        title = stringResource(R.string.presentation_batch_g_artist_item_char_delimiters),
                        subtitle = stringResource(
                            R.string.presentation_batch_g_artist_item_char_delimiters_current,
                            uiState.artistDelimiters.joinToString(", ")
                        ),
                        leadingIcon = { RowIcon() },
                        trailingIcon = { OpenChevron() },
                        onClick = { navController.navigateSafely("delimiter_config") }
                    )
                    SettingsItem(
                        title = stringResource(R.string.presentation_batch_g_artist_item_word_delimiters),
                        subtitle = if (uiState.wordDelimiters.isEmpty()) {
                            stringResource(R.string.presentation_batch_g_artist_word_none)
                        } else {
                            val preview = uiState.wordDelimiters.take(5).joinToString(", ") +
                                if (uiState.wordDelimiters.size > 5) "…" else ""
                            stringResource(R.string.presentation_batch_g_artist_word_current_prefix, preview)
                        },
                        leadingIcon = { RowIcon() },
                        trailingIcon = { OpenChevron() },
                        onClick = { navController.navigateSafely("word_delimiter_config") }
                    )
                    SwitchSettingItem(
                        title = stringResource(R.string.presentation_batch_g_artist_extract_from_title),
                        subtitle = stringResource(R.string.presentation_batch_g_artist_extract_from_title_sub),
                        checked = uiState.extractArtistsFromTitle,
                        onCheckedChange = { viewModel.setExtractArtistsFromTitle(it) },
                        leadingIcon = {
                            Icon(Icons.Rounded.LibraryMusic, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    )
                }
            }

            item(key = "library_org") {
                Column {
                    SettingsGroupHeading(stringResource(R.string.presentation_batch_g_artist_section_library_org))
                    SwitchSettingItem(
                        title = stringResource(R.string.presentation_batch_g_artist_group_by_album_artist),
                        subtitle = stringResource(R.string.presentation_batch_g_artist_group_by_album_artist_sub),
                        checked = uiState.groupByAlbumArtist,
                        onCheckedChange = { viewModel.setGroupByAlbumArtist(it) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Album, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    )
                }
            }

            item(key = "info") {
                Column {
                    SettingsGroupHeading(stringResource(R.string.presentation_batch_g_artist_info_title))
                    Text(
                        text = stringResource(R.string.presentation_batch_g_artist_info_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "examples") {
                val examples = listOf(
                    R.string.presentation_batch_g_artist_ex_1_in to R.string.presentation_batch_g_artist_ex_1_out,
                    R.string.presentation_batch_g_artist_ex_2_in to R.string.presentation_batch_g_artist_ex_2_out,
                    R.string.presentation_batch_g_artist_ex_3_in to R.string.presentation_batch_g_artist_ex_3_out,
                    R.string.presentation_batch_g_artist_ex_4_in to R.string.presentation_batch_g_artist_ex_4_out,
                    R.string.presentation_batch_g_artist_ex_5_in to R.string.presentation_batch_g_artist_ex_5_out,
                )
                Column(verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)) {
                    SettingsGroupHeading(stringResource(R.string.presentation_batch_g_artist_examples_title))
                    examples.forEach { (input, output) ->
                        Text(
                            text = stringResource(input) +
                                stringResource(R.string.presentation_batch_g_artist_example_arrow) +
                                stringResource(output),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        CollapsibleCommonTopBar(
            title = stringResource(R.string.setcat_artists_title),
            collapseFraction = collapseFraction,
            headerHeight = currentTopBarHeightDp,
            onBackClick = { navController.popBackStack() },
            expandedTitleStartPadding = 20.dp
        )
    }
}

@Composable
private fun RowIcon() {
    Icon(Icons.Outlined.Settings, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun OpenChevron() {
    Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = stringResource(R.string.presentation_batch_g_artist_cd_configure),
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Changed parsing only shows after a rescan, so the notice carries the screen's one accent action. */
@Composable
private fun RescanRequiredNotice(
    isResyncing: Boolean,
    onRescanClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = OrpheusSpacing.md),
        verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Outlined.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(OrpheusSpacing.md))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.presentation_batch_g_artist_rescan_banner_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.presentation_batch_g_artist_rescan_banner_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        OrpheusButton(
            onClick = onRescanClick,
            enabled = !isResyncing,
            modifier = Modifier.padding(start = 40.dp)
        ) {
            if (isResyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
            }
            Text(
                text = if (isResyncing) {
                    stringResource(R.string.presentation_batch_g_artist_rescan_scanning)
                } else {
                    stringResource(R.string.presentation_batch_g_artist_rescan)
                }
            )
        }
    }
}
