package com.yuukifst.orpheus.presentation.navigation

import com.yuukifst.orpheus.presentation.screens.DelimiterConfigScreen
import kotlin.math.sign
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import com.yuukifst.orpheus.presentation.screens.DeviceCapabilitiesScreen
import com.yuukifst.orpheus.presentation.screens.WordDelimiterConfigScreen
import androidx.annotation.OptIn
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.IntOffset
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.yuukifst.orpheus.data.preferences.LaunchTab
import com.yuukifst.orpheus.data.preferences.UserPreferencesRepository
import com.yuukifst.orpheus.presentation.screens.AlbumDetailScreen
import com.yuukifst.orpheus.presentation.screens.AccountsScreen
import com.yuukifst.orpheus.presentation.screens.ArtistDetailScreen
import com.yuukifst.orpheus.presentation.screens.ArtistSettingsScreen
import com.yuukifst.orpheus.presentation.screens.EditTransitionScreen
import com.yuukifst.orpheus.presentation.screens.EasterEggScreen
import com.yuukifst.orpheus.presentation.screens.ExperimentalSettingsScreen
import com.yuukifst.orpheus.presentation.screens.GenreDetailScreen
import com.yuukifst.orpheus.presentation.screens.DownloadsScreen
import com.yuukifst.orpheus.presentation.screens.LibraryScreen
import com.yuukifst.orpheus.presentation.screens.NavBarCornerRadiusScreen
import com.yuukifst.orpheus.presentation.screens.PaletteStyleSettingsScreen
import com.yuukifst.orpheus.presentation.screens.PlaylistDetailScreen

import com.yuukifst.orpheus.presentation.screens.AboutScreen
import com.yuukifst.orpheus.presentation.screens.YouTubeSearchScreen
import com.yuukifst.orpheus.presentation.screens.DuplicateSongsScreen
import com.yuukifst.orpheus.presentation.screens.SettingsScreen
import com.yuukifst.orpheus.presentation.screens.SettingsCategoryScreen
import com.yuukifst.orpheus.presentation.screens.EqualizerScreen
import com.yuukifst.orpheus.presentation.viewmodel.PlayerViewModel
import com.yuukifst.orpheus.presentation.components.ScreenWrapper

