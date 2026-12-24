package com.yuukifst.orpheus.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing

/** The bottom line of the lyrics page: back, the synced or static choice, and more options. */
@Composable
fun LyricsFloatingToolbar(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit,
    showSyncedLyrics: Boolean?,
    onShowSyncedLyricsChange: (Boolean) -> Unit,
    hasSyncedLyrics: Boolean,
    onMoreClick: () -> Unit,
    contentColor: Color,
    quietColor: Color,
    accentColor: Color,
    onAccentColor: Color,
    backProgressProvider: () -> Float = { 0f }
) {
    if (showSyncedLyrics == null) return

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val backInteractionSource = remember { MutableInteractionSource() }
        val isBackPressed by backInteractionSource.collectIsPressedAsState()

        val backPressScale by animateFloatAsState(
            targetValue = if (isBackPressed) 0.96f else 1f,
            animationSpec = if (isBackPressed) {
                tween(OrpheusMotion.DurationMicro, easing = OrpheusMotion.EaseSmoothOut)
            } else {
                tween(OrpheusMotion.DurationQuick, easing = OrpheusMotion.EaseSmoothOut)
            },
            label = "backPressScale"
        )

        IconButton(
            modifier = Modifier.graphicsLayer {
                val gestureScale = lerp(1f, 0.7f, backProgressProvider())
                val combined = backPressScale * gestureScale
                scaleX = combined
                scaleY = combined
            },
            interactionSource = backInteractionSource,
            onClick = onNavigateBack
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.auth_cd_back),
                tint = contentColor
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xxs)
        ) {
            ToggleSegmentButton(
                modifier = Modifier.weight(1f).height(44.dp),
                active = showSyncedLyrics,
                enabled = hasSyncedLyrics,
                activeColor = accentColor,
                inactiveColor = Color.Transparent,
                activeContentColor = onAccentColor,
                inactiveContentColor = quietColor,
                onClick = { onShowSyncedLyricsChange(true) },
                text = stringResource(R.string.presentation_batch_g_lyrics_mode_synced)
            )

            ToggleSegmentButton(
                modifier = Modifier.weight(1f).height(44.dp),
                active = !showSyncedLyrics,
                enabled = true,
                activeColor = accentColor,
                inactiveColor = Color.Transparent,
                activeContentColor = onAccentColor,
                inactiveContentColor = quietColor,
                onClick = { onShowSyncedLyricsChange(false) },
                text = stringResource(R.string.presentation_batch_g_lyrics_mode_static)
            )
        }

        IconButton(onClick = onMoreClick) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.presentation_batch_g_lyrics_cd_options),
                tint = contentColor
            )
        }
    }
}
