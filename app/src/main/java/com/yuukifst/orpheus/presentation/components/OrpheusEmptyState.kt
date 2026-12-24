package com.yuukifst.orpheus.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton

enum class OrpheusEmptyStateSize { Page, Card, Inline }

/**
 * An empty state: a short title that names what is missing, one quiet line and at most one action.
 * [icon] is kept for callers; the only mark drawn is the resting string above the title.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun OrpheusEmptyState(
    title: String,
    body: String? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    size: OrpheusEmptyStateSize = OrpheusEmptyStateSize.Page,
) {
    if (size == OrpheusEmptyStateSize.Inline) {
        InlineEmptyState(title, actionLabel, onAction)
        return
    }
    val isPage = size == OrpheusEmptyStateSize.Page
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = OrpheusSpacing.md,
                vertical = if (isPage) OrpheusSpacing.lg else OrpheusSpacing.md
            ),
        verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)
    ) {
        Box(
            Modifier
                .padding(bottom = OrpheusSpacing.xs)
                .size(width = if (isPage) 48.dp else 32.dp, height = 1.dp)
                .background(MaterialTheme.colorScheme.outline)
        )
        Text(
            text = title,
            style = if (isPage) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (body != null) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (actionLabel != null && onAction != null) {
            OrpheusTextButton(onClick = onAction) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun InlineEmptyState(
    title: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (actionLabel != null && onAction != null) {
            OrpheusTextButton(onClick = onAction) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
