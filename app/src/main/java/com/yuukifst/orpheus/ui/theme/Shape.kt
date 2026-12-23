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

    val Rounded = OrpheusShapeSet(
        terminal = RoundedCornerShape(12.dp),
        button = RoundedCornerShape(12.dp),
        iconButton = RoundedCornerShape(16.dp),
        searchBar = RoundedCornerShape(28.dp),
        smooth8 = RoundedCornerShape(8.dp),
        smooth12 = RoundedCornerShape(12.dp),
        smoothPill = RoundedCornerShape(50),
        expressiveAvatar = RoundedCornerShape(16.dp),
        expressiveClover = RoundedCornerShape(20.dp),
    )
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
