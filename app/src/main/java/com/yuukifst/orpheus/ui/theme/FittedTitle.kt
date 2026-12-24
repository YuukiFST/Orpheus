package com.yuukifst.orpheus.ui.theme

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * A title cut to its line: the font widens for a short name and narrows for a long one, so the
 * text fills the width it is given. A name too long even for the narrowest cut shrinks down to
 * [minSize], then takes a second line, and only then ends in an ellipsis.
 */
@Composable
fun FittedTitle(
    text: String,
    modifier: Modifier = Modifier,
    maxSize: TextUnit = 54.sp,
    minSize: TextUnit = 30.sp,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val look = LocalOrpheusLook.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val fitter = remember(text, look, maxSize, minSize, measurer) { TitleFitter(text, look, maxSize, minSize, measurer) }
    var fitted by remember { mutableStateOf<TextLayoutResult?>(null) }
    Spacer(
        modifier
            .semantics { this.text = AnnotatedString(text) }
            .layout { measurable, constraints ->
                val result = fitter.fit(constraints.maxWidth)
                fitted = result
                val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, result.size.height))
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .drawBehind { fitted?.let { drawText(it, color = color) } }
    )
}

private class TitleFitter(
    private val text: String,
    private val look: OrpheusLook,
    private val maxSize: TextUnit,
    private val minSize: TextUnit,
    private val measurer: TextMeasurer,
) {
    private var width = -1
    private var result: TextLayoutResult? = null

    fun fit(available: Int): TextLayoutResult {
        result?.takeIf { available == width }?.let { return it }
        width = available
        return compute(available).also { result = it }
    }

    private fun compute(available: Int): TextLayoutResult {
        val regular = oneLine(REGULAR_WIDTH, maxSize).size.width.coerceAtLeast(1)
        val room = available / regular.toFloat()
        val cut = if (look.mono) REGULAR_WIDTH else widthFor(room, look.voiceWeight)
        val drawn = oneLine(cut, maxSize)
        val shrink = available / drawn.size.width.coerceAtLeast(1).toFloat()
        if (shrink >= 1f) return drawn
        val size = maxSize * (shrink * 0.99f)
        if (size >= minSize) return oneLine(cut, size)

        // Two lines: the same search with twice the room, minus what an uneven break wastes.
        val twoLineRoom = room * 2f * 0.86f
        val twoLineCut = if (look.mono) REGULAR_WIDTH else widthFor(twoLineRoom, look.voiceWeight)
        val twoLineSize = maxSize * (twoLineRoom / ratioAt(twoLineCut, look)).coerceAtMost(1f)
        return measurer.measure(
            text = text,
            style = style(twoLineCut, if (twoLineSize < minSize) minSize else twoLineSize),
            overflow = TextOverflow.Ellipsis,
            maxLines = 2,
            constraints = Constraints(maxWidth = available),
        )
    }

    private fun oneLine(cut: Int, size: TextUnit) =
        measurer.measure(text, style(cut, size), softWrap = false, maxLines = 1)

    private fun style(cut: Int, size: TextUnit) = TextStyle(
        fontFamily = voiceFamily(look, cut),
        fontSize = size,
        lineHeight = 1.08.em,
        letterSpacing = (-0.01).em,
        lineBreak = LineBreak.Heading,
    )
}

private const val REGULAR_WIDTH = 100

/** Every cut is a font of its own in memory, so titles share these few. */
private val CUTS = intArrayOf(25, 40, 55, 70, 85, REGULAR_WIDTH, 117, 134, 151)

/** The widest cut whose text still fits [room] times the regular width. */
internal fun widthFor(room: Float, weight: Int): Int =
    CUTS.lastOrNull { ratioAt(it, weight) <= room } ?: CUTS.first()

private fun ratioAt(cut: Int, look: OrpheusLook) = if (look.mono) 1f else ratioAt(cut, look.voiceWeight)

/** Text width at a cut over the width at 100, measured on the bundled font: lighter weights stretch and shrink more. */
internal fun ratioAt(cut: Int, weight: Int): Float {
    val heavy = ((weight - 330) / 670f).coerceIn(0f, 1f)
    return if (cut <= REGULAR_WIDTH) {
        val narrowest = 0.54f + (0.80f - 0.54f) * heavy
        narrowest + (1f - narrowest) * (cut - 25) / 75f
    } else {
        1f + (0.60f - 0.14f * heavy) * (cut - REGULAR_WIDTH) / 51f
    }
}
