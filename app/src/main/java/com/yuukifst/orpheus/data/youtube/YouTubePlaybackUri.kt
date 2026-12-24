package com.yuukifst.orpheus.data.youtube

private const val YOUTUBE_PLAYBACK_FRAGMENT_PREFIX = "orpheus_yt="
private const val YOUTUBE_MEDIA_ID_PREFIX = "youtube_"
private const val YOUTUBE_AUDIO_CACHE_KEY_PREFIX = "yt-audio:"

fun youtubePlaybackUri(videoId: String): String =
    "https://www.youtube.com/watch?v=$videoId#$YOUTUBE_PLAYBACK_FRAGMENT_PREFIX$videoId"

fun youtubeVideoIdFromPlaybackUri(uri: String?): String? =
    uri?.substringAfter("#$YOUTUBE_PLAYBACK_FRAGMENT_PREFIX", missingDelimiterValue = "")
        ?.takeIf { it.isNotBlank() }

fun youtubeVideoIdFromMediaId(mediaId: String?): String? =
    mediaId?.takeIf { it.startsWith(YOUTUBE_MEDIA_ID_PREFIX) }
        ?.removePrefix(YOUTUBE_MEDIA_ID_PREFIX)
        ?.takeIf { it.isNotBlank() }

fun youtubeAudioCacheKey(videoId: String, fileId: String): String =
    "$YOUTUBE_AUDIO_CACHE_KEY_PREFIX$videoId:$fileId"

fun isYouTubeAudioCacheKey(key: String?): Boolean =
    key?.startsWith(YOUTUBE_AUDIO_CACHE_KEY_PREFIX) == true
