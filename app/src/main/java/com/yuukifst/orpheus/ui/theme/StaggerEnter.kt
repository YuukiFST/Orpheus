package com.yuukifst.orpheus.ui.theme

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

fun Modifier.staggerEnter(
    index: Int,
): Modifier = composed {
    if (index > 7 || rememberReduceMotion()) return@composed this
    var shown by rememberSaveable(index) { mutableStateOf(false) }
    LaunchedEffect(index) {
        delay((index.coerceAtMost(7) * OrpheusMotion.DurationStagger).toLong())
        shown = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(OrpheusMotion.DurationFast, easing = OrpheusMotion.EaseSmoothOut),
        label = "staggerAlpha"
    )
    val offsetY by animateDpAsState(
        targetValue = if (shown) 0.dp else OrpheusMotion.DistanceBase,
        animationSpec = tween(OrpheusMotion.DurationFast, easing = OrpheusMotion.EaseSmoothOut),
        label = "staggerOffset"
    )
    graphicsLayer {
        this.alpha = alpha
        translationY = offsetY.toPx()
    }
}
