package com.yuukifst.orpheus.data.youtube

import android.util.LruCache
import com.yuukifst.orpheus.data.preferences.UserPreferencesRepository
import com.yuukifst.orpheus.data.preferences.YouTubeAudioQuality
import com.yuukifst.orpheus.data.youtube.download.YouTubeAudioExtractRequests
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.StreamInfo
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

data class YouTubeStreamResult(
    val streamUrl: String,
    val mimeType: String?,
    val formatId: String = "",
    val contentLength: Long? = null,
)

@Singleton
class YouTubeStreamExtractor @Inject constructor(
    private val youTubeInitializer: YouTubeInitializer,
    private val youTubeDownloader: YouTubeDownloaderImpl,
    private val userPreferencesRepository: UserPreferencesRepository?,
) {
    private val streamCache = LruCache<String, CachedStreamResult>(128)
    private val extractScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlightExtracts = YouTubeInFlightShare<String, YouTubeStreamResult>()

    suspend fun extractBestAudio(videoId: String): YouTubeStreamResult = withContext(Dispatchers.IO) {
        val quality = currentQuality()
        val cacheKey = streamCacheKey(videoId, quality)
        val now = System.currentTimeMillis()
        streamCache.get(cacheKey)?.takeIf { it.isValid(now) }?.result?.let { return@withContext it }

        inFlightExtracts.share(cacheKey, extractScope) {
            performExtract(videoId, quality)
        }
    }

    private fun performExtract(
        videoId: String,
        quality: YouTubeAudioQuality,
    ): YouTubeStreamResult = extractAndCache(videoId, quality).playback
        ?: throw IllegalStateException("No audio stream available for $videoId")

    private fun extractAndCache(videoId: String, quality: YouTubeAudioQuality): ExtractedStreams {
        youTubeInitializer.ensureInitialized()
        val info = youTubeDownloader.runAsStream {
            StreamInfo.getInfo("https://www.youtube.com/watch?v=$videoId")
        }
        val extracted = ExtractedStreams(
            playback = selectYouTubeAudioStream(info.audioStreams, quality)?.toStreamResult(),
            download = selectYouTubeDownloadStream(info.audioStreams, quality)?.toStreamResult(),
        )
        val now = System.currentTimeMillis()
        extracted.playback?.let { streamCache.put(streamCacheKey(videoId, quality), CachedStreamResult(it, now)) }
        extracted.download?.let { streamCache.put(downloadCacheKey(videoId, quality), CachedStreamResult(it, now)) }
        return extracted
    }

    suspend fun extractBestAudioWithRetry(videoId: String): YouTubeStreamResult =
        retryOnce { extractBestAudio(videoId) }

    suspend fun extractDownloadAudioWithRetry(videoId: String): YouTubeStreamResult =
        retryOnce { extractDownloadAudio(videoId) }

    private suspend fun extractDownloadAudio(videoId: String): YouTubeStreamResult =
        withContext(Dispatchers.IO) {
            val quality = currentQuality()
            val cacheKey = downloadCacheKey(videoId, quality)
            val now = System.currentTimeMillis()
            streamCache.get(cacheKey)?.takeIf { it.isValid(now) }?.result?.let { return@withContext it }

            inFlightExtracts.share(cacheKey, extractScope) {
                extractAndCache(videoId, quality).download
                    ?: throw IllegalStateException("No audio stream available for $videoId")
            }
        }

    private suspend fun retryOnce(extract: suspend () -> YouTubeStreamResult): YouTubeStreamResult {
        return try {
            extract()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            YouTubeAudioExtractRequests.forgetVisitorData()
            kotlinx.coroutines.delay(250)
            extract()
        }
    }

    suspend fun prefetchBestAudio(videoId: String): Boolean {
        if (videoId.isBlank()) return false
        return runCatching { extractBestAudio(videoId) }
            .onFailure { error ->
                if (error is CancellationException) throw error
                YouTubeAudioExtractRequests.forgetVisitorData()
                Timber.tag("YouTubeStreamExtractor").w("Prefetch failed for %s", videoId)
            }
            .isSuccess
    }

    fun invalidate(videoId: String) {
        // The refused link may come from the remembered visitor id, so the next extract asks for a new one.
        YouTubeAudioExtractRequests.forgetVisitorData()
        YouTubeAudioQuality.entries.forEach { quality ->
            streamCache.remove(streamCacheKey(videoId, quality))
            streamCache.remove(downloadCacheKey(videoId, quality))
        }
    }

    private suspend fun currentQuality(): YouTubeAudioQuality {
        return userPreferencesRepository?.youtubeAudioQualityFlow?.first()
            ?: YouTubeAudioQuality.HIGH
    }

    private class ExtractedStreams(
        val playback: YouTubeStreamResult?,
        val download: YouTubeStreamResult?,
    )

    private class CachedStreamResult(val result: YouTubeStreamResult, cachedAtMs: Long) {
        private val validUntilMs = youtubeStreamValidUntilMs(result.streamUrl, cachedAtMs)
        fun isValid(now: Long): Boolean = now < validUntilMs
    }
}

