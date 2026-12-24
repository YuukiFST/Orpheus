package com.yuukifst.orpheus.presentation.screens

import android.annotation.SuppressLint
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ViewQuilt
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.equalizer.EqualizerPreset
import com.yuukifst.orpheus.data.preferences.UserPreferencesRepository.EqualizerViewMode
import com.yuukifst.orpheus.presentation.components.CollapsibleCommonTopBar
import com.yuukifst.orpheus.presentation.components.CustomPresetsSheet
import com.yuukifst.orpheus.presentation.components.MiniPlayerHeight
import com.yuukifst.orpheus.presentation.components.RenamePresetDialog
import com.yuukifst.orpheus.presentation.components.ReorderPresetsSheet
import com.yuukifst.orpheus.presentation.components.SavePresetDialog
import com.yuukifst.orpheus.presentation.components.rememberCollapsingHeaderState
import com.yuukifst.orpheus.presentation.viewmodel.EqualizerViewModel
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusSwitch
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val BandMinDb = -15f
private const val BandMaxDb = 15f

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun EqualizerScreen(
    navController: NavController,
    equalizerViewModel: EqualizerViewModel = hiltViewModel()
) {
    val uiState by equalizerViewModel.uiState.collectAsStateWithLifecycle()

    var showCustomPresetsSheet by remember { mutableStateOf(false) }
    var showReorderSheet by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<EqualizerPreset?>(null) }

    if (showSaveDialog) {
        SavePresetDialog(
            onDismiss = { showSaveDialog = false },
            onSave = { name -> equalizerViewModel.saveCurrentAsCustomPreset(name) }
        )
    }

    renameTarget?.let { preset ->
        RenamePresetDialog(
            currentName = preset.displayName,
            onDismiss = { renameTarget = null },
            onRename = { newName ->
                equalizerViewModel.renameCustomPreset(preset.name, newName)
            }
        )
    }

    if (showCustomPresetsSheet) {
        CustomPresetsSheet(
            presets = uiState.customPresets,
            pinnedPresetsNames = uiState.pinnedPresetsNames,
            onPresetSelected = { equalizerViewModel.selectPreset(it) },
            onPinToggled = { equalizerViewModel.togglePinPreset(it.name) },
            onRename = { renameTarget = it },
            onDelete = { equalizerViewModel.deleteCustomPreset(it) },
            onDismiss = { showCustomPresetsSheet = false }
        )
    }

    ReorderPresetsSheet(
        visible = showReorderSheet,
        allAvailablePresets = uiState.allAvailablePresets,
        pinnedPresetsNames = uiState.pinnedPresetsNames,
        onSave = { newOrder -> equalizerViewModel.updatePinnedPresetsOrder(newOrder) },
        onReset = { equalizerViewModel.resetPinnedPresetsToDefault() },
        onDismiss = { showReorderSheet = false }
    )

    val transitionState = remember { MutableTransitionState(false) }
    LaunchedEffect(true) { transitionState.targetState = true }

    val transition = rememberTransition(transitionState, label = "EqualizerAppearTransition")

    val contentAlpha by transition.animateFloat(
        label = "ContentAlpha",
        transitionSpec = { OrpheusMotion.screenEnterAlphaTween() }
    ) { if (it) 1f else 0f }

    val contentOffset by transition.animateDp(
        label = "ContentOffset",
        transitionSpec = { OrpheusMotion.screenEnterOffsetTween() }
    ) { if (it) 0.dp else 12.dp }

    val lazyListState = rememberLazyListState()

    val header = rememberCollapsingHeaderState(lazyListState, maxHeight = 148.dp)
    val collapseFraction by header::collapseFraction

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
                bottom = MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + OrpheusSpacing.md
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "preset_chips", contentType = "preset_chips") {
                val visiblePresets = remember(uiState.accessiblePresets) {
                    val defaultPresets = uiState.accessiblePresets.filter { !it.isCustom }
                    (defaultPresets + EqualizerPreset.custom(List(10) { 0 })).toImmutableList()
                }

                PresetChipsRow(
                    presets = visiblePresets,
                    selectedPreset = uiState.currentPreset,
                    onPresetSelected = { equalizerViewModel.selectPreset(it) },
                    onEditClick = { showReorderSheet = true }
                )
            }

            item(key = "band_sliders", contentType = "band_sliders") {
                BandSlidersSection(
                    bandLevels = uiState.bandLevels,
                    isEnabled = uiState.isEnabled,
                    currentPreset = uiState.currentPreset,
                    editingPresetName = uiState.editingPresetName,
                    onBandLevelChanged = { bandId, level ->
                        equalizerViewModel.setBandLevel(bandId, level)
                    },
                    viewMode = uiState.viewMode,
                    onSaveClick = { showSaveDialog = true },
                    onUpdateClick = {
                        uiState.editingPresetName?.let { equalizerViewModel.updateCustomPresetBands(it) }
                    },
                    onPresetsListClick = { showCustomPresetsSheet = true }
                )
            }

            item(key = "effect_controls", contentType = "effect_controls") {
                EffectControlsSection(
                    bassBoostEnabled = uiState.bassBoostEnabled,
                    bassBoostStrength = uiState.bassBoostStrength,
                    virtualizerEnabled = uiState.virtualizerEnabled,
                    virtualizerStrength = uiState.virtualizerStrength,
                    loudnessEnabled = uiState.loudnessEnhancerEnabled,
                    loudnessStrength = uiState.loudnessEnhancerStrength,
                    isBassBoostSupported = uiState.isBassBoostSupported,
                    isVirtualizerSupported = uiState.isVirtualizerSupported,
                    isLoudnessEnhancerSupported = uiState.isLoudnessEnhancerSupported,
                    isBassBoostDismissed = uiState.isBassBoostDismissed,
                    isVirtualizerDismissed = uiState.isVirtualizerDismissed,
                    isLoudnessDismissed = uiState.isLoudnessDismissed,
                    onBassBoostEnabledChange = { equalizerViewModel.setBassBoostEnabled(it) },
                    onBassBoostStrengthChange = { equalizerViewModel.setBassBoostStrength(it.roundToInt()) },
                    onVirtualizerEnabledChange = { equalizerViewModel.setVirtualizerEnabled(it) },
                    onVirtualizerStrengthChange = { equalizerViewModel.setVirtualizerStrength(it.roundToInt()) },
                    onLoudnessEnabledChange = { equalizerViewModel.setLoudnessEnhancerEnabled(it) },
                    onLoudnessStrengthChange = { equalizerViewModel.setLoudnessEnhancerStrength(it.roundToInt()) },
                    onDismissBassBoost = { equalizerViewModel.setBassBoostDismissed(true) },
                    onDismissVirtualizer = { equalizerViewModel.setVirtualizerDismissed(true) },
                    onDismissLoudness = { equalizerViewModel.setLoudnessDismissed(true) }
                )
            }

            item(key = "volume_control", contentType = "volume_control") {
                val volume by equalizerViewModel.systemVolume.collectAsStateWithLifecycle()
                VolumeControl(
                    volume = volume,
                    onVolumeChange = { equalizerViewModel.setSystemVolume(it) }
                )
            }
        }

        CollapsibleCommonTopBar(
            title = stringResource(R.string.settings_category_equalizer_title),
            collapseFraction = collapseFraction,
            headerHeight = currentTopBarHeightDp,
            onBackClick = { navController.popBackStack() },
            actions = {
                IconButton(onClick = { equalizerViewModel.cycleViewMode() }) {
                    Icon(
                        imageVector = when (uiState.viewMode) {
                            EqualizerViewMode.SLIDERS -> Icons.Rounded.GraphicEq
                            EqualizerViewMode.GRAPH -> Icons.AutoMirrored.Rounded.ShowChart
                            EqualizerViewMode.HYBRID -> Icons.AutoMirrored.Rounded.ViewQuilt
                        },
                        contentDescription = stringResource(R.string.presentation_batch_d_eq_change_view_mode_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val isEnabled = uiState.isEnabled
                FilledIconToggleButton(
                    checked = isEnabled,
                    onCheckedChange = { equalizerViewModel.toggleEqualizer() },
                    shape = TerminalCornerShape,
                    colors = IconButtonDefaults.filledIconToggleButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.padding(end = OrpheusSpacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = if (isEnabled) {
                            stringResource(R.string.presentation_batch_d_eq_disable_cd)
                        } else {
                            stringResource(R.string.presentation_batch_d_eq_enable_cd)
                        }
                    )
                }
            }
        )
    }
}

/** A chip in the accent when selected, a quiet control otherwise; one row of them scrolls sideways. */
@Composable
private fun EqChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val container = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xxs),
        modifier = modifier
            .heightIn(min = 44.dp)
            .padding(vertical = 4.dp)
            .clip(TerminalCornerShape)
            .background(container)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = OrpheusSpacing.sm)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides contentColor
        ) {
            content()
        }
    }
}

