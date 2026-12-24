import com.yuukifst.orpheus.data.youtube.download.YouTubeAudioExtractRequests
import com.yuukifst.orpheus.data.youtube.download.YouTubeAudioTransfer
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private const val FIXTURE_VIDEO_ID = "dQw4w9WgXcQ"
private const val WARM_FIXTURE_VIDEO_ID = "jNQXAC9IVRw"

private class BenchDownloader(private val client: OkHttpClient) : Downloader() {
    val requests = AtomicInteger()

    override fun execute(request: Request): Response = YouTubeAudioExtractRequests.execute(request, ::send)

    private fun send(request: Request): Response {
        requests.incrementAndGet()
        val httpRequest = okhttp3.Request.Builder()
            .url(request.url())
            .method(request.httpMethod(), request.dataToSend()?.toRequestBody())
            .apply {
                request.headers().forEach { (key, values) -> values.forEach { addHeader(key, it) } }
            }
            .build()
        client.newCall(httpRequest).execute().use { response ->
            val headers = mutableMapOf<String, List<String>>()
            response.headers.forEach { (name, value) -> headers[name] = (headers[name] ?: emptyList()) + value }
            return Response(response.code, response.message, headers, response.body.string(), response.request.url.toString())
        }
    }
}

private fun extractFixtureStream(videoId: String = FIXTURE_VIDEO_ID): AudioStream {
    val info = StreamInfo.getInfo("https://www.youtube.com/watch?v=$videoId")
    val original = info.audioStreams.filter { it.audioTrackType == AudioTrackType.ORIGINAL }
        .ifEmpty { info.audioStreams }
    return original.filter { it.format == MediaFormat.M4A }.maxByOrNull { it.averageBitrate }
        ?: error("No M4A audio stream for $videoId")
}

private fun timeUs(block: () -> Unit): Long {
    val start = System.nanoTime()
    block()
    return (System.nanoTime() - start) / 1_000
}

fun main() {
    val extractClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
    val downloader = BenchDownloader(extractClient)
    NewPipe.init(downloader)

    val extractStart = System.nanoTime()
    val stream = extractFixtureStream()
    val extractUs = (System.nanoTime() - extractStart) / 1_000
    val extractRequests = downloader.requests.get()
    val expectedBytes = stream.itagItem?.contentLength?.takeIf { it > 0 }

    val dir = Files.createTempDirectory("download-bench").toFile()
    val target = dir.resolve("$FIXTURE_VIDEO_ID.m4a")
    val downloadClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    val transfer = YouTubeAudioTransfer(
        client = downloadClient,
        connections = System.getenv("BENCH_CONNECTIONS")?.toInt() ?: YouTubeAudioTransfer.DEFAULT_CONNECTIONS,
        chunkBytes = System.getenv("BENCH_CHUNK_KIB")?.toLong()?.times(1024) ?: YouTubeAudioTransfer.DEFAULT_CHUNK_BYTES,
    )
    try {
        val transferStart = System.nanoTime()
        runBlocking {
            transfer.transfer(
                url = stream.content,
                knownSize = expectedBytes,
                target = target,
                refreshUrl = { extractFixtureStream().content },
            )
        }
        val transferUs = (System.nanoTime() - transferStart) / 1_000
        check(expectedBytes == null || target.length() == expectedBytes) {
            "Downloaded ${target.length()} bytes, the stream reports $expectedBytes"
        }
        val extractWarmUs = timeUs { extractFixtureStream(WARM_FIXTURE_VIDEO_ID) }
        println(
            """{"extract_us":$extractUs,"transfer_us":$transferUs,"bytes":${target.length()},""" +
                """"extract_warm_us":$extractWarmUs,"extract_requests":$extractRequests}""",
        )
    } finally {
        dir.deleteRecursively()
        downloadClient.dispatcher.executorService.shutdown()
        extractClient.dispatcher.executorService.shutdown()
    }
}
