package com.yuukifst.orpheus.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Curve
import com.yuukifst.orpheus.data.model.TransitionMode
import com.yuukifst.orpheus.data.model.TransitionSettings
import com.yuukifst.orpheus.presentation.components.rememberDelayedLoading
import com.yuukifst.orpheus.presentation.viewmodel.TransitionViewModel
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusButtonShape
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusSwitch
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EditTransitionScreen(
    navController: NavController,
    viewModel: TransitionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val displayedSettings = if (uiState.useGlobalDefaults) {
        uiState.globalSettings
    } else {
        uiState.rule?.settings ?: uiState.globalSettings
    }
    val isPlaylistScope = uiState.playlistId != null
    val hasCustomRule = uiState.rule != null && !uiState.useGlobalDefaults
    val isCrossfadeEnabled = displayedSettings.mode != TransitionMode.NONE

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    LaunchedEffect(uiState.isSaved, isPlaylistScope, uiState.useGlobalDefaults) {
        if (uiState.isSaved) {
            val messageRes = if (isPlaylistScope && uiState.useGlobalDefaults) {
                R.string.presentation_batch_d_transition_snackbar_using_global
            } else {
                R.string.presentation_batch_d_transition_snackbar_saved
            }
            snackbarHostState.showSnackbar(message = context.getString(messageRes))
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = if (isPlaylistScope) {
                            stringResource(R.string.presentation_batch_d_transition_title_playlist_rules)
                        } else {
                            stringResource(R.string.presentation_batch_d_transition_title_global)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(painterResource(R.drawable.rounded_arrow_back_24), contentDescription = stringResource(R.string.auth_cd_back), tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
                actions = {
                    OrpheusButton(
                        modifier = Modifier
                            .padding(end = OrpheusSpacing.md)
                            .height(44.dp),
                        onClick = { viewModel.saveSettings() },
                        enabled = !uiState.isLoading,
                        contentPadding = PaddingValues(horizontal = OrpheusSpacing.md)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(OrpheusSpacing.xs))
                        Text(stringResource(R.string.presentation_batch_d_transition_save_cd), style = MaterialTheme.typography.labelLarge)
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        val showSpinner = rememberDelayedLoading(uiState.isLoading)
        if (uiState.isLoading || showSpinner) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (showSpinner) ContainedLoadingIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = paddingValues.calculateTopPadding())
                    .padding(horizontal = OrpheusSpacing.md),
                contentPadding = PaddingValues(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item {
                    Text(
                        text = if (isPlaylistScope) {
                            stringResource(R.string.presentation_batch_d_transition_intro_playlist)
                        } else {
                            stringResource(R.string.presentation_batch_d_transition_intro_global)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    TransitionSummaryCard(
                        isPlaylistScope = isPlaylistScope,
                        hasCustomRule = hasCustomRule,
                        followingGlobal = uiState.useGlobalDefaults,
                        onResetToGlobal = { viewModel.useGlobalDefaults() },
                        onEnableOverride = { viewModel.enablePlaylistOverride() },
                        enabled = isPlaylistScope
                    )
                }

                item {
                    TransitionModeSection(
                        selected = displayedSettings.mode,
                        onModeSelected = viewModel::updateMode
                    )
                }

                item {
                    AnimatedVisibility(
                        visible = isCrossfadeEnabled,
                        enter = expandVertically(OrpheusMotion.openSizeTween()) + fadeIn(OrpheusMotion.openTween()),
                        exit = shrinkVertically(OrpheusMotion.closeSizeTween()) + fadeOut(OrpheusMotion.closeTween())
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                            TransitionDurationSection(
                                settings = displayedSettings,
                                onDurationChange = viewModel::updateDuration
                            )

                            TransitionCurvesSection(
                                settings = displayedSettings,
                                onCurveInSelected = viewModel::updateCurveIn,
                                onCurveOutSelected = viewModel::updateCurveOut
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransitionSummaryCard(
    isPlaylistScope: Boolean,
    hasCustomRule: Boolean,
    followingGlobal: Boolean,
    onResetToGlobal: () -> Unit,
    onEnableOverride: () -> Unit,
    enabled: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.md)) {
        Column {
            Text(
                text = stringResource(R.string.presentation_batch_d_transition_active_status),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = when {
                    !isPlaylistScope -> stringResource(R.string.presentation_batch_d_transition_status_global_default)
                    followingGlobal -> stringResource(R.string.presentation_batch_d_transition_status_following_global)
                    hasCustomRule -> stringResource(R.string.presentation_batch_d_transition_status_custom_override)
                    else -> stringResource(R.string.presentation_batch_d_transition_status_playlist_default)
                },
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (isPlaylistScope) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier
                    .weight(1f)
                    .padding(end = OrpheusSpacing.md)) {
                    Text(stringResource(R.string.presentation_batch_d_transition_custom_override_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.presentation_batch_d_transition_custom_override_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrpheusSwitch(
                    checked = !followingGlobal,
                    onCheckedChange = { isEnabled -> if (isEnabled) onEnableOverride() else onResetToGlobal() },
                    enabled = enabled
                )
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun TransitionModeSection(
    selected: TransitionMode,
    onModeSelected: (TransitionMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)) {
        SectionHeading(
            title = stringResource(R.string.presentation_batch_d_transition_style_title),
            subtitle = stringResource(R.string.presentation_batch_d_transition_style_subtitle)
        )
        TransitionModeSegments(
            options = remember { persistentListOf(TransitionMode.NONE, TransitionMode.OVERLAP) },
            selectedOption = selected,
            onOptionSelected = onModeSelected
        )
    }
}

@Composable
private fun TransitionModeSegments(
    options: ImmutableList<TransitionMode>,
    selectedOption: TransitionMode,
    onOptionSelected: (TransitionMode) -> Unit
) {
    val crossfadeLabel = stringResource(R.string.presentation_batch_d_transition_mode_crossfade)
    val noneLabel = stringResource(R.string.presentation_batch_d_transition_mode_none)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(OrpheusButtonShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(OrpheusSpacing.xxs)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xxs)
    ) {
        options.forEach { mode ->
            val isSelected = selectedOption == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(OrpheusButtonShape)
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onOptionSelected(mode) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (mode == TransitionMode.OVERLAP) crossfadeLabel else noneLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransitionDurationSection(
    settings: TransitionSettings,
    onDurationChange: (Int) -> Unit
) {
    val durationInSeconds = TimeUnit.MILLISECONDS.toSeconds(settings.durationMs.toLong()).toInt()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.presentation_batch_d_transition_duration_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.presentation_batch_d_transition_duration_subtitle_format, durationInSeconds),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OrpheusTextButton(onClick = { onDurationChange(TransitionSettings().durationMs) }) {
                Text(stringResource(R.string.presentation_batch_d_transition_reset_cd), style = MaterialTheme.typography.labelLarge)
            }
        }

        CrossfadeVisualizer(durationMs = settings.durationMs)

        Slider(
            value = settings.durationMs.toFloat(),
            onValueChange = { onDurationChange(it.toInt()) },
            valueRange = 0f..12000f,
            steps = 11,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        )
    }
}

@Composable
private fun CrossfadeVisualizer(durationMs: Int) {
    val maxDuration = 12000f
    val normalized = durationMs.coerceIn(0, 12000)
    val overlapFactor by animateFloatAsState(
        targetValue = normalized / maxDuration,
        animationSpec = OrpheusMotion.openTween(),
        label = "width"
    )

    Column(verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                stringResource(R.string.presentation_batch_d_transition_visualizer_current),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                stringResource(R.string.presentation_batch_d_transition_visualizer_next),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, OrpheusButtonShape)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.1f + (overlapFactor * 0.4f))
                    .height(16.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), OrpheusButtonShape)
            )
        }

        Text(
            text = stringResource(
                R.string.presentation_batch_d_transition_overlap_explanation_format,
                TimeUnit.MILLISECONDS.toSeconds(durationMs.toLong()).toInt()
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TransitionCurvesSection(
    settings: TransitionSettings,
    onCurveInSelected: (Curve) -> Unit,
    onCurveOutSelected: (Curve) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)) {
        SectionHeading(
            title = stringResource(R.string.presentation_batch_d_transition_curves_title),
            subtitle = stringResource(R.string.presentation_batch_d_transition_curves_subtitle)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md), modifier = Modifier.fillMaxWidth()) {
            CurveSelectionColumn(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.presentation_batch_d_transition_fade_out),
                selected = settings.curveOut,
                onCurveSelected = onCurveOutSelected
            )
            CurveSelectionColumn(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.presentation_batch_d_transition_fade_in),
                selected = settings.curveIn,
                onCurveSelected = onCurveInSelected
            )
        }
    }
}

@Composable
private fun CurveSelectionColumn(
    modifier: Modifier,
    title: String,
    selected: Curve,
    onCurveSelected: (Curve) -> Unit
) {
    Column(modifier = modifier.selectableGroup()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = OrpheusSpacing.xxs)
        )
        Curve.entries.forEach { curve ->
            val isSelected = selected == curve
            val color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onCurveSelected(curve) }
            ) {
                Text(
                    text = curve.name.lowercase().replaceFirstChar { it.titlecase() },
                    style = MaterialTheme.typography.bodyMedium,
                    color = color,
                    modifier = Modifier.weight(1f)
                )
                if (isSelected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
