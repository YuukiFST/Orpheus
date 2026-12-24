package com.yuukifst.orpheus.presentation.components.subcomps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Lyrics
import com.yuukifst.orpheus.presentation.components.ToggleSegmentButton
import com.yuukifst.orpheus.presentation.components.player.BottomToggleRow
import com.yuukifst.orpheus.ui.theme.OrpheusButtonShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusSwitch
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsMoreBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    lyrics: Lyrics?,
    showSyncedLyrics: Boolean,
    isSyncControlsVisible: Boolean,
    onSaveLyricsAsLrc: () -> Unit,
    onResetImportedLyrics: () -> Unit,
    onToggleSyncControls: () -> Unit,
    isImmersiveTemporarilyDisabled: Boolean,
    onSetImmersiveTemporarilyDisabled: (Boolean) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
    lyricsAlignment: String,
    onLyricsAlignmentChange: (String) -> Unit,
    hasTranslatedLyrics: Boolean,
    hasRomanizedLyrics: Boolean,
    showTranslation: Boolean,
    showRomanization: Boolean,
    onShowTranslationChange: (Boolean) -> Unit,
    onShowRomanizationChange: (Boolean) -> Unit,
    immersiveLyricsEnabled: Boolean,
    isShuffleEnabled: Boolean,
    repeatMode: Int,
    isFavoriteProvider: () -> Boolean,
    onShuffleToggle: () -> Unit,
    onRepeatToggle: () -> Unit,
    onFavoriteToggle: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onAccentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val navigationBarsPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var showResetDialog by remember { mutableStateOf(false) }
    val quietColor = MaterialTheme.colorScheme.onSurfaceVariant
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = onAccentColor,
        checkedTrackColor = accentColor,
        uncheckedThumbColor = quietColor,
        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = containerColor,
        contentColor = contentColor,
        shape = OrpheusButtonShape.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize),
        contentWindowInsets = { WindowInsets(top = 0, bottom = 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = OrpheusSpacing.md + navigationBarsPadding)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.lyrics),
                style = MaterialTheme.typography.titleLarge,
                color = contentColor,
                modifier = Modifier.padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs)
            )

            if (lyrics != null) {
                LyricsOptionRow(
                    text = stringResource(R.string.save_lyrics_dialog_title).substringBefore("?"),
                    onClick = {
                        onDismissRequest()
                        onSaveLyricsAsLrc()
                    }
                )
            }

            LyricsOptionRow(
                text = stringResource(R.string.reset_imported_lyrics),
                onClick = { showResetDialog = true }
            )

            if (showSyncedLyrics) {
                LyricsOptionRow(
                    text = if (isSyncControlsVisible) {
                        stringResource(R.string.lyrics_more_hide_sync_controls)
                    } else {
                        stringResource(R.string.lyrics_more_adjust_sync)
                    },
                    onClick = {
                        onDismissRequest()
                        onToggleSyncControls()
                    }
                )
            }

            if (hasRomanizedLyrics) {
                LyricsOptionRow(
                    text = stringResource(R.string.lyrics_more_show_romanization),
                    onClick = { onShowRomanizationChange(!showRomanization) }
                ) {
                    OrpheusSwitch(checked = showRomanization, onCheckedChange = onShowRomanizationChange, colors = switchColors)
                }
            }

            if (hasTranslatedLyrics) {
                LyricsOptionRow(
                    text = stringResource(R.string.lyrics_more_show_translations),
                    onClick = { onShowTranslationChange(!showTranslation) }
                ) {
                    OrpheusSwitch(checked = showTranslation, onCheckedChange = onShowTranslationChange, colors = switchColors)
                }
            }

            if (showSyncedLyrics && immersiveLyricsEnabled) {
                LyricsOptionRow(
                    text = stringResource(R.string.lyrics_more_disable_immersive_once),
                    onClick = { onSetImmersiveTemporarilyDisabled(!isImmersiveTemporarilyDisabled) }
                ) {
                    OrpheusSwitch(
                        checked = isImmersiveTemporarilyDisabled,
                        onCheckedChange = onSetImmersiveTemporarilyDisabled,
                        colors = switchColors
                    )
                }
            }

            LyricsOptionRow(
                text = stringResource(R.string.lyrics_more_keep_screen_on),
                onClick = { onKeepScreenOnChange(!keepScreenOn) }
            ) {
                OrpheusSwitch(checked = keepScreenOn, onCheckedChange = onKeepScreenOnChange, colors = switchColors)
            }

            LyricsOptionRow(text = stringResource(R.string.lyrics_more_alignment), onClick = null) {
                Row(horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xxs)) {
                    listOf(
                        Triple("left", Icons.AutoMirrored.Rounded.FormatAlignLeft, R.string.cd_lyrics_align_left),
                        Triple("center", Icons.Rounded.FormatAlignCenter, R.string.cd_lyrics_align_center),
                        Triple("right", Icons.AutoMirrored.Rounded.FormatAlignRight, R.string.cd_lyrics_align_right),
                    ).forEach { (alignment, icon, label) ->
                        ToggleSegmentButton(
                            modifier = Modifier.size(width = 48.dp, height = 44.dp),
                            active = lyricsAlignment == alignment,
                            activeColor = accentColor,
                            inactiveColor = Color.Transparent,
                            activeContentColor = onAccentColor,
                            inactiveContentColor = quietColor,
                            onClick = { onLyricsAlignmentChange(alignment) },
                            imageVector = icon,
                            contentDesc = stringResource(label)
                        )
                    }
                }
            }

            BottomToggleRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = OrpheusSpacing.xs)
                    .height(56.dp)
                    .padding(horizontal = OrpheusSpacing.md),
                isShuffleEnabled = isShuffleEnabled,
                repeatMode = repeatMode,
                isFavoriteProvider = isFavoriteProvider,
                onShuffleToggle = onShuffleToggle,
                onRepeatToggle = onRepeatToggle,
                onFavoriteToggle = onFavoriteToggle
            )
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.lyrics_more_dialog_reset_title)) },
            text = { Text(stringResource(R.string.lyrics_more_dialog_reset_message)) },
            confirmButton = {
                OrpheusTextButton(
                    onClick = {
                        showResetDialog = false
                        onDismissRequest()
                        onResetImportedLyrics()
                    }
                ) {
                    Text(stringResource(R.string.ui_polish_4_reset_lyrics), color = MaterialTheme.colorScheme.error, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            dismissButton = {
                OrpheusTextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            titleContentColor = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** A plain option row on the sheet: its text at the 16 dp edge and an optional control at the right. */
@Composable
private fun LyricsOptionRow(
    text: String,
    onClick: (() -> Unit)?,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke(this)
    }
}
