package com.yuukifst.orpheus.presentation.screens

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.StrokeCap
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.rememberReduceMotion
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.animation.core.tween
import androidx.compose.material3.MenuDefaults
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.youtube.model.YouTubeTrack
import com.yuukifst.orpheus.data.youtube.queue.ActiveDownloadProgress
import com.yuukifst.orpheus.data.youtube.queue.FailedDownload
import com.yuukifst.orpheus.presentation.components.SmartImage
import com.yuukifst.orpheus.presentation.components.SmartImageYouTubeListTargetSize
import com.yuukifst.orpheus.presentation.utils.LocalAppHapticsConfig
import com.yuukifst.orpheus.presentation.utils.performAppCompatHapticFeedback
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.StateFlow
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState

internal fun pendingDownloadKey(videoId: String) = "pending_$videoId"

internal class DownloadQueueActions(
    val onCancelCurrent: (videoId: String) -> Unit,
    val onDownloadNext: (videoId: String) -> Unit,
    val onMoveToBottom: (videoId: String) -> Unit,
    val onRemove: (videoId: String) -> Unit,
    val onRetry: (videoId: String) -> Unit,
    val onRetryAll: () -> Unit,
)

internal fun LazyItemScope.downloadRowAnimation(): Modifier = Modifier.animateItem(
    fadeInSpec = tween(durationMillis = OrpheusMotion.DurationQuick, easing = OrpheusMotion.EaseSmoothOut),
    fadeOutSpec = tween(durationMillis = OrpheusMotion.DurationMicro),
    placementSpec = tween(durationMillis = OrpheusMotion.DurationQuick, easing = OrpheusMotion.EaseSmoothOut),
)

internal fun LazyListScope.downloadQueueSections(
    current: YouTubeTrack?,
    pending: ImmutableList<YouTubeTrack>,
    failed: ImmutableList<FailedDownload>,
    downloadProgress: StateFlow<ActiveDownloadProgress?>,
    reorderableState: ReorderableLazyListState,
    actions: DownloadQueueActions,
) {
    if (current != null) {
        item(key = "header_downloading") {
            DownloadSectionHeader(stringResource(R.string.downloads_section_downloading))
        }
        item(key = "current_${current.videoId}") {
            DownloadQueueRow(
                track = current,
                modifier = downloadRowAnimation(),
                details = { CurrentDownloadProgress(videoId = current.videoId, downloadProgress = downloadProgress) },
            ) {
                IconButton(onClick = { actions.onCancelCurrent(current.videoId) }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.downloads_action_cancel))
                }
            }
        }
    }

    if (pending.isNotEmpty()) {
        item(key = "header_up_next") {
            DownloadSectionHeader(stringResource(R.string.downloads_section_up_next, pending.size))
        }
        items(pending, key = { pendingDownloadKey(it.videoId) }) { track ->
            ReorderableItem(state = reorderableState, key = pendingDownloadKey(track.videoId)) { isDragging ->
                val view = LocalView.current
                val appHapticsConfig = LocalAppHapticsConfig.current
                val dragHandleModifier = Modifier.draggableHandle(
                    onDragStarted = {
                        performAppCompatHapticFeedback(view, appHapticsConfig, HapticFeedbackConstantsCompat.GESTURE_START)
                    },
                    onDragStopped = {
                        performAppCompatHapticFeedback(view, appHapticsConfig, HapticFeedbackConstantsCompat.GESTURE_END)
                    },
                )
                DownloadQueueRow(
                    track = track,
                    background = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                ) {
                    PendingDownloadMenu(
                        onDownloadNext = { actions.onDownloadNext(track.videoId) },
                        onMoveToBottom = { actions.onMoveToBottom(track.videoId) },
                        onRemove = { actions.onRemove(track.videoId) },
                    )
                    IconButton(onClick = {}, modifier = dragHandleModifier) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = stringResource(R.string.downloads_cd_reorder),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (failed.isNotEmpty()) {
        item(key = "header_failed") {
            DownloadSectionHeader(stringResource(R.string.downloads_section_failed, failed.size)) {
                OrpheusTextButton(onClick = actions.onRetryAll) {
                    Text(stringResource(R.string.downloads_action_retry_all))
                }
            }
        }
        items(failed, key = { "failed_${it.track.videoId}" }) { failure ->
            DownloadQueueRow(
                track = failure.track,
                modifier = downloadRowAnimation(),
                subtitle = failure.errorMessage.ifBlank { stringResource(R.string.downloads_failed_unknown_error) },
                subtitleColor = MaterialTheme.colorScheme.error,
            ) {
                IconButton(onClick = { actions.onRetry(failure.track.videoId) }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.downloads_action_retry))
                }
                IconButton(onClick = { actions.onRemove(failure.track.videoId) }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.downloads_action_remove))
                }
            }
        }
    }
}

