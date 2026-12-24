package com.yuukifst.orpheus.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.ui.theme.FittedTitle
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusFilledIconButton
import com.yuukifst.orpheus.ui.theme.OrpheusFilledTonalButton
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusStatusBarStyle
import com.yuukifst.orpheus.ui.theme.rememberReduceMotion
import com.yuukifst.orpheus.utils.formatDuration
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
class CollapsingHeaderState(
    private val listState: LazyListState,
    private val scope: CoroutineScope,
    private val density: Density,
    private val minHeightPx: Float,
    private val maxHeightPx: Float,
) {
    private val heightPx = Animatable(maxHeightPx)

    val height: Dp get() = with(density) { heightPx.value.toDp() }

    val expandedOffsetPx: Int get() = (heightPx.value - minHeightPx).roundToInt()

    val collapseFraction: Float by derivedStateOf {
        1f - ((heightPx.value - minHeightPx) / (maxHeightPx - minHeightPx)).coerceIn(0f, 1f)
    }

    private val isListAtTop: Boolean
        get() = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val isScrollingDown = available.y < 0
            if (!isScrollingDown && !isListAtTop) return Offset.Zero

            val previousHeight = heightPx.value
            val newHeight = (previousHeight + available.y).coerceIn(minHeightPx, maxHeightPx)
            val consumed = newHeight - previousHeight
            if (consumed.roundToInt() != 0) {
                scope.launch { heightPx.snapTo(newHeight) }
            }
            return if (isScrollingDown && newHeight == minHeightPx) Offset.Zero else Offset(0f, consumed)
        }
    }

    fun settle() {
        val shouldExpand = isListAtTop && heightPx.value > (minHeightPx + maxHeightPx) / 2
        val target = if (shouldExpand) maxHeightPx else minHeightPx
        if (heightPx.value != target) {
            scope.launch { heightPx.animateTo(target, spring(stiffness = Spring.StiffnessMedium)) }
        }
    }
}

@Composable
fun rememberCollapsingHeaderState(listState: LazyListState, maxHeight: Dp): CollapsingHeaderState {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val minHeight = 64.dp + WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val state = remember(listState, density, minHeight, maxHeight) {
        with(density) { CollapsingHeaderState(listState, scope, this, minHeight.toPx(), maxHeight.toPx()) }
    }
    LaunchedEffect(state, listState.isScrollInProgress) {
        if (!listState.isScrollInProgress) state.settle()
    }
    return state
}

/*
 * Detail pages (album, artist, playlist, genre): the hero is the first item of the list and scrolls
 * away with it; a slim bar over the list turns solid once the big title has gone under it. The bar
 * flips on one derived boolean, so scrolling recomposes nothing until that moment.
 */

/** Height of an artwork hero, status bar included. */
val DetailHeroHeight = 330.dp

private val DetailBarHeight = 64.dp

/** True once the hero's title has scrolled under the slim bar. */
@Composable
fun rememberDetailHeroCollapsed(listState: LazyListState, hasArtwork: Boolean): State<Boolean> {
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val threshold = if (hasArtwork) DetailHeroHeight - DetailBarHeight - statusBar - 24.dp else 48.dp
    val thresholdPx = with(LocalDensity.current) { threshold.coerceAtLeast(1.dp).toPx() }
    return remember(listState, thresholdPx) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > thresholdPx
        }
    }
}

/** Bottom padding that keeps the last row clear of the mini player and the navigation bar. */
@Composable
fun detailListBottomPadding(): Dp =
    MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + OrpheusSpacing.md

/**
 * The page's hero: artwork bled to the edges and faded into the page, the fitted name over the fade,
 * one quiet detail line and the Play / Shuffle row. Without [artwork] the name stands alone under the bar.
 */
