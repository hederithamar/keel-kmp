package dev.keel.foundation.designsystem.component

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import kotlin.math.max
import kotlin.math.min

/*
 * The drawings of a quote's designs (Design.motif). Everything in fractions of the canvas, so they work the same on a wide,
 * short card ([wide]) and in the shared image. What sits under the text is kept soft.
 */

private val DrawScope.w get() = size.width
private val DrawScope.h get() = size.height
private val DrawScope.side get() = min(size.width, size.height)
private val DrawScope.wide get() = size.width > size.height

/** A thin line proportional to the canvas. */
private val DrawScope.hair get() = size.width / 230f

/** [measurer] and [quoteStyle], for the giant quote mark: it is Literata's, not a separate drawing. */
internal fun DrawScope.drawMotif(motif: DesignMotif, measurer: TextMeasurer, quoteStyle: TextStyle) = when (motif) {
    DesignMotif.None -> Unit
    DesignMotif.Sunset -> sunset()
    DesignMotif.Quote -> quoteMark(measurer, quoteStyle)
    DesignMotif.Frame -> frame()
    DesignMotif.Mountains -> mountains()
    DesignMotif.Stars -> stars()
    DesignMotif.Lamp -> lamp(h * 0.95f)
    DesignMotif.Waves -> waves()
    DesignMotif.Band -> band()
    // The lines go with the text (QuoteArt): here only the margin.
    DesignMotif.Notebook -> drawLine(Color(0xFFE3A09A), Offset(w * 0.12f, 0f), Offset(w * 0.12f, h), hair)
    DesignMotif.Branch -> branch()
    DesignMotif.Mosaic -> mosaic()
}

private fun DrawScope.lamp(reach: Float) = drawRect(
    Brush.radialGradient(
        0f to Color(0xFFA86A24), 0.35f to Color(0xFF6B431A), 1f to Color(0xFF1C120A),
        center = Offset(w / 2, 0f), radius = max(reach, w * 0.7f),
    ),
)

private fun DrawScope.band() {
    drawRect(Color(0xFF2E5E4E), size = Size(w * 0.07f, h))
    drawRect(Color(0xFFE2B864), Offset(w * 0.07f, 0f), Size(w * 0.018f, h))
}

private fun DrawScope.sunset() {
    val r = side * 0.15f
    val center = Offset(w * 0.8f, h * 0.9f)
    val sand = Color(0xFFC3AD88)
    val soft = if (wide) 0.16f else 0.3f
    listOf(2.3f, 1.7f).forEach { k ->
        drawArc(sand.copy(alpha = soft), 180f, 180f, false, center - Offset(r * k, r * k), Size(2 * r * k, 2 * r * k), style = Stroke(hair * 1.5f))
    }
    drawArc(Color(0xFFE2B864).copy(alpha = if (wide) 0.16f else 0.5f), 180f, 180f, true, center - Offset(r, r), Size(2 * r, 2 * r))
    drawLine(sand.copy(alpha = 0.4f), Offset(w * 0.62f, center.y), Offset(w, center.y), hair)
}

private fun DrawScope.quoteMark(measurer: TextMeasurer, style: TextStyle) {
    val mark = measurer.measure("“", style.copy(fontSize = (side * 1.05f).toSp(), lineHeight = (side * 1.3f).toSp(), color = Color(0xFFEFD3BA)))
    drawText(mark, topLeft = Offset(w * 0.03f, side * 0.72f - mark.firstBaseline))
}

private fun DrawScope.frame() {
    val teal = Color(0xFF0B6E79)
    fun box(inset: Float, color: Color, width: Float) = w.times(inset).let {
        drawRoundRect(color, Offset(it, it), Size(w - 2 * it, h - 2 * it), CornerRadius.Zero, Stroke(width))
    }
    box(0.04f, teal, hair * 1.4f)
    box(0.058f, teal.copy(alpha = 0.45f), hair * 0.7f)
}

private fun DrawScope.mountains() {
    fun at(v: Float) = h * v
    listOf(
        Triple(0xFF9FC2CB, 0.81f, 0.045f), Triple(0xFF5E93A3, 0.865f, 0.04f), Triple(0xFF2B6274, 0.925f, 0.03f),
    ).forEachIndexed { i, (color, y, a) ->
        val left = if (i == 1) y + a else y
        val right = if (i == 1) y - a * 0.6f else y + a * 0.4f
        drawPath(
            Path().apply {
                moveTo(0f, at(left))
                cubicTo(w * 0.2f, at(y - a), w * 0.35f, at(y - a), w * 0.5f, at(y))
                cubicTo(w * 0.65f, at(y + a), w * 0.85f, at(y - a * 1.2f), w, at(right))
                lineTo(w, h)
                lineTo(0f, h)
                close()
            },
            Color(color),
        )
    }
}

