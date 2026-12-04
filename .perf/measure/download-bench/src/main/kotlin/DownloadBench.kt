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

private const val FIXTURE_VIDEO_ID = "dQw4w9WgXcQ"

/** Minimal NewPipe downloader, the same request mapping as the app's YouTubeDownloaderImpl. */
private class BenchDownloader(private val client: OkHttpClient) : Downloader() {
    override fun execute(request: Request): Response {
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

/** The app's download pick: original audio track, M4A, highest bitrate. */
private fun extractFixtureStream(): AudioStream {
    val info = StreamInfo.getInfo("https://www.youtube.com/watch?v=$FIXTURE_VIDEO_ID")
    val original = info.audioStreams.filter { it.audioTrackType == AudioTrackType.ORIGINAL }
        .ifEmpty { info.audioStreams }
    return original.filter { it.format == MediaFormat.M4A }.maxByOrNull { it.averageBitrate }
        ?: error("No M4A audio stream for $FIXTURE_VIDEO_ID")
}

/**
 * One measured download of the fixture: prints `{"extract_us":..,"transfer_us":..,"bytes":..}` on its
 * last line. extract_us spans the player request and stream selection; transfer_us spans the first
 * audio request until the file is complete on disk. BENCH_CONNECTIONS and BENCH_CHUNK_KIB override
 * the engine defaults for tuning sweeps.
 */
fun main() {
    val extractClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
    NewPipe.init(BenchDownloader(extractClient))

    val extractStart = System.nanoTime()
    val stream = extractFixtureStream()
    val extractUs = (System.nanoTime() - extractStart) / 1_000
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
        println("""{"extract_us":$extractUs,"transfer_us":$transferUs,"bytes":${target.length()}}""")
    } finally {
        dir.deleteRecursively()
        downloadClient.dispatcher.executorService.shutdown()
        extractClient.dispatcher.executorService.shutdown()
    }
}
