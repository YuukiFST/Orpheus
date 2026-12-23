package com.yuukifst.orpheus.presentation.components.subcomps

import androidx.compose.animation.core.LinearEasing
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun PlayingEqIcon(
    modifier: Modifier = Modifier,
    color: Color,
    isPlaying: Boolean = true
) {
    val fullRotation = (2f * PI).toFloat()
    val phaseAnim = remember { Animatable(0f) }
    val wanderAnim = remember { Animatable(0f) }

    LaunchedEffect(isPlaying, 3600) {
        if (!isPlaying) return@LaunchedEffect
        while (isActive) {
            val start = (phaseAnim.value % fullRotation).let { if (it < 0f) it + fullRotation else it }
            phaseAnim.snapTo(start)
            phaseAnim.animateTo(
                targetValue = start + fullRotation,
                animationSpec = tween(durationMillis = 3600, easing = LinearEasing)
            )
        }
    }

    LaunchedEffect(isPlaying, 12000) {
        if (!isPlaying) return@LaunchedEffect
        while (isActive) {
            val start = (wanderAnim.value % fullRotation).let { if (it < 0f) it + fullRotation else it }
            wanderAnim.snapTo(start)
            wanderAnim.animateTo(
                targetValue = start + fullRotation,
                animationSpec = tween(durationMillis = 12000, easing = LinearEasing)
            )
        }
    }

    val activity by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = OrpheusMotion.DurationQuick, easing = OrpheusMotion.EaseSmoothOut),
        label = "activity"
    )

    val speeds = remember(3) { List(3) { (it + 1).toFloat() } }
    val shifts = remember(3) { List(3) { i -> i * 0.9f } }

    Canvas(modifier = modifier) {
        val phase = phaseAnim.value
        val wander = wanderAnim.value
        val w = size.width
        val h = size.height

        val tentativeBarW = w / (3 + (3 - 1) * (1f + 0.30f))
        val gap = tentativeBarW * 0.30f
        val barW = tentativeBarW

        repeat(3) { i ->
            val slowShift = 0.6f * sin(wander + i * 0.4f)
            val slowAmp   = 0.85f + 0.15f * sin(wander * 0.5f + 1.1f + i * 0.3f)

            val v = (sin(phase * speeds[i] + shifts[i] + slowShift) * slowAmp + 1f) * 0.5f

            val eased = v * v * (3 - 2 * v)

            val fracBars = 0.28f + (1.0f - 0.28f) * eased
            val barH = h * fracBars

            val dotH = barW

            val blendedH = dotH + (barH - dotH) * activity

            val top = (h - blendedH) / 2f
            val left = i * (barW + gap)

            drawRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(barW, blendedH)
            )
        }
    }
}
