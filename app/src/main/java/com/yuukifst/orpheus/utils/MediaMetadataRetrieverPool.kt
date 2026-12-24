package com.yuukifst.orpheus.utils

import android.media.MediaMetadataRetriever

object MediaMetadataRetrieverPool {
    inline fun <T> withRetriever(block: (MediaMetadataRetriever) -> T): T? {
        val retriever = MediaMetadataRetriever()
        return try {
            block(retriever)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
