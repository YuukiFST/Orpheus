package com.yuukifst.orpheus.data.service.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import com.yuukifst.orpheus.data.youtube.YouTubeStreamExtractor
import com.yuukifst.orpheus.data.youtube.isYouTubeAudioCacheKey
import com.yuukifst.orpheus.data.youtube.youtubeAudioCacheKey
import com.yuukifst.orpheus.data.youtube.youtubeVideoIdFromPlaybackUri
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException

/**
 * Player data source: resolves YouTube placeholder URIs (see `youtubePlaybackUri`) when the player
 * loads them: the downloaded file when there is one, a fresh stream URL otherwise. Streams go
 * through an on-disk cache so a replayed or re-seeked track re-downloads no audio (a stream lookup
 * still runs once the in-memory URL cache expires, so cached tracks need a connection). Other URIs
 * go straight to [upstreamFactory].
 *
 * Example: `ExoPlayer.Builder(context).setMediaSourceFactory(DefaultMediaSourceFactory(YouTubeStreamDataSourceFactory(DefaultDataSource.Factory(context), { extractor }, { videoId -> file }, { cache })))`.
 */
@OptIn(UnstableApi::class)
class YouTubeStreamDataSourceFactory(
    private val upstreamFactory: DataSource.Factory,
    private val streamExtractor: () -> YouTubeStreamExtractor,
    private val downloadedFile: suspend (videoId: String) -> File?,
    cacheProvider: () -> Cache,
) : DataSource.Factory {

    // Lazy: the cache index is only opened once a YouTube stream is actually played.
    private val cachedFactory: CacheDataSource.Factory by lazy {
        CacheDataSource.Factory()
            .setCache(cacheProvider())
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    override fun createDataSource(): DataSource =
        ResolvingDataSource(
            YouTubeCacheRoutingDataSource(
                direct = upstreamFactory.createDataSource(),
                createCached = { cachedFactory.createDataSource() },
            ),
            YouTubeSourceResolver(),
        )

    /**
     * One per data source, which the player keeps for every load of a queue item. The file and the
     * stream hold different bytes, so an item that began on one must not switch to the other when
     * it reopens at a byte offset (a seek, or a download that finished while streaming).
     */
    private inner class YouTubeSourceResolver : ResolvingDataSource.Resolver {
        private var source: YouTubeSource? = null

        // Runs on the ExoPlayer loader thread, so blocking on the lookup and the extract is allowed here.
        override fun resolveDataSpec(dataSpec: DataSpec): DataSpec {
            val videoId = youtubeVideoIdFromPlaybackUri(dataSpec.uri.toString()) ?: return dataSpec
            return when (val chosen = source ?: findSource(videoId).also { source = it }) {
                is YouTubeSource.Downloaded -> dataSpec.withUri(Uri.fromFile(chosen.file))
                YouTubeSource.Stream -> resolveStreamDataSpec(dataSpec, videoId)
            }
        }
    }

    private fun findSource(videoId: String): YouTubeSource {
        val file = try {
            runBlocking { downloadedFile(videoId) }
        } catch (_: InterruptedException) {
            throw InterruptedIOException("YouTube download lookup interrupted for $videoId")
        }
        return if (file != null) YouTubeSource.Downloaded(file) else YouTubeSource.Stream
    }

    private fun resolveStreamDataSpec(dataSpec: DataSpec, videoId: String): DataSpec {
        val stream = try {
            runBlocking { streamExtractor().extractBestAudioWithRetry(videoId) }
        } catch (_: InterruptedException) {
            throw InterruptedIOException("YouTube stream resolve interrupted for $videoId")
        } catch (error: IOException) {
            throw error
        } catch (error: Exception) {
            throw IOException("Could not resolve YouTube stream for $videoId: ${error.message}", error)
        }
        val streamUri = stream.streamUrl.toUri()
        // One itag can serve different bytes (DRC variant, other audio track), so the cache key
        // needs the exact file size; without `clen` the stream bypasses the cache.
        val contentLength = runCatching { streamUri.getQueryParameter("clen") }.getOrNull()
            ?.takeIf { it.isNotBlank() }
        val resolved = dataSpec.buildUpon().setUri(streamUri)
        if (contentLength != null) {
            resolved.setKey(youtubeAudioCacheKey(videoId, "${stream.formatId}-$contentLength"))
        }
        return resolved.build()
    }
}

private sealed interface YouTubeSource {
    data class Downloaded(val file: File) : YouTubeSource
    data object Stream : YouTubeSource
}

/** Sends resolved YouTube specs through the disk cache; local files and other hosts bypass it. */
@OptIn(UnstableApi::class)
private class YouTubeCacheRoutingDataSource(
    private val direct: DataSource,
    createCached: () -> DataSource,
) : DataSource {
    private val cached: DataSource by lazy(LazyThreadSafetyMode.NONE) {
        createCached().also { source -> transferListeners.forEach(source::addTransferListener) }
    }
    private val transferListeners = mutableListOf<TransferListener>()
    private var active: DataSource? = null

    override fun addTransferListener(transferListener: TransferListener) {
        transferListeners.add(transferListener)
        direct.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val source = if (isYouTubeAudioCacheKey(dataSpec.key)) cached else direct
        active = source
        return source.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        checkNotNull(active) { "read() before open()" }.read(buffer, offset, length)

    override fun getUri(): Uri? = active?.uri

    override fun getResponseHeaders(): Map<String, List<String>> =
        active?.responseHeaders ?: emptyMap()

    override fun close() {
        try {
            active?.close()
        } finally {
            active = null
        }
    }
}
