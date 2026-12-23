package com.yuukifst.orpheus.utils

import android.media.MediaMetadataRetriever
import java.util.concurrent.atomic.AtomicInteger

object MediaMetadataRetrieverPool {
    private val createdCount = AtomicInteger(0)
    
    @PublishedApi
    internal fun acquire(): MediaMetadataRetriever {
        createdCount.incrementAndGet()
        return MediaMetadataRetriever()
    }
    
    @PublishedApi
    internal fun release(retriever: MediaMetadataRetriever) {
        try {
            retriever.release()
        } catch (_: Exception) {
        } finally {
            createdCount.decrementAndGet()
        }
    }
    
    inline fun <T> withRetriever(block: (MediaMetadataRetriever) -> T): T? {
        val retriever = acquire()
        return try {
            block(retriever)
        } catch (e: Exception) {
            null
        } finally {
            release(retriever)
        }
    }
    
    fun clear() {
    }
    
    
}
