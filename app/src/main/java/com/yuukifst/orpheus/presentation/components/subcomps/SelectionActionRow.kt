package com.yuukifst.orpheus.presentation.components.subcomps

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape

@Composable
fun SelectionActionRow(
    onSelectAll: () -> Unit,
    onDeselect: () -> Unit,
    onOptionsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(start = OrpheusSpacing.xxs, end = OrpheusSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SelectionTextAction(
            icon = Icons.Rounded.SelectAll,
            text = stringResource(R.string.presentation_batch_g_selection_all),
            onClick = onSelectAll
        )
        SelectionTextAction(
            icon = Icons.Rounded.Deselect,
            text = stringResource(R.string.presentation_batch_g_selection_deselect),
            onClick = onDeselect
        )
        Spacer(modifier = Modifier.weight(1f))
        IconButton(
            onClick = onOptionsClick,
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(R.string.presentation_batch_g_selection_cd_more),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SelectionTextAction(icon: ImageVector, text: String, onClick: () -> Unit) {
    OrpheusTextButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 44.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
fun SelectionCountPill(
    selectedCount: Int,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = selectedCount > 0,
        enter = fadeIn(OrpheusMotion.openTween()),
        exit = fadeOut(OrpheusMotion.closeTween()),
        modifier = modifier
    ) {
        Surface(
            shape = TerminalCornerShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(OrpheusSpacing.xs)
        ) {
            Text(
                text = selectedCount.toString(),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = OrpheusSpacing.sm, vertical = 6.dp)
            )
        }
    }
}
