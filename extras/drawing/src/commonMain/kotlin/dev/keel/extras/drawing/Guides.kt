package dev.keel.extras.drawing

import dev.keel.foundation.common.Texts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.keel.foundation.designsystem.theme.KeelTheme
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

/**
 * "Complete the part": what the canvas marks for drawing in parts. [peek]: the drawing of whoever
 * went before; at the top only its bottom edge is shown ([BAND]), to continue from there. [handoff]: at the bottom, the red line
 * from which whoever goes next will see. The labels go over each band.
 */
@Immutable
data class Guides(val peek: Sketch? = null, val handoff: Boolean = false, val peekLabel: String = "", val handoffLabel: String = "") {
    companion object {
        /** The height of the band that passes from one part to the next, in canvas units (of [Sketch.HEIGHT]). */
        const val BAND = 100

        /** The band, as a fraction of the canvas height. */
        const val BAND_FRACTION = BAND.toFloat() / Sketch.HEIGHT
    }
}

private val Ink = Color(0xFF1E1446)
private val Red = Color(0xFFE2574C)

/** Before the drawing: the background of each band and, at the top, the edge of the previous drawing. */
internal fun DrawScope.drawGuidesUnder(g: Guides, peekAreas: List<FillArea?>) {
    val unit = size.width / Sketch.WIDTH
    val band = Guides.BAND * unit
    if (g.peek != null) {
        drawRect(Ink.copy(alpha = 0.06f), size = Size(size.width, band))
        clipRect(bottom = band) {
            translate(top = -(Sketch.HEIGHT - Guides.BAND) * unit) { drawSketch(g.peek, peekAreas) }
        }
    }
    if (g.handoff) drawRect(Red.copy(alpha = 0.07f), topLeft = Offset(0f, (Sketch.HEIGHT - Guides.BAND) * unit), size = Size(size.width, band))
}

/** Over the drawing: the dashed lines where your part starts and ends. */
internal fun DrawScope.drawGuidesOver(g: Guides) {
    val unit = size.width / Sketch.WIDTH
    val dash = PathEffect.dashPathEffect(floatArrayOf(10 * unit, 7 * unit))
    fun line(y: Float, color: Color) = drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = 4 * unit, pathEffect = dash)
    if (g.peek != null) line(Guides.BAND * unit, Red.copy(alpha = 0.6f))
    if (g.handoff) line((Sketch.HEIGHT - Guides.BAND) * unit, Red)
}

/** The height of a figure assembled from [parts] parts: each one overlaps the previous one's band. */
private fun stackHeight(parts: Int): Int = Sketch.HEIGHT + (parts - 1).coerceAtLeast(0) * (Sketch.HEIGHT - Guides.BAND)

private fun DrawScope.drawStack(parts: List<Sketch>, areas: List<List<FillArea?>>) {
    val unit = size.width / Sketch.WIDTH
    parts.forEachIndexed { i, s -> translate(top = i * (Sketch.HEIGHT - Guides.BAND) * unit) { drawSketch(s, areas[i]) } }
}

/** The complete figure, each part below the previous one and overlapping its band. For viewing only. */
@Composable
fun StackedSketch(parts: List<Sketch>, modifier: Modifier = Modifier) {
    val areas = remember(parts) { parts.map(Bucket::areas) }
    Canvas(
        modifier.fillMaxWidth().aspectRatio(Sketch.WIDTH.toFloat() / stackHeight(parts.size))
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .semantics { contentDescription = Texts.Drawing.Canvas.builtInParts },
    ) { drawStack(parts, areas) }
}

/** The [StackedSketch] figure as an image [width] pixels wide, with a transparent background (to save it). */
fun List<Sketch>.toStackedImage(width: Int): ImageBitmap {
    val height = (width.toFloat() * stackHeight(size) / Sketch.WIDTH).roundToInt()
    val image = ImageBitmap(width, height)
    val areas = map(Bucket::areas)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(width.toFloat(), height.toFloat())) {
        drawStack(this@toStackedImage, areas)
    }
    return image
}

/** Under the drawing: the background of the bands and the edge of the previous part (follows the canvas zoom). */
@Composable
internal fun BoxScope.GuidesUnder(g: Guides, view: CanvasView) {
    val peekAreas = remember(g.peek) { g.peek?.let(Bucket::areas).orEmpty() }
    Canvas(Modifier.matchParentSize().graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
        inView(view) { drawGuidesUnder(g, peekAreas) }
    }
}

/** Over the drawing: the lines and, when not zoomed in, their labels. */
@Composable
internal fun BoxScope.GuidesOver(g: Guides, view: CanvasView) {
    Canvas(Modifier.matchParentSize()) { inView(view) { drawGuidesOver(g) } }
    if (!view.zoomed) GuideLabels(g)
}

/** The names of each band: "What Ana left" at the top and "From here your partner sees it ↓" at the bottom. */
@Composable
internal fun BoxScope.GuideLabels(g: Guides) {
    val style = KeelTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp)
    if (g.peek != null && g.peekLabel.isNotEmpty()) {
        Box(Modifier.align(Alignment.TopStart).fillMaxWidth().fillMaxHeight(Guides.BAND_FRACTION).padding(horizontal = 10.dp)) {
            Text(g.peekLabel, style = style, color = Ink.copy(alpha = 0.45f), modifier = Modifier.align(Alignment.CenterStart).testTag("drawing.edge"))
        }
    }
    if (g.handoff && g.handoffLabel.isNotEmpty()) {
        Box(Modifier.align(Alignment.BottomEnd).fillMaxWidth().fillMaxHeight(Guides.BAND_FRACTION).padding(horizontal = 10.dp)) {
            Text(g.handoffLabel, style = style, color = Red, modifier = Modifier.align(Alignment.CenterEnd).testTag("drawing.line"))
        }
    }
}
