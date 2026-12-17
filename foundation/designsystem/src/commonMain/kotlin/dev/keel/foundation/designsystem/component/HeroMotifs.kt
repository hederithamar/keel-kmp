package dev.keel.foundation.designsystem.component

import androidx.compose.ui.graphics.drawscope.rotate

import androidx.compose.ui.geometry.Size

import androidx.compose.ui.geometry.CornerRadius

import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.motion.MotionDurations
import dev.keel.foundation.designsystem.motion.rememberEntrance
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.designsystem.token.KeelPalette

/*
 * The hero motifs: a gold drawing at the bottom right, next to the buttons, standing on where the sheet begins. They
 * are neutral; each project picks the one for each cover (or draws its own):
 *
 * - [MOTIF_SPROUT]: a growing sprout.
 * - [MOTIF_DOTS]: a grid of dots (the base's one).
 * - [MOTIF_HIGHLIGHT]: some lines of text with one highlighted.
 * - [MOTIF_PIECES]: some pieces inside their rings.
 *
 * The numbers are in dp, measured from the right edge and from the top edge of the sheet.
 */

/** [dev.keel.foundation.designsystem.model.CampaignHeroModel.motif]: a growing sprout. */
const val MOTIF_SPROUT = "sprout"

/** A grid of dots that starts in the corner: the base's neutral motif. */
const val MOTIF_DOTS = "dots"

/** Four lines of a page and, among them, the one someone underlined in gold. */
const val MOTIF_HIGHLIGHT = "highlight"

/** Some pieces (a square, a triangle and a circle) inside their rings. */
const val MOTIF_PIECES = "pieces"

/** The motifs that enter slowly ([MotionDurations.HERO_MOTIF]): the sprout, the dots and the pieces. */
private val SlowMotifs = setOf(MOTIF_SPROUT, MOTIF_DOTS, MOTIF_PIECES)

/** How long the highlighted line lasts: the lines wave, then the underline and the dot (see [highlight]). */
private const val HIGHLIGHT_MS = 2_200

/**
 * How far a cover's motif has come out (0 to 1), just once on arrival. The sprout, the dots and the pieces come in
 * slowly so you can see them grow; the others, with the usual arrival.
 */
@Composable
fun rememberHeroMotifReveal(motif: String?): Float =
    // Linear: the drawing has its own stages and each must last as long as it says (with the arrival curve, the waves
    // went by in an instant).
    if (motif == MOTIF_HIGHLIGHT) rememberEntrance(delayMs = 250L, durationMs = HIGHLIGHT_MS, easing = LinearEasing)
    else if (motif in SlowMotifs) rememberEntrance(delayMs = 150L, durationMs = MotionDurations.HERO_MOTIF)
    else rememberEntrance(durationMs = MotionDurations.ARRIVAL)

/**
 * How far the cover subtitle with [motif] may reach, so as not to overlap it: the pieces are drawn at the height of
 * the text. The other motifs sit next to the buttons and the text uses the full width (null).
 */
fun heroTextWidth(motif: String?): Dp? = if (motif == MOTIF_PIECES) 237.dp else null

/** The motifs drawn at the bottom right of the hero. */
val HeroMotifs = setOf(MOTIF_SPROUT, MOTIF_DOTS, MOTIF_HIGHLIGHT, MOTIF_PIECES)

/**
 * The motifs a cover draws even when its family brings its own band ([ColorFamily.hasBand]): the pieces have their
 * own cover drawing, different from their cards'.
 */
val MotifsOverFamily = setOf(MOTIF_PIECES)

/**
 * A cover's color: its gradient from [deep] to [bright] and [accent], the light tone of its motif next to the gold.
 * It goes with the cover's motif, not with the server: that way installed versions, which do not know it, keep the
 * usual color.
 */
data class HeroTone(val deep: Color, val bright: Color, val accent: Color)

/**
 * The tone of the cover that carries [motif]: the sprout goes with [HeroTones.Dawn]. Null: the cover has no tone of
 * its own (the brand color, or that of its color family).
 */
fun heroToneOf(motif: String?): HeroTone? = when (motif) {
    MOTIF_SPROUT -> HeroTones.Dawn
    else -> null
}

/** The cover tones. [Dawn]: from night to first light, with the rising sun. */
object HeroTones {
    val Dawn = HeroTone(KeelPalette.DawnNight.color, KeelPalette.DawnLight.color, KeelPalette.DawnPeach.color)
}

