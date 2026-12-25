package com.yuukifst.orpheus.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** How the played part of the progress line is drawn; see `OrpheusSeekDrawing.kt`. */
enum class SeekStyle { STRING, WATER, SPARK, STEPS }

/**
 * What a theme changes besides color: the weight and roundness of the variable font,
 * the corners and the progress line.
 */
@Immutable
data class OrpheusLook(
    val voiceWeight: Int,
    val roundness: Int,
    val seekStyle: SeekStyle,
    val shapes: OrpheusShapeSet,
    val mono: Boolean = false,
)

val LocalOrpheusLook = staticCompositionLocalOf { AppThemeScheme.LYRE.look }

val AppThemeScheme.look: OrpheusLook
    get() = when (this) {
        AppThemeScheme.LYRE -> LyreLook
        AppThemeScheme.STYX -> StyxLook
        AppThemeScheme.EMBER -> EmberLook
        AppThemeScheme.EURYDICE -> EurydiceLook
        AppThemeScheme.PHOSPHOR -> PhosphorLook
        AppThemeScheme.COVER -> CoverLook
        AppThemeScheme.LIGHT -> LightLook
        AppThemeScheme.SAKURA -> SakuraLook
    }

val AppThemeScheme.colors: ColorScheme
    get() = when (this) {
        AppThemeScheme.LYRE -> LyreColors
        AppThemeScheme.STYX -> StyxColors
        AppThemeScheme.EMBER -> EmberColors
        AppThemeScheme.EURYDICE -> EurydiceColors
        AppThemeScheme.PHOSPHOR -> PhosphorColors
        AppThemeScheme.COVER -> CoverColors
        AppThemeScheme.LIGHT -> LightColorScheme
        AppThemeScheme.SAKURA -> SakuraColorScheme
    }

private val LyreLook = OrpheusLook(760, 0, SeekStyle.STRING, OrpheusShapeSets.of(cover = 4, control = 8))
private val StyxLook = OrpheusLook(330, 100, SeekStyle.WATER, OrpheusShapeSets.of(cover = 12, control = 22))
private val EmberLook = OrpheusLook(1000, 0, SeekStyle.SPARK, OrpheusShapeSets.Square)
private val EurydiceLook = OrpheusLook(640, 100, SeekStyle.STRING, OrpheusShapeSets.of(cover = 16, control = 22))
private val PhosphorLook = OrpheusLook(500, 0, SeekStyle.STEPS, OrpheusShapeSets.of(cover = 2, control = 2), mono = true)
private val CoverLook = OrpheusLook(850, 40, SeekStyle.STRING, OrpheusShapeSets.of(cover = 8, control = 14))
private val LightLook = OrpheusLook(700, 0, SeekStyle.STRING, OrpheusShapeSets.of(cover = 4, control = 8))
private val SakuraLook = OrpheusLook(600, 100, SeekStyle.WATER, OrpheusShapeSets.Sakura)

private val LyreColors = darkLook(
    page = Color(0xFF0A0908), raised = Color(0xFF15130F), control = Color(0xFF211D17), line = Color(0xFF2E2922),
    text = Color(0xFFF6EFE3), quiet = Color(0xFFA89F90), faint = Color(0xFF5D564C),
    accent = Color(0xFFF2B632), onAccent = Color(0xFF1B1200), second = Color(0xFFE08A5B),
)

private val StyxColors = darkLook(
    page = Color(0xFF02090B), raised = Color(0xFF081417), control = Color(0xFF0F2024), line = Color(0xFF193035),
    text = Color(0xFFE3F4F2), quiet = Color(0xFF87A6A6), faint = Color(0xFF40585A),
    accent = Color(0xFF43E2C8), onAccent = Color(0xFF00201B), second = Color(0xFF8AB8FF),
)

private val EmberColors = darkLook(
    page = Color(0xFF0B0504), raised = Color(0xFF170C0A), control = Color(0xFF251310), line = Color(0xFF371D18),
    text = Color(0xFFFDEEE9), quiet = Color(0xFFB4958D), faint = Color(0xFF5F4640),
    accent = Color(0xFFFF5330), onAccent = Color(0xFF1F0400), second = Color(0xFFFFB347),
)

