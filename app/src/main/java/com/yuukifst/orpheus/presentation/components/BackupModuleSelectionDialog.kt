package com.yuukifst.orpheus.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.backup.model.BackupSection
import com.yuukifst.orpheus.data.backup.model.ModuleRestoreDetail
import com.yuukifst.orpheus.data.backup.model.RestorePlan
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusSwitch
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupModuleSelectionDialog(
    plan: RestorePlan,
    inProgress: Boolean,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    onSelectionChanged: (Set<BackupSection>) -> Unit,
    onConfirm: () -> Unit
) {
    val listState = rememberLazyListState()
    val selectedCount = plan.selectedModules.size
    val availableCount = plan.availableModules.size
    val dateText = remember(plan.manifest.createdAt) {
        SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault())
            .format(Date(plan.manifest.createdAt))
    }
    FullScreenBackupDialog(
        title = stringResource(R.string.presentation_batch_g_backup_restore_modules),
        navigationIcon = Icons.AutoMirrored.Rounded.ArrowBack,
        navigationDescription = stringResource(R.string.auth_cd_back),
        onNavigate = onBack,
        onDismiss = onDismiss,
        selectionActions = {
            BackupSelectionButtons(
                enabled = !inProgress,
                onSelectAll = { onSelectionChanged(plan.availableModules) },
                onClear = { onSelectionChanged(emptySet()) }
            )
        },
        actionButton = { closeDialog ->
            BackupDialogActionButton(
                label = stringResource(
                    if (inProgress) R.string.presentation_batch_g_backup_restoring
                    else R.string.presentation_batch_g_backup_restore_selected
                ),
                icon = Icons.Rounded.Restore,
                inProgress = inProgress,
                onClick = { closeDialog(onConfirm) }
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = OrpheusSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md)) {
                BackupFact(stringResource(R.string.presentation_batch_g_backup_created), dateText)
                BackupFact(
                    stringResource(R.string.presentation_batch_g_backup_app_version),
                    plan.manifest.appVersion.ifEmpty { stringResource(R.string.presentation_batch_g_backup_unknown) }
                )
                BackupFact(
                    stringResource(R.string.presentation_batch_g_backup_schema),
                    stringResource(R.string.backup_manifest_schema_v, plan.manifest.schemaVersion)
                )
            }
            if (plan.manifest.deviceInfo.model.isNotBlank()) {
                BackupFact(
                    stringResource(R.string.presentation_batch_g_backup_device),
                    stringResource(
                        R.string.backup_manifest_device_line,
                        plan.manifest.deviceInfo.manufacturer,
                        plan.manifest.deviceInfo.model
                    )
                )
            }
            Text(
                text = stringResource(R.string.presentation_batch_g_backup_modules_selected, selectedCount, availableCount),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (inProgress) {
                BackupBusyLine(stringResource(R.string.presentation_batch_g_backup_transfer_progress))
            }
        }

        plan.warnings.forEach { warning ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = warning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = OrpheusSpacing.md)
        ) {
            items(plan.availableModules.toList(), key = { it.key }) { section ->
                val isSelected = section in plan.selectedModules
                BackupSectionSelectableCard(
                    section = section,
                    selected = isSelected,
                    enabled = !inProgress,
                    detail = plan.moduleDetails[section],
                    onToggle = {
                        onSelectionChanged(
                            if (isSelected) plan.selectedModules - section else plan.selectedModules + section
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun BackupFact(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun BackupBusyLine(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** The one main action of a backup dialog, in the accent; a spinner replaces the icon while it runs. */
@Composable
internal fun BackupDialogActionButton(
    label: String,
    icon: ImageVector? = null,
    iconPainterRes: Int? = null,
    inProgress: Boolean,
    onClick: () -> Unit,
) {
    OrpheusButton(onClick = onClick) {
        when {
            inProgress -> CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
            icon != null -> Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            iconPainterRes != null -> Icon(painterResource(iconPainterRes), contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
        Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A backup section as a plain row: icon, name, what it holds, and a switch. */
@Composable
internal fun BackupSectionSelectableCard(
    section: BackupSection,
    selected: Boolean,
    enabled: Boolean,
    detail: ModuleRestoreDetail? = null,
    onToggle: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = selected, enabled = enabled, role = Role.Switch, onValueChange = { onToggle() })
            .padding(vertical = OrpheusSpacing.sm)
    ) {
        Icon(
            painter = painterResource(section.iconRes),
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = section.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = section.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (detail != null && detail.entryCount > 0) {
                Text(
                    text = stringResource(
                        if (detail.willOverwrite) R.string.presentation_batch_g_backup_entries_will_replace
                        else R.string.presentation_batch_g_backup_entries_will_merge,
                        detail.entryCount
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // The row carries the switch semantics, so the switch itself stays silent.
        OrpheusSwitch(
            checked = selected,
            onCheckedChange = { onToggle() },
            enabled = enabled,
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FullScreenBackupDialog(
    title: String,
    onDismiss: () -> Unit,
    navigationIcon: ImageVector = Icons.Rounded.Close,
    navigationDescription: String = stringResource(R.string.cd_close),
    onNavigate: () -> Unit = onDismiss,
    selectionActions: (@Composable () -> Unit)? = null,
    actionButton: @Composable (closeDialog: (() -> Unit) -> Unit) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val transitionState = remember { MutableTransitionState(false) }
    var shouldShowDialog by remember { mutableStateOf(true) }
    var onDialogHiddenAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    transitionState.targetState = shouldShowDialog

    fun closeDialog(afterClose: () -> Unit) {
        if (!shouldShowDialog) return
        onDialogHiddenAction = afterClose
        shouldShowDialog = false
    }

    LaunchedEffect(transitionState.currentState, transitionState.targetState) {
        if (!transitionState.currentState && !transitionState.targetState) {
            onDialogHiddenAction?.let { action ->
                onDialogHiddenAction = null
                action()
            }
        }
    }

    if (!transitionState.currentState && !transitionState.targetState) return

    Dialog(
        onDismissRequest = { closeDialog(onDismiss) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        AnimatedVisibility(
            visibleState = transitionState,
            enter = slideInVertically(initialOffsetY = { it / 12 }) + fadeIn(OrpheusMotion.openTween()),
            exit = slideOutVertically(targetOffsetY = { it / 12 }) + fadeOut(OrpheusMotion.closeTween()),
            label = "full_screen_backup_dialog"
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.systemBars,
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            navigationIcon = {
                                IconButton(onClick = { closeDialog(onNavigate) }) {
                                    Icon(imageVector = navigationIcon, contentDescription = navigationDescription)
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    },
                    bottomBar = {
                        BottomAppBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentPadding = PaddingValues(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (selectionActions == null) Arrangement.End else Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                selectionActions?.invoke()
                                actionButton(::closeDialog)
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .padding(innerPadding)
                            .fillMaxSize()
                            .padding(horizontal = OrpheusSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
internal fun BackupSelectionButtons(
    enabled: Boolean,
    onSelectAll: () -> Unit,
    onClear: () -> Unit
) {
    val quiet = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(verticalAlignment = Alignment.CenterVertically) {
        OrpheusTextButton(onClick = onSelectAll, enabled = enabled, colors = quiet) {
            Icon(
                painter = painterResource(R.drawable.round_select_all_24),
                contentDescription = stringResource(R.string.cd_select_all)
            )
        }
        OrpheusTextButton(onClick = onClear, enabled = enabled, colors = quiet) {
            Icon(
                painter = painterResource(R.drawable.baseline_deselect_24),
                contentDescription = stringResource(R.string.cd_clear_selection)
            )
        }
    }
}
