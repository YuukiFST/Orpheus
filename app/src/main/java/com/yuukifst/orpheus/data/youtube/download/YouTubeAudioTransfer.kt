package com.yuukifst.orpheus.data.youtube.download

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Downloads a resolved YouTube audio URL to a file over parallel HTTP Range requests.
 * googlevideo throttles a long single response to about playback speed, so the body is fetched in
 * chunks of at most [chunkBytes] over up to [connections] concurrent requests.
 * Pure JVM (no android.*) so the download bench compiles this very source.
 */
class YouTubeAudioTransfer(
    private val client: OkHttpClient,
    private val connections: Int = DEFAULT_CONNECTIONS,
    private val chunkBytes: Long = DEFAULT_CHUNK_BYTES,
) {
    init {
        require(connections >= 1) { "connections must be at least 1, was $connections" }
        require(chunkBytes in 1..MAX_CHUNK_BYTES) { "chunkBytes must be in 1..$MAX_CHUNK_BYTES, was $chunkBytes" }
    }

    /**
     * Writes the stream at [url] to `<target>.part` and renames it onto [target] once complete.
     * [knownSize] (bytes) lets every chunk start at once; without it the first chunk's Content-Range
     * gives the size. After HTTP 403, [refreshUrl] is called once for a fresh URL and the remaining
     * chunks continue on it. [onProgress] runs at most every 250 ms plus once at completion, from any
     * thread. On failure or cancellation the `.part` file is deleted and the error is rethrown.
     */
    suspend fun transfer(
        url: String,
        knownSize: Long?,
        target: File,
        refreshUrl: suspend () -> String,
        onProgress: (DownloadProgress) -> Unit = {},
    ): Unit = withContext(Dispatchers.IO) {
        val part = File(target.path + ".part")
        part.delete()
        try {
            val session = TransferSession(url, refreshUrl, onProgress)
            RandomAccessFile(part, "rw").channel.use { channel ->
                val size = try {
                    session.fetchRanged(channel, knownSize?.takeIf { it > 0 })
                } catch (_: RangedTransferUnusable) {
                    session.fetchWhole(channel)
                }
                onProgress(DownloadProgress(size, size))
            }
            Files.move(part.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } catch (error: Throwable) {
            part.delete()
            throw error
        }
    }

    private inner class TransferSession(
        @Volatile private var url: String,
        private val refreshUrl: suspend () -> String,
        private val onProgress: (DownloadProgress) -> Unit,
    ) {
        private val downloaded = AtomicLong()
        private val lastReportNs = AtomicLong(System.nanoTime())
        private val refreshLock = Mutex()
        private var refreshed = false

        @Volatile
        private var totalBytes: Long? = null

        /** Returns the file size. Throws [RangedTransferUnusable] when the server ignores Range. */
        suspend fun fetchRanged(channel: FileChannel, knownSize: Long?): Long {
            totalBytes = knownSize
            val size = knownSize ?: fetchChunk(channel, 0, chunkBytes - 1)
            val firstStart = if (knownSize == null) chunkBytes else 0L
            val starts = (firstStart until size step chunkBytes).toList()
            val nextChunk = AtomicInteger()
            coroutineScope {
                repeat(minOf(connections, starts.size)) {
                    launch {
                        while (true) {
                            val start = starts.getOrNull(nextChunk.getAndIncrement()) ?: break
                            fetchChunk(channel, start, minOf(start + chunkBytes, size) - 1)
                        }
                    }
                }
            }
            return size
        }

        /** Fetches bytes [start]..[endInclusive], resuming after a dropped connection; returns the file size. */
        private suspend fun fetchChunk(channel: FileChannel, start: Long, endInclusive: Long): Long {
            val written = AtomicLong(start)
            var failures = 0
            while (true) {
                val requestUrl = url
                try {
                    return execute(requestUrl, "bytes=${written.get()}-$endInclusive") { response ->
                        when (response.code) {
                            206 -> Unit
                            200 -> throw RangedTransferUnusable()
                            403 -> throw StreamUrlExpired()
                            else -> throw IOException("Download failed: HTTP ${response.code}")
                        }
                        val range = parseContentRange(response.header("Content-Range"))
                        val expectedTotal = totalBytes
                        if (range == null || range.start != written.get() ||
                            (expectedTotal != null && range.total != expectedTotal)
                        ) {
                            throw RangedTransferUnusable()
                        }
                        totalBytes = range.total
                        copyBody(response, channel, written, endInclusive)
                        if (written.get() <= minOf(endInclusive, range.total - 1)) {
                            throw IOException("Range response ended at byte ${written.get()} of $endInclusive")
                        }
                        range.total
                    }
                } catch (_: StreamUrlExpired) {
                    refreshAfterForbidden(requestUrl)
                } catch (error: IOException) {
                    failures++
                    if (failures >= MAX_CHUNK_ATTEMPTS) throw error
                    delay(RETRY_BACKOFF_MS shl (failures - 1))
                }
            }
        }

        /** Single plain GET for servers that ignore Range; returns the file size. */
        suspend fun fetchWhole(channel: FileChannel): Long {
            while (true) {
                val requestUrl = url
                channel.truncate(0)
                downloaded.set(0)
                try {
                    return execute(requestUrl, range = null) { response ->
                        if (response.code == 403) throw StreamUrlExpired()
                        if (!response.isSuccessful) throw IOException("Download failed: HTTP ${response.code}")
                        totalBytes = response.body.contentLength().takeIf { it >= 0 }
                        val written = AtomicLong()
                        copyBody(response, channel, written, Long.MAX_VALUE - 1)
                        written.get()
                    }
                } catch (_: StreamUrlExpired) {
                    refreshAfterForbidden(requestUrl)
                }
            }
        }

        private suspend fun refreshAfterForbidden(staleUrl: String) = refreshLock.withLock {
            if (url != staleUrl) return@withLock
            if (refreshed) throw IOException("Download failed: HTTP 403 after refreshing the stream URL")
            url = refreshUrl()
            refreshed = true
        }

        /** Copies the body to [channel] at [written], advancing it, up to [endInclusive]. */
        private fun copyBody(response: Response, channel: FileChannel, written: AtomicLong, endInclusive: Long) {
            val source = response.body.source()
            val buffer = ByteBuffer.allocate(BUFFER_BYTES)
            var endOfBody = false
            while (!endOfBody) {
                val remaining = endInclusive + 1 - written.get()
                if (remaining <= 0) return
                buffer.clear()
                if (remaining < BUFFER_BYTES) buffer.limit(remaining.toInt())
                while (buffer.hasRemaining()) {
                    if (source.read(buffer) == -1) {
                        endOfBody = true
                        break
                    }
                }
                buffer.flip()
                val bytes = buffer.remaining()
                var position = written.get()
                while (buffer.hasRemaining()) position += channel.write(buffer, position)
                written.set(position)
                reportProgress(bytes.toLong())
            }
        }

        private fun reportProgress(bytes: Long) {
            val done = downloaded.addAndGet(bytes)
            val now = System.nanoTime()
            val last = lastReportNs.get()
            if (now - last >= PROGRESS_INTERVAL_NS && lastReportNs.compareAndSet(last, now)) {
                onProgress(DownloadProgress(done, totalBytes))
            }
        }
    }

    /** Runs the request and [read]s its response on OkHttp's thread; cancelling the caller cancels the call. */
    private suspend fun <T> execute(url: String, range: String?, read: (Response) -> T): T {
        val request = Request.Builder().url(url).apply { if (range != null) header("Range", range) }.build()
        val call = client.newCall(request)
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        continuation.resumeWith(Result.failure(e))
                    }

                    override fun onResponse(call: Call, response: Response) {
                        continuation.resumeWith(runCatching { response.use(read) })
                    }
                },
            )
        }
    }

    private class RangedTransferUnusable : Exception("Server did not honor the Range request")

    private class StreamUrlExpired : Exception("Stream URL returned HTTP 403")

    private data class ContentRange(val start: Long, val total: Long)

    private fun parseContentRange(header: String?): ContentRange? {
        val match = CONTENT_RANGE.matchEntire(header?.trim() ?: return null) ?: return null
        return ContentRange(match.groupValues[1].toLong(), match.groupValues[3].toLong())
    }

    companion object {
        const val DEFAULT_CONNECTIONS = 4
        const val DEFAULT_CHUNK_BYTES = 1L shl 20

        /** googlevideo throttles responses longer than about 10 MiB. */
        const val MAX_CHUNK_BYTES = 10L shl 20

        private const val BUFFER_BYTES = 64 * 1024
        private const val MAX_CHUNK_ATTEMPTS = 3
        private const val RETRY_BACKOFF_MS = 500L
        private const val PROGRESS_INTERVAL_NS = 250_000_000L
        private val CONTENT_RANGE = Regex("""bytes (\d+)-(\d+)/(\d+)""")
    }
}
