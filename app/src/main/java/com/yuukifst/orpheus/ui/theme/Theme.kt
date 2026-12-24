package com.yuukifst.orpheus.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.graphics.ColorUtils

val LocalOrpheusDarkTheme = staticCompositionLocalOf { false }

val LocalTerminalChrome = staticCompositionLocalOf { false }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("DEPRECATION")
@Composable
fun OrpheusStatusBarStyle(
    color: Color,
    useDarkIcons: Boolean = ColorUtils.calculateLuminance(color.toArgb()) > 0.55,
    navigationColor: Color? = null,
    useDarkNavigationIcons: Boolean = navigationColor
        ?.let { ColorUtils.calculateLuminance(it.toArgb()) > 0.55 }
        ?: useDarkIcons
) {
    val view = LocalView.current
    if (view.isInEditMode) return

    val updateNavigationBar = navigationColor != null
    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.isStatusBarContrastEnforced = false

        WindowCompat.getInsetsController(window, view).run {
            isAppearanceLightStatusBars = useDarkIcons

            if (updateNavigationBar) {
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                window.isNavigationBarContrastEnforced = false
                isAppearanceLightNavigationBars = useDarkNavigationIcons
            }
        }
    }
}

val LightColorScheme = lightColorScheme(
    primary = MonoBlack,
    onPrimary = MonoWhite,
    primaryContainer = Color(0xFFEAE6DE),
    onPrimaryContainer = MonoBlack,
    secondary = MonoBlack,
    onSecondary = MonoWhite,
    secondaryContainer = Color(0xFFEAE6DE),
    onSecondaryContainer = MonoBlack,
    tertiary = MonoBlack,
    onTertiary = MonoWhite,
    tertiaryContainer = Color(0xFFEAE6DE),
    onTertiaryContainer = MonoBlack,
    background = Color(0xFFFBF9F5),
    onBackground = MonoBlack,
    surface = Color(0xFFFBF9F5),
    onSurface = MonoBlack,
    surfaceVariant = Color(0xFFEAE6DE),
    onSurfaceVariant = Color(0xFF55514A),
    outline = Color(0xFF9A948A),
    outlineVariant = Color(0xFFDFDAD0),
    surfaceTint = Color.Transparent,
    error = Color(0xFFBA1A1A),
    onError = MonoWhite,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2EFE9),
    surfaceContainer = Color(0xFFF2EFE9),
    surfaceContainerHigh = Color(0xFFEAE6DE),
    surfaceContainerHighest = Color(0xFFDFDAD0),
    primaryFixed = MonoBlack,
    onPrimaryFixed = MonoWhite,
    primaryFixedDim = MonoBlack.copy(alpha = 0.7f),
    onPrimaryFixedVariant = MonoBlack,
    secondaryFixed = MonoBlack,
    onSecondaryFixed = MonoWhite,
    secondaryFixedDim = MonoBlack.copy(alpha = 0.7f),
    onSecondaryFixedVariant = MonoBlack,
    tertiaryFixed = MonoBlack,
    onTertiaryFixed = MonoWhite,
    tertiaryFixedDim = MonoBlack.copy(alpha = 0.7f),
    onTertiaryFixedVariant = MonoBlack,
)

private val SakuraSurfaceLow = SakuraSurface
private val SakuraSurfaceHighest = Color(0xFFFFC8D6)
private val SakuraSecondaryContainer = Color(0xFFFFD0DC)
private val SakuraTertiaryContainer = Color(0xFFE8A0B0)
private val SakuraSurfaceVariant = SakuraSurface

val SakuraColorScheme = lightColorScheme(
    primary = SakuraPrimary,
    onPrimary = SakuraOnPrimary,
    primaryContainer = SakuraPrimaryContainer,
    onPrimaryContainer = SakuraOnBackground,
    secondary = SakuraSecondary,
    onSecondary = SakuraOnBackground,
    secondaryContainer = SakuraSecondaryContainer,
    onSecondaryContainer = SakuraOnBackground,
    tertiary = SakuraTertiary,
    onTertiary = SakuraOnPrimary,
    tertiaryContainer = SakuraTertiaryContainer,
    onTertiaryContainer = SakuraOnBackground,
    background = SakuraBackground,
    onBackground = SakuraOnBackground,
    surface = SakuraSurface,
    onSurface = SakuraOnBackground,
    surfaceVariant = SakuraSurfaceVariant,
    onSurfaceVariant = SakuraOnBackground.copy(alpha = 0.85f),
    outline = SakuraOutline,
    outlineVariant = SakuraOutline.copy(alpha = 0.5f),
    error = SakuraError,
    onError = SakuraOnPrimary,
    surfaceContainerLowest = SakuraBackground,
    surfaceContainerLow = SakuraSurfaceLow,
    surfaceContainer = SakuraSurface,
    surfaceContainerHigh = SakuraSurfaceHigh,
    surfaceContainerHighest = SakuraSurfaceHighest,
    surfaceTint = SakuraPrimary,
)

/**
 * [coverColors] replaces the colors of the Cover theme with the ones taken from the playing cover;
 * the other themes ignore it. Square corners win over the theme's own when the user picks them.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OrpheusTheme(
    scheme: AppThemeScheme = AppThemeScheme.LYRE,
    useSmoothCorners: Boolean = true,
    coverColors: ColorScheme? = null,
    content: @Composable () -> Unit
) {
    val look = scheme.look
    val colors = if (scheme == AppThemeScheme.COVER && coverColors != null) coverColors else scheme.colors
    val shapeSet = if (useSmoothCorners) look.shapes else OrpheusShapeSets.Square
    OrpheusActiveShapes.set = shapeSet
    val materialShapes = remember(shapeSet) { orpheusMaterialShapes(shapeSet) }
    val typography = remember(look) { orpheusTypography(look) }

    OrpheusStatusBarStyle(
        color = colors.background,
        navigationColor = colors.background
    )

    CompositionLocalProvider(
        LocalOrpheusDarkTheme provides scheme.isDark,
        LocalOrpheusShapes provides shapeSet,
        LocalOrpheusLook provides look,
        LocalTerminalChrome provides look.mono,
    ) {
        MaterialTheme(
            colorScheme = colors,
            motionScheme = MotionScheme.expressive(),
            typography = typography,
            shapes = materialShapes,
            content = content
        )
    }
}