/**
 * Draws [motif] behind the content, at the bottom right. [accent]: the second tone of its section ([HeroTone]); if not
 * given, everything in [color] (the gold), as in onboarding.
 */
fun Modifier.heroMotif(motif: String?, color: Color, sheetInset: Dp = 0.dp, accent: Color? = null, reveal: () -> Float = { 1f }): Modifier =
    if (motif == null || motif !in HeroMotifs) this else drawBehind {
        val r = reveal().coerceIn(0f, 1f)
        if (r <= 0f) return@drawBehind
        val floor = size.height - sheetInset.toPx()
        clipRect(bottom = floor + 2.dp.toPx()) { drawHeroMotif(motif, color, accent, floor, r) }
    }

private fun DrawScope.drawHeroMotif(motif: String, gold: Color, accent: Color?, floor: Float, reveal: Float) {
    val second = accent ?: gold
    val u = density
    when (motif) {
        MOTIF_SPROUT -> svg200(origin = Offset(size.width - 136f * u, floor - 130f * u), scale = 0.685f * u) { sprout(gold, accent, reveal) }
        // The grid starts in the bottom corner and spreads on arrival.
        MOTIF_DOTS -> drawDotField(second, reach = 260f * u * (0.3f + 0.7f * reveal), corner = Offset(size.width, floor), upward = true, strength = 0.6f * reveal)
        MOTIF_HIGHLIGHT -> highlight(gold, floor, reveal)
        MOTIF_PIECES -> pieces(gold, floor, reveal)
    }
}

/**
 * The pieces: two faint gold rings and, inside, the pieces that come out one after another: the tilted gold square,
 * the mint triangle and the coral circle. The center of the rings is 43 dp from the edge and 82 dp above the sheet, so
 * the big ring sits whole above the sheet (before, it was cut off by it and barely visible).
 */
private fun DrawScope.pieces(gold: Color, floor: Float, reveal: Float) {
    val u = density
    val c = Offset(size.width - 43f * u, floor - 82f * u)
    listOf(46f to 0.3f, 70f to 0.18f).forEachIndexed { i, (radius, alpha) ->
        val a = ((reveal * 5f) - i).coerceIn(0f, 1f)
        drawCircle(gold.copy(alpha = alpha * a), radius = radius * u, center = c, style = Stroke(2f * u))
    }
    fun part(i: Int) = ((reveal * 5f) - 2f - i).coerceIn(0f, 1f)
    val side = 26f * u * part(0)
    if (side > 0f) {
        val at = Offset(c.x - 23f * u, c.y - 24f * u)
        rotate(-14f, pivot = at) {
            drawRoundRect(gold, topLeft = Offset(at.x - side / 2, at.y - side / 2), size = Size(side, side), cornerRadius = CornerRadius(7f * u * part(0)))
        }
    }
    val h = 26f * u * part(1)
    if (h > 0f) {
        val top = Offset(c.x + 15f * u, c.y - 34f * u)
        drawPath(Path().apply { moveTo(top.x, top.y); lineTo(top.x + h * 0.615f, top.y + h); lineTo(top.x - h * 0.615f, top.y + h); close() }, KeelPalette.PieceMint.color)
    }
    drawCircle(KeelPalette.PieceCoral.color, radius = 12f * u * part(2), center = Offset(c.x + 19f * u, c.y + 18f * u))
}

/** Draws on a 200 × 200 canvas, with its corner at [origin]. */
private inline fun DrawScope.svg200(origin: Offset, scale: Float, crossinline block: DrawScope.() -> Unit) {
    translate(origin.x, origin.y) { scale(scale, scale, pivot = Offset.Zero) { block() } }
}

/**
 * The sprout: the ground, the stem that rises and two leaves; the seed on top. It comes out from the bottom up with
 * [reveal]. With [accent] ([HeroTones.Dawn]): behind it, to its left, the rising sun with two halos and the ground in
 * that tone; the stem and leaves, gold.
 */
