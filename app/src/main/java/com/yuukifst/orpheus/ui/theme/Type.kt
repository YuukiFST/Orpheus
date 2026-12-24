package com.yuukifst.orpheus.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.yuukifst.orpheus.R

val JetBrainsMonoNerd = FontFamily(
    Font(R.font.jetbrains_mono_nerd_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_nerd_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_nerd_semibold, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono_nerd_bold, FontWeight.Bold),
    Font(R.font.jetbrains_mono_nerd_extrabold, FontWeight.ExtraBold),
)

/** Upright text in the bundled variable font; [roundness] goes from 0 (square ends) to 100. */
@OptIn(ExperimentalTextApi::class)
private fun textFamily(roundness: Int): FontFamily = FontFamily(
    listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(
            resId = R.font.gflex_variable,
            weight = weight,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight.weight),
                FontVariation.Setting("ROND", roundness.toFloat())
            )
        )
    }
)

private val SquareSans = textFamily(roundness = 0)
val RoundedSans = textFamily(roundness = 100)

/** The heading voice of a theme at one width of the font; [width] is 25 (narrow) to 151 (wide), 100 is regular. */
@OptIn(ExperimentalTextApi::class)
internal fun voiceFamily(look: OrpheusLook, width: Int): FontFamily =
    if (look.mono) JetBrainsMonoNerd else voiceFamilies.getOrPut(Triple(look.voiceWeight, look.roundness, width)) {
        FontFamily(
            Font(
                resId = R.font.gflex_variable,
                // Labeled as the heaviest, so a style asking for bold never gets a faux-bold copy.
                weight = FontWeight.Black,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(look.voiceWeight),
                    FontVariation.width(width.toFloat()),
                    FontVariation.Setting("ROND", look.roundness.toFloat())
                )
            )
        )
    }

private val voiceFamilies = java.util.concurrent.ConcurrentHashMap<Triple<Int, Int, Int>, FontFamily>()

/**
 * Headings speak in the theme's voice (its own weight, width and roundness); everything else is quiet text.
 * Styles carry the family, so screens use the type roles and never set one.
 */
fun orpheusTypography(look: OrpheusLook): Typography {
    if (look.mono) return TerminalTypography
    val voice = voiceFamily(look, width = 100)
    val text = if (look.roundness >= 50) RoundedSans else SquareSans
    fun heading(size: Int, line: Int) = TextStyle(
        fontFamily = voice,
        fontWeight = FontWeight.Normal,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = (-0.01).em,
        lineBreak = LineBreak.Heading,
    )
    fun text(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = text,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = TabularNums,
    )
    return Typography(
        displayLarge = heading(56, 60),
        displayMedium = heading(44, 48),
        displaySmall = heading(36, 40),
        headlineLarge = heading(32, 36),
        headlineMedium = heading(28, 32),
        headlineSmall = heading(24, 28),
        titleLarge = heading(20, 26),
        titleMedium = text(16, 21, FontWeight.Medium),
        titleSmall = text(15, 20, FontWeight.Medium),
        bodyLarge = text(16, 24),
        bodyMedium = text(14, 20),
        bodySmall = text(13, 17),
        labelLarge = text(15, 20, FontWeight.SemiBold),
        labelMedium = text(13, 17, FontWeight.Medium),
        labelSmall = text(12, 16, FontWeight.Medium),
    )
}

private const val TabularNums = "tnum"
private const val LabelTrackingSp = 0.8f

val TerminalTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        lineHeight = 52.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.25).sp
    ),
    displaySmall = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        fontWeight = FontWeight.Normal,
        fontSize = 30.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        lineBreak = LineBreak.Heading,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        lineBreak = LineBreak.Heading,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.15).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        lineBreak = LineBreak.Heading,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.1).sp
    ),
    titleLarge = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        lineBreak = LineBreak.Heading,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        lineBreak = LineBreak.Heading,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        lineBreak = LineBreak.Heading,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        lineBreak = LineBreak.Paragraph,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        lineBreak = LineBreak.Paragraph,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = TabularNums
    ),
    bodySmall = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = TabularNums
    ),
    labelLarge = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 16.sp,
        letterSpacing = LabelTrackingSp.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoNerd,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = LabelTrackingSp.sp
    )
)
