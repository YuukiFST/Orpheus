package com.yuukifst.orpheus.presentation.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.youtube.queue.ActiveDownloadProgress
import com.yuukifst.orpheus.presentation.viewmodel.TrackDownloadStatus
import kotlinx.coroutines.flow.StateFlow

/** Queued, downloading (determinate once the size is known) or downloaded mark beside a search result. */
@Composable
internal fun YouTubeDownloadStatusIndicator(
    videoId: String,
    status: TrackDownloadStatus,
    downloadProgress: StateFlow<ActiveDownloadProgress?>,
) {
    Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
        when (status) {
            TrackDownloadStatus.QUEUED -> Icon(
                imageVector = Icons.Rounded.HourglassEmpty,
                contentDescription = stringResource(R.string.downloads_cd_queued),
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TrackDownloadStatus.DOWNLOADED -> Icon(
                imageVector = Icons.Rounded.DownloadDone,
                contentDescription = stringResource(R.string.downloads_cd_downloaded),
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            TrackDownloadStatus.DOWNLOADING -> {
                // Collected here so progress ticks recompose only this indicator, not the result list.
                val active by downloadProgress.collectAsStateWithLifecycle()
                val progress = active?.takeIf { it.videoId == videoId }?.progress
                val total = progress?.totalBytes?.takeIf { it > 0L }
                val description = stringResource(R.string.downloads_cd_downloading)
                if (progress != null && total != null) {
                    CircularProgressIndicator(
                        progress = { (progress.bytesDownloaded.toFloat() / total).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .size(20.dp)
                            .semantics { contentDescription = description },
                        strokeWidth = 2.dp,
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(20.dp)
                            .semantics { contentDescription = description },
                        strokeWidth = 2.dp,
                    )
                }
            }
        }
    }
}
