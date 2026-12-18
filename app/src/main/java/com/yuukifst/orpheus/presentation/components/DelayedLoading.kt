package com.yuukifst.orpheus.presentation.components

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import kotlinx.coroutines.delay

private const val LoadingShowDelayMillis = 300L

/**
 * Whether a loading indicator should be visible: false for the first 300 ms of [loading],
 * so fast loads never flash a spinner, and once shown it stays at least
 * [OrpheusMotion.DurationVerySlow] ms so it never blinks.
 */
@Composable
fun rememberDelayedLoading(loading: Boolean): Boolean {
    var visible by remember { mutableStateOf(false) }
    var shownAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(loading) {
        if (loading) {
            if (!visible) {
                delay(LoadingShowDelayMillis)
                shownAt = SystemClock.uptimeMillis()
                visible = true
            }
        } else if (visible) {
            val shownFor = SystemClock.uptimeMillis() - shownAt
            delay((OrpheusMotion.DurationVerySlow - shownFor).coerceAtLeast(0L))
            visible = false
        }
    }
    return visible
}
