package com.yuukifst.orpheus.presentation.components
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R

sealed class DrawerDestination(val route: String) {
    object Home : DrawerDestination("home")
    object Equalizer : DrawerDestination("equalizer")
    object Settings : DrawerDestination("settings")
}

@Composable
fun AppSidebarDrawer(
    drawerState: DrawerState,
    selectedRoute: String,
    onDestinationSelected: (DrawerDestination) -> Unit,
    content: @Composable () -> Unit
) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .width(300.dp)
                    .fillMaxHeight()
                    .clip(TerminalCornerShape),
                drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                DrawerContent(
                    selectedRoute = selectedRoute,
                    onDestinationSelected = onDestinationSelected
                )
            }
        },
        content = content
    )
}

@Composable
private fun DrawerContent(
    selectedRoute: String,
    onDestinationSelected: (DrawerDestination) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = OrpheusSpacing.xl, horizontal = OrpheusSpacing.md)
        ) {
            Text(
                text = stringResource(R.string.presentation_batch_g_app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.presentation_batch_g_app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )

        Spacer(modifier = Modifier.height(8.dp))

        NavigationDrawerItem(
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.tab_home),
                    style = MaterialTheme.typography.labelLarge
                )
            },
            selected = selectedRoute == DrawerDestination.Home.route,
            onClick = { onDestinationSelected(DrawerDestination.Home) },
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                unselectedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            shape = TerminalCornerShape
        )

        NavigationDrawerItem(
            icon = {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.settings_category_equalizer_title),
                    style = MaterialTheme.typography.labelLarge
                )
            },
            selected = selectedRoute == DrawerDestination.Equalizer.route,
            onClick = { onDestinationSelected(DrawerDestination.Equalizer) },
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                unselectedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            shape = TerminalCornerShape
        )

        Spacer(modifier = Modifier.weight(1f))

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )

        NavigationDrawerItem(
            icon = {
                Icon(
                    painter = painterResource(R.drawable.rounded_settings_24),
                    contentDescription = null
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.settings_top_bar_title),
                    style = MaterialTheme.typography.labelLarge
                )
            },
            selected = selectedRoute == DrawerDestination.Settings.route,
            onClick = { onDestinationSelected(DrawerDestination.Settings) },
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                unselectedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            shape = TerminalCornerShape
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}
