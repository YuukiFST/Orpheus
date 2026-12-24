package com.yuukifst.orpheus.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.HapticFeedbackConstantsCompat
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.preferences.AppThemeMode
import com.yuukifst.orpheus.data.worker.SyncProgress
import com.yuukifst.orpheus.presentation.components.drawSeekLine
import com.yuukifst.orpheus.presentation.utils.LocalAppHapticsConfig
import com.yuukifst.orpheus.presentation.utils.performAppCompatHapticFeedback
import com.yuukifst.orpheus.ui.theme.AppThemeScheme
import com.yuukifst.orpheus.ui.theme.OrpheusFilledTonalButton
import com.yuukifst.orpheus.ui.theme.OrpheusOutlinedButton
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusSwitch
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import com.yuukifst.orpheus.ui.theme.colors
import com.yuukifst.orpheus.ui.theme.look
import com.yuukifst.orpheus.ui.theme.orpheusTypography

private val RowMinHeight = 64.dp
private val LeadingSlot = 40.dp

/** A group heading: quiet text above the rows it names, no line or box around the group. */
@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = OrpheusSpacing.md)) {
        SettingsGroupHeading(title)
        content()
    }
}

@Composable
internal fun SettingsGroupHeading(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = OrpheusSpacing.lg, bottom = OrpheusSpacing.xs)
    )
}

/** The shared row: icon, title, one quiet line and a trailing control, on the page itself. */
@Composable
private fun SettingsRow(
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val contentAlpha = if (enabled) 1f else 0.5f
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .padding(vertical = OrpheusSpacing.sm)
    ) {
        if (leadingIcon != null) {
            Box(modifier = Modifier.width(LeadingSlot), contentAlignment = Alignment.CenterStart) {
                Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) { leadingIcon() }
            }
        }
        Column(
            modifier = Modifier.weight(1f).padding(end = OrpheusSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
                )
            }
        }
        trailing()
    }
}

