package dev.keel.foundation.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.darkColors

/**
 * A color family: the tone a section of the app uses to stand out from the others (its tile in a row, its ink on a
 * label, its button). Keel ships a few neutral ones in [ColorFamilies]; each project defines its own with this same
 * type, and may draw its own artwork ([Tile], [drawBand]).
 *
 * The tile ([deep] → [bright], with [glow] on top) is artwork with fixed colors: it looks the same in light or dark
 * mode. What goes on the screen (tints, title ink, buttons) comes from [tint], [ink] and [action], which do change
 * with the theme.
 *
 * - [deep] → [bright]: the tile's gradient (from the top corner to the bottom one).
 * - [glow]: the accent on the tile.
 * - [lightInk] / [darkInk]: the family's ink over the background (the label, the "Open ›" action).
 * - [lightTint] / [darkTint]: its soft background.
 */
interface ColorFamily {
    val key: String
    val deep: Color
    val bright: Color
    val glow: Color
    val lightInk: Color
    val darkInk: Color
    val lightTint: Color
    val darkTint: Color

    /** The soft background for whatever belongs to this family on screen. */
    @Composable @ReadOnlyComposable
    fun tint(): Color = if (isDarkTheme()) darkTint else lightTint

    /** Titles, labels and progress bars over the screen background. */
    @Composable @ReadOnlyComposable
    fun ink(): Color = if (isDarkTheme()) darkInk else lightInk

    /** The family's button and its text ([onAction]). */
    @Composable @ReadOnlyComposable
    fun action(): Color = if (isDarkTheme()) darkInk else lightInk

    @Composable @ReadOnlyComposable
    fun onAction(): Color = if (isDarkTheme()) Color(0xFF0E1A2B) else Color.White

    /** Its small tile (the one in a row): whoever uses it sets the size and clips it. The base's is [KeelFamilyArt]. */
    @Composable
    fun Tile(modifier: Modifier) {
        KeelFamilyArt(this, modifier)
    }

    /**
     * Whether it brings artwork for the band at the bottom of a carousel cover ([drawBand]): then it goes instead of
     * the cover's motif. The base's ones do not.
     */
    val hasBand: Boolean get() = false

    /** Its artwork in the band at the bottom of a carousel cover, coming in with [reveal] (0 → 1). */
    fun DrawScope.drawBand(reveal: Float) {}
}

/** A colors-only family, with the base's tile. */
fun ColorFamily(
    key: String,
    deep: Color,
    bright: Color,
    glow: Color,
    lightInk: Color = deep,
    darkInk: Color = glow,
    lightTint: Color = bright.copy(alpha = 0.12f),
    darkTint: Color = bright.copy(alpha = 0.2f),
): ColorFamily = PlainColorFamily(key, deep, bright, glow, lightInk, darkInk, lightTint, darkTint)

private data class PlainColorFamily(
    override val key: String,
    override val deep: Color,
    override val bright: Color,
    override val glow: Color,
    override val lightInk: Color,
    override val darkInk: Color,
    override val lightTint: Color,
    override val darkTint: Color,
) : ColorFamily

/** Whether the app is drawing its dark theme right now: for a project's own pieces that draw differently in the dark. */
@Composable @ReadOnlyComposable
fun isDarkTheme(): Boolean = KeelTheme.colors == KeelTheme.darkColors

/**
 * The color families Keel ships, named by their tone. [of] gives the one for a key ("teal"). A project adds its own
 * with [install]: what its lookup returns wins, also for the base's keys (so a project dresses in its own way the
 * neutral or the green family the base's pieces use).
 */
object ColorFamilies {
    private fun family(key: String, deep: Long, bright: Long, ink: Long, tint: Long, darkInk: Long, darkTint: Long) =
        ColorFamily(key, Color(deep), Color(bright), Color(0xFFE2B864), Color(ink), Color(darkInk), Color(tint), Color(darkTint))

    private val base = listOf(
        family("slate", 0xFF1E2128, 0xFF3A3F4A, 0xFF1E2128, 0xFFEDEEF1, 0xFFC5CAD3, 0xFF25282E),
        family("teal", 0xFF002E3C, 0xFF00566B, 0xFF003F50, 0xFFE1F4FB, 0xFF7FD2EE, 0xFF0F333E),
        family("amber", 0xFF643E03, 0xFF936323, 0xFF653E00, 0xFFFAEEE1, 0xFFEABA83, 0xFF3C2A13),
        family("green", 0xFF003C17, 0xFF236436, 0xFF003C17, 0xFFE4F3EA, 0xFF9AD5A5, 0xFF1C3422),
        family("violet", 0xFF1E1446, 0xFF43308F, 0xFF43308F, 0xFFEEEAFB, 0xFFC4B8F5, 0xFF2A2347),
        family("plum", 0xFF5D2E5A, 0xFF8C5087, 0xFF672E63, 0xFFF9EBF7, 0xFFE6AFE0, 0xFF3B2539),
    )

    private var lookup: (key: String, format: String?) -> ColorFamily? = { _, _ -> null }

    /** Graphite: the neutral one, and the one for whoever asks for no other. */
    val Slate: ColorFamily get() = of("slate")
    val Teal: ColorFamily get() = of("teal")
    val Amber: ColorFamily get() = of("amber")
    val Green: ColorFamily get() = of("green")
    val Violet: ColorFamily get() = of("violet")
    val Plum: ColorFamily get() = of("plum")

    /** All of them, in order: whatever goes in a row takes the one for its place so it does not repeat its neighbor's. */
    val all: List<ColorFamily> get() = listOf(Slate, Teal, Amber, Green, Violet, Plum)

    /**
     * The project's families: [lookup] gives the one for a key (and its format, if any: "course", "challenge"…) or
     * null to leave it to the base. Called once when the app opens.
     */
    fun install(lookup: (key: String, format: String?) -> ColorFamily?) {
        this.lookup = lookup
    }

    /** Back to the base's families only (tests). */
    fun reset() {
        lookup = { _, _ -> null }
    }

    /** The family for [key]; an unknown key (or none) gets the neutral one. */
    fun of(key: String?, format: String? = null): ColorFamily =
        key?.let { lookup(it, format) } ?: base.firstOrNull { it.key == key } ?: base.first()
}

/**
 * A family's tile: its gradient and, at the top right, a dot of [ColorFamily.glow] with two rings. Whoever uses it
 * sets the size and clips it.
 */
@Composable
fun KeelFamilyArt(family: ColorFamily, modifier: Modifier = Modifier) {
    Canvas(modifier.background(Brush.linearGradient(listOf(family.deep, family.bright)))) {
        val center = Offset(size.width * 0.72f, size.height * 0.3f)
        val unit = size.minDimension
        drawCircle(family.glow.copy(alpha = 0.9f), radius = unit * 0.11f, center = center)
        drawCircle(family.glow.copy(alpha = 0.45f), radius = unit * 0.26f, center = center, style = Stroke(unit * 0.03f))
        drawCircle(family.glow.copy(alpha = 0.22f), radius = unit * 0.42f, center = center, style = Stroke(unit * 0.03f))
    }
}
