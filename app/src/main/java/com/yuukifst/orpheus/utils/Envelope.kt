package com.yuukifst.orpheus.utils

import com.yuukifst.orpheus.data.model.Curve
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

fun envelope(progress: Float, curve: Curve): Float {
    val clampedProgress = progress.coerceIn(0f, 1f)

    return when (curve) {
        Curve.LINEAR -> clampedProgress
        Curve.S_CURVE -> ((1 - cos(PI * clampedProgress)) / 2f).toFloat()
        Curve.LOG -> sqrt(clampedProgress)
        Curve.EXP -> clampedProgress * clampedProgress
    }
}
