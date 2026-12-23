package com.yuukifst.orpheus.utils

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils as AndroidColorUtils

fun getContrastColor(color: Color): Color {
    val luminance = AndroidColorUtils.calculateLuminance(color.toArgb())
    return if (luminance > 0.5) Color.Black else Color.White
}

