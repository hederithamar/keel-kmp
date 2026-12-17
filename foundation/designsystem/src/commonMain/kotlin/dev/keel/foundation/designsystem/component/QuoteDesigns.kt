package dev.keel.foundation.designsystem.component

import kotlin.random.Random
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import dev.keel.foundation.designsystem.theme.KeelTheme

/** The typeface of a design. Literata and Inter ship with the app; the handwritten one is the system's. */
enum class DesignFont { SerifItalic, Serif, SerifSemiBold, SerifBold, Sans, Script }

/** The background drawing (`QuoteMotifs.kt`). They are shapes, no photos: they look the same on all three platforms. */
enum class DesignMotif { None, Sunset, Quote, Frame, Mountains, Stars, Lamp, Waves, Band, Notebook, Branch, Mosaic }

/**
 * A curated design for a quote, in the shared image and on its card: background (gradient),
 * drawing, text color, accent, typeface, alignment and position. They are graphic artwork, not UI: they use fixed colors
 * (they look the same in light or dark mode) and each combination was checked so the text is readable. [glow] gives a soft glow
 * around the text; [headline], the first sentence large and the rest smaller.
 *
 * The text's place is given as fractions of the width ([side], [start]) and of the height ([top], [bottom]; on the card, which is short,
 * [cardTop] and [cardBottom]): whatever the drawing takes up.
 */
data class Design(
    val id: String,
    val background: List<Color>,
    val text: Color,
    val accent: Color,
    val font: DesignFont,
    val align: TextAlign = TextAlign.Center,
    val glow: Boolean = false,
    val motif: DesignMotif = DesignMotif.None,
    val vertical: Alignment.Vertical = Alignment.CenterVertically,
    val headline: Boolean = false,
    /** With «»; without them, the quote mark is already drawn. */
    val quoted: Boolean = true,
    /** The accent line above the text, in the image. */
    val line: Boolean = false,
    val side: Float = 0.1f,
    val start: Float? = null,
    val top: Float = 0f,
    val bottom: Float = 0f,
    val cardTop: Float = 0f,
    val cardBottom: Float = 0f,
    /** The signature (the app name): its color if it sits over the drawing and how far above the edge it is. */
    val signature: Color = text,
    val signatureBottom: Float = 0.03f,
)

private val Navy = Color(0xFF0F2A4A)
private val Gold = Color(0xFFC9A96E)

private fun flat(color: Long) = listOf(Color(color), Color(color))

/** The plain color-and-text designs: as they were born (line on top and text in the center). */
private fun plain(id: String, background: List<Color>, text: Color, accent: Color, font: DesignFont, align: TextAlign = TextAlign.Center, glow: Boolean = false) =
    Design(id, background, text, accent, font, align, glow, line = true, side = 0.09f)