@OptIn(UnstableApi::class)
@Composable
fun AppNavigation(
    playerViewModel: PlayerViewModel,
    navController: NavHostController,
    paddingValues: PaddingValues,
    userPreferencesRepository: UserPreferencesRepository,
    onSearchBarActiveChange: (Boolean) -> Unit
) {
    val startDestination = remember(userPreferencesRepository) {
        userPreferencesRepository.readLaunchTabSync()?.toRoute() ?: Screen.Library.route
    }
    val onBack: () -> Unit = { navController.popBackStack() }

    NavHost(navController = navController, startDestination = startDestination) {
        fun screen(
            route: String,
            argument: NamedNavArgument? = null,
            content: @Composable (NavBackStackEntry) -> Unit
        ) = composable(
            route = route,
            arguments = listOfNotNull(argument),
            enterTransition = { mainRootEnterTransition() ?: enterTransition() },
            exitTransition = { mainRootExitTransition() ?: exitTransition() },
            popEnterTransition = { mainRootEnterTransition() ?: popEnterTransition() },
            popExitTransition = { mainRootExitTransition() ?: popExitTransition() },
        ) { entry ->
            ScreenWrapper(navController = navController) { content(entry) }
        }

        fun detailScreen(route: String, argument: String, content: @Composable (String) -> Unit) =
            screen(route, navArgument(argument) { type = NavType.StringType }) { entry ->
                entry.arguments?.getString(argument)?.let { content(it) }
            }

        screen(Screen.Search.route) {
            YouTubeSearchScreen(
                paddingValues = paddingValues,
                playerViewModel = playerViewModel,
                onSearchBarActiveChange = onSearchBarActiveChange,
            )
        }
        screen(Screen.Downloads.route) {
            DownloadsScreen(paddingValues = paddingValues, playerViewModel = playerViewModel)
        }
        screen(Screen.Library.route) {
            LibraryScreen(navController = navController, playerViewModel = playerViewModel)
        }
        screen(Screen.Settings.route) {
            SettingsScreen(navController = navController, onNavigationIconClick = onBack)
        }
        screen(Screen.Accounts.route) { AccountsScreen(onBackClick = onBack) }
        detailScreen(Screen.SettingsCategory.route, "categoryId") { categoryId ->
            SettingsCategoryScreen(
                categoryId = categoryId,
                navController = navController,
                playerViewModel = playerViewModel,
                onBackClick = onBack
            )
        }
        screen(Screen.PaletteStyle.route) {
            PaletteStyleSettingsScreen(playerViewModel = playerViewModel, onBackClick = onBack)
        }
        screen(Screen.Experimental.route) {
            ExperimentalSettingsScreen(onNavigationIconClick = onBack)
        }
        screen(Screen.Duplicates.route) {
            DuplicateSongsScreen(navController = navController, playerViewModel = playerViewModel)
        }
        detailScreen(Screen.PlaylistDetail.route, "playlistId") { playlistId ->
            PlaylistDetailScreen(
                playlistId = playlistId,
                playerViewModel = playerViewModel,
                playlistViewModel = hiltViewModel(),
                onBackClick = onBack,
                onDeletePlayListClick = onBack,
                navController = navController
            )
        }
        detailScreen(Screen.GenreDetail.route, "genreId") { genreId ->
            GenreDetailScreen(
                navController = navController,
                genreId = genreId,
                playerViewModel = playerViewModel
            )
        }
        detailScreen(Screen.AlbumDetail.route, "albumId") { albumId ->
            AlbumDetailScreen(
                albumId = albumId,
                navController = navController,
                playerViewModel = playerViewModel
            )
        }
        detailScreen(Screen.ArtistDetail.route, "artistId") { artistId ->
            ArtistDetailScreen(
                artistId = artistId,
                navController = navController,
                playerViewModel = playerViewModel
            )
        }
        screen(Screen.NavBarCrRad.route) { NavBarCornerRadiusScreen(navController) }
        screen(
            Screen.EditTransition.route,
            navArgument("playlistId") {
                type = NavType.StringType
                nullable = true
            }
        ) {
            EditTransitionScreen(navController = navController)
        }
        screen(Screen.About.route) {
            AboutScreen(navController = navController, onNavigationIconClick = onBack)
        }
        screen(Screen.EasterEgg.route) {
            EasterEggScreen(viewModel = playerViewModel, onNavigationIconClick = onBack)
        }
        screen(Screen.ArtistSettings.route) { ArtistSettingsScreen(navController = navController) }
        screen(Screen.DelimiterConfig.route) { DelimiterConfigScreen(navController = navController) }
        screen(Screen.WordDelimiterConfig.route) {
            WordDelimiterConfigScreen(navController = navController)
        }
        screen(Screen.Equalizer.route) { EqualizerScreen(navController = navController) }
        screen(Screen.DeviceCapabilities.route) {
            DeviceCapabilitiesScreen(navController = navController)
        }
    }
}

private fun String.toRoute(): String =
    if (this == LaunchTab.SEARCH) Screen.Search.route else Screen.Library.route

private const val BOTTOM_NAV_TRANSITION_DURATION = 380

private val BottomNavEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private val MAIN_ROOT_TRANSITION_SPEC =
    tween<IntOffset>(durationMillis = BOTTOM_NAV_TRANSITION_DURATION, easing = BottomNavEasing)

private val MAIN_ROOT_FADE_SPEC =
    tween<Float>(durationMillis = BOTTOM_NAV_TRANSITION_DURATION / 2, easing = BottomNavEasing)

private typealias NavTransitionScope = AnimatedContentTransitionScope<NavBackStackEntry>

private fun NavTransitionScope.mainRootDirection(): Int? {
    val from = mainRootRouteIndex(initialState.destination.route) ?: return null
    val to = mainRootRouteIndex(targetState.destination.route) ?: return null
    return (to - from).sign.takeIf { it != 0 }
}

private fun NavTransitionScope.mainRootEnterTransition(): EnterTransition? =
    mainRootDirection()?.let { direction ->
        slideInHorizontally(
            animationSpec = MAIN_ROOT_TRANSITION_SPEC,
            initialOffsetX = { direction * (it * 0.5f).toInt() }
        ) + fadeIn(animationSpec = MAIN_ROOT_FADE_SPEC)
    }

private fun NavTransitionScope.mainRootExitTransition(): ExitTransition? =
    mainRootDirection()?.let { direction ->
        slideOutHorizontally(
            animationSpec = MAIN_ROOT_TRANSITION_SPEC,
            targetOffsetX = { -direction * (it * 0.5f).toInt() }
        ) + fadeOut(animationSpec = MAIN_ROOT_FADE_SPEC)
    }
