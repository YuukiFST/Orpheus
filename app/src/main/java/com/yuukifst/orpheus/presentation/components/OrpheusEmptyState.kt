package com.yuukifst.orpheus.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import com.yuukifst.orpheus.ui.theme.TerminalCursorBlink
import com.yuukifst.orpheus.ui.theme.phosphorGlow
import com.yuukifst.orpheus.ui.theme.terminalBorder

/** Page fills an empty screen or tab, Card stands in for one empty section, Inline is a single line inside a list. */
enum class OrpheusEmptyStateSize { Page, Card, Inline }

/** The one empty state of the app: says what is missing, why, and offers the way out as [actionLabel]. */
@Composable
fun OrpheusEmptyState(
    title: String,
    body: String? = null,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    size: OrpheusEmptyStateSize = OrpheusEmptyStateSize.Page,
) {
    if (size == OrpheusEmptyStateSize.Inline) {
        InlineEmptyState(title, modifier, actionLabel, onAction)
        return
    }
    val isPage = size == OrpheusEmptyStateSize.Page
    Column(
        modifier = modifier
            .fillMaxWidth()
            .terminalBorder(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            .padding(
                horizontal = OrpheusSpacing.md,
                vertical = if (isPage) OrpheusSpacing.lg else OrpheusSpacing.md
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isPage) OrpheusSpacing.sm else OrpheusSpacing.xs)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .phosphorGlow(color = MaterialTheme.colorScheme.primary)
                    .size(if (isPage) 32.dp else 24.dp)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xxs)
        ) {
            Text(
                text = "> $title",
                style = if (isPage) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
            if (body != null) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            OrpheusTextButton(onClick = onAction) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        } else if (isPage) {
            AwaitInputPrompt()
        }
    }
}

@Composable
private fun InlineEmptyState(
    title: String,
    modifier: Modifier,
    actionLabel: String?,
    onAction: (() -> Unit)?,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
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

@Composable
private fun AwaitInputPrompt() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "await_input",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.width(OrpheusSpacing.xxs))
        TerminalCursorBlink(
            modifier = Modifier.size(width = 8.dp, height = 14.dp),
            color = MaterialTheme.colorScheme.primary
        )
    }
}
