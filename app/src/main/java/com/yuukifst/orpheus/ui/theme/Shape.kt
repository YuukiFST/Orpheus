package com.yuukifst.orpheus.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

data class OrpheusShapeSet(
    val terminal: RoundedCornerShape,
    val button: RoundedCornerShape,
    val iconButton: RoundedCornerShape,
    val searchBar: RoundedCornerShape,
    val smooth8: RoundedCornerShape,
    val smooth12: RoundedCornerShape,
    val smoothPill: RoundedCornerShape,
    val expressiveAvatar: Shape,
    val expressiveClover: Shape,
)

object OrpheusShapeSets {
    /** [cover] rounds artwork and small tiles, [control] rounds buttons, fields and sheets, in dp. */
    fun of(cover: Int, control: Int) = OrpheusShapeSet(
        terminal = RoundedCornerShape(cover.dp),
        button = RoundedCornerShape(control.dp),
        iconButton = RoundedCornerShape(control.dp),
        searchBar = RoundedCornerShape(control.dp),
        smooth8 = RoundedCornerShape(cover.dp),
        smooth12 = RoundedCornerShape(control.dp),
        smoothPill = RoundedCornerShape(50),
        expressiveAvatar = RoundedCornerShape(cover.dp),
        expressiveClover = RoundedCornerShape(control.dp),
    )

    val Square = OrpheusShapeSet(
        terminal = RoundedCornerShape(0.dp),
        button = RoundedCornerShape(0.dp),
        iconButton = RoundedCornerShape(0.dp),
        searchBar = RoundedCornerShape(0.dp),
        smooth8 = RoundedCornerShape(0.dp),
        smooth12 = RoundedCornerShape(0.dp),
        smoothPill = RoundedCornerShape(0.dp),
        expressiveAvatar = RectangleShape,
        expressiveClover = RectangleShape,
    )

    val Sakura = OrpheusShapeSet(
        terminal = RoundedCornerShape(12.dp),
        button = RoundedCornerShape(8.dp),
        iconButton = RoundedCornerShape(16.dp),
        searchBar = RoundedCornerShape(28.dp),
        smooth8 = RoundedCornerShape(8.dp),
        smooth12 = RoundedCornerShape(12.dp),
        smoothPill = RoundedCornerShape(50),
        expressiveAvatar = RoundedCornerShape(20.dp),
        expressiveClover = RoundedCornerShape(24.dp),
    )

    val Rounded = of(cover = 4, control = 8)
}

object OrpheusActiveShapes {
    var set: OrpheusShapeSet = OrpheusShapeSets.Rounded
        internal set
}

val LocalOrpheusShapes = staticCompositionLocalOf { OrpheusShapeSets.Rounded }

val TerminalCornerShape: RoundedCornerShape get() = OrpheusActiveShapes.set.terminal

val OrpheusButtonShape: RoundedCornerShape get() = OrpheusActiveShapes.set.button

val OrpheusIconButtonShape: RoundedCornerShape get() = OrpheusActiveShapes.set.iconButton

val OrpheusSearchBarShape: RoundedCornerShape get() = OrpheusActiveShapes.set.searchBar

fun orpheusMaterialShapes(shapeSet: OrpheusShapeSet): Shapes = Shapes(
    small = shapeSet.button,
    medium = shapeSet.button,
    large = shapeSet.iconButton,
)
