package com.yuukifst.orpheus.data.youtube.download

data class DownloadProgress(
    val bytesDownloaded: Long,
    val totalBytes: Long?,
)
