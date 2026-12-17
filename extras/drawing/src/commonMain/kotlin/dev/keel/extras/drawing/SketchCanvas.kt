package dev.keel.extras.drawing

import dev.keel.foundation.common.Texts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.color
import kotlin.math.roundToInt

/**
 * Which part of the canvas is visible: [zoom] from 1 to [MAX_ZOOM] and the top-left corner ([x], [y]) in
 * drawing units. It is like a scroll state: it lives in the screen, not in the ViewModel.
 */
@Stable
class CanvasView {
    var zoom by mutableFloatStateOf(1f)
        private set
    var x by mutableFloatStateOf(0f)
        private set
    var y by mutableFloatStateOf(0f)
        private set

    val zoomed: Boolean get() = zoom > 1.01f

    /** What is visible, from 0 to 1 on each axis (for the minimap). */
    val window: Pair<Offset, Float> get() = Offset(x / Sketch.WIDTH, y / Sketch.HEIGHT) to 1f / zoom

    /** "See all". */
    fun reset() {
        zoom = 1f
        x = 0f
        y = 0f
    }

    /** Two fingers: zooms in or out around [focus] (in pixels) and moves what was dragged ([pan]). [unit] = pixels per unit without zoom. */
    fun transform(factor: Float, pan: Offset, focus: Offset, unit: Float) {
        val fx = x + focus.x / (unit * zoom)
        val fy = y + focus.y / (unit * zoom)
        zoom = (zoom * factor).coerceIn(1f, MAX_ZOOM)
        place(fx - (focus.x + pan.x) / (unit * zoom), fy - (focus.y + pan.y) / (unit * zoom))
    }

    /** With the hand: the drawing follows the finger. */
    fun drag(by: Offset, unit: Float) = place(x - by.x / (unit * zoom), y - by.y / (unit * zoom))

    /** From canvas pixels to drawing units. */
    fun toUnits(p: Offset, unit: Float): Pair<Int, Int> = (x + p.x / (unit * zoom)).roundToInt() to (y + p.y / (unit * zoom)).roundToInt()

    private fun place(nx: Float, ny: Float) {
        x = nx.coerceIn(0f, Sketch.WIDTH - Sketch.WIDTH / zoom)
        y = ny.coerceIn(0f, Sketch.HEIGHT - Sketch.HEIGHT / zoom)
    }

    companion object {
        const val MAX_ZOOM = 4f
    }
}

@Composable
fun rememberCanvasView(): CanvasView = remember { CanvasView() }

/**
 * The canvas: wide (3:2), card-colored, with [sketch]. The bucket fills the area where it is tapped. With [pad] and [onDraw] it draws with what is chosen (the pen
 * and the eraser follow the finger; the line and shapes go from where it started to where it was released); without them, it is view-only.
 * With two fingers it zooms and pans, and a stroke that already started is cancelled. [zoomBadge] always shows the
 * percentage (landscape); [onPro], the "PRO mode" pill (vertical).
 */
