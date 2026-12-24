package com.yuukifst.orpheus.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.ui.theme.LocalOrpheusLook
import com.yuukifst.orpheus.ui.theme.SeekStyle
import com.yuukifst.orpheus.ui.theme.rememberReduceMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

private const val TWO_PI = (2 * PI).toFloat()
private const val PLUCK_MS = 1_100

/**
 * The line of a song: the played part moves in the theme's own way, the rest lies still.
 * [swing] is 0 for a line at rest and 1 for a playing one, [seconds] drives the motion and
 * [reach] is how far from the center the line may go.
 */
internal fun DrawScope.drawSeekLine(
    style: SeekStyle,
    path: Path,
    start: Float,
    head: Float,
    end: Float,
    reach: Float,
    swing: Float,
    seconds: Float,
    playedWidth: Float,
    played: Color,
    rest: Color,
) {
    val y = size.height / 2f
    if (end > head) {
        drawLine(rest, Offset(head, y), Offset(end, y), strokeWidth = playedWidth * 0.6f, cap = StrokeCap.Butt)
    }
    val length = head - start
    if (length <= 0f) return
    when (style) {
        SeekStyle.SPARK ->
            drawRect(played, Offset(start, y - playedWidth), Size(length, playedWidth * 2f))

        SeekStyle.STEPS -> {
            val pitch = playedWidth * 2.4f
            val barWidth = playedWidth * 1.4f
            val tick = floor(seconds * 6f)
            repeat((length / pitch).toInt()) { i ->
                val level = abs(sin(i * 1.7f + i * i * 0.13f + tick * 0.6f))
                val height = playedWidth * 1.4f + (reach * 2f - playedWidth * 1.4f) * level * swing
                drawRect(played, Offset(start + i * pitch, y - height / 2f), Size(barWidth, height))
            }
        }

        SeekStyle.STRING, SeekStyle.WATER -> {
            if (swing <= 0.01f) {
                drawLine(played, Offset(start, y), Offset(head, y), strokeWidth = playedWidth, cap = StrokeCap.Round)
                return
            }
            path.rewind()
            val step = 2.dp.toPx()
            // A string is fixed at both ends and swings in place; water travels toward the head.
            val waves = if (style == SeekStyle.STRING) (length / 44.dp.toPx()).coerceIn(1f, 9f) else 0f
            val beat = cos(seconds * 9f)
            val waterLength = 84.dp.toPx()
            val settle = 24.dp.toPx()
            var x = 0f
            while (true) {
                val at = min(x, length)
                val offset = if (style == SeekStyle.STRING) {
                    val u = at / length
                    sin(PI.toFloat() * u) * sin(u * waves * TWO_PI) * beat
                } else {
                    sin(at / waterLength * TWO_PI - seconds * 3f) * 0.7f * min(1f, (length - at) / settle)
                }
                if (x == 0f) path.moveTo(start, y + offset * reach * swing) else path.lineTo(start + at, y + offset * reach * swing)
                if (at >= length) break
                x += step
            }
            drawPath(path, played, style = Stroke(width = playedWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/**
 * Progress along the top of the mini player. It vibrates for a second when the song changes or
 * playback starts, then lies still, so it costs no frames while music plays.
 */
@Composable
internal fun PluckedProgressLine(
    progress: () -> Float,
    pluckKey: Any?,
    played: Color,
    rest: Color,
    modifier: Modifier = Modifier,
) {
    val style = LocalOrpheusLook.current.seekStyle
    val reduceMotion = rememberReduceMotion()
    val path = remember { Path() }
    val pluck = remember { Animatable(1f) }
    var lastKey by remember { mutableStateOf(pluckKey) }
    LaunchedEffect(pluckKey) {
        if (pluckKey == lastKey || reduceMotion) return@LaunchedEffect
        lastKey = pluckKey
        pluck.snapTo(0f)
        pluck.animateTo(1f, tween(PLUCK_MS, easing = LinearEasing))
    }
    Canvas(modifier) {
        val time = pluck.value
        val head = size.width * progress().coerceIn(0f, 1f)
        drawSeekLine(
            style = style,
            path = path,
            start = 0f,
            head = head,
            end = size.width,
            reach = size.height / 2f - 1.dp.toPx(),
            swing = (1f - time) * (1f - time),
            seconds = time * PLUCK_MS / 1000f * 3f,
            playedWidth = 2.dp.toPx(),
            played = played,
            rest = rest,
        )
    }
}
