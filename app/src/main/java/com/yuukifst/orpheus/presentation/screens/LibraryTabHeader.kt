package com.yuukifst.orpheus.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.LibraryTabId
import com.yuukifst.orpheus.data.model.toLibraryTabIdOrNull
import com.yuukifst.orpheus.ui.theme.OrpheusButtonShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.rememberReduceMotion
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import java.util.Locale
import kotlin.math.abs

/** "OFFLINE" to "Offline": the tab names read in sentence case. */
internal fun LibraryTabId.displayTitle(): String =
    title.lowercase(Locale.getDefault()).replaceFirstChar { it.titlecase(Locale.getDefault()) }

/**
 * The library's title line: the tab names themselves in the theme's voice, scrolling sideways,
 * with Settings fixed at the right. In compact navigation only the current name shows and opens the tab sheet.
 */
@Composable
internal fun LibraryTabHeader(
    tabs: ImmutableList<String>,
    selectedTabIndex: Int,
    pagerState: PagerState,
    isCompactNavigation: Boolean,
    onTabClick: (Int) -> Unit,
    onEditTabsClick: () -> Unit,
    onOpenTabSwitcher: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(end = OrpheusSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (isCompactNavigation) {
                val currentTab = tabs.getOrNull(selectedTabIndex)?.toLibraryTabIdOrNull() ?: LibraryTabId.SONGS
                CompactTabTitle(title = currentTab.displayTitle(), onClick = onOpenTabSwitcher)
            } else {
                ScrollingTabNames(
                    tabs = tabs,
                    selectedTabIndex = selectedTabIndex,
                    pagerState = pagerState,
                    onTabClick = onTabClick,
                    onEditTabsClick = onEditTabsClick
                )
            }
        }
        IconButton(onClick = onSettingsClick, modifier = Modifier.size(44.dp)) {
            Icon(
                painter = painterResource(R.drawable.rounded_settings_24),
                contentDescription = stringResource(R.string.presentation_batch_d_open_settings_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CompactTabTitle(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(start = OrpheusSpacing.xs)
            .clip(OrpheusButtonShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = OrpheusSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(modifier = Modifier.width(OrpheusSpacing.xxs))
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = stringResource(R.string.presentation_batch_d_expand_tab_menu_cd),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ScrollingTabNames(
    tabs: ImmutableList<String>,
    selectedTabIndex: Int,
    pagerState: PagerState,
    onTabClick: (Int) -> Unit,
    onEditTabsClick: () -> Unit,
) {
    val scrollState = rememberScrollState()
    val tabStarts = remember(tabs) { mutableStateMapOf<Int, Int>() }
    val reduceMotion = rememberReduceMotion()
    val edgePx = with(LocalDensity.current) { OrpheusSpacing.xs.roundToPx() }
    var hasPlacedSelection by remember { mutableStateOf(false) }

    // The selected name moves to the left edge so the next one stays in sight to its right.
    LaunchedEffect(selectedTabIndex, tabs) {
        val start = snapshotFlow { tabStarts[selectedTabIndex] }.filterNotNull().first()
        val target = (start - edgePx).coerceAtLeast(0)
        if (!hasPlacedSelection || reduceMotion) {
            scrollState.scrollTo(target)
            hasPlacedSelection = true
        } else {
            scrollState.animateScrollTo(target)
        }
    }

    val selectedColor = MaterialTheme.colorScheme.onSurface
    val quietColor = MaterialTheme.colorScheme.onSurfaceVariant
    val nameStyle = MaterialTheme.typography.headlineLarge

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val fadeStart = if (scrollState.canScrollBackward) 0.06f else 0f
                val fadeEnd = if (scrollState.canScrollForward) 0.82f else 1f
                if (fadeStart > 0f || fadeEnd < 1f) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0f to if (fadeStart > 0f) Color.Transparent else Color.Black,
                            fadeStart to Color.Black,
                            fadeEnd to Color.Black,
                            1f to if (fadeEnd < 1f) Color.Transparent else Color.Black
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
            }
            .horizontalScroll(scrollState)
            .padding(start = OrpheusSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { index, rawId ->
            val tabId = rawId.toLibraryTabIdOrNull() ?: LibraryTabId.SONGS
            BasicText(
                text = tabId.displayTitle(),
                style = nameStyle,
                maxLines = 1,
                softWrap = false,
                // Read at draw time: a swipe repaints the names without recomposing the header.
                color = {
                    val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
                    lerp(quietColor, selectedColor, (1f - abs(position - index)).coerceIn(0f, 1f))
                },
                modifier = Modifier
                    .onPlaced { tabStarts[index] = it.positionInParent().x.toInt() }
                    .heightIn(min = 48.dp)
                    .clip(OrpheusButtonShape)
                    .semantics { selected = index == selectedTabIndex }
                    .clickable(role = Role.Tab) { onTabClick(index) }
                    .padding(horizontal = OrpheusSpacing.xs)
                    .wrapContentHeight()
            )
        }
        IconButton(onClick = onEditTabsClick, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.presentation_batch_d_reorder_tabs_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(OrpheusSpacing.lg))
    }
}
