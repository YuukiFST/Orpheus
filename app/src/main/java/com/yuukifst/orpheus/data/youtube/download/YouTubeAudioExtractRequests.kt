package com.yuukifst.orpheus.data.youtube.download

import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.io.IOException

/**
 * NewPipe's stream extract also asks YouTube for related videos and web-only metadata, one call after
 * another. Playing or downloading audio reads neither, so those calls are answered without the network.
 */
object YouTubeAudioExtractRequests {
    // NewPipe rejects JSON bodies under 50 characters.
    private const val NO_RELATED_VIDEOS = """{"responseContext":{"omitted":"related videos are not used for audio"}}"""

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

    private fun isWebClient(request: Request): Boolean =
        request.dataToSend()?.toString(Charsets.UTF_8)?.contains("\"clientName\":\"WEB\"") == true
}
