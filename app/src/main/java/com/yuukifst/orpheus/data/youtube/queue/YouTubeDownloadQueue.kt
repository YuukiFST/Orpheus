package com.yuukifst.orpheus.data.youtube.queue

import android.content.Context
import com.yuukifst.orpheus.data.database.YouTubeDownloadDao
import com.yuukifst.orpheus.data.youtube.YouTubeDownloadRepository
import com.yuukifst.orpheus.data.youtube.download.DownloadProgress
import com.yuukifst.orpheus.data.youtube.model.YouTubeTrack
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class YouTubeDownloadQueue @Inject constructor(
    @ApplicationContext context: Context,
    private val downloadRepository: YouTubeDownloadRepository,
    private val downloadDao: YouTubeDownloadDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queueFile = File(context.filesDir, "youtube_download_queue.json")
    private val json = Json { ignoreUnknownKeys = true }
    private val resumed = AtomicBoolean(false)

    private val lock = Any()
    private var worker: Job? = null
    private var currentTransfer: Job? = null

    private val _state = MutableStateFlow(DownloadQueueState())
    val state: StateFlow<DownloadQueueState> = _state.asStateFlow()

    private val _progress = MutableStateFlow<ActiveDownloadProgress?>(null)

    val progress: StateFlow<ActiveDownloadProgress?> = _progress.asStateFlow()

    fun resume() {
        if (!resumed.compareAndSet(false, true)) return
        scope.launch {
            restore(readSavedQueue())
            _state.collect { writeSavedQueue(it) }
        }
    }

    suspend fun enqueue(track: YouTubeTrack): EnqueueResult {
        resume()
        if (isOnDisk(track.videoId)) return EnqueueResult.ALREADY_DOWNLOADED
        return synchronized(lock) {
            val state = _state.value
            when {
                state.current?.videoId == track.videoId -> EnqueueResult.ALREADY_DOWNLOADING
                state.pending.any { it.videoId == track.videoId } -> EnqueueResult.ALREADY_QUEUED
                else -> {
                    _state.value = state.copy(
                        pending = (state.pending + track).toImmutableList(),
                        failed = state.failed.filterNot { it.track.videoId == track.videoId }.toImmutableList(),
                    )
                    startWorkerLocked()
                    EnqueueResult.ADDED
                }
            }
        }
    }

    fun downloadNext(videoId: String): Unit = synchronized(lock) {
        move(videoId, beforeVideoId = _state.value.pending.firstOrNull()?.videoId)
    }

    fun move(videoId: String, beforeVideoId: String?): Unit = synchronized(lock) {
        val state = _state.value
        val track = state.pending.firstOrNull { it.videoId == videoId }
        if (track == null || videoId == beforeVideoId) return@synchronized
        val rest = state.pending.filterNot { it.videoId == videoId }
        val target = if (beforeVideoId == null) {
            rest.size
        } else {
            rest.indexOfFirst { it.videoId == beforeVideoId }.coerceAtLeast(0)
        }
        val reordered = rest.toMutableList().apply { add(target, track) }
        _state.value = state.copy(pending = reordered.toImmutableList())
    }

    fun remove(videoId: String): Unit = synchronized(lock) {
        val state = _state.value
        val isCurrent = state.current?.videoId == videoId
        _state.value = state.copy(
            current = state.current.takeUnless { isCurrent },
            pending = state.pending.filterNot { it.videoId == videoId }.toImmutableList(),
            failed = state.failed.filterNot { it.track.videoId == videoId }.toImmutableList(),
        )
        if (isCurrent) currentTransfer?.cancel()
    }

    fun retry(videoId: String) = requeueFailed { it.track.videoId == videoId }

    fun retryAllFailed() = requeueFailed { true }

    private fun requeueFailed(predicate: (FailedDownload) -> Boolean): Unit = synchronized(lock) {
        val state = _state.value
        val (requeued, stillFailed) = state.failed.partition(predicate)
        if (requeued.isEmpty()) return@synchronized
        _state.value = state.copy(
            pending = (state.pending + requeued.map { it.track }).toImmutableList(),
            failed = stillFailed.toImmutableList(),
        )
        startWorkerLocked()
    }

    private fun startWorkerLocked() {
        if (worker != null) return
        worker = scope.launch {
            while (true) {
                val track = takeNextOrStop() ?: break
                downloadOne(track)
            }
        }
    }

    private fun takeNextOrStop(): YouTubeTrack? = synchronized(lock) {
        val state = _state.value
        val next = state.pending.firstOrNull()
        if (next == null) {
            worker = null
            return@synchronized null
        }
        _state.value = state.copy(current = next, pending = state.pending.drop(1).toImmutableList())
        next
    }

    private suspend fun downloadOne(track: YouTubeTrack) {
        val speedMeter = TransferSpeedMeter()
        _progress.value = ActiveDownloadProgress(track.videoId, DownloadProgress(0L, null), 0L)
        _state.value.pending.firstOrNull()?.let { next -> scope.launch { downloadRepository.prepare(next) } }

        val transfer = scope.async(start = CoroutineStart.LAZY) {
            downloadRepository.download(track) { progress ->
                _progress.value = ActiveDownloadProgress(
                    videoId = track.videoId,
                    progress = progress,
                    bytesPerSecond = speedMeter.sample(progress.bytesDownloaded),
                )
            }
        }
        val removedBeforeStart = synchronized(lock) {
            val removed = _state.value.current?.videoId != track.videoId
            if (!removed) currentTransfer = transfer
            removed
        }
        if (removedBeforeStart) {
            transfer.cancel()
            _progress.value = null
            return
        }

        val result = try {
            transfer.await()
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            null
        } catch (e: Exception) {
            Result.failure(e)
        }
        _progress.value = null
        synchronized(lock) {
            currentTransfer = null
            val state = _state.value
            if (state.current?.videoId != track.videoId) return@synchronized
            val error = result?.exceptionOrNull()?.takeUnless { it is CancellationException }
            if (error != null) Timber.w(error, "YouTube download failed for %s", track.videoId)
            _state.value = state.copy(
                current = null,
                failed = if (error == null) {
                    state.failed
                } else {
                    (state.failed + FailedDownload(track, error.message.orEmpty())).toImmutableList()
                },
            )
        }
    }

    private suspend fun isOnDisk(videoId: String): Boolean = withContext(Dispatchers.IO) {
        val entity = downloadDao.getByVideoId(videoId) ?: return@withContext false
        File(entity.filePath).exists()
    }

    private fun restore(saved: PersistedDownloadQueue): Unit = synchronized(lock) {
        val live = _state.value
        val restoredPending = (listOfNotNull(saved.current) + saved.pending)
            .filterNot { live.containsVideo(it.videoId) }
        val restoredFailed = saved.failed.filterNot { live.containsVideo(it.track.videoId) }
        _state.value = live.copy(
            pending = (restoredPending + live.pending).toImmutableList(),
            failed = (restoredFailed + live.failed).toImmutableList(),
        )
        startWorkerLocked()
    }

    private fun readSavedQueue(): PersistedDownloadQueue {
        if (!queueFile.exists()) return PersistedDownloadQueue()
        return runCatching { json.decodeFromString(PersistedDownloadQueue.serializer(), queueFile.readText()) }
            .onFailure { Timber.w(it, "Discarding unreadable YouTube download queue") }
            .getOrDefault(PersistedDownloadQueue())
    }

    private fun writeSavedQueue(state: DownloadQueueState) {
        val saved = PersistedDownloadQueue(state.current, state.pending, state.failed)
        val tempFile = File(queueFile.parentFile, "${queueFile.name}.tmp")
        runCatching {
            tempFile.writeText(json.encodeToString(PersistedDownloadQueue.serializer(), saved))
            check(tempFile.renameTo(queueFile)) { "rename failed" }
        }.onFailure { Timber.w(it, "Could not save YouTube download queue") }
    }
}
