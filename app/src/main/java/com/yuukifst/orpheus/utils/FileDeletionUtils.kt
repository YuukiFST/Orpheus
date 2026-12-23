package com.yuukifst.orpheus.utils

import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object FileDeletionUtils {
    suspend fun deleteFile(context: Context, filePath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!File(filePath).exists()) return@withContext true
            val uri = MediaStorePermissionHelper.getMediaStoreUri(context, filePath) ?: return@withContext false
            context.contentResolver.delete(uri, null, null) > 0
        } catch (_: Exception) {
            false
        }
    }

    suspend fun isWritableFile(filePath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            File(filePath).run { exists() && canWrite() }
        } catch (_: Exception) {
            false
        }
    }
}
