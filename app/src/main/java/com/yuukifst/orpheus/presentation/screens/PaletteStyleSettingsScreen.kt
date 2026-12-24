package com.yuukifst.orpheus.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.preferences.AlbumArtColorAccuracy
import com.yuukifst.orpheus.data.preferences.AlbumArtPaletteStyle
import com.yuukifst.orpheus.presentation.components.MiniPlayerHeight
import com.yuukifst.orpheus.presentation.utils.collectSliceAsState
import com.yuukifst.orpheus.presentation.viewmodel.ColorSchemePair
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.presentation.viewmodel.SettingsViewModel
import com.yuukifst.orpheus.ui.theme.LocalOrpheusDarkTheme
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import com.yuukifst.orpheus.ui.theme.generateColorSchemeFromSeed
import kotlin.math.roundToInt

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaletteStyleSettingsScreen(
    playerViewModel: PlayerViewModel,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    onBackClick: () -> Unit
) {
    val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val currentSong by playerViewModel.stablePlayerState.collectSliceAsState { it.currentSong }
    val isDarkTheme = LocalOrpheusDarkTheme.current
    val albumSchemePair by playerViewModel.currentAlbumArtColorSchemePair.collectAsStateWithLifecycle()

    val baseScheme = MaterialTheme.colorScheme
    val albumScheme = remember(albumSchemePair, isDarkTheme, baseScheme) {
        albumSchemePair?.let { pair -> if (isDarkTheme) pair.dark else pair.light } ?: baseScheme
    }

    val isMiniPlayerVisible = currentSong != null
    val seedKey = currentSong?.albumArtUriString ?: currentSong?.id ?: "system"
    var seedColor by remember(seedKey) { mutableStateOf<Color?>(null) }

    LaunchedEffect(seedKey, albumSchemePair, baseScheme.primary) {
        if (currentSong == null) {
            seedColor = baseScheme.primary
        } else if (seedColor == null && albumSchemePair != null) {
            seedColor = albumScheme.primary
        }
    }

    val resolvedSeed = seedColor ?: if (currentSong != null) albumScheme.primary else baseScheme.primary

    val styleSchemes = remember(resolvedSeed, isDarkTheme) {
        AlbumArtPaletteStyle.entries.associateWith { style ->
            val pair = generateColorSchemeFromSeed(
                seedColor = resolvedSeed,
                paletteStyle = style
            )
            if (isDarkTheme) pair.dark else pair.light
        }
    }

    var pendingStyle by remember { mutableStateOf(uiState.albumArtPaletteStyle) }
    var pendingAccuracy by remember { mutableStateOf(uiState.albumArtColorAccuracy) }
    LaunchedEffect(uiState.albumArtPaletteStyle) {
        pendingStyle = uiState.albumArtPaletteStyle
    }
    LaunchedEffect(uiState.albumArtColorAccuracy) {
        pendingAccuracy = uiState.albumArtColorAccuracy
    }

    var previewSchemePair by remember(currentSong?.albumArtUriString) {
        mutableStateOf<ColorSchemePair?>(albumSchemePair)
    }
    LaunchedEffect(
        currentSong?.albumArtUriString,
        pendingStyle,
        pendingAccuracy,
        uiState.albumArtPaletteStyle,
        uiState.albumArtColorAccuracy,
        albumSchemePair
    ) {
        val artUriString = currentSong?.albumArtUriString
        if (artUriString.isNullOrBlank()) {
            previewSchemePair = albumSchemePair
            return@LaunchedEffect
        }

        val matchesApplied =
            pendingStyle == uiState.albumArtPaletteStyle &&
                pendingAccuracy == uiState.albumArtColorAccuracy
        previewSchemePair = if (matchesApplied && albumSchemePair != null) {
            albumSchemePair
        } else {
            settingsViewModel.getAlbumArtPalettePreview(
                uriString = artUriString,
                style = pendingStyle,
                accuracyLevel = pendingAccuracy
            ) ?: albumSchemePair
        }
    }

    val hasPendingChanges =
        pendingStyle != uiState.albumArtPaletteStyle ||
            pendingAccuracy != uiState.albumArtColorAccuracy
    val previewScheme = previewSchemePair?.let { pair ->
        if (isDarkTheme) pair.dark else pair.light
    } ?: styleSchemes[pendingStyle] ?: albumScheme
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentBottomPadding = bottomInset + if (isMiniPlayerVisible) MiniPlayerHeight + OrpheusSpacing.md else OrpheusSpacing.md

    // The whole screen is drawn in the palette being previewed, so every shared piece below shows it.
    MaterialTheme(colorScheme = previewScheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                PaletteStyleHeader(
                    onBackClick = onBackClick,
                    onApplyClick = {
                        settingsViewModel.setAlbumArtPaletteSettings(
                            style = pendingStyle,
                            accuracyLevel = pendingAccuracy
                        )
                    },
                    applyEnabled = hasPendingChanges
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = OrpheusSpacing.md)
            ) {
                PlayerPreview(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .fillMaxWidth(0.56f)
                        .padding(top = OrpheusSpacing.sm)
                )

                SettingsGroupHeading(stringResource(R.string.presentation_batch_f_palette_style_heading))
                Text(
                    text = stringResource(R.string.presentation_batch_f_palette_style_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = OrpheusSpacing.md)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
                ) {
                    AlbumArtPaletteStyle.entries.forEach { style ->
                        PaletteSwatch(
                            scheme = styleSchemes[style] ?: previewScheme,
                            label = albumArtPaletteStyleLabel(style),
                            selected = style == pendingStyle,
                            onClick = { pendingStyle = style },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text(
                    text = albumArtPaletteStyleLabel(pendingStyle),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = OrpheusSpacing.md)
                )
                Text(
                    text = albumArtPaletteStyleDescription(pendingStyle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                PaletteAccuracySlider(
                    value = pendingAccuracy,
                    hapticsEnabled = uiState.hapticsEnabled,
                    onValueChange = { pendingAccuracy = it }
                )

                Spacer(modifier = Modifier.height(contentBottomPadding))
            }
        }
    }
}

@Composable
private fun PaletteStyleHeader(
    onBackClick: () -> Unit,
    onApplyClick: () -> Unit,
    applyEnabled: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(start = OrpheusSpacing.xs, end = OrpheusSpacing.md, top = OrpheusSpacing.sm, bottom = OrpheusSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.presentation_batch_f_cd_close),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = stringResource(R.string.presentation_batch_f_colors_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.weight(1f).padding(start = OrpheusSpacing.xs)
        )
        OrpheusButton(onClick = onApplyClick, enabled = applyEnabled) {
            Text(stringResource(R.string.presentation_batch_f_apply))
        }
    }
}

/** A still sketch of the player in the previewed palette: artwork, two lines of text, the line and the play button. */
@Composable
private fun PlayerPreview(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(TerminalCornerShape)
                .background(colors.surfaceContainerHigh)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .height(12.dp)
                .clip(TerminalCornerShape)
                .background(colors.onSurface.copy(alpha = 0.6f))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.46f)
                .height(8.dp)
                .clip(TerminalCornerShape)
                .background(colors.onSurfaceVariant.copy(alpha = 0.5f))
        )
        Row(modifier = Modifier.fillMaxWidth().height(3.dp)) {
            Box(modifier = Modifier.weight(0.4f).fillMaxSize().background(colors.primary))
            Box(modifier = Modifier.weight(0.6f).fillMaxSize().background(colors.surfaceContainerHighest))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(16.dp).clip(TerminalCornerShape).background(colors.onSurfaceVariant))
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(colors.primary))
            Box(modifier = Modifier.size(16.dp).clip(TerminalCornerShape).background(colors.onSurfaceVariant))
        }
    }
}

