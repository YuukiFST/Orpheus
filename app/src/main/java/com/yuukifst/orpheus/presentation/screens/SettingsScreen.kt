package com.yuukifst.orpheus.presentation.screens
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape

import com.yuukifst.orpheus.presentation.navigation.navigateSafely

import com.yuukifst.orpheus.presentation.components.rememberCollapsingHeaderState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.presentation.components.CollapsibleCommonTopBar
import com.yuukifst.orpheus.presentation.components.MiniPlayerHeight
import com.yuukifst.orpheus.presentation.model.SettingsCategory
import com.yuukifst.orpheus.presentation.navigation.Screen
import com.yuukifst.orpheus.presentation.viewmodel.SettingsViewModel
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import com.yuukifst.orpheus.data.preferences.AppThemeMode

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
        navController: NavController,
        onNavigationIconClick: () -> Unit,
        settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val lazyListState = rememberLazyListState()

    val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    val header = rememberCollapsingHeaderState(lazyListState, maxHeight = 180.dp)
    val collapseFraction by header::collapseFraction

    Box(
            modifier = Modifier.nestedScroll(header.nestedScrollConnection).fillMaxSize()
    ) {
        val currentTopBarHeightDp = header.height
        LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(
                    top = currentTopBarHeightDp + 8.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 8.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
        ) {
            item {
                val mono = MaterialTheme.colorScheme.surfaceContainerLow to MaterialTheme.colorScheme.onSurface
                ExpressiveSettingsGroup {
                    val mainCategories = SettingsCategory.entries.filter {
                        it != SettingsCategory.ABOUT && 
                        it != SettingsCategory.DEVICE_CAPABILITIES
                    }

                    val totalItems = mainCategories.size + 3
                    fun shapeFor(index: Int) =
                        when {
                            totalItems == 1 -> TerminalCornerShape
                            index == 0 -> TerminalCornerShape
                            index == totalItems - 1 -> TerminalCornerShape
                            else -> TerminalCornerShape
                        }

                    var itemIndex = 0

                    mainCategories.forEach { category ->
                        val colors = settingsCategoryColorsOrMono(category, uiState.appThemeMode, mono)

                        ExpressiveCategoryItem(
                            category = category,
                            customColors = colors,
                            onClick = {
                                if (category == SettingsCategory.EQUALIZER) {
                                    navController.navigateSafely(Screen.Equalizer.route)
                                } else {
                                    navController.navigateSafely(Screen.SettingsCategory.createRoute(category.id))
                                }
                            },
                            shape = shapeFor(itemIndex)
                        )
                        if (itemIndex < totalItems - 1) {
                            Spacer(modifier = Modifier.height(OrpheusSpacing.xs))
                        }
                        itemIndex++
                    }

                    ExpressiveCategoryItem(
                        category = SettingsCategory.DEVICE_CAPABILITIES,
                        customColors = settingsCategoryColorsOrMono(
                            SettingsCategory.DEVICE_CAPABILITIES,
                            uiState.appThemeMode,
                            mono
                        ),
                        onClick = { navController.navigateSafely(Screen.DeviceCapabilities.route) },
                        shape = shapeFor(itemIndex)
                    )
                    if (itemIndex < totalItems - 1) {
                        Spacer(modifier = Modifier.height(OrpheusSpacing.xs))
                    }
                    itemIndex++

                    ExpressiveNavigationItem(
                        title = stringResource(R.string.settings_accounts_row_title),
                        subtitle = stringResource(R.string.settings_accounts_row_subtitle),
                        icon = Icons.Rounded.AccountCircle,
                        colors = if (isColorfulAppThemeMode(uiState.appThemeMode)) {
                            AccountsColors
                        } else {
                            mono
                        },
                        onClick = { navController.navigateSafely(Screen.Accounts.route) },
                        shape = shapeFor(itemIndex)
                    )
                    if (itemIndex < totalItems - 1) {
                        Spacer(modifier = Modifier.height(OrpheusSpacing.xs))
                    }
                    itemIndex++

                    ExpressiveCategoryItem(
                        category = SettingsCategory.ABOUT,
                        customColors = settingsCategoryColorsOrMono(
                            SettingsCategory.ABOUT,
                            uiState.appThemeMode,
                            mono
                        ),
                        onClick = { navController.navigateSafely("about") },
                        shape = shapeFor(itemIndex)
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
        CollapsibleCommonTopBar(
                title = stringResource(R.string.settings_top_bar_title),
                collapseFraction = collapseFraction,
                headerHeight = currentTopBarHeightDp,
                onBackClick = onNavigationIconClick
        )
    }
}

@Composable
fun ExpressiveNavigationItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    colors: Pair<Color, Color>,
    onClick: () -> Unit,
    shape: androidx.compose.ui.graphics.Shape? = null
) {
    val itemShape = shape ?: TerminalCornerShape
    Surface(
        onClick = onClick,
        shape = itemShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().height(88.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp).fillMaxSize()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(TerminalCornerShape)
                    .background(colors.first)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.second,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                    maxLines = 2
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = stringResource(R.string.cd_open),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun ExpressiveCategoryItem(
    category: SettingsCategory,
    onClick: () -> Unit,
    shape: androidx.compose.ui.graphics.Shape? = null,
    customColors: Pair<Color, Color>? = null
) {
    val itemShape = shape ?: TerminalCornerShape
    Surface(
        onClick = onClick,
        shape = itemShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().height(88.dp) 
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp).fillMaxSize()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(TerminalCornerShape)
                    .background(customColors?.first ?: MaterialTheme.colorScheme.primaryContainer)
            ) {
                if (category.icon != null) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = customColors?.second ?: MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                } else if (category.iconRes != null) {
                    Icon(
                        painter = painterResource(id = category.iconRes),
                        contentDescription = null,
                        tint = customColors?.second ?: MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(category.titleRes),
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = stringResource(category.subtitleRes),
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                    maxLines = 2
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = stringResource(R.string.cd_open),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

private val AccountsColors = Color(0xFFD6EAF5) to Color(0xFF103548)

@Composable
fun ExpressiveSettingsGroup(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(TerminalCornerShape)
            .background(Color.Transparent)
    ) {
        content()
    }
}

internal fun isColorfulAppThemeMode(appThemeMode: String): Boolean = appThemeMode == AppThemeMode.SAKURA

internal fun settingsCategoryColorsOrMono(
    category: SettingsCategory,
    appThemeMode: String,
    monoPair: Pair<Color, Color>,
): Pair<Color, Color> =
    if (isColorfulAppThemeMode(appThemeMode)) getCategoryColors(category) else monoPair

private fun getCategoryColors(category: SettingsCategory): Pair<Color, Color> =
    when (category) {
        SettingsCategory.LIBRARY -> Color(0xFFD7E3FF) to Color(0xFF005AC1)
        SettingsCategory.APPEARANCE -> Color(0xFFFFD8E4) to Color(0xFF631835)
        SettingsCategory.PLAYBACK -> Color(0xFFFFD8EC) to Color(0xFF631B4B)
        SettingsCategory.BEHAVIOR -> Color(0xFFD7E3FF) to Color(0xFF253347)
        SettingsCategory.BACKUP_RESTORE -> Color(0xFFD9E2FF) to Color(0xFF27304E)
        SettingsCategory.DEVELOPER -> Color(0xFFCBEFD0) to Color(0xFF042106)
        SettingsCategory.EQUALIZER -> Color(0xFFFFDEAC) to Color(0xFF281900)
        SettingsCategory.DEVICE_CAPABILITIES -> Color(0xFFACEFEE) to Color(0xFF002022)
        SettingsCategory.ABOUT -> Color(0xFFEFF1F7) to Color(0xFF44474F)
    }
