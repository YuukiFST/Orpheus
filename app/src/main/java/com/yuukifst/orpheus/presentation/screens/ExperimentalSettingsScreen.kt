package com.yuukifst.orpheus.presentation.screens

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Rectangle
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.preferences.AlbumArtQuality
import com.yuukifst.orpheus.presentation.components.CollapsibleCommonTopBar
import com.yuukifst.orpheus.presentation.components.MiniPlayerHeight
import com.yuukifst.orpheus.presentation.components.rememberCollapsingHeaderState
import com.yuukifst.orpheus.presentation.viewmodel.SettingsViewModel
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun ExperimentalSettingsScreen(
    onNavigationIconClick: () -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    val transitionState = remember { MutableTransitionState(false) }
    LaunchedEffect(true) { transitionState.targetState = true }

    val transition = rememberTransition(transitionState, label = "ExperimentalSettingsAppearTransition")
    val contentAlpha by transition.animateFloat(
        label = "ContentAlpha",
        transitionSpec = { OrpheusMotion.screenEnterAlphaTween() }
    ) { if (it) 1f else 0f }

    val contentOffset by transition.animateDp(
        label = "ContentOffset",
        transitionSpec = { OrpheusMotion.screenEnterOffsetTween() }
    ) { if (it) 0.dp else 12.dp }

    val lazyListState = rememberLazyListState()

    val header = rememberCollapsingHeaderState(lazyListState, maxHeight = 180.dp)
    val collapseFraction by header::collapseFraction

    val loadingTweaks = uiState.fullPlayerLoadingTweaks
    val delayAllEnabled = loadingTweaks.delayAll
    val switchOnDragRelease = loadingTweaks.switchOnDragRelease
    val placeholdersEnabled = loadingTweaks.showPlaceholders
    val isAnyDelayEnabled = loadingTweaks.let {
        it.delayAll || it.delayAlbumCarousel || it.delaySongMetadata || it.delayProgressBar || it.delayControls
    }
    val canUseTriggerMode = isAnyDelayEnabled && placeholdersEnabled

    Box(
        modifier = Modifier
            .nestedScroll(header.nestedScrollConnection)
            .fillMaxSize()
            .graphicsLayer {
                alpha = contentAlpha
                translationY = contentOffset.toPx()
            }
    ) {
        val currentTopBarHeightDp = header.height

        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                top = currentTopBarHeightDp,
                start = OrpheusSpacing.md,
                end = OrpheusSpacing.md,
                bottom = MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + OrpheusSpacing.md
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "lyrics") {
                Column {
                    SettingsGroupHeading(stringResource(R.string.presentation_batch_f_exp_player_ui_tweaks_section))
                    SwitchSettingItem(
                        title = stringResource(R.string.presentation_batch_f_exp_animated_lyrics_title),
                        subtitle = stringResource(R.string.presentation_batch_f_exp_animated_lyrics_subtitle),
                        checked = uiState.useAnimatedLyrics,
                        onCheckedChange = settingsViewModel::setUseAnimatedLyrics,
                        leadingIcon = { RowIcon(Icons.Rounded.MusicNote) }
                    )
                    Reveal(visible = uiState.useAnimatedLyrics) {
                        Column {
                            SwitchSettingItem(
                                title = stringResource(R.string.presentation_batch_f_exp_lyric_blur_title),
                                subtitle = stringResource(R.string.presentation_batch_f_exp_lyric_blur_subtitle),
                                checked = uiState.animatedLyricsBlurEnabled,
                                onCheckedChange = settingsViewModel::setAnimatedLyricsBlurEnabled,
                                leadingIcon = { RowIcon(Icons.Rounded.BlurOn) }
                            )
                            Reveal(visible = uiState.animatedLyricsBlurEnabled) {
                                NotedSlider(
                                    label = stringResource(R.string.presentation_batch_f_exp_blur_strength),
                                    note = stringResource(R.string.presentation_batch_f_exp_blur_strength_subtitle),
                                    value = uiState.animatedLyricsBlurStrength,
                                    valueRange = 0.1f..2.0f,
                                    steps = 10,
                                    onValueChange = { settingsViewModel.setAnimatedLyricsBlurStrength(it) },
                                    valueText = { stringResource(R.string.presentation_batch_f_exp_blur_strength_value, it) }
                                )
                            }
                        }
                    }
                }
            }

            item(key = "delay") {
                Column {
                    SettingsGroupHeading(stringResource(R.string.presentation_batch_f_exp_step1_delay_header))
                    SwitchSettingItem(
                        title = stringResource(R.string.presentation_batch_f_exp_delay_everything_title),
                        subtitle = stringResource(R.string.presentation_batch_f_exp_delay_everything_subtitle),
                        checked = delayAllEnabled,
                        onCheckedChange = settingsViewModel::setDelayAllFullPlayerContent,
                        leadingIcon = { RowIcon(Icons.Rounded.Visibility) }
                    )
                    Reveal(visible = !delayAllEnabled) {
                        Column {
                            SwitchSettingItem(
                                title = stringResource(R.string.presentation_batch_f_exp_album_carousel_title),
                                subtitle = stringResource(R.string.presentation_batch_f_exp_album_carousel_subtitle),
                                checked = loadingTweaks.delayAlbumCarousel,
                                onCheckedChange = settingsViewModel::setDelayAlbumCarousel,
                                leadingIcon = { RowIcon(Icons.Rounded.ViewCarousel) }
                            )
                            SwitchSettingItem(
                                title = stringResource(R.string.presentation_batch_f_exp_song_metadata_title),
                                subtitle = stringResource(R.string.presentation_batch_f_exp_song_metadata_subtitle),
                                checked = loadingTweaks.delaySongMetadata,
                                onCheckedChange = settingsViewModel::setDelaySongMetadata,
                                leadingIcon = { RowIcon(Icons.Rounded.LinearScale) }
                            )
                            SwitchSettingItem(
                                title = stringResource(R.string.presentation_batch_f_exp_progress_bar_title),
                                subtitle = stringResource(R.string.presentation_batch_f_exp_progress_bar_subtitle),
                                checked = loadingTweaks.delayProgressBar,
                                onCheckedChange = settingsViewModel::setDelayProgressBar,
                                leadingIcon = { RowIcon(Icons.Outlined.LinearScale) }
                            )
                            SwitchSettingItem(
                                title = stringResource(R.string.presentation_batch_f_exp_playback_controls_title),
                                subtitle = stringResource(R.string.presentation_batch_f_exp_playback_controls_subtitle),
                                checked = loadingTweaks.delayControls,
                                onCheckedChange = settingsViewModel::setDelayControls,
                                leadingIcon = { RowIcon(Icons.Outlined.PlayCircle) }
                            )
                        }
                    }
                    Reveal(visible = delayAllEnabled) {
                        Note(stringResource(R.string.presentation_batch_f_exp_delay_all_active_hint))
                    }
                }
            }

            item(key = "placeholders") {
                Column {
                    SettingsGroupHeading(stringResource(R.string.presentation_batch_f_exp_step2_placeholders_header))
                    SwitchSettingItem(
                        title = stringResource(R.string.presentation_batch_f_exp_use_placeholders_title),
                        subtitle = stringResource(R.string.presentation_batch_f_exp_use_placeholders_subtitle),
                        checked = placeholdersEnabled,
                        onCheckedChange = settingsViewModel::setFullPlayerPlaceholders,
                        leadingIcon = { RowIcon(Icons.Rounded.Rectangle) }
                    )
                    Reveal(visible = placeholdersEnabled) {
                        SwitchSettingItem(
                            title = stringResource(R.string.presentation_batch_f_exp_transparent_placeholders_title),
                            subtitle = stringResource(R.string.presentation_batch_f_exp_transparent_placeholders_subtitle),
                            checked = loadingTweaks.transparentPlaceholders,
                            onCheckedChange = settingsViewModel::setTransparentPlaceholders,
                            leadingIcon = { RowIcon(Icons.Rounded.Visibility) }
                        )
                    }
                }
            }

            item(key = "trigger") {
                Reveal(visible = placeholdersEnabled) {
                    Column {
                        SettingsGroupHeading(stringResource(R.string.presentation_batch_f_exp_step3_trigger_header))
                        Note(
                            if (canUseTriggerMode) {
                                stringResource(R.string.presentation_batch_f_exp_trigger_mode_unlocked)
                            } else {
                                stringResource(R.string.presentation_batch_f_exp_trigger_mode_locked)
                            }
                        )
                        Column(modifier = Modifier.selectableGroup()) {
                            ChoiceRow(
                                title = stringResource(R.string.presentation_batch_f_exp_threshold_title),
                                subtitle = stringResource(R.string.presentation_batch_f_exp_threshold_subtitle),
                                selected = !switchOnDragRelease,
                                enabled = canUseTriggerMode,
                                onClick = { settingsViewModel.setFullPlayerSwitchOnDragRelease(false) }
                            )
                            ChoiceRow(
                                title = stringResource(R.string.presentation_batch_f_exp_drag_release_title),
                                subtitle = stringResource(R.string.presentation_batch_f_exp_drag_release_subtitle),
                                selected = switchOnDragRelease,
                                enabled = canUseTriggerMode,
                                onClick = { settingsViewModel.setFullPlayerSwitchOnDragRelease(true) }
                            )
                        }

                        Reveal(visible = canUseTriggerMode && !switchOnDragRelease) {
                            Column {
                                NotedSlider(
                                    label = stringResource(R.string.presentation_batch_f_exp_expand_threshold_title),
                                    note = stringResource(R.string.presentation_batch_f_exp_expand_threshold_subtitle),
                                    value = loadingTweaks.contentAppearThresholdPercent.toFloat(),
                                    valueRange = 0f..100f,
                                    steps = 99,
                                    onValueChange = { settingsViewModel.setFullPlayerAppearThreshold(it.roundToInt()) },
                                    valueText = { "${it.roundToInt()}%" }
                                )
                                SwitchSettingItem(
                                    title = stringResource(R.string.presentation_batch_f_exp_apply_on_close_title),
                                    subtitle = stringResource(R.string.presentation_batch_f_exp_apply_on_close_subtitle),
                                    checked = loadingTweaks.applyPlaceholdersOnClose,
                                    onCheckedChange = settingsViewModel::setFullPlayerPlaceholdersOnClose,
                                    enabled = isAnyDelayEnabled,
                                    leadingIcon = { RowIcon(Icons.Rounded.Rectangle) }
                                )
                                Reveal(visible = loadingTweaks.applyPlaceholdersOnClose) {
                                    NotedSlider(
                                        label = stringResource(R.string.presentation_batch_f_exp_close_threshold_title),
                                        note = stringResource(R.string.presentation_batch_f_exp_close_threshold_subtitle),
                                        value = loadingTweaks.contentCloseThresholdPercent.toFloat(),
                                        valueRange = 0f..100f,
                                        steps = 99,
                                        onValueChange = { settingsViewModel.setFullPlayerCloseThreshold(it.roundToInt()) },
                                        valueText = { "${it.roundToInt()}%" }
                                    )
                                }
                            }
                        }

                        Reveal(visible = canUseTriggerMode && switchOnDragRelease) {
                            Note(stringResource(R.string.presentation_batch_f_exp_drag_release_bypass))
                        }
                    }
                }
            }

            item(key = "album_art_quality") {
                val albumArtQuality = uiState.albumArtQuality
                Column(modifier = Modifier.selectableGroup()) {
                    SettingsGroupHeading(stringResource(R.string.presentation_batch_f_exp_album_art_resolution))
                    AlbumArtQuality.entries.forEach { quality ->
                        val qualityLine = albumArtQualityLine(quality)
                        ChoiceRow(
                            title = qualityLine.substringBefore(" - "),
                            subtitle = qualityLine.substringAfter(" - ", ""),
                            selected = quality == albumArtQuality,
                            enabled = true,
                            onClick = { settingsViewModel.setAlbumArtQuality(quality) }
                        )
                    }
                }
            }
        }

        CollapsibleCommonTopBar(
            title = stringResource(R.string.presentation_batch_f_exp_screen_title),
            collapseFraction = collapseFraction,
            headerHeight = currentTopBarHeightDp,
            onBackClick = onNavigationIconClick
        )
    }
}

