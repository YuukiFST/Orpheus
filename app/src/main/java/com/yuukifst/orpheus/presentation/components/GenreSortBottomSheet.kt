package com.yuukifst.orpheus.presentation.components

import com.yuukifst.orpheus.ui.theme.OrpheusButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.presentation.viewmodel.SortOption
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenreSortBottomSheet(
    onDismiss: () -> Unit,
    currentSort: SortOption,
    onSortSelected: (SortOption) -> Unit,
    onShuffle: () -> Unit,
    headerContent: @Composable (() -> Unit)? = null
) {
    val sheetState = rememberModalSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(modifier = Modifier.padding(bottom = OrpheusSpacing.lg)) {
            Text(
                text = stringResource(R.string.presentation_batch_g_genre_sort_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs)
            )

            OrpheusButton(
                onClick = onShuffle,
                modifier = Modifier
                    .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs)
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(OrpheusSpacing.xs))
                Text(
                    text = stringResource(R.string.presentation_batch_g_genre_sort_shuffle),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (headerContent != null) {
                Column(modifier = Modifier.padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs)) {
                    headerContent()
                }
            }

            Text(
                text = stringResource(R.string.presentation_batch_g_genre_sort_by),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    start = OrpheusSpacing.md,
                    end = OrpheusSpacing.md,
                    top = OrpheusSpacing.md,
                    bottom = OrpheusSpacing.xxs
                )
            )

            SortOptionCard(
                text = stringResource(R.string.presentation_batch_g_genre_sort_artist),
                icon = Icons.Rounded.Person,
                isSelected = currentSort == SortOption.ARTIST,
                onClick = { onSortSelected(SortOption.ARTIST) }
            )
            SortOptionCard(
                text = stringResource(R.string.presentation_batch_g_genre_sort_album),
                icon = Icons.Rounded.Album,
                isSelected = currentSort == SortOption.ALBUM,
                onClick = { onSortSelected(SortOption.ALBUM) }
            )
            SortOptionCard(
                text = stringResource(R.string.presentation_batch_g_genre_sort_title_opt),
                icon = Icons.Rounded.SortByAlpha,
                isSelected = currentSort == SortOption.TITLE,
                onClick = { onSortSelected(SortOption.TITLE) }
            )
        }
    }
}

@Composable
fun SortOptionCard(
    text: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = OrpheusSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = contentColor,
            modifier = Modifier.weight(1f)
        )
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = stringResource(R.string.presentation_batch_g_cd_selected),
                tint = contentColor
            )
        }
    }
}
