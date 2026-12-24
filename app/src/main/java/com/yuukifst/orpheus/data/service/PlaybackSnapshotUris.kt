package com.yuukifst.orpheus.data.service

import com.yuukifst.orpheus.data.model.PlaybackQueueItemSnapshot
import com.yuukifst.orpheus.data.youtube.youtubePlaybackUri
import com.yuukifst.orpheus.data.youtube.youtubeVideoIdFromMediaId
import com.yuukifst.orpheus.data.youtube.youtubeVideoIdFromPlaybackUri

internal fun snapshotPlaybackUriString(item: PlaybackQueueItemSnapshot): String {
    if (youtubeVideoIdFromPlaybackUri(item.uri) != null) return item.uri
    val videoId = youtubeVideoIdFromMediaId(item.mediaId) ?: return item.uri
    val isStreamUrl = item.uri.startsWith("https://") || item.uri.startsWith("http://")
    return if (isStreamUrl) youtubePlaybackUri(videoId) else item.uri
}
