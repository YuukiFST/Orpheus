package com.yuukifst.orpheus.data.youtube

import com.yuukifst.orpheus.data.youtube.download.YouTubeAudioExtractRequests
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class YouTubeDownloaderImpl @Inject constructor(
    sharedClient: OkHttpClient,
) : Downloader() {
    private val client: OkHttpClient = sharedClient.newBuilder()
        // The shared pool drops idle sockets after 30 s, so a tap after a pause paid two TLS handshakes.
        .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val requestScope = ThreadLocal<YouTubeHttpScope?>()
    private val activeCalls = ConcurrentHashMap<okhttp3.Call, YouTubeHttpScope>()

    override fun execute(request: Request): Response {
        if (requestScope.get() == YouTubeHttpScope.STREAM) {
            return YouTubeAudioExtractRequests.execute(request, ::executeOverNetwork)
        }
        return executeOverNetwork(request)
    }

    private fun executeOverNetwork(request: Request): Response {
        val httpRequest = okhttp3.Request.Builder()
            .url(request.url())
            .method(request.httpMethod(), request.dataToSend()?.toRequestBody())
            .apply {
                request.headers().forEach { (key, values) ->
                    values.forEach { value -> addHeader(key, value) }
                }
            }
            .build()

        val call = client.newCall(httpRequest)
        val scope = requestScope.get() ?: YouTubeHttpScope.STREAM
        activeCalls[call] = scope
        try {
            val httpResponse = call.execute()
            if (httpResponse.code == 429) {
                httpResponse.close()
                throw ReCaptchaException("HTTP 429", request.url())
            }

            val body = httpResponse.body.string()
            val responseHeaders = mutableMapOf<String, List<String>>()
            httpResponse.headers.forEach { (name, value) ->
                responseHeaders[name] = (responseHeaders[name] ?: emptyList()) + value
            }

            return Response(
                httpResponse.code,
                httpResponse.message,
                responseHeaders,
                body,
                httpResponse.request.url.toString(),
            )
        } finally {
            activeCalls.remove(call)
        }
    }

    fun <T> runAsSearch(block: () -> T): T = runAs(YouTubeHttpScope.SEARCH, block)

    fun <T> runAsStream(block: () -> T): T = runAs(YouTubeHttpScope.STREAM, block)

    private fun <T> runAs(scope: YouTubeHttpScope, block: () -> T): T {
        val previous = requestScope.get()
        requestScope.set(scope)
        return try {
            block()
        } finally {
            requestScope.set(previous)
        }
    }

    fun cancelActiveRequest() {
        cancelCalls(YouTubeHttpScope.SEARCH)
    }

    internal fun cancelCalls(scope: YouTubeHttpScope) {
        val snapshot = activeCalls.entries.filter { it.value == scope }
        snapshot.forEach { (call, _) ->
            activeCalls.remove(call)
            runCatching { call.cancel() }
        }
    }

    /** Opens connections, all at once, to the hosts search, suggestions and a stream extract call. */
    fun warmUpConnection() {
        WARM_UP_URLS.forEach { url ->
            client.newCall(okhttp3.Request.Builder().url(url).head().build()).enqueue(
                object : okhttp3.Callback {
                    override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) = response.close()
                    override fun onFailure(call: okhttp3.Call, e: java.io.IOException) = Unit
                },
            )
        }
    }

    private companion object {
        val WARM_UP_URLS = listOf(
            "https://youtubei.googleapis.com",
            "https://www.youtube.com",
            "https://suggestqueries-clients6.youtube.com",
        )
    }
}

internal enum class YouTubeHttpScope {
    SEARCH,
    STREAM,
}
