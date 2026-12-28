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
 * (articles and quotes). A project that wants others says so in its [AppLook].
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

/** The text of the whole app: Material's scale ([scale]) and Keel's own styles ([styles]). */
@Immutable
data class KeelType(val scale: Typography, val styles: KeelTextStyles)

/**
 * The base's scale with other families: [titles] for the large titles and the sections', [text] for what is touched or read in a
 * glance and [reading] for articles and quotes. Whoever wants other sizes copies what comes out.
 */
fun keelType(titles: FontFamily, text: FontFamily, reading: FontFamily) = KeelType(keelTypography(titles, text), keelTextStyles(titles, text, reading))

/** The base's: Inter, the neutral choice, and Literata for what is read. */
@Composable
internal fun rememberKeelType(): KeelType {
    val serif = rememberLiterata()
    val sans = rememberInter()
    return remember(serif, sans) { keelType(titles = sans, text = sans, reading = serif) }
}

private fun keelTypography(titles: FontFamily, text: FontFamily): Typography {
    fun style(family: FontFamily, size: Int, line: Int, weight: FontWeight, tracking: Double) = TextStyle(
        fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp,
    )
    fun title(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = style(titles, size, line, weight, tracking)
    fun plain(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = style(text, size, line, weight, tracking)
    return Typography(
        displayLarge = title(52, 56, FontWeight.SemiBold, -0.5),
        displayMedium = title(44, 50, FontWeight.SemiBold, -0.25),
        displaySmall = title(36, 42, FontWeight.SemiBold),
        headlineLarge = title(30, 36, FontWeight.SemiBold, -0.25),
        headlineMedium = title(26, 32, FontWeight.SemiBold),
        headlineSmall = title(22, 28, FontWeight.SemiBold),
        titleLarge = title(19, 26, FontWeight.SemiBold),
        titleMedium = plain(16, 22, FontWeight.SemiBold),
        titleSmall = plain(14, 20, FontWeight.SemiBold),
        bodyLarge = plain(16, 24, FontWeight.Normal),
        bodyMedium = plain(14, 20, FontWeight.Normal),
        bodySmall = plain(12, 16, FontWeight.Normal),
        labelLarge = plain(14, 20, FontWeight.SemiBold, 0.1),
        labelMedium = plain(12, 16, FontWeight.Medium, 0.2),
        labelSmall = plain(11, 16, FontWeight.Medium, 0.3),
    )
}

private fun keelTextStyles(titles: FontFamily, text: FontFamily, reading: FontFamily) = KeelTextStyles(
    eyebrow = TextStyle(
        fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.1.em,
    ),
    sectionTitle = TextStyle(fontFamily = titles, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    reading = TextStyle(fontFamily = reading, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 27.sp),
    quote = TextStyle(
        fontFamily = reading, fontWeight = FontWeight.Normal, fontStyle = FontStyle.Italic, fontSize = 17.sp, lineHeight = 26.sp,
    ),
)
