package com.yuukifst.orpheus.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.presentation.components.CollapsibleCommonTopBar
import com.yuukifst.orpheus.presentation.components.MiniPlayerHeight
import com.yuukifst.orpheus.presentation.components.rememberCollapsingHeaderState
import com.yuukifst.orpheus.presentation.model.SettingsCategory
import com.yuukifst.orpheus.presentation.navigation.Screen
import com.yuukifst.orpheus.presentation.navigation.navigateSafely
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing

/** A row of the settings home: a category, or Accounts, which has a screen of its own. */
private sealed interface SettingsHomeEntry {
    data class Category(val category: SettingsCategory) : SettingsHomeEntry
    data object Accounts : SettingsHomeEntry
}

// The most visited first; developer tools and About close the list.
private val SettingsHomeEntries: List<SettingsHomeEntry> = listOf(
    SettingsHomeEntry.Category(SettingsCategory.APPEARANCE),
    SettingsHomeEntry.Category(SettingsCategory.PLAYBACK),
    SettingsHomeEntry.Category(SettingsCategory.EQUALIZER),
    SettingsHomeEntry.Category(SettingsCategory.LIBRARY),
    SettingsHomeEntry.Category(SettingsCategory.BEHAVIOR),
    SettingsHomeEntry.Category(SettingsCategory.BACKUP_RESTORE),
    SettingsHomeEntry.Accounts,
    SettingsHomeEntry.Category(SettingsCategory.DEVICE_CAPABILITIES),
    SettingsHomeEntry.Category(SettingsCategory.DEVELOPER),
    SettingsHomeEntry.Category(SettingsCategory.ABOUT),
)

@Composable
fun SettingsScreen(
    navController: NavController,
    onNavigationIconClick: () -> Unit,
) {
    val lazyListState = rememberLazyListState()
    val header = rememberCollapsingHeaderState(lazyListState, maxHeight = 148.dp)
    val collapseFraction by header::collapseFraction

    Box(modifier = Modifier.nestedScroll(header.nestedScrollConnection).fillMaxSize()) {
        val topBarHeight = header.height
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                top = topBarHeight,
                bottom = MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + OrpheusSpacing.xs
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            items(SettingsHomeEntries, key = { it.toString() }, contentType = { "settings_home_row" }) { entry ->
                when (entry) {
                    is SettingsHomeEntry.Category -> {
                        val category = entry.category
                        SettingsHomeRow(
                            title = stringResource(category.titleRes),
                            subtitle = stringResource(category.subtitleRes),
                            icon = category.icon?.let { rememberVectorPainter(it) }
                                ?: painterResource(requireNotNull(category.iconRes)),
                            onClick = {
                                val route = when (category) {
                                    SettingsCategory.EQUALIZER -> Screen.Equalizer.route
                                    SettingsCategory.DEVICE_CAPABILITIES -> Screen.DeviceCapabilities.route
                                    SettingsCategory.ABOUT -> "about"
                                    else -> Screen.SettingsCategory.createRoute(category.id)
                                }
                                navController.navigateSafely(route)
                            }
                        )
                    }
                    SettingsHomeEntry.Accounts -> SettingsHomeRow(
                        title = stringResource(R.string.settings_accounts_row_title),
                        subtitle = stringResource(R.string.settings_accounts_row_subtitle),
                        icon = rememberVectorPainter(Icons.Rounded.AccountCircle),
                        onClick = { navController.navigateSafely(Screen.Accounts.route) }
                    )
                }
            }
        }
        CollapsibleCommonTopBar(
            title = stringResource(R.string.settings_top_bar_title),
            collapseFraction = collapseFraction,
            headerHeight = topBarHeight,
            onBackClick = onNavigationIconClick
        )
    }
}

@Composable
private fun SettingsHomeRow(
    title: String,
    subtitle: String,
    icon: Painter,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 62.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = OrpheusSpacing.md, vertical = OrpheusSpacing.xs)
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Box(modifier = Modifier.width(OrpheusSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
