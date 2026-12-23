package com.yuukifst.orpheus.presentation.components

object MiniPlayerVisibilityPolicy {
    fun shouldShowPlayerContent(
        currentSongId: String?,
        showDismissUndoBar: Boolean,
        dismissJustCommitted: Boolean = false,
    ): Boolean = currentSongId != null && !showDismissUndoBar && !dismissJustCommitted

    fun shouldSnapOffsetOnScreen(
        showPlayerContentArea: Boolean,
        contentBecameVisible: Boolean,
        dismissJustCommitted: Boolean,
    ): Boolean = showPlayerContentArea && contentBecameVisible && !dismissJustCommitted

    fun shouldIgnoreStaleEmptyPlayerClear(
        preparingSongId: String?,
        currentSongId: String?,
        showDismissUndoBar: Boolean,
        dismissJustCommitted: Boolean,
    ): Boolean {
        if (showDismissUndoBar || dismissJustCommitted) return false
        return preparingSongId != null &&
            currentSongId != null &&
            preparingSongId == currentSongId
    }
}