/** One palette style as its four main colors; the chosen one is ringed in the accent. */
@Composable
private fun PaletteSwatch(
    scheme: androidx.compose.material3.ColorScheme,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ring = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(TerminalCornerShape)
            .border(2.dp, ring, TerminalCornerShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(if (selected) 5.dp else 0.dp)
            .clip(TerminalCornerShape)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(scheme.primary))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(scheme.secondary))
            }
            Row(modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(scheme.tertiary))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(scheme.surfaceContainerHighest))
            }
        }
    }
}

@Composable
private fun PaletteAccuracySlider(
    value: Int,
    hapticsEnabled: Boolean,
    onValueChange: (Int) -> Unit
) {
    val clampedValue = AlbumArtColorAccuracy.clamp(value)
    val hapticFeedback = LocalHapticFeedback.current
    var lastDispatchedValue by remember { mutableIntStateOf(clampedValue) }

    LaunchedEffect(clampedValue) {
        lastDispatchedValue = clampedValue
    }

    Column {
        SettingsGroupHeading(stringResource(R.string.presentation_batch_f_color_accuracy_title))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.presentation_batch_f_color_accuracy_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(OrpheusSpacing.md))
            Text(
                text = accuracySummaryText(clampedValue),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }

        OrpheusThinSlider(
            value = clampedValue.toFloat(),
            onValueChange = {
                val nextValue = AlbumArtColorAccuracy.clamp(it.roundToInt())
                if (nextValue == lastDispatchedValue) return@OrpheusThinSlider

                if (hapticsEnabled) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                lastDispatchedValue = nextValue
                onValueChange(nextValue)
            },
            valueRange = AlbumArtColorAccuracy.MIN.toFloat()..AlbumArtColorAccuracy.MAX.toFloat(),
            steps = AlbumArtColorAccuracy.STEPS,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.presentation_batch_f_accuracy_current),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.presentation_batch_f_accuracy_more_accurate),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun albumArtPaletteStyleDescription(style: AlbumArtPaletteStyle): String =
    stringResource(
        when (style) {
            AlbumArtPaletteStyle.TONAL_SPOT -> R.string.presentation_batch_f_palette_style_tonal_spot_desc
            AlbumArtPaletteStyle.VIBRANT -> R.string.presentation_batch_f_palette_style_vibrant_desc
            AlbumArtPaletteStyle.EXPRESSIVE -> R.string.presentation_batch_f_palette_style_expressive_desc
            AlbumArtPaletteStyle.FRUIT_SALAD -> R.string.presentation_batch_f_palette_style_fruit_salad_desc
        }
    )

@Composable
private fun albumArtPaletteStyleLabel(style: AlbumArtPaletteStyle): String =
    stringResource(
        when (style) {
            AlbumArtPaletteStyle.TONAL_SPOT -> R.string.presentation_batch_f_palette_label_tonal_spot
            AlbumArtPaletteStyle.VIBRANT -> R.string.presentation_batch_f_palette_label_vibrant
            AlbumArtPaletteStyle.EXPRESSIVE -> R.string.presentation_batch_f_palette_label_expressive
            AlbumArtPaletteStyle.FRUIT_SALAD -> R.string.presentation_batch_f_palette_label_fruit_salad
        }
    )

@Composable
private fun accuracySummaryText(value: Int): String {
    val clamped = AlbumArtColorAccuracy.clamp(value)
    return when {
        clamped == 0 -> stringResource(R.string.presentation_batch_f_accuracy_summary_current)
        clamped in 1..3 -> stringResource(R.string.presentation_batch_f_accuracy_summary_subtle, clamped)
        clamped in 4..7 -> stringResource(R.string.presentation_batch_f_accuracy_summary_balanced, clamped)
        else -> stringResource(R.string.presentation_batch_f_accuracy_summary_precise, clamped)
    }
}
