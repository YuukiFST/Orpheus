package com.yuukifst.orpheus.utils
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object FileDeletionUtils {
    suspend fun deleteFile(context: Context, filePath: String): Boolean {
        return try {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    deleteFileAndroid11Plus(context, filePath)
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    deleteFileAndroid10(context, filePath)
                }
                else -> {
                    deleteFileLegacy(filePath)
                }
            }
        } catch (e: Exception) {
            false
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private suspend fun deleteFileAndroid11Plus(context: Context, filePath: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(filePath)
                if (!file.exists()) return@withContext true

                val uri = MediaStorePermissionHelper.getMediaStoreUri(context, filePath)
                if (uri != null) {
                    val rowsDeleted = context.contentResolver.delete(uri, null, null)
                    rowsDeleted > 0
                } else {
                    false
                }
            } catch (e: SecurityException) {
                false
            } catch (e: Exception) {
                false
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private suspend fun deleteFileAndroid10(context: Context, filePath: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(filePath)
                if (!file.exists()) return@withContext true

                val uri = MediaStorePermissionHelper.getMediaStoreUri(context, filePath)
                return@withContext if (uri != null) {
                    val rowsDeleted = context.contentResolver.delete(uri, null, null)
                    rowsDeleted > 0
                } else {
                    file.delete()
                }
            } catch (e: Exception) {
                false
            }
        }
    }

    private suspend fun deleteFileLegacy(filePath: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(filePath)
                if (!file.exists()) return@withContext true

                file.delete()
            } catch (e: Exception) {
                false
            }
        }
    }

    data class FileInfo(
        val exists: Boolean,
        val isFile: Boolean,
        val size: Long,
        val canRead: Boolean,
        val canWrite: Boolean
    )

    suspend fun getFileInfo(filePath: String): FileInfo {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(filePath)
                FileInfo(
                    exists = file.exists(),
                    isFile = file.isFile,
                    size = if (file.exists()) file.length() else 0,
                    canRead = file.canRead(),
                    canWrite = file.canWrite()
                )
            } catch (e: Exception) {
                FileInfo(false, false, 0, false, false)
            }
        }
    }
}
