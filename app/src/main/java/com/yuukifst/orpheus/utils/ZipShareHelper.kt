package com.yuukifst.orpheus.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.yuukifst.orpheus.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ZipShareHelper {
    
    private const val ZIP_CACHE_DIR = "shared_zips"
    private const val BUFFER_SIZE = 8192
    
    suspend fun createAndShareZip(
        context: Context,
        songs: List<Song>,
        onProgress: ((Float) -> Unit)? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (songs.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("No songs to share"))
            }
            
            val zipDir = File(context.cacheDir, ZIP_CACHE_DIR)
            if (!zipDir.exists()) {
                zipDir.mkdirs()
            }
            
            cleanupOldZips(zipDir)
            
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val zipFile = File(zipDir, "Orpheus_Songs_$timestamp.zip")
            
            ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zipOut ->
                val totalSongs = songs.size
                val usedNames = mutableSetOf<String>()
                
                songs.forEachIndexed { index, song ->
                    try {
                        val songUri = song.contentUriString.toUri()
                        context.contentResolver.openInputStream(songUri)?.use { inputStream ->
                            BufferedInputStream(inputStream, BUFFER_SIZE).use { bufferedIn ->
                                val baseName = sanitizeFileName(song.title)
                                val extension = getFileExtension(song.path)
                                var fileName = "$baseName.$extension"
                                var counter = 1
                                while (usedNames.contains(fileName.lowercase())) {
                                    fileName = "${baseName}_$counter.$extension"
                                    counter++
                                }
                                usedNames.add(fileName.lowercase())
                                
                                zipOut.putNextEntry(ZipEntry(fileName))
                                
                                val buffer = ByteArray(BUFFER_SIZE)
                                var bytesRead: Int
                                while (bufferedIn.read(buffer).also { bytesRead = it } != -1) {
                                    zipOut.write(buffer, 0, bytesRead)
                                }
                                
                                zipOut.closeEntry()
                            }
                        }
                    } catch (e: Exception) {
                        Timber.w(e, "Failed to add song to ZIP: ${song.title}")
                    }
                    
                    onProgress?.invoke((index + 1).toFloat() / totalSongs)
                }
            }
            
            val zipUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                zipFile
            )
            
            withContext(Dispatchers.Main) {
                shareZipFile(context, zipUri, songs.size)
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to create ZIP archive")
            Result.failure(e)
        }
    }
    
    
    
    
    
    private fun cleanupOldZips(zipDir: File) {
        try {
            val oneHourAgo = System.currentTimeMillis() - (60 * 60 * 1000)
            zipDir.listFiles()?.filter { it.lastModified() < oneHourAgo }?.forEach { 
                it.delete() 
            }
        } catch (e: Exception) {
            Timber.w(e, "Failed to cleanup old ZIP files")
        }
    }
    
    private fun shareZipFile(context: Context, zipUri: Uri, songCount: Int) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, zipUri)
            putExtra(Intent.EXTRA_SUBJECT, "Orpheus: $songCount Songs")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        
        val chooserIntent = Intent.createChooser(shareIntent, "Share $songCount songs")
        chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooserIntent)
    }
    
    private fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .replace(Regex("\\s+"), "_")
            .take(100)
    }
    
    private fun getFileExtension(path: String): String {
        val extension = path.substringAfterLast('.', "mp3")
        return if (extension.length in 1..4) extension else "mp3"
    }
}