@Composable
fun SketchCanvas(
    sketch: Sketch,
    modifier: Modifier = Modifier,
    pad: Pad? = null,
    onDraw: ((List<Int>) -> Unit)? = null,
    view: CanvasView = rememberCanvasView(),
    zoomBadge: Boolean = false,
    onPro: (() -> Unit)? = null,
    guides: Guides? = null,
) {
    var live by remember { mutableStateOf(emptyList<Int>()) }
    val current by rememberUpdatedState(pad)
    val send by rememberUpdatedState(onDraw)
    val paper = KeelTheme.colors.surface.color
    val shape = RoundedCornerShape(20.dp)
    val areas = remember(sketch) { Bucket.areas(sketch) }
    val input = if (onDraw == null) {
        Modifier.pointerInput(view) { zoomOnly(view) }
    } else {
        Modifier.pointerInput(view) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val unit = size.width / Sketch.WIDTH.toFloat()
                val tool = current?.tool ?: Tool.Pen
                val free = tool.kind?.free != false
                val start = view.toUnits(down.position, unit).let { (ux, uy) -> Sketch.follow(emptyList(), ux, uy) }
                var points = if (tool == Tool.Move) emptyList() else start
                var two = false
                live = points
                while (true) {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.isEmpty()) break
                    if (two || pressed.size > 1) {
                        // A second finger: it was to zoom, not to draw. What the stroke had so far is not kept.
                        two = true
                        live = emptyList()
                        view.transform(event.calculateZoom(), event.calculatePan(), event.calculateCentroid(useCurrent = true), unit)
                        event.changes.forEach { it.consume() }
                        continue
                    }
                    val change = pressed.first()
                    change.consume()
                    if (tool == Tool.Move) {
                        view.drag(change.positionChange(), unit)
                        continue
                    }
                    val (ux, uy) = view.toUnits(change.position, unit)
                    points = if (free) Sketch.follow(points, ux, uy) else start + ux.coerceIn(0, Sketch.WIDTH) + uy.coerceIn(0, Sketch.HEIGHT)
                    live = points
                }
                live = emptyList()
                val enough = if (free || tool == Tool.Fill) points.isNotEmpty() else points.size >= 4
                if (!two && tool != Tool.Move && enough) send?.invoke(points)
            }
        }
    }
    Box(
        modifier.fillMaxWidth().aspectRatio(Sketch.RATIO).clip(shape).background(paper).border(1.dp, KeelTheme.colors.border.color, shape)
            .semantics { contentDescription = if (sketch.blank) Texts.Drawing.Canvas.blank else Texts.Drawing.Canvas.drawing },
    ) {
        // What is already drawn goes in its own layer: while drawing, only the stroke in progress is repainted. The separate layer also
        // lets the eraser erase (it shows the paper underneath).
        guides?.let { GuidesUnder(it, view) }
        Canvas(Modifier.matchParentSize().graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
            inView(view) { drawSketch(sketch, areas) }
        }
        guides?.let { GuidesOver(it, view) }
        Canvas(Modifier.matchParentSize().then(input)) {
            val mark = if (live.isEmpty()) null else pad?.mark(live)
            if (mark != null) inView(view) { drawMark(mark, paper) }
        }
        ZoomControls(sketch, areas, view, zoomBadge, onPro)
    }
}

/** View only: with two fingers it still zooms (a received drawing, "This is how it arrived"). */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.zoomOnly(view: CanvasView) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        val unit = size.width / Sketch.WIDTH.toFloat()
        while (true) {
            val event = awaitPointerEvent()
            val pressed = event.changes.count { it.pressed }
            if (pressed == 0) break
            if (pressed > 1) {
                view.transform(event.calculateZoom(), event.calculatePan(), event.calculateCentroid(useCurrent = true), unit)
                event.changes.forEach { it.consume() }
            }
        }
    }
}

/** Below the canvas: "See all", the minimap and the percentage, or the "PRO mode" pill. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.ZoomControls(sketch: Sketch, areas: List<FillArea?>, view: CanvasView, badge: Boolean, onPro: (() -> Unit)?) {
    val label = KeelTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    val ink = Color(0xFF1E1446)
    if (view.zoomed) {
        Text(
            Texts.Drawing.Canvas.viewAll,
            style = label,
            color = Color.White,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp).clip(CircleShape).background(ink.copy(alpha = 0.85f))
                .clickable(role = Role.Button, onClick = view::reset).padding(horizontal = 14.dp, vertical = 6.dp).testTag("drawing.see_all"),
        )
        MiniMap(sketch, areas, view, Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 46.dp))
    }
    if (badge || view.zoomed) {
        Text(
            "${(view.zoom * 100).roundToInt()} %",
            style = label,
            color = if (view.zoomed) Color.White else ink,
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(CircleShape)
                .background(if (view.zoomed) ink.copy(alpha = 0.85f) else ink.copy(alpha = 0.08f)).padding(horizontal = 12.dp, vertical = 5.dp)
                .testTag("drawing.zoom"),
        )
    } else if (onPro != null) {
        Text(
            Texts.Drawing.Canvas.proMode,
            style = label,
            color = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp).clip(CircleShape).background(ink.copy(alpha = 0.85f))
                .clickable(role = Role.Button, onClick = onPro).padding(horizontal = 16.dp, vertical = 6.dp).testTag("drawing.pro"),
        )
    }
}

/** The whole drawing in miniature and, on top, the frame of what is visible. */
@Composable
private fun MiniMap(sketch: Sketch, areas: List<FillArea?>, view: CanvasView, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    val frame = Color(0xFF2F6FDE)
    Canvas(
        modifier.size(78.dp, 52.dp).clip(shape).background(Color.White).border(1.dp, Color(0x4D1E1446), shape)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
    ) {
        drawSketch(sketch, areas)
        val (at, part) = view.window
        val topLeft = Offset(at.x * size.width, at.y * size.height)
        val box = Size(size.width * part, size.height * part)
        drawRect(frame.copy(alpha = 0.15f), topLeft, box)
        drawRect(frame, topLeft, box, style = Stroke(2.dp.toPx()))
    }
}