@Composable
internal fun DownloadSectionHeader(
    text: String,
    action: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.xxs, top = OrpheusSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        action()
    }
}

@Composable
private fun DownloadQueueRow(
    track: YouTubeTrack,
    modifier: Modifier = Modifier,
    subtitle: String = track.channelName,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    background: Color = Color.Transparent,
    details: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .background(background)
            .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SmartImage(
            model = track.thumbnailUrl,
            contentDescription = track.effectiveTitle,
            modifier = Modifier
                .size(48.dp)
                .clip(TerminalCornerShape),
            targetSize = SmartImageYouTubeListTargetSize,
        )
        Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.effectiveTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (details != null) {
                details()
            } else {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        actions()
    }
}

@Composable
private fun CurrentDownloadProgress(
    videoId: String,
    downloadProgress: StateFlow<ActiveDownloadProgress?>,
) {
    val context = LocalContext.current
    val active by downloadProgress.collectAsStateWithLifecycle()
    val sample = active?.takeIf { it.videoId == videoId }
    val downloaded = sample?.progress?.bytesDownloaded ?: 0L
    val total = sample?.progress?.totalBytes?.takeIf { it > 0L }
    val speed = Formatter.formatShortFileSize(context, sample?.bytesPerSecond ?: 0L)
    val label = if (total != null) {
        stringResource(
            R.string.downloads_progress_with_total,
            Formatter.formatShortFileSize(context, downloaded),
            Formatter.formatShortFileSize(context, total),
            speed,
        )
    } else {
        stringResource(R.string.downloads_progress_without_total, Formatter.formatShortFileSize(context, downloaded), speed)
    }

    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    val lineModifier = Modifier
        .padding(top = OrpheusSpacing.xs)
        .fillMaxWidth()
        .height(2.dp)
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant
    when {
        total != null -> LinearProgressIndicator(
            progress = { (downloaded.toFloat() / total).coerceIn(0f, 1f) },
            modifier = lineModifier,
            color = accent,
            trackColor = track,
            strokeCap = StrokeCap.Butt,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        rememberReduceMotion() -> Box(lineModifier.background(track))
        else -> LinearProgressIndicator(
            modifier = lineModifier,
            color = accent,
            trackColor = track,
            strokeCap = StrokeCap.Butt,
            gapSize = 0.dp,
        )
    }
}

@Composable
private fun PendingDownloadMenu(
    onDownloadNext: () -> Unit,
    onMoveToBottom: () -> Unit,
    onRemove: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { showMenu = true }) {
            Icon(
                Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.downloads_cd_more_actions),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.downloads_action_download_next)) },
                onClick = {
                    showMenu = false
                    onDownloadNext()
                },
                leadingIcon = { Icon(Icons.Rounded.VerticalAlignTop, contentDescription = null) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.downloads_action_move_to_bottom)) },
                onClick = {
                    showMenu = false
                    onMoveToBottom()
                },
                leadingIcon = { Icon(Icons.Rounded.VerticalAlignBottom, contentDescription = null) },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.downloads_action_remove)) },
                onClick = {
                    showMenu = false
                    onRemove()
                },
                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                colors = MenuDefaults.itemColors(
                    textColor = MaterialTheme.colorScheme.error,
                    leadingIconColor = MaterialTheme.colorScheme.error,
                ),
            )
        }
    }
}
