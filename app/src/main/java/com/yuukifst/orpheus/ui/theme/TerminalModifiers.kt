package com.yuukifst.orpheus.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Modifier.terminalBorder(
    width: Dp = 1.dp,
    color: Color = MaterialTheme.colorScheme.outline
): Modifier {
    if (!LocalTerminalChrome.current) return this
    return border(width = width, color = color, shape = TerminalCornerShape)
}

fun Modifier.phosphorGlow(
    color: Color = Color.Unspecified,
    alpha: Float = 0.22f,
): Modifier = composed {
    if (!LocalTerminalChrome.current) return@composed this
    val glowColor = if (color == Color.Unspecified) MaterialTheme.colorScheme.primary else color
    drawBehind {
        val layerStep = 2.dp.toPx()
        repeat(2) { index ->
            val inset = layerStep * (index + 1)
            drawRect(
                color = glowColor.copy(alpha = 0.22f / (index + 1)),
                topLeft = Offset(-inset, -inset),
                size = androidx.compose.ui.geometry.Size(
                    width = size.width + inset * 2,
                    height = size.height + inset * 2
                )
            )
        }
    }
}

fun Modifier.terminalPressScale(
    interactionSource: MutableInteractionSource,
): Modifier = composed {
    if (!LocalTerminalChrome.current) return@composed this
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = if (pressed) {
            tween(OrpheusMotion.DurationMicro, easing = OrpheusMotion.EaseSmoothOut)
        } else {
            tween(OrpheusMotion.DurationQuick, easing = OrpheusMotion.EaseSmoothOut)
        },
        label = "terminalPressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun Modifier.terminalAccentLine(
    position: TerminalLinePosition = TerminalLinePosition.Top,
    color: Color = MaterialTheme.colorScheme.primary,
): Modifier {
    if (!LocalTerminalChrome.current) return this
    return drawBehind {
        val stroke = 1.dp.toPx()
        when (position) {
            TerminalLinePosition.Top -> {
                drawRect(color = color, size = androidx.compose.ui.geometry.Size(size.width, stroke))
                drawRect(
                    color = color.copy(alpha = 0.35f),
                    topLeft = Offset(0f, stroke),
                    size = androidx.compose.ui.geometry.Size(size.width, stroke * 2)
                )
            }
            TerminalLinePosition.Bottom -> {
                drawRect(
                    color = color,
                    topLeft = Offset(0f, size.height - stroke),
                    size = androidx.compose.ui.geometry.Size(size.width, stroke)
                )
                drawRect(
                    color = color.copy(alpha = 0.35f),
                    topLeft = Offset(0f, size.height - stroke * 3),
                    size = androidx.compose.ui.geometry.Size(size.width, stroke * 2)
                )
            }
        }
    }
}

enum class TerminalLinePosition {
    Top,
    Bottom
}
