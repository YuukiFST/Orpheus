package com.yuukifst.orpheus.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.rememberReduceMotion

@Composable
fun ShimmerBox(modifier: Modifier = Modifier) {
    val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    if (rememberReduceMotion()) {
        Box(modifier = modifier.background(baseColor))
        return
    }
    val phosphor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val highlightColor = MaterialTheme.colorScheme.surfaceContainerHighest

    val shimmerColors = listOf(
        baseColor,
        phosphor,
        highlightColor,
        phosphor,
        baseColor,
    )

    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = OrpheusMotion.DurationSlow,
                easing = LinearEasing
            ),
        ),
        label = "shimmerTranslate"
    )

    // Read the animated value in the draw phase so a frame redraws without recomposing.
    Box(
        modifier = modifier.drawBehind {
            val x = translateAnim.value
            drawRect(Brush.linearGradient(shimmerColors, start = Offset.Zero, end = Offset(x, x)))
        }
    )
}
