package com.yuukifst.orpheus.presentation.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Collects only what [select] reads, so changes to the rest of the state skip the caller.
 * Starts from the flow's current value: the first frame already shows the right content.
 * [key] is whatever [select] captures that can change.
 */
@Composable
fun <T, R> StateFlow<T>.collectSliceAsState(key: Any? = null, select: (T) -> R): State<R> {
    val initial = remember(this, key) { select(value) }
    return remember(this, key) { map(select).distinctUntilChanged() }
        .collectAsStateWithLifecycle(initialValue = initial)
}
