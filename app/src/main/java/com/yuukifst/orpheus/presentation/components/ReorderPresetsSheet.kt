package com.yuukifst.orpheus.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.equalizer.EqualizerPreset
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton
import kotlinx.collections.immutable.ImmutableList
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReorderPresetsSheet(
    visible: Boolean,
    allAvailablePresets: ImmutableList<EqualizerPreset>,
    pinnedPresetsNames: ImmutableList<String>,
    onSave: (List<String>) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.presentation_batch_e_reset_presets_title)) },
            text = {
                Text(
                    text = stringResource(R.string.presentation_batch_e_reset_presets_message),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                OrpheusTextButton(
                    onClick = {
                        onReset()
                        showResetDialog = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.cd_reset), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            dismissButton = {
                OrpheusTextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        )
    }

    data class PresetItem(val preset: EqualizerPreset, val isPinned: Boolean)

    val initialList = remember(allAvailablePresets, pinnedPresetsNames) {
        val pinned = pinnedPresetsNames.mapNotNull { name ->
            allAvailablePresets.find { it.name == name }?.let { PresetItem(it, true) }
        }
        val unpinned = allAvailablePresets.filter { !pinnedPresetsNames.contains(it.name) }
            .map { PresetItem(it, false) }
        pinned + unpinned
    }

    var localItems by remember { mutableStateOf(initialList) }

    val listState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(
        onMove = { from, to ->
            localItems = localItems.toMutableList().apply {
                add(to.index, removeAt(from.index))
            }
        },
        lazyListState = listState
    )

    fun togglePin(item: PresetItem) {
        val newItem = item.copy(isPinned = !item.isPinned)
        val index = localItems.indexOf(item)
        if (index != -1) {
            val newList = localItems.toMutableList()
            newList[index] = newItem
            localItems = newList
        }
    }

    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = visible

    if (transitionState.currentState || transitionState.targetState) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            AnimatedVisibility(
                visibleState = transitionState,
                enter = slideInVertically(initialOffsetY = { it / 6 }) + fadeIn(OrpheusMotion.openTween()),
                exit = slideOutVertically(targetOffsetY = { it / 6 }) + fadeOut(OrpheusMotion.closeTween()),
                label = "manage_presets_dialog"
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.systemBars,
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            ),
                            title = {
                                Text(
                                    text = stringResource(R.string.presentation_batch_e_manage_presets_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            navigationIcon = {
                                IconButton(onClick = onDismiss) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_close)
                                    )
                                }
                            },
                            actions = {
                                IconButton(onClick = { showResetDialog = true }) {
                                    Icon(
                                        painter = painterResource(R.drawable.outline_restart_alt_24),
                                        contentDescription = stringResource(R.string.presentation_batch_e_cd_reset_presets_default),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OrpheusButton(
                                    onClick = {
                                        onSave(localItems.filter { it.isPinned }.map { it.preset.name })
                                        onDismiss()
                                    },
                                    modifier = Modifier.padding(end = OrpheusSpacing.md)
                                ) {
                                    Text(stringResource(R.string.action_done))
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .padding(innerPadding)
                            .fillMaxSize()
                    ) {
                        Text(
                            text = stringResource(R.string.presentation_batch_e_presets_drag_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs)
                        )

                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = OrpheusSpacing.xs,
                                bottom = OrpheusSpacing.lg + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                            )
                        ) {
                            items(localItems, key = { it.preset.name }) { item ->
                                ReorderableItem(reorderableState, key = item.preset.name) { isDragging ->
                                    // A lifted row is raised for the length of the drag; at rest rows sit on the page.
                                    val rowColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent
                                    val textColor = if (item.isPinned) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .background(rowColor)
                                            .clickable { togglePin(item) }
                                            .padding(start = OrpheusSpacing.xs, end = OrpheusSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .then(if (item.isPinned) Modifier.draggableHandle() else Modifier),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DragIndicator,
                                                contentDescription = stringResource(R.string.presentation_batch_b_reorder),
                                                tint = if (item.isPinned) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                } else {
                                                    MaterialTheme.colorScheme.outline
                                                }
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
                                        Text(
                                            text = item.preset.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = textColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { togglePin(item) }) {
                                            Icon(
                                                imageVector = if (item.isPinned) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                contentDescription = if (item.isPinned) {
                                                    stringResource(R.string.presentation_batch_e_cd_visible)
                                                } else {
                                                    stringResource(R.string.presentation_batch_e_cd_hidden)
                                                },
                                                tint = textColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
