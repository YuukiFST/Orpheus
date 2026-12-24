package com.yuukifst.orpheus.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.equalizer.EqualizerPreset
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import kotlinx.collections.immutable.ImmutableList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomPresetsSheet(
    presets: ImmutableList<EqualizerPreset>,
    pinnedPresetsNames: ImmutableList<String>,
    onPresetSelected: (EqualizerPreset) -> Unit,
    onPinToggled: (EqualizerPreset) -> Unit,
    onRename: (EqualizerPreset) -> Unit,
    onDelete: (EqualizerPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = OrpheusSpacing.lg)
        ) {
            Text(
                text = stringResource(R.string.presentation_batch_g_presets_saved_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.sm)
            )

            if (presets.isEmpty()) {
                OrpheusEmptyState(
                    title = stringResource(R.string.presentation_batch_g_presets_empty),
                    size = OrpheusEmptyStateSize.Card
                )
            } else {
                LazyColumn {
                    items(presets, key = { it.name }) { preset ->
                        CustomPresetItem(
                            preset = preset,
                            isPinned = pinnedPresetsNames.contains(preset.name),
                            onClick = {
                                onPresetSelected(preset)
                                onDismiss()
                            },
                            onPinClick = { onPinToggled(preset) },
                            onRenameClick = { onRename(preset) },
                            onDeleteClick = { onDelete(preset) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomPresetItem(
    preset: EqualizerPreset,
    isPinned: Boolean,
    onClick: () -> Unit,
    onPinClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(start = OrpheusSpacing.md, end = OrpheusSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = preset.displayName,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onPinClick) {
            Icon(
                imageVector = if (isPinned) Icons.Default.Star else Icons.Default.StarBorder,
                contentDescription = if (isPinned) {
                    stringResource(R.string.presentation_batch_g_presets_cd_unpin)
                } else {
                    stringResource(R.string.presentation_batch_g_presets_cd_pin)
                },
                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRenameClick) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = stringResource(R.string.presentation_batch_g_presets_cd_rename),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onDeleteClick) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.presentation_batch_g_presets_cd_delete),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