internal inline fun DrawScope.inView(view: CanvasView, block: DrawScope.() -> Unit) {
    val unit = size.width / Sketch.WIDTH
    withTransform({
        translate(-view.x * unit * view.zoom, -view.y * unit * view.zoom)
        scale(view.zoom, view.zoom, pivot = Offset.Zero)
    }, block)
}

/**
 * Paints [mark] at the canvas scale. The eraser erases (in its layer) or, if [paper] is given, paints the paper color. The
 * bucket is not painted here: its area comes from [Bucket] ([drawSketch]).
 */
internal fun DrawScope.drawMark(mark: Mark, paper: Color?) {
    if (mark.kind == Kind.Fill) return
    val unit = size.width / Sketch.WIDTH
    val color = if (mark.kind == Kind.Eraser) paper ?: Color.Black else Color(OPAQUE or mark.color)
    val blend = if (mark.kind == Kind.Eraser && paper == null) BlendMode.Clear else BlendMode.SrcOver
    val width = Sketch.WIDTHS[mark.width] * unit
    val p = mark.points.map { it * unit }
    val line = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val style = if (mark.filled) Fill else line
    if (mark.size == 1 || (!mark.kind.free && mark.size < 2)) {
        drawCircle(color, radius = width / 2, center = Offset(p[0], p[1]), blendMode = blend)
        return
    }
    val a = Offset(p[0], p[1])
    val b = Offset(p[p.size - 2], p[p.size - 1])
    val topLeft = Offset(minOf(a.x, b.x), minOf(a.y, b.y))
    val box = Size(kotlin.math.abs(b.x - a.x), kotlin.math.abs(b.y - a.y))
    when (mark.kind) {
        Kind.Fill -> Unit
        Kind.Pen, Kind.Eraser -> drawPath(smooth(p), color, style = line, blendMode = blend)
        Kind.Line -> drawLine(color, a, b, strokeWidth = width, cap = StrokeCap.Round)
        Kind.Rect -> drawRect(color, topLeft, box, style = style)
        Kind.Oval -> drawOval(color, topLeft, box, style = style)
        Kind.Triangle -> drawPath(
            Path().apply {
                moveTo(topLeft.x + box.width / 2, topLeft.y)
                lineTo(topLeft.x + box.width, topLeft.y + box.height)
                lineTo(topLeft.x, topLeft.y + box.height)
                close()
            },
            color,
            style = style,
        )
    }
}

/** Curves through the midpoints: the stroke looks round even if the finger moves fast. */
private fun smooth(p: List<Float>): Path = Path().apply {
    moveTo(p[0], p[1])
    val n = p.size / 2
    for (i in 1 until n - 1) {
        val mx = (p[i * 2] + p[i * 2 + 2]) / 2
        val my = (p[i * 2 + 1] + p[i * 2 + 3]) / 2
        quadraticTo(p[i * 2], p[i * 2 + 1], mx, my)
    }
    lineTo(p[p.size - 2], p[p.size - 1])
}

private const val OPAQUE = -0x1000000
