package com.yuukifst.orpheus.presentation.components.subcomps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dataset
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.model.MusicFolder
import com.yuukifst.orpheus.data.model.StorageFilter
import com.yuukifst.orpheus.ui.theme.OrpheusButtonShape
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape
import java.io.File

/** Icons beyond this count fold into one "More actions" menu, so the row never wraps on a 360 dp phone. */
private const val MAX_INLINE_ACTIONS = 3

private class LibraryRowAction(
    val key: String,
    val label: String,
    val painter: Painter,
    val isActive: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * The one control line under the library tabs: the main action in the accent, the item count,
 * then the icons the current tab has. Folders swap the main action for a breadcrumb.
 */
@Composable
fun LibraryActionRow(
    onMainActionClick: () -> Unit,
    onSortClick: () -> Unit,
    onLocateClick: () -> Unit = {},
    showSortButton: Boolean,
    showLocateButton: Boolean = false,
    showImportButton: Boolean = true,
    isPlaylistTab: Boolean,
    onImportM3uClick: () -> Unit = {},
    isFoldersTab: Boolean,
    modifier: Modifier = Modifier,
    currentFolder: MusicFolder?,
    folderRootPath: String,
    folderRootLabel: String,
    onFolderClick: (String) -> Unit,
    onNavigateBack: () -> Unit,
    showStorageFilterButton: Boolean = false,
    currentStorageFilter: StorageFilter = StorageFilter.ALL,
    onStorageFilterClick: () -> Unit = {},
    showReorderButton: Boolean = false,
    isReorderModeEnabled: Boolean = false,
    onReorderToggle: () -> Unit = {},
    itemCountLabel: String? = null,
    showViewToggle: Boolean = false,
    isListView: Boolean = false,
    onViewToggle: () -> Unit = {},
) {
    val filterLabel = when (currentStorageFilter) {
        StorageFilter.ALL -> stringResource(R.string.library_storage_filter_all_songs)
        StorageFilter.ONLINE -> stringResource(R.string.library_storage_filter_online)
        StorageFilter.OFFLINE -> stringResource(R.string.library_storage_filter_offline)
    }
    val filterPainter = rememberVectorPainter(
        when (currentStorageFilter) {
            StorageFilter.ALL -> Icons.Rounded.Dataset
            StorageFilter.ONLINE -> Icons.Rounded.Cloud
            StorageFilter.OFFLINE -> Icons.Rounded.PhoneAndroid
        }
    )
    val locatePainter = rememberVectorPainter(Icons.Rounded.MyLocation)
    val viewPainter = rememberVectorPainter(
        if (isListView) Icons.Rounded.ViewModule else Icons.AutoMirrored.Rounded.ViewList
    )
    val sortPainter = rememberVectorPainter(Icons.AutoMirrored.Rounded.Sort)
    val reorderPainter = painterResource(R.drawable.drag_order_icon)
    val importPainter = painterResource(R.drawable.rounded_upload_file_24)
    val viewLabel = stringResource(
        if (isListView) R.string.presentation_batch_d_view_grid else R.string.presentation_batch_d_view_list
    )
    val locateLabel = stringResource(R.string.cd_locate_current_song)
    val sortLabel = stringResource(R.string.cd_sort_options)
    val reorderLabel = stringResource(R.string.presentation_batch_b_reorder)
    val importLabel = stringResource(R.string.cd_import_m3u_playlist)

    // Listed by priority: what a tab cannot fit inline goes to the menu, from the end of this list.
    val actions = buildList {
        if (showLocateButton) add(LibraryRowAction("locate", locateLabel, locatePainter, onClick = onLocateClick))
        if (showSortButton) add(LibraryRowAction("sort", sortLabel, sortPainter, onClick = onSortClick))
        if (showViewToggle) add(LibraryRowAction("view", viewLabel, viewPainter, onClick = onViewToggle))
        if (showStorageFilterButton) {
            add(
                LibraryRowAction(
                    "filter", filterLabel, filterPainter,
                    isActive = currentStorageFilter != StorageFilter.ALL,
                    onClick = onStorageFilterClick
                )
            )
        }
        if (showReorderButton) {
            add(
                LibraryRowAction(
                    "reorder", reorderLabel, reorderPainter,
                    isActive = isReorderModeEnabled,
                    onClick = onReorderToggle
                )
            )
        }
        if (isPlaylistTab && showImportButton) {
            add(LibraryRowAction("import", importLabel, importPainter, onClick = onImportM3uClick))
        }
    }
    val overflows = actions.size > MAX_INLINE_ACTIONS
    val inlineActions = if (overflows) actions.take(MAX_INLINE_ACTIONS - 1) else actions
    val menuActions = if (overflows) actions.drop(MAX_INLINE_ACTIONS - 1) else emptyList()
    // Shown in a fixed order so an icon keeps its place when another one appears.
    val displayOrder = listOf("filter", "locate", "view", "reorder", "import", "sort")
    val orderedInline = inlineActions.sortedBy { displayOrder.indexOf(it.key) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(end = OrpheusSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isFoldersTab) {
            Breadcrumbs(
                currentFolder = currentFolder,
                rootPath = folderRootPath,
                rootLabel = folderRootLabel,
                onFolderClick = onFolderClick,
                onNavigateBack = onNavigateBack,
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
            MainAction(isPlaylistTab = isPlaylistTab, onClick = onMainActionClick)
            if (!itemCountLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(OrpheusSpacing.xxs))
                Text(
                    text = itemCountLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        }

        orderedInline.forEach { action -> RowActionButton(action) }

        if (menuActions.isNotEmpty()) {
            var expanded by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { expanded = true }, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.downloads_cd_more_actions),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    menuActions.forEach { action ->
                        val tint = if (action.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = action.label,
                                    color = if (action.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            leadingIcon = { Icon(painter = action.painter, contentDescription = null, tint = tint) },
                            onClick = {
                                expanded = false
                                action.onClick()
                            },
                            modifier = Modifier.semantics { selected = action.isActive }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainAction(isPlaylistTab: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val label = stringResource(if (isPlaylistTab) R.string.library_action_new else R.string.shortcut_shuffle_short)
    val description = stringResource(if (isPlaylistTab) R.string.cd_create_new_playlist else R.string.cd_shuffle_play)
    Row(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(OrpheusButtonShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick)
            .padding(horizontal = OrpheusSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.xs)
    ) {
        Icon(
            imageVector = if (isPlaylistTab) Icons.AutoMirrored.Rounded.PlaylistAdd else Icons.Rounded.Shuffle,
            contentDescription = description,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            maxLines = 1
        )
    }
}

@Composable
private fun RowActionButton(action: LibraryRowAction) {
    IconButton(
        onClick = action.onClick,
        modifier = Modifier
            .size(44.dp)
            .semantics { selected = action.isActive }
    ) {
        Icon(
            painter = action.painter,
            contentDescription = action.label,
            tint = if (action.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun Breadcrumbs(
    currentFolder: MusicFolder?,
    rootPath: String,
    rootLabel: String,
    onFolderClick: (String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowState = rememberLazyListState()
    val pathSegments = remember(currentFolder?.path, rootPath, rootLabel) {
        val path = currentFolder?.path ?: rootPath
        val normalizedRoot = rootPath.removeSuffix("/")
        val normalizedPath = path.removeSuffix("/")
        val relativePath = normalizedPath
            .removePrefix(normalizedRoot)
            .removePrefix("/")

        if (!normalizedPath.startsWith(normalizedRoot) || relativePath.isEmpty() || normalizedPath == normalizedRoot) {
            listOf(rootLabel to rootPath)
        } else {
            listOf(rootLabel to rootPath) + relativePath.split("/").scan("") { acc, segment ->
                "$acc/$segment"
            }.drop(1).map {
                val file = File(rootPath, it)
                file.name to file.path
            }
        }
    }

    val isCollapsed = pathSegments.size > 3
    val hiddenSegments = if (isCollapsed) pathSegments.subList(1, pathSegments.size - 2) else emptyList()
    val visibleSegments: List<Pair<String, String>?> = if (isCollapsed) {
        listOf(pathSegments.first(), null) + pathSegments.takeLast(2)
    } else {
        pathSegments
    }

    LaunchedEffect(pathSegments.size) {
        if (visibleSegments.isNotEmpty()) rowState.animateScrollToItem(visibleSegments.lastIndex)
    }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (currentFolder != null) {
            IconButton(onClick = onNavigateBack, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.auth_cd_back),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        } else {
            Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
        }

        LazyRow(
            state = rowState,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            items(visibleSegments.size, key = { visibleSegments[it]?.second ?: "breadcrumb_hidden" }) { index ->
                val segment = visibleSegments[index]
                val isLast = index == visibleSegments.lastIndex
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (segment == null) {
                        HiddenBreadcrumbs(segments = hiddenSegments, onFolderClick = onFolderClick)
                    } else {
                        val (name, path) = segment
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isLast) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .widthIn(max = 160.dp)
                                .heightIn(min = 44.dp)
                                .clip(TerminalCornerShape)
                                .clickable(enabled = !isLast, role = Role.Button) { onFolderClick(path) }
                                .padding(horizontal = OrpheusSpacing.xs)
                                .wrapContentHeight()
                        )
                    }
                    if (!isLast) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HiddenBreadcrumbs(
    segments: List<Pair<String, String>>,
    onFolderClick: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Text(
            text = "…",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .heightIn(min = 44.dp)
                .clip(TerminalCornerShape)
                .clickable(
                    onClickLabel = stringResource(R.string.ui_polish_1_breadcrumb_show_hidden),
                    role = Role.Button
                ) { expanded = true }
                .padding(horizontal = OrpheusSpacing.xs)
                .wrapContentHeight()
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            segments.forEach { (name, path) ->
                DropdownMenuItem(
                    text = { Text(text = name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        expanded = false
                        onFolderClick(path)
                    }
                )
            }
        }
    }
}
