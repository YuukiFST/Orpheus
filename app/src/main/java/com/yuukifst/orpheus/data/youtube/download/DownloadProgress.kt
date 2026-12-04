package com.yuukifst.orpheus.data.youtube.download

/** Transfer progress of one YouTube download; [totalBytes] is null while the size is unknown. */
data class DownloadProgress(
    val bytesDownloaded: Long,
    val totalBytes: Long?,
)