private fun DrawScope.waves() {
    listOf(0xFFA5DEDC to 0.8f, 0xFF57B5BC to 0.86f, 0xFF0B6E79 to 0.92f).forEachIndexed { i, (color, at) ->
        val y = at
        val step = w / 4
        val lift = h * 0.036f * if (i == 1) 1 else -1
        drawPath(
            Path().apply {
                moveTo(0f, h * y)
                repeat(4) { j -> quadraticTo(step * (j + 0.5f), h * y + lift * if (j % 2 == 1) -1 else 1, step * (j + 1), h * y) }
                lineTo(w, h)
                lineTo(0f, h)
                close()
            },
            Color(color),
        )
    }
}

/** Always the same stars (a fixed series, not random): they shine at the edge and are faint behind the text. */
private fun DrawScope.stars() {
    var seed = 7L
    fun next(): Float {
        seed = (seed * 16_807) % 2_147_483_647
        return (seed % 1000) / 1000f
    }
    repeat(46) { i ->
        val x = next()
        val y = next()
        val edge = y < 0.13f || y > 0.87f || x < 0.06f || x > 0.94f
        // At the top and the edges: the center belongs to the number or the section name.
        drawCircle(Color.White.copy(alpha = if (edge) 0.9f else 0.22f), hair * if (i % 5 == 0) 1.3f else 0.7f, Offset(x * w, y * h))
    }
    val m = if (wide) w * 0.034f else side * 0.05f
    val c = Offset(w - m * 1.9f, m * 1.9f)
    fun disc(center: Offset) = Path().apply { addOval(Rect(center, m)) }
    drawPath(Path.combine(PathOperation.Difference, disc(c), disc(c + Offset(m * 0.5f, -m * 0.35f))), Color(0xFFF5D78E))
}

private fun DrawScope.branch() {
    // On the card the branch sits behind the text: lighter.
    val leaf = Color(if (wide) 0xFFDAE4CE else 0xFFB5C9A2)
    val unit = (if (wide) h * 0.62f else side * 0.5f) / 100f
    withTransform({ scale(unit, unit, Offset.Zero) }) {
        drawPath(Path().apply { moveTo(-2f, 62f); quadraticTo(18f, 40f, 62f, -2f) }, if (wide) leaf else Color(0xFFA9BD96), style = Stroke(1f))
        listOf(
            Triple(4f, 55f, -75f), Triple(6f, 52f, 5f), Triple(14f, 45f, -80f), Triple(17f, 42f, 0f), Triple(25f, 34f, -82f),
            Triple(28f, 31f, -4f), Triple(37f, 23f, -85f), Triple(40f, 20f, -6f), Triple(48f, 12f, -86f),
        ).forEach { (x, y, angle) ->
            translate(x, y) { rotate(angle, Offset.Zero) { drawOval(leaf, Offset(0f, -2.7f), Size(14f, 5.4f)) } }
        }
    }
}

/** A strip of colored triangles at the top. */
private fun DrawScope.mosaic() {
    val glass = listOf(0xFFE8A33D, 0xFFC8443B, 0xFF2F7E8C, 0xFF7C4BA0, 0xFFE9C46A, 0xFF3F9C75).map(::Color)
    val lead = Color(0xFF31184A)
    val height = h * if (wide) 0.16f else 0.27f
    val n = if (wide) 6 else 5
    val k = w / n
    fun triangle(a: Offset, b: Offset, c: Offset, color: Color) =
        drawPath(Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); close() }, color)
    for (i in 0..n) {
        val x = i * k
        triangle(Offset(x, 0f), Offset(x + k, 0f), Offset(x + k / 2, height), glass[i % 6])
        triangle(Offset(x, 0f), Offset(x + k / 2, height), Offset(x - k / 2, height), glass[(i + 3) % 6])
        drawLine(lead, Offset(x, 0f), Offset(x + k / 2, height), hair * 2)
        drawLine(lead, Offset(x, 0f), Offset(x - k / 2, height), hair * 2)
    }
}
