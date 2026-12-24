package com.yuukifst.orpheus.data.worker

internal const val MIN_SYNC_INTERVAL_MS = 6 * 60 * 60 * 1000L
internal const val FOREGROUND_SYNC_COOLDOWN_MS = 60_000L

internal fun shouldEnqueueForegroundCatchUp(
    nowMs: Long,
    lastForegroundSyncTimeMs: Long,
    lastLibrarySyncTimestampMs: Long,
): Boolean {
    if (nowMs - lastForegroundSyncTimeMs < FOREGROUND_SYNC_COOLDOWN_MS) return false
    if (lastLibrarySyncTimestampMs > 0L &&
        nowMs - lastLibrarySyncTimestampMs < MIN_SYNC_INTERVAL_MS
    ) {
        return false
    }
    return true
}