@Composable
fun DetailHero(
    title: String,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    playEnabled: Boolean = true,
    artwork: (@Composable BoxScope.() -> Unit)? = null,
    details: @Composable () -> Unit = {},
) {
    Column(modifier.fillMaxWidth()) {
        if (artwork != null) {
            val page = MaterialTheme.colorScheme.surface
            val fade = remember(page) {
                Brush.verticalGradient(
                    0f to page.copy(alpha = 0.6f),
                    0.22f to Color.Transparent,
                    0.45f to Color.Transparent,
                    1f to page,
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(DetailHeroHeight)
                    .clipToBounds()
            ) {
                artwork()
                Spacer(Modifier.matchParentSize().background(fade))
                FittedTitle(
                    text = title,
                    maxSize = 78.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = OrpheusSpacing.md)
                )
            }
        } else {
            Spacer(Modifier.statusBarsPadding().height(DetailBarHeight))
            FittedTitle(
                text = title,
                maxSize = 78.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OrpheusSpacing.md)
            )
        }
        Box(Modifier.padding(start = OrpheusSpacing.md, end = OrpheusSpacing.md, top = OrpheusSpacing.xxs)) {
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
                LocalTextStyle provides MaterialTheme.typography.bodyMedium,
            ) { details() }
        }
        DetailPlayShuffleRow(
            onPlay = onPlay,
            onShuffle = onShuffle,
            enabled = playEnabled,
            modifier = Modifier.padding(
                start = OrpheusSpacing.md,
                end = OrpheusSpacing.md,
                top = OrpheusSpacing.md,
                bottom = OrpheusSpacing.sm,
            )
        )
    }
}

@Composable
fun DetailPlayShuffleRow(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)) {
        OrpheusButton(
            onClick = onPlay,
            enabled = enabled,
            elevation = null,
            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(OrpheusSpacing.xs))
            Text(stringResource(R.string.play_playback), style = MaterialTheme.typography.labelLarge)
        }
        OrpheusFilledTonalButton(
            onClick = onShuffle,
            enabled = enabled,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
        ) {
            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(OrpheusSpacing.xs))
            Text(stringResource(R.string.shortcut_shuffle_short), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * The bar over a detail page: back and [actions] always, and once [collapsed] a solid page color,
 * the name in titleLarge and a play button. The fade runs only when [collapsed] flips.
 */
@Composable
fun DetailTopBar(
    title: String,
    collapsed: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onPlay: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val page = MaterialTheme.colorScheme.surface
    OrpheusStatusBarStyle(color = page)
    val reduceMotion = rememberReduceMotion()
    val shown = animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = if (reduceMotion) snap<Float>() else if (collapsed) OrpheusMotion.openTween() else OrpheusMotion.closeTween(),
        label = "detailBar"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { drawRect(page.copy(alpha = shown.value)) }
            .statusBarsPadding()
            .height(DetailBarHeight)
            .padding(horizontal = OrpheusSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.auth_cd_back))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = OrpheusSpacing.xxs)
                .graphicsLayer { alpha = shown.value }
                .then(if (collapsed) Modifier else Modifier.clearAndSetSemantics { })
        )
        actions()
        if (onPlay != null && collapsed) {
            OrpheusFilledIconButton(
                onClick = onPlay,
                shape = CircleShape,
                modifier = Modifier
                    .padding(end = OrpheusSpacing.xxs)
                    .graphicsLayer { alpha = shown.value }
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.cd_play))
            }
        }
    }
}

/**
 * A compact 48 dp track row: number lane, title, duration and more. The playing track wears the accent
 * over the playing-row tint.
 */
@Composable
fun DetailTrackRow(
    number: Int,
    title: String,
    durationMs: Long,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    val tint = remember(accent) { Brush.horizontalGradient(listOf(accent.copy(alpha = 0.12f), Color.Transparent)) }
    val quiet = if (isCurrent) accent else colors.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (isCurrent) Modifier.background(tint) else Modifier)
            .clickable(onClick = onClick)
            .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = quiet,
            maxLines = 1,
            modifier = Modifier.width(28.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isCurrent) accent else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = OrpheusSpacing.sm)
        )
        Text(
            text = formatDuration(durationMs),
            style = MaterialTheme.typography.labelMedium,
            color = quiet,
            maxLines = 1,
        )
        IconButton(onClick = onMoreClick) {
            Icon(
                Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.presentation_batch_e_more_options_for_song, title),
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
