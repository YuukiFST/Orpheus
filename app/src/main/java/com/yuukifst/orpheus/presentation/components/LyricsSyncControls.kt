package com.yuukifst.orpheus.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing

/** Shifts the synced lyrics in steps; the middle one shows the offset and resets it, in [accentColor] while set. */
@Composable
fun LyricsSyncControls(
    modifier: Modifier = Modifier,
    offsetMillis: Int,
    onOffsetChange: (Int) -> Unit,
    backgroundColor: Color,
    accentColor: Color,
    onAccentColor: Color,
    onBackgroundColor: Color
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xxs)
    ) {
        SyncButton(
            text = stringResource(R.string.presentation_batch_g_lyrics_offset_minus_half),
            onClick = { onOffsetChange(offsetMillis - 500) },
            weight = 1f,
            containerColor = backgroundColor,
            contentColor = onBackgroundColor
        )
        SyncButton(
            text = stringResource(R.string.presentation_batch_g_lyrics_offset_minus_point_one),
            onClick = { onOffsetChange(offsetMillis - 100) },
            weight = 1f,
            containerColor = backgroundColor,
            contentColor = onBackgroundColor
        )
        SyncButton(
            text = if (offsetMillis == 0) {
                stringResource(R.string.presentation_batch_g_lyrics_offset_zero)
            } else {
                stringResource(R.string.presentation_batch_g_lyrics_offset_seconds_fmt, offsetMillis / 1000f)
            },
            onClick = { onOffsetChange(0) },
            weight = 1.3f,
            containerColor = if (offsetMillis != 0) accentColor else Color.Transparent,
            contentColor = if (offsetMillis != 0) onAccentColor else onBackgroundColor,
            enabled = offsetMillis != 0
        )
        SyncButton(
            text = stringResource(R.string.presentation_batch_g_lyrics_offset_plus_point_one),
            onClick = { onOffsetChange(offsetMillis + 100) },
            weight = 1f,
            containerColor = backgroundColor,
            contentColor = onBackgroundColor
        )
        SyncButton(
            text = stringResource(R.string.presentation_batch_g_lyrics_offset_plus_half),
            onClick = { onOffsetChange(offsetMillis + 500) },
            weight = 1f,
            containerColor = backgroundColor,
            contentColor = onBackgroundColor
        )
    }
}

@Composable
private fun RowScope.SyncButton(
    text: String,
    onClick: () -> Unit,
    weight: Float,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean = true
) {
    OrpheusButton(
        onClick = onClick,
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight(),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor,
            disabledContentColor = contentColor
        ),
        elevation = null,
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
