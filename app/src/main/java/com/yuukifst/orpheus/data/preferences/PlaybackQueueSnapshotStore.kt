package com.yuukifst.orpheus.data.preferences

import android.util.AtomicFile
import com.yuukifst.orpheus.data.model.PlaybackQueueSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File

/** The part of a [PlaybackQueueSnapshot] that changes while the queue itself stays the same. */
@Serializable
data class PlaybackQueuePosition(
    val currentMediaId: String,
    val currentIndex: Int,
    val currentPositionMs: Long,
    val playWhenReady: Boolean,
    val repeatMode: Int,
    val shuffleEnabled: Boolean,
    val savedAtEpochMs: Long = System.currentTimeMillis(),
)

/**
 * Keeps the playback queue out of the settings DataStore, so a position save rewrites a few bytes
 * instead of the whole settings file and does not wake every settings flow.
 */
internal class PlaybackQueueSnapshotStore(
    directory: File,
    private val json: Json,
) {
    private val queueFile = AtomicFile(File(directory, "playback_queue_snapshot.json"))
    private val positionFile = AtomicFile(File(directory, "playback_queue_position.json"))
    private val mutex = Mutex()
    private var loaded = false
    private var cached: PlaybackQueueSnapshot? = null

    /** Decodes once per process; [readLegacy] and [removeLegacy] migrate the old settings key. */
    suspend fun read(
        readLegacy: suspend () -> String?,
        removeLegacy: suspend () -> Unit,
    ): PlaybackQueueSnapshot? = mutex.withLock {
        if (loaded) return@withLock cached
        val legacyRaw = readLegacy()
        cached = withContext(Dispatchers.IO) {
            if (legacyRaw != null) {
                val legacy = runCatching { json.decodeFromString<PlaybackQueueSnapshot>(legacyRaw) }.getOrNull()
                writeQueueFile(legacy)
                legacy
            } else {
                readQueueFile()
            }
        }
        if (legacyRaw != null) removeLegacy()
        loaded = true
        cached
    }

    suspend fun write(snapshot: PlaybackQueueSnapshot?, removeLegacy: suspend () -> Unit) = mutex.withLock {
        val value = snapshot?.takeIf { it.items.isNotEmpty() }
        withContext(Dispatchers.IO) { writeQueueFile(value) }
        if (!loaded) {
            // A newer queue exists, so a legacy value read later would restore stale state.
            removeLegacy()
            loaded = true
        }
        cached = value
    }

    /** Returns false when no saved queue holds [position]'s item, so the caller writes the full queue. */
    suspend fun writePosition(position: PlaybackQueuePosition): Boolean = mutex.withLock {
        val base = cached?.takeIf { it.savedAtEpochMs <= position.savedAtEpochMs } ?: return@withLock false
        val merged = base.withPosition(position) ?: return@withLock false
        withContext(Dispatchers.IO) {
            writeAtomic(positionFile, json.encodeToString(PlaybackQueuePosition.serializer(), position))
        }
        cached = merged
        true
    }

    private fun readQueueFile(): PlaybackQueueSnapshot? {
        val snapshot = readAtomic(queueFile)
            ?.let { raw -> runCatching { json.decodeFromString<PlaybackQueueSnapshot>(raw) }.getOrNull() }
            ?: return null
        val position = readAtomic(positionFile)
            ?.let { raw -> runCatching { json.decodeFromString<PlaybackQueuePosition>(raw) }.getOrNull() }
            ?.takeIf { it.savedAtEpochMs >= snapshot.savedAtEpochMs }
            ?: return snapshot
        return snapshot.withPosition(position) ?: snapshot
    }

    private fun writeQueueFile(snapshot: PlaybackQueueSnapshot?) {
        if (snapshot == null) {
            queueFile.delete()
        } else {
            writeAtomic(queueFile, json.encodeToString(PlaybackQueueSnapshot.serializer(), snapshot))
        }
        positionFile.delete()
    }

    private fun readAtomic(file: AtomicFile): String? =
        runCatching { file.readFully().toString(Charsets.UTF_8) }.getOrNull()

    private fun writeAtomic(file: AtomicFile, text: String) {
        file.baseFile.parentFile?.mkdirs()
        val stream = file.startWrite()
        try {
            stream.write(text.toByteArray(Charsets.UTF_8))
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
    }
}

internal fun PlaybackQueueSnapshot.withPosition(position: PlaybackQueuePosition): PlaybackQueueSnapshot? {
    val index = position.currentIndex.takeIf { items.getOrNull(it)?.mediaId == position.currentMediaId }
        ?: items.indexOfFirst { it.mediaId == position.currentMediaId }.takeIf { it >= 0 }
        ?: return null
    return copy(
        currentMediaId = position.currentMediaId,
        currentIndex = index,
        currentPositionMs = position.currentPositionMs,
        playWhenReady = position.playWhenReady,
        repeatMode = position.repeatMode,
        shuffleEnabled = position.shuffleEnabled,
        savedAtEpochMs = position.savedAtEpochMs,
    )
}
