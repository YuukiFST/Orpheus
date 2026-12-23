package com.yuukifst.orpheus.utils

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

object AlbumArtCacheManager {
    
    private const val TAG = "AlbumArtCacheManager"
    
    
    private const val CACHE_PREFIX = "song_art_"
    
    private const val NO_ART_SUFFIX = "_no.jpg"
    
    private const val CLEANUP_PERCENTAGE = 0.25
    
    private val cleanupMutex = Mutex()
    
    @Volatile
    private var lastCleanupTime = 0L

    @Volatile
    var configuredCacheLimitMb: Long = 200L
    
    private const val MIN_CLEANUP_INTERVAL_MS = 5 * 60 * 1000L

    private data class CacheEvictionCandidate(
        val file: File,
        val lastModifiedSnapshot: Long,
        val absolutePathSnapshot: String
    )
    
    suspend fun cleanCacheIfNeeded(context: Context, maxCacheSizeMb: Long = 200L): Int {
        val maxCacheSizeBytes = maxCacheSizeMb * 1024 * 1024
        return cleanCacheIfNeededInternal(context, maxCacheSizeBytes)
    }

    private suspend fun cleanCacheIfNeededInternal(context: Context, maxCacheSizeBytes: Long): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (now - lastCleanupTime < MIN_CLEANUP_INTERVAL_MS) {
            return@withContext 0
        }
        
        cleanupMutex.withLock {
            if (now - lastCleanupTime < MIN_CLEANUP_INTERVAL_MS) {
                return@withLock 0
            }
            
            val cacheDir = AlbumArtUtils.getAlbumArtDir(context)
            val artFiles = getAlbumArtFiles(cacheDir)
            
            if (artFiles.isEmpty()) {
                return@withLock 0
            }
            
            val currentSize = artFiles.sumOf { it.length() }
            
            if (currentSize <= maxCacheSizeBytes) {
                return@withLock 0
            }
            
            Timber.tag(TAG).d("Cache size ${currentSize / 1024 / 1024}MB exceeds limit, cleaning...")
            
            val filesToDelete = snapshotFilesForCleanup(
                artFiles = artFiles,
                cleanupPercentage = CLEANUP_PERCENTAGE
            )
            
            var deletedCount = 0
            var freedBytes = 0L
            
            for (file in filesToDelete) {
                val size = file.length()
                if (file.delete()) {
                    deletedCount++
                    freedBytes += size
                }
            }
            
            lastCleanupTime = System.currentTimeMillis()
            
            Timber.tag(TAG).d("Cleaned $deletedCount files, freed ${freedBytes / 1024}KB")
            
            deletedCount
        }
    }
    
    suspend fun cleanOrphanedCacheFiles(
        context: Context,
        validSongIds: Set<Long>
    ): Int = withContext(Dispatchers.IO) {
        cleanupMutex.withLock {
            val cacheDir = AlbumArtUtils.getAlbumArtDir(context)
            val allArtFiles = getAllAlbumArtRelatedFiles(cacheDir)
            
            if (allArtFiles.isEmpty()) {
                return@withLock 0
            }
            
            var deletedCount = 0
            
            for (file in allArtFiles) {
                val songId = extractSongIdFromFilename(file.name)
                if (songId != null && songId !in validSongIds) {
                    if (file.delete()) {
                        deletedCount++
                    }
                }
            }
            
            if (deletedCount > 0) {
                Timber.tag(TAG).d("Cleaned $deletedCount orphaned album art files")
            }
            
            deletedCount
        }
    }
    
    
    
    
    
    private fun getAlbumArtFiles(cacheDir: File): List<File> {
        return cacheDir.listFiles { file ->
            file.isFile &&
            file.name.startsWith(CACHE_PREFIX) &&
            !file.name.contains(NO_ART_SUFFIX)
        }?.toList() ?: emptyList()
    }

    internal fun snapshotFilesForCleanup(
        artFiles: List<File>,
        cleanupPercentage: Double
    ): List<File> {
        if (artFiles.isEmpty()) return emptyList()

        val deleteCount = (artFiles.size * cleanupPercentage).toInt().coerceAtLeast(1)

        return artFiles.asSequence()
            .map { file ->
                CacheEvictionCandidate(
                    file = file,
                    lastModifiedSnapshot = file.lastModified(),
                    absolutePathSnapshot = file.absolutePath
                )
            }
            .sortedWith(
                compareBy<CacheEvictionCandidate> { it.lastModifiedSnapshot }
                    .thenBy { it.absolutePathSnapshot }
            )
            .take(deleteCount)
            .map(CacheEvictionCandidate::file)
            .toList()
    }
    
    private fun getAllAlbumArtRelatedFiles(cacheDir: File): List<File> {
        return cacheDir.listFiles { file ->
            file.isFile && file.name.startsWith(CACHE_PREFIX)
        }?.toList() ?: emptyList()
    }
    
    private fun extractSongIdFromFilename(filename: String): Long? {
        return try {
            val withoutPrefix = filename.removePrefix(CACHE_PREFIX)
            
            val idPart = withoutPrefix
                .substringBefore("_")
                .substringBefore(".")
            
            idPart.toLongOrNull()
        } catch (e: Exception) {
            null
        }
    }
}
