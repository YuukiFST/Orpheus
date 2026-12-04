package com.yuukifst.orpheus.data.youtube.download

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

/** Copies a resolved YouTube audio stream URL to a file. Pure JVM so the bench compiles it as is. */
class YouTubeAudioTransfer(private val client: OkHttpClient) {

    fun transfer(url: String, target: File) {
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Download failed: HTTP ${response.code}")
            response.body?.byteStream()?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Empty response body")
        }
    }
}
