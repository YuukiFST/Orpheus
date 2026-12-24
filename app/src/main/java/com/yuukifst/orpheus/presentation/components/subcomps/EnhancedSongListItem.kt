package com.yuukifst.orpheus.presentation.components.subcomps

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.Song
import com.yuukifst.orpheus.presentation.components.ShimmerBox
import com.yuukifst.orpheus.presentation.components.SmartImage
import com.yuukifst.orpheus.presentation.components.SmartImageListTargetSize
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import com.yuukifst.orpheus.ui.theme.rememberReduceMotion
import com.yuukifst.orpheus.ui.theme.staggerEnter
import java.util.Locale

private val RowHeight = 64.dp
private val RowHeightNoArt = 52.dp
private val ArtSize = 48.dp
private val DurationLane = 40.dp

/**
 * A song on the page itself: 48 dp cover, title and artist, duration in a fixed lane and a more button.
 * The playing row tints toward the accent and swaps the duration for the moving equalizer.
 */
@Composable
fun EnhancedSongListItem(
    modifier: Modifier = Modifier,
    song: Song,
    isPlaying: Boolean,
    isCurrentSong: Boolean = false,
    isLoading: Boolean = false,
    showAlbumArt: Boolean = true,
    customShape: Shape? = null,
    isSelected: Boolean = false,
    selectionIndex: Int? = null,
    isSelectionMode: Boolean = false,
    enterIndex: Int? = null,
    onLongPress: () -> Unit = {},
    onMoreOptionsClick: (Song) -> Unit,
    onClick: () -> Unit
) {
    val baseModifier = if (enterIndex != null) modifier.staggerEnter(enterIndex) else modifier
    val minHeight = if (showAlbumArt) RowHeight else RowHeightNoArt

    if (isLoading) {
        SongRowSkeleton(modifier = baseModifier, showAlbumArt = showAlbumArt, minHeight = minHeight)
        return
    }

    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    val isHighlighted = isCurrentSong
    // Read in the draw phase: the fade repaints the row background without recomposing it.
    val highlight = animateFloatAsState(
        targetValue = if (isHighlighted) 1f else 0f,
        animationSpec = tween(OrpheusMotion.DurationFast, easing = OrpheusMotion.EaseSmoothOut),
        label = "songRowHighlight"
    )
    val selection = animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(OrpheusMotion.DurationQuick, easing = OrpheusMotion.EaseSmoothOut),
        label = "songRowSelection"
    )
    val showTrailingAction = !isSelectionMode
    val showEq = isHighlighted && !isSelectionMode
    val reduceMotion = rememberReduceMotion()

    Row(
        modifier = baseModifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(customShape ?: RectangleShape)
            .drawBehind {
                val selected = selection.value
                if (selected > 0f) drawRect(accent.copy(alpha = 0.12f * selected))
                val playing = highlight.value
                if (playing > 0f) {
                    drawRect(
                        Brush.horizontalGradient(
                            0f to accent.copy(alpha = 0.12f * playing),
                            1f to Color.Transparent
                        )
                    )
                }
            }
            .semantics(mergeDescendants = true) { selected = isSelected }
            .combinedClickable(
                role = Role.Button,
                onClick = { if (isSelectionMode) onLongPress() else onClick() },
                onLongClick = onLongPress
            )
            .padding(
                start = OrpheusSpacing.md,
                end = if (showTrailingAction) OrpheusSpacing.xxs else OrpheusSpacing.md,
                top = OrpheusSpacing.xs,
                bottom = OrpheusSpacing.xs
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showAlbumArt) {
            Box(
                modifier = Modifier
                    .size(ArtSize)
                    .clip(TerminalCornerShape)
                    .background(colors.surfaceContainerHigh)
            ) {
                SmartImage(
                    model = song.albumArtUriString,
                    contentDescription = null,
                    shape = TerminalCornerShape,
                    targetSize = SmartImageListTargetSize,
                    allowHardware = true,
                    modifier = Modifier.fillMaxSize()
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(accent.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectionIndex != null && selectionIndex >= 0) {
                            Text(
                                text = selectionIndex.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = stringResource(R.string.presentation_batch_g_list_cd_selected),
                                tint = colors.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isHighlighted) accent else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.displayArtist,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(OrpheusSpacing.sm))

        Box(
            modifier = Modifier.widthIn(min = DurationLane),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (showEq) {
                PlayingEqIcon(
                    modifier = Modifier.size(width = 18.dp, height = 16.dp),
                    color = accent,
                    isPlaying = isPlaying && !reduceMotion
                )
            } else if (song.duration > 0L) {
                Text(
                    text = formatRowDuration(song.duration),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        if (showTrailingAction) {
            IconButton(
                onClick = { onMoreOptionsClick(song) },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.presentation_batch_g_list_cd_more_for_title, song.title),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SongRowSkeleton(
    modifier: Modifier,
    showAlbumArt: Boolean,
    minHeight: Dp
) {
    val lineShape = TerminalCornerShape
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showAlbumArt) {
            ShimmerBox(
                modifier = Modifier
                    .size(ArtSize)
                    .clip(TerminalCornerShape)
            )
            Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
        }
        Column(modifier = Modifier.weight(1f)) {
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(14.dp)
                    .clip(lineShape)
            )
            Spacer(modifier = Modifier.height(6.dp))
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(11.dp)
                    .clip(lineShape)
            )
        }
        Spacer(modifier = Modifier.width(OrpheusSpacing.sm))
        ShimmerBox(
            modifier = Modifier
                .size(width = 30.dp, height = 11.dp)
                .clip(lineShape)
        )
        // The more button's lane, so text and duration line up with loaded rows.
        Spacer(modifier = Modifier.width(48.dp))
    }
}

private fun formatRowDuration(millis: Long): String {
    val totalSeconds = millis / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