@Composable
private fun PresetChipsRow(
    presets: ImmutableList<EqualizerPreset>,
    selectedPreset: EqualizerPreset,
    onPresetSelected: (EqualizerPreset) -> Unit,
    onEditClick: () -> Unit
) {
    val selectedIndex = remember(presets, selectedPreset) {
        if (selectedPreset.isCustom || selectedPreset.name == "custom") {
            presets.indexOfLast { it.name == "Custom" || it.name == "custom" }
        } else {
            presets.indexOfFirst { it.name == selectedPreset.name }.coerceAtLeast(0)
        }
    }.coerceAtLeast(0)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = OrpheusSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        presets.forEachIndexed { index, preset ->
            EqChip(selected = selectedIndex == index, onClick = { onPresetSelected(preset) }) {
                Text(text = preset.displayName, style = MaterialTheme.typography.labelMedium)
                if (preset.isCustom) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = stringResource(R.string.presentation_batch_d_eq_custom_preset_cd),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        IconButton(onClick = onEditClick) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.presentation_batch_d_eq_edit_presets_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun BandSlidersSection(
    bandLevels: ImmutableList<Int>,
    isEnabled: Boolean,
    currentPreset: EqualizerPreset,
    editingPresetName: String?,
    onBandLevelChanged: (Int, Int) -> Unit,
    viewMode: EqualizerViewMode,
    onSaveClick: () -> Unit,
    onUpdateClick: () -> Unit,
    onPresetsListClick: () -> Unit
) {
    val frequencies = remember { EqualizerPreset.BAND_FREQUENCIES.toImmutableList() }
    val isCustomOrSaved = editingPresetName != null || currentPreset.name == "custom" || currentPreset.isCustom
    val displayLabel = editingPresetName ?: currentPreset.displayName

    Column(modifier = Modifier.fillMaxWidth().padding(top = OrpheusSpacing.sm)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = OrpheusSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clickable(enabled = isCustomOrSaved, onClick = onPresetsListClick)
            ) {
                Text(
                    text = displayLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isCustomOrSaved) {
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = stringResource(R.string.presentation_batch_d_eq_presets_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (editingPresetName != null) {
                OrpheusTextButton(onClick = onUpdateClick) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(OrpheusSpacing.xxs))
                    Text(stringResource(R.string.presentation_batch_d_action_update), maxLines = 1)
                }
                OrpheusTextButton(onClick = onSaveClick) {
                    Text(stringResource(R.string.equalizer_action_save_new), maxLines = 1)
                }
            } else if (currentPreset.name == "custom") {
                OrpheusTextButton(onClick = onSaveClick) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(OrpheusSpacing.xxs))
                    Text(stringResource(R.string.action_save), maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(OrpheusSpacing.xs))

        when (viewMode) {
            EqualizerViewMode.GRAPH -> GraphBandSliders(
                bandLevels = bandLevels,
                isEnabled = isEnabled,
                frequencies = frequencies,
                onBandLevelChanged = onBandLevelChanged
            )
            EqualizerViewMode.HYBRID -> HybridBandSliders(
                bandLevels = bandLevels,
                isEnabled = isEnabled,
                frequencies = frequencies,
                onBandLevelChanged = onBandLevelChanged
            )
            EqualizerViewMode.SLIDERS -> {
                val pagerState = rememberPagerState(pageCount = { 2 })
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(264.dp)
                            .padding(horizontal = OrpheusSpacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val start = page * 5
                        val end = minOf(start + 5, bandLevels.size)
                        for (index in start until end) {
                            VerticalBandSlider(
                                frequency = frequencies.getOrElse(index) { "${index * 1000}Hz" },
                                level = bandLevels.getOrElse(index) { 0 },
                                isEnabled = isEnabled,
                                onLevelChanged = { newLevel -> onBandLevelChanged(index, newLevel) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = OrpheusSpacing.sm),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(pagerState.pageCount) { page ->
                        val current = pagerState.currentPage == page
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = if (current) 16.dp else 8.dp, height = 2.dp)
                                .background(
                                    if (current) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                        )
                    }
                }
            }
        }
    }
}

private fun signedDb(level: Int): String = if (level > 0) "+$level" else "$level"

@Composable
private fun GraphBandSliders(
    bandLevels: ImmutableList<Int>,
    isEnabled: Boolean,
    frequencies: ImmutableList<String>,
    onBandLevelChanged: (Int, Int) -> Unit
) {
    val curveColor = if (isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .padding(horizontal = OrpheusSpacing.xs)
    ) {
        // The curve sits behind the tracks and follows the same geometry as their handles.
        Canvas(modifier = Modifier.fillMaxSize().padding(top = 20.dp, bottom = 24.dp)) {
            if (bandLevels.isEmpty()) return@Canvas
            val widthPerBand = size.width / bandLevels.size
            val handleHalf = BandHandleTravelInset.toPx()
            val travel = size.height - handleHalf * 2f
            val points = bandLevels.mapIndexed { index, level ->
                val normalized = ((level - BandMinDb) / (BandMaxDb - BandMinDb)).coerceIn(0f, 1f)
                Offset(widthPerBand * index + widthPerBand / 2f, handleHalf + (1f - normalized) * travel)
            }
            val path = Path().apply { moveTo(points[0].x, points[0].y) }
            for (i in 0 until points.size - 1) {
                val p0 = points[maxOf(0, i - 1)]
                val p1 = points[i]
                val p2 = points[i + 1]
                val p3 = points[minOf(points.size - 1, i + 2)]
                path.cubicTo(
                    p1.x + (p2.x - p0.x) * 0.2f, p1.y + (p2.y - p0.y) * 0.2f,
                    p2.x - (p3.x - p1.x) * 0.2f, p2.y - (p3.y - p1.y) * 0.2f,
                    p2.x, p2.y
                )
            }
            drawPath(path, curveColor.copy(alpha = 0.6f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        }
        Row(modifier = Modifier.fillMaxSize()) {
            bandLevels.forEachIndexed { index, level ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    Text(
                        text = signedDb(level),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.height(20.dp)
                    )
                    CustomVerticalSlider(
                        value = level.toFloat(),
                        onValueChange = { onBandLevelChanged(index, it.roundToInt()) },
                        label = stringResource(R.string.ui_polish_5_eq_band_label, frequencies.getOrElse(index) { "" }),
                        enabled = isEnabled,
                        drawActive = false,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                    Text(
                        text = frequencies.getOrElse(index) { "" }.replace("Hz", ""),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.height(24.dp).padding(top = OrpheusSpacing.xxs)
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalBandSlider(
    frequency: String,
    level: Int,
    isEnabled: Boolean,
    onLevelChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxHeight()
    ) {
        Text(
            text = signedDb(level),
            style = MaterialTheme.typography.labelMedium,
            color = when {
                !isEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                level != 0 -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(OrpheusSpacing.xs))
        CustomVerticalSlider(
            value = level.toFloat(),
            onValueChange = { onLevelChanged(it.roundToInt()) },
            label = stringResource(R.string.ui_polish_5_eq_band_label, frequency),
            enabled = isEnabled,
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(OrpheusSpacing.xs))
        Text(
            text = frequency,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

private val BandHandleTravelInset = 6.dp

/**
 * A band as a thin vertical string: a hairline track, the stretch from 0 dB to the value in the accent
 * when [drawActive], and a short accent handle. The whole column is the touch area.
 */
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun CustomVerticalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    drawActive: Boolean = true,
    trackThickness: Dp = 2.dp,
) {
    val valueRange = BandMinDb..BandMaxDb
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current
    val insetPx = with(density) { BandHandleTravelInset.toPx() }

    val normalizedValue = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)

    var lastHapticValue by remember { mutableIntStateOf(value.roundToInt()) }
    var isInteracting by remember { mutableStateOf(false) }
    var dragNormalizedValue by remember { mutableFloatStateOf(normalizedValue) }

    LaunchedEffect(normalizedValue, isInteracting) {
        if (!isInteracting) {
            dragNormalizedValue = normalizedValue
        }
    }

    val accent = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val valueDescription = stringResource(R.string.ui_polish_5_eq_band_value, value.roundToInt())

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val heightPx = with(density) { maxHeight.toPx() }
        val travel = (heightPx - insetPx * 2f).coerceAtLeast(1f)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics {
                    contentDescription = label
                    stateDescription = valueDescription
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = value,
                        range = valueRange,
                        steps = (valueRange.endInclusive - valueRange.start).toInt() - 1
                    )
                    if (enabled) {
                        setProgress { requested ->
                            onValueChange(requested.coerceIn(valueRange.start, valueRange.endInclusive))
                            true
                        }
                    }
                }
                .pointerInput(enabled, travel, heightPx) {
                    if (!enabled) return@pointerInput
                    fun dispatchValue(touchY: Float, forceHaptic: Boolean = false) {
                        val relativeY = (touchY - insetPx).coerceIn(0f, travel)
                        val newNormalized = 1f - (relativeY / travel)
                        dragNormalizedValue = newNormalized
                        val newValue = valueRange.start + newNormalized * (valueRange.endInclusive - valueRange.start)
                        onValueChange(newValue)

                        val newInt = newValue.roundToInt()
                        if (forceHaptic || newInt != lastHapticValue) {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            lastHapticValue = newInt
                        }
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        view.parent?.requestDisallowInterceptTouchEvent(true)
                        isInteracting = true
                        down.consume()
                        dispatchValue(down.position.y, forceHaptic = true)

                        var activePointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val pointerChange = event.changes.firstOrNull { it.id == activePointerId }
                                ?: event.changes.firstOrNull { it.pressed }?.also { activePointerId = it.id }
                                ?: break

                            if (!pointerChange.pressed) {
                                pointerChange.consume()
                                break
                            }

                            if (pointerChange.position.y != pointerChange.previousPosition.y) {
                                pointerChange.consume()
                                dispatchValue(pointerChange.position.y)
                            }
                        }

                        isInteracting = false
                        view.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
        ) {
            val shown = if (isInteracting) dragNormalizedValue else normalizedValue
            val centerX = size.width / 2f
            val trackWidth = trackThickness.toPx()
            val handleY = insetPx + (1f - shown) * travel
            val zeroY = insetPx + 0.5f * travel

            drawLine(track, Offset(centerX, insetPx), Offset(centerX, size.height - insetPx), strokeWidth = trackWidth)
            drawLine(track, Offset(centerX - 6.dp.toPx(), zeroY), Offset(centerX + 6.dp.toPx(), zeroY), strokeWidth = 1.dp.toPx())
            if (drawActive) {
                drawLine(accent, Offset(centerX, zeroY), Offset(centerX, handleY), strokeWidth = trackWidth)
            }
            val handleWidth = 18.dp.toPx()
            val handleHeight = 4.dp.toPx()
            drawRect(
                color = accent,
                topLeft = Offset(centerX - handleWidth / 2f, handleY - handleHeight / 2f),
                size = Size(handleWidth, handleHeight)
            )
        }
    }
}

@Composable
private fun EffectControlsSection(
    bassBoostEnabled: Boolean,
    bassBoostStrength: Float,
    virtualizerEnabled: Boolean,
    virtualizerStrength: Float,
    loudnessEnabled: Boolean,
    loudnessStrength: Float,
    isBassBoostSupported: Boolean,
    isVirtualizerSupported: Boolean,
    isLoudnessEnhancerSupported: Boolean,
    isBassBoostDismissed: Boolean = false,
    isVirtualizerDismissed: Boolean = false,
    isLoudnessDismissed: Boolean = false,
    onBassBoostEnabledChange: (Boolean) -> Unit,
    onBassBoostStrengthChange: (Float) -> Unit,
    onVirtualizerEnabledChange: (Boolean) -> Unit,
    onVirtualizerStrengthChange: (Float) -> Unit,
    onLoudnessEnabledChange: (Boolean) -> Unit,
    onLoudnessStrengthChange: (Float) -> Unit,
    onDismissBassBoost: () -> Unit,
    onDismissVirtualizer: () -> Unit,
    onDismissLoudness: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.sm)) {
        EffectRowOrNotice(
            title = stringResource(R.string.presentation_batch_d_eq_bass_boost),
            supported = isBassBoostSupported,
            dismissed = isBassBoostDismissed,
            value = bassBoostStrength,
            isEnabled = bassBoostEnabled,
            onValueChange = onBassBoostStrengthChange,
            onEnabledChange = onBassBoostEnabledChange,
            onDismiss = onDismissBassBoost
        )
        EffectRowOrNotice(
            title = stringResource(R.string.presentation_batch_d_eq_virtualizer),
            supported = isVirtualizerSupported,
            dismissed = isVirtualizerDismissed,
            value = virtualizerStrength,
            isEnabled = virtualizerEnabled,
            onValueChange = onVirtualizerStrengthChange,
            onEnabledChange = onVirtualizerEnabledChange,
            onDismiss = onDismissVirtualizer
        )
        EffectRowOrNotice(
            title = stringResource(R.string.presentation_batch_d_eq_loudness),
            supported = isLoudnessEnhancerSupported,
            dismissed = isLoudnessDismissed,
            value = loudnessStrength,
            isEnabled = loudnessEnabled,
            onValueChange = onLoudnessStrengthChange,
            onEnabledChange = onLoudnessEnabledChange,
            onDismiss = onDismissLoudness
        )
    }
}

@Composable
private fun EffectRowOrNotice(
    title: String,
    supported: Boolean,
    dismissed: Boolean,
    value: Float,
    isEnabled: Boolean,
    onValueChange: (Float) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    when {
        supported -> EffectRow(title, value, 0f..1000f, isEnabled, onValueChange, onEnabledChange)
        !dismissed -> UnsupportedEffectRow(title, onDismiss)
    }
}

/** An effect: its name, how strong it is, a switch, and a thin slider beneath. */
@Composable
private fun EffectRow(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    isEnabled: Boolean,
    onValueChange: (Float) -> Unit,
    onEnabledChange: (Boolean) -> Unit
) {
    val percentage = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start) * 100).roundToInt()
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = OrpheusSpacing.xxs)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.ui_format_percent_d, percentage),
                style = MaterialTheme.typography.labelLarge,
                color = if (isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = OrpheusSpacing.sm)
            )
            OrpheusSwitch(checked = isEnabled, onCheckedChange = onEnabledChange)
        }
        OrpheusThinSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = isEnabled
        )
    }
}

@Composable
private fun UnsupportedEffectRow(
    title: String,
    onDismiss: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.presentation_batch_d_eq_effect_not_supported),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.dismiss),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VolumeControl(
    volume: Float,
    onVolumeChange: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var lastHapticValue by remember { mutableStateOf(volume) }

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = OrpheusSpacing.md)) {
        SettingsGroupHeading(stringResource(R.string.presentation_batch_d_eq_volume))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OrpheusThinSlider(
                value = volume,
                onValueChange = { newValue ->
                    val currentPercent = (newValue * 100).roundToInt()
                    val lastPercent = (lastHapticValue * 100).roundToInt()
                    if (currentPercent / 5 != lastPercent / 5) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        lastHapticValue = newValue
                    }
                    onVolumeChange(newValue)
                },
                modifier = Modifier.weight(1f)
            )
            Text(
                modifier = Modifier.width(48.dp),
                text = stringResource(R.string.ui_format_percent_d, (volume * 100).roundToInt()),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun HybridBandSliders(
    bandLevels: ImmutableList<Int>,
    isEnabled: Boolean,
    frequencies: ImmutableList<String>,
    onBandLevelChanged: (Int, Int) -> Unit
) {
    val bandBass = stringResource(R.string.presentation_batch_d_eq_band_bass)
    val bandLowMids = stringResource(R.string.presentation_batch_d_eq_band_low_mids)
    val bandHighMids = stringResource(R.string.presentation_batch_d_eq_band_high_mids)
    val bandTreble = stringResource(R.string.presentation_batch_d_eq_band_treble)
    val bandBassLow = stringResource(R.string.presentation_batch_d_eq_band_bass_low)
    val bandMidHigh = stringResource(R.string.presentation_batch_d_eq_band_mid_high)
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = OrpheusSpacing.md)) {
            Text(
                text = stringResource(R.string.presentation_batch_d_eq_frequency_response),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(modifier = Modifier.fillMaxWidth().height(168.dp).padding(top = OrpheusSpacing.xs)) {
                HybridFrequencyResponseGraph(bandLevels, isEnabled)
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val labels = if (bandLevels.size > 5) {
                        listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
                    } else {
                        listOf("60", "230", "910", "4k", "14k")
                    }
                    labels.forEach {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(OrpheusSpacing.sm))

        val itemsPerPage = 3
        val pageCount = (bandLevels.size + itemsPerPage - 1) / itemsPerPage
        val tabs = when (pageCount) {
            4 -> listOf(bandBass, bandLowMids, bandHighMids, bandTreble)
            2 -> listOf(bandBassLow, bandMidHigh)
            else -> (1..pageCount).map { context.getString(R.string.presentation_batch_d_eq_page_n, it) }
        }

        val pagerState = rememberPagerState(pageCount = { pageCount })
        val coroutineScope = rememberCoroutineScope()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = OrpheusSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)
        ) {
            tabs.forEachIndexed { index, title ->
                EqChip(
                    selected = pagerState.currentPage == index,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } }
                ) {
                    Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(OrpheusSpacing.sm))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) { page ->
            val start = page * itemsPerPage
            val end = minOf(start + itemsPerPage, bandLevels.size)
            Column(
                verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs),
                modifier = Modifier.fillMaxWidth().padding(horizontal = OrpheusSpacing.md)
            ) {
                for (index in start until end) {
                    HybridHorizontalSlider(
                        frequency = frequencies.getOrElse(index) { "" },
                        level = bandLevels[index],
                        isEnabled = isEnabled,
                        onLevelChanged = { onBandLevelChanged(index, it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HybridHorizontalSlider(
    frequency: String,
    level: Int,
    isEnabled: Boolean,
    onLevelChanged: (Int) -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    var lastHapticValue by remember { mutableIntStateOf(level) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.width(40.dp)) {
            Text(
                text = frequency.replace("Hz", ""),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.presentation_batch_d_eq_unit_hz),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OrpheusThinSlider(
            value = level.toFloat(),
            onValueChange = {
                val intVal = it.roundToInt()
                if (intVal != lastHapticValue) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    lastHapticValue = intVal
                }
                onLevelChanged(intVal)
            },
            valueRange = BandMinDb..BandMaxDb,
            enabled = isEnabled,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = signedDb(level) + " dB",
            style = MaterialTheme.typography.labelLarge,
            color = if (level != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(56.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun HybridFrequencyResponseGraph(
    bandLevels: ImmutableList<Int>,
    isEnabled: Boolean
) {
    val curveColor = if (isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val dotColor = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = Modifier.fillMaxSize()) {
        if (bandLevels.isEmpty()) return@Canvas
        val widthPerBand = size.width / bandLevels.size
        val trackHeight = size.height * 0.7f
        val topOffset = size.height * 0.08f

        fun yFor(level: Float): Float {
            val normalized = ((level - BandMinDb) / (BandMaxDb - BandMinDb)).coerceIn(0f, 1f)
            return topOffset + (1f - normalized) * trackHeight
        }

        listOf(-10f, -5f, 0f, 5f, 10f).forEach { lvl ->
            val y = yFor(lvl)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()), 0f)
            )
        }

        val points = bandLevels.mapIndexed { index, level ->
            Offset(widthPerBand * index + widthPerBand / 2f, yFor(level.toFloat()))
        }
        val path = Path().apply { moveTo(points[0].x, points[0].y) }
        for (i in 0 until points.size - 1) {
            val p0 = points[maxOf(0, i - 1)]
            val p1 = points[i]
            val p2 = points[i + 1]
            val p3 = points[minOf(points.size - 1, i + 2)]
            path.cubicTo(
                p1.x + (p2.x - p0.x) * 0.2f, p1.y + (p2.y - p0.y) * 0.2f,
                p2.x - (p3.x - p1.x) * 0.2f, p2.y - (p3.y - p1.y) * 0.2f,
                p2.x, p2.y
            )
        }
        drawPath(path, curveColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        val dot = 2.dp.toPx()
        points.forEach { point ->
            drawCircle(color = dotColor, radius = dot, center = point)
        }
    }
}
