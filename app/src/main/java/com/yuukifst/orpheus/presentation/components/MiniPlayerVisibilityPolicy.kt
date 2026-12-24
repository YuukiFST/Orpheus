package com.yuukifst.orpheus.presentation.components

object MiniPlayerVisibilityPolicy {
    fun shouldShowPlayerContent(
        currentSongId: String?,
        dismissJustCommitted: Boolean = false,
    ): Boolean = currentSongId != null && !dismissJustCommitted

    fun shouldSnapOffsetOnScreen(
        showPlayerContentArea: Boolean,
        contentBecameVisible: Boolean,
        dismissJustCommitted: Boolean,
    ): Boolean = showPlayerContentArea && contentBecameVisible && !dismissJustCommitted

    fun shouldIgnoreStaleEmptyPlayerClear(
        preparingSongId: String?,
        currentSongId: String?,
        dismissJustCommitted: Boolean,
    ): Boolean {
        if (dismissJustCommitted) return false
        return preparingSongId != null &&
            currentSongId != null &&
            preparingSongId == currentSongId
    }
}