/** The designs, in the order "Another design" cycles through them (light and dark alternating). The first is the brand's. */
val Designs: List<Design> = listOf(
    plain("marca", listOf(Navy, Color(0xFF1C3D63)), Color.White, Gold, DesignFont.SerifItalic),
    Design("comilla", flat(0xFFF8EBDD), Color(0xFF3B1F14), Color(0xFF8A3F18), DesignFont.SerifBold, TextAlign.Start, motif = DesignMotif.Quote, vertical = Alignment.Bottom, quoted = false),
    Design("titular", listOf(Color(0xFF8C2F1B), Color(0xFFA9401F)), Color(0xFFFFF6EA), Color(0xFFFFE0B0), DesignFont.SerifBold, TextAlign.Start, headline = true),
    Design(
        "montanas", listOf(Color(0xFFDCECF0), Color(0xFFF6E7D6)), Color(0xFF10293B), Color(0xFF1D4F63), DesignFont.Sans, TextAlign.Start,
        motif = DesignMotif.Mountains, vertical = Alignment.Top, bottom = 0.27f, cardBottom = 0.22f, signature = Color.White,
    ),
    Design("estrellas", listOf(Color(0xFF0B1026), Color(0xFF2C2A5C)), Color(0xFFF2F0FF), Color(0xFFF5D78E), DesignFont.Serif, motif = DesignMotif.Stars, top = 0.12f, cardTop = 0.07f),
    Design(
        "olas", flat(0xFFD9F3F0), Color(0xFF06363D), Color(0xFF0B5F69), DesignFont.Sans,
        motif = DesignMotif.Waves, vertical = Alignment.Top, bottom = 0.25f, cardBottom = 0.2f, signature = Color.White,
    ),
    plain("bosque", listOf(Color(0xFF14352B), Color(0xFF2E5E4E)), Color(0xFFF1F5EF), Color(0xFFBFD8A5), DesignFont.Script),
    plain("amanecer", listOf(Color(0xFFF7D9B5), Color(0xFFE9A880)), Color(0xFF3A1F12), Color(0xFF8A3B12), DesignFont.Serif),
    Design(
        "atardecer", listOf(Color(0xFF0F2B49), Color(0xFF24466B)), Color.White, Color(0xFFE2B864), DesignFont.SerifItalic, TextAlign.Start,
        motif = DesignMotif.Sunset, vertical = Alignment.Top, bottom = 0.2f,
    ),
    plain("papel", listOf(Color(0xFFF6F1E7), Color(0xFFEDE4D3)), Color(0xFF2B2621), Color(0xFF9A7B4F), DesignFont.SerifBold, TextAlign.Start),
    Design("mosaico", flat(0xFF31184A), Color.White, Color(0xFFFFD873), DesignFont.SerifBold, TextAlign.Start, motif = DesignMotif.Mosaic, top = 0.3f, cardTop = 0.17f),
    Design("rama", flat(0xFFEEF2E6), Color(0xFF26382B), Color(0xFF3F5C39), DesignFont.SerifItalic, TextAlign.End, motif = DesignMotif.Branch, top = 0.2f, cardTop = 0.06f),
    plain("noche", listOf(Color(0xFF0B0B1A), Color(0xFF241A4A)), Color(0xFFF2EEFF), Color(0xFF9DE6FF), DesignFont.Sans, glow = true),
    Design("franja", flat(0xFFFFFFFF), Color(0xFF14202E), Color(0xFF2E5E4E), DesignFont.SerifSemiBold, TextAlign.Start, motif = DesignMotif.Band, start = 0.15f),
    plain("fuego", listOf(Color(0xFF3B0A1E), Color(0xFFB3261E)), Color(0xFFFFF4E8), Color(0xFFFFC56B), DesignFont.SerifBold, glow = true),
    Design("cuaderno", flat(0xFFFFFDF4), Color(0xFF1F2F55), Color(0xFFA8322B), DesignFont.SerifItalic, TextAlign.Start, motif = DesignMotif.Notebook, start = 0.17f),
    Design("lampara", flat(0xFF1C120A), Color(0xFFFFF3DC), Color(0xFFF2BE5C), DesignFont.SerifSemiBold, motif = DesignMotif.Lamp),
    plain("cielo", listOf(Color(0xFF8EC5FC), Color(0xFFE0C3FC)), Color(0xFF1E2140), Color(0xFF3B3F8F), DesignFont.Sans, TextAlign.Start),
    Design("marco", flat(0xFFFBFAF5), Color(0xFF12343B), Color(0xFF0B6E79), DesignFont.Serif, motif = DesignMotif.Frame, side = 0.12f, signatureBottom = 0.075f),
    plain("blanco", listOf(Color.White, Color(0xFFF2F4F7)), Color(0xFF101828), Navy, DesignFont.SerifItalic, TextAlign.Start),
)

/** The next design in the list (wraps around to the first). */
fun nextDesign(current: Design): Design = Designs[(Designs.indexOf(current) + 1).mod(Designs.size)]

/** The previous one in the list (from the first, to the last). */
fun previousDesign(current: Design): Design = Designs[(Designs.indexOf(current) - 1).mod(Designs.size)]

/** A random one, different from [except] (so "Random" always changes something). */
fun randomDesign(except: Design? = null, random: Random = Random): Design = Designs.filter { it != except }.random(random)

/** The design's text style at [size], with its color, alignment and glow. */
@Composable
internal fun Design.textStyle(size: TextUnit): TextStyle = TextStyle(
    fontFamily = when (font) {
        DesignFont.Sans -> KeelTheme.typography.bodyLarge.fontFamily
        DesignFont.Script -> FontFamily.Cursive
        else -> KeelTheme.typography.displayLarge.fontFamily
    },
    fontWeight = when (font) {
        DesignFont.SerifBold -> FontWeight.Bold
        DesignFont.Sans, DesignFont.SerifSemiBold -> FontWeight.SemiBold
        else -> FontWeight.Normal
    },
    fontStyle = if (font == DesignFont.SerifItalic) FontStyle.Italic else FontStyle.Normal,
    fontSize = size,
    color = text,
    textAlign = align,
    shadow = if (glow) Shadow(accent.copy(alpha = 0.75f), Offset.Zero, blurRadius = size.value * 0.9f) else null,
)