private val EurydiceColors = darkLook(
    page = Color(0xFF0A0610), raised = Color(0xFF150F1C), control = Color(0xFF22182C), line = Color(0xFF32253F),
    text = Color(0xFFF5EBF8), quiet = Color(0xFFAB9AB4), faint = Color(0xFF574A60),
    accent = Color(0xFFFF94BD), onAccent = Color(0xFF33001A), second = Color(0xFFB9A2FF),
)

private val PhosphorColors = darkLook(
    page = Color(0xFF000000), raised = Color(0xFF071009), control = Color(0xFF0F2014), line = Color(0xFF1B3322),
    text = Color(0xFFDCFFE5), quiet = Color(0xFF82AD8D), faint = Color(0xFF3F5D47),
    accent = Color(0xFF46FF82), onAccent = Color(0xFF002B0E), second = Color(0xFFD5FF5C),
)

private val CoverColors = coverColors(accent = Color(0xFFFF7A59), onAccent = Color(0xFF260800), second = Color(0xFFB9A2FF))

/** The Cover theme: near-black surfaces with a trace of the color taken from the playing cover. */
fun coverColors(accent: Color, onAccent: Color, second: Color): ColorScheme {
    // Oklab shares: below about 0.15 every accent rounds to black and the raised steps disappear.
    fun surface(share: Float) = lerp(Color.Black, accent, share)
    return darkLook(
        page = surface(0.17f), raised = surface(0.23f), control = surface(0.3f), line = surface(0.37f),
        text = lerp(Color.White, accent, 0.06f), quiet = lerp(Color(0xFFA8A8A8), accent, 0.18f),
        faint = lerp(Color(0xFF505050), accent, 0.18f),
        accent = accent, onAccent = onAccent, second = second,
    )
}

/** The colors of an artwork scheme on the near-black surfaces every dark theme uses. */
fun ColorScheme.asCoverColors(): ColorScheme = coverColors(accent = primary, onAccent = onPrimary, second = tertiary)

private fun darkLook(
    page: Color,
    raised: Color,
    control: Color,
    line: Color,
    text: Color,
    quiet: Color,
    faint: Color,
    accent: Color,
    onAccent: Color,
    second: Color,
): ColorScheme = darkColorScheme(
    primary = accent,
    onPrimary = onAccent,
    primaryContainer = lerp(page, accent, 0.18f),
    onPrimaryContainer = text,
    secondary = lerp(text, accent, 0.35f),
    onSecondary = page,
    secondaryContainer = control,
    onSecondaryContainer = text,
    tertiary = second,
    onTertiary = page,
    tertiaryContainer = lerp(page, second, 0.18f),
    onTertiaryContainer = text,
    background = page,
    onBackground = text,
    surface = page,
    onSurface = text,
    surfaceVariant = control,
    onSurfaceVariant = quiet,
    surfaceTint = Color.Transparent,
    inverseSurface = text,
    inverseOnSurface = page,
    inversePrimary = lerp(accent, Color.Black, 0.45f),
    outline = faint,
    outlineVariant = line,
    error = Color(0xFFFF6B5E),
    onError = Color(0xFF2A0300),
    errorContainer = lerp(page, Color(0xFFFF6B5E), 0.2f),
    onErrorContainer = Color(0xFFFFDAD5),
    scrim = Color.Black,
    surfaceBright = line,
    surfaceDim = page,
    surfaceContainerLowest = page,
    surfaceContainerLow = raised,
    surfaceContainer = raised,
    surfaceContainerHigh = control,
    surfaceContainerHighest = line,
    primaryFixed = accent,
    onPrimaryFixed = onAccent,
    primaryFixedDim = accent,
    onPrimaryFixedVariant = onAccent,
    secondaryFixed = control,
    onSecondaryFixed = text,
    secondaryFixedDim = control,
    onSecondaryFixedVariant = quiet,
    tertiaryFixed = second,
    onTertiaryFixed = page,
    tertiaryFixedDim = second,
    onTertiaryFixedVariant = page,
)
