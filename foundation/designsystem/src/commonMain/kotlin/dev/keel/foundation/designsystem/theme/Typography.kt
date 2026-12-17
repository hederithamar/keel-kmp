package dev.keel.foundation.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.keel.foundation.designsystem.resources.Res
import dev.keel.foundation.designsystem.resources.inter_medium
import dev.keel.foundation.designsystem.resources.inter_regular
import dev.keel.foundation.designsystem.resources.inter_semibold
import dev.keel.foundation.designsystem.resources.literata_bold
import dev.keel.foundation.designsystem.resources.literata_italic
import dev.keel.foundation.designsystem.resources.literata_regular
import dev.keel.foundation.designsystem.resources.literata_semibold
import org.jetbrains.compose.resources.Font

/**
 * Keel's own styles that Material does not have. They are read with `KeelTheme.text.reading`, etc.
 *
 * Inter is the app's typeface (titles, buttons, labels, lists); Literata only for what is read at leisure
 * (articles and quotes). A project that wants another typeface changes the fonts in `composeResources/font` and these two
 * functions.
 */
@Immutable
data class KeelTextStyles(
    /** Small label above a title. Written in uppercase. Color: `textAccent`. */
    val eyebrow: TextStyle,
    /** Section title inside a screen ("News", "This week"). */
    val sectionTitle: TextStyle,
    /** Long-reading body: articles, guides, legal texts. */
    val reading: TextStyle,
    /** A quotation. */
    val quote: TextStyle,
)

val LocalKeelTextStyles = staticCompositionLocalOf<KeelTextStyles> {
    error("KeelTextStyles only exists inside KeelTheme")
}

@Composable
internal fun rememberLiterata(): FontFamily {
    val regular = Font(Res.font.literata_regular, FontWeight.Normal)
    val italic = Font(Res.font.literata_italic, FontWeight.Normal, FontStyle.Italic)
    val semibold = Font(Res.font.literata_semibold, FontWeight.SemiBold)
    val bold = Font(Res.font.literata_bold, FontWeight.Bold)
    return remember(regular, italic, semibold, bold) { FontFamily(regular, italic, semibold, bold) }
}

@Composable
internal fun rememberInter(): FontFamily {
    val regular = Font(Res.font.inter_regular, FontWeight.Normal)
    val medium = Font(Res.font.inter_medium, FontWeight.Medium)
    val semibold = Font(Res.font.inter_semibold, FontWeight.SemiBold)
    return remember(regular, medium, semibold) { FontFamily(regular, medium, semibold) }
}

/** The Material scale, all in Inter: the neutral choice for a base. Literata is kept for what is read ([keelTextStyles]). */
internal fun keelTypography(sans: FontFamily): Typography {
    fun sans(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
        fontFamily = sans, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp,
    )
    return Typography(
        displayLarge = sans(52, 56, FontWeight.SemiBold, -0.5),
        displayMedium = sans(44, 50, FontWeight.SemiBold, -0.25),
        displaySmall = sans(36, 42, FontWeight.SemiBold),
        headlineLarge = sans(30, 36, FontWeight.SemiBold, -0.25),
        headlineMedium = sans(26, 32, FontWeight.SemiBold),
        headlineSmall = sans(22, 28, FontWeight.SemiBold),
        titleLarge = sans(19, 26, FontWeight.SemiBold),
        titleMedium = sans(16, 22, FontWeight.SemiBold),
        titleSmall = sans(14, 20, FontWeight.SemiBold),
        bodyLarge = sans(16, 24, FontWeight.Normal),
        bodyMedium = sans(14, 20, FontWeight.Normal),
        bodySmall = sans(12, 16, FontWeight.Normal),
        labelLarge = sans(14, 20, FontWeight.SemiBold, 0.1),
        labelMedium = sans(12, 16, FontWeight.Medium, 0.2),
        labelSmall = sans(11, 16, FontWeight.Medium, 0.3),
    )
}

internal fun keelTextStyles(serif: FontFamily, sans: FontFamily) = KeelTextStyles(
    eyebrow = TextStyle(
        fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.1.em,
    ),
    sectionTitle = TextStyle(fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    reading = TextStyle(fontFamily = serif, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 27.sp),
    quote = TextStyle(
        fontFamily = serif, fontWeight = FontWeight.Normal, fontStyle = FontStyle.Italic, fontSize = 17.sp, lineHeight = 26.sp,
    ),
)
