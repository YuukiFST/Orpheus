package com.yuukifst.orpheus.presentation.components.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.ui.theme.LocalOrpheusShapes
import kotlinx.coroutines.delay

private enum class PlaybackButtonType { PREVIOUS, PLAY_PAUSE, NEXT }

/**
 * Previous, play and next on one row: the play button is the accent, the skips are plain icons.
 * A skip holds the play icon for a moment, so the short pause between songs does not flash it.
 */
@Composable
fun AnimatedPlaybackControls(
    isPlayingProvider: () -> Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    playButtonColor: Color,
    playIconColor: Color,
    skipIconColor: Color,
    modifier: Modifier = Modifier,
    playButtonSize: Dp = 76.dp,
) {
    val isPlaying = isPlayingProvider()
    var lastClicked by remember { mutableStateOf<PlaybackButtonType?>(null) }
    val latestIsPlayingProvider by rememberUpdatedState(newValue = isPlayingProvider)
    val latestLastClicked by rememberUpdatedState(newValue = lastClicked)
    val isPlayPauseLocked =
        lastClicked == PlaybackButtonType.NEXT || lastClicked == PlaybackButtonType.PREVIOUS
    var playPauseVisualState by remember { mutableStateOf(isPlaying) }
    var pendingPlayPauseState by remember { mutableStateOf<Boolean?>(null) }
    val hapticFeedback = LocalHapticFeedback.current

    LaunchedEffect(lastClicked) {
        if (lastClicked != null) {
            delay(220L)
            lastClicked = null
        }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            pendingPlayPauseState = true
            return@LaunchedEffect
        }
        if (latestLastClicked != PlaybackButtonType.PLAY_PAUSE) delay(220L)
        if (!latestIsPlayingProvider()) pendingPlayPauseState = false
    }

    LaunchedEffect(isPlayPauseLocked, pendingPlayPauseState) {
        if (isPlayPauseLocked) return@LaunchedEffect
        pendingPlayPauseState?.let {
            playPauseVisualState = it
            pendingPlayPauseState = null
        }
    }

    val skipSize = playButtonSize * 0.74f
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(playButtonSize * 0.5f,Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SkipButton(size = skipSize, onClick = {
            lastClicked = PlaybackButtonType.PREVIOUS
            onPrevious()
        }) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(R.string.previous_track),
                tint = skipIconColor,
                modifier = Modifier.size(skipSize * 0.65f)
            )
        }
        Box(
            modifier = Modifier
                .size(playButtonSize)
                .clip(LocalOrpheusShapes.current.smoothPill)
                .background(playButtonColor)
                .clickable(role = Role.Button) {
                    lastClicked = PlaybackButtonType.PLAY_PAUSE
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPlayPause()
                },
            contentAlignment = Alignment.Center
        ) {
            MorphingPlayPauseIcon(
                isPlaying = playPauseVisualState,
                tint = playIconColor,
                size = playButtonSize * 0.45f
            )
        }
        SkipButton(size = skipSize, onClick = {
            lastClicked = PlaybackButtonType.NEXT
            onNext()
        }) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.next_track),
                tint = skipIconColor,
                modifier = Modifier.size(skipSize * 0.65f)
            )
        }
    }
}

@Composable
private fun SkipButton(size: Dp, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = size / 2),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
