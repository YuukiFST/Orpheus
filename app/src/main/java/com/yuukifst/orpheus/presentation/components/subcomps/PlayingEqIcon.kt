package com.yuukifst.orpheus.presentation.components.subcomps

import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.sin

private const val NANOS_PER_MILLI = 1_000_000L
private const val PHASE_MILLIS = 3_600L
private const val WANDER_MILLIS = 12_000L

@Composable
fun PlayingEqIcon(
    modifier: Modifier = Modifier,
    color: Color,
    isPlaying: Boolean = true
) {
    val fullRotation = (2f * PI).toFloat()
    val elapsedMillis = remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying || coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        val startNanos = withFrameNanos { it } - elapsedMillis.longValue * NANOS_PER_MILLI
        while (isActive) {
            withFrameNanos { elapsedMillis.longValue = (it - startNanos) / NANOS_PER_MILLI }
        }
    }

    val activity by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = OrpheusMotion.DurationQuick, easing = OrpheusMotion.EaseSmoothOut),
        label = "activity"
    )

    val speeds = remember(3) { List(3) { (it + 1).toFloat() } }
    val shifts = remember(3) { List(3) { i -> i * 0.9f } }

    // Its own layer: a frame re-records these three rects only, not the row around them
    // (surface, border, artwork, text), and the redrawn area is just the icon.
    Canvas(modifier = modifier.graphicsLayer {}) {
        val elapsed = elapsedMillis.longValue
        val phase = fullRotation * (elapsed % PHASE_MILLIS) / PHASE_MILLIS
        // The bars also read half of this angle, so it wraps after two turns.
        val wander = fullRotation * (elapsed % (2 * WANDER_MILLIS)) / WANDER_MILLIS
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
