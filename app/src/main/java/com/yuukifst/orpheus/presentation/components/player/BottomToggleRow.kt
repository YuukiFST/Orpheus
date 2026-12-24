package com.yuukifst.orpheus.presentation.components.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.yuukifst.orpheus.R

/** Shuffle, repeat and favorite as plain icons; the ones that are on wear the accent. */
@Composable
fun BottomToggleRow(
    modifier: Modifier,
    isShuffleEnabled: Boolean,
    repeatMode: Int,
    isFavoriteProvider: () -> Boolean,
    onShuffleToggle: () -> Unit,
    onRepeatToggle: () -> Unit,
    onFavoriteToggle: () -> Unit,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val isFavorite = isFavoriteProvider()
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayerToggleIcon(
            iconId = R.drawable.rounded_shuffle_24,
            contentDescription = "Shuffle",
            active = isShuffleEnabled,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            onClick = onShuffleToggle
        )
        PlayerToggleIcon(
            iconId = if (repeatMode == Player.REPEAT_MODE_ONE) R.drawable.rounded_repeat_one_24 else R.drawable.rounded_repeat_24,
            contentDescription = "Repeat",
            active = repeatMode != Player.REPEAT_MODE_OFF,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            onClick = onRepeatToggle
        )
        PlayerToggleIcon(
            iconId = if (isFavorite) R.drawable.round_favorite_24 else R.drawable.rounded_favorite_24,
            contentDescription = "Favorite",
            active = isFavorite,
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            onClick = onFavoriteToggle
        )
    }
}

/** One 48 dp icon of a player row: accent while [active], quiet otherwise. */
@Composable
internal fun PlayerToggleIcon(
    iconId: Int,
    contentDescription: String,
    active: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp)) {
        Icon(
            painter = painterResource(iconId),
            contentDescription = contentDescription,
            tint = if (active) activeColor else inactiveColor
        )
    }
}
