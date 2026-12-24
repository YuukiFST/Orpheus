package com.yuukifst.orpheus.presentation.viewmodel

import androidx.compose.runtime.Immutable
import androidx.media3.common.Player
import com.yuukifst.orpheus.data.model.Song

@Immutable
data class StablePlayerSheetShellSlice(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
)

@Immutable
data class StablePlayerControlsSlice(
    val currentSong: Song? = null,
    val currentMediaItemIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isShuffleEnabled: Boolean = false,
    val isShuffleTransitionInProgress: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
)

fun StablePlayerState.toSheetShellSlice(): StablePlayerSheetShellSlice = StablePlayerSheetShellSlice(
    currentSong = currentSong,
    isPlaying = isPlaying,
)

fun StablePlayerState.toControlsSlice(): StablePlayerControlsSlice = StablePlayerControlsSlice(
    currentSong = currentSong,
    currentMediaItemIndex = currentMediaItemIndex,
    isPlaying = isPlaying,
    isShuffleEnabled = isShuffleEnabled,
    isShuffleTransitionInProgress = isShuffleTransitionInProgress,
    repeatMode = repeatMode,
)
