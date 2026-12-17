package dev.keel.extras.drawing

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * What a bucket paints: rows of the grid ([Bucket.GW] × [Bucket.GH]) as triplets (y, x from,
 * x to). [under]: the area was blank and is painted underneath the lines (so no gaps are left at their edges);
 * if it already had color, it is painted on top (changing the color of something already filled). [exact], without the extra cell: what
 * counts in the grid for the next bucket (so a thin line does not disappear).
 */
internal class FillArea(val color: Int, val under: Boolean, val runs: IntArray, val exact: IntArray)

/**
 * The paint bucket: the closed area is computed over a copy of the drawing on a fixed grid, the same on any
 * phone (the drawing only stores where it was tapped). It is recalculated when the drawing changes, not every frame.
 */
internal object Bucket {
    /** The grid: half a canvas unit per cell. */
    const val GW = Sketch.WIDTH / 2
    const val GH = Sketch.HEIGHT / 2

    /** How different a color can be to count as the same area (sum of R, G and B). */
    private const val TOLERANCE = 120
    private const val WHITE = 0xFFFFFF

    /** For each mark of [sketch], what it paints if it is a bucket (null if not). */
    fun areas(sketch: Sketch): List<FillArea?> {
        if (sketch.marks.none { it.kind == Kind.Fill }) return List(sketch.marks.size) { null }
        val raster = ImageBitmap(GW, GH)
        val canvas = Canvas(raster)
        val scope = CanvasDrawScope()
        val size = Size(GW.toFloat(), GH.toFloat())
        fun paint(block: DrawScope.() -> Unit) = scope.draw(Density(1f), LayoutDirection.Ltr, canvas, size, block)
        paint { drawRect(Color.White) }
        val pixels = IntArray(GW * GH)
        return sketch.marks.map { m ->
            if (m.kind != Kind.Fill) {
                paint { drawMark(m, paper = Color.White) }
                null
            } else {
                raster.readPixels(pixels)
                region(pixels, m).also { area -> paint { drawFill(area, grid = true) } }
            }
        }
    }

    /** The area of the color where it was tapped, with one extra cell toward the edges (it ends up under the line). */
    private fun region(pixels: IntArray, m: Mark): FillArea {
        val sx = (m.points[0] * GW / Sketch.WIDTH).coerceIn(0, GW - 1)
        val sy = (m.points[1] * GH / Sketch.HEIGHT).coerceIn(0, GH - 1)
        val seed = pixels[sy * GW + sx] and WHITE
        val inside = BooleanArray(GW * GH)
        val stack = IntArray(GW * GH)
        var top = 0
        stack[top++] = sy * GW + sx
        inside[sy * GW + sx] = true
        while (top > 0) {
            val i = stack[--top]
            val x = i % GW
            val y = i / GW
            fun visit(j: Int) {
                if (!inside[j] && close(pixels[j] and WHITE, seed)) {
                    inside[j] = true
                    stack[top++] = j
                }
            }
            if (x > 0) visit(i - 1)
            if (x < GW - 1) visit(i + 1)
            if (y > 0) visit(i - GW)
            if (y < GH - 1) visit(i + GW)
        }
        return FillArea(m.color, under = seed == WHITE, runs = runs(grow(inside)), exact = runs(inside))
    }

    /** The marked cells, by rows: (y, x from, x to). */
    private fun runs(cells: BooleanArray): IntArray {
        val out = ArrayList<Int>()
        for (y in 0 until GH) {
            var x = 0
            while (x < GW) {
                if (!cells[y * GW + x]) {
                    x++
                    continue
                }
                val from = x
                while (x < GW && cells[y * GW + x]) x++
                out += y
                out += from
                out += x
            }
        }
        return out.toIntArray()
    }

    /** One more cell in each direction: covers the smoothed edge of the lines. */
    private fun grow(inside: BooleanArray): BooleanArray {
        val out = inside.copyOf()
        for (i in inside.indices) {
            if (!inside[i]) continue
            val x = i % GW
            if (x > 0) out[i - 1] = true
            if (x < GW - 1) out[i + 1] = true
            if (i >= GW) out[i - GW] = true
            if (i < GW * (GH - 1)) out[i + GW] = true
        }
        return out
    }

    private fun close(a: Int, b: Int): Boolean {
        val d = kotlin.math.abs((a shr 16 and 0xFF) - (b shr 16 and 0xFF)) +
            kotlin.math.abs((a shr 8 and 0xFF) - (b shr 8 and 0xFF)) +
            kotlin.math.abs((a and 0xFF) - (b and 0xFF))
        return d <= TOLERANCE
    }
}

/** Paints [area] at this canvas's scale (in the view or in the minimap; [grid], on the bucket's grid). */
internal fun DrawScope.drawFill(area: FillArea, grid: Boolean = false) {
    val cell = size.width / Bucket.GW
    val path = Path()
    val r = if (grid) area.exact else area.runs
    var i = 0
    while (i < r.size) {
        path.addRect(androidx.compose.ui.geometry.Rect(Offset(r[i + 1] * cell, r[i] * cell), Size((r[i + 2] - r[i + 1]) * cell, cell)))
        i += 3
    }
    drawPath(path, Color(-0x1000000 or area.color), blendMode = if (area.under && !grid) BlendMode.DstOver else BlendMode.SrcOver)
}

/** The whole drawing: each mark in its order and, for buckets, their area ([areas], from [Bucket.areas]). */
internal fun DrawScope.drawSketch(sketch: Sketch, areas: List<FillArea?>) {
    sketch.marks.forEachIndexed { i, m -> areas.getOrNull(i)?.let { drawFill(it) } ?: drawMark(m, null) }
}
