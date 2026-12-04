package com.yuukifst.orpheus.data.youtube.queue

import com.yuukifst.orpheus.data.youtube.download.DownloadProgress
import com.yuukifst.orpheus.data.youtube.model.YouTubeTrack
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

@Serializable
data class FailedDownload(
    val track: YouTubeTrack,
    val errorMessage: String,
)

/** Order and status of the download queue; per-tick progress lives in [ActiveDownloadProgress]. */
data class DownloadQueueState(
    val current: YouTubeTrack? = null,
    val pending: ImmutableList<YouTubeTrack> = persistentListOf(),
    val failed: ImmutableList<FailedDownload> = persistentListOf(),
) {
    val isEmpty: Boolean get() = current == null && pending.isEmpty() && failed.isEmpty()

    fun containsVideo(videoId: String): Boolean =
        current?.videoId == videoId ||
            pending.any { it.videoId == videoId } ||
            failed.any { it.track.videoId == videoId }
}

data class ActiveDownloadProgress(
    val videoId: String,
    val progress: DownloadProgress,
    val bytesPerSecond: Long,
)

enum class EnqueueResult { ADDED, ALREADY_DOWNLOADED, ALREADY_QUEUED, ALREADY_DOWNLOADING }

/** On-disk shape of [DownloadQueueState]; `current` is resumed as the first pending item. */
@Serializable
internal data class PersistedDownloadQueue(
    val current: YouTubeTrack? = null,
    val pending: List<YouTubeTrack> = emptyList(),
    val failed: List<FailedDownload> = emptyList(),
)

/** Smoothed transfer speed from progress samples, so the shown rate does not jitter per tick. */
internal class TransferSpeedMeter(private val nanoTime: () -> Long = System::nanoTime) {
    private var lastBytes = 0L
    private var lastNanos = nanoTime()
    private var bytesPerSecond = 0L

    @Synchronized
    fun sample(bytesDownloaded: Long): Long {
        val now = nanoTime()
        val elapsedNanos = now - lastNanos
        if (elapsedNanos <= 0L) return bytesPerSecond
        val instant = (bytesDownloaded - lastBytes).coerceAtLeast(0L) * 1_000_000_000L / elapsedNanos
        bytesPerSecond = if (bytesPerSecond == 0L) instant else (bytesPerSecond * 7 + instant * 3) / 10
        lastBytes = bytesDownloaded
        lastNanos = now
        return bytesPerSecond
    }
}