@Composable
fun SettingsItem(
    title: String,
    subtitle: String,
    leadingIcon: @Composable () -> Unit,
    trailingIcon: @Composable () -> Unit = {},
    onClick: () -> Unit
) {
    SettingsRow(
        title = title,
        subtitle = subtitle,
        leadingIcon = leadingIcon,
        trailing = { trailingIcon() },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
fun SwitchSettingItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    leadingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true
) {
    val view = LocalView.current
    val appHapticsConfig = LocalAppHapticsConfig.current
    val toggle: (Boolean) -> Unit = { newValue ->
        performAppCompatHapticFeedback(view, appHapticsConfig, HapticFeedbackConstantsCompat.GESTURE_START)
        onCheckedChange(newValue)
    }

    SettingsRow(
        title = title,
        subtitle = subtitle,
        enabled = enabled,
        leadingIcon = leadingIcon,
        modifier = Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = toggle
        ),
        trailing = {
            // The row carries the switch semantics, so the switch itself stays silent.
            OrpheusSwitch(
                checked = checked,
                onCheckedChange = toggle,
                enabled = enabled,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    )
}

/** An option picker: the row shows the current choice in the accent and opens a sheet of choices. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSelectorItem(
    label: String,
    description: String,
    options: Map<String, String>,
    selectedKey: String,
    onSelectionChanged: (String) -> Unit,
    leadingIcon: @Composable () -> Unit
) {
    var showSheet by remember { mutableStateOf(false) }
    val selectedOption = options[selectedKey] ?: selectedKey

    SettingsRow(
        title = label,
        subtitle = description,
        leadingIcon = leadingIcon,
        modifier = Modifier.clickable { showSheet = true },
        trailing = {
            Text(
                text = selectedOption,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 128.dp)
            )
        }
    )

    if (showSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(modifier = Modifier.padding(bottom = OrpheusSpacing.lg)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.sm)
                )
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp).selectableGroup()) {
                    items(options.entries.toList(), key = { it.key }) { (key, optionLabel) ->
                        val isSelected = key == selectedKey
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onSelectionChanged(key)
                                        showSheet = false
                                    }
                                )
                                .padding(horizontal = OrpheusSpacing.md)
                        ) {
                            Text(
                                text = optionLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(R.string.presentation_batch_f_cd_selected),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A thin slider in the accent: a 3 dp line with a short upright mark for the thumb, so a value reads as
 * a place on a string. [steps] keeps the snapping of the Material slider.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OrpheusThinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val active = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val rest = MaterialTheme.colorScheme.surfaceContainerHighest
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        steps = steps,
        valueRange = valueRange,
        thumb = {
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 20.dp)
                    .clip(TerminalCornerShape)
                    .background(active)
            )
        },
        track = { state ->
            Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
                val span = state.valueRange.endInclusive - state.valueRange.start
                val fraction = if (span <= 0f) 0f else ((state.value - state.valueRange.start) / span).coerceIn(0f, 1f)
                val y = size.height / 2f
                val stroke = 3.dp.toPx()
                val head = size.width * fraction
                drawLine(rest, Offset(head, y), Offset(size.width, y), strokeWidth = stroke, cap = StrokeCap.Round)
                if (head > 0f) drawLine(active, Offset(0f, y), Offset(head, y), strokeWidth = stroke, cap = StrokeCap.Round)
            }
        }
    )
}

@Composable
fun SliderSettingsItem(
        label: String,
        value: Float,
        valueRange: ClosedFloatingPointRange<Float>,
        steps: Int,
        onValueChange: (Float) -> Unit,
        onValueChangeFinished: (() -> Unit)? = null,
        valueText: (Float) -> String
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = OrpheusSpacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
            Text(
                text = valueText(value),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false
            )
        }
        OrpheusThinSlider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            steps = steps
        )
    }
}

@Composable
fun RefreshLibraryItem(
        isSyncing: Boolean,
        syncProgress: SyncProgress,
        activeOperationLabel: String? = null,
        onFullSync: () -> Unit,
        onRebuild: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsRow(
            title = stringResource(R.string.presentation_batch_f_refresh_library_title),
            subtitle = stringResource(R.string.presentation_batch_f_refresh_library_subtitle),
            leadingIcon = { Icon(Icons.Outlined.Sync, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = LeadingSlot),
            horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OrpheusFilledTonalButton(onClick = onFullSync, enabled = !isSyncing) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
                Text(stringResource(R.string.presentation_batch_f_full_rescan), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OrpheusTextButton(
                onClick = onRebuild,
                enabled = !isSyncing,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
                Text(stringResource(R.string.presentation_batch_f_rebuild_database), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (isSyncing) {
            val phaseLabel = activeOperationLabel ?: syncPhaseLabel(syncProgress.phase)
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = LeadingSlot, top = OrpheusSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)
            ) {
                if (syncProgress.hasProgress) {
                    LinearProgressIndicator(
                        progress = { syncProgress.progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    Text(
                        text = stringResource(
                            R.string.presentation_batch_f_sync_progress_detailed,
                            phaseLabel,
                            (syncProgress.progress * 100).toInt(),
                            syncProgress.currentCount,
                            syncProgress.totalCount
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    Text(
                        text = stringResource(R.string.presentation_batch_f_sync_progress_indeterminate, phaseLabel),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun syncPhaseLabel(phase: SyncProgress.SyncPhase): String =
        stringResource(
                when (phase) {
                    SyncProgress.SyncPhase.IDLE -> R.string.presentation_batch_f_sync_phase_preparing
                    SyncProgress.SyncPhase.FETCHING_MEDIASTORE ->
                            R.string.presentation_batch_f_sync_phase_reading_mediastore
                    SyncProgress.SyncPhase.PROCESSING_FILES ->
                            R.string.presentation_batch_f_sync_phase_processing_tracks
                    SyncProgress.SyncPhase.SAVING_TO_DATABASE ->
                            R.string.presentation_batch_f_sync_phase_saving_db
                    SyncProgress.SyncPhase.SCANNING_LRC -> R.string.presentation_batch_f_sync_phase_scanning_lrc
                    SyncProgress.SyncPhase.CLEANING_CACHE ->
                            R.string.presentation_batch_f_sync_phase_cleaning_cache
                    SyncProgress.SyncPhase.SYNCING_CLOUD ->
                            R.string.presentation_batch_f_sync_phase_syncing_cloud
                    SyncProgress.SyncPhase.COMPLETING -> R.string.presentation_batch_f_sync_phase_completing
                }
        )

@Composable
fun ActionSettingsItem(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    enabled: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsRow(title = title, subtitle = subtitle, leadingIcon = icon)
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = LeadingSlot, bottom = OrpheusSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OrpheusFilledTonalButton(onClick = onPrimaryAction, enabled = enabled) {
                Text(primaryActionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                OrpheusOutlinedButton(onClick = onSecondaryAction, enabled = enabled) {
                    Text(secondaryActionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private data class ThemeTile(val mode: String, val scheme: AppThemeScheme?, val nameRes: Int, val noteRes: Int? = null)

private val DarkThemeTiles = listOf(
    ThemeTile(AppThemeMode.LYRE, AppThemeScheme.LYRE, R.string.theme_name_lyre),
    ThemeTile(AppThemeMode.STYX, AppThemeScheme.STYX, R.string.theme_name_styx),
    ThemeTile(AppThemeMode.EMBER, AppThemeScheme.EMBER, R.string.theme_name_ember),
    ThemeTile(AppThemeMode.EURYDICE, AppThemeScheme.EURYDICE, R.string.theme_name_eurydice),
    ThemeTile(AppThemeMode.PHOSPHOR, AppThemeScheme.PHOSPHOR, R.string.theme_name_phosphor),
    ThemeTile(AppThemeMode.COVER, AppThemeScheme.COVER, R.string.theme_name_cover, R.string.theme_cover_note),
)

private val OtherThemeTiles = listOf(
    ThemeTile(AppThemeMode.LIGHT, AppThemeScheme.LIGHT, R.string.setcat_theme_light),
    ThemeTile(AppThemeMode.SAKURA, AppThemeScheme.SAKURA, R.string.setcat_theme_sakura),
    ThemeTile(AppThemeMode.FOLLOW_SYSTEM, null, R.string.setcat_theme_follow_system, R.string.theme_follow_system_note),
)

/**
 * The app themes as a two-column grid, each tile drawn in its own theme: its page, its name in its own
 * voice and a still plucked line in its accent. The six dark themes come first, then Light, Sakura and
 * Follow system in shorter tiles.
 */
@Composable
internal fun ThemeTileGrid(
    selectedMode: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
    ) {
        DarkThemeTiles.chunked(2).forEach { pair ->
            ThemeTileRow(pair, selectedMode, onSelect, tall = true)
        }
        Spacer(modifier = Modifier.height(OrpheusSpacing.xs))
        OtherThemeTiles.chunked(2).forEach { pair ->
            ThemeTileRow(pair, selectedMode, onSelect, tall = false)
        }
    }
}

@Composable
private fun ThemeTileRow(tiles: List<ThemeTile>, selectedMode: String, onSelect: (String) -> Unit, tall: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm), modifier = Modifier.fillMaxWidth()) {
        tiles.forEach { tile ->
            ThemeTileView(
                tile = tile,
                selected = tile.mode == selectedMode,
                tall = tall,
                onClick = { onSelect(tile.mode) },
                modifier = Modifier.weight(1f)
            )
        }
        if (tiles.size == 1) Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ThemeTileView(tile: ThemeTile, selected: Boolean, tall: Boolean, onClick: () -> Unit, modifier: Modifier) {
    // Follow system has no page of its own, so it is drawn in the theme on screen.
    val scheme = tile.scheme
    val colors = scheme?.colors ?: MaterialTheme.colorScheme
    val page = if (scheme == null) MaterialTheme.colorScheme.surfaceContainerHigh else colors.background
    val shape = scheme?.look?.shapes?.terminal ?: TerminalCornerShape
    val nameStyle = remember(scheme, tall) {
        scheme?.let { orpheusTypography(it.look).let { type -> if (tall) type.titleLarge else type.titleMedium } }
    } ?: MaterialTheme.typography.titleMedium
    val path = remember { Path() }

    Column(
        modifier = modifier
            .heightIn(min = if (tall) 104.dp else 64.dp)
            .clip(shape)
            .background(page)
            .then(if (selected) Modifier.border(2.dp, colors.primary, shape) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(OrpheusSpacing.md),
        verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(tile.nameRes),
                style = nameStyle,
                color = colors.onSurface,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (scheme != null && tall) {
            val played = colors.primary
            val rest = colors.outlineVariant
            val style = scheme.look.seekStyle
            Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                // A still frame of the line mid-pluck: it shows the theme's motion without running a frame.
                drawSeekLine(
                    style = style,
                    path = path,
                    start = 0f,
                    head = size.width * 0.64f,
                    end = size.width,
                    reach = size.height / 2f - 1.dp.toPx(),
                    swing = 0.8f,
                    seconds = 0.35f,
                    playedWidth = 2.dp.toPx(),
                    played = played,
                    rest = rest,
                )
            }
        }
        tile.noteRes?.let { note ->
            Text(
                text = stringResource(note),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}
