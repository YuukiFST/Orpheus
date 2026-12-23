package com.yuukifst.orpheus.presentation.components.subcomps

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.sp

@Composable
fun AutoSizingTextToFill(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    maxFontSizeLimit: TextUnit = 100.sp
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    var currentFontSize by remember { mutableStateOf(8.sp) }
    var readyToDraw by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier) {
        val maxWidthPx = with(density) { maxWidth.toPx() }.toInt()
        val maxHeightPx = with(density) { maxHeight.toPx() }.toInt()

        LaunchedEffect(text, style, 8.sp, maxFontSizeLimit, 1.2f, maxWidthPx, maxHeightPx) {
            readyToDraw = false
            var bestFitFontSize = 8.sp

            var lowerBoundSp = 8.sp.value
            var upperBoundSp = maxFontSizeLimit.value.coerceAtLeast(8.sp.value)

            if (lowerBoundSp > upperBoundSp + 0.01f) {
                currentFontSize = 8.sp
                readyToDraw = true
                return@LaunchedEffect
            }

            val minFontEffectiveLineHeight = 8.sp * 1.2f
            val minFontEffectiveStyle = style.copy(
                fontSize = 8.sp,
                lineHeight = minFontEffectiveLineHeight
            )
            val minFontLayoutResult = textMeasurer.measure(
                text = AnnotatedString(text),
                style = minFontEffectiveStyle,
                overflow = TextOverflow.Clip,
                softWrap = true,
                maxLines = Int.MAX_VALUE,
                constraints = Constraints(
                    maxWidth = maxWidthPx.coerceAtLeast(0),
                    maxHeight = maxHeightPx.coerceAtLeast(0)
                )
            )

            if (minFontLayoutResult.hasVisualOverflow) {
                currentFontSize = 8.sp
                readyToDraw = true
                return@LaunchedEffect
            } else {
                bestFitFontSize = 8.sp
            }

            repeat(15) {
                if (upperBoundSp - lowerBoundSp < 0.1f) {
                    currentFontSize = bestFitFontSize
                    readyToDraw = true
                    return@LaunchedEffect
                }

                val midSp = (lowerBoundSp + upperBoundSp) / 2f
                val candidateFontSize = midSp.sp

                if (candidateFontSize.value < bestFitFontSize.value && candidateFontSize.value < midSp) {
                    lowerBoundSp = midSp + 0.01f
                    return@repeat
                }

                val currentEffectiveLineHeight = candidateFontSize * 1.2f
                val candidateStyle = style.copy(
                    fontSize = candidateFontSize,
                    lineHeight = currentEffectiveLineHeight
                )

                val layoutResult = textMeasurer.measure(
                    text = AnnotatedString(text),
                    style = candidateStyle,
                    overflow = TextOverflow.Clip,
                    softWrap = true,
                    maxLines = Int.MAX_VALUE,
                    constraints = Constraints(
                        maxWidth = maxWidthPx.coerceAtLeast(0),
                        maxHeight = maxHeightPx.coerceAtLeast(0)
                    )
                )

                if (layoutResult.hasVisualOverflow) {
                    upperBoundSp = midSp - 0.01f
                } else {
                    bestFitFontSize = candidateFontSize
                    lowerBoundSp = midSp + 0.01f
                }
            }

            currentFontSize = bestFitFontSize
            readyToDraw = true
        }

        if (readyToDraw) {
            val finalEffectiveLineHeight = currentFontSize * 1.2f
            Text(
                text = text,
                modifier = Modifier,
                style = style.copy(
                    fontSize = currentFontSize,
                    lineHeight = finalEffectiveLineHeight
                ),
                fontFamily = null,
                fontWeight = fontWeight,
                overflow = TextOverflow.Ellipsis,
                softWrap = true,
                maxLines = Int.MAX_VALUE
            )
        }
    }
}