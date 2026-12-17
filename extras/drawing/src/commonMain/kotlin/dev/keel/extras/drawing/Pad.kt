package dev.keel.extras.drawing

import dev.keel.foundation.common.Texts

/** The rail's tools: all of them draw a [Kind], except [Move], which zooms and pans the canvas. */
enum class Tool(val kind: Kind?) {
    Pen(Kind.Pen),
    Fill(Kind.Fill),
    Eraser(Kind.Eraser),
    Line(Kind.Line),
    Rect(Kind.Rect),
    Oval(Kind.Oval),
    Triangle(Kind.Triangle),
    Move(null);

    /** What it is called, for the person and the screen reader, in the current language. */
    val label: String
        get() = when (this) {
            Pen -> Texts.Drawing.Tools.pen
            Fill -> Texts.Drawing.Tools.fill
            Eraser -> Texts.Drawing.Tools.eraser
            Line -> Texts.Drawing.Tools.line
            Rect -> Texts.Drawing.Tools.rect
            Oval -> Texts.Drawing.Tools.oval
            Triangle -> Texts.Drawing.Tools.triangle
            Move -> Texts.Drawing.Tools.move
        }
}

/**
 * What is being drawn and what was chosen to draw with: the drawing, what can be redone, the tool, the color
 * (RGB), the thickness (index into [Sketch.WIDTHS]), whether shapes are filled and the custom colors that were used. The
 * ViewModel of whoever uses it holds it; the canvas only reports the points of each stroke ([draw]).
 */
data class Pad(
    val sketch: Sketch = Sketch(),
    val redo: List<Mark> = emptyList(),
    val tool: Tool = Tool.Pen,
    val color: Int = Palette.BLACK,
    val width: Int = Sketch.FINE,
    val filled: Boolean = false,
    val recent: List<Int> = emptyList(),
) {
    val canUndo: Boolean get() = !sketch.blank
    val canRedo: Boolean get() = redo.isNotEmpty()

    /** "Thick" in the vertical view: 2 and 3 show as thick; 0 and 1, as thin. */
    val thick: Boolean get() = width >= Sketch.THICK

    /** Whether the "Outline · Fill" selector makes sense. */
    val shapeTool: Boolean get() = tool.kind?.shape == true

    /** The mark that [points] leave with what is chosen; with no drawing tool, none. */
    fun mark(points: List<Int>): Mark? {
        val kind = tool.kind ?: return null
        val pts = when {
            kind.free -> points
            kind == Kind.Fill -> points.take(2)
            else -> points.take(2) + points.takeLast(2)
        }
        return Mark(kind, color, width, pts, filled = filled && kind.shape)
    }

    /** With what [points] left. Drawing something new no longer allows redoing what was undone. */
    fun draw(points: List<Int>): Pad {
        val next = mark(points)?.let(sketch::plus) ?: return this
        return if (next == sketch) this else copy(sketch = next, redo = emptyList())
    }

    fun undo(): Pad = sketch.marks.lastOrNull()?.let { copy(sketch = sketch.undo(), redo = redo + it) } ?: this

    fun redo(): Pad = redo.lastOrNull()?.let { copy(sketch = sketch.plus(it), redo = redo.dropLast(1)) } ?: this

    fun clear(): Pad = copy(sketch = Sketch(), redo = emptyList())

    fun tool(t: Tool): Pad = copy(tool = t)

    /** Choosing a color goes back to the pen if the eraser or move was selected (so it shows); a custom one is kept in [recent]. */
    fun color(rgb: Int): Pad {
        val c = rgb and 0xFFFFFF
        val own = if (c in Palette.LEGACY) recent else (listOf(c) + recent.filter { it != c }).take(RECENT)
        val t = if (tool == Tool.Eraser || tool == Tool.Move) Tool.Pen else tool
        return copy(color = c, recent = own, tool = t)
    }

    fun width(i: Int): Pad = copy(width = i.coerceIn(0, Sketch.WIDTHS.lastIndex))

    fun thick(on: Boolean): Pad = width(if (on) Sketch.THICK else Sketch.FINE)

    fun fill(on: Boolean): Pad = copy(filled = on)

    /** A new drawing (another turn): what was chosen stays. */
    fun fresh(): Pad = copy(sketch = Sketch(), redo = emptyList())

    companion object {
        const val RECENT = 6
    }
}