private fun DrawScope.sprout(gold: Color, accent: Color?, reveal: Float) {
    if (accent != null) {
        val sun = (reveal * 2.5f).coerceIn(0f, 1f)
        clipRect(bottom = 175f) {
            drawCircle(accent.copy(alpha = 0.85f * sun), radius = 32f, center = Offset(85f, 175f))
            drawCircle(accent.copy(alpha = 0.4f * sun), radius = 55f, center = Offset(85f, 175f), style = Stroke(2.2f))
            drawCircle(accent.copy(alpha = 0.2f * sun), radius = 82f, center = Offset(85f, 175f), style = Stroke(2.2f))
        }
    }
    val ground = Path().apply { moveTo(if (accent != null) 60f else 70f, 176f); cubicTo(110f, 168f, 170f, 168f, 210f, 176f) }
    drawPath(ground, (accent ?: gold).copy(alpha = if (accent != null) 0.75f else 0.45f), style = Stroke(1.5f))
    val stemPart = (reveal * 2f).coerceIn(0f, 1f)
    clipRect(top = 172f - 80f * stemPart) {
        val stem = Path().apply { moveTo(150f, 172f); cubicTo(150f, 150f, 144f, 130f, 152f, 108f) }
        drawPath(stem, gold.copy(alpha = 0.8f), style = Stroke(2.2f, cap = StrokeCap.Round))
    }
    val leaves = ((reveal - 0.4f) / 0.6f).coerceIn(0f, 1f)
    if (leaves > 0f) {
        val left = Path().apply { moveTo(150f, 146f); cubicTo(130f, 146f, 118f, 134f, 116f, 120f); cubicTo(132f, 120f, 146f, 130f, 150f, 146f); close() }
        val right = Path().apply { moveTo(151f, 130f); cubicTo(168f, 128f, 180f, 116f, 182f, 102f); cubicTo(166f, 104f, 154f, 114f, 151f, 130f); close() }
        drawPath(left, gold.copy(alpha = 0.55f * leaves))
        drawPath(right, gold.copy(alpha = 0.8f * leaves))
        drawCircle(gold.copy(alpha = leaves), radius = 3f, center = Offset(153f, 96f))
    }
}

/** How far [r] (0 to 1) is within the span from [from] to [to], from 0 to 1. */
private fun span(r: Float, from: Float, to: Float): Float = ((r - from) / (to - from)).coerceIn(0f, 1f)

/**
 * The highlighted line, measured from the right edge and the top edge of the sheet. It enters like a notebook: the
 * lines arrive waving and bounce until they are flat, one after another; once still, a gold stroke suddenly underlines
 * the middle line, the background lights up behind it and at the end the dot turns on. After that nothing moves.
 */
private fun DrawScope.highlight(gold: Color, floor: Float, reveal: Float) {
    val u = density
    val right = size.width
    // Lines: (height above the sheet, length).
    val lines = listOf(156f to 94f, 142f to 86f, 114f to 90f, 100f to 64f)
    lines.forEachIndexed { i, (up, length) ->
        val t = span(reveal, i * 0.07f, 0.4f + i * 0.07f)
        if (t <= 0f) return@forEachIndexed
        // The wave dies down bouncing: amplitude that falls and switches sides, flat at the end.
        val wave = 4f * u * (1f - t) * (1f - t) * kotlin.math.cos(t * 3f * kotlin.math.PI.toFloat())
        val x0 = right - 104f * u
        val w = length * u
        val y = floor - up * u
        val path = Path().apply {
            moveTo(x0, y)
            for (k in 1..24) {
                val f = k / 24f
                lineTo(x0 + w * f, y + wave * kotlin.math.sin(f * 2f * kotlin.math.PI.toFloat() + t * 4f))
            }
        }
        drawPath(path, Color.White.copy(alpha = 0.3f * (t * 3f).coerceAtMost(1f)), style = Stroke(1.8f * u, cap = StrokeCap.Round))
    }
    // The underline is a quick stroke, like a marker: a tenth of the time.
    val mark = span(reveal, 0.64f, 0.74f).let { 1f - (1f - it) * (1f - it) }
    if (mark > 0f) {
        val top = floor - 136f * u
        val left = right - 108f * u
        drawRoundRect(
            gold.copy(alpha = 0.2f), topLeft = Offset(left, top), size = androidx.compose.ui.geometry.Size(100f * u * mark, 16f * u),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f * u),
        )
        drawRect(gold, topLeft = Offset(left, top), size = androidx.compose.ui.geometry.Size(3f * u, 16f * u))
        val y = floor - 128f * u
        drawLine(gold, Offset(right - 98f * u, y), Offset(right - 98f * u + 74f * u * mark, y), strokeWidth = 2f * u, cap = StrokeCap.Round)
    }
    val dot = span(reveal, 0.76f, 0.9f)
    if (dot > 0f) {
        val pop = 1f + 0.35f * kotlin.math.sin(dot * kotlin.math.PI.toFloat())
        drawCircle(gold, radius = 5f * u * dot * pop, center = Offset(right - 14f * u, floor - 128f * u))
    }
}
