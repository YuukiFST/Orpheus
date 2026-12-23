package com.yuukifst.orpheus.data.youtube

import com.yuukifst.orpheus.data.database.YouTubeDownloadDao
import com.yuukifst.orpheus.data.database.YouTubeDownloadEntity
import com.yuukifst.orpheus.data.database.toDownloadEntity
import com.yuukifst.orpheus.data.media.SongMetadataEditor
import com.yuukifst.orpheus.data.database.toYouTubeTrack
import com.yuukifst.orpheus.data.youtube.download.DownloadProgress
import com.yuukifst.orpheus.data.youtube.download.YouTubeAudioTransfer
import com.yuukifst.orpheus.data.youtube.model.YouTubeTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import timber.log.Timber
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class YouTubeDownloadRepository @Inject constructor(
    private val downloadDao: YouTubeDownloadDao,
    private val streamExtractor: YouTubeStreamExtractor,
    private val playbackResolver: YouTubePlaybackResolver,
    private val metadataEditor: SongMetadataEditor,
    sharedClient: OkHttpClient,
) {
    private val audioTransfer = YouTubeAudioTransfer(
        sharedClient.newBuilder()
            .apply { interceptors().clear() }
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build(),
    )
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlightDownloads = YouTubeInFlightShare<String, YouTubeDownloadEntity>()

    suspend fun download(
        track: YouTubeTrack,
        onProgress: (DownloadProgress) -> Unit = {},
    ): Result<YouTubeTrack> = downloadEntity(track, onProgress).map { it.toYouTubeTrack() }

    suspend fun downloadedFile(track: YouTubeTrack): Result<File> =
        downloadEntity(track, onProgress = {}).map { File(it.filePath) }

    suspend fun prepare(track: YouTubeTrack) {
        try {
            val existing = withContext(Dispatchers.IO) { downloadDao.getByVideoId(track.videoId) }
            if (existing != null && File(existing.filePath).exists()) return
            streamExtractor.extractDownloadAudioWithRetry(track.videoId)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Timber.tag("YouTubeDownloadRepository").w(error, "Prepare failed for %s", track.videoId)
        }
    }

    private suspend fun downloadEntity(
        track: YouTubeTrack,
        onProgress: (DownloadProgress) -> Unit,
    ): Result<YouTubeDownloadEntity> = try {
        Result.success(
            inFlightDownloads.share(track.videoId, downloadScope, cancelWhenAbandoned = true) {
                fetchEntity(track, onProgress)
            },
        )
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    private suspend fun fetchEntity(
        track: YouTubeTrack,
        onProgress: (DownloadProgress) -> Unit,
    ): YouTubeDownloadEntity {
        val existing = downloadDao.getByVideoId(track.videoId)
        if (existing != null && File(existing.filePath).exists()) {
            return existing
        }

        val stream = streamExtractor.extractDownloadAudioWithRetry(track.videoId)
        val ext = if (stream.mimeType?.contains("webm") == true) "mka" else "m4a"
        val safeName = track.effectiveTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
        val outFile = File(playbackResolver.getOrpheusMusicDir(), "${safeName}_${track.videoId}.$ext")

        audioTransfer.transfer(
            url = stream.streamUrl,
            knownSize = stream.contentLength,
            target = outFile,
            refreshUrl = {
                streamExtractor.invalidate(track.videoId)
                val fresh = streamExtractor.extractDownloadAudioWithRetry(track.videoId)
                check(fresh.formatId == stream.formatId) { "Stream format changed during download" }
                fresh.streamUrl
            },
            onProgress = onProgress,
        )

        metadataEditor.writeYouTubeTags(
            filePath = outFile.absolutePath,
            title = track.effectiveTitle,
            thumbnailUrl = track.thumbnailUrl,
        )

        val entity = track.toDownloadEntity(outFile.absolutePath)
        downloadDao.upsert(entity)
        return entity
    }

    suspend fun delete(videoId: String) = withContext(Dispatchers.IO) {
        val entity = downloadDao.getByVideoId(videoId) ?: return@withContext
        File(entity.filePath).delete()
        downloadDao.delete(videoId)
    }

    suspend fun rename(videoId: String, displayTitle: String?) {
        downloadDao.updateDisplayTitle(videoId, displayTitle)
        val entity = downloadDao.getByVideoId(videoId) ?: return
        metadataEditor.writeYouTubeTags(
            filePath = entity.filePath,
            title = displayTitle?.takeIf { it.isNotBlank() } ?: entity.title,
            thumbnailUrl = entity.thumbnailUrl,
        )
    }
}
