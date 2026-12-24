package com.yuukifst.orpheus.data.youtube.download

import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * NewPipe's stream extract also asks YouTube for related videos and web-only metadata, one call after
 * another. Playing or downloading audio reads neither, so those calls are answered without the network.
 */
object YouTubeAudioExtractRequests {
    // NewPipe rejects JSON bodies under 50 characters.
    private const val NO_RELATED_VIDEOS = """{"responseContext":{"omitted":"related videos are not used for audio"}}"""

    // NewPipe asks for a new visitor id before every player call, two per extract; the YouTube apps keep theirs.
    private const val VISITOR_DATA_TTL_MS = 30 * 60 * 1000L

    private class RememberedVisitorData(val response: Response, val fetchedAtMs: Long)

    private val visitorData = ConcurrentHashMap<String, RememberedVisitorData>()

    /** Answers [request] locally or from a recent visitor id when audio allows it, else through [network]. */
    @Throws(IOException::class)
    fun execute(request: Request, network: (Request) -> Response): Response {
        answerLocally(request)?.let { return it }
        val key = visitorDataKey(request) ?: return network(request)
        val now = System.currentTimeMillis()
        visitorData[key]?.takeIf { now - it.fetchedAtMs < VISITOR_DATA_TTL_MS }?.let { return it.response }
        return network(request).also { response ->
            if (response.responseCode() == 200) visitorData[key] = RememberedVisitorData(response, now)
        }
    }

    /** Drops remembered visitor ids, so the retry after a failed extract starts from fresh ones. */
    fun forgetVisitorData() {
        visitorData.clear()
    }

    /** Returns the canned answer for a call audio does not need, or null when [request] must reach YouTube. */
    @Throws(IOException::class)
    fun answerLocally(request: Request): Response? {
        val url = request.url()
        if ("/youtubei/v1/next?" in url) {
            return Response(200, "OK", emptyMap(), NO_RELATED_VIDEOS, url)
        }
        if ("/youtubei/v1/visitor_id?" in url && isWebClient(request)) {
            // YoutubeStreamExtractor.fetchWebClientMetadataAndSetThumbnails treats a failure here as "no web metadata".
            throw IOException("Web client metadata is not used for audio")
        }
        return null
    }

    // The body names the client, its version and the content country, so each keeps its own visitor id.
    private fun visitorDataKey(request: Request): String? {
        val url = request.url()
        if ("/youtubei/v1/visitor_id?" !in url) return null
        return url + "\n" + request.dataToSend()?.toString(Charsets.UTF_8).orEmpty()
    }

    private fun isWebClient(request: Request): Boolean =
        request.dataToSend()?.toString(Charsets.UTF_8)?.contains("\"clientName\":\"WEB\"") == true
}
