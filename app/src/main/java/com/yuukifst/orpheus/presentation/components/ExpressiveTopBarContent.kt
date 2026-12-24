package com.yuukifst.orpheus.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt

/**
 * The title of a collapsing header: [titleStyle] at the bottom-left when expanded, shrunk to titleLarge
 * and centered in the slim bar when collapsed. The shrink is a scale, so the type keeps its voice.
 * [titleScaleRange], [titleFontSizeRange] and [titleMinWidthAxis] are kept for existing callers.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun ExpressiveTopBarContent(
    title: String,
    collapseFraction: Float,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    collapsedTitleStartPadding: Dp = 56.dp,
    expandedTitleStartPadding: Dp = 16.dp,
    collapsedTitleEndPadding: Dp = 24.dp,
    expandedTitleEndPadding: Dp = 24.dp,
    containerHeightRange: Pair<Dp, Dp> = 88.dp to 56.dp,
    titleStyle: TextStyle = MaterialTheme.typography.headlineLarge,
    titleScaleRange: Pair<Float, Float> = 1.2f to 0.8f,
    titleFontSizeRange: Pair<TextUnit, TextUnit>? = null,
    maxLines: Int = 2,
    expandedSubtitleMaxLines: Int = 1,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    fadeSubtitleOnCollapse: Boolean = true,
    titleMinWidthAxis: Float = 78f,
    supportingContent: (@Composable () -> Unit)? = null
) {
    val fraction = collapseFraction.coerceIn(0f, 1f)
    val collapsedSize = MaterialTheme.typography.titleLarge.fontSize
    val expandedSize = titleStyle.fontSize
    val endScale = if (expandedSize.isSp && collapsedSize.isSp && expandedSize.value > 0f) {
        (collapsedSize.value / expandedSize.value).coerceAtMost(1f)
    } else 1f
    val scale = lerp(1f, endScale, fraction)
    val expandedAlpha = 1f - (fraction * 2f).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(BiasAlignment(horizontalBias = -1f, verticalBias = 1f - fraction))
                .padding(
                    start = lerp(expandedTitleStartPadding, collapsedTitleStartPadding, fraction),
                    end = lerp(expandedTitleEndPadding, collapsedTitleEndPadding, fraction),
                    bottom = lerp(12.dp, 0.dp, fraction)
                )
        ) {
            Text(
                text = title,
                style = titleStyle,
                color = contentColor,
                maxLines = if (fraction < 0.5f) maxLines else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.scaledToFit(scale)
            )
            if (!subtitle.isNullOrEmpty() && (!fadeSubtitleOnCollapse || expandedAlpha > 0f)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = subtitleColor,
                    maxLines = if (fraction < 0.5f) expandedSubtitleMaxLines else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer {
                        alpha = if (fadeSubtitleOnCollapse) expandedAlpha else 1f
                    }
                )
            }
            if (supportingContent != null && expandedAlpha > 0f) {
                Box(modifier = Modifier.graphicsLayer { alpha = expandedAlpha }) {
                    supportingContent()
                }
            }
        }
    }
}

/** Lays the content out at its full size in 1/[scale] of the room, then draws it scaled from the start edge. */
private fun Modifier.scaledToFit(scale: Float): Modifier = layout { measurable, constraints ->
    val room = if (constraints.hasBoundedWidth) (constraints.maxWidth / scale).roundToInt() else constraints.maxWidth
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = room))
    val width = (placeable.width * scale).roundToInt()
    val height = (placeable.height * scale).roundToInt()
    layout(width, height) {
        placeable.placeWithLayer(0, (height - placeable.height) / 2) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0.5f)
        }
    }
}