@Composable
private fun Reveal(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        content()
    }
}

@Composable
private fun RowIcon(icon: ImageVector) {
    Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = OrpheusSpacing.xs)
    )
}

@Composable
private fun NotedSlider(
    label: String,
    note: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    valueText: @Composable (Float) -> String
) {
    val shownValue = valueText(value)
    Column(modifier = Modifier.padding(bottom = OrpheusSpacing.xs)) {
        SliderSettingsItem(
            label = label,
            value = value,
            valueRange = valueRange,
            steps = steps,
            onValueChange = onValueChange,
            valueText = { shownValue }
        )
        Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** One option of a single choice: the chosen one reads in the accent with a check, no box around it. */
@Composable
private fun ChoiceRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val alpha = if (enabled) 1f else 0.5f
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = OrpheusSpacing.xs)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = (if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface).copy(alpha = alpha)
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = stringResource(R.string.presentation_batch_f_cd_selected),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = alpha)
            )
        }
    }
}

@Composable
private fun albumArtQualityLine(quality: AlbumArtQuality): String =
    stringResource(
        when (quality) {
            AlbumArtQuality.LOW -> R.string.presentation_batch_f_album_art_quality_low_line
            AlbumArtQuality.MEDIUM -> R.string.presentation_batch_f_album_art_quality_medium_line
            AlbumArtQuality.HIGH -> R.string.presentation_batch_f_album_art_quality_high_line
            AlbumArtQuality.ORIGINAL -> R.string.presentation_batch_f_album_art_quality_original_line
        }
    )