private fun AudioStream.toStreamResult() = YouTubeStreamResult(
    streamUrl = content,
    mimeType = format?.mimeType,
    formatId = id.orEmpty(),
    contentLength = itagItem?.contentLength?.takeIf { it > 0 },
)

private const val STREAM_CACHE_FALLBACK_TTL_MS = 2 * 60 * 60 * 1000L

// A track that starts just before the margin still finishes on the same URL.
private const val STREAM_EXPIRY_MARGIN_MS = 30 * 60 * 1000L

private val STREAM_EXPIRE_PARAM = Regex("[?&]expire=([0-9]+)")

/** Stream URLs carry their expiry (about 6 h after the extract) as `expire`, in epoch seconds. */
internal fun youtubeStreamValidUntilMs(streamUrl: String, cachedAtMs: Long): Long {
    val expireMs = STREAM_EXPIRE_PARAM.find(streamUrl)?.groupValues?.get(1)?.toLongOrNull()?.times(1000)
        ?: return cachedAtMs + STREAM_CACHE_FALLBACK_TTL_MS
    return expireMs - STREAM_EXPIRY_MARGIN_MS
}

internal fun streamCacheKey(videoId: String, quality: YouTubeAudioQuality): String =
    "${videoId.trim()}:${quality.name}"

private fun downloadCacheKey(videoId: String, quality: YouTubeAudioQuality): String =
    "download:${streamCacheKey(videoId, quality)}"

internal fun youtubeBitrateKbps(averageBitrate: Int): Int {
    if (averageBitrate <= 0) return 0
    return if (averageBitrate >= 1000) (averageBitrate + 500) / 1000 else averageBitrate
}

internal fun chooseYouTubeAudioBitrate(
    bitrates: List<Int>,
    quality: YouTubeAudioQuality,
): Int? {
    val usable = bitrates.filter { youtubeBitrateKbps(it) > 0 }
    if (usable.isEmpty()) return bitrates.firstOrNull()
    val capKbps = quality.maxBitrateKbps
    if (capKbps == null) {
        return usable.maxByOrNull { youtubeBitrateKbps(it) }
    }
    return usable
        .filter { youtubeBitrateKbps(it) <= capKbps }
        .maxByOrNull { youtubeBitrateKbps(it) }
        ?: usable.minByOrNull { youtubeBitrateKbps(it) }
}

internal fun selectYouTubeAudioStream(
    streams: List<AudioStream>,
    quality: YouTubeAudioQuality,
): AudioStream? {
    val candidates = originalAudioTrackStreams(streams)
    val chosen = chooseYouTubeAudioBitrate(candidates.map { it.averageBitrate }, quality)
        ?: return candidates.firstOrNull()
    return candidates.firstOrNull { it.averageBitrate == chosen } ?: candidates.firstOrNull()
}

internal fun selectYouTubeDownloadStream(
    streams: List<AudioStream>,
    quality: YouTubeAudioQuality,
): AudioStream? {
    val original = originalAudioTrackStreams(streams)
    val m4a = original.filter { it.format == MediaFormat.M4A }
    return selectYouTubeAudioStream(m4a.ifEmpty { original }, quality)
}

internal fun originalAudioTrackStreams(streams: List<AudioStream>): List<AudioStream> {
    val original = streams.filter { it.audioTrackType == AudioTrackType.ORIGINAL }
    if (original.isNotEmpty()) return original
    val notAltered = streams.filter {
        it.audioTrackType != AudioTrackType.DUBBED && it.audioTrackType != AudioTrackType.DESCRIPTIVE
    }
    return notAltered.ifEmpty { streams }
}
