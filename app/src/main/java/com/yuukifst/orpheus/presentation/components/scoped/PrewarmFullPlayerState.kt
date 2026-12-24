package com.yuukifst.orpheus.presentation.components.scoped

import android.app.ActivityManager
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter

@Composable
internal fun rememberPrewarmFullPlayer(
    currentSongId: String?,
    sheetExpansionFraction: Animatable<Float, AnimationVector1D>,
): Boolean {
    val context = LocalContext.current

    val isLowRamDevice = remember(context) {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        activityManager.isLowRamDevice
    }

    var prewarmFullPlayer by remember { mutableStateOf(false) }

    if (isLowRamDevice) return false

    LaunchedEffect(currentSongId, sheetExpansionFraction) {
        if (currentSongId == null) return@LaunchedEffect
        snapshotFlow { sheetExpansionFraction.value > 0.01f }.filter { it }.collect {
            withFrameNanos { }
            prewarmFullPlayer = true
        }
    }
    LaunchedEffect(currentSongId, prewarmFullPlayer) {
        if (prewarmFullPlayer) {
            delay(32)
            prewarmFullPlayer = false
        }
    }

    return prewarmFullPlayer
}
