package com.yuukifst.orpheus.presentation.components.scoped

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.yuukifst.orpheus.presentation.viewmodel.PlayerSheetState

internal data class FullPlayerRuntimePolicy(
    val allowRealtimeUpdates: Boolean
)

@Composable
internal fun rememberFullPlayerRuntimePolicy(
    currentSheetState: PlayerSheetState,
    expansionFraction: Animatable<Float, AnimationVector1D>,
    bottomSheetOpenFraction: Float
): FullPlayerRuntimePolicy {
    val allowRealtimeUpdates by remember(currentSheetState, bottomSheetOpenFraction) {
        derivedStateOf {
            val ef = expansionFraction.value
            val alpha = (ef - 0.25f).coerceIn(0f, 0.75f) / 0.75f
            val isOccluded = bottomSheetOpenFraction >= 0.08f

            currentSheetState == PlayerSheetState.EXPANDED &&
                ef >= 0.985f &&
                alpha >= 0.95f &&
                !isOccluded
        }
    }

    return FullPlayerRuntimePolicy(
        allowRealtimeUpdates = allowRealtimeUpdates
    )
}
