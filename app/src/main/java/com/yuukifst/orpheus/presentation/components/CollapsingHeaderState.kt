package com.yuukifst.orpheus.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
