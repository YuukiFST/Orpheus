package com.yuukifst.orpheus.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.SortDirection
import com.yuukifst.orpheus.data.model.SortOption
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusSwitch
import kotlinx.collections.immutable.ImmutableList

/** The title every library sheet opens with, on the 16 dp edge. */
@Composable
internal fun LibrarySheetTitle(text: String, subtitle: String? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.md, bottom = OrpheusSpacing.xs)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** A quiet label above a group of sheet rows. */
@Composable
internal fun LibrarySheetSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(
            start = OrpheusSpacing.md,
            end = OrpheusSpacing.md,
            top = OrpheusSpacing.md,
            bottom = OrpheusSpacing.xxs
        )
    )
}

/** One sheet option: a plain 56 dp row, marked with the accent and a check while selected. */
@Composable
internal fun LibrarySheetOption(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    role: Role = Role.Button,
    trailing: (@Composable () -> Unit)? = null,
) {
    val accent = MaterialTheme.colorScheme.primary
    val textColor = if (selected) accent else contentColor
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics { this.selected = selected }
            .clickable(enabled = enabled, role = role, onClick = onClick)
            .alpha(if (enabled) 1f else 0.5f)
            .padding(horizontal = OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = if (selected) accent else if (contentColor == MaterialTheme.colorScheme.onSurface) MaterialTheme.colorScheme.onSurfaceVariant else contentColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(OrpheusSpacing.md))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        when {
            trailing != null -> trailing()
            selected -> Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** The one main action of a sheet: a full-width accent button. */
@Composable
internal fun LibrarySheetPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    OrpheusButton(
        onClick = onClick,
        enabled = enabled,
        elevation = null,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = OrpheusSpacing.md)
            .heightIn(min = 52.dp)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibrarySortBottomSheet(
    title: String,
    options: ImmutableList<SortOption>,
    selectedOption: SortOption?,
    onDismiss: () -> Unit,
    onOptionSelected: (SortOption) -> Unit,
    onDirectionToggle: (SortOption) -> Unit = onOptionSelected,
    showViewToggle: Boolean = false,
    viewSectionTitle: String = "View",
    viewToggleLabel: String = "Playlist view",
    viewToggleChecked: Boolean = false,
    onViewToggleChange: (Boolean) -> Unit = {},
    viewToggleContent: (@Composable () -> Unit)? = null,
    sourceToggleContent: (@Composable () -> Unit)? = null,
    extraContent: (@Composable () -> Unit)? = null
) {
    val sheetState = rememberModalSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = OrpheusSpacing.lg)
        ) {
            LibrarySheetTitle(text = title)

            @Suppress("UNCHECKED_CAST")
            val safeOptions = remember(options) {
                (options as List<SortOption?>).filterNotNull()
            }
            val resolvedSelectedOption = remember(safeOptions, selectedOption) {
                safeOptions.firstOrNull { option ->
                    option.storageKey == selectedOption?.storageKey
                } ?: selectedOption ?: safeOptions.firstOrNull()
            }
            val methodOptions = remember(safeOptions) {
                safeOptions
                    .map { it.methodOption() }
                    .distinctBy { it.methodKey }
            }
            val selectedDirection = resolvedSelectedOption?.direction
            val shouldShowDirectionToggle = remember(methodOptions) {
                methodOptions.any { it.canFlipDirection }
            }

            Column(modifier = Modifier.selectableGroup()) {
                methodOptions.forEach { option ->
                    val isSelected = resolvedSelectedOption?.methodKey == option.methodKey
                    LibrarySheetOption(
                        label = option.methodLabel,
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onOptionSelected(option.resolveForDirection(selectedDirection)) }
                    )
                }
            }

            if (shouldShowDirectionToggle && resolvedSelectedOption != null) {
                val directionLabel = when (selectedDirection) {
                    SortDirection.Descending -> stringResource(R.string.presentation_batch_g_sort_descending)
                    SortDirection.Ascending -> stringResource(R.string.presentation_batch_g_sort_ascending)
                    null -> stringResource(R.string.presentation_batch_g_sort_original_order)
                }
                SortDirectionRow(
                    label = directionLabel,
                    isDescending = selectedDirection == SortDirection.Descending,
                    enabled = resolvedSelectedOption.canFlipDirection,
                    onClick = { onDirectionToggle(resolvedSelectedOption.flipDirection()) }
                )
            }

            if (showViewToggle || viewToggleContent != null) {
                LibrarySheetSectionLabel(text = viewSectionTitle)
                if (viewToggleContent != null) {
                    Column(modifier = Modifier.padding(horizontal = OrpheusSpacing.md)) { viewToggleContent() }
                } else {
                    LibrarySheetToggleCard(
                        label = viewToggleLabel,
                        checked = viewToggleChecked,
                        onCheckedChange = onViewToggleChange
                    )
                }
            }

            if (sourceToggleContent != null) {
                LibrarySheetSectionLabel(text = stringResource(R.string.presentation_batch_g_sort_source))
                Column(modifier = Modifier.padding(horizontal = OrpheusSpacing.md)) { sourceToggleContent() }
            }

            if (extraContent != null) {
                extraContent()
            }
        }
    }
}

@Composable
private fun SortDirectionRow(
    label: String,
    isDescending: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (isDescending) 0f else 180f,
        animationSpec = tween(OrpheusMotion.DurationFast, easing = OrpheusMotion.EaseSmoothOut),
        label = "sortDirectionRotation"
    )
    LibrarySheetOption(
        label = stringResource(R.string.presentation_batch_g_sort_order),
        enabled = enabled,
        onClick = onClick,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(rotation)
                )
            }
        }
    )
}

/** A sheet row that flips a setting: the label and a switch, the whole row toggles it. */
@Composable
internal fun LibrarySheetToggleCard(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier
                .weight(1f)
                .padding(end = OrpheusSpacing.xs),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        OrpheusSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
