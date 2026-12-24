package com.yuukifst.orpheus.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.backup.model.PlaylistConflict
import com.yuukifst.orpheus.data.backup.model.PlaylistConflictAction
import com.yuukifst.orpheus.data.backup.model.PlaylistConflictMatchReason
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusButtonShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlaylistConflictResolveDialog(
    conflicts: List<PlaylistConflict>,
    inProgress: Boolean,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    onConfirm: (Map<String, PlaylistConflictAction>) -> Unit
) {
    val decisions = remember(conflicts) {
        mutableStateMapOf<String, PlaylistConflictAction>()
    }
    val allChosen = conflicts.isNotEmpty() && conflicts.all { it.backupPlaylistId in decisions }

    Dialog(
        onDismissRequest = { if (!inProgress) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !inProgress,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.96f),
            shape = OrpheusButtonShape,
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.backup_playlist_conflicts_title),
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = onBack,
                                enabled = !inProgress
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.auth_cd_back)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                },
                bottomBar = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!allChosen) {
                            Text(
                                text = stringResource(R.string.backup_playlist_conflicts_choose_all),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OrpheusButton(
                            onClick = { onConfirm(decisions.toMap()) },
                            enabled = allChosen && !inProgress,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(stringResource(R.string.backup_playlist_conflicts_continue))
                        }
                    }
                }
            ) { padding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(padding),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.lg)
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.backup_playlist_conflicts_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(conflicts, key = { it.backupPlaylistId }) { conflict ->
                        PlaylistConflictCard(
                            conflict = conflict,
                            selected = decisions[conflict.backupPlaylistId],
                            enabled = !inProgress,
                            onSelect = { action ->
                                decisions[conflict.backupPlaylistId] = action
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistConflictCard(
    conflict: PlaylistConflict,
    selected: PlaylistConflictAction?,
    enabled: Boolean,
    onSelect: (PlaylistConflictAction) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xxs)
    ) {
        Text(
            text = conflict.backupPlaylistName.ifBlank { conflict.backupPlaylistId },
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = stringResource(
                R.string.backup_playlist_conflict_device_label,
                conflict.devicePlaylistName
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(
                R.string.backup_playlist_conflict_backup_label,
                conflict.backupPlaylistName
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = when (conflict.matchReason) {
                PlaylistConflictMatchReason.ID ->
                    stringResource(R.string.backup_playlist_conflict_match_id)
                PlaylistConflictMatchReason.NAME ->
                    stringResource(R.string.backup_playlist_conflict_match_name)
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            modifier = Modifier.padding(top = OrpheusSpacing.xxs),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ConflictActionChip(
                label = stringResource(R.string.backup_playlist_action_merge),
                selected = selected == PlaylistConflictAction.MERGE,
                enabled = enabled,
                onClick = { onSelect(PlaylistConflictAction.MERGE) }
            )
            ConflictActionChip(
                label = stringResource(R.string.backup_playlist_action_replace),
                selected = selected == PlaylistConflictAction.REPLACE,
                enabled = enabled,
                onClick = { onSelect(PlaylistConflictAction.REPLACE) }
            )
            ConflictActionChip(
                label = stringResource(R.string.backup_playlist_action_ignore),
                selected = selected == PlaylistConflictAction.IGNORE,
                enabled = enabled,
                onClick = { onSelect(PlaylistConflictAction.IGNORE) }
            )
        }
    }
}

@Composable
private fun ConflictActionChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        shape = OrpheusButtonShape,
        border = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = Modifier.height(44.dp),
        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
    )
}
